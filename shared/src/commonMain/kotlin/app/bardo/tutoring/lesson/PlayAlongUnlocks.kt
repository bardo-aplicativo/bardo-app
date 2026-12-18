package app.bardo.tutoring.lesson

import app.bardo.tutoring.gamification.XpRules

/**
 * Scaffolding in the play-along list (decided by the team on 2026-12-17, "Desbloquear aos poucos"): the
 * songs open one at a time, so each new thing comes alone and the student is never overloaded. A song
 * opens when the one before it in the list ([PlayAlongCatalog.songs]) has at least one star
 * ([XpRules.ONE_STAR_PERCENT], any speed); the first is always open. "Qual acorde tocou?" opens with the
 * first star in a chord track. Only the play-along list: the chord lessons stay open (CLAUDE.md, section
 * 11), and nothing here touches the BKT. Since 2026-12-18 the variations of each chord open in a chain of
 * their own, from the first one, and so do the songs of the path ([SongPath], 2026-12-18), across its units.
 */
object PlayAlongUnlocks {
    /** The record of [song] in [bests]: the best of any speed for a melody. */
    fun best(bests: Map<String, Int>, song: PlayAlongSong): Int? = when (song) {
        is PlayAlongSong.Melody -> PlayAlongCatalog.melodyBest(bests, song.id)
        is PlayAlongSong.Chords -> bests[PlayAlongCatalog.trackSongId(song.track)]
    }

    private fun hasStar(bests: Map<String, Int>, song: PlayAlongSong) = (best(bests, song) ?: 0) >= XpRules.ONE_STAR_PERCENT

    /**
     * The chains of songs that open one after the other. The variations of each chord (2026-12-18) are
     * a chain of their own, the first always open: the student met the chord in its lesson.
     */
    private val chains: List<List<PlayAlongSong>>
        get() {
            val variationIds = PlayAlongCatalog.variations.map { it.id }.toSet()
            val pathIds = SongPath.songs.map { it.id }.toSet()
            val rest = PlayAlongCatalog.songs.filter { it.id !in variationIds && it.id !in pathIds }
            val path = SongPath.songs.map { PlayAlongSong.Chords(it.track) }
            val perChord = ChordLessonCatalog.all.map { lesson -> ChordVariations.forChord(lesson.chord).map { PlayAlongSong.Chords(it.track) } }
            return listOf(path, rest) + perChord
        }

    /** Whether the song [id] can be played; a song not in the list is open. */
    fun isOpen(bests: Map<String, Int>, id: String): Boolean = opensAfter(id)?.let { hasStar(bests, it) } ?: true

    /** The song whose star opens [id], or null when it is open from the start. */
    fun opensAfter(id: String): PlayAlongSong? {
        val chain = chains.firstOrNull { c -> c.any { it.id == id } } ?: return null
        val i = chain.indexOfFirst { it.id == id }
        return if (i <= 0) null else chain[i - 1]
    }

    /** "Qual acorde tocou?" opens with the first star in any chord track. */
    fun earQuizOpen(bests: Map<String, Int>): Boolean =
        PlayAlongCatalog.songs.filterIsInstance<PlayAlongSong.Chords>().any { hasStar(bests, it) }
}
