package app.bardo.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.bardo.ui.resources.Res
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.math.expm1
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.pow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Recorded nylon-guitar notes for the reference track (asked by the team on 2026-12-17: the made-up
 * sound "está soando ruim"). From the Fluid (R3) GM SoundFont, MIT license (notice beside the file,
 * `files/guitar_nylon_LICENSE.txt`), made by `tools/render_guitar_samples.py`: one note every two
 * semitones from E2, 2 seconds each, at [PluckSynth.SAMPLE_RATE], 8-bit mu-law. A note between two
 * is the one below played a little faster. Only to listen to: it never touches the detection.
 */
object GuitarSamples {
    private const val FILE = "files/guitar_nylon.ulaw"
    private const val FIRST_MIDI = 40
    private const val STEP = 2
    private const val COUNT = 15
    private const val NOTE_SAMPLES = 2 * PluckSynth.SAMPLE_RATE

    @Volatile
    private var notes: List<FloatArray>? = null
    private val lock = Mutex()

    val isLoaded: Boolean get() = notes != null

    /** Reads the notes once; false if the file could not be read (then the made-up sound is used). */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): Boolean = lock.withLock {
        if (notes == null) {
            notes = runCatching { decode(Res.readBytes(FILE)) }.getOrNull()
        }
        notes != null
    }

    /**
     * The recorded note nearest below [hz] and how much faster to play it, or null before [load].
     */
    fun noteFor(hz: Double): Pair<FloatArray, Double>? {
        val bank = notes ?: return null
        val midi = 69 + 12 * ln(hz / 440.0) / ln(2.0)
        val index = ((midi - FIRST_MIDI) / STEP).toInt().coerceIn(0, bank.size - 1)
        val baseHz = 440.0 * 2.0.pow((FIRST_MIDI + index * STEP - 69) / 12.0)
        return bank[index] to hz / baseHz
    }

    internal fun decode(bytes: ByteArray): List<FloatArray> {
        require(bytes.size == COUNT * NOTE_SAMPLES) { "guitar notes: ${bytes.size} bytes" }
        val table = FloatArray(256) { q ->
            val y = q / 255.0 * 2 - 1
            (kotlin.math.sign(y) * expm1(abs(y) * ln1p(255.0)) / 255.0).toFloat()
        }
        return List(COUNT) { n -> FloatArray(NOTE_SAMPLES) { i -> table[bytes[n * NOTE_SAMPLES + i].toInt() and 0xFF] } }
    }
}

/** Starts reading the guitar notes when a screen that plays them opens; true once they are ready. */
@Composable
fun rememberGuitarSamplesReady(): Boolean {
    var ready by remember { mutableStateOf(GuitarSamples.isLoaded) }
    LaunchedEffect(Unit) { ready = GuitarSamples.load() }
    return ready
}
