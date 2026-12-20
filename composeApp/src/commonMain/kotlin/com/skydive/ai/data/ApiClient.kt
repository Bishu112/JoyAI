package com.skydive.ai.data

import com.skydive.ai.model.ChatMessage
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.utils.io.readUTF8Line
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class ApiException(val status: Int, message: String) : Exception(message)

/**
 * Streams chat completions from any OpenAI-compatible endpoint
 * (OpenRouter, Groq, Gemini, DeepSeek, Anthropic, Ollama, Vercel gateway, ...).
 */
class ApiClient(private val client: HttpClient) {

    suspend fun streamChat(
        cfg: ProviderConfig,
        messages: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        maxTokens: Int,
        onDelta: (String) -> Unit,
    ) {
        val url = cfg.baseUrl.trimEnd('/') + "/chat/completions"
        val body = buildJsonObject {
            put("model", cfg.model)
            put("stream", true)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            putJsonArray("messages") {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                messages.forEach { m ->
                    add(buildJsonObject {
                        put("role", m.role)
                        put("content", m.content)
                    })
                }
            }
        }.toString()

        client.preparePost(url) {
            contentType(ContentType.Application.Json)
            if (cfg.apiKey.isNotBlank()) header("Authorization", "Bearer ${cfg.apiKey}")
            cfg.extraHeaders.forEach { (k, v) -> header(k, v) }
            setBody(body)
        }.execute { response ->
            val status = response.status.value
            if (status !in 200..299) {
                val errBody = try {
                    response.bodyAsText().take(400)
                } catch (e: Exception) {
                    ""
                }
                throw ApiException(status, errBody)
            }

            val channel = response.bodyAsChannel()
            while (!channel.isClosedForRead) {
                val line = channel.readUTF8Line() ?: break
                val data = line.trim()
                if (!data.startsWith("data:")) continue
                val payload = data.removePrefix("data:").trim()
                if (payload.isEmpty() || payload == "[DONE]") continue

                val delta = try {
                    val obj = Json.parseToJsonElement(payload).jsonObject
                    obj["choices"]?.jsonArray?.firstOrNull()?.jsonObject
                        ?.get("delta")?.jsonObject
                        ?.get("content")?.jsonPrimitive?.contentOrNull
                } catch (e: Exception) {
                    null
                }
                if (!delta.isNullOrEmpty()) onDelta(delta)
            }
        }
    }
}
