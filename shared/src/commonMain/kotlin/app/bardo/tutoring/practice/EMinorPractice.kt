package app.bardo.tutoring.practice

import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.PitchDetector
import app.bardo.platform.BardoDevice
import kotlinx.coroutines.CoroutineScope

/**
 * The practice of lesson 3: Mi menor, the only chord of the November slice (CLAUDE.md, section 11),
 * with the real microphone and the learner model of the signed-in account.
 */
object EMinorPractice {
    fun create(
        scope: CoroutineScope,
        detector: PitchDetector = BardoDevice.microphone(),
    ): ChordPracticeController = ChordPracticeController(
        chord = ChordCatalog.E_MINOR,
        detector = detector,
        scope = scope,
        recordAttempt = RecordChordAttemptUseCase.forSignedInUser(),
    )
}
