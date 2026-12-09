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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import com.klix.code.ui.onboarding.DriftingAmbientBackground
import com.klix.code.ui.onboarding.OnboardingColors
import com.klix.code.ui.onboarding.OnboardingFonts
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixTypography
import kotlin.math.PI
import kotlin.math.cos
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(denseAuthGradient)
    ) {
        // Billowing white cumulus clouds emerging from left and right phone side bezels
        DreamyCloudBackdrop(isDark = isDark, breathOffsetDp = cloudBreath)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Full-bleed Upper Sky Stage: Animated Logo Chain (Enter Left -> Orbit Circle -> Exit Right)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .height(330.dp)
            ) {
                val density = LocalDensity.current
                val stageWidthPx = with(density) { maxWidth.toPx() }
                val stageHeightPx = with(density) { maxHeight.toPx() }

                val badgeSize = 64.dp
                val badgePx = with(density) { badgeSize.toPx() }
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

                // Centered "klix code" wordmark inside the loop formed by the chain
                val centerX = stageWidthPx * 0.5f
                val centerY = stageHeightPx * 0.50f
                Box(
                    modifier = Modifier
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
                                text = "POCKET STUDIO",
                                fontFamily = OnboardingFonts.JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.8.sp,
                                color = OnboardingColors.ObsidianInk
                            )
                        }
                    }
                }

                // Chain step keeps all 10 items evenly spaced around 1 full circle (0.36 / 10 = 0.036)
                val chainSpacing = 0.036f
                val totalChainSpan = (logos.size - 1) * chainSpacing
                val headProgress = chainPhase * (1f + totalChainSpan)

                logos.forEachIndexed { index, item ->
                    val u = headProgress - index * chainSpacing
                    if (u in 0f..1f) {
                        val pt = evaluateChainPosition(
                            u = u,
                            centerX = centerX,
                            centerY = centerY,
                            stageWidthPx = stageWidthPx,
                            stageHeightPx = stageHeightPx,
                            badgePx = badgePx
                        )
                        val edgeAlpha = when {
                            u < 0.04f -> (u / 0.04f).coerceIn(0f, 1f)
                            u > 0.96f -> ((1f - u) / 0.04f).coerceIn(0f, 1f)
                            else -> 1f
                        }
                        val dynamicRotation = sin(u * 6f * PI.toFloat()) * 6f

                        AuthStickerBadge(
                            size = badgeSize,
                            rotation = dynamicRotation,
                            backgroundColor = stickerBg,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (pt.x - badgePx / 2f).roundToInt(),
                                        y = (pt.y - badgePx / 2f).roundToInt()
                                    )
                                }
                                .graphicsLayer { alpha = edgeAlpha }
                        ) {
                            Icon(
                                painter = painterResource(id = item.iconRes),
                                contentDescription = item.label,
                                tint = item.tint,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }
                }
            }

            // Mascot Peeking Over the Auth Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                // Elevated Soft-Tonal Bento Card
                Column(
                    modifier = Modifier
                        .padding(top = 58.dp)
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
                        .padding(start = 22.dp, end = 22.dp, top = 34.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Your code. Your pocket.",
                        style = KlixTypography.displayHero.copy(
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            letterSpacing = (-0.8).sp
                        ),
                        color = KlixInkPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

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
                                    onContinueWithGoogle = {
                                        feedback.softTap()
                                        onContinueWithGoogle()
                                    },
                                    onContinueWithGithub = {
                                        feedback.softTap()
                                        onContinueWithGithub()
                                    }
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
                                    onSubmit = { first, last, username, legal ->
                                        feedback.softTap()
                                        onSubmitMissingFields(first, last, username, legal)
                                    },
                                    onBack = {
                                        feedback.sheetClose()
                                        onBackToWelcome()
                                    }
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
                        .size(width = 148.dp, height = 84.dp)
                        .offset(y = (-20).dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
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

/**
 * Evaluates a smooth C1 path for a chain element:
 * - [0.00..0.14]: Enter from left bezel along a gentle cubic arc tangent to circle top
 * - (0.14..0.86): Orbit clockwise 2 full revolutions around (centerX, centerY)
 * - [0.86..1.00]: Exit tangentially from circle top off the right bezel
 */
private fun evaluateChainPosition(
    u: Float,
    centerX: Float,
    centerY: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    badgePx: Float
): Offset {
    val radius = min(stageWidthPx * 0.33f, stageHeightPx * 0.36f)
        .coerceAtLeast(badgePx * 1.4f)

    return when {
        u < 0.14f -> {
            val t = (u / 0.14f).coerceIn(0f, 1f)
            cubicBezierPoint(
                t = t,
                p0 = Offset(-badgePx, centerY - radius * 0.45f),
                p1 = Offset(centerX * 0.32f, centerY - radius * 0.85f),
                p2 = Offset(centerX * 0.68f, centerY - radius),
                p3 = Offset(centerX, centerY - radius)
            )
        }
        u <= 0.86f -> {
            val orbitProgress = ((u - 0.14f) / 0.72f).coerceIn(0f, 1f)
            val angle = (-PI / 2.0 + 4.0 * PI * orbitProgress).toFloat()
            Offset(
                x = centerX + radius * cos(angle),
                y = centerY + radius * sin(angle)
            )
        }
        else -> {
            val t = ((u - 0.86f) / 0.14f).coerceIn(0f, 1f)
            cubicBezierPoint(
                t = t,
                p0 = Offset(centerX, centerY - radius),
                p1 = Offset(centerX + (stageWidthPx - centerX) * 0.35f, centerY - radius),
                p2 = Offset(centerX + (stageWidthPx - centerX) * 0.72f, centerY - radius * 0.75f),
                p3 = Offset(stageWidthPx + badgePx, centerY - radius * 0.38f)
            )
        }
    }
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

