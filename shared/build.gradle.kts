// The part of the Bardo that serves both Android and iPhone (docs/decisao-versao-ios.md, phase 1):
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
    }

    // iPhone: real phones and the simulator on Apple-chip Macs. Compiling for them needs a Mac
    // (or the macOS machines of the CI); on Linux and Windows they are skipped.
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // api: the shared classes show Flow and StateFlow to the apps.
            api(libs.kotlinx.coroutines.core)
        }
    }
}
