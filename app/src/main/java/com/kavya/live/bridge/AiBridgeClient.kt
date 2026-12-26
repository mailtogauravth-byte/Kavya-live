package com.kavya.live.bridge

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Minimal API bridge. Calls only the endpoint selected by the user. */
class AiBridgeClient {
    suspend fun send(connection: ProviderConnection, turns: List<ChatTurn>): BridgeReply =
        withContext(Dispatchers.IO) {
            require(connection.apiKey.isNotBlank()) { "Connect this provider with your own API key first." }
            require(turns.isNotEmpty()) { "Add a message before sending." }
            val endpoint = connection.endpoint.ifBlank { connection.provider.defaultEndpoint }
            require(endpoint.startsWith("https://")) { "Provider endpoints must use HTTPS." }
            val body = when (connection.provider) {
                AiProvider.OPENAI, AiProvider.OPENAI_COMPATIBLE -> openAiBody(connection, turns)
                AiProvider.ANTHROPIC -> anthropicBody(connection, turns)
                AiProvider.GEMINI -> geminiBody(connection, turns)
            }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                when (connection.provider) {
                    AiProvider.ANTHROPIC -> {
                        setRequestProperty("x-api-key", connection.apiKey)
                        setRequestProperty("anthropic-version", "2023-06-01")
                    }
                    AiProvider.GEMINI -> Unit // Gemini API key is added as a query parameter below.
                    else -> setRequestProperty("Authorization", "Bearer ${connection.apiKey}")
                }
            }
            val finalUrl = if (connection.provider == AiProvider.GEMINI) {
                URL(endpoint + if (endpoint.contains("?")) "&key=" else "?key=" + connection.apiKey)
            } else URL(endpoint)
            try {
                val actual = if (connection.provider == AiProvider.GEMINI) {
                    (finalUrl.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"; connectTimeout = 20_000; readTimeout = 60_000; doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                    }
                } else conn
                actual.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = actual.responseCode
                val stream = if (code in 200..299) actual.inputStream else actual.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                if (code !in 200..299) throw IllegalStateException("Provider returned HTTP $code: ${safeError(response)}")
                BridgeReply(connection.provider, connection.model, extractText(connection.provider, JSONObject(response)))
            } finally {
                conn.disconnect()
            }
        }

    private fun openAiBody(c: ProviderConnection, turns: List<ChatTurn>) = JSONObject()
        .put("model", c.model)
        .put("messages", JSONArray().also { array -> turns.forEach { array.put(JSONObject().put("role", it.role).put("content", it.content)) } })

    private fun anthropicBody(c: ProviderConnection, turns: List<ChatTurn>): JSONObject {
        val system = turns.filter { it.role == "system" }.joinToString("\n") { it.content }
        val messages = JSONArray()
        turns.filter { it.role != "system" }.forEach { messages.put(JSONObject().put("role", it.role).put("content", it.content)) }
        return JSONObject().put("model", c.model).put("max_tokens", 1200).put("messages", messages).apply {
            if (system.isNotBlank()) put("system", system)
        }
    }

    private fun geminiBody(c: ProviderConnection, turns: List<ChatTurn>): JSONObject {
        val contents = JSONArray()
        turns.filter { it.role != "system" }.forEach {
            contents.put(JSONObject().put("role", if (it.role == "assistant") "model" else "user")
                .put("parts", JSONArray().put(JSONObject().put("text", it.content))))
        }
        val system = turns.filter { it.role == "system" }.joinToString("\n") { it.content }
        return JSONObject().put("contents", contents).apply {
            if (system.isNotBlank()) put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
        }
    }

    private fun extractText(provider: AiProvider, json: JSONObject): String = when (provider) {
        AiProvider.OPENAI, AiProvider.OPENAI_COMPATIBLE ->
            json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content")
        AiProvider.ANTHROPIC -> {
            val blocks = json.getJSONArray("content")
            (0 until blocks.length()).mapNotNull { blocks.optJSONObject(it)?.optString("text") }
                .filter { it.isNotBlank() }.joinToString("\n")
        }
        AiProvider.GEMINI -> json.getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0).optString("text")
    }.also { require(it.isNotBlank()) { "The provider returned an empty response." } }

    private fun safeError(raw: String): String = try {
        JSONObject(raw).optJSONObject("error")?.optString("message")?.take(400) ?: raw.take(400)
    } catch (_: Exception) { raw.take(400) }
}
