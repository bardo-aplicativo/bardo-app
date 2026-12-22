package app.bardo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lying down (wider than tall), [start] and [end] sit side by side, each scrolling on its own.
 * Standing, they are one column, [start] first. Used by the lesson screens, which open in landscape.
 * Below [TWO_PANES_MIN_WIDTH] they are one column even lying down (a computer at 400% zoom, WCAG 1.4.10, since 2026-12-22):
 * two halves of 160 dp broke the chord's name letter by letter.
 * With [centred] (since 2026-12-22, the first and last stages of the guided lesson on a computer), the two panes
 * scroll together and sit in the middle of the window, instead of at the top with the lower half empty.
 * Standing (a tablet held upright), the one column sits in the middle of the window too.
 */
@Composable
fun AdaptivePanes(
    modifier: Modifier = Modifier,
    spacing: Dp = 16.dp,
    centred: Boolean = false,
    start: @Composable ColumnScope.() -> Unit,
    end: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier) {
        if (centred && maxWidth > maxHeight && maxWidth >= TWO_PANES_MIN_WIDTH) {
            val windowHeight = maxHeight
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().heightIn(min = windowHeight), contentAlignment = Alignment.Center) {
                    Row(Modifier.fillMaxWidth().testTag(TWO_PANES_TAG), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing), content = start)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing), content = end)
                    }
                }
            }
        } else if (maxWidth > maxHeight && maxWidth >= TWO_PANES_MIN_WIDTH) {
            Row(Modifier.fillMaxSize().testTag(TWO_PANES_TAG), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    content = start,
                )
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    content = end,
                )
            }
        } else if (centred) {
            // A tablet held upright (since 2026-12-22): the one column in the middle of the window, too,
            // instead of at the top with the lower third empty (800 x 1280).
            val windowHeight = maxHeight
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            ) {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = windowHeight),
                    verticalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterVertically),
                ) {
                    start()
                    end()
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                start()
                end()
            }
        }
    }
}

private val TWO_PANES_MIN_WIDTH = 480.dp

/** Marks the side-by-side layout, for the screen tests. */
const val TWO_PANES_TAG = "two_panes"
