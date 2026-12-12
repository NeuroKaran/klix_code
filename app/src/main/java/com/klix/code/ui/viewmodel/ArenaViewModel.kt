  package com.klix.code.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.klix.code.data.agent.execution.ExecutionProvider
import com.klix.code.data.arena.ArenaConnectionMode
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaMatchConfig
import com.klix.code.data.arena.ArenaMatchPlacement
import com.klix.code.data.arena.ArenaNetworkStatus
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.ArenaRankingsState
import com.klix.code.data.arena.ArenaRoomPhase
import com.klix.code.data.arena.ArenaSprintCatalog
import com.klix.code.data.arena.ArenaStatsRepository
import com.klix.code.data.arena.ArenaStatsRepositoryImpl
import com.klix.code.data.arena.BlockMemoryEngine
import com.klix.code.data.arena.CodingSprintScoring
import com.klix.code.data.arena.DiscoveredArenaRoom
import com.klix.code.data.arena.SchulteTableEngine
import com.klix.code.data.arena.lan.AndroidArenaNetworkEnvironment
import com.klix.code.data.arena.lan.ArenaClientEvent
import com.klix.code.data.arena.lan.ArenaLanClient
import com.klix.code.data.arena.lan.ArenaLanDiscovery
import com.klix.code.data.arena.lan.ArenaLanHostServer
import com.klix.code.data.arena.lan.ArenaLanMessage
import com.klix.code.data.arena.lan.ArenaNetworkEnvironment
import com.klix.code.data.arena.lan.ArenaHostEvent
import com.klix.code.data.challenges.ChallengeEvaluationOutcome
import com.klix.code.data.challenges.ChallengeEvaluator
import com.klix.code.data.challenges.CodingChallenge
import com.klix.code.data.sandbox.SandboxExecutionProvider
import com.klix.code.data.stats.StreakActivityType
import com.klix.code.data.stats.StreakManager
import com.klix.code.ui.feedback.KlixFeedbackEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Random
import java.util.UUID

sealed interface ActiveArenaGameState {
    data object Idle : ActiveArenaGameState

    data class Countdown(
        val matchId: String,
        val gameType: ArenaGameType,
        val challengeTitle: String?,
        val secondsRemaining: Int,
        val isMultiplayer: Boolean
    ) : ActiveArenaGameState

    data class SchultePlaying(
        val matchId: String,
        val isMultiplayer: Boolean,
        val seed: Long,
        val gridSize: Int = SchulteTableEngine.DEFAULT_GRID_SIZE,
        val totalCells: Int = gridSize * gridSize,
        val tableNumber: Int = 1,
        val tablesSolved: Int = 0,
        val score: Int = 0,
        val boardNumbers: List<Int>,
        val nextTarget: Int = 1,
        val completedNumbers: Set<Int> = emptySet(),
        val wrongTapNumber: Int? = null,
        val wrongTapNonce: Int = 0,
        val mistakes: Int = 0,
        val tableMistakes: Int = 0,
        val startedAtMs: Long,
        val tableStartedAtMs: Long = 0L,
        val elapsedMs: Long = 0L,
        val durationLimitMs: Long = SchulteTableEngine.DURATION_LIMIT_MS,
        val fastestTableMs: Long? = null,
        val finished: Boolean = false,
        val finishScore: Int = 0
    ) : ActiveArenaGameState

    data class BlockMemoryPlaying(
        val matchId: String,
        val isMultiplayer: Boolean,
        val seed: Long,
        val round: Int = 1,
        val roundsSolved: Int = 0,
        val gridDimension: Int,
        val targetIndices: Set<Int>,
        val recalledIndices: Set<Int> = emptySet(),
        val wrongIndex: Int? = null,
        val wrongTapNonce: Int = 0,
        val isMemorizingPhase: Boolean = true,
        val memorizeRemainingMs: Long = 0L,
        val memorizeTotalMs: Long = 0L,
        val livesLeft: Int = BlockMemoryEngine.INITIAL_LIVES,
        val score: Int = 0,
        val roundMistakes: Int = 0,
        val totalMistakes: Int = 0,
        val startedAtMs: Long,
        val elapsedMs: Long = 0L,
        val durationLimitMs: Long = BlockMemoryEngine.DURATION_LIMIT_MS,
        val finished: Boolean = false
    ) : ActiveArenaGameState

    data class CodingSprintPlaying(
        val matchId: String,
        val isMultiplayer: Boolean,
        val challenge: CodingChallenge,
        val code: String,
        val isVerifying: Boolean = false,
        val runtimeMissing: Boolean = false,
        val lastOutcome: ChallengeEvaluationOutcome? = null,
        val passedTests: Int = 0,
        val totalTests: Int,
        val score: Int = 0,
        val startedAtMs: Long,
        val elapsedMs: Long = 0L,
        val solved: Boolean = false,
        val solveTimeMs: Long? = null
    ) : ActiveArenaGameState

    data class MatchResults(
        val matchId: String,
        val gameType: ArenaGameType,
        val isMultiplayer: Boolean,
        val roomCode: String?,
        val placements: List<ArenaMatchPlacement>,
        val schulteGridSize: Int? = null,
        val isNewPersonalBest: Boolean = false,
        val personalBestLabel: String? = null
    ) : ActiveArenaGameState
}

data class ArenaUiState(
    val localPlayerId: String = "",
    val localPlayerName: String = "Player",
    val connectionMode: ArenaConnectionMode = ArenaConnectionMode.SOLO,
    val roomPhase: ArenaRoomPhase = ArenaRoomPhase.OFFLINE,
    val roomCode: String? = null,
    val roomName: String = "",
    val hostIp: String? = null,
    val tcpPort: Int = 0,
    val roomPlayers: List<ArenaPlayer> = emptyList(),
    val discoveredRooms: List<DiscoveredArenaRoom> = emptyList(),
    val isScanningRooms: Boolean = false,
    val isConnectingToRoom: Boolean = false,
    val networkStatus: ArenaNetworkStatus = ArenaNetworkStatus(),
    val rankings: ArenaRankingsState = ArenaRankingsState(),
    val activeGame: ActiveArenaGameState = ActiveArenaGameState.Idle,
    val statusBanner: String? = null,
    val errorBanner: String? = null
)

class ArenaViewModel @JvmOverloads constructor(
    application: Application,
    private val statsRepository: ArenaStatsRepository = ArenaStatsRepositoryImpl(application),
    private val executionProvider: ExecutionProvider = SandboxExecutionProvider(application),
    private val networkEnv: ArenaNetworkEnvironment = AndroidArenaNetworkEnvironment(application),
    private val enableNsd: Boolean = true,
    private val scopeOverride: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val scope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    private val evaluator = ChallengeEvaluator(executionProvider)

    private val hostServer = ArenaLanHostServer(
        context = if (enableNsd) application else null,
        networkEnv = networkEnv,
        enableNsd = enableNsd
    )
    private val lanClient = ArenaLanClient()
    private val lanDiscovery = ArenaLanDiscovery(
        context = if (enableNsd) application else null,
        networkEnv = networkEnv,
        enableNsd = enableNsd
    )

    private val localPlayerId: String = statsRepository.getOrCreateLocalPlayerId()
    private val recordedMatchIds = mutableSetOf<String>()
    private val streakRecordedMatchIds = mutableSetOf<String>()

    private fun recordStreakOnceForMatch(
        matchId: String,
        activityType: StreakActivityType = StreakActivityType.GAME_PLAYED
    ) {
        if (!streakRecordedMatchIds.add(matchId)) return
        try {
            StreakManager.recordActivityRun(getApplication(), activityType = activityType)
        } catch (_: Throwable) {}
    }

    private var pendingMatchConfig: ArenaMatchConfig? = null
    private var countdownJob: Job? = null
    private var gameTickerJob: Job? = null
    private var blockMemorizeJob: Job? = null
    private var wrongFlashJob: Job? = null

    private val _uiState = MutableStateFlow(
        buildInitialState()
    )
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

    data class ArenaAudioCue(
        val event: KlixFeedbackEvent,
        val pitchScale: Float = 1.0f
    )

    private val _audioCues = MutableSharedFlow<ArenaAudioCue>(extraBufferCapacity = 32)
    val audioCues: SharedFlow<ArenaAudioCue> = _audioCues.asSharedFlow()

    private fun emitAudioCue(event: KlixFeedbackEvent, pitchScale: Float = 1.0f) {
        _audioCues.tryEmit(ArenaAudioCue(event = event, pitchScale = pitchScale))
    }

    init {
        observeLanState()
        refreshNetworkStatus()
    }

    private fun buildInitialState(): ArenaUiState {
        val name = statsRepository.getLocalPlayerName()
        val rankings = statsRepository.loadRankings()
        val netStatus = networkEnv.getNetworkStatus()
        return ArenaUiState(
            localPlayerId = localPlayerId,
            localPlayerName = name,
            connectionMode = ArenaConnectionMode.SOLO,
            roomPhase = ArenaRoomPhase.OFFLINE,
            roomPlayers = listOf(buildSoloPlayer(name, rankings)),
            networkStatus = netStatus,
            rankings = rankings
        )
    }

    private fun buildSoloPlayer(name: String, rankings: ArenaRankingsState): ArenaPlayer {
        val stats = rankings.stats
        val statusText = when {
            stats.matchesPlayed > 0 -> "${stats.matchesWon} wins • ${stats.matchesPlayed} played"
            else -> "Ready to duel"
        }
        return ArenaPlayer(
            playerId = localPlayerId,
            name = name,
            points = stats.totalArenaPoints,
            rank = 1,
            isHost = false,
            isCurrentUser = true,
            isReady = true,
            isConnected = true,
            progressFraction = if (stats.matchesPlayed > 0) 1f else 0f,
            liveStatusText = statusText
        )
    }

    private fun observeLanState() {
        scope.launch {
            hostServer.roomState.collect { hostState ->
                if (_uiState.value.connectionMode == ArenaConnectionMode.HOST) {
                    _uiState.update { state ->
                        state.copy(
                            roomPhase = hostState.phase,
                            roomCode = hostState.roomCode.ifBlank { null },
                            roomName = hostState.roomName,
                            hostIp = hostState.hostIp.ifBlank { null },
                            tcpPort = hostState.tcpPort,
                            roomPlayers = hostState.players
                        )
                    }
                }
            }
        }

        scope.launch {
            hostServer.events.collect { event ->
                if (_uiState.value.connectionMode != ArenaConnectionMode.HOST) return@collect
                when (event) {
                    is ArenaHostEvent.MatchCountdown -> beginMatchCountdown(event.config, isMultiplayer = true)
                    is ArenaHostEvent.MatchStarted -> startPlayingPendingMatch(event.matchId)
                    is ArenaHostEvent.MatchFinished -> handleMultiplayerMatchFinished(event.result)
                    is ArenaHostEvent.HostError -> _uiState.update { it.copy(errorBanner = event.message) }
                }
            }
        }

        scope.launch {
            lanClient.roomState.collect { clientState ->
                if (_uiState.value.connectionMode == ArenaConnectionMode.CLIENT) {
                    _uiState.update { state ->
                        state.copy(
                            isConnectingToRoom = clientState.isConnecting,
                            roomPhase = if (clientState.isConnected) clientState.phase else ArenaRoomPhase.OFFLINE,
                            roomCode = clientState.roomCode.ifBlank { null },
                            roomName = clientState.roomName,
                            hostIp = clientState.hostIp.ifBlank { null },
                            tcpPort = clientState.tcpPort,
                            roomPlayers = if (clientState.isConnected && clientState.players.isNotEmpty()) {
                                clientState.players
                            } else {
                                state.roomPlayers
                            },
                            errorBanner = clientState.errorMessage ?: state.errorBanner
                        )
                    }
                }
            }
        }

        scope.launch {
            lanClient.events.collect { event ->
                if (_uiState.value.connectionMode != ArenaConnectionMode.CLIENT) return@collect
                when (event) {
                    is ArenaClientEvent.MatchCountdown -> beginMatchCountdown(event.config, isMultiplayer = true)
                    is ArenaClientEvent.MatchStarted -> startPlayingPendingMatch(event.matchId)
                    is ArenaClientEvent.MatchFinished -> handleMultiplayerMatchFinished(event.result)
                    is ArenaClientEvent.Disconnected -> {
                        stopActiveGameLoops()
                        val rankings = statsRepository.loadRankings()
                        _uiState.update { state ->
                            state.copy(
                                connectionMode = ArenaConnectionMode.SOLO,
                                roomPhase = ArenaRoomPhase.OFFLINE,
                                roomCode = null,
                                roomName = "",
                                hostIp = null,
                                tcpPort = 0,
                                isConnectingToRoom = false,
                                roomPlayers = listOf(buildSoloPlayer(state.localPlayerName, rankings)),
                                activeGame = ActiveArenaGameState.Idle,
                                errorBanner = event.reason
                            )
                        }
                    }
                    is ArenaClientEvent.Error -> {
                        _uiState.update {
                            it.copy(
                                isConnectingToRoom = false,
                                errorBanner = event.message
                            )
                        }
                        if (!lanClient.roomState.value.isConnected) {
                            val rankings = statsRepository.loadRankings()
                            _uiState.update { state ->
                                state.copy(
                                    connectionMode = ArenaConnectionMode.SOLO,
                                    roomPhase = ArenaRoomPhase.OFFLINE,
                                    roomCode = null,
                                    roomName = "",
                                    hostIp = null,
                                    tcpPort = 0,
                                    roomPlayers = listOf(buildSoloPlayer(state.localPlayerName, rankings))
                                )
                            }
                        }
                    }
                }
            }
        }

        scope.launch {
            lanDiscovery.rooms.collect { rooms ->
                _uiState.update { it.copy(discoveredRooms = rooms) }
            }
        }

        scope.launch {
            lanDiscovery.isScanning.collect { scanning ->
                _uiState.update { it.copy(isScanningRooms = scanning) }
            }
        }
    }

    fun refreshNetworkStatus() {
        val status = networkEnv.getNetworkStatus()
        _uiState.update { it.copy(networkStatus = status) }
    }

    fun updateLocalPlayerName(newName: String) {
        val cleaned = newName.trim().take(24)
        if (cleaned.isBlank()) return
        statsRepository.setLocalPlayerName(cleaned)
        _uiState.update { state ->
            val updatedPlayers = if (state.connectionMode == ArenaConnectionMode.SOLO) {
                listOf(buildSoloPlayer(cleaned, state.rankings))
            } else {
                state.roomPlayers.map { p -> if (p.isCurrentUser) p.copy(name = cleaned) else p }
            }
            state.copy(
                localPlayerName = cleaned,
                roomPlayers = updatedPlayers
            )
        }
        if (_uiState.value.connectionMode == ArenaConnectionMode.HOST) {
            hostServer.updateHostName(cleaned)
        }
    }

    fun syncUserNameFromPrefs(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotBlank() && trimmed != _uiState.value.localPlayerName) {
            updateLocalPlayerName(trimmed)
        }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    // -------------------------------------------------------------------------
    // Wi-Fi Hotspot / LAN Host & Join
    // -------------------------------------------------------------------------

    fun startHostingRoom(preferredCode: String? = null) {
        refreshNetworkStatus()
        lanDiscovery.stopScanning()
        lanClient.disconnect(sendLeave = false)
        stopActiveGameLoops()

        val name = _uiState.value.localPlayerName
        _uiState.update {
            it.copy(
                connectionMode = ArenaConnectionMode.HOST,
                errorBanner = null,
                statusBanner = null,
                activeGame = ActiveArenaGameState.Idle
            )
        }

        val state = hostServer.startHosting(
            localPlayerId = localPlayerId,
            localPlayerName = name,
            preferredRoomCode = preferredCode
        )

        _uiState.update {
            it.copy(
                roomPhase = state.phase,
                roomCode = state.roomCode,
                roomName = state.roomName,
                hostIp = state.hostIp,
                tcpPort = state.tcpPort,
                roomPlayers = state.players,
                statusBanner = "Hosting Room #${state.roomCode} at ${state.hostIp}:${state.tcpPort}"
            )
        }
    }

    fun startScanningRooms() {
        refreshNetworkStatus()
        lanDiscovery.startScanning(localPlayerId, _uiState.value.localPlayerName)
    }

    fun stopScanningRooms() {
        lanDiscovery.stopScanning()
    }

    fun joinDiscoveredRoom(room: DiscoveredArenaRoom) {
        lanDiscovery.stopScanning()
        hostServer.stopHosting()
        stopActiveGameLoops()

        _uiState.update {
            it.copy(
                connectionMode = ArenaConnectionMode.CLIENT,
                isConnectingToRoom = true,
                errorBanner = null,
                statusBanner = "Connecting to ${room.roomName}...",
                activeGame = ActiveArenaGameState.Idle
            )
        }
        lanClient.connect(
            hostIp = room.hostIp,
            tcpPort = room.tcpPort,
            playerId = localPlayerId,
            playerName = _uiState.value.localPlayerName,
            roomCode = room.roomCode,
            directIpJoin = false
        )
    }

    fun joinByCodeOrIp(input: String) {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.isBlank()) return

        // 1. Check if input matches IPv4 or IPv4:port
        val ipMatch = Regex("""^(\d{1,3}(?:\.\d{1,3}){3})(?::(\d{1,5}))?$""").matchEntire(cleaned)
        if (ipMatch != null) {
            val ip = ipMatch.groupValues[1]
            val port = ipMatch.groupValues[2].toIntOrNull() ?: ArenaLanMessage.PREFERRED_TCP_PORT
            connectDirectlyToIp(ip = ip, port = port, roomCode = "", directIpJoin = true)
            return
        }

        // 2. Treat input as a Room Code: search discovered rooms first
        val code = cleaned.uppercase()
        val matchedRoom = _uiState.value.discoveredRooms.firstOrNull {
            it.roomCode.equals(code, ignoreCase = true)
        }
        if (matchedRoom != null) {
            joinDiscoveredRoom(matchedRoom)
            return
        }

        // 3. Hotspot Gateway Fallback: if client is connected to host's Hotspot, gateway IP IS the host!
        val gatewayIp = networkEnv.getWifiGatewayIp()
        if (!gatewayIp.isNullOrBlank()) {
            connectDirectlyToIp(
                ip = gatewayIp,
                port = ArenaLanMessage.PREFERRED_TCP_PORT,
                roomCode = code,
                directIpJoin = false
            )
            return
        }

        _uiState.update {
            it.copy(errorBanner = "Room #$code not found nearby. Enter Host IP (e.g. 192.168.43.1) or wait for scan.")
        }
    }

    private fun connectDirectlyToIp(ip: String, port: Int, roomCode: String, directIpJoin: Boolean) {
        lanDiscovery.stopScanning()
        hostServer.stopHosting()
        stopActiveGameLoops()

        _uiState.update {
            it.copy(
                connectionMode = ArenaConnectionMode.CLIENT,
                isConnectingToRoom = true,
                errorBanner = null,
                statusBanner = "Joining $ip:$port...",
                activeGame = ActiveArenaGameState.Idle
            )
        }

        lanClient.connect(
            hostIp = ip,
            tcpPort = port,
            playerId = localPlayerId,
            playerName = _uiState.value.localPlayerName,
            roomCode = roomCode,
            directIpJoin = directIpJoin
        )
    }

    fun toggleLocalReady() {
        if (_uiState.value.connectionMode != ArenaConnectionMode.CLIENT) return
        val currentlyReady = _uiState.value.roomPlayers.firstOrNull { it.isCurrentUser }?.isReady ?: false
        lanClient.setReady(!currentlyReady)
    }

    fun leaveRoom() {
        stopActiveGameLoops()
        when (_uiState.value.connectionMode) {
            ArenaConnectionMode.HOST -> hostServer.stopHosting()
            ArenaConnectionMode.CLIENT -> lanClient.disconnect(sendLeave = true)
            ArenaConnectionMode.SOLO -> Unit
        }
        val rankings = statsRepository.loadRankings()
        _uiState.update { state ->
            state.copy(
                connectionMode = ArenaConnectionMode.SOLO,
                roomPhase = ArenaRoomPhase.OFFLINE,
                roomCode = null,
                roomName = "",
                hostIp = null,
                tcpPort = 0,
                isConnectingToRoom = false,
                roomPlayers = listOf(buildSoloPlayer(state.localPlayerName, rankings)),
                activeGame = ActiveArenaGameState.Idle,
                statusBanner = null,
                errorBanner = null
            )
        }
    }

    // -------------------------------------------------------------------------
    // Launching Matches (Solo & Multiplayer)
    // -------------------------------------------------------------------------

    fun startChallenge(
        gameType: ArenaGameType,
        codingChallengeId: String? = null,
        schulteGridSize: Int = SchulteTableEngine.DEFAULT_GRID_SIZE,
        countdownSecondsOverride: Int? = null,
        durationLimitMsOverride: Long? = null
    ) {
        val normalizedGridSize = SchulteTableEngine.sanitizedGridSize(schulteGridSize)
        when (_uiState.value.connectionMode) {
            ArenaConnectionMode.HOST -> {
                hostServer.startMatch(
                    gameType = gameType,
                    challengeId = codingChallengeId,
                    schulteGridSize = normalizedGridSize,
                    countdownSeconds = countdownSecondsOverride ?: 3
                )
            }
            ArenaConnectionMode.CLIENT -> {
                _uiState.update {
                    it.copy(errorBanner = "Only the room Host can start a match. Tap Ready!")
                }
            }
            ArenaConnectionMode.SOLO -> {
                val seed = Random().nextLong()
                val resolvedChallengeId = if (gameType == ArenaGameType.CODING_SPRINT) {
                    codingChallengeId ?: ArenaSprintCatalog.pickBySeed(seed).id
                } else {
                    null
                }
                val durationMs = durationLimitMsOverride ?: when (gameType) {
                    ArenaGameType.CODING_SPRINT -> CodingSprintScoring.DURATION_LIMIT_MS
                    ArenaGameType.BLOCK_MEMORY -> BlockMemoryEngine.DURATION_LIMIT_MS
                    ArenaGameType.SCHULTE_TABLE -> SchulteTableEngine.DURATION_LIMIT_MS
                }
                val config = ArenaMatchConfig(
                    matchId = UUID.randomUUID().toString().take(8),
                    gameType = gameType,
                    seed = seed,
                    challengeId = resolvedChallengeId,
                    schulteGridSize = normalizedGridSize,
                    countdownSeconds = countdownSecondsOverride ?: 2,
                    durationLimitMs = durationMs
                )
                beginMatchCountdown(config, isMultiplayer = false)
            }
        }
    }

    private fun beginMatchCountdown(config: ArenaMatchConfig, isMultiplayer: Boolean) {
        stopActiveGameLoops()
        pendingMatchConfig = config
        val challengeTitle = when (config.gameType) {
            ArenaGameType.CODING_SPRINT -> ArenaSprintCatalog.findById(config.challengeId)?.title ?: "Coding Sprint"
            ArenaGameType.SCHULTE_TABLE -> {
                val size = SchulteTableEngine.sanitizedGridSize(config.schulteGridSize)
                "Schulte Table ($size×$size)"
            }
            ArenaGameType.BLOCK_MEMORY -> null
        }

        if (config.countdownSeconds <= 0) {
            startPlayingPendingMatch(config.matchId, isMultiplayerOverride = isMultiplayer)
            return
        }

        _uiState.update {
            it.copy(
                errorBanner = null,
                activeGame = ActiveArenaGameState.Countdown(
                    matchId = config.matchId,
                    gameType = config.gameType,
                    challengeTitle = challengeTitle,
                    secondsRemaining = config.countdownSeconds,
                    isMultiplayer = isMultiplayer
                )
            )
        }
        emitAudioCue(KlixFeedbackEvent.COUNTDOWN_TICK, pitchScale = 0.94f)

        countdownJob = scope.launch {
            var remaining = config.countdownSeconds
            while (isActive && remaining > 1) {
                delay(1_000L)
                remaining--
                val current = _uiState.value.activeGame
                if (current is ActiveArenaGameState.Countdown && current.matchId == config.matchId) {
                    _uiState.update { it.copy(activeGame = current.copy(secondsRemaining = remaining)) }
                    emitAudioCue(
                        KlixFeedbackEvent.COUNTDOWN_TICK,
                        pitchScale = if (remaining <= 1) 1.08f else 1.0f
                    )
                } else {
                    break
                }
            }
            if (!isMultiplayer && isActive) {
                delay(1_000L)
                startPlayingPendingMatch(config.matchId, isMultiplayerOverride = false)
            }
        }
    }

    private fun startPlayingPendingMatch(matchId: String, isMultiplayerOverride: Boolean? = null) {
        val config = pendingMatchConfig ?: return
        if (config.matchId != matchId) return
        countdownJob?.cancel()

        val isMultiplayer = isMultiplayerOverride ?: (_uiState.value.connectionMode != ArenaConnectionMode.SOLO)
        val now = System.currentTimeMillis()

        when (config.gameType) {
            ArenaGameType.SCHULTE_TABLE -> {
                val gridSize = SchulteTableEngine.sanitizedGridSize(config.schulteGridSize)
                val durationLimitMs = config.durationLimitMs.takeIf { it > 0L } ?: SchulteTableEngine.DURATION_LIMIT_MS
                val board = SchulteTableEngine.generateBoard(config.seed, gridSize, tableNumber = 1)
                _uiState.update {
                    it.copy(
                        activeGame = ActiveArenaGameState.SchultePlaying(
                            matchId = config.matchId,
                            isMultiplayer = isMultiplayer,
                            seed = config.seed,
                            gridSize = gridSize,
                            totalCells = gridSize * gridSize,
                            tableNumber = 1,
                            tablesSolved = 0,
                            score = 0,
                            boardNumbers = board,
                            startedAtMs = now,
                            tableStartedAtMs = 0L,
                            durationLimitMs = durationLimitMs
                        )
                    )
                }
                emitAudioCue(KlixFeedbackEvent.ARENA_GO)
                startGameElapsedTicker(config.matchId, durationLimitMs, isMultiplayer)
            }
            ArenaGameType.BLOCK_MEMORY -> {
                val durationLimitMs = config.durationLimitMs.takeIf { it > 0L } ?: BlockMemoryEngine.DURATION_LIMIT_MS
                val spec = BlockMemoryEngine.specForRound(1)
                val pattern = BlockMemoryEngine.generatePattern(config.seed, 1)
                _uiState.update {
                    it.copy(
                        activeGame = ActiveArenaGameState.BlockMemoryPlaying(
                            matchId = config.matchId,
                            isMultiplayer = isMultiplayer,
                            seed = config.seed,
                            round = 1,
                            gridDimension = spec.gridDimension,
                            targetIndices = pattern,
                            isMemorizingPhase = true,
                            memorizeRemainingMs = spec.memorizeDurationMs,
                            memorizeTotalMs = spec.memorizeDurationMs,
                            startedAtMs = now,
                            durationLimitMs = durationLimitMs
                        )
                    )
                }
                emitAudioCue(KlixFeedbackEvent.MEMORY_REVEAL)
                startBlockMemoryMemorizeWindow(config.matchId, round = 1, durationMs = spec.memorizeDurationMs)
                startGameElapsedTicker(config.matchId, durationLimitMs, isMultiplayer)
            }
            ArenaGameType.CODING_SPRINT -> {
                val durationLimitMs = config.durationLimitMs.takeIf { it > 0L } ?: CodingSprintScoring.DURATION_LIMIT_MS
                val challenge = ArenaSprintCatalog.findById(config.challengeId)
                    ?: ArenaSprintCatalog.pickBySeed(config.seed)
                _uiState.update {
                    it.copy(
                        activeGame = ActiveArenaGameState.CodingSprintPlaying(
                            matchId = config.matchId,
                            isMultiplayer = isMultiplayer,
                            challenge = challenge,
                            code = challenge.starterCode,
                            totalTests = challenge.testCases.size,
                            startedAtMs = now
                        )
                    )
                }
                emitAudioCue(KlixFeedbackEvent.ARENA_GO)
                startGameElapsedTicker(config.matchId, durationLimitMs, isMultiplayer)
            }
        }
    }

    private fun startGameElapsedTicker(matchId: String, durationLimitMs: Long, isMultiplayer: Boolean) {
        gameTickerJob?.cancel()
        gameTickerJob = scope.launch {
            while (isActive) {
                delay(100L)
                val now = System.currentTimeMillis()
                val active = _uiState.value.activeGame
                when (active) {
                    is ActiveArenaGameState.SchultePlaying -> {
                        if (active.matchId != matchId || active.finished) break
                        val elapsed = now - active.startedAtMs
                        val limit = active.durationLimitMs.takeIf { it > 0L } ?: durationLimitMs
                        if (elapsed >= limit) {
                            val partialPts = SchulteTableEngine.computePartialTablePoints(
                                completedCount = active.completedNumbers.size,
                                tableMistakes = active.tableMistakes
                            )
                            val totalScore = active.score + partialPts
                            if (!isMultiplayer) {
                                finishSoloSchulteTimeout(active, elapsed)
                            } else {
                                _uiState.update {
                                    it.copy(
                                        activeGame = active.copy(
                                            elapsedMs = limit,
                                            score = totalScore,
                                            finished = true,
                                            finishScore = totalScore
                                        )
                                    )
                                }
                                emitMultiplayerProgress(
                                    matchId = active.matchId,
                                    progressFraction = 1f,
                                    matchScore = totalScore,
                                    liveStatusText = "${active.tablesSolved} solved • $totalScore pts",
                                    finished = true,
                                    finishTimeMs = active.fastestTableMs ?: limit,
                                    mistakeCount = active.mistakes
                                )
                                emitAudioCue(
                                    if (active.tablesSolved > 0) KlixFeedbackEvent.CELEBRATION else KlixFeedbackEvent.GAME_LOSS
                                )
                            }
                            break
                        }
                        _uiState.update { it.copy(activeGame = active.copy(elapsedMs = elapsed)) }
                    }
                    is ActiveArenaGameState.BlockMemoryPlaying -> {
                        if (active.matchId != matchId || active.finished) break
                        val elapsed = now - active.startedAtMs
                        val limit = active.durationLimitMs.takeIf { it > 0L } ?: durationLimitMs
                        if (elapsed >= limit) {
                            if (!isMultiplayer) {
                                finishSoloBlockMemory(active, elapsed)
                            } else {
                                _uiState.update {
                                    it.copy(
                                        activeGame = active.copy(
                                            elapsedMs = limit,
                                            finished = true
                                        )
                                    )
                                }
                                val roundWord = if (active.roundsSolved == 1) "round" else "rounds"
                                emitMultiplayerProgress(
                                    matchId = active.matchId,
                                    progressFraction = 1f,
                                    matchScore = active.score,
                                    liveStatusText = "${active.roundsSolved} $roundWord • ${active.score} pts",
                                    finished = true,
                                    finishTimeMs = limit,
                                    mistakeCount = active.totalMistakes
                                )
                                emitAudioCue(
                                    if (active.roundsSolved > 0) KlixFeedbackEvent.CELEBRATION else KlixFeedbackEvent.GAME_LOSS
                                )
                            }
                            break
                        }
                        _uiState.update { it.copy(activeGame = active.copy(elapsedMs = elapsed)) }
                    }
                    is ActiveArenaGameState.CodingSprintPlaying -> {
                        if (active.matchId != matchId || active.solved) break
                        val elapsed = now - active.startedAtMs
                        if (!isMultiplayer && elapsed >= durationLimitMs) {
                            finishSoloCodingSprint(active, elapsed)
                            break
                        }
                        _uiState.update { it.copy(activeGame = active.copy(elapsedMs = elapsed)) }
                    }
                    else -> break
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Game 1: Schulte Table Interactions
    // -------------------------------------------------------------------------

    fun onSchulteCellTap(number: Int) {
        val active = _uiState.value.activeGame as? ActiveArenaGameState.SchultePlaying ?: return
        if (active.finished) return

        val nowElapsed = (System.currentTimeMillis() - active.startedAtMs).coerceAtLeast(0L)

        if (number == active.nextTarget) {
            val newCompleted = active.completedNumbers + number
            val completedCount = newCompleted.size
            val totalCells = active.totalCells
            val tableCleared = completedCount >= totalCells
            val fraction = completedCount.toFloat() / totalCells.coerceAtLeast(1)
            val tapPitch = 0.88f + (fraction * 0.36f)
            emitAudioCue(KlixFeedbackEvent.SOFT_TAP, pitchScale = tapPitch)

            if (tableCleared) {
                val newTablesSolved = active.tablesSolved + 1
                val tableElapsedMs = (nowElapsed - active.tableStartedAtMs).coerceAtLeast(100L)
                val gainedPts = SchulteTableEngine.computeTablePoints(
                    gridSize = active.gridSize,
                    tableElapsedMs = tableElapsedMs,
                    tableMistakes = active.tableMistakes
                )
                val newScore = active.score + gainedPts
                val nextTableNum = active.tableNumber + 1
                val nextBoard = SchulteTableEngine.generateBoard(
                    seed = active.seed,
                    gridSize = active.gridSize,
                    tableNumber = nextTableNum
                )
                val bestTable = active.fastestTableMs?.let { minOf(it, tableElapsedMs) } ?: tableElapsedMs

                val updated = active.copy(
                    tableNumber = nextTableNum,
                    tablesSolved = newTablesSolved,
                    score = newScore,
                    boardNumbers = nextBoard,
                    nextTarget = 1,
                    completedNumbers = emptySet(),
                    wrongTapNumber = null,
                    tableMistakes = 0,
                    tableStartedAtMs = nowElapsed,
                    fastestTableMs = bestTable,
                    elapsedMs = nowElapsed
                )
                _uiState.update { it.copy(activeGame = updated) }
                emitAudioCue(KlixFeedbackEvent.ROUND_CLEAR)
                recordStreakOnceForMatch(active.matchId, StreakActivityType.GAME_PLAYED)

                emitMultiplayerProgress(
                    matchId = active.matchId,
                    progressFraction = (newTablesSolved * 0.2f).coerceAtMost(0.95f),
                    matchScore = newScore,
                    liveStatusText = "$newTablesSolved solved • $newScore pts",
                    finished = false,
                    finishTimeMs = null,
                    mistakeCount = active.mistakes
                )
            } else {
                val nextTarget = active.nextTarget + 1
                val partialScore = active.score + SchulteTableEngine.computePartialTablePoints(
                    completedCount = completedCount,
                    tableMistakes = active.tableMistakes
                )
                val updated = active.copy(
                    nextTarget = nextTarget,
                    completedNumbers = newCompleted,
                    wrongTapNumber = null,
                    elapsedMs = nowElapsed
                )
                _uiState.update { it.copy(activeGame = updated) }

                val statusText = if (active.tablesSolved > 0) {
                    "${active.tablesSolved} solved • $completedCount/$totalCells"
                } else {
                    "$completedCount/$totalCells"
                }

                emitMultiplayerProgress(
                    matchId = active.matchId,
                    progressFraction = (completedCount.toFloat() / totalCells).coerceAtMost(0.95f),
                    matchScore = partialScore,
                    liveStatusText = statusText,
                    finished = false,
                    finishTimeMs = null,
                    mistakeCount = active.mistakes
                )
            }
        } else if (!active.completedNumbers.contains(number)) {
            val newMistakes = active.mistakes + 1
            val newTableMistakes = active.tableMistakes + 1
            val nonce = active.wrongTapNonce + 1
            val completedCount = active.completedNumbers.size
            val totalCells = active.totalCells
            val updated = active.copy(
                mistakes = newMistakes,
                tableMistakes = newTableMistakes,
                wrongTapNumber = number,
                wrongTapNonce = nonce,
                elapsedMs = nowElapsed
            )
            _uiState.update { it.copy(activeGame = updated) }
            emitAudioCue(KlixFeedbackEvent.ERROR)

            val partialScore = active.score + SchulteTableEngine.computePartialTablePoints(
                completedCount = completedCount,
                tableMistakes = newTableMistakes
            )
            emitMultiplayerProgress(
                matchId = active.matchId,
                progressFraction = (completedCount.toFloat() / totalCells).coerceAtMost(0.95f),
                matchScore = partialScore,
                liveStatusText = "${active.tablesSolved} solved • $partialScore pts ($newMistakes err)",
                finished = false,
                finishTimeMs = null,
                mistakeCount = newMistakes
            )

            wrongFlashJob?.cancel()
            wrongFlashJob = scope.launch {
                delay(360L)
                val curr = _uiState.value.activeGame as? ActiveArenaGameState.SchultePlaying ?: return@launch
                if (curr.wrongTapNonce == nonce) {
                    _uiState.update { it.copy(activeGame = curr.copy(wrongTapNumber = null)) }
                }
            }
        }
    }

    private fun finishSoloSchulteTimeout(active: ActiveArenaGameState.SchultePlaying, elapsedMs: Long) {
        stopActiveGameLoops()
        val partialPts = SchulteTableEngine.computePartialTablePoints(
            completedCount = active.completedNumbers.size,
            tableMistakes = active.tableMistakes
        )
        val totalScore = active.score + partialPts
        val tableWord = if (active.tablesSolved == 1) "table" else "tables"
        val fastestPart = active.fastestTableMs?.let {
            " • Best ${SchulteTableEngine.formatDurationSeconds(it)}"
        } ?: ""
        recordSoloMatchResult(
            matchId = active.matchId,
            gameType = ArenaGameType.SCHULTE_TABLE,
            scoreEarned = totalScore,
            metricDisplay = "${active.tablesSolved} $tableWord solved • $totalScore pts$fastestPart",
            finishTimeMs = active.fastestTableMs ?: elapsedMs,
            schulteClearTimeMs = active.fastestTableMs,
            schulteGridSize = active.gridSize,
            schulteTablesSolved = active.tablesSolved
        )
        emitAudioCue(
            if (active.tablesSolved > 0) KlixFeedbackEvent.CELEBRATION else KlixFeedbackEvent.GAME_LOSS
        )
    }

    // -------------------------------------------------------------------------
    // Game 2: Block Memory Interactions
    // -------------------------------------------------------------------------

    private fun startBlockMemoryMemorizeWindow(matchId: String, round: Int, durationMs: Long) {
        blockMemorizeJob?.cancel()
        blockMemorizeJob = scope.launch {
            val start = System.currentTimeMillis()
            while (isActive) {
                val passed = System.currentTimeMillis() - start
                val remaining = (durationMs - passed).coerceAtLeast(0L)
                val curr = _uiState.value.activeGame as? ActiveArenaGameState.BlockMemoryPlaying ?: break
                if (curr.matchId != matchId || curr.round != round || curr.finished) break

                if (remaining <= 0L) {
                    _uiState.update {
                        it.copy(
                            activeGame = curr.copy(
                                isMemorizingPhase = false,
                                memorizeRemainingMs = 0L
                            )
                        )
                    }
                    emitAudioCue(KlixFeedbackEvent.NAV_TAB, pitchScale = 1.08f)
                    break
                } else {
                    _uiState.update {
                        it.copy(activeGame = curr.copy(memorizeRemainingMs = remaining))
                    }
                }
                delay(45L)
            }
        }
    }

    fun onBlockMemoryCellTap(index: Int) {
        val active = _uiState.value.activeGame as? ActiveArenaGameState.BlockMemoryPlaying ?: return
        if (active.finished || active.isMemorizingPhase) return
        if (active.recalledIndices.contains(index)) return

        val nowElapsed = (System.currentTimeMillis() - active.startedAtMs).coerceAtLeast(0L)

        if (active.targetIndices.contains(index)) {
            val newRecalled = active.recalledIndices + index
            val roundCompleted = newRecalled.size >= active.targetIndices.size
            val tilePitch = 0.92f + ((newRecalled.size - 1).coerceAtMost(8) * 0.055f)
            emitAudioCue(KlixFeedbackEvent.SOFT_TAP, pitchScale = tilePitch)

            if (!roundCompleted) {
                val updated = active.copy(
                    recalledIndices = newRecalled,
                    wrongIndex = null,
                    elapsedMs = nowElapsed
                )
                _uiState.update { it.copy(activeGame = updated) }
                return
            }

            // Round cleared! Unlimited rounds until the 1-minute timer expires or lives run out.
            val gained = BlockMemoryEngine.computeRoundPoints(active.round, active.roundMistakes)
            val newScore = active.score + gained
            val newRoundsSolved = active.roundsSolved + 1
            recordStreakOnceForMatch(active.matchId, StreakActivityType.GAME_PLAYED)

            val nextRound = active.round + 1
            val nextSpec = BlockMemoryEngine.specForRound(nextRound)
            val nextPattern = BlockMemoryEngine.generatePattern(active.seed, nextRound)
            val advancedState = active.copy(
                round = nextRound,
                roundsSolved = newRoundsSolved,
                gridDimension = nextSpec.gridDimension,
                targetIndices = nextPattern,
                recalledIndices = emptySet(),
                wrongIndex = null,
                isMemorizingPhase = true,
                memorizeRemainingMs = nextSpec.memorizeDurationMs,
                memorizeTotalMs = nextSpec.memorizeDurationMs,
                score = newScore,
                roundMistakes = 0,
                elapsedMs = nowElapsed
            )
            _uiState.update { it.copy(activeGame = advancedState) }
            emitAudioCue(KlixFeedbackEvent.ROUND_CLEAR)
            startBlockMemoryMemorizeWindow(active.matchId, nextRound, nextSpec.memorizeDurationMs)
            emitMultiplayerProgress(
                matchId = active.matchId,
                progressFraction = (newRoundsSolved * 0.1f).coerceAtMost(0.95f),
                matchScore = newScore,
                liveStatusText = "$newRoundsSolved solved • $newScore pts",
                finished = false,
                finishTimeMs = null,
                mistakeCount = active.totalMistakes
            )
        } else {
            // Wrong tile
            val newLives = (active.livesLeft - 1).coerceAtLeast(0)
            val newRoundMistakes = active.roundMistakes + 1
            val newTotalMistakes = active.totalMistakes + 1
            val nonce = active.wrongTapNonce + 1
            val outOfLives = newLives <= 0

            val updated = active.copy(
                livesLeft = newLives,
                wrongIndex = index,
                wrongTapNonce = nonce,
                roundMistakes = newRoundMistakes,
                totalMistakes = newTotalMistakes,
                elapsedMs = nowElapsed,
                finished = outOfLives
            )
            _uiState.update { it.copy(activeGame = updated) }
            emitAudioCue(KlixFeedbackEvent.ERROR)

            emitMultiplayerProgress(
                matchId = active.matchId,
                progressFraction = if (outOfLives) 1f else (active.roundsSolved * 0.1f).coerceAtMost(0.95f),
                matchScore = active.score,
                liveStatusText = if (outOfLives) "${active.roundsSolved} solved • ${active.score} pts" else "${active.roundsSolved} solved • $newLives❤",
                finished = outOfLives,
                finishTimeMs = if (outOfLives) nowElapsed else null,
                mistakeCount = newTotalMistakes
            )

            if (outOfLives) {
                if (!active.isMultiplayer) {
                    finishSoloBlockMemory(updated, nowElapsed)
                }
            } else {
                wrongFlashJob?.cancel()
                wrongFlashJob = scope.launch {
                    delay(350L)
                    val curr = _uiState.value.activeGame as? ActiveArenaGameState.BlockMemoryPlaying ?: return@launch
                    if (curr.wrongTapNonce == nonce) {
                        _uiState.update { it.copy(activeGame = curr.copy(wrongIndex = null)) }
                    }
                }
            }
        }
    }

    private fun finishSoloBlockMemory(active: ActiveArenaGameState.BlockMemoryPlaying, elapsedMs: Long) {
        stopActiveGameLoops()
        val reachedRound = if (active.round > 1 || active.score > 0) active.round else 1
        val roundWord = if (active.roundsSolved == 1) "round" else "rounds"
        if (active.livesLeft <= 0) {
            emitAudioCue(KlixFeedbackEvent.GAME_LOSS)
        } else {
            emitAudioCue(if (active.roundsSolved > 0 || active.score > 0) KlixFeedbackEvent.CELEBRATION else KlixFeedbackEvent.GAME_LOSS)
        }
        recordSoloMatchResult(
            matchId = active.matchId,
            gameType = ArenaGameType.BLOCK_MEMORY,
            scoreEarned = active.score,
            metricDisplay = "${active.roundsSolved} $roundWord solved • ${active.score} pts",
            finishTimeMs = elapsedMs,
            blockMemoryLevelReached = reachedRound,
            blockMemoryScore = active.score
        )
    }

    // -------------------------------------------------------------------------
    // Game 3: Coding Sprint Interactions
    // -------------------------------------------------------------------------

    fun onCodingSprintCodeChange(newCode: String) {
        val active = _uiState.value.activeGame as? ActiveArenaGameState.CodingSprintPlaying ?: return
        if (active.code == newCode) return
        _uiState.update { it.copy(activeGame = active.copy(code = newCode)) }
    }

    fun resetCodingSprintStarter() {
        val active = _uiState.value.activeGame as? ActiveArenaGameState.CodingSprintPlaying ?: return
        _uiState.update { it.copy(activeGame = active.copy(code = active.challenge.starterCode)) }
    }

    fun verifyCodingSprintSolution(workspaceDir: File, sandboxWorkingDir: String?) {
        val active = _uiState.value.activeGame as? ActiveArenaGameState.CodingSprintPlaying ?: return
        if (active.isVerifying) return

        _uiState.update { it.copy(activeGame = active.copy(isVerifying = true, runtimeMissing = false)) }

        scope.launch {
            try {
                val relPath = "arena_sprint/${active.challenge.fileName}"
                val challengeFile = File(workspaceDir, relPath)
                val outcome = evaluator.evaluate(
                    challenge = active.challenge,
                    code = active.code,
                    challengeFile = challengeFile,
                    sandboxWorkingDir = sandboxWorkingDir,
                    relativeScriptPath = relPath,
                    runUserScriptFirst = true
                )

                val didEditStarter = active.code.trim() != active.challenge.starterCode.trim()
                if (!outcome.runtimeMissing && (outcome.allPassed || didEditStarter)) {
                    recordStreakOnceForMatch(
                        active.matchId,
                        if (outcome.allPassed) StreakActivityType.CHALLENGE_COMPLETED else StreakActivityType.GAME_PLAYED
                    )
                }

                val curr = _uiState.value.activeGame as? ActiveArenaGameState.CodingSprintPlaying ?: return@launch
                if (curr.matchId != active.matchId) return@launch

                val elapsed = (System.currentTimeMillis() - curr.startedAtMs).coerceAtLeast(0L)
                val score = CodingSprintScoring.computeScore(
                    challenge = curr.challenge,
                    passedTests = outcome.passedCount,
                    totalTests = outcome.totalCount,
                    elapsedMs = elapsed,
                    allPassed = outcome.allPassed
                )
                val solvedNow = curr.solved || outcome.allPassed
                val solveTime = curr.solveTimeMs ?: if (outcome.allPassed) elapsed else null

                val updated = curr.copy(
                    isVerifying = false,
                    runtimeMissing = outcome.runtimeMissing,
                    lastOutcome = outcome,
                    passedTests = outcome.passedCount,
                    totalTests = outcome.totalCount,
                    score = maxOf(curr.score, score),
                    elapsedMs = elapsed,
                    solved = solvedNow,
                    solveTimeMs = solveTime
                )
                _uiState.update { it.copy(activeGame = updated) }

                val statusText = if (solvedNow && solveTime != null) {
                    "${outcome.passedCount}/${outcome.totalCount} • ${SchulteTableEngine.formatDurationSeconds(solveTime)}"
                } else {
                    "${outcome.passedCount}/${outcome.totalCount} tests"
                }

                emitMultiplayerProgress(
                    matchId = curr.matchId,
                    progressFraction = if (outcome.totalCount > 0) {
                        outcome.passedCount.toFloat() / outcome.totalCount.toFloat()
                    } else {
                        0f
                    },
                    matchScore = updated.score,
                    liveStatusText = statusText,
                    finished = solvedNow,
                    finishTimeMs = solveTime,
                    mistakeCount = (outcome.totalCount - outcome.passedCount).coerceAtLeast(0)
                )

                if (outcome.allPassed) {
                    emitAudioCue(KlixFeedbackEvent.CELEBRATION)
                    if (!curr.isMultiplayer) {
                        finishSoloCodingSprint(updated, solveTime ?: elapsed)
                    }
                }
            } catch (e: Exception) {
                val curr = _uiState.value.activeGame as? ActiveArenaGameState.CodingSprintPlaying ?: return@launch
                _uiState.update {
                    it.copy(
                        activeGame = curr.copy(isVerifying = false),
                        errorBanner = e.message ?: "Failed to evaluate code"
                    )
                }
            }
        }
    }

    private fun finishSoloCodingSprint(active: ActiveArenaGameState.CodingSprintPlaying, elapsedMs: Long) {
        stopActiveGameLoops()
        if (!active.solved) {
            emitAudioCue(KlixFeedbackEvent.GAME_LOSS)
        }
        val solvedTime = active.solveTimeMs
        val metric = if (solvedTime != null) {
            "${active.passedTests}/${active.totalTests} tests • ${SchulteTableEngine.formatDurationSeconds(solvedTime)}"
        } else {
            "${active.passedTests}/${active.totalTests} tests"
        }
        recordSoloMatchResult(
            matchId = active.matchId,
            gameType = ArenaGameType.CODING_SPRINT,
            scoreEarned = active.score,
            metricDisplay = metric,
            finishTimeMs = solvedTime ?: elapsedMs,
            codingSprintSolvedTimeMs = solvedTime
        )
    }

    fun endMatchOrLeaveGame() {
        val active = _uiState.value.activeGame
        if (active is ActiveArenaGameState.Idle || active is ActiveArenaGameState.MatchResults) {
            dismissMatchResults()
            return
        }

        if (_uiState.value.connectionMode == ArenaConnectionMode.HOST) {
            hostServer.endMatchEarly()
        } else {
            stopActiveGameLoops()
            _uiState.update { it.copy(activeGame = ActiveArenaGameState.Idle) }
        }
    }

    fun dismissMatchResults() {
        stopActiveGameLoops()
        if (_uiState.value.connectionMode == ArenaConnectionMode.HOST) {
            hostServer.returnToLobby()
        }
        _uiState.update { it.copy(activeGame = ActiveArenaGameState.Idle) }
    }

    // -------------------------------------------------------------------------
    // Results & Persisted Real Rankings
    // -------------------------------------------------------------------------

    private fun emitMultiplayerProgress(
        matchId: String,
        progressFraction: Float,
        matchScore: Int,
        liveStatusText: String,
        finished: Boolean,
        finishTimeMs: Long?,
        mistakeCount: Int
    ) {
        when (_uiState.value.connectionMode) {
            ArenaConnectionMode.HOST -> {
                hostServer.updateHostProgress(
                    matchId = matchId,
                    progressFraction = progressFraction,
                    matchScore = matchScore,
                    liveStatusText = liveStatusText,
                    finished = finished,
                    finishTimeMs = finishTimeMs,
                    mistakeCount = mistakeCount
                )
            }
            ArenaConnectionMode.CLIENT -> {
                lanClient.sendProgress(
                    matchId = matchId,
                    progressFraction = progressFraction,
                    matchScore = matchScore,
                    liveStatusText = liveStatusText,
                    finished = finished,
                    finishTimeMs = finishTimeMs,
                    mistakeCount = mistakeCount
                )
            }
            ArenaConnectionMode.SOLO -> Unit
        }
    }

    private fun recordSoloMatchResult(
        matchId: String,
        gameType: ArenaGameType,
        scoreEarned: Int,
        metricDisplay: String,
        finishTimeMs: Long?,
        schulteClearTimeMs: Long? = null,
        schulteGridSize: Int = SchulteTableEngine.DEFAULT_GRID_SIZE,
        schulteTablesSolved: Int = 0,
        blockMemoryLevelReached: Int = 0,
        blockMemoryScore: Int = 0,
        codingSprintSolvedTimeMs: Long? = null
    ) {
        if (!recordedMatchIds.add(matchId)) return
        val prevStats = _uiState.value.rankings.stats
        val (isNewBest, bestLabel) = detectPersonalBest(
            prev = prevStats,
            schulteClearTimeMs = schulteClearTimeMs,
            schulteGridSize = schulteGridSize,
            schulteTablesSolved = schulteTablesSolved,
            blockMemoryLevel = blockMemoryLevelReached,
            blockMemoryScore = blockMemoryScore,
            codingSprintSolvedTimeMs = codingSprintSolvedTimeMs
        )
        val didActuallyPlay = when (gameType) {
            ArenaGameType.SCHULTE_TABLE -> scoreEarned > 0 || schulteTablesSolved > 0
            ArenaGameType.BLOCK_MEMORY -> scoreEarned > 0 || blockMemoryLevelReached > 1
            ArenaGameType.CODING_SPRINT -> codingSprintSolvedTimeMs != null
        }
        if (didActuallyPlay) {
            recordStreakOnceForMatch(matchId, StreakActivityType.GAME_PLAYED)
        }

        val playerName = _uiState.value.localPlayerName
        val placement = ArenaMatchPlacement(
            rank = 1,
            playerId = localPlayerId,
            name = playerName,
            scoreEarned = scoreEarned,
            placementBonus = 0,
            totalPointsAfterMatch = prevStats.totalArenaPoints + scoreEarned,
            metricDisplay = metricDisplay,
            finishTimeMs = finishTimeMs,
            isCurrentUser = true
        )

        val updatedRankings = statsRepository.recordMatchResult(
            matchId = matchId,
            gameType = gameType,
            roomCode = null,
            isMultiplayer = false,
            placements = listOf(placement),
            schulteClearTimeMs = schulteClearTimeMs,
            schulteGridSize = schulteGridSize,
            schulteTablesSolved = schulteTablesSolved,
            blockMemoryLevelReached = blockMemoryLevelReached,
            blockMemoryScore = blockMemoryScore,
            codingSprintSolvedTimeMs = codingSprintSolvedTimeMs
        )

        _uiState.update { state ->
            state.copy(
                rankings = updatedRankings,
                roomPlayers = if (state.connectionMode == ArenaConnectionMode.SOLO) {
                    listOf(buildSoloPlayer(state.localPlayerName, updatedRankings))
                } else {
                    state.roomPlayers
                },
                activeGame = ActiveArenaGameState.MatchResults(
                    matchId = matchId,
                    gameType = gameType,
                    isMultiplayer = false,
                    roomCode = null,
                    placements = listOf(placement),
                    schulteGridSize = if (gameType == ArenaGameType.SCHULTE_TABLE) schulteGridSize else null,
                    isNewPersonalBest = isNewBest,
                    personalBestLabel = bestLabel
                )
            )
        }
    }

    private fun handleMultiplayerMatchFinished(result: ArenaLanMessage.MatchResults) {
        stopActiveGameLoops()
        val prevActive = _uiState.value.activeGame
        var schulteTime: Long? = null
        var schulteGridSize = SchulteTableEngine.DEFAULT_GRID_SIZE
        var schulteTablesSolved = 0
        var blockLevel = 0
        var blockScore = 0
        var sprintSolveTime: Long? = null

        when (prevActive) {
            is ActiveArenaGameState.SchultePlaying -> {
                schulteGridSize = prevActive.gridSize
                schulteTablesSolved = prevActive.tablesSolved
                schulteTime = prevActive.fastestTableMs
            }
            is ActiveArenaGameState.BlockMemoryPlaying -> {
                blockLevel = prevActive.round
                blockScore = prevActive.score
            }
            is ActiveArenaGameState.CodingSprintPlaying -> {
                sprintSolveTime = prevActive.solveTimeMs
            }
            else -> Unit
        }

        val prevStats = _uiState.value.rankings.stats
        val (isNewBest, bestLabel) = detectPersonalBest(
            prev = prevStats,
            schulteClearTimeMs = schulteTime,
            schulteGridSize = schulteGridSize,
            schulteTablesSolved = schulteTablesSolved,
            blockMemoryLevel = blockLevel,
            blockMemoryScore = blockScore,
            codingSprintSolvedTimeMs = sprintSolveTime
        )

        val markedPlacements = result.placements.map {
            it.copy(isCurrentUser = it.playerId == localPlayerId)
        }
        val markedPlayers = result.updatedPlayers.map {
            it.copy(isCurrentUser = it.playerId == localPlayerId)
        }

        val updatedRankings = if (recordedMatchIds.add(result.matchId)) {
            statsRepository.recordMatchResult(
                matchId = result.matchId,
                gameType = result.gameType,
                roomCode = _uiState.value.roomCode,
                isMultiplayer = true,
                placements = markedPlacements,
                schulteClearTimeMs = schulteTime,
                schulteGridSize = schulteGridSize,
                schulteTablesSolved = schulteTablesSolved,
                blockMemoryLevelReached = blockLevel,
                blockMemoryScore = blockScore,
                codingSprintSolvedTimeMs = sprintSolveTime
            ).also {
                recordStreakOnceForMatch(result.matchId, StreakActivityType.GAME_PLAYED)
            }
        } else {
            _uiState.value.rankings
        }

        _uiState.update { state ->
            state.copy(
                rankings = updatedRankings,
                roomPlayers = if (markedPlayers.isNotEmpty()) markedPlayers else state.roomPlayers,
                activeGame = ActiveArenaGameState.MatchResults(
                    matchId = result.matchId,
                    gameType = result.gameType,
                    isMultiplayer = true,
                    roomCode = state.roomCode,
                    placements = markedPlacements,
                    schulteGridSize = if (result.gameType == ArenaGameType.SCHULTE_TABLE) schulteGridSize else null,
                    isNewPersonalBest = isNewBest,
                    personalBestLabel = bestLabel
                )
            )
        }
    }

    private fun detectPersonalBest(
        prev: com.klix.code.data.arena.ArenaPlayerStats,
        schulteClearTimeMs: Long?,
        schulteGridSize: Int,
        schulteTablesSolved: Int,
        blockMemoryLevel: Int,
        blockMemoryScore: Int,
        codingSprintSolvedTimeMs: Long?
    ): Pair<Boolean, String?> {
        if (schulteTablesSolved > 0 && schulteTablesSolved > prev.bestSchulteTablesSolved) {
            val tableWord = if (schulteTablesSolved == 1) "table" else "tables"
            return true to "New Schulte 1:00 Best: $schulteTablesSolved $tableWord solved"
        }
        val prevSchulteBest = prev.bestSchulteTimeFor(schulteGridSize)
        if (schulteClearTimeMs != null && (prevSchulteBest == null || schulteClearTimeMs < prevSchulteBest)) {
            val size = SchulteTableEngine.sanitizedGridSize(schulteGridSize)
            return true to "New ${size}×${size} Schulte Table Best: ${SchulteTableEngine.formatDurationSeconds(schulteClearTimeMs)}"
        }
        if (blockMemoryScore > 0 && blockMemoryScore > prev.bestBlockMemoryScore) {
            return true to "New Block Memory Best: $blockMemoryScore pts (Round $blockMemoryLevel)"
        }
        if (codingSprintSolvedTimeMs != null && (prev.fastestCodingSprintMs == null || codingSprintSolvedTimeMs < prev.fastestCodingSprintMs)) {
            return true to "Fastest Coding Sprint: ${SchulteTableEngine.formatDurationSeconds(codingSprintSolvedTimeMs)}"
        }
        return false to null
    }

    fun clearAllRankings() {
        statsRepository.clearAll()
        val fresh = statsRepository.loadRankings()
        _uiState.update { state ->
            state.copy(
                rankings = fresh,
                roomPlayers = if (state.connectionMode == ArenaConnectionMode.SOLO) {
                    listOf(buildSoloPlayer(state.localPlayerName, fresh))
                } else {
                    state.roomPlayers
                }
            )
        }
    }

    private fun stopActiveGameLoops() {
        countdownJob?.cancel()
        countdownJob = null
        gameTickerJob?.cancel()
        gameTickerJob = null
        blockMemorizeJob?.cancel()
        blockMemorizeJob = null
        wrongFlashJob?.cancel()
        wrongFlashJob = null
    }

    internal fun shutdown() {
        stopActiveGameLoops()
        lanDiscovery.stopScanning()
        lanClient.disconnect(sendLeave = true)
        hostServer.stopHosting()
    }

    override fun onCleared() {
        super.onCleared()
        shutdown()
    }
}