package com.klix.code.data.agent.provider

import com.klix.code.data.agent.model.DiscoveredModel
import com.klix.code.data.agent.model.ModelProvider
import com.klix.code.data.agent.tools.AgentTools
import com.klix.code.data.agent.tools.ToolCallRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AnthropicAdapter(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()
) : ModelProviderAdapter {

    internal fun buildRequestPayload(request: ProviderTurnRequest): JSONObject {
        val root = JSONObject()
        root.put("model", request.model)
        root.put("system", request.systemPrompt)

        if (request.thinkingBudget > 0) {
            val budget = maxOf(1024, request.thinkingBudget)
            val thinkingObj = JSONObject()
            thinkingObj.put("type", "enabled")
            thinkingObj.put("budget_tokens", budget)
            root.put("thinking", thinkingObj)
            // Claude API requires max_tokens to be strictly greater than budget_tokens
            root.put("max_tokens", maxOf(4096, budget + 4096))
            // Claude API requires temperature = 1.0 when thinking is enabled
            root.put("temperature", 1.0)
        } else {
            root.put("max_tokens", 4096)
            root.put("temperature", request.temperature.toDouble())
        }

        // Tools
        val toolsArray = JSONArray()
        for (tool in request.tools) {
            val tObj = JSONObject()
            tObj.put("name", tool.name)
            tObj.put("description", tool.description)
            tObj.put("input_schema", tool.toJsonSchema())
            toolsArray.put(tObj)
        }
        root.put("tools", toolsArray)

        // Messages
        val messagesArray = JSONArray()
        var currentRole: String? = null
        var currentContentArray: JSONArray? = null

        for (msg in request.messages) {
            val role = if (msg.role == MessageRole.USER) "user" else "assistant"
            val contentArray = JSONArray()

            for (att in msg.attachments) {
                appendAttachmentBlocks(att, contentArray)
            }

            if (msg.content.isNotBlank()) {
                val textBlock = JSONObject()
                textBlock.put("type", "text")
                textBlock.put("text", msg.content)
                contentArray.put(textBlock)
            }

            // If assistant initiated tool calls
            for (toolCall in msg.toolCalls) {
                val toolUseBlock = JSONObject()
                toolUseBlock.put("type", "tool_use")
                toolUseBlock.put("id", toolCall.id)
                toolUseBlock.put("name", toolCall.name)
                try {
                    toolUseBlock.put("input", JSONObject(toolCall.rawArguments))
                } catch (_: Exception) {
                    toolUseBlock.put("input", JSONObject())
                }
                contentArray.put(toolUseBlock)
            }

            // If user message is returning tool results
            for (result in msg.toolResults) {
                val toolResultBlock = JSONObject()
                toolResultBlock.put("type", "tool_result")
                toolResultBlock.put("tool_use_id", result.toolCallId)
                val content = if (result.isSuccess) result.output else "Error: ${result.error ?: "Unknown error"}"
                toolResultBlock.put("content", content)
                contentArray.put(toolResultBlock)
            }

            if (contentArray.length() == 0) continue

            if (role == currentRole && currentContentArray != null) {
                for (i in 0 until contentArray.length()) {
                    currentContentArray.put(contentArray.getJSONObject(i))
                }
            } else {
                val msgObj = JSONObject()
                msgObj.put("role", role)
                msgObj.put("content", contentArray)
                messagesArray.put(msgObj)
                currentRole = role
                currentContentArray = contentArray
            }
        }
        root.put("messages", messagesArray)
        return root
    }

    private fun appendAttachmentBlocks(att: ChatAttachment, contentArray: JSONArray) {
        when (att.kind) {
            AttachmentKind.IMAGE -> {
                val b64 = ChatAttachmentHelper.readBytesBase64(att)
                if (b64 != null) {
                    val mediaType = if (att.mimeType.lowercase() in setOf("image/jpeg", "image/png", "image/gif", "image/webp")) {
                        att.mimeType
                    } else {
                        "image/jpeg"
                    }
                    contentArray.put(
                        JSONObject()
                            .put("type", "image")
                            .put(
                                "source",
                                JSONObject()
                                    .put("type", "base64")
                                    .put("media_type", mediaType)
                                    .put("data", b64)
                            )
                    )
                } else {
                    contentArray.put(
                        JSONObject()
                            .put("type", "text")
                            .put("text", ChatAttachmentHelper.formatAttachmentTextBlock(att))
                    )
                }
            }
            AttachmentKind.VIDEO -> {
                contentArray.put(
                    JSONObject()
                        .put("type", "text")
                        .put("text", ChatAttachmentHelper.formatAttachmentTextBlock(att))
                )
                val frames = att.localPath?.let { ChatAttachmentHelper.extractVideoKeyFramesBase64(it, maxFrames = 4) }.orEmpty()
                for (frameB64 in frames) {
                    contentArray.put(
                        JSONObject()
                            .put("type", "image")
                            .put(
                                "source",
                                JSONObject()
                                    .put("type", "base64")
                                    .put("media_type", "image/jpeg")
                                    .put("data", frameB64)
                            )
                    )
                }
            }
            AttachmentKind.FILE -> {
                if (att.mimeType.equals("application/pdf", ignoreCase = true) &&
                    att.sizeBytes <= ChatAttachmentHelper.MAX_INLINE_PDF_BYTES
                ) {
                    val b64 = ChatAttachmentHelper.readBytesBase64(att)
                    if (b64 != null) {
                        contentArray.put(
                            JSONObject()
                                .put("type", "document")
                                .put(
                                    "source",
                                    JSONObject()
                                        .put("type", "base64")
                                        .put("media_type", "application/pdf")
                                        .put("data", b64)
                                )
                        )
                        return
                    }
                }
                contentArray.put(
                    JSONObject()
                        .put("type", "text")
                        .put("text", ChatAttachmentHelper.formatAttachmentTextBlock(att))
                )
            }
        }
    }

    override suspend fun sendTurn(request: ProviderTurnRequest): ProviderTurnResponse = withContext(Dispatchers.IO) {
        val root = buildRequestPayload(request)

        val requestBody = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val endpoint = request.customEndpoint?.ifBlank { null } ?: "https://api.anthropic.com/v1/messages"

        val httpRequest = Request.Builder()
            .url(endpoint)
            .addHeader("x-api-key", request.apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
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
                    providerName = "Anthropic",
                    rawMessage = errorMsg,
                    modelId = request.model
                )
            }

            val respJson = JSONObject(responseBody)
            val contentArr = respJson.optJSONArray("content") ?: JSONArray()

            var textResp: String? = null
            var thoughtResp: String? = null
            val toolCalls = mutableListOf<ToolCallRequest>()

            for (i in 0 until contentArr.length()) {
                val block = contentArr.getJSONObject(i)
                when (block.optString("type")) {
                    "text" -> {
                        textResp = (textResp ?: "") + block.optString("text")
                    }
                    "thinking" -> {
                        thoughtResp = (thoughtResp ?: "") + block.optString("thinking")
                    }
                    "tool_use" -> {
                        val id = block.optString("id")
                        val name = block.optString("name")
                        val inputObj = block.optJSONObject("input") ?: JSONObject()
                        val rawArgs = inputObj.toString()
                        toolCalls.add(
                            ToolCallRequest(
                                id = id,
                                name = name,
                                rawArguments = rawArgs,
                                parsedArguments = AgentTools.parseArguments(rawArgs)
                            )
                        )
                    }
                }
            }

            val usage = respJson.optJSONObject("usage")
            val promptTokens = usage?.optInt("input_tokens", 0) ?: 0
            val completionTokens = usage?.optInt("output_tokens", 0) ?: 0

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
        val endpoint = customEndpoint?.ifBlank { null } ?: "https://api.anthropic.com/v1/models"
        val request = Request.Builder()
            .url(endpoint)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .get()
            .build()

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
            val data = json.optJSONArray("data") ?: return emptyList()
            val list = mutableListOf<DiscoveredModel>()
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val id = item.optString("id")
                if (id.isBlank()) continue
                val name = item.optString("display_name", id)
                list.add(
                    DiscoveredModel(
                        id = id,
                        name = name,
                        provider = ModelProvider.ANTHROPIC,
                        isFree = false
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
