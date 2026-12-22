package app.bardo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val SheetShape = RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp)

/**
 * Layout of "Entrar 2" and "Criando a sua conta": dark teal background with a [header] (logo or
 * title) and a white sheet with rounded top corners stuck to the bottom of the screen.
 *
 * The whole screen scrolls and shrinks to the space above the keyboard, so the focused field is
 * never hidden behind it.
 */
private val MAX_SHEET_CONTENT_WIDTH = 440.dp

@Composable
fun AuthSheetLayout(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    headerToSheetGap: Dp = 96.dp,
    sheet: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier.fillMaxSize().background(colors.tertiary).imePadding()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight),
            // On tall phones the extra space goes above the header, as in Figma (sheet at the bottom).
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(start = 16.dp, end = 16.dp, top = 48.dp),
                contentAlignment = Alignment.Center,
            ) { header() }
            Spacer(Modifier.height(headerToSheetGap))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SheetShape)
                    .background(colors.background)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 72.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                // On a tablet or computer the sheet still spans the window, but the fields and buttons
                // stop growing, instead of stretching across it.
                Column(
                    modifier = Modifier.widthIn(max = MAX_SHEET_CONTENT_WIDTH).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = sheet,
                )
            }
        }
    }
}
