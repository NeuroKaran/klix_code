package com.klix.code.data.agent.tools

import com.klix.code.data.model.FileDiff
import org.json.JSONArray
import org.json.JSONObject

data class ToolParameter(
    val name: String,
    val type: String,
    val description: String,
    val required: Boolean = true,
    val items: JSONObject? = null
)

data class ToolDefinition(
    val name: String,
    val description: String,
    val parameters: List<ToolParameter>
) {
    /**
     * Converts parameter definition to a standard JSON Schema object (type: object, properties, required).
     */
    fun toJsonSchema(): JSONObject {
        val schema = JSONObject()
        schema.put("type", "object")

        val properties = JSONObject()
        val requiredList = JSONArray()

        for (param in parameters) {
            val paramObj = JSONObject()
            paramObj.put("type", param.type)
            paramObj.put("description", param.description)
            if (param.items != null) {
                paramObj.put("items", param.items)
            }
            properties.put(param.name, paramObj)

            if (param.required) {
                requiredList.put(param.name)
            }
        }

        schema.put("properties", properties)
        schema.put("required", requiredList)
        return schema
    }
}

data class ToolCallRequest(
    val id: String,
    val name: String,
    val rawArguments: String,
    val parsedArguments: Map<String, String> = emptyMap(),
    val thoughtSignature: String? = null
)

data class ToolCallResult(
    val toolCallId: String,
    val name: String,
    val isSuccess: Boolean,
    val output: String,
    val error: String? = null,
    val proposedDiff: FileDiff? = null
)

object AgentTools {
    val READ_FILE = ToolDefinition(
        name = "read_file",
        description = "Read a workspace file by relative path (1-indexed line slicing). Use start_line/end_line for large files. Do NOT re-read a file already shown in context unless it was modified.",
        parameters = listOf(
            ToolParameter(
                name = "path",
                type = "string",
                description = "Relative file path from workspace root (e.g., 'src/Main.kt').",
                required = true
            ),
            ToolParameter(
                name = "start_line",
                type = "integer",
                description = "Optional 1-indexed starting line.",
                required = false
            ),
            ToolParameter(
                name = "end_line",
                type = "integer",
                description = "Optional 1-indexed inclusive ending line.",
                required = false
            )
        )
    )

    val WRITE_FILE = ToolDefinition(
        name = "write_file",
        description = "Create a new file or completely overwrite an existing file. Prefer edit_file or multi_replace_file_content for modifying existing files.",
        parameters = listOf(
            ToolParameter(
                name = "path",
                type = "string",
                description = "Relative file path from workspace root.",
                required = true
            ),
            ToolParameter(
                name = "content",
                type = "string",
                description = "Complete file content to write.",
                required = true
            )
        )
    )

    val EDIT_FILE = ToolDefinition(
        name = "edit_file",
        description = "Perform a targeted replacement in an existing file (old_string -> new_string). Pass start_line and end_line when possible to narrow or disambiguate the edit.",
        parameters = listOf(
            ToolParameter(
                name = "path",
                type = "string",
                description = "Relative path to the file to edit.",
                required = true
            ),
            ToolParameter(
                name = "old_string",
                type = "string",
                description = "Exact text to replace.",
                required = true
            ),
            ToolParameter(
                name = "new_string",
                type = "string",
                description = "Replacement text.",
                required = true
            ),
            ToolParameter(
                name = "start_line",
                type = "integer",
                description = "Optional 1-indexed start line.",
                required = false
            ),
            ToolParameter(
                name = "end_line",
                type = "integer",
                description = "Optional 1-indexed end line.",
                required = false
            )
        )
    )

    val MULTI_REPLACE_FILE_CONTENT = ToolDefinition(
        name = "multi_replace_file_content",
        description = "Apply multiple non-contiguous edits to an existing file in a single atomic operation.",
        parameters = listOf(
            ToolParameter(
                name = "path",
                type = "string",
                description = "Relative path to the file to edit.",
                required = true
            ),
            ToolParameter(
                name = "replacement_chunks",
                type = "array",
                description = "Replacement chunks, each with old_string, new_string, and optional start_line/end_line.",
                required = true,
                items = JSONObject().apply {
                    put("type", "object")
                    val props = JSONObject()
                    props.put("old_string", JSONObject().put("type", "string").put("description", "Exact content to replace."))
                    props.put("new_string", JSONObject().put("type", "string").put("description", "Replacement content."))
                    props.put("start_line", JSONObject().put("type", "integer").put("description", "Optional 1-indexed start line."))
                    props.put("end_line", JSONObject().put("type", "integer").put("description", "Optional 1-indexed end line."))
                    put("properties", props)
                    put("required", JSONArray().put("old_string").put("new_string"))
                }
            )
        )
    )

    val LIST_DIR = ToolDefinition(
        name = "list_dir",
        description = "List files and subdirectories in a workspace directory. Do NOT call for greetings, casual chat, or when workspace_context already shows the needed paths. Use depth (1..3) to map subdirectories in a single call.",
        parameters = listOf(
            ToolParameter(
                name = "path",
                type = "string",
                description = "Relative directory path (use '.' or empty for workspace root).",
                required = false
            ),
            ToolParameter(
                name = "depth",
                type = "integer",
                description = "Optional traversal depth 1..3 (default: 1). Use 2 or 3 to inspect nested directories in one call.",
                required = false
            )
        )
    )

    val SEARCH_FILES = ToolDefinition(
        name = "search_files",
        description = "Search text or symbol patterns across workspace files. Prefer this over reading multiple files when locating symbols.",
        parameters = listOf(
            ToolParameter(
                name = "query",
                type = "string",
                description = "Search string or pattern.",
                required = true
            ),
            ToolParameter(
                name = "path",
                type = "string",
                description = "Optional subfolder path to narrow search.",
                required = false
            )
        )
    )

    val RUN_COMMAND = ToolDefinition(
        name = "run_command",
        description = "Execute a shell command in the sandbox workspace for builds, tests, git, or scripts. Do NOT use for simple file reads or directory listings.",
        parameters = listOf(
            ToolParameter(
                name = "command",
                type = "string",
                description = "Shell command to execute.",
                required = true
            ),
            ToolParameter(
                name = "working_dir",
                type = "string",
                description = "Optional relative working directory inside the workspace.",
                required = false
            )
        )
    )

    val FETCH_WEB_PAGE = ToolDefinition(
        name = "fetch_web_page",
        description = "Fetch a specific HTTP/HTTPS URL and extract clean markdown text. Only call when you have a target URL to read.",
        parameters = listOf(
            ToolParameter(
                name = "url",
                type = "string",
                description = "HTTP or HTTPS URL to fetch.",
                required = true
            ),
            ToolParameter(
                name = "max_length",
                type = "integer",
                description = "Optional max characters to return (default: 6000, max: 15000).",
                required = false
            )
        )
    )

    val SEARCH_WEB = ToolDefinition(
        name = "search_web",
        description = "Search the web for external docs, APIs, or error references. Do NOT call for local codebase questions or basic programming knowledge.",
        parameters = listOf(
            ToolParameter(
                name = "query",
                type = "string",
                description = "Web search query.",
                required = true
            ),
            ToolParameter(
                name = "max_results",
                type = "integer",
                description = "Optional max results (default: 5, max: 10).",
                required = false
            )
        )
    )

    val INVOKE_SUBAGENT = ToolDefinition(
        name = "invoke_subagent",
        description = "Spawn an isolated subagent ONLY for broad multi-file codebase research (>4 files) that would bloat context. Do NOT use for greetings, simple lookups, or single-file tasks.",
        parameters = listOf(
            ToolParameter(
                name = "task",
                type = "string",
                description = "Clear research/exploration task for the subagent.",
                required = true
            ),
            ToolParameter(
                name = "max_turns",
                type = "integer",
                description = "Optional max turn budget (default: 6, max: 12).",
                required = false
            )
        )
    )

    val ASK_QUESTION = ToolDefinition(
        name = "ask_question",
        description = "Ask the user multiple-choice questions ONLY when requirements or design choices are genuinely ambiguous.",
        parameters = listOf(
            ToolParameter(
                name = "question",
                type = "string",
                description = "Question to ask the user.",
                required = true
            ),
            ToolParameter(
                name = "options",
                type = "array",
                description = "Choices for the user.",
                required = true,
                items = JSONObject().apply {
                    put("type", "string")
                }
            ),
            ToolParameter(
                name = "allow_multiple",
                type = "boolean",
                description = "Whether multiple options can be selected (default: false).",
                required = false
            )
        )
    )

    val SUBAGENT_TOOLS = listOf(
        READ_FILE,
        LIST_DIR,
        SEARCH_FILES,
        FETCH_WEB_PAGE,
        SEARCH_WEB,
        RUN_COMMAND
    )

    val ALL_TOOLS = listOf(
        READ_FILE,
        WRITE_FILE,
        EDIT_FILE,
        MULTI_REPLACE_FILE_CONTENT,
        LIST_DIR,
        SEARCH_FILES,
        RUN_COMMAND,
        FETCH_WEB_PAGE,
        SEARCH_WEB,
        INVOKE_SUBAGENT,
        ASK_QUESTION
    )

    fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val list = mutableListOf<String>()
        try {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    list.add(arr.getString(i))
                }
                return list
            }
        } catch (_: Exception) {
            // Ignore parse exceptions and fallback
        }
        return raw.split(",").map { it.trim().trim('"', '\'') }.filter { it.isNotBlank() }
    }

    val WORKSPACE_FS_TOOL_NAMES = setOf(
        "read_file",
        "write_file",
        "edit_file",
        "multi_replace_file_content",
        "list_dir",
        "search_files"
    )

    val READ_ONLY_TOOL_NAMES = setOf(
        "read_file",
        "list_dir",
        "search_files",
        "fetch_web_page",
        "search_web"
    )

    val WORKSPACE_MUTATION_TOOL_NAMES = setOf(
        "write_file",
        "edit_file",
        "multi_replace_file_content",
        "multi_replace",
        "run_command"
    )

    fun isDestructive(toolName: String): Boolean {
        return toolName in WORKSPACE_MUTATION_TOOL_NAMES
    }

    fun isReadOnly(toolName: String): Boolean {
        return toolName in READ_ONLY_TOOL_NAMES
    }

    fun parseArguments(rawJson: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val cleaned = rawJson.trim().removeSurrounding("```json", "```").removeSurrounding("```", "```").trim()
        if (cleaned.isBlank() || cleaned == "{}") return map
        try {
            val json = JSONObject(cleaned)
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = json.opt(key)
                map[key] = when (value) {
                    null, JSONObject.NULL -> ""
                    is JSONObject, is JSONArray -> value.toString()
                    else -> value.toString()
                }
            }
        } catch (_: Exception) {
            // Raw string fallback
        }
        return map
    }
}
