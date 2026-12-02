package com.klix.code.arena

import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaNetworkStatus
import com.klix.code.data.arena.ArenaRoomPhase
import com.klix.code.data.arena.lan.ArenaClientEvent
import com.klix.code.data.arena.lan.ArenaHostEvent
import com.klix.code.data.arena.lan.ArenaLanClient
import com.klix.code.data.arena.lan.ArenaLanDiscovery
import com.klix.code.data.arena.lan.ArenaLanHostServer
import com.klix.code.data.arena.lan.ArenaNetworkEnvironment
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class ArenaLanMultiplayerTest {

    private var hostServer: ArenaLanHostServer? = null
    private var clientA: ArenaLanClient? = null
    private var clientB: ArenaLanClient? = null
    private var badClient: ArenaLanClient? = null
    private var discovery: ArenaLanDiscovery? = null

    private val loopbackEnv = object : ArenaNetworkEnvironment {
        override fun getNetworkStatus(): ArenaNetworkStatus = ArenaNetworkStatus(
            isWifiOrHotspotActive = true,
            localIpAddress = "127.0.0.1",
            gatewayIpAddress = "127.0.0.1",
            interfaceHint = "Loopback Test"
        )
        override fun getLocalIpv4Candidates(): List<String> = listOf("127.0.0.1")
        override fun getBroadcastTargets(): List<InetAddress> = listOf(InetAddress.getByName("127.0.0.1"))
        override fun getWifiGatewayIp(): String = "127.0.0.1"
        override fun acquireMulticastLock(): AutoCloseable? = null
    }

    @After
    fun tearDown() {
        discovery?.stopScanning()
        badClient?.disconnect(sendLeave = false)
        clientA?.disconnect(sendLeave = true)
        clientB?.disconnect(sendLeave = true)
        hostServer?.stopHosting()
    }

    @Test
    fun testHostClientRoomJoinDiscoveryAndSynchronizedSchulteMatch() = runBlocking {
        // Use random test UDP port to avoid collisions in parallel test environments
        val testUdpPort = 48900 + ((System.nanoTime() % 500).toInt())
        val host = ArenaLanHostServer(
            context = null,
            networkEnv = loopbackEnv,
            preferredTcpPort = 0,
            discoveryUdpPort = testUdpPort,
            enableNsd = false
        )
        hostServer = host

        val hostState = host.startHosting(
            localPlayerId = "host_1",
            localPlayerName = "HostAlpha",
            preferredRoomCode = "T7KP",
            bindAddress = "127.0.0.1"
        )
        assertTrue(hostState.isHosting)
        assertEquals("T7KP", hostState.roomCode)
        assertEquals(1, hostState.players.size)
        assertEquals(0, hostState.players.first().points)

        // Verify UDP Discovery finds the hosted room
        val disc = ArenaLanDiscovery(
            context = null,
            networkEnv = loopbackEnv,
            udpPort = testUdpPort,
            enableNsd = false
        )
        discovery = disc
        disc.startScanning("guest_scan", "Scanner")
        val discovered = withTimeout(5_000L) {
            disc.rooms.first { list -> list.any { it.roomCode == "T7KP" } }
        }
        assertTrue(discovered.any { it.hostName == "HostAlpha" && it.tcpPort == hostState.tcpPort })
        disc.stopScanning()

        // Verify invalid room code is rejected
        val invalidClient = ArenaLanClient()
        badClient = invalidClient
        val rejectEvt = async {
            withTimeout(5_000L) {
                invalidClient.events.first { it is ArenaClientEvent.Error }
            }
        }
        invalidClient.connect("127.0.0.1", hostState.tcpPort, "bad_1", "BadGuest", roomCode = "ZZZZ")
        val err = rejectEvt.await() as ArenaClientEvent.Error
        assertTrue(err.message.contains("Invalid Room Code"))

        // Connect 2 real guests
        val guestA = ArenaLanClient().also { clientA = it }
        val guestB = ArenaLanClient().also { clientB = it }

        guestA.connect("127.0.0.1", hostState.tcpPort, "guest_a", "Neha", roomCode = "T7KP")
        guestB.connect("127.0.0.1", hostState.tcpPort, "guest_b", "Rohan", roomCode = "T7KP")

        withTimeout(5_000L) {
            host.roomState.first { it.players.size == 3 }
        }
        val guestASnap = withTimeout(5_000L) {
            guestA.roomState.first { it.isConnected && it.players.size == 3 }
        }
        assertEquals(3, guestASnap.players.size)
        assertFalse(guestASnap.players.any { it.name in setOf("Aarav", "Riya", "Kabir") })

        // Guest A toggles ready
        guestA.setReady(true)
        withTimeout(5_000L) {
            host.roomState.first { st -> st.players.firstOrNull { it.playerId == "guest_a" }?.isReady == true }
        }

        // Host launches Schulte Table with 0s countdown for fast test execution
        val guestACountdown = CompletableDeferred<Long>()
        val guestBCountdown = CompletableDeferred<Long>()
        val guestAResult = CompletableDeferred<ArenaClientEvent.MatchFinished>()
        val hostResult = CompletableDeferred<ArenaHostEvent.MatchFinished>()

        val listenA = async(kotlinx.coroutines.Dispatchers.IO) {
            guestA.events.collect { ev ->
                if (ev is ArenaClientEvent.MatchCountdown && !guestACountdown.isCompleted) {
                    guestACountdown.complete(ev.config.seed)
                } else if (ev is ArenaClientEvent.MatchFinished && !guestAResult.isCompleted) {
                    guestAResult.complete(ev)
                }
            }
        }
        val listenB = async(kotlinx.coroutines.Dispatchers.IO) {
            guestB.events.collect { ev ->
                if (ev is ArenaClientEvent.MatchCountdown && !guestBCountdown.isCompleted) {
                    guestBCountdown.complete(ev.config.seed)
                }
            }
        }
        val listenHost = async(kotlinx.coroutines.Dispatchers.IO) {
            host.events.collect { ev ->
                if (ev is ArenaHostEvent.MatchFinished && !hostResult.isCompleted) {
                    hostResult.complete(ev)
                }
            }
        }
        kotlinx.coroutines.delay(100L)

        val matchConfig = host.startMatch(ArenaGameType.SCHULTE_TABLE, countdownSeconds = 0)
        assertNotNull(matchConfig)

        val seedA = withTimeout(5_000L) { guestACountdown.await() }
        val seedB = withTimeout(5_000L) { guestBCountdown.await() }
        assertEquals("All players must receive identical match seed", matchConfig!!.seed, seedA)
        assertEquals(seedA, seedB)

        // All 3 players submit completion progress (Guest A fastest, Host 2nd, Guest B 3rd)
        guestA.sendProgress(matchConfig.matchId, 1f, 310, "14.00s • 0 err", finished = true, finishTimeMs = 14_000L, mistakeCount = 0)
        host.updateHostProgress(matchConfig.matchId, 1f, 270, "19.00s • 0 err", finished = true, finishTimeMs = 19_000L, mistakeCount = 0)
        guestB.sendProgress(matchConfig.matchId, 1f, 230, "24.00s • 1 err", finished = true, finishTimeMs = 24_000L, mistakeCount = 1)

        val hostFinished = withTimeout(5_000L) { hostResult.await() }
        val guestAFinished = withTimeout(5_000L) { guestAResult.await() }

        assertEquals(3, hostFinished.result.placements.size)
        assertEquals("guest_a", hostFinished.result.placements[0].playerId)
        assertEquals(100, hostFinished.result.placements[0].placementBonus)
        assertEquals("host_1", hostFinished.result.placements[1].playerId)
        assertEquals(50, hostFinished.result.placements[1].placementBonus)
        assertEquals("guest_b", hostFinished.result.placements[2].playerId)
        assertEquals(25, hostFinished.result.placements[2].placementBonus)

        assertTrue(guestAFinished.result.placements.first { it.playerId == "guest_a" }.isCurrentUser)
        assertEquals(ArenaRoomPhase.RESULTS, withTimeout(5_000L) {
            host.roomState.first { it.phase == ArenaRoomPhase.RESULTS }.phase
        })

        listenA.cancel()
        listenB.cancel()
        listenHost.cancel()
    }
}

