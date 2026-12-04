package com.klix.code.ui.feedback

import android.content.Context
import android.view.View
import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role

val LocalKlixFeedback = staticCompositionLocalOf<KlixFeedbackDispatcher> { KlixFeedbackManager }

@Immutable
class KlixFeedbackController(
    private val context: Context,
    private val view: View,
    private val dispatcher: KlixFeedbackDispatcher
) {
    fun perform(event: KlixFeedbackEvent, pitchScale: Float = 1.0f) {
        if (!view.isInEditMode) {
            dispatcher.perform(event, context = context, view = view, pitchScale = pitchScale)
        }
    }

    fun softTap(pitchScale: Float = 1.0f) = perform(KlixFeedbackEvent.SOFT_TAP, pitchScale)
    fun keyTick(pitchScale: Float = 1.0f) = perform(KlixFeedbackEvent.KEY_TICK, pitchScale)
    fun navTab() = perform(KlixFeedbackEvent.NAV_TAB)
    fun tabSwitch() = perform(KlixFeedbackEvent.TAB_SWITCH)
    fun sheetOpen() = perform(KlixFeedbackEvent.SHEET_OPEN)
    fun sheetClose() = perform(KlixFeedbackEvent.SHEET_CLOSE)
    fun toggle(enabled: Boolean) = perform(if (enabled) KlixFeedbackEvent.TOGGLE_ON else KlixFeedbackEvent.TOGGLE_OFF)
    fun agentSend() = perform(KlixFeedbackEvent.AGENT_SEND)
    fun agentReply() = perform(KlixFeedbackEvent.AGENT_REPLY)
    fun success() = perform(KlixFeedbackEvent.SUCCESS)
    fun celebration() = perform(KlixFeedbackEvent.CELEBRATION)
    fun error() = perform(KlixFeedbackEvent.ERROR)
    fun countdownTick(pitchScale: Float = 1.0f) = perform(KlixFeedbackEvent.COUNTDOWN_TICK, pitchScale)
    fun arenaGo() = perform(KlixFeedbackEvent.ARENA_GO)
    fun tilePop(pitchScale: Float = 1.0f) = perform(KlixFeedbackEvent.TILE_POP, pitchScale)
    fun memoryReveal() = perform(KlixFeedbackEvent.MEMORY_REVEAL)
    fun roundClear() = perform(KlixFeedbackEvent.ROUND_CLEAR)
    fun mechKey() = perform(KlixFeedbackEvent.MECH_KEY)
    fun mechEnter() = perform(KlixFeedbackEvent.MECH_ENTER)
    fun typeDiff(previousText: String, newText: String) {
        if (!view.isInEditMode) {
            KlixFeedbackManager.detectTypingEvent(previousText, newText)?.let { event ->
                dispatcher.perform(event, context = context, view = view, pitchScale = 1.0f)
            }
        }
    }
}

@Composable
fun rememberKlixFeedback(): KlixFeedbackController {
    val context = LocalContext.current
    val view = LocalView.current
    val dispatcher = LocalKlixFeedback.current
    return remember(context, view, dispatcher) {
        KlixFeedbackController(context = context, view = view, dispatcher = dispatcher)
    }
}

/**
 * Clickable modifier that triggers a synchronized soft sound effect and subtle vibration
 * on confirmed tap (never firing accidentally during scroll drags).
 */
fun Modifier.klixClickable(
    feedbackEvent: KlixFeedbackEvent = KlixFeedbackEvent.SOFT_TAP,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val feedback = rememberKlixFeedback()
    this.clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role
    ) {
        feedback.perform(feedbackEvent)
        onClick()
    }
}

fun Modifier.klixClickableNoIndication(
    feedbackEvent: KlixFeedbackEvent = KlixFeedbackEvent.SOFT_TAP,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = null,
    onClick: () -> Unit
): Modifier = composed {
    val feedback = rememberKlixFeedback()
    val resolvedSource = interactionSource ?: remember { MutableInteractionSource() }
    this.clickable(
        interactionSource = resolvedSource,
        indication = indication,
        enabled = enabled
    ) {
        feedback.perform(feedbackEvent)
        onClick()
    }
}

