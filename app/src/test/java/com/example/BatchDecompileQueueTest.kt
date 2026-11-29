package com.example

import com.example.engine.BatchDecompileQueueManager
import com.example.model.BatchItemStatus
import com.example.model.BatchQueueItem
import com.example.model.ConversionResult
import com.example.model.DecompiledClassItem
import com.example.model.SourceFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchDecompileQueueTest {

    private fun fakeClass(name: String): DecompiledClassItem {
        return DecompiledClassItem(
            id = name,
            fullName = "com.example.$name",
            simpleName = name,
            packageName = "com.example",
            obfuscatedAlias = null,
            javaCode = "public class $name {}",
            smaliCode = ".class public Lcom/example/$name;",
            findings = emptyList(),
            opcodes = emptyList(),
            methodCount = 1
        )
    }

    @Test
    fun nextQueuedIndex_findsFirstQueuedItemInFifoOrder() {
        val items = listOf(
            BatchQueueItem("1", "First.smali", "/tmp/1", BatchItemStatus.COMPLETED),
            BatchQueueItem("2", "Second.smali", "/tmp/2", BatchItemStatus.QUEUED),
            BatchQueueItem("3", "Third.smali", "/tmp/3", BatchItemStatus.QUEUED)
        )
        assertEquals(1, BatchDecompileQueueManager.nextQueuedIndex(items))
    }

    @Test
    fun nextQueuedIndex_returnsMinusOneWhenAllProcessed() {
        val items = listOf(
            BatchQueueItem("1", "First.smali", "/tmp/1", BatchItemStatus.COMPLETED),
            BatchQueueItem("2", "Second.smali", "/tmp/2", BatchItemStatus.FAILED)
        )
        assertEquals(-1, BatchDecompileQueueManager.nextQueuedIndex(items))
    }

    @Test
    fun recomputeState_tracksCompletedFailedAndTotalCounts() {
        val items = listOf(
            BatchQueueItem("1", "A.smali", "/tmp/a", BatchItemStatus.COMPLETED),
            BatchQueueItem("2", "B.smali", "/tmp/b", BatchItemStatus.FAILED),
            BatchQueueItem("3", "C.smali", "/tmp/c", BatchItemStatus.QUEUED)
        )
        val state = BatchDecompileQueueManager.recomputeState(items, isRunning = true, bannerVisible = false)
        assertEquals(1, state.completedCount)
        assertEquals(1, state.failedCount)
        assertEquals(3, state.totalCount)
        assertTrue(state.isRunning)
    }

    @Test
    fun buildCombinedBatchResult_mergesCompletedFilesAndSkipsFailedOnes() {
        val items = listOf(
            BatchQueueItem(
                id = "1",
                fileName = "Alpha.smali",
                cachedFilePath = "/tmp/alpha",
                status = BatchItemStatus.COMPLETED,
                result = ConversionResult(
                    sourceName = "Alpha.smali",
                    sourceFormat = SourceFormat.SMALI,
                    classes = listOf(fakeClass("Alpha")),
                    deobfuscationEnabled = true,
                    durationMs = 120L
                )
            ),
            BatchQueueItem(
                id = "2",
                fileName = "Broken.smali",
                cachedFilePath = "/tmp/broken",
                status = BatchItemStatus.FAILED,
                errorMessage = "Syntax error"
            ),
            BatchQueueItem(
                id = "3",
                fileName = "Beta.smali",
                cachedFilePath = "/tmp/beta",
                status = BatchItemStatus.COMPLETED,
                result = ConversionResult(
                    sourceName = "Beta.smali",
                    sourceFormat = SourceFormat.SMALI,
                    classes = listOf(fakeClass("Beta")),
                    deobfuscationEnabled = true,
                    durationMs = 180L
                )
            )
        )

        val combined = BatchDecompileQueueManager.buildCombinedBatchResult(
            items = items,
            deobfuscate = true,
            isChichewa = true
        )
        assertNotNull(combined)
        assertEquals(2, combined!!.classes.size)
        assertEquals("Alpha", combined.classes[0].simpleName)
        assertEquals("Beta", combined.classes[1].simpleName)
        assertEquals(300L, combined.durationMs)
    }

    @Test
    fun buildCombinedBatchResult_returnsNullWhenNothingCompleted() {
        val items = listOf(
            BatchQueueItem("1", "Fail.smali", "/tmp/fail", BatchItemStatus.FAILED, errorMessage = "Bad")
        )
        assertNull(BatchDecompileQueueManager.buildCombinedBatchResult(items, deobfuscate = true, isChichewa = false))
    }
}
