package com.klix.code.data.arena

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

interface ArenaStatsRepository {
    fun loadRankings(): ArenaRankingsState
    fun getOrCreateLocalPlayerId(): String
    fun getLocalPlayerName(): String
    fun setLocalPlayerName(name: String)
    fun recordMatchResult(
        matchId: String,
        gameType: ArenaGameType,
        roomCode: String?,
        isMultiplayer: Boolean,
        placements: List<ArenaMatchPlacement>,
        schulteClearTimeMs: Long? = null,
        schulteGridSize: Int = SchulteTableEngine.DEFAULT_GRID_SIZE,
        schulteTablesSolved: Int = 0,
        blockMemoryLevelReached: Int = 0,
        blockMemoryScore: Int = 0,
        codingSprintSolvedTimeMs: Long? = null,
        timestampMs: Long = System.currentTimeMillis()
    ): ArenaRankingsState

    fun clearAll()
}

class ArenaStatsRepositoryImpl @JvmOverloads constructor(
    private val context: Context,
    private val storageFileOverride: File? = null,
    private val prefsOverride: SharedPreferences? = null
) : ArenaStatsRepository {

    private val storageFile: File
        get() = storageFileOverride ?: File(context.filesDir, "klix_arena_stats.json")

    private fun getPrefs(): SharedPreferences? {
        if (prefsOverride != null) return prefsOverride
        return try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    override fun getOrCreateLocalPlayerId(): String {
        val prefs = getPrefs()
        val existing = prefs?.getString(KEY_PLAYER_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        prefs?.edit()?.putString(KEY_PLAYER_ID, generated)?.apply()
        return generated
    }

    @Synchronized
    override fun getLocalPlayerName(): String {
        val saved = getPrefs()?.getString(KEY_USER_NAME, "")?.trim().orEmpty()
        if (saved.isNotBlank()) return saved
        val model = try {
            Build.MODEL?.trim().orEmpty()
        } catch (_: Throwable) {
            ""
        }
        return if (model.isNotBlank()) model.take(18) else "Player"
    }

    @Synchronized
    override fun setLocalPlayerName(name: String) {
        val trimmed = name.trim().take(24)
        getPrefs()?.edit()?.putString(KEY_USER_NAME, trimmed)?.apply()
    }

    @Synchronized
    override fun loadRankings(): ArenaRankingsState {
        val file = storageFile
        if (!file.exists()) return ArenaRankingsState()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return ArenaRankingsState()
            fromJson(JSONObject(raw))
        } catch (_: Exception) {
            ArenaRankingsState()
        }
    }

    @Synchronized
    override fun recordMatchResult(
        matchId: String,
        gameType: ArenaGameType,
        roomCode: String?,
        isMultiplayer: Boolean,
        placements: List<ArenaMatchPlacement>,
        schulteClearTimeMs: Long?,
        schulteGridSize: Int,
        schulteTablesSolved: Int,
        blockMemoryLevelReached: Int,
        blockMemoryScore: Int,
        codingSprintSolvedTimeMs: Long?,
        timestampMs: Long
    ): ArenaRankingsState {
        val current = loadRankings()
        val localPlacement = placements.firstOrNull { it.isCurrentUser }

        val earnedPoints = localPlacement?.let { it.scoreEarned + it.placementBonus } ?: 0
        val wonMatch = isMultiplayer && localPlacement?.rank == 1 && placements.size > 1

        val currentStats = current.stats
        val normalizedGrid = SchulteTableEngine.sanitizedGridSize(schulteGridSize)
        val newBestSchulte5x5 = if (normalizedGrid == 5) {
            minTime(currentStats.bestSchulteTimeMs, schulteClearTimeMs)
        } else {
            currentStats.bestSchulteTimeMs
        }
        val newBestSchulte2x2 = if (normalizedGrid == 2) {
            minTime(currentStats.bestSchulte2x2TimeMs, schulteClearTimeMs)
        } else {
            currentStats.bestSchulte2x2TimeMs
        }
        val newBestSchulte3x3 = if (normalizedGrid == 3) {
            minTime(currentStats.bestSchulte3x3TimeMs, schulteClearTimeMs)
        } else {
            currentStats.bestSchulte3x3TimeMs
        }
        val newFastestSprint = minTime(currentStats.fastestCodingSprintMs, codingSprintSolvedTimeMs)

        val updatedStats = currentStats.copy(
            totalArenaPoints = currentStats.totalArenaPoints + earnedPoints,
            matchesPlayed = currentStats.matchesPlayed + 1,
            matchesWon = currentStats.matchesWon + if (wonMatch) 1 else 0,
            soloGamesPlayed = currentStats.soloGamesPlayed + if (!isMultiplayer) 1 else 0,
            bestSchulteTimeMs = newBestSchulte5x5,
            bestSchulte2x2TimeMs = newBestSchulte2x2,
            bestSchulte3x3TimeMs = newBestSchulte3x3,
            bestSchulteTablesSolved = maxOf(currentStats.bestSchulteTablesSolved, schulteTablesSolved),
            bestBlockMemoryLevel = maxOf(currentStats.bestBlockMemoryLevel, blockMemoryLevelReached),
            bestBlockMemoryScore = maxOf(currentStats.bestBlockMemoryScore, blockMemoryScore),
            codingSprintsSolved = currentStats.codingSprintsSolved + if (codingSprintSolvedTimeMs != null) 1 else 0,
            fastestCodingSprintMs = newFastestSprint,
            updatedAtMs = timestampMs
        )

        val peerMap = current.peerStandings.associateBy { it.playerId }.toMutableMap()
        placements.forEach { placement ->
            val existing = peerMap[placement.playerId]
            val deltaPts = placement.scoreEarned + placement.placementBonus
            val isWinner = isMultiplayer && placement.rank == 1 && placements.size > 1
            peerMap[placement.playerId] = if (existing != null) {
                existing.copy(
                    displayName = placement.name,
                    totalPoints = existing.totalPoints + deltaPts,
                    matchesPlayed = existing.matchesPlayed + 1,
                    wins = existing.wins + if (isWinner) 1 else 0,
                    lastPlayedAtMs = timestampMs,
                    isLocalUser = existing.isLocalUser || placement.isCurrentUser
                )
            } else {
                ArenaPeerStandingRecord(
                    playerId = placement.playerId,
                    displayName = placement.name,
                    totalPoints = deltaPts,
                    matchesPlayed = 1,
                    wins = if (isWinner) 1 else 0,
                    lastPlayedAtMs = timestampMs,
                    isLocalUser = placement.isCurrentUser
                )
            }
        }

        val sortedStandings = peerMap.values.sortedWith(
            compareByDescending<ArenaPeerStandingRecord> { it.totalPoints }
                .thenByDescending { it.wins }
                .thenByDescending { it.lastPlayedAtMs }
        )

        val newEntry = ArenaMatchHistoryEntry(
            matchId = matchId,
            gameType = gameType,
            roomCode = roomCode,
            isMultiplayer = isMultiplayer,
            timestampMs = timestampMs,
            placements = placements
        )

        val updatedHistory = (listOf(newEntry) + current.recentMatches.filterNot { it.matchId == matchId })
            .take(MAX_HISTORY)

        val updatedState = ArenaRankingsState(
            stats = updatedStats,
            peerStandings = sortedStandings,
            recentMatches = updatedHistory
        )
        saveRankings(updatedState)
        return updatedState
    }

    @Synchronized
    override fun clearAll() {
        val file = storageFile
        if (file.exists()) {
            file.delete()
        }
    }

    private fun saveRankings(state: ArenaRankingsState) {
        val file = storageFile
        try {
            file.parentFile?.mkdirs()
            val payload = toJson(state).toString(2)
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            tmpFile.writeText(payload, Charsets.UTF_8)
            if (!tmpFile.renameTo(file)) {
                file.writeText(payload, Charsets.UTF_8)
                tmpFile.delete()
            }
        } catch (_: Exception) {}
    }

    private fun toJson(state: ArenaRankingsState): JSONObject {
        val statsObj = JSONObject().apply {
            put("totalArenaPoints", state.stats.totalArenaPoints)
            put("matchesPlayed", state.stats.matchesPlayed)
            put("matchesWon", state.stats.matchesWon)
            put("soloGamesPlayed", state.stats.soloGamesPlayed)
            if (state.stats.bestSchulteTimeMs != null) {
                put("bestSchulteTimeMs", state.stats.bestSchulteTimeMs)
            } else {
                put("bestSchulteTimeMs", JSONObject.NULL)
            }
            if (state.stats.bestSchulte2x2TimeMs != null) {
                put("bestSchulte2x2TimeMs", state.stats.bestSchulte2x2TimeMs)
            } else {
                put("bestSchulte2x2TimeMs", JSONObject.NULL)
            }
            if (state.stats.bestSchulte3x3TimeMs != null) {
                put("bestSchulte3x3TimeMs", state.stats.bestSchulte3x3TimeMs)
            } else {
                put("bestSchulte3x3TimeMs", JSONObject.NULL)
            }
            put("bestBlockMemoryLevel", state.stats.bestBlockMemoryLevel)
            put("bestSchulteTablesSolved", state.stats.bestSchulteTablesSolved)
            put("bestBlockMemoryScore", state.stats.bestBlockMemoryScore)
            put("codingSprintsSolved", state.stats.codingSprintsSolved)
            if (state.stats.fastestCodingSprintMs != null) {
                put("fastestCodingSprintMs", state.stats.fastestCodingSprintMs)
            } else {
                put("fastestCodingSprintMs", JSONObject.NULL)
            }
            put("updatedAtMs", state.stats.updatedAtMs)
        }

        val peersArr = JSONArray().apply {
            state.peerStandings.forEach { peer ->
                put(JSONObject().apply {
                    put("playerId", peer.playerId)
                    put("displayName", peer.displayName)
                    put("totalPoints", peer.totalPoints)
                    put("matchesPlayed", peer.matchesPlayed)
                    put("wins", peer.wins)
                    put("lastPlayedAtMs", peer.lastPlayedAtMs)
                    put("isLocalUser", peer.isLocalUser)
                })
            }
        }

        val matchesArr = JSONArray().apply {
            state.recentMatches.take(MAX_HISTORY).forEach { entry ->
                put(JSONObject().apply {
                    put("matchId", entry.matchId)
                    put("gameType", entry.gameType.id)
                    if (entry.roomCode != null) put("roomCode", entry.roomCode) else put("roomCode", JSONObject.NULL)
                    put("isMultiplayer", entry.isMultiplayer)
                    put("timestampMs", entry.timestampMs)
                    put("placements", JSONArray().apply {
                        entry.placements.forEach { p ->
                            put(JSONObject().apply {
                                put("rank", p.rank)
                                put("playerId", p.playerId)
                                put("name", p.name)
                                put("scoreEarned", p.scoreEarned)
                                put("placementBonus", p.placementBonus)
                                put("totalPointsAfterMatch", p.totalPointsAfterMatch)
                                put("metricDisplay", p.metricDisplay)
                                if (p.finishTimeMs != null) put("finishTimeMs", p.finishTimeMs) else put("finishTimeMs", JSONObject.NULL)
                                put("isCurrentUser", p.isCurrentUser)
                            })
                        }
                    })
                })
            }
        }

        return JSONObject().apply {
            put("stats", statsObj)
            put("peerStandings", peersArr)
            put("recentMatches", matchesArr)
        }
    }

    private fun fromJson(root: JSONObject): ArenaRankingsState {
        val statsObj = root.optJSONObject("stats")
        val stats = if (statsObj != null) {
            ArenaPlayerStats(
                totalArenaPoints = statsObj.optInt("totalArenaPoints", 0),
                matchesPlayed = statsObj.optInt("matchesPlayed", 0),
                matchesWon = statsObj.optInt("matchesWon", 0),
                soloGamesPlayed = statsObj.optInt("soloGamesPlayed", 0),
                bestSchulteTimeMs = if (statsObj.isNull("bestSchulteTimeMs")) null else statsObj.optLong("bestSchulteTimeMs"),
                bestSchulte2x2TimeMs = if (statsObj.isNull("bestSchulte2x2TimeMs")) null else statsObj.optLong("bestSchulte2x2TimeMs"),
                bestSchulte3x3TimeMs = if (statsObj.isNull("bestSchulte3x3TimeMs")) null else statsObj.optLong("bestSchulte3x3TimeMs"),
                bestSchulteTablesSolved = statsObj.optInt("bestSchulteTablesSolved", 0),
                bestBlockMemoryLevel = statsObj.optInt("bestBlockMemoryLevel", 0),
                bestBlockMemoryScore = statsObj.optInt("bestBlockMemoryScore", 0),
                codingSprintsSolved = statsObj.optInt("codingSprintsSolved", 0),
                fastestCodingSprintMs = if (statsObj.isNull("fastestCodingSprintMs")) null else statsObj.optLong("fastestCodingSprintMs"),
                updatedAtMs = statsObj.optLong("updatedAtMs", 0L)
            )
        } else {
            ArenaPlayerStats()
        }

        val peers = mutableListOf<ArenaPeerStandingRecord>()
        val peersArr = root.optJSONArray("peerStandings")
        if (peersArr != null) {
            for (i in 0 until peersArr.length()) {
                val obj = peersArr.optJSONObject(i) ?: continue
                peers.add(
                    ArenaPeerStandingRecord(
                        playerId = obj.optString("playerId", ""),
                        displayName = obj.optString("displayName", "Player"),
                        totalPoints = obj.optInt("totalPoints", 0),
                        matchesPlayed = obj.optInt("matchesPlayed", 0),
                        wins = obj.optInt("wins", 0),
                        lastPlayedAtMs = obj.optLong("lastPlayedAtMs", 0L),
                        isLocalUser = obj.optBoolean("isLocalUser", false)
                    )
                )
            }
        }

        val matches = mutableListOf<ArenaMatchHistoryEntry>()
        val matchesArr = root.optJSONArray("recentMatches")
        if (matchesArr != null) {
            for (i in 0 until matchesArr.length()) {
                val obj = matchesArr.optJSONObject(i) ?: continue
                val gameType = ArenaGameType.fromId(obj.optString("gameType")) ?: continue
                val placementsArr = obj.optJSONArray("placements")
                val placements = mutableListOf<ArenaMatchPlacement>()
                if (placementsArr != null) {
                    for (j in 0 until placementsArr.length()) {
                        val pObj = placementsArr.optJSONObject(j) ?: continue
                        placements.add(
                            ArenaMatchPlacement(
                                rank = pObj.optInt("rank", j + 1),
                                playerId = pObj.optString("playerId", ""),
                                name = pObj.optString("name", "Player"),
                                scoreEarned = pObj.optInt("scoreEarned", 0),
                                placementBonus = pObj.optInt("placementBonus", 0),
                                totalPointsAfterMatch = pObj.optInt("totalPointsAfterMatch", 0),
                                metricDisplay = pObj.optString("metricDisplay", ""),
                                finishTimeMs = if (pObj.isNull("finishTimeMs")) null else pObj.optLong("finishTimeMs"),
                                isCurrentUser = pObj.optBoolean("isCurrentUser", false)
                            )
                        )
                    }
                }
                matches.add(
                    ArenaMatchHistoryEntry(
                        matchId = obj.optString("matchId", ""),
                        gameType = gameType,
                        roomCode = if (obj.isNull("roomCode")) null else obj.optString("roomCode"),
                        isMultiplayer = obj.optBoolean("isMultiplayer", false),
                        timestampMs = obj.optLong("timestampMs", 0L),
                        placements = placements
                    )
                )
            }
        }

        return ArenaRankingsState(
            stats = stats,
            peerStandings = peers,
            recentMatches = matches
        )
    }

    private fun minTime(current: Long?, candidate: Long?): Long? = when {
        candidate == null -> current
        current == null -> candidate
        else -> minOf(current, candidate)
    }

    companion object {
        private const val PREFS_NAME = "klix_prefs"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_PLAYER_ID = "arena_player_id"
        private const val MAX_HISTORY = 30
    }
}

