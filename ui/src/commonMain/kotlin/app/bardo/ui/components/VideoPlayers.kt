package app.bardo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Plays a YouTube video inside the app (decided on 2026-12-01, CLAUDE.md section 11): the phone's web
 * view on Android, a YouTube frame on the site. If the video cannot load, the student still has
 * "Abrir no YouTube". [title] is read by the screen reader in place of the player.
 */
@Composable
expect fun YouTubeVideoPlayer(videoId: String, title: String, modifier: Modifier = Modifier)

/**
 * Plays a stretch of a YouTube video over the whole screen, with YouTube's own player API, and tells
 * when the stretch ends ([onEnded]); see the Android YouTubeSegmentPlayer. If it cannot play, the
 * student gets "Abrir no YouTube" and then "Já assisti" ([onWatchedOutside]).
 */
@Composable
expect fun SegmentVideoPlayer(
    videoId: String,
    title: String,
    startFraction: Double,
    endFraction: Double,
    startSeconds: Int?,
    endSeconds: Int?,
    onEnded: () -> Unit,
    onWatchedOutside: () -> Unit,
    modifier: Modifier = Modifier,
)
