package app.bardo.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.bardo.tutoring.lesson.PartsTutorial
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The tutorial video really loads inside the app (the bug of 2026-12-04: a small black box that never
 * played). Needs internet on the emulator: YouTube's player has to answer "ready".
 */
@RunWith(AndroidJUnit4::class)
class YouTubeSegmentPlayerTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun thePartsVideoLoads() {
        var ready = false
        var error: Int? = null
        val tutorial = PartsTutorial.BODY
        rule.setContent {
            YouTubeSegmentPlayer(
                videoId = tutorial.video.youtubeId,
                title = "video",
                startFraction = tutorial.startFraction,
                endFraction = tutorial.endFraction,
                onEnded = {},
                onWatchedOutside = {},
                onReady = { ready = true },
                onError = { error = it },
                modifier = Modifier.fillMaxSize(),
            )
        }
        rule.waitUntil(timeoutMillis = 60_000) { ready || error != null }
        assertTrue("YouTube did not load the video, error code $error", ready)
    }
}
