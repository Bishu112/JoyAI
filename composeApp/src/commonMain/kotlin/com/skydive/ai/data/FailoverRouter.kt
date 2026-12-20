package com.skydive.ai.data

import com.skydive.ai.model.ChatMessage
import com.skydive.ai.model.ProviderStatus
import com.skydive.ai.nowEpochMillis
import com.skydive.ai.todayEpoch
import kotlinx.coroutines.CancellationException

enum class FailType { QUOTA, RATE_LIMIT, AUTH, SERVER, NETWORK, OTHER }

private const val COOLDOWN_RATE_LIMIT = 60 * 60 * 1000L
private const val COOLDOWN_QUOTA = 2 * 60 * 60 * 1000L
private const val COOLDOWN_SERVER = 30 * 1000L
private const val COOLDOWN_OTHER = 60 * 1000L

/**
 * Tries providers in priority order. When one fails (rate limit, quota,
 * auth, network, server error) it is put on cooldown and the next one
 * takes over automatically.
 */
class FailoverRouter(private val store: SettingsStore, private val api: ApiClient) {

    data class RouteResult(val ok: Boolean, val provider: String?, val error: String?)

    private val cooldowns = mutableMapOf<String, Long>()
    private val lastErrors = mutableMapOf<String, String>()

    suspend fun route(
        messages: List<ChatMessage>,
        onDelta: (String) -> Unit,
        onSwitch: (from: String, to: String, reason: String) -> Unit,
    ): RouteResult {
        rolloverDailyCounters()
        val s = store.settings
        val candidates = s.providers.filter { eligible(it) }

        var lastError: String? = null
        candidates.forEachIndexed { index, cfg ->
            val result = tryProvider(cfg, s, messages, onDelta)
            if (result.ok) return RouteResult(true, cfg.name, null)
            lastError = result.error
            val next = candidates.getOrNull(index + 1)
            if (next != null) {
                onSwitch(cfg.name, next.name, result.error ?: "failed")
            }
        }
        return RouteResult(false, null, lastError ?: "No provider available")
    }

    fun status(cfg: ProviderConfig): ProviderStatus = when {
        !cfg.enabled -> ProviderStatus.DISABLED
        cfg.baseUrl.isBlank() -> ProviderStatus.NO_KEY
        cfg.apiKey.isBlank() && !cfg.noAuth -> ProviderStatus.NO_KEY
        cfg.dailyQuota > 0 && cfg.usageDayEpoch == todayEpoch() && cfg.usageToday >= cfg.dailyQuota ->
            ProviderStatus.QUOTA
        (cooldowns[cfg.id] ?: 0L) > nowEpochMillis() -> ProviderStatus.COOLDOWN
        lastErrors[cfg.id] != null -> ProviderStatus.ERROR
        else -> ProviderStatus.READY
    }

    fun cooldownRemainingMs(id: String): Long =
        ((cooldowns[id] ?: 0L) - nowEpochMillis()).coerceAtLeast(0L)

    fun lastError(id: String): String? = lastErrors[id]

    fun clearState(id: String) {
        cooldowns.remove(id)
        lastErrors.remove(id)
    }

    private fun eligible(cfg: ProviderConfig): Boolean {
        if (!cfg.enabled) return false
        if (cfg.baseUrl.isBlank()) return false
        if (cfg.apiKey.isBlank() && !cfg.noAuth) return false
        if (cfg.dailyQuota > 0 && cfg.usageDayEpoch == todayEpoch() && cfg.usageToday >= cfg.dailyQuota) return false
        if ((cooldowns[cfg.id] ?: 0L) > nowEpochMillis()) return false
        return true
    }

    private fun rolloverDailyCounters() {
        val today = todayEpoch()
        if (store.settings.providers.any { it.usageDayEpoch != today }) {
            store.update { s ->
                s.copy(
                    providers = s.providers.map {
                        if (it.usageDayEpoch != today) it.copy(usageToday = 0, usageDayEpoch = today) else it
                    }
                )
            }
        }
    }

    private suspend fun tryProvider(
        cfg: ProviderConfig,
        s: Settings,
        messages: List<ChatMessage>,
        onDelta: (String) -> Unit,
    ): RouteResult {
        return try {
            api.streamChat(cfg, messages, s.systemPrompt, s.temperature, s.maxTokens, onDelta)
            lastErrors.remove(cfg.id)
            store.update { st ->
                st.copy(
                    providers = st.providers.map {
                        if (it.id == cfg.id) {
                            it.copy(usageToday = it.usageToday + 1, usageDayEpoch = todayEpoch())
                        } else it
                    }
                )
            }
            RouteResult(true, cfg.name, null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            val type = classify(e)
            applyCooldown(cfg, type)
            RouteResult(false, cfg.name, describe(type, e))
        } catch (e: Exception) {
            applyCooldown(cfg, FailType.NETWORK)
            RouteResult(false, cfg.name, "Network error: ${e.message ?: "unknown"}")
        }
    }

    private fun applyCooldown(cfg: ProviderConfig, type: FailType) {
        when (type) {
            FailType.AUTH -> {
                lastErrors[cfg.id] = "Invalid API key"
            }
            FailType.RATE_LIMIT -> {
                cooldowns[cfg.id] = nowEpochMillis() + COOLDOWN_RATE_LIMIT
                lastErrors[cfg.id] = "Rate limited"
            }
            FailType.QUOTA -> {
                cooldowns[cfg.id] = nowEpochMillis() + COOLDOWN_QUOTA
                lastErrors[cfg.id] = "Quota exceeded"
            }
            FailType.SERVER -> {
                cooldowns[cfg.id] = nowEpochMillis() + COOLDOWN_SERVER
                lastErrors[cfg.id] = "Server error"
            }
            FailType.NETWORK -> {
                cooldowns[cfg.id] = nowEpochMillis() + COOLDOWN_SERVER
                lastErrors[cfg.id] = "Network error"
            }
            FailType.OTHER -> {
                cooldowns[cfg.id] = nowEpochMillis() + COOLDOWN_OTHER
                lastErrors[cfg.id] = "Request failed"
            }
        }
    }

    private fun classify(e: ApiException): FailType {
        val msg = e.message.orEmpty().lowercase()
        val quotaish = listOf(
            "quota", "insufficient", "billing", "credits", "payment",
            "limit exceeded", "rate limit", "too many", "exhausted",
        ).any { msg.contains(it) }
        return when {
            e.status == 401 -> FailType.AUTH
            e.status == 429 -> if (quotaish) FailType.QUOTA else FailType.RATE_LIMIT
            (e.status == 402 || e.status == 403) && quotaish -> FailType.QUOTA
            e.status >= 500 -> FailType.SERVER
            else -> FailType.OTHER
        }
    }

    private fun describe(type: FailType, e: ApiException): String = when (type) {
        FailType.AUTH -> "Invalid API key (401)"
        FailType.QUOTA -> "Quota/limit reached"
        FailType.RATE_LIMIT -> "Rate limited (429)"
        FailType.SERVER -> "Server error (${e.status})"
        FailType.NETWORK -> "Network error"
        FailType.OTHER -> "Request failed (${e.status})"
    }
}
