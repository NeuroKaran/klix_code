package com.klix.code.ui.components.sandbox

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.klix.code.R
import com.klix.code.data.sandbox.SandboxManager
import com.klix.code.data.sandbox.SandboxStatus
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

/**
 * Screen 4: Local Sandbox & Toolchains Dialog
 */
@Composable
fun SandboxSetupDialog(
    sandboxManager: SandboxManager,
    onRunCommandInTerminal: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dialogShape = RoundedCornerShape(26.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp)
                .shadow(elevation = 16.dp, shape = dialogShape)
                .border(1.dp, KlixBorderHairline, dialogShape),
            shape = dialogShape,
            color = KlixSurfaceSheet
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                SandboxConfigurationCard(
                    sandboxManager = sandboxManager,
                    onRunCommandInTerminal = { cmd ->
                        onRunCommandInTerminal(cmd)
                        onDismiss()
                    },
                    onOpenTerminal = {
                        onRunCommandInTerminal("clear")
                        onDismiss()
                    },
                    onClose = onDismiss,
                    isBentoCard = false
                )
            }
        }
    }
}

/**
 * Local Sandbox & Package Installation Card
 * Can be embedded inside Settings (isBentoCard = true) or as a standalone dialog content (isBentoCard = false).
 */
@Composable
fun SandboxConfigurationCard(
    sandboxManager: SandboxManager,
    onRunCommandInTerminal: (String) -> Unit,
    onOpenTerminal: () -> Unit = { onRunCommandInTerminal("clear") },
    onClose: (() -> Unit)? = null,
    isBentoCard: Boolean = true,
    modifier: Modifier = Modifier
) {
    val status by sandboxManager.status.collectAsState()
    val statusMsg by sandboxManager.statusMessage.collectAsState()
    val progress by sandboxManager.progress.collectAsState()
    val installedTools by sandboxManager.installedTools.collectAsState()
    val installingTools by sandboxManager.installingTools.collectAsState()
    val isInstallingAll by sandboxManager.isInstallingAll.collectAsState()
    val installAllProgress by sandboxManager.installAllProgress.collectAsState()
    val installAllMessage by sandboxManager.installAllMessage.collectAsState()
    val activeDownload by sandboxManager.activeDownload.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(status) {
        sandboxManager.refreshInstalledTools()
    }

    val content = @Composable {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBentoCard) "Local Sandbox & Packages" else "Local Sandbox",
                        style = if (isBentoCard) KlixTypography.sectionHeader else KlixTypography.screenTitle,
                        color = KlixInkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isBentoCard) "On-device Bionic 16 KB environment" else "Your local on-device environment",
                        style = KlixTypography.bodySecondary,
                        color = KlixInkSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Badge: [Official Alpine Linux Logo] Ready / Setup
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(KlixSurfaceCardItem)
                            .border(1.dp, KlixBorderHairline, RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo_alpine),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (status == SandboxStatus.READY) "Ready" else "Setup",
                                style = KlixTypography.codePill,
                                fontWeight = FontWeight.Bold,
                                color = if (status == SandboxStatus.READY) (if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)) else Color(0xFFEAB308)
                            )
                        }
                    }

                    if (onClose != null) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = KlixInkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 2. Hero Status Card (RoundedCornerShape(24.dp))
            val heroGradient = if (isDark) {
                Brush.linearGradient(listOf(Color(0xFF151932), Color(0xFF231C3D)))
            } else {
                Brush.linearGradient(listOf(Color(0xFFD8EEFE), Color(0xFFE2F9EE)))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(heroGradient)
                    .border(1.dp, if (isDark) Color(0xFF2E364F) else KlixBorderHairline, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mascot_running_terminal),
                        contentDescription = "Klix Bot Running with Terminal",
                        modifier = Modifier.size(86.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (status == SandboxStatus.READY) "Python 3 Runtime Active" else "Python 3 Runtime Setup",
                            style = KlixTypography.sheetHeader,
                            color = KlixInkPrimary
                        )
                        Text(
                            text = "Python 3 built-in • Node & C++ on-demand",
                            style = KlixTypography.bodySecondary,
                            color = KlixInkSecondary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Pill button: ⤓ Install RootFS / ↻ Reinstall RootFS
                        val isReinstall = SandboxSetupUiHelper.isReinstall(status)
                        val actionLabel = SandboxSetupUiHelper.getActionLabel(status)
                        val actionIcon = SandboxSetupUiHelper.getActionIcon(status)
                        val isInstalling = isInstallingAll || status == SandboxStatus.DOWNLOADING || status == SandboxStatus.EXTRACTING
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(KlixSurfaceCardItem)
                                .border(1.dp, KlixBorderHairline, RoundedCornerShape(20.dp))
                                .clickable(enabled = !isInstalling) {
                                    scope.launch { sandboxManager.installSandbox() }
                                }
                                .pressEffect(if (isInstalling) 1f else 0.92f)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = actionIcon,
                                    contentDescription = actionLabel,
                                    tint = if (isInstalling) KlixInkSecondary else KlixInkPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = actionLabel,
                                    style = KlixTypography.codePill,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isInstalling) KlixInkSecondary else KlixInkPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Progress if downloading RootFS, running Download All, or downloading an on-demand toolchain
            if (activeDownload != null && !isInstallingAll) {
                ActiveDownloadBentoCard(
                    downloadState = activeDownload,
                    visible = true,
                    onCancel = { sandboxManager.cancelActiveDownload() },
                    onDismiss = { sandboxManager.dismissDownloadBanner() }
                )
            } else if (isInstallingAll || status == SandboxStatus.DOWNLOADING || status == SandboxStatus.EXTRACTING) {
                val activeProgress = if (isInstallingAll) installAllProgress else progress
                val activeMessage = if (isInstallingAll) {
                    installAllMessage ?: "Downloading all components..."
                } else {
                    statusMsg
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { activeProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFFD5FB66),
                        trackColor = if (isDark) Color(0xFF1E2638) else Color(0xFFE2E8F0)
                    )
                    Text(
                        text = "$activeMessage (${(activeProgress * 100).toInt()}%)",
                        style = KlixTypography.bodySecondary,
                        color = KlixInkSecondary,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            // 3. Toolchains (2x2 Bento Grid: Python 3 & Dash built-in; Node.js & C/C++ on-demand)
            Text(
                text = "Runtimes & On-Demand Toolchains",
                style = KlixTypography.sectionHeader,
                color = KlixInkPrimary
            )

            val isNodeInstalled = installedTools["nodejs"] == true
            val isPythonInstalled = installedTools["python3"] == true
            val isDashInstalled = installedTools["dash"] == true
            val isCppInstalled = installedTools["c/c++"] == true

            fun handleToolClick(toolId: String, verifyCmd: String, isInstalled: Boolean) {
                if (isInstallingAll) {
                    Toast.makeText(context, "Download All is currently in progress", Toast.LENGTH_SHORT).show()
                    return
                }
                if (sandboxManager.isOnDemandToolchain(toolId) && (!isInstalled || installingTools.contains(toolId))) {
                    sandboxManager.launchInstallToolchain(toolId) { result ->
                        result.onSuccess {
                            Toast.makeText(context, "${sandboxManager.getOnDemandSpec(toolId)?.displayName ?: toolId} ready!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Download failed", Toast.LENGTH_LONG).show()
                        }
                    }
                    return
                }
                if (status != SandboxStatus.READY) {
                    scope.launch { sandboxManager.installSandbox() }
                    return
                }
                if (sandboxManager.isOnDemandToolchain(toolId) && isInstalled) {
                    // Reinstall on-demand toolchain if tapped while already installed
                    sandboxManager.launchInstallToolchain(toolId) { result ->
                        result.onSuccess {
                            Toast.makeText(context, "${sandboxManager.getOnDemandSpec(toolId)?.displayName ?: toolId} updated!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Reinstall failed", Toast.LENGTH_LONG).show()
                        }
                    }
                    return
                }
                onRunCommandInTerminal(verifyCmd)
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolchainCard(
                        name = "Python 3",
                        logoRes = R.drawable.ic_logo_python,
                        isInstalled = isPythonInstalled,
                        isInstalling = installingTools.contains("python3"),
                        subtitle = "Built-in • Bundled",
                        onClick = {
                            handleToolClick(
                                toolId = "python3",
                                verifyCmd = "python3 --version",
                                isInstalled = isPythonInstalled
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ToolchainCard(
                        name = "Dash Shell",
                        logoRes = R.drawable.ic_icon_terminal_prompt,
                        isInstalled = isDashInstalled,
                        isInstalling = installingTools.contains("dash"),
                        subtitle = "Built-in • POSIX sh",
                        onClick = {
                            handleToolClick(
                                toolId = "dash",
                                verifyCmd = "echo \$0 && pwd",
                                isInstalled = isDashInstalled
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolchainCard(
                        name = "Node.js",
                        logoRes = R.drawable.ic_logo_nodejs,
                        isInstalled = isNodeInstalled,
                        isInstalling = installingTools.contains("nodejs"),
                        subtitle = if (isNodeInstalled) "On-Demand • Ready" else "On-Demand • 30.5 MB",
                        onClick = {
                            handleToolClick(
                                toolId = "nodejs",
                                verifyCmd = "node --version",
                                isInstalled = isNodeInstalled
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ToolchainCard(
                        name = "C/C++",
                        logoRes = R.drawable.ic_logo_cpp,
                        isInstalled = isCppInstalled,
                        isInstalling = installingTools.contains("c/c++"),
                        subtitle = if (isCppInstalled) "On-Demand • Ready" else "On-Demand • 71.2 MB",
                        onClick = {
                            handleToolClick(
                                toolId = "c/c++",
                                verifyCmd = "clang --version",
                                isInstalled = isCppInstalled
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Install Different Tools Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KlixSurfaceCardItem)
                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Run Toolchain Diagnostics",
                            style = KlixTypography.cardTitle,
                            color = KlixInkPrimary
                        )
                        Text(
                            text = "Run in Linux terminal to verify Bionic compilers & runtimes:",
                            style = KlixTypography.bodySecondary,
                            color = KlixInkSecondary
                        )
                    }

                    val commandText = buildList {
                        add("python3 --version")
                        if (isNodeInstalled) add("node --version")
                        if (isCppInstalled) add("clang --version")
                    }.joinToString(" && ")

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF0C0D14) else Color(0xFFF1F5F9))
                            .border(1.dp, KlixBorderHairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KlixInkSecondary
                                )
                                Text(
                                    text = commandText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFFD5FB66) else Color(0xFF0D9488)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Copy Button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(KlixSurfaceCardItem)
                                        .border(1.dp, KlixBorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            clipboardManager.setText(AnnotatedString(commandText))
                                            Toast.makeText(context, "Copied: $commandText", Toast.LENGTH_SHORT).show()
                                        }
                                        .pressEffect(0.92f)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Command",
                                            tint = KlixInkPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Copy",
                                            style = KlixTypography.codePill,
                                            fontWeight = FontWeight.SemiBold,
                                            color = KlixInkPrimary
                                        )
                                    }
                                }

                                // Run in Terminal button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(KlixSurfaceCardItem)
                                        .border(1.dp, KlixBorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (status != SandboxStatus.READY) {
                                                Toast.makeText(context, "Please install Sandbox RootFS first", Toast.LENGTH_SHORT).show()
                                            } else {
                                                onRunCommandInTerminal(commandText)
                                            }
                                        }
                                        .pressEffect(0.92f)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_icon_terminal_prompt),
                                            contentDescription = "Run in Terminal",
                                            tint = KlixInkPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Run",
                                            style = KlixTypography.codePill,
                                            fontWeight = FontWeight.SemiBold,
                                            color = KlixInkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Helper note
                    Text(
                        text = "Python 3 ships built-in. Node.js (30.5 MB) and C/C++ (71.2 MB) download on-demand.",
                        style = KlixTypography.bodySecondary,
                        color = KlixInkSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 5. Primary CTA: Download All (Python base + all on-demand toolchains)
            val allToolsInstalled = isNodeInstalled && isPythonInstalled && isDashInstalled && isCppInstalled
            val everythingReady = status == SandboxStatus.READY && allToolsInstalled
            val isRootFsBusy = status == SandboxStatus.DOWNLOADING || status == SandboxStatus.EXTRACTING

            val ctaContainerColor = when {
                everythingReady -> if (isDark) Color(0xFF16302B) else Color(0xFFDCFCE7)
                isInstallingAll || isRootFsBusy -> Color(0xFFD5FB66).copy(alpha = 0.55f)
                else -> Color(0xFFD5FB66)
            }
            val ctaContentColor = when {
                everythingReady -> if (isDark) Color(0xFFD5FB66) else Color(0xFF15803D)
                else -> Color(0xFF0C0D14)
            }
            val ctaBorderColor = when {
                everythingReady -> if (isDark) Color(0xFFD5FB66).copy(alpha = 0.35f) else Color(0xFF16A34A).copy(alpha = 0.35f)
                else -> if (isDark) Color.Transparent else Color(0xFF84CC16).copy(alpha = 0.45f)
            }

            Button(
                onClick = {
                    if (everythingReady) {
                        Toast.makeText(context, "RootFS and all toolchains are already installed", Toast.LENGTH_SHORT).show()
                    } else {
                        sandboxManager.launchInstallAll { result ->
                            result.onSuccess {
                                Toast.makeText(context, "All sandbox components installed!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Download All failed", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                enabled = !isInstallingAll && !isRootFsBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ctaContainerColor,
                    contentColor = ctaContentColor,
                    disabledContainerColor = ctaContainerColor,
                    disabledContentColor = ctaContentColor.copy(alpha = 0.85f)
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .border(1.dp, ctaBorderColor, CircleShape)
                    .pressEffect(if (isInstallingAll || isRootFsBusy) 1f else 0.96f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    when {
                        isInstallingAll || isRootFsBusy -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp,
                                color = ctaContentColor
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Downloading Everything...",
                                style = KlixTypography.bodyPrimary,
                                fontWeight = FontWeight.Bold,
                                color = ctaContentColor
                            )
                        }
                        everythingReady -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = ctaContentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Everything Installed",
                                style = KlixTypography.bodyPrimary,
                                fontWeight = FontWeight.Bold,
                                color = ctaContentColor
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0C0D14)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = Color(0xFFD5FB66),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Download All",
                                style = KlixTypography.bodyPrimary,
                                fontWeight = FontWeight.Bold,
                                color = ctaContentColor
                            )
                        }
                    }
                }
            }
        }
    }

    if (isBentoCard) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(KlixSurfaceBentoGroup)
                .border(1.dp, KlixBorderHairline, RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            content()
        }
    } else {
        content()
    }
}

@Composable
fun ToolchainCard(
    name: String,
    logoRes: Int,
    isInstalled: Boolean,
    isInstalling: Boolean = false,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val actionLabel = SandboxSetupUiHelper.getToolActionLabel(isInstalled, isInstalling)
    val actionIcon = SandboxSetupUiHelper.getToolActionIcon(isInstalled)

    val activeColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF15803D)
    val inactiveColor = KlixInkSecondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(KlixSurfaceCardItem)
            .border(
                1.dp,
                if (isInstalled) activeColor.copy(alpha = 0.35f) else KlixBorderHairline,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .pressEffect(0.95f)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = name,
                        style = KlixTypography.cardTitle,
                        color = KlixInkPrimary
                    )
                }

                if (isInstalled) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(activeColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✓",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeColor
                        )
                    }
                }
            }

            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = KlixTypography.bodySecondary,
                    fontSize = 11.sp,
                    color = KlixInkSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = actionLabel,
                    modifier = Modifier.size(13.dp),
                    tint = if (isInstalled) activeColor else inactiveColor
                )
                Text(
                    text = actionLabel,
                    style = KlixTypography.bodySecondary,
                    fontWeight = if (isInstalled) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isInstalled) activeColor else inactiveColor
                )
            }
        }
    }
}

internal object SandboxSetupUiHelper {
    fun isReinstall(status: SandboxStatus): Boolean =
        status == SandboxStatus.READY

    fun getActionLabel(status: SandboxStatus): String =
        if (isReinstall(status)) "Reinstall RootFS" else "Install RootFS"

    fun getActionIcon(status: SandboxStatus): ImageVector =
        if (isReinstall(status)) Icons.Default.Refresh else Icons.Default.Download

    fun getToolActionLabel(isInstalled: Boolean, isInstalling: Boolean = false): String = when {
        isInstalling -> "Installing..."
        isInstalled -> "Reinstall"
        else -> "Tap to Install"
    }

    fun getToolActionIcon(isInstalled: Boolean): ImageVector =
        if (isInstalled) Icons.Default.Refresh else Icons.Default.Download
}
