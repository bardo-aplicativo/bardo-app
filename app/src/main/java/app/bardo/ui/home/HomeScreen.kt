package app.bardo.ui.home

import androidx.compose.material3.Icon
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.alpha
import app.bardo.tutoring.lesson.PartsProgress
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.R
import app.bardo.tutoring.lesson.LessonId

/** How long the menu takes to come in and to go away: short, so the animation stays subtle. */
private const val MENU_ENTER_MILLIS = 250
private const val MENU_EXIT_MILLIS = 200

/**
 * The Home (Figma "home", node 656:618): the teal bar with the three lines and the logo, the
 * greeting with the student's name and the lesson cards. The three lines open the menu
 * ([HomeMenu]) from the left; tapping them again, or outside the menu, closes it.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onMenuClick: () -> Unit,
    onMenuDismiss: () -> Unit,
    onMenuItem: (HomeMenuItem) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit = {},
    modifier: Modifier = Modifier,
    onLesson: (LessonId) -> Unit = {},
    onTuner: () -> Unit = {},
    onLockedModule: () -> Unit = {},
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.tertiary)) {
        HomeTopBar(menuOpen = state.menuOpen, onMenuClick = onMenuClick)
        HomeBody(state, onMenuDismiss, onMenuItem, onSignOut, onDeleteAccount, onLesson, onTuner, onLockedModule, Modifier.fillMaxWidth().weight(1f))
    }
}

/** Everything below the bar; the menu and the darkening slide over the cards. */
@Composable
private fun HomeBody(
    state: HomeUiState,
    onMenuDismiss: () -> Unit,
    onMenuItem: (HomeMenuItem) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onLesson: (LessonId) -> Unit,
    onTuner: () -> Unit,
    onLockedModule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        HomeContent(
            userName = state.userName ?: stringResource(R.string.default_user_name),
            parts = state.parts,
            onLesson = onLesson,
            onTuner = onTuner,
            onLockedModule = onLockedModule,
        )

        // Darkens the Home behind the open menu; a tap on it closes the menu.
        AnimatedVisibility(
            visible = state.menuOpen,
            enter = fadeIn(tween(MENU_ENTER_MILLIS)),
            exit = fadeOut(tween(MENU_EXIT_MILLIS)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = stringResource(R.string.home_close_menu),
                        onClick = onMenuDismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible = state.menuOpen,
            enter = slideInHorizontally(tween(MENU_ENTER_MILLIS)) { -it } + fadeIn(tween(MENU_ENTER_MILLIS)),
            exit = slideOutHorizontally(tween(MENU_EXIT_MILLIS)) { -it } + fadeOut(tween(MENU_EXIT_MILLIS)),
        ) {
            HomeMenu(signingOut = state.signingOut, onItem = onMenuItem, onSignOut = onSignOut, deleting = state.deleting, onDeleteAccount = onDeleteAccount)
        }
    }
}

@Composable
private fun HomeTopBar(menuOpen: Boolean, onMenuClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .height(80.dp)
            .padding(start = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(55.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MenuButton(open = menuOpen, onClick = onMenuClick)
        Image(
            painter = painterResource(R.drawable.img_logo_white),
            contentDescription = stringResource(R.string.logo_description),
            modifier = Modifier.size(width = 178.5.dp, height = 44.dp),
        )
    }
}

/** Figma "Menu": three lines; while the menu is open, a dark square behind them ("Menu_preenchido"). */
@Composable
private fun MenuButton(open: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        targetValue = if (open) MaterialTheme.colorScheme.tertiary else Color.Transparent,
        animationSpec = tween(MENU_ENTER_MILLIS),
        label = "menu button",
    )
    val description = stringResource(if (open) R.string.home_close_menu else R.string.home_open_menu)
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_menu),
            contentDescription = null,
            modifier = Modifier.size(width = 36.dp, height = 31.6.dp).padding(if (open) 4.dp else 0.dp),
        )
    }
}

@Composable
private fun HomeContent(
    userName: String,
    parts: PartsProgress,
    onLesson: (LessonId) -> Unit,
    onTuner: () -> Unit,
    onLockedModule: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(25.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.home_greeting, userName),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        HomeCatalog.modules.forEach { module ->
            // Módulos 2 and 3 stay grey and closed until the three stars of "Partes do violão".
            val locked = module.needsModuleOne && !parts.moduleOneDone
            DashedDivider()
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (locked) {
                        Icon(
                            painter = painterResource(R.drawable.ic_lock),
                            contentDescription = stringResource(R.string.home_module_locked_label),
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = stringResource(module.title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }
                module.lessons.forEach { listed ->
                    val card = if (listed.showsPartsProgress) listed.copy(done = parts.stars, stars = parts.stars) else listed
                    val onOpen: (() -> Unit)? = when {
                        locked -> onLockedModule
                        card.opens != null -> { { onLesson(card.opens) } }
                        card.opensTuner -> onTuner
                        else -> null
                    }
                    LessonCard(card, onOpen, greyed = locked)
                }
            }
        }
    }
}

/** Figma "Vector 14": dashed line between the modules (4 thick, dashes of 8, round ends). */
@Composable
private fun DashedDivider() {
    val color = MaterialTheme.colorScheme.inverseOnSurface
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val y = size.height / 2
        val dash = 8.dp.toPx()
        drawLine(
            color = color,
            start = Offset(size.height / 2, y),
            end = Offset(size.width - size.height / 2, y),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        )
    }
}

/**
 * Figma "Group 32": one lesson card. A card with a lesson or the tuner ([onOpen]) opens it when
 * tapped; the others are only a drawing for now.
 */
@Composable
private fun LessonCard(card: HomeLessonCard, onOpen: (() -> Unit)?, greyed: Boolean = false) {
    val openLabel = stringResource(R.string.home_open_lesson)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (greyed) Modifier.greyedOut() else Modifier)
            .height(257.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen) else Modifier),
    ) {
        LessonPhoto(card.photo)
        Column(Modifier.padding(start = 17.dp, top = 10.dp, end = 17.dp)) {
            Text(
                text = stringResource(card.level),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = stringResource(card.title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.offset(y = (-3).dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 17.dp, end = 24.dp, bottom = 23.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Stars(earned = card.stars)
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(
                    R.string.home_lesson_progress,
                    card.done,
                    card.total?.toString() ?: stringResource(R.string.home_lesson_total_unknown),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

/** The photo at the top of the card. Until the photos arrive, the pigeon's head stands in for them. */
@Composable
private fun LessonPhoto(@DrawableRes photo: Int?) {
    if (photo != null) {
        Image(
            painter = painterResource(photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(131.dp),
        )
    } else {
        Box(
            Modifier.fillMaxWidth().height(131.dp).background(MaterialTheme.colorScheme.tertiary),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.img_head_eyes_closed),
                contentDescription = null,
                modifier = Modifier.height(100.dp).width(81.dp),
            )
        }
    }
}

/** Three stars: the earned ones are filled (yellow), the others empty. */
@Composable
private fun Stars(earned: Int) {
    val description = stringResource(R.string.home_lesson_stars, earned)
    Row(
        modifier = Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(9.6.dp),
    ) {
        repeat(3) { index ->
            Image(
                painter = painterResource(if (index < earned) R.drawable.ic_star_filled else R.drawable.ic_star_outline),
                contentDescription = null,
                modifier = Modifier.size(width = 20.9.dp, height = 19.3.dp),
            )
        }
    }
}

/** Grey and faded: a card of a module that is still closed. */
private fun Modifier.greyedOut(): Modifier = drawWithCache {
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    onDrawWithContent {
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(Offset.Zero, size), paint)
            drawContent()
            canvas.restore()
        }
    }
}.alpha(0.5f)
