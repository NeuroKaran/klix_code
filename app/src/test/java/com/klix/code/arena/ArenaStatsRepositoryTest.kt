package com.klix.code.arena

import android.app.Application
import android.content.SharedPreferences
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaMatchPlacement
import com.klix.code.data.arena.ArenaStatsRepositoryImpl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import java.io.File

class ArenaStatsRepositoryTest {

    private lateinit var tempDir: File
    private lateinit var mockApp: Application
    private lateinit var fakePrefs: InMemorySharedPreferences

    @Before
    fun setup() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "klix_arena_stats_test_${System.nanoTime()}")
        tempDir.mkdirs()
        mockApp = mock(Application::class.java)
        fakePrefs = InMemorySharedPreferences()
    }

    @Test
    fun testFreshRepositoryHasZeroMockData() {
        val storageFile = File(tempDir, "stats.json")
        val repo = ArenaStatsRepositoryImpl(mockApp, storageFileOverride = storageFile, prefsOverride = fakePrefs)

        val rankings = repo.loadRankings()
        assertEquals(0, rankings.stats.totalArenaPoints)
        assertEquals(0, rankings.stats.matchesPlayed)
        assertEquals(0, rankings.stats.matchesWon)
        assertNull(rankings.stats.bestSchulteTimeMs)
        assertEquals(0, rankings.stats.bestBlockMemoryLevel)
        assertTrue(rankings.peerStandings.isEmpty())
        assertTrue(rankings.recentMatches.isEmpty())
    }

    @Test
    fun testRecordsRealSoloAndMultiplayerMatchesAndPersistsAcrossReloads() {
        val storageFile = File(tempDir, "stats_roundtrip.json")
        val repo = ArenaStatsRepositoryImpl(mockApp, storageFileOverride = storageFile, prefsOverride = fakePrefs)

        repo.setLocalPlayerName("Karan")
        val localId = repo.getOrCreateLocalPlayerId()
        assertEquals("Karan", repo.getLocalPlayerName())

        // 1. Record Solo Schulte Table match
        repo.recordMatchResult(
            matchId = "solo_1",
            gameType = ArenaGameType.SCHULTE_TABLE,
            roomCode = null,
            isMultiplayer = false,
            placements = listOf(
                ArenaMatchPlacement(
                    rank = 1,
                    playerId = localId,
                    name = "Karan",
                    scoreEarned = 260,
                    placementBonus = 0,
                    totalPointsAfterMatch = 260,
                    metricDisplay = "21.50s • 0 err",
                    finishTimeMs = 21_500L,
                    isCurrentUser = true
                )
            ),
            schulteClearTimeMs = 21_500L,
            timestampMs = 1_000L
        )

        // 2. Record Multiplayer Block Memory win against real peer "Vikram"
        val updated = repo.recordMatchResult(
            matchId = "lan_2",
            gameType = ArenaGameType.BLOCK_MEMORY,
            roomCode = "H9KP",
            isMultiplayer = true,
            placements = listOf(
                ArenaMatchPlacement(
                    rank = 1,
                    playerId = localId,
                    name = "Karan",
                    scoreEarned = 310,
                    placementBonus = 100,
                    totalPointsAfterMatch = 410,
                    metricDisplay = "Round 5 • 310 pts",
                    finishTimeMs = 45_000L,
                    isCurrentUser = true
                ),
                ArenaMatchPlacement(
                    rank = 2,
                    playerId = "peer_vikram",
                    name = "Vikram",
                    scoreEarned = 240,
                    placementBonus = 50,
                    totalPointsAfterMatch = 290,
                    metricDisplay = "Round 4 • 240 pts",
                    finishTimeMs = 40_000L,
                    isCurrentUser = false
                )
            ),
            blockMemoryLevelReached = 5,
            blockMemoryScore = 310,
            timestampMs = 2_000L
        )

        assertEquals(670, updated.stats.totalArenaPoints)
        assertEquals(2, updated.stats.matchesPlayed)
        assertEquals(1, updated.stats.matchesWon)
        assertEquals(1, updated.stats.soloGamesPlayed)
        assertEquals(21_500L, updated.stats.bestSchulteTimeMs)
        assertNull(updated.stats.bestSchulte2x2TimeMs)
        assertNull(updated.stats.bestSchulte3x3TimeMs)

        // 3. Record 2x2 and 3x3 Schulte Table personal bests independently of 5x5
        repo.recordMatchResult(
            matchId = "solo_2x2",
            gameType = ArenaGameType.SCHULTE_TABLE,
            roomCode = null,
            isMultiplayer = false,
            placements = listOf(
                ArenaMatchPlacement(
                    rank = 1,
                    playerId = localId,
                    name = "Karan",
                    scoreEarned = 95,
                    placementBonus = 0,
                    totalPointsAfterMatch = 765,
                    metricDisplay = "2×2 • 1.80s • 0 err",
                    finishTimeMs = 1_800L,
                    isCurrentUser = true
                )
            ),
            schulteClearTimeMs = 1_800L,
            schulteGridSize = 2,
            schulteTablesSolved = 4,
            timestampMs = 3_000L
        )
        val after3x3 = repo.recordMatchResult(
            matchId = "solo_3x3",
            gameType = ArenaGameType.SCHULTE_TABLE,
            roomCode = null,
            isMultiplayer = false,
            placements = listOf(
                ArenaMatchPlacement(
                    rank = 1,
                    playerId = localId,
                    name = "Karan",
                    scoreEarned = 140,
                    placementBonus = 0,
                    totalPointsAfterMatch = 905,
                    metricDisplay = "3×3 • 5.10s • 0 err",
                    finishTimeMs = 5_100L,
                    isCurrentUser = true
                )
            ),
            schulteClearTimeMs = 5_100L,
            schulteGridSize = 3,
            schulteTablesSolved = 5,
            timestampMs = 4_000L
        )

        assertEquals(21_500L, after3x3.stats.bestSchulteTimeMs)
        assertEquals(1_800L, after3x3.stats.bestSchulte2x2TimeMs)
        assertEquals(5_100L, after3x3.stats.bestSchulte3x3TimeMs)
        assertEquals(5, after3x3.stats.bestSchulteTablesSolved)
        assertEquals(5, after3x3.stats.bestBlockMemoryLevel)
        assertEquals(310, after3x3.stats.bestBlockMemoryScore)
        assertEquals(2, after3x3.peerStandings.size)
        assertEquals(4, after3x3.recentMatches.size)

        // Reload from disk in fresh repository instance
        val reloaded = ArenaStatsRepositoryImpl(mockApp, storageFileOverride = storageFile, prefsOverride = fakePrefs).loadRankings()
        assertEquals(after3x3, reloaded)

        // Clear all
        repo.clearAll()
        val afterClear = repo.loadRankings()
        assertEquals(0, afterClear.stats.totalArenaPoints)
        assertTrue(afterClear.peerStandings.isEmpty())
        assertTrue(afterClear.recentMatches.isEmpty())
    }
}

class InMemorySharedPreferences : SharedPreferences {
    private val map = linkedMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = map.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
    override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = linkedMapOf<String, Any?>()
        private var clearAll = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = values
        }
        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun remove(key: String?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = null
        }
        override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
        override fun commit(): Boolean {
            if (clearAll) map.clear()
            pending.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
            return true
        }
        override fun apply() {
            commit()
        }
    }
}

