package app.bardo.ui.mastery

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.learner.bkt.MasteryBand
import app.bardo.tutoring.GetChordMasteryUseCase
import app.bardo.tutoring.MasteryLevel
import app.bardo.ui.components.MasteryBandLabel
import app.bardo.ui.theme.BardoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The band reaches the screen by name, through the ViewModel, on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class ChordMasteryTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun eachBandShowsItsName() {
        val level = mutableStateOf(MasteryLevel.NOT_MASTERED)
        rule.setContent { BardoTheme { MasteryBandLabel(level.value) } }
        rule.onNodeWithText(text(R.string.mastery_band_not_mastered)).assertIsDisplayed()

        level.value = MasteryLevel.LEARNING
        rule.onNodeWithText(text(R.string.mastery_band_learning)).assertIsDisplayed()

        level.value = MasteryLevel.MASTERED
        rule.onNodeWithText(text(R.string.mastery_band_mastered)).assertIsDisplayed()
    }

    @Test
    fun viewModelLoadsTheBandAndRefreshes() = runBlocking {
        var band = MasteryBand.LEARNING
        val vm = ChordMasteryViewModel("e_minor", GetChordMasteryUseCase { band })
        val loaded = withTimeout(5_000) { vm.state.first { !it.isLoading } }
        assertEquals(MasteryLevel.LEARNING, loaded.level)

        band = MasteryBand.MASTERED
        vm.refresh()
        val refreshed = withTimeout(5_000) { vm.state.first { it.level == MasteryLevel.MASTERED } }
        assertEquals(MasteryLevel.MASTERED, refreshed.level)
    }

    @Test
    fun viewModelHidesTheBandWhenItCannotBeRead() = runBlocking {
        val nobody = ChordMasteryViewModel("e_minor", GetChordMasteryUseCase { null })
        assertNull(withTimeout(5_000) { nobody.state.first { !it.isLoading } }.level)

        val failing = ChordMasteryViewModel("e_minor", GetChordMasteryUseCase { error("disk") })
        assertNull(withTimeout(5_000) { failing.state.first { !it.isLoading } }.level)
    }
}
