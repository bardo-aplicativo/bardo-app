package app.bardo.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.allStringResources
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The screens read their texts through Compose resources, copied from the Android strings.xml when
 * the app is built (ui/build.gradle.kts). Every text must come out exactly as Android shows it:
 * Compose resources do not understand Android's \" \' and quotes around a text by themselves.
 */
@RunWith(AndroidJUnit4::class)
class ScreenTextsTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @OptIn(ExperimentalResourceApi::class)
    @Test
    fun everyTextOnTheScreensIsTheSameAsAndroidShowsIt() = runBlocking {
        var compared = 0
        val different = mutableListOf<String>()
        for ((name, resource) in Res.allStringResources) {
            val id = context.resources.getIdentifier(name, "string", context.packageName)
            if (id == 0) continue // a text only the site shows (strings_web.xml)
            // Without arguments Android leaves %% as written; on screen, with numbers, it is one %.
            val android = context.getString(id).replace("%%", "%")
            val compose = getString(resource)
            compared++
            if (android != compose) different += "$name: Android «$android», tela «$compose»"
        }
        assertTrue("no texts compared", compared > 300)
        assertEquals("", different.joinToString("\n"))
    }
}
