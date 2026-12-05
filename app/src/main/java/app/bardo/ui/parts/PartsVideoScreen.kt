package app.bardo.ui.parts

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.bardo.tutoring.lesson.PartsTutorial
import app.bardo.ui.components.HideSystemBars
import app.bardo.ui.components.YouTubeSegmentPlayer
import app.bardo.ui.lesson.title

/**
 * The tutorial video, filling the screen lying down (the route turns the screen). Only YouTube's own
 * player is on screen: its rules do not allow the app to draw over it. The phone's Back button leaves.
 */
@Composable
fun PartsVideoScreen(
    tutorial: PartsTutorial,
    onEnded: () -> Unit,
    onWatchedOutside: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HideSystemBars()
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
