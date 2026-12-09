package com.klix.code

import android.net.Uri
import com.klix.code.data.agent.execution.CommandResult
import com.klix.code.data.agent.execution.ExecutionProvider
import com.klix.code.data.agent.harness.AgentHarness
import com.klix.code.data.agent.harness.HarnessStatus
import com.klix.code.data.agent.model.ModelProvider
import com.klix.code.data.agent.model.ProviderSettings
import com.klix.code.data.agent.provider.AnthropicAdapter
import com.klix.code.data.agent.provider.AttachmentKind
import com.klix.code.data.agent.provider.ChatAttachment
import com.klix.code.data.agent.provider.ChatAttachmentHelper
import com.klix.code.data.agent.provider.ChatMessage
import com.klix.code.data.agent.provider.GeminiAdapter
import com.klix.code.data.agent.provider.MessageRole
import com.klix.code.data.agent.provider.OpenAIAdapter
import com.klix.code.data.agent.provider.ProviderTurnRequest
import com.klix.code.data.agent.session.ChatSession
import com.klix.code.data.agent.tools.WorkspaceToolExecutor
import com.klix.code.data.model.FileNode
import com.klix.code.data.model.ProjectItem
import com.klix.code.data.repository.SearchMatch
import com.klix.code.data.repository.WorkspaceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Base64

class ChatAttachmentTest {

    private class FakeRepo : WorkspaceRepository {
        override suspend fun persistProjectPermission(uri: Uri, name: String) {}
        override suspend fun getRecentProjects(): List<ProjectItem> = emptyList()
        override suspend fun removeRecentProject(uri: Uri) {}
        override suspend fun loadTree(treeUri: Uri): FileNode? = null
        override suspend fun readFile(fileUri: Uri): String = ""
        override suspend fun writeFile(fileUri: Uri, content: String) {}
        override suspend fun createFile(parentDirUri: Uri, name: String): Uri? = null
        override suspend fun createDirectory(parentDirUri: Uri, name: String): Uri? = null
        override suspend fun delete(targetUri: Uri): Boolean = true
        override suspend fun rename(targetUri: Uri, newName: String): Boolean = true
        override suspend fun findDocumentByPath(treeUri: Uri, relativePath: String) = null
        override suspend fun findOrCreateDocumentByPath(treeUri: Uri, relativePath: String) = null
        override suspend fun searchFiles(treeUri: Uri, query: String, relativeScope: String?, maxResults: Int): List<SearchMatch> = emptyList()
        override suspend fun listDirectory(treeUri: Uri, relativePath: String): List<FileNode> = emptyList()
    }

    private class FakeExec : ExecutionProvider {
        override fun getTierName(): String = "Fake"
        override fun isAvailable(): Boolean = true
        override suspend fun runCommand(command: String, workingDir: String?) = CommandResult(0, "", "", 0)
    }

    @Test
    fun testChatSessionSerializationPreservesAttachments() {
        val imageAtt = ChatAttachment(
            id = "att_img",
            kind = AttachmentKind.IMAGE,
            displayName = "screenshot.png",
            mimeType = "image/png",
            sizeBytes = 2048L,
            localPath = "/tmp/screenshot.png",
            uriString = "content://media/1"
        )
        val videoAtt = ChatAttachment(
            id = "att_vid",
            kind = AttachmentKind.VIDEO,
            displayName = "demo.mp4",
            mimeType = "video/mp4",
            sizeBytes = 102400L,
            localPath = "/tmp/demo.mp4",
            durationMs = 15_000L
        )
        val fileAtt = ChatAttachment(
            id = "att_file",
            kind = AttachmentKind.FILE,
            displayName = "Main.kt",
            mimeType = "text/x-kotlin",
            sizeBytes = 512L,
            localPath = "/tmp/Main.kt",
            textPreview = "fun main() = println(\"hi\")"
        )

        val msg = ChatMessage(
            id = "m_att",
            role = MessageRole.USER,
            content = "",
            attachments = listOf(imageAtt, videoAtt, fileAtt)
        )
        val session = ChatSession(id = "s_att", title = "Media Chat", messages = listOf(msg))

        assertEquals("3 attachments", session.previewText)

        val restored = ChatSession.fromJson(session.toJson())
        assertEquals(1, restored.messages.size)
        val restoredAtts = restored.messages[0].attachments
        assertEquals(3, restoredAtts.size)

        assertEquals(AttachmentKind.IMAGE, restoredAtts[0].kind)
        assertEquals("screenshot.png", restoredAtts[0].displayName)
        assertEquals("image/png", restoredAtts[0].mimeType)
        assertEquals(2048L, restoredAtts[0].sizeBytes)
        assertEquals("/tmp/screenshot.png", restoredAtts[0].localPath)

        assertEquals(AttachmentKind.VIDEO, restoredAtts[1].kind)
        assertEquals(15_000L, restoredAtts[1].durationMs)

        assertEquals(AttachmentKind.FILE, restoredAtts[2].kind)
        assertEquals("fun main() = println(\"hi\")", restoredAtts[2].textPreview)
    }

    @Test
    fun testGeminiAdapterBuildsMultimodalPartsForImageVideoPdfAndCode() = runBlocking {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "klix_att_test_gemini_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val imgFile = File(tempDir, "pic.png").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
            val vidFile = File(tempDir, "clip.mp4").apply { writeBytes(byteArrayOf(5, 6, 7, 8)) }
            val pdfFile = File(tempDir, "spec.pdf").apply { writeBytes("%PDF-1.4".toByteArray()) }
            val ktFile = File(tempDir, "App.kt").apply { writeText("package demo\nfun run() {}") }

            val attachments = listOf(
                ChatAttachment(kind = AttachmentKind.IMAGE, displayName = "pic.png", mimeType = "image/png", sizeBytes = imgFile.length(), localPath = imgFile.absolutePath),
                ChatAttachment(kind = AttachmentKind.VIDEO, displayName = "clip.mp4", mimeType = "video/mp4", sizeBytes = vidFile.length(), localPath = vidFile.absolutePath, durationMs = 5000L),
                ChatAttachment(kind = AttachmentKind.FILE, displayName = "spec.pdf", mimeType = "application/pdf", sizeBytes = pdfFile.length(), localPath = pdfFile.absolutePath),
                ChatAttachment(kind = AttachmentKind.FILE, displayName = "App.kt", mimeType = "text/x-kotlin", sizeBytes = ktFile.length(), localPath = ktFile.absolutePath, textPreview = ktFile.readText())
            )

            val request = ProviderTurnRequest(
                systemPrompt = "You are helpful.",
                messages = listOf(ChatMessage(role = MessageRole.USER, content = "Review these", attachments = attachments)),
                tools = emptyList(),
                model = "gemini-2.5-flash",
                apiKey = "test-key"
            )

            val payload = GeminiAdapter().buildRequestPayload(request)
            val parts = payload.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
            assertEquals(5, parts.length())
            assertEquals("Review these", parts.getJSONObject(0).getString("text"))

            val imgInline = parts.getJSONObject(1).getJSONObject("inline_data")
            assertEquals("image/png", imgInline.getString("mime_type"))
            assertEquals(Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3, 4)), imgInline.getString("data"))

            val vidInline = parts.getJSONObject(2).getJSONObject("inline_data")
            assertEquals("video/mp4", vidInline.getString("mime_type"))

            val pdfInline = parts.getJSONObject(3).getJSONObject("inline_data")
            assertEquals("application/pdf", pdfInline.getString("mime_type"))

            val codeText = parts.getJSONObject(4).getString("text")
            assertTrue(codeText.contains("[Attached File: App.kt"))
            assertTrue(codeText.contains("fun run() {}"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testOpenAIAdapterBuildsMultimodalContentArray() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "klix_att_test_openai_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val imgFile = File(tempDir, "photo.jpg").apply { writeBytes(byteArrayOf(9, 10, 11)) }
            val pdfFile = File(tempDir, "doc.pdf").apply { writeBytes("%PDF-1.7".toByteArray()) }
            val jsonFile = File(tempDir, "config.json").apply { writeText("{\"env\":\"prod\"}") }

            val attachments = listOf(
                ChatAttachment(kind = AttachmentKind.IMAGE, displayName = "photo.jpg", mimeType = "image/jpeg", sizeBytes = imgFile.length(), localPath = imgFile.absolutePath),
                ChatAttachment(kind = AttachmentKind.FILE, displayName = "doc.pdf", mimeType = "application/pdf", sizeBytes = pdfFile.length(), localPath = pdfFile.absolutePath),
                ChatAttachment(kind = AttachmentKind.FILE, displayName = "config.json", mimeType = "application/json", sizeBytes = jsonFile.length(), localPath = jsonFile.absolutePath, textPreview = jsonFile.readText())
            )

            val request = ProviderTurnRequest(
                systemPrompt = "",
                messages = listOf(ChatMessage(role = MessageRole.USER, content = "", attachments = attachments)),
                tools = emptyList(),
                model = "gpt-4o",
                apiKey = "test-key"
            )

            val payload = OpenAIAdapter().buildRequestPayload(request)
            val contentArr = payload.getJSONArray("messages").getJSONObject(0).getJSONArray("content")
            assertEquals(3, contentArr.length())

            val imgPart = contentArr.getJSONObject(0)
            assertEquals("image_url", imgPart.getString("type"))
            assertTrue(imgPart.getJSONObject("image_url").getString("url").startsWith("data:image/jpeg;base64,"))

            val pdfPart = contentArr.getJSONObject(1)
            assertEquals("file", pdfPart.getString("type"))
            assertEquals("doc.pdf", pdfPart.getJSONObject("file").getString("filename"))

            val textPart = contentArr.getJSONObject(2)
            assertEquals("text", textPart.getString("type"))
            assertTrue(textPart.getString("text").contains("\"env\":\"prod\""))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testAnthropicAdapterBuildsImageAndDocumentBlocks() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "klix_att_test_anthropic_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val imgFile = File(tempDir, "ui.webp").apply { writeBytes(byteArrayOf(12, 13, 14)) }
            val pdfFile = File(tempDir, "brief.pdf").apply { writeBytes("%PDF-1.5".toByteArray()) }

            val attachments = listOf(
                ChatAttachment(kind = AttachmentKind.IMAGE, displayName = "ui.webp", mimeType = "image/webp", sizeBytes = imgFile.length(), localPath = imgFile.absolutePath),
                ChatAttachment(kind = AttachmentKind.FILE, displayName = "brief.pdf", mimeType = "application/pdf", sizeBytes = pdfFile.length(), localPath = pdfFile.absolutePath)
            )

            val request = ProviderTurnRequest(
                systemPrompt = "System",
                messages = listOf(ChatMessage(role = MessageRole.USER, content = "Inspect UI", attachments = attachments)),
                tools = emptyList(),
                model = "claude-3-7-sonnet-20250219",
                apiKey = "test-key"
            )

            val payload = AnthropicAdapter().buildRequestPayload(request)
            val contentArr = payload.getJSONArray("messages").getJSONObject(0).getJSONArray("content")
            assertEquals(3, contentArr.length())

            val imgBlock = contentArr.getJSONObject(0)
            assertEquals("image", imgBlock.getString("type"))
            assertEquals("image/webp", imgBlock.getJSONObject("source").getString("media_type"))

            val docBlock = contentArr.getJSONObject(1)
            assertEquals("document", docBlock.getString("type"))
            assertEquals("application/pdf", docBlock.getJSONObject("source").getString("media_type"))

            val textBlock = contentArr.getJSONObject(2)
            assertEquals("text", textBlock.getString("type"))
            assertEquals("Inspect UI", textBlock.getString("text"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testAttachmentHelperFormattingAndStartTaskWithAttachmentOnly() = runBlocking {
        assertEquals("0 B", ChatAttachmentHelper.formatFileSize(0L))
        assertEquals("512 B", ChatAttachmentHelper.formatFileSize(512L))
        assertEquals("2.0 KB", ChatAttachmentHelper.formatFileSize(2048L))
        assertEquals("0:15", ChatAttachmentHelper.formatDuration(15_000L))
        assertTrue(ChatAttachmentHelper.isTextLikeFile("application/octet-stream", "MainActivity.kt"))

        val scope = CoroutineScope(Dispatchers.Unconfined)
        val harness = AgentHarness(WorkspaceToolExecutor(FakeRepo(), FakeExec()), scope)
        // Missing API key path still records error, while non-empty attachments with blank key hits missing key check instead of silent return
        harness.configureProvider(ProviderSettings(activeProvider = ModelProvider.GEMINI), apiKey = "", autoRefresh = false)
        val att = ChatAttachment(kind = AttachmentKind.IMAGE, displayName = "photo.jpg", mimeType = "image/jpeg", sizeBytes = 1024L)
        harness.startTask(userPrompt = "", attachments = listOf(att))

        assertEquals(HarnessStatus.ERROR, harness.status.value)
        assertNotNull(harness.messages.value.firstOrNull())
    }
}

