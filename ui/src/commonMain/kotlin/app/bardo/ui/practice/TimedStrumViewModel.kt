package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.rhythm.TimedStrum
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.tutoring.rhythm.TimedStrumController
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.Reward
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Holds the lesson that scrolls sideways for the screen. Every decision is in [TimedStrumController] (Tutoring). */
class TimedStrumViewModel(
    createController: (CoroutineScope) -> TimedStrumController,
    reward: (PracticeEvent) -> Reward? = defaultReward,
    private val songId: String? = null,
) : ViewModel() {

    private val controller = createController(viewModelScope)

    val state: StateFlow<TimedStrumState> = controller.state

    /** The points of the pass that just ended (gamification, 2026-12-16); null while playing. */
    val reward: StateFlow<Reward?> = viewModelScope.rewardOnFinish(controller.state, { s ->
        val summary = s.summary
        if (s.phase != TimedStrumState.Phase.FINISHED || summary == null) null
        else PracticeEvent.PlayAlong(
            if (s.beatChords.distinct().size > 1) PracticeEvent.Kind.CHORD_TRACK else PracticeEvent.Kind.CHORD,
            summary.onTimeAndRight, summary.beats, summary.correct, bestRun(s.beats),
            songId = songId ?: PracticeEvent.chordSongId(s.beatChords.ifEmpty { listOf(s.chordSymbol) }),
        )
    }, reward)

    /** When each beat that asks for a strum comes, in seconds since the track started. */
    val strumBeatSeconds: List<Double> get() = controller.strumBeatSeconds
    val beatSeconds: Double get() = controller.beatSeconds

    /** When each beat to get ready comes, in seconds since the track started. */
    val countInSeconds: List<Double> get() = controller.countInSeconds
    val beatsPerMinute: Int get() = controller.beatsPerMinute
    val beatsPerBar: Int get() = controller.beatsPerBar

    fun songSeconds(): Double? = controller.songSeconds()
    fun start() = controller.start()
    fun pause() = controller.pause()
    fun reset() = controller.reset()

    override fun onCleared() = controller.pause()

    companion object {
        /** [chord] in time, Mi menor by default (lesson 3). */
        fun factory(chord: Chord = ChordCatalog.E_MINOR) = viewModelFactory {
            initializer { TimedStrumViewModel(createController = { scope -> TimedStrum.create(scope, chord) }) }
        }

        val Factory = factory()

        /** A track that changes chords (play-along lessons, 2026-12-15). */
        fun factory(track: ChordTrack) = viewModelFactory {
            // A variation keeps its own record (2026-12-18): the Mi menor ones would otherwise share one.
            initializer { TimedStrumViewModel(createController = { scope -> TimedStrum.create(scope, track) }, songId = PlayAlongCatalog.trackSongId(track)) }
        }
    }
}
