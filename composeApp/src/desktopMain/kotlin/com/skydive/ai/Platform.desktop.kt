package com.skydive.ai

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File

actual fun httpClient(): HttpClient = HttpClient(OkHttp)

actual fun dataDir(): Path = File(System.getProperty("user.home"), ".skydiveai").toOkioPath()

actual fun nowEpochMillis(): Long = System.currentTimeMillis()
