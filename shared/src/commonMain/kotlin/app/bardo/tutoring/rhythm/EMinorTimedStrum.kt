package app.bardo.tutoring.rhythm

import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.PitchDetector
import app.bardo.platform.BardoDevice
import app.bardo.tutoring.practice.RecordChordAttemptUseCase
import kotlinx.coroutines.CoroutineScope

/**
 * The Mi menor in time, with the real microphone, the learner model of the signed-in account and
 * [sound], the reference Mi menor and the play-along track that the Interface plays.
 */
object EMinorTimedStrum {
    val chord = ChordCatalog.E_MINOR

    fun create(
        scope: CoroutineScope,
        sound: TrackPlayer,
        detector: PitchDetector = BardoDevice.microphone(),
    ): TimedStrumController = TimedStrumController(
        chord = chord,
        detector = detector,
        scope = scope,
        recordAttempt = RecordChordAttemptUseCase.forSignedInUser(),
        sound = sound,
    )
}
