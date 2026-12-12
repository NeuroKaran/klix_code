package com.klix.code.arena

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.klix.code.data.agent.execution.CommandResult
import com.klix.code.data.agent.execution.ExecutionProvider
import com.klix.code.data.arena.ArenaConnectionMode
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaNetworkStatus
import com.klix.code.data.arena.ArenaSprintCatalog
import com.klix.code.data.arena.ArenaStatsRepositoryImpl
import com.klix.code.data.arena.SchulteTableEngine
import com.klix.code.data.arena.lan.ArenaNetworkEnvironment
import com.klix.code.data.stats.StreakManager
import com.klix.code.ui.viewmodel.ActiveArenaGameState
import com.klix.code.ui.viewmodel.ArenaViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.io.File
import java.net.InetAddress

class ArenaViewModelTest {

    private lateinit var tempDir: File
    private lateinit var workspaceDir: File
    private lateinit var mockApp: Application
    private lateinit var fakePrefs: InMemorySharedPreferences
    private var viewModel: ArenaViewModel? = null

    private val testNetEnv = object : ArenaNetworkEnvironment {
        override fun getNetworkStatus(): ArenaNetworkStatus = ArenaNetworkStatus(
            isWifiOrHotspotActive = true,
            localIpAddress = "192.168.43.1",
            gatewayIpAddress = null,
            interfaceHint = "Hotspot AP ready (192.168.43.1)"
        )
        override fun getLocalIpv4Candidates(): List<String> = listOf("192.168.43.1")
        override fun getBroadcastTargets(): List<InetAddress> = emptyList()
        override fun getWifiGatewayIp(): String? = null
        override fun acquireMulticastLock(): AutoCloseable? = null
    }

    @Before
    fun setup() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "klix_arena_vm_test_${System.nanoTime()}")
        tempDir.mkdirs()
        workspaceDir = File(tempDir, "workspace").apply { mkdirs() }
        mockApp = mock(Application::class.java)
        `when`(mockApp.filesDir).thenReturn(tempDir)
        `when`(mockApp.applicationContext).thenReturn(mockApp)
        fakePrefs = InMemorySharedPreferences()
    }

    @After
    fun tearDown() {
        viewModel?.shutdown()
    }

    private fun createViewModel(executionProvider: ExecutionProvider): ArenaViewModel {
        val repo = ArenaStatsRepositoryImpl(
            context = mockApp,
            storageFileOverride = File(tempDir, "arena_stats.json"),
            prefsOverride = fakePrefs
        )
        repo.setLocalPlayerName("Tester")
        return ArenaViewModel(
            application = mockApp,
            statsRepository = repo,
            executionProvider = executionProvider,
            networkEnv = testNetEnv,
            enableNsd = false,
            scopeOverride = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        ).also { viewModel = it }
    }

    @Test
    fun testInitialStateHasZeroMockDataInRankings() {
        val vm = createViewModel(dummyExecutionProvider())
        val state = vm.uiState.value

        assertEquals(ArenaConnectionMode.SOLO, state.connectionMode)
        assertEquals(1, state.roomPlayers.size)
        assertEquals("Tester", state.roomPlayers.first().name)
        assertEquals(0, state.roomPlayers.first().points)
        assertTrue(state.roomPlayers.first().isCurrentUser)
        assertFalse(state.roomPlayers.any { it.name in setOf("Aarav", "Riya", "Kabir") })

        assertEquals(0, state.rankings.stats.totalArenaPoints)
        assertTrue(state.rankings.peerStandings.isEmpty())
        assertTrue(state.rankings.recentMatches.isEmpty())
    }

    @Test
    fun testSoloSchulteTableCompletionUpdatesRealRankings() = runBlocking {
        val vm = createViewModel(dummyExecutionProvider())
        val cues = mutableListOf<ArenaViewModel.ArenaAudioCue>()
        val cueJob = launch(Dispatchers.Unconfined) {
            vm.audioCues.collect { cues.add(it) }
        }
        try {
            vm.startChallenge(
                ArenaGameType.SCHULTE_TABLE,
                countdownSecondsOverride = 1,
                durationLimitMsOverride = 450L
            )

            val countdown = waitForGameState<ActiveArenaGameState.Countdown>(vm)
            assertEquals(ArenaGameType.SCHULTE_TABLE, countdown.gameType)

            val playing = waitForGameState<ActiveArenaGameState.SchultePlaying>(vm)
            assertEquals(25, playing.boardNumbers.size)
            assertEquals(1, playing.tableNumber)
            assertEquals(0, playing.tablesSolved)

            // Tap wrong number first (2 instead of 1)
            vm.onSchulteCellTap(2)
            val afterMistake = vm.uiState.value.activeGame as ActiveArenaGameState.SchultePlaying
            assertEquals(1, afterMistake.mistakes)
            assertEquals(1, afterMistake.nextTarget)

            // Complete Table #1 (1..25) — advances immediately to Table #2 while timer runs
            for (n in 1..SchulteTableEngine.TOTAL_CELLS) {
                vm.onSchulteCellTap(n)
            }
            val midSprint = vm.uiState.value.activeGame as ActiveArenaGameState.SchultePlaying
            assertEquals(1, midSprint.tablesSolved)
            assertEquals(2, midSprint.tableNumber)
            assertTrue(midSprint.score > 0)
            assertFalse(midSprint.finished)

            // Start Table #2 partially before timer ends
            vm.onSchulteCellTap(1)
            vm.onSchulteCellTap(2)

            val results = waitForGameState<ActiveArenaGameState.MatchResults>(vm)
            assertEquals(ArenaGameType.SCHULTE_TABLE, results.gameType)
            assertTrue(results.isNewPersonalBest)
            assertEquals(1, results.placements.size)
            assertTrue(results.placements.first().scoreEarned > midSprint.score)

            val rankings = vm.uiState.value.rankings
            assertEquals(1, rankings.stats.matchesPlayed)
            assertEquals(1, rankings.stats.bestSchulteTablesSolved)
            assertNotNull(rankings.stats.bestSchulteTimeMs)
            assertTrue(rankings.stats.totalArenaPoints > 0)
            assertEquals(1, rankings.peerStandings.size)

            val events = cues.map { it.event }
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.ARENA_GO))
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.ERROR))
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.SOFT_TAP))
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.ROUND_CLEAR))
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.CELEBRATION))
        } finally {
            cueJob.cancel()
        }
    }

    @Test
    fun testSoloSchulte2x2And3x3CompletionAndSeparateBests() = runBlocking {
        val vm = createViewModel(dummyExecutionProvider())

        // Play 2x2 1-min sprint (short override for unit test): solve 1 table
        vm.startChallenge(
            ArenaGameType.SCHULTE_TABLE,
            schulteGridSize = 2,
            countdownSecondsOverride = 0,
            durationLimitMsOverride = 300L
        )
        val playing2x2 = waitForGameState<ActiveArenaGameState.SchultePlaying>(vm)
        assertEquals(2, playing2x2.gridSize)
        assertEquals(4, playing2x2.totalCells)
        assertEquals(4, playing2x2.boardNumbers.size)
        for (n in 1..4) {
            vm.onSchulteCellTap(n)
        }
        val res2x2 = waitForGameState<ActiveArenaGameState.MatchResults>(vm)
        assertEquals(2, res2x2.schulteGridSize)
        assertTrue(res2x2.isNewPersonalBest)
        assertNotNull(vm.uiState.value.rankings.stats.bestSchulte2x2TimeMs)
        assertEquals(1, vm.uiState.value.rankings.stats.bestSchulteTablesSolved)

        // Play 3x3 sprint: solve 2 tables before timeout
        vm.dismissMatchResults()
        vm.startChallenge(
            ArenaGameType.SCHULTE_TABLE,
            schulteGridSize = 3,
            countdownSecondsOverride = 0,
            durationLimitMsOverride = 350L
        )
        val playing3x3 = waitForGameState<ActiveArenaGameState.SchultePlaying>(vm)
        assertEquals(3, playing3x3.gridSize)
        assertEquals(9, playing3x3.totalCells)
        assertEquals(9, playing3x3.boardNumbers.size)
        repeat(2) {
            for (n in 1..9) {
                vm.onSchulteCellTap(n)
            }
        }
        val res3x3 = waitForGameState<ActiveArenaGameState.MatchResults>(vm)
        assertEquals(3, res3x3.schulteGridSize)
        assertTrue(res3x3.isNewPersonalBest)
        assertNotNull(vm.uiState.value.rankings.stats.bestSchulte3x3TimeMs)
        assertEquals(2, vm.uiState.value.rankings.stats.bestSchulteTablesSolved)
    }

    @Test
    fun testSoloBlockMemoryRoundAdvanceAndLifeLoss() = runBlocking {
        val vm = createViewModel(dummyExecutionProvider())
        val cues = mutableListOf<ArenaViewModel.ArenaAudioCue>()
        val cueJob = launch(Dispatchers.Unconfined) {
            vm.audioCues.collect { cues.add(it) }
        }
        try {
            vm.startChallenge(ArenaGameType.BLOCK_MEMORY, countdownSecondsOverride = 0)

            waitForGameState<ActiveArenaGameState.BlockMemoryPlaying>(vm)
            // Wait for memorize window (1500ms) to end
            withTimeout(6_000L) {
                while ((vm.uiState.value.activeGame as? ActiveArenaGameState.BlockMemoryPlaying)?.isMemorizingPhase == true) {
                    delay(50L)
                }
            }

            val recallState = vm.uiState.value.activeGame as ActiveArenaGameState.BlockMemoryPlaying
            // Tap all target indices in round 1
            recallState.targetIndices.forEach { idx ->
                vm.onBlockMemoryCellTap(idx)
            }

            val round2 = vm.uiState.value.activeGame as ActiveArenaGameState.BlockMemoryPlaying
            assertEquals(2, round2.round)
            assertEquals(1, round2.roundsSolved)
            assertEquals(60_000L, round2.durationLimitMs)
            assertTrue(round2.score > 0)

            // Wait for round 2 memorize window then lose all 3 lives to end game
            withTimeout(6_000L) {
                while ((vm.uiState.value.activeGame as? ActiveArenaGameState.BlockMemoryPlaying)?.isMemorizingPhase == true) {
                    delay(50L)
                }
            }
            val r2Recall = vm.uiState.value.activeGame as ActiveArenaGameState.BlockMemoryPlaying
            val nonTarget = (0 until r2Recall.gridDimension * r2Recall.gridDimension).first { !r2Recall.targetIndices.contains(it) }
            repeat(3) {
                vm.onBlockMemoryCellTap(nonTarget)
            }

            val results = waitForGameState<ActiveArenaGameState.MatchResults>(vm)
            assertEquals(ArenaGameType.BLOCK_MEMORY, results.gameType)
            assertEquals(2, vm.uiState.value.rankings.stats.bestBlockMemoryLevel)

            val events = cues.map { it.event }
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.MEMORY_REVEAL))
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.NAV_TAB))
            assertEquals(recallState.targetIndices.size, events.count { it == com.klix.code.ui.feedback.KlixFeedbackEvent.SOFT_TAP })
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.ROUND_CLEAR))
            assertEquals(3, events.count { it == com.klix.code.ui.feedback.KlixFeedbackEvent.ERROR })
            assertTrue(events.contains(com.klix.code.ui.feedback.KlixFeedbackEvent.GAME_LOSS))
        } finally {
            cueJob.cancel()
        }
    }

    @Test
    fun testCodingSprintEvaluatesRealSolutionAndUpdatesRankings() = runBlocking {
        val challenge = ArenaSprintCatalog.findById("two_sum_on")!!
        val provider = object : ExecutionProvider {
            override fun getTierName(): String = "TestSandbox"
            override fun isAvailable(): Boolean = true
            override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
                return if (command.contains(".klix_verify_")) {
                    val out = challenge.testCases.indices.joinToString("\n") { idx ->
                        "__KLIX_TEST_JSON__:{\"idx\":$idx,\"ok\":true,\"actual\":\"[0, 1]\"}"
                    }
                    CommandResult(exitCode = 0, stdout = out, stderr = "", executionTimeMs = 15L)
                } else {
                    CommandResult(exitCode = 0, stdout = "[0, 1]", stderr = "", executionTimeMs = 10L)
                }
            }
        }

        val vm = createViewModel(provider)
        vm.startChallenge(ArenaGameType.CODING_SPRINT, codingChallengeId = "two_sum_on", countdownSecondsOverride = 0)

        val sprint = waitForGameState<ActiveArenaGameState.CodingSprintPlaying>(vm)
        assertEquals("two_sum_on", sprint.challenge.id)

        vm.onCodingSprintCodeChange("def two_sum(nums, target):\n    return [0, 1]")
        vm.verifyCodingSprintSolution(workspaceDir, workspaceDir.absolutePath)

        val results = waitForGameState<ActiveArenaGameState.MatchResults>(vm)
        assertEquals(ArenaGameType.CODING_SPRINT, results.gameType)
        assertEquals(1, vm.uiState.value.rankings.stats.codingSprintsSolved)
        assertNotNull(vm.uiState.value.rankings.stats.fastestCodingSprintMs)
    }

    @Test
    fun testSchulteCompletionAutoClaimsStreakOnceAndIdleTimeoutDoesNot() = runBlocking {
        val streakStorage = mutableMapOf<String, Any?>()
        val streakPrefs = mock(SharedPreferences::class.java)
        val streakEditor = mock(SharedPreferences.Editor::class.java)
        `when`(mockApp.getSharedPreferences("klix_streak_prefs", Context.MODE_PRIVATE)).thenReturn(streakPrefs)
        `when`(streakPrefs.edit()).thenReturn(streakEditor)
        `when`(streakPrefs.getStringSet(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer { inv ->
            @Suppress("UNCHECKED_CAST")
            (streakStorage[inv.getArgument<String>(0)] as? Set<String>) ?: inv.getArgument<Set<String>?>(1)
        }
        `when`(streakPrefs.getInt(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt())).thenAnswer { inv ->
            (streakStorage[inv.getArgument<String>(0)] as? Int) ?: inv.getArgument<Int>(1)
        }
        `when`(streakEditor.putInt(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt())).thenAnswer { inv ->
            streakStorage[inv.getArgument<String>(0)] = inv.getArgument<Int>(1)
            streakEditor
        }
        `when`(streakEditor.putStringSet(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer { inv ->
            streakStorage[inv.getArgument<String>(0)] = inv.getArgument<Set<String>?>(1)
            streakEditor
        }
        assertFalse(StreakManager.isClaimedToday(mockApp))

        val vm = createViewModel(dummyExecutionProvider())
        // 1. Timeout with 0 cells tapped must NOT claim streak
        vm.startChallenge(
            ArenaGameType.SCHULTE_TABLE,
            schulteGridSize = 2,
            countdownSecondsOverride = 0,
            durationLimitMsOverride = 180L
        )
        waitForGameState<ActiveArenaGameState.MatchResults>(vm)
        assertFalse("Idle game timeout with 0 score must not claim streak", StreakManager.isClaimedToday(mockApp))

        // 2. Playing and clearing tables claims today's streak once per match
        vm.dismissMatchResults()
        vm.startChallenge(
            ArenaGameType.SCHULTE_TABLE,
            schulteGridSize = 2,
            countdownSecondsOverride = 0,
            durationLimitMsOverride = 350L
        )
        waitForGameState<ActiveArenaGameState.SchultePlaying>(vm)
        for (n in 1..4) vm.onSchulteCellTap(n)
        for (n in 1..4) vm.onSchulteCellTap(n)
        waitForGameState<ActiveArenaGameState.MatchResults>(vm)

        assertTrue(StreakManager.isClaimedToday(mockApp))
        assertEquals(1, StreakManager.getStreakCount(mockApp))
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        assertEquals(1, StreakManager.getRunCountForDay(mockApp, todayStr))
    }

    private suspend inline fun <reified T : ActiveArenaGameState> waitForGameState(vm: ArenaViewModel): T {
        return withTimeout(8_000L) {
            while (vm.uiState.value.activeGame !is T) {
                delay(50L)
            }
            vm.uiState.value.activeGame as T
        }
    }

    private fun dummyExecutionProvider(): ExecutionProvider = object : ExecutionProvider {
        override fun getTierName(): String = "Dummy"
        override fun isAvailable(): Boolean = true
        override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
            return CommandResult(0, "", "", 0L)
        }
    }
}

