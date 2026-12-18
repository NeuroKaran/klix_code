package com.klix.code

import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.klix.code.data.agent.execution.CommandResult
import com.klix.code.data.agent.execution.ExecutionProvider
import com.klix.code.data.agent.harness.AgentHarness
import com.klix.code.data.agent.harness.ContextBudgetManager
import com.klix.code.data.agent.harness.HarnessStatus
import com.klix.code.data.agent.harness.TurnIntent
import com.klix.code.data.agent.harness.TurnPolicyClassifier
import com.klix.code.data.agent.model.ModelProvider
import com.klix.code.data.agent.model.ProviderSettings
import com.klix.code.data.agent.provider.AnthropicAdapter
import com.klix.code.data.agent.provider.AttachmentKind
import com.klix.code.data.agent.provider.ChatAttachment
import com.klix.code.data.agent.provider.ChatMessage
import com.klix.code.data.agent.provider.GeminiAdapter
import com.klix.code.data.agent.provider.MessageRole
import com.klix.code.data.agent.provider.ModelProviderAdapter
import com.klix.code.data.agent.provider.OpenAIAdapter
import com.klix.code.data.agent.provider.ProviderTurnRequest
import com.klix.code.data.agent.provider.ProviderTurnResponse
import com.klix.code.data.agent.provider.ToolMode
import com.klix.code.data.agent.session.TaggedFileItem
import com.klix.code.data.agent.tools.AgentTools
import com.klix.code.data.agent.tools.ToolCallRequest
import com.klix.code.data.agent.tools.ToolCallResult
import com.klix.code.data.agent.tools.WorkspaceToolExecutor
import com.klix.code.data.model.FileNode
import com.klix.code.data.model.ProjectItem
import com.klix.code.data.repository.SearchMatch
import com.klix.code.data.repository.WorkspaceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.concurrent.atomic.AtomicInteger

class AgentHarnessOptimizationTest {

    private class InMemoryWorkspaceRepo : WorkspaceRepository {
        val files = mutableMapOf<String, String>()
        val docs = mutableMapOf<String, DocumentFile>()
        val dirEntries = mutableMapOf<String, List<FileNode>>()
        val readCallCounts = mutableMapOf<String, AtomicInteger>()

        fun addFile(relativePath: String, content: String): DocumentFile {
            val uri = mock(Uri::class.java)
            `when`(uri.toString()).thenReturn("file:///workspaces/test/$relativePath")
            `when`(uri.path).thenReturn("/workspaces/test/$relativePath")
            val doc = mock(DocumentFile::class.java)
            `when`(doc.uri).thenReturn(uri)
            `when`(doc.isDirectory).thenReturn(false)
            `when`(doc.name).thenReturn(relativePath.substringAfterLast('/'))
            files[uri.toString()] = content
            docs[relativePath] = doc
            return doc
        }

        override suspend fun persistProjectPermission(uri: Uri, name: String) {}
        override suspend fun getRecentProjects(): List<ProjectItem> = emptyList()
        override suspend fun removeRecentProject(uri: Uri) {}
        override suspend fun loadTree(treeUri: Uri): FileNode? = null
        override suspend fun readFile(fileUri: Uri): String {
            val key = fileUri.toString()
            readCallCounts.getOrPut(key) { AtomicInteger(0) }.incrementAndGet()
            return files[key] ?: ""
        }

        override suspend fun writeFile(fileUri: Uri, content: String) {
            files[fileUri.toString()] = content
        }

        override suspend fun createFile(parentDirUri: Uri, name: String): Uri? = null
        override suspend fun createDirectory(parentDirUri: Uri, name: String): Uri? = null
        override suspend fun delete(targetUri: Uri): Boolean = true
        override suspend fun rename(targetUri: Uri, newName: String): Boolean = true
        override suspend fun findDocumentByPath(treeUri: Uri, relativePath: String): DocumentFile? = docs[relativePath]
        override suspend fun findOrCreateDocumentByPath(treeUri: Uri, relativePath: String): DocumentFile? {
            return docs[relativePath] ?: addFile(relativePath, "")
        }

        override suspend fun searchFiles(
            treeUri: Uri,
            query: String,
            relativeScope: String?,
            maxResults: Int
        ): List<SearchMatch> = emptyList()

        override suspend fun listDirectory(treeUri: Uri, relativePath: String): List<FileNode> {
            return dirEntries[relativePath] ?: emptyList()
        }
    }

    private class ScriptedExecutionProvider(
        private val onCommand: (String, String?) -> CommandResult = { _, _ -> CommandResult(0, "ok", "", 5L) }
    ) : ExecutionProvider {
        var lastWorkingDir: String? = null
        override fun getTierName(): String = "Scripted"
        override fun isAvailable(): Boolean = true
        override suspend fun runCommand(command: String, workingDir: String?): CommandResult {
            lastWorkingDir = workingDir
            return onCommand(command, workingDir)
        }
    }

    private class ScriptedAdapter(
        private val responder: suspend (ProviderTurnRequest) -> ProviderTurnResponse
    ) : ModelProviderAdapter {
        val capturedRequests = mutableListOf<ProviderTurnRequest>()
        override suspend fun sendTurn(request: ProviderTurnRequest): ProviderTurnResponse {
            capturedRequests.add(request)
            return responder(request)
        }
    }

    @Test
    fun testConversationalGreetingsRouteToToolModeNoneAndZeroThinking() {
        val greetings = listOf("hi", "Hello!", "hey klix", "thanks", "thank you!", "who are you?", "ok", "what can you do?")
        for (prompt in greetings) {
            val policy = TurnPolicyClassifier.classify(
                userPrompt = prompt,
                attachments = emptyList(),
                command = null,
                defaultThinkingBudget = 2048
            )
            assertEquals("Expected CONVERSATIONAL for '$prompt'", TurnIntent.CONVERSATIONAL, policy.intent)
            assertEquals("Expected ToolMode.NONE for '$prompt'", ToolMode.NONE, policy.toolMode)
            assertEquals(0, policy.adaptiveThinkingBudget)
            assertFalse(policy.includeWorkspaceSnapshot)
        }
    }

    @Test
    fun testActionAndWorkspacePromptsKeepToolModeAuto() {
        val workspacePrompts = listOf(
            "hi, check main.py",
            "list files in challenges/",
            "fix the bug in @MainActivity.kt",
            "summarize this project",
            "run pytest"
        )
        for (prompt in workspacePrompts) {
            val policy = TurnPolicyClassifier.classify(
                userPrompt = prompt,
                attachments = emptyList(),
                command = null,
                defaultThinkingBudget = 2048
            )
            assertEquals("Expected WORKSPACE_TASK for '$prompt'", TurnIntent.WORKSPACE_TASK, policy.intent)
            assertEquals(ToolMode.AUTO, policy.toolMode)
            assertTrue(policy.includeWorkspaceSnapshot)
        }

        val withAttachment = TurnPolicyClassifier.classify(
            userPrompt = "hi",
            attachments = listOf(
                ChatAttachment(kind = AttachmentKind.IMAGE, displayName = "err.png", mimeType = "image/png", sizeBytes = 100L)
            ),
            command = null,
            defaultThinkingBudget = 2048
        )
        assertEquals(TurnIntent.WORKSPACE_TASK, withAttachment.intent)
        assertEquals(ToolMode.AUTO, withAttachment.toolMode)
    }

    @Test
    fun testGeneralConceptualQASkipsWorkspaceSnapshotWithoutBlockingTools() {
        val policy = TurnPolicyClassifier.classify(
            userPrompt = "What is a binary search tree?",
            attachments = emptyList(),
            command = null,
            defaultThinkingBudget = 2048
        )
        assertEquals(TurnIntent.GENERAL_QA, policy.intent)
        assertEquals(ToolMode.AUTO, policy.toolMode)
        assertFalse(policy.includeWorkspaceSnapshot)
        assertTrue(policy.adaptiveThinkingBudget <= 1024)

        val workspaceQuestion = TurnPolicyClassifier.classify(
            userPrompt = "Explain how this project works",
            attachments = emptyList(),
            command = null,
            defaultThinkingBudget = 2048
        )
        assertEquals(TurnIntent.WORKSPACE_TASK, workspaceQuestion.intent)
        assertTrue(workspaceQuestion.includeWorkspaceSnapshot)
    }

    @Test
    fun testAgentHarnessHandlesHiInSingleTurnWithZeroToolCalls() = runBlocking {
        val repo = InMemoryWorkspaceRepo()
        val wsUri = mock(Uri::class.java)
        `when`(wsUri.path).thenReturn("/workspaces/test")

        val adapter = ScriptedAdapter {
            ProviderTurnResponse(
                textResponse = "Hey! How can I help with your code today?",
                toolCalls = emptyList(),
                promptTokens = 180,
                completionTokens = 14
            )
        }

        val harness = AgentHarness(
            toolExecutor = WorkspaceToolExecutor(repo, ScriptedExecutionProvider()),
            scope = CoroutineScope(Dispatchers.Unconfined),
            adapterProvider = { adapter }
        )
        harness.configureProvider(
            ProviderSettings(
                activeProvider = ModelProvider.GEMINI,
                activeModel = "gemini-3.5-flash-lite",
                thinkingBudget = 2048
            ),
            apiKey = "test-key",
            autoRefresh = false
        )
        harness.updateContext(
            workspaceUri = wsUri,
            workspaceName = "Python Practice",
            workspaceFiles = listOf(
                TaggedFileItem("challenges", true),
                TaggedFileItem("arena_sprint", true)
            )
        )

        harness.startTask("hi")
        // Wait briefly for Dispatchers.IO / scope completion if needed
        for (i in 0..20) {
            if (harness.status.value == HarnessStatus.COMPLETED) break
            kotlinx.coroutines.delay(10)
        }

        assertEquals(HarnessStatus.COMPLETED, harness.status.value)
        assertEquals(1, adapter.capturedRequests.size)
        val req = adapter.capturedRequests.single()
        assertEquals(ToolMode.NONE, req.toolMode)
        assertEquals(0, req.thinkingBudget)
        assertTrue("First-turn greeting should omit tool schemas to save tokens", req.tools.isEmpty())
        assertFalse(req.messages.single().content.contains("<workspace_context>"))
        assertEquals(2, harness.messages.value.size)
        assertEquals("Hey! How can I help with your code today?", harness.messages.value.last().content)
    }

    @Test
    fun testStaticSystemPromptAndWireContextInjectionAcrossTurns() = runBlocking {
        val repo = InMemoryWorkspaceRepo()
        repo.addFile("main.py", "print('hello')")
        val wsUri = mock(Uri::class.java)
        `when`(wsUri.path).thenReturn("/workspaces/test")

        var turn = 0
        val adapter = ScriptedAdapter {
            turn++
            if (turn == 1) {
                ProviderTurnResponse(
                    textResponse = null,
                    toolCalls = listOf(
                        ToolCallRequest("tc_1", "read_file", """{"path":"main.py"}""", mapOf("path" to "main.py"))
                    ),
                    promptTokens = 500,
                    completionTokens = 20
                )
            } else {
                ProviderTurnResponse(
                    textResponse = "main.py prints hello.",
                    toolCalls = emptyList(),
                    promptTokens = 620,
                    completionTokens = 12
                )
            }
        }

        val harness = AgentHarness(
            toolExecutor = WorkspaceToolExecutor(repo, ScriptedExecutionProvider()),
            scope = CoroutineScope(Dispatchers.Unconfined),
            adapterProvider = { adapter }
        )
        harness.configureProvider(
            ProviderSettings(activeProvider = ModelProvider.GEMINI, activeModel = "gemini-2.5-flash"),
            apiKey = "test-key",
            autoRefresh = false
        )
        harness.updateContext(
            workspaceUri = wsUri,
            workspaceName = "Python Practice",
            activeFileName = "main.py",
            activeFileContent = "print('hello')",
            workspaceFiles = listOf(
                TaggedFileItem("challenges", true),
                TaggedFileItem("arena_sprint", true),
                TaggedFileItem("main.py", false)
            )
        )

        harness.startTask("explain what this project does")
        for (i in 0..30) {
            if (harness.status.value == HarnessStatus.COMPLETED) break
            kotlinx.coroutines.delay(10)
        }

        assertEquals(HarnessStatus.COMPLETED, harness.status.value)
        assertEquals(2, adapter.capturedRequests.size)
        // Static system prompt must remain byte-for-byte identical for KV-cache hits
        assertEquals(adapter.capturedRequests[0].systemPrompt, adapter.capturedRequests[1].systemPrompt)
        assertFalse(adapter.capturedRequests[0].systemPrompt.contains("print('hello')"))

        // Workspace context is injected onto the wire user message, not saved in visible UI message
        val wireUserMsg = adapter.capturedRequests[0].messages.first()
        assertTrue(wireUserMsg.content.contains("<workspace_context>"))
        assertTrue(wireUserMsg.content.contains("challenges/"))
        assertTrue(wireUserMsg.content.contains("arena_sprint/"))
        assertEquals("explain what this project does", harness.messages.value.first().content)
    }

    @Test
    fun testParallelReadExecutionReadCacheAndMutationInvalidation() = runBlocking {
        val repo = InMemoryWorkspaceRepo()
        val aDoc = repo.addFile("a.py", "def a(): return 1")
        val bDoc = repo.addFile("b.py", "def b(): return 2")
        val wsUri = mock(Uri::class.java)
        `when`(wsUri.path).thenReturn("/workspaces/test")

        var turn = 0
        val adapter = ScriptedAdapter {
            turn++
            when (turn) {
                1 -> ProviderTurnResponse(
                    textResponse = null,
                    toolCalls = listOf(
                        ToolCallRequest("c1", "read_file", """{"path":"a.py"}""", mapOf("path" to "a.py")),
                        ToolCallRequest("c2", "read_file", """{"path":"b.py"}""", mapOf("path" to "b.py"))
                    )
                )
                2 -> ProviderTurnResponse(
                    textResponse = null,
                    // Redundant identical read before any write -> should hit taskReadCache
                    toolCalls = listOf(
                        ToolCallRequest("c3", "read_file", """{"path":"a.py"}""", mapOf("path" to "a.py"))
                    )
                )
                3 -> ProviderTurnResponse(
                    textResponse = null,
                    toolCalls = listOf(
                        ToolCallRequest(
                            "c4",
                            "edit_file",
                            """{"path":"a.py","old_string":"return 1","new_string":"return 42"}""",
                            mapOf("path" to "a.py", "old_string" to "return 1", "new_string" to "return 42")
                        )
                    )
                )
                4 -> ProviderTurnResponse(
                    textResponse = null,
                    // Read after edit -> cache invalidated, must re-read fresh file!
                    toolCalls = listOf(
                        ToolCallRequest("c5", "read_file", """{"path":"a.py"}""", mapOf("path" to "a.py"))
                    )
                )
                else -> ProviderTurnResponse(
                    textResponse = "Updated a.py.",
                    toolCalls = emptyList()
                )
            }
        }

        val harness = AgentHarness(
            toolExecutor = WorkspaceToolExecutor(repo, ScriptedExecutionProvider()),
            scope = CoroutineScope(Dispatchers.Unconfined),
            adapterProvider = { adapter }
        )
        harness.configureProvider(
            ProviderSettings(
                activeProvider = ModelProvider.OPENAI,
                activeModel = "gpt-4o",
                autoApproveReadTools = true,
                autoApproveWriteTools = true,
                autoVerifyEdits = false
            ),
            apiKey = "test-key",
            autoRefresh = false
        )
        harness.updateContext(wsUri, "Test")
        harness.startTask("update a.py after checking a.py and b.py")

        for (i in 0..40) {
            if (harness.status.value == HarnessStatus.COMPLETED) break
            kotlinx.coroutines.delay(10)
        }

        assertEquals(HarnessStatus.COMPLETED, harness.status.value)
        // a.py readFile: Turn 1 (1) + Turn 2 (0, cached!) + Turn 3 edit_file reads originalText (1) + Turn 4 after invalidation (1) = 3 total repo reads
        assertEquals(3, repo.readCallCounts[aDoc.uri.toString()]?.get())
        assertEquals(1, repo.readCallCounts[bDoc.uri.toString()]?.get())

        // Verify Turn 3 saw cached marker from Turn 2
        val turn3ToolResult = adapter.capturedRequests[2].messages
            .flatMap { it.toolResults }
            .first { it.toolCallId == "c3" }
        assertTrue(turn3ToolResult.output.startsWith("[Cached:"))

        // Verify Turn 5 saw fresh updated content from Turn 4
        val turn5ToolResult = adapter.capturedRequests[4].messages
            .flatMap { it.toolResults }
            .first { it.toolCallId == "c5" }
        assertTrue(turn5ToolResult.output.contains("return 42"))
    }

    @Test
    fun testLoopGuardBreaksRepeatedIdenticalFailingToolCalls() = runBlocking {
        val repo = InMemoryWorkspaceRepo()
        val wsUri = mock(Uri::class.java)
        `when`(wsUri.path).thenReturn("/workspaces/test")

        val adapter = ScriptedAdapter { req ->
            if (req.toolMode == ToolMode.NONE) {
                ProviderTurnResponse(textResponse = "Stopped retrying and reporting error.", toolCalls = emptyList())
            } else {
                ProviderTurnResponse(
                    textResponse = null,
                    toolCalls = listOf(
                        ToolCallRequest("cmd_${req.messages.size}", "run_command", """{"command":"bad_cmd"}""", mapOf("command" to "bad_cmd"))
                    )
                )
            }
        }

        val harness = AgentHarness(
            toolExecutor = WorkspaceToolExecutor(repo, ScriptedExecutionProvider { _, _ -> CommandResult(1, "", "bad_cmd: not found", 1L) }),
            scope = CoroutineScope(Dispatchers.Unconfined),
            adapterProvider = { adapter }
        )
        harness.configureProvider(
            ProviderSettings(activeProvider = ModelProvider.OPENAI, activeModel = "gpt-4o", autoApproveWriteTools = true),
            apiKey = "test-key",
            autoRefresh = false
        )
        harness.updateContext(wsUri, "Test")
        harness.startTask("run bad_cmd")

        for (i in 0..40) {
            if (harness.status.value == HarnessStatus.COMPLETED) break
            kotlinx.coroutines.delay(10)
        }

        assertEquals(HarnessStatus.COMPLETED, harness.status.value)
        // Must break well before MAX_TURNS_PER_TASK (25): 3 executions + 2 loop warnings -> forced ToolMode.NONE on turn 6
        assertTrue("Expected <= 6 turns, got ${adapter.capturedRequests.size}", adapter.capturedRequests.size <= 6)
        assertEquals(ToolMode.NONE, adapter.capturedRequests.last().toolMode)
    }

    @Test
    fun testObservationMaskingAndBoundarySafeCompactionNeverOrphanToolResults() {
        val longOutput = "line\n".repeat(200)
        val messages = listOf(
            ChatMessage(role = MessageRole.USER, content = "Root request"),
            ChatMessage(
                role = MessageRole.ASSISTANT,
                content = "",
                toolCalls = listOf(ToolCallRequest("tc_1", "read_file", """{"path":"old.kt"}""", mapOf("path" to "old.kt")))
            ),
            ChatMessage(
                role = MessageRole.USER,
                content = "",
                toolResults = listOf(ToolCallResult("tc_1", "read_file", true, longOutput))
            ),
            ChatMessage(
                role = MessageRole.ASSISTANT,
                content = "",
                toolCalls = listOf(ToolCallRequest("tc_2", "read_file", """{"path":"mid.kt"}""", mapOf("path" to "mid.kt")))
            ),
            ChatMessage(
                role = MessageRole.USER,
                content = "",
                toolResults = listOf(ToolCallResult("tc_2", "read_file", true, longOutput))
            ),
            ChatMessage(role = MessageRole.ASSISTANT, content = "Thinking step"),
            ChatMessage(role = MessageRole.USER, content = "Follow-up")
        )

        val projected = ContextBudgetManager.projectForWire(messages, recentFullFidelityCount = 4)
        // Message at index 2 is older than last 4 -> masked
        assertTrue(projected[2].toolResults.single().output.contains("masked to save context"))
        // Message at index 4 is within last 4 -> preserved in full
        assertEquals(longOutput, projected[4].toolResults.single().output)

        // Compaction keeping last 4: splitIndex=3 is ASSISTANT(toolCalls=[tc_2]), clean boundary!
        // Compaction keeping last 3: splitIndex=4 lands on USER(toolResults=[tc_2]) -> must step back to 3!
        val compacted = ContextBudgetManager.compactBoundarySafe(messages, modifiedFiles = emptySet(), preserveLastCount = 3)
        // After root[0] and summary[1], compacted[2] MUST NOT be an orphaned toolResults user message
        assertTrue(compacted[2].toolResults.isEmpty())
        assertEquals(MessageRole.ASSISTANT, compacted[2].role)
        assertTrue(compacted[2].toolCalls.isNotEmpty())
    }

    @Test
    fun testGeminiAdapterToolConfigThinkingLevelAndThoughtSignature() = runBlocking {
        val adapter = GeminiAdapter()

        // 1. ToolMode.NONE + gemini-3.5-flash-lite thinkingBudget=0 -> mode=NONE, thinkingLevel="minimal"
        val reqGreeting = ProviderTurnRequest(
            systemPrompt = "Sys",
            messages = listOf(ChatMessage(role = MessageRole.USER, content = "hi")),
            tools = AgentTools.ALL_TOOLS,
            model = "gemini-3.5-flash-lite",
            apiKey = "k",
            thinkingBudget = 0,
            toolMode = ToolMode.NONE
        )
        val payloadGreeting = adapter.buildRequestPayload(reqGreeting)
        assertEquals("NONE", payloadGreeting.getJSONObject("toolConfig").getJSONObject("functionCallingConfig").getString("mode"))
        val thinkingCfg = payloadGreeting.getJSONObject("generationConfig").getJSONObject("thinkingConfig")
        assertEquals("minimal", thinkingCfg.getString("thinkingLevel"))
        assertFalse(thinkingCfg.has("includeThoughts"))

        // 2. gemini-2.0-flash omits thinkingConfig entirely
        val req20 = reqGreeting.copy(model = "gemini-2.0-flash", thinkingBudget = 2048)
        val payload20 = adapter.buildRequestPayload(req20)
        assertFalse(payload20.getJSONObject("generationConfig").has("thinkingConfig"))

        // 3. CamelCase thoughtSignature only (no duplicate snake_case)
        val tcMsg = ChatMessage(
            role = MessageRole.ASSISTANT,
            content = "",
            toolCalls = listOf(ToolCallRequest("1", "list_dir", "{}", emptyMap(), thoughtSignature = "sig_123"))
        )
        val payloadSig = adapter.buildRequestPayload(
            reqGreeting.copy(model = "gemini-2.5-flash", messages = listOf(tcMsg), toolMode = ToolMode.AUTO, thinkingBudget = 2048)
        )
        val fcPart = payloadSig.getJSONArray("contents").getJSONObject(0).getJSONArray("parts").getJSONObject(0)
        assertEquals("sig_123", fcPart.getString("thoughtSignature"))
        assertFalse(fcPart.has("thought_signature"))
    }

    @Test
    fun testOpenAIAdapterSkipsEmptyUserWrapperBeforeToolResults() {
        val adapter = OpenAIAdapter()
        val req = ProviderTurnRequest(
            systemPrompt = "Sys",
            messages = listOf(
                ChatMessage(role = MessageRole.USER, content = "Read main.py"),
                ChatMessage(
                    role = MessageRole.ASSISTANT,
                    content = "",
                    toolCalls = listOf(ToolCallRequest("call_1", "read_file", """{"path":"main.py"}"""))
                ),
                ChatMessage(
                    role = MessageRole.USER,
                    content = "",
                    toolResults = listOf(ToolCallResult("call_1", "read_file", true, "1: print(1)"))
                )
            ),
            tools = AgentTools.ALL_TOOLS,
            model = "gpt-4o",
            apiKey = "k",
            toolMode = ToolMode.NONE
        )

        val payload = adapter.buildRequestPayload(req)
        assertEquals("none", payload.getString("tool_choice"))
        val msgs = payload.getJSONArray("messages")
        // Expected roles: system, user, assistant, tool (NO empty user message between assistant and tool!)
        assertEquals(4, msgs.length())
        assertEquals("system", msgs.getJSONObject(0).getString("role"))
        assertEquals("user", msgs.getJSONObject(1).getString("role"))
        assertEquals("assistant", msgs.getJSONObject(2).getString("role"))
        assertEquals("tool", msgs.getJSONObject(3).getString("role"))
        assertEquals("call_1", msgs.getJSONObject(3).getString("tool_call_id"))
    }

    @Test
    fun testAnthropicAdapterPromptCachingAndEmptyToolsOmission() {
        val adapter = AnthropicAdapter()
        val req = ProviderTurnRequest(
            systemPrompt = "Static system prompt",
            messages = listOf(
                ChatMessage(role = MessageRole.USER, content = "turn 1"),
                ChatMessage(role = MessageRole.ASSISTANT, content = "reply 1"),
                ChatMessage(role = MessageRole.USER, content = "turn 2")
            ),
            tools = AgentTools.ALL_TOOLS,
            model = "claude-3-7-sonnet-20250219",
            apiKey = "k",
            toolMode = ToolMode.NONE
        )
        val payload = adapter.buildRequestPayload(req)
        val sysArr = payload.getJSONArray("system")
        assertEquals("ephemeral", sysArr.getJSONObject(0).getJSONObject("cache_control").getString("type"))

        val toolsArr = payload.getJSONArray("tools")
        assertTrue(toolsArr.getJSONObject(toolsArr.length() - 1).has("cache_control"))
        assertEquals("none", payload.getJSONObject("tool_choice").getString("type"))

        val msgsArr = payload.getJSONArray("messages")
        val penultimateContent = msgsArr.getJSONObject(1).getJSONArray("content")
        assertTrue(penultimateContent.getJSONObject(0).has("cache_control"))

        // Empty tools list omits "tools" key cleanly
        val noToolsPayload = adapter.buildRequestPayload(req.copy(tools = emptyList()))
        assertFalse(noToolsPayload.has("tools"))
    }

    @Test
    fun testWorkspaceToolExecutorDepthCommandBoundsAndVerifyWorkingDir() = runBlocking {
        val repo = InMemoryWorkspaceRepo()
        val dummyUri = mock(Uri::class.java)
        `when`(dummyUri.path).thenReturn("/data/user/0/com.klix.code/files/sandbox/rootfs/workspaces/alpha-ws")

        repo.dirEntries[""] = listOf(
            FileNode(uri = dummyUri, name = "challenges", isDirectory = true),
            FileNode(uri = dummyUri, name = "__pycache__", isDirectory = true),
            FileNode(uri = dummyUri, name = "README.md", isDirectory = false, size = 120L)
        )
        repo.dirEntries["challenges"] = listOf(
            FileNode(uri = dummyUri, name = "day1.py", isDirectory = false, size = 450L)
        )
        repo.dirEntries["__pycache__"] = listOf(
            FileNode(uri = dummyUri, name = "cache.pyc", isDirectory = false, size = 99L)
        )

        val hugeStdout = (1..400).joinToString("\n") { "log line $it: " + "x".repeat(40) }
        val fakeExec = ScriptedExecutionProvider { _, _ -> CommandResult(0, hugeStdout, "", 10L) }
        val executor = WorkspaceToolExecutor(repo, fakeExec)

        // 1. list_dir depth=2 maps challenges/day1.py in one call and skips __pycache__ recursion
        val listRes = executor.execute(
            dummyUri,
            ToolCallRequest("l1", "list_dir", """{"path":"","depth":2}""", mapOf("path" to "", "depth" to "2"))
        )
        assertTrue(listRes.isSuccess)
        assertTrue(listRes.output.contains("challenges/"))
        assertTrue(listRes.output.contains("day1.py"))
        assertFalse(listRes.output.contains("cache.pyc"))

        // 2. run_command truncates oversized stdout and spills full log to .klix/tmp/
        val cmdRes = executor.execute(
            dummyUri,
            ToolCallRequest("cmd99", "run_command", """{"command":"pytest"}""", mapOf("command" to "pytest"))
        )
        assertTrue(cmdRes.isSuccess)
        assertTrue(cmdRes.output.length < hugeStdout.length)
        assertTrue(cmdRes.output.contains(".klix/tmp/cmd_cmd99.log"))
        assertNotNull(repo.docs[".klix/tmp/cmd_cmd99.log"])

        // 3. verifyWorkspace passes active workspace workingDir
        repo.addFile("app.py", "def broken(:")
        val failExec = ScriptedExecutionProvider { _, _ -> CommandResult(1, "SyntaxError", "", 5L) }
        val failExecutor = WorkspaceToolExecutor(repo, failExec)
        val verifyErr = failExecutor.verifyWorkspace(dummyUri, setOf("app.py"))
        assertNotNull(verifyErr)
        assertEquals("/workspaces/alpha-ws", failExec.lastWorkingDir)
    }
}
