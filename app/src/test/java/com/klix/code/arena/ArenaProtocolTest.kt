package com.klix.code.arena

import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaMatchConfig
import com.klix.code.data.arena.ArenaMatchPlacement
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.ArenaRoomPhase
import com.klix.code.data.arena.lan.ArenaLanMessage
import com.klix.code.data.arena.lan.ArenaProtocolCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArenaProtocolTest {

    @Test
    fun testAllLanMessagesRoundTripThroughCodec() {
        val sampleConfig = ArenaMatchConfig(
            matchId = "m1234",
            gameType = ArenaGameType.CODING_SPRINT,
            seed = 987654321L,
            challengeId = "two_sum_on",
            countdownSeconds = 3,
            durationLimitMs = 300_000L
        )
        val samplePlayers = listOf(
            ArenaPlayer(
                playerId = "p1",
                name = "HostPlayer",
                points = 120,
                rank = 1,
                isHost = true,
                isReady = true,
                isConnected = true,
                progressFraction = 0.75f,
                liveStatusText = "3/4 tests",
                matchScore = 150,
                matchFinished = false,
                matchFinishTimeMs = null,
                mistakeCount = 1
            ),
            ArenaPlayer(
                playerId = "p2",
                name = "GuestPlayer",
                points = 200,
                rank = 2,
                isHost = false,
                isReady = true,
                isConnected = true,
                progressFraction = 1f,
                liveStatusText = "Solved",
                matchScore = 220,
                matchFinished = true,
                matchFinishTimeMs = 14_320L,
                mistakeCount = 0
            )
        )
        val samplePlacements = listOf(
            ArenaMatchPlacement(
                rank = 1,
                playerId = "p2",
                name = "GuestPlayer",
                scoreEarned = 220,
                placementBonus = 100,
                totalPointsAfterMatch = 320,
                metricDisplay = "14.32s • 0 err",
                finishTimeMs = 14_320L
            )
        )

        val messages = listOf(
            ArenaLanMessage.DiscoverProbe("p2", "GuestPlayer"),
            ArenaLanMessage.RoomAdvert(
                roomCode = "K48M",
                roomName = "HostPlayer's Arena",
                hostName = "HostPlayer",
                hostIp = "192.168.43.1",
                tcpPort = 47843,
                playerCount = 2,
                maxPlayers = 8,
                inMatch = true,
                activeGame = ArenaGameType.SCHULTE_TABLE
            ),
            ArenaLanMessage.JoinRequest("p2", "GuestPlayer", "K48M", directIpJoin = false),
            ArenaLanMessage.JoinAccepted("K48M", "HostPlayer's Arena", "p1", "HostPlayer", "p2"),
            ArenaLanMessage.JoinRejected("Invalid Room Code"),
            ArenaLanMessage.RoomStateSnapshot("K48M", "HostPlayer's Arena", "p1", ArenaRoomPhase.PLAYING, samplePlayers, sampleConfig),
            ArenaLanMessage.PlayerReady("p2", true),
            ArenaLanMessage.MatchCountdown(sampleConfig),
            ArenaLanMessage.MatchCountdown(
                ArenaMatchConfig(
                    matchId = "s3",
                    gameType = ArenaGameType.SCHULTE_TABLE,
                    seed = 42L,
                    schulteGridSize = 3,
                    countdownSeconds = 3,
                    durationLimitMs = 120_000L
                )
            ),
            ArenaLanMessage.MatchStart("m1234", 1_700_000_000_000L),
            ArenaLanMessage.PlayerProgress("m1234", "p2", 0.6f, 120, "15/25", false, null, 2),
            ArenaLanMessage.MatchResults("m1234", ArenaGameType.SCHULTE_TABLE, samplePlacements, samplePlayers),
            ArenaLanMessage.Ping(1111L),
            ArenaLanMessage.Pong(1111L),
            ArenaLanMessage.Leave("p2"),
            ArenaLanMessage.HostClosing("Host ended session")
        )

        messages.forEach { original ->
            val encoded = ArenaProtocolCodec.encode(original)
            val decoded = ArenaProtocolCodec.decode(encoded)
            assertNotNull("Failed to decode ${original.type}", decoded)
            assertEquals(original, decoded)
        }
    }

    @Test
    fun testInvalidPayloadsDecodeSafelyToNull() {
        assertNull(ArenaProtocolCodec.decode(""))
        assertNull(ArenaProtocolCodec.decode("   "))
        assertNull(ArenaProtocolCodec.decode("{invalid-json"))
        assertNull(ArenaProtocolCodec.decode("{\"type\":\"UNKNOWN_EVENT\"}"))
        assertTrue(ArenaProtocolCodec.decode(ArenaProtocolCodec.encode(ArenaLanMessage.Ping(42L))) is ArenaLanMessage.Ping)
    }
}

