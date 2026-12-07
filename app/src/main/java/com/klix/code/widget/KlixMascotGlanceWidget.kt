package com.klix.code.widget

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.klix.code.MainActivity
import com.klix.code.R
import com.klix.code.data.arena.ArenaStatsRepositoryImpl
import com.klix.code.data.challenges.ChallengeCatalog
import com.klix.code.data.challenges.ChallengeRepositoryImpl
import com.klix.code.data.stats.StreakManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class KlixMascotGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            loadCurrentSnapshot(context)
        }
        KlixWidgetScheduler.scheduleNextUpdate(context)

        provideContent {
            KlixMascotWidgetContent(context = context, snapshot = snapshot)
        }
    }

    private fun loadCurrentSnapshot(context: Context): KlixWidgetSnapshot {
        val now = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date(now.timeInMillis))

        val streakCount = StreakManager.getStreakCount(context)
        val isClaimedToday = StreakManager.isClaimedToday(context)
        val todayRuns = StreakManager.getRunCountForDay(context, todayStr)
        val millisUntilMidnight = StreakManager.getMillisUntilNextMidnight()

        val challengeProgress = try {
            ChallengeRepositoryImpl(context).loadProgress()
        } catch (_: Throwable) {
            emptyMap()
        }
        val solvedChallengeToday = challengeProgress.values.any { progress ->
            progress.isSolved && progress.solvedAt?.let { dateFormat.format(Date(it)) == todayStr } == true
        }
        val hasRemainingChallenges = ChallengeCatalog.dailyChallenges.any { challenge ->
            challengeProgress[challenge.id]?.isSolved != true
        }

        val playedDuelToday = try {
            ArenaStatsRepositoryImpl(context).loadRankings().recentMatches.any { entry ->
                dateFormat.format(Date(entry.timestampMs)) == todayStr
            }
        } catch (_: Throwable) {
            false
        }

        return KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = streakCount,
                isClaimedToday = isClaimedToday,
                millisUntilMidnight = millisUntilMidnight,
                hourOfDay = now.get(Calendar.HOUR_OF_DAY),
                dayOfYear = now.get(Calendar.DAY_OF_YEAR),
                todayRuns = todayRuns,
                solvedChallengeToday = solvedChallengeToday,
                playedDuelToday = playedDuelToday,
                hasRemainingChallenges = hasRemainingChallenges
            )
        )
    }
}

@Composable
private fun KlixMascotWidgetContent(
    context: Context,
    snapshot: KlixWidgetSnapshot
) {
    val state = snapshot.visualState
    val widgetHeight = LocalSize.current.height.takeIf { it.value > 0f } ?: 160.dp
    val mascotHeight = (widgetHeight.value * 0.62f).dp
    val textColor = ColorProvider(Color(state.textColorHex))

    val launchIntent = Intent(context, MainActivity::class.java).apply {
        action = when (snapshot.destination) {
            KlixWidgetDestination.DAILY_CHALLENGES -> KlixWidgets.ACTION_OPEN_DAILY_CHALLENGES
            KlixWidgetDestination.DUEL_ARENA -> KlixWidgets.ACTION_OPEN_DUEL_ARENA
            KlixWidgetDestination.STREAK_DIALOG -> KlixWidgets.ACTION_OPEN_STREAK
        }
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .clickable(actionStartActivity(launchIntent)),
        contentAlignment = Alignment.TopStart
    ) {
        // 1. Full-bleed background
        Image(
            provider = ImageProvider(backgroundResFor(state)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
        )

        // 2. Transparent mascot anchored at bottom (~62% height) so top header breathes cleanly
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Image(
                provider = ImageProvider(mascotResFor(state)),
                contentDescription = state.copy,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(mascotHeight)
            )
        }

        // 3. Top streak badge + state caption
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = snapshot.streakBadgeText,
                style = TextStyle(
                    color = textColor,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(1.dp))
            Text(
                text = state.copy,
                style = TextStyle(
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@DrawableRes
private fun backgroundResFor(state: KlixWidgetVisualState): Int = when (state) {
    KlixWidgetVisualState.START_SUNBURST -> R.drawable.widget_bg_01_start_sunburst
    KlixWidgetVisualState.PRACTICE_MOON -> R.drawable.widget_bg_02_practice_moon
    KlixWidgetVisualState.PRACTICE_CYBER_GRID -> R.drawable.widget_bg_03_practice_cyber_grid
    KlixWidgetVisualState.PRACTICE_RAIN_SPOT -> R.drawable.widget_bg_04_practice_rain_spot
    KlixWidgetVisualState.RISK_STORM_RAIN -> R.drawable.widget_bg_05_risk_storm_rain
    KlixWidgetVisualState.RISK_EMERALD_SPOT -> R.drawable.widget_bg_06_risk_emerald_spot
    KlixWidgetVisualState.CRITICAL_FLAMES -> R.drawable.widget_bg_07_critical_flames
    KlixWidgetVisualState.CRITICAL_RADAR -> R.drawable.widget_bg_08_critical_radar
    KlixWidgetVisualState.SAVED_MINT_CONFETTI -> R.drawable.widget_bg_09_saved_mint_confetti
    KlixWidgetVisualState.SAVED_GENIUS_ORBIT -> R.drawable.widget_bg_10_saved_genius_orbit
    KlixWidgetVisualState.SAVED_HERO_SKY -> R.drawable.widget_bg_11_saved_hero_sky
    KlixWidgetVisualState.SAVED_CHILL_SUN -> R.drawable.widget_bg_12_saved_chill_sun
}

@DrawableRes
private fun mascotResFor(state: KlixWidgetVisualState): Int = when (state) {
    KlixWidgetVisualState.START_SUNBURST -> R.drawable.klix_mascot_01_wave
    KlixWidgetVisualState.PRACTICE_MOON -> R.drawable.klix_mascot_02_sleep_blanket
    KlixWidgetVisualState.PRACTICE_CYBER_GRID -> R.drawable.klix_mascot_03_laptop_code
    KlixWidgetVisualState.PRACTICE_RAIN_SPOT -> R.drawable.klix_mascot_04_tired_slump
    KlixWidgetVisualState.RISK_STORM_RAIN -> R.drawable.klix_mascot_05_crying_plead
    KlixWidgetVisualState.RISK_EMERALD_SPOT -> R.drawable.klix_mascot_06_sweating_peek
    KlixWidgetVisualState.CRITICAL_FLAMES -> R.drawable.klix_mascot_07_grumpy_arms
    KlixWidgetVisualState.CRITICAL_RADAR -> R.drawable.klix_mascot_08_deadpan_mug
    KlixWidgetVisualState.SAVED_MINT_CONFETTI -> R.drawable.klix_mascot_09_jump_cheer
    KlixWidgetVisualState.SAVED_GENIUS_ORBIT -> R.drawable.klix_mascot_10_lightbulb_idea
    KlixWidgetVisualState.SAVED_HERO_SKY -> R.drawable.klix_mascot_11_hero_cape
    KlixWidgetVisualState.SAVED_CHILL_SUN -> R.drawable.klix_mascot_12_chill_shades
}

