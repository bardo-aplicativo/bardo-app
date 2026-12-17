package app.bardo.tutoring.lesson

import app.bardo.domain.Chord
import kotlin.random.Random

/**
 * "Qual acorde tocou?": a lesson variation asked by the team on 2026-12-17 ("as aulas precisam ter
 * variações"). The app plays a chord and the student picks it among a few charts. It trains the ear
 * without the microphone, so it is **not** an attempt of the BKT (CLAUDE.md, section 5): nothing is
 * recorded, like the melody.
 */
object EarQuiz {
    /** Rounds in one quiz. Provisional. */
    const val ROUNDS = 5

    /** Charts to choose from in each round. Provisional. */
    const val OPTIONS = 4

    /** At least this many right, out of [ROUNDS], for "Lição Concluída!": the same 80% of the rest of the app. */
    const val MIN_RIGHT = 4

    /** One round: the chord that plays and the charts shown, the right one among them. */
    data class Round(val answer: Chord, val options: List<Chord>) {
        init {
            require(answer in options) { "the answer must be one of the options" }
        }
    }

    /**
     * [ROUNDS] rounds from [pool] (the open chords of the lessons, by default), each with a different
     * chord to guess and the others drawn from the same pool.
     */
    fun rounds(pool: List<Chord> = ChordLessonCatalog.all.map { it.chord }, random: Random = Random.Default): List<Round> {
        val chords = pool.distinctBy { it.id }
        require(chords.size >= OPTIONS) { "the pool needs at least $OPTIONS chords" }
        return chords.shuffled(random).take(ROUNDS.coerceAtMost(chords.size)).map { answer ->
            val others = chords.filter { it.id != answer.id }.shuffled(random).take(OPTIONS - 1)
            Round(answer, (others + answer).shuffled(random))
        }
    }

    fun passed(right: Int, rounds: Int = ROUNDS): Boolean = right >= MIN_RIGHT * rounds / ROUNDS
}
