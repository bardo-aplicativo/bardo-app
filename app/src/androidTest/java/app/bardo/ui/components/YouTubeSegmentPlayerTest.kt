package app.bardo.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.runtime.mutableStateOf
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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

    /**
     * The picture of the video is really drawn, not only the sound (bug of 2026-12-05: black picture
     * with sound). Plays from 30% of the video, waits a few seconds and looks at the screen.
     */
    @Test
    fun diagThumbnailBeforePlayingIsLit() {
        val ready = AtomicBoolean(false)
        rule.setContent {
            YouTubeSegmentPlayer(
                videoId = PartsTutorial.BODY.video.youtubeId, title = "video", startFraction = 0.0, endFraction = 1.0,
                onEnded = {}, onWatchedOutside = {}, onReady = { ready.set(true) }, modifier = Modifier.fillMaxSize(), autoplay = false,
            )
        }
        val deadline = System.currentTimeMillis() + 60_000
        while (!ready.get() && System.currentTimeMillis() < deadline) Thread.sleep(250)
        Thread.sleep(4_000)
        val lit = litShareOfScreenCentre()
        assertTrue("thumbnail lit ${(lit * 100).toInt()}%", lit > 0.05)
    }

    @Test
    fun diagVideoStartsPlaying() = checkPicture(insideTheAppNavigation = false, checkLit = false)

    @Test
    fun thePlayingVideoShowsAPicture() = checkPicture(insideTheAppNavigation = false)

    @Test
    fun diagPictureWithHardwareLayer() =
        checkPicture(insideTheAppNavigation = false, setup = { it.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null) })

    @Test
    fun diagPictureWithTransparentBackground() =
        checkPicture(insideTheAppNavigation = false, setup = { it.setBackgroundColor(android.graphics.Color.TRANSPARENT) })

    /** Control: a plain HTML video (not YouTube) in a web view, to know whether the emulator draws video at all. */
    @Test
    fun diagPlainHtmlVideoIsLit() {
        val show = mutableStateOf(true)
        rule.setContent {
            if (show.value) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { c ->
                        android.webkit.WebView(c).apply {
                            settings.javaScriptEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = android.webkit.WebChromeClient()
                            loadDataWithBaseURL(
                                YouTubeEmbed.BASE_URL,
                                "<html><body style='margin:0;background:#000'><video autoplay muted playsinline loop " +
                                    "style='width:100%;height:100%' src='https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4#t=60'></video></body></html>",
                                "text/html", "utf-8", null,
                            )
                        }
                    },
                    onRelease = { it.destroy() },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        try {
            Thread.sleep(20_000)
            val lit = litShareOfScreenCentre()
            assertTrue("plain video lit ${(lit * 100).toInt()}%", lit > 0.05)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync { show.value = false }
            Thread.sleep(1_000)
        }
    }

    /** The same, with the player where the app puts it: a screen of the navigation, bars hidden. */
    @Test
    fun thePlayingVideoShowsAPictureInsideTheAppNavigation() = checkPicture(insideTheAppNavigation = true)

    private fun checkPicture(
        insideTheAppNavigation: Boolean,
        checkLit: Boolean = true,
        setup: (android.webkit.WebView) -> Unit = {},
    ) {
        val playing = AtomicBoolean(false)
        val error = AtomicInteger(NO_ERROR)
        val show = mutableStateOf(true)
        rule.setContent {
            val player = @androidx.compose.runtime.Composable {
                YouTubeSegmentPlayer(
                    videoId = PartsTutorial.BODY.video.youtubeId,
                    title = "video",
                    startFraction = 0.3,
                    endFraction = 1.0,
                    onEnded = {},
                    onWatchedOutside = {},
                    onPlaying = { playing.set(true) },
                    onError = { error.set(it) },
                    modifier = Modifier.fillMaxSize(),
                    webViewSetup = setup,
                )
            }
            if (show.value) {
                if (insideTheAppNavigation) {
                    val nav = rememberNavController()
                    NavHost(nav, startDestination = "video") {
                        composable("video") {
                            HideSystemBars()
                            player()
                        }
                    }
                } else {
                    player()
                }
            }
        }
        val deadline = System.currentTimeMillis() + 60_000
        while (!playing.get() && error.get() == NO_ERROR && System.currentTimeMillis() < deadline) {
            Thread.sleep(250)
        }
        try {
            assertTrue("The video did not start, error code ${error.get()}", playing.get())
            if (!checkLit) return
            Thread.sleep(6_000)
            val lit = litShareOfScreenCentre()
            assertTrue("Only ${(lit * 100).toInt()}% of the picture is lit: the picture is black", lit > 0.05)
        } finally {
            // Stop the video before the test ends: a playing video never lets the test runner rest.
            InstrumentationRegistry.getInstrumentation().runOnMainSync { show.value = false }
            Thread.sleep(1_000)
        }
    }

    /** The part of the middle of the screen that is not almost black. */
    private fun litShareOfScreenCentre(): Double {
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        var lit = 0
        var all = 0
        for (y in shot.height / 4 until shot.height * 3 / 4 step 8) {
            for (x in shot.width / 4 until shot.width * 3 / 4 step 8) {
                val c = shot.getPixel(x, y)
                val brightness = ((c shr 16) and 0xFF) + ((c shr 8) and 0xFF) + (c and 0xFF)
                if (brightness > 90) lit++
                all++
            }
        }
        return lit.toDouble() / all
    }

    private companion object {
        const val NO_ERROR = Int.MIN_VALUE
    }
}
