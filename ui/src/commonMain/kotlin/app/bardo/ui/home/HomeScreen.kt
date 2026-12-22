package app.bardo.ui.home

import androidx.compose.foundation.LocalIndication
import app.bardo.ui.components.windowWidth
import app.bardo.ui.components.greyedOut

import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.SongPath
import app.bardo.ui.playalong.pathSongTitle
import androidx.compose.foundation.layout.widthIn
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.focusRing
import androidx.compose.ui.text.style.TextOverflow
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.domain.Chord
import app.bardo.ui.chords.ChordBox
import org.jetbrains.compose.resources.DrawableResource

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.alpha
import app.bardo.tutoring.gamification.RewardUseCase
import app.bardo.tutoring.lesson.PartsProgress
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
import app.bardo.ui.components.rememberFormattedString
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
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.LessonId
import app.bardo.tutoring.lesson.ChordFamily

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
    onChords: (ChordFamily) -> Unit = {},
    onPlayAlong: () -> Unit = {},
    onTuner: () -> Unit = {},
    onLockedModule: () -> Unit = {},
    onSong: (String) -> Unit = { onPlayAlong() },
) {
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.tertiary)) {
        // A window narrower than 480 dp (400% zoom on a computer, WCAG 1.4.10, 2026-12-22) keeps the standing layout even
        // when it is wider than tall: the side rail left about 200 dp and the greeting wrapped letter by letter.
        if (maxWidth > maxHeight && maxWidth >= SIDEWAYS_MIN_WIDTH) {
            // Lying down (Figma "home", node 824:2591): the bar becomes a column on the left and the
            // modules follow one another sideways; a swipe to the left shows the next ones.
            // On a tall window (a tablet lying down, a computer) the modules go down instead, the
            // cards wrapping in rows (2026-12-18): a mouse can't swipe sideways.
            val grid = maxHeight >= GRID_MIN_HEIGHT
            Row(Modifier.fillMaxSize()) {
                HomeRail(menuOpen = state.menuOpen, onMenuClick = onMenuClick)
                HomeBody(
                    state, onMenuDismiss, onMenuItem, onSignOut, onDeleteAccount, onLesson, onChords, onPlayAlong, onTuner, onLockedModule, onSong,
                    lyingDown = true,
                    grid = grid,
                    modifier = Modifier.fillMaxHeight().weight(1f),
                )
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                HomeTopBar(menuOpen = state.menuOpen, onMenuClick = onMenuClick)
                HomeBody(
                    state, onMenuDismiss, onMenuItem, onSignOut, onDeleteAccount, onLesson, onChords, onPlayAlong, onTuner, onLockedModule, onSong,
                    lyingDown = false,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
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
    onChords: (ChordFamily) -> Unit,
    onPlayAlong: () -> Unit,
    onTuner: () -> Unit,
    onLockedModule: () -> Unit,
    onSong: (String) -> Unit,
    lyingDown: Boolean,
    modifier: Modifier = Modifier,
    grid: Boolean = false,
) {
    Box(modifier) {
        val userName = state.userName ?: stringResource(Res.string.default_user_name)
        val nextUp = nextUp(state)
        if (lyingDown) {
            HomeContentLyingDown(userName, state.parts, state.practice, { withProgress(it, state) }, onLesson, onChords, onPlayAlong, onTuner, onLockedModule, onSong, nextUp, grid)
        } else {
            HomeContent(
                userName = userName,
                parts = state.parts,
                practice = state.practice,
                cards = { withProgress(it, state) },
                onLesson = onLesson,
                onChords = onChords,
                onPlayAlong = onPlayAlong,
                onTuner = onTuner,
                onLockedModule = onLockedModule,
                onSong = onSong,
                nextUp = nextUp,
            )
        }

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
                        onClickLabel = stringResource(Res.string.home_close_menu),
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
            painter = painterResource(Res.drawable.img_logo_white),
            contentDescription = stringResource(Res.string.logo_description),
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
    val description = stringResource(if (open) Res.string.home_close_menu else Res.string.home_open_menu)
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
            painter = painterResource(Res.drawable.ic_menu),
            contentDescription = null,
            modifier = Modifier.size(width = 36.dp, height = 31.6.dp).padding(if (open) 4.dp else 0.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeContent(
    userName: String,
    parts: PartsProgress,
    practice: RewardUseCase.Summary?,
    cards: (HomeLessonCard) -> HomeLessonCard,
    onLesson: (LessonId) -> Unit,
    onChords: (ChordFamily) -> Unit,
    onPlayAlong: () -> Unit,
    onTuner: () -> Unit,
    onLockedModule: () -> Unit,
    onSong: (String) -> Unit,
    nextUp: NextUp? = null,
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
                text = stringResource(Res.string.home_greeting, userName),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(Res.string.home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        practice?.let { PracticeStatsBar(it, Modifier.align(Alignment.CenterHorizontally), onChallenge = challengeAction(it, onSong, onPlayAlong)) }
        nextUp?.let { NextUpButton(it, onSong, Modifier.widthIn(max = 420.dp).align(Alignment.CenterHorizontally)) }
        HomeCatalog.modules.forEach { module ->
            // Módulos 2 and 3 stay grey and closed until the three stars of "Partes do violão".
            val locked = module.needsModuleOne && !parts.moduleOneDone
            DashedDivider()
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                ModuleTitle(module, locked)
                // A tablet standing up: two cards per row, so the photos don't stretch across the whole screen (2026-12-18).
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val gap = 20.dp
                    val columns = if (maxWidth >= TWO_COLUMNS_MIN_WIDTH) 2 else 1
                    val width = (maxWidth - gap * (columns - 1)) / columns
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                        module.lessons.forEach { listed ->
                            val card = cards(listed)
                            LessonCard(card, cardAction(card, locked, onLesson, onChords, onPlayAlong, onTuner, onLockedModule), greyed = locked, modifier = Modifier.width(width))
                        }
                    }
                }
            }
        }
    }
}

/** A module's title, with a padlock while the module is closed. */
@Composable
private fun ModuleTitle(module: HomeModule, locked: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (locked) {
            Icon(
                painter = painterResource(Res.drawable.ic_lock),
                contentDescription = stringResource(Res.string.home_module_locked_label),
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
}

/**
 * The card as the student sees it: "Partes do violão" shows their own stars; since 2026-12-17 the chord
 * cards count the chords at "Domina" and "Músicas infantis" the songs with a star (3 stars: all of them).
 */
private fun withProgress(card: HomeLessonCard, state: HomeUiState): HomeLessonCard {
    val parts = state.parts
    val chords = card.chords
    return when {
        card.showsPartsProgress -> card.copy(done = parts.stars, stars = parts.stars)
        chords != null -> countedCard(card, state.chordsMastered[chords] ?: 0, ChordLessonCatalog.of(chords).size)
        card.opensPlayAlong -> countedCard(card, state.songsWithAStar ?: 0, PlayAlongCatalog.songCount).copy(nextSongId = state.nextPathSong)
        else -> card
    }
}

private fun countedCard(card: HomeLessonCard, done: Int, total: Int) =
    card.copy(done = done, total = total, stars = if (total == 0) 0 else 3 * done / total)

/**
 * The one big "keep going" button of game-like learning apps (2026-12-18): the next song of the path
 * still without a star ([SongPath.nextToEarn]), once Módulo 2 is open. [begun] says "Continuar"
 * after the first star, "Começar" before it.
 */
data class NextUp(val songId: String, val begun: Boolean)

private fun nextUp(state: HomeUiState): NextUp? =
    state.nextPathSong?.takeIf { state.parts.moduleOneDone }?.let { NextUp(it, (state.songsWithAStar ?: 0) > 0) }

@Composable
private fun NextUpButton(next: NextUp, onSong: (String) -> Unit, modifier: Modifier = Modifier) {
    val song = SongPath.byId(next.songId) ?: return
    val title = pathSongTitle(song.track) ?: return
    BardoPrimaryButton(
        text = stringResource(if (next.begun) Res.string.song_path_continue else Res.string.song_path_begin, title),
        onClick = { onSong(next.songId) },
        modifier = modifier,
    )
}

/** "Tocar" on the daily challenge opens the challenge song itself; the list if there is none. */
private fun challengeAction(summary: RewardUseCase.Summary, onSong: (String) -> Unit, onPlayAlong: () -> Unit): () -> Unit =
    summary.challengeSongId?.let { id -> { onSong(id) } } ?: onPlayAlong

/** What a tap on the card does; null when the card is only a drawing. */
private fun cardAction(
    card: HomeLessonCard,
    locked: Boolean,
    onLesson: (LessonId) -> Unit,
    onChords: (ChordFamily) -> Unit,
    onPlayAlong: () -> Unit,
    onTuner: () -> Unit,
    onLockedModule: () -> Unit,
): (() -> Unit)? = when {
    locked -> onLockedModule
    card.opens != null -> { { onLesson(card.opens) } }
    card.chords != null -> { { onChords(card.chords) } }
    card.opensPlayAlong -> onPlayAlong
    card.opensTuner -> onTuner
    else -> null
}

/** Figma "Frame 74": lying down, the bar is a column on the left with the menu on top and the symbol below. */
@Composable
private fun HomeRail(menuOpen: Boolean, onMenuClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.primary)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(114.dp)
            .padding(top = 34.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MenuButton(open = menuOpen, onClick = onMenuClick)
        Spacer(Modifier.weight(1f))
        Icon(
            painter = painterResource(Res.drawable.ic_faq),
            contentDescription = stringResource(Res.string.logo_description),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(width = 61.dp, height = 53.dp),
        )
    }
}

/**
 * Lying down (Figma 824:2591): the greeting on one line, then the modules side by side, each with its
 * title over its cards and a dashed line between modules. Swiping left shows the next ones.
 */
@Composable
private fun HomeContentLyingDown(
    userName: String,
    parts: PartsProgress,
    practice: RewardUseCase.Summary?,
    cards: (HomeLessonCard) -> HomeLessonCard,
    onLesson: (LessonId) -> Unit,
    onChords: (ChordFamily) -> Unit,
    onPlayAlong: () -> Unit,
    onTuner: () -> Unit,
    onLockedModule: () -> Unit,
    onSong: (String) -> Unit,
    nextUp: NextUp? = null,
    grid: Boolean = false,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    // On a very wide screen (1920 dp and up), the grid sits in the middle, not stuck to the left with the rest empty (2026-12-22).
    val side = if (grid) ((maxWidth - GRID_MAX_WIDTH) / 2).coerceAtLeast(0.dp) else 0.dp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
            .padding(start = side, end = side, top = 17.dp, bottom = 16.dp),
    ) {
        val nextInGreeting = grid && nextUp != null && windowWidth() in NEXT_UP_IN_GREETING_MIN_WIDTH..<NEXT_UP_BESIDE_MIN_WIDTH
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 40.dp, end = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.home_greeting, userName),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onTertiary,
            )
            Text(
                text = stringResource(Res.string.home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier.weight(1f),
            )
            // A tablet lying down too narrow for "Começar" beside the stats card (1024 × 600, 2026-12-22): the button
            // sits on the greeting line, instead of a line of its own that pushed the modules below the screen.
            if (nextInGreeting) NextUpButton(nextUp!!, onSong, Modifier.width(320.dp))
        }
        // Beside the stats card only where it leaves the card wide (2026-12-22): on a 1024 dp tablet lying down the card
        // got about 500 dp, the achievements took five rows and the modules started below a 600 dp high screen.
        if (grid && practice != null && nextUp != null && windowWidth() >= NEXT_UP_BESIDE_MIN_WIDTH) {
            // A computer or tablet lying down: the big "Começar" sits beside the stats card, in the empty space on its right (2026-12-18).
            Spacer(Modifier.height(16.dp))
            Row(Modifier.padding(start = 40.dp, end = 24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                // Wider here, so the achievements take fewer rows and the modules show sooner on a low computer screen (2026-12-19).
                PracticeStatsBar(practice, Modifier.weight(1f, fill = false), onChallenge = challengeAction(practice, onSong, onPlayAlong), maxCardWidth = 960.dp, wrapBadges = true)
                NextUpButton(nextUp, onSong, Modifier.width(320.dp))
            }
        } else if (grid) {
            // "Começar" first, as on a phone lying down, so it shows without scrolling; then the stats card, as wide as it may get.
            nextUp?.takeIf { !nextInGreeting }?.let {
                Spacer(Modifier.height(16.dp))
                NextUpButton(it, onSong, Modifier.padding(start = 40.dp).widthIn(max = 420.dp))
            }
            practice?.let {
                Spacer(Modifier.height(16.dp))
                PracticeStatsBar(it, Modifier.padding(start = 40.dp, end = 24.dp), onChallenge = challengeAction(it, onSong, onPlayAlong), maxCardWidth = 960.dp, wrapBadges = true)
            }
        }
        Spacer(Modifier.height(if (grid) 33.dp else 20.dp))
        if (grid) {
            ModulesInRows(parts, cards, onLesson, onChords, onPlayAlong, onTuner, onLockedModule)
            return@Column
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(start = 40.dp, end = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // A phone lying down is too low for the stats card above the modules (it filled the whole
            // screen): the card and "Começar" open the sideways row, and the modules follow beside them.
            if (practice != null || nextUp != null) {
                Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // "Começar" first: the stats card is taller than a phone lying down, and the
                    // next step should show without scrolling (since 2026-12-18).
                    nextUp?.let { NextUpButton(it, onSong) }
                    practice?.let { PracticeStatsBar(it, onChallenge = challengeAction(it, onSong, onPlayAlong)) }
                }
                VerticalDashedDivider(Modifier.padding(top = 49.dp).height(257.dp))
            }
            HomeCatalog.modules.forEachIndexed { index, module ->
                // Módulos 2 and 3 stay grey and closed until the three stars of "Partes do violão".
                val locked = module.needsModuleOne && !parts.moduleOneDone
                if (index > 0) VerticalDashedDivider(Modifier.padding(top = 49.dp).height(257.dp))
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    ModuleTitle(module, locked)
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        module.lessons.forEach { listed ->
                            val card = cards(listed)
                            LessonCard(
                                card,
                                cardAction(card, locked, onLesson, onChords, onPlayAlong, onTuner, onLockedModule),
                                greyed = locked,
                                modifier = Modifier.width(380.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** From this width, standing up (a tablet), the module cards go two per row. */
// The width inside the screen's padding: a 600 dp foldable standing up has 568 dp, and its single photos
// were stretched across the screen (2026-12-22).
private val TWO_COLUMNS_MIN_WIDTH = 540.dp

/** Three module cards of 380 dp and their two gaps of 20 dp. */
private val MODULE_ROWS_MAX_WIDTH = 1180.dp

/** The grid with its side paddings (40 + 1180 + 24 dp): wider windows centre it. */
private val GRID_MAX_WIDTH = 1244.dp

/** Window width from which "Começar" sits beside the stats card in the Home grid (1180 - 1024 tablet, 1280 computer). */
private val NEXT_UP_BESIDE_MIN_WIDTH = 1180.dp

/** Window width from which "Começar" fits on the greeting line in the Home grid, below [NEXT_UP_BESIDE_MIN_WIDTH]. */
private val NEXT_UP_IN_GREETING_MIN_WIDTH = 1000.dp

/** The narrowest module card in [ModulesInRows]: room for three chord charts. */
private val MIN_MODULE_CARD_WIDTH = 266.dp

/** Below this window height, lying down keeps the Figma's sideways modules (a phone lying down). */
/** Below this width the Home keeps the standing layout, even when the window is wider than tall. */
private val SIDEWAYS_MIN_WIDTH = 480.dp
private val GRID_MIN_HEIGHT = 600.dp

/**
 * The modules one under the other, each one's cards in rows that wrap (2026-12-18, for a tablet lying
 * down or a computer): as many cards per row as fit, 266 to 380 dp wide.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModulesInRows(
    parts: PartsProgress,
    cards: (HomeLessonCard) -> HomeLessonCard,
    onLesson: (LessonId) -> Unit,
    onChords: (ChordFamily) -> Unit,
    onPlayAlong: () -> Unit,
    onTuner: () -> Unit,
    onLockedModule: () -> Unit,
) {
    // No wider than three cards (the most a module has), so on a big screen the dashed lines end with
    // the cards instead of running on across an empty window (2026-12-22).
    BoxWithConstraints(Modifier.padding(start = 40.dp, end = 24.dp).widthIn(max = MODULE_ROWS_MAX_WIDTH).fillMaxWidth()) {
        val gap = 20.dp
        // 266 dp is the narrowest a card can be with its three chord charts (3 × 82 + 2 × 10): at 1024 × 768 three
        // cards fit in a row, where at 300 dp the third went alone to a second row (2026-12-22).
        // Never more columns than the biggest module has cards: four columns of 279 dp left the three cards of
        // each module short of the dashed lines on a wide screen, where 380 dp fit (2026-12-22).
        val mostCards = HomeCatalog.modules.maxOf { it.lessons.size }
        val columns = ((maxWidth + gap) / (MIN_MODULE_CARD_WIDTH + gap)).toInt().coerceIn(1, mostCards)
        // 1 dp less than the share: rounding to whole pixels could push the last card of a row onto a
        // line of its own (three cards fit at 1180 × 820, but only two showed; 2026-12-22).
        val width = minOf(380.dp, (maxWidth - gap * (columns - 1)) / columns - 1.dp)
        Column(verticalArrangement = Arrangement.spacedBy(25.dp)) {
            HomeCatalog.modules.forEachIndexed { index, module ->
                // Módulos 2 and 3 stay grey and closed until the three stars of "Partes do violão".
                val locked = module.needsModuleOne && !parts.moduleOneDone
                if (index > 0) DashedDivider()
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    ModuleTitle(module, locked)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                        module.lessons.forEach { listed ->
                            val card = cards(listed)
                            LessonCard(
                                card,
                                cardAction(card, locked, onLesson, onChords, onPlayAlong, onTuner, onLockedModule),
                                greyed = locked,
                                modifier = Modifier.width(width),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Figma "Vector 14", lying down: the dashed line between modules, standing up. */
@Composable
private fun VerticalDashedDivider(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.inverseOnSurface
    Canvas(modifier.width(4.dp)) {
        val x = size.width / 2
        val dash = 8.dp.toPx()
        drawLine(
            color = color,
            start = Offset(x, size.width / 2),
            end = Offset(x, size.height - size.width / 2),
            strokeWidth = size.width,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        )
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
private fun LessonCard(card: HomeLessonCard, onOpen: (() -> Unit)?, greyed: Boolean = false, modifier: Modifier = Modifier.fillMaxWidth()) {
    val openLabel = stringResource(Res.string.home_open_lesson)
    val focus = remember { MutableInteractionSource() }
    // The text part grows with big system text (WCAG 1.4.4): at 160% the "1/2" and "0/3" were cut off the
    // bottom of the card. The photo and the margins keep their 167 dp; 257 dp in all at the normal text size, as in the Figma.
    val textScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(
        modifier
            .then(if (greyed) Modifier.greyedOut() else Modifier)
            .height(167.dp + 90.dp * textScale)
            .focusRing(focus, RoundedCornerShape(32.dp), MaterialTheme.colorScheme.secondary)
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .then(
                if (onOpen != null) Modifier.clickable(interactionSource = focus, indication = LocalIndication.current, role = Role.Button, onClickLabel = openLabel, onClick = onOpen)
                else Modifier,
            ),
    ) {
        // A chord card shows its first chords; "Músicas infantis" shows the chords of the next song of the path.
        val charts = remember(card) {
            when {
                card.chords != null -> ChordLessonCatalog.of(card.chords).take(3).map { it.chord }
                card.opensPlayAlong -> (card.nextSongId?.let { SongPath.byId(it) } ?: SongPath.songs.first()).track.chords.take(3)
                else -> emptyList()
            }
        }
        LessonPhoto(card.photo, charts)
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
            card.nextSongId?.let { SongPath.byId(it) }?.let { next ->
                Text(
                    text = rememberFormattedString(Res.string.home_next_song, pathSongTitle(next.track).orEmpty()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
                    Res.string.home_lesson_progress,
                    card.done,
                    card.total?.toString() ?: stringResource(Res.string.home_lesson_total_unknown),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

/** The photo at the top of the card. Until the photos arrive, the pigeon's head stands in for them. */
@Composable
private fun LessonPhoto(photo: DrawableResource?, charts: List<Chord> = emptyList()) {
    if (photo == null && charts.isNotEmpty()) {
        // Since 2026-12-18: a chord card (and "Músicas infantis") shows chord charts (ChordBox, as on the chord list)
        // instead of the pigeon's head, so the student sees what the card teaches.
        Row(
            Modifier.fillMaxWidth().height(131.dp).background(MaterialTheme.colorScheme.tertiary),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            charts.forEach { chord ->
                Box(
                    Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) { ChordBox(chord, Modifier.size(width = 66.dp, height = 72.dp)) }
            }
        }
    } else if (photo != null) {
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
                painter = painterResource(Res.drawable.img_head_eyes_closed),
                contentDescription = null,
                modifier = Modifier.height(100.dp).width(81.dp),
            )
        }
    }
}

/** Three stars: the earned ones are filled (yellow), the others empty. */
@Composable
private fun Stars(earned: Int) {
    val description = stringResource(Res.string.home_lesson_stars, earned)
    Row(
        modifier = Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(9.6.dp),
    ) {
        repeat(3) { index ->
            Image(
                painter = painterResource(if (index < earned) Res.drawable.ic_star_filled else Res.drawable.ic_star_outline),
                contentDescription = null,
                modifier = Modifier.size(width = 20.9.dp, height = 19.3.dp),
            )
        }
    }
}
