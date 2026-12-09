package com.klix.code.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.klix.code.data.agent.execution.CommandResult
import com.klix.code.data.agent.execution.ExecutionProvider
import com.klix.code.data.challenges.ChallengeCatalog
import com.klix.code.data.challenges.ChallengeEvaluationOutcome
import com.klix.code.data.challenges.ChallengeEvaluator
import com.klix.code.data.challenges.ChallengeFolderState
import com.klix.code.data.challenges.ChallengeProfileState
import com.klix.code.data.challenges.ChallengeProgress
import com.klix.code.data.challenges.ChallengeRepository
import com.klix.code.data.challenges.ChallengeRepositoryImpl
import com.klix.code.data.challenges.ChallengeRewardEvent
import com.klix.code.data.challenges.ChallengeSubmissionRecord
import com.klix.code.data.challenges.CodingChallenge
import com.klix.code.data.sandbox.SandboxExecutionProvider
import com.klix.code.data.stats.StreakActivityType
import com.klix.code.data.stats.StreakManager
import com.klix.code.widget.KlixWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random

class ChallengeViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ChallengeRepository = ChallengeRepositoryImpl(application),
    private val executionProvider: ExecutionProvider = SandboxExecutionProvider(application),
    private val challenges: List<CodingChallenge> = ChallengeCatalog.dailyChallenges,
    private val scopeOverride: CoroutineScope? = null,
    private val dateKeyProvider: () -> String = { currentLocalDateKey() }
) : AndroidViewModel(application) {

    private val scope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    private val evaluator = ChallengeEvaluator(executionProvider)
    private val catalogById = challenges.associateBy { it.id }

    private var folderState: ChallengeFolderState
    private val _profileState: MutableStateFlow<ChallengeProfileState>
    val profileState: StateFlow<ChallengeProfileState>

    init {
        val loadedProgress = repository.loadProgress()
        val loadedFolder = repository.loadFolderState()
        val (resolvedFolder, changed) = resolveFolderState(
            loadedFolder = loadedFolder,
            progressMap = loadedProgress,
            todayKey = dateKeyProvider()
        )
        folderState = resolvedFolder
        if (changed) {
            repository.saveFolderState(resolvedFolder)
        }
        _profileState = MutableStateFlow(buildProfileState(loadedProgress, folderState))
        profileState = _profileState.asStateFlow()
    }

    private val _activeChallengeId = MutableStateFlow<String?>(null)
    val activeChallengeId: StateFlow<String?> = _activeChallengeId.asStateFlow()

    private val _isVerifying = MutableStateFlow(false)
    val isVerifying: StateFlow<Boolean> = _isVerifying.asStateFlow()

    private val _rewardEvent = MutableStateFlow<ChallengeRewardEvent?>(null)
    val rewardEvent: StateFlow<ChallengeRewardEvent?> = _rewardEvent.asStateFlow()

    private val _runtimeMissingPrompt = MutableStateFlow(false)
    val runtimeMissingPrompt: StateFlow<Boolean> = _runtimeMissingPrompt.asStateFlow()

    private var codePersistJob: Job? = null

    private fun buildProfileState(
        progressMap: Map<String, ChallengeProgress>,
        folder: ChallengeFolderState = folderState
    ): ChallengeProfileState {
        val mergedAll = challenges.associate { challenge ->
            val existing = progressMap[challenge.id]
            val progress = existing ?: ChallengeProgress(
                challengeId = challenge.id,
                trackedCode = challenge.starterCode,
                totalTests = challenge.testCases.size
            )
            challenge.id to progress
        }
        val activeChallenges = folder.activeChallengeIds.mapNotNull { catalogById[it] }
        val activeSolvedIds = activeChallenges
            .map { it.id }
            .filter { id ->
                id in folder.batchCompletedIds ||
                    (folder.cycleNumber == 1 && mergedAll[id]?.isSolved == true)
            }
            .toSet()

        return ChallengeProfileState(
            challenges = activeChallenges,
            progressById = mergedAll,
            totalPoints = mergedAll.values.sumOf { it.pointsEarned },
            solvedCount = activeSolvedIds.size,
            totalSolvedCount = mergedAll.values.count { it.isSolved },
            totalCatalogCount = challenges.size,
            cycleNumber = folder.cycleNumber,
            batchSolvedIds = activeSolvedIds
        )
    }

    private fun resolveFolderState(
        loadedFolder: ChallengeFolderState,
        progressMap: Map<String, ChallengeProgress>,
        todayKey: String
    ): Pair<ChallengeFolderState, Boolean> {
        if (challenges.isEmpty()) {
            return ChallengeFolderState(assignedDateKey = todayKey) to false
        }

        val cycle = loadedFolder.cycleNumber.coerceAtLeast(1)
        val syncedCycleCompleted = buildSet {
            loadedFolder.cycleCompletedIds.filterTo(this) { it in catalogById }
            if (cycle == 1) {
                progressMap.forEach { (id, progress) ->
                    if (progress.isSolved && id in catalogById) add(id)
                }
            }
        }

        val validActiveIds = loadedFolder.activeChallengeIds.filter { it in catalogById }.distinct()
        val syncedBatchCompleted = buildSet {
            loadedFolder.batchCompletedIds.filterTo(this) { it in validActiveIds }
            if (cycle == 1) {
                validActiveIds.forEach { id ->
                    if (progressMap[id]?.isSolved == true) add(id)
                }
            }
        }

        val targetSize = challenges.size.coerceAtMost(DAILY_BATCH_SIZE)
        val isBatchEmptyOrUnderfilled = validActiveIds.isEmpty() || validActiveIds.size < targetSize
        val isBatchCompleted = validActiveIds.isNotEmpty() && validActiveIds.all { it in syncedBatchCompleted }
        val isNewDay = loadedFolder.assignedDateKey.isNotBlank() && loadedFolder.assignedDateKey != todayKey

        if (!isBatchEmptyOrUnderfilled && !isBatchCompleted && !isNewDay) {
            val normalized = loadedFolder.copy(
                assignedDateKey = loadedFolder.assignedDateKey.ifBlank { todayKey },
                activeChallengeIds = validActiveIds,
                batchCompletedIds = syncedBatchCompleted,
                cycleCompletedIds = syncedCycleCompleted,
                cycleNumber = cycle
            )
            return normalized to (normalized != loadedFolder)
        }

        val excludeIds = if (isNewDay || isBatchCompleted) validActiveIds.toSet() else emptySet()
        val nextState = dealNextBatch(
            cycleCompletedIds = syncedCycleCompleted,
            cycleNumber = cycle,
            excludeIds = excludeIds,
            todayKey = todayKey
        )
        return nextState to true
    }

    private fun orderedForCycle(cycle: Int): List<CodingChallenge> {
        if (cycle <= 1 || challenges.size <= 1) return challenges
        return challenges.shuffled(Random(cycle.toLong() * 31337L + 17L))
    }

    private fun dealNextBatch(
        cycleCompletedIds: Set<String>,
        cycleNumber: Int,
        excludeIds: Set<String>,
        todayKey: String
    ): ChallengeFolderState {
        if (challenges.isEmpty()) {
            return ChallengeFolderState(assignedDateKey = todayKey)
        }

        val targetSize = challenges.size.coerceAtMost(DAILY_BATCH_SIZE)
        var nextCycle = cycleNumber.coerceAtLeast(1)
        var remainingCycleCompleted = cycleCompletedIds.filter { it in catalogById }.toSet()

        var pool = orderedForCycle(nextCycle).filter { it.id !in remainingCycleCompleted }
        if (pool.isEmpty()) {
            nextCycle += 1
            remainingCycleCompleted = emptySet()
            pool = orderedForCycle(nextCycle)
        }

        val rotatedPool = if (excludeIds.isNotEmpty()) {
            val pivot = pool.indexOfLast { it.id in excludeIds }
            if (pivot >= 0 && pivot < pool.lastIndex) {
                pool.drop(pivot + 1) + pool.take(pivot + 1)
            } else {
                pool
            }
        } else {
            pool
        }

        val picked = mutableListOf<CodingChallenge>()
        rotatedPool.filter { it.id !in excludeIds }
            .take(targetSize)
            .forEach { picked.add(it) }

        if (picked.size < targetSize) {
            val pickedIds = picked.mapTo(mutableSetOf()) { it.id }
            rotatedPool.filter { it.id !in pickedIds }
                .take(targetSize - picked.size)
                .forEach { picked.add(it); pickedIds.add(it.id) }
        }

        if (picked.size < targetSize) {
            val nextOrdered = orderedForCycle(nextCycle + 1)
            val pickedIds = picked.mapTo(mutableSetOf()) { it.id }
            nextOrdered.filter { it.id !in pickedIds && it.id !in excludeIds }
                .take(targetSize - picked.size)
                .forEach { picked.add(it); pickedIds.add(it.id) }
            if (picked.size < targetSize) {
                nextOrdered.filter { it.id !in pickedIds }
                    .take(targetSize - picked.size)
                    .forEach { picked.add(it) }
            }
        }

        return ChallengeFolderState(
            assignedDateKey = todayKey,
            activeChallengeIds = picked.map { it.id },
            batchCompletedIds = emptySet(),
            cycleCompletedIds = remainingCycleCompleted,
            cycleNumber = nextCycle
        )
    }

    /**
     * Prepares the challenge file inside [workspaceDir]/challenges/<fileName> using tracked code
     * if available (or starter code for a new challenge), marks it active, and returns the [File].
     */
    suspend fun prepareChallengeFile(challengeId: String, workspaceDir: File): File? = withContext(Dispatchers.IO) {
        val challenge = challenges.find { it.id == challengeId } ?: return@withContext null
        val existingProgress = _profileState.value.progressById[challengeId]
        val challengesDir = File(workspaceDir, "challenges").apply { if (!exists()) mkdirs() }
        val targetFile = File(challengesDir, challenge.fileName)

        val codeToUse = when {
            targetFile.exists() -> targetFile.readText(Charsets.UTF_8)
            existingProgress != null && existingProgress.trackedCode.isNotBlank() -> existingProgress.trackedCode
            else -> challenge.starterCode
        }

        if (!targetFile.exists() || targetFile.readText(Charsets.UTF_8) != codeToUse) {
            targetFile.writeText(codeToUse, Charsets.UTF_8)
        }

        val updatedProgress = (existingProgress ?: ChallengeProgress(
            challengeId = challenge.id,
            trackedCode = codeToUse,
            totalTests = challenge.testCases.size
        )).copy(
            trackedCode = codeToUse,
            totalTests = challenge.testCases.size
        )

        updateSingleProgress(updatedProgress, persistNow = true)
        _activeChallengeId.value = challenge.id
        targetFile
    }

    fun getChallengeForUri(uri: Uri?): CodingChallenge? {
        if (uri == null) return null
        val path = uri.path ?: return null
        val normalized = path.replace('\\', '/')
        if (!normalized.contains("/challenges/", ignoreCase = true)) return null
        val fileName = normalized.substringAfterLast('/')
        return challenges.find { it.fileName.equals(fileName, ignoreCase = true) }
    }

    fun setActiveChallenge(challengeId: String?) {
        _activeChallengeId.value = challengeId
    }

    fun onCodeChanged(uri: Uri, newCode: String) {
        val challenge = getChallengeForUri(uri) ?: return
        val current = _profileState.value.progressById[challenge.id] ?: ChallengeProgress(
            challengeId = challenge.id,
            trackedCode = newCode,
            totalTests = challenge.testCases.size
        )
        if (current.trackedCode == newCode) return

        val updated = current.copy(trackedCode = newCode)
        updateSingleProgress(updated, persistNow = false)

        codePersistJob?.cancel()
        codePersistJob = scope.launch(Dispatchers.IO) {
            delay(350)
            repository.saveChallengeProgress(updated)
        }
    }

    fun verifyAndRunChallenge(
        challengeId: String,
        currentCode: String,
        challengeFile: File,
        sandboxWorkingDir: String?,
        onOutputLine: ((String, Boolean) -> Unit)? = null,
        onComplete: ((ChallengeEvaluationOutcome) -> Unit)? = null
    ) {
        val challenge = challenges.find { it.id == challengeId } ?: return
        if (_isVerifying.value) return

        scope.launch {
            _isVerifying.value = true
            try {
                val outcome = evaluator.evaluate(
                    challenge = challenge,
                    code = currentCode,
                    challengeFile = challengeFile,
                    sandboxWorkingDir = sandboxWorkingDir,
                    relativeScriptPath = challenge.relativeWorkspacePath,
                    runUserScriptFirst = true,
                    onOutputLine = onOutputLine
                )

                val didRunRealCode = !outcome.runtimeMissing
                val didEditStarter = currentCode.trim() != challenge.starterCode.trim()
                if (outcome.allPassed || (didRunRealCode && didEditStarter)) {
                    try {
                        StreakManager.recordActivityRun(
                            context = getApplication(),
                            activityType = if (outcome.allPassed) {
                                StreakActivityType.CHALLENGE_COMPLETED
                            } else {
                                StreakActivityType.CODE_RUN
                            }
                        )
                    } catch (_: Exception) {}
                }

                applyEvaluationOutcome(challenge, outcome)
                onComplete?.invoke(outcome)
            } finally {
                _isVerifying.value = false
            }
        }
    }

    /**
     * Observes manual terminal executions (e.g., user ran `python3 challenges/two_sum.py` in Terminal)
     * so output & code are still tracked and verified even outside the Run button.
     */
    fun onTerminalCommandCompleted(
        command: String,
        workingDir: String?,
        stdout: String,
        stderr: String,
        exitCode: Int,
        executionTimeMs: Long,
        workspaceDir: File?,
        onComplete: ((ChallengeEvaluationOutcome) -> Unit)? = null
    ) {
        if (workspaceDir == null) return
        val trimmed = command.trim()
        val matched = challenges
            .sortedByDescending { it.fileName.length }
            .find { ch ->
                val pattern = Regex("(^|[\\s/\\\\\"'])" + Regex.escape(ch.fileName) + "($|[\\s\"'])", RegexOption.IGNORE_CASE)
                pattern.containsMatchIn(trimmed)
            } ?: return

        val challengeFile = File(workspaceDir, matched.relativeWorkspacePath)
        if (!challengeFile.exists()) return

        scope.launch {
            val codeOnDisk = withContext(Dispatchers.IO) {
                try {
                    challengeFile.readText(Charsets.UTF_8)
                } catch (_: Exception) {
                    _profileState.value.progressById[matched.id]?.trackedCode ?: matched.starterCode
                }
            }
            val preCaptured = CommandResult(
                exitCode = exitCode,
                stdout = stdout,
                stderr = stderr,
                executionTimeMs = executionTimeMs
            )
            val outcome = evaluator.evaluate(
                challenge = matched,
                code = codeOnDisk,
                challengeFile = challengeFile,
                sandboxWorkingDir = workingDir,
                relativeScriptPath = matched.relativeWorkspacePath,
                runUserScriptFirst = false,
                preCapturedRunResult = preCaptured
            )
            if (!outcome.runtimeMissing && outcome.allPassed) {
                try {
                    StreakManager.recordActivityRun(
                        context = getApplication(),
                        activityType = StreakActivityType.CHALLENGE_COMPLETED
                    )
                } catch (_: Exception) {}
            }
            applyEvaluationOutcome(matched, outcome)
            onComplete?.invoke(outcome)
        }
    }

    internal fun applyEvaluationOutcome(challenge: CodingChallenge, outcome: ChallengeEvaluationOutcome) {
        if (outcome.runtimeMissing) {
            _runtimeMissingPrompt.value = true
        }

        val current = _profileState.value.progressById[challenge.id] ?: ChallengeProgress(
            challengeId = challenge.id,
            trackedCode = outcome.code,
            totalTests = challenge.testCases.size
        )

        val now = System.currentTimeMillis()
        val wasSolved = current.isSolved
        val nowSolved = wasSolved || outcome.allPassed
        val points = if (nowSolved) challenge.difficulty.points else 0
        val newlySolved = !wasSolved && outcome.allPassed

        val prevFolder = folderState
        val wasSolvedInCurrentRound = challenge.id in prevFolder.batchCompletedIds ||
            (prevFolder.cycleNumber == 1 && wasSolved)
        val newlySolvedInActiveBatch = challenge.id in prevFolder.activeChallengeIds &&
            !wasSolvedInCurrentRound &&
            outcome.allPassed

        var nextFolder = prevFolder
        var folderRefreshedOnBatchComplete = false

        if (outcome.allPassed) {
            val updatedBatchCompleted = if (challenge.id in prevFolder.activeChallengeIds) {
                prevFolder.batchCompletedIds + challenge.id
            } else {
                prevFolder.batchCompletedIds
            }
            var nextCycle = prevFolder.cycleNumber.coerceAtLeast(1)
            var updatedCycleCompleted = prevFolder.cycleCompletedIds + challenge.id
            if (challenges.isNotEmpty() && updatedCycleCompleted.size >= challenges.size) {
                nextCycle += 1
                updatedCycleCompleted = emptySet()
            }

            val batchComplete = prevFolder.activeChallengeIds.isNotEmpty() &&
                prevFolder.activeChallengeIds.all { it in updatedBatchCompleted }

            if (batchComplete) {
                folderRefreshedOnBatchComplete = true
                nextFolder = dealNextBatch(
                    cycleCompletedIds = updatedCycleCompleted,
                    cycleNumber = nextCycle,
                    excludeIds = prevFolder.activeChallengeIds.toSet(),
                    todayKey = dateKeyProvider()
                )
            } else {
                nextFolder = prevFolder.copy(
                    batchCompletedIds = updatedBatchCompleted,
                    cycleCompletedIds = updatedCycleCompleted,
                    cycleNumber = nextCycle
                )
            }
        }

        val record = ChallengeSubmissionRecord(
            timestamp = now,
            code = outcome.code,
            output = outcome.stdout,
            stderr = outcome.stderr,
            exitCode = outcome.exitCode,
            passedTests = outcome.passedCount,
            totalTests = outcome.totalCount,
            solved = outcome.allPassed,
            executionTimeMs = outcome.executionTimeMs
        )

        val updated = current.copy(
            trackedCode = outcome.code,
            lastOutput = outcome.stdout,
            lastStderr = outcome.stderr,
            lastExitCode = outcome.exitCode,
            lastExecutionTimeMs = outcome.executionTimeMs,
            lastRunAt = now,
            passedTests = outcome.passedCount,
            totalTests = outcome.totalCount,
            testResults = outcome.testResults,
            isSolved = nowSolved,
            solvedAt = current.solvedAt ?: if (outcome.allPassed) now else null,
            pointsEarned = points,
            attemptCount = current.attemptCount + 1,
            history = (listOf(record) + current.history).take(ChallengeRepositoryImpl.MAX_HISTORY_PER_CHALLENGE)
        )

        val folderChanged = nextFolder != prevFolder
        folderState = nextFolder
        updateSingleProgress(updated, persistNow = true, folderToPersist = if (folderChanged) nextFolder else null)

        if (newlySolved || newlySolvedInActiveBatch) {
            _rewardEvent.value = ChallengeRewardEvent(
                challenge = challenge,
                pointsAwarded = if (newlySolved) challenge.difficulty.points else 0,
                newTotalPoints = _profileState.value.totalPoints,
                batchCompleted = folderRefreshedOnBatchComplete,
                nextBatchCount = if (folderRefreshedOnBatchComplete) nextFolder.activeChallengeIds.size else 0
            )
        }
    }

    /**
     * Checks if the local calendar date rolled over since the current daily batch was assigned,
     * and rotates the folder to fresh challenges if so.
     */
    fun refreshIfNewDay() {
        val todayKey = dateKeyProvider()
        if (folderState.assignedDateKey == todayKey) return
        val (resolvedFolder, changed) = resolveFolderState(
            loadedFolder = folderState,
            progressMap = _profileState.value.progressById,
            todayKey = todayKey
        )
        if (changed) {
            applyFolderRotation(resolvedFolder)
        }
    }

    /**
     * Rotates the Daily Challenges folder to the next set of unsolved challenges.
     */
    fun refreshDailyChallenges() {
        val nextFolder = dealNextBatch(
            cycleCompletedIds = folderState.cycleCompletedIds,
            cycleNumber = folderState.cycleNumber,
            excludeIds = folderState.activeChallengeIds.toSet(),
            todayKey = dateKeyProvider()
        )
        applyFolderRotation(nextFolder)
    }

    private fun applyFolderRotation(nextFolder: ChallengeFolderState) {
        folderState = nextFolder
        val progressSnapshot = _profileState.value.progressById
        _profileState.value = buildProfileState(progressSnapshot, folderState)
        scope.launch(Dispatchers.IO) {
            repository.saveFolderState(folderState)
            try { KlixWidgets.updateAll(getApplication()) } catch (_: Throwable) {}
        }
    }

    suspend fun resetChallengeToStarter(challengeId: String, workspaceDir: File): String? = withContext(Dispatchers.IO) {
        val challenge = challenges.find { it.id == challengeId } ?: return@withContext null
        val targetFile = File(workspaceDir, challenge.relativeWorkspacePath)
        targetFile.parentFile?.mkdirs()
        targetFile.writeText(challenge.starterCode, Charsets.UTF_8)

        val current = _profileState.value.progressById[challenge.id]
        val updated = (current ?: ChallengeProgress(
            challengeId = challenge.id,
            trackedCode = challenge.starterCode,
            totalTests = challenge.testCases.size
        )).copy(
            trackedCode = challenge.starterCode
        )
        updateSingleProgress(updated, persistNow = true)
        challenge.starterCode
    }

    fun dismissRewardEvent() {
        _rewardEvent.value = null
    }

    fun dismissRuntimeMissingPrompt() {
        _runtimeMissingPrompt.value = false
    }

    private fun updateSingleProgress(
        progress: ChallengeProgress,
        persistNow: Boolean,
        folderToPersist: ChallengeFolderState? = null
    ) {
        val currentMap = _profileState.value.progressById.toMutableMap()
        currentMap[progress.challengeId] = progress
        _profileState.value = buildProfileState(currentMap, folderState)
        if (persistNow) {
            scope.launch(Dispatchers.IO) {
                repository.saveChallengeProgress(progress)
                if (folderToPersist != null) {
                    repository.saveFolderState(folderToPersist)
                }
                if (progress.isSolved) {
                    try { KlixWidgets.updateAll(getApplication()) } catch (_: Throwable) {}
                }
            }
        }
    }

    companion object {
        const val DAILY_BATCH_SIZE = 3

        fun currentLocalDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
