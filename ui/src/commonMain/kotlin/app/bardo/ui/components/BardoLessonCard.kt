package app.bardo.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The lesson card of the team's element library (Figma "Group 32", the cards of the Home): a dark
 * rounded card with a [picture] on top, a big [title], a small [subtitle] and, at the bottom, the
 * progress ([footer]). The whole card is one button for TalkBack, read as [description].
 * [compact] makes it lower, for short windows. Theme tokens only (CLAUDE.md, section 6).
 */
@Composable
fun BardoLessonCard(
    title: String,
    subtitle: String,
    description: String,
    clickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable BoxScope.() -> Unit,
    compact: Boolean = false,
    growToFit: Boolean = false,
    footer: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val cardHeight = if (compact) COMPACT_CARD_HEIGHT else CARD_HEIGHT
    Column(
        modifier
            // At least this tall, and taller when the text needs it: with [growToFit] (cards in a grid row
            // that takes the tallest card's height) a narrow phone card grows instead of cutting its
            // subtitle short with "…" ("Uma nota de cada vez, nas cordas 5, 4 e 3" on a 180 dp card,
            // 2026-12-22). Every card grows with big system text too (WCAG 1.4.4): at 160% the footer
            // ("Ainda não praticado") was cut off the bottom of the cards of the lesson paths.
            .heightIn(min = cardHeight)
            .pressScale(press)
            .focusRing(press, RoundedCornerShape(32.dp), colors.secondary)
            .clip(RoundedCornerShape(32.dp))
            .background(colors.tertiaryContainer)
            .clickable(interactionSource = press, indication = LocalIndication.current, onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = clickLabel) { onClick(); true }
            },
    ) {
        // The picture sits on the light surface, so drawings with thin dark lines read well.
        Box(Modifier.fillMaxWidth().height(if (compact) COMPACT_PICTURE_HEIGHT else PICTURE_HEIGHT).background(colors.surface), contentAlignment = Alignment.Center, content = picture)
        Column(Modifier.padding(start = 17.dp, top = 10.dp, end = 17.dp)) {
            // A long name ("Brilha, brilha, estrelinha") a step smaller, so it fits a phone card whole.
            val titleStyle = if (title.length <= LONG_TITLE) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineSmall.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize, lineHeight = MaterialTheme.typography.titleLarge.lineHeight)
            Text(title, style = titleStyle, color = colors.onTertiaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onTertiaryContainer,
                maxLines = if (growToFit) 4 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.offset(y = (-3).dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.fillMaxWidth().padding(start = 17.dp, end = 17.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = footer,
        )
    }
}

private val CARD_HEIGHT = 290.dp
private val PICTURE_HEIGHT = 131.dp

// On a short window (a phone lying down), a lower card, so more than one fits on the screen (2026-12-18).
private val COMPACT_CARD_HEIGHT = 232.dp
private val COMPACT_PICTURE_HEIGHT = 92.dp
private const val LONG_TITLE = 14
