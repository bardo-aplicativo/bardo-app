// The Bardo in the browser (CLAUDE.md, section 17): only the entry point and the page. The screens
// come from :ui and the logic from :shared, the same code as the Android app.
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        // Calls from Kotlin to the browser (js("...")): stable enough for the Bardo, still marked experimental.
        compilerOptions { optIn.add("kotlin.js.ExperimentalWasmJsInterop") }
        outputModuleName.set("bardo")
        browser {
            commonWebpackConfig { outputFileName = "bardo.js" }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":ui"))
        }
    }
}
