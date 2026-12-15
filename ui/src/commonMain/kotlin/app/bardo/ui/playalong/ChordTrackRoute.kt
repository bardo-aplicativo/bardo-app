package app.bardo.ui.playalong

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.ui.components.LockToLandscape
import app.bardo.ui.practice.LocalChordLesson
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
    vm: TimedStrumViewModel = viewModel(key = "track-${track.id}", factory = TimedStrumViewModel.factory(track)),
) {
    LockToLandscape()
    val first = ChordLessonCatalog.byChordId(track.bars.first().id) ?: ChordLessonCatalog.E_MINOR
    CompositionLocalProvider(LocalChordLesson provides first) {
        TimedStrumRoute(onDone = onExit, onExit = onExit, trackTitle = trackTitle(track), vm = vm)
    }
}
