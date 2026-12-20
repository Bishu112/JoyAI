package com.skydive.ai.local

import com.skydive.ai.model.ChatMessage
import okio.Path

/**
 * On-device GGUF inference via llama.cpp.
 * The load/generate calls are blocking - always invoke from a background dispatcher.
 */
interface LocalEngine {
    val loadedModel: String?

    fun load(path: String)
    fun unload()

    /** Streams tokens through [onToken] and returns the full reply. */
    fun generate(
        messages: List<ChatMessage>,
        systemPrompt: String,
        maxTokens: Int,
        onToken: (String) -> Unit,
    ): String
}

expect fun createLocalEngine(): LocalEngine

/** File name from a path stored on either platform (handles '/' and '\\'). */
fun fileNameOf(path: String): String =
    path.replace('\\', '/').substringAfterLast('/')

/** Directory where GGUF model files are downloaded to. */
expect fun modelsDir(): Path

data class OfflinePreset(
    val id: String,
    val name: String,
    val url: String,
    val fileName: String,
    val sizeGb: Float,
    val recommended: Boolean = false,
)

val offlinePresets = listOf(
    OfflinePreset(
        id = "qwen15",
        name = "Qwen 2.5 1.5B Instruct (Q4)",
        url = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
        fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
        sizeGb = 1.1f,
        recommended = true,
    ),
    OfflinePreset(
        id = "llama1b",
        name = "Llama 3.2 1B Instruct (Q4)",
        url = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
        fileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
        sizeGb = 0.8f,
        recommended = true,
    ),
    OfflinePreset(
        id = "dsr1",
        name = "DeepSeek R1 Distill Qwen 1.5B (Q4)",
        url = "https://huggingface.co/bartowski/DeepSeek-R1-Distill-Qwen-1.5B-GGUF/resolve/main/DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf",
        fileName = "DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf",
        sizeGb = 1.1f,
    ),
    OfflinePreset(
        id = "llama3b",
        name = "Llama 3.2 3B Instruct (Q4)",
        url = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
        fileName = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
        sizeGb = 2.0f,
    ),
)
