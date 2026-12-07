package com.klix.code.widget

import java.util.Calendar

enum class KlixWidgetDestination {
    DAILY_CHALLENGES,
    DUEL_ARENA,
    STREAK_DIALOG
}

enum class KlixWidgetStateGroup {
    START,
    PRACTICE_TIME,
    STREAK_AT_RISK,
    LAST_CHANCE,
    STREAK_SAVED
}

enum class KlixWidgetVisualState(
    val id: Int,
    val group: KlixWidgetStateGroup,
    val backgroundResName: String,
    val mascotResName: String,
    val textColorHex: Long,
    val copy: String,
    val defaultDestination: KlixWidgetDestination
) {
    START_SUNBURST(
        id = 1,
        group = KlixWidgetStateGroup.START,
        backgroundResName = "widget_bg_01_start_sunburst",
        mascotResName = "klix_mascot_01_wave",
        textColorHex = 0xFF0C0D14,
        copy = "Let's ship code!",
        defaultDestination = KlixWidgetDestination.DAILY_CHALLENGES
    ),
    PRACTICE_MOON(
        id = 2,
        group = KlixWidgetStateGroup.PRACTICE_TIME,
        backgroundResName = "widget_bg_02_practice_moon",
        mascotResName = "klix_mascot_02_sleep_blanket",
        textColorHex = 0xFFFFFFFF,
        copy = "Time to code!",
        defaultDestination = KlixWidgetDestination.DAILY_CHALLENGES
    ),
    PRACTICE_CYBER_GRID(
        id = 3,
        group = KlixWidgetStateGroup.PRACTICE_TIME,
        backgroundResName = "widget_bg_03_practice_cyber_grid",
        mascotResName = "klix_mascot_03_laptop_code",
        textColorHex = 0xFFFFFFFF,
        copy = "Time to code!",
        defaultDestination = KlixWidgetDestination.DUEL_ARENA
    ),
    PRACTICE_RAIN_SPOT(
        id = 4,
        group = KlixWidgetStateGroup.PRACTICE_TIME,
        backgroundResName = "widget_bg_04_practice_rain_spot",
        mascotResName = "klix_mascot_04_tired_slump",
        textColorHex = 0xFFFFFFFF,
        copy = "Time to code!",
        defaultDestination = KlixWidgetDestination.DAILY_CHALLENGES
    ),
    RISK_STORM_RAIN(
        id = 5,
        group = KlixWidgetStateGroup.STREAK_AT_RISK,
        backgroundResName = "widget_bg_05_risk_storm_rain",
        mascotResName = "klix_mascot_05_crying_plead",
        textColorHex = 0xFFFFFFFF,
        copy = "Don't let it break!",
        defaultDestination = KlixWidgetDestination.DAILY_CHALLENGES
    ),
    RISK_EMERALD_SPOT(
        id = 6,
        group = KlixWidgetStateGroup.STREAK_AT_RISK,
        backgroundResName = "widget_bg_06_risk_emerald_spot",
        mascotResName = "klix_mascot_06_sweating_peek",
        textColorHex = 0xFFFFFFFF,
        copy = "Don't let it break!",
        defaultDestination = KlixWidgetDestination.DUEL_ARENA
    ),
    CRITICAL_FLAMES(
        id = 7,
        group = KlixWidgetStateGroup.LAST_CHANCE,
        backgroundResName = "widget_bg_07_critical_flames",
        mascotResName = "klix_mascot_07_grumpy_arms",
        textColorHex = 0xFFFFFFFF,
        copy = "Last chance!",
        defaultDestination = KlixWidgetDestination.DAILY_CHALLENGES
    ),
    CRITICAL_RADAR(
        id = 8,
        group = KlixWidgetStateGroup.LAST_CHANCE,
        backgroundResName = "widget_bg_08_critical_radar",
        mascotResName = "klix_mascot_08_deadpan_mug",
        textColorHex = 0xFFFFFFFF,
        copy = "Last chance!",
        defaultDestination = KlixWidgetDestination.DAILY_CHALLENGES
    ),
    SAVED_MINT_CONFETTI(
        id = 9,
        group = KlixWidgetStateGroup.STREAK_SAVED,
        backgroundResName = "widget_bg_09_saved_mint_confetti",
        mascotResName = "klix_mascot_09_jump_cheer",
        textColorHex = 0xFF0C0D14,
        copy = "Saved!",
        defaultDestination = KlixWidgetDestination.STREAK_DIALOG
    ),
    SAVED_GENIUS_ORBIT(
        id = 10,
        group = KlixWidgetStateGroup.STREAK_SAVED,
        backgroundResName = "widget_bg_10_saved_genius_orbit",
        mascotResName = "klix_mascot_10_lightbulb_idea",
        textColorHex = 0xFFFFFFFF,
        copy = "Genius!",
        defaultDestination = KlixWidgetDestination.STREAK_DIALOG
    ),
    SAVED_HERO_SKY(
        id = 11,
        group = KlixWidgetStateGroup.STREAK_SAVED,
        backgroundResName = "widget_bg_11_saved_hero_sky",
        mascotResName = "klix_mascot_11_hero_cape",
        textColorHex = 0xFFFFFFFF,
        copy = "Hero!",
        defaultDestination = KlixWidgetDestination.STREAK_DIALOG
    ),
    SAVED_CHILL_SUN(
        id = 12,
        group = KlixWidgetStateGroup.STREAK_SAVED,
        backgroundResName = "widget_bg_12_saved_chill_sun",
        mascotResName = "klix_mascot_12_chill_shades",
        textColorHex = 0xFF0C0D14,
        copy = "Chill",
        defaultDestination = KlixWidgetDestination.STREAK_DIALOG
    )
}

data class KlixWidgetInput(
    val streakCount: Int,
    val isClaimedToday: Boolean,
    val millisUntilMidnight: Long,
    val hourOfDay: Int,
    val dayOfYear: Int,
    val todayRuns: Int = 0,
    val solvedChallengeToday: Boolean = false,
    val playedDuelToday: Boolean = false,
    val hasRemainingChallenges: Boolean = true
)

data class KlixWidgetSnapshot(
    val streakCount: Int,
    val visualState: KlixWidgetVisualState,
    val destination: KlixWidgetDestination,
    val showUrgentExclamation: Boolean
) {
    val streakBadgeText: String
        get() = if (showUrgentExclamation) {
            "\uD83D\uDD25 $streakCount!"
        } else {
            "\uD83D\uDD25 $streakCount"
        }
}

object KlixWidgetStateResolver {
    const val ONE_HOUR_MS = 3_600_000L

    fun resolve(input: KlixWidgetInput): KlixWidgetSnapshot {
        val safeStreak = input.streakCount.coerceAtLeast(0)
        val visualState = when {
            input.isClaimedToday -> resolveSavedState(
                effectiveStreak = maxOf(1, safeStreak),
                hourOfDay = input.hourOfDay,
                dayOfYear = input.dayOfYear,
                todayRuns = input.todayRuns,
                solvedChallengeToday = input.solvedChallengeToday,
                playedDuelToday = input.playedDuelToday
            )
            safeStreak == 0 -> KlixWidgetVisualState.START_SUNBURST
            input.millisUntilMidnight < 1 * ONE_HOUR_MS -> KlixWidgetVisualState.CRITICAL_RADAR
            input.millisUntilMidnight < 2 * ONE_HOUR_MS -> KlixWidgetVisualState.CRITICAL_FLAMES
            input.millisUntilMidnight < 3 * ONE_HOUR_MS -> KlixWidgetVisualState.RISK_EMERALD_SPOT
            input.millisUntilMidnight < 4 * ONE_HOUR_MS -> KlixWidgetVisualState.RISK_STORM_RAIN
            input.hourOfDay >= 16 -> KlixWidgetVisualState.PRACTICE_RAIN_SPOT
            input.hourOfDay < 8 -> KlixWidgetVisualState.PRACTICE_MOON
            else -> {
                val slot = (input.dayOfYear + (input.hourOfDay / 3)).coerceAtLeast(0)
                if (slot % 2 == 0) {
                    KlixWidgetVisualState.PRACTICE_MOON
                } else {
                    KlixWidgetVisualState.PRACTICE_CYBER_GRID
                }
            }
        }

        val destination = when (visualState.group) {
            KlixWidgetStateGroup.STREAK_SAVED -> KlixWidgetDestination.STREAK_DIALOG
            KlixWidgetStateGroup.START,
            KlixWidgetStateGroup.PRACTICE_TIME,
            KlixWidgetStateGroup.STREAK_AT_RISK,
            KlixWidgetStateGroup.LAST_CHANCE -> {
                if (!input.hasRemainingChallenges) {
                    KlixWidgetDestination.DUEL_ARENA
                } else {
                    visualState.defaultDestination
                }
            }
        }

        val urgent = visualState.group == KlixWidgetStateGroup.STREAK_AT_RISK ||
            visualState.group == KlixWidgetStateGroup.LAST_CHANCE

        val displayedStreak = if (input.isClaimedToday) maxOf(1, safeStreak) else safeStreak

        return KlixWidgetSnapshot(
            streakCount = displayedStreak,
            visualState = visualState,
            destination = destination,
            showUrgentExclamation = urgent
        )
    }

    private fun resolveSavedState(
        effectiveStreak: Int,
        hourOfDay: Int,
        dayOfYear: Int,
        todayRuns: Int,
        solvedChallengeToday: Boolean,
        playedDuelToday: Boolean
    ): KlixWidgetVisualState {
        val isExactMilestone = effectiveStreak == 7 ||
            effectiveStreak == 14 ||
            effectiveStreak == 21 ||
            (effectiveStreak >= 30 && effectiveStreak % 10 == 0)
        if (isExactMilestone) {
            return KlixWidgetVisualState.SAVED_HERO_SKY
        }

        val pool = if (effectiveStreak >= 7) {
            listOf(
                KlixWidgetVisualState.SAVED_MINT_CONFETTI,
                KlixWidgetVisualState.SAVED_GENIUS_ORBIT,
                KlixWidgetVisualState.SAVED_HERO_SKY,
                KlixWidgetVisualState.SAVED_CHILL_SUN
            )
        } else {
            listOf(
                KlixWidgetVisualState.SAVED_MINT_CONFETTI,
                KlixWidgetVisualState.SAVED_GENIUS_ORBIT,
                KlixWidgetVisualState.SAVED_CHILL_SUN
            )
        }

        val seed = (
            dayOfYear +
                (hourOfDay.coerceIn(0, 23) / 3) +
                todayRuns.coerceAtLeast(0) +
                (if (solvedChallengeToday) 1 else 0) +
                (if (playedDuelToday) 2 else 0)
            ).coerceAtLeast(0)

        return pool[seed % pool.size]
    }

    /**
     * Computes the next wall-clock timestamp (epoch millis) where time-driven widget
     * state or rotation can change:
     * - Rotation boundaries (03:00, 06:00, 08:00, 09:00, 12:00, 15:00, 16:00, 18:00)
     * - Risk / Last Chance boundaries (20:00, 21:00, 22:00, 23:00)
     * - Midnight rollover (24:00)
     */
    fun computeNextUpdateAtMillis(nowCalendar: Calendar = Calendar.getInstance()): Long {
        val transitionHours = listOf(3, 6, 8, 9, 12, 15, 16, 18, 20, 21, 22, 23, 24)
        val nowMillis = nowCalendar.timeInMillis

        for (targetHour in transitionHours) {
            val candidate = (nowCalendar.clone() as Calendar).apply {
                if (targetHour == 24) {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                } else {
                    set(Calendar.HOUR_OF_DAY, targetHour)
                }
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 2)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.timeInMillis > nowMillis + 1_000L) {
                return candidate.timeInMillis
            }
        }

        return nowMillis + ONE_HOUR_MS
    }
}

