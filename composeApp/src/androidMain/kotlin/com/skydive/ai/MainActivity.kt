package com.skydive.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.skydive.ai.local.createLocalEngine
import com.skydive.ai.local.modelsDir
import okio.FileSystem

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidApp.appContext = applicationContext
        FileSystem.SYSTEM.createDirectories(modelsDir())
        AppGraph.init(createLocalEngine())
        setContent { App() }
    }
}
