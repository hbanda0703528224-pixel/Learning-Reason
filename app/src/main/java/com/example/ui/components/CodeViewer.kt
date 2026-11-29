package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SyntaxHighlighter
import com.example.ui.theme.CodePaletteDark
import com.example.ui.theme.CodePaletteLight
import com.example.ui.theme.JetBrainsMonoFontFamily

data class CodeSearchMatch(
    val startOffset: Int,
    val endOffset: Int,
    val lineNumber: Int
)

object CodeSearchHelper {
    fun findMatches(code: String, query: String): List<CodeSearchMatch> {
        if (query.isBlank() || code.isEmpty()) return emptyList()
        val matches = mutableListOf<CodeSearchMatch>()
        var idx = 0
        while (true) {
            val found = code.indexOf(query, idx, ignoreCase = true)
            if (found < 0) break
            val lineNum = code.substring(0, found).count { it == '\n' } + 1
            matches.add(
                CodeSearchMatch(
                    startOffset = found,
                    endOffset = found + query.length,
                    lineNumber = lineNum
                )
            )
            idx = found + query.length.coerceAtLeast(1)
        }
        return matches
    }
}

@Composable
fun CodeViewer(
    code: String,
    isJava: Boolean,
    fontSizeSp: Float,
    searchQuery: String,
    wrapLines: Boolean = false,
    prevMatchDesc: String = "Previous match",
    nextMatchDesc: String = "Next match",
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val codeBg = if (isDark) CodePaletteDark.background else CodePaletteLight.background
    val gutterBg = if (isDark) CodePaletteDark.gutterBg else CodePaletteLight.gutterBg
    val lineNumColor = if (isDark) CodePaletteDark.lineNumber else CodePaletteLight.lineNumber
    val plainColor = if (isDark) CodePaletteDark.plain else CodePaletteLight.plain
    val activeMatchBg = if (isDark) Color(0x9922D3EE) else Color(0x990891B2)

    val matches = remember(code, searchQuery) {
        CodeSearchHelper.findMatches(code, searchQuery)
    }
    var activeMatchIndex by remember(code, searchQuery) { mutableIntStateOf(0) }
    val safeMatchIndex = if (matches.isEmpty()) 0 else activeMatchIndex.coerceIn(0, matches.lastIndex)

    val baseHighlighted = remember(code, isJava, searchQuery, isDark) {
        if (isJava) {
            SyntaxHighlighter.highlightJava(code, searchQuery, isDark)
        } else {
            SyntaxHighlighter.highlightSmali(code, searchQuery, isDark)
        }
    }

    val finalAnnotated = remember(baseHighlighted, matches, safeMatchIndex, activeMatchBg) {
        if (matches.isEmpty()) {
            baseHighlighted
        } else {
            val active = matches[safeMatchIndex]
            buildAnnotatedString {
                append(baseHighlighted)
                addStyle(
                    SpanStyle(background = activeMatchBg, fontWeight = FontWeight.Bold),
                    active.startOffset,
                    active.endOffset
                )
            }
        }
    }

    val lineCount = remember(code) { code.count { it == '\n' } + 1 }
    val lineNumbersText = remember(lineCount) {
        (1..lineCount).joinToString("\n")
    }

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val lineHeightSp = (fontSizeSp * 1.48f).sp

    LaunchedEffect(matches, safeMatchIndex, lineCount) {
        if (matches.isNotEmpty() && lineCount > 1 && verticalScroll.maxValue > 0) {
            val targetLine = matches[safeMatchIndex].lineNumber
            val fraction = ((targetLine - 2).coerceAtLeast(0)).toFloat() / lineCount.toFloat()
            val targetPx = (verticalScroll.maxValue * fraction).toInt().coerceIn(0, verticalScroll.maxValue)
            verticalScroll.animateScrollTo(targetPx)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(codeBg)
            .testTag("code_viewer_root")
    ) {
        if (searchQuery.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusText = if (matches.isEmpty()) {
                        "0 matches"
                    } else {
                        "${safeMatchIndex + 1} / ${matches.size} (L${matches[safeMatchIndex].lineNumber})"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (matches.isEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("search_match_counter")
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (matches.isNotEmpty()) {
                                    activeMatchIndex = if (safeMatchIndex <= 0) matches.lastIndex else safeMatchIndex - 1
                                }
                            },
                            enabled = matches.isNotEmpty(),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("search_prev_match_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = prevMatchDesc,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (matches.isNotEmpty()) {
                                    activeMatchIndex = (safeMatchIndex + 1) % matches.size
                                }
                            },
                            enabled = matches.isNotEmpty(),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("search_next_match_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = nextMatchDesc,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                if (!wrapLines) {
                    Box(
                        modifier = Modifier
                            .background(gutterBg)
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = lineNumbersText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp,
                            color = lineNumColor,
                            textAlign = TextAlign.End
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                }

                val codeBoxModifier = if (wrapLines) {
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                } else {
                    Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScroll)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                }

                Box(modifier = codeBoxModifier) {
                    SelectionContainer {
                        Text(
                            text = finalAnnotated,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp,
                            color = plainColor,
                            softWrap = wrapLines,
                            modifier = Modifier.testTag(if (isJava) "java_code_text" else "smali_code_text")
                        )
                    }
                }
            }
        }
    }
}
