package com.klix.code.editor

/**
 * Result of computing smart indentation when inserting a newline.
 */
data class NewlineIndentResult(
    val insertText: String,
    val cursorShiftLeft: Int = 0
)

/**
 * Logical collapsible / guide block range across lines (0-based indices).
 */
data class CodeBlockRange(
    val startLine: Int,
    val startColumn: Int,
    val endLine: Int,
    val endColumn: Int
)

/**
 * Pure-Kotlin indentation, smart-enter, re-indentation, and code-block guide engine.
 */
object IndentationEngine {

    private val pythonDedentKeywords = Regex("""^(return|break|continue|pass|raise)(\s+.*)?$""")

    private val htmlVoidTags = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr"
    )

    private val openTagRegex = Regex("""<([A-Za-z][A-Za-z0-9:_-]*)(?:\s[^>]*)?>$""")
    private val closeTagStartRegex = Regex("""^</([A-Za-z][A-Za-z0-9:_-]*)\s*>""")

    fun indentUnit(spec: LanguageSpec): String =
        if (spec.useTabs) "\t" else " ".repeat(spec.indentSize)

    fun extractLeadingIndent(line: CharSequence): String {
        var i = 0
        while (i < line.length && (line[i] == ' ' || line[i] == '\t')) {
            i++
        }
        return line.subSequence(0, i).toString()
    }

    fun dedentOnce(indent: String, spec: LanguageSpec): String {
        if (indent.isEmpty()) return ""
        if (indent.endsWith("\t")) {
            return indent.dropLast(1)
        }
        val toDrop = minOf(spec.indentSize, indent.takeLastWhile { it == ' ' }.length)
        return if (toDrop > 0) indent.dropLast(toDrop) else ""
    }

    /**
     * Computes smart newline text and cursor offset for Enter / Return at [cursorColumn] on [lineText].
     */
    fun computeNewlineIndent(
        lineText: CharSequence,
        cursorColumn: Int,
        spec: LanguageSpec
    ): NewlineIndentResult {
        val safeCol = cursorColumn.coerceIn(0, lineText.length)
        val fullIndent = extractLeadingIndent(lineText)
        val baseIndent = if (safeCol < fullIndent.length) {
            lineText.subSequence(0, safeCol).toString()
        } else {
            fullIndent
        }
        val unit = indentUnit(spec)

        val before = lineText.subSequence(0, safeCol).toString()
        val after = lineText.subSequence(safeCol, lineText.length).toString()
        val trimmedBefore = before.trimEnd()
        val trimmedAfter = after.trimStart()

        // 1. Split matching delimiter pairs: { | }, ( | ), [ | ]
        if (isMatchingBracketPair(trimmedBefore, trimmedAfter)) {
            val innerIndent = baseIndent + unit
            return NewlineIndentResult(
                insertText = "\n$innerIndent\n$baseIndent",
                cursorShiftLeft = baseIndent.length + 1
            )
        }

        // 2. Split matching HTML/XML tags: <div>|</div>
        if (spec.tagBased && isBetweenMatchingTags(trimmedBefore, trimmedAfter)) {
            val innerIndent = baseIndent + unit
            return NewlineIndentResult(
                insertText = "\n$innerIndent\n$baseIndent",
                cursorShiftLeft = baseIndent.length + 1
            )
        }

        val codeBefore = stripCommentsAndStrings(before, spec).trimEnd()

        // 3. Python & YAML colon-block rules
        if (spec.indentTriggerColon && codeBefore.endsWith(":")) {
            return NewlineIndentResult("\n$baseIndent$unit", 0)
        }

        if (spec.id == KlixLanguageId.PYTHON && after.isBlank()) {
            val trimmedCode = codeBefore.trim()
            if (pythonDedentKeywords.matches(trimmedCode)) {
                val dedented = dedentOnce(baseIndent, spec)
                return NewlineIndentResult("\n$dedented", 0)
            }
        }

        // 4. Shell block starters
        if (spec.id == KlixLanguageId.SHELL) {
            val trimmedCode = codeBefore.trim()
            if (Regex("""(^|[;\s])(then|do|else)$""").containsMatchIn(trimmedCode) ||
                trimmedCode.endsWith("{")
            ) {
                return NewlineIndentResult("\n$baseIndent$unit", 0)
            }
        }

        // 5. Brace / paren / bracket / lambda arrow openers
        if (spec.braceBased || spec.id == KlixLanguageId.PYTHON) {
            if (codeBefore.endsWith("{") ||
                codeBefore.endsWith("(") ||
                codeBefore.endsWith("[") ||
                codeBefore.endsWith("->") ||
                codeBefore.endsWith("=>") ||
                netOpenDelimiterDepth(codeBefore) > 0
            ) {
                return NewlineIndentResult("\n$baseIndent$unit", 0)
            }
        }

        // 6. HTML / XML opening tag
        if (spec.tagBased && endsWithOpeningTag(trimmedBefore)) {
            return NewlineIndentResult("\n$baseIndent$unit", 0)
        }

        // 7. Default: preserve current indentation
        return NewlineIndentResult("\n$baseIndent", 0)
    }

    /**
     * Computes indent delta in spaces for Sora's [io.github.rosemoe.sora.lang.Language.getIndentAdvance].
     */
    fun computeIndentAdvance(
        lineText: CharSequence,
        cursorColumn: Int,
        spec: LanguageSpec
    ): Int {
        val safeCol = cursorColumn.coerceIn(0, lineText.length)
        val before = lineText.subSequence(0, safeCol).toString()
        val codeBefore = stripCommentsAndStrings(before, spec).trim()

        if (spec.indentTriggerColon && codeBefore.endsWith(":")) {
            return spec.indentSize
        }
        if (spec.braceBased && (codeBefore.endsWith("{") || codeBefore.endsWith("(") || codeBefore.endsWith("[") || netOpenDelimiterDepth(codeBefore) > 0)) {
            return spec.indentSize
        }
        if (spec.tagBased && endsWithOpeningTag(before.trimEnd())) {
            return spec.indentSize
        }
        if (spec.braceBased && (codeBefore.startsWith("}") || codeBefore.startsWith(")") || codeBefore.startsWith("]"))) {
            return -spec.indentSize
        }
        return 0
    }

    /**
     * Re-indents source code cleanly according to [spec].
     */
    fun formatIndentation(code: String, spec: LanguageSpec): String {
        if (code.isEmpty()) return code
        val lines = code.split('\n')

        if (spec.braceBased) {
            return formatBraceBased(lines, spec)
        }
        if (spec.tagBased) {
            return formatTagBased(lines, spec)
        }
        return formatLeadingWhitespaceNormalized(lines, spec)
    }

    /**
     * Detects logical code blocks for indent guide lines.
     */
    fun computeCodeBlocks(lines: List<String>, spec: LanguageSpec): List<CodeBlockRange> {
        if (lines.isEmpty()) return emptyList()
        return when {
            spec.braceBased -> computeBraceBlocks(lines, spec)
            spec.id == KlixLanguageId.PYTHON -> computePythonIndentBlocks(lines, spec)
            else -> emptyList()
        }
    }

    private fun formatBraceBased(lines: List<String>, spec: LanguageSpec): String {
        val unit = indentUnit(spec)
        val out = ArrayList<String>(lines.size)
        var depth = 0
        var state: LexerState = LexerState.Default

        for (rawLine in lines) {
            val tokenized = SyntaxTokenizer.tokenizeLine(rawLine, spec, state)
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                out.add("")
                state = tokenized.endState
                continue
            }

            // Preserve interior of block comments & multi-line strings as-is (trimmed end only)
            if (state is LexerState.InBlockComment || state is LexerState.InTripleString) {
                out.add(rawLine.trimEnd())
                state = tokenized.endState
                continue
            }

            val codeMask = maskCommentsAndStrings(rawLine, tokenized.tokens)
            val trimmedCode = codeMask.trim()

            // Count leading closing delimiters on this line to dedent the line itself
            var leadingClosers = 0
            for (ch in trimmedCode) {
                if (ch == '}' || ch == ')' || ch == ']') {
                    leadingClosers++
                } else {
                    break
                }
            }
            val lineDepth = (depth - leadingClosers).coerceAtLeast(0)
            out.add(unit.repeat(lineDepth) + trimmed)

            // Update depth for subsequent lines
            for (ch in trimmedCode) {
                when (ch) {
                    '{', '(', '[' -> depth++
                    '}', ')', ']' -> depth = (depth - 1).coerceAtLeast(0)
                }
            }
            state = tokenized.endState
        }

        return out.joinToString("\n")
    }

    private fun formatTagBased(lines: List<String>, spec: LanguageSpec): String {
        val unit = indentUnit(spec)
        val out = ArrayList<String>(lines.size)
        var depth = 0

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                out.add("")
                continue
            }

            val startsWithClose = closeTagStartRegex.containsMatchIn(trimmed)
            val lineDepth = if (startsWithClose) (depth - 1).coerceAtLeast(0) else depth
            out.add(unit.repeat(lineDepth) + trimmed)

            val delta = countTagDepthDelta(trimmed)
            depth = (depth + delta).coerceAtLeast(0)
        }

        return out.joinToString("\n")
    }

    private fun formatLeadingWhitespaceNormalized(lines: List<String>, spec: LanguageSpec): String {
        val spaces = " ".repeat(spec.indentSize)
        return lines.joinToString("\n") { raw ->
            if (raw.isBlank()) {
                ""
            } else {
                val lead = extractLeadingIndent(raw)
                val normalizedLead = lead.replace("\t", spaces)
                normalizedLead + raw.substring(lead.length).trimEnd()
            }
        }
    }

    private fun computeBraceBlocks(lines: List<String>, spec: LanguageSpec): List<CodeBlockRange> {
        data class OpenBrace(val line: Int, val col: Int)
        val stack = ArrayDeque<OpenBrace>()
        val blocks = ArrayList<CodeBlockRange>()
        var state: LexerState = LexerState.Default

        for ((lineIdx, line) in lines.withIndex()) {
            val tokenized = SyntaxTokenizer.tokenizeLine(line, spec, state)
            val masked = maskCommentsAndStrings(line, tokenized.tokens)
            for (col in masked.indices) {
                when (masked[col]) {
                    '{' -> stack.addLast(OpenBrace(lineIdx, col))
                    '}' -> {
                        val open = stack.removeLastOrNull()
                        if (open != null && lineIdx > open.line) {
                            blocks.add(
                                CodeBlockRange(
                                    startLine = open.line,
                                    startColumn = open.col,
                                    endLine = lineIdx,
                                    endColumn = col
                                )
                            )
                        }
                    }
                }
            }
            state = tokenized.endState
        }
        return blocks
    }

    private fun computePythonIndentBlocks(lines: List<String>, spec: LanguageSpec): List<CodeBlockRange> {
        data class IndentEntry(val indent: Int, val line: Int)
        val stack = ArrayDeque<IndentEntry>()
        val blocks = ArrayList<CodeBlockRange>()
        var lastNonBlankLine = 0

        for ((idx, line) in lines.withIndex()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

            val indent = countIndentColumns(line, spec.indentSize)

            while (stack.isNotEmpty() && indent <= stack.last().indent) {
                val entry = stack.removeLast()
                if (lastNonBlankLine > entry.line) {
                    blocks.add(
                        CodeBlockRange(
                            startLine = entry.line,
                            startColumn = entry.indent,
                            endLine = lastNonBlankLine,
                            endColumn = lines[lastNonBlankLine].length
                        )
                    )
                }
            }

            val codeWithoutComment = stripCommentsAndStrings(line, spec).trimEnd()
            if (codeWithoutComment.endsWith(":")) {
                stack.addLast(IndentEntry(indent = indent, line = idx))
            }

            lastNonBlankLine = idx
        }

        while (stack.isNotEmpty()) {
            val entry = stack.removeLast()
            if (lastNonBlankLine > entry.line) {
                blocks.add(
                    CodeBlockRange(
                        startLine = entry.line,
                        startColumn = entry.indent,
                        endLine = lastNonBlankLine,
                        endColumn = lines[lastNonBlankLine].length
                    )
                )
            }
        }

        return blocks
    }

    private fun countIndentColumns(line: String, tabWidth: Int): Int {
        var cols = 0
        for (ch in line) {
            when (ch) {
                ' ' -> cols++
                '\t' -> cols += tabWidth
                else -> return cols
            }
        }
        return cols
    }

    private fun isMatchingBracketPair(trimmedBefore: String, trimmedAfter: String): Boolean {
        return (trimmedBefore.endsWith('{') && trimmedAfter.startsWith('}')) ||
            (trimmedBefore.endsWith('(') && trimmedAfter.startsWith(')')) ||
            (trimmedBefore.endsWith('[') && trimmedAfter.startsWith(']'))
    }

    private fun isBetweenMatchingTags(trimmedBefore: String, trimmedAfter: String): Boolean {
        val openMatch = openTagRegex.find(trimmedBefore) ?: return false
        if (trimmedBefore.endsWith("/>")) return false
        val openTagName = openMatch.groupValues[1]
        if (openTagName.lowercase() in htmlVoidTags) return false
        val closeMatch = closeTagStartRegex.find(trimmedAfter) ?: return false
        return closeMatch.groupValues[1].equals(openTagName, ignoreCase = true)
    }

    private fun endsWithOpeningTag(trimmedBefore: String): Boolean {
        if (trimmedBefore.endsWith("/>")) return false
        if (trimmedBefore.startsWith("</")) return false
        val match = openTagRegex.find(trimmedBefore) ?: return false
        val tagName = match.groupValues[1].lowercase()
        if (tagName in htmlVoidTags) return false
        // Avoid treating lone closing tag at end of line like </div> as an opener
        val tagStartIdx = match.range.first
        if (tagStartIdx + 1 < trimmedBefore.length && trimmedBefore[tagStartIdx + 1] in "/!?") {
            return false
        }
        return true
    }

    private fun countTagDepthDelta(trimmedLine: String): Int {
        var delta = 0
        val tagPattern = Regex("""<(/?)([A-Za-z][A-Za-z0-9:_-]*)(?:\s[^>]*)?(/?)>""")
        for (m in tagPattern.findAll(trimmedLine)) {
            val isClosing = m.groupValues[1] == "/"
            val name = m.groupValues[2].lowercase()
            val isSelfClosing = m.groupValues[3] == "/"
            if (name in htmlVoidTags || isSelfClosing) continue
            if (isClosing) delta-- else delta++
        }
        return delta
    }

    private fun netOpenDelimiterDepth(code: String): Int {
        var depth = 0
        for (ch in code) {
            when (ch) {
                '{', '(', '[' -> depth++
                '}', ')', ']' -> depth--
            }
        }
        return depth
    }

    private fun stripCommentsAndStrings(line: CharSequence, spec: LanguageSpec): String {
        val tokenized = SyntaxTokenizer.tokenizeLine(line, spec, LexerState.Default)
        return maskCommentsAndStrings(line, tokenized.tokens)
    }

    private fun maskCommentsAndStrings(line: CharSequence, tokens: List<SyntaxToken>): String {
        if (tokens.isEmpty()) return line.toString()
        val sb = StringBuilder(line)
        for (tok in tokens) {
            if (tok.type == SyntaxTokenType.COMMENT || tok.type == SyntaxTokenType.STRING) {
                val safeEnd = tok.end.coerceAtMost(sb.length)
                for (i in tok.start.coerceAtLeast(0) until safeEnd) {
                    sb.setCharAt(i, ' ')
                }
            }
        }
        return sb.toString()
    }
}

