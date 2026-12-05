package app.bardo.ui.parts

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import app.bardo.tutoring.lesson.PartsTutorial
import app.bardo.ui.components.HideSystemBars
import app.bardo.ui.components.YouTubeSegmentPlayer
import app.bardo.ui.lesson.title
import kotlinx.coroutines.delay

/** How long to wait for the phone to lie down before showing the player anyway (tablets may not turn). */
private const val WAIT_FOR_LANDSCAPE_MILLIS = 1_500L

/**
 * The tutorial video, filling the screen lying down (the route turns the screen). Only YouTube's own
 * player is on screen: its rules do not allow the app to draw over it. The phone's Back button leaves.
 *
 * The player only starts once the screen has turned: turning rebuilds the screen, and a player
 * started before that would be thrown away in the middle of loading.
 */
@Composable
fun PartsVideoScreen(
    tutorial: PartsTutorial,
    onEnded: () -> Unit,
    onWatchedOutside: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HideSystemBars()
    val lyingDown = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var waited by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(WAIT_FOR_LANDSCAPE_MILLIS)
        waited = true
    }
    if (!lyingDown && !waited) {
        Box(modifier.fillMaxSize().background(Color.Black))
        return
    }
    YouTubeSegmentPlayer(
        videoId = tutorial.video.youtubeId,
        title = stringResource(tutorial.video.title),
        startFraction = tutorial.startFraction,
        endFraction = tutorial.endFraction,
        startSeconds = tutorial.startSeconds,
        endSeconds = tutorial.endSeconds,
        onEnded = onEnded,
        onWatchedOutside = onWatchedOutside,
        modifier = modifier.fillMaxSize(),
    )
}
