plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.bardo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "app.bardo"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Account server (CLAUDE.md, section 10). The publishable key is public by design: it goes
        // inside every APK and only allows what the database rules allow. The SECRET key
        // (sb_secret_...) must never be written here, in the repository or in the app.
        buildConfigField("String", "SUPABASE_URL", "\"https://xxbqftyhyehxlmsznakf.supabase.co\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"sb_publishable_LiYS77CKS_xFCIWsYhQTwQ_7dmXpq1W\"")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Screens and navigation between them (Apache 2.0, compatible with GPL-3.0).
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    // Pitch detection (GPL-3.0). Only the "core" module: "jvm" is for desktop and does not work on Android.
    implementation(libs.tarsos.dsp.core)
    // Accounts on Supabase (CLAUDE.md, section 10): supabase-kt (MIT) and Ktor (Apache 2.0), both
    // compatible with GPL-3.0. Never the Firebase SDK: its login part is closed source.
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    // Tables (MIT, same BOM): the learner sync saves attempts and mastery (CLAUDE.md, section 10).
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.okhttp)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}