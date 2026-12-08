// The part of the Bardo that serves Android, iPhone and the browser (docs/decisao-versao-ios.md, phase 1):
// guitar knowledge, pedagogy, the learner model (BKT) and accounts, in plain Kotlin.
// Nothing here may use Android, Java or iOS classes: those stay in each app.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "app.bardo.shared"
        compileSdk = 37
        minSdk = 26
        // The tests in commonTest also run on the computer (JVM), not only on the iPhone simulator.
        withHostTest {}
    }

    // iPhone: real phones and the simulator on Apple-chip Macs. Compiling for them needs a Mac
    // (or the macOS machines of the CI); on Linux and Windows they are skipped.
    iosArm64()
    iosSimulatorArm64()

    // The browser (the web version, module :web). Its tests run in Node.js, on the computer and in the CI.
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        // Calls from Kotlin to the browser (js("...")): stable enough for the Bardo, still marked experimental.
        compilerOptions { optIn.add("kotlin.js.ExperimentalWasmJsInterop") }
        browser()
        nodejs()
    }

    sourceSets {
        commonMain.dependencies {
            // api: the shared classes show Flow and StateFlow to the apps.
            api(libs.kotlinx.coroutines.core)
            // The learner files on the device are JSON (kotlinx.serialization, Apache 2.0).
            implementation(libs.kotlinx.serialization.json)
            // Dates of the practice reminder (Apache 2.0; supabase-kt already brings it into the app).
            api(libs.kotlinx.datetime)
            // Accounts and progress on Supabase (CLAUDE.md, section 10): supabase-kt (MIT) and Ktor
            // (Apache 2.0), now shared by the Android app and the browser.
            api(project.dependencies.platform(libs.supabase.bom))
            api(libs.supabase.auth)
            api(libs.supabase.postgrest)
        }
        // How each system talks to the internet (Ktor engines, Apache 2.0).
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
        // Run on the computer (JVM) and, in the CI, on the iPhone simulator: the same logic on both.
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
