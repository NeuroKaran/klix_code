package com.klix.code.ui.components

import com.klix.code.editor.IndentationEngine
import com.klix.code.editor.KlixLanguageId
import com.klix.code.editor.LanguageSpec
import com.klix.code.editor.LexerState
import com.klix.code.editor.SyntaxTokenType
import com.klix.code.editor.SyntaxTokenizer
import io.github.rosemoe.sora.lang.EmptyLanguage
import io.github.rosemoe.sora.lang.analysis.AnalyzeManager
import io.github.rosemoe.sora.lang.analysis.SimpleAnalyzeManager
import io.github.rosemoe.sora.lang.format.AsyncFormatter
import io.github.rosemoe.sora.lang.format.Formatter
import io.github.rosemoe.sora.lang.smartEnter.NewlineHandleResult
import io.github.rosemoe.sora.lang.smartEnter.NewlineHandler
import io.github.rosemoe.sora.lang.styling.MappedSpans
import io.github.rosemoe.sora.lang.styling.Styles
import io.github.rosemoe.sora.text.CharPosition
import io.github.rosemoe.sora.text.Content
import io.github.rosemoe.sora.text.ContentReference
import io.github.rosemoe.sora.text.TextRange
import io.github.rosemoe.sora.widget.SymbolPairMatch

/**
 * Sora Editor [io.github.rosemoe.sora.lang.Language] implementation powered by
 * [SyntaxTokenizer] and [IndentationEngine].
 */
class KlixSoraLanguage(
    val spec: LanguageSpec
) : EmptyLanguage() {

    private val analyzer = KlixAnalyzeManager(spec)
    private val newlineHandlers = arrayOf<NewlineHandler>(KlixNewlineHandler(spec))
    private val symbolPairs = SymbolPairMatch.DefaultSymbolPairs().apply {
        if (spec.supportsBacktickStrings) {
            putPair('`', SymbolPairMatch.SymbolPair("`", "`"))
        }
    }
    private val formatter = KlixFormatter(spec)

    override fun getAnalyzeManager(): AnalyzeManager = analyzer

    override fun getNewlineHandlers(): Array<NewlineHandler> = newlineHandlers

    override fun getIndentAdvance(content: ContentReference, line: Int, column: Int): Int {
        if (line !in 0 until content.lineCount) return 0
        val lineText = content.getLine(line)
        return IndentationEngine.computeIndentAdvance(lineText, column, spec)
    }

    override fun useTab(): Boolean = spec.useTabs

    override fun getSymbolPairs(): SymbolPairMatch = symbolPairs

    override fun getFormatter(): Formatter = formatter

    override fun destroy() {
        analyzer.destroy()
        formatter.destroy()
        super.destroy()
    }
}

private class KlixAnalyzeManager(
    private val spec: LanguageSpec
) : SimpleAnalyzeManager<Unit>() {

    override fun analyze(text: StringBuilder, delegate: Delegate<Unit>): Styles {
        val rawLines = text.toString().split('\n')
        val cleanLines = ArrayList<String>(rawLines.size)
        val spanBuilder = MappedSpans.Builder(rawLines.size.coerceAtLeast(1))
        val normalStyle = EditorSetup.soraStyleFor(SyntaxTokenType.NORMAL)
        var state: LexerState = LexerState.Default

        for (lineIdx in rawLines.indices) {
            if (delegate.isCancelled) {
                break
            }
            val line = rawLines[lineIdx].removeSuffix("\r")
            cleanLines.add(line)

            val tokenized = SyntaxTokenizer.tokenizeLine(line, spec, state)
            var cursor = 0
            for (token in tokenized.tokens) {
                if (token.start > cursor) {
                    spanBuilder.addIfNeeded(lineIdx, cursor, normalStyle)
                }
                spanBuilder.addIfNeeded(lineIdx, token.start, EditorSetup.soraStyleFor(token.type))
                cursor = token.end
            }
            if (cursor < line.length || tokenized.tokens.isEmpty()) {
                spanBuilder.addIfNeeded(lineIdx, cursor, normalStyle)
            }
            spanBuilder.determine(lineIdx)
            state = tokenized.endState
        }

        spanBuilder.addNormalIfNull()
        val styles = Styles(spanBuilder.build())
        styles.isIndentCountMode = (spec.id == KlixLanguageId.PYTHON)

        if (!delegate.isCancelled) {
            val blocks = IndentationEngine.computeCodeBlocks(cleanLines, spec)
            for (range in blocks) {
                val block = styles.obtainNewBlock()
                block.startLine = range.startLine
                block.startColumn = range.startColumn
                block.endLine = range.endLine
                block.endColumn = range.endColumn
                block.toBottomOfEndLine = (spec.id == KlixLanguageId.PYTHON)
                styles.addCodeBlock(block)
            }
        }

        styles.finishBuilding()
        return styles
    }
}

private class KlixNewlineHandler(
    private val spec: LanguageSpec
) : NewlineHandler {

    override fun matchesRequirement(
        content: Content,
        position: CharPosition,
        style: Styles?
    ): Boolean = position.line in 0 until content.lineCount

    override fun handleNewline(
        content: Content,
        position: CharPosition,
        style: Styles?,
        tabSize: Int
    ): NewlineHandleResult {
        val lineText = content.getLineString(position.line)
        val result = IndentationEngine.computeNewlineIndent(lineText, position.column, spec)
        return NewlineHandleResult(result.insertText, result.cursorShiftLeft)
    }
}

private class KlixFormatter(
    private val spec: LanguageSpec
) : AsyncFormatter() {

    override fun formatAsync(text: Content, cursorRange: TextRange): TextRange {
        val original = text.toString()
        val formatted = IndentationEngine.formatIndentation(original, spec)
        if (formatted != original) {
            val lastLine = (text.lineCount - 1).coerceAtLeast(0)
            val lastCol = text.getColumnCount(lastLine)
            text.replace(0, 0, lastLine, lastCol, formatted)
        }
        return cursorRange
    }

    override fun formatRegionAsync(
        text: Content,
        rangeToFormat: TextRange,
        cursorRange: TextRange
    ): TextRange = formatAsync(text, cursorRange)
}

