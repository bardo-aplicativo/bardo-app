// The Bardo in the browser (CLAUDE.md, section 17): Compose Multiplatform compiled to WebAssembly.
// The logic comes from :shared; the texts, drawings and fonts come from the Android app (app/src/main/res),
// so there is only one copy of each.
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("bardo")
        browser {
            commonWebpackConfig { outputFileName = "bardo.js" }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
        }
    }
}

// The texts, drawings and fonts the web screens use, copied from the Android app at build time.
val appRes = rootProject.layout.projectDirectory.dir("app/src/main/res")
val collectAppResources = tasks.register<Sync>("collectAppResources") {
    from(appRes.dir("values")) {
        include("strings.xml")
        into("values")
    }
    from(appRes.dir("drawable")) {
        include("ic_arrow_back.xml", "ic_play.xml", "img_tuner_*.xml")
        into("drawable")
    }
    // The few texts only the web version shows.
    from(layout.projectDirectory.dir("src/webStrings"))
    from(appRes.dir("font")) {
        include("*.ttf")
        into("font")
    }
    into(layout.buildDirectory.dir("appResources"))
}

compose.resources {
    packageOfResClass = "app.bardo.web.resources"
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = layout.dir(collectAppResources.map { it.destinationDir }),
    )
}
