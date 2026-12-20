package com.skydive.ai

import io.ktor.client.HttpClient
import okio.Path

expect fun httpClient(): HttpClient

/** App-private data directory (settings, chat history, downloaded models). */
expect fun dataDir(): Path

expect fun nowEpochMillis(): Long

fun todayEpoch(): Long = nowEpochMillis() / 86_400_000L
