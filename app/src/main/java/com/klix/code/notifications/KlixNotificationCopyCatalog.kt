package com.klix.code.notifications

data class NotificationCopyTemplate(
    val id: String,
    val scenario: NotificationScenario,
    val tone: NotificationTone,
    val titleTemplate: String,
    val bodyTemplate: String,
    val ctaLabel: String,
    val mascotMood: KlixMascotMood,
    val destination: NotificationDestination
)

object KlixNotificationCopyCatalog {

    val templates: List<NotificationCopyTemplate> = listOf(
        // =====================================================================
        // UNHINGED_GENZ — STREAK_AT_RISK
        // =====================================================================
        NotificationCopyTemplate(
            id = "gz_risk_01",
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Your {streak}-day streak is sweating rn",
            bodyTemplate = "1 quick run or a 60s Arena round saves it. Don't let it enter its flop era.",
            ctaLabel = "Save Flame",
            mascotMood = KlixMascotMood.SWEATING_PEEK,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "gz_risk_02",
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Klix Bot is literally staring at your {streak}-day streak",
            bodyTemplate = "It's giving \"I'll do it later\" and we both know what happens at midnight.",
            ctaLabel = "Lock In",
            mascotMood = KlixMascotMood.DEADPAN_MUG,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "gz_risk_03",
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Bro really built a {streak}-day streak to ghost it?",
            bodyTemplate = "60 seconds. One Schulte sprint. Zero excuses. Tap in before midnight.",
            ctaLabel = "60s Sprint",
            mascotMood = KlixMascotMood.CRYING_PLEAD,
            destination = NotificationDestination.DUEL_ARENA
        ),
        NotificationCopyTemplate(
            id = "gz_risk_04",
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "POV: your {streak}-day streak watching you scroll",
            bodyTemplate = "2 minutes in {lang} or 1 memory round keeps the streak alive. Respectfully, lock in.",
            ctaLabel = "Keep Streak",
            mascotMood = KlixMascotMood.GRUMPY_ARMS,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),

        // =====================================================================
        // UNHINGED_GENZ — MILESTONE_TEASE
        // =====================================================================
        NotificationCopyTemplate(
            id = "gz_mile_01",
            scenario = NotificationScenario.MILESTONE_TEASE,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "One run away from a {nextStreak}-day streak",
            bodyTemplate = "Do NOT fumble at the 1-yard line. 60s in Klix locks in Day {nextStreak}.",
            ctaLabel = "Claim Day {nextStreak}",
            mascotMood = KlixMascotMood.HERO_CAPE,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "gz_mile_02",
            scenario = NotificationScenario.MILESTONE_TEASE,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Day {nextStreak} badge is literally loading...",
            bodyTemplate = "Finish 1 quick challenge or Arena duel today to unlock the flex.",
            ctaLabel = "Unlock Badge",
            mascotMood = KlixMascotMood.JUMP_CHEER,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),

        // =====================================================================
        // UNHINGED_GENZ — ARENA_QUEST
        // =====================================================================
        NotificationCopyTemplate(
            id = "gz_arena_01",
            scenario = NotificationScenario.ARENA_QUEST,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Side quest unlocked: +50 XP in the Arena",
            bodyTemplate = "60s Block Memory or Schulte sprint. Your {arenaPts} pts are begging for an upgrade.",
            ctaLabel = "Play 60s",
            mascotMood = KlixMascotMood.LIGHTBULB_IDEA,
            destination = NotificationDestination.DUEL_ARENA
        ),
        NotificationCopyTemplate(
            id = "gz_arena_02",
            scenario = NotificationScenario.ARENA_QUEST,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Brain rot check: swap 60s for 1 duel",
            bodyTemplate = "Beat your Arena score ({arenaPts} pts) and claim today's flame while you're at it.",
            ctaLabel = "Enter Arena",
            mascotMood = KlixMascotMood.LAPTOP_CODE,
            destination = NotificationDestination.DUEL_ARENA
        ),
        NotificationCopyTemplate(
            id = "gz_arena_03",
            scenario = NotificationScenario.ARENA_QUEST,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Your pocket Linux is bored out of its mind",
            bodyTemplate = "People carry whole 2kg laptops just to run print('hi'). Flex on them for 60s.",
            ctaLabel = "Speedrun",
            mascotMood = KlixMascotMood.CHILL_SHADES,
            destination = NotificationDestination.DUEL_ARENA
        ),

        // =====================================================================
        // UNHINGED_GENZ — CHALLENGE_DROP
        // =====================================================================
        NotificationCopyTemplate(
            id = "gz_chal_01",
            scenario = NotificationScenario.CHALLENGE_DROP,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Daily Challenges dropped & they're judging you",
            bodyTemplate = "{remainingChallenges} puzzles sitting untouched. Easy XP, zero laptop required.",
            ctaLabel = "Solve One",
            mascotMood = KlixMascotMood.LAPTOP_CODE,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "gz_chal_02",
            scenario = NotificationScenario.CHALLENGE_DROP,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "2-min challenge or let the bug win?",
            bodyTemplate = "No pressure tho (okay maybe a tiny bit). {remainingChallenges} challenges ready in {lang}.",
            ctaLabel = "Squash Bug",
            mascotMood = KlixMascotMood.SWEATING_PEEK,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),

        // =====================================================================
        // UNHINGED_GENZ — COMEBACK_ZERO_STREAK
        // =====================================================================
        NotificationCopyTemplate(
            id = "gz_back_01",
            scenario = NotificationScenario.COMEBACK_ZERO_STREAK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Day 0 streak = clean slate, zero lore baggage",
            bodyTemplate = "Run 1 snippet or a 60s game and pretend the streak never reset.",
            ctaLabel = "Start Fresh",
            mascotMood = KlixMascotMood.WAVE,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "gz_back_02",
            scenario = NotificationScenario.COMEBACK_ZERO_STREAK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Alpine Linux hasn't seen a command in {daysAway}d",
            bodyTemplate = "It's literally living rent-free in your storage. Main character comeback arc starts now.",
            ctaLabel = "Say Hi",
            mascotMood = KlixMascotMood.TIRED_SLUMP,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "gz_back_03",
            scenario = NotificationScenario.COMEBACK_ZERO_STREAK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "We missed you (jk Klix Bot has no feelings)",
            bodyTemplate = "Wait actually it does and it's mildly offended. 60-second coding sprint?",
            ctaLabel = "Comeback",
            mascotMood = KlixMascotMood.DEADPAN_MUG,
            destination = NotificationDestination.DUEL_ARENA
        ),

        // =====================================================================
        // UNHINGED_GENZ — CHILL_VIBE_CHECK
        // =====================================================================
        NotificationCopyTemplate(
            id = "gz_chill_01",
            scenario = NotificationScenario.CHILL_VIBE_CHECK,
            tone = NotificationTone.UNHINGED_GENZ,
            titleTemplate = "Low-key vibe check from Klix Bot",
            bodyTemplate = "Zero pressure—your pocket terminal is still undefeated whenever you wanna ship.",
            ctaLabel = "Open Klix",
            mascotMood = KlixMascotMood.CHILL_SHADES,
            destination = NotificationDestination.STREAK_DIALOG
        ),

        // =====================================================================
        // SARCASTIC_DRY — STREAK_AT_RISK
        // =====================================================================
        NotificationCopyTemplate(
            id = "dry_risk_01",
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.SARCASTIC_DRY,
            titleTemplate = "Status: {streak}-day streak pending deletion",
            bodyTemplate = "One 60-second run prevents a tragic rollback at 00:00. Your call, senior dev.",
            ctaLabel = "Hotfix",
            mascotMood = KlixMascotMood.DEADPAN_MUG,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "dry_risk_02",
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.SARCASTIC_DRY,
            titleTemplate = "Reminder: {streak} days is a terrible number to lose",
            bodyTemplate = "You already compiled harder things today. Take 60s in the Arena and keep the badge.",
            ctaLabel = "Patch It",
            mascotMood = KlixMascotMood.GRUMPY_ARMS,
            destination = NotificationDestination.DUEL_ARENA
        ),

        // =====================================================================
        // SARCASTIC_DRY — MILESTONE_TEASE
        // =====================================================================
        NotificationCopyTemplate(
            id = "dry_mile_01",
            scenario = NotificationScenario.MILESTONE_TEASE,
            tone = NotificationTone.SARCASTIC_DRY,
            titleTemplate = "Day {nextStreak} is 1 commit away",
            bodyTemplate = "Leaving a {streak}-day streak right before Day {nextStreak} feels statistically rude.",
            ctaLabel = "Ship Day {nextStreak}",
            mascotMood = KlixMascotMood.HERO_CAPE,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),

        // =====================================================================
        // SARCASTIC_DRY — ARENA_QUEST & CHALLENGE_DROP
        // =====================================================================
        NotificationCopyTemplate(
            id = "dry_arena_01",
            scenario = NotificationScenario.ARENA_QUEST,
            tone = NotificationTone.SARCASTIC_DRY,
            titleTemplate = "Your {arenaPts} Arena points look suspiciously stagnant",
            bodyTemplate = "One 60s Schulte or Memory round fixes that faster than your IDE indexes.",
            ctaLabel = "Benchmark",
            mascotMood = KlixMascotMood.LIGHTBULB_IDEA,
            destination = NotificationDestination.DUEL_ARENA
        ),
        NotificationCopyTemplate(
            id = "dry_chal_01",
            scenario = NotificationScenario.CHALLENGE_DROP,
            tone = NotificationTone.SARCASTIC_DRY,
            titleTemplate = "{remainingChallenges} unsolved challenges. Zero meetings.",
            bodyTemplate = "Unlike standup, this actually takes 2 minutes and gives you XP.",
            ctaLabel = "Solve Now",
            mascotMood = KlixMascotMood.LAPTOP_CODE,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),

        // =====================================================================
        // SARCASTIC_DRY — COMEBACK_ZERO_STREAK & CHILL_VIBE_CHECK
        // =====================================================================
        NotificationCopyTemplate(
            id = "dry_back_01",
            scenario = NotificationScenario.COMEBACK_ZERO_STREAK,
            tone = NotificationTone.SARCASTIC_DRY,
            titleTemplate = "git log shows {daysAway} days of suspicious silence",
            bodyTemplate = "Fresh 0-day streak, zero tech debt. Run one snippet to restart the clock.",
            ctaLabel = "Restart",
            mascotMood = KlixMascotMood.TIRED_SLUMP,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "dry_chill_01",
            scenario = NotificationScenario.CHILL_VIBE_CHECK,
            tone = NotificationTone.SARCASTIC_DRY,
            titleTemplate = "Quarterly reminder that you have Linux in your pocket",
            bodyTemplate = "No urgency. Just thought your {lang} skills deserved better than doomscrolling.",
            ctaLabel = "Check In",
            mascotMood = KlixMascotMood.CHILL_SHADES,
            destination = NotificationDestination.STREAK_DIALOG
        ),

        // =====================================================================
        // CHILL_LOWKEY — ALL SCENARIOS
        // =====================================================================
        NotificationCopyTemplate(
            id = "chill_risk_01",
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.CHILL_LOWKEY,
            titleTemplate = "Heads up: {streak}-day flame still open today",
            bodyTemplate = "Got 60 seconds? One quick Arena round or snippet run keeps it rolling.",
            ctaLabel = "Quick Run",
            mascotMood = KlixMascotMood.SWEATING_PEEK,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "chill_mile_01",
            scenario = NotificationScenario.MILESTONE_TEASE,
            tone = NotificationTone.CHILL_LOWKEY,
            titleTemplate = "Day {nextStreak} milestone is right there",
            bodyTemplate = "One small challenge today unlocks your {nextStreak}-day streak.",
            ctaLabel = "Claim Day {nextStreak}",
            mascotMood = KlixMascotMood.JUMP_CHEER,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "chill_arena_01",
            scenario = NotificationScenario.ARENA_QUEST,
            tone = NotificationTone.CHILL_LOWKEY,
            titleTemplate = "60-second brain warm-up?",
            bodyTemplate = "Play a chill Schulte or Memory round in Arena—easy points on top of {arenaPts}.",
            ctaLabel = "Play 60s",
            mascotMood = KlixMascotMood.LIGHTBULB_IDEA,
            destination = NotificationDestination.DUEL_ARENA
        ),
        NotificationCopyTemplate(
            id = "chill_chal_01",
            scenario = NotificationScenario.CHALLENGE_DROP,
            tone = NotificationTone.CHILL_LOWKEY,
            titleTemplate = "{remainingChallenges} bite-sized challenges waiting",
            bodyTemplate = "Pick one quick {lang} puzzle when you have two quiet minutes.",
            ctaLabel = "View",
            mascotMood = KlixMascotMood.LAPTOP_CODE,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "chill_back_01",
            scenario = NotificationScenario.COMEBACK_ZERO_STREAK,
            tone = NotificationTone.CHILL_LOWKEY,
            titleTemplate = "Fresh day, clean slate in Klix",
            bodyTemplate = "Whenever you're ready, 1 quick run or mini-game starts a new streak.",
            ctaLabel = "Start",
            mascotMood = KlixMascotMood.WAVE,
            destination = NotificationDestination.DAILY_CHALLENGES
        ),
        NotificationCopyTemplate(
            id = "chill_vibe_01",
            scenario = NotificationScenario.CHILL_VIBE_CHECK,
            tone = NotificationTone.CHILL_LOWKEY,
            titleTemplate = "Quick check-in from Klix Bot",
            bodyTemplate = "Zero pressure today—swipe away if you're busy, or hop in for a 60s puzzle.",
            ctaLabel = "Open",
            mascotMood = KlixMascotMood.SLEEP_BLANKET,
            destination = NotificationDestination.STREAK_DIALOG
        )
    )

    fun selectAndRender(
        scenario: NotificationScenario,
        tone: NotificationTone,
        recentCopyIds: List<String>,
        context: NotificationEvaluationContext
    ): RenderedNotification {
        val exactTonePool = templates.filter { it.scenario == scenario && it.tone == tone }
        val scenarioFallbackPool = if (exactTonePool.isNotEmpty()) {
            exactTonePool
        } else {
            templates.filter { it.scenario == scenario }
        }
        val finalPool = if (scenarioFallbackPool.isNotEmpty()) scenarioFallbackPool else templates

        val freshPool = finalPool.filterNot { it.id in recentCopyIds }
        val activePool = if (freshPool.isNotEmpty()) freshPool else finalPool
        val index = Math.floorMod(context.dayOfYear + context.streakCount + context.runtime.sentCountToday, activePool.size)
        val picked = activePool[index]

        val safeStreak = context.streakCount.coerceAtLeast(0)
        val nextStreak = safeStreak + 1
        val safeDaysAway = context.daysSinceLastAppOpen.coerceAtLeast(1)
        val safeChallenges = context.remainingChallengesCount.coerceAtLeast(1)
        val safeLang = context.preferredLanguage.ifBlank { "Python" }

        fun formatText(raw: String): String = raw
            .replace("{streak}", safeStreak.toString())
            .replace("{nextStreak}", nextStreak.toString())
            .replace("{arenaPts}", context.arenaPoints.toString())
            .replace("{remainingChallenges}", safeChallenges.toString())
            .replace("{lang}", safeLang)
            .replace("{daysAway}", safeDaysAway.toString())

        return RenderedNotification(
            copyId = picked.id,
            scenario = picked.scenario,
            tone = picked.tone,
            title = formatText(picked.titleTemplate),
            body = formatText(picked.bodyTemplate),
            ctaLabel = formatText(picked.ctaLabel),
            mascotMood = picked.mascotMood,
            destination = picked.destination
        )
    }
}

