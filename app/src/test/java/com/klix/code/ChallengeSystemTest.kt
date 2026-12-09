package com.klix.code

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import com.klix.code.data.agent.execution.CommandResult
import com.klix.code.data.agent.execution.ExecutionProvider
import com.klix.code.data.arena.ArenaSprintCatalog
import com.klix.code.data.challenges.ChallengeCatalog
import com.klix.code.data.challenges.ChallengeDifficulty
import com.klix.code.data.challenges.ChallengeEvaluator
import com.klix.code.data.challenges.ChallengeProgress
import com.klix.code.data.challenges.ChallengeRepositoryImpl
import com.klix.code.data.challenges.ChallengeSubmissionRecord
import com.klix.code.data.challenges.ChallengeTestResult
import com.klix.code.data.challenges.CodingChallenge
import com.klix.code.data.stats.StreakManager
import com.klix.code.ui.viewmodel.ChallengeViewModel
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ChallengeSystemTest {

    private lateinit var tempRoot: File
    private lateinit var workspaceDir: File
    private lateinit var mockApp: Application

    @Before
    fun setup() {
        tempRoot = File(System.getProperty("java.io.tmpdir"), "klix_challenge_test_${System.currentTimeMillis()}")
        tempRoot.mkdirs()
        workspaceDir = File(tempRoot, "workspace").apply { mkdirs() }
        mockApp = mock(Application::class.java)
        `when`(mockApp.filesDir).thenReturn(tempRoot)
        `when`(mockApp.applicationContext).thenReturn(mockApp)
    }

    private fun mockUri(file: File): Uri {
        val uri = mock(Uri::class.java)
        `when`(uri.scheme).thenReturn("file")
        `when`(uri.path).thenReturn(file.absolutePath)
        `when`(uri.toString()).thenReturn("file://${file.absolutePath}")
        return uri
    }

    @Test
    fun testCatalogCoversAllDifficultyLevelsWithExpectedPoints() {
        val challenges = ChallengeCatalog.dailyChallenges
        assertEquals(33, challenges.size)

        val veryEasy = challenges.filter { it.difficulty == ChallengeDifficulty.VERY_EASY }
        val easy = challenges.filter { it.difficulty == ChallengeDifficulty.EASY }
        val medium = challenges.filter { it.difficulty == ChallengeDifficulty.MEDIUM }

        assertEquals(15, veryEasy.size)
        assertEquals(17, easy.size)
        assertEquals(1, medium.size)
        assertTrue(veryEasy.all { it.points == 25 })
        assertTrue(easy.all { it.points == 50 })
        assertTrue(medium.all { it.points == 100 })
        assertEquals(200, ChallengeDifficulty.HARD.points)

        assertEquals(challenges.size, challenges.map { it.id }.toSet().size)
        assertEquals(challenges.size, challenges.map { it.fileName }.toSet().size)
        assertEquals(
            ArenaSprintCatalog.allChallenges.size,
            ArenaSprintCatalog.allChallenges.map { it.id }.toSet().size
        )
        assertEquals(
            ArenaSprintCatalog.allChallenges.size,
            ArenaSprintCatalog.allChallenges.map { it.fileName }.toSet().size
        )
        assertTrue(challenges.all { it.starterCode.isNotBlank() && it.previewSnippet.isNotBlank() && it.testCases.size >= 3 })
    }

    @Test
    fun testRepositoryPersistenceRoundTrip() {
        val storageFile = File(tempRoot, "challenges_progress.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)

        val progress = ChallengeProgress(
            challengeId = "two_sum_on",
            trackedCode = "def two_sum(nums, target): return [0, 1]",
            lastOutput = "[0, 1]",
            lastStderr = "",
            lastExitCode = 0,
            lastExecutionTimeMs = 42L,
            lastRunAt = 123456789L,
            passedTests = 4,
            totalTests = 4,
            testResults = listOf(
                ChallengeTestResult("basic", "Basic pair", true, "[0, 1]", "[0, 1]")
            ),
            isSolved = true,
            solvedAt = 123456789L,
            pointsEarned = 50,
            attemptCount = 2,
            history = listOf(
                ChallengeSubmissionRecord(
                    timestamp = 123456789L,
                    code = "def two_sum(nums, target): return [0, 1]",
                    output = "[0, 1]",
                    stderr = "",
                    exitCode = 0,
                    passedTests = 4,
                    totalTests = 4,
                    solved = true,
                    executionTimeMs = 42L
                )
            )
        )

        repo.saveChallengeProgress(progress)

        val reloaded = ChallengeRepositoryImpl(mockApp, storageFile).loadProgress()
        val loaded = reloaded["two_sum_on"]
        assertNotNull(loaded)
        assertEquals(progress.trackedCode, loaded?.trackedCode)
        assertEquals("[0, 1]", loaded?.lastOutput)
        assertEquals(0, loaded?.lastExitCode)
        assertEquals(4, loaded?.passedTests)
        assertEquals(4, loaded?.totalTests)
        assertTrue(loaded?.isSolved == true)
        assertEquals(50, loaded?.pointsEarned)
        assertEquals(2, loaded?.attemptCount)
        assertEquals(1, loaded?.testResults?.size)
        assertEquals(1, loaded?.history?.size)
    }

    @Test
    fun testParseVerificationOutputAndRuntimeMissingDetection() {
        val twoSum = ChallengeCatalog.findById("two_sum_on")!!
        val stdout = buildString {
            appendLine("__KLIX_TEST_JSON__:{\"idx\":0,\"ok\":true,\"actual\":\"[0, 1]\"}")
            appendLine("__KLIX_TEST_JSON__:{\"idx\":1,\"ok\":false,\"actual\":\"[0, 2]\"}")
            appendLine("__KLIX_TEST_JSON__:{\"idx\":2,\"ok\":true,\"actual\":\"[0, 1]\"}")
            appendLine("__KLIX_TEST_JSON__:{\"idx\":3,\"ok\":true,\"actual\":\"[0, 2]\"}")
        }

        val results = ChallengeEvaluator.parseVerificationOutput(twoSum, stdout, "", 0)
        assertEquals(4, results.size)
        assertTrue(results[0].passed)
        assertFalse(results[1].passed)
        assertEquals("[0, 2]", results[1].actual)
        assertTrue(results[2].passed)
        assertTrue(results[3].passed)

        assertTrue(ChallengeEvaluator.isRuntimeMissing(127, "sh: python3: not found", twoSum.language))
        assertFalse(ChallengeEvaluator.isRuntimeMissing(1, "NameError: name 'x' is not defined", twoSum.language))
    }

    @Test
    fun testEvaluatorRunsTracksOutputAndCleansVerifier() = runBlocking {
        val twoSum = ChallengeCatalog.findById("two_sum_on")!!
        val challengeFile = File(workspaceDir, twoSum.relativeWorkspacePath)
        val recordedCommands = mutableListOf<String>()

        val fakeProvider = object : ExecutionProvider {
            override fun getTierName(): String = "Fake"
            override fun isAvailable(): Boolean = true
            override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
                recordedCommands.add(command)
                return if (command.contains(".klix_verify_")) {
                    CommandResult(
                        exitCode = 0,
                        stdout = (0 until twoSum.testCases.size).joinToString("\n") { idx ->
                            "__KLIX_TEST_JSON__:{\"idx\":$idx,\"ok\":true,\"actual\":\"ok\"}"
                        },
                        stderr = "",
                        executionTimeMs = 15L
                    )
                } else {
                    CommandResult(
                        exitCode = 0,
                        stdout = "[0, 1]",
                        stderr = "",
                        executionTimeMs = 10L
                    )
                }
            }
        }

        val code = """
            def two_sum(nums, target):
                seen = {}
                for i, n in enumerate(nums):
                    if target - n in seen:
                        return [seen[target - n], i]
                    seen[n] = i
                return []
            print(two_sum([2, 7, 11, 15], 9))
        """.trimIndent()

        val outcome = ChallengeEvaluator(fakeProvider).evaluate(
            challenge = twoSum,
            code = code,
            challengeFile = challengeFile,
            sandboxWorkingDir = workspaceDir.absolutePath
        )

        assertTrue(outcome.allPassed)
        assertEquals(4, outcome.passedCount)
        assertEquals("[0, 1]", outcome.stdout)
        assertEquals(2, recordedCommands.size)
        assertEquals(code, challengeFile.readText(Charsets.UTF_8))
        assertFalse(
            "Temporary verifier script must be deleted after evaluation",
            File(challengeFile.parentFile, ".klix_verify_${twoSum.id}.py").exists()
        )
    }

    @Test
    fun testViewModelTracksCodeOutputAndAwardsDifficultyPointsOnce() = runBlocking {
        val storageFile = File(tempRoot, "vm_progress.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)

        var shouldPassTests = false
        val fakeProvider = object : ExecutionProvider {
            override fun getTierName(): String = "Fake"
            override fun isAvailable(): Boolean = true
            override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
                return if (command.contains(".klix_verify_")) {
                    val chId = if (command.contains("palindrome")) "palindrome_check"
                    else if (command.contains("fizz_buzz")) "fizz_buzz"
                    else "two_sum_on"
                    val ch = ChallengeCatalog.findById(chId)!!
                    val out = (0 until ch.testCases.size).joinToString("\n") { idx ->
                        "__KLIX_TEST_JSON__:{\"idx\":$idx,\"ok\":$shouldPassTests,\"actual\":\"res\"}"
                    }
                    CommandResult(exitCode = 0, stdout = out, stderr = "", executionTimeMs = 12L)
                } else {
                    CommandResult(
                        exitCode = 0,
                        stdout = if (shouldPassTests) "[0, 1]" else "[]",
                        stderr = "",
                        executionTimeMs = 8L
                    )
                }
            }
        }

        val vm = ChallengeViewModel(
            application = mockApp,
            repository = repo,
            executionProvider = fakeProvider,
            scopeOverride = CoroutineScope(Dispatchers.Unconfined)
        )

        // 1. Prepare Easy challenge ("two_sum_on" -> 50 pts)
        val twoSumFile = vm.prepareChallengeFile("two_sum_on", workspaceDir)!!
        assertTrue(twoSumFile.exists())
        assertEquals("two_sum_on", vm.activeChallengeId.value)

        // Track edited code via URI
        val twoSumUri = mockUri(twoSumFile)
        val draftCode = "def two_sum(nums, target):\n    return []\nprint([])"
        vm.onCodeChanged(twoSumUri, draftCode)
        assertEquals(draftCode, vm.profileState.value.progressById["two_sum_on"]?.trackedCode)

        // 2. Failing attempt tracks output & attempt count without awarding points
        val failLatch = CountDownLatch(1)
        shouldPassTests = false
        vm.verifyAndRunChallenge("two_sum_on", draftCode, twoSumFile, workspaceDir.absolutePath) {
            failLatch.countDown()
        }
        assertTrue(failLatch.await(3, TimeUnit.SECONDS))
        Thread.sleep(50)

        val failedState = vm.profileState.value
        assertEquals(0, failedState.totalPoints)
        assertEquals(0, failedState.solvedCount)
        assertEquals("[]", failedState.progressById["two_sum_on"]?.lastOutput)
        assertEquals(1, failedState.progressById["two_sum_on"]?.attemptCount)
        assertNull(vm.rewardEvent.value)

        // 3. Solving Easy challenge awards +50 pts and emits rewardEvent
        val passLatch = CountDownLatch(1)
        shouldPassTests = true
        val solvedCode = "def two_sum(nums, target): return [0, 1]\nprint([0, 1])"
        vm.verifyAndRunChallenge("two_sum_on", solvedCode, twoSumFile, workspaceDir.absolutePath) {
            passLatch.countDown()
        }
        assertTrue(passLatch.await(3, TimeUnit.SECONDS))
        Thread.sleep(50)

        val solvedState = vm.profileState.value
        assertEquals(50, solvedState.totalPoints)
        assertEquals(1, solvedState.solvedCount)
        assertEquals("[0, 1]", solvedState.progressById["two_sum_on"]?.lastOutput)
        assertEquals(solvedCode, solvedState.progressById["two_sum_on"]?.trackedCode)
        assertEquals(2, solvedState.progressById["two_sum_on"]?.attemptCount)
        assertNotNull(vm.rewardEvent.value)
        assertEquals(50, vm.rewardEvent.value?.pointsAwarded)
        vm.dismissRewardEvent()

        // 4. Re-running Easy challenge again must NOT double-award points
        val repeatLatch = CountDownLatch(1)
        vm.verifyAndRunChallenge("two_sum_on", solvedCode, twoSumFile, workspaceDir.absolutePath) {
            repeatLatch.countDown()
        }
        assertTrue(repeatLatch.await(3, TimeUnit.SECONDS))
        Thread.sleep(50)
        assertEquals(50, vm.profileState.value.totalPoints)
        assertNull(vm.rewardEvent.value)

        // 5. Solving Medium challenge ("fizz_buzz" -> +100 pts) accumulates 150 total pts
        val fizzFile = vm.prepareChallengeFile("fizz_buzz", workspaceDir)!!
        val medLatch = CountDownLatch(1)
        vm.verifyAndRunChallenge("fizz_buzz", "def fizz_buzz(n): return []", fizzFile, workspaceDir.absolutePath) {
            medLatch.countDown()
        }
        assertTrue(medLatch.await(3, TimeUnit.SECONDS))
        Thread.sleep(50)

        assertEquals(150, vm.profileState.value.totalPoints)
        assertEquals(2, vm.profileState.value.solvedCount)
        assertEquals(100, vm.rewardEvent.value?.pointsAwarded)
    }

    @Test
    fun testPythonVerifierScriptsWorkEndToEndWithRealPythonWhenAvailable() = runBlocking {
        val pythonCmd = listOf("python3", "python").firstOrNull { cmd ->
            try {
                val p = ProcessBuilder(cmd, "--version").start()
                p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0
            } catch (_: Exception) {
                false
            }
        } ?: return@runBlocking

        val realProvider = object : ExecutionProvider {
            override fun getTierName(): String = "HostPython"
            override fun isAvailable(): Boolean = true
            override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
                val fixed = if (command.startsWith("python3 ")) {
                    command.replaceFirst("python3 ", "$pythonCmd ")
                } else {
                    command
                }
                val isWin = (System.getProperty("os.name") ?: "").lowercase().contains("win")
                val pb = if (isWin) {
                    ProcessBuilder("cmd", "/c", fixed)
                } else {
                    ProcessBuilder("sh", "-c", fixed)
                }
                if (workingDir != null) pb.directory(File(workingDir))
                val p = pb.start()
                val out = p.inputStream.bufferedReader().readText()
                val err = p.errorStream.bufferedReader().readText()
                p.waitFor(10, TimeUnit.SECONDS)
                return CommandResult(p.exitValue(), out.trim(), err.trim(), 10L)
            }
        }

        val evaluator = ChallengeEvaluator(realProvider)

        val solutions = mapOf(
            "two_sum_on" to """
                def two_sum(nums, target):
                    seen = {}
                    for i, x in enumerate(nums):
                        if target - x in seen:
                            return [seen[target - x], i]
                        seen[x] = i
                    return []
                print(two_sum([2, 7, 11, 15], 9))
            """.trimIndent(),
            "palindrome_check" to """
                def is_palindrome(word):
                    return word == word[::-1]
                print(is_palindrome("racecar"))
            """.trimIndent(),
            "fizz_buzz" to """
                def fizz_buzz(n):
                    res = []
                    for i in range(1, n + 1):
                        if i % 15 == 0:
                            res.append("FizzBuzz")
                        elif i % 3 == 0:
                            res.append("Fizz")
                        elif i % 5 == 0:
                            res.append("Buzz")
                        else:
                            res.append(str(i))
                    return res
                print(fizz_buzz(5))
            """.trimIndent(),
            "sum_two_numbers" to "def add_numbers(a, b):\n    return a + b\nprint(add_numbers(2, 3))",
            "is_even_number" to "def is_even(n):\n    return n % 2 == 0\nprint(is_even(4))",
            "count_vowels" to "def count_vowels(text):\n    return sum(1 for c in text.lower() if c in 'aeiou')\nprint(count_vowels('klix code'))",
            "square_number" to "def square(n):\n    return n * n\nprint(square(5))",
            "reverse_string" to "def reverse_str(s):\n    return s[::-1]\nprint(reverse_str('klix'))",
            "find_largest" to "def find_max(nums):\n    best = nums[0]\n    for x in nums:\n        if x > best:\n            best = x\n    return best\nprint(find_max([3, 9, 2, 7]))",
            "max_of_two" to "def max_two(a, b):\n    return a if a >= b else b\nprint(max_two(3, 9))",
            "greet_user" to "def greet(name):\n    return f'Hello, {name}!'\nprint(greet('Klix'))",
            "factorial_calc" to "def factorial(n):\n    ans = 1\n    for i in range(2, n + 1):\n        ans *= i\n    return ans\nprint(factorial(5))",
            "string_length" to "def str_length(text):\n    return len(text)\nprint(str_length('klix'))",
            "celsius_to_fahrenheit" to "def c_to_f(c):\n    return (c * 9 / 5) + 32\nprint(c_to_f(100))",
            "filter_evens" to "def filter_evens(nums):\n    return [x for x in nums if x % 2 == 0]\nprint(filter_evens([1, 2, 3, 4, 6]))",
            "first_and_last" to "def first_last(items):\n    return [items[0], items[-1]]\nprint(first_last([10, 20, 30]))",
            "sum_list_items" to "def sum_list(nums):\n    return sum(nums)\nprint(sum_list([1, 2, 3, 4]))",
            "count_word_occurrences" to "def count_words(sentence):\n    return len(sentence.split())\nprint(count_words('hello klix code'))",
            "absolute_value" to "def abs_val(n):\n    return -n if n < 0 else n\nprint(abs_val(-9))",
            "double_list" to "def double_all(nums):\n    return [x * 2 for x in nums]\nprint(double_all([1, 2, 3]))",
            "is_prime_number" to "def is_prime(n):\n    if n < 2:\n        return False\n    d = 2\n    while d * d <= n:\n        if n % d == 0:\n            return False\n        d += 1\n    return True\nprint(is_prime(17))",
            "repeat_string" to "def repeat_text(text, times):\n    return text * times\nprint(repeat_text('ha', 3))",
            "last_digit" to "def last_digit(n):\n    return abs(n) % 10\nprint(last_digit(123))",
            "fibonacci_nth" to "def fibonacci(n):\n    a, b = 0, 1\n    for _ in range(n):\n        a, b = b, a + b\n    return a\nprint(fibonacci(6))",
            "minutes_to_seconds" to "def to_seconds(minutes):\n    return minutes * 60\nprint(to_seconds(5))",
            "remove_duplicates_ordered" to "def unique_items(items):\n    seen = set()\n    out = []\n    for x in items:\n        if x not in seen:\n            seen.add(x)\n            out.append(x)\n    return out\nprint(unique_items([1, 2, 2, 3, 1, 4]))",
            "sum_of_digits" to "def sum_digits(n):\n    return sum(int(d) for d in str(abs(n)))\nprint(sum_digits(123))",
            "second_largest" to "def second_largest(nums):\n    uniq = sorted(set(nums))\n    return uniq[-2] if len(uniq) >= 2 else None\nprint(second_largest([10, 20, 4, 45]))",
            "merge_sorted_lists" to "def merge_sorted(a, b):\n    return sorted(a + b)\nprint(merge_sorted([1, 3, 5], [2, 4, 6]))",
            "char_frequency" to "def char_frequency(text):\n    freq = {}\n    for ch in text:\n        freq[ch] = freq.get(ch, 0) + 1\n    return freq\nprint(char_frequency('aba'))",
            "title_case_words" to "def to_title_case(sentence):\n    return ' '.join(w.capitalize() for w in sentence.split())\nprint(to_title_case('hello WORLD'))",
            "gcd_two_numbers" to "def gcd(a, b):\n    a, b = abs(a), abs(b)\n    while b:\n        a, b = b, a % b\n    return a\nprint(gcd(12, 18))",
            "balanced_parens" to "def is_balanced(s):\n    bal = 0\n    for ch in s:\n        if ch == '(':\n            bal += 1\n        elif ch == ')':\n            bal -= 1\n            if bal < 0:\n                return False\n    return bal == 0\nprint(is_balanced('(())()'))"
        )

        assertEquals(ChallengeCatalog.dailyChallenges.size, solutions.size)

        for (challenge in ChallengeCatalog.dailyChallenges) {
            val targetFile = File(workspaceDir, challenge.relativeWorkspacePath)

            // 1. Starter code must NEVER accidentally pass all test cases
            val starterOutcome = evaluator.evaluate(
                challenge = challenge,
                code = challenge.starterCode,
                challengeFile = targetFile,
                sandboxWorkingDir = workspaceDir.absolutePath
            )
            assertFalse(
                "Starter code for ${challenge.id} must not pass all tests",
                starterOutcome.allPassed
            )

            // 2. Real reference solution must pass every single test case
            val sol = solutions[challenge.id]!!
            val outcome = evaluator.evaluate(
                challenge = challenge,
                code = sol,
                challengeFile = targetFile,
                sandboxWorkingDir = workspaceDir.absolutePath
            )
            assertTrue(
                "Expected ${challenge.id} to pass all cases, stderr=${outcome.stderr}, results=${outcome.testResults}",
                outcome.allPassed
            )
        }

        // 3. Verify strict type validation rejects int 1/0 for bool return and bool True for int return
        val isEven = ChallengeCatalog.findById("is_even_number")!!
        val badBoolOutcome = evaluator.evaluate(
            challenge = isEven,
            code = "def is_even(n):\n    return 1 if n % 2 == 0 else 0",
            challengeFile = File(workspaceDir, isEven.relativeWorkspacePath),
            sandboxWorkingDir = workspaceDir.absolutePath
        )
        assertFalse("Returning 1/0 instead of bool must fail strict validation", badBoolOutcome.allPassed)

        val countVowels = ChallengeCatalog.findById("count_vowels")!!
        val badIntOutcome = evaluator.evaluate(
            challenge = countVowels,
            code = "def count_vowels(text):\n    return True",
            challengeFile = File(workspaceDir, countVowels.relativeWorkspacePath),
            sandboxWorkingDir = workspaceDir.absolutePath
        )
        assertFalse("Returning True instead of int 1 must fail strict validation", badIntOutcome.allPassed)
    }

    @Test
    fun testManualTerminalRunTracksOutputAndAwardsPoints() {
        val storageFile = File(tempRoot, "terminal_track_progress.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)
        val fizzChallenge = ChallengeCatalog.findById("fizz_buzz")!!
        val targetFile = File(workspaceDir, fizzChallenge.relativeWorkspacePath)
        targetFile.parentFile?.mkdirs()
        val solvedCode = """
            def fizz_buzz(n):
                return ["FizzBuzz" if i % 15 == 0 else "Fizz" if i % 3 == 0 else "Buzz" if i % 5 == 0 else str(i) for i in range(1, n + 1)]
        """.trimIndent()
        targetFile.writeText(solvedCode, Charsets.UTF_8)

        val fakeProvider = object : ExecutionProvider {
            override fun getTierName(): String = "Fake"
            override fun isAvailable(): Boolean = true
            override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
                val out = (0 until fizzChallenge.testCases.size).joinToString("\n") { idx ->
                    "__KLIX_TEST_JSON__:{\"idx\":$idx,\"ok\":true,\"actual\":\"ok\"}"
                }
                return CommandResult(exitCode = 0, stdout = out, stderr = "", executionTimeMs = 9L)
            }
        }

        val vm = ChallengeViewModel(
            application = mockApp,
            repository = repo,
            executionProvider = fakeProvider,
            scopeOverride = CoroutineScope(Dispatchers.Unconfined)
        )

        val latch = CountDownLatch(1)
        vm.onTerminalCommandCompleted(
            command = "python3 challenges/fizz_buzz.py",
            workingDir = workspaceDir.absolutePath,
            stdout = "['1', '2', 'Fizz', '4', 'Buzz']",
            stderr = "",
            exitCode = 0,
            executionTimeMs = 15L,
            workspaceDir = workspaceDir
        ) {
            latch.countDown()
        }
        assertTrue(latch.await(3, TimeUnit.SECONDS))

        val state = vm.profileState.value
        assertEquals(100, state.totalPoints)
        assertEquals(1, state.solvedCount)
        assertEquals("['1', '2', 'Fizz', '4', 'Buzz']", state.progressById["fizz_buzz"]?.lastOutput)
        assertEquals(solvedCode, state.progressById["fizz_buzz"]?.trackedCode)
        assertEquals(100, vm.rewardEvent.value?.pointsAwarded)
    }

    @Test
    fun testVerifierScriptDoesNotEscapeForwardSlashAndChecksSiblingFile() {
        val palindrome = ChallengeCatalog.findById("palindrome_check")!!
        val script = ChallengeEvaluator.buildPythonVerifierScript(palindrome, "arena_sprint/palindrome.py")

        assertTrue(
            "Verifier script must contain unescaped relative path",
            script.contains("\"arena_sprint/palindrome.py\"")
        )
        assertFalse(
            "Verifier script must never escape '/' as '\\/' (Android JSONObject.quote regression)",
            script.contains("\\/")
        )
        assertTrue(
            "Verifier script should check __file__ sibling directory",
            script.contains("os.path.dirname(os.path.abspath(__file__))")
        )
    }

    @Test
    fun testEvaluatorFailsFastOnPtyMergedTracebackInStdout() = runBlocking {
        val palindrome = ChallengeCatalog.findById("palindrome_check")!!
        val challengeFile = File(workspaceDir, "arena_sprint/${palindrome.fileName}")
        val recordedCommands = mutableListOf<String>()

        val ptyFakeProvider = object : ExecutionProvider {
            override fun getTierName(): String = "FakePTY"
            override fun isAvailable(): Boolean = true
            override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
                recordedCommands.add(command)
                return CommandResult(
                    exitCode = 1,
                    stdout = """
                        Traceback (most recent call last):
                          File "${challengeFile.absolutePath}", line 9, in <module>
                            print(is_palindrome("racecar"))
                          File "${challengeFile.absolutePath}", line 4, in is_palindrome
                            a = string(word)
                        NameError: name 'string' is not defined
                    """.trimIndent(),
                    stderr = "", // PTY merges stderr into stdout
                    executionTimeMs = 12L
                )
            }
        }

        val outcome = ChallengeEvaluator(ptyFakeProvider).evaluate(
            challenge = palindrome,
            code = "def is_palindrome(word):\n    a = string(word)\n    return a == a[::-1]\n",
            challengeFile = challengeFile,
            sandboxWorkingDir = workspaceDir.absolutePath,
            relativeScriptPath = "arena_sprint/palindrome.py"
        )

        assertFalse(outcome.allPassed)
        assertEquals(1, outcome.exitCode)
        assertEquals(1, recordedCommands.size)
        assertTrue(outcome.testResults.all { !it.passed && it.actual == "NameError: name 'string' is not defined" })
    }

    @Test
    fun testParseVerificationOutputUsesStdoutFallbackWhenStderrBlank() {
        val palindrome = ChallengeCatalog.findById("palindrome_check")!!
        val results = ChallengeEvaluator.parseVerificationOutput(
            challenge = palindrome,
            stdout = "Traceback (most recent call last):\nSyntaxError: invalid syntax",
            stderr = "",
            exitCode = 1
        )
        assertEquals(3, results.size)
        assertTrue(results.all { !it.passed && it.actual == "SyntaxError: invalid syntax" })
    }

    @Test
    fun testChallengeStreakClaimsOnSolvedChallengeNotOnMissingRuntimeOrUntouchedStarter() = runBlocking {
        val streakStorage = mutableMapOf<String, Any?>()
        val mockPrefs = mock(SharedPreferences::class.java)
        val mockEditor = mock(SharedPreferences.Editor::class.java)
        `when`(mockApp.getSharedPreferences("klix_streak_prefs", Context.MODE_PRIVATE)).thenReturn(mockPrefs)
        `when`(mockPrefs.edit()).thenReturn(mockEditor)
        `when`(mockPrefs.getStringSet(anyString(), any())).thenAnswer { inv ->
            @Suppress("UNCHECKED_CAST")
            (streakStorage[inv.getArgument<String>(0)] as? Set<String>) ?: inv.getArgument<Set<String>?>(1)
        }
        `when`(mockPrefs.getInt(anyString(), anyInt())).thenAnswer { inv ->
            (streakStorage[inv.getArgument<String>(0)] as? Int) ?: inv.getArgument<Int>(1)
        }
        `when`(mockEditor.putInt(anyString(), anyInt())).thenAnswer { inv ->
            streakStorage[inv.getArgument<String>(0)] = inv.getArgument<Int>(1)
            mockEditor
        }
        `when`(mockEditor.putStringSet(anyString(), any())).thenAnswer { inv ->
            streakStorage[inv.getArgument<String>(0)] = inv.getArgument<Set<String>?>(1)
            mockEditor
        }

        var missingRuntime = true
        var passAll = false
        val provider = object : ExecutionProvider {
            override fun getTierName(): String = "Test"
            override fun isAvailable(): Boolean = true
            override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
                return if (missingRuntime) {
                    CommandResult(127, "", "sh: python3: not found", 5L)
                } else {
                    val ch = ChallengeCatalog.findById("two_sum_on")!!
                    if (command.contains(".klix_verify_")) {
                        val out = ch.testCases.indices.joinToString("\n") { idx ->
                            "__KLIX_TEST_JSON__:{\"idx\":$idx,\"ok\":$passAll,\"actual\":\"res\"}"
                        }
                        CommandResult(0, out, "", 10L)
                    } else {
                        CommandResult(0, "[]", "", 5L)
                    }
                }
            }
        }

        val vm = ChallengeViewModel(
            application = mockApp,
            repository = ChallengeRepositoryImpl(mockApp, File(tempRoot, "streak_ch.json")),
            executionProvider = provider,
            scopeOverride = CoroutineScope(Dispatchers.Unconfined)
        )
        val challenge = ChallengeCatalog.findById("two_sum_on")!!
        val file = vm.prepareChallengeFile("two_sum_on", workspaceDir)!!

        // 1. Missing runtime must NOT claim streak
        val latch1 = CountDownLatch(1)
        vm.verifyAndRunChallenge("two_sum_on", "def two_sum(nums, target): return [0, 1]", file, workspaceDir.absolutePath) {
            latch1.countDown()
        }
        assertTrue(latch1.await(3, TimeUnit.SECONDS))
        assertFalse(StreakManager.isClaimedToday(mockApp))

        // 2. Untouched starter code failing must NOT claim streak
        missingRuntime = false
        val latch2 = CountDownLatch(1)
        vm.verifyAndRunChallenge("two_sum_on", challenge.starterCode, file, workspaceDir.absolutePath) {
            latch2.countDown()
        }
        assertTrue(latch2.await(3, TimeUnit.SECONDS))
        assertFalse(StreakManager.isClaimedToday(mockApp))

        // 3. Solving challenge MUST automatically claim streak
        passAll = true
        val latch3 = CountDownLatch(1)
        vm.verifyAndRunChallenge("two_sum_on", "def two_sum(nums, target): return [0, 1]", file, workspaceDir.absolutePath) {
            latch3.countDown()
        }
        assertTrue(latch3.await(3, TimeUnit.SECONDS))
        assertTrue(StreakManager.isClaimedToday(mockApp))
        assertEquals(1, StreakManager.getStreakCount(mockApp))
    }

    private fun passingProvider(extraChallenges: List<CodingChallenge> = emptyList()): ExecutionProvider = object : ExecutionProvider {
        private val extraById = extraChallenges.associateBy { it.id }
        override fun getTierName(): String = "FakePass"
        override fun isAvailable(): Boolean = true
        override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
            return if (command.contains(".klix_verify_")) {
                val idPart = command.substringAfter(".klix_verify_").substringBefore(".py")
                val ch = extraById[idPart] ?: ChallengeCatalog.findById(idPart)
                val count = ch?.testCases?.size ?: 3
                val out = (0 until count).joinToString("\n") { idx ->
                    "__KLIX_TEST_JSON__:{\"idx\":$idx,\"ok\":true,\"actual\":\"ok\"}"
                }
                CommandResult(exitCode = 0, stdout = out, stderr = "", executionTimeMs = 5L)
            } else {
                CommandResult(exitCode = 0, stdout = "ok", stderr = "", executionTimeMs = 4L)
            }
        }
    }

    private fun solveChallengeSynchronously(vm: ChallengeViewModel, challengeId: String) = runBlocking {
        val file = vm.prepareChallengeFile(challengeId, workspaceDir)!!
        val latch = CountDownLatch(1)
        vm.verifyAndRunChallenge(challengeId, "# solved $challengeId\n", file, workspaceDir.absolutePath) {
            latch.countDown()
        }
        assertTrue(latch.await(3, TimeUnit.SECONDS))
        Thread.sleep(20)
    }

    @Test
    fun testFolderAutoRefreshesWhenAllThreeActiveChallengesAreSolved() {
        val storageFile = File(tempRoot, "auto_refresh_progress.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)
        val vm = ChallengeViewModel(
            application = mockApp,
            repository = repo,
            executionProvider = passingProvider(),
            scopeOverride = CoroutineScope(Dispatchers.Unconfined),
            dateKeyProvider = { "2026-12-09" }
        )

        val batch1Ids = vm.profileState.value.challenges.map { it.id }
        assertEquals(listOf("two_sum_on", "palindrome_check", "fizz_buzz"), batch1Ids)

        // Solve 1 and 2 -> folder keeps remaining challenge
        solveChallengeSynchronously(vm, "two_sum_on")
        assertEquals(batch1Ids, vm.profileState.value.challenges.map { it.id })
        assertEquals(1, vm.profileState.value.solvedCount)
        assertEquals(2, vm.profileState.value.remainingCount)
        assertFalse(vm.rewardEvent.value?.batchCompleted == true)
        vm.dismissRewardEvent()

        solveChallengeSynchronously(vm, "palindrome_check")
        assertEquals(batch1Ids, vm.profileState.value.challenges.map { it.id })
        assertEquals(2, vm.profileState.value.solvedCount)
        assertEquals(1, vm.profileState.value.remainingCount)
        assertFalse(vm.rewardEvent.value?.batchCompleted == true)
        vm.dismissRewardEvent()

        // Solve 3rd challenge -> folder MUST automatically refresh with 3 new unsolved challenges!
        solveChallengeSynchronously(vm, "fizz_buzz")
        val reward = vm.rewardEvent.value
        assertNotNull(reward)
        assertTrue(reward!!.batchCompleted)
        assertEquals(3, reward.nextBatchCount)

        val refreshedState = vm.profileState.value
        val batch2Ids = refreshedState.challenges.map { it.id }
        assertEquals(3, batch2Ids.size)
        assertTrue(batch2Ids.none { it in batch1Ids })
        assertEquals(0, refreshedState.solvedCount)
        assertEquals(3, refreshedState.remainingCount)
        assertEquals(3, refreshedState.totalSolvedCount)
        assertEquals(200, refreshedState.totalPoints)

        // Open tab from Batch 1 still resolves via getChallengeForUri after refresh
        val oldChallengeFile = File(workspaceDir, "challenges/two_sum.py")
        val resolvedOld = vm.getChallengeForUri(mockUri(oldChallengeFile))
        assertEquals("two_sum_on", resolvedOld?.id)

        // Reloading ViewModel from disk preserves the refreshed Batch 2 and cumulative points
        val reloadedVm = ChallengeViewModel(
            application = mockApp,
            repository = ChallengeRepositoryImpl(mockApp, storageFile),
            executionProvider = passingProvider(),
            scopeOverride = CoroutineScope(Dispatchers.Unconfined),
            dateKeyProvider = { "2026-12-09" }
        )
        assertEquals(batch2Ids, reloadedVm.profileState.value.challenges.map { it.id })
        assertEquals(200, reloadedVm.profileState.value.totalPoints)
        assertEquals(3, reloadedVm.profileState.value.totalSolvedCount)
    }

    @Test
    fun testUpgradeMigrationImmediatelyRefreshesAlreadyFinishedFolder() {
        val storageFile = File(tempRoot, "upgrade_progress.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)

        // Simulate legacy user who already solved the original 3 challenges with no folder state file
        listOf("two_sum_on", "palindrome_check", "fizz_buzz").forEach { id ->
            val ch = ChallengeCatalog.findById(id)!!
            repo.saveChallengeProgress(
                ChallengeProgress(
                    challengeId = id,
                    trackedCode = ch.starterCode,
                    isSolved = true,
                    pointsEarned = ch.points,
                    passedTests = ch.testCases.size,
                    totalTests = ch.testCases.size
                )
            )
        }

        val vm = ChallengeViewModel(
            application = mockApp,
            repository = repo,
            executionProvider = passingProvider(),
            scopeOverride = CoroutineScope(Dispatchers.Unconfined),
            dateKeyProvider = { "2026-12-09" }
        )

        val state = vm.profileState.value
        assertEquals(3, state.challenges.size)
        assertTrue(state.challenges.none { it.id in setOf("two_sum_on", "palindrome_check", "fizz_buzz") })
        assertEquals(3, state.remainingCount)
        assertEquals(0, state.solvedCount)
        assertEquals(3, state.totalSolvedCount)
        assertEquals(200, state.totalPoints)
    }

    @Test
    fun testFullCatalogCompletionCyclesCleanlyWithoutGettingStuck() {
        val storageFile = File(tempRoot, "full_cycle_progress.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)
        val vm = ChallengeViewModel(
            application = mockApp,
            repository = repo,
            executionProvider = passingProvider(),
            scopeOverride = CoroutineScope(Dispatchers.Unconfined),
            dateKeyProvider = { "2026-12-09" }
        )

        val seenInCycle1 = mutableSetOf<String>()
        // Solve all 11 batches (33 challenges)
        repeat(11) {
            val activeIds = vm.profileState.value.challenges.map { it.id }
            assertEquals(3, activeIds.size)
            assertTrue("Cycle 1 should not repeat challenges", activeIds.none { it in seenInCycle1 })
            seenInCycle1.addAll(activeIds)
            activeIds.forEach { id ->
                solveChallengeSynchronously(vm, id)
                vm.dismissRewardEvent()
            }
        }

        assertEquals(33, seenInCycle1.size)
        val afterCycle1 = vm.profileState.value
        assertEquals(33, afterCycle1.totalSolvedCount)
        assertEquals(1325, afterCycle1.totalPoints)
        assertEquals(2, afterCycle1.cycleNumber)
        assertEquals(3, afterCycle1.challenges.size)
        assertEquals(3, afterCycle1.remainingCount)
        assertEquals(0, afterCycle1.solvedCount)

        // Solving a challenge in Cycle 2 updates batch progress without inflating lifetime points
        val cycle2First = afterCycle1.challenges.first().id
        solveChallengeSynchronously(vm, cycle2First)
        assertEquals(1325, vm.profileState.value.totalPoints)
        assertEquals(1, vm.profileState.value.solvedCount)
        assertEquals(2, vm.profileState.value.remainingCount)
        assertNotNull(vm.rewardEvent.value)
        assertEquals(0, vm.rewardEvent.value?.pointsAwarded)
    }

    @Test
    fun testNewCalendarDayAndManualRefreshRotateChallenges() {
        val storageFile = File(tempRoot, "daily_rollover_progress.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)
        var currentDay = "2026-12-09"

        val vm = ChallengeViewModel(
            application = mockApp,
            repository = repo,
            executionProvider = passingProvider(),
            scopeOverride = CoroutineScope(Dispatchers.Unconfined),
            dateKeyProvider = { currentDay }
        )

        val day1Ids = vm.profileState.value.challenges.map { it.id }
        // Manual refresh advances forward to Batch 2
        vm.refreshDailyChallenges()
        val manualIds = vm.profileState.value.challenges.map { it.id }
        assertEquals(3, manualIds.size)
        assertTrue(manualIds.none { it in day1Ids })

        // Same day refreshIfNewDay is a no-op
        vm.refreshIfNewDay()
        assertEquals(manualIds, vm.profileState.value.challenges.map { it.id })

        // Midnight rollover to next day rotates forward to Batch 3
        currentDay = "2026-12-10"
        vm.refreshIfNewDay()
        val day2Ids = vm.profileState.value.challenges.map { it.id }
        assertEquals(3, day2Ids.size)
        assertTrue(day2Ids.none { it in manualIds })
    }

    @Test
    fun testTerminalCommandMatchUsesExactFilenameBoundary() {
        val storageFile = File(tempRoot, "terminal_boundary.json")
        val repo = ChallengeRepositoryImpl(mockApp, storageFile)
        val cShort = ChallengeCatalog.findById("two_sum_on")!!
        val cLong = ChallengeCatalog.findById("two_sum_on")!!.copy(
            id = "max_two_sum",
            fileName = "max_two_sum.py",
            entrySymbol = "max_two_sum"
        )

        val customChallenges = listOf(cShort, cLong)
        val longFile = File(workspaceDir, cLong.relativeWorkspacePath).apply {
            parentFile?.mkdirs()
            writeText("def max_two_sum(): return 1", Charsets.UTF_8)
        }
        val shortFile = File(workspaceDir, cShort.relativeWorkspacePath).apply {
            parentFile?.mkdirs()
            writeText("def two_sum(n, t): return [0, 1]", Charsets.UTF_8)
        }
        assertTrue(longFile.exists() && shortFile.exists())

        val vm = ChallengeViewModel(
            application = mockApp,
            repository = repo,
            executionProvider = passingProvider(customChallenges),
            challenges = customChallenges,
            scopeOverride = CoroutineScope(Dispatchers.Unconfined),
            dateKeyProvider = { "2026-12-09" }
        )

        val latch = CountDownLatch(1)
        vm.onTerminalCommandCompleted(
            command = "python3 challenges/max_two_sum.py",
            workingDir = workspaceDir.absolutePath,
            stdout = "1",
            stderr = "",
            exitCode = 0,
            executionTimeMs = 10L,
            workspaceDir = workspaceDir
        ) {
            latch.countDown()
        }
        assertTrue(latch.await(3, TimeUnit.SECONDS))
        assertTrue(vm.profileState.value.progressById["max_two_sum"]?.isSolved == true)
        assertFalse(vm.profileState.value.progressById["two_sum_on"]?.isSolved == true)
    }
}
