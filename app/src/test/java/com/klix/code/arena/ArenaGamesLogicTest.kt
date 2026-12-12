package com.klix.code.arena

import com.klix.code.data.arena.ArenaPlacementScoring
import com.klix.code.data.arena.ArenaSprintCatalog
import com.klix.code.data.arena.BlockMemoryEngine
import com.klix.code.data.arena.CodingSprintScoring
import com.klix.code.data.arena.SchulteTableEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArenaGamesLogicTest {

    @Test
    fun testSchulteBoardDeterministicPermutationAndScoring() {
        val boardA = SchulteTableEngine.generateBoard(12345L)
        val boardB = SchulteTableEngine.generateBoard(12345L)
        val boardC = SchulteTableEngine.generateBoard(67890L)

        assertEquals(25, boardA.size)
        assertEquals((1..25).toSet(), boardA.toSet())
        assertEquals("Same seed must yield identical grid for all LAN players", boardA, boardB)
        assertNotEquals(boardA, boardC)

        val fastClean = SchulteTableEngine.computeScore(rawElapsedMs = 15_000L, mistakes = 0, completedCount = 25)
        val slowerWithMistakes = SchulteTableEngine.computeScore(rawElapsedMs = 35_000L, mistakes = 3, completedCount = 25)
        assertTrue(fastClean > slowerWithMistakes)
        assertEquals("15.00s", SchulteTableEngine.formatDurationSeconds(15_000L))
        assertEquals(18_000L, SchulteTableEngine.effectiveTimeMs(15_000L, 3))
    }

    @Test
    fun testSchulteBoardSupports2x2And3x3AndFallsBackForUnsupported() {
        val board2x2A = SchulteTableEngine.generateBoard(seed = 555L, gridSize = 2)
        val board2x2B = SchulteTableEngine.generateBoard(seed = 555L, gridSize = 2)
        assertEquals(4, board2x2A.size)
        assertEquals((1..4).toSet(), board2x2A.toSet())
        assertEquals(board2x2A, board2x2B)

        val board3x3A = SchulteTableEngine.generateBoard(seed = 999L, gridSize = 3)
        val board3x3B = SchulteTableEngine.generateBoard(seed = 999L, gridSize = 3)
        assertEquals(9, board3x3A.size)
        assertEquals((1..9).toSet(), board3x3A.toSet())
        assertEquals(board3x3A, board3x3B)

        val fallback = SchulteTableEngine.generateBoard(seed = 1L, gridSize = 4)
        assertEquals(25, fallback.size)

        val score2x2 = SchulteTableEngine.computeScore(rawElapsedMs = 1_500L, mistakes = 0, completedCount = 4, gridSize = 2)
        val score3x3 = SchulteTableEngine.computeScore(rawElapsedMs = 4_000L, mistakes = 0, completedCount = 9, gridSize = 3)
        assertTrue(score2x2 in 30..115)
        assertTrue(score3x3 in 50..190)
    }

    @Test
    fun testBlockMemoryPatternDeterminismAndRoundScaling() {
        val r1 = BlockMemoryEngine.specForRound(1)
        assertEquals(3, r1.gridDimension)
        assertEquals(3, r1.targetCount)

        val r5 = BlockMemoryEngine.specForRound(5)
        assertEquals(4, r5.gridDimension)
        assertEquals(7, r5.targetCount)

        val r10 = BlockMemoryEngine.specForRound(10)
        assertEquals(5, r10.gridDimension)
        assertEquals(11, r10.targetCount)

        val pattern1A = BlockMemoryEngine.generatePattern(777L, 3)
        val pattern1B = BlockMemoryEngine.generatePattern(777L, 3)
        val patternRound4 = BlockMemoryEngine.generatePattern(777L, 4)

        assertEquals(5, pattern1A.size)
        assertTrue(pattern1A.all { it in 0 until 16 })
        assertEquals("Same seed and round must generate identical targets", pattern1A, pattern1B)
        assertNotEquals(pattern1A, patternRound4)

        val cleanRoundPts = BlockMemoryEngine.computeRoundPoints(round = 3, mistakesInRound = 0)
        val imperfectRoundPts = BlockMemoryEngine.computeRoundPoints(round = 3, mistakesInRound = 1)
        assertEquals(cleanRoundPts - 20, imperfectRoundPts)
    }

    @Test
    fun testArenaSprintCatalogIntegrityAndScoring() {
        val all = ArenaSprintCatalog.allChallenges
        assertTrue(all.size >= 6)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.fileName }.toSet().size)
        assertTrue(all.all { it.starterCode.isNotBlank() && it.testCases.isNotEmpty() })

        val sample = ArenaSprintCatalog.findById("reverse_words")!!
        val partialScore = CodingSprintScoring.computeScore(sample, passedTests = 1, totalTests = 3, elapsedMs = 20_000L, allPassed = false)
        val fullFastScore = CodingSprintScoring.computeScore(sample, passedTests = 3, totalTests = 3, elapsedMs = 20_000L, allPassed = true)
        val fullSlowScore = CodingSprintScoring.computeScore(sample, passedTests = 3, totalTests = 3, elapsedMs = 250_000L, allPassed = true)

        assertTrue(partialScore > 0)
        assertTrue(fullFastScore > fullSlowScore)
        assertTrue(fullSlowScore >= sample.points)
    }

    @Test
    fun testBlockMemoryOneMinuteAndUnlimitedRounds() {
        assertEquals(60_000L, BlockMemoryEngine.DURATION_LIMIT_MS)

        val r11 = BlockMemoryEngine.specForRound(11)
        assertEquals(11, r11.round)
        assertEquals(5, r11.gridDimension)
        assertTrue(r11.targetCount >= 11)

        val r25 = BlockMemoryEngine.specForRound(25)
        assertEquals(25, r25.round)
        assertEquals(5, r25.gridDimension)
        assertTrue(r25.targetCount in 11..15)
        assertTrue(r25.memorizeDurationMs >= 800L)

        val p11 = BlockMemoryEngine.generatePattern(777L, 11)
        val p15 = BlockMemoryEngine.generatePattern(777L, 15)
        assertEquals(r11.targetCount, p11.size)
        assertNotEquals(p11, p15)
    }

    @Test
    fun testPlacementBonuses() {
        assertEquals(0, ArenaPlacementScoring.placementBonus(rank = 1, totalPlayers = 1))
        assertEquals(100, ArenaPlacementScoring.placementBonus(rank = 1, totalPlayers = 3))
        assertEquals(50, ArenaPlacementScoring.placementBonus(rank = 2, totalPlayers = 3))
        assertEquals(25, ArenaPlacementScoring.placementBonus(rank = 3, totalPlayers = 3))
        assertEquals(0, ArenaPlacementScoring.placementBonus(rank = 4, totalPlayers = 4))
    }

    @Test
    fun testSchulteOneMinuteTimerLimitAndMultiTableBoards() {
        assertEquals(60_000L, SchulteTableEngine.DURATION_LIMIT_MS)

        val table1A = SchulteTableEngine.generateBoard(seed = 4242L, gridSize = 3, tableNumber = 1)
        val table1B = SchulteTableEngine.generateBoard(seed = 4242L, gridSize = 3, tableNumber = 1)
        val table2 = SchulteTableEngine.generateBoard(seed = 4242L, gridSize = 3, tableNumber = 2)

        assertEquals(table1A, table1B)
        assertNotEquals(table1A, table2)
        assertEquals((1..9).toSet(), table2.toSet())

        val pts5 = SchulteTableEngine.computeTablePoints(gridSize = 5, tableElapsedMs = 12_000L, tableMistakes = 0)
        val pts2 = SchulteTableEngine.computeTablePoints(gridSize = 2, tableElapsedMs = 2_000L, tableMistakes = 0)
        assertTrue(pts5 > pts2)
        assertTrue(SchulteTableEngine.computePartialTablePoints(completedCount = 3, tableMistakes = 0) > 0)
        assertEquals(0, SchulteTableEngine.computePartialTablePoints(completedCount = 0, tableMistakes = 2))
    }
}

