package app.bardo.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.R
import app.bardo.tutoring.MasteryLevel

/**
 * The name of a chord's mastery band: "Não domina", "Está aprendendo" or "Domina".
 * Never the number behind it (CLAUDE.md, section 5).
 *
 * Provisional look, with theme tokens only: the band visuals (and the states of Tom) are still
 * pending with the Identity team.
 */
@Composable
fun MasteryBandLabel(level: MasteryLevel, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
    ) {
        Text(
            text = stringResource(level.labelRes),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** The text shown for each band, from strings.xml. */
@get:StringRes
val MasteryLevel.labelRes: Int
    get() = when (this) {
        MasteryLevel.NOT_MASTERED -> R.string.mastery_band_not_mastered
        MasteryLevel.LEARNING -> R.string.mastery_band_learning
        MasteryLevel.MASTERED -> R.string.mastery_band_mastered
    }
