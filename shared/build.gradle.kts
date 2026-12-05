import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

// Supabase keys come from local.properties (git-ignored). Missing keys = offline-only build (SPEC §8.4).
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val supabaseUrl: String = localProperties.getProperty("SUPABASE_URL", "").trim()
val supabaseAnonKey: String = localProperties.getProperty("SUPABASE_ANON_KEY", "").trim()

val generateCloudConfig by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/cloudConfig/kotlin")
    val url = supabaseUrl
    val key = supabaseAnonKey
    inputs.property("url", url)
    inputs.property("key", key)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("com/chacralens/app/config/CloudConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.chacralens.app.config
            |
            |/** Generated from local.properties. Empty values disable cloud sync. */
            |internal object CloudConfig {
            |    const val SUPABASE_URL: String = "$url"
            |    const val SUPABASE_ANON_KEY: String = "$key"
            |}
            |
            """.trimMargin(),
        )
    }
}

kotlin {
    jvm()
    android {
        namespace = "com.chacralens.app.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        commonMain {
            kotlin.srcDir(generateCloudConfig)
        }
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.onnxruntime.android)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core)
            implementation(libs.ktor.clientOkhttp)
        }
        jvmMain.dependencies {
            implementation(libs.onnxruntime.jvm)
            implementation(libs.ktor.clientOkhttp)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.coroutinesCore)
            api(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.composeViewmodel)
            implementation(libs.compose.materialIconsCore)
            implementation(libs.kotlinx.serializationJson)
            implementation(libs.ktor.clientCore)
            implementation(libs.androidx.sqlite)
            implementation(libs.androidx.sqliteBundled)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutinesTest)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}
