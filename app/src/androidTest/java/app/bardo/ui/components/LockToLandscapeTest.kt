package app.bardo.ui.components

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** TEMPORARY diagnosis: does LockToLandscape really lie the screen down on a phone? */
@RunWith(AndroidJUnit4::class)
class LockToLandscapeTest {

    @Test
    fun theScreenLiesDown() {
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        var requested = -99
        scenario.onActivity {
            it.setContent { LockToLandscape() }
        }
        Thread.sleep(500)
        scenario.onActivity { requested = it.requestedOrientation }
        assertEquals("requested orientation", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, requested)
        var landscape = false
        var orientation = -1
        for (i in 0 until 50) {
            Thread.sleep(200)
            scenario.onActivity { orientation = it.resources.configuration.orientation }
            if (orientation == Configuration.ORIENTATION_LANDSCAPE) { landscape = true; break }
        }
        assertTrue("configuration orientation was $orientation", landscape)
    }
}
