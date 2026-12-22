package app.bardo.ui.playalong

import androidx.compose.runtime.remember
import app.bardo.tutoring.rhythm.TimedStrumState
import androidx.compose.runtime.collectAsState
import app.bardo.tutoring.lesson.PlayAlongUnlocks
import app.bardo.ui.practice.defaultBests
import app.bardo.ui.practice.LocalSongRecord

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
import app.bardo.ui.practice.LocalUnitMilestone
import app.bardo.ui.practice.LocalOpenChordLesson
import app.bardo.ui.practice.UnitMilestone
import app.bardo.tutoring.lesson.SongPath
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
    onChordLesson: ((String) -> Unit)? = null,
    vm: TimedStrumViewModel = viewModel(key = "track-${track.id}", factory = TimedStrumViewModel.factory(track)),
) {
    LockToLandscape()
    val first = ChordLessonCatalog.byChordId(track.bars.first().id) ?: ChordLessonCatalog.E_MINOR
    // Read again at each new pass (READY), so "Tentar de novo" shows the record the last pass may have set.
    val phase = vm.state.collectAsState().value.phase
    val record = remember(track.id, phase == TimedStrumState.Phase.READY) { defaultBests()[PlayAlongCatalog.trackSongId(track)] }
    CompositionLocalProvider(
        LocalChordLesson provides first, LocalUnitMilestone provides unitMilestone(track), LocalOpenChordLesson provides onChordLesson,
        LocalSongRecord provides record,
    ) {
        TimedStrumRoute(
            onDone = onExit, onExit = onExit, trackTitle = trackTitle(track), vm = vm, next = next, track = track,
            hint = pathSongHint(track) ?: variationWords(track)?.hint,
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

/** The unit of the path [track] belongs to, read when the song opens; null off the path. */
@Composable
private fun unitMilestone(track: ChordTrack): UnitMilestone? {
    val unit = SongPath.byId(track.id)?.unit ?: return null
    val title = songUnitTitle(unit)
    val wasDone = remember(track.id) { SongPath.unitDone(unit, defaultBests()) }
    return UnitMilestone(title, wasDone, total = SongPath.of(unit).size, starred = { SongPath.starred(unit, defaultBests()) }) {
        SongPath.unitDone(unit, defaultBests())
    }
}
