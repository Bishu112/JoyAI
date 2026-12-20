package de.kherud.llama

/**
 * Compile-time stand-ins used only when the java-llama.cpp submodule is not
 * present. When the submodule is added, the real classes from its source
 * tree replace these and offline chat works. Until then, calling into the
 * offline engine raises the error below.
 */
private fun unsupported(): Nothing = throw UnsupportedOperationException(
    "Offline mode is not compiled in. Add the java-llama.cpp submodule " +
        "(see the instructions in composeApp/build.gradle.kts) and rebuild.",
)

class ModelParameters {
    fun setModel(model: String): ModelParameters = unsupported()
    fun setGpuLayers(gpuLayers: Int): ModelParameters = unsupported()
    fun setCtxSize(ctxSize: Int): ModelParameters = unsupported()
    fun setThreads(nThreads: Int): ModelParameters = unsupported()
}

class Pair<K, V>(val key: K, val value: V)

class InferenceParameters(prompt: String) {
    fun setMessages(systemMessage: String, messages: List<Pair<String, String>>): InferenceParameters = unsupported()
    fun setUseChatTemplate(useChatTemplate: Boolean): InferenceParameters = unsupported()
    fun setNPredict(nPredict: Int): InferenceParameters = unsupported()
    fun setTemperature(temperature: Float): InferenceParameters = unsupported()
}

class LlamaModel(parameters: ModelParameters) {
    fun generate(parameters: InferenceParameters): Iterable<LlamaOutput> = emptyList()
    fun close() {}
}

class LlamaOutput(val text: String)
