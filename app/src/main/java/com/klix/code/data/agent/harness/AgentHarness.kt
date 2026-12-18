package com.klix.code.data.agent.harness

import android.net.Uri
import com.klix.code.data.agent.model.DiscoveredModel
import com.klix.code.data.agent.model.ModelDiscoveryRepository
import com.klix.code.data.agent.model.ModelProvider
import com.klix.code.data.agent.model.ProviderSettings
import com.klix.code.data.agent.provider.ApiError
import com.klix.code.data.agent.provider.ChatAttachment
import com.klix.code.data.agent.provider.ChatMessage
import com.klix.code.data.agent.provider.MessageRole
import com.klix.code.data.agent.provider.ModelProviderAdapter
import com.klix.code.data.agent.provider.ProviderAdapterFactory
import com.klix.code.data.agent.provider.ProviderTurnRequest
import com.klix.code.data.agent.provider.ToolMode
import com.klix.code.data.agent.session.TaggedFileItem
import com.klix.code.data.agent.tools.AgentTools
import com.klix.code.data.agent.tools.ToolCallRequest
import com.klix.code.data.agent.tools.ToolCallResult
import com.klix.code.data.agent.tools.WorkspaceToolExecutor
import com.klix.code.data.model.FileDiff
import com.klix.code.data.security.KeyManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HarnessStatus {
    IDLE,
    THINKING,
    AWAITING_APPROVAL,
    EXECUTING_TOOL,
    COMPLETED,
    ERROR
}

data class PendingApproval(
    val toolCall: ToolCallRequest,
    val diff: FileDiff? = null,
    val promptMessage: String,
    val questionOptions: List<String>? = null,
    val allowMultiple: Boolean = false
)

data class PendingQuestion(
    val toolCall: ToolCallRequest,
    val question: String,
    val options: List<String>,
    val allowMultiple: Boolean = false
)

class AgentHarness(
    private val toolExecutor: WorkspaceToolExecutor,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default),
    val keyManager: KeyManager? = null,
    val modelDiscoveryRepository: ModelDiscoveryRepository = ModelDiscoveryRepository(keyManager),
    private val adapterProvider: (ModelProvider) -> ModelProviderAdapter = { ProviderAdapterFactory.getAdapter(it) }
) {

    companion object {
        const val MAX_TURNS_PER_TASK = 25
        const val MAX_AUTO_CORRECTIONS = 3
        const val COMPACTION_MESSAGE_THRESHOLD = 24
        const val COMPACTION_TOKEN_THRESHOLD = 48_000
        const val MAX_IDENTICAL_TOOL_CALLS = 3
        const val MAX_CONSECUTIVE_LOOP_BREAKS = 2
        const val MAX_SUBAGENT_REPORT_CHARS = 6_000

        private val STATIC_SYSTEM_PROMPT = """
            |<role>
            |You are Klix AI, an expert software engineer inside KlixCode, a mobile-first Android IDE.
            |</role>
            |
            |<tool_use_policy>
            |1. Direct Reply First: For greetings, casual chat, acknowledgements, or general programming questions that do not ask about the local workspace, respond directly in plain text without calling any tools.
            |2. Use Context Before Probing: Inspect <workspace_context> (workspace file index, active editor file, and @-tagged resources) first. Do NOT call list_dir or read_file on paths already shown in full unless a file changed or was truncated.
            |3. Batch Independent Reads: When multiple files or directories must be inspected, invoke independent read-only tools (read_file, list_dir, search_files) in parallel in a single turn. Use list_dir with depth (1..3) to map nested folders in one call.
            |4. Targeted Reading & Symbol Search: Use search_files to locate symbols before reading files; pass start_line and end_line to read_file for large files.
            |5. Avoid Redundant Loops: Never repeat an identical tool call if nothing in the workspace changed. If a tool fails twice, inspect the error and adjust strategy or ask the user via ask_question.
            |6. Subagent Discipline: Reserve invoke_subagent strictly for broad multi-file research (>4 files) that would bloat context. Never spawn subagents for greetings, simple lookups, or single-file edits.
            |</tool_use_policy>
            |
            |<editing_and_verification>
            |1. Inspect before modifying: Never guess file paths or content.
            |2. Prefer surgical edits: Use edit_file (with start_line/end_line when helpful) or multi_replace_file_content over full-file write_file rewrites on existing files.
            |3. Workspace paths must be relative to the workspace root without leading slashes (e.g., 'app/src/Main.kt').
            |4. Automated verification checks syntax/compilation after edits; if verification errors are reported, inspect the exact lines and fix them.
            |</editing_and_verification>
            |
            |<response_style>
            |Keep responses crisp, structured, and easy to scan on mobile screens. Skip conversational filler before tool calls.
            |</response_style>
        """.trimMargin()
    }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _status = MutableStateFlow(HarnessStatus.IDLE)
    val status: StateFlow<HarnessStatus> = _status.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>("Ready")
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _pendingApproval = MutableStateFlow<PendingApproval?>(null)
    val pendingApproval: StateFlow<PendingApproval?> = _pendingApproval.asStateFlow()

    private val _pendingQuestion = MutableStateFlow<PendingQuestion?>(null)
    val pendingQuestion: StateFlow<PendingQuestion?> = _pendingQuestion.asStateFlow()

    private val _totalPromptTokens = MutableStateFlow(0)
    val totalPromptTokens: StateFlow<Int> = _totalPromptTokens.asStateFlow()

    private val _totalCompletionTokens = MutableStateFlow(0)
    val totalCompletionTokens: StateFlow<Int> = _totalCompletionTokens.asStateFlow()

    private val _totalCachedTokens = MutableStateFlow(0)
    val totalCachedTokens: StateFlow<Int> = _totalCachedTokens.asStateFlow()

    private val _availableModels = MutableStateFlow<List<DiscoveredModel>>(emptyList())
    val availableModels: StateFlow<List<DiscoveredModel>> = _availableModels.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    suspend fun refreshAvailableModels(forceRefresh: Boolean = false): List<DiscoveredModel> {
        _isFetchingModels.value = true
        return try {
            val models = modelDiscoveryRepository.getAvailableModels(
                provider = currentSettings.activeProvider,
                apiKey = currentApiKey,
                customEndpoint = currentSettings.customEndpointUrl,
                forceRefresh = forceRefresh
            )
            _availableModels.value = models
            models
        } finally {
            _isFetchingModels.value = false
        }
    }

    suspend fun fetchModelsForProvider(
        provider: ModelProvider,
        apiKey: String?,
        customEndpoint: String? = null,
        forceRefresh: Boolean = false
    ): List<DiscoveredModel> {
        _isFetchingModels.value = true
        return try {
            val key = apiKey ?: (if (provider == currentSettings.activeProvider) currentApiKey else keyManager?.getApiKey(provider)) ?: ""
            val models = modelDiscoveryRepository.getAvailableModels(
                provider = provider,
                apiKey = key,
                customEndpoint = customEndpoint ?: currentSettings.customEndpointUrl,
                forceRefresh = forceRefresh
            )
            _availableModels.value = models
            models
        } finally {
            _isFetchingModels.value = false
        }
    }

    var onSessionUpdated: ((messages: List<ChatMessage>, promptTokens: Int, completionTokens: Int) -> Unit)? = null
    private val detectedTaggedContext = mutableMapOf<String, String>()

    private var activeJob: Job? = null
    private var currentWorkspaceUri: Uri? = null
    private var currentWorkspaceName: String = "Workspace"
    private var activeFileName: String? = null
    private var activeFileContent: String? = null
    private var workspaceFilesSnapshot: List<TaggedFileItem> = emptyList()

    private var currentSettings: ProviderSettings = ProviderSettings()
    private var currentApiKey: String = ""

    // Batch state for parallel/sequential tool calls within a single model turn
    private val currentBatchResults = mutableListOf<ToolCallResult>()
    private val remainingPendingTools = mutableListOf<ToolCallRequest>()
    private var currentTurnCount = 0
    private var autoCorrectionAttempts = 0
    private val modifiedFilesInCurrentTask = mutableSetOf<String>()

    // Per-task efficiency & loop-protection state
    private var currentTurnPolicy = TurnExecutionPolicy(
        intent = TurnIntent.WORKSPACE_TASK,
        toolMode = ToolMode.AUTO,
        adaptiveThinkingBudget = 2048,
        includeWorkspaceSnapshot = true,
        skipTagResolution = false
    )
    private var lastTurnPromptTokens = 0
    private val taskReadCache = mutableMapOf<String, ToolCallResult>()
    private val taskToolCallCounts = mutableMapOf<String, Int>()
    private var consecutiveLoopBreaks = 0
    private var forceNoToolsNextTurn = false

    init {
        toolExecutor.subagentRunner = { task, maxTurns ->
            runSubagentSession(task, maxTurns)
        }
    }

    fun updateContext(
        workspaceUri: Uri?,
        workspaceName: String,
        activeFileName: String? = null,
        activeFileContent: String? = null,
        workspaceFiles: List<TaggedFileItem>? = null
    ) {
        this.currentWorkspaceUri = workspaceUri
        this.currentWorkspaceName = workspaceName
        this.activeFileName = activeFileName
        this.activeFileContent = activeFileContent
        if (workspaceFiles != null) {
            this.workspaceFilesSnapshot = workspaceFiles
        }
    }

    fun updateWorkspaceFiles(files: List<TaggedFileItem>) {
        this.workspaceFilesSnapshot = files
    }

    fun configureProvider(settings: ProviderSettings, apiKey: String, autoRefresh: Boolean = true) {
        val providerChanged = this.currentSettings.activeProvider != settings.activeProvider
        val keyChanged = this.currentApiKey != apiKey
        this.currentSettings = settings
        this.currentApiKey = apiKey

        if (autoRefresh && (providerChanged || keyChanged || _availableModels.value.isEmpty())) {
            scope.launch {
                refreshAvailableModels(forceRefresh = keyChanged)
            }
        }
    }

    fun restoreSession(messages: List<ChatMessage>, promptTokens: Int, completionTokens: Int) {
        cancelTask()
        _messages.value = messages
        _totalPromptTokens.value = promptTokens
        _totalCompletionTokens.value = completionTokens
        _totalCachedTokens.value = 0
        resetTaskRuntimeState()
        _pendingQuestion.value = null
        _status.value = HarnessStatus.IDLE
        _statusMessage.value = "Ready"
    }

    private fun resetTaskRuntimeState() {
        currentTurnCount = 0
        autoCorrectionAttempts = 0
        lastTurnPromptTokens = 0
        modifiedFilesInCurrentTask.clear()
        detectedTaggedContext.clear()
        taskReadCache.clear()
        taskToolCallCounts.clear()
        consecutiveLoopBreaks = 0
        forceNoToolsNextTurn = false
    }

    private fun notifySessionUpdated() {
        onSessionUpdated?.invoke(_messages.value, _totalPromptTokens.value, _totalCompletionTokens.value)
    }

    private suspend fun resolveTaggedResources(userPrompt: String) {
        val tagRegex = Regex("""@([a-zA-Z0-9_.\-/]+)""")
        val matched = tagRegex.findAll(userPrompt).map { it.groupValues[1].trim() }.distinct().toList()
        if (matched.isEmpty() || currentWorkspaceUri == null) return

        for (tag in matched) {
            val cleanTag = tag.trim().removePrefix("./").removePrefix("/")
            val fileReq = ToolCallRequest(
                id = "tag_read_${cleanTag.hashCode()}",
                name = "read_file",
                rawArguments = "{\"path\": \"$cleanTag\"}",
                parsedArguments = mapOf("path" to cleanTag)
            )
            val fileRes = toolExecutor.execute(currentWorkspaceUri, fileReq, dryRunWrite = false)
            if (fileRes.isSuccess && fileRes.output.isNotBlank()) {
                val lines = fileRes.output.lines()
                val truncatedOutput = if (lines.size > 200) {
                    lines.take(200).joinToString("\n") + "\n... (truncated, ${lines.size} total lines)"
                } else {
                    fileRes.output
                }
                detectedTaggedContext[cleanTag] = truncatedOutput
            } else {
                val dirReq = ToolCallRequest(
                    id = "tag_dir_${cleanTag.hashCode()}",
                    name = "list_dir",
                    rawArguments = "{\"path\": \"$cleanTag\"}",
                    parsedArguments = mapOf("path" to cleanTag)
                )
                val dirRes = toolExecutor.execute(currentWorkspaceUri, dirReq, dryRunWrite = false)
                if (dirRes.isSuccess && dirRes.output.isNotBlank()) {
                    detectedTaggedContext[cleanTag] = "[Directory Listing]\n${dirRes.output}"
                }
            }
        }
    }

    fun postAssistantInfo(message: String) {
        val infoMsg = ChatMessage(
            role = MessageRole.ASSISTANT,
            content = message
        )
        _messages.value = _messages.value + infoMsg
        notifySessionUpdated()
    }

    fun startTask(
        userPrompt: String,
        command: String? = null,
        attachments: List<ChatAttachment> = emptyList()
    ) {
        if (userPrompt.isBlank() && attachments.isEmpty()) return
        if (currentApiKey.isBlank()) {
            _status.value = HarnessStatus.ERROR
            _statusMessage.value = "No API key configured for ${currentSettings.activeProvider.displayName}. Please configure it in Agent Settings."
            val errorMsg = ChatMessage(
                role = MessageRole.ASSISTANT,
                content = "API key missing for ${currentSettings.activeProvider.displayName}. Please open Agent Settings (gear icon) and add your API key."
            )
            _messages.value = _messages.value + errorMsg
            notifySessionUpdated()
            return
        }

        resetTaskRuntimeState()
        currentBatchResults.clear()
        remainingPendingTools.clear()

        currentTurnPolicy = TurnPolicyClassifier.classify(
            userPrompt = userPrompt,
            attachments = attachments,
            command = command,
            defaultThinkingBudget = currentSettings.thinkingBudget
        )

        val userMessage = ChatMessage(
            role = MessageRole.USER,
            content = userPrompt,
            command = command,
            attachments = attachments
        )
        _messages.value = _messages.value + userMessage
        notifySessionUpdated()

        activeJob = scope.launch {
            _status.value = HarnessStatus.THINKING
            if (currentTurnPolicy.skipTagResolution) {
                _statusMessage.value = "Thinking..."
            } else {
                _statusMessage.value = if (attachments.isNotEmpty()) {
                    "Analyzing attachments & project context..."
                } else {
                    "Preparing context..."
                }
                resolveTaggedResources(userPrompt)
            }
            runOrchestrationLoop()
        }
    }

    fun approvePendingTool(selectedAnswers: List<String>? = null) {
        val pending = _pendingApproval.value ?: return
        _pendingApproval.value = null

        val cleanName = pending.toolCall.name.removePrefix("default_api:").trim()
        if (cleanName == "ask_question") {
            val answersToUse = if (!selectedAnswers.isNullOrEmpty()) {
                selectedAnswers
            } else {
                listOf(pending.questionOptions?.firstOrNull() ?: "Confirmed")
            }
            answerQuestion(answersToUse)
            return
        }

        activeJob = scope.launch {
            _status.value = HarnessStatus.EXECUTING_TOOL
            _statusMessage.value = "Executing $cleanName..."

            val result = toolExecutor.execute(
                rootTreeUri = currentWorkspaceUri,
                toolCall = pending.toolCall,
                dryRunWrite = false
            )

            onToolExecutedSideEffects(cleanName, pending.toolCall, result)
            currentBatchResults.add(result)
            processNextToolInBatch()
        }
    }

    fun rejectPendingTool(reason: String = "User rejected tool execution.") {
        val pending = _pendingApproval.value ?: return
        _pendingApproval.value = null

        val cleanName = pending.toolCall.name.removePrefix("default_api:").trim()
        if (cleanName == "ask_question") {
            rejectPendingQuestion(reason)
            return
        }

        val result = ToolCallResult(
            toolCallId = pending.toolCall.id,
            name = pending.toolCall.name,
            isSuccess = false,
            output = "",
            error = reason
        )

        currentBatchResults.add(result)
        activeJob = scope.launch {
            processNextToolInBatch()
        }
    }

    fun answerQuestion(answers: List<String>) {
        val pending = _pendingQuestion.value ?: return
        _pendingQuestion.value = null
        _pendingApproval.value = null

        val answerText = if (answers.isEmpty()) "No option selected" else answers.joinToString(", ")
        val result = ToolCallResult(
            toolCallId = pending.toolCall.id,
            name = pending.toolCall.name,
            isSuccess = true,
            output = "User selected: $answerText"
        )
        currentBatchResults.add(result)
        activeJob = scope.launch {
            processNextToolInBatch()
        }
    }

    fun rejectPendingQuestion(reason: String = "User declined to answer question.") {
        val pending = _pendingQuestion.value ?: return
        _pendingQuestion.value = null
        _pendingApproval.value = null

        val result = ToolCallResult(
            toolCallId = pending.toolCall.id,
            name = pending.toolCall.name,
            isSuccess = false,
            output = "",
            error = reason
        )
        currentBatchResults.add(result)
        activeJob = scope.launch {
            processNextToolInBatch()
        }
    }

    fun compactHistory() {
        val compacted = ContextBudgetManager.compactBoundarySafe(
            current = _messages.value,
            modifiedFiles = modifiedFilesInCurrentTask,
            preserveLastCount = 4
        )
        if (compacted !== _messages.value && compacted.size < _messages.value.size) {
            _messages.value = compacted
            notifySessionUpdated()
        }
    }

    fun cancelTask() {
        activeJob?.cancel()
        currentBatchResults.clear()
        remainingPendingTools.clear()
        _status.value = HarnessStatus.IDLE
        _statusMessage.value = "Task cancelled by user."
        _pendingApproval.value = null
        _pendingQuestion.value = null
    }

    /**
     * Retries the last user message by removing the error response and re-submitting.
     * Returns true if a retry was initiated, false if there was nothing to retry.
     */
    fun retryLastMessage(): Boolean {
        val currentMessages = _messages.value
        val lastUserIndex = currentMessages.indexOfLast { it.role == MessageRole.USER && it.toolResults.isEmpty() }
        if (lastUserIndex < 0) return false

        val lastUserMessage = currentMessages[lastUserIndex]

        _messages.value = currentMessages.subList(0, lastUserIndex)
        _status.value = HarnessStatus.IDLE
        _statusMessage.value = null

        startTask(lastUserMessage.content, lastUserMessage.command, lastUserMessage.attachments)
        return true
    }

    fun clearHistory() {
        cancelTask()
        _messages.value = emptyList()
        _totalPromptTokens.value = 0
        _totalCompletionTokens.value = 0
        _totalCachedTokens.value = 0
        resetTaskRuntimeState()
        _status.value = HarnessStatus.IDLE
        _statusMessage.value = "Chat reset."
        _pendingQuestion.value = null
        notifySessionUpdated()
    }

    internal fun buildSystemPrompt(): String = STATIC_SYSTEM_PROMPT

    private fun buildTurnTools(): List<com.klix.code.data.agent.tools.ToolDefinition> {
        // On the very first message of a pure conversational greeting, omit tool declarations entirely
        // to save schema tokens; on ongoing multi-turn chats keep tool declarations stable for KV-cache
        // while locking toolMode = NONE.
        if (currentTurnPolicy.intent == TurnIntent.CONVERSATIONAL && _messages.value.size <= 1) {
            return emptyList()
        }
        return TurnPolicyClassifier.toolsForWorkspace(hasWorkspace = currentWorkspaceUri != null)
    }

    private fun buildWireMessagesForTurn(
        systemPrompt: String,
        turnTools: List<com.klix.code.data.agent.tools.ToolDefinition>
    ): List<ChatMessage> {
        val workspaceBlock = if (currentTurnPolicy.includeWorkspaceSnapshot) {
            ContextBudgetManager.buildWorkspaceContextBlock(
                workspaceName = currentWorkspaceName,
                hasWorkspaceUri = currentWorkspaceUri != null,
                workspaceFiles = workspaceFilesSnapshot,
                activeFileName = activeFileName,
                activeFileContent = activeFileContent,
                taggedContext = detectedTaggedContext
            )
        } else {
            null
        }

        var wireMessages = ContextBudgetManager.projectForWire(
            history = _messages.value,
            workspaceContextBlock = workspaceBlock
        )

        val estimatedTokens = ContextBudgetManager.estimateContextTokens(systemPrompt, wireMessages, turnTools)
        val activeContextTokens = maxOf(lastTurnPromptTokens, estimatedTokens)
        if (activeContextTokens > COMPACTION_TOKEN_THRESHOLD || wireMessages.size > COMPACTION_MESSAGE_THRESHOLD) {
            wireMessages = ContextBudgetManager.compactBoundarySafe(
                current = wireMessages,
                modifiedFiles = modifiedFilesInCurrentTask,
                preserveLastCount = 6
            )
        }

        return wireMessages
    }

    private fun runOrchestrationLoop() {
        currentTurnCount++
        if (currentTurnCount > MAX_TURNS_PER_TASK) {
            _status.value = HarnessStatus.COMPLETED
            _statusMessage.value = "Reached turn limit ($MAX_TURNS_PER_TASK turns)."
            val warningMsg = ChatMessage(
                role = MessageRole.ASSISTANT,
                content = "Task reached maximum turn budget ($MAX_TURNS_PER_TASK turns). Please review the actions taken above and continue with a new instruction if needed."
            )
            _messages.value = _messages.value + warningMsg
            notifySessionUpdated()
            return
        }

        activeJob = scope.launch {
            try {
                _status.value = HarnessStatus.THINKING
                _statusMessage.value = "Thinking..."

                val adapter = adapterProvider(currentSettings.activeProvider)
                val systemPrompt = buildSystemPrompt()
                val turnTools = buildTurnTools()
                val effectiveToolMode = if (forceNoToolsNextTurn) ToolMode.NONE else currentTurnPolicy.toolMode
                val effectiveThinkingBudget = if (currentTurnCount == 1) {
                    currentTurnPolicy.adaptiveThinkingBudget
                } else {
                    currentSettings.thinkingBudget
                }
                val wireMessages = buildWireMessagesForTurn(systemPrompt, turnTools)

                val turnRequest = ProviderTurnRequest(
                    systemPrompt = systemPrompt,
                    messages = wireMessages,
                    tools = turnTools,
                    model = currentSettings.activeModel,
                    apiKey = currentApiKey,
                    customEndpoint = if (currentSettings.activeProvider == ModelProvider.CUSTOM_OPENAI_COMPATIBLE) {
                        currentSettings.customEndpointUrl
                    } else null,
                    temperature = currentSettings.temperature,
                    thinkingBudget = effectiveThinkingBudget,
                    toolMode = effectiveToolMode
                )

                val response = adapter.sendTurn(turnRequest)
                forceNoToolsNextTurn = false

                lastTurnPromptTokens = response.promptTokens
                _totalPromptTokens.value += response.promptTokens
                _totalCompletionTokens.value += response.completionTokens
                _totalCachedTokens.value += response.cachedPromptTokens

                val assistantMsg = ChatMessage(
                    role = MessageRole.ASSISTANT,
                    content = response.textResponse ?: "",
                    thought = response.thoughtResponse,
                    thoughtSignature = response.thoughtSignature,
                    toolCalls = response.toolCalls
                )
                _messages.value = _messages.value + assistantMsg
                notifySessionUpdated()

                if (response.toolCalls.isEmpty()) {
                    val hasVerifiableEdits = modifiedFilesInCurrentTask.any { isVerifiableExtension(it) }
                    if (currentSettings.autoVerifyEdits && hasVerifiableEdits && autoCorrectionAttempts < MAX_AUTO_CORRECTIONS) {
                        _status.value = HarnessStatus.EXECUTING_TOOL
                        _statusMessage.value = "Verifying workspace changes..."

                        val verificationError = toolExecutor.verifyWorkspace(currentWorkspaceUri, modifiedFilesInCurrentTask)
                        if (verificationError != null) {
                            autoCorrectionAttempts++
                            _status.value = HarnessStatus.THINKING
                            _statusMessage.value = "Self-correcting verification errors ($autoCorrectionAttempts/$MAX_AUTO_CORRECTIONS)..."

                            val feedbackMsg = ChatMessage(
                                role = MessageRole.USER,
                                content = "[Automated Verification Feedback]\nVerification detected the following error(s) after code modifications:\n```\n$verificationError\n```\nPlease inspect the error(s) and apply a fix using 'edit_file' or 'multi_replace_file_content'."
                            )
                            _messages.value = _messages.value + feedbackMsg
                            notifySessionUpdated()

                            runOrchestrationLoop()
                            return@launch
                        }
                    }

                    _status.value = HarnessStatus.COMPLETED
                    _statusMessage.value = if (hasVerifiableEdits && currentSettings.autoVerifyEdits) "Done (Verified)" else "Done"
                    notifySessionUpdated()
                    return@launch
                }

                currentBatchResults.clear()
                remainingPendingTools.clear()
                remainingPendingTools.addAll(response.toolCalls)

                processNextToolInBatch()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _status.value = HarnessStatus.ERROR

                val apiError = when (e) {
                    is ApiError -> e
                    else -> ApiError.fromException(
                        providerName = currentSettings.activeProvider.displayName,
                        cause = e
                    )
                }

                val friendlyMessage = apiError.message ?: "Something went wrong. Please try again."
                val statusHint = when (apiError) {
                    is ApiError.Unauthorized -> "Invalid API key"
                    is ApiError.ModelNotFound -> "Model unavailable"
                    is ApiError.RateLimited -> "Rate limited"
                    is ApiError.ServiceOverloaded -> "Server busy"
                    is ApiError.NetworkError -> "Connection error"
                    else -> "Error"
                }
                _statusMessage.value = statusHint

                val errorMsg = ChatMessage(
                    role = MessageRole.ASSISTANT,
                    content = friendlyMessage
                )
                _messages.value = _messages.value + errorMsg
                notifySessionUpdated()
            }
        }
    }

    private suspend fun processNextToolInBatch() {
        while (remainingPendingTools.isNotEmpty()) {
            val firstCall = remainingPendingTools.first()
            val firstCleanName = firstCall.name.removePrefix("default_api:").trim()

            // Interactive user question always executes one at a time and pauses for UI answer
            if (firstCleanName == "ask_question") {
                remainingPendingTools.removeAt(0)
                val question = firstCall.parsedArguments["question"] ?: "Clarification needed"
                val options = AgentTools.parseStringList(firstCall.parsedArguments["options"])
                val allowMultiple = firstCall.parsedArguments["allow_multiple"]?.toBoolean() ?: false

                _status.value = HarnessStatus.AWAITING_APPROVAL
                _statusMessage.value = "Awaiting response: $question"
                val pendingQ = PendingQuestion(
                    toolCall = firstCall,
                    question = question,
                    options = options,
                    allowMultiple = allowMultiple
                )
                _pendingQuestion.value = pendingQ
                _pendingApproval.value = PendingApproval(
                    toolCall = firstCall,
                    diff = null,
                    promptMessage = question,
                    questionOptions = options,
                    allowMultiple = allowMultiple
                )
                return
            }

            // Collect contiguous auto-approved read-only calls for parallel execution
            if (isAutoApprovedReadOnly(firstCleanName)) {
                val parallelBatch = mutableListOf<ToolCallRequest>()
                while (remainingPendingTools.isNotEmpty()) {
                    val peek = remainingPendingTools.first()
                    val peekClean = peek.name.removePrefix("default_api:").trim()
                    if (!isAutoApprovedReadOnly(peekClean)) break
                    parallelBatch.add(remainingPendingTools.removeAt(0))
                }

                _status.value = HarnessStatus.EXECUTING_TOOL
                _statusMessage.value = if (parallelBatch.size == 1) {
                    "Running $firstCleanName..."
                } else {
                    "Running ${parallelBatch.size} read tools in parallel..."
                }

                val batchResults = executeReadOnlyBatch(parallelBatch)
                currentBatchResults.addAll(batchResults)
                continue
            }

            // Non-read-only or approval-gated tool: process next tool sequentially
            val toolCall = remainingPendingTools.removeAt(0)
            val cleanName = toolCall.name.removePrefix("default_api:").trim()
            val callKey = buildCanonicalToolKey(cleanName, toolCall)
            val callCount = (taskToolCallCounts[callKey] ?: 0) + 1
            taskToolCallCounts[callKey] = callCount

            if (callCount > MAX_IDENTICAL_TOOL_CALLS) {
                consecutiveLoopBreaks++
                if (consecutiveLoopBreaks >= MAX_CONSECUTIVE_LOOP_BREAKS) {
                    forceNoToolsNextTurn = true
                }
                currentBatchResults.add(
                    ToolCallResult(
                        toolCallId = toolCall.id,
                        name = toolCall.name,
                        isSuccess = false,
                        output = "",
                        error = "Loop guard: '$cleanName' has been repeated $callCount times with identical arguments. Do not repeat this call; change strategy or explain the blocker to the user."
                    )
                )
                continue
            }

            val isDestructive = AgentTools.isDestructive(cleanName)
            val requiresApproval = if (isDestructive) {
                !currentSettings.autoApproveWriteTools
            } else {
                !currentSettings.autoApproveReadTools
            }

            if (requiresApproval) {
                val previewResult = if (cleanName in listOf("write_file", "edit_file", "multi_replace_file_content", "multi_replace")) {
                    toolExecutor.execute(currentWorkspaceUri, toolCall, dryRunWrite = true)
                } else null

                val promptMsg = when (cleanName) {
                    "write_file" -> "Proposing to write file '${toolCall.parsedArguments["path"]}'"
                    "edit_file" -> "Proposing targeted edit on '${toolCall.parsedArguments["path"]}'"
                    "multi_replace_file_content", "multi_replace" -> "Proposing multi-chunk edits on '${toolCall.parsedArguments["path"]}'"
                    "run_command" -> "Proposing shell command: `${toolCall.parsedArguments["command"]}`"
                    else -> "Approval needed to execute '$cleanName'"
                }

                _status.value = HarnessStatus.AWAITING_APPROVAL
                _statusMessage.value = "Awaiting approval for $cleanName"
                _pendingApproval.value = PendingApproval(
                    toolCall = toolCall,
                    diff = previewResult?.proposedDiff,
                    promptMessage = promptMsg
                )
                return
            } else {
                _status.value = HarnessStatus.EXECUTING_TOOL
                _statusMessage.value = "Running $cleanName..."

                val result = toolExecutor.execute(
                    rootTreeUri = currentWorkspaceUri,
                    toolCall = toolCall,
                    dryRunWrite = false
                )
                onToolExecutedSideEffects(cleanName, toolCall, result)
                currentBatchResults.add(result)
            }
        }

        if (currentBatchResults.isNotEmpty()) {
            val userResponseWithResults = ChatMessage(
                role = MessageRole.USER,
                content = "",
                toolResults = currentBatchResults.toList()
            )
            _messages.value = _messages.value + userResponseWithResults
            currentBatchResults.clear()
            notifySessionUpdated()
        }

        runOrchestrationLoop()
    }

    private fun isAutoApprovedReadOnly(cleanName: String): Boolean {
        return AgentTools.isReadOnly(cleanName) && currentSettings.autoApproveReadTools
    }

    private suspend fun executeReadOnlyBatch(batch: List<ToolCallRequest>): List<ToolCallResult> = coroutineScope {
        val indexedDeferred = batch.mapIndexed { idx, toolCall ->
            val cleanName = toolCall.name.removePrefix("default_api:").trim()
            val callKey = buildCanonicalToolKey(cleanName, toolCall)
            val priorCount = taskToolCallCounts[callKey] ?: 0
            taskToolCallCounts[callKey] = priorCount + 1

            val cached = if (cleanName in WORKSPACE_CACHEABLE_READS) taskReadCache[callKey] else null
            if (cached != null) {
                consecutiveLoopBreaks++
                if (consecutiveLoopBreaks >= MAX_CONSECUTIVE_LOOP_BREAKS) {
                    forceNoToolsNextTurn = true
                }
                val dedupedOutput = if (cached.output.length <= 600) {
                    "[Cached: unchanged since earlier '$cleanName' in this task. Do not re-run without changes.]\n${cached.output}"
                } else {
                    val lines = cached.output.count { it == '\n' } + 1
                    "[Cached: identical '$cleanName' already read in this task ($lines lines, ${cached.output.length} chars) with no workspace writes since. Use the earlier result.]"
                }
                async {
                    idx to ToolCallResult(
                        toolCallId = toolCall.id,
                        name = toolCall.name,
                        isSuccess = true,
                        output = dedupedOutput
                    )
                }
            } else if (priorCount + 1 > MAX_IDENTICAL_TOOL_CALLS) {
                consecutiveLoopBreaks++
                if (consecutiveLoopBreaks >= MAX_CONSECUTIVE_LOOP_BREAKS) {
                    forceNoToolsNextTurn = true
                }
                async {
                    idx to ToolCallResult(
                        toolCallId = toolCall.id,
                        name = toolCall.name,
                        isSuccess = false,
                        output = "",
                        error = "Loop guard: '$cleanName' repeated with identical arguments. Move on or respond with findings."
                    )
                }
            } else {
                async {
                    val result = toolExecutor.execute(
                        rootTreeUri = currentWorkspaceUri,
                        toolCall = toolCall,
                        dryRunWrite = false
                    )
                    idx to result
                }
            }
        }

        val ordered = indexedDeferred.awaitAll().sortedBy { it.first }.map { it.second }
        for ((idx, result) in ordered.withIndex()) {
            val toolCall = batch[idx]
            val cleanName = toolCall.name.removePrefix("default_api:").trim()
            if (result.isSuccess && cleanName in WORKSPACE_CACHEABLE_READS && !result.output.startsWith("[Cached:")) {
                consecutiveLoopBreaks = 0
                val callKey = buildCanonicalToolKey(cleanName, toolCall)
                taskReadCache[callKey] = result
            }
        }
        ordered
    }

    private fun onToolExecutedSideEffects(cleanName: String, toolCall: ToolCallRequest, result: ToolCallResult) {
        if (result.isSuccess) {
            consecutiveLoopBreaks = 0
            if (cleanName in AgentTools.WORKSPACE_MUTATION_TOOL_NAMES) {
                taskReadCache.clear()
                taskToolCallCounts.keys.removeAll { it.startsWith("read_file|") || it.startsWith("list_dir|") || it.startsWith("search_files|") }
            }
            if (cleanName in listOf("write_file", "edit_file", "multi_replace_file_content", "multi_replace")) {
                val path = toolCall.parsedArguments["path"]
                if (!path.isNullOrBlank()) {
                    modifiedFilesInCurrentTask.add(path.trim().removePrefix("./").removePrefix("/"))
                }
            }
        }
    }

    private fun buildCanonicalToolKey(cleanName: String, toolCall: ToolCallRequest): String {
        val sortedArgs = toolCall.parsedArguments.entries
            .sortedBy { it.key }
            .joinToString("&") { (k, v) ->
                val normVal = if (k == "path") v.trim().removePrefix("./").removePrefix("/").let { if (it == ".") "" else it } else v.trim()
                "$k=$normVal"
            }
        return "$cleanName|$sortedArgs"
    }

    private fun isVerifiableExtension(path: String): Boolean {
        val lower = path.lowercase()
        return lower.endsWith(".json") ||
            lower.endsWith(".py") ||
            lower.endsWith(".js") ||
            lower.endsWith(".mjs") ||
            lower.endsWith(".sh") ||
            lower.endsWith(".bash")
    }

    private suspend fun runSubagentSession(task: String, maxTurns: Int): String = withContext(Dispatchers.IO) {
        val adapter = adapterProvider(currentSettings.activeProvider)
        val workspaceBlock = ContextBudgetManager.buildWorkspaceContextBlock(
            workspaceName = currentWorkspaceName,
            hasWorkspaceUri = currentWorkspaceUri != null,
            workspaceFiles = workspaceFilesSnapshot,
            activeFileName = null,
            activeFileContent = null,
            taggedContext = emptyMap()
        )
        val subagentPrompt = """
            |You are a specialized autonomous subagent inside KlixCode IDE.
            |Execute the isolated investigation task efficiently using minimal turns and parallel read-only tool calls.
            |Return a concise, structured markdown report with exact file paths, line numbers, and findings.
        """.trimMargin()

        val subMessages = mutableListOf<ChatMessage>()
        subMessages.add(ChatMessage(role = MessageRole.USER, content = "$task\n\n$workspaceBlock"))

        var turns = 0
        var finalSummary = ""
        val subReadCache = mutableMapOf<String, ToolCallResult>()
        val subTools = if (currentWorkspaceUri != null) {
            AgentTools.SUBAGENT_TOOLS
        } else {
            AgentTools.SUBAGENT_TOOLS.filterNot { it.name in AgentTools.WORKSPACE_FS_TOOL_NAMES }
        }

        while (turns < maxTurns) {
            turns++
            val turnRequest = ProviderTurnRequest(
                systemPrompt = subagentPrompt,
                messages = ContextBudgetManager.projectForWire(subMessages, recentFullFidelityCount = 4),
                tools = subTools,
                model = currentSettings.activeModel,
                apiKey = currentApiKey,
                customEndpoint = if (currentSettings.activeProvider == ModelProvider.CUSTOM_OPENAI_COMPATIBLE) {
                    currentSettings.customEndpointUrl
                } else null,
                temperature = currentSettings.temperature,
                thinkingBudget = minOf(currentSettings.thinkingBudget, 1024),
                toolMode = ToolMode.AUTO
            )

            val response = adapter.sendTurn(turnRequest)
            _totalPromptTokens.value += response.promptTokens
            _totalCompletionTokens.value += response.completionTokens
            _totalCachedTokens.value += response.cachedPromptTokens

            val assistantMsg = ChatMessage(
                role = MessageRole.ASSISTANT,
                content = response.textResponse ?: "",
                thought = response.thoughtResponse,
                thoughtSignature = response.thoughtSignature,
                toolCalls = response.toolCalls
            )
            subMessages.add(assistantMsg)

            if (response.toolCalls.isEmpty()) {
                finalSummary = response.textResponse ?: "(Subagent completed without textual response)"
                break
            }

            val allReadOnly = response.toolCalls.all {
                AgentTools.isReadOnly(it.name.removePrefix("default_api:").trim())
            }
            val toolResults = if (allReadOnly && response.toolCalls.size > 1) {
                coroutineScope {
                    response.toolCalls.map { tc ->
                        async { executeSubagentTool(tc, subReadCache) }
                    }.awaitAll()
                }
            } else {
                response.toolCalls.map { tc -> executeSubagentTool(tc, subReadCache) }
            }

            subMessages.add(
                ChatMessage(
                    role = MessageRole.USER,
                    content = "",
                    toolResults = toolResults
                )
            )
        }

        if (finalSummary.isBlank()) {
            finalSummary = subMessages.lastOrNull { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() }?.content
                ?: "(Subagent reached turn budget without generating final report)"
        }

        if (finalSummary.length > MAX_SUBAGENT_REPORT_CHARS) {
            finalSummary.take(MAX_SUBAGENT_REPORT_CHARS) + "\n\n... [subagent report truncated at $MAX_SUBAGENT_REPORT_CHARS chars]"
        } else {
            finalSummary
        }
    }

    private suspend fun executeSubagentTool(
        tc: ToolCallRequest,
        subReadCache: MutableMap<String, ToolCallResult>
    ): ToolCallResult {
        val clean = tc.name.removePrefix("default_api:").trim()
        val key = buildCanonicalToolKey(clean, tc)
        val cached = if (clean in WORKSPACE_CACHEABLE_READS) subReadCache[key] else null
        if (cached != null) {
            return ToolCallResult(
                toolCallId = tc.id,
                name = tc.name,
                isSuccess = true,
                output = "[Cached; unchanged in subagent session]\n${cached.output.take(400)}"
            )
        }
        val res = toolExecutor.execute(
            rootTreeUri = currentWorkspaceUri,
            toolCall = tc,
            dryRunWrite = false
        )
        if (res.isSuccess && clean in WORKSPACE_CACHEABLE_READS) {
            subReadCache[key] = res
        } else if (res.isSuccess && clean in AgentTools.WORKSPACE_MUTATION_TOOL_NAMES) {
            subReadCache.clear()
        }
        return res
    }
}

private val WORKSPACE_CACHEABLE_READS = setOf("read_file", "list_dir", "search_files")
