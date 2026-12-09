package app.bardo.tutoring.rhythm

import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.PitchDetector
import app.bardo.platform.BardoDevice
import app.bardo.tutoring.practice.RecordChordAttemptUseCase
import kotlinx.coroutines.CoroutineScope

/** The Mi menor in time, with the real microphone and the learner model of the signed-in account. */
object EMinorTimedStrum {
    fun create(
        scope: CoroutineScope,
        detector: PitchDetector = BardoDevice.microphone(),
    ): TimedStrumController = TimedStrumController(
        chord = ChordCatalog.E_MINOR,
        detector = detector,
        scope = scope,
        recordAttempt = RecordChordAttemptUseCase.forSignedInUser(),
    )
}
