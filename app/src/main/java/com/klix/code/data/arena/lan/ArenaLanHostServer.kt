package com.klix.code.data.arena.lan

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaMatchConfig
import com.klix.code.data.arena.ArenaMatchPlacement
import com.klix.code.data.arena.ArenaPlacementScoring
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.ArenaRoomPhase
import com.klix.code.data.arena.ArenaSprintCatalog
import com.klix.code.data.arena.BlockMemoryEngine
import com.klix.code.data.arena.CodingSprintScoring
import com.klix.code.data.arena.SchulteTableEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.Random
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class ArenaHostRoomState(
    val isHosting: Boolean = false,
    val roomCode: String = "",
    val roomName: String = "",
    val hostIp: String = "",
    val tcpPort: Int = 0,
    val phase: ArenaRoomPhase = ArenaRoomPhase.OFFLINE,
    val players: List<ArenaPlayer> = emptyList(),
    val activeMatch: ArenaMatchConfig? = null,
    val lastPlacements: List<ArenaMatchPlacement> = emptyList()
)

sealed class ArenaHostEvent {
    data class MatchCountdown(val config: ArenaMatchConfig) : ArenaHostEvent()
    data class MatchStarted(val matchId: String, val hostEpochMs: Long) : ArenaHostEvent()
    data class MatchFinished(val result: ArenaLanMessage.MatchResults) : ArenaHostEvent()
    data class HostError(val message: String) : ArenaHostEvent()
}

class ArenaLanHostServer(
    private val context: Context?,
    private val networkEnv: ArenaNetworkEnvironment,
    private val preferredTcpPort: Int = ArenaLanMessage.PREFERRED_TCP_PORT,
    private val discoveryUdpPort: Int = ArenaLanMessage.DISCOVERY_UDP_PORT,
    private val enableNsd: Boolean = true
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateLock = Any()

    private val _roomState = MutableStateFlow(ArenaHostRoomState())
    val roomState: StateFlow<ArenaHostRoomState> = _roomState.asStateFlow()

    private val _events = MutableSharedFlow<ArenaHostEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<ArenaHostEvent> = _events.asSharedFlow()

    private val clientSessions = ConcurrentHashMap<String, ClientSession>()
    private val playersMap = LinkedHashMap<String, ArenaPlayer>()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var udpListenSocket: DatagramSocket? = null

    @Volatile
    private var udpSendSocket: DatagramSocket? = null

    @Volatile
    private var acceptJob: Job? = null

    @Volatile
    private var beaconJob: Job? = null

    @Volatile
    private var probeListenJob: Job? = null

    @Volatile
    private var heartbeatJob: Job? = null

    @Volatile
    private var matchLifecycleJob: Job? = null

    @Volatile
    private var multicastLock: AutoCloseable? = null

    @Volatile
    private var nsdManager: NsdManager? = null

    @Volatile
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null

    private var hostPlayerId: String = ""
    private var hostPlayerName: String = ""
    private var roomCode: String = ""
    private var roomName: String = ""
    private var hostIp: String = ""
    private var tcpPort: Int = 0
    private var phase: ArenaRoomPhase = ArenaRoomPhase.OFFLINE
    private var activeMatch: ArenaMatchConfig? = null
    private var matchStartEpochMs: Long = 0L

    private class ClientSession(
        val sessionId: String,
        val socket: Socket,
        var playerId: String? = null,
        val outbound: Channel<String> = Channel(capacity = Channel.UNLIMITED),
        @Volatile var lastSeenAtMs: Long = System.currentTimeMillis()
    ) {
        @Volatile
        var closed: Boolean = false

        fun send(line: String) {
            if (!closed) {
                outbound.trySend(line)
            }
        }

        fun close() {
            closed = true
            outbound.close()
            try { socket.close() } catch (_: Throwable) {}
        }
    }

    fun startHosting(
        localPlayerId: String,
        localPlayerName: String,
        preferredRoomCode: String? = null,
        bindAddress: String = "0.0.0.0"
    ): ArenaHostRoomState {
        stopHosting()

        val sock = openServerSocket(bindAddress)
        val boundPort = sock.localPort
        val generatedCode = preferredRoomCode?.trim()?.uppercase()?.take(6)?.ifBlank { null } ?: generateRoomCode()
        val detectedIp = networkEnv.getLocalIpv4Candidates().firstOrNull() ?: "127.0.0.1"
        val cleanName = localPlayerName.trim().ifBlank { "Host" }

        synchronized(stateLock) {
            serverSocket = sock
            hostPlayerId = localPlayerId
            hostPlayerName = cleanName
            roomCode = generatedCode
            roomName = "$cleanName's Arena"
            hostIp = detectedIp
            tcpPort = boundPort
            phase = ArenaRoomPhase.LOBBY
            activeMatch = null
            playersMap.clear()
            playersMap[localPlayerId] = ArenaPlayer(
                playerId = localPlayerId,
                name = cleanName,
                points = 0,
                rank = 1,
                isHost = true,
                isCurrentUser = true,
                isReady = true,
                isConnected = true,
                liveStatusText = "Host"
            )
            publishHostStateLocked()
        }

        multicastLock = networkEnv.acquireMulticastLock()
        startAcceptLoop(sock)
        startDiscoveryResponder()
        startHeartbeatMonitor()
        if (enableNsd && context != null) {
            registerNsdService(generatedCode, cleanName, boundPort)
        }

        return _roomState.value
    }

    fun updateHostName(newName: String) {
        val clean = newName.trim().ifBlank { return }
        synchronized(stateLock) {
            if (phase == ArenaRoomPhase.OFFLINE) return
            hostPlayerName = clean
            roomName = "$clean's Arena"
            playersMap[hostPlayerId]?.let { existing ->
                playersMap[hostPlayerId] = existing.copy(name = clean)
            }
            broadcastSnapshotLocked()
        }
    }

    fun updateHostProgress(
        matchId: String,
        progressFraction: Float,
        matchScore: Int,
        liveStatusText: String,
        finished: Boolean,
        finishTimeMs: Long?,
        mistakeCount: Int
    ) {
        applyPlayerProgress(
            ArenaLanMessage.PlayerProgress(
                matchId = matchId,
                playerId = hostPlayerId,
                progressFraction = progressFraction,
                matchScore = matchScore,
                liveStatusText = liveStatusText,
                finished = finished,
                finishTimeMs = finishTimeMs,
                mistakeCount = mistakeCount
            )
        )
    }

    fun startMatch(
        gameType: ArenaGameType,
        challengeId: String? = null,
        schulteGridSize: Int = SchulteTableEngine.DEFAULT_GRID_SIZE,
        countdownSeconds: Int = 3
    ): ArenaMatchConfig? {
        val config = synchronized(stateLock) {
            if (phase == ArenaRoomPhase.OFFLINE) return null
            matchLifecycleJob?.cancel()
            val seed = Random().nextLong()
            val resolvedChallengeId = if (gameType == ArenaGameType.CODING_SPRINT) {
                challengeId ?: ArenaSprintCatalog.pickBySeed(seed).id
            } else {
                null
            }
            val normalizedGridSize = SchulteTableEngine.sanitizedGridSize(schulteGridSize)
            val durationLimitMs = when (gameType) {
                ArenaGameType.CODING_SPRINT -> CodingSprintScoring.DURATION_LIMIT_MS
                ArenaGameType.BLOCK_MEMORY -> BlockMemoryEngine.DURATION_LIMIT_MS
                ArenaGameType.SCHULTE_TABLE -> SchulteTableEngine.DURATION_LIMIT_MS
            }
            val newConfig = ArenaMatchConfig(
                matchId = UUID.randomUUID().toString().take(8),
                gameType = gameType,
                seed = seed,
                challengeId = resolvedChallengeId,
                schulteGridSize = normalizedGridSize,
                countdownSeconds = countdownSeconds.coerceIn(0, 5),
                durationLimitMs = durationLimitMs
            )
            activeMatch = newConfig
            phase = if (newConfig.countdownSeconds > 0) ArenaRoomPhase.COUNTDOWN else ArenaRoomPhase.PLAYING

            playersMap.keys.toList().forEach { id ->
                val p = playersMap[id] ?: return@forEach
                playersMap[id] = p.copy(
                    progressFraction = 0f,
                    liveStatusText = if (newConfig.countdownSeconds > 0) "Get ready..." else "Playing",
                    matchScore = 0,
                    matchFinished = false,
                    matchFinishTimeMs = null,
                    mistakeCount = 0
                )
            }

            broadcastLocked(ArenaLanMessage.MatchCountdown(newConfig))
            broadcastSnapshotLocked()
            newConfig
        }

        _events.tryEmit(ArenaHostEvent.MatchCountdown(config))

        matchLifecycleJob = scope.launch {
            if (config.countdownSeconds > 0) {
                delay(config.countdownSeconds * 1000L)
            }
            val startMsg = synchronized(stateLock) {
                if (activeMatch?.matchId != config.matchId) return@launch
                phase = ArenaRoomPhase.PLAYING
                matchStartEpochMs = System.currentTimeMillis()
                playersMap.keys.toList().forEach { id ->
                    val p = playersMap[id] ?: return@forEach
                    playersMap[id] = p.copy(liveStatusText = "Playing")
                }
                val msg = ArenaLanMessage.MatchStart(config.matchId, matchStartEpochMs)
                broadcastLocked(msg)
                broadcastSnapshotLocked()
                msg
            }
            _events.tryEmit(ArenaHostEvent.MatchStarted(startMsg.matchId, startMsg.hostEpochMs))

            // Enforce duration limit
            delay(config.durationLimitMs + 1_500L)
            finalizeActiveMatchIfMatches(config.matchId)
        }

        return config
    }

    fun endMatchEarly() {
        val currentMatchId = synchronized(stateLock) { activeMatch?.matchId } ?: return
        finalizeActiveMatchIfMatches(currentMatchId)
    }

    fun returnToLobby() {
        synchronized(stateLock) {
            if (phase == ArenaRoomPhase.OFFLINE) return
            matchLifecycleJob?.cancel()
            activeMatch = null
            phase = ArenaRoomPhase.LOBBY
            playersMap.keys.toList().forEach { id ->
                val p = playersMap[id] ?: return@forEach
                playersMap[id] = p.copy(
                    progressFraction = 0f,
                    liveStatusText = if (p.isHost) "Host" else if (p.isReady) "Ready" else "In Lobby",
                    matchScore = 0,
                    matchFinished = false,
                    matchFinishTimeMs = null,
                    mistakeCount = 0
                )
            }
            broadcastSnapshotLocked()
        }
    }

    fun stopHosting(reason: String = "Host closed the room") {
        val closingMsg = ArenaProtocolCodec.encode(ArenaLanMessage.HostClosing(reason))
        clientSessions.values.forEach { session ->
            session.send(closingMsg)
            session.close()
        }
        clientSessions.clear()

        matchLifecycleJob?.cancel()
        matchLifecycleJob = null
        acceptJob?.cancel()
        acceptJob = null
        beaconJob?.cancel()
        beaconJob = null
        probeListenJob?.cancel()
        probeListenJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null

        try { serverSocket?.close() } catch (_: Throwable) {}
        serverSocket = null
        try { udpListenSocket?.close() } catch (_: Throwable) {}
        udpListenSocket = null
        try { udpSendSocket?.close() } catch (_: Throwable) {}
        udpSendSocket = null

        unregisterNsdService()
        try { multicastLock?.close() } catch (_: Throwable) {}
        multicastLock = null

        synchronized(stateLock) {
            playersMap.clear()
            activeMatch = null
            phase = ArenaRoomPhase.OFFLINE
            _roomState.value = ArenaHostRoomState()
        }
    }

    private fun openServerSocket(bindAddress: String): ServerSocket {
        return try {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(InetAddress.getByName(bindAddress), preferredTcpPort), 32)
            }
        } catch (_: Throwable) {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(InetAddress.getByName(bindAddress), 0), 32)
            }
        }
    }

    private fun startAcceptLoop(sock: ServerSocket) {
        acceptJob = scope.launch {
            while (isActive && !sock.isClosed) {
                try {
                    val clientSock = sock.accept()
                    clientSock.tcpNoDelay = true
                    clientSock.soTimeout = 12_000
                    val sessionId = UUID.randomUUID().toString()
                    val session = ClientSession(sessionId = sessionId, socket = clientSock)
                    clientSessions[sessionId] = session
                    launchClientWriter(session)
                    launchClientReader(session)
                } catch (_: Throwable) {
                    if (sock.isClosed) break
                }
            }
        }
    }

    private fun launchClientWriter(session: ClientSession) {
        scope.launch {
            try {
                val writer = BufferedWriter(OutputStreamWriter(session.socket.getOutputStream(), Charsets.UTF_8))
                for (line in session.outbound) {
                    if (session.closed || session.socket.isClosed) break
                    writer.write(line)
                    writer.write("\n")
                    writer.flush()
                }
            } catch (_: Throwable) {
                // Socket closed
            } finally {
                handleSessionDisconnected(session)
            }
        }
    }

    private fun launchClientReader(session: ClientSession) {
        scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(session.socket.getInputStream(), Charsets.UTF_8))
                while (isActive && !session.closed && !session.socket.isClosed) {
                    val line = try {
                        reader.readLine()
                    } catch (_: SocketTimeoutException) {
                        if (System.currentTimeMillis() - session.lastSeenAtMs > CLIENT_TIMEOUT_MS) break
                        continue
                    } ?: break

                    session.lastSeenAtMs = System.currentTimeMillis()
                    val msg = ArenaProtocolCodec.decode(line) ?: continue
                    handleClientMessage(session, msg)
                }
            } catch (_: Throwable) {
                // Disconnected
            } finally {
                handleSessionDisconnected(session)
            }
        }
    }

    private fun handleClientMessage(session: ClientSession, msg: ArenaLanMessage) {
        when (msg) {
            is ArenaLanMessage.JoinRequest -> handleJoinRequest(session, msg)
            is ArenaLanMessage.PlayerReady -> {
                val pid = session.playerId ?: return
                synchronized(stateLock) {
                    val p = playersMap[pid] ?: return
                    playersMap[pid] = p.copy(
                        isReady = msg.ready,
                        liveStatusText = if (msg.ready) "Ready" else "In Lobby"
                    )
                    broadcastSnapshotLocked()
                }
            }
            is ArenaLanMessage.PlayerProgress -> {
                val pid = session.playerId ?: msg.playerId
                applyPlayerProgress(msg.copy(playerId = pid))
            }
            is ArenaLanMessage.Ping -> {
                session.send(ArenaProtocolCodec.encode(ArenaLanMessage.Pong(msg.timestampMs)))
            }
            is ArenaLanMessage.Pong -> {
                session.lastSeenAtMs = System.currentTimeMillis()
            }
            is ArenaLanMessage.Leave -> {
                handleSessionDisconnected(session, removeFromLobby = true)
            }
            else -> Unit
        }
    }

    private fun handleJoinRequest(session: ClientSession, req: ArenaLanMessage.JoinRequest) {
        val rejection = synchronized(stateLock) {
            if (phase == ArenaRoomPhase.OFFLINE) {
                "Room is closed"
            } else if ((phase == ArenaRoomPhase.COUNTDOWN || phase == ArenaRoomPhase.PLAYING) && !playersMap.containsKey(req.playerId)) {
                "Match already in progress — wait for round to finish"
            } else if (!req.directIpJoin && req.roomCode.isNotBlank() && !req.roomCode.equals(roomCode, ignoreCase = true)) {
                "Invalid Room Code #${req.roomCode}"
            } else if (playersMap.size >= ArenaLanMessage.MAX_PLAYERS && !playersMap.containsKey(req.playerId)) {
                "Room is full (${ArenaLanMessage.MAX_PLAYERS}/${ArenaLanMessage.MAX_PLAYERS})"
            } else {
                null
            }
        }

        if (rejection != null) {
            session.send(ArenaProtocolCodec.encode(ArenaLanMessage.JoinRejected(rejection)))
            scope.launch {
                delay(150)
                session.close()
                clientSessions.remove(session.sessionId)
            }
            return
        }

        val cleanId = req.playerId.ifBlank { UUID.randomUUID().toString() }
        val cleanName = req.playerName.trim().ifBlank { "Player" }.take(24)

        synchronized(stateLock) {
            session.playerId = cleanId
            // Kick stale duplicate socket for same playerId if reconnecting
            clientSessions.values
                .filter { it.sessionId != session.sessionId && it.playerId == cleanId }
                .forEach { old ->
                    old.close()
                    clientSessions.remove(old.sessionId)
                }

            val existing = playersMap[cleanId]
            playersMap[cleanId] = existing?.copy(
                name = cleanName,
                isConnected = true
            ) ?: ArenaPlayer(
                playerId = cleanId,
                name = cleanName,
                points = 0,
                rank = playersMap.size + 1,
                isHost = false,
                isCurrentUser = false,
                isReady = false,
                isConnected = true,
                liveStatusText = "Joined"
            )

            session.send(
                ArenaProtocolCodec.encode(
                    ArenaLanMessage.JoinAccepted(
                        roomCode = roomCode,
                        roomName = roomName,
                        hostId = hostPlayerId,
                        hostName = hostPlayerName,
                        assignedPlayerId = cleanId
                    )
                )
            )
            broadcastSnapshotLocked()
        }
    }

    private fun handleSessionDisconnected(session: ClientSession, removeFromLobby: Boolean = false) {
        val removedSession = clientSessions.remove(session.sessionId) ?: return
        removedSession.close()
        val pid = removedSession.playerId ?: return

        val shouldFinalize: String? = synchronized(stateLock) {
            if (clientSessions.values.any { it.playerId == pid && !it.closed }) {
                return@synchronized null
            }
            val current = playersMap[pid] ?: return@synchronized null
            if (phase == ArenaRoomPhase.LOBBY || removeFromLobby) {
                playersMap.remove(pid)
            } else {
                playersMap[pid] = current.copy(isConnected = false, liveStatusText = "Disconnected")
            }
            broadcastSnapshotLocked()
            checkAllConnectedFinishedLocked()
        }

        if (shouldFinalize != null) {
            finalizeActiveMatchIfMatches(shouldFinalize)
        }
    }

    private fun applyPlayerProgress(progress: ArenaLanMessage.PlayerProgress) {
        val shouldFinalizeMatchId = synchronized(stateLock) {
            val match = activeMatch ?: return@synchronized null
            if (match.matchId != progress.matchId) return@synchronized null
            if (phase != ArenaRoomPhase.PLAYING && phase != ArenaRoomPhase.COUNTDOWN) return@synchronized null

            val existing = playersMap[progress.playerId] ?: return@synchronized null
            val alreadyFinished = existing.matchFinished
            val nowFinished = alreadyFinished || progress.finished

            playersMap[progress.playerId] = existing.copy(
                progressFraction = if (nowFinished) 1f else progress.progressFraction.coerceIn(0f, 1f),
                matchScore = maxOf(existing.matchScore, progress.matchScore),
                liveStatusText = progress.liveStatusText.ifBlank { existing.liveStatusText },
                matchFinished = nowFinished,
                matchFinishTimeMs = existing.matchFinishTimeMs ?: if (progress.finished) progress.finishTimeMs else null,
                mistakeCount = progress.mistakeCount
            )
            broadcastSnapshotLocked()
            checkAllConnectedFinishedLocked()
        }

        if (shouldFinalizeMatchId != null) {
            scope.launch {
                delay(350)
                finalizeActiveMatchIfMatches(shouldFinalizeMatchId)
            }
        }
    }

    private fun checkAllConnectedFinishedLocked(): String? {
        val match = activeMatch ?: return null
        if (phase != ArenaRoomPhase.PLAYING) return null
        val activePlayers = playersMap.values.filter { it.isConnected }
        return if (activePlayers.isNotEmpty() && activePlayers.all { it.matchFinished }) {
            match.matchId
        } else {
            null
        }
    }

    private fun finalizeActiveMatchIfMatches(matchId: String) {
        val finishedEvent: ArenaHostEvent.MatchFinished? = synchronized(stateLock) {
            val match = activeMatch ?: return@synchronized null
            if (match.matchId != matchId) return@synchronized null
            if (phase != ArenaRoomPhase.PLAYING && phase != ArenaRoomPhase.COUNTDOWN) return@synchronized null

            matchLifecycleJob?.cancel()
            phase = ArenaRoomPhase.RESULTS

            val participants = playersMap.values.toList()
            val sorted = when (match.gameType) {
                ArenaGameType.SCHULTE_TABLE -> participants.sortedWith(
                    compareByDescending<ArenaPlayer> { it.matchFinished }
                        .thenBy {
                            if (it.matchFinished) {
                                val raw = it.matchFinishTimeMs ?: match.durationLimitMs
                                SchulteTableEngine.effectiveTimeMs(raw, it.mistakeCount)
                            } else {
                                Long.MAX_VALUE
                            }
                        }
                        .thenByDescending { it.progressFraction }
                        .thenByDescending { it.matchScore }
                )
                ArenaGameType.BLOCK_MEMORY -> participants.sortedWith(
                    compareByDescending<ArenaPlayer> { it.matchScore }
                        .thenBy { it.mistakeCount }
                        .thenBy { it.matchFinishTimeMs ?: Long.MAX_VALUE }
                )
                ArenaGameType.CODING_SPRINT -> participants.sortedWith(
                    compareByDescending<ArenaPlayer> { it.matchFinished }
                        .thenByDescending { it.matchScore }
                        .thenBy { it.matchFinishTimeMs ?: Long.MAX_VALUE }
                        .thenByDescending { it.progressFraction }
                )
            }

            val totalPlayers = sorted.size
            val placements = sorted.mapIndexed { index, player ->
                val rank = index + 1
                val bonus = ArenaPlacementScoring.placementBonus(rank, totalPlayers)
                val newTotalPoints = player.points + player.matchScore + bonus
                val updatedPlayer = player.copy(
                    points = newTotalPoints,
                    rank = rank
                )
                playersMap[player.playerId] = updatedPlayer

                val metric = when (match.gameType) {
                    ArenaGameType.SCHULTE_TABLE -> {
                        val totalCells = SchulteTableEngine.totalCells(match.schulteGridSize)
                        if (player.matchFinished && player.matchFinishTimeMs != null) {
                            val eff = SchulteTableEngine.effectiveTimeMs(player.matchFinishTimeMs, player.mistakeCount)
                            "${SchulteTableEngine.formatDurationSeconds(eff)} • ${player.mistakeCount} err"
                        } else {
                            player.liveStatusText.ifBlank { "${(player.progressFraction * totalCells).toInt()}/$totalCells" }
                        }
                    }
                    ArenaGameType.BLOCK_MEMORY, ArenaGameType.CODING_SPRINT -> {
                        player.liveStatusText.ifBlank { "${player.matchScore} pts" }
                    }
                }

                ArenaMatchPlacement(
                    rank = rank,
                    playerId = player.playerId,
                    name = player.name,
                    scoreEarned = player.matchScore,
                    placementBonus = bonus,
                    totalPointsAfterMatch = newTotalPoints,
                    metricDisplay = metric,
                    finishTimeMs = player.matchFinishTimeMs,
                    isCurrentUser = player.playerId == hostPlayerId
                )
            }

            val updatedSortedPlayers = sortedPlayersLocked()
            val resultMsg = ArenaLanMessage.MatchResults(
                matchId = match.matchId,
                gameType = match.gameType,
                placements = placements,
                updatedPlayers = updatedSortedPlayers
            )
            broadcastLocked(resultMsg)
            broadcastSnapshotLocked(lastPlacements = placements)
            ArenaHostEvent.MatchFinished(resultMsg)
        }

        if (finishedEvent != null) {
            _events.tryEmit(finishedEvent)
        }
    }

    private fun sortedPlayersLocked(): List<ArenaPlayer> {
        val list = playersMap.values.toList()
        val sorted = if (phase == ArenaRoomPhase.PLAYING) {
            list.sortedWith(
                compareByDescending<ArenaPlayer> { it.matchScore }
                    .thenByDescending { it.progressFraction }
                    .thenBy { it.matchFinishTimeMs ?: Long.MAX_VALUE }
                    .thenByDescending { it.points }
            )
        } else {
            list.sortedWith(
                compareByDescending<ArenaPlayer> { it.points }
                    .thenByDescending { it.isHost }
                    .thenBy { it.name.lowercase() }
            )
        }
        return sorted.mapIndexed { idx, player ->
            val ranked = player.copy(rank = idx + 1)
            playersMap[player.playerId] = ranked
            ranked
        }
    }

    private fun broadcastSnapshotLocked(lastPlacements: List<ArenaMatchPlacement> = _roomState.value.lastPlacements) {
        val rankedPlayers = sortedPlayersLocked()
        val snapshot = ArenaLanMessage.RoomStateSnapshot(
            roomCode = roomCode,
            roomName = roomName,
            hostId = hostPlayerId,
            phase = phase,
            players = rankedPlayers,
            activeMatch = activeMatch
        )
        broadcastLocked(snapshot)
        publishHostStateLocked(rankedPlayers, lastPlacements)
    }

    private fun publishHostStateLocked(
        rankedPlayers: List<ArenaPlayer> = sortedPlayersLocked(),
        lastPlacements: List<ArenaMatchPlacement> = _roomState.value.lastPlacements
    ) {
        val displayPlayers = rankedPlayers.map { it.copy(isCurrentUser = it.playerId == hostPlayerId) }
        _roomState.value = ArenaHostRoomState(
            isHosting = phase != ArenaRoomPhase.OFFLINE,
            roomCode = roomCode,
            roomName = roomName,
            hostIp = hostIp,
            tcpPort = tcpPort,
            phase = phase,
            players = displayPlayers,
            activeMatch = activeMatch,
            lastPlacements = lastPlacements
        )
    }

    private fun broadcastLocked(message: ArenaLanMessage) {
        val encoded = ArenaProtocolCodec.encode(message)
        clientSessions.values.forEach { it.send(encoded) }
    }

    private fun startDiscoveryResponder() {
        // 1. Periodic UDP broadcast beacon
        beaconJob = scope.launch {
            val sender = try {
                DatagramSocket().apply { broadcast = true }
            } catch (_: Throwable) {
                null
            }
            udpSendSocket = sender
            while (isActive && phase != ArenaRoomPhase.OFFLINE) {
                val advertBytes = buildAdvertBytes()
                if (sender != null && !sender.isClosed) {
                    for (target in networkEnv.getBroadcastTargets()) {
                        try {
                            sender.send(DatagramPacket(advertBytes, advertBytes.size, target, discoveryUdpPort))
                        } catch (_: Throwable) {}
                    }
                }
                delay(1_200L)
            }
        }

        // 2. Listen for DISCOVER_PROBE and reply immediately via unicast
        probeListenJob = scope.launch {
            try {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1000
                    bind(InetSocketAddress(discoveryUdpPort))
                }
                udpListenSocket = sock
                val buf = ByteArray(2048)
                while (isActive && phase != ArenaRoomPhase.OFFLINE && !sock.isClosed) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(packet)
                        val raw = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                        val msg = ArenaProtocolCodec.decode(raw)
                        if (msg is ArenaLanMessage.DiscoverProbe) {
                            val advertBytes = buildAdvertBytes()
                            sock.send(DatagramPacket(advertBytes, advertBytes.size, packet.address, packet.port))
                        }
                    } catch (_: SocketTimeoutException) {
                        // Continue loop
                    }
                }
            } catch (_: Throwable) {
                // UDP port might be busy in edge cases; periodic beacon still emits.
            }
        }
    }

    private fun buildAdvertBytes(): ByteArray {
        val advert = synchronized(stateLock) {
            val currentIp = networkEnv.getLocalIpv4Candidates().firstOrNull() ?: hostIp
            hostIp = currentIp
            ArenaLanMessage.RoomAdvert(
                roomCode = roomCode,
                roomName = roomName,
                hostName = hostPlayerName,
                hostIp = currentIp,
                tcpPort = tcpPort,
                playerCount = playersMap.size,
                maxPlayers = ArenaLanMessage.MAX_PLAYERS,
                inMatch = phase == ArenaRoomPhase.COUNTDOWN || phase == ArenaRoomPhase.PLAYING,
                activeGame = activeMatch?.gameType
            )
        }
        return ArenaProtocolCodec.encode(advert).toByteArray(Charsets.UTF_8)
    }

    private fun startHeartbeatMonitor() {
        heartbeatJob = scope.launch {
            while (isActive && phase != ArenaRoomPhase.OFFLINE) {
                delay(3_000L)
                val now = System.currentTimeMillis()
                val pingLine = ArenaProtocolCodec.encode(ArenaLanMessage.Ping(now))
                val timedOut = mutableListOf<ClientSession>()
                clientSessions.values.forEach { session ->
                    if (now - session.lastSeenAtMs > CLIENT_TIMEOUT_MS) {
                        timedOut.add(session)
                    } else {
                        session.send(pingLine)
                    }
                }
                timedOut.forEach { handleSessionDisconnected(it) }
            }
        }
    }

    private fun registerNsdService(code: String, host: String, port: Int) {
        val ctx = context ?: return
        try {
            val manager = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val info = NsdServiceInfo().apply {
                serviceName = "KlixArena-$code"
                serviceType = ArenaLanMessage.NSD_SERVICE_TYPE
                setPort(port)
                setAttribute("code", code)
                setAttribute("host", host.take(16))
                setAttribute("players", playersMap.size.toString())
                setAttribute("max", ArenaLanMessage.MAX_PLAYERS.toString())
                setAttribute("inMatch", "false")
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            nsdRegistrationListener = listener
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Throwable) {}
    }

    private fun unregisterNsdService() {
        val manager = nsdManager
        val listener = nsdRegistrationListener
        if (manager != null && listener != null) {
            try {
                manager.unregisterService(listener)
            } catch (_: Throwable) {}
        }
        nsdRegistrationListener = null
        nsdManager = null
    }

    companion object {
        private const val CLIENT_TIMEOUT_MS = 10_000L
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun generateRoomCode(): String {
            val rng = Random()
            return buildString {
                repeat(4) {
                    append(CODE_ALPHABET[rng.nextInt(CODE_ALPHABET.length)])
                }
            }
        }
    }
}
