package app.bardo.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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

/** Lying down the lesson screens use two columns; standing, one. */
@RunWith(AndroidJUnit4::class)
class AdaptivePanesTest {

    @get:Rule
    val rule = createComposeRule()

    private fun show(width: Int, height: Int) = rule.setContent {
        BardoTheme {
            Box(Modifier.size(width.dp, height.dp)) {
                AdaptivePanes(start = { Text("esquerda") }, end = { Text("direita") })
            }
        }
    }

    @Test
    fun lyingDownShowsTwoColumns() {
        show(width = 700, height = 360)
        rule.onNodeWithTag(TWO_PANES_TAG).assertIsDisplayed()
        rule.onNodeWithText("esquerda").assertIsDisplayed()
        rule.onNodeWithText("direita").assertIsDisplayed()
    }

    @Test
    fun standingShowsOneColumn() {
        show(width = 360, height = 700)
        rule.onNodeWithTag(TWO_PANES_TAG).assertDoesNotExist()
        rule.onNodeWithText("esquerda").assertIsDisplayed()
        rule.onNodeWithText("direita").assertIsDisplayed()
    }
}
