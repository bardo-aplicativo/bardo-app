package app.bardo.ui.sound

import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.ChordStrumListener
import app.bardo.domain.audio.StringChecker
import app.bardo.domain.audio.Strum
import app.bardo.domain.audio.StrumCheck
import app.bardo.domain.audio.YinPitch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * The sounds the app plays (revised in 2026-12-14: recordings of a real guitar, a drum kit and the
 * interface, `ui/src/commonMain/sounds`) must be readable, and the guitar must be the right chord:
 * the same checks that hear the student ([ChordStrumListener], [YinPitch]) must hear the app's Mi
 * menor as right, and each recorded string as its note.
 */
class ChordSoundsTest {
    private val em = ChordCatalog.E_MINOR

    private fun read(sound: LessonSound): WavFile.Pcm = WavFile.decode(File(SOUNDS, "${sound.file}.wav").readBytes())

    @Test
    fun `every sound of the app is a readable file, short and within full scale`() {
        LessonSound.entries.forEach { sound ->
            val pcm = read(sound)
            assertEquals("$sound", 22_050, pcm.sampleRate)
            assertTrue("$sound is empty", pcm.samples.size > pcm.sampleRate / 50) // at least 20 ms
            assertTrue("$sound is too long", pcm.samples.size <= 4 * pcm.sampleRate)
            assertTrue("$sound clips", pcm.samples.all { abs(it) <= 1f })
            assertTrue("$sound is silent", pcm.samples.maxOf { abs(it) } > 0.1f)
        }
    }

    @Test
    fun `each string of the Mi menor has its recorded note`() {
        val notes = em.playOrder.map { LessonSound.guitarNote(it.expectedFrequencyHz) }
        assertEquals(
            listOf(LessonSound.GUITAR_E2, LessonSound.GUITAR_B2, LessonSound.GUITAR_E3, LessonSound.GUITAR_G3, LessonSound.GUITAR_B3, LessonSound.GUITAR_E4),
            notes,
        )
        // a note there is no recording of plays nothing (G sharp, the Mi maior)
        assertEquals(null, LessonSound.guitarNote(207.65))
    }

    @Test
    fun `each recorded string sounds its note in tune`() {
        LessonSound.guitarNotes.forEach { (sound, hz) ->
            val pcm = read(sound)
            val start = pcm.sampleRate / 4
            val pitch = YinPitch().analyze(pcm.samples.copyOfRange(start, start + 2048), pcm.sampleRate.toFloat())
            assertTrue("$sound: no clear note", pitch.isPitched)
            var heard = pitch.frequencyHz.toDouble()
            if (abs(StringChecker.cents(heard, hz * 2)) < 50) heard /= 2 // the octave of the 6th string, as in section 4
            val cents = StringChecker.cents(heard, hz)
            assertTrue("$sound: $cents cents off", abs(cents) <= MAX_CENTS_OFF)
        }
    }

    @Test
    fun `the app's strum is heard as a right Mi menor, a single strum`() {
        val recorded = em.playOrder.sortedByDescending { it.string.number }.map { read(LessonSound.guitarNote(it.expectedFrequencyHz)!!) }
        val rate = recorded.first().sampleRate
        val strum = ChordSounds.mixStrum(recorded.map { it.samples }, rate)
        assertEquals(ChordSounds.STRUM_PEAK, strum.maxOf { abs(it) }, 1e-4f)
        // half a second of quiet room first, as when the app plays it
        val room = FloatArray(rate / 2) { ((it * 7919) % 200 - 100) * 1e-6f }
        val audio = room + strum
        val heard = mutableListOf<Strum>()
        val listener = ChordStrumListener(em) { heard += it }
        val hop = 1024
        var i = 0
        while (i + hop <= audio.size) {
            listener.onSamples(audio.copyOfRange(i, i + hop), hop, rate)
            i += hop
        }
        assertEquals(1, heard.size)
        assertEquals(StrumCheck.Correct, heard.single().check)
        assertEquals(0.5, heard.single().atSeconds, 0.03)
    }

    @Test
    fun `the strum goes down the strings, one a little after the other`() {
        val one = FloatArray(40) { 1f }
        val strum = ChordSounds.mixStrum(listOf(one, one), 1_000)
        val step = (ChordSounds.STRUM_SPREAD_SECONDS * 1_000).toInt()
        assertEquals(40 + step, strum.size)
        assertEquals(ChordSounds.STRUM_PEAK / 2, strum[0], 1e-6f)
        assertEquals(ChordSounds.STRUM_PEAK, strum[step], 1e-6f)
    }

    private companion object {
        /** The app's tests run in `app/`. */
        val SOUNDS = File("../ui/src/commonMain/sounds")

        /** A real string is never exactly in tune; well inside the 30 cents of a right string (section 4). */
        const val MAX_CENTS_OFF = 15.0
    }
}
