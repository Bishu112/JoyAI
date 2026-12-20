package com.skydive.ai

import com.skydive.ai.data.ApiClient
import com.skydive.ai.data.FailoverRouter
import com.skydive.ai.data.SettingsStore
import com.skydive.ai.local.LocalEngine
import com.skydive.ai.local.ModelDownloader

object AppGraph {
    var initialized = false
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var api: ApiClient
        private set
    lateinit var router: FailoverRouter
        private set
    lateinit var local: LocalEngine
        private set
    lateinit var downloader: ModelDownloader
        private set

    fun init(engine: LocalEngine) {
        if (initialized) return
        val client = httpClient()
        settings = SettingsStore(dataDir().resolve("settings.json"))
        api = ApiClient(client)
        router = FailoverRouter(settings, api)
        local = engine
        downloader = ModelDownloader(client)
        initialized = true
    }
}
