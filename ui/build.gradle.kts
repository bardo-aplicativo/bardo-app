// The screens of the Bardo, shared by the Android app and the site (CLAUDE.md, sections 16 and 17).
// Compose Multiplatform: the same screens draw on Android and in the browser. What only one system
// has (microphone permission, videos, calendar, screen orientation) lives in androidMain / wasmJsMain.
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    android {
        namespace = "app.bardo.ui"
        compileSdk = 37
        minSdk = 26
        // Compose resources (texts, drawings, fonts) go inside the APK.
        androidResources { enable = true }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        // Calls from Kotlin to the browser (js("...")): stable enough for the Bardo, still marked experimental.
        compilerOptions { optIn.add("kotlin.js.ExperimentalWasmJsInterop") }
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":shared"))
            api(compose.runtime)
            api(compose.foundation)
            api(compose.material3)
            api(compose.ui)
            api(compose.components.resources)
            // Screens, view models and navigation (JetBrains builds of androidx, Apache 2.0).
            api(libs.jetbrains.lifecycle.viewmodel.compose)
            api(libs.jetbrains.lifecycle.runtime.compose)
            api(libs.jetbrains.navigation.compose)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
        }
    }
}

// The texts, drawings and fonts have one copy only: app/src/main/res, as before. They are copied
// here when compiling, in the format of Compose resources (CLAUDE.md, section 17).
val appRes = rootProject.layout.projectDirectory.dir("app/src/main/res")
val collectAppResources = tasks.register<Sync>("collectAppResources") {
    // Gradle does not see changes inside the filter below: bump this when the text rules change.
    inputs.property("androidTextRules", 2)
    from(appRes.dir("values")) {
        include("strings.xml")
        into("values")
        // strings.xml is written for Android, which reads a few signs differently from Compose
        // resources (those only know \n, \t, \uXXXX and \\). So each text is turned into what
        // Android shows: %% is a percent sign, \" \' \@ \? are the sign itself, and quotes around
        // the whole text only keep its spaces (practice_and is " e ").
        filter { line ->
            val parts = Regex("""^(\s*<string\b[^>]*>)(.*)(</string>\s*)$""").find(line)
            if (parts == null) {
                line
            } else {
                var text = parts.groupValues[2].replace("%%", "%")
                if (text.length >= 2 && text.startsWith("\"") && text.endsWith("\"") && !text.endsWith("\\\"")) {
                    text = text.substring(1, text.length - 1)
                }
                text = Regex("""\\(["'@?])""").replace(text) { it.groupValues[1] }
                parts.groupValues[1] + text + parts.groupValues[3]
            }
        }
    }
    from(appRes.dir("drawable")) {
        exclude("ic_launcher_*")
        into("drawable")
    }
    from(appRes.dir("drawable-nodpi")) {
        into("drawable")
    }
    from(appRes.dir("font")) {
        into("font")
    }
    // The sounds of the lessons (guitar notes, the play-along track, the interface), read with
    // Res.readBytes("files/sounds/…") on Android and on the site. Sources and licenses: docs/creditos-sons.md.
    from(layout.projectDirectory.dir("src/commonMain/sounds")) {
        include("*.wav")
        into("files/sounds")
    }
    // Texts that only the site shows.
    from(layout.projectDirectory.dir("src/webStrings"))
    into(layout.buildDirectory.dir("appResources"))
}

compose.resources {
    publicResClass = true
    packageOfResClass = "app.bardo.ui.resources"
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = layout.dir(collectAppResources.map { it.destinationDir }),
    )
}
