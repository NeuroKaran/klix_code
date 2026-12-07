package com.klix.code.ui.components.update

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.R
import com.klix.code.data.update.UpdateInfo
import com.klix.code.ui.theme.AccentError
import com.klix.code.ui.theme.BricolageGrotesque
import com.klix.code.ui.theme.PlusJakartaSans
import com.klix.code.ui.viewmodel.UpdateUIState

private val UpdateTitleInk = Color(0xFF0E1116)
private val UpdateBodyInk = Color(0xFF1A202C)
private val UpdateMutedInk = Color(0xFF5A6B6E)
private val UpdateLimeBadge = Color(0xFFDDFB3A)
private val UpdateButtonBg = Color(0xFF0D1015)
private val UpdateButtonLimeText = Color(0xFFE0FA3B)

@Composable
fun UpdateDialog(
    state: UpdateUIState,
    onOpenInBrowser: (String) -> Unit,
    onDismiss: (postpone: Boolean) -> Unit
) {
    val updateInfo: UpdateInfo? = when (state) {
        is UpdateUIState.Available -> state.updateInfo
        is UpdateUIState.Error -> state.updateInfo
        else -> null
    }

    if (updateInfo == null) return

    val isError = state is UpdateUIState.Error
    val releaseItems = remember(updateInfo.releaseNotes) {
        parseReleaseNoteItems(updateInfo.releaseNotes)
    }

    BackHandler(enabled = !updateInfo.forceUpdate) {
        onDismiss(true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        UpdateMeshBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Version Pill Badge
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.62f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.88f),
                        shape = CircleShape
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(UpdateLimeBadge),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.klix_logo),
                                contentDescription = "Klix Code",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                            )
                        }

                        Text(
                            text = if (updateInfo.latestVersionName.isNotBlank()) {
                                "v${updateInfo.latestVersionName}"
                            } else {
                                "v${updateInfo.latestVersionCode}"
                            },
                            fontSize = 15.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = UpdateTitleInk
                        )

                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = UpdateTitleInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Main Heading
                Text(
                    text = if (updateInfo.forceUpdate) "Mandatory Update" else "New Update Ready",
                    fontSize = 32.sp,
                    fontFamily = BricolageGrotesque,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    color = UpdateTitleInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(34.dp))

                // Glassmorphic What's New Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = Color(0xFF4B7BEC).copy(alpha = 0.14f),
                            spotColor = Color(0xFF4B7BEC).copy(alpha = 0.14f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    Color.White.copy(alpha = 0.46f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(horizontal = 24.dp, vertical = 26.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text(
                            text = "What’s New",
                            fontSize = 19.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = UpdateTitleInk
                        )

                        val itemsToDisplay = if (releaseItems.isNotEmpty()) {
                            releaseItems
                        } else {
                            listOf("Performance improvements & bug fixes")
                        }

                        itemsToDisplay.forEach { item ->
                            ReleaseNoteRow(text = item)
                        }

                        if (isError) {
                            val errState = state as UpdateUIState.Error
                            Text(
                                text = errState.message,
                                fontSize = 13.sp,
                                fontFamily = PlusJakartaSans,
                                color = AccentError,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // Bottom CTA Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val downloadLabel = if (updateInfo.apkSize.isNotBlank()) {
                    "Download • ${updateInfo.apkSize}"
                } else {
                    "Download Update"
                }

                Button(
                    onClick = {
                        val targetUrl = updateInfo.apkUrl.ifBlank { "https://klixcode.vercel.app" }
                        onOpenInBrowser(targetUrl)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.28f),
                            spotColor = Color.Black.copy(alpha = 0.28f)
                        ),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UpdateButtonBg,
                        contentColor = UpdateButtonLimeText
                    )
                ) {
                    Text(
                        text = downloadLabel,
                        fontSize = 17.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = UpdateButtonLimeText
                    )
                }

                if (!updateInfo.forceUpdate) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Remind me later",
                        fontSize = 16.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Medium,
                        color = UpdateMutedInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDismiss(true) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseNoteRow(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val drawableRes = remember(text) { pickReleaseNoteDrawable(text) }
        if (drawableRes != null) {
            Icon(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                tint = UpdateBodyInk,
                modifier = Modifier.size(21.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = UpdateBodyInk,
                modifier = Modifier.size(21.dp)
            )
        }

        Text(
            text = text,
            fontSize = 16.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Normal,
            color = UpdateBodyInk,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun UpdateMeshBackground(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFCFF6EA),
                    Color(0xFFD5EEFC),
                    Color(0xFFC8F3E5)
                )
            )
        )
    ) {
        val w = size.width
        val h = size.height

        // Top-left cool cyan glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFAEE4FF).copy(alpha = 0.65f), Color.Transparent),
                center = Offset(w * 0.12f, h * 0.14f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.12f, h * 0.14f)
        )

        // Top-right bright lime-yellow glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE3FC49).copy(alpha = 0.78f), Color.Transparent),
                center = Offset(w * 0.88f, h * 0.16f),
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = Offset(w * 0.88f, h * 0.16f)
        )

        // Mid-left lime glow behind card
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFDCFA46).copy(alpha = 0.68f), Color.Transparent),
                center = Offset(w * 0.24f, h * 0.36f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.24f, h * 0.36f)
        )

        // Center-right sky blue glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFAFD8FF).copy(alpha = 0.70f), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.46f),
                radius = w * 0.60f
            ),
            radius = w * 0.60f,
            center = Offset(w * 0.85f, h * 0.46f)
        )

        // Lower-right lime glow behind card
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE4FC4E).copy(alpha = 0.62f), Color.Transparent),
                center = Offset(w * 0.72f, h * 0.63f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.72f, h * 0.63f)
        )

        // Bottom-left lime glow behind CTA button
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE1FB4B).copy(alpha = 0.68f), Color.Transparent),
                center = Offset(w * 0.18f, h * 0.84f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.18f, h * 0.84f)
        )
    }
}

internal fun parseReleaseNoteItems(releaseNotes: String): List<String> {
    if (releaseNotes.isBlank()) return emptyList()
    return releaseNotes
        .lineSequence()
        .map { line ->
            line.trim()
                .replace(Regex("^[•\\-*·—–]+\\s*"), "")
                .replace(Regex("^\\d+[.)]\\s+"), "")
                .trim()
        }
        .filter { it.isNotEmpty() }
        .toList()
}

private fun pickReleaseNoteDrawable(text: String): Int? {
    val lower = text.lowercase()
    return when {
        listOf("duel", "arena", "battle", "match", "pvp", "challenge").any { it in lower } ->
            R.drawable.ic_icon_swords
        listOf("ai", "fast", "speed", "perf", "boost", "agent", "model", "quick").any { it in lower } ->
            R.drawable.ic_arena_bolt
        listOf("fix", "sandbox", "bug", "patch", "crash", "stabil", "repair").any { it in lower } ->
            R.drawable.ic_icon_wrench
        listOf("terminal", "shell", "cli", "command").any { it in lower } ->
            R.drawable.ic_icon_terminal_prompt
        else -> null
    }
}
