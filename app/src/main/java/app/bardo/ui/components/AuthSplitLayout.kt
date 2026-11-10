package app.bardo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The layout shared by "Entrar 2/3" and "Esqueci a senha 1/2/3": dark teal panel on the left, white
 * form on the right, back arrow at the top left. Widths keep the Figma proportions (459 : 458).
 *
 * The form scrolls and moves up when the keyboard opens, so the focused field stays visible even
 * with the phone sideways (where the keyboard covers about half the screen).
 */
@Composable
fun AuthSplitLayout(
    onBack: () -> Unit,
    panel: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    form: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val leftInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
    Row(modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(459f)
                .fillMaxHeight()
                .background(colors.tertiary)
                .windowInsetsPadding(leftInsets),
        ) {
            panel()
            BackArrowButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(start = 23.dp, top = 21.dp))
        }
        Box(
            Modifier
                .weight(458f)
                .fillMaxHeight()
                .background(colors.background)
                // safeDrawing includes the keyboard: the form shrinks to the space above it.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 40.dp, vertical = 24.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = form,
            )
        }
    }
}
