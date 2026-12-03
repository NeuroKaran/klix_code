package com.klix.code.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.klix.code.editor.LanguageRegistry
import com.klix.code.editor.SyntaxTokenType
import com.klix.code.editor.SyntaxTokenizer

/**
 * Renders syntax-highlighted Compose [AnnotatedString]s for code blocks in chat,
 * challenge cards, and code previews using [SyntaxTokenizer] and [EditorSetup].
 */
object CodeSyntaxHighlighter {

    fun highlight(
        code: String,
        languageOrExtension: String,
        isDark: Boolean
    ): AnnotatedString {
        if (code.isEmpty()) return AnnotatedString("")

        val spec = LanguageRegistry.forLanguageName(languageOrExtension)
        val tokenizedLines = SyntaxTokenizer.tokenize(code, spec)
        val rawLines = code.split('\n')

        return buildAnnotatedString {
            for (lineIdx in rawLines.indices) {
                val line = rawLines[lineIdx]
                val tokens = tokenizedLines.getOrNull(lineIdx)?.tokens.orEmpty()
                var cursor = 0

                for (token in tokens) {
                    val start = token.start.coerceIn(cursor, line.length)
                    val end = token.end.coerceIn(start, line.length)
                    if (start > cursor) {
                        append(line.substring(cursor, start))
                    }
                    if (end > start) {
                        val color = EditorSetup.composeColorFor(token.type, isDark)
                        val fontWeight = when (token.type) {
                            SyntaxTokenType.KEYWORD,
                            SyntaxTokenType.CONSTANT,
                            SyntaxTokenType.TAG -> FontWeight.SemiBold
                            else -> null
                        }
                        val fontStyle = if (token.type == SyntaxTokenType.COMMENT) FontStyle.Italic else null
                        withStyle(
                            SpanStyle(
                                color = color,
                                fontWeight = fontWeight,
                                fontStyle = fontStyle
                            )
                        ) {
                            append(line.substring(start, end))
                        }
                    }
                    cursor = end
                }

                if (cursor < line.length) {
                    append(line.substring(cursor))
                }
                if (lineIdx < rawLines.lastIndex) {
                    append('\n')
                }
            }
        }
    }
}

