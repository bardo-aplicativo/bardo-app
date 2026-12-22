package app.bardo.ui.parts

import org.jetbrains.compose.resources.DrawableResource

import org.jetbrains.compose.resources.StringResource

import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.PartsProgress
import app.bardo.tutoring.lesson.PartsTutorial
import app.bardo.ui.theme.SmallButtonStyle

/** How far the two buttons hang below the bottom of each card (Figma). */
private val ButtonsOverhang = 15.dp

/**
 * "Partes do violão" (Figma 837:520 upright, 849:1549 lying down): the three tutorials, in order.
 * A tutorial opens when the one above has its star; "Exercícios" exists only for the first one.
 * The card photos are not in the app yet: the pigeon's head stands in for them, as on the Home.
 */
@Composable
fun PartsModuleScreen(
    progress: PartsProgress,
    onBack: () -> Unit,
    onWatch: (PartsTutorial) -> Unit,
    onExercises: (PartsTutorial) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.tertiary)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val lyingDown = maxWidth > maxHeight
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PartsHeader(subtitle = stringResource(Res.string.parts_module_subtitle), onBack = onBack, modifier = Modifier.padding(horizontal = 8.dp))
            Spacer(Modifier.height(24.dp))
            if (lyingDown) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    PartsTutorial.entries.forEach { TutorialCard(it, progress, onWatch, onExercises, width = 340.dp) }
                }
            } else {
                Column(
                    Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp + ButtonsOverhang),
                ) {
                    PartsTutorial.entries.forEach { TutorialCard(it, progress, onWatch, onExercises, width = null) }
                }
            }
            Spacer(Modifier.height(ButtonsOverhang + 16.dp))
        }
    }
}

internal fun PartsTutorial.titleRes(): StringResource = when (this) {
    PartsTutorial.BODY -> Res.string.parts_tutorial_body_title
    PartsTutorial.HEAD_AND_NECK -> Res.string.parts_tutorial_neck_title
    PartsTutorial.SUPPORT -> Res.string.parts_tutorial_support_title
}

/** The photo at the top of each card (delivered by the team on 2026-12-05). */
private fun PartsTutorial.photoRes(): DrawableResource = when (this) {
    PartsTutorial.BODY -> Res.drawable.img_tutorial_body
    PartsTutorial.HEAD_AND_NECK -> Res.drawable.img_tutorial_neck
    PartsTutorial.SUPPORT -> Res.drawable.img_tutorial_support
}

private fun PartsTutorial.descriptionRes(): StringResource = when (this) {
    PartsTutorial.BODY -> Res.string.parts_tutorial_body_description
    PartsTutorial.HEAD_AND_NECK -> Res.string.parts_tutorial_neck_description
    PartsTutorial.SUPPORT -> Res.string.parts_tutorial_support_description
}

private val MAX_CARD_WIDTH = 460.dp

/** Figma "Group": one tutorial card, with "Assistir" and "Exercícios" hanging from its bottom. */
@Composable
private fun TutorialCard(
    tutorial: PartsTutorial,
    progress: PartsProgress,
    onWatch: (PartsTutorial) -> Unit,
    onExercises: (PartsTutorial) -> Unit,
    width: Dp?,
) {
    val unlocked = progress.isUnlocked(tutorial)
    val starred = progress.hasStar(tutorial)
    val colors = MaterialTheme.colorScheme
    // Standing up on a tablet or foldable the card stops at 460 dp, so the photo does not stretch across the screen.
    val sizeModifier = if (width != null) Modifier.width(width) else Modifier.widthIn(max = MAX_CARD_WIDTH).fillMaxWidth()
    Box(sizeModifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 254.dp)
                .clip(RoundedCornerShape(31.dp))
                .background(colors.tertiaryContainer)
                .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.parts_watch)) { onWatch(tutorial) }
                .alpha(if (unlocked) 1f else 0.55f),
        ) {
            Box(Modifier.fillMaxWidth().height(131.dp), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(tutorial.photoRes()),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (!unlocked) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_lock),
                        contentDescription = stringResource(Res.string.parts_tutorial_locked_label),
                        tint = colors.onPrimary,
                        modifier = Modifier.align(Alignment.TopEnd).padding(14.dp).size(28.dp),
                    )
                }
            }
            Column(Modifier.padding(start = 17.dp, end = 17.dp, top = 10.dp, bottom = 26.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(tutorial.titleRes()),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    if (starred) {
                        val done = stringResource(Res.string.parts_tutorial_done)
                        Image(
                            painter = painterResource(Res.drawable.ic_star_filled),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(width = 20.9.dp, height = 19.3.dp)
                                .semantics { contentDescription = done },
                        )
                    }
                    Text(
                        text = stringResource(Res.string.parts_tutorial_number, tutorial.number, PartsTutorial.entries.size),
                        style = SmallButtonStyle,
                        color = colors.onTertiaryContainer,
                    )
                }
                Text(
                    text = stringResource(tutorial.descriptionRes()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onTertiaryContainer,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .offset(y = ButtonsOverhang)
                .padding(horizontal = 16.dp)
                .alpha(if (unlocked) 1f else 0.55f),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            SmallPillButton(
                text = stringResource(Res.string.parts_watch),
                container = colors.primary,
                content = colors.onPrimary,
                icon = Res.drawable.ic_play,
                onClick = { onWatch(tutorial) },
                modifier = Modifier.weight(1f, fill = false).widthIn(max = 160.dp).fillMaxWidth(),
                width = null,
            )
            SmallPillButton(
                text = stringResource(Res.string.parts_exercises),
                container = colors.secondary,
                content = colors.onSecondary,
                onClick = { onExercises(tutorial) },
                modifier = Modifier.weight(1f, fill = false).widthIn(max = 160.dp).fillMaxWidth(),
                width = null,
            )
        }
    }
}
