# JoyAI

A free, cross-platform AI chat app for Android and Windows desktop. Joy talks through all the free AI models available on the internet, automatically switches to the next one when a provider hits its limit, and keeps working fully offline with llama.cpp.

Built as a free alternative to paid screen-agent apps like Skydive AI / Joyride - same clean chat experience, but no ChatGPT Pro subscription required.

## Features

- **18 preconfigured providers** - OpenRouter, Groq, Google Gemini, DeepSeek, Anthropic, Ollama (local server), Vercel AI Gateway, Mistral, Cerebras, xAI Grok, Together AI, NVIDIA NIM, GitHub Models, Cloudflare Workers AI, Moonshot Kimi, SiliconFlow, Pollinations (no key needed) - plus unlimited custom OpenAI-compatible endpoints
- **Automatic failover** - when a model hits its rate limit, quota, or an outage, the app puts it on cooldown and silently switches to the next provider. You see every switch in the in-app Router log
- **Three routing modes** - Auto (online first, offline fallback), Online only, Offline only
- **Offline mode** - llama.cpp + GGUF models (0.8 - 2 GB), download presets from Hugging Face with progress bars, load/unload on demand
- **Daily request counters** - set a self-imposed daily limit per provider so you never accidentally burn a paid tier
- **Priority ordering** - drag providers up/down to control failover order
- **Everything saved locally** - settings, API keys, and chat history persist as JSON on your device (no account, no cloud)
- **Cross-platform** - one Kotlin codebase for Android phones and Windows desktop

## Download

Latest APK (built by GitHub Actions):

**[Download JoyAI APK](https://github.com/Bishu112/JoyAI/releases/latest/download/JoyAI-debug.apk)**

Note: the CI-built APK contains all online providers. Offline chat on Android requires a local build with the java-llama.cpp submodule (see below) because compiling llama.cpp needs the Android NDK.

## How failover works

Providers are tried in priority order (editable in the Providers tab):

| Failure | Cooldown before retry |
|---|---|
| Rate limit (429) | 1 hour |
| Quota / billing exceeded | 2 hours |
| Server error (5xx) | 30 seconds |
| Network error | 30 seconds |
| Invalid API key (401) | marked as error until tested again |

While one provider is on cooldown, the next one takes over - even in the middle of a conversation.

## Providers

| Provider | Free? | API key from |
|---|---|---|
| OpenRouter | Yes (models with `:free` suffix) | [openrouter.ai](https://openrouter.ai) |
| Groq | Yes | [console.groq.com](https://console.groq.com) |
| Google Gemini | Yes | [aistudio.google.com](https://aistudio.google.com) |
| DeepSeek | No (very cheap) | [platform.deepseek.com](https://platform.deepseek.com) |
| Anthropic Claude | No | [console.anthropic.com](https://console.anthropic.com) |
| Ollama (local server) | Yes - no key | [ollama.com](https://ollama.com) |
| Vercel AI Gateway | Yes | [vercel.com](https://vercel.com) |
| Mistral | Yes (experiment plan) | [console.mistral.ai](https://console.mistral.ai) |
| Cerebras | Yes | [cloud.cerebras.ai](https://cloud.cerebras.ai) |
| xAI Grok | No | [console.x.ai](https://console.x.ai) |
| Together AI | Yes (trial credits) | [api.together.xyz](https://api.together.xyz) |
| NVIDIA NIM | Yes (free credits) | [build.nvidia.com](https://build.nvidia.com) |
| GitHub Models | Yes | GitHub Personal Access Token |
| Cloudflare Workers AI | Yes | [dash.cloudflare.com](https://dash.cloudflare.com) |
| Moonshot Kimi | Yes | [platform.moonshot.cn](https://platform.moonshot.cn) |
| SiliconFlow | Yes | [cloud.siliconflow.cn](https://cloud.siliconflow.cn) |
| Pollinations | Yes - no key | none needed |

Add your keys in the Providers tab and press "Test connection" to verify each one. Providers without keys are skipped automatically - so any preset can stay unconfigured without breaking anything.

## Offline mode

Download a GGUF model in the Offline tab and it runs entirely on your device through llama.cpp.

| Model | Size | RAM needed | Recommended for |
|---|---|---|---|
| Llama 3.2 1B Instruct (Q4) | 0.8 GB | 2-3 GB | any phone |
| Qwen 2.5 1.5B Instruct (Q4) | 1.1 GB | 4 GB | 4 GB phones (e.g. Redmi 10) |
| DeepSeek R1 Distill Qwen 1.5B (Q4) | 1.1 GB | 4 GB | reasoning on 4 GB phones |
| Llama 3.2 3B Instruct (Q4) | 2.0 GB | 6-8 GB | desktop / flagship phones |

In Auto mode, when every online provider fails, Joy answers with the loaded offline model instead.

## Tech stack

| Layer | Technology |
|---|---|
| UI | Compose Multiplatform 1.13 (Material 3) |
| Language | Kotlin 2.4 (Android + JVM desktop targets) |
| Networking | Ktor 3.2 client, manual SSE streaming |
| Serialization | kotlinx-serialization JSON |
| Storage | okio FileSystem (settings, chat history, model downloads) |
| Offline inference | llama.cpp via java-llama.cpp 4.2.0 (GGUF) |
| Build | Gradle 8.14, AGP 8.13 |

## Architecture

```
App (Compose UI, 3 tabs: Chat / Providers / Offline)
 |
 +-- ChatViewModel -----------+-----------------------------+
 |    |                        |                             |
 |    +-- FailoverRouter ------+-- ApiClient --+-- Ktor/OkHttp --> OpenAI-compatible APIs
 |    |   (priority, cooldowns, daily quotas)  |
 |    +-- LocalEngine (llama.cpp, GGUF)        +-- ModelDownloader --> Hugging Face
 |    +-- SettingsStore (JSON persistence)
 |
 Platform actuals: Android (OkHttp, app files dir) / Desktop (OkHttp, ~/.skydiveai)
```

All providers speak the OpenAI `/chat/completions` protocol (Gemini and Anthropic expose OpenAI-compatible endpoints), so one streaming client covers everything.

## Project structure

```
composeApp/src/
  commonMain/kotlin/com/skydive/ai/
    App.kt                  # root composable, bottom navigation
    AppGraph.kt             # dependency wiring
    Platform.kt             # expect/actual declarations
    data/
      ProviderCatalog.kt    # 18 provider presets + settings model
      SettingsStore.kt      # JSON persistence
      ApiClient.kt          # OpenAI-compatible SSE streaming
      FailoverRouter.kt     # priority, cooldowns, quota counters
    local/
      LocalLlm.kt           # LocalEngine interface + GGUF presets
      ModelDownloader.kt    # streaming downloads with progress
    model/                  # ChatMessage, ChatMode, ProviderStatus
    ui/                     # ChatScreen, ProvidersScreen, OfflineScreen, Theme
    vm/ChatViewModel.kt     # state holder, routing logic
  androidMain/              # MainActivity, Platform actuals, offline engine
  desktopMain/              # main(), Platform actuals, offline engine
```

## Build from source

### Prerequisites

- Android Studio (newest version) for the Android app, or just a JDK 17 for desktop
- Android SDK 37 (Android Studio installs this automatically)

### Android

1. Open the repository folder in Android Studio and let it sync
2. Run on a connected phone or emulator

### Desktop (Windows)

```
gradlew.bat :composeApp:run
```

or run the `desktop` configuration from the IDE. Offline chat works on desktop out of the box (prebuilt native libraries from Maven Central).

### Android offline mode (one-time setup)

The Android offline engine compiles llama.cpp from source:

1. Install [Maven](https://maven.apache.org/download.cgi)
2. Add the submodule:

```
git submodule add -b v4.2.0 https://github.com/kherud/java-llama.cpp composeApp/java-llama.cpp
```

3. Rebuild. The first build downloads and compiles llama.cpp via CMake/NDK for `arm64-v8a`, `armeabi-v7a` and `x86_64`, so it takes several minutes. Without the submodule the app still builds and runs - only offline chat is disabled (a stub raises a clear error).

## Releases

Pushing a `v*` tag triggers GitHub Actions to build the debug APK and attach it to a release. The APK is signed with the debug key, so uninstall any previous build before reinstalling a different one.

## Disclaimer

JoyAI is an independent hobby project and is not affiliated with OpenAI, Skydive AI, Joyride, or any of the model providers. "Free" tiers are governed by each provider's terms of service and may change at any time. Use your own API keys responsibly.

## License

MIT - see [LICENSE](LICENSE).
