package com.klix.code.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndentationEngineTest {

    @Test
    fun preservesLeadingIndentationOnPlainLines() {
        val res = IndentationEngine.computeNewlineIndent(
            lineText = "    val x = 10",
            cursorColumn = 14,
            spec = LanguageRegistry.KOTLIN
        )
        assertEquals("\n    ", res.insertText)
        assertEquals(0, res.cursorShiftLeft)
    }

    @Test
    fun pythonIndentsAfterColonAndIgnoresColonInStringOrComment() {
        val afterDef = IndentationEngine.computeNewlineIndent(
            lineText = "def solve(nums):",
            cursorColumn = 16,
            spec = LanguageRegistry.PYTHON
        )
        assertEquals("\n    ", afterDef.insertText)

        val afterDefWithComment = IndentationEngine.computeNewlineIndent(
            lineText = "    if n > 0: # positive",
            cursorColumn = 24,
            spec = LanguageRegistry.PYTHON
        )
        assertEquals("\n        ", afterDefWithComment.insertText)

        val colonInString = IndentationEngine.computeNewlineIndent(
            lineText = "    label = \"a:b:\"",
            cursorColumn = 18,
            spec = LanguageRegistry.PYTHON
        )
        assertEquals("\n    ", colonInString.insertText)
    }

    @Test
    fun pythonDedentsAfterReturnBreakContinuePassRaise() {
        val afterReturn = IndentationEngine.computeNewlineIndent(
            lineText = "        return ans",
            cursorColumn = 18,
            spec = LanguageRegistry.PYTHON
        )
        assertEquals("\n    ", afterReturn.insertText)

        val afterTopLevelPass = IndentationEngine.computeNewlineIndent(
            lineText = "pass",
            cursorColumn = 4,
            spec = LanguageRegistry.PYTHON
        )
        assertEquals("\n", afterTopLevelPass.insertText)
    }

    @Test
    fun splitsMatchingDelimitersWithInnerIndentAndShiftLeft() {
        val braceSplit = IndentationEngine.computeNewlineIndent(
            lineText = "    if (ok) {}",
            cursorColumn = 13,
            spec = LanguageRegistry.KOTLIN
        )
        assertEquals("\n        \n    ", braceSplit.insertText)
        assertEquals(5, braceSplit.cursorShiftLeft)

        val jsSplit = IndentationEngine.computeNewlineIndent(
            lineText = "  const arr = []",
            cursorColumn = 15,
            spec = LanguageRegistry.JAVASCRIPT
        )
        assertEquals("\n    \n  ", jsSplit.insertText)
        assertEquals(3, jsSplit.cursorShiftLeft)
    }

    @Test
    fun htmlIndentsOpeningTagsSplitsMatchingTagsAndSkipsVoidTags() {
        val openDiv = IndentationEngine.computeNewlineIndent(
            lineText = "  <div class=\"box\">",
            cursorColumn = 19,
            spec = LanguageRegistry.HTML
        )
        assertEquals("\n    ", openDiv.insertText)

        val splitDiv = IndentationEngine.computeNewlineIndent(
            lineText = "  <div></div>",
            cursorColumn = 7,
            spec = LanguageRegistry.HTML
        )
        assertEquals("\n    \n  ", splitDiv.insertText)
        assertEquals(3, splitDiv.cursorShiftLeft)

        val voidBr = IndentationEngine.computeNewlineIndent(
            lineText = "  <br>",
            cursorColumn = 6,
            spec = LanguageRegistry.HTML
        )
        assertEquals("\n  ", voidBr.insertText)
    }

    @Test
    fun formatIndentationReindentsBraceBasedCodeIgnoringBracesInStringsAndComments() {
        val messy = """
            fun demo() {
            val s = "{ not a block }"
            // { comment brace
            if (true) {
            println(s)
            }
            }
        """.trimIndent()

        val expected = """
            fun demo() {
                val s = "{ not a block }"
                // { comment brace
                if (true) {
                    println(s)
                }
            }
        """.trimIndent()

        assertEquals(expected, IndentationEngine.formatIndentation(messy, LanguageRegistry.KOTLIN))
    }

    @Test
    fun formatIndentationReindentsHtml() {
        val messy = """
            <div>
            <p>
            Hello
            </p>
            <img src="a.png">
            </div>
        """.trimIndent()

        val expected = """
            <div>
              <p>
                Hello
              </p>
              <img src="a.png">
            </div>
        """.trimIndent()

        assertEquals(expected, IndentationEngine.formatIndentation(messy, LanguageRegistry.HTML))
    }

    @Test
    fun computeCodeBlocksFindsBraceAndPythonBlocks() {
        val ktLines = listOf(
            "fun main() {",
            "    if (true) {",
            "        println(1)",
            "    }",
            "}"
        )
        val ktBlocks = IndentationEngine.computeCodeBlocks(ktLines, LanguageRegistry.KOTLIN)
        assertEquals(2, ktBlocks.size)
        assertTrue(ktBlocks.any { it.startLine == 1 && it.endLine == 3 })
        assertTrue(ktBlocks.any { it.startLine == 0 && it.endLine == 4 })

        val pyLines = listOf(
            "def f(x):",
            "    if x > 0:",
            "        return x",
            "    return 0"
        )
        val pyBlocks = IndentationEngine.computeCodeBlocks(pyLines, LanguageRegistry.PYTHON)
        assertEquals(2, pyBlocks.size)
        assertTrue(pyBlocks.any { it.startLine == 1 && it.endLine == 2 })
        assertTrue(pyBlocks.any { it.startLine == 0 && it.endLine == 3 })
    }
}

