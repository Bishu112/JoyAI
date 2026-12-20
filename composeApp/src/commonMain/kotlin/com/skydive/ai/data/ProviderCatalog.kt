package com.skydive.ai.data

import com.skydive.ai.model.ChatMessage
import com.skydive.ai.model.ChatMode
import kotlinx.serialization.Serializable

const val DEFAULT_SYSTEM_PROMPT =
    "You are Joy, a friendly and helpful AI assistant. Answer clearly and concisely."

@Serializable
data class ProviderConfig(
    val id: String,
    val name: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String = "",
    val extraHeaders: Map<String, String> = emptyMap(),
    // true when the endpoint needs no key at all (e.g. local Ollama, Pollinations)
    val noAuth: Boolean = false,
    val enabled: Boolean = true,
    val isFree: Boolean = false,
    // self-imposed daily request limit; 0 = unlimited
    val dailyQuota: Long = 0,
    val usageToday: Long = 0,
    val usageDayEpoch: Long = 0,
    val note: String = "",
)

@Serializable
data class Settings(
    val providers: List<ProviderConfig> = defaultProviders(),
    val chatMode: ChatMode = ChatMode.AUTO,
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    val temperature: Float = 0.7f,
    val maxTokens: Int = 1024,
    val offlineModelPath: String = "",
    val history: List<ChatMessage> = emptyList(),
)

/**
 * Preset catalog of free / cheap OpenAI-compatible endpoints.
 * Order in the list = failover priority. Any of them can be edited or
 * replaced; new ones can be added at runtime.
 */
fun defaultProviders(): List<ProviderConfig> = listOf(
    ProviderConfig(
        id = "openrouter", name = "OpenRouter", isFree = true,
        baseUrl = "https://openrouter.ai/api/v1",
        model = "meta-llama/llama-3.3-70b-instruct:free",
        note = "Key from openrouter.ai. Any model with :free suffix works - check openrouter.ai/models",
    ),
    ProviderConfig(
        id = "groq", name = "Groq", isFree = true,
        baseUrl = "https://api.groq.com/openai/v1",
        model = "llama-3.3-70b-versatile",
        note = "Very fast free tier. Key from console.groq.com",
    ),
    ProviderConfig(
        id = "gemini", name = "Google Gemini", isFree = true,
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/",
        model = "gemini-2.0-flash",
        note = "Free tier via AI Studio key (aistudio.google.com)",
    ),
    ProviderConfig(
        id = "deepseek", name = "DeepSeek", isFree = false,
        baseUrl = "https://api.deepseek.com/v1",
        model = "deepseek-chat",
        note = "Very cheap API, no free tier. Key from platform.deepseek.com",
    ),
    ProviderConfig(
        id = "anthropic", name = "Anthropic Claude", isFree = false,
        baseUrl = "https://api.anthropic.com/v1/",
        model = "claude-3-5-haiku-latest",
        extraHeaders = mapOf("anthropic-version" to "2023-06-01"),
        note = "OpenAI-compatible endpoint. Key from console.anthropic.com",
    ),
    ProviderConfig(
        id = "ollama", name = "Ollama (local server)", isFree = true,
        baseUrl = "http://localhost:11434/v1",
        model = "llama3.2",
        noAuth = true,
        note = "Free, runs on your PC (ollama.com). On the phone, replace localhost with your PC's LAN IP",
    ),
    ProviderConfig(
        id = "vercel", name = "Vercel AI Gateway", isFree = true,
        baseUrl = "https://ai-gateway.vercel.sh/v1",
        model = "openai/gpt-4o-mini",
        note = "Free tier with a Vercel account token. Routes to many providers, e.g. groq/llama-3.3-70b-versatile",
    ),
    ProviderConfig(
        id = "mistral", name = "Mistral", isFree = true,
        baseUrl = "https://api.mistral.ai/v1",
        model = "mistral-small-latest",
        note = "Free experiment plan. Key from console.mistral.ai",
    ),
    ProviderConfig(
        id = "cerebras", name = "Cerebras", isFree = true,
        baseUrl = "https://api.cerebras.ai/v1",
        model = "llama3.1-8b",
        note = "Free tier, extremely fast inference. Key from cloud.cerebras.ai",
    ),
    ProviderConfig(
        id = "xai", name = "xAI Grok", isFree = false,
        baseUrl = "https://api.x.ai/v1",
        model = "grok-2-latest",
        note = "Key from console.x.ai",
    ),
    ProviderConfig(
        id = "together", name = "Together AI", isFree = true,
        baseUrl = "https://api.together.xyz/v1",
        model = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        note = "Free trial credits. Key from api.together.xyz",
    ),
    ProviderConfig(
        id = "nvidia", name = "NVIDIA NIM", isFree = true,
        baseUrl = "https://integrate.api.nvidia.com/v1",
        model = "meta/llama-3.3-70b-instruct",
        note = "Free credits. Key from build.nvidia.com",
    ),
    ProviderConfig(
        id = "github", name = "GitHub Models", isFree = true,
        baseUrl = "https://models.inference.ai.azure.com",
        model = "gpt-4o-mini",
        note = "Free tier with a GitHub Personal Access Token",
    ),
    ProviderConfig(
        id = "cloudflare", name = "Cloudflare Workers AI", isFree = true,
        baseUrl = "https://api.cloudflare.com/client/v4/accounts/REPLACE_WITH_ACCOUNT_ID/ai/v1",
        model = "@cf/meta/llama-3.1-8b-instruct",
        note = "Free tier. Paste your account ID into the URL and use an API token as key (dash.cloudflare.com)",
    ),
    ProviderConfig(
        id = "moonshot", name = "Moonshot Kimi", isFree = true,
        baseUrl = "https://api.moonshot.cn/v1",
        model = "moonshot-v1-8k",
        note = "Free quota. Key from platform.moonshot.cn",
    ),
    ProviderConfig(
        id = "siliconflow", name = "SiliconFlow", isFree = true,
        baseUrl = "https://api.siliconflow.cn/v1",
        model = "Qwen/Qwen2.5-7B-Instruct",
        note = "Free tier with many open models. Key from cloud.siliconflow.cn",
    ),
    ProviderConfig(
        id = "pollinations", name = "Pollinations AI", isFree = true,
        baseUrl = "https://text.pollinations.ai/openai",
        model = "openai",
        noAuth = true,
        note = "Completely free, no key required - leave the key field empty",
    ),
    ProviderConfig(
        id = "custom", name = "Custom endpoint", isFree = false,
        baseUrl = "", model = "", enabled = false,
        note = "Any OpenAI-compatible API. Fill base URL, model and key, then enable",
    ),
)
