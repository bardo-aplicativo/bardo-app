package app.bardo.domain.audio

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The whole Mi menor in time, as a real phone hears a real guitar (revised in 2026-12-10, after the
 * team found the right chord marked wrong): a microphone that hears even less bass than in
 * [ChordStrumScenariosTest] (a steep cut at 150 to 300 Hz, as many phones do), strings that ring
 * for seconds over the next strum, strings up to 20 cents out of tune, a loud strum that clips,
 * a room that echoes. Eight strums at 60 bpm per pass, several passes with different random sounds.
 *
 * Before 2026-12-10 the 5th string (B2, 123 Hz) was looked for only at its own note, which such a
 * phone barely hears: with the cut at 200 Hz, 25 of 80 right strums came out wrong.
 */
class ChordStrumPhoneScenariosTest {
    private class Phone(val cutHz: Double, val gain: Double = 1.0, val clips: Boolean = false, val echo: Double = 0.0)

    private val realistic = Phone(cutHz = 150.0, gain = 2.0, clips = true, echo = 0.3)
    private val phones = listOf(realistic, Phone(cutHz = 200.0), Phone(cutHz = 300.0))

    /** Plays [passes] passes of 8 strums with [frets] changed (null: muted) and returns every check. */
    private fun strums(phone: Phone, frets: Map<GuitarString, Int?> = emptyMap(), passes: Int = 3): List<StrumCheck> =
        (1..passes).flatMap { seed ->
            val random = Random(seed)
            val signal = GuitarSignal(seconds = 10.0, seed = seed)
            val detune = GuitarString.entries.associateWith { random.nextDouble(-20.0, 20.0) }
            for (beat in 0 until 8) {
                ChordCatalog.E_MINOR.playOrder.forEachIndexed { i, t ->
                    val at = 1.0 + beat + i * 0.012
                    val amplitude = 0.2 * random.nextDouble(0.4, 1.6)
                    if (frets.containsKey(t.string) && frets[t.string] == null) {
                        signal.thud(at, amplitude * 0.5)
                    } else {
                        val hz = t.string.frequencyAt(frets[t.string] ?: t.fret) * 2.0.pow(detune.getValue(t.string) / 1200)
                        signal.pluck(hz, at, amplitude, sustainSeconds = 4.0)
                    }
                }
            }
            listen(heard(signal.samples, phone))
        }

    private fun heard(sound: DoubleArray, phone: Phone): FloatArray {
        var x = sound.copyOf()
        if (phone.echo > 0) {
            val delay = (0.037 * 44_100).toInt()
            for (i in delay until x.size) x[i] += phone.echo * x[i - delay]
        }
        repeat(2) { x = highPass(x, phone.cutHz) } // two of them: a steep cut
        return FloatArray(x.size) { i ->
            val v = x[i] * phone.gain
            (if (phone.clips) tanh(1.5 * v) / tanh(1.5) else v).coerceIn(-1.0, 1.0).toFloat()
        }
    }

    private fun highPass(x: DoubleArray, cutHz: Double): DoubleArray {
        val w = 2 * PI * cutHz / 44_100
        val alpha = sin(w) / (2 * sqrt(0.5))
        val c = cos(w)
        val a0 = 1 + alpha
        val b0 = (1 + c) / 2 / a0
        val b1 = -(1 + c) / a0
        val a1 = -2 * c / a0
        val a2 = (1 - alpha) / a0
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
        return DoubleArray(x.size) { i ->
            val y = b0 * x[i] + b1 * x1 + b0 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x[i]; y2 = y1; y1 = y
            y
        }
    }

    private fun listen(audio: FloatArray): List<StrumCheck> {
        val checks = mutableListOf<StrumCheck>()
        val listener = ChordStrumListener(ChordCatalog.E_MINOR) { checks += it.check }
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size) {
            listener.onSamples(audio.copyOfRange(i, i + hop), hop, 44_100)
            i += hop
        }
        return checks
    }

    @Test
    fun `the right Mi menor comes out right on a phone that hears little bass`() {
        for (phone in phones) {
            val checks = strums(phone)
            assertTrue(checks.size == 24, "every strum heard (cut at ${phone.cutHz} Hz): ${checks.size}")
            val right = checks.count { it == StrumCheck.Correct }
            assertTrue(right >= 23, "cut at ${phone.cutHz} Hz: $right of 24 right; ${checks.filter { it != StrumCheck.Correct }}")
        }
    }

    @Test
    fun `the mistakes still come out wrong on such a phone`() {
        val mistakes = mapOf<String, Map<GuitarString, Int?>>(
            "Mi maior" to mapOf(GuitarString.THIRD to 1),
            "5th string one fret off" to mapOf(GuitarString.FIFTH to 1),
            "4th string open" to mapOf(GuitarString.FOURTH to 0),
            "5th string open" to mapOf(GuitarString.FIFTH to 0),
            "5th string muted" to mapOf(GuitarString.FIFTH to null),
            "3rd string muted" to mapOf(GuitarString.THIRD to null),
        )
        for (phone in phones) for ((name, frets) in mistakes) {
            val checks = strums(phone, frets, passes = 2)
            val wrong = checks.count { it != StrumCheck.Correct }
            assertTrue(wrong >= checks.size - 1, "$name, cut at ${phone.cutHz} Hz: only $wrong of ${checks.size} wrong")
        }
    }
}
