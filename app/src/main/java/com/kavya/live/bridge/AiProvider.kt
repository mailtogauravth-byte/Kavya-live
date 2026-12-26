package com.kavya.live.bridge

/** Providers Kavya can call through documented HTTPS APIs. */
enum class AiProvider(val displayName: String, val defaultEndpoint: String) {
    OPENAI("OpenAI", "https://api.openai.com/v1/chat/completions"),
    ANTHROPIC("Claude", "https://api.anthropic.com/v1/messages"),
    GEMINI("Gemini", "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"),
    OPENAI_COMPATIBLE("OpenAI-compatible / Llama host", "");

    companion object {
        fun fromId(id: String): AiProvider? = entries.firstOrNull { it.name == id }
    }
}

data class ProviderConnection(
    val provider: AiProvider,
    val apiKey: String,
    val model: String,
    val endpoint: String = provider.defaultEndpoint
)

data class ChatTurn(val role: String, val content: String)
data class BridgeReply(val provider: AiProvider, val model: String, val text: String)
