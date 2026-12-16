package app.bardo.tutoring.guided

import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

/** The microphone stopped while the phrase was being practiced. */
class MicrophoneStoppedException(val error: MicrophoneError) : Exception("microphone stopped: $error")

/**
 * Every new reading of this detector as a frequency in Hz, or null for silence or an unclear note
 * ([PitchReading.frequencyHz]). The microphone opens when the flow is collected and closes when the
 * collection stops. Two equal readings in a row are both delivered (the practice counts them); when
 * the reader falls behind, the oldest readings are dropped, never the newest. The detector starts
 * off the main thread. A microphone error ends the flow with [MicrophoneStoppedException].
 */
fun PitchDetector.frequencies(): Flow<Double?> = callbackFlow {
    val listener = object : PitchDetector.Listener {
        override fun onReading(reading: PitchReading) {
            trySend(reading.frequencyHz?.takeIf { it.isFinite() && it > 0.0 })
        }

        override fun onError(error: MicrophoneError) {
            close(MicrophoneStoppedException(error))
        }
    }
    start(listener)
    awaitClose { stop() }
}.buffer(READINGS_KEPT, BufferOverflow.DROP_OLDEST).flowOn(Dispatchers.Default)

/** About a third of a second of readings: more than that waiting means the reader is late. */
private const val READINGS_KEPT = 16
