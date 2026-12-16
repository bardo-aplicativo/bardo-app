package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.PitchDetector
import app.bardo.platform.BardoDevice
import kotlinx.coroutines.CoroutineScope

/** A melody in time, with the real microphone. Nothing is recorded: melodies are outside the BKT. */
object Melody {
    fun create(
        scope: CoroutineScope,
        track: MelodyTrack,
        detector: PitchDetector = BardoDevice.microphone(),
    ): MelodyController = MelodyController(track, detector, scope)
}
