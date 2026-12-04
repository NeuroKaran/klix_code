package com.klix.code.ui.components

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import com.klix.code.editor.LanguageRegistry
import com.klix.code.ui.feedback.KlixFeedbackEvent
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.LocalIsDarkTheme

class EditorController {
    var editor: CodeEditor? = null
        internal set

    fun insertText(text: String) {
        val ed = editor ?: return
        try {
            ed.insertText(text, text.length)
        } catch (_: Exception) {}
    }

    fun indent() {
        val ed = editor ?: return
        try {
            ed.indentOrCommitTab()
        } catch (_: Exception) {}
    }

    fun outdent() {
        val ed = editor ?: return
        try {
            ed.unindentSelection()
        } catch (_: Exception) {}
    }

    fun formatIndentation() {
        val ed = editor ?: return
        try {
            ed.formatCodeAsync()
        } catch (_: Exception) {}
    }

    fun undo() {
        try {
            editor?.undo()
        } catch (_: Exception) {}
    }

    fun redo() {
        try {
            editor?.redo()
        } catch (_: Exception) {}
    }

    fun search(query: String, matchCase: Boolean = false) {
        val ed = editor ?: return
        if (query.isEmpty()) {
            ed.searcher.stopSearch()
        } else {
            ed.searcher.search(query, EditorSearcher.SearchOptions(false, matchCase))
        }
    }

    fun findNext() {
        try {
            editor?.searcher?.gotoNext()
        } catch (_: Exception) {}
    }

    fun findPrevious() {
        try {
            editor?.searcher?.gotoPrevious()
        } catch (_: Exception) {}
    }

    fun replaceCurrent(replacement: String) {
        try {
            editor?.searcher?.replaceCurrentMatch(replacement)
        } catch (_: Exception) {}
    }

    fun replaceAll(replacement: String) {
        try {
            editor?.searcher?.replaceAll(replacement)
        } catch (_: Exception) {}
    }

    fun stopSearch() {
        editor?.searcher?.stopSearch()
    }
}

@Composable
fun rememberEditorController(): EditorController = remember { EditorController() }

@Composable
fun SoraEditorView(
    content: String,
    extension: String,
    isWordWrap: Boolean,
    fontSizeSp: Float,
    onContentChange: (String) -> Unit,
    onCursorChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    controller: EditorController = rememberEditorController()
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()
    var lastKnownText by remember { mutableStateOf(content) }
    var lastExtension by remember { mutableStateOf(extension) }
    var lastIsDark by remember { mutableStateOf(isDark) }
    val suppressTypingFeedback = remember { BooleanArray(1) }

    LaunchedEffect(Unit) {
        TextMateHelper.init(context)
    }

    AndroidView(
        factory = { ctx ->
            CodeEditor(ctx).apply {
                controller.editor = this
                isLineNumberEnabled = true
                setPinLineNumber(true)
                setFirstLineNumberAlwaysVisible(true)
                typefaceText = Typeface.MONOSPACE
                typefaceLineNumber = Typeface.MONOSPACE
                setLineNumberAlign(android.graphics.Paint.Align.RIGHT)

                val density = ctx.resources.displayMetrics.density
                setLineNumberMarginLeft(12f * density)
                setDividerMargin(6f * density, 8f * density)
                setDividerWidth(1f * density)

                colorScheme = EditorSetup.createColorScheme(isDark)
                setTextSize(fontSizeSp)
                this.isWordwrap = isWordWrap

                // Configure inputType to prevent soft keyboards (e.g. Gboard) from treating
                // code as English prose with auto-corrections while ensuring IME key events
                // (backspace deletion) and gestures (spacebar cursor sliding) function properly.
                inputType = android.text.InputType.TYPE_CLASS_TEXT or
                        android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                        android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

                // Configure indentation, bracket pairing, and syntax highlighting
                val langSpec = LanguageRegistry.forExtension(extension)
                tabWidth = langSpec.indentSize
                props.autoIndent = true
                props.symbolPairAutoCompletion = true
                props.highlightMatchingDelimiters = true
                props.boldMatchingDelimiters = true
                props.drawSideBlockLine = true
                props.deleteMultiSpaces = langSpec.indentSize
                props.formatPastedText = true

                setEditorLanguage(TextMateHelper.resolveEditorLanguage(extension))

                suppressTypingFeedback[0] = true
                try {
                    setText(content)
                    lastKnownText = content
                } finally {
                    suppressTypingFeedback[0] = false
                }

                // Cursor position listener
                subscribeEvent(SelectionChangeEvent::class.java) { _, _ ->
                    val cur = cursor
                    onCursorChange(cur.leftLine + 1, cur.leftColumn + 1)
                }

                // Text modification listener
                subscribeEvent(ContentChangeEvent::class.java) { event, _ ->
                    val currentText = text.toString()
                    if (!suppressTypingFeedback[0] &&
                        !event.isCausedByUndoManager &&
                        event.action != ContentChangeEvent.ACTION_SET_NEW_TEXT
                    ) {
                        val keyEvent = when (event.action) {
                            ContentChangeEvent.ACTION_DELETE -> KlixFeedbackEvent.MECH_BACKSPACE
                            ContentChangeEvent.ACTION_INSERT -> {
                                val inserted = event.changedText?.toString().orEmpty()
                                when {
                                    inserted.contains('\n') -> KlixFeedbackEvent.MECH_ENTER
                                    inserted == " " || inserted == "\t" -> KlixFeedbackEvent.MECH_SPACE
                                    inserted.isNotEmpty() -> KlixFeedbackEvent.MECH_KEY
                                    else -> null
                                }
                            }
                            else -> null
                        }
                        if (keyEvent != null) {
                            feedback.perform(keyEvent)
                        }
                    }
                    lastKnownText = currentText
                    onContentChange(currentText)
                }
            }
        },
        update = { editor ->
            controller.editor = editor
            if (!editor.isLineNumberEnabled) {
                editor.isLineNumberEnabled = true
            }
            if (!editor.isLineNumberPinned) {
                editor.setPinLineNumber(true)
            }
            // Dynamically update color scheme only when theme mode changes
            if (isDark != lastIsDark) {
                lastIsDark = isDark
                editor.colorScheme = EditorSetup.createColorScheme(isDark)
            }
            // Only update text externally if it changed outside of user keystrokes (e.g. diff or reload)
            // to avoid restarting IME input connection and dropping keyboard mode
            if (content != lastKnownText && editor.text.toString() != content) {
                lastKnownText = content
                suppressTypingFeedback[0] = true
                try {
                    editor.setText(content)
                } finally {
                    suppressTypingFeedback[0] = false
                }
            }
            if (editor.isWordwrap != isWordWrap) {
                editor.isWordwrap = isWordWrap
            }
            val targetPx = android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                fontSizeSp,
                editor.resources.displayMetrics
            )
            if (kotlin.math.abs(editor.textSizePx - targetPx) > 0.5f) {
                editor.setTextSize(fontSizeSp)
            }
            // Only update editor language when file extension changes, not on every keystroke
            if (lastExtension != extension) {
                lastExtension = extension
                val langSpec = LanguageRegistry.forExtension(extension)
                editor.tabWidth = langSpec.indentSize
                editor.props.deleteMultiSpaces = langSpec.indentSize
                editor.setEditorLanguage(TextMateHelper.resolveEditorLanguage(extension))
            }
        },
        modifier = modifier
    )

    DisposableEffect(Unit) {
        onDispose {
            controller.editor?.searcher?.stopSearch()
            controller.editor = null
        }
    }
}
