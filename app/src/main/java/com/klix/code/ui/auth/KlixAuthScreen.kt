package com.klix.code.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clerk.api.sso.OAuthProvider
import com.klix.code.R
import com.klix.code.data.auth.AuthCapabilities
import com.klix.code.ui.components.KlixPrimaryPillButton
import com.klix.code.ui.feedback.KlixFeedbackEvent
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.onboarding.OnboardingColors
import com.klix.code.ui.onboarding.OnboardingFonts
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixTypography
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Custom Clerk authentication screen built to Klix Code's Soft-Tonal Bento design system:
 * - Sky-mint gradient & drifting clouds with floating tech sticker badges
 * - Peeking Klix Bot mascot overlapping the elevated rounded auth card
 * - Capability-driven Google & GitHub OAuth actions + Guest mode bypass
 */
@Composable
fun KlixAuthScreen(
    isDark: Boolean,
    uiState: KlixAuthUiState,
    onContinueWithGoogle: () -> Unit,
    onContinueWithGithub: () -> Unit,
    onSubmitMissingFields: (firstName: String?, lastName: String?, username: String?, legalAccepted: Boolean?) -> Unit,
    onBackToWelcome: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = rememberKlixFeedback()
    val infiniteTransition = rememberInfiniteTransition(label = "authSkyMotion")

    val chainPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(11500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logoChainPhase"
    )
    val cloudBreath by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(4800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloudBreath"
    )
    val mascotBob by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascotBob"
    )

    val denseAuthGradient = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0F2D5C),
                    Color(0xFF114B47),
                    Color(0xFF1C1F2E),
                    Color(0xFF09080D)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF38BDF8),
                    Color(0xFF4ADEB7),
                    Color(0xFFC5F2CE),
                    Color(0xFFFAF4E4)
                )
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(denseAuthGradient)
    ) {
        val useSideBySide = maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 480.dp
        val stageHeight = (maxHeight * 0.42f).coerceIn(210.dp, 330.dp)

        // Billowing white cumulus clouds emerging from left and right side bezels
        DreamyCloudBackdrop(isDark = isDark, breathOffsetDp = cloudBreath)

        if (useSideBySide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 8.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                AuthSkyStage(
                    isDark = isDark,
                    chainPhase = chainPhase,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    AuthBentoCardSection(
                        isDark = isDark,
                        uiState = uiState,
                        isCompactHeight = isCompactHeight,
                        onContinueWithGoogle = {
                            feedback.softTap()
                            onContinueWithGoogle()
                        },
                        onContinueWithGithub = {
                            feedback.softTap()
                            onContinueWithGithub()
                        },
                        onSubmitMissingFields = { first, last, username, legal ->
                            feedback.softTap()
                            onSubmitMissingFields(first, last, username, legal)
                        },
                        onBackToWelcome = {
                            feedback.sheetClose()
                            onBackToWelcome()
                        },
                        onDismissError = onDismissError,
                        modifier = Modifier
                            .widthIn(max = 440.dp)
                            .fillMaxWidth()
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthSkyStage(
                    isDark = isDark,
                    chainPhase = chainPhase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(stageHeight)
                )

                AuthBentoCardSection(
                    isDark = isDark,
                    uiState = uiState,
                    isCompactHeight = isCompactHeight,
                    onContinueWithGoogle = {
                        feedback.softTap()
                        onContinueWithGoogle()
                    },
                    onContinueWithGithub = {
                        feedback.softTap()
                        onContinueWithGithub()
                    },
                    onSubmitMissingFields = { first, last, username, legal ->
                        feedback.softTap()
                        onSubmitMissingFields(first, last, username, legal)
                    },
                    onBackToWelcome = {
                        feedback.sheetClose()
                        onBackToWelcome()
                    },
                    onDismissError = onDismissError,
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AuthSkyStage(
    isDark: Boolean,
    chainPhase: Float,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val stageWidthPx = with(density) { maxWidth.toPx() }
        val stageHeightPx = with(density) { maxHeight.toPx() }

        val badgeSize = if (min(maxWidth.value, maxHeight.value) < 260f) 44.dp else 56.dp
        val badgePx = with(density) { badgeSize.toPx() }
        val iconSize = if (badgeSize < 50.dp) 30.dp else 38.dp
        val stickerBg = if (isDark) Color(0xFF1F273B) else Color.White
        val adaptiveInk = if (isDark) Color.White else OnboardingColors.ObsidianInk

        val logos = remember(isDark) {
            listOf(
                ChainLogoItem("Claude", R.drawable.ic_logo_claude, Color.Unspecified),
                ChainLogoItem("Codex", R.drawable.ic_logo_openai, Color.Unspecified),
                ChainLogoItem("GitHub", R.drawable.ic_logo_github, adaptiveInk),
                ChainLogoItem("Gemini", R.drawable.ic_logo_gemini, Color.Unspecified),
                ChainLogoItem("OpenRouter", R.drawable.ic_logo_openrouter, Color.Unspecified),
                ChainLogoItem("Cursor", R.drawable.ic_logo_cursor, adaptiveInk),
                ChainLogoItem("Git", R.drawable.ic_logo_git, Color.Unspecified),
                ChainLogoItem("Python", R.drawable.ic_logo_python, Color.Unspecified),
                ChainLogoItem("Kotlin", R.drawable.ic_logo_kotlin, Color.Unspecified),
                ChainLogoItem("Docker", R.drawable.ic_logo_docker, Color.Unspecified)
            )
        }

        val centerX = stageWidthPx * 0.5f
        val centerY = stageHeightPx * 0.47f
        val chainTrack = remember(stageWidthPx, stageHeightPx, badgePx) {
            buildArcLengthChainTrack(
                centerX = centerX,
                centerY = centerY,
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                badgePx = badgePx
            )
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = 0,
                        y = (centerY - stageHeightPx * 0.5f).roundToInt()
                    )
                }
                .align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "klix code",
                    fontFamily = OnboardingFonts.BricolageGrotesque,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 27.sp,
                    letterSpacing = (-0.8).sp,
                    color = if (isDark) Color.White else OnboardingColors.ObsidianInk
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(OnboardingColors.LimeAccent)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "YOUR POCKET IDE",
                        fontFamily = OnboardingFonts.JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        color = OnboardingColors.ObsidianInk
                    )
                }
            }
        }

        val arcSpacing = chainTrack.circumference / logos.size.toFloat()
        val totalChainArc = (logos.size - 1) * arcSpacing
        val headDist = chainPhase * (chainTrack.totalLength + totalChainArc)

        logos.forEachIndexed { index, item ->
            val dist = headDist - index * arcSpacing
            if (dist in 0f..chainTrack.totalLength) {
                val pose = chainTrack.evaluateAtDistance(dist)
                val fadeRange = badgePx * 0.8f
                val edgeAlpha = when {
                    dist < fadeRange -> (dist / fadeRange).coerceIn(0f, 1f)
                    dist > chainTrack.totalLength - fadeRange ->
                        ((chainTrack.totalLength - dist) / fadeRange).coerceIn(0f, 1f)
                    else -> 1f
                }

                AuthStickerBadge(
                    size = badgeSize,
                    rotation = pose.rotationDegrees,
                    backgroundColor = stickerBg,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (pose.position.x - badgePx / 2f).roundToInt(),
                                y = (pose.position.y - badgePx / 2f).roundToInt()
                            )
                        }
                        .graphicsLayer { alpha = edgeAlpha }
                ) {
                    Icon(
                        painter = painterResource(id = item.iconRes),
                        contentDescription = item.label,
                        tint = item.tint,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthBentoCardSection(
    isDark: Boolean,
    uiState: KlixAuthUiState,
    isCompactHeight: Boolean,
    onContinueWithGoogle: () -> Unit,
    onContinueWithGithub: () -> Unit,
    onSubmitMissingFields: (firstName: String?, lastName: String?, username: String?, legalAccepted: Boolean?) -> Unit,
    onBackToWelcome: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mascotTopPadding = if (isCompactHeight) 42.dp else 58.dp
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .padding(top = mascotTopPadding)
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = Color(0x220F172A),
                    spotColor = Color(0x1E0F172A)
                )
                .clip(RoundedCornerShape(30.dp))
                .background(KlixSurfaceSheet)
                .border(1.dp, KlixBorderHairline, RoundedCornerShape(30.dp))
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = if (isCompactHeight) 26.dp else 34.dp,
                    bottom = if (isCompactHeight) 18.dp else 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Your code. Your pocket.",
                style = KlixTypography.displayHero.copy(
                    fontSize = if (isCompactHeight) 23.sp else 28.sp,
                    lineHeight = if (isCompactHeight) 28.sp else 34.sp,
                    letterSpacing = (-0.8).sp
                ),
                color = KlixInkPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 18.dp))

            AnimatedVisibility(visible = uiState.errorMessage != null) {
                uiState.errorMessage?.let { msg ->
                    AuthErrorBanner(
                        message = msg,
                        isDark = isDark,
                        onDismiss = onDismissError,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }
            }

            AnimatedContent(
                targetState = uiState.step,
                transitionSpec = {
                    fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(160, easing = FastOutLinearInEasing))
                },
                label = "authCardStep"
            ) { step ->
                when (step) {
                    KlixAuthStep.Initializing -> {
                        AuthInitializingContent(
                            initFailedOffline = uiState.initFailedOffline
                        )
                    }
                    is KlixAuthStep.WelcomeChoices -> {
                        AuthWelcomeContent(
                            capabilities = step.capabilities,
                            loadingProvider = null,
                            isDark = isDark,
                            onContinueWithGoogle = onContinueWithGoogle,
                            onContinueWithGithub = onContinueWithGithub
                        )
                    }
                    is KlixAuthStep.Authenticating -> {
                        AuthWelcomeContent(
                            capabilities = uiState.capabilities,
                            loadingProvider = step.provider,
                            isDark = isDark,
                            onContinueWithGoogle = {},
                            onContinueWithGithub = {}
                        )
                    }
                    is KlixAuthStep.MissingSignUpFields -> {
                        AuthMissingFieldsContent(
                            missingFields = step.missingFields,
                            isDark = isDark,
                            onSubmit = onSubmitMissingFields,
                            onBack = onBackToWelcome
                        )
                    }
                    is KlixAuthStep.NeedsSignInFollowUp -> {
                        AuthFollowUpNoticeContent(
                            title = "Verification Required",
                            body = "Your sign-in returned status ${step.status}. Please retry with Google or GitHub.",
                            onBack = onBackToWelcome
                        )
                    }
                    is KlixAuthStep.PendingSessionTasks -> {
                        AuthFollowUpNoticeContent(
                            title = "Session Setup Needed",
                            body = "Clerk requires completing: ${step.taskKeys.joinToString(", ")}. Please finish on the web portal and try again.",
                            onBack = onBackToWelcome
                        )
                    }
                    is KlixAuthStep.Authenticated -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = OnboardingColors.LimeAccent
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Signing in as ${step.user.displayName}...",
                                style = KlixTypography.bodyPrimary,
                                color = KlixInkPrimary
                            )
                        }
                    }
                }
            }
        }

        // Peeking Klix Bot Mascot anchored over top card seam
        Image(
            painter = painterResource(id = R.drawable.mascot_peeking),
            contentDescription = "Klix Bot Mascot",
            modifier = Modifier
                .size(
                    width = if (isCompactHeight) 118.dp else 148.dp,
                    height = if (isCompactHeight) 66.dp else 84.dp
                )
                .offset(y = if (isCompactHeight) (-14).dp else (-20).dp)
        )
    }
}

@Composable
private fun AuthWelcomeContent(
    capabilities: AuthCapabilities,
    loadingProvider: OAuthProvider?,
    isDark: Boolean,
    onContinueWithGoogle: () -> Unit,
    onContinueWithGithub: () -> Unit
) {
    val isBusy = loadingProvider != null

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (capabilities.googleEnabled) {
            AuthProviderPillButton(
                label = "Continue with Google",
                iconRes = R.drawable.ic_logo_google,
                backgroundColor = OnboardingColors.LimeAccent,
                contentColor = OnboardingColors.ObsidianInk,
                borderColor = null,
                tintIcon = null,
                isLoading = loadingProvider == OAuthProvider.GOOGLE,
                enabled = !isBusy,
                onClick = onContinueWithGoogle
            )
        }

        if (capabilities.githubEnabled) {
            AuthProviderPillButton(
                label = "Continue with GitHub",
                iconRes = R.drawable.ic_logo_github,
                backgroundColor = if (isDark) KlixSurfaceCardItem else Color.White,
                contentColor = KlixInkPrimary,
                borderColor = if (isDark) KlixBorderHairline else Color(0xFFE2E8F0),
                tintIcon = if (isDark) Color.White else OnboardingColors.ObsidianInk,
                isLoading = loadingProvider == OAuthProvider.GITHUB,
                enabled = !isBusy,
                onClick = onContinueWithGithub
            )
        }

        if (!capabilities.googleEnabled && !capabilities.githubEnabled) {
            Text(
                text = "Social OAuth providers are currently disabled for this Clerk instance.",
                style = KlixTypography.bodySecondary,
                color = KlixInkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun AuthInitializingContent(
    initFailedOffline: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (initFailedOffline) {
            Text(
                text = "Unable to connect to Clerk right now. Please check your internet connection.",
                style = KlixTypography.bodySecondary,
                color = KlixInkSecondary,
                textAlign = TextAlign.Center
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = OnboardingColors.LimeAccent
                )
                Text(
                    text = "Connecting to Clerk...",
                    style = KlixTypography.bodyPrimary,
                    color = KlixInkSecondary
                )
            }
        }
    }
}

@Composable
private fun AuthMissingFieldsContent(
    missingFields: List<String>,
    isDark: Boolean,
    onSubmit: (firstName: String?, lastName: String?, username: String?, legalAccepted: Boolean?) -> Unit,
    onBack: () -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var legalAccepted by remember { mutableStateOf(false) }

    val needsFirst = missingFields.contains("first_name")
    val needsLast = missingFields.contains("last_name")
    val needsUsername = missingFields.contains("username")
    val needsLegal = missingFields.contains("legal_accepted")

    val canSubmit = (!needsFirst || firstName.isNotBlank()) &&
        (!needsLast || lastName.isNotBlank()) &&
        (!needsUsername || username.isNotBlank()) &&
        (!needsLegal || legalAccepted)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Finish setting up your account",
            style = KlixTypography.bodySecondary,
            color = KlixInkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        if (needsFirst) {
            AuthTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = "First name",
                isDark = isDark
            )
        }
        if (needsLast) {
            AuthTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = "Last name",
                isDark = isDark
            )
        }
        if (needsUsername) {
            AuthTextField(
                value = username,
                onValueChange = { username = it },
                label = "Username",
                isDark = isDark
            )
        }
        if (needsLegal) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { legalAccepted = !legalAccepted }
            ) {
                Checkbox(
                    checked = legalAccepted,
                    onCheckedChange = { legalAccepted = it },
                    colors = CheckboxDefaults.colors(checkedColor = OnboardingColors.ObsidianInk)
                )
                Text(
                    text = "I accept the Terms of Service & Privacy Policy",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        KlixPrimaryPillButton(
            text = "Complete Sign Up",
            onClick = {
                if (canSubmit) {
                    onSubmit(
                        firstName.takeIf { needsFirst },
                        lastName.takeIf { needsLast },
                        username.takeIf { needsUsername },
                        true.takeIf { needsLegal }
                    )
                }
            },
            feedbackEvent = KlixFeedbackEvent.SOFT_TAP,
            modifier = Modifier.fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Back",
                style = KlixTypography.bodySecondary.copy(fontWeight = FontWeight.SemiBold),
                color = KlixInkSecondary
            )
        }
    }
}

@Composable
private fun AuthFollowUpNoticeContent(
    title: String,
    body: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = KlixTypography.cardTitle,
            color = KlixInkPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = KlixTypography.bodySecondary,
            color = KlixInkSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        KlixPrimaryPillButton(
            text = "Try Again",
            onClick = onBack,
            feedbackEvent = KlixFeedbackEvent.SOFT_TAP,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isDark: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = KlixTypography.caption) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = if (isDark) OnboardingColors.LimeAccent else OnboardingColors.ObsidianInk,
            unfocusedBorderColor = KlixBorderHairline,
            focusedTextColor = KlixInkPrimary,
            unfocusedTextColor = KlixInkPrimary,
            cursorColor = if (isDark) OnboardingColors.LimeAccent else OnboardingColors.ObsidianInk
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AuthProviderPillButton(
    label: String,
    iconRes: Int,
    backgroundColor: Color,
    contentColor: Color,
    borderColor: Color?,
    tintIcon: Color?,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "authBtnScale"
    )

    val shape = CircleShape
    Box(
        modifier = Modifier
            .scale(scale)
            .fillMaxWidth()
            .height(56.dp)
            .shadow(
                elevation = if (borderColor == null) 4.dp else 2.dp,
                shape = shape,
                ambientColor = Color(0x160F172A),
                spotColor = Color(0x120F172A)
            )
            .clip(shape)
            .background(if (enabled || isLoading) backgroundColor else backgroundColor.copy(alpha = 0.65f))
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, shape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = contentColor
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    colorFilter = tintIcon?.let { ColorFilter.tint(it) },
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = KlixTypography.buttonText.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun AuthErrorBanner(
    message: String,
    isDark: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isDark) Color(0xFF3A1C24) else Color(0xFFFEE2E2)
    val inkColor = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            style = KlixTypography.bodySecondary,
            color = inkColor,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss error",
            tint = inkColor,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onDismiss)
        )
    }
}

@Composable
private fun AuthStickerBadge(
    size: Dp,
    rotation: Float,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .rotate(rotation)
            .size(size)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color(0x220F172A),
                spotColor = Color(0x1C0F172A)
            )
            .clip(shape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private data class ChainLogoItem(
    val label: String,
    val iconRes: Int,
    val tint: Color
)

private data class ChainPose(
    val position: Offset,
    val rotationDegrees: Float
)

private data class ArcSample(
    val distance: Float,
    val point: Offset,
    val tangentDeg: Float
)

private class ArcLengthChainTrack(
    private val centerX: Float,
    private val centerY: Float,
    private val radius: Float,
    private val entrySamples: List<ArcSample>,
    private val exitSamples: List<ArcSample>
) {
    val circumference: Float = (2.0 * PI * radius).toFloat()
    private val entryLength: Float = entrySamples.last().distance
    private val orbitLength: Float = circumference * 2f
    private val exitLength: Float = exitSamples.last().distance
    val totalLength: Float = entryLength + orbitLength + exitLength

    fun evaluateAtDistance(dist: Float): ChainPose {
        val d = dist.coerceIn(0f, totalLength)
        return when {
            d < entryLength -> sampleLut(entrySamples, d)
            d <= entryLength + orbitLength -> {
                val orbitDist = d - entryLength
                val angleRad = (-PI / 2.0 + (orbitDist / radius)).toFloat()
                val pos = Offset(
                    x = centerX + radius * cos(angleRad),
                    y = centerY + radius * sin(angleRad)
                )
                // Tangent angle clockwise along the circle: 0 deg at top, rotating smoothly around the loop
                val tangentDeg = ((orbitDist / circumference) * 360f)
                ChainPose(position = pos, rotationDegrees = tangentDeg)
            }
            else -> sampleLut(exitSamples, d - entryLength - orbitLength)
        }
    }

    private fun sampleLut(samples: List<ArcSample>, targetDist: Float): ChainPose {
        if (targetDist <= 0f) {
            return ChainPose(samples.first().point, samples.first().tangentDeg)
        }
        val last = samples.last()
        if (targetDist >= last.distance) {
            return ChainPose(last.point, last.tangentDeg)
        }
        var lo = 0
        var hi = samples.lastIndex
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (samples[mid].distance <= targetDist) lo = mid else hi = mid
        }
        val a = samples[lo]
        val b = samples[hi]
        val span = (b.distance - a.distance).coerceAtLeast(1e-4f)
        val frac = ((targetDist - a.distance) / span).coerceIn(0f, 1f)
        val pos = Offset(
            x = a.point.x + (b.point.x - a.point.x) * frac,
            y = a.point.y + (b.point.y - a.point.y) * frac
        )
        val rot = a.tangentDeg + (b.tangentDeg - a.tangentDeg) * frac
        return ChainPose(position = pos, rotationDegrees = rot)
    }
}

/**
 * Builds an arc-length parameterized path so every logo moves at identical pixel speed:
 * - Entry: smooth Bezier from left bezel to top of circle (constant linear velocity)
 * - Orbit: 2 full clockwise circles around (centerX, centerY)
 * - Exit: smooth Bezier from top of circle off the right bezel (constant linear velocity)
 */
private fun buildArcLengthChainTrack(
    centerX: Float,
    centerY: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    badgePx: Float
): ArcLengthChainTrack {
    val radius = min(stageWidthPx * 0.32f, stageHeightPx * 0.34f)
        .coerceAtLeast(badgePx * 1.4f)

    val entrySamples = sampleCubicBezierArcLength(
        p0 = Offset(-badgePx * 0.9f, centerY - radius * 0.38f),
        p1 = Offset(centerX * 0.32f, centerY - radius * 0.85f),
        p2 = Offset(centerX * 0.68f, centerY - radius),
        p3 = Offset(centerX, centerY - radius)
    )
    val exitSamples = sampleCubicBezierArcLength(
        p0 = Offset(centerX, centerY - radius),
        p1 = Offset(centerX + (stageWidthPx - centerX) * 0.35f, centerY - radius),
        p2 = Offset(centerX + (stageWidthPx - centerX) * 0.72f, centerY - radius * 0.80f),
        p3 = Offset(stageWidthPx + badgePx * 0.9f, centerY - radius * 0.36f)
    )
    return ArcLengthChainTrack(
        centerX = centerX,
        centerY = centerY,
        radius = radius,
        entrySamples = entrySamples,
        exitSamples = exitSamples
    )
}

private fun sampleCubicBezierArcLength(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    steps: Int = 64
): List<ArcSample> {
    val samples = ArrayList<ArcSample>(steps + 1)
    var cumulative = 0f
    var prevPt = p0
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val pt = cubicBezierPoint(t, p0, p1, p2, p3)
        if (i > 0) {
            cumulative += hypot(pt.x - prevPt.x, pt.y - prevPt.y)
        }
        val tangent = cubicBezierTangent(t, p0, p1, p2, p3)
        val angleDeg = (atan2(tangent.y.toDouble(), tangent.x.toDouble()) * 180.0 / PI).toFloat()
        samples.add(ArcSample(distance = cumulative, point = pt, tangentDeg = angleDeg))
        prevPt = pt
    }
    return samples
}

private fun cubicBezierTangent(
    t: Float,
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset
): Offset {
    val inv = 1f - t
    val dx = 3f * inv * inv * (p1.x - p0.x) +
        6f * inv * t * (p2.x - p1.x) +
        3f * t * t * (p3.x - p2.x)
    val dy = 3f * inv * inv * (p1.y - p0.y) +
        6f * inv * t * (p2.y - p1.y) +
        3f * t * t * (p3.y - p2.y)
    return Offset(dx, dy)
}

private fun cubicBezierPoint(
    t: Float,
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset
): Offset {
    val inv = 1f - t
    val inv2 = inv * inv
    val t2 = t * t
    val x = inv2 * inv * p0.x + 3f * inv2 * t * p1.x + 3f * inv * t2 * p2.x + t2 * t * p3.x
    val y = inv2 * inv * p0.y + 3f * inv2 * t * p1.y + 3f * inv * t2 * p2.y + t2 * t * p3.y
    return Offset(x, y)
}

@Composable
private fun DreamyCloudBackdrop(
    isDark: Boolean,
    breathOffsetDp: Float
) {
    val cloudTopColor = if (isDark) Color(0xFF213C52).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.94f)
    val cloudMidColor = if (isDark) Color(0xFF193044).copy(alpha = 0.68f) else Color(0xFFF3F9FF).copy(alpha = 0.86f)
    val cloudShadowColor = if (isDark) Color(0xFF112334).copy(alpha = 0.55f) else Color(0xFFDCEEFB).copy(alpha = 0.72f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val drift = breathOffsetDp.dp.toPx()

        fun drawCloudPuff(cx: Float, cy: Float, r: Float) {
            drawCircle(
                color = cloudShadowColor,
                radius = r * 1.04f,
                center = Offset(cx, cy + r * 0.14f)
            )
            drawCircle(
                color = cloudMidColor,
                radius = r,
                center = Offset(cx, cy + r * 0.05f)
            )
            drawCircle(
                color = cloudTopColor,
                radius = r * 0.92f,
                center = Offset(cx, cy - r * 0.04f)
            )
        }

        // Left side bezel billowing cloud cluster
        drawCloudPuff(-w * 0.06f, h * 0.16f + drift * 0.5f, w * 0.22f)
        drawCloudPuff(w * 0.07f, h * 0.22f + drift * 0.6f, w * 0.17f)
        drawCloudPuff(w * 0.01f, h * 0.31f + drift * 0.4f, w * 0.19f)
        drawCloudPuff(-w * 0.04f, h * 0.43f - drift * 0.5f, w * 0.24f)
        drawCloudPuff(w * 0.11f, h * 0.48f - drift * 0.4f, w * 0.16f)
        drawCloudPuff(w * 0.02f, h * 0.57f + drift * 0.3f, w * 0.22f)

        // Right side bezel billowing cloud cluster
        drawCloudPuff(w * 1.06f, h * 0.12f - drift * 0.5f, w * 0.23f)
        drawCloudPuff(w * 0.92f, h * 0.19f - drift * 0.4f, w * 0.18f)
        drawCloudPuff(w * 1.02f, h * 0.29f + drift * 0.5f, w * 0.21f)
        drawCloudPuff(w * 0.89f, h * 0.37f + drift * 0.4f, w * 0.16f)
        drawCloudPuff(w * 1.04f, h * 0.46f - drift * 0.6f, w * 0.25f)
        drawCloudPuff(w * 0.91f, h * 0.54f - drift * 0.4f, w * 0.19f)
        drawCloudPuff(w * 0.99f, h * 0.61f + drift * 0.3f, w * 0.20f)
    }
}

