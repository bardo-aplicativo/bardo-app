package app.bardo.tutoring.lesson

import app.bardo.tutoring.practice.PracticeStringState

/**
 * The slow demonstration of a chord (guided lesson 3, "Posição dos dedos"): first each finger, in the
 * order of the finger numbers, then each string that sounds, from the 6th to the 1st, the order of
 * the practice (CLAUDE.md, section 3). Built from the practice strings, so it never copies frets,
 * fingers or notes of the chord.
 */
object ChordDemo {

    /**
     * How long each step stays on screen: slow, so the student can follow with the guitar, and long
     * enough for each string to ring (revised in 2026-12-10, from 1,8 s: it was too fast).
     */
    const val STEP_MILLIS = 2_500L

    sealed interface Step {
        /** Put [finger] on [fret] of the string at [index] (index in the practice strings). */
        data class PlaceFinger(val index: Int, val stringNumber: Int, val fret: Int, val finger: Int) : Step

        /** The string at [index] sounds. */
        data class PlayString(val index: Int, val stringNumber: Int, val noteName: String) : Step
    }

    fun steps(strings: List<PracticeStringState>): List<Step> {
        val fingers = strings.withIndex()
            .filter { (_, s) -> !s.isOpen && s.finger != null }
            .sortedBy { (_, s) -> s.finger }
            .map { (i, s) -> Step.PlaceFinger(i, s.stringNumber, s.fret, s.finger!!) }
        val plucks = strings.mapIndexed { i, s -> Step.PlayString(i, s.stringNumber, s.noteName) }
        return fingers + plucks
    }

    /** Which strings have their finger down once the steps up to [stepIndex] were shown (-1: none). */
    fun fingersDown(steps: List<Step>, stepIndex: Int): Set<Int> =
        steps.take(stepIndex + 1).filterIsInstance<Step.PlaceFinger>().map { it.index }.toSet()
}
