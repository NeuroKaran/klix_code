package com.klix.code.data.arena.lan

import com.klix.code.data.arena.ArenaMatchConfig
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.ArenaRoomPhase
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
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException

data class ArenaClientRoomState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val roomCode: String = "",
    val roomName: String = "",
    val hostIp: String = "",
    val tcpPort: Int = 0,
    val phase: ArenaRoomPhase = ArenaRoomPhase.OFFLINE,
    val players: List<ArenaPlayer> = emptyList(),
    val activeMatch: ArenaMatchConfig? = null,
    val errorMessage: String? = null
)

sealed class ArenaClientEvent {
    data class MatchCountdown(val config: ArenaMatchConfig) : ArenaClientEvent()
    data class MatchStarted(val matchId: String, val hostEpochMs: Long) : ArenaClientEvent()
    data class MatchFinished(val result: ArenaLanMessage.MatchResults) : ArenaClientEvent()
    data class Disconnected(val reason: String) : ArenaClientEvent()
    data class Error(val message: String) : ArenaClientEvent()
}

class ArenaLanClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _roomState = MutableStateFlow(ArenaClientRoomState())
    val roomState: StateFlow<ArenaClientRoomState> = _roomState.asStateFlow()

    private val _events = MutableSharedFlow<ArenaClientEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<ArenaClientEvent> = _events.asSharedFlow()

    @Volatile
    private var socket: Socket? = null

    @Volatile
    private var outbound: Channel<String>? = null

    @Volatile
    private var readerJob: Job? = null

    @Volatile
    private var writerJob: Job? = null

    @Volatile
    private var heartbeatJob: Job? = null

    @Volatile
    private var localPlayerId: String = ""

    @Volatile
    private var intentionallyClosed = false

    fun connect(
        hostIp: String,
        tcpPort: Int,
        playerId: String,
        playerName: String,
        roomCode: String = "",
        directIpJoin: Boolean = false
    ) {
        disconnect(sendLeave = false)
        intentionallyClosed = false
        localPlayerId = playerId

        _roomState.value = ArenaClientRoomState(
            isConnecting = true,
            hostIp = hostIp,
            tcpPort = tcpPort,
            roomCode = roomCode.uppercase()
        )

        scope.launch {
            try {
                val sock = Socket()
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(hostIp, tcpPort), 4_000)
                sock.soTimeout = 10_000
                socket = sock

                val ch = Channel<String>(capacity = Channel.UNLIMITED)
                outbound = ch

                writerJob = launch {
                    try {
                        val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                        for (line in ch) {
                            if (sock.isClosed) break
                            writer.write(line)
                            writer.write("\n")
                            writer.flush()
                        }
                    } catch (_: Throwable) {
                        handleConnectionLost("Disconnected from host")
                    }
                }

                ch.trySend(
                    ArenaProtocolCodec.encode(
                        ArenaLanMessage.JoinRequest(
                            playerId = playerId,
                            playerName = playerName,
                            roomCode = roomCode,
                            directIpJoin = directIpJoin
                        )
                    )
                )

                heartbeatJob = launch {
                    while (isActive && !sock.isClosed) {
                        delay(3_000L)
                        ch.trySend(ArenaProtocolCodec.encode(ArenaLanMessage.Ping(System.currentTimeMillis())))
                    }
                }

                readerJob = launch {
                    try {
                        val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                        while (isActive && !sock.isClosed) {
                            val line = try {
                                reader.readLine()
                            } catch (_: SocketTimeoutException) {
                                continue
                            } ?: break

                            val msg = ArenaProtocolCodec.decode(line) ?: continue
                            handleServerMessage(msg)
                        }
                    } catch (_: Throwable) {
                        // Closed or network error
                    } finally {
                        handleConnectionLost("Lost connection to host")
                    }
                }
            } catch (e: Exception) {
                val msg = "Could not connect to $hostIp:$tcpPort (${e.message ?: "network error"})"
                _roomState.value = ArenaClientRoomState(
                    isConnected = false,
                    isConnecting = false,
                    errorMessage = msg
                )
                _events.tryEmit(ArenaClientEvent.Error(msg))
            }
        }
    }

    fun setReady(ready: Boolean) {
        send(ArenaLanMessage.PlayerReady(localPlayerId, ready))
    }

    fun sendProgress(
        matchId: String,
        progressFraction: Float,
        matchScore: Int,
        liveStatusText: String,
        finished: Boolean,
        finishTimeMs: Long?,
        mistakeCount: Int
    ) {
        send(
            ArenaLanMessage.PlayerProgress(
                matchId = matchId,
                playerId = localPlayerId,
                progressFraction = progressFraction,
                matchScore = matchScore,
                liveStatusText = liveStatusText,
                finished = finished,
                finishTimeMs = finishTimeMs,
                mistakeCount = mistakeCount
            )
        )
    }

    fun disconnect(sendLeave: Boolean = true) {
        intentionallyClosed = true
        if (sendLeave && localPlayerId.isNotBlank()) {
            outbound?.trySend(ArenaProtocolCodec.encode(ArenaLanMessage.Leave(localPlayerId)))
        }
        closeTransport()
        _roomState.value = ArenaClientRoomState()
    }

    private fun send(message: ArenaLanMessage) {
        outbound?.trySend(ArenaProtocolCodec.encode(message))
    }

    private fun handleServerMessage(msg: ArenaLanMessage) {
        when (msg) {
            is ArenaLanMessage.JoinAccepted -> {
                localPlayerId = msg.assignedPlayerId.ifBlank { localPlayerId }
                _roomState.value = _roomState.value.copy(
                    isConnected = true,
                    isConnecting = false,
                    roomCode = msg.roomCode,
                    roomName = msg.roomName,
                    errorMessage = null
                )
            }
            is ArenaLanMessage.JoinRejected -> {
                _roomState.value = ArenaClientRoomState(
                    isConnected = false,
                    isConnecting = false,
                    errorMessage = msg.reason
                )
                _events.tryEmit(ArenaClientEvent.Error(msg.reason))
                intentionallyClosed = true
                closeTransport()
            }
            is ArenaLanMessage.RoomStateSnapshot -> {
                val mappedPlayers = msg.players.map {
                    it.copy(isCurrentUser = it.playerId == localPlayerId)
                }
                _roomState.value = _roomState.value.copy(
                    isConnected = true,
                    isConnecting = false,
                    roomCode = msg.roomCode,
                    roomName = msg.roomName,
                    phase = msg.phase,
                    players = mappedPlayers,
                    activeMatch = msg.activeMatch,
                    errorMessage = null
                )
            }
            is ArenaLanMessage.MatchCountdown -> {
                _events.tryEmit(ArenaClientEvent.MatchCountdown(msg.config))
            }
            is ArenaLanMessage.MatchStart -> {
                _events.tryEmit(ArenaClientEvent.MatchStarted(msg.matchId, msg.hostEpochMs))
            }
            is ArenaLanMessage.MatchResults -> {
                val markedPlacements = msg.placements.map {
                    it.copy(isCurrentUser = it.playerId == localPlayerId)
                }
                val markedPlayers = msg.updatedPlayers.map {
                    it.copy(isCurrentUser = it.playerId == localPlayerId)
                }
                _events.tryEmit(
                    ArenaClientEvent.MatchFinished(
                        msg.copy(placements = markedPlacements, updatedPlayers = markedPlayers)
                    )
                )
            }
            is ArenaLanMessage.Ping -> {
                send(ArenaLanMessage.Pong(msg.timestampMs))
            }
            is ArenaLanMessage.HostClosing -> {
                intentionallyClosed = true
                closeTransport()
                _roomState.value = ArenaClientRoomState(errorMessage = msg.reason)
                _events.tryEmit(ArenaClientEvent.Disconnected(msg.reason))
            }
            else -> Unit
        }
    }

    private fun send(encoded: String) {
        outbound?.trySend(encoded)
    }

    private fun handleConnectionLost(reason: String) {
        if (intentionallyClosed) return
        intentionallyClosed = true
        closeTransport()
        _roomState.value = ArenaClientRoomState(errorMessage = reason)
        _events.tryEmit(ArenaClientEvent.Disconnected(reason))
    }

    private fun closeTransport() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        readerJob?.cancel()
        readerJob = null
        writerJob?.cancel()
        writerJob = null
        outbound?.close()
        outbound = null
        try { socket?.close() } catch (_: Throwable) {}
        socket = null
    }
}
