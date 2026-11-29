package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiTutorFocus
import com.example.ai.CodeTutorRepository
import com.example.data.PreferencesRepository
import com.example.data.StudySamples
import com.example.data.UserSettings
import com.example.engine.BatchDecompileQueueManager
import com.example.engine.BatchNotificationHelper
import com.example.engine.QueuedFileSource
import com.example.engine.SmaliToJavaEngine
import com.example.model.AppLanguage
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueState
import com.example.model.ConversionResult
import com.example.model.DecompiledClassItem
import com.example.model.RecentFileRecord
import com.example.model.StudySample
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
    val lastSourceFilePath: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)

    val settings: StateFlow<UserSettings> = prefsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _navigateToInspectorEvent = MutableStateFlow(false)
    val navigateToInspectorEvent: StateFlow<Boolean> = _navigateToInspectorEvent.asStateFlow()

    val batchState: StateFlow<BatchQueueState> = BatchDecompileQueueManager.state

    private var aiJob: Job? = null

    val samples: List<StudySample> = StudySamples.samples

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
            _uiState.update { it.copy(selectedClassIndex = idx, aiTutorState = AiTutorState.Idle) }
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

    fun openStudySample(sample: StudySample, autoExplainWithAi: Boolean = false) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val recentDir = File(context.filesDir, "recent").apply { mkdirs() }
            val targetFile = File(recentDir, "${System.currentTimeMillis()}_${sample.fileName}")
            withContext(Dispatchers.IO) {
                targetFile.writeText(sample.smaliContent)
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
            val context = getApplication<Application>()
            val recentDir = File(context.filesDir, "recent").apply { mkdirs() }
            val targetFile = File(recentDir, "${System.currentTimeMillis()}_${sanitizeFileName(cleanName)}")
            withContext(Dispatchers.IO) {
                targetFile.writeText(smaliCode)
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
            val context = getApplication<Application>()
            val queueDir = File(context.filesDir, "batch_queue").apply { mkdirs() }
            val targetFile = File(queueDir, "${System.currentTimeMillis()}_${sanitizeFileName(cleanName)}")
            withContext(Dispatchers.IO) {
                targetFile.writeText(smaliCode)
            }
            BatchDecompileQueueManager.enqueueFiles(
                context = context,
                sources = listOf(QueuedFileSource(displayName = cleanName, localFile = targetFile)),
                deobfuscate = settings.value.deobfuscationEnabled,
                isChichewa = settings.value.language == AppLanguage.CHICHEWA
            )
        }
    }

    fun queueUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val queueDir = File(context.filesDir, "batch_queue").apply { mkdirs() }
            val sources = withContext(Dispatchers.IO) {
                uris.mapIndexedNotNull { idx, uri ->
                    val displayName = resolveDisplayName(uri) ?: "queued_${idx + 1}.smali"
                    val outFile = File(queueDir, "${System.currentTimeMillis()}_${idx}_${sanitizeFileName(displayName)}")
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(outFile).use { output ->
                                input.copyTo(output)
                            }
                        } ?: error("Unavailable stream")
                        QueuedFileSource(displayName = displayName, localFile = outFile)
                    }.getOrNull()
                }
            }
            if (sources.isNotEmpty()) {
                BatchDecompileQueueManager.enqueueFiles(
                    context = context,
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
                lastSourceFilePath = item.cachedFilePath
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
                codeSearchQuery = ""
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
            val context = getApplication<Application>()
            val isNy = settings.value.language == AppLanguage.CHICHEWA
            val displayName = resolveDisplayName(uri) ?: "shared_file.smali"
            aiJob?.cancel()
            _uiState.update {
                it.copy(
                    conversionState = ConversionState.Loading(displayName),
                    aiTutorState = AiTutorState.Idle,
                    selectedClassIndex = 0,
                    activeTab = InspectorTab.JAVA,
                    classSearchQuery = "",
                    codeSearchQuery = ""
                )
            }
            _navigateToInspectorEvent.value = true

            val copiedFile = withContext(Dispatchers.IO) {
                runCatching {
                    val recentDir = File(context.filesDir, "recent").apply { mkdirs() }
                    val safeName = sanitizeFileName(displayName)
                    val outFile = File(recentDir, "${System.currentTimeMillis()}_$safeName")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { output ->
                            input.copyTo(output)
                        }
                    } ?: error(
                        if (isNy) "Zakanika kutsegula fayilo kuchokera ku URI." else "Unable to open input stream for file."
                    )
                    outFile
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
                lastSourceFilePath = file.absolutePath
            )
        }
        _navigateToInspectorEvent.value = true

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val workDir = File(context.cacheDir, "decompile_work").apply {
                        if (exists()) deleteRecursively()
                        mkdirs()
                    }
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

    private fun resolveDisplayName(uri: Uri): String? {
        val context = getApplication<Application>()
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx != -1) {
                        return cursor.getString(idx)
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^A-Za-z0-9._-]"), "_")
    }
}
