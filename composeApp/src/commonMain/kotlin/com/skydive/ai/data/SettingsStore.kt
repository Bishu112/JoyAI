package com.skydive.ai.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.buffer

class SettingsStore(private val file: Path) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    var settings: Settings by mutableStateOf(load())
        private set

    fun update(transform: (Settings) -> Settings) {
        settings = transform(settings)
        persist()
    }

    private fun load(): Settings = try {
        json.decodeFromString(FileSystem.SYSTEM.read(file) { readUtf8() })
    } catch (e: Exception) {
        Settings()
    }

    private fun persist() {
        try {
            FileSystem.SYSTEM.createDirectories(file.parent ?: return)
            FileSystem.SYSTEM.sink(file).buffer().use { it.writeUtf8(json.encodeToString(settings)) }
        } catch (e: Exception) {
            // settings are non-critical; ignore IO failures
        }
    }
}
