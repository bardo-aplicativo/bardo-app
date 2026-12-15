package app.bardo.tutoring.lesson

import app.bardo.domain.ChordCatalog
import app.bardo.domain.StringTarget
import app.bardo.domain.audio.ChordStrumChecker
import app.bardo.domain.audio.SpectralPeak
import app.bardo.domain.audio.StrumCheck
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The guided chord lessons (decided on 2026-12-15): every chord fits the neck and the checks of a strum. */
class ChordLessonCatalogTest {

    @Test
    fun miMenorIsStillTheFirstLessonAndKeepsItsVideo() {
        val first = ChordLessonCatalog.of(ChordFamily.MINOR).first()
        assertEquals(ChordCatalog.E_MINOR, first.chord)
        assertEquals(LessonVideo.E_MINOR_CHORD, first.video)
    }

    @Test
    fun everyCardHasLessonsAndEveryChordIsInOnlyOneLesson() {
        ChordFamily.entries.forEach { assertTrue(ChordLessonCatalog.of(it).isNotEmpty(), "$it has no lesson") }
        val ids = ChordLessonCatalog.all.map { it.chord.id }
        assertEquals(ids.size, ids.toSet().size)
        ids.forEach { assertEquals(it, ChordLessonCatalog.byChordId(it)?.chord?.id) }
        ChordLessonCatalog.all.forEach { assertEquals(it.chord, ChordCatalog.byId(it.chord.id)) }
    }

    @Test
    fun everyChordFitsTheThreeFretsOfTheNeckWithoutBarre() {
        ChordLessonCatalog.all.forEach { lesson ->
            val fretted = lesson.chord.playOrder.filter { it.fret > 0 }
            assertTrue(fretted.all { it.fret <= 3 }, "${lesson.chord.symbol} goes past the 3rd fret")
            // One finger per string: no finger presses two strings (a barre).
            val fingers = fretted.map { it.finger }
            assertEquals(fingers.size, fingers.toSet().size, "${lesson.chord.symbol} has a barre")
        }
    }

    @Test
    fun aCleanStrumOfEveryChordIsRight() {
        ChordLessonCatalog.all.forEach { lesson ->
            val check = ChordStrumChecker.check(lesson.chord, idealPeaks(lesson.chord.playOrder.map { it.expectedFrequencyHz }))
            assertEquals(StrumCheck.Correct, check, lesson.chord.symbol)
        }
    }

    @Test
    fun aFingerOneFretTooHighMakesEveryChordWrong() {
        ChordLessonCatalog.all.forEach { lesson ->
            val notes = lesson.chord.playOrder.map { it.expectedFrequencyHz }.toMutableList()
            // The highest fretted string in the range the checker looks at, one semitone sharp.
            val i = lesson.chord.playOrder.indices.last { idx ->
                val t: StringTarget.Play = lesson.chord.playOrder[idx]
                t.fret > 0 && t.expectedFrequencyHz in ChordStrumChecker.EXTRA_LOWEST_HZ..ChordStrumChecker.EXTRA_HIGHEST_HZ
            }
            notes[i] = notes[i] * 2.0.pow(1.0 / 12)
            assertIs<StrumCheck.Wrong>(ChordStrumChecker.check(lesson.chord, idealPeaks(notes)), lesson.chord.symbol)
        }
    }

    /** Each note at the same level, with its 2nd and 3rd harmonics a little softer. */
    private fun idealPeaks(notes: List<Double>): List<SpectralPeak> = notes.flatMap { hz ->
        listOf(SpectralPeak(hz, -10.0), SpectralPeak(hz * 2, -16.0), SpectralPeak(hz * 3, -22.0))
    }
}
