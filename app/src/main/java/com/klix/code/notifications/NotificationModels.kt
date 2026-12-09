package com.klix.code.notifications

enum class NotificationTone(
    val displayName: String,
    val description: String
) {
    UNHINGED_GENZ(
        displayName = "Unhinged GenZ",
        description = "Sarcastic, meme-y & chaotic-good"
    ),
    SARCASTIC_DRY(
        displayName = "Deadpan Dev",
        description = "Dry developer humor, zero fluff"
    ),
    CHILL_LOWKEY(
        displayName = "Chill & Low-Key",
        description = "Gentle check-ins, zero guilt"
    )
}

enum class NotificationCadence(
    val displayName: String,
    val badgeLabel: String,
    val description: String,
    val maxPerWeek: Int,
    val maxPerDay: Int,
    val minGapHours: Int,
    val allowEveningRiskSave: Boolean
) {
    CHILL(
        displayName = "Chill",
        badgeLabel = "Max 3/wk",
        description = "Extra light touch, never spams",
        maxPerWeek = 3,
        maxPerDay = 1,
        minGapHours = 42,
        allowEveningRiskSave = false
    ),
    BALANCED(
        displayName = "Balanced",
        badgeLabel = "Max 1/day",
        description = "Smart daily ping at your active hour + auto backoff",
        maxPerWeek = 7,
        maxPerDay = 1,
        minGapHours = 18,
        allowEveningRiskSave = false
    ),
    STREAK_SAVER(
        displayName = "Streak Saver",
        badgeLabel = "Up to 2/day",
        description = "Adds a late-evening rescue ping only if a 2+ day streak is at risk",
        maxPerWeek = 10,
        maxPerDay = 2,
        minGapHours = 6,
        allowEveningRiskSave = true
    )
}

enum class NotificationScenario {
    STREAK_AT_RISK,
    MILESTONE_TEASE,
    ARENA_QUEST,
    CHALLENGE_DROP,
    COMEBACK_ZERO_STREAK,
    CHILL_VIBE_CHECK
}

enum class NotificationDestination {
    DAILY_CHALLENGES,
    DUEL_ARENA,
    STREAK_DIALOG,
    HOME
}

enum class KlixMascotMood {
    WAVE,
    SLEEP_BLANKET,
    LAPTOP_CODE,
    TIRED_SLUMP,
    CRYING_PLEAD,
    SWEATING_PEEK,
    GRUMPY_ARMS,
    DEADPAN_MUG,
    JUMP_CHEER,
    LIGHTBULB_IDEA,
    HERO_CAPE,
    CHILL_SHADES
}

data class NotificationSettings(
    val enabled: Boolean = true,
    val tone: NotificationTone = NotificationTone.UNHINGED_GENZ,
    val cadence: NotificationCadence = NotificationCadence.BALANCED,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinutes: Int = 22 * 60 + 30,
    val quietEndMinutes: Int = 8 * 60 + 30,
    val snoozedUntilMs: Long = 0L
)

data class NotificationRuntimeState(
    val lastSentAtMs: Long = 0L,
    val lastOpenedAppAtMs: Long = 0L,
    val lastEngagedNotificationAtMs: Long = 0L,
    val sentCountToday: Int = 0,
    val sentTodayDateKey: String = "",
    val sentTimestampsLast7Days: List<Long> = emptyList(),
    val consecutiveUnengagedCount: Int = 0,
    val cooldownUntilMs: Long = 0L,
    val recentCopyIds: List<String> = emptyList(),
    val activeHourCounts: Map<Int, Int> = emptyMap(),
    val primingShown: Boolean = false,
    val primingDeclined: Boolean = false,
    val awaitingEngagementFromLastNotification: Boolean = false,
    val nativePermissionPromptAttempted: Boolean = false,
    val nativePermissionPermanentlyDenied: Boolean = false
)

enum class NotificationSuppressionReason {
    DISABLED,
    SNOOZED,
    BACKOFF_COOLDOWN,
    QUIET_HOURS,
    ALREADY_CLAIMED_TODAY,
    RECENTLY_ACTIVE,
    DAILY_CAP_REACHED,
    WEEKLY_CAP_REACHED,
    MIN_GAP_NOT_MET,
    WAITING_FOR_PREFERRED_HOUR,
    EVENING_SAVE_NOT_ELIGIBLE
}

data class NotificationEvaluationContext(
    val nowMs: Long,
    val todayDateKey: String,
    val hourOfDay: Int,
    val minuteOfHour: Int,
    val dayOfYear: Int,
    val settings: NotificationSettings,
    val runtime: NotificationRuntimeState,
    val streakCount: Int,
    val isClaimedToday: Boolean,
    val millisUntilMidnight: Long,
    val hasRemainingChallenges: Boolean,
    val remainingChallengesCount: Int,
    val arenaPoints: Int,
    val preferredLanguage: String,
    val daysSinceLastAppOpen: Int
)

data class RenderedNotification(
    val copyId: String,
    val scenario: NotificationScenario,
    val tone: NotificationTone,
    val title: String,
    val body: String,
    val ctaLabel: String,
    val mascotMood: KlixMascotMood,
    val destination: NotificationDestination
)

sealed interface NotificationSendDecision {
    data class Send(val notification: RenderedNotification) : NotificationSendDecision
    data class Suppress(val reason: NotificationSuppressionReason) : NotificationSendDecision
}

