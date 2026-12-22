package app.bardo.ui.playalong

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.SongPath
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.tutoring.rhythm.MelodyState
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/** The play-along list and the melody that plays along (decided on 2026-12-15; melodies are outside the BKT). */
@RunWith(AndroidJUnit4::class)
class PlayAlongScreensTest {

    @get:Rule(order = 0)
    val timeout: Timeout = Timeout.seconds(120)

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    @Test
    fun theListOpensAMelodyOnceThePreviousHasAStar() {
        val opened = mutableListOf<MelodyTrack>()
        // One star in "Brilha, brilha" (any speed) opens "Ode à alegria" (scaffolding, 2026-12-17).
        val bests = mapOf("melody-${PlayAlongCatalog.TWINKLE.id}-60" to 60)
        rule.setContent { BardoTheme { PlayAlongListScreen(onChordTrack = {}, onMelody = { opened += it }, onExit = {}, bests = bests) } }
        val title = text(R.string.melody_ode_to_joy)
        // The card is the first match that can be clicked: the Tom above the melodies also names it (2026-12-18).
        rule.onAllNodes(hasContentDescription(title, substring = true) and hasClickAction())[0].performScrollTo().performClick()
        assertEquals(listOf(PlayAlongCatalog.ODE_TO_JOY), opened)
    }

    @Test
    fun aLockedSongSaysWhatOpensItInsteadOfOpening() {
        val opened = mutableListOf<MelodyTrack>()
        val locked = mutableListOf<String>()
        rule.setContent {
            BardoTheme { PlayAlongListScreen(onChordTrack = {}, onMelody = { opened += it }, onExit = {}, onLocked = { locked += it }) }
        }
        rule.onAllNodesWithContentDescription(text(R.string.melody_ode_to_joy), substring = true)[0].performScrollTo().performClick()
        assertEquals(emptyList<MelodyTrack>(), opened)
        assertEquals(listOf(text(R.string.play_along_locked, text(R.string.melody_twinkle))), locked)
    }

    @Test
    fun thePathOpensItsFirstSongAndShowsTheBarreUnitComingSoon() {
        val opened = mutableListOf<ChordTrack>()
        rule.setContent { BardoTheme { PlayAlongListScreen(onChordTrack = { opened += it }, onExit = {}) } }
        rule.onNodeWithText(text(R.string.song_path_begin, text(R.string.song_lua))).performScrollTo().performClick()
        rule.onAllNodes(hasContentDescription(text(R.string.song_lua), substring = true) and hasClickAction())[0].performScrollTo().performClick()
        assertEquals(List(2) { SongPath.songs.first().track }, opened)
        rule.onNodeWithContentDescription(text(R.string.song_unit_barre), substring = true).performScrollTo().assertIsDisplayed()
    }

    private fun melody(state: MelodyState, hasMic: Boolean = true, onStart: () -> Unit = {}) {
        val track = PlayAlongCatalog.TWINKLE
        rule.setContent {
            BardoTheme {
                MelodyScreen(
                    title = text(R.string.melody_twinkle),
                    track = track,
                    state = state,
                    noteSeconds = track.noteSeconds,
                    countInSeconds = track.countInSeconds,
                    songSeconds = { null },
                    hasMic = hasMic,
                    micDenied = false,
                    onAllowMic = {},
                    onStart = onStart,
                    onStop = {},
                    onTryAgain = {},
                    onExit = {},
                )
            }
        }
    }

    @Test
    fun readySaysTheMelodyIsNotInTheBktAndStarts() {
        var started = false
        val notes = PlayAlongCatalog.TWINKLE.notes.size
        melody(MelodyState(TimedStrumState.Phase.READY, List(notes) { BeatResult.PENDING }), onStart = { started = true })
        // On a narrow phone the notes sit below the start buttons (2026-12-18).
        rule.onNodeWithText(text(R.string.melody_not_in_bkt)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.melody_lane_description, text(R.string.melody_twinkle))).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.timed_strum_start)).performScrollTo().performClick()
        assertEquals(true, started)
    }

    @Test
    fun theSummaryCountsTheNotes() {
        val notes = PlayAlongCatalog.TWINKLE.notes.size
        melody(
            MelodyState(
                TimedStrumState.Phase.FINISHED,
                List(notes) { if (it < 10) BeatResult.RIGHT else BeatResult.MISSED },
                summary = MelodyState.Summary(10, notes, correct = false),
            ),
        )
        rule.onNodeWithText(text(R.string.melody_summary, 10, notes)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.melody_summary_wrong, 80)).performScrollTo().assertIsDisplayed()
    }
}
