package com.skydive.ai.vm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.skydive.ai.AppGraph
import com.skydive.ai.data.FailoverRouter
import com.skydive.ai.data.ProviderConfig
import com.skydive.ai.data.Settings
import com.skydive.ai.local.OfflinePreset
import com.skydive.ai.local.fileNameOf
import com.skydive.ai.local.modelsDir
import com.skydive.ai.model.ChatMessage
import com.skydive.ai.model.ChatMode
import com.skydive.ai.model.ProviderStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem

class DownloadProgress(val done: Long, val total: Long) {
    val fraction: Float get() = if (total > 0) done.toFloat() / total else 0f
}

class ChatViewModel {

    private val scopeJob = SupervisorJob()
    private val scope = CoroutineScope(scopeJob + Dispatchers.Default)
    private val store get() = AppGraph.settings
    private val router get() = AppGraph.router

    val messages = mutableStateListOf<ChatMessage>().apply {
        addAll(store.settings.history)
    }

    var streaming by mutableStateOf(false)
        private set
    var activeProvider by mutableStateOf<String?>(null)
        private set
    var errorText by mutableStateOf<String?>(null)
        private set
    var offlineLoaded by mutableStateOf(AppGraph.local.loadedModel?.let { fileNameOf(it) })
        private set

    val notices = mutableStateListOf<String>()
    val downloads = mutableStateMapOf<String, DownloadProgress>()
    val localModels = mutableStateListOf<String>()

    val settings: Settings get() = store.settings

    fun close() {
        scopeJob.cancel()
    }

    // ---------------------------------------------------------------- chat

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || streaming) return
        scope.launch {
            val s = store.settings
            messages.add(ChatMessage("user", trimmed))
            persistHistory()
            errorText = null
            streaming = true

            val assistant = ChatMessage("assistant", "")
            messages.add(assistant)
            val idx = messages.lastIndex
            fun append(delta: String) {
                messages[idx] = messages[idx].copy(content = messages[idx].content + delta)
            }

            val request = messages.dropLast(1).takeLast(20)
                .map { ChatMessage(it.role, it.content) }

            // Drop any partially-streamed text from a provider that failed
            // mid-reply, so the next provider's reply starts clean.
            fun discardPartial() {
                messages[idx] = messages[idx].copy(content = "")
            }

            val result = when (s.chatMode) {
                ChatMode.ONLINE_ONLY -> routeOnline(request, ::append, ::discardPartial)
                ChatMode.OFFLINE_ONLY -> routeOffline(request, ::append)
                ChatMode.AUTO -> {
                    val r = routeOnline(request, ::append, ::discardPartial)
                    if (r.ok) {
                        r
                    } else {
                        discardPartial()
                        routeOffline(request, ::append)
                    }
                }
            }

            if (result.ok) {
                messages[idx] = messages[idx].copy(provider = result.provider)
                activeProvider = result.provider
            } else {
                errorText = result.error
                if (messages[idx].content.isEmpty()) {
                    messages.removeAt(idx)
                }
            }
            persistHistory()
            streaming = false
        }
    }

    private suspend fun routeOnline(
        request: List<ChatMessage>,
        append: (String) -> Unit,
        onSwitch: () -> Unit = {},
    ): FailoverRouter.RouteResult {
        return router.route(
            messages = request,
            onDelta = append,
            onSwitch = { from, to, reason ->
                onSwitch()
                notice("$from failed ($reason) - switched to $to")
            },
        )
    }

    private suspend fun routeOffline(
        request: List<ChatMessage>,
        append: (String) -> Unit,
    ): FailoverRouter.RouteResult {
        val engine = AppGraph.local
        if (engine.loadedModel == null) {
            return FailoverRouter.RouteResult(
                false, null,
                "No offline model loaded. Download and load one in the Offline tab.",
            )
        }
        return try {
            val generated = withContext(Dispatchers.Default) {
                engine.generate(request, store.settings.systemPrompt, store.settings.maxTokens, append)
            }
            if (generated.isEmpty()) {
                return FailoverRouter.RouteResult(false, null, "Offline engine produced no output.")
            }
            val name = engine.loadedModel?.let { fileNameOf(it) } ?: "offline"
            notice("All online providers failed - answering with offline model $name")
            FailoverRouter.RouteResult(true, "Offline ($name)", null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FailoverRouter.RouteResult(false, null, "Offline engine error: ${e.message}")
        }
    }

    fun clearChat() {
        messages.clear()
        persistHistory()
    }

    fun notice(text: String) {
        notices.add(text)
        while (notices.size > 6) notices.removeAt(0)
    }

    fun clearNotices() = notices.clear()

    private fun persistHistory() {
        store.update { it.copy(history = messages.takeLast(60).toList()) }
    }

    // ------------------------------------------------------------ settings

    fun setChatMode(mode: ChatMode) = store.update { it.copy(chatMode = mode) }

    fun setSystemPrompt(v: String) = store.update { it.copy(systemPrompt = v) }

    fun toggleProvider(id: String, enabled: Boolean) =
        store.update { s -> s.copy(providers = s.providers.map { if (it.id == id) it.copy(enabled = enabled) else it }) }

    fun setProviderField(id: String, transform: (ProviderConfig) -> ProviderConfig) =
        store.update { s -> s.copy(providers = s.providers.map { if (it.id == id) transform(it) else it }) }

    fun addProvider() = store.update { s ->
        s.copy(
            providers = s.providers + ProviderConfig(
                id = "custom-${kotlin.random.Random.nextLong()}",
                name = "Custom endpoint",
                baseUrl = "",
                model = "",
                enabled = false,
            )
        )
    }

    fun removeProvider(id: String) =
        store.update { s -> s.copy(providers = s.providers.filter { it.id != id }) }

    fun moveProvider(id: String, delta: Int) = store.update { s ->
        val list = s.providers.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = (i + delta).coerceIn(0, list.size - 1)
        if (i >= 0 && i != j) {
            val item = list.removeAt(i)
            list.add(j, item)
        }
        s.copy(providers = list)
    }

    fun providerStatus(cfg: ProviderConfig): ProviderStatus = router.status(cfg)

    fun testProvider(id: String, onDone: (Boolean, String) -> Unit) {
        val cfg = store.settings.providers.firstOrNull { it.id == id } ?: return
        scope.launch {
            router.clearState(cfg.id)
            try {
                withContext(Dispatchers.Default) {
                    AppGraph.api.streamChat(
                        cfg = cfg,
                        messages = listOf(ChatMessage("user", "Reply with exactly the word OK")),
                        systemPrompt = "You reply with exactly one word.",
                        temperature = 0f,
                        maxTokens = 8,
                        onDelta = {},
                    )
                }
                onDone(true, "Connection OK")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onDone(false, e.message ?: "Request failed")
            }
        }
    }

    // ------------------------------------------------------ offline models

    fun rescanModels() {
        scope.launch {
            val files = withContext(Dispatchers.Default) {
                try {
                    FileSystem.SYSTEM.list(modelsDir()).map { it.name }.filter { it.endsWith(".gguf") }
                } catch (e: Exception) {
                    emptyList()
                }
            }
            localModels.clear()
            localModels.addAll(files)
        }
    }

    fun downloadPreset(preset: OfflinePreset) {
        if (downloads.containsKey(preset.id)) return
        scope.launch {
            try {
                withContext(Dispatchers.Default) {
                    AppGraph.downloader.download(
                        url = preset.url,
                        dest = modelsDir().resolve(preset.fileName),
                    ) { done, total ->
                        downloads[preset.id] = DownloadProgress(done, total)
                    }
                }
                notice("Downloaded ${preset.name}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorText = "Download failed: ${e.message}"
                notice("Download failed: ${e.message}")
            } finally {
                downloads.remove(preset.id)
                rescanModels()
            }
        }
    }

    fun loadModel(fileName: String) {
        scope.launch {
            try {
                notice("Loading $fileName (takes a moment)...")
                val path = modelsDir().resolve(fileName).toString()
                withContext(Dispatchers.Default) {
                    AppGraph.local.load(path)
                }
                offlineLoaded = fileName
                store.update { it.copy(offlineModelPath = path) }
                notice("Offline model ready: $fileName")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorText = "Failed to load model: ${e.message}"
                notice("Failed to load model: ${e.message}")
            }
        }
    }

    fun unloadModel() {
        scope.launch {
            AppGraph.local.unload()
            offlineLoaded = null
            notice("Offline model unloaded")
        }
    }
}
