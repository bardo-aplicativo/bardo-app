package app.bardo.tutoring.lesson

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.tutoring.gamification.XpRules
import app.bardo.tutoring.rhythm.ChordTrack
import kotlinx.datetime.LocalDate

/**
 * Songs as lessons, on a path going down, one after the other, as in game-like learning apps (asked by
 * the team on 2026-12-18: "crie músicas como aulas, crie as sequências harmônicas"). Each song is a chord
 * progression played along, scrolling sideways, grouped in units: first minor chords, first major
 * chords, first seventh chords and first barre chords. The songs are the app's own (no one else's music):
 * usual progressions (i–iv, I–IV–V, I–V–vi–IV, the 12-bar blues…) with names made up for them.
 *
 * Same rule as every chord track in the BKT: one attempt per chord, 80% of its strums right and in time
 * (CLAUDE.md, section 5). The barre unit has no songs yet: barre chords are out of the lessons until the
 * string check is tested with a barre (CLAUDE.md, section 11).
 *
 * **Provisional:** the songs, their order and their rhythms; change only here.
 */
object SongPath {
    enum class Unit { MINOR, MAJOR, SEVENTH, BARRE }

    /** One song of the path: its unit and its track (the track id names the song). */
    class Song(val unit: Unit, val track: ChordTrack) {
        val id: String get() = track.id
    }

    private fun song(unit: Unit, id: String, bars: List<Chord>, beatsPerBar: Int = 4, strumBeats: List<Int>? = null) =
        Song(unit, ChordTrack(id, bars, beatsPerBar = beatsPerBar, strumBeats = strumBeats ?: (0 until beatsPerBar).toList()))

    val songs: List<Song> = with(ChordCatalog) {
        listOf(
            // Primeiros acordes menores: Em, Am, Dm.
            song(Unit.MINOR, "song_lua", listOf(E_MINOR, E_MINOR, A_MINOR, A_MINOR, E_MINOR, E_MINOR, A_MINOR, E_MINOR), strumBeats = listOf(0, 2)),
            song(Unit.MINOR, "song_barquinho", listOf(A_MINOR, A_MINOR, D_MINOR, D_MINOR, A_MINOR, A_MINOR, D_MINOR, A_MINOR), beatsPerBar = 3),
            song(Unit.MINOR, "song_serenata", listOf(A_MINOR, D_MINOR, E_MINOR, A_MINOR, A_MINOR, D_MINOR, E_MINOR, A_MINOR)),
            // Primeiros acordes maiores: C, G, D, A, E.
            song(Unit.MAJOR, "song_sol", listOf(G_MAJOR, G_MAJOR, C_MAJOR, C_MAJOR, G_MAJOR, G_MAJOR, C_MAJOR, G_MAJOR), strumBeats = listOf(0, 2)),
            song(Unit.MAJOR, "song_quadrilha", listOf(G_MAJOR, C_MAJOR, D_MAJOR, G_MAJOR, G_MAJOR, C_MAJOR, D_MAJOR, G_MAJOR)),
            song(Unit.MAJOR, "song_riacho", listOf(D_MAJOR, A_MAJOR, D_MAJOR, A_MAJOR, D_MAJOR, G_MAJOR, A_MAJOR, D_MAJOR), beatsPerBar = 3),
            song(Unit.MAJOR, "song_quatro", listOf(G_MAJOR, D_MAJOR, E_MINOR, C_MAJOR, G_MAJOR, D_MAJOR, E_MINOR, C_MAJOR)),
            song(Unit.MAJOR, "song_estrada", listOf(A_MAJOR, D_MAJOR, E_MAJOR, A_MAJOR, A_MAJOR, D_MAJOR, E_MAJOR, A_MAJOR)),
            // Primeiros acordes com sétima: E7, A7, D7, G7, B7.
            song(Unit.SEVENTH, "song_ninar", listOf(C_MAJOR, C_MAJOR, G_SEVEN, G_SEVEN, G_SEVEN, G_SEVEN, C_MAJOR, C_MAJOR), beatsPerBar = 3),
            song(Unit.SEVENTH, "song_valsinha", listOf(G_MAJOR, G_MAJOR, D_SEVEN, D_SEVEN, D_SEVEN, D_SEVEN, G_MAJOR, G_MAJOR), strumBeats = listOf(0, 2)),
            song(Unit.SEVENTH, "song_vaqueiro", listOf(E_MAJOR, E_MAJOR, B_SEVEN, B_SEVEN, E_MAJOR, E_MAJOR, B_SEVEN, E_MAJOR)),
            song(Unit.SEVENTH, "song_choro", listOf(C_MAJOR, A_SEVEN, D_SEVEN, G_SEVEN, C_MAJOR, A_SEVEN, D_SEVEN, G_SEVEN, C_MAJOR)),
            song(
                Unit.SEVENTH, "song_blues",
                listOf(A_SEVEN, A_SEVEN, A_SEVEN, A_SEVEN, D_SEVEN, D_SEVEN, A_SEVEN, A_SEVEN, E_SEVEN, D_SEVEN, A_SEVEN, E_SEVEN),
                strumBeats = listOf(0, 2),
            ),
        )
    }

    /** The units in the order of the path. */
    val units: List<Unit> = Unit.entries

    /** The songs of [unit], in order; none for [Unit.BARRE] yet. */
    fun of(unit: Unit): List<Song> = songs.filter { it.unit == unit }

    /** Whether [unit] is still to come (the barre chords, CLAUDE.md, section 11). */
    fun comingSoon(unit: Unit): Boolean = of(unit).isEmpty()

    fun byId(id: String): Song? = songs.firstOrNull { it.id == id }

    /** The song after [id] on the path, across units; null after the last one or for a song not on the path. */
    fun after(id: String): Song? {
        val i = songs.indexOfFirst { it.id == id }
        return if (i < 0) null else songs.getOrNull(i + 1)
    }

    /** How many songs of [unit] have at least one star in [bests] (the records of the play-along). */
    fun starred(unit: Unit, bests: Map<String, Int>): Int =
        of(unit).count { (bests[PlayAlongCatalog.trackSongId(it.track)] ?: 0) >= XpRules.ONE_STAR_PERCENT }

    /** Whether every song of [unit] has a star: the unit is done (never for a unit still to come). */
    fun unitDone(unit: Unit, bests: Map<String, Int>): Boolean = !comingSoon(unit) && starred(unit, bests) == of(unit).size

    /** What the Tom says on top of the path (2026-12-18), from how far the student is. */
    sealed interface Cheer {
        /** Nothing played yet: start with [song]. */
        data class Start(val song: Song) : Cheer

        /** [left] songs still without a star in [unit], the unit being played now. */
        data class KeepGoing(val unit: Unit, val left: Int) : Cheer

        /** Every song of the path has a star. */
        data object AllDone : Cheer
    }

    fun cheer(bests: Map<String, Int>): Cheer {
        if (songs.none { bests[PlayAlongCatalog.trackSongId(it.track)] != null }) return Cheer.Start(songs.first())
        val unit = units.firstOrNull { !comingSoon(it) && !unitDone(it, bests) } ?: return Cheer.AllDone
        return Cheer.KeepGoing(unit, of(unit).size - starred(unit, bests))
    }

    /** The first song not yet played, for "Comece aqui"; null when every song was played. */
    fun nextToStart(played: (Song) -> Boolean): Song? = songs.firstOrNull { !played(it) }

    /**
     * The first song of the path still without a star (the one to play next, on the Home card since 2026-12-18);
     * it is always open, since each song opens with a star on the one before. Null when every song has a star.
     */
    fun nextToEarn(bests: Map<String, Int>): Song? =
        songs.firstOrNull { (bests[PlayAlongCatalog.trackSongId(it.track)] ?: 0) < XpRules.ONE_STAR_PERCENT }

    /**
     * A song worth practising again (2026-12-18, spaced review as in game-like learning apps): of the songs
     * with exactly one star (between 50% and 80%), the one with the lowest record, the earliest on the path
     * on a tie. Null when no song has just one star. Never changes the BKT or what opens.
     */
    fun toReview(bests: Map<String, Int>): Song? = songs
        .mapNotNull { song -> bests[PlayAlongCatalog.trackSongId(song.track)]?.let { song to it } }
        .filter { (_, best) -> best >= XpRules.ONE_STAR_PERCENT && best < XpRules.TWO_STARS_PERCENT }
        .minByOrNull { (_, best) -> best }?.first

    /**
     * Today's challenge (2026-12-18, a daily challenge as in game-like learning apps): one song of the path
     * the student already has a star in, to play again for bonus points ([XpRules.DAILY_CHALLENGE]). It
     * changes each day, by the date, among the starred songs still short of 3 stars (all starred songs once
     * every one has 3). Null before the first star: the "Começar" button covers that. Never changes the BKT
     * or what opens.
     */
    fun dailyChallenge(bests: Map<String, Int>, today: LocalDate): Song? {
        val starred = songs.filter { (bests[PlayAlongCatalog.trackSongId(it.track)] ?: 0) >= XpRules.ONE_STAR_PERCENT }
        if (starred.isEmpty()) return null
        val open = starred.filter { (bests[PlayAlongCatalog.trackSongId(it.track)] ?: 0) < 100 }.ifEmpty { starred }
        return open[(today.toEpochDays().toLong() % open.size).toInt()]
    }

    /**
     * The chords [unit] brings in, the ones no earlier unit plays, in the order its songs first play them
     * (shown on the unit's banner since 2026-12-18). None for a unit still to come.
     */
    fun newChords(unit: Unit): List<Chord> {
        val before = units.takeWhile { it != unit }.flatMap { of(it) }.flatMap { it.track.chords }.map { it.id }.toSet()
        return of(unit).flatMap { it.track.chords }.distinctBy { it.id }.filter { it.id !in before }
    }
}
