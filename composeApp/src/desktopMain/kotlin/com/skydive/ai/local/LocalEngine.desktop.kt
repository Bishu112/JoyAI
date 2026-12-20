package com.skydive.ai.local

import com.skydive.ai.dataDir
import com.skydive.ai.model.ChatMessage
import de.kherud.llama.InferenceParameters
import de.kherud.llama.LlamaModel
import de.kherud.llama.ModelParameters
import okio.Path

/** Desktop offline engine using the prebuilt de.kherud.llama Maven jar. */
class DesktopLocalEngine : LocalEngine {

    @Volatile
    private var model: LlamaModel? = null

    @Volatile
    override var loadedModel: String? = null
        private set

    override fun load(path: String) {
        unload()
        model = LlamaModel(
            ModelParameters()
                .setModel(path)
                .setGpuLayers(0)
                .setCtxSize(2048)
                .setThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 8)),
        )
        loadedModel = fileNameOf(path)
    }

    override fun unload() {
        model?.close()
        model = null
        loadedModel = null
    }

    override fun generate(
        messages: List<ChatMessage>,
        systemPrompt: String,
        maxTokens: Int,
        onToken: (String) -> Unit,
    ): String {
        val m = model ?: return ""
        val params = InferenceParameters("")
            .setMessages(systemPrompt, messages.map { de.kherud.llama.Pair(it.role, it.content) }.toMutableList())
            .setUseChatTemplate(true)
            .setNPredict(maxTokens)
            .setTemperature(0.7f)
        val sb = StringBuilder()
        for (output in m.generate(params)) {
            val text = output.text
            if (text.isNotEmpty()) {
                onToken(text)
                sb.append(text)
            }
        }
        return sb.toString()
    }
}

actual fun createLocalEngine(): LocalEngine = DesktopLocalEngine()

actual fun modelsDir(): Path = dataDir().resolve("models")
