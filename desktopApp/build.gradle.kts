import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.chacralens.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "ChacraLens"
            packageVersion = "1.0.0"
            description = "Offline corn leaf disease diagnosis"
            vendor = "Jose Luis Quispe Lopez"
            // Ktor, SQLite and ONNX Runtime need JDK modules that jlink can miss; ship them all.
            includeAllModules = true
            linux {
                iconFile.set(project.file("icons/chacralens.png"))
            }
            windows {
                iconFile.set(project.file("icons/chacralens.ico"))
                // Fixed id so a new MSI upgrades the installed version instead of installing twice.
                upgradeUuid = "6f1c2a4e-8b7d-4c3a-9e5f-2d1b0a9c8e71"
                menu = true
                shortcut = true
                menuGroup = "ChacraLens"
            }
        }
    }
}
