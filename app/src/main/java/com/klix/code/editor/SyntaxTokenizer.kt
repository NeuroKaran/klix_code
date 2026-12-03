package com.klix.code.editor

/**
 * Semantic token categories emitted by [SyntaxTokenizer].
 */
enum class SyntaxTokenType {
    NORMAL,
    KEYWORD,
    TYPE,
    CONSTANT,
    FUNCTION,
    STRING,
    NUMBER,
    COMMENT,
    OPERATOR,
    PUNCTUATION,
    ANNOTATION,
    TAG,
    ATTRIBUTE,
    VARIABLE
}

/**
 * Single syntax token on a line in half-open character range [start, end).
 */
data class SyntaxToken(
    val start: Int,
    val end: Int,
    val type: SyntaxTokenType
)

/**
 * Multi-line lexer state carried from the end of one line to the start of the next.
 */
sealed class LexerState {
    data object Default : LexerState()
    data class InBlockComment(val endDelimiter: String) : LexerState()
    data class InTripleString(val quote: String) : LexerState()
    data object InTag : LexerState()
}

/**
 * Result of tokenizing a single line of source code.
 */
data class TokenizedLine(
    val tokens: List<SyntaxToken>,
    val endState: LexerState
)

/**
 * Fast, stateful single-pass syntax tokenizer supporting all languages in [LanguageRegistry].
 * Designed with zero Android view dependencies so it can be shared between Sora Editor,
 * Compose Markdown/preview renderers, and JVM unit tests.
 */
object SyntaxTokenizer {

    private val declarationFunctionKeywords = setOf("def", "fun", "function", "fn", "func")
    private val declarationTypeKeywords = setOf("class", "interface", "struct", "enum", "object", "trait", "typealias")

    fun tokenize(text: CharSequence, spec: LanguageSpec): List<TokenizedLine> {
        val lines = text.split('\n')
        val results = ArrayList<TokenizedLine>(lines.size)
        var state: LexerState = LexerState.Default
        for (line in lines) {
            val tokenized = tokenizeLine(line, spec, state)
            results.add(tokenized)
            state = tokenized.endState
        }
        return results
    }

    fun tokenizeLine(
        line: CharSequence,
        spec: LanguageSpec,
        initialState: LexerState = LexerState.Default
    ): TokenizedLine {
        val len = line.length
        if (len == 0) {
            return TokenizedLine(emptyList(), initialState)
        }

        if (spec.id == KlixLanguageId.MARKDOWN) {
            return tokenizeMarkdownLine(line, spec, initialState)
        }

        val tokens = ArrayList<SyntaxToken>(16)
        var pos = 0
        var state = initialState
        var previousWord: String? = null

        // Continuation from previous line's multi-line construct
        when (val s = state) {
            is LexerState.InBlockComment -> {
                val closeIdx = line.indexOf(s.endDelimiter, startIndex = 0)
                if (closeIdx == -1) {
                    tokens.add(SyntaxToken(0, len, SyntaxTokenType.COMMENT))
                    return TokenizedLine(tokens, s)
                }
                val endPos = closeIdx + s.endDelimiter.length
                tokens.add(SyntaxToken(0, endPos, SyntaxTokenType.COMMENT))
                pos = endPos
                state = LexerState.Default
            }

            is LexerState.InTripleString -> {
                val closeIdx = findTripleQuoteEnd(line, 0, s.quote)
                if (closeIdx == -1) {
                    tokens.add(SyntaxToken(0, len, SyntaxTokenType.STRING))
                    return TokenizedLine(tokens, s)
                }
                val endPos = closeIdx + s.quote.length
                tokens.add(SyntaxToken(0, endPos, SyntaxTokenType.STRING))
                pos = endPos
                state = LexerState.Default
            }

            is LexerState.InTag, LexerState.Default -> Unit
        }

        if (spec.id == KlixLanguageId.PLAIN_TEXT) {
            return TokenizedLine(emptyList(), LexerState.Default)
        }

        // Handle C/C++ preprocessor directives or Rust attributes at start of line
        if (pos == 0 && spec.supportsPreprocessor) {
            var firstNonSpace = 0
            while (firstNonSpace < len && line[firstNonSpace].isWhitespace()) firstNonSpace++
            if (firstNonSpace < len && line[firstNonSpace] == '#') {
                if (spec.id == KlixLanguageId.RUST &&
                    firstNonSpace + 1 < len &&
                    (line[firstNonSpace + 1] == '[' || (line[firstNonSpace + 1] == '!' && firstNonSpace + 2 < len && line[firstNonSpace + 2] == '['))
                ) {
                    val closeBracket = line.indexOf(']', firstNonSpace)
                    val end = if (closeBracket != -1) closeBracket + 1 else len
                    tokens.add(SyntaxToken(firstNonSpace, end, SyntaxTokenType.ANNOTATION))
                    pos = end
                } else if (spec.id == KlixLanguageId.C || spec.id == KlixLanguageId.CPP) {
                    // Check if there's a trailing line/block comment on the preprocessor line
                    val lineCommentIdx = findLineCommentIndex(line, firstNonSpace + 1, spec)
                    if (lineCommentIdx != -1) {
                        tokens.add(SyntaxToken(firstNonSpace, lineCommentIdx, SyntaxTokenType.ANNOTATION))
                        tokens.add(SyntaxToken(lineCommentIdx, len, SyntaxTokenType.COMMENT))
                    } else {
                        tokens.add(SyntaxToken(firstNonSpace, len, SyntaxTokenType.ANNOTATION))
                    }
                    return TokenizedLine(tokens, LexerState.Default)
                }
            }
        }

        // TOML [section] headers
        if (pos == 0 && spec.id == KlixLanguageId.TOML) {
            var firstNonSpace = 0
            while (firstNonSpace < len && line[firstNonSpace].isWhitespace()) firstNonSpace++
            if (firstNonSpace < len && line[firstNonSpace] == '[') {
                val close = line.indexOf(']', firstNonSpace)
                if (close != -1) {
                    tokens.add(SyntaxToken(firstNonSpace, close + 1, SyntaxTokenType.TAG))
                    pos = close + 1
                }
            }
        }

        while (pos < len) {
            val ch = line[pos]

            if (ch.isWhitespace()) {
                pos++
                continue
            }

            // 1. Block comments (e.g. /* ... */ or <!-- ... -->)
            val blockStart = spec.blockCommentStart
            val blockEnd = spec.blockCommentEnd
            if (blockStart != null && blockEnd != null && line.startsWithAt(blockStart, pos)) {
                val searchFrom = pos + blockStart.length
                val closeIdx = line.indexOf(blockEnd, startIndex = searchFrom)
                if (closeIdx == -1) {
                    tokens.add(SyntaxToken(pos, len, SyntaxTokenType.COMMENT))
                    return TokenizedLine(tokens, LexerState.InBlockComment(blockEnd))
                } else {
                    val endPos = closeIdx + blockEnd.length
                    tokens.add(SyntaxToken(pos, endPos, SyntaxTokenType.COMMENT))
                    pos = endPos
                    continue
                }
            }

            // 2. Line comments (e.g. //, #, --)
            val matchedLinePrefix = spec.lineCommentPrefixes.firstOrNull { line.startsWithAt(it, pos) }
            if (matchedLinePrefix != null) {
                tokens.add(SyntaxToken(pos, len, SyntaxTokenType.COMMENT))
                return TokenizedLine(tokens, LexerState.Default)
            }

            // 3. HTML / XML tags
            if (spec.tagBased) {
                if (ch == '<') {
                    val tagStart = pos
                    pos++
                    if (pos < len && (line[pos] == '/' || line[pos] == '!' || line[pos] == '?')) {
                        pos++
                    }
                    while (pos < len && isTagNameChar(line[pos])) {
                        pos++
                    }
                    tokens.add(SyntaxToken(tagStart, pos, SyntaxTokenType.TAG))
                    state = LexerState.InTag
                    previousWord = null
                    continue
                }
                if (state == LexerState.InTag && (ch == '>' || (ch == '/' && pos + 1 < len && line[pos + 1] == '>'))) {
                    val end = if (ch == '/') pos + 2 else pos + 1
                    tokens.add(SyntaxToken(pos, end, SyntaxTokenType.TAG))
                    pos = end
                    state = LexerState.Default
                    continue
                }
            }

            // 4. Triple-quoted strings (Python """ / ''' and Kotlin """)
            if (spec.supportsTripleQuotes) {
                val quoteSeq = when {
                    line.startsWithAt("\"\"\"", pos) -> "\"\"\""
                    spec.supportsSingleQuoteStrings && line.startsWithAt("'''", pos) -> "'''"
                    else -> null
                }
                if (quoteSeq != null) {
                    val closeIdx = findTripleQuoteEnd(line, pos + 3, quoteSeq)
                    if (closeIdx == -1) {
                        tokens.add(SyntaxToken(pos, len, SyntaxTokenType.STRING))
                        return TokenizedLine(tokens, LexerState.InTripleString(quoteSeq))
                    } else {
                        val end = closeIdx + 3
                        tokens.add(SyntaxToken(pos, end, SyntaxTokenType.STRING))
                        pos = end
                        previousWord = null
                        continue
                    }
                }
            }

            // 5. Python string prefixes like f"...", r"...", b"...", fr"..."
            if (spec.id == KlixLanguageId.PYTHON && isPythonStringPrefix(line, pos)) {
                val prefixLen = if (pos + 2 < len && (line[pos + 2] == '"' || line[pos + 2] == '\'')) 2 else 1
                val quoteChar = line[pos + prefixLen]
                if (line.startsWithAt("$quoteChar$quoteChar$quoteChar", pos + prefixLen)) {
                    val triple = "$quoteChar$quoteChar$quoteChar"
                    val closeIdx = findTripleQuoteEnd(line, pos + prefixLen + 3, triple)
                    if (closeIdx == -1) {
                        tokens.add(SyntaxToken(pos, len, SyntaxTokenType.STRING))
                        return TokenizedLine(tokens, LexerState.InTripleString(triple))
                    } else {
                        val end = closeIdx + 3
                        tokens.add(SyntaxToken(pos, end, SyntaxTokenType.STRING))
                        pos = end
                        previousWord = null
                        continue
                    }
                }
                val end = scanQuotedLiteral(line, pos + prefixLen, quoteChar)
                tokens.add(SyntaxToken(pos, end, SyntaxTokenType.STRING))
                pos = end
                previousWord = null
                continue
            }

            // 6. Double-quoted string
            if (ch == '"') {
                val end = scanQuotedLiteral(line, pos, '"')
                val type = if (spec.id == KlixLanguageId.JSON && isFollowedByColon(line, end)) {
                    SyntaxTokenType.ATTRIBUTE
                } else {
                    SyntaxTokenType.STRING
                }
                tokens.add(SyntaxToken(pos, end, type))
                pos = end
                previousWord = null
                continue
            }

            // 7. Single-quoted string or char literal
            if (ch == '\'') {
                val end = scanQuotedLiteral(line, pos, '\'')
                tokens.add(SyntaxToken(pos, end, SyntaxTokenType.STRING))
                pos = end
                previousWord = null
                continue
            }

            // 8. Backtick string / identifier
            if (ch == '`' && spec.supportsBacktickStrings) {
                val end = scanQuotedLiteral(line, pos, '`', allowEscape = spec.id != KlixLanguageId.GO)
                tokens.add(SyntaxToken(pos, end, SyntaxTokenType.STRING))
                pos = end
                previousWord = null
                continue
            }

            // 9. Annotations / Decorators (@Composable, @dataclass, @media)
            if (ch == '@' && (spec.supportsAnnotations || spec.id == KlixLanguageId.CSS)) {
                var end = pos + 1
                while (end < len && isIdentifierPart(line[end])) end++
                if (end > pos + 1) {
                    val word = line.substring(pos, end)
                    val type = if (spec.id == KlixLanguageId.CSS && word in spec.keywords) {
                        SyntaxTokenType.KEYWORD
                    } else {
                        SyntaxTokenType.ANNOTATION
                    }
                    tokens.add(SyntaxToken(pos, end, type))
                    pos = end
                    previousWord = null
                    continue
                }
            }

            // 10. Shell variables ($VAR, ${VAR}, $1, $@)
            if (ch == '$' && spec.supportsShellVars) {
                var end = pos + 1
                if (end < len && line[end] == '{') {
                    val close = line.indexOf('}', end + 1)
                    end = if (close != -1) close + 1 else len
                } else if (end < len && (isIdentifierStart(line[end]) || line[end].isDigit() || line[end] in "@*#?$!-")) {
                    if (isIdentifierStart(line[end])) {
                        while (end < len && isIdentifierPart(line[end])) end++
                    } else {
                        end++
                    }
                }
                if (end > pos + 1) {
                    tokens.add(SyntaxToken(pos, end, SyntaxTokenType.VARIABLE))
                    pos = end
                    previousWord = null
                    continue
                }
            }

            // 11. CSS Hex colors (#RGB, #RRGGBB, #AARRGGBB)
            if (ch == '#' && spec.id == KlixLanguageId.CSS && pos + 1 < len && isHexDigit(line[pos + 1])) {
                var end = pos + 1
                while (end < len && isHexDigit(line[end])) end++
                tokens.add(SyntaxToken(pos, end, SyntaxTokenType.NUMBER))
                pos = end
                previousWord = null
                continue
            }

            // 12. Numbers (decimal, hex, binary, octal, float, units in CSS)
            if (ch.isDigit() || (ch == '.' && pos + 1 < len && line[pos + 1].isDigit())) {
                val end = scanNumber(line, pos, spec)
                tokens.add(SyntaxToken(pos, end, SyntaxTokenType.NUMBER))
                pos = end
                previousWord = null
                continue
            }

            // 13. Identifiers, keywords, types, constants, functions, attributes
            if (isIdentifierStart(ch)) {
                var end = pos + 1
                while (end < len && (isIdentifierPart(line[end]) || (spec.id == KlixLanguageId.CSS && line[end] == '-'))) {
                    end++
                }
                val word = line.substring(pos, end)
                val lookup = if (spec.caseInsensitiveKeywords) word.lowercase() else word

                val tokenType = when {
                    state == LexerState.InTag -> {
                        if (isFollowedByEquals(line, end)) SyntaxTokenType.ATTRIBUTE else SyntaxTokenType.NORMAL
                    }
                    (spec.id == KlixLanguageId.YAML && isFollowedByColon(line, end)) ||
                        (spec.id == KlixLanguageId.TOML && isFollowedByEquals(line, end)) ||
                        (spec.id == KlixLanguageId.CSS && isFollowedByColon(line, end)) -> SyntaxTokenType.ATTRIBUTE
                    lookup in spec.keywords -> SyntaxTokenType.KEYWORD
                    lookup in spec.constants -> SyntaxTokenType.CONSTANT
                    lookup in spec.typeKeywords -> SyntaxTokenType.TYPE
                    previousWord in declarationFunctionKeywords -> SyntaxTokenType.FUNCTION
                    previousWord in declarationTypeKeywords -> SyntaxTokenType.TYPE
                    lookup in spec.builtins -> SyntaxTokenType.FUNCTION
                    isFollowedByOpenParen(line, end) -> SyntaxTokenType.FUNCTION
                    word.length > 1 && word[0].isUpperCase() && word.any { it.isLowerCase() } -> SyntaxTokenType.TYPE
                    else -> SyntaxTokenType.NORMAL
                }

                if (tokenType != SyntaxTokenType.NORMAL) {
                    tokens.add(SyntaxToken(pos, end, tokenType))
                }
                previousWord = lookup
                pos = end
                continue
            }

            // 14. Multi-character and single-character operators vs punctuation
            val opLen = matchOperatorLength(line, pos)
            if (opLen > 0) {
                tokens.add(SyntaxToken(pos, pos + opLen, SyntaxTokenType.OPERATOR))
                pos += opLen
                previousWord = null
                continue
            }

            if (ch in "(){}[];,.:") {
                tokens.add(SyntaxToken(pos, pos + 1, SyntaxTokenType.PUNCTUATION))
                pos++
                previousWord = null
                continue
            }

            // Fallback: advance by 1
            pos++
            previousWord = null
        }

        return TokenizedLine(tokens, state)
    }

    private fun tokenizeMarkdownLine(
        line: CharSequence,
        spec: LanguageSpec,
        initialState: LexerState
    ): TokenizedLine {
        val len = line.length
        val tokens = ArrayList<SyntaxToken>()

        if (initialState is LexerState.InTripleString) {
            val trimmed = line.toString().trimStart()
            if (trimmed.startsWith("```")) {
                tokens.add(SyntaxToken(0, len, SyntaxTokenType.KEYWORD))
                return TokenizedLine(tokens, LexerState.Default)
            }
            tokens.add(SyntaxToken(0, len, SyntaxTokenType.STRING))
            return TokenizedLine(tokens, initialState)
        }

        var firstNonSpace = 0
        while (firstNonSpace < len && line[firstNonSpace].isWhitespace()) firstNonSpace++
        if (firstNonSpace >= len) return TokenizedLine(emptyList(), LexerState.Default)

        val trimmed = line.subSequence(firstNonSpace, len).toString()

        // Code fence ```
        if (trimmed.startsWith("```")) {
            tokens.add(SyntaxToken(firstNonSpace, len, SyntaxTokenType.KEYWORD))
            return TokenizedLine(tokens, LexerState.InTripleString("```"))
        }

        // Heading # ...
        if (trimmed.startsWith("#")) {
            val hashes = trimmed.takeWhile { it == '#' }.length
            if (hashes in 1..6 && (trimmed.length == hashes || trimmed[hashes] == ' ')) {
                tokens.add(SyntaxToken(firstNonSpace, len, SyntaxTokenType.TAG))
                return TokenizedLine(tokens, LexerState.Default)
            }
        }

        // Blockquote > ...
        if (trimmed.startsWith(">")) {
            tokens.add(SyntaxToken(firstNonSpace, len, SyntaxTokenType.COMMENT))
            return TokenizedLine(tokens, LexerState.Default)
        }

        // Bullet or numbered list prefix
        var pos = firstNonSpace
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ")) {
            tokens.add(SyntaxToken(firstNonSpace, firstNonSpace + 1, SyntaxTokenType.OPERATOR))
            pos = firstNonSpace + 2
        } else {
            val digitEnd = trimmed.takeWhile { it.isDigit() }.length
            if (digitEnd > 0 && digitEnd + 1 < trimmed.length && trimmed[digitEnd] == '.' && trimmed[digitEnd + 1] == ' ') {
                tokens.add(SyntaxToken(firstNonSpace, firstNonSpace + digitEnd + 1, SyntaxTokenType.NUMBER))
                pos = firstNonSpace + digitEnd + 2
            }
        }

        // Inline spans: `code`, **bold**, *italic*
        while (pos < len) {
            when (line[pos]) {
                '`' -> {
                    val close = line.indexOf('`', pos + 1)
                    if (close != -1) {
                        tokens.add(SyntaxToken(pos, close + 1, SyntaxTokenType.STRING))
                        pos = close + 1
                    } else {
                        pos++
                    }
                }
                '*' -> {
                    if (pos + 1 < len && line[pos + 1] == '*') {
                        val close = line.indexOf("**", pos + 2)
                        if (close != -1) {
                            tokens.add(SyntaxToken(pos, close + 2, SyntaxTokenType.KEYWORD))
                            pos = close + 2
                            continue
                        }
                    }
                    pos++
                }
                else -> pos++
            }
        }

        return TokenizedLine(tokens, LexerState.Default)
    }

    private fun findTripleQuoteEnd(line: CharSequence, startIndex: Int, quote: String): Int {
        var idx = startIndex
        while (idx <= line.length - quote.length) {
            if (line[idx] == '\\') {
                idx += 2
                continue
            }
            if (line.startsWithAt(quote, idx)) {
                return idx
            }
            idx++
        }
        return -1
    }

    private fun findLineCommentIndex(line: CharSequence, startIndex: Int, spec: LanguageSpec): Int {
        var pos = startIndex
        while (pos < line.length) {
            if (spec.lineCommentPrefixes.any { line.startsWithAt(it, pos) }) {
                return pos
            }
            pos++
        }
        return -1
    }

    private fun isPythonStringPrefix(line: CharSequence, pos: Int): Boolean {
        val len = line.length
        if (pos > 0 && isIdentifierPart(line[pos - 1])) return false
        val c1 = line[pos].lowercaseChar()
        if (c1 !in "frbu") return false
        if (pos + 1 < len && (line[pos + 1] == '"' || line[pos + 1] == '\'')) return true
        if (pos + 2 < len) {
            val c2 = line[pos + 1].lowercaseChar()
            if ((c1 == 'f' && c2 == 'r') || (c1 == 'r' && c2 == 'f') || (c1 == 'b' && c2 == 'r') || (c1 == 'r' && c2 == 'b')) {
                return line[pos + 2] == '"' || line[pos + 2] == '\''
            }
        }
        return false
    }

    private fun scanQuotedLiteral(
        line: CharSequence,
        start: Int,
        quote: Char,
        allowEscape: Boolean = true
    ): Int {
        var pos = start + 1
        while (pos < line.length) {
            val c = line[pos]
            if (allowEscape && c == '\\') {
                pos += 2
                continue
            }
            if (c == quote) {
                return pos + 1
            }
            pos++
        }
        return line.length
    }

    private fun scanNumber(line: CharSequence, start: Int, spec: LanguageSpec): Int {
        val len = line.length
        var pos = start

        if (line[pos] == '0' && pos + 1 < len) {
            when (line[pos + 1].lowercaseChar()) {
                'x' -> {
                    pos += 2
                    while (pos < len && (isHexDigit(line[pos]) || line[pos] == '_')) pos++
                    return consumeNumberSuffix(line, pos, spec)
                }
                'b' -> {
                    pos += 2
                    while (pos < len && (line[pos] == '0' || line[pos] == '1' || line[pos] == '_')) pos++
                    return consumeNumberSuffix(line, pos, spec)
                }
                'o' -> {
                    pos += 2
                    while (pos < len && (line[pos] in '0'..'7' || line[pos] == '_')) pos++
                    return consumeNumberSuffix(line, pos, spec)
                }
            }
        }

        while (pos < len && (line[pos].isDigit() || line[pos] == '_')) pos++

        // Fractional part
        if (pos < len && line[pos] == '.' && pos + 1 < len && line[pos + 1].isDigit()) {
            pos++
            while (pos < len && (line[pos].isDigit() || line[pos] == '_')) pos++
        }

        // Scientific exponent
        if (pos < len && (line[pos] == 'e' || line[pos] == 'E')) {
            val expStart = pos
            pos++
            if (pos < len && (line[pos] == '+' || line[pos] == '-')) pos++
            if (pos < len && line[pos].isDigit()) {
                while (pos < len && (line[pos].isDigit() || line[pos] == '_')) pos++
            } else {
                pos = expStart
            }
        }

        return consumeNumberSuffix(line, pos, spec)
    }

    private fun consumeNumberSuffix(line: CharSequence, start: Int, spec: LanguageSpec): Int {
        var pos = start
        val len = line.length
        if (spec.id == KlixLanguageId.CSS) {
            if (pos < len && line[pos] == '%') return pos + 1
            while (pos < len && line[pos].isLetter()) pos++
            return pos
        }
        while (pos < len && (line[pos].lowercaseChar() in setOf('l', 'f', 'd', 'u', 'i') || line[pos].isDigit())) {
            if (line[pos].isDigit() && pos == start) break
            pos++
        }
        return pos
    }

    private fun matchOperatorLength(line: CharSequence, pos: Int): Int {
        val len = line.length
        val c1 = line[pos]
        if (c1 !in "+-*/%=!<>&|^~?:") return 0
        if (c1 == ':' && (pos + 1 >= len || line[pos + 1] != ':')) return 0
        if (c1 == '?' && pos + 1 < len && line[pos + 1] == '.') return 2

        if (pos + 2 < len) {
            val three = line.subSequence(pos, pos + 3).toString()
            if (three in setOf("===", "!==", ">>>", "<<=", ">>=", "**=", "//=")) return 3
        }
        if (pos + 1 < len) {
            val two = line.subSequence(pos, pos + 2).toString()
            if (two in setOf(
                    "==", "!=", "<=", ">=", "&&", "||", "++", "--", "+=", "-=",
                    "*=", "/=", "%=", "->", "=>", "::", "<<", ">>", "**", "//",
                    "?:", "!!", "|>", "&=", "|=", "^="
                )
            ) {
                return 2
            }
        }
        return 1
    }

    private fun isFollowedByOpenParen(line: CharSequence, start: Int): Boolean {
        var pos = start
        while (pos < line.length && line[pos].isWhitespace()) pos++
        return pos < line.length && line[pos] == '('
    }

    private fun isFollowedByColon(line: CharSequence, start: Int): Boolean {
        var pos = start
        while (pos < line.length && line[pos].isWhitespace()) pos++
        return pos < line.length && line[pos] == ':' && (pos + 1 >= line.length || line[pos + 1] != ':')
    }

    private fun isFollowedByEquals(line: CharSequence, start: Int): Boolean {
        var pos = start
        while (pos < line.length && line[pos].isWhitespace()) pos++
        return pos < line.length && line[pos] == '=' && (pos + 1 >= line.length || line[pos + 1] != '=')
    }

    private fun isIdentifierStart(ch: Char): Boolean = ch == '_' || ch.isLetter()
    private fun isIdentifierPart(ch: Char): Boolean = ch == '_' || ch.isLetterOrDigit()
    private fun isTagNameChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch in "-_:"
    private fun isHexDigit(ch: Char): Boolean = ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F'

    private fun CharSequence.startsWithAt(prefix: String, offset: Int): Boolean {
        if (offset < 0 || offset + prefix.length > length) return false
        for (i in prefix.indices) {
            if (this[offset + i] != prefix[i]) return false
        }
        return true
    }
}
