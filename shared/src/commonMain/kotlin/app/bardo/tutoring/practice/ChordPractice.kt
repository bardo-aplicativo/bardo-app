package app.bardo.tutoring.practice

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.PitchDetector
import app.bardo.platform.BardoDevice
import kotlinx.coroutines.CoroutineScope

/**
 * The string by string practice of a guided chord lesson, with the real microphone and the learner
 * model of the signed-in account. Mi menor by default, the chord of lesson 3 (CLAUDE.md, section 11).
 */
object ChordPractice {
    fun create(
        scope: CoroutineScope,
        chord: Chord = ChordCatalog.E_MINOR,
        detector: PitchDetector = BardoDevice.microphone(),
    ): ChordPracticeController = ChordPracticeController(
        chord = chord,
        detector = detector,
        scope = scope,
        recordAttempt = RecordChordAttemptUseCase.forSignedInUser(),
    )
}
