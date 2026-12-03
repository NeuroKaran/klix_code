package com.klix.code.editor

import com.klix.code.ui.components.CodeSyntaxHighlighter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxTokenizerTest {

    private fun tokensWithText(line: String, spec: LanguageSpec, state: LexerState = LexerState.Default): Pair<List<Pair<String, SyntaxTokenType>>, LexerState> {
        val result = SyntaxTokenizer.tokenizeLine(line, spec, state)
        // Verify strict ordering and bounds invariant on every call
        var prevEnd = 0
        for (token in result.tokens) {
            assertTrue("Token start ${token.start} < prevEnd $prevEnd", token.start >= prevEnd)
            assertTrue("Token end ${token.end} <= start ${token.start}", token.end > token.start)
            assertTrue("Token end ${token.end} > line length ${line.length}", token.end <= line.length)
            prevEnd = token.end
        }
        return result.tokens.map { line.substring(it.start, it.end) to it.type } to result.endState
    }

    @Test
    fun languageRegistryResolvesExtensionsAndAliases() {
        assertEquals(KlixLanguageId.PYTHON, LanguageRegistry.forExtension("py").id)
        assertEquals(KlixLanguageId.PYTHON, LanguageRegistry.forLanguageName("python3").id)
        assertEquals(KlixLanguageId.KOTLIN, LanguageRegistry.forFileName("MainActivity.kt").id)
        assertEquals(KlixLanguageId.TYPESCRIPT, LanguageRegistry.forExtension(".tsx").id)
        assertEquals(KlixLanguageId.CPP, LanguageRegistry.forLanguageName("c++").id)
        assertEquals(KlixLanguageId.PLAIN_TEXT, LanguageRegistry.forExtension("unknown_ext").id)
    }

    @Test
    fun pythonTokenizesKeywordsDecoratorsStringsNumbersAndComments() {
        val code = """
            @dataclass
            def two_sum(nums: List[int], target: int = 0x10):
                # find indices
                msg = f"hello \"world\""
                return True if len(nums) > 0 else None
        """.trimIndent()

        val lines = SyntaxTokenizer.tokenize(code, LanguageRegistry.PYTHON)
        assertEquals(5, lines.size)

        val line0 = code.lines()[0]
        assertEquals(listOf("@dataclass" to SyntaxTokenType.ANNOTATION), tokensWithText(line0, LanguageRegistry.PYTHON).first)

        val line1Tokens = tokensWithText(code.lines()[1], LanguageRegistry.PYTHON).first
        assertTrue(line1Tokens.contains("def" to SyntaxTokenType.KEYWORD))
        assertTrue(line1Tokens.contains("two_sum" to SyntaxTokenType.FUNCTION))
        assertTrue(line1Tokens.contains("List" to SyntaxTokenType.TYPE))
        assertTrue(line1Tokens.contains("int" to SyntaxTokenType.TYPE))
        assertTrue(line1Tokens.contains("0x10" to SyntaxTokenType.NUMBER))

        val line2Tokens = tokensWithText(code.lines()[2], LanguageRegistry.PYTHON).first
        assertEquals(listOf("# find indices" to SyntaxTokenType.COMMENT), line2Tokens)

        val line3Tokens = tokensWithText(code.lines()[3], LanguageRegistry.PYTHON).first
        assertTrue(line3Tokens.contains("""f"hello \"world\""""" to SyntaxTokenType.STRING))

        val line4Tokens = tokensWithText(code.lines()[4], LanguageRegistry.PYTHON).first
        assertTrue(line4Tokens.contains("return" to SyntaxTokenType.KEYWORD))
        assertTrue(line4Tokens.contains("True" to SyntaxTokenType.CONSTANT))
        assertTrue(line4Tokens.contains("len" to SyntaxTokenType.FUNCTION))
        assertTrue(line4Tokens.contains("None" to SyntaxTokenType.CONSTANT))
    }

    @Test
    fun multilineTripleStringsAndBlockCommentsCarryStateAcrossLines() {
        val pyLines = listOf(
            "doc = \"\"\"start of doc",
            "still inside docstring",
            "end of doc\"\"\" + 'ok'"
        )
        val (t0, s0) = tokensWithText(pyLines[0], LanguageRegistry.PYTHON)
        assertTrue(s0 is LexerState.InTripleString)
        assertTrue(t0.contains("\"\"\"start of doc" to SyntaxTokenType.STRING))

        val (t1, s1) = tokensWithText(pyLines[1], LanguageRegistry.PYTHON, s0)
        assertTrue(s1 is LexerState.InTripleString)
        assertEquals(listOf("still inside docstring" to SyntaxTokenType.STRING), t1)

        val (t2, s2) = tokensWithText(pyLines[2], LanguageRegistry.PYTHON, s1)
        assertEquals(LexerState.Default, s2)
        assertTrue(t2.contains("end of doc\"\"\"" to SyntaxTokenType.STRING))
        assertTrue(t2.contains("'ok'" to SyntaxTokenType.STRING))

        val ktLines = listOf(
            "/* multi-line",
            " * comment",
            " */ val x = 42"
        )
        val (_, cs0) = tokensWithText(ktLines[0], LanguageRegistry.KOTLIN)
        assertTrue(cs0 is LexerState.InBlockComment)
        val (_, cs1) = tokensWithText(ktLines[1], LanguageRegistry.KOTLIN, cs0)
        assertTrue(cs1 is LexerState.InBlockComment)
        val (ct2, cs2) = tokensWithText(ktLines[2], LanguageRegistry.KOTLIN, cs1)
        assertEquals(LexerState.Default, cs2)
        assertTrue(ct2.contains(" */" to SyntaxTokenType.COMMENT))
        assertTrue(ct2.contains("val" to SyntaxTokenType.KEYWORD))
        assertTrue(ct2.contains("42" to SyntaxTokenType.NUMBER))
    }

    @Test
    fun jsonDistinguishesKeysFromStringValues() {
        val line = """  "name": "klix", "count": 3, "active": true"""
        val tokens = tokensWithText(line, LanguageRegistry.JSON).first
        assertTrue(tokens.contains("\"name\"" to SyntaxTokenType.ATTRIBUTE))
        assertTrue(tokens.contains("\"klix\"" to SyntaxTokenType.STRING))
        assertTrue(tokens.contains("\"count\"" to SyntaxTokenType.ATTRIBUTE))
        assertTrue(tokens.contains("3" to SyntaxTokenType.NUMBER))
        assertTrue(tokens.contains("true" to SyntaxTokenType.CONSTANT))
    }

    @Test
    fun htmlTokenizesTagsAndAttributes() {
        val line = """<div class="card" id="main">hello</div>"""
        val tokens = tokensWithText(line, LanguageRegistry.HTML).first
        assertTrue(tokens.contains("<div" to SyntaxTokenType.TAG))
        assertTrue(tokens.contains("class" to SyntaxTokenType.ATTRIBUTE))
        assertTrue(tokens.contains("\"card\"" to SyntaxTokenType.STRING))
        assertTrue(tokens.contains("</div" to SyntaxTokenType.TAG))
    }

    @Test
    fun cppPreprocessorAndShellVariablesTokenizeCorrectly() {
        val cppTokens = tokensWithText("#include <iostream> // stdio", LanguageRegistry.CPP).first
        assertTrue(cppTokens.contains("#include <iostream> " to SyntaxTokenType.ANNOTATION))
        assertTrue(cppTokens.contains("// stdio" to SyntaxTokenType.COMMENT))

        val shTokens = tokensWithText("echo \"Hi \$USER \${HOME}\"", LanguageRegistry.SHELL).first
        assertTrue(shTokens.contains("echo" to SyntaxTokenType.FUNCTION))
        assertTrue(shTokens.any { it.second == SyntaxTokenType.STRING })
    }

    @Test
    fun sqlCaseInsensitiveKeywordsAndLineComments() {
        val tokens = tokensWithText("select id, name FROM users -- active only", LanguageRegistry.SQL).first
        assertTrue(tokens.contains("select" to SyntaxTokenType.KEYWORD))
        assertTrue(tokens.contains("FROM" to SyntaxTokenType.KEYWORD))
        assertTrue(tokens.contains("-- active only" to SyntaxTokenType.COMMENT))
    }

    @Test
    fun codeSyntaxHighlighterPreservesExactTextAndAppliesSpans() {
        val snippet = "def greet(name):\n    return \"hi \" + name"
        val annotated = CodeSyntaxHighlighter.highlight(snippet, "python", isDark = true)
        assertEquals(snippet, annotated.text)
        assertTrue(annotated.spanStyles.isNotEmpty())
    }
}

