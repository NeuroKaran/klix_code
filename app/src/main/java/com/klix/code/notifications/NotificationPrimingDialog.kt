package com.klix.code.notifications

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.klix.code.R
import com.klix.code.ui.components.KlixPrimaryPillButton
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.theme.BricolageGrotesque
import com.klix.code.ui.theme.KlixAccentLime
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme

/**
 * In-context pre-permission priming sheet shown only after a user demonstrates
 * streak/gamification intent—never cold on app launch.
 */
@Composable
fun NotificationPrimingDialog(
    streakCount: Int,
    onAllowReminders: () -> Unit,
    onDecline: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    Dialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 42.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(KlixSurfaceSheet)
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(26.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF23293D) else Color(0xFFE2F9C8))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (isDark) KlixAccentLime else Color(0xFF3F6212),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "ANTI-SPAM PROMISE",
                            style = KlixTypography.codePill,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) KlixAccentLime else Color(0xFF3F6212)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (streakCount > 0) {
                        "Protect that $streakCount-day streak?"
                    } else {
                        "Let Klix Bot roast you gently?"
                    },
                    fontFamily = BricolageGrotesque,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    color = KlixInkPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Zero corporate spam. Max 1 witty nudge a day around your coding hours, automatic quiet nights, and an instant 3-day chill button if you're busy.",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isDark) Color(0xFF122923) else Color(0xFFE6F7ED))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF86EFAC) else Color(0xFF14532D),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Auto-pauses if ignored twice. Sleep hours (10:30 PM – 8:30 AM) stay sacred.",
                        style = KlixTypography.caption,
                        color = if (isDark) Color(0xFF86EFAC) else Color(0xFF14532D),
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                KlixPrimaryPillButton(
                    text = "Allow Witty Nudges",
                    onClick = onAllowReminders
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KlixSurfaceBentoGroup)
                        .pressEffect(0.97f)
                        .clickable(onClick = onDecline),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nah, Keep It Silent",
                        style = KlixTypography.bodyPrimary,
                        fontWeight = FontWeight.SemiBold,
                        color = KlixInkSecondary
                    )
                }
            }

            Image(
                painter = painterResource(id = R.drawable.klix_mascot_06_sweating_peek),
                contentDescription = "Klix Bot peeking",
                modifier = Modifier
                    .width(96.dp)
                    .height(82.dp)
            )
        }
    }
}

