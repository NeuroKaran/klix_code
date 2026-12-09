package com.klix.code.data.stats

import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.challenges.CodingChallenge
import java.io.File
import java.util.Calendar
import java.util.Locale

enum class StreakMissionKind {
    RUN_CODE,
    PLAY_GAME,
    COMPLETE_CHALLENGE
}

/**
 * Single low-friction action recommended to automatically claim today's streak.
 * Intentionally presents ONE concrete step rather than multiple competing choices
 * to minimize cognitive load and decision fatigue.
 */
data class StreakMission(
    val kind: StreakMissionKind,
    val promptLine: String,
    val ctaLabel: String,
    val challengeId: String? = null,
    val arenaGameType: ArenaGameType? = null,
    val schulteGridSize: Int = 3,
    val targetFilePath: String? = null,
    val targetFileName: String? = null
)

object StreakMissionPlanner {

    private val runnableExtensionsToTool = mapOf(
        "py" to "python3",
        "js" to "nodejs",
        "c" to "c",
        "cpp" to "cpp",
        "cc" to "cpp",
        "cxx" to "cpp",
        "sh" to "dash"
    )

    private val ignoredDirectoryNames = setOf(
        ".klix",
        ".git",
        "challenges",
        "arena_sprint",
        "node_modules",
        "__pycache__",
        "build"
    )

    /**
     * Picks exactly ONE friction-free action suited to the user's current environment.
     */
    fun selectMission(
        streakCount: Int,
        dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR),
        isSandboxInstalled: Boolean,
        isPythonInstalled: Boolean,
        openFileName: String? = null,
        openFilePath: String? = null,
        openFileChallenge: CodingChallenge? = null,
        isOpenFileRunnable: Boolean = false,
        workspaceRunnableFile: File? = null,
        unsolvedChallenges: List<CodingChallenge> = emptyList()
    ): StreakMission {
        // 1. Respect current editor context first so there is zero context switch.
        if (openFileName != null) {
            if (openFileChallenge != null) {
                return buildChallengeMission(
                    challenge = openFileChallenge,
                    streakCount = streakCount,
                    isContinuingOpenTab = true
                )
            }
            if (isOpenFileRunnable) {
                return buildRunCodeMission(
                    fileName = openFileName,
                    filePath = openFilePath,
                    streakCount = streakCount
                )
            }
        }

        // 2. On app entry / Home, build only guaranteed-ready, zero-setup-wall candidates.
        val gameMission = buildGameMission(streakCount = streakCount, dayOfYear = dayOfYear)

        val challengeMission = if (isSandboxInstalled && isPythonInstalled && unsolvedChallenges.isNotEmpty()) {
            buildChallengeMission(
                challenge = unsolvedChallenges.first(),
                streakCount = streakCount,
                isContinuingOpenTab = false
            )
        } else {
            null
        }

        val runCodeMission = if (isSandboxInstalled && workspaceRunnableFile != null) {
            buildRunCodeMission(
                fileName = workspaceRunnableFile.name,
                filePath = workspaceRunnableFile.absolutePath,
                streakCount = streakCount
            )
        } else {
            null
        }

        val candidates = listOfNotNull(challengeMission, gameMission, runCodeMission)
        val index = Math.floorMod(dayOfYear, candidates.size)
        return candidates[index]
    }

    /**
     * Scans the active workspace (top level + 1 level deep) for the most recently modified
     * runnable source file whose required toolchain is installed.
     */
    fun findRunnableWorkspaceFile(
        workspaceDir: File?,
        isToolInstalled: (String) -> Boolean
    ): File? {
        if (workspaceDir == null || !workspaceDir.exists() || !workspaceDir.isDirectory) {
            return null
        }

        val candidates = mutableListOf<File>()
        val topEntries = workspaceDir.listFiles() ?: return null
        for (entry in topEntries) {
            if (entry.name.startsWith(".")) continue
            if (entry.isFile) {
                if (isRunnableFile(entry, isToolInstalled)) {
                    candidates.add(entry)
                }
            } else if (entry.isDirectory && entry.name.lowercase(Locale.US) !in ignoredDirectoryNames) {
                entry.listFiles()?.forEach { nested ->
                    if (!nested.name.startsWith(".") && nested.isFile && isRunnableFile(nested, isToolInstalled)) {
                        candidates.add(nested)
                    }
                }
            }
        }

        return candidates.maxByOrNull { it.lastModified() }
    }

    private fun isRunnableFile(file: File, isToolInstalled: (String) -> Boolean): Boolean {
        val ext = file.extension.lowercase(Locale.US)
        val requiredTool = runnableExtensionsToTool[ext] ?: return false
        return isToolInstalled(requiredTool)
    }

    private fun buildChallengeMission(
        challenge: CodingChallenge,
        streakCount: Int,
        isContinuingOpenTab: Boolean
    ): StreakMission {
        val goalPhrase = if (streakCount > 0) "save today's streak." else "start your streak."
        val promptLine = "Solve ${challenge.shortTitle} (~${challenge.estimatedMinutes} min) to $goalPhrase"
        val verb = if (isContinuingOpenTab) "CONTINUE" else "SOLVE"
        return StreakMission(
            kind = StreakMissionKind.COMPLETE_CHALLENGE,
            promptLine = promptLine,
            ctaLabel = "$verb ${challenge.shortTitle.uppercase(Locale.US)}",
            challengeId = challenge.id
        )
    }

    private fun buildGameMission(
        streakCount: Int,
        dayOfYear: Int
    ): StreakMission {
        val goalPhrase = if (streakCount > 0) "save today's streak." else "start your streak."
        val useSchulte = dayOfYear % 2 == 0
        return if (useSchulte) {
            StreakMission(
                kind = StreakMissionKind.PLAY_GAME,
                promptLine = "Play a 60s focus game to $goalPhrase",
                ctaLabel = "PLAY 60S FOCUS",
                arenaGameType = ArenaGameType.SCHULTE_TABLE,
                schulteGridSize = 3
            )
        } else {
            StreakMission(
                kind = StreakMissionKind.PLAY_GAME,
                promptLine = "Play 1 memory round to $goalPhrase",
                ctaLabel = "PLAY MEMORY GAME",
                arenaGameType = ArenaGameType.BLOCK_MEMORY
            )
        }
    }

    private fun buildRunCodeMission(
        fileName: String,
        filePath: String?,
        streakCount: Int
    ): StreakMission {
        val goalPhrase = if (streakCount > 0) "save today's streak." else "start your streak."
        return StreakMission(
            kind = StreakMissionKind.RUN_CODE,
            promptLine = "Run $fileName once to $goalPhrase",
            ctaLabel = "RUN ${fileName.uppercase(Locale.US)}",
            targetFilePath = filePath,
            targetFileName = fileName
        )
    }
}

