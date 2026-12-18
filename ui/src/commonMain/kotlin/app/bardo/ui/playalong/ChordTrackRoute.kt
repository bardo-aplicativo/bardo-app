package app.bardo.ui.playalong

import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import app.bardo.tutoring.lesson.PlayAlongUnlocks
import app.bardo.ui.practice.defaultBests

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.PlayAlongSong
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.ui.components.LockToLandscape
import app.bardo.ui.practice.LocalChordLesson
import app.bardo.ui.practice.NextSong
import app.bardo.ui.practice.TimedStrumRoute
import app.bardo.ui.practice.TimedStrumViewModel

/**
 * A play-along track that changes chords, scrolling sideways, lying down like the lessons. Each chord
 * of the track gets its own attempt in the BKT (decided on 2026-12-15).
 */
@Composable
fun ChordTrackRoute(
    track: ChordTrack,
    onExit: () -> Unit,
    next: NextSong? = null,
    vm: TimedStrumViewModel = viewModel(key = "track-${track.id}", factory = TimedStrumViewModel.factory(track)),
) {
    LockToLandscape()
    val first = ChordLessonCatalog.byChordId(track.bars.first().id) ?: ChordLessonCatalog.E_MINOR
    CompositionLocalProvider(LocalChordLesson provides first) {
        TimedStrumRoute(
            onDone = onExit, onExit = onExit, trackTitle = trackTitle(track), vm = vm, next = next, track = track,
            hint = variationText(track.id)?.let { stringResource(it.hint) },
        )
    }
}

/** "Próxima música" for the song after [id] in the list, or null after the last one. */
@Composable
fun nextSong(id: String, open: (PlayAlongSong) -> Unit): NextSong? {
    val song = PlayAlongCatalog.songAfter(id) ?: return null
    // Read when the song opens, before this pass's stars: was the next one already open?
    val wasOpen = remember(song.id) { PlayAlongUnlocks.isOpen(defaultBests(), song.id) }
    return NextSong(songTitle(song), wasOpen = wasOpen, isOpen = { PlayAlongUnlocks.isOpen(defaultBests(), song.id) }) { open(song) }
}
