package app.bardo.domain.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import be.tarsos.dsp.pitch.PitchProcessor.PitchEstimationAlgorithm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * [PitchDetector] implemented with TarsosDSP. This is the ONLY file allowed to import
 * TarsosDSP classes (CLAUDE.md, section 4). Protected zone: do not change without approval.
 *
 * We capture the microphone ourselves with AudioRecord and hand each window to a TarsosDSP
 * pitch algorithm. The TarsosDSP "core" module has no Android microphone capture of its own.
 *
 * Based on the PitchAnalyzer validated in the TarsosDSP test. Differences from that test:
 * the audio source is VOICE_RECOGNITION (no noise reduction, no automatic gain), as decided
 * in CLAUDE.md section 4; the original test used MIC.
 */
class TarsosPitchDetector(
    private val algorithm: PitchAlgorithm = PitchAlgorithm.YIN,
    /** Below this confidence the reading counts as "no clear note". */
    private val minProbability: Float = DEFAULT_MIN_PROBABILITY,
    /** Below this volume the reading counts as silence. */
    private val silenceRms: Float = DEFAULT_SILENCE_RMS,
    private val sampleRate: Int = 44_100,
    // 2048 samples ≈ 46 ms of audio: enough for the low E string (82 Hz).
    private val bufferSize: Int = 2048,
    // A new analysis every 1024 new samples (≈ 23 ms).
    private val hopSize: Int = 1024,
    /** Whether the app may use the microphone now; checked on every [start]. */
    private val isPermissionGranted: () -> Boolean = { true },
) : PitchDetector {

    private var scope: CoroutineScope? = null
    private var job: Job? = null

    /**
     * Starts listening. [listener] is called on a background thread, about 43 times per second.
     * The screen asks for the RECORD_AUDIO permission first. A microphone failure never closes the
     * app: it ends the readings and becomes [PitchDetector.Listener.onError] (docs/componentes.md, section 3).
     */
    override fun start(listener: PitchDetector.Listener) {
        stop()
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = newScope
        job = newScope.launch {
            if (!isPermissionGranted()) {
                listener.onError(MicrophoneError.PERMISSION_DENIED)
                return@launch
            }
            try {
                diagnostics(algorithm) { samples, count -> listener.onSamples(samples, count, sampleRate) }
                    .collect { listener.onReading(toReading(it, minProbability, silenceRms)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                listener.onError(MicrophoneError.PERMISSION_DENIED)
            } catch (e: Exception) {
                listener.onError(MicrophoneError.MIC_BUSY)
            }
        }
    }

    override fun stop() {
        job?.cancel()
        scope?.cancel()
        job = null
        scope = null
    }

    /**
     * Raw readings with diagnostics, used by the TarsosDSP test screen.
     * Collecting the flow keeps the microphone open; cancelling it closes the microphone.
     * [onSamples] receives each hop of new samples (in -1..1, the array is reused) before its reading:
     * the whole chord is checked from the raw sound (ChordStrumListener).
     */
    // The screen only starts collecting after the microphone permission is granted.
    @SuppressLint("MissingPermission")
    fun diagnostics(
        algorithm: PitchAlgorithm = this.algorithm,
        onSamples: ((FloatArray, Int) -> Unit)? = null,
    ): Flow<PitchDiagnostics> = flow {
        val minBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        check(minBytes > 0) { "This device cannot record at $sampleRate Hz." }

        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBytes, bufferSize * 2),
        )
        check(record.state == AudioRecord.STATE_INITIALIZED) {
            "Could not open the microphone. Another app may be using it."
        }

        val detector = algorithm.toTarsos().getDetector(sampleRate.toFloat(), bufferSize)
        val window = FloatArray(bufferSize) // sliding window that gets analyzed
        val hop = ShortArray(hopSize) // new samples of each read
        val fresh = FloatArray(hopSize) // the same new samples, in -1..1, for onSamples

        try {
            record.startRecording()
            while (true) {
                currentCoroutineContext().ensureActive()

                // Read exactly hopSize new samples.
                var read = 0
                while (read < hopSize) {
                    val n = record.read(hop, read, hopSize - read)
                    check(n >= 0) { "Error reading the microphone (code $n)." }
                    read += n
                }

                // Slide the window and append the new samples, converted to -1..1.
                System.arraycopy(window, hopSize, window, 0, bufferSize - hopSize)
                for (i in 0 until hopSize) {
                    window[bufferSize - hopSize + i] = hop[i] / 32768f
                    fresh[i] = window[bufferSize - hopSize + i]
                }
                onSamples?.invoke(fresh, hopSize)

                // Copy, so the algorithm cannot change our window.
                val start = System.nanoTime()
                val result = detector.getPitch(window.copyOf())
                val elapsedMs = (System.nanoTime() - start) / 1_000_000.0

                var sumSquares = 0f
                for (s in window) sumSquares += s * s

                emit(
                    PitchDiagnostics(
                        frequencyHz = result.pitch,
                        probability = result.probability,
                        isPitched = result.isPitched,
                        rms = sqrt(sumSquares / bufferSize),
                        processingMs = elapsedMs,
                    )
                )
            }
        } finally {
            if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
            record.release()
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        /** The confidence limit shared with the browser and the iPhone ([PitchDefaults.MIN_PROBABILITY]). PROVISIONAL. */
        const val DEFAULT_MIN_PROBABILITY = PitchDefaults.MIN_PROBABILITY

        /** The silence limit shared with the iPhone ([PitchDefaults.SILENCE_RMS]). PROVISIONAL. */
        const val DEFAULT_SILENCE_RMS = PitchDefaults.SILENCE_RMS

        /** Level reported for digital silence (rms = 0). */
        const val SILENCE_DB = -120.0

        /** Turns a raw reading into the filtered [PitchReading] the rest of the app uses. */
        fun toReading(d: PitchDiagnostics, minProbability: Float, silenceRms: Float): PitchReading {
            val hasNote = d.isPitched && d.frequencyHz > 0f &&
                d.probability >= minProbability && d.rms >= silenceRms
            return PitchReading(
                frequencyHz = if (hasNote) d.frequencyHz.toDouble() else null,
                levelDb = if (d.rms > 0f) 20.0 * log10(d.rms.toDouble()) else SILENCE_DB,
            )
        }

        internal fun PitchAlgorithm.toTarsos(): PitchEstimationAlgorithm = when (this) {
            PitchAlgorithm.YIN -> PitchEstimationAlgorithm.YIN
            PitchAlgorithm.FFT_YIN -> PitchEstimationAlgorithm.FFT_YIN
            PitchAlgorithm.MPM -> PitchEstimationAlgorithm.MPM
        }
    }
}
