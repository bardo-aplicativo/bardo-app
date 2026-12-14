package app.bardo.ui.sound

import app.bardo.domain.Chord
import app.bardo.domain.GuitarString
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.tutoring.rhythm.TrackPlayer

/**
 * How a chord should sound, from recordings of a real guitar ([LessonSound], revised in 2026-12-14):
 * the whole chord strummed down, each string plucked, and the play-along track of "Tocar junto"
 * ([TrackPlayer]). The notes come from the chord itself, never copied.
 *
 * Only for moments with the microphone closed, except the light part of the track that the
 * Tutoring plays in the evaluated round ([PlayAlong.track]).
 *
 * @param notesHz the note of each string that sounds, by string number (1 to 6).
 */
class ChordSounds(private val notesHz: Map<Int, Double>) : TrackPlayer {
    private var strumClip: SoundClip? = null
    private val notes: Map<Int, LessonSound> = notesHz.mapNotNull { (string, hz) -> LessonSound.guitarNote(hz)?.let { string to it } }.toMap()

    /** Starts reading the sounds now, and lets sound play (call it inside a tap: the browser asks for one). */
    fun prepare() {
        unlockSound()
        SoundLibrary.load(notes.values + TRACK_SOUNDS) { strumClip() }
    }

    /** The whole chord, strummed down. */
    fun strum() {
        strumClip()?.play(CHORD_VOLUME)
    }

    /** The string [stringNumber] (1 to 6), as the chord has it. Nothing for a string the chord does not play. */
    fun pluck(stringNumber: Int) {
        notes[stringNumber]?.let { SoundLibrary.play(it) }
    }

    override fun play(sound: PlayAlong.TrackSound) = when (sound) {
        PlayAlong.TrackSound.CHORD -> strum()
        PlayAlong.TrackSound.KICK -> SoundLibrary.play(LessonSound.KICK, GROOVE_VOLUME)
        PlayAlong.TrackSound.SNARE -> SoundLibrary.play(LessonSound.SNARE, GROOVE_VOLUME)
        PlayAlong.TrackSound.SHAKER -> SoundLibrary.play(LessonSound.SHAKER, GROOVE_VOLUME)
        PlayAlong.TrackSound.COUNT -> SoundLibrary.play(LessonSound.COUNT, GROOVE_VOLUME)
    }

    private fun strumClip(): SoundClip? {
        strumClip?.let { return it }
        val recorded = strumOrder().map { SoundLibrary.samples(notes.getValue(it)) ?: return null }
        val rate = recorded.first().sampleRate
        return loadSoundClip(mixStrum(recorded.map { it.samples }, rate), rate).also { strumClip = it }
    }

    /** From the lowest string to the highest: a strum down. */
    private fun strumOrder(): List<Int> = notes.keys.sortedDescending()

    companion object {
        /** Between one string and the next in a strum down, as a hand going over them. */
        const val STRUM_SPREAD_SECONDS = 0.018

        /** The loudest point of a strum, out of 1. */
        const val STRUM_PEAK = 0.85f

        /** The chord over the groove. */
        const val CHORD_VOLUME = 1f
        const val GROOVE_VOLUME = 0.8f

        private val TRACK_SOUNDS = listOf(LessonSound.KICK, LessonSound.SNARE, LessonSound.SHAKER, LessonSound.COUNT)

        fun of(chord: Chord) = ChordSounds(chord.playOrder.associate { it.string.number to it.expectedFrequencyHz })

        /** The chord as the practice shows it (only the strings that sound are in the list). */
        fun of(strings: List<PracticeStringState>) = ChordSounds(
            strings.associate { s -> s.stringNumber to GuitarString.entries.first { it.number == s.stringNumber }.frequencyAt(s.fret) },
        )

        /** [notes] (lowest string first) strummed down: each a little after the one before, scaled to [STRUM_PEAK]. */
        fun mixStrum(notes: List<FloatArray>, sampleRate: Int): FloatArray {
            val step = (STRUM_SPREAD_SECONDS * sampleRate).toInt()
            val out = FloatArray(notes.maxOf { it.size } + step * (notes.size - 1))
            notes.forEachIndexed { i, note -> note.forEachIndexed { k, v -> out[i * step + k] += v } }
            val loudest = out.maxOf { kotlin.math.abs(it) }
            if (loudest > 0f) for (k in out.indices) out[k] *= STRUM_PEAK / loudest
            return out
        }
    }
}
