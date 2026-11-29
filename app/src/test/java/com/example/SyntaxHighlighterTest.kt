package com.example

import com.example.engine.SyntaxHighlighter
import com.example.ui.theme.CodePaletteDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxHighlighterTest {

    @Test
    fun `highlightJava applies distinct spans for keywords, strings, comments, annotations, numbers, and methods`() {
        val sampleJava = """
            // Check token
            @Override
            public boolean verify(String input) {
                int count = 0x10;
                return input.startsWith("Learning");
            }
        """.trimIndent()

        val annotated = SyntaxHighlighter.highlightJava(sampleJava, searchQuery = "verify", isDark = true)
        assertEquals(sampleJava, annotated.text)

        val styles = annotated.spanStyles
        assertTrue(styles.any { it.item.color == CodePaletteDark.comment })
        assertTrue(styles.any { it.item.color == CodePaletteDark.annotation })
        assertTrue(styles.any { it.item.color == CodePaletteDark.keyword })
        assertTrue(styles.any { it.item.color == CodePaletteDark.string })
        assertTrue(styles.any { it.item.color == CodePaletteDark.number })
        assertTrue(styles.any { it.item.color == CodePaletteDark.method })
        assertTrue(styles.any { it.item.background == CodePaletteDark.highlightMatch })
    }

    @Test
    fun `highlightSmali applies distinct spans for directives, registers, opcodes, and types`() {
        val sampleSmali = """
            # Sample method
            .method public static test()V
                .locals 1
                const-string v0, "Hello"
                return-void
            .end method
        """.trimIndent()

        val annotated = SyntaxHighlighter.highlightSmali(sampleSmali, searchQuery = "Hello", isDark = true)
        assertEquals(sampleSmali, annotated.text)

        val styles = annotated.spanStyles
        assertTrue(styles.any { it.item.color == CodePaletteDark.comment })
        assertTrue(styles.any { it.item.color == CodePaletteDark.annotation })
        assertTrue(styles.any { it.item.color == CodePaletteDark.register })
        assertTrue(styles.any { it.item.color == CodePaletteDark.string })
        assertTrue(styles.any { it.item.color == CodePaletteDark.keyword })
        assertTrue(styles.any { it.item.background == CodePaletteDark.highlightMatch })
    }
}
