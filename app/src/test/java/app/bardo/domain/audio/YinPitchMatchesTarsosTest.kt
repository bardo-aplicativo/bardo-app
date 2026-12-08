package app.bardo.domain.audio

import be.tarsos.dsp.pitch.Yin
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/**
 * The YIN written for the browser and the iPhone ([YinPitch]) must answer like the TarsosDSP YIN that
 * Android uses and that was validated with a real guitar (CLAUDE.md, sections 4 and 16).
 */
class YinPitchMatchesTarsosTest {

    private val rate = 44_100f
    private val size = 2048

    @Test
    fun sameNoteAndSameConfidenceForEveryOpenStringAndSomeFrettedNotes() {
        val notes = listOf(82.41, 87.31, 110.0, 123.47, 146.83, 164.81, 196.0, 246.94, 261.63, 329.63, 440.0, 659.26)
        for (hz in notes) assertSame(pluck(hz), "$hz Hz")
    }

    @Test
    fun sameAnswerForSilenceNoiseAndAChordShape() {
        assertSame(FloatArray(size), "silence")
        var seed = 7L
        assertSame(FloatArray(size) { seed = (seed * 1103515245 + 12345) and 0x7fffffff; seed / 0x7fffffff.toFloat() - 0.5f }, "noise")
        // Several strings at once (the student strummed): whatever TarsosDSP says, YinPitch says too.
        val chord = FloatArray(size) { i ->
            val t = i / rate.toDouble()
            (0.2 * (sin(2 * PI * 82.41 * t) + sin(2 * PI * 123.47 * t) + sin(2 * PI * 196.0 * t))).toFloat()
        }
        assertSame(chord, "E minor strummed")
    }

    private fun assertSame(window: FloatArray, label: String) {
        val tarsos = Yin(rate, size).getPitch(window.copyOf())
        val ours = YinPitch().analyze(window.copyOf(), rate)
        assertEquals("$label: pitched", tarsos.isPitched, ours.isPitched)
        assertEquals("$label: frequency", tarsos.pitch, ours.frequencyHz, 0.01f)
        assertEquals("$label: confidence", tarsos.probability, ours.probability, 0.001f)
    }

    private fun pluck(hz: Double): FloatArray = FloatArray(size) { i ->
        val t = i / rate.toDouble()
        (0.3 * (sin(2 * PI * hz * t) + 0.5 * sin(4 * PI * hz * t) + 0.25 * sin(6 * PI * hz * t))).toFloat()
    }
}
