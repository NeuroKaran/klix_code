package com.klix.code.data.agent.provider

import com.klix.code.data.agent.model.DiscoveredModel
import com.klix.code.data.agent.model.ModelProvider
import com.klix.code.data.agent.tools.AgentTools
import com.klix.code.data.agent.tools.ToolCallRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class GeminiAdapter(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()
) : ModelProviderAdapter {

    internal suspend fun buildRequestPayload(request: ProviderTurnRequest): JSONObject {
        val root = JSONObject()

        // System instruction
        if (request.systemPrompt.isNotBlank()) {
            val sysObj = JSONObject()
            val sysParts = JSONArray().put(JSONObject().put("text", request.systemPrompt))
            sysObj.put("parts", sysParts)
            root.put("system_instruction", sysObj)
        }

        // Contents
        val contentsArray = JSONArray()
        var currentRole: String? = null
        var currentPartsArray: JSONArray? = null

        for (msg in request.messages) {
            val role = if (msg.role == MessageRole.USER) "user" else "model"
            val partsArray = JSONArray()

            if (msg.role != MessageRole.USER && !msg.thought.isNullOrBlank()) {
                val thoughtPart = JSONObject()
                thoughtPart.put("text", msg.thought)
                thoughtPart.put("thought", true)
                partsArray.put(thoughtPart)
            }

            if (msg.content.isNotBlank()) {
                partsArray.put(JSONObject().put("text", msg.content))
            }

            for (att in msg.attachments) {
                appendAttachmentParts(att, request.apiKey, partsArray)
            }

            for (tc in msg.toolCalls) {
                val partObj = JSONObject()
                if (!tc.thoughtSignature.isNullOrBlank()) {
                    partObj.put("thought_signature", tc.thoughtSignature)
                    partObj.put("thoughtSignature", tc.thoughtSignature)
                }
                val fcObj = JSONObject()
                fcObj.put("name", tc.name)
                try {
                    fcObj.put("args", JSONObject(tc.rawArguments))
                } catch (_: Exception) {
                    fcObj.put("args", JSONObject())
                }
                partObj.put("functionCall", fcObj)
                partsArray.put(partObj)
            }

            for (result in msg.toolResults) {
                val frObj = JSONObject()
                frObj.put("name", result.name)
                val responseObj = JSONObject()
                responseObj.put("result", if (result.isSuccess) result.output else "Error: ${result.error ?: "Unknown error"}")
                frObj.put("response", responseObj)
                partsArray.put(JSONObject().put("functionResponse", frObj))
            }

            if (partsArray.length() == 0) continue

            if (role == currentRole && currentPartsArray != null) {
                for (i in 0 until partsArray.length()) {
                    currentPartsArray.put(partsArray.getJSONObject(i))
                }
            } else {
                val contentObj = JSONObject()
                contentObj.put("role", role)
                contentObj.put("parts", partsArray)
                contentsArray.put(contentObj)
                currentRole = role
                currentPartsArray = partsArray
            }
        }
        root.put("contents", contentsArray)

        // Tools
        if (request.tools.isNotEmpty()) {
            val functionDeclarations = JSONArray()
            for (tool in request.tools) {
                val decl = JSONObject()
                decl.put("name", tool.name)
                decl.put("description", tool.description)
                decl.put("parameters", tool.toJsonSchema())
                functionDeclarations.put(decl)
            }
            val toolsArray = JSONArray().put(JSONObject().put("functionDeclarations", functionDeclarations))
            root.put("tools", toolsArray)
        }

        // Generation Config
        val genConfig = JSONObject()
        genConfig.put("temperature", request.temperature.toDouble())
        if (request.thinkingBudget > 0 && !request.model.contains("1.5")) {
            val thinkingConfig = JSONObject()
            thinkingConfig.put("thinkingBudget", request.thinkingBudget)
            genConfig.put("thinkingConfig", thinkingConfig)
        }
        root.put("generationConfig", genConfig)
        return root
    }

    private suspend fun appendAttachmentParts(
        att: ChatAttachment,
        apiKey: String,
        partsArray: JSONArray
    ) {
        when (att.kind) {
            AttachmentKind.IMAGE -> {
                val b64 = ChatAttachmentHelper.readBytesBase64(att)
                if (b64 != null) {
                    partsArray.put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject()
                                .put("mime_type", att.mimeType)
                                .put("data", b64)
                        )
                    )
                } else {
                    partsArray.put(JSONObject().put("text", ChatAttachmentHelper.formatAttachmentTextBlock(att)))
                }
            }
            AttachmentKind.VIDEO -> {
                val fileSize = att.localPath?.let { File(it).takeIf(File::exists)?.length() } ?: att.sizeBytes
                if (fileSize in 1..ChatAttachmentHelper.MAX_INLINE_GEMINI_MEDIA_BYTES) {
                    val b64 = ChatAttachmentHelper.readBytesBase64(att)
                    if (b64 != null) {
                        partsArray.put(
                            JSONObject().put(
                                "inline_data",
                                JSONObject()
                                    .put("mime_type", att.mimeType)
                                    .put("data", b64)
                            )
                        )
                        return
                    }
                }
                val uploadedUri = if (apiKey.isNotBlank()) {
                    uploadFileToGeminiFilesApi(att, apiKey)
                } else null
                if (uploadedUri != null) {
                    partsArray.put(
                        JSONObject().put(
                            "file_data",
                            JSONObject()
                                .put("mime_type", att.mimeType)
                                .put("file_uri", uploadedUri)
                        )
                    )
                } else {
                    partsArray.put(JSONObject().put("text", ChatAttachmentHelper.formatAttachmentTextBlock(att)))
                    val frames = att.localPath?.let { ChatAttachmentHelper.extractVideoKeyFramesBase64(it, maxFrames = 4) }.orEmpty()
                    for (frameB64 in frames) {
                        partsArray.put(
                            JSONObject().put(
                                "inline_data",
                                JSONObject()
                                    .put("mime_type", "image/jpeg")
                                    .put("data", frameB64)
                            )
                        )
                    }
                }
            }
            AttachmentKind.FILE -> {
                if (att.mimeType.equals("application/pdf", ignoreCase = true) &&
                    att.sizeBytes <= ChatAttachmentHelper.MAX_INLINE_PDF_BYTES
                ) {
                    val b64 = ChatAttachmentHelper.readBytesBase64(att)
                    if (b64 != null) {
                        partsArray.put(
                            JSONObject().put(
                                "inline_data",
                                JSONObject()
                                    .put("mime_type", "application/pdf")
                                    .put("data", b64)
                            )
                        )
                        return
                    }
                }
                partsArray.put(JSONObject().put("text", ChatAttachmentHelper.formatAttachmentTextBlock(att)))
            }
        }
    }

    private suspend fun uploadFileToGeminiFilesApi(att: ChatAttachment, apiKey: String): String? {
        val path = att.localPath ?: return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return try {
            val startBody = JSONObject()
                .put("file", JSONObject().put("display_name", att.displayName))
                .toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val startReq = Request.Builder()
                .url("https://generativelanguage.googleapis.com/upload/v1beta/files?key=$apiKey")
                .addHeader("X-Goog-Upload-Protocol", "resumable")
                .addHeader("X-Goog-Upload-Command", "start")
                .addHeader("X-Goog-Upload-Header-Content-Length", file.length().toString())
                .addHeader("X-Goog-Upload-Header-Content-Type", att.mimeType)
                .post(startBody)
                .build()

            val uploadUrl = client.newCall(startReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.header("X-Goog-Upload-URL")
            } ?: return null

            val uploadReq = Request.Builder()
                .url(uploadUrl)
                .addHeader("Content-Length", file.length().toString())
                .addHeader("X-Goog-Upload-Offset", "0")
                .addHeader("X-Goog-Upload-Command", "upload, finalize")
                .post(file.asRequestBody(att.mimeType.toMediaType()))
                .build()

            val fileJson = client.newCall(uploadReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                JSONObject(body).optJSONObject("file")
            } ?: return null

            val fileUri = fileJson.optString("uri").takeIf { it.isNotBlank() } ?: return null
            val fileName = fileJson.optString("name").takeIf { it.isNotBlank() }
            var state = fileJson.optString("state", "ACTIVE")

            if (state == "PROCESSING" && fileName != null) {
                repeat(15) {
                    delay(1500)
                    val pollReq = Request.Builder()
                        .url("https://generativelanguage.googleapis.com/v1beta/$fileName?key=$apiKey")
                        .get()
                        .build()
                    val pollState = client.newCall(pollReq).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val body = resp.body?.string() ?: return@use null
                        JSONObject(body).optString("state")
                    }
                    if (pollState == "ACTIVE") {
                        state = "ACTIVE"
                        return@repeat
                    } else if (pollState == "FAILED") {
                        return null
                    }
                }
            }
            if (state == "FAILED") null else fileUri
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun sendTurn(request: ProviderTurnRequest): ProviderTurnResponse = withContext(Dispatchers.IO) {
        val root = buildRequestPayload(request)

        val requestBody = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/${request.model}:generateContent?key=${request.apiKey}"

        val httpRequest = Request.Builder()
            .url(endpoint)
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        client.newCall(httpRequest).execute().use { response ->
            val responseBody = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                val errorMsg = try {
                    val errJson = JSONObject(responseBody)
                    errJson.optJSONObject("error")?.optString("message") ?: responseBody
                } catch (_: Exception) {
                    responseBody
                }
                throw ApiError.fromHttpResponse(
                    httpCode = response.code,
                    providerName = "Gemini",
                    rawMessage = errorMsg,
                    modelId = request.model
                )
            }

            val respJson = JSONObject(responseBody)
            val candidates = respJson.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                return@withContext ProviderTurnResponse(
                    textResponse = null,
                    thoughtResponse = null,
                    toolCalls = emptyList(),
                    rawJson = responseBody
                )
            }

            val candidate = candidates.getJSONObject(0)
            val content = candidate.optJSONObject("content")
            val parts = content?.optJSONArray("parts")

            var textResp: String? = null
            var thoughtResp: String? = null
            val toolCalls = mutableListOf<ToolCallRequest>()

            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val part = parts.getJSONObject(i)
                    val isThought = part.optBoolean("thought", false)

                    if (part.has("text")) {
                        val text = part.optString("text")
                        if (isThought) {
                            thoughtResp = (thoughtResp ?: "") + text
                        } else {
                            textResp = (textResp ?: "") + text
                        }
                    }
                    if (part.has("functionCall")) {
                        val fc = part.getJSONObject("functionCall")
                        val name = fc.optString("name")
                        val argsObj = fc.optJSONObject("args") ?: JSONObject()
                        val rawArgs = argsObj.toString()

                        val signature = when {
                            part.has("thought_signature") && !part.isNull("thought_signature") -> part.optString("thought_signature")
                            part.has("thoughtSignature") && !part.isNull("thoughtSignature") -> part.optString("thoughtSignature")
                            fc.has("thought_signature") && !fc.isNull("thought_signature") -> fc.optString("thought_signature")
                            fc.has("thoughtSignature") && !fc.isNull("thoughtSignature") -> fc.optString("thoughtSignature")
                            else -> null
                        }

                        toolCalls.add(
                            ToolCallRequest(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                rawArguments = rawArgs,
                                parsedArguments = AgentTools.parseArguments(rawArgs),
                                thoughtSignature = signature
                            )
                        )
                    }
                }
            }

            val usage = respJson.optJSONObject("usageMetadata")
            val promptTokens = usage?.optInt("promptTokenCount", 0) ?: 0
            val completionTokens = usage?.optInt("candidatesTokenCount", 0) ?: 0

            ProviderTurnResponse(
                textResponse = textResp,
                thoughtResponse = thoughtResp,
                toolCalls = toolCalls,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                rawJson = responseBody
            )
        }
    }

    override suspend fun listModels(apiKey: String, customEndpoint: String?): List<DiscoveredModel> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext emptyList()
        val url = "https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey"
        val request = Request.Builder().url(url).get().build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                parseModelsJson(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    internal fun parseModelsJson(jsonString: String): List<DiscoveredModel> {
        return try {
            val json = JSONObject(jsonString)
            val modelsArr = json.optJSONArray("models") ?: return emptyList()
            val list = mutableListOf<DiscoveredModel>()

            for (i in 0 until modelsArr.length()) {
                val item = modelsArr.getJSONObject(i)
                val rawName = item.optString("name")
                val id = rawName.removePrefix("models/")
                if (id.isBlank()) continue

                val methods = item.optJSONArray("supportedGenerationMethods")
                var supportsGenerate = false
                if (methods != null) {
                    for (j in 0 until methods.length()) {
                        if (methods.getString(j) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                } else {
                    supportsGenerate = true
                }
                if (!supportsGenerate) continue

                val displayName = item.optString("displayName", id)
                val description = item.optString("description").takeIf { it.isNotBlank() }

                list.add(
                    DiscoveredModel(
                        id = id,
                        name = displayName,
                        description = description,
                        isFree = false,
                        provider = ModelProvider.GEMINI
                    )
                )
            }

            list.sortByDescending {
                when {
                    it.id.startsWith("gemini-2.5") -> 100
                    it.id.startsWith("gemini-3.1") -> 95
                    it.id.startsWith("gemini-2.0") -> 90
                    it.id.startsWith("gemini-1.5") -> 80
                    else -> 10
                }
            }

            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
