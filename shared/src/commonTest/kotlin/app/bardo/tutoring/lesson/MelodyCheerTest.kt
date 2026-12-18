package app.bardo.tutoring.lesson

import app.bardo.tutoring.lesson.PlayAlongCatalog.ListCheer
import kotlin.test.Test
import kotlin.test.assertEquals

class MelodyCheerTest {
    private val twinkle = PlayAlongCatalog.TWINKLE
    private val ode = PlayAlongCatalog.ODE_TO_JOY

    @Test
    fun startsWithTheFirstMelody() {
        assertEquals(ListCheer.Start(twinkle), PlayAlongCatalog.melodyCheer(emptyMap()))
    }

    @Test
    fun pointsToTheFirstMelodyWithoutAStarAtAnySpeed() {
        assertEquals(ListCheer.EarnStar(twinkle), PlayAlongCatalog.melodyCheer(mapOf("melody-twinkle-60" to 30)))
        val twinkleStarred = mapOf("melody-twinkle-60" to 30, "melody-twinkle-45" to 70)
        assertEquals(ListCheer.EarnStar(ode), PlayAlongCatalog.melodyCheer(twinkleStarred))
    }

    @Test
    fun thenAsksForThreeStarsThenCelebrates() {
        val both = mapOf("melody-twinkle-45" to 100, "melody-ode_to_joy-60" to 80)
        assertEquals(ListCheer.GoForThree(ode), PlayAlongCatalog.melodyCheer(both))
        val all = mapOf("melody-twinkle-45" to 100, "melody-ode_to_joy-80" to 100)
        assertEquals(ListCheer.AllDone, PlayAlongCatalog.melodyCheer(all))
    }

    @Test
    fun chordTracksFollowTheSameSteps() {
        val tracks = PlayAlongCatalog.chordTracks
        // Locked until the song before the first track has a star.
        assertEquals(ListCheer.Locked(tracks[0]), PlayAlongCatalog.trackCheer(emptyMap()))
        val before = PlayAlongUnlocks.opensAfter(tracks[0].id)!!
        val open = mapOf(when (before) {
            is PlayAlongSong.Melody -> "melody-${before.track.id}-60"
            is PlayAlongSong.Chords -> PlayAlongCatalog.trackSongId(before.track)
        } to 100)
        assertEquals(ListCheer.Start(tracks[0]), PlayAlongCatalog.trackCheer(open))
        val first = open + (PlayAlongCatalog.trackSongId(tracks[0]) to 60)
        assertEquals(ListCheer.EarnStar(tracks[1]), PlayAlongCatalog.trackCheer(first))
    }
}
