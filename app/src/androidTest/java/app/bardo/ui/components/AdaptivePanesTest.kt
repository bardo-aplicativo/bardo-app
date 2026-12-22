package app.bardo.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.bardo.ui.theme.BardoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Lying down the lesson screens use two columns; standing, one. The areas are small on purpose:
 * the CI emulator screen is only about 320 dp wide, and a bigger box would be cut to it.
 */
@RunWith(AndroidJUnit4::class)
class AdaptivePanesTest {

    @get:Rule
    val rule = createComposeRule()

    // requiredSize: wider than the emulator screen, which would otherwise cut the box to it.
    // wrapContentSize(TopStart, unbounded): keep its left edge on screen instead of centring it.
    private fun show(width: Int, height: Int) = rule.setContent {
        BardoTheme {
            Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(width.dp, height.dp)) {
                AdaptivePanes(start = { Text("esquerda") }, end = { Text("direita") })
            }
        }
    }

    @Test
    fun lyingDownShowsTwoColumns() {
        show(width = 520, height = 240)
        rule.onNodeWithTag(TWO_PANES_TAG).assertExists()
        rule.onNodeWithText("esquerda").assertIsDisplayed()
        // The right column may sit past the emulator's edge.
        rule.onNodeWithText("direita").assertExists()
    }

    @Test
    fun narrowLyingDownShowsOneColumn() {
        // A computer at 400% zoom (WCAG 1.4.10): wider than tall, but too narrow for two columns.
        show(width = 300, height = 160)
        rule.onNodeWithTag(TWO_PANES_TAG).assertDoesNotExist()
        rule.onNodeWithText("esquerda").assertIsDisplayed()
        rule.onNodeWithText("direita").assertExists()
    }

    @Test
    fun standingShowsOneColumn() {
        show(width = 160, height = 300)
        rule.onNodeWithTag(TWO_PANES_TAG).assertDoesNotExist()
        rule.onNodeWithText("esquerda").assertIsDisplayed()
        rule.onNodeWithText("direita").assertIsDisplayed()
    }
}
