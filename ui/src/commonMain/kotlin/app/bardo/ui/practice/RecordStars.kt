package app.bardo.ui.practice

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.gamification.XpRules
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** A record on a card: its 0 to 3 stars and the best percent ("Recorde: 90%"). Unlit stars in grey (WCAG 1.4.11). */
@Composable
fun RecordStars(best: Int, modifier: Modifier = Modifier, ink: Color = MaterialTheme.colorScheme.onSurface, emptyStar: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    val stars = XpRules.starsForPercent(best)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            repeat(3) { i ->
                Image(
                    painterResource(if (i < stars) Res.drawable.ic_star_filled else Res.drawable.ic_star_outline),
                    contentDescription = null,
                    colorFilter = if (i < stars) null else ColorFilter.tint(emptyStar),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(stringResource(Res.string.reward_best, best), style = MaterialTheme.typography.labelMedium, color = ink)
    }
}
