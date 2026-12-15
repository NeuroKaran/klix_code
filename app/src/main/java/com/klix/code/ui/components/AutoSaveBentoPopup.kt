package com.klix.code.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.R
import com.klix.code.data.model.EditorTab
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.BricolageGrotesque
import com.klix.code.ui.theme.KlixAccentLime
import com.klix.code.ui.theme.KlixBorderActiveLime
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme
import com.klix.code.ui.theme.PlusJakartaSans

data class AutoSavePopupEvent(
    val files: List<EditorTab>,
    val id: Long = System.nanoTime()
)

/**
 * Non-blocking Soft-Tonal Bento popup shown when the user leaves a coding session
 * with unsaved edits. Automatically confirms their work is saved and ready to resume later.
 */
@Composable
fun AutoSaveBentoPopup(
    event: AutoSavePopupEvent?,
    onDismiss: () -> Unit,
    onResumeFile: ((EditorTab) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()

    AnimatedVisibility(
        visible = event != null && event.files.isNotEmpty(),
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = tween(280, easing = FastOutSlowInEasing)
        ) + fadeIn(tween(240)) + scaleIn(
            initialScale = 0.95f,
            animationSpec = tween(280, easing = FastOutSlowInEasing)
        ),
        exit = slideOutVertically(
            targetOffsetY = { -it / 2 },
            animationSpec = tween(200)
        ) + fadeOut(tween(180)),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (event != null && event.files.isNotEmpty()) {
            val primaryFile = event.files.first()
            val cardShape = RoundedCornerShape(24.dp)
            val iconTileBg = if (isDark) Color(0xFF1F3322) else Color(0xFFE2F9C8)
            val iconTint = if (isDark) KlixAccentLime else Color(0xFF3F6212)

            val logoRes = when (primaryFile.extension.lowercase()) {
                "py" -> R.drawable.ic_logo_python
                "kt", "kts", "java" -> R.drawable.ic_logo_kotlin
                "ts", "tsx" -> R.drawable.ic_logo_typescript
                "js", "jsx", "mjs", "html", "css" -> R.drawable.ic_logo_nodejs
                "cpp", "c", "h", "hpp" -> R.drawable.ic_logo_cpp
                "sh", "bash" -> R.drawable.ic_logo_alpine
                else -> null
            }

            val fileSummaryLabel = if (event.files.size == 1) {
                primaryFile.name
            } else {
                "${primaryFile.name} +${event.files.size - 1} more"
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                ) {
                    // Signature peeking Klix Bot mascot gripping the top-right edge
                    Image(
                        painter = painterResource(id = R.drawable.mascot_peeking),
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 28.dp)
                            .offset(y = (-24).dp)
                            .size(width = 76.dp, height = 42.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 18.dp,
                                shape = cardShape,
                                ambientColor = Color.Black.copy(alpha = 0.20f),
                                spotColor = Color.Black.copy(alpha = 0.18f)
                            )
                            .clip(cardShape)
                            .background(KlixSurfaceSheet)
                            .border(1.dp, KlixBorderHairline, cardShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top Row: Saved Icon Tile + Copy + Dismiss Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(iconTileBg)
                                    .border(
                                        width = 1.dp,
                                        color = KlixBorderActiveLime.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_icon_shield_check),
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Progress Auto-Saved",
                                    fontFamily = BricolageGrotesque,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    letterSpacing = (-0.3).sp,
                                    color = KlixInkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Your work is safely stored—pick up right where you left off anytime.",
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = KlixInkSecondary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(KlixSurfaceBentoGroup)
                                    .clickable {
                                        feedback.sheetClose()
                                        onDismiss()
                                    }
                                    .pressEffect(0.92f),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = KlixInkSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        // Nested Soft-Tonal Bento Group: File Tile + Quick Resume CTA
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(KlixSurfaceBentoGroup)
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KlixSurfaceCardItem)
                                    .border(0.5.dp, KlixBorderHairline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (logoRes != null) {
                                    Image(
                                        painter = painterResource(id = logoRes),
                                        contentDescription = primaryFile.name,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Code,
                                        contentDescription = null,
                                        tint = KlixInkSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }

                                Text(
                                    text = fileSummaryLabel,
                                    style = KlixTypography.codePill,
                                    fontWeight = FontWeight.Bold,
                                    color = KlixInkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(KlixAccentLime)
                                    )
                                    Text(
                                        text = "Saved",
                                        style = KlixTypography.caption.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isDark) KlixAccentLime else Color(0xFF4D7C0F)
                                    )
                                }
                            }

                            if (onResumeFile != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KlixAccentLime)
                                        .clickable {
                                            feedback.softTap()
                                            onResumeFile(primaryFile)
                                        }
                                        .pressEffect(0.95f)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Resume",
                                        fontFamily = PlusJakartaSans,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0C0D14)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

