package com.skydive.ai.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val role: String, // "user" | "assistant"
    val content: String,
    val provider: String? = null,
)

enum class ChatMode { AUTO, ONLINE_ONLY, OFFLINE_ONLY }

enum class ProviderStatus { READY, NO_KEY, DISABLED, COOLDOWN, QUOTA, ERROR }
