package com.klix.code.data.arena

enum class ArenaGameType(
    val id: String,
    val title: String,
    val badge: String,
    val subtitle: String
) {
    CODING_SPRINT(
        id = "coding_sprint",
        title = "Coding Sprint",
        badge = "Multi",
        subtitle = "Algorithms & live debugging"
    ),
    BLOCK_MEMORY(
        id = "block_memory",
        title = "Block Memory",
        badge = "Recall",
        subtitle = "Visual pattern memory duel"
    ),
    SCHULTE_TABLE(
        id = "schulte_table",
        title = "Schulte Table",
        badge = "1 Min",
        subtitle = "Solve max tables in 60s"
    );

    companion object {
        fun fromId(id: String?): ArenaGameType? = entries.find { it.id == id }
    }
}

enum class ArenaConnectionMode {
    SOLO,
    HOST,
    CLIENT
}

enum class ArenaRoomPhase {
    OFFLINE,
    LOBBY,
    COUNTDOWN,
    PLAYING,
    RESULTS
}

data class ArenaPlayer(
    val playerId: String,
    val name: String,
    val points: Int = 0,
    val rank: Int = 1,
    val isHost: Boolean = false,
    val isCurrentUser: Boolean = false,
    val isReady: Boolean = false,
    val isConnected: Boolean = true,
    val progressFraction: Float = 0f,
    val liveStatusText: String = "",
    val matchScore: Int = 0,
    val matchFinished: Boolean = false,
    val matchFinishTimeMs: Long? = null,
    val mistakeCount: Int = 0
)

enum class DiscoverySource {
    UDP_BROADCAST,
    NSD_MDNS,
    GATEWAY_PROBE
}

data class DiscoveredArenaRoom(
    val roomCode: String,
    val roomName: String,
    val hostName: String,
    val hostIp: String,
    val tcpPort: Int,
    val playerCount: Int,
    val maxPlayers: Int,
    val inMatch: Boolean,
    val activeGame: ArenaGameType? = null,
    val discoverySource: DiscoverySource,
    val lastSeenAtMs: Long
)

data class ArenaMatchConfig(
    val matchId: String,
    val gameType: ArenaGameType,
    val seed: Long,
    val challengeId: String? = null,
    val schulteGridSize: Int = 5,
    val countdownSeconds: Int = 3,
    val durationLimitMs: Long
)

data class ArenaMatchPlacement(
    val rank: Int,
    val playerId: String,
    val name: String,
    val scoreEarned: Int,
    val placementBonus: Int,
    val totalPointsAfterMatch: Int,
    val metricDisplay: String,
    val finishTimeMs: Long? = null,
    val isCurrentUser: Boolean = false
)

data class ArenaMatchHistoryEntry(
    val matchId: String,
    val gameType: ArenaGameType,
    val roomCode: String?,
    val isMultiplayer: Boolean,
    val timestampMs: Long,
    val placements: List<ArenaMatchPlacement>
)

data class ArenaPeerStandingRecord(
    val playerId: String,
    val displayName: String,
    val totalPoints: Int,
    val matchesPlayed: Int,
    val wins: Int,
    val lastPlayedAtMs: Long,
    val isLocalUser: Boolean = false
)

data class ArenaPlayerStats(
    val totalArenaPoints: Int = 0,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val soloGamesPlayed: Int = 0,
    val bestSchulteTimeMs: Long? = null,
    val bestSchulte2x2TimeMs: Long? = null,
    val bestSchulte3x3TimeMs: Long? = null,
    val bestSchulteTablesSolved: Int = 0,
    val bestBlockMemoryLevel: Int = 0,
    val bestBlockMemoryScore: Int = 0,
    val codingSprintsSolved: Int = 0,
    val fastestCodingSprintMs: Long? = null,
    val updatedAtMs: Long = 0L
) {
    fun bestSchulteTimeFor(gridSize: Int): Long? = when (gridSize) {
        2 -> bestSchulte2x2TimeMs
        3 -> bestSchulte3x3TimeMs
        else -> bestSchulteTimeMs
    }
}

data class ArenaRankingsState(
    val stats: ArenaPlayerStats = ArenaPlayerStats(),
    val peerStandings: List<ArenaPeerStandingRecord> = emptyList(),
    val recentMatches: List<ArenaMatchHistoryEntry> = emptyList()
)

data class ArenaNetworkStatus(
    val isWifiOrHotspotActive: Boolean = false,
    val localIpAddress: String? = null,
    val gatewayIpAddress: String? = null,
    val interfaceHint: String = "Checking local network..."
)

