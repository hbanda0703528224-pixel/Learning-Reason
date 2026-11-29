package com.example.engine

import android.content.Context
import com.example.data.PreferencesRepository
import com.example.model.BatchItemStatus
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueState
import com.example.model.ConversionResult
import com.example.model.DecompiledClassItem
import com.example.model.RecentFileRecord
import com.example.model.SourceFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.UUID

data class QueuedFileSource(
    val displayName: String,
    val localFile: File
)

object BatchDecompileQueueManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueMutex = Mutex()
    private var workerJob: Job? = null

    private val _state = MutableStateFlow(BatchQueueState())
    val state: StateFlow<BatchQueueState> = _state.asStateFlow()

    fun enqueueFiles(
        context: Context,
        sources: List<QueuedFileSource>,
        deobfuscate: Boolean,
        isChichewa: Boolean
    ) {
        if (sources.isEmpty()) return

        val appContext = context.applicationContext
        val newItems = sources.map { src ->
            BatchQueueItem(
                id = UUID.randomUUID().toString(),
                fileName = src.displayName,
                cachedFilePath = src.localFile.absolutePath,
                status = BatchItemStatus.QUEUED
            )
        }

        _state.update { current ->
            val updatedList = current.items + newItems
            recomputeState(
                items = updatedList,
                isRunning = true,
                bannerVisible = false
            )
        }

        ensureWorkerRunning(appContext, deobfuscate, isChichewa)
    }

    private fun ensureWorkerRunning(
        appContext: Context,
        deobfuscate: Boolean,
        isChichewa: Boolean
    ) {
        if (workerJob?.isActive == true) return

        workerJob = scope.launch {
            queueMutex.withLock {
                val prefsRepo = PreferencesRepository(appContext)
                while (true) {
                    val currentItems = _state.value.items
                    val nextIndex = nextQueuedIndex(currentItems)
                    if (nextIndex == -1) {
                        val snapshot = _state.value
                        val done = snapshot.completedCount
                        val failed = snapshot.failedCount
                        val total = snapshot.totalCount
                        _state.update {
                            recomputeState(
                                items = it.items,
                                isRunning = false,
                                bannerVisible = it.items.isNotEmpty()
                            )
                        }
                        if (total > 0) {
                            BatchNotificationHelper.showBatchCompleted(
                                context = appContext,
                                completed = done,
                                failed = failed,
                                total = total,
                                isChichewa = isChichewa
                            )
                        }
                        break
                    }

                    val targetItem = currentItems[nextIndex]
                    _state.update { stateNow ->
                        val updated = stateNow.items.mapIndexed { idx, item ->
                            if (idx == nextIndex) item.copy(status = BatchItemStatus.PROCESSING) else item
                        }
                        recomputeState(updated, isRunning = true, bannerVisible = false)
                    }

                    val progressState = _state.value
                    BatchNotificationHelper.showBatchProgress(
                        context = appContext,
                        completed = progressState.completedCount + progressState.failedCount,
                        total = progressState.totalCount,
                        currentFileName = targetItem.fileName,
                        isChichewa = isChichewa
                    )

                    val workDir = File(appContext.cacheDir, "batch_work_${targetItem.id}").apply {
                        if (exists()) deleteRecursively()
                        mkdirs()
                    }

                    val resultOutcome = runCatching {
                        val inputFile = File(targetItem.cachedFilePath)
                        SmaliToJavaEngine.convertFile(
                            inputFile = inputFile,
                            workDir = workDir,
                            deobfuscate = deobfuscate,
                            isChichewa = isChichewa
                        ).copy(sourceName = targetItem.fileName)
                    }

                    runCatching { workDir.deleteRecursively() }

                    resultOutcome.fold(
                        onSuccess = { conversionResult ->
                            val totalFindings = conversionResult.classes.sumOf { it.findings.size }
                            runCatching {
                                prefsRepo.addRecentRecord(
                                    RecentFileRecord(
                                        id = "${targetItem.fileName}_${System.currentTimeMillis()}",
                                        name = targetItem.fileName,
                                        format = conversionResult.sourceFormat,
                                        classCount = conversionResult.classes.size,
                                        findingsCount = totalFindings,
                                        timestampMs = System.currentTimeMillis(),
                                        cachedPath = targetItem.cachedFilePath
                                    )
                                )
                            }

                            _state.update { stateNow ->
                                val updated = stateNow.items.map { item ->
                                    if (item.id == targetItem.id) {
                                        item.copy(
                                            status = BatchItemStatus.COMPLETED,
                                            result = conversionResult,
                                            durationMs = conversionResult.durationMs
                                        )
                                    } else {
                                        item
                                    }
                                }
                                recomputeState(updated, isRunning = true, bannerVisible = false)
                            }
                        },
                        onFailure = { error ->
                            _state.update { stateNow ->
                                val updated = stateNow.items.map { item ->
                                    if (item.id == targetItem.id) {
                                        item.copy(
                                            status = BatchItemStatus.FAILED,
                                            errorMessage = error.message ?: error.javaClass.simpleName
                                        )
                                    } else {
                                        item
                                    }
                                }
                                recomputeState(updated, isRunning = true, bannerVisible = false)
                            }
                        }
                    )
                }
            }
        }
    }

    fun dismissBanner() {
        _state.update { it.copy(batchReadyBannerVisible = false) }
    }

    fun removeItem(itemId: String) {
        _state.update { stateNow ->
            val updated = stateNow.items.filterNot { it.id == itemId }
            recomputeState(
                items = updated,
                isRunning = stateNow.isRunning && updated.any {
                    it.status == BatchItemStatus.QUEUED || it.status == BatchItemStatus.PROCESSING
                },
                bannerVisible = updated.isNotEmpty() && stateNow.batchReadyBannerVisible
            )
        }
    }

    fun clearCompletedOrAll() {
        _state.update { stateNow ->
            if (stateNow.isRunning) {
                val activeOnly = stateNow.items.filter {
                    it.status == BatchItemStatus.QUEUED || it.status == BatchItemStatus.PROCESSING
                }
                recomputeState(activeOnly, isRunning = activeOnly.isNotEmpty(), bannerVisible = false)
            } else {
                BatchQueueState()
            }
        }
    }

    internal fun nextQueuedIndex(items: List<BatchQueueItem>): Int {
        return items.indexOfFirst { it.status == BatchItemStatus.QUEUED }
    }

    internal fun recomputeState(
        items: List<BatchQueueItem>,
        isRunning: Boolean,
        bannerVisible: Boolean
    ): BatchQueueState {
        val completed = items.count { it.status == BatchItemStatus.COMPLETED }
        val failed = items.count { it.status == BatchItemStatus.FAILED }
        return BatchQueueState(
            items = items,
            isRunning = isRunning,
            completedCount = completed,
            failedCount = failed,
            totalCount = items.size,
            batchReadyBannerVisible = bannerVisible
        )
    }

    internal fun buildCombinedBatchResult(
        items: List<BatchQueueItem>,
        deobfuscate: Boolean,
        isChichewa: Boolean
    ): ConversionResult? {
        val completedItems = items.filter { it.status == BatchItemStatus.COMPLETED && it.result != null }
        if (completedItems.isEmpty()) return null

        val combinedClasses = mutableListOf<DecompiledClassItem>()
        val combinedWarnings = mutableListOf<String>()
        var totalDuration = 0L

        completedItems.forEachIndexed { batchIdx, item ->
            val res = item.result!!
            totalDuration += res.durationMs
            res.warnings.forEach { w ->
                combinedWarnings.add("${item.fileName}: $w")
            }
            res.classes.forEachIndexed { clsIdx, cls ->
                combinedClasses.add(
                    cls.copy(
                        id = "batch_${batchIdx}_${clsIdx}_${cls.id}",
                        packageName = if (cls.packageName.isBlank()) item.fileName else "${item.fileName} • ${cls.packageName}"
                    )
                )
            }
        }

        val label = if (isChichewa) {
            "Mndandanda (${completedItems.size} Mafayilo)"
        } else {
            "Batch (${completedItems.size} Files)"
        }

        return ConversionResult(
            sourceName = label,
            sourceFormat = SourceFormat.SMALI,
            classes = combinedClasses,
            deobfuscationEnabled = deobfuscate,
            durationMs = totalDuration,
            warnings = combinedWarnings.distinct()
        )
    }
}
