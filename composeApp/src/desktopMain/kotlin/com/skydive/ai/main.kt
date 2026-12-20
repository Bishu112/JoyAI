package com.skydive.ai

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.skydive.ai.local.createLocalEngine
import com.skydive.ai.local.modelsDir
import okio.FileSystem

fun main() {
    FileSystem.SYSTEM.createDirectories(modelsDir())
    AppGraph.init(createLocalEngine())
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Skydive AI",
            state = rememberWindowState(width = 480.dp, height = 860.dp),
        ) {
            App()
        }
    }
}
