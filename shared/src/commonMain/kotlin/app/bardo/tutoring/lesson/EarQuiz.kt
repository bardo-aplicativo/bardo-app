package app.bardo.tutoring.lesson

import app.bardo.domain.Chord
import app.bardo.tutoring.gamification.XpRules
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

    /**
     * The chords to guess, from the records in [bests] (2026-12-18): first the chords of every chord song
     * (path songs, variations and chord tracks) with at least 1 star, in lesson order, so the quiz asks
     * for sounds the student already played; then the next lesson chords, until there are enough for
     * [ROUNDS] rounds of [OPTIONS] charts. Never changes the BKT.
     */
    fun familiarPool(bests: Map<String, Int>): List<Chord> {
        val starred = (PlayAlongCatalog.pathSongs + PlayAlongCatalog.variations + PlayAlongCatalog.chordTracks)
            .filter { (bests[PlayAlongCatalog.trackSongId(it)] ?: 0) >= XpRules.ONE_STAR_PERCENT }
            .flatMap { it.chords }.map { it.id }.toSet()
        val lessons = ChordLessonCatalog.all.map { it.chord }
        val familiar = lessons.filter { it.id in starred }
        val needed = maxOf(ROUNDS, OPTIONS)
        return familiar + lessons.filter { it.id !in starred }.take((needed - familiar.size).coerceAtLeast(0))
    }

    fun passed(right: Int, rounds: Int = ROUNDS): Boolean = right >= MIN_RIGHT * rounds / ROUNDS

    /** A wrong answer: the chord that played and the chart the student picked. */
    data class Mix(val played: Chord, val picked: Chord)

    /**
     * The mix-up to hear again at the end (2026-12-18): the pair of chords confused most often, in either
     * order, and the first one of the quiz on a tie. Null with no wrong answer.
     */
    fun mostConfused(mixes: List<Mix>): Mix? {
        fun key(mix: Mix) = setOf(mix.played.id, mix.picked.id)
        val counts = mixes.groupingBy { key(it) }.eachCount()
        return mixes.maxByOrNull { counts.getValue(key(it)) * (mixes.size + 1) - mixes.indexOf(it) }
    }
}
