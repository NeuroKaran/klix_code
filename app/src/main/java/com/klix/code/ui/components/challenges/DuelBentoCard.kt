package com.klix.code.ui.components.challenges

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme

/**
 * 1v1 Coding Duel Bento Card displayed on the Home Dashboard below Daily Challenges:
 * - Soft mint-green rounded icon container with crossed swords
 * - "Challenge a Friend" headline with "1v1" pill badge
 * - "Send a live coding duel link" subtitle
 * - Circular `>` arrow key button on the right
 */
@Composable
fun DuelBentoCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()

    val cardBg = if (isDark) Color(0xFF161D2E) else Color(0xFFFFFFFF)
    val iconBoxBg = if (isDark) Color(0xFF133A2E) else Color(0xFFD5F5E3)
    val iconTint = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0C0D14)
    val badgeBg = if (isDark) Color(0xFF232C46) else Color(0xFFE5EEFE)
    val badgeText = if (isDark) Color(0xFF93C5FD) else Color(0xFF3B6FD8)
    val arrowBg = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
    val arrowTint = if (isDark) Color(0xFF0C0D14) else Color.White

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = Color(0x1F0F172A),
                spotColor = Color(0x140F172A)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .clickable {
                feedback.softTap()
                onClick()
            }
            .pressEffect(0.97f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBoxBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_icon_swords),
                contentDescription = "1v1 Coding Duel",
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Duel Arena",
                    style = KlixTypography.cardTitle.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KlixInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "BETA",
                        style = KlixTypography.caption.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = badgeText
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = "Send or Join a Live Duel",
                style = KlixTypography.bodySecondary.copy(fontSize = 12.5.sp),
                color = KlixInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(arrowBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open 1v1 Coding Duel",
                tint = arrowTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

