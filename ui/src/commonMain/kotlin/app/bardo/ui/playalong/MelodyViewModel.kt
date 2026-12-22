package app.bardo.ui.playalong

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.rhythm.Melody
import app.bardo.tutoring.rhythm.MelodyController
import app.bardo.tutoring.rhythm.MelodyState
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.Reward
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.ui.practice.bestRun
import app.bardo.ui.practice.defaultReward
import app.bardo.ui.practice.rewardOnFinish
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Holds a melody that plays along for the screen. Every decision is in [MelodyController] (Tutoring). */
class MelodyViewModel(
    val track: MelodyTrack,
    createController: (CoroutineScope) -> MelodyController,
    reward: (PracticeEvent) -> Reward? = defaultReward,
) : ViewModel() {

    private val controller = createController(viewModelScope)

    val state: StateFlow<MelodyState> = controller.state

    /** The points of the pass that just ended (gamification, 2026-12-16); null while playing. */
    val reward: StateFlow<Reward?> = viewModelScope.rewardOnFinish(controller.state, { s ->
        val summary = s.summary
        if (s.phase != TimedStrumState.Phase.FINISHED || summary == null) null
        else PracticeEvent.PlayAlong(PracticeEvent.Kind.MELODY, summary.onTimeAndRight, summary.notes, summary.correct, bestRun(s.notes),
            songId = PracticeEvent.melodySongId(track.id, track.beatsPerMinute))
    }, reward)
    val noteSeconds: List<Double> get() = controller.noteSeconds
    val countInSeconds: List<Double> get() = controller.countInSeconds
    val beatsPerMinute: Int get() = controller.beatsPerMinute

    fun songSeconds(): Double? = controller.songSeconds()
    fun start() = controller.start()
    fun pause() = controller.pause()
    fun hold() = controller.hold()
    fun resume() = controller.resume()
    fun reset() = controller.reset()

    override fun onCleared() = controller.pause()

    companion object {
        fun factory(track: MelodyTrack) = viewModelFactory {
            initializer { MelodyViewModel(track, createController = { scope -> Melody.create(scope, track) }) }
        }
    }
}
