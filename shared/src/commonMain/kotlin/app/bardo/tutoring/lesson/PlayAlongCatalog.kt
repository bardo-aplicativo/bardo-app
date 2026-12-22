package app.bardo.tutoring.lesson

import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.XpRules

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.tutoring.rhythm.MelodyTrack.MelodyNote

/**
 * The play-along lessons that change chords, scrolling sideways (decided on 2026-12-15): one strum down
 * on every beat, two bars of each chord. Each chord of a track gets its own attempt in the BKT
 * (CLAUDE.md, section 5).
 *
 * **Provisional:** plain exercises with the chords of the lessons, until the team chooses songs;
 * change only here.
 */
object PlayAlongCatalog {
    val E_MINOR_A_MINOR = ChordTrack("em_am", with(ChordCatalog) { listOf(E_MINOR, E_MINOR, A_MINOR, A_MINOR, E_MINOR, E_MINOR, A_MINOR, E_MINOR) })
    val C_G_SEVEN = ChordTrack("c_g7", with(ChordCatalog) { listOf(C_MAJOR, C_MAJOR, G_SEVEN, G_SEVEN, C_MAJOR, C_MAJOR, G_SEVEN, C_MAJOR) })
    val G_C_D = ChordTrack("g_c_d", with(ChordCatalog) { listOf(G_MAJOR, G_MAJOR, C_MAJOR, C_MAJOR, D_MAJOR, D_MAJOR, G_MAJOR, G_MAJOR) })
    val A_D_E = ChordTrack("a_d_e", with(ChordCatalog) { listOf(A_MAJOR, A_MAJOR, D_MAJOR, D_MAJOR, E_MAJOR, E_MAJOR, A_MAJOR, A_MAJOR) })

    val chordTracks: List<ChordTrack> = listOf(E_MINOR_A_MINOR, C_G_SEVEN, G_C_D, A_D_E)

    /** The four variations of each chord lesson ([ChordVariations], since 2026-12-18), lesson by lesson. */
    val variations: List<ChordTrack> get() = ChordVariations.all.map { it.track }

    /** The variations of Mi menor, the first chord: the ones asked for first (2026-12-18). */
    val eMinorVariations: List<ChordTrack> get() = ChordVariations.forChord(ChordCatalog.E_MINOR).map { it.track }

    /** The songs of the path, unit by unit ([SongPath], since 2026-12-18). */
    val pathSongs: List<ChordTrack> get() = SongPath.songs.map { it.track }

    fun chordTrack(id: String): ChordTrack? =
        chordTracks.firstOrNull { it.id == id } ?: ChordVariations.byTrackId(id)?.track ?: SongPath.byId(id)?.track

    /** Whether [track] is one of the variations of a lesson, named by itself and not by its chords. */
    fun isVariation(track: ChordTrack): Boolean = ChordVariations.byTrackId(track.id) != null

    /**
     * The record key of a chord track: its chords ("chords-Em-Am"), or, for a variation, its own id, so
     * the Mi menor variations do not share one record ("variation-em_long").
     */
    fun trackSongId(track: ChordTrack): String =
        when {
            isVariation(track) -> "variation-${track.id}"
            SongPath.byId(track.id) != null -> "path-${track.id}"
            else -> PracticeEvent.chordSongId(track.chords.map { it.symbol })
        }

    // The notes of the melodies, in the first position (frets 0 to 3), on the 5th, 4th and 3rd strings.
    private val C3 = StringTarget.Play(GuitarString.FIFTH, 3, 3)
    private val D3 = StringTarget.Play(GuitarString.FOURTH, 0, null)
    private val E3 = StringTarget.Play(GuitarString.FOURTH, 2, 2)
    private val F3 = StringTarget.Play(GuitarString.FOURTH, 3, 3)
    private val G3 = StringTarget.Play(GuitarString.THIRD, 0, null)
    private val A3 = StringTarget.Play(GuitarString.THIRD, 2, 2)

    /** Each note with how many beats it lasts. */
    private fun notes(vararg n: Pair<StringTarget.Play, Int>) = n.map { (t, beats) -> MelodyNote(t, beats.toDouble()) }
    private infix fun StringTarget.Play.x(beats: Int) = this to beats

    /**
     * Melodies that play along (decided on 2026-12-15): one note at a time, evaluated but **outside the
     * BKT**. Both are in the public domain. **Provisional:** until the team chooses songs; change only here.
     */
    val ODE_TO_JOY = MelodyTrack(
        "ode_to_joy",
        notes(
            E3 x 1, E3 x 1, F3 x 1, G3 x 1, G3 x 1, F3 x 1, E3 x 1, D3 x 1,
            C3 x 1, C3 x 1, D3 x 1, E3 x 1, E3 x 1, D3 x 1, D3 x 2,
            E3 x 1, E3 x 1, F3 x 1, G3 x 1, G3 x 1, F3 x 1, E3 x 1, D3 x 1,
            C3 x 1, C3 x 1, D3 x 1, E3 x 1, D3 x 1, C3 x 1, C3 x 2,
        ),
    )
    val TWINKLE = MelodyTrack(
        "twinkle",
        notes(
            C3 x 1, C3 x 1, G3 x 1, G3 x 1, A3 x 1, A3 x 1, G3 x 2,
            F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 1, D3 x 1, C3 x 2,
            G3 x 1, G3 x 1, F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 2,
            G3 x 1, G3 x 1, F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 2,
            C3 x 1, C3 x 1, G3 x 1, G3 x 1, A3 x 1, A3 x 1, G3 x 2,
            F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 1, D3 x 1, C3 x 2,
        ),
    )

    val melodies: List<MelodyTrack> = listOf(TWINKLE, ODE_TO_JOY)

    /** The best score of the melody [melodyId] at any speed, from [bests] (record key "melody-<id>-<tempo>"). */
    fun melodyBest(bests: Map<String, Int>, melodyId: String): Int? =
        bests.filterKeys { it.startsWith("melody-$melodyId-") }.values.maxOrNull()

    /**
     * What the Tom says above a list of songs (2026-12-18, the melodies and the chord-changing tracks):
     * the next song to work on, and how.
     */
    sealed interface ListCheer<out T> {
        /** Nothing in the list played yet: start with [item]. */
        data class Start<T>(val item: T) : ListCheer<T>

        /** [item] is the first song still without a star. */
        data class EarnStar<T>(val item: T) : ListCheer<T>

        /** Every song has a star; [item] is the first still short of 3. */
        data class GoForThree<T>(val item: T) : ListCheer<T>

        /** The song to work on, [item], is still locked (scaffolding, [PlayAlongUnlocks]). */
        data class Locked<T>(val item: T) : ListCheer<T>

        /** Every song has 3 stars. */
        data object AllDone : ListCheer<Nothing>
    }

    /**
     * The cheer for [items], in list order, with the record of each from [best] (null: never played);
     * [Locked] when the song to start or to star is not open yet ([isOpen]).
     */
    fun <T> cheerFor(items: List<T>, best: (T) -> Int?, isOpen: (T) -> Boolean = { true }): ListCheer<T> {
        items.firstOrNull { (best(it) ?: 0) < XpRules.ONE_STAR_PERCENT }?.takeUnless(isOpen)?.let { return ListCheer.Locked(it) }
        if (items.none { best(it) != null }) return ListCheer.Start(items.first())
        items.firstOrNull { (best(it) ?: 0) < XpRules.ONE_STAR_PERCENT }?.let { return ListCheer.EarnStar(it) }
        items.firstOrNull { (best(it) ?: 0) < 100 }?.let { return ListCheer.GoForThree(it) }
        return ListCheer.AllDone
    }

    /** The Tom's line above the melodies, from the records in [bests] (any speed). Never changes what opens. */
    fun melodyCheer(bests: Map<String, Int>): ListCheer<MelodyTrack> = cheerFor(melodies, { melodyBest(bests, it.id) }, { PlayAlongUnlocks.isOpen(bests, it.id) })

    /** The Tom's line above the chord-changing tracks, from the records in [bests]. Never changes what opens. */
    fun trackCheer(bests: Map<String, Int>): ListCheer<ChordTrack> = cheerFor(chordTracks, { bests[trackSongId(it)] }, { PlayAlongUnlocks.isOpen(bests, it.id) })

    /** Every song of the play-along list, melodies, songs of the path and chord tracks (the total on the Home card). */
    val songCount: Int get() = melodies.size + pathSongs.size + chordTracks.size

    /**
     * How many songs have at least one star in [bests] ([XpRules.ONE_STAR_PERCENT], any speed): the
     * number on the Home card "Músicas infantis" (since 2026-12-17). Not the BKT.
     */
    fun songsWithAStar(bests: Map<String, Int>): Int =
        melodies.count { (melodyBest(bests, it.id) ?: 0) >= XpRules.ONE_STAR_PERCENT } +
            (pathSongs + chordTracks).count { (bests[trackSongId(it)] ?: 0) >= XpRules.ONE_STAR_PERCENT }

    /**
     * How many of [list] have at least one star in [bests] (any speed for a melody): the "1/3" on the
     * section shortcuts of the list (since 2026-12-18). Not the BKT.
     */
    fun starredOf(list: List<PlayAlongSong>, bests: Map<String, Int>): Int =
        list.count { (PlayAlongUnlocks.best(bests, it) ?: 0) >= XpRules.ONE_STAR_PERCENT }

    /** Every song: the melodies, the songs of the path, the variations of each chord, then the chord tracks. */
    val songs: List<PlayAlongSong>
        get() = melodies.map { PlayAlongSong.Melody(it) } + (pathSongs + variations + chordTracks).map { PlayAlongSong.Chords(it) }

    /**
     * The song after [id] in the list, for "Próxima música" at the end of a pass (since 2026-12-17:
     * the student plays on without going back to the list); null after the last one.
     */
    fun songAfter(id: String): PlayAlongSong? {
        // On the path, the next song of the path (and nothing after the last one).
        if (SongPath.byId(id) != null) return SongPath.after(id)?.let { PlayAlongSong.Chords(it.track) }
        val all = songs.filter { SongPath.byId(it.id) == null }
        val i = all.indexOfFirst { it.id == id }
        return if (i < 0) null else all.getOrNull(i + 1)
    }

    fun melody(id: String): MelodyTrack? = melodies.firstOrNull { it.id == id }
}
