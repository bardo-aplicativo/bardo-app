package app.bardo.tutoring.rhythm

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.PitchDetector
import app.bardo.platform.BardoDevice
import app.bardo.tutoring.practice.RecordChordAttemptUseCase
import kotlinx.coroutines.CoroutineScope

/** A chord in time, with the real microphone and the learner model of the signed-in account. Mi menor by default. */
object TimedStrum {
    fun create(
        scope: CoroutineScope,
        chord: Chord = ChordCatalog.E_MINOR,
        detector: PitchDetector = BardoDevice.microphone(),
    ): TimedStrumController = TimedStrumController(
        chord = chord,
        detector = detector,
        scope = scope,
        recordAttempt = RecordChordAttemptUseCase.forSignedInUser(),
    )
}
