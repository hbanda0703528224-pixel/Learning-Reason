package com.example.ui

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiTutorFocus
import com.example.ai.CodeTutorRepository
import com.example.data.CloudStudyRepository
import com.example.data.CloudStudySession
import com.example.data.FileStorageHelper
import com.example.data.PreferencesRepository
import com.example.data.StudySamples
import com.example.data.UserSettings
import com.example.engine.BatchDecompileQueueManager
import com.example.engine.BatchNotificationHelper
import com.example.engine.CodeAnalyzer
import com.example.engine.QueuedFileSource
import com.example.engine.SmaliToJavaEngine
import com.example.model.AppLanguage
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueState
import com.example.model.ConversionResult
import com.example.model.DecompiledClassItem
import com.example.model.RecentFileRecord
import com.example.model.SourceFormat
import com.example.model.StudySample
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ConversionState {
    data object Idle : ConversionState
    data class Loading(val fileName: String) : ConversionState
    data class Success(val result: ConversionResult) : ConversionState
    data class Error(val fileName: String, val message: String) : ConversionState
}

sealed interface AiTutorState {
    data object Idle : AiTutorState
    data class Loading(val focus: AiTutorFocus) : AiTutorState
    data class Streaming(val text: String, val focus: AiTutorFocus) : AiTutorState
    data class Success(val text: String, val focus: AiTutorFocus) : AiTutorState
    data class Error(val message: String, val focus: AiTutorFocus) : AiTutorState
}

sealed interface CloudSyncUiState {
    data object Loading : CloudSyncUiState
    data class Success(val sessions: List<CloudStudySession>) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

enum class InspectorTab {
    JAVA,
    SMALI,
    HIDDEN_GUIDE,
    AI_TUTOR
}

enum class HomeTab {
    STUDIO,
    OPEN_FILE,
    SAMPLES,
    SAVED
}

data class MainUiState(
    val conversionState: ConversionState = ConversionState.Idle,
    val aiTutorState: AiTutorState = AiTutorState.Idle,
    val selectedClassIndex: Int = 0,
    val activeHomeTab: HomeTab = HomeTab.STUDIO,
    val activeTab: InspectorTab = InspectorTab.JAVA,
    val classSearchQuery: String = "",
    val codeSearchQuery: String = "",
    val inlineSmaliText: String = "",
    val showPasteDialog: Boolean = false,
    val pasteInitialText: String = "",
    val lastSourceFilePath: String? = null,
    val isSavingToCloud: Boolean = false,
    val activeCloudSessionId: String? = null
)

class MainViewModel(
    private val prefsRepo: PreferencesRepository,
    private val cloudRepo: CloudStudyRepository,
    private val fileStorage: FileStorageHelper,
    private val currentUserId: String,
    private val firebaseUser: FirebaseUser?
) : ViewModel() {

    val settings: StateFlow<UserSettings> = prefsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val cloudSessionsState: StateFlow<CloudSyncUiState> = cloudRepo.observeStudySessions(currentUserId)
        .map<List<CloudStudySession>, CloudSyncUiState> { CloudSyncUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud sessions", rootError)
            emit(CloudSyncUiState.Error(rootError.localizedMessage ?: "Failed to sync cloud sessions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudSyncUiState.Loading
        )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _navigateToInspectorEvent = MutableStateFlow(false)
    val navigateToInspectorEvent: StateFlow<Boolean> = _navigateToInspectorEvent.asStateFlow()

    val batchState: StateFlow<BatchQueueState> = BatchDecompileQueueManager.state

    private var aiJob: Job? = null

    val samples: List<StudySample> = StudySamples.samples

    init {
        if (firebaseUser != null) {
            viewModelScope.launch {
                val langCode = prefsRepo.settingsFlow.first().language.code
                cloudRepo.syncUserProfile(firebaseUser, langCode)
            }
        }
    }

    fun consumeInspectorNavigationEvent() {
        _navigateToInspectorEvent.value = false
    }

    fun updateInlineSmaliText(text: String) {
        _uiState.update { it.copy(inlineSmaliText = text) }
    }

    fun loadSampleIntoInlineEditor() {
        val sample = StudySamples.libraryItems.first().sample
        _uiState.update { it.copy(inlineSmaliText = sample.smaliContent) }
    }

    fun toggleLanguage() {
        val next = if (settings.value.language == AppLanguage.CHICHEWA) {
            AppLanguage.ENGLISH
        } else {
            AppLanguage.CHICHEWA
        }
        viewModelScope.launch {
            prefsRepo.setLanguage(next)
            cloudRepo.updatePreferredLanguage(next.code)
        }
    }

    fun toggleDeobfuscation(reconvertIfActive: Boolean = false) {
        val nextValue = !settings.value.deobfuscationEnabled
        viewModelScope.launch {
            prefsRepo.setDeobfuscationEnabled(nextValue)
            if (reconvertIfActive) {
                val cachedPath = _uiState.value.lastSourceFilePath
                if (cachedPath != null) {
                    val file = File(cachedPath)
                    if (file.exists()) {
                        convertLocalFile(file, deobfuscateOverride = nextValue, saveRecent = false)
                    }
                }
            }
        }
    }

    fun adjustFontSize(deltaSp: Float) {
        val current = settings.value.codeFontSizeSp
        viewModelScope.launch {
            prefsRepo.setCodeFontSize(current + deltaSp)
        }
    }

    fun toggleWordWrap() {
        val next = !settings.value.wordWrapEnabled
        viewModelScope.launch {
            prefsRepo.setWordWrapEnabled(next)
        }
    }

    fun removeRecentRecord(record: RecentFileRecord) {
        viewModelScope.launch {
            prefsRepo.removeRecentRecord(record.id)
        }
    }

    fun clearRecentHistory() {
        viewModelScope.launch {
            prefsRepo.clearRecentRecords()
        }
    }

    fun openPasteDialog(prefill: String = "") {
        _uiState.update { it.copy(showPasteDialog = true, pasteInitialText = prefill) }
    }

    fun closePasteDialog() {
        _uiState.update { it.copy(showPasteDialog = false, pasteInitialText = "") }
    }

    fun selectHomeTab(tab: HomeTab) {
        _uiState.update { it.copy(activeHomeTab = tab) }
    }

    fun selectTab(tab: InspectorTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectClassById(classId: String) {
        val currentResult = (_uiState.value.conversionState as? ConversionState.Success)?.result ?: return
        val idx = currentResult.classes.indexOfFirst { it.id == classId }
        if (idx >= 0) {
            aiJob?.cancel()
            _uiState.update {
                it.copy(
                    selectedClassIndex = idx,
                    aiTutorState = AiTutorState.Idle,
                    activeCloudSessionId = null
                )
            }
        }
    }

    fun updateClassSearchQuery(query: String) {
        _uiState.update { it.copy(classSearchQuery = query) }
    }

    fun updateCodeSearchQuery(query: String) {
        _uiState.update { it.copy(codeSearchQuery = query) }
    }

    fun currentSelectedClass(): DecompiledClassItem? {
        val success = _uiState.value.conversionState as? ConversionState.Success ?: return null
        return success.result.classes.getOrNull(_uiState.value.selectedClassIndex)
            ?: success.result.classes.firstOrNull()
    }

    fun saveCurrentClassToCloud(onComplete: (Result<String>) -> Unit) {
        val result = (_uiState.value.conversionState as? ConversionState.Success)?.result ?: return
        val cls = currentSelectedClass() ?: return
        val currentAiNotes = when (val ai = _uiState.value.aiTutorState) {
            is AiTutorState.Success -> ai.text
            is AiTutorState.Streaming -> ai.text
            else -> null
        }

        _uiState.update { it.copy(isSavingToCloud = true) }
        viewModelScope.launch {
            val outcome = cloudRepo.saveStudySession(
                fileName = result.sourceName,
                sourceFormat = result.sourceFormat,
                classCount = result.classes.size,
                decompiledClass = cls,
                aiNotes = currentAiNotes
            )
            _uiState.update { state ->
                state.copy(
                    isSavingToCloud = false,
                    activeCloudSessionId = outcome.getOrNull() ?: state.activeCloudSessionId
                )
            }
            onComplete(outcome)
        }
    }

    fun openCloudSession(session: CloudStudySession) {
        aiJob?.cancel()
        val isNy = settings.value.language == AppLanguage.CHICHEWA
        val format = SourceFormat.entries.firstOrNull { it.name == session.sourceFormat } ?: SourceFormat.SMALI
        val findings = CodeAnalyzer.analyzeClass(
            fullName = session.className,
            simpleName = session.simpleName,
            rawName = null,
            javaCode = session.javaCode,
            smaliCode = session.smaliCode,
            isChichewa = isNy
        )
        val opcodes = CodeAnalyzer.extractOpcodesUsed(session.smaliCode)
        val methodCount = Regex("^\\.method\\b", RegexOption.MULTILINE).findAll(session.smaliCode).count()
        val restoredClass = DecompiledClassItem(
            id = session.id.ifEmpty { session.className },
            fullName = session.className,
            simpleName = session.simpleName,
            packageName = session.packageName,
            obfuscatedAlias = null,
            javaCode = session.javaCode,
            smaliCode = session.smaliCode,
            findings = findings,
            opcodes = opcodes,
            methodCount = methodCount
        )
        val restoredResult = ConversionResult(
            sourceName = session.fileName,
            sourceFormat = format,
            classes = listOf(restoredClass),
            deobfuscationEnabled = settings.value.deobfuscationEnabled,
            durationMs = 0L
        )
        val restoredAiState = if (!session.aiNotes.isNullOrBlank()) {
            AiTutorState.Success(session.aiNotes, AiTutorFocus.EXECUTION_FLOW)
        } else {
            AiTutorState.Idle
        }
        _uiState.update {
            it.copy(
                conversionState = ConversionState.Success(restoredResult),
                aiTutorState = restoredAiState,
                selectedClassIndex = 0,
                activeTab = InspectorTab.JAVA,
                classSearchQuery = "",
                codeSearchQuery = "",
                lastSourceFilePath = null,
                activeCloudSessionId = session.id
            )
        }
        _navigateToInspectorEvent.value = true
    }

    fun deleteCloudSession(sessionId: String, onComplete: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = cloudRepo.deleteStudySession(sessionId)
            if (_uiState.value.activeCloudSessionId == sessionId && res.isSuccess) {
                _uiState.update { it.copy(activeCloudSessionId = null) }
            }
            onComplete(res)
        }
    }

    fun openStudySample(sample: StudySample, autoExplainWithAi: Boolean = false) {
        viewModelScope.launch {
            val targetFile = withContext(Dispatchers.IO) {
                fileStorage.createRecentFile(sample.fileName, sample.smaliContent)
            }
            convertLocalFile(
                file = targetFile,
                displayNameOverride = sample.fileName,
                saveRecent = true,
                autoExplainWithAi = autoExplainWithAi
            )
        }
    }

    fun openRecentRecord(record: RecentFileRecord) {
        val file = File(record.cachedPath)
        if (file.exists()) {
            convertLocalFile(file, displayNameOverride = record.name, saveRecent = true)
        } else {
            val isNy = settings.value.language == AppLanguage.CHICHEWA
            _uiState.update {
                it.copy(
                    conversionState = ConversionState.Error(
                        fileName = record.name,
                        message = if (isNy) "Fayilo yosungidwa siinapezeke." else "Cached file is no longer available."
                    )
                )
            }
            _navigateToInspectorEvent.value = true
        }
    }

    fun convertPastedSmali(fileName: String, smaliCode: String, autoExplainWithAi: Boolean = false) {
        val cleanName = fileName.trim().ifEmpty { "StudioSnippet.smali" }.let {
            if (it.endsWith(".smali", ignoreCase = true)) it else "$it.smali"
        }
        closePasteDialog()
        viewModelScope.launch {
            val targetFile = withContext(Dispatchers.IO) {
                fileStorage.createRecentFile(cleanName, smaliCode)
            }
            convertLocalFile(
                file = targetFile,
                displayNameOverride = cleanName,
                saveRecent = true,
                autoExplainWithAi = autoExplainWithAi
            )
        }
    }

    fun queuePastedSmali(fileName: String, smaliCode: String) {
        if (smaliCode.isBlank()) return
        val cleanName = fileName.trim().ifEmpty { "QueuedSnippet.smali" }.let {
            if (it.endsWith(".smali", ignoreCase = true)) it else "$it.smali"
        }
        closePasteDialog()
        viewModelScope.launch {
            val targetFile = withContext(Dispatchers.IO) {
                fileStorage.createQueuedFile(cleanName, smaliCode)
            }
            BatchDecompileQueueManager.enqueueFiles(
                context = fileStorage.appContextForBatch(),
                sources = listOf(QueuedFileSource(displayName = cleanName, localFile = targetFile)),
                deobfuscate = settings.value.deobfuscationEnabled,
                isChichewa = settings.value.language == AppLanguage.CHICHEWA
            )
        }
    }

    fun queueUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val sources = withContext(Dispatchers.IO) {
                uris.mapIndexedNotNull { idx, uri ->
                    val displayName = fileStorage.resolveDisplayName(uri) ?: "queued_${idx + 1}.smali"
                    val outFile = fileStorage.copyUriToQueue(uri, displayName, idx)
                    outFile?.let { QueuedFileSource(displayName = displayName, localFile = it) }
                }
            }
            if (sources.isNotEmpty()) {
                BatchDecompileQueueManager.enqueueFiles(
                    context = fileStorage.appContextForBatch(),
                    sources = sources,
                    deobfuscate = settings.value.deobfuscationEnabled,
                    isChichewa = settings.value.language == AppLanguage.CHICHEWA
                )
            }
        }
    }

    fun openBatchItem(item: BatchQueueItem) {
        val result = item.result ?: return
        aiJob?.cancel()
        BatchDecompileQueueManager.dismissBanner()
        _uiState.update {
            it.copy(
                conversionState = ConversionState.Success(result),
                aiTutorState = AiTutorState.Idle,
                selectedClassIndex = 0,
                activeTab = InspectorTab.JAVA,
                classSearchQuery = "",
                codeSearchQuery = "",
                lastSourceFilePath = item.cachedFilePath,
                activeCloudSessionId = null
            )
        }
        _navigateToInspectorEvent.value = true
    }

    fun openCombinedBatch() {
        val combined = BatchDecompileQueueManager.buildCombinedBatchResult(
            items = batchState.value.items,
            deobfuscate = settings.value.deobfuscationEnabled,
            isChichewa = settings.value.language == AppLanguage.CHICHEWA
        ) ?: return
        aiJob?.cancel()
        BatchDecompileQueueManager.dismissBanner()
        _uiState.update {
            it.copy(
                conversionState = ConversionState.Success(combined),
                aiTutorState = AiTutorState.Idle,
                selectedClassIndex = 0,
                activeTab = InspectorTab.JAVA,
                classSearchQuery = "",
                codeSearchQuery = "",
                activeCloudSessionId = null
            )
        }
        _navigateToInspectorEvent.value = true
    }

    fun removeBatchItem(itemId: String) {
        BatchDecompileQueueManager.removeItem(itemId)
    }

    fun clearBatchQueue() {
        BatchDecompileQueueManager.clearCompletedOrAll()
    }

    fun dismissBatchBanner() {
        BatchDecompileQueueManager.dismissBanner()
    }

    fun explainCurrentClassWithAi(
        focus: AiTutorFocus = AiTutorFocus.EXECUTION_FLOW,
        customQuestion: String = "",
        forceRefresh: Boolean = false
    ) {
        val cls = currentSelectedClass() ?: return
        aiJob?.cancel()
        _uiState.update {
            it.copy(
                activeTab = InspectorTab.AI_TUTOR,
                aiTutorState = AiTutorState.Loading(focus)
            )
        }

        aiJob = viewModelScope.launch {
            try {
                var latestText = ""
                CodeTutorRepository.streamExplanation(
                    className = cls.fullName,
                    javaCode = cls.javaCode,
                    smaliCode = cls.smaliCode,
                    focus = focus,
                    customQuestion = customQuestion,
                    language = settings.value.language,
                    forceRefresh = forceRefresh
                ).collect { streamed ->
                    latestText = streamed
                    _uiState.update { it.copy(aiTutorState = AiTutorState.Streaming(streamed, focus)) }
                }
                _uiState.update { it.copy(aiTutorState = AiTutorState.Success(latestText, focus)) }

                val cloudId = _uiState.value.activeCloudSessionId
                if (!cloudId.isNullOrBlank() && latestText.isNotBlank()) {
                    cloudRepo.updateAiNotes(cloudId, latestText)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        aiTutorState = AiTutorState.Error(
                            message = e.localizedMessage ?: "Unable to connect to AI server.",
                            focus = focus
                        )
                    )
                }
            }
        }
    }

    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        if (intent.getBooleanExtra(BatchNotificationHelper.EXTRA_OPEN_BATCH_RESULTS, false)) {
            intent.removeExtra(BatchNotificationHelper.EXTRA_OPEN_BATCH_RESULTS)
            openCombinedBatch()
            return
        }

        val action = intent.action ?: return
        if (action == Intent.ACTION_SEND_MULTIPLE) {
            @Suppress("DEPRECATION")
            val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            if (!uris.isNullOrEmpty()) {
                queueUris(uris)
            }
            return
        }

        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) return

        @Suppress("DEPRECATION")
        val uri: Uri? = when (action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        }

        if (uri != null) {
            processUri(uri)
            return
        }

        if (action == Intent.ACTION_SEND) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                convertPastedSmali("SharedSnippet.smali", sharedText)
            }
        }
    }

    fun processUri(uri: Uri) {
        viewModelScope.launch {
            val isNy = settings.value.language == AppLanguage.CHICHEWA
            val displayName = fileStorage.resolveDisplayName(uri) ?: "shared_file.smali"
            aiJob?.cancel()
            _uiState.update {
                it.copy(
                    conversionState = ConversionState.Loading(displayName),
                    aiTutorState = AiTutorState.Idle,
                    selectedClassIndex = 0,
                    activeTab = InspectorTab.JAVA,
                    classSearchQuery = "",
                    codeSearchQuery = "",
                    activeCloudSessionId = null
                )
            }
            _navigateToInspectorEvent.value = true

            val errorMsg = if (isNy) {
                "Zakanika kutsegula fayilo kuchokera ku URI."
            } else {
                "Unable to open input stream for file."
            }
            val copiedFile = withContext(Dispatchers.IO) {
                runCatching {
                    fileStorage.copyUriToRecent(uri, displayName, errorMsg)
                }
            }

            copiedFile.fold(
                onSuccess = { file -> convertLocalFile(file, displayNameOverride = displayName, saveRecent = true) },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            conversionState = ConversionState.Error(
                                fileName = displayName,
                                message = err.localizedMessage ?: "Failed to read selected file"
                            )
                        )
                    }
                }
            )
        }
    }

    fun retryLastConversion() {
        val path = _uiState.value.lastSourceFilePath ?: return
        val file = File(path)
        if (file.exists()) {
            convertLocalFile(file, saveRecent = false)
        }
    }

    private fun convertLocalFile(
        file: File,
        displayNameOverride: String? = null,
        deobfuscateOverride: Boolean? = null,
        saveRecent: Boolean,
        autoExplainWithAi: Boolean = false
    ) {
        val displayName = displayNameOverride ?: file.name
        val deobf = deobfuscateOverride ?: settings.value.deobfuscationEnabled
        val isNy = settings.value.language == AppLanguage.CHICHEWA

        aiJob?.cancel()
        _uiState.update {
            it.copy(
                conversionState = ConversionState.Loading(displayName),
                aiTutorState = AiTutorState.Idle,
                selectedClassIndex = 0,
                activeTab = if (autoExplainWithAi) InspectorTab.AI_TUTOR else InspectorTab.JAVA,
                classSearchQuery = "",
                codeSearchQuery = "",
                lastSourceFilePath = file.absolutePath,
                activeCloudSessionId = null
            )
        }
        _navigateToInspectorEvent.value = true

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val workDir = fileStorage.freshWorkDir()
                    SmaliToJavaEngine.convertFile(
                        inputFile = file,
                        workDir = workDir,
                        deobfuscate = deobf,
                        isChichewa = isNy
                    ).copy(sourceName = displayName)
                }
            }

            outcome.fold(
                onSuccess = { result ->
                    _uiState.update {
                        it.copy(
                            conversionState = ConversionState.Success(result),
                            selectedClassIndex = 0
                        )
                    }
                    if (saveRecent) {
                        val totalFindings = result.classes.sumOf { cls -> cls.findings.size }
                        prefsRepo.addRecentRecord(
                            RecentFileRecord(
                                id = "${displayName}_${System.currentTimeMillis()}",
                                name = displayName,
                                format = result.sourceFormat,
                                classCount = result.classes.size,
                                findingsCount = totalFindings,
                                timestampMs = System.currentTimeMillis(),
                                cachedPath = file.absolutePath
                            )
                        )
                    }
                    if (autoExplainWithAi) {
                        explainCurrentClassWithAi(focus = AiTutorFocus.EXECUTION_FLOW)
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            conversionState = ConversionState.Error(
                                fileName = displayName,
                                message = err.message ?: err.javaClass.simpleName
                            )
                        )
                    }
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        aiJob?.cancel()
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
