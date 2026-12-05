package app.bardo.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.bardo.tutoring.lesson.PartsTutorial
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.rules.Timeout
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The tutorial video really loads inside the app (the bug of 2026-12-04: a small black box that never
 * played). Needs internet on the emulator: YouTube's player has to answer "ready".
 *
 * The video does not start by itself here, and the test waits with a plain clock instead of
 * waitForIdle: a web view playing video keeps the phone busy, and the test runner would wait forever.
 */
@RunWith(AndroidJUnit4::class)
class YouTubeSegmentPlayerTest {

    /** A stuck test fails after 2 minutes instead of holding the whole run until the CI gives up. */
    @get:Rule(order = 0)
    val timeout: Timeout = Timeout.seconds(120)

    @get:Rule(order = 1)
    val rule = createComposeRule()

    @Test
    fun thePartsVideoLoads() {
        val ready = AtomicBoolean(false)
        val error = AtomicInteger(NO_ERROR)
        val tutorial = PartsTutorial.BODY
        rule.setContent {
            YouTubeSegmentPlayer(
                videoId = tutorial.video.youtubeId,
                title = "video",
                startFraction = tutorial.startFraction,
                endFraction = tutorial.endFraction,
                onEnded = {},
                onWatchedOutside = {},
                onReady = { ready.set(true) },
                onError = { error.set(it) },
                modifier = Modifier.fillMaxSize(),
                autoplay = false,
            )
        }
        val deadline = System.currentTimeMillis() + 60_000
        while (!ready.get() && error.get() == NO_ERROR && System.currentTimeMillis() < deadline) {
            Thread.sleep(250)
        }
        assertTrue("YouTube did not load the video, error code ${error.get()}", ready.get())
    }

    private companion object {
        const val NO_ERROR = Int.MIN_VALUE
    }
}
