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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
    onContinueAsGuest: () -> Unit,
    onSubmitMissingFields: (firstName: String?, lastName: String?, username: String?, legalAccepted: Boolean?) -> Unit,
    onBackToWelcome: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = rememberKlixFeedback()
    val infiniteTransition = rememberInfiniteTransition(label = "authSkyMotion")

    val floatA by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stickerFloatA"
    )
    val floatB by infiniteTransition.animateFloat(
        initialValue = 5f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(3400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stickerFloatB"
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingColors.backgroundGradient(isDark))
    ) {
        DriftingAmbientBackground(isDark = isDark)

        // Layered soft-tonal clouds inspired by the sky-mint backdrop
        DreamyCloudBackdrop(isDark = isDark)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper Sky Stage with Floating Dev Sticker Badges
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .height(280.dp)
            ) {
                val stageWidth = maxWidth
                val stageHeight = maxHeight

                // >_ Lime terminal badge (top-left)
                AuthStickerBadge(
                    size = 44.dp,
                    rotation = -11f,
                    backgroundColor = OnboardingColors.LimeAccent,
                    modifier = Modifier
                        .offset(
                            x = stageWidth * 0.14f,
                            y = stageHeight * 0.14f + floatA.dp
                        )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_icon_terminal_prompt),
                        contentDescription = null,
                        tint = OnboardingColors.ObsidianInk,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Kotlin badge (upper-right)
                AuthStickerBadge(
                    size = 46.dp,
                    rotation = 11f,
                    backgroundColor = if (isDark) Color(0xFF1F273B) else Color.White,
                    modifier = Modifier
                        .offset(
                            x = stageWidth * 0.76f,
                            y = stageHeight * 0.25f + floatB.dp
                        )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logo_kotlin),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Git badge (mid-upper-left)
                AuthStickerBadge(
                    size = 44.dp,
                    rotation = -14f,
                    backgroundColor = if (isDark) Color(0xFF1F273B) else Color.White,
                    modifier = Modifier
                        .offset(
                            x = stageWidth * 0.06f,
                            y = stageHeight * 0.36f + floatB.dp
                        )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logo_git),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Gemini sparkle badge (mid-right)
                AuthStickerBadge(
                    size = 42.dp,
                    rotation = -8f,
                    backgroundColor = if (isDark) Color(0xFF1F273B) else Color.White,
                    modifier = Modifier
                        .offset(
                            x = stageWidth * 0.83f,
                            y = stageHeight * 0.50f + floatA.dp
                        )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logo_gemini),
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF93C5FD) else Color(0xFF0F172A),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Python badge (lower-left)
                AuthStickerBadge(
                    size = 48.dp,
                    rotation = -9f,
                    backgroundColor = if (isDark) Color(0xFF1F273B) else Color.White,
                    modifier = Modifier
                        .offset(
                            x = stageWidth * 0.11f,
                            y = stageHeight * 0.63f + floatA.dp
                        )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logo_python),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // { } Braces badge (lower-right)
                AuthStickerBadge(
                    size = 40.dp,
                    rotation = 9f,
                    backgroundColor = if (isDark) Color(0xFF1F273B) else Color.White,
                    modifier = Modifier
                        .offset(
                            x = stageWidth * 0.77f,
                            y = stageHeight * 0.76f + floatB.dp
                        )
                ) {
                    Text(
                        text = "{ }",
                        fontFamily = OnboardingFonts.JetBrainsMono,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (isDark) Color.White else Color(0xFF1E293B)
                    )
                }
            }

            // Mascot Peeking Over the Auth Card
            Box(
                modifier = Modifier.fillMaxWidth(),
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
                                    initFailedOffline = uiState.initFailedOffline,
                                    onContinueAsGuest = {
                                        feedback.softTap()
                                        onContinueAsGuest()
                                    }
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
                                    },
                                    onContinueAsGuest = {
                                        feedback.softTap()
                                        onContinueAsGuest()
                                    }
                                )
                            }
                            is KlixAuthStep.Authenticating -> {
                                AuthWelcomeContent(
                                    capabilities = uiState.capabilities,
                                    loadingProvider = step.provider,
                                    isDark = isDark,
                                    onContinueWithGoogle = {},
                                    onContinueWithGithub = {},
                                    onContinueAsGuest = {
                                        feedback.softTap()
                                        onContinueAsGuest()
                                    }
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
                                    body = "Your sign-in returned status ${step.status}. Please retry with Google or GitHub, or continue as Guest.",
                                    onBack = onBackToWelcome,
                                    onContinueAsGuest = onContinueAsGuest
                                )
                            }
                            is KlixAuthStep.PendingSessionTasks -> {
                                AuthFollowUpNoticeContent(
                                    title = "Session Setup Needed",
                                    body = "Clerk requires completing: ${step.taskKeys.joinToString(", ")}. You can finish on the web portal or continue as Guest.",
                                    onBack = onBackToWelcome,
                                    onContinueAsGuest = onContinueAsGuest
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
                        .offset(y = mascotBob.dp)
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
    onContinueWithGithub: () -> Unit,
    onContinueAsGuest: () -> Unit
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

        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(enabled = !isBusy, onClick = onContinueAsGuest)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Continue as Guest",
                style = KlixTypography.bodyPrimary.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = KlixInkSecondary
            )
        }
    }
}

@Composable
private fun AuthInitializingContent(
    initFailedOffline: Boolean,
    onContinueAsGuest: () -> Unit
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
                text = "Unable to connect to Clerk right now. Check your network or continue offline as Guest.",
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

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onContinueAsGuest)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Continue as Guest",
                style = KlixTypography.bodyPrimary.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = KlixInkSecondary
            )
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
    onBack: () -> Unit,
    onContinueAsGuest: () -> Unit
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
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onContinueAsGuest)
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Continue as Guest",
                style = KlixTypography.bodyPrimary,
                color = KlixInkSecondary
            )
        }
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
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .rotate(rotation)
            .size(size)
            .shadow(
                elevation = 8.dp,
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

@Composable
private fun DreamyCloudBackdrop(isDark: Boolean) {
    val cloudColor = if (isDark) Color(0xFF1A3A47).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.62f)
    val softMistColor = if (isDark) Color(0xFF14313D).copy(alpha = 0.35f) else Color(0xFFE7FBF6).copy(alpha = 0.72f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Upper-right cloud cluster
        drawCircle(
            brush = Brush.radialGradient(listOf(cloudColor, Color.Transparent), center = Offset(w * 0.88f, h * 0.16f), radius = w * 0.34f),
            radius = w * 0.34f,
            center = Offset(w * 0.88f, h * 0.16f)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(cloudColor, Color.Transparent), center = Offset(w * 0.70f, h * 0.21f), radius = w * 0.28f),
            radius = w * 0.28f,
            center = Offset(w * 0.70f, h * 0.21f)
        )

        // Mid-left cloud cluster
        drawCircle(
            brush = Brush.radialGradient(listOf(cloudColor, Color.Transparent), center = Offset(w * 0.12f, h * 0.30f), radius = w * 0.36f),
            radius = w * 0.36f,
            center = Offset(w * 0.12f, h * 0.30f)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(softMistColor, Color.Transparent), center = Offset(w * 0.28f, h * 0.36f), radius = w * 0.30f),
            radius = w * 0.30f,
            center = Offset(w * 0.28f, h * 0.36f)
        )

        // Lower-center cloud bank behind mascot
        drawCircle(
            brush = Brush.radialGradient(listOf(softMistColor, Color.Transparent), center = Offset(w * 0.78f, h * 0.48f), radius = w * 0.42f),
            radius = w * 0.42f,
            center = Offset(w * 0.78f, h * 0.48f)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(cloudColor, Color.Transparent), center = Offset(w * 0.48f, h * 0.56f), radius = w * 0.48f),
            radius = w * 0.48f,
            center = Offset(w * 0.48f, h * 0.56f)
        )
    }
}

