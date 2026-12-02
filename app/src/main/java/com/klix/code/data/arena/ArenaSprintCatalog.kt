package com.klix.code.data.arena

import com.klix.code.data.challenges.ChallengeCatalog
import com.klix.code.data.challenges.ChallengeDifficulty
import com.klix.code.data.challenges.ChallengeLanguage
import com.klix.code.data.challenges.ChallengeTestCase
import com.klix.code.data.challenges.CodingChallenge
import java.util.Random

object ArenaSprintCatalog {

    private val extraSprintChallenges: List<CodingChallenge> = listOf(
        CodingChallenge(
            id = "reverse_words",
            title = "Reverse Words",
            shortTitle = "Reverse Words",
            description = "Reverse the word order in a sentence while collapsing extra whitespace.",
            difficulty = ChallengeDifficulty.EASY,
            estimatedMinutes = 2,
            language = ChallengeLanguage.PYTHON,
            fileName = "reverse_words.py",
            previewSnippet = """
                reverse_words("hello klix arena")
                # -> "arena klix hello"
            """.trimIndent(),
            entrySymbol = "reverse_words",
            starterCode = """
                def reverse_words(sentence):
                    # Return words in reverse order separated by a single space.
                    # TODO: split sentence into words and reverse them
                    return ""


                if __name__ == "__main__":
                    print(reverse_words("hello klix arena"))
            """.trimIndent(),
            testCases = listOf(
                ChallengeTestCase(
                    id = "basic_sentence",
                    name = "Basic 3-word sentence",
                    setupAndCallPython = "_actual = mod.reverse_words('hello klix arena'); _expected = 'arena klix hello'; _ok = _actual == _expected",
                    expectedDisplay = "'arena klix hello'"
                ),
                ChallengeTestCase(
                    id = "extra_spaces",
                    name = "Leading and extra spaces",
                    setupAndCallPython = "_actual = mod.reverse_words('  code   fast  '); _expected = 'fast code'; _ok = _actual == _expected",
                    expectedDisplay = "'fast code'"
                ),
                ChallengeTestCase(
                    id = "single_word",
                    name = "Single word",
                    setupAndCallPython = "_actual = mod.reverse_words('klix'); _expected = 'klix'; _ok = _actual == _expected",
                    expectedDisplay = "'klix'"
                )
            )
        ),
        CodingChallenge(
            id = "valid_anagram",
            title = "Valid Anagram",
            shortTitle = "Anagram",
            description = "Return True if two strings contain the exact same characters in any order.",
            difficulty = ChallengeDifficulty.EASY,
            estimatedMinutes = 2,
            language = ChallengeLanguage.PYTHON,
            fileName = "valid_anagram.py",
            previewSnippet = """
                is_anagram("listen", "silent")
                # -> True
            """.trimIndent(),
            entrySymbol = "is_anagram",
            starterCode = """
                def is_anagram(a, b):
                    # Return True if a and b are anagrams, False otherwise.
                    # TODO: compare character counts of a and b
                    return False


                if __name__ == "__main__":
                    print(is_anagram("listen", "silent"))
            """.trimIndent(),
            testCases = listOf(
                ChallengeTestCase(
                    id = "anagram_true",
                    name = "'listen' vs 'silent'",
                    setupAndCallPython = "_actual = mod.is_anagram('listen', 'silent'); _expected = True; _ok = _actual == _expected",
                    expectedDisplay = "True"
                ),
                ChallengeTestCase(
                    id = "anagram_false",
                    name = "'rat' vs 'car'",
                    setupAndCallPython = "_actual = mod.is_anagram('rat', 'car'); _expected = False; _ok = _actual == _expected",
                    expectedDisplay = "False"
                ),
                ChallengeTestCase(
                    id = "anagram_lengths",
                    name = "Different lengths 'ab' vs 'a'",
                    setupAndCallPython = "_actual = mod.is_anagram('ab', 'a'); _expected = False; _ok = _actual == _expected",
                    expectedDisplay = "False"
                )
            )
        ),
        CodingChallenge(
            id = "missing_number",
            title = "Missing Number",
            shortTitle = "Missing #",
            description = "Given n distinct numbers from 0..n, return the one number missing from the list.",
            difficulty = ChallengeDifficulty.MEDIUM,
            estimatedMinutes = 3,
            language = ChallengeLanguage.PYTHON,
            fileName = "missing_number.py",
            previewSnippet = """
                missing_number([3, 0, 1])
                # -> 2
            """.trimIndent(),
            entrySymbol = "missing_number",
            starterCode = """
                def missing_number(nums):
                    # Return the single number in 0..len(nums) missing from nums.
                    # TODO: compute expected sum minus actual sum
                    return 0


                if __name__ == "__main__":
                    print(missing_number([3, 0, 1]))
            """.trimIndent(),
            testCases = listOf(
                ChallengeTestCase(
                    id = "missing_middle",
                    name = "[3, 0, 1] -> 2",
                    setupAndCallPython = "_actual = mod.missing_number([3, 0, 1]); _expected = 2; _ok = _actual == _expected",
                    expectedDisplay = "2"
                ),
                ChallengeTestCase(
                    id = "missing_end",
                    name = "[0, 1] -> 2",
                    setupAndCallPython = "_actual = mod.missing_number([0, 1]); _expected = 2; _ok = _actual == _expected",
                    expectedDisplay = "2"
                ),
                ChallengeTestCase(
                    id = "missing_larger",
                    name = "[9,6,4,2,3,5,7,0,1] -> 8",
                    setupAndCallPython = "_actual = mod.missing_number([9, 6, 4, 2, 3, 5, 7, 0, 1]); _expected = 8; _ok = _actual == _expected",
                    expectedDisplay = "8"
                )
            )
        )
    )

    val allChallenges: List<CodingChallenge> = ChallengeCatalog.dailyChallenges + extraSprintChallenges

    fun findById(id: String?): CodingChallenge? =
        if (id == null) null else allChallenges.find { it.id == id }

    fun pickBySeed(seed: Long): CodingChallenge {
        val rng = Random(seed)
        return allChallenges[rng.nextInt(allChallenges.size)]
    }
}

