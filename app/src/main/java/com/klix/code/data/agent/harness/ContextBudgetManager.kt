package com.klix.code.data.agent.harness

import com.klix.code.data.agent.provider.ChatMessage
import com.klix.code.data.agent.provider.MessageRole
import com.klix.code.data.agent.session.TaggedFileItem
import com.klix.code.data.agent.tools.ToolCallResult
import com.klix.code.data.agent.tools.ToolDefinition

/**
 * Manages token-efficient context assembly, observation masking, and boundary-safe compaction.
 *
 * Key architectural rules:
 * 1. Keep the system prompt + tools prefix 100% static so provider KV-caches hit across turns.
 * 2. Attach volatile workspace state (file index, active file, @ mentions) transiently onto the
 *    latest user turn in the wire projection rather than mutating systemPrompt or UI history.
 * 3. Mask stale large tool outputs before triggering destructive summarization.
 * 4. Compact only on clean turn boundaries so assistant(toolCalls) and user(toolResults) stay paired.
 */
object ContextBudgetManager {

    const val RECENT_FULL_FIDELITY_MESSAGES = 4
    const val MASK_OUTPUT_THRESHOLD_CHARS = 420
    const val MASK_ERROR_MAX_CHARS = 600
    const val ACTIVE_FILE_INLINE_MAX_CHARS = 2000
    const val WORKSPACE_INDEX_MAX_ENTRIES = 35
    const val WORKSPACE_INDEX_MAX_CHARS = 1200

    /**
     * Fast heuristic token estimator (~3.8 chars per token + per-message framing overhead).
     */
    fun estimateContextTokens(
        systemPrompt: String,
        messages: List<ChatMessage>,
        tools: List<ToolDefinition>
    ): Int {
        var chars = systemPrompt.length
        for (tool in tools) {
            chars += tool.name.length + tool.description.length + 140
            for (p in tool.parameters) {
                chars += p.name.length + p.description.length + 32
            }
        }
        for (msg in messages) {
            chars += 24 + msg.content.length + (msg.thought?.length ?: 0)
            for (tc in msg.toolCalls) {
                chars += tc.name.length + tc.rawArguments.length + 24
            }
            for (res in msg.toolResults) {
                chars += res.name.length + res.output.length + (res.error?.length ?: 0) + 24
            }
        }
        return chars / 4
    }

    /**
     * Builds a compact, bounded `<workspace_context>` block for the current turn without mutating
     * the static system prompt.
     */
    fun buildWorkspaceContextBlock(
        workspaceName: String,
        hasWorkspaceUri: Boolean,
        workspaceFiles: List<TaggedFileItem>,
        activeFileName: String?,
        activeFileContent: String?,
        taggedContext: Map<String, String>
    ): String {
        val sb = StringBuilder()
        sb.append("<workspace_context>\n")
        sb.append("workspace: ").append(workspaceName)
        if (!hasWorkspaceUri) {
            sb.append(" (no workspace open)\n")
        } else {
            sb.append("\n")
        }

        if (hasWorkspaceUri && workspaceFiles.isNotEmpty()) {
            val filtered = workspaceFiles.filter { item ->
                val p = item.path
                !p.startsWith(".klix") &&
                    !p.startsWith(".git") &&
                    !p.contains("/.git/") &&
                    !p.contains("/__pycache__") &&
                    !p.startsWith("__pycache__") &&
                    !p.contains("/node_modules") &&
                    !p.startsWith("node_modules") &&
                    !p.startsWith("build/")
            }
            // Prefer top-level items first, then depth-2 items so the model gets broad orientation
            val prioritized = filtered.sortedWith(
                compareBy<TaggedFileItem>(
                    { it.path.count { ch -> ch == '/' } },
                    { !it.isDirectory },
                    { it.path.lowercase() }
                )
            )
            val indexLines = mutableListOf<String>()
            var totalChars = 0
            for (item in prioritized) {
                if (indexLines.size >= WORKSPACE_INDEX_MAX_ENTRIES) break
                val label = if (item.isDirectory) "${item.path}/" else item.path
                if (totalChars + label.length + 2 > WORKSPACE_INDEX_MAX_CHARS) break
                indexLines.add(label)
                totalChars += label.length + 2
            }
            if (indexLines.isNotEmpty()) {
                sb.append("files_index (").append(indexLines.size)
                if (filtered.size > indexLines.size) {
                    sb.append(" of ").append(filtered.size)
                }
                sb.append("): ").append(indexLines.joinToString(", ")).append("\n")
            }
        }

        if (!activeFileName.isNullOrBlank()) {
            sb.append("active_editor_file: ").append(activeFileName).append("\n")
            if (!activeFileContent.isNullOrBlank()) {
                if (activeFileContent.length <= ACTIVE_FILE_INLINE_MAX_CHARS) {
                    sb.append("```").append("\n")
                        .append(activeFileContent.trimEnd())
                        .append("\n```\n")
                } else {
                    val lineCount = activeFileContent.count { it == '\n' } + 1
                    sb.append("active_editor_file_info: $lineCount lines (${activeFileContent.length} chars; use read_file with start_line/end_line to inspect)\n")
                }
            }
        }

        if (taggedContext.isNotEmpty()) {
            sb.append("tagged_resources:\n")
            for ((tagPath, content) in taggedContext) {
                sb.append("--- @$tagPath ---\n```\n$content\n```\n")
            }
        }

        sb.append("</workspace_context>")
        return sb.toString()
    }

    /**
     * Produces a wire-ready projection of [history] for the LLM provider:
     * - Leaves UI/session [history] untouched.
     * - Masks verbose outputs in stale tool results (beyond the newest [RECENT_FULL_FIDELITY_MESSAGES]).
     * - Appends [workspaceContextBlock] (when non-blank) to the latest textual USER message.
     */
    fun projectForWire(
        history: List<ChatMessage>,
        workspaceContextBlock: String? = null,
        recentFullFidelityCount: Int = RECENT_FULL_FIDELITY_MESSAGES
    ): List<ChatMessage> {
        if (history.isEmpty()) return emptyList()

        val maskCutoff = (history.size - recentFullFidelityCount).coerceAtLeast(0)
        val latestUserTextIndex = if (!workspaceContextBlock.isNullOrBlank()) {
            history.indexOfLast { it.role == MessageRole.USER && it.toolResults.isEmpty() }
        } else -1

        return history.mapIndexed { idx, msg ->
            var updated = msg
            if (idx < maskCutoff && msg.toolResults.isNotEmpty()) {
                val maskedResults = msg.toolResults.map { res -> maskToolResult(res) }
                updated = updated.copy(toolResults = maskedResults)
            }
            if (idx == latestUserTextIndex && !workspaceContextBlock.isNullOrBlank()) {
                val combined = if (updated.content.isBlank()) {
                    workspaceContextBlock
                } else {
                    "${updated.content}\n\n$workspaceContextBlock"
                }
                updated = updated.copy(content = combined)
            }
            updated
        }
    }

    private fun maskToolResult(result: ToolCallResult): ToolCallResult {
        if (!result.isSuccess) {
            val err = result.error
            if (err != null && err.length > MASK_ERROR_MAX_CHARS) {
                return result.copy(error = err.take(MASK_ERROR_MAX_CHARS) + "... [truncated]")
            }
            return result
        }
        if (result.output.length <= MASK_OUTPUT_THRESHOLD_CHARS) {
            return result
        }
        val cleanName = result.name.removePrefix("default_api:")
        val lineCount = result.output.count { it == '\n' } + 1
        val firstLine = result.output.lineSequence().firstOrNull { it.isNotBlank() }?.take(100)?.trim() ?: ""
        val summary = buildString {
            append("[Earlier $cleanName output masked to save context: $lineCount lines, ${result.output.length} chars")
            if (firstLine.isNotBlank()) {
                append(" | preview: $firstLine")
            }
            append("]")
        }
        return result.copy(output = summary)
    }

    /**
     * Compacts conversation history while preserving the root user instruction and keeping
     * [preserveLastCount] (or slightly more if needed to preserve an atomic toolCall/toolResult pair)
     * intact at the tail.
     */
    fun compactBoundarySafe(
        current: List<ChatMessage>,
        modifiedFiles: Set<String>,
        preserveLastCount: Int = 4
    ): List<ChatMessage> {
        if (current.size <= preserveLastCount + 1) return current

        val root = current.first()
        var splitIndex = (current.size - preserveLastCount).coerceAtLeast(1)

        // Never leave an orphaned tool_result at the start of recent, and never separate
        // an assistant(toolCalls) from its matching user(toolResults).
        while (splitIndex > 1) {
            val atSplit = current[splitIndex]
            val beforeSplit = current[splitIndex - 1]
            if (atSplit.toolResults.isNotEmpty() || beforeSplit.toolCalls.isNotEmpty()) {
                // If beforeSplit initiated tool calls and atSplit returns tool results, keep them paired.
                // If atSplit itself is a tool result message, step back to include its assistant caller.
                if (atSplit.toolResults.isNotEmpty()) {
                    splitIndex--
                    continue
                }
            }
            break
        }

        if (splitIndex <= 1) return current

        val middle = current.subList(1, splitIndex)
        if (middle.isEmpty()) return current

        val recent = current.subList(splitIndex, current.size)
        val summary = buildCompactionSummary(middle, modifiedFiles)
        val summaryMsg = ChatMessage(
            role = MessageRole.ASSISTANT,
            content = summary
        )
        return listOf(root, summaryMsg) + recent
    }

    fun buildCompactionSummary(middle: List<ChatMessage>, modifiedFiles: Set<String>): String {
        val sb = StringBuilder()
        sb.append("[Context Compaction Summary of Prior Steps]\n")
        sb.append("Prior conversation was compacted to preserve context budget while maintaining task progress.\n\n")

        if (modifiedFiles.isNotEmpty()) {
            sb.append("Files modified during this task:\n")
            modifiedFiles.forEach { file ->
                sb.append("- ").append(file).append("\n")
            }
            sb.append("\n")
        }

        val actions = mutableListOf<String>()
        for (msg in middle) {
            for (tc in msg.toolCalls) {
                val path = tc.parsedArguments["path"]
                val cmd = tc.parsedArguments["command"]
                val desc = when {
                    path != null -> "${tc.name}($path)"
                    cmd != null -> "${tc.name}(`$cmd`)"
                    else -> tc.name
                }
                actions.add(desc)
            }
            for (res in msg.toolResults) {
                if (!res.isSuccess) {
                    val err = res.error?.take(120)?.replace("\n", " ") ?: "Error"
                    actions.add("${res.name} failed: $err")
                }
            }
        }

        if (actions.isNotEmpty()) {
            sb.append("Key actions completed in compacted turns:\n")
            actions.take(15).forEach { action ->
                sb.append("- ").append(action).append("\n")
            }
            if (actions.size > 15) {
                sb.append("... and ").append(actions.size - 15).append(" other actions.\n")
            }
            sb.append("\n")
        }

        val notes = middle.filter { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() }
            .mapNotNull { it.content.lines().firstOrNull { l -> l.isNotBlank() }?.take(100) }
        if (notes.isNotEmpty()) {
            sb.append("Prior assistant observations:\n")
            notes.take(5).forEach { note ->
                sb.append("- ").append(note).append("\n")
            }
            sb.append("\n")
        }

        sb.append("Task goal context and recent conversation follow below.")
        return sb.toString().trim()
    }
}

