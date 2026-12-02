package com.klix.code.data.arena.lan

import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaMatchConfig
import com.klix.code.data.arena.ArenaMatchPlacement
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.ArenaRoomPhase
import org.json.JSONArray
import org.json.JSONObject

sealed class ArenaLanMessage {
    abstract val type: String

    // UDP Discovery
    data class DiscoverProbe(
        val senderId: String,
        val senderName: String
    ) : ArenaLanMessage() {
        override val type: String = TYPE_DISCOVER_PROBE
    }

    data class RoomAdvert(
        val roomCode: String,
        val roomName: String,
        val hostName: String,
        val hostIp: String,
        val tcpPort: Int,
        val playerCount: Int,
        val maxPlayers: Int,
        val inMatch: Boolean,
        val activeGame: ArenaGameType?
    ) : ArenaLanMessage() {
        override val type: String = TYPE_ROOM_ADVERT
    }

    // TCP Handshake & Room Sync
    data class JoinRequest(
        val playerId: String,
        val playerName: String,
        val roomCode: String,
        val directIpJoin: Boolean = false,
        val protocolVersion: Int = PROTOCOL_VERSION
    ) : ArenaLanMessage() {
        override val type: String = TYPE_JOIN_REQUEST
    }

    data class JoinAccepted(
        val roomCode: String,
        val roomName: String,
        val hostId: String,
        val hostName: String,
        val assignedPlayerId: String
    ) : ArenaLanMessage() {
        override val type: String = TYPE_JOIN_ACCEPTED
    }

    data class JoinRejected(
        val reason: String
    ) : ArenaLanMessage() {
        override val type: String = TYPE_JOIN_REJECTED
    }

    data class RoomStateSnapshot(
        val roomCode: String,
        val roomName: String,
        val hostId: String,
        val phase: ArenaRoomPhase,
        val players: List<ArenaPlayer>,
        val activeMatch: ArenaMatchConfig?
    ) : ArenaLanMessage() {
        override val type: String = TYPE_ROOM_STATE_SNAPSHOT
    }

    data class PlayerReady(
        val playerId: String,
        val ready: Boolean
    ) : ArenaLanMessage() {
        override val type: String = TYPE_PLAYER_READY
    }

    data class MatchCountdown(
        val config: ArenaMatchConfig
    ) : ArenaLanMessage() {
        override val type: String = TYPE_MATCH_COUNTDOWN
    }

    data class MatchStart(
        val matchId: String,
        val hostEpochMs: Long
    ) : ArenaLanMessage() {
        override val type: String = TYPE_MATCH_START
    }

    data class PlayerProgress(
        val matchId: String,
        val playerId: String,
        val progressFraction: Float,
        val matchScore: Int,
        val liveStatusText: String,
        val finished: Boolean,
        val finishTimeMs: Long?,
        val mistakeCount: Int
    ) : ArenaLanMessage() {
        override val type: String = TYPE_PLAYER_PROGRESS
    }

    data class MatchResults(
        val matchId: String,
        val gameType: ArenaGameType,
        val placements: List<ArenaMatchPlacement>,
        val updatedPlayers: List<ArenaPlayer>
    ) : ArenaLanMessage() {
        override val type: String = TYPE_MATCH_RESULTS
    }

    data class Ping(val timestampMs: Long) : ArenaLanMessage() {
        override val type: String = TYPE_PING
    }

    data class Pong(val timestampMs: Long) : ArenaLanMessage() {
        override val type: String = TYPE_PONG
    }

    data class Leave(val playerId: String) : ArenaLanMessage() {
        override val type: String = TYPE_LEAVE
    }

    data class HostClosing(val reason: String) : ArenaLanMessage() {
        override val type: String = TYPE_HOST_CLOSING
    }

    companion object {
        const val PROTOCOL_VERSION = 1
        const val DISCOVERY_UDP_PORT = 47842
        const val PREFERRED_TCP_PORT = 47843
        const val NSD_SERVICE_TYPE = "_klixarena._tcp."
        const val MAX_PLAYERS = 8

        const val TYPE_DISCOVER_PROBE = "DISCOVER_PROBE"
        const val TYPE_ROOM_ADVERT = "ROOM_ADVERT"
        const val TYPE_JOIN_REQUEST = "JOIN_REQUEST"
        const val TYPE_JOIN_ACCEPTED = "JOIN_ACCEPTED"
        const val TYPE_JOIN_REJECTED = "JOIN_REJECTED"
        const val TYPE_ROOM_STATE_SNAPSHOT = "ROOM_STATE_SNAPSHOT"
        const val TYPE_PLAYER_READY = "PLAYER_READY"
        const val TYPE_MATCH_COUNTDOWN = "MATCH_COUNTDOWN"
        const val TYPE_MATCH_START = "MATCH_START"
        const val TYPE_PLAYER_PROGRESS = "PLAYER_PROGRESS"
        const val TYPE_MATCH_RESULTS = "MATCH_RESULTS"
        const val TYPE_PING = "PING"
        const val TYPE_PONG = "PONG"
        const val TYPE_LEAVE = "LEAVE"
        const val TYPE_HOST_CLOSING = "HOST_CLOSING"
    }
}

object ArenaProtocolCodec {

    fun encode(message: ArenaLanMessage): String {
        val obj = JSONObject().put("type", message.type)
        when (message) {
            is ArenaLanMessage.DiscoverProbe -> {
                obj.put("senderId", message.senderId)
                obj.put("senderName", message.senderName)
            }
            is ArenaLanMessage.RoomAdvert -> {
                obj.put("roomCode", message.roomCode)
                obj.put("roomName", message.roomName)
                obj.put("hostName", message.hostName)
                obj.put("hostIp", message.hostIp)
                obj.put("tcpPort", message.tcpPort)
                obj.put("playerCount", message.playerCount)
                obj.put("maxPlayers", message.maxPlayers)
                obj.put("inMatch", message.inMatch)
                obj.put("activeGame", message.activeGame?.id ?: JSONObject.NULL)
            }
            is ArenaLanMessage.JoinRequest -> {
                obj.put("playerId", message.playerId)
                obj.put("playerName", message.playerName)
                obj.put("roomCode", message.roomCode)
                obj.put("directIpJoin", message.directIpJoin)
                obj.put("protocolVersion", message.protocolVersion)
            }
            is ArenaLanMessage.JoinAccepted -> {
                obj.put("roomCode", message.roomCode)
                obj.put("roomName", message.roomName)
                obj.put("hostId", message.hostId)
                obj.put("hostName", message.hostName)
                obj.put("assignedPlayerId", message.assignedPlayerId)
            }
            is ArenaLanMessage.JoinRejected -> {
                obj.put("reason", message.reason)
            }
            is ArenaLanMessage.RoomStateSnapshot -> {
                obj.put("roomCode", message.roomCode)
                obj.put("roomName", message.roomName)
                obj.put("hostId", message.hostId)
                obj.put("phase", message.phase.name)
                obj.put("players", playersToJson(message.players))
                obj.put("activeMatch", message.activeMatch?.let(::matchConfigToJson) ?: JSONObject.NULL)
            }
            is ArenaLanMessage.PlayerReady -> {
                obj.put("playerId", message.playerId)
                obj.put("ready", message.ready)
            }
            is ArenaLanMessage.MatchCountdown -> {
                obj.put("config", matchConfigToJson(message.config))
            }
            is ArenaLanMessage.MatchStart -> {
                obj.put("matchId", message.matchId)
                obj.put("hostEpochMs", message.hostEpochMs)
            }
            is ArenaLanMessage.PlayerProgress -> {
                obj.put("matchId", message.matchId)
                obj.put("playerId", message.playerId)
                obj.put("progressFraction", message.progressFraction.toDouble())
                obj.put("matchScore", message.matchScore)
                obj.put("liveStatusText", message.liveStatusText)
                obj.put("finished", message.finished)
                obj.put("finishTimeMs", message.finishTimeMs ?: JSONObject.NULL)
                obj.put("mistakeCount", message.mistakeCount)
            }
            is ArenaLanMessage.MatchResults -> {
                obj.put("matchId", message.matchId)
                obj.put("gameType", message.gameType.id)
                obj.put("placements", placementsToJson(message.placements))
                obj.put("updatedPlayers", playersToJson(message.updatedPlayers))
            }
            is ArenaLanMessage.Ping -> obj.put("timestampMs", message.timestampMs)
            is ArenaLanMessage.Pong -> obj.put("timestampMs", message.timestampMs)
            is ArenaLanMessage.Leave -> obj.put("playerId", message.playerId)
            is ArenaLanMessage.HostClosing -> obj.put("reason", message.reason)
        }
        return obj.toString()
    }

    fun decode(raw: String): ArenaLanMessage? {
        if (raw.isBlank()) return null
        return try {
            val obj = JSONObject(raw)
            when (obj.optString("type")) {
                ArenaLanMessage.TYPE_DISCOVER_PROBE -> ArenaLanMessage.DiscoverProbe(
                    senderId = obj.optString("senderId", ""),
                    senderName = obj.optString("senderName", "")
                )
                ArenaLanMessage.TYPE_ROOM_ADVERT -> ArenaLanMessage.RoomAdvert(
                    roomCode = obj.optString("roomCode", ""),
                    roomName = obj.optString("roomName", ""),
                    hostName = obj.optString("hostName", ""),
                    hostIp = obj.optString("hostIp", ""),
                    tcpPort = obj.optInt("tcpPort", ArenaLanMessage.PREFERRED_TCP_PORT),
                    playerCount = obj.optInt("playerCount", 1),
                    maxPlayers = obj.optInt("maxPlayers", ArenaLanMessage.MAX_PLAYERS),
                    inMatch = obj.optBoolean("inMatch", false),
                    activeGame = if (obj.isNull("activeGame")) null else ArenaGameType.fromId(obj.optString("activeGame"))
                )
                ArenaLanMessage.TYPE_JOIN_REQUEST -> ArenaLanMessage.JoinRequest(
                    playerId = obj.optString("playerId", ""),
                    playerName = obj.optString("playerName", "Player"),
                    roomCode = obj.optString("roomCode", ""),
                    directIpJoin = obj.optBoolean("directIpJoin", false),
                    protocolVersion = obj.optInt("protocolVersion", ArenaLanMessage.PROTOCOL_VERSION)
                )
                ArenaLanMessage.TYPE_JOIN_ACCEPTED -> ArenaLanMessage.JoinAccepted(
                    roomCode = obj.optString("roomCode", ""),
                    roomName = obj.optString("roomName", ""),
                    hostId = obj.optString("hostId", ""),
                    hostName = obj.optString("hostName", ""),
                    assignedPlayerId = obj.optString("assignedPlayerId", "")
                )
                ArenaLanMessage.TYPE_JOIN_REJECTED -> ArenaLanMessage.JoinRejected(
                    reason = obj.optString("reason", "Unable to join room")
                )
                ArenaLanMessage.TYPE_ROOM_STATE_SNAPSHOT -> {
                    val phaseName = obj.optString("phase", ArenaRoomPhase.LOBBY.name)
                    val phase = ArenaRoomPhase.entries.find { it.name == phaseName } ?: ArenaRoomPhase.LOBBY
                    val matchObj = obj.optJSONObject("activeMatch")
                    ArenaLanMessage.RoomStateSnapshot(
                        roomCode = obj.optString("roomCode", ""),
                        roomName = obj.optString("roomName", ""),
                        hostId = obj.optString("hostId", ""),
                        phase = phase,
                        players = playersFromJson(obj.optJSONArray("players")),
                        activeMatch = matchObj?.let(::matchConfigFromJson)
                    )
                }
                ArenaLanMessage.TYPE_PLAYER_READY -> ArenaLanMessage.PlayerReady(
                    playerId = obj.optString("playerId", ""),
                    ready = obj.optBoolean("ready", false)
                )
                ArenaLanMessage.TYPE_MATCH_COUNTDOWN -> {
                    val cfg = obj.optJSONObject("config")?.let(::matchConfigFromJson) ?: return null
                    ArenaLanMessage.MatchCountdown(cfg)
                }
                ArenaLanMessage.TYPE_MATCH_START -> ArenaLanMessage.MatchStart(
                    matchId = obj.optString("matchId", ""),
                    hostEpochMs = obj.optLong("hostEpochMs", 0L)
                )
                ArenaLanMessage.TYPE_PLAYER_PROGRESS -> ArenaLanMessage.PlayerProgress(
                    matchId = obj.optString("matchId", ""),
                    playerId = obj.optString("playerId", ""),
                    progressFraction = obj.optDouble("progressFraction", 0.0).toFloat().coerceIn(0f, 1f),
                    matchScore = obj.optInt("matchScore", 0),
                    liveStatusText = obj.optString("liveStatusText", ""),
                    finished = obj.optBoolean("finished", false),
                    finishTimeMs = if (obj.isNull("finishTimeMs")) null else obj.optLong("finishTimeMs"),
                    mistakeCount = obj.optInt("mistakeCount", 0)
                )
                ArenaLanMessage.TYPE_MATCH_RESULTS -> {
                    val gameType = ArenaGameType.fromId(obj.optString("gameType")) ?: return null
                    ArenaLanMessage.MatchResults(
                        matchId = obj.optString("matchId", ""),
                        gameType = gameType,
                        placements = placementsFromJson(obj.optJSONArray("placements")),
                        updatedPlayers = playersFromJson(obj.optJSONArray("updatedPlayers"))
                    )
                }
                ArenaLanMessage.TYPE_PING -> ArenaLanMessage.Ping(obj.optLong("timestampMs", 0L))
                ArenaLanMessage.TYPE_PONG -> ArenaLanMessage.Pong(obj.optLong("timestampMs", 0L))
                ArenaLanMessage.TYPE_LEAVE -> ArenaLanMessage.Leave(obj.optString("playerId", ""))
                ArenaLanMessage.TYPE_HOST_CLOSING -> ArenaLanMessage.HostClosing(obj.optString("reason", "Host closed the room"))
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun matchConfigToJson(c: ArenaMatchConfig): JSONObject = JSONObject().apply {
        put("matchId", c.matchId)
        put("gameType", c.gameType.id)
        put("seed", c.seed)
        put("challengeId", c.challengeId ?: JSONObject.NULL)
        put("schulteGridSize", c.schulteGridSize)
        put("countdownSeconds", c.countdownSeconds)
        put("durationLimitMs", c.durationLimitMs)
    }

    private fun matchConfigFromJson(obj: JSONObject): ArenaMatchConfig? {
        val gameType = ArenaGameType.fromId(obj.optString("gameType")) ?: return null
        return ArenaMatchConfig(
            matchId = obj.optString("matchId", ""),
            gameType = gameType,
            seed = obj.optLong("seed", 0L),
            challengeId = if (obj.isNull("challengeId")) null else obj.optString("challengeId"),
            schulteGridSize = obj.optInt("schulteGridSize", 5),
            countdownSeconds = obj.optInt("countdownSeconds", 3),
            durationLimitMs = obj.optLong("durationLimitMs", 60_000L)
        )
    }

    private fun playersToJson(players: List<ArenaPlayer>): JSONArray = JSONArray().apply {
        players.forEach { p ->
            put(JSONObject().apply {
                put("playerId", p.playerId)
                put("name", p.name)
                put("points", p.points)
                put("rank", p.rank)
                put("isHost", p.isHost)
                put("isReady", p.isReady)
                put("isConnected", p.isConnected)
                put("progressFraction", p.progressFraction.toDouble())
                put("liveStatusText", p.liveStatusText)
                put("matchScore", p.matchScore)
                put("matchFinished", p.matchFinished)
                put("matchFinishTimeMs", p.matchFinishTimeMs ?: JSONObject.NULL)
                put("mistakeCount", p.mistakeCount)
            })
        }
    }

    private fun playersFromJson(arr: JSONArray?): List<ArenaPlayer> {
        if (arr == null) return emptyList()
        val list = ArrayList<ArenaPlayer>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                ArenaPlayer(
                    playerId = obj.optString("playerId", ""),
                    name = obj.optString("name", "Player"),
                    points = obj.optInt("points", 0),
                    rank = obj.optInt("rank", i + 1),
                    isHost = obj.optBoolean("isHost", false),
                    isCurrentUser = false,
                    isReady = obj.optBoolean("isReady", false),
                    isConnected = obj.optBoolean("isConnected", true),
                    progressFraction = obj.optDouble("progressFraction", 0.0).toFloat().coerceIn(0f, 1f),
                    liveStatusText = obj.optString("liveStatusText", ""),
                    matchScore = obj.optInt("matchScore", 0),
                    matchFinished = obj.optBoolean("matchFinished", false),
                    matchFinishTimeMs = if (obj.isNull("matchFinishTimeMs")) null else obj.optLong("matchFinishTimeMs"),
                    mistakeCount = obj.optInt("mistakeCount", 0)
                )
            )
        }
        return list
    }

    private fun placementsToJson(placements: List<ArenaMatchPlacement>): JSONArray = JSONArray().apply {
        placements.forEach { p ->
            put(JSONObject().apply {
                put("rank", p.rank)
                put("playerId", p.playerId)
                put("name", p.name)
                put("scoreEarned", p.scoreEarned)
                put("placementBonus", p.placementBonus)
                put("totalPointsAfterMatch", p.totalPointsAfterMatch)
                put("metricDisplay", p.metricDisplay)
                put("finishTimeMs", p.finishTimeMs ?: JSONObject.NULL)
            })
        }
    }

    private fun placementsFromJson(arr: JSONArray?): List<ArenaMatchPlacement> {
        if (arr == null) return emptyList()
        val list = ArrayList<ArenaMatchPlacement>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                ArenaMatchPlacement(
                    rank = obj.optInt("rank", i + 1),
                    playerId = obj.optString("playerId", ""),
                    name = obj.optString("name", "Player"),
                    scoreEarned = obj.optInt("scoreEarned", 0),
                    placementBonus = obj.optInt("placementBonus", 0),
                    totalPointsAfterMatch = obj.optInt("totalPointsAfterMatch", 0),
                    metricDisplay = obj.optString("metricDisplay", ""),
                    finishTimeMs = if (obj.isNull("finishTimeMs")) null else obj.optLong("finishTimeMs"),
                    isCurrentUser = false
                )
            )
        }
        return list
    }
}

