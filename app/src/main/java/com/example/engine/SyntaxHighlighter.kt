package com.example.engine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.CodePaletteDark
import com.example.ui.theme.CodePaletteLight

object SyntaxHighlighter {

    private val javaKeywords = setOf(
        "package", "import", "public", "private", "protected", "class", "interface", "enum",
        "extends", "implements", "static", "final", "abstract", "synchronized", "volatile",
        "transient", "native", "void", "boolean", "byte", "short", "int", "long", "float",
        "double", "char", "if", "else", "for", "while", "do", "switch", "case", "default",
        "break", "continue", "return", "try", "catch", "finally", "throw", "throws", "new",
        "this", "super", "instanceof", "true", "false", "null", "var"
    )

    private val javaTokenRegex = Regex(
        """(//[^\n]*|/\*[\s\S]*?\*/)|("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')|(@[A-Za-z_][A-Za-z0-9_]*)|(\b0x[0-9a-fA-F]+[lL]?\b|\b\d+(?:\.\d+)?[lLfFdD]?\b)|(\b[A-Z][A-Z0-9_]{2,}\b)|(\b[A-Z][A-Za-z0-9_]*\b)|(\b[a-z_][a-zA-Z0-9_]*(?=\s*\())|(\b[a-z_][a-zA-Z0-9_]*\b)"""
    )

    private val smaliTokenRegex = Regex(
        """(#[^\n]*)|("(?:\\.|[^"\\])*")|(\.[a-zA-Z0-9_-]+)|(\b[vp]\d+\b)|(L[a-zA-Z0-9_/$]+;)|(\b0x[0-9a-fA-F]+\b|\b-?\d+\b)|(\b(?:invoke|iget|iput|sget|sput|const|return|if|goto|new|check|move|aget|aput)[a-z0-9/-]*\b)"""
    )

    fun highlightJava(
        code: String,
        searchQuery: String = "",
        isDark: Boolean = true
    ): AnnotatedString {
        val commentColor = if (isDark) CodePaletteDark.comment else CodePaletteLight.comment
        val stringColor = if (isDark) CodePaletteDark.string else CodePaletteLight.string
        val annotationColor = if (isDark) CodePaletteDark.annotation else CodePaletteLight.annotation
        val numberColor = if (isDark) CodePaletteDark.number else CodePaletteLight.number
        val constantColor = if (isDark) CodePaletteDark.constant else CodePaletteLight.constant
        val typeColor = if (isDark) CodePaletteDark.type else CodePaletteLight.type
        val methodColor = if (isDark) CodePaletteDark.method else CodePaletteLight.method
        val keywordColor = if (isDark) CodePaletteDark.keyword else CodePaletteLight.keyword
        val highlightBg = if (isDark) CodePaletteDark.highlightMatch else CodePaletteLight.highlightMatch

        return buildAnnotatedString {
            append(code)
            javaTokenRegex.findAll(code).forEach { match ->
                val range = match.range
                when {
                    match.groups[1] != null -> addStyle(
                        SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                        range.first,
                        range.last + 1
                    )
                    match.groups[2] != null -> addStyle(
                        SpanStyle(color = stringColor),
                        range.first,
                        range.last + 1
                    )
                    match.groups[3] != null -> addStyle(
                        SpanStyle(color = annotationColor, fontWeight = FontWeight.Medium),
                        range.first,
                        range.last + 1
                    )
                    match.groups[4] != null -> addStyle(
                        SpanStyle(color = numberColor),
                        range.first,
                        range.last + 1
                    )
                    match.groups[5] != null -> addStyle(
                        SpanStyle(color = constantColor, fontWeight = FontWeight.Medium),
                        range.first,
                        range.last + 1
                    )
                    match.groups[6] != null -> addStyle(
                        SpanStyle(color = typeColor),
                        range.first,
                        range.last + 1
                    )
                    match.groups[7] != null -> {
                        if (match.value in javaKeywords) {
                            addStyle(
                                SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold),
                                range.first,
                                range.last + 1
                            )
                        } else {
                            addStyle(
                                SpanStyle(color = methodColor),
                                range.first,
                                range.last + 1
                            )
                        }
                    }
                    match.groups[8] != null && match.value in javaKeywords -> {
                        addStyle(
                            SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold),
                            range.first,
                            range.last + 1
                        )
                    }
                }
            }
            applySearchHighlights(code, searchQuery, highlightBg)
        }
    }

    fun highlightSmali(
        code: String,
        searchQuery: String = "",
        isDark: Boolean = true
    ): AnnotatedString {
        val commentColor = if (isDark) CodePaletteDark.comment else CodePaletteLight.comment
        val stringColor = if (isDark) CodePaletteDark.string else CodePaletteLight.string
        val directiveColor = if (isDark) CodePaletteDark.annotation else CodePaletteLight.annotation
        val registerColor = if (isDark) CodePaletteDark.register else CodePaletteLight.register
        val typeColor = if (isDark) CodePaletteDark.type else CodePaletteLight.type
        val numberColor = if (isDark) CodePaletteDark.number else CodePaletteLight.number
        val opcodeColor = if (isDark) CodePaletteDark.keyword else CodePaletteLight.keyword
        val highlightBg = if (isDark) CodePaletteDark.highlightMatch else CodePaletteLight.highlightMatch

        return buildAnnotatedString {
            append(code)
            smaliTokenRegex.findAll(code).forEach { match ->
                val range = match.range
                when {
                    match.groups[1] != null -> addStyle(
                        SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                        range.first,
                        range.last + 1
                    )
                    match.groups[2] != null -> addStyle(
                        SpanStyle(color = stringColor),
                        range.first,
                        range.last + 1
                    )
                    match.groups[3] != null -> addStyle(
                        SpanStyle(color = directiveColor, fontWeight = FontWeight.SemiBold),
                        range.first,
                        range.last + 1
                    )
                    match.groups[4] != null -> addStyle(
                        SpanStyle(color = registerColor, fontWeight = FontWeight.Medium),
                        range.first,
                        range.last + 1
                    )
                    match.groups[5] != null -> addStyle(
                        SpanStyle(color = typeColor),
                        range.first,
                        range.last + 1
                    )
                    match.groups[6] != null -> addStyle(
                        SpanStyle(color = numberColor),
                        range.first,
                        range.last + 1
                    )
                    match.groups[7] != null -> addStyle(
                        SpanStyle(color = opcodeColor),
                        range.first,
                        range.last + 1
                    )
                }
            }
            applySearchHighlights(code, searchQuery, highlightBg)
        }
    }

    private fun AnnotatedString.Builder.applySearchHighlights(
        code: String,
        query: String,
        highlightBg: Color
    ) {
        if (query.isBlank()) return
        var startIndex = 0
        while (true) {
            val found = code.indexOf(query, startIndex = startIndex, ignoreCase = true)
            if (found < 0) break
            addStyle(SpanStyle(background = highlightBg), found, found + query.length)
            startIndex = found + query.length
        }
    }
}
