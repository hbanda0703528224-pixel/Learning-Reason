package com.example

import com.example.data.StudySamples
import com.example.engine.SmaliToJavaEngine
import com.example.model.HiddenFindingCategory
import com.example.ui.components.CodeSearchHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SmaliToJavaEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `all code samples library items assemble to dex and decompile to valid Java`() {
        for (item in StudySamples.libraryItems) {
            val sample = item.sample
            val workDir = tempFolder.newFolder("work_${sample.id}")
            val result = SmaliToJavaEngine.convertRawSmaliText(
                snippetName = sample.fileName,
                smaliText = sample.smaliContent,
                workDir = workDir,
                deobfuscate = true,
                isChichewa = false
            )
            assertTrue("Expected at least 1 class for ${sample.id}", result.classes.isNotEmpty())
            val cls = result.classes.first()
            assertTrue("Expected Java class body for ${sample.id}", cls.javaCode.contains("class "))
        }
    }

    @Test
    fun `obfuscated sample decodes Base64 string and extracts URL`() {
        val sample = StudySamples.samples.first { it.id == "sample_obfuscated" }
        val workDir = tempFolder.newFolder("work_obf")
        val result = SmaliToJavaEngine.convertRawSmaliText(
            snippetName = sample.fileName,
            smaliText = sample.smaliContent,
            workDir = workDir,
            deobfuscate = true,
            isChichewa = true
        )
        val cls = result.classes.first()
        assertTrue(cls.findings.any { it.category == HiddenFindingCategory.ENCODED_STRING && it.decodedPreview == "LearningReason-2026" })
        assertTrue(cls.findings.any { it.category == HiddenFindingCategory.NETWORK_ENDPOINT })
        assertFalse(cls.opcodes.isEmpty())
    }

    @Test
    fun `partial smali snippet without class header wraps and converts cleanly`() {
        val snippet = """
            .method public static greet(Ljava/lang/String;)Ljava/lang/String;
                .locals 2
                new-instance v0, Ljava/lang/StringBuilder;
                invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
                const-string v1, "Moni "
                invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
                move-result-object v0
                return-object v0
            .end method
        """.trimIndent()

        val workDir = tempFolder.newFolder("work_snippet")
        val result = SmaliToJavaEngine.convertRawSmaliText(
            snippetName = "Greet.smali",
            smaliText = snippet,
            workDir = workDir,
            deobfuscate = true,
            isChichewa = true
        )
        val cls = result.classes.first()
        assertTrue(cls.javaCode.contains("Moni "))
        assertTrue(result.warnings.isNotEmpty())
    }

    @Test
    fun `code search helper locates methods and variables with accurate line numbers`() {
        val smali = """
            .class public Lcom/study/Demo;
            .method public checkToken(Ljava/lang/String;)Z
                .locals 1
                const-string v0, "checkToken"
                return v0
            .end method
        """.trimIndent()

        val matches = CodeSearchHelper.findMatches(smali, "checkToken")
        assertEquals(2, matches.size)
        assertEquals(2, matches[0].lineNumber)
        assertEquals(4, matches[1].lineNumber)
    }
}
