package app.bardo.ui.sound

import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.ChordStrumListener
import app.bardo.domain.audio.Strum
import app.bardo.domain.audio.StrumCheck
import app.bardo.domain.audio.YinPitch
import app.bardo.domain.audio.StringChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The reference sound the app plays must be the right chord: the same checks that hear the student
 * ([ChordStrumListener], [YinPitch]) must hear the app's Mi menor as right, and each string as its note.
 */
class GuitarSynthTest {
    private val em = ChordCatalog.E_MINOR
    private val sounds = ChordSounds.of(em)

    @Test
    fun `the strum is the Mi menor, from the 6th string to the 1st`() {
        assertEquals(listOf(82.4, 123.5, 164.8, 196.0, 246.9, 329.6), sounds.strumFrequenciesHz().map { Math.round(it * 10) / 10.0 })
    }

    @Test
    fun `the app's strum is heard as a right Mi menor, a single strum`() {
        // half a second of quiet room first, as when the app plays it
        val room = FloatArray(GuitarSynth.SAMPLE_RATE / 2) { ((it * 7919) % 200 - 100) * 1e-6f }
        val audio = room + GuitarSynth.strum(sounds.strumFrequenciesHz())
        val heard = mutableListOf<Strum>()
        val listener = ChordStrumListener(em) { heard += it }
        val hop = 1024
        var i = 0
        while (i + hop <= audio.size) {
            listener.onSamples(audio.copyOfRange(i, i + hop), hop, GuitarSynth.SAMPLE_RATE)
            i += hop
        }
        assertEquals(1, heard.size)
        assertEquals(StrumCheck.Correct, heard.single().check)
    }

    @Test
    fun `each plucked string sounds its note, in tune`() {
        em.playOrder.forEach { target ->
            val audio = GuitarSynth.pluck(target.expectedFrequencyHz)
            val window = audio.copyOfRange(GuitarSynth.SAMPLE_RATE / 4, GuitarSynth.SAMPLE_RATE / 4 + 2048)
            val pitch = YinPitch().analyze(window, GuitarSynth.SAMPLE_RATE.toFloat())
            assertTrue("${target.string}: no clear note", pitch.isPitched)
            val cents = StringChecker.cents(pitch.frequencyHz.toDouble(), target.expectedFrequencyHz)
            assertTrue("${target.string}: $cents cents off", abs(cents) <= 5.0)
        }
    }

    @Test
    fun `the sound fades out and stays within full scale`() {
        val audio = GuitarSynth.strum(sounds.strumFrequenciesHz())
        assertEquals((GuitarSynth.STRUM_SECONDS * GuitarSynth.SAMPLE_RATE).toInt(), audio.size)
        assertTrue(audio.all { abs(it) <= 1f })
        assertTrue(abs(audio.last()) < 1e-3f)
        assertTrue(abs(audio.first()) < 1e-3f)
    }
}
