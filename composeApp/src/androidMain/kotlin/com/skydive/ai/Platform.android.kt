package com.skydive.ai

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File

/** Process-wide application context holder, set by MainActivity. */
object AndroidApp {
    lateinit var appContext: Context
}

actual fun httpClient(): HttpClient = HttpClient(OkHttp)

actual fun dataDir(): Path = File(AndroidApp.appContext.filesDir, "skydive").toOkioPath()

actual fun nowEpochMillis(): Long = System.currentTimeMillis()
