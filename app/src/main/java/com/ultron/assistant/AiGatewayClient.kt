package com.ultron.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatMessage(val text: String, val fromUser: Boolean)

class AiGatewayClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(55, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun chat(config: GatewayConfig, provider: String, model: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val history = JSONArray()
            messages.takeLast(30).forEach {
                history.put(JSONObject().put("role", if (it.fromUser) "user" else "assistant").put("content", it.text))
            }
            val json = JSONObject().put("provider", provider.lowercase()).put("model", model)
                .put("mode", "student").put("messages", history).toString()
            val request = Request.Builder().url(config.baseUrl.trimEnd('/') + "/v1/chat")
                .header("Authorization", "Bearer ${config.appToken}")
                .post(json.toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching { JSONObject(body).optString("detail") }.getOrNull()
                    throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "Gateway request failed (${response.code}).")
                }
                JSONObject(body).optString("text").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("The AI provider returned an empty response.")
            }
        }
}
