package app.bardo.tutoring.lesson

import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.XpRules

/**
 * Scaffolding in the play-along list (decided by the team on 2026-12-17, "Desbloquear aos poucos"): the
 * songs open one at a time, so each new thing comes alone and the student is never overloaded. A song
 * opens when the one before it in the list ([PlayAlongCatalog.songs]) has at least one star
 * ([XpRules.ONE_STAR_PERCENT], any speed); the first is always open. "Qual acorde tocou?" opens with the
 * first star in a chord track. Only the play-along list: the chord lessons stay open (CLAUDE.md, section
 * 11), and nothing here touches the BKT.
 */
object PlayAlongUnlocks {
    /** The record of [song] in [bests]: the best of any speed for a melody. */
    fun best(bests: Map<String, Int>, song: PlayAlongSong): Int? = when (song) {
        is PlayAlongSong.Melody -> PlayAlongCatalog.melodyBest(bests, song.id)
        is PlayAlongSong.Chords -> bests[PracticeEvent.chordSongId(song.track.chords.map { it.symbol })]
    }

    private fun hasStar(bests: Map<String, Int>, song: PlayAlongSong) = (best(bests, song) ?: 0) >= XpRules.ONE_STAR_PERCENT

    /** Whether the song [id] can be played; a song not in the list is open. */
    fun isOpen(bests: Map<String, Int>, id: String): Boolean {
        val all = PlayAlongCatalog.songs
        val i = all.indexOfFirst { it.id == id }
        return i <= 0 || hasStar(bests, all[i - 1])
    }

    /** The song whose star opens [id], or null when it is open from the start. */
    fun opensAfter(id: String): PlayAlongSong? {
        val all = PlayAlongCatalog.songs
        val i = all.indexOfFirst { it.id == id }
        return if (i <= 0) null else all[i - 1]
    }

    /** "Qual acorde tocou?" opens with the first star in any chord track. */
    fun earQuizOpen(bests: Map<String, Int>): Boolean =
        PlayAlongCatalog.songs.filterIsInstance<PlayAlongSong.Chords>().any { hasStar(bests, it) }
}
