package com.klix.code.data.arena

import com.klix.code.data.challenges.CodingChallenge
import java.util.Random

object SchulteTableEngine {
    const val DEFAULT_GRID_SIZE = 5
    const val GRID_SIZE = DEFAULT_GRID_SIZE
    const val TOTAL_CELLS = GRID_SIZE * GRID_SIZE
    val SUPPORTED_GRID_SIZES = listOf(2, 3, 5)
    const val MISTAKE_PENALTY_MS = 1_000L
    const val DURATION_LIMIT_MS = 60_000L

    fun sanitizedGridSize(gridSize: Int): Int =
        if (gridSize in SUPPORTED_GRID_SIZES) gridSize else DEFAULT_GRID_SIZE

    fun totalCells(gridSize: Int = DEFAULT_GRID_SIZE): Int {
        val size = sanitizedGridSize(gridSize)
        return size * size
    }

    fun generateBoard(
        seed: Long,
        gridSize: Int = DEFAULT_GRID_SIZE,
        tableNumber: Int = 1
    ): List<Int> {
        val total = totalCells(gridSize)
        val numbers = (1..total).toMutableList()
        val effectiveSeed = if (tableNumber <= 1) {
            seed
        } else {
            seed xor (tableNumber.toLong() * -7046029254386353131L)
        }
        val rng = Random(effectiveSeed)
        for (i in numbers.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = numbers[i]
            numbers[i] = numbers[j]
            numbers[j] = tmp
        }
        return numbers
    }

    fun computeTablePoints(
        gridSize: Int = DEFAULT_GRID_SIZE,
        tableElapsedMs: Long = 0L,
        tableMistakes: Int = 0
    ): Int {
        val size = sanitizedGridSize(gridSize)
        val safeMs = tableElapsedMs.coerceAtLeast(0L)
        val safeMistakes = tableMistakes.coerceAtLeast(0)
        return when (size) {
            2 -> {
                val speed = (25 - (safeMs / 350.0).toInt()).coerceIn(0, 25)
                (40 + speed - safeMistakes * 5).coerceAtLeast(15)
            }
            3 -> {
                val speed = (45 - (safeMs / 450.0).toInt()).coerceIn(0, 45)
                (90 + speed - safeMistakes * 8).coerceAtLeast(30)
            }
            else -> {
                val speed = (120 - (safeMs / 400.0).toInt()).coerceIn(0, 120)
                (220 + speed - safeMistakes * 10).coerceAtLeast(80)
            }
        }
    }

    fun computePartialTablePoints(
        completedCount: Int,
        tableMistakes: Int = 0
    ): Int {
        if (completedCount <= 0) return 0
        return (completedCount * 3 - tableMistakes.coerceAtLeast(0) * 2).coerceAtLeast(5)
    }

    fun effectiveTimeMs(rawElapsedMs: Long, mistakes: Int): Long {
        return rawElapsedMs.coerceAtLeast(0L) + mistakes.coerceAtLeast(0) * MISTAKE_PENALTY_MS
    }

    fun computeScore(
        rawElapsedMs: Long,
        mistakes: Int,
        completedCount: Int,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): Int {
        val size = sanitizedGridSize(gridSize)
        val total = size * size
        if (completedCount <= 0) return 0
        if (completedCount < total) {
            return (completedCount * 5 - mistakes * 4).coerceAtLeast(10)
        }
        val effectiveSec = effectiveTimeMs(rawElapsedMs, mistakes) / 1000.0
        return when (size) {
            2 -> (120 - (effectiveSec * 12.0).toInt() - mistakes * 12).coerceIn(30, 115)
            3 -> (200 - (effectiveSec * 9.0).toInt() - mistakes * 12).coerceIn(50, 190)
            else -> (400 - (effectiveSec * 6.0).toInt() - mistakes * 12).coerceIn(80, 380)
        }
    }

    fun formatDurationSeconds(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val seconds = safe / 1000L
        val centis = (safe % 1000L) / 10L
        return String.format(java.util.Locale.US, "%d.%02ds", seconds, centis)
    }
}

data class BlockMemoryRoundSpec(
    val round: Int,
    val gridDimension: Int,
    val targetCount: Int,
    val memorizeDurationMs: Long
)

object BlockMemoryEngine {
    const val INITIAL_LIVES = 3
    const val DURATION_LIMIT_MS = 60_000L

    fun specForRound(round: Int): BlockMemoryRoundSpec {
        val safeRound = round.coerceAtLeast(1)
        return when (safeRound) {
            1 -> BlockMemoryRoundSpec(round = 1, gridDimension = 3, targetCount = 3, memorizeDurationMs = 1500L)
            2 -> BlockMemoryRoundSpec(round = 2, gridDimension = 3, targetCount = 4, memorizeDurationMs = 1450L)
            3 -> BlockMemoryRoundSpec(round = 3, gridDimension = 4, targetCount = 5, memorizeDurationMs = 1400L)
            4 -> BlockMemoryRoundSpec(round = 4, gridDimension = 4, targetCount = 6, memorizeDurationMs = 1350L)
            5 -> BlockMemoryRoundSpec(round = 5, gridDimension = 4, targetCount = 7, memorizeDurationMs = 1300L)
            6 -> BlockMemoryRoundSpec(round = 6, gridDimension = 5, targetCount = 7, memorizeDurationMs = 1300L)
            7 -> BlockMemoryRoundSpec(round = 7, gridDimension = 5, targetCount = 8, memorizeDurationMs = 1250L)
            8 -> BlockMemoryRoundSpec(round = 8, gridDimension = 5, targetCount = 9, memorizeDurationMs = 1200L)
            9 -> BlockMemoryRoundSpec(round = 9, gridDimension = 5, targetCount = 10, memorizeDurationMs = 1150L)
            10 -> BlockMemoryRoundSpec(round = 10, gridDimension = 5, targetCount = 11, memorizeDurationMs = 1100L)
            else -> {
                val extraTargets = (safeRound - 10) / 2
                val targetCount = (11 + extraTargets).coerceAtMost(15)
                val memorizeMs = (1100L - (safeRound - 10) * 25L).coerceAtLeast(800L)
                BlockMemoryRoundSpec(
                    round = safeRound,
                    gridDimension = 5,
                    targetCount = targetCount,
                    memorizeDurationMs = memorizeMs
                )
            }
        }
    }

    fun generatePattern(seed: Long, round: Int): Set<Int> {
        val spec = specForRound(round)
        val totalCells = spec.gridDimension * spec.gridDimension
        val indices = (0 until totalCells).toMutableList()
        val mixedSeed = seed xor (round.toLong() * -7046029254386353131L)
        val rng = Random(mixedSeed)
        for (i in indices.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = indices[i]
            indices[i] = indices[j]
            indices[j] = tmp
        }
        return indices.take(spec.targetCount).toSet()
    }

    fun computeRoundPoints(round: Int, mistakesInRound: Int): Int {
        val base = 35 + round.coerceAtLeast(1) * 15
        val cleanBonus = if (mistakesInRound <= 0) 20 else 0
        return base + cleanBonus
    }
}

object CodingSprintScoring {
    const val DURATION_LIMIT_MS = 300_000L

    fun computeScore(
        challenge: CodingChallenge,
        passedTests: Int,
        totalTests: Int,
        elapsedMs: Long,
        allPassed: Boolean
    ): Int {
        if (totalTests <= 0) return 0
        if (!allPassed) {
            val fraction = (passedTests.coerceAtLeast(0).toFloat() / totalTests.toFloat()).coerceIn(0f, 1f)
            return ((challenge.points * 0.5f) * fraction).toInt()
        }
        val remainingBonus = ((DURATION_LIMIT_MS - elapsedMs.coerceAtLeast(0L)) / 3000L)
            .toInt()
            .coerceIn(0, 100)
        return challenge.points + remainingBonus
    }
}

object ArenaPlacementScoring {
    fun placementBonus(rank: Int, totalPlayers: Int): Int {
        if (totalPlayers <= 1) return 0
        return when (rank) {
            1 -> 100
            2 -> 50
            3 -> 25
            else -> 0
        }
    }
}

