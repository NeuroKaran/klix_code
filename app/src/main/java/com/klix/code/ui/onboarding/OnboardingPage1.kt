package com.klix.code.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingPage1(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "page1Motion")

    // Gentle floating idle animation for mascot (0.dp -> -7.dp)
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascotFloat"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useSideBySide = maxWidth >= 600.dp
        val stageSize = if (useSideBySide) {
            minOf(maxHeight * 0.85f, maxWidth * 0.40f, 280.dp).coerceAtLeast(150.dp)
        } else {
            minOf(maxHeight * 0.44f, 280.dp).coerceAtLeast(170.dp)
        }
        val mascotSize = stageSize * 0.78f

        if (useSideBySide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                OnboardingPage1Copy(
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
                Box(
                    modifier = Modifier.weight(0.9f).fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    OnboardingPage1MascotStage(
                        isDark = isDark,
                        stageSize = stageSize,
                        mascotSize = mascotSize,
                        floatOffset = floatOffset
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                OnboardingPage1Copy(
                    isDark = isDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.weight(0.6f, fill = true))

                OnboardingPage1MascotStage(
                    isDark = isDark,
                    stageSize = stageSize,
                    mascotSize = mascotSize,
                    floatOffset = floatOffset
                )

                Spacer(modifier = Modifier.weight(1f, fill = true))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingPage1Copy(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        FlowRow(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = "Still Carrying ",
                style = OnboardingTypography.HeadlineLarge.copy(
                    color = OnboardingColors.textPrimary(isDark)
                ),
                modifier = Modifier.align(Alignment.CenterVertically)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .clip(CircleShape)
                    .background(OnboardingColors.ObsidianInk)
                    .padding(start = 4.dp, end = 12.dp, top = 3.dp, bottom = 3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(OnboardingColors.LimeAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "</>",
                            fontFamily = OnboardingFonts.JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = OnboardingColors.ObsidianInk
                        )
                    }

                    Text(
                        text = "A Brick?",
                        fontFamily = OnboardingFonts.BricolageGrotesque,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = OnboardingColors.LimeAccent,
                        letterSpacing = (-0.5).sp
                    )
                }
            }
        }

        Text(
            text = "Just To Code?",
            style = OnboardingTypography.HeadlineLarge.copy(
                color = OnboardingColors.textPrimary(isDark)
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Your laptop is still booting. Meanwhile,\nyour pocket already runs real Linux and AI.",
            style = OnboardingTypography.Subtitle.copy(
                color = OnboardingColors.textSecondary(isDark)
            )
        )
    }
}

@Composable
private fun OnboardingPage1MascotStage(
    isDark: Boolean,
    stageSize: androidx.compose.ui.unit.Dp,
    mascotSize: androidx.compose.ui.unit.Dp,
    floatOffset: Float
) {
    Box(
        modifier = Modifier
            .size(stageSize)
            .offset(y = floatOffset.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✦",
            fontSize = 18.sp,
            color = if (isDark) OnboardingColors.LimeAccent else Color(0xFF84CC16),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = stageSize * 0.10f, y = stageSize * 0.14f)
                .size(24.dp)
        )

        Text(
            text = "✦",
            fontSize = 16.sp,
            color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF38BDF8),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -stageSize * 0.11f, y = stageSize * 0.17f)
                .size(24.dp)
        )

        Text(
            text = "✦",
            fontSize = 14.sp,
            color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = stageSize * 0.13f, y = -stageSize * 0.16f)
                .size(24.dp)
        )

        Text(
            text = "✦",
            fontSize = 20.sp,
            color = if (isDark) OnboardingColors.LimeAccent else Color(0xFF84CC16),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = -stageSize * 0.10f, y = -stageSize * 0.13f)
                .size(24.dp)
        )

        Image(
            painter = painterResource(id = R.drawable.mascot_typing),
            contentDescription = "Klix Bot Typing on Laptop",
            modifier = Modifier.size(mascotSize)
        )
    }
}

