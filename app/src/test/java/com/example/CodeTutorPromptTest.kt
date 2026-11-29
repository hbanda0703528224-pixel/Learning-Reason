package com.example

import com.example.ai.AiTutorFocus
import com.example.ai.CodeTutorRepository
import com.example.model.AppLanguage
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeTutorPromptTest {

    private val sampleJava = """
        public class DemoHelper {
            public int compute(int x) {
                return x + 10;
            }
        }
    """.trimIndent()

    private val sampleSmali = """
        .class public LDemoHelper;
        .super Ljava/lang/Object;
        .method public compute(I)I
            .registers 3
            add-int/lit8 v0, p1, 0xa
            return v0
        .end method
    """.trimIndent()

    @Test
    fun buildTutorPrompt_includesJavaAndSmaliForChichewaExecutionFlow() {
        val prompt = CodeTutorRepository.buildTutorPrompt(
            className = "DemoHelper",
            javaCode = sampleJava,
            smaliCode = sampleSmali,
            focus = AiTutorFocus.EXECUTION_FLOW,
            customQuestion = "",
            language = AppLanguage.CHICHEWA
        )

        assertTrue(prompt.contains("DemoHelper"))
        assertTrue(prompt.contains("Chichewa"))
        assertTrue(prompt.contains("execution flow"))
        assertTrue(prompt.contains("return x + 10;"))
        assertTrue(prompt.contains("add-int/lit8 v0, p1, 0xa"))
    }

    @Test
    fun buildTutorPrompt_supportsComponentInteractionsInEnglish() {
        val prompt = CodeTutorRepository.buildTutorPrompt(
            className = "DemoHelper",
            javaCode = sampleJava,
            smaliCode = sampleSmali,
            focus = AiTutorFocus.COMPONENT_INTERACTIONS,
            customQuestion = "",
            language = AppLanguage.ENGLISH
        )

        assertTrue(prompt.contains("educational English"))
        assertTrue(prompt.contains("connect and interact"))
        assertTrue(prompt.contains("DECOMPILED JAVA"))
        assertTrue(prompt.contains("SMALI BYTECODE"))
    }

    @Test
    fun buildTutorPrompt_usesCustomQuestionWhenSelected() {
        val question = "Why does register p1 hold the first integer argument?"
        val prompt = CodeTutorRepository.buildTutorPrompt(
            className = "DemoHelper",
            javaCode = sampleJava,
            smaliCode = sampleSmali,
            focus = AiTutorFocus.CUSTOM_QUESTION,
            customQuestion = question,
            language = AppLanguage.ENGLISH
        )

        assertTrue(prompt.contains(question))
    }

    @Test
    fun buildTutorPrompt_preservesFullCodeWithoutTruncationAndHiding() {
        val longCode = "A".repeat(9000)
        val prompt = CodeTutorRepository.buildTutorPrompt(
            className = "LargeClass",
            javaCode = longCode,
            smaliCode = longCode,
            focus = AiTutorFocus.SMALI_TO_JAVA_MAP,
            customQuestion = "",
            language = AppLanguage.CHICHEWA
        )

        assertTrue(prompt.contains("A".repeat(9000)))
        assertTrue(prompt.contains("MUSABISE kanthu kalikonse"))
        assertTrue(prompt.contains("LargeClass"))
    }

    @Test
    fun selectModelChain_prioritizesUltraFastLiteModelWithFlashFallback() {
        val chain = CodeTutorRepository.selectModelChain()
        assertEquals(
            listOf("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-3.5-flash-lite"),
            chain
        )
    }

    @Test
    fun isRetryableModelDemandError_detectsHighDemandAndIgnoresAuthErrors() {
        assertTrue(
            CodeTutorRepository.isRetryableModelDemandError(
                IllegalStateException("This model is currently experiencing high demand. Spikes in demand are usually temporary.")
            )
        )
        assertTrue(
            CodeTutorRepository.isRetryableModelDemandError(
                RuntimeException("HTTP 503 Service Unavailable")
            )
        )
        assertFalse(
            CodeTutorRepository.isRetryableModelDemandError(
                SecurityException("HTTP 403 App Check token rejected")
            )
        )
        var timeoutCaught = false
        try {
            runBlocking {
                withTimeout(1L) {
                    kotlinx.coroutines.delay(50L)
                }
            }
        } catch (t: Throwable) {
            timeoutCaught = CodeTutorRepository.isRetryableModelDemandError(t)
        }
        assertTrue(timeoutCaught)
    }

    @Test
    fun lessonCache_storesAndRetrievesByKey() {
        CodeTutorRepository.clearCache()
        val key = CodeTutorRepository.buildCacheKey(
            className = "DemoHelper",
            javaCode = sampleJava,
            smaliCode = sampleSmali,
            focus = AiTutorFocus.EXECUTION_FLOW,
            customQuestion = "",
            language = AppLanguage.CHICHEWA
        )
        assertNull(CodeTutorRepository.getCachedLesson(key))
        CodeTutorRepository.cacheLesson(key, "Sitepe 1: Code imayamba...")
        assertEquals("Sitepe 1: Code imayamba...", CodeTutorRepository.getCachedLesson(key))
    }
}
