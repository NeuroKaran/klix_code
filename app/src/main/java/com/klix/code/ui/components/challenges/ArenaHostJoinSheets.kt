package com.klix.code.ui.components.challenges

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.data.arena.ArenaNetworkStatus
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.DiscoveredArenaRoom
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixTypography

@Composable
fun ArenaHostRoomDialog(
    roomCode: String,
    hostIp: String?,
    tcpPort: Int,
    networkStatus: ArenaNetworkStatus,
    players: List<ArenaPlayer>,
    isDark: Boolean,
    onCopyInfo: (String) -> Unit,
    onShareInvite: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onStopHosting: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val feedback = rememberKlixFeedback()
    val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
    val cardBg = if (isDark) Color(0xFF1F273B) else Color(0xFFF1F5F9)
    val ipDisplay = if (!hostIp.isNullOrBlank() && tcpPort > 0) "$hostIp:$tcpPort" else "Waiting for Hotspot/Wi-Fi IP"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerBg,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WifiTethering,
                    contentDescription = null,
                    tint = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Local Hotspot Host",
                    style = KlixTypography.sheetHeader,
                    color = KlixInkPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. Turn on Mobile Hotspot (or connect all phones to the same Wi-Fi).\n2. Friends tap 'Join Hotspot' in Arena to see your room automatically.",
                    style = KlixTypography.bodySecondary.copy(fontSize = 12.sp),
                    color = KlixInkSecondary
                )

                // Room Code & Direct IP card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCopyInfo(roomCode) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "ROOM CODE",
                                style = KlixTypography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = KlixInkSecondary
                            )
                            Text(
                                text = "#$roomCode",
                                style = KlixTypography.sheetHeader.copy(fontSize = 22.sp),
                                color = KlixInkPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Room Code",
                            tint = KlixInkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!hostIp.isNullOrBlank()) onCopyInfo(ipDisplay) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HOST IP (MANUAL FALLBACK)",
                                style = KlixTypography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = KlixInkSecondary
                            )
                            Text(
                                text = ipDisplay,
                                style = KlixTypography.codePill.copy(fontSize = 13.sp),
                                color = KlixInkPrimary
                            )
                            Text(
                                text = networkStatus.interfaceHint,
                                style = KlixTypography.caption.copy(fontSize = 10.5.sp),
                                color = if (networkStatus.isWifiOrHotspotActive) {
                                    if (isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
                                } else {
                                    if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                }
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Network",
                            tint = KlixInkSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onRefreshNetwork() }
                        )
                    }
                }

                // Shortcut to Hotspot / Wi-Fi settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF232C46) else Color(0xFFE7EEF8))
                        .clickable { openHotspotOrWifiSettings(context) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = KlixInkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Open Hotspot / Wi-Fi Settings",
                        style = KlixTypography.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = KlixInkPrimary
                    )
                }

                // Connected players
                Text(
                    text = "PLAYERS IN LOBBY (${players.size}/8)",
                    style = KlixTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                    color = KlixInkSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    players.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(cardBg)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = p.name,
                                style = KlixTypography.bodyPrimary.copy(fontSize = 13.sp),
                                color = KlixInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = when {
                                    p.isHost -> "Host"
                                    p.isReady -> "Ready"
                                    else -> "Joined"
                                },
                                style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                                color = if (p.isHost || p.isReady) {
                                    if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)
                                } else {
                                    KlixInkSecondary
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onShareInvite,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD5FB66),
                    contentColor = Color(0xFF0C0D14)
                )
            ) {
                Text("Share Info", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onStopHosting) {
                    Text("End Room", color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = KlixInkSecondary)
                }
            }
        }
    )
}

@Composable
fun ArenaJoinHotspotDialog(
    discoveredRooms: List<DiscoveredArenaRoom>,
    isScanning: Boolean,
    isConnecting: Boolean,
    networkStatus: ArenaNetworkStatus,
    errorBanner: String?,
    isDark: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onJoinRoom: (DiscoveredArenaRoom) -> Unit,
    onJoinManual: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val feedback = rememberKlixFeedback()
    val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
    val cardBg = if (isDark) Color(0xFF1F273B) else Color(0xFFF1F5F9)
    var manualInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onStartScan()
        onDispose { onStopScan() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerBg,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFFD5FB66) else Color(0xFF0F172A),
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = "Join Hotspot Arena",
                        style = KlixTypography.sheetHeader,
                        color = KlixInkPrimary
                    )
                }
                if (isScanning || isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Network status strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .clickable { openHotspotOrWifiSettings(context) }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = networkStatus.interfaceHint,
                            style = KlixTypography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                            color = KlixInkPrimary
                        )
                        Text(
                            text = "Connect to the Host's Hotspot or same Wi-Fi • Tap for Settings",
                            style = KlixTypography.caption.copy(fontSize = 10.5.sp),
                            color = KlixInkSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Wi-Fi Settings",
                        tint = KlixInkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                if (!errorBanner.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFF3B181E) else Color(0xFFFEE2E2))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = errorBanner,
                            style = KlixTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                        )
                    }
                }

                Text(
                    text = "NEARBY HOSTED GAMES (${discoveredRooms.size})",
                    style = KlixTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                    color = KlixInkSecondary
                )

                if (discoveredRooms.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Scanning local Hotspot / Wi-Fi...",
                            style = KlixTypography.bodyPrimary.copy(fontSize = 13.sp),
                            color = KlixInkPrimary
                        )
                        Text(
                            text = "Ask your friend to tap 'Host Arena' on the Hotspot device. Their room will pop up right here.",
                            style = KlixTypography.caption.copy(fontSize = 11.5.sp),
                            color = KlixInkSecondary
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        discoveredRooms.forEach { room ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cardBg)
                                    .clickable(enabled = !isConnecting && !room.inMatch) {
                                        onJoinRoom(room)
                                    }
                                    .pressEffect(0.97f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = room.roomName,
                                        style = KlixTypography.cardTitle.copy(fontSize = 14.sp),
                                        color = KlixInkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "#${room.roomCode} • ${room.hostIp} • ${room.playerCount}/${room.maxPlayers} players",
                                        style = KlixTypography.caption.copy(fontSize = 11.sp),
                                        color = KlixInkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (room.inMatch) Color(0xFFE2E8F0)
                                            else Color(0xFFD5FB66)
                                        )
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (room.inMatch) "In Match" else "Join",
                                        style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF0C0D14)
                                    )
                                }
                            }
                        }
                    }
                }

                // Manual Fallback
                Text(
                    text = "MANUAL ROOM CODE OR HOST IP",
                    style = KlixTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                    color = KlixInkSecondary
                )
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = {
                        if (it.length <= 24) {
                            feedback.typeDiff(manualInput, it)
                            manualInput = it
                        }
                    },
                    placeholder = { Text("e.g. K48M or 192.168.43.1", color = KlixInkSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14),
                        unfocusedBorderColor = if (isDark) Color(0xFF2E364F) else Color(0xFFCBD5E1),
                        focusedTextColor = KlixInkPrimary,
                        unfocusedTextColor = KlixInkPrimary,
                        cursorColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoinManual(manualInput) },
                enabled = manualInput.trim().isNotEmpty() && !isConnecting,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD5FB66),
                    contentColor = Color(0xFF0C0D14)
                )
            ) {
                Text(if (isConnecting) "Joining..." else "Connect", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = KlixInkSecondary)
            }
        }
    )
}

@Composable
fun ArenaPlayerNameDialog(
    currentName: String,
    isDark: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
    val feedback = rememberKlixFeedback()
    var nameInput by remember(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerBg,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Your Arena Nickname",
                style = KlixTypography.sheetHeader,
                color = KlixInkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Other players on your Hotspot will see this name on the live scoreboard.",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        if (it.length <= 24) {
                            feedback.typeDiff(nameInput, it)
                            nameInput = it
                        }
                    },
                    placeholder = { Text("Enter nickname", color = KlixInkSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14),
                        unfocusedBorderColor = if (isDark) Color(0xFF2E364F) else Color(0xFFCBD5E1),
                        focusedTextColor = KlixInkPrimary,
                        unfocusedTextColor = KlixInkPrimary,
                        cursorColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(nameInput) },
                enabled = nameInput.trim().isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD5FB66),
                    contentColor = Color(0xFF0C0D14)
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KlixInkSecondary)
            }
        }
    )
}

private fun openHotspotOrWifiSettings(context: android.content.Context) {
    val candidates = listOf(
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_WIFI_SETTINGS)
    )
    for (intent in candidates) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: Throwable) {}
    }
}

