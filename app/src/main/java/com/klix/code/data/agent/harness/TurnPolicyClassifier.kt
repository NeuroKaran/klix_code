package com.klix.code.data.agent.harness

import com.klix.code.data.agent.provider.ChatAttachment
import com.klix.code.data.agent.provider.ToolMode
import com.klix.code.data.agent.tools.AgentTools
import com.klix.code.data.agent.tools.ToolDefinition

enum class TurnIntent {
    CONVERSATIONAL,
    GENERAL_QA,
    WORKSPACE_TASK
}

data class TurnExecutionPolicy(
    val intent: TurnIntent,
    val toolMode: ToolMode,
    val adaptiveThinkingBudget: Int,
    val includeWorkspaceSnapshot: Boolean,
    val skipTagResolution: Boolean
)

/**
 * Zero-latency deterministic router that classifies an incoming turn before calling the LLM.
 * Prevents small or trigger-happy models from firing filesystem tools on greetings or social turns,
 * and avoids burning thinking tokens on trivial utterances.
 */
object TurnPolicyClassifier {

    private val PURE_CONVERSATIONAL_PHRASES = setOf(
        "hi", "hii", "hiii", "hello", "hey", "heyy", "yo", "sup", "hola", "namaste",
        "good morning", "good afternoon", "good evening", "good night", "gm", "gn",
        "hi there", "hello there", "hey there", "hi klix", "hello klix", "hey klix",
        "hi klix ai", "hello klix ai", "hey klix ai",
        "how are you", "how are u", "hows it going", "how is it going", "whats up", "what is up",
        "who are you", "what are you", "what can you do", "introduce yourself",
        "thanks", "thank you", "thx", "ty", "tysm", "thank u", "appreciated",
        "ok", "okay", "k", "kk", "cool", "nice", "great", "awesome", "sounds good",
        "got it", "understood", "makes sense", "alright", "perfect", "sweet",
        "bye", "goodbye", "see ya", "see you", "later", "cya", "ping", "test"
    )

    private val WORKSPACE_ACTION_KEYWORDS = setOf(
        "read", "list", "search", "find", "grep", "inspect", "check", "look", "show", "open",
        "view", "edit", "modify", "change", "update", "replace", "write", "create", "add",
        "delete", "remove", "rename", "refactor", "fix", "debug", "solve", "implement",
        "build", "compile", "run", "execute", "test", "lint", "verify", "install", "git",
        "commit", "summarize", "analyze", "audit", "optimize", "boost", "review",
        "file", "files", "folder", "directory", "dir", "repo", "repository", "workspace",
        "project", "codebase", "challenge", "challenges", "arena", "bug", "error", "crash",
        "exception", "stacktrace", "function", "class", "module", "package", "script",
        "this", "here", "current", "above", "below"
    )

    private val FILE_PATH_OR_EXT_REGEX = Regex(
        """(@|/|[a-zA-Z0-9_\-]+\.(py|kt|kts|java|js|jsx|ts|tsx|json|xml|md|txt|yaml|yml|c|cpp|h|rs|go|sh|html|css|gradle|toml))""",
        RegexOption.IGNORE_CASE
    )

    private val GENERAL_QA_PREFIXES = listOf(
        "what is ", "what are ", "what does ", "how does ", "how do ", "why does ", "why is ",
        "explain ", "difference between ", "compare ", "when should i use ", "define "
    )

    private val GENERAL_QA_WORKSPACE_REFS = setOf(
        "this", "here", "current", "my", "our", "above", "below",
        "workspace", "project", "repo", "repository", "codebase",
        "file", "files", "folder", "directory", "dir",
        "challenges", "arena", "stacktrace", "error", "crash"
    )

    fun classify(
        userPrompt: String,
        attachments: List<ChatAttachment>,
        command: String?,
        defaultThinkingBudget: Int
    ): TurnExecutionPolicy {
        if (attachments.isNotEmpty() || !command.isNullOrBlank()) {
            return TurnExecutionPolicy(
                intent = TurnIntent.WORKSPACE_TASK,
                toolMode = ToolMode.AUTO,
                adaptiveThinkingBudget = defaultThinkingBudget,
                includeWorkspaceSnapshot = true,
                skipTagResolution = false
            )
        }

        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) {
            return TurnExecutionPolicy(
                intent = TurnIntent.CONVERSATIONAL,
                toolMode = ToolMode.NONE,
                adaptiveThinkingBudget = 0,
                includeWorkspaceSnapshot = false,
                skipTagResolution = true
            )
        }

        val normalized = trimmed
            .lowercase()
            .replace(Regex("""[!?.,;:'"`~]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val hasCodeOrPathHints = trimmed.contains("```") ||
            trimmed.contains("`") ||
            trimmed.contains("http://") ||
            trimmed.contains("https://") ||
            FILE_PATH_OR_EXT_REGEX.containsMatchIn(trimmed)

        if (!hasCodeOrPathHints && normalized in PURE_CONVERSATIONAL_PHRASES) {
            return TurnExecutionPolicy(
                intent = TurnIntent.CONVERSATIONAL,
                toolMode = ToolMode.NONE,
                adaptiveThinkingBudget = 0,
                includeWorkspaceSnapshot = false,
                skipTagResolution = true
            )
        }

        // Also catch very short conversational greetings like "hi!", "hey bro", "hello ai"
        val words = normalized.split(" ").filter { it.isNotBlank() }
        if (!hasCodeOrPathHints && words.size <= 3 && words.isNotEmpty()) {
            val greetingStarters = setOf("hi", "hello", "hey", "yo", "hola", "namaste", "thanks", "thank", "bye")
            val hasActionWord = words.any { it in WORKSPACE_ACTION_KEYWORDS }
            if (words[0] in greetingStarters && !hasActionWord) {
                return TurnExecutionPolicy(
                    intent = TurnIntent.CONVERSATIONAL,
                    toolMode = ToolMode.NONE,
                    adaptiveThinkingBudget = 0,
                    includeWorkspaceSnapshot = false,
                    skipTagResolution = true
                )
            }
        }

        // Pure conceptual coding Q&A without workspace references: keep tools AUTO (not blocked)
        // in case web search is needed, but skip redundant workspace snapshot & cap thinking overhead.
        if (!hasCodeOrPathHints && trimmed.length <= 160) {
            val startsWithQa = GENERAL_QA_PREFIXES.any { normalized.startsWith(it) }
            val referencesWorkspace = words.any { it in GENERAL_QA_WORKSPACE_REFS }
            if (startsWithQa && !referencesWorkspace) {
                return TurnExecutionPolicy(
                    intent = TurnIntent.GENERAL_QA,
                    toolMode = ToolMode.AUTO,
                    adaptiveThinkingBudget = minOf(defaultThinkingBudget, 1024),
                    includeWorkspaceSnapshot = false,
                    skipTagResolution = true
                )
            }
        }

        return TurnExecutionPolicy(
            intent = TurnIntent.WORKSPACE_TASK,
            toolMode = ToolMode.AUTO,
            adaptiveThinkingBudget = defaultThinkingBudget,
            includeWorkspaceSnapshot = true,
            skipTagResolution = false
        )
    }

    /**
     * Filters tool declarations based on workspace availability so models do not waste turns
     * attempting workspace filesystem operations when no workspace is open.
     */
    fun toolsForWorkspace(hasWorkspace: Boolean): List<ToolDefinition> {
        if (hasWorkspace) return AgentTools.ALL_TOOLS
        return AgentTools.ALL_TOOLS.filterNot { it.name in AgentTools.WORKSPACE_FS_TOOL_NAMES }
    }
}
