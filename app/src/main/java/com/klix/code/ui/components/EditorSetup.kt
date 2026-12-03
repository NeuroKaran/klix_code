package com.klix.code.ui.components

import androidx.compose.ui.graphics.Color
import com.klix.code.editor.SyntaxTokenType
import io.github.rosemoe.sora.lang.styling.TextStyle
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import io.github.rosemoe.sora.widget.schemes.SchemeDarcula
import io.github.rosemoe.sora.widget.schemes.SchemeGitHub

object EditorSetup {

    // Custom Sora color IDs (< 524287, above EditorColorScheme built-in range)
    const val COLOR_STRING = 1001
    const val COLOR_NUMBER = 1002
    const val COLOR_TYPE = 1003
    const val COLOR_CONSTANT = 1004
    const val COLOR_PUNCTUATION = 1005
    const val COLOR_VARIABLE = 1006

    fun createColorScheme(isDark: Boolean = false): EditorColorScheme {
        if (!isDark) {
            val scheme = SchemeGitHub()
            // Editor Chrome
            scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, android.graphics.Color.parseColor("#FFFFFF"))
            scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, android.graphics.Color.parseColor("#F8FAFC"))
            scheme.setColor(EditorColorScheme.LINE_NUMBER, android.graphics.Color.parseColor("#64748B"))
            scheme.setColor(EditorColorScheme.LINE_NUMBER_CURRENT, android.graphics.Color.parseColor("#0969DA"))
            scheme.setColor(EditorColorScheme.LINE_DIVIDER, android.graphics.Color.parseColor("#E2E8F0"))
            scheme.setColor(EditorColorScheme.CURRENT_LINE, android.graphics.Color.parseColor("#F1F5F9"))
            scheme.setColor(EditorColorScheme.SELECTION_INSERT, android.graphics.Color.parseColor("#0969DA"))
            scheme.setColor(EditorColorScheme.SELECTION_HANDLE, android.graphics.Color.parseColor("#0969DA"))
            scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, android.graphics.Color.parseColor("#BFDBFE"))
            scheme.setColor(EditorColorScheme.TEXT_NORMAL, android.graphics.Color.parseColor("#1F2328"))

            // Indent guides & matching delimiters
            scheme.setColor(EditorColorScheme.BLOCK_LINE, android.graphics.Color.parseColor("#CBD5E1"))
            scheme.setColor(EditorColorScheme.BLOCK_LINE_CURRENT, android.graphics.Color.parseColor("#64748B"))
            scheme.setColor(EditorColorScheme.SIDE_BLOCK_LINE, android.graphics.Color.parseColor("#CBD5E1"))
            scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_BACKGROUND, android.graphics.Color.parseColor("#DBEAFE"))
            scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_FOREGROUND, android.graphics.Color.parseColor("#0969DA"))
            scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_UNDERLINE, android.graphics.Color.parseColor("#0969DA"))

            // Syntax Highlighting (Light - GitHub Light inspired)
            scheme.setColor(EditorColorScheme.KEYWORD, android.graphics.Color.parseColor("#CF222E"))
            scheme.setColor(EditorColorScheme.COMMENT, android.graphics.Color.parseColor("#6E7781"))
            scheme.setColor(EditorColorScheme.OPERATOR, android.graphics.Color.parseColor("#0550AE"))
            scheme.setColor(EditorColorScheme.FUNCTION_NAME, android.graphics.Color.parseColor("#8250DF"))
            scheme.setColor(EditorColorScheme.ANNOTATION, android.graphics.Color.parseColor("#953800"))
            scheme.setColor(EditorColorScheme.HTML_TAG, android.graphics.Color.parseColor("#116329"))
            scheme.setColor(EditorColorScheme.ATTRIBUTE_NAME, android.graphics.Color.parseColor("#0550AE"))
            scheme.setColor(EditorColorScheme.ATTRIBUTE_VALUE, android.graphics.Color.parseColor("#0A3069"))
            scheme.setColor(EditorColorScheme.LITERAL, android.graphics.Color.parseColor("#0A3069"))
            scheme.setColor(EditorColorScheme.IDENTIFIER_NAME, android.graphics.Color.parseColor("#953800"))
            scheme.setColor(EditorColorScheme.IDENTIFIER_VAR, android.graphics.Color.parseColor("#0550AE"))

            scheme.setColor(COLOR_STRING, android.graphics.Color.parseColor("#0A3069"))
            scheme.setColor(COLOR_NUMBER, android.graphics.Color.parseColor("#0550AE"))
            scheme.setColor(COLOR_TYPE, android.graphics.Color.parseColor("#953800"))
            scheme.setColor(COLOR_CONSTANT, android.graphics.Color.parseColor("#0550AE"))
            scheme.setColor(COLOR_PUNCTUATION, android.graphics.Color.parseColor("#475569"))
            scheme.setColor(COLOR_VARIABLE, android.graphics.Color.parseColor("#953800"))
            return scheme
        }

        val scheme = SchemeDarcula()
        // Editor Chrome
        scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, android.graphics.Color.parseColor("#14161B"))
        scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, android.graphics.Color.parseColor("#181B23"))
        scheme.setColor(EditorColorScheme.LINE_NUMBER, android.graphics.Color.parseColor("#64748B"))
        scheme.setColor(EditorColorScheme.LINE_NUMBER_CURRENT, android.graphics.Color.parseColor("#60A5FA"))
        scheme.setColor(EditorColorScheme.LINE_DIVIDER, android.graphics.Color.parseColor("#2E364F"))
        scheme.setColor(EditorColorScheme.CURRENT_LINE, android.graphics.Color.parseColor("#1E232B"))
        scheme.setColor(EditorColorScheme.SELECTION_INSERT, android.graphics.Color.parseColor("#3B82F6"))
        scheme.setColor(EditorColorScheme.SELECTION_HANDLE, android.graphics.Color.parseColor("#3B82F6"))
        scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, android.graphics.Color.parseColor("#264F78"))
        scheme.setColor(EditorColorScheme.TEXT_NORMAL, android.graphics.Color.parseColor("#F8FAFC"))

        // Indent guides & matching delimiters
        scheme.setColor(EditorColorScheme.BLOCK_LINE, android.graphics.Color.parseColor("#2E364F"))
        scheme.setColor(EditorColorScheme.BLOCK_LINE_CURRENT, android.graphics.Color.parseColor("#64748B"))
        scheme.setColor(EditorColorScheme.SIDE_BLOCK_LINE, android.graphics.Color.parseColor("#2E364F"))
        scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_BACKGROUND, android.graphics.Color.parseColor("#264F78"))
        scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_FOREGROUND, android.graphics.Color.parseColor("#93C5FD"))
        scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_UNDERLINE, android.graphics.Color.parseColor("#60A5FA"))

        // Syntax Highlighting (Dark - Klix Obsidian inspired)
        scheme.setColor(EditorColorScheme.KEYWORD, android.graphics.Color.parseColor("#FF7B72"))
        scheme.setColor(EditorColorScheme.COMMENT, android.graphics.Color.parseColor("#8B949E"))
        scheme.setColor(EditorColorScheme.OPERATOR, android.graphics.Color.parseColor("#79C0FF"))
        scheme.setColor(EditorColorScheme.FUNCTION_NAME, android.graphics.Color.parseColor("#D2A8FF"))
        scheme.setColor(EditorColorScheme.ANNOTATION, android.graphics.Color.parseColor("#FFA657"))
        scheme.setColor(EditorColorScheme.HTML_TAG, android.graphics.Color.parseColor("#7EE787"))
        scheme.setColor(EditorColorScheme.ATTRIBUTE_NAME, android.graphics.Color.parseColor("#79C0FF"))
        scheme.setColor(EditorColorScheme.ATTRIBUTE_VALUE, android.graphics.Color.parseColor("#A5D6FF"))
        scheme.setColor(EditorColorScheme.LITERAL, android.graphics.Color.parseColor("#A5D6FF"))
        scheme.setColor(EditorColorScheme.IDENTIFIER_NAME, android.graphics.Color.parseColor("#FFA657"))
        scheme.setColor(EditorColorScheme.IDENTIFIER_VAR, android.graphics.Color.parseColor("#79C0FF"))

        scheme.setColor(COLOR_STRING, android.graphics.Color.parseColor("#A5D6FF"))
        scheme.setColor(COLOR_NUMBER, android.graphics.Color.parseColor("#79C0FF"))
        scheme.setColor(COLOR_TYPE, android.graphics.Color.parseColor("#FFA657"))
        scheme.setColor(COLOR_CONSTANT, android.graphics.Color.parseColor("#D4FF32"))
        scheme.setColor(COLOR_PUNCTUATION, android.graphics.Color.parseColor("#94A3B8"))
        scheme.setColor(COLOR_VARIABLE, android.graphics.Color.parseColor("#FFA657"))
        return scheme
    }

    /**
     * Maps [SyntaxTokenType] to Sora's packed [TextStyle] long value.
     */
    fun soraStyleFor(type: SyntaxTokenType): Long = when (type) {
        SyntaxTokenType.NORMAL -> TextStyle.makeStyle(EditorColorScheme.TEXT_NORMAL)
        SyntaxTokenType.KEYWORD -> TextStyle.makeStyle(EditorColorScheme.KEYWORD, 0, true, false, false)
        SyntaxTokenType.TYPE -> TextStyle.makeStyle(COLOR_TYPE)
        SyntaxTokenType.CONSTANT -> TextStyle.makeStyle(COLOR_CONSTANT, 0, true, false, false)
        SyntaxTokenType.FUNCTION -> TextStyle.makeStyle(EditorColorScheme.FUNCTION_NAME)
        SyntaxTokenType.STRING -> TextStyle.makeStyle(COLOR_STRING)
        SyntaxTokenType.NUMBER -> TextStyle.makeStyle(COLOR_NUMBER)
        SyntaxTokenType.COMMENT -> TextStyle.makeStyle(EditorColorScheme.COMMENT, 0, false, true, false)
        SyntaxTokenType.OPERATOR -> TextStyle.makeStyle(EditorColorScheme.OPERATOR)
        SyntaxTokenType.PUNCTUATION -> TextStyle.makeStyle(COLOR_PUNCTUATION)
        SyntaxTokenType.ANNOTATION -> TextStyle.makeStyle(EditorColorScheme.ANNOTATION)
        SyntaxTokenType.TAG -> TextStyle.makeStyle(EditorColorScheme.HTML_TAG, 0, true, false, false)
        SyntaxTokenType.ATTRIBUTE -> TextStyle.makeStyle(EditorColorScheme.ATTRIBUTE_NAME)
        SyntaxTokenType.VARIABLE -> TextStyle.makeStyle(COLOR_VARIABLE)
    }

    /**
     * Compose [Color] palette matching the Sora color scheme for Markdown and preview snippets.
     */
    fun composeColorFor(type: SyntaxTokenType, isDark: Boolean): Color = if (isDark) {
        when (type) {
            SyntaxTokenType.NORMAL -> Color(0xFFF8FAFC)
            SyntaxTokenType.KEYWORD -> Color(0xFFFF7B72)
            SyntaxTokenType.TYPE -> Color(0xFFFFA657)
            SyntaxTokenType.CONSTANT -> Color(0xFFD4FF32)
            SyntaxTokenType.FUNCTION -> Color(0xFFD2A8FF)
            SyntaxTokenType.STRING -> Color(0xFFA5D6FF)
            SyntaxTokenType.NUMBER -> Color(0xFF79C0FF)
            SyntaxTokenType.COMMENT -> Color(0xFF8B949E)
            SyntaxTokenType.OPERATOR -> Color(0xFF79C0FF)
            SyntaxTokenType.PUNCTUATION -> Color(0xFF94A3B8)
            SyntaxTokenType.ANNOTATION -> Color(0xFFFFA657)
            SyntaxTokenType.TAG -> Color(0xFF7EE787)
            SyntaxTokenType.ATTRIBUTE -> Color(0xFF79C0FF)
            SyntaxTokenType.VARIABLE -> Color(0xFFFFA657)
        }
    } else {
        when (type) {
            SyntaxTokenType.NORMAL -> Color(0xFF1F2328)
            SyntaxTokenType.KEYWORD -> Color(0xFFCF222E)
            SyntaxTokenType.TYPE -> Color(0xFF953800)
            SyntaxTokenType.CONSTANT -> Color(0xFF0550AE)
            SyntaxTokenType.FUNCTION -> Color(0xFF8250DF)
            SyntaxTokenType.STRING -> Color(0xFF0A3069)
            SyntaxTokenType.NUMBER -> Color(0xFF0550AE)
            SyntaxTokenType.COMMENT -> Color(0xFF6E7781)
            SyntaxTokenType.OPERATOR -> Color(0xFF0550AE)
            SyntaxTokenType.PUNCTUATION -> Color(0xFF475569)
            SyntaxTokenType.ANNOTATION -> Color(0xFF953800)
            SyntaxTokenType.TAG -> Color(0xFF116329)
            SyntaxTokenType.ATTRIBUTE -> Color(0xFF0550AE)
            SyntaxTokenType.VARIABLE -> Color(0xFF953800)
        }
    }
}
