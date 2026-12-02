package com.klix.code.data.arena.lan

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.DiscoveredArenaRoom
import com.klix.code.data.arena.DiscoverySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap

class ArenaLanDiscovery(
    private val context: Context?,
    private val networkEnv: ArenaNetworkEnvironment,
    private val udpPort: Int = ArenaLanMessage.DISCOVERY_UDP_PORT,
    private val enableNsd: Boolean = true
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _rooms = MutableStateFlow<List<DiscoveredArenaRoom>>(emptyList())
    val rooms: StateFlow<List<DiscoveredArenaRoom>> = _rooms.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val roomMap = ConcurrentHashMap<String, DiscoveredArenaRoom>()

    @Volatile
    private var scanJob: Job? = null

    @Volatile
    private var passiveListenerJob: Job? = null

    @Volatile
    private var probeSocket: DatagramSocket? = null

    @Volatile
    private var passiveSocket: DatagramSocket? = null

    @Volatile
    private var multicastLock: AutoCloseable? = null

    @Volatile
    private var nsdManager: NsdManager? = null

    @Volatile
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null

    fun startScanning(localPlayerId: String, localPlayerName: String) {
        if (_isScanning.value) return
        _isScanning.value = true
        roomMap.clear()
        _rooms.value = emptyList()

        multicastLock = networkEnv.acquireMulticastLock()
        if (enableNsd && context != null) {
            startNsdDiscovery()
        }

        // Passive listener on DISCOVERY_UDP_PORT (catches host beacons even without probe reply)
        passiveListenerJob = scope.launch {
            try {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1000
                    bind(InetSocketAddress(udpPort))
                }
                passiveSocket = sock
                val buf = ByteArray(4096)
                while (isActive && _isScanning.value) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(packet)
                        handleIncomingDatagram(packet, DiscoverySource.UDP_BROADCAST)
                    } catch (_: SocketTimeoutException) {
                        // Continue loop
                    }
                }
            } catch (_: Throwable) {
                // Port may already be bound by local Host server; active ephemeral probe socket handles replies.
            } finally {
                try { passiveSocket?.close() } catch (_: Throwable) {}
                passiveSocket = null
            }
        }

        // Active ephemeral UDP prober + stale room reaper + Hotspot gateway probe
        scanJob = scope.launch {
            val sock = try {
                DatagramSocket(0).apply {
                    broadcast = true
                    soTimeout = 600
                }
            } catch (_: Throwable) {
                null
            }
            probeSocket = sock

            val receiverJob = if (sock != null) {
                launch {
                    val buf = ByteArray(4096)
                    while (isActive && _isScanning.value && !sock.isClosed) {
                        val packet = DatagramPacket(buf, buf.size)
                        try {
                            sock.receive(packet)
                            handleIncomingDatagram(packet, DiscoverySource.UDP_BROADCAST)
                        } catch (_: SocketTimeoutException) {
                            // Continue loop
                        } catch (_: Throwable) {
                            break
                        }
                    }
                }
            } else {
                null
            }

            try {
                val probeBytes = ArenaProtocolCodec.encode(
                    ArenaLanMessage.DiscoverProbe(
                        senderId = localPlayerId,
                        senderName = localPlayerName
                    )
                ).toByteArray(Charsets.UTF_8)

                while (isActive && _isScanning.value) {
                    if (sock != null && !sock.isClosed) {
                        val targets = networkEnv.getBroadcastTargets()
                        for (target in targets) {
                            try {
                                val packet = DatagramPacket(probeBytes, probeBytes.size, target, udpPort)
                                sock.send(packet)
                            } catch (_: Throwable) {}
                        }
                    }

                    // Also directly probe Hotspot gateway IP in case UDP broadcast is blocked by AP isolation
                    networkEnv.getWifiGatewayIp()?.let { gwIp ->
                        if (sock != null && !sock.isClosed) {
                            try {
                                val gwAddr = java.net.InetAddress.getByName(gwIp)
                                val packet = DatagramPacket(probeBytes, probeBytes.size, gwAddr, udpPort)
                                sock.send(packet)
                            } catch (_: Throwable) {}
                        }
                    }

                    pruneStaleRooms()
                    delay(1_200L)
                }
            } finally {
                receiverJob?.cancel()
                try { probeSocket?.close() } catch (_: Throwable) {}
                probeSocket = null
            }
        }
    }

    fun stopScanning() {
        _isScanning.value = false
        scanJob?.cancel()
        scanJob = null
        passiveListenerJob?.cancel()
        passiveListenerJob = null
        try { probeSocket?.close() } catch (_: Throwable) {}
        probeSocket = null
        try { passiveSocket?.close() } catch (_: Throwable) {}
        passiveSocket = null
        stopNsdDiscovery()
        try { multicastLock?.close() } catch (_: Throwable) {}
        multicastLock = null
    }

    private fun handleIncomingDatagram(packet: DatagramPacket, source: DiscoverySource) {
        val raw = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
        val msg = ArenaProtocolCodec.decode(raw) as? ArenaLanMessage.RoomAdvert ?: return
        val senderIp = packet.address?.hostAddress?.takeIf { it.isNotBlank() } ?: msg.hostIp
        if (senderIp.isBlank() || msg.roomCode.isBlank()) return

        val key = "${msg.roomCode.uppercase()}@${senderIp}:${msg.tcpPort}"
        roomMap[key] = DiscoveredArenaRoom(
            roomCode = msg.roomCode.uppercase(),
            roomName = msg.roomName.ifBlank { "${msg.hostName}'s Arena" },
            hostName = msg.hostName.ifBlank { "Host" },
            hostIp = senderIp,
            tcpPort = msg.tcpPort,
            playerCount = msg.playerCount,
            maxPlayers = msg.maxPlayers,
            inMatch = msg.inMatch,
            activeGame = msg.activeGame,
            discoverySource = source,
            lastSeenAtMs = System.currentTimeMillis()
        )
        publishRooms()
    }

    private fun pruneStaleRooms() {
        val now = System.currentTimeMillis()
        var changed = false
        val iter = roomMap.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            if (now - entry.value.lastSeenAtMs > ROOM_STALE_MS) {
                iter.remove()
                changed = true
            }
        }
        if (changed) publishRooms()
    }

    private fun publishRooms() {
        _rooms.value = roomMap.values
            .sortedWith(
                compareBy<DiscoveredArenaRoom> { it.inMatch }
                    .thenByDescending { it.lastSeenAtMs }
            )
    }

    private fun startNsdDiscovery() {
        val ctx = context ?: return
        try {
            val manager = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (!serviceInfo.serviceType.contains("klixarena")) return
                    try {
                        @Suppress("DEPRECATION")
                        manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(resolved: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val hostIp = resolved.host?.hostAddress ?: return
                                val port = resolved.port
                                if (port <= 0) return
                                val attrs = resolved.attributes
                                val code = attrs["code"]?.toString(Charsets.UTF_8)?.uppercase()
                                    ?: resolved.serviceName.substringAfterLast("-", "").uppercase().ifBlank { "LAN" }
                                val hostName = attrs["host"]?.toString(Charsets.UTF_8) ?: "Host"
                                val count = attrs["players"]?.toString(Charsets.UTF_8)?.toIntOrNull() ?: 1
                                val maxPlayers = attrs["max"]?.toString(Charsets.UTF_8)?.toIntOrNull() ?: ArenaLanMessage.MAX_PLAYERS
                                val inMatch = attrs["inMatch"]?.toString(Charsets.UTF_8)?.toBooleanStrictOrNull() ?: false
                                val game = ArenaGameType.fromId(attrs["game"]?.toString(Charsets.UTF_8))

                                val key = "${code}@${hostIp}:${port}"
                                roomMap[key] = DiscoveredArenaRoom(
                                    roomCode = code,
                                    roomName = "$hostName's Arena",
                                    hostName = hostName,
                                    hostIp = hostIp,
                                    tcpPort = port,
                                    playerCount = count,
                                    maxPlayers = maxPlayers,
                                    inMatch = inMatch,
                                    activeGame = game,
                                    discoverySource = DiscoverySource.NSD_MDNS,
                                    lastSeenAtMs = System.currentTimeMillis()
                                )
                                publishRooms()
                            }
                        })
                    } catch (_: Throwable) {}
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    val name = serviceInfo.serviceName
                    val removed = roomMap.keys.filter { it.startsWith(name.substringAfterLast("-", "").uppercase() + "@") }
                    if (removed.isNotEmpty()) {
                        removed.forEach { roomMap.remove(it) }
                        publishRooms()
                    }
                }

                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            nsdDiscoveryListener = listener
            manager.discoverServices(ArenaLanMessage.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Throwable) {}
    }

    private fun stopNsdDiscovery() {
        val manager = nsdManager
        val listener = nsdDiscoveryListener
        if (manager != null && listener != null) {
            try {
                manager.stopServiceDiscovery(listener)
            } catch (_: Throwable) {}
        }
        nsdDiscoveryListener = null
        nsdManager = null
    }

    companion object {
        private const val ROOM_STALE_MS = 4_800L
    }
}

