import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
            implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
            implementation("org.jetbrains.compose.material3:material3:1.13.0")
            implementation("org.jetbrains.compose.ui:ui:1.13.0")
            implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.okio)
            implementation(libs.ktor.client.core)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
        }
        val desktopMain by getting
        desktopMain.dependencies {
            implementation("org.jetbrains.compose.ui:ui:1.13.0")
            implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
            implementation("org.jetbrains.compose.material:material:1.13.0")
            implementation(libs.ktor.client.okhttp)
            implementation(libs.kherud.llama)
        }
    }
}

android {
    namespace = "com.skydive.ai"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.skydive.ai"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDirs("src/androidMain/res")

    // ---------------------------------------------------------------------
    // Offline engine: java-llama.cpp (GGUF via llama.cpp, same API as desktop)
    // One-time setup:  git submodule add -b v4.2.0 https://github.com/kherud/java-llama.cpp composeApp/java-llama.cpp
    // Requires: Android NDK + CMake (bundled with Android Studio) and Maven (https://maven.apache.org).
    // The first build downloads and compiles llama.cpp, so it takes a while.
    // If the submodule is missing the app still builds, just without offline chat on Android.
    // ---------------------------------------------------------------------
    val jllamaDir = file("java-llama.cpp")
    if (jllamaDir.exists() && file("$jllamaDir/CMakeLists.txt").exists()) {
        if (!file("$jllamaDir/target").exists()) {
            val mvn = if (System.getProperty("os.name").lowercase().contains("win")) "mvn.cmd" else "mvn"
            try {
                providers.exec {
                    commandLine(mvn, "compile")
                    workingDir = jllamaDir
                }
            } catch (e: Exception) {
                throw GradleException(
                    "java-llama.cpp needs Maven to generate its JNI headers. " +
                        "Install Maven (https://maven.apache.org/download.cgi) and sync again. " +
                        "Error: ${e.message}"
                )
            }
        }
        defaultConfig {
            externalNativeBuild {
                cmake {
                    arguments += ""
                }
            }
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
            }
        }
        externalNativeBuild {
            cmake {
                path = file("$jllamaDir/CMakeLists.txt")
                version = "3.22.1"
            }
        }
        sourceSets {
            getByName("main") {
                java.srcDir("$jllamaDir/src/main/java")
            }
        }
    } else {
        // Compile-time stand-ins so the app builds without the submodule;
        // offline chat then reports a clear setup error at runtime.
        sourceSets {
            getByName("main") {
                java.srcDir("src/androidMain/llamaStubs")
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.skydive.ai.MainKt"

        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi, org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe)
            packageName = "SkydiveAI"
            packageVersion = "1.0.0"
        }
    }
}
