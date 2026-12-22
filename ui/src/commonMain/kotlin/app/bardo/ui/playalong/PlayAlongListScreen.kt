package app.bardo.ui.playalong

import app.bardo.tutoring.rhythm.MelodySpeed
import app.bardo.ui.practice.TomSpeech
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import app.bardo.ui.practice.RecordStars
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import app.bardo.ui.platform.reduceMotion
import kotlinx.coroutines.launch
import androidx.compose.foundation.focusable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import app.bardo.tutoring.lesson.ChordLesson
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.tutoring.lesson.ChordVariations
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Icon
import app.bardo.tutoring.lesson.PlayAlongSong
import app.bardo.tutoring.lesson.PlayAlongUnlocks
import app.bardo.ui.components.greyedOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.bardo.tutoring.lesson.EarQuiz
import app.bardo.ui.chords.ChordBox
import app.bardo.ui.components.BardoLessonCard
import app.bardo.ui.practice.TomHead
import app.bardo.ui.practice.TomMood
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import org.jetbrains.compose.resources.painterResource
import app.bardo.tutoring.gamification.XpRules
import app.bardo.tutoring.gamification.PracticeEvent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import app.bardo.ui.components.pressScale
import androidx.compose.runtime.remember
import app.bardo.ui.components.focusRing
import app.bardo.ui.components.isNarrowWindow
import app.bardo.ui.components.windowWidth
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.isLowWideWindow
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.platform.PlatformBackHandler
import app.bardo.ui.practice.chordName
import app.bardo.ui.resources.*

/** "Mi menor e Lá menor": the chords of a track, in the order they come; "Mi menor · Valsa em 3" for a variation. */
@Composable
fun trackTitle(track: ChordTrack): String {
    pathSongTitle(track)?.let { return it }
    variationWords(track)?.let { return stringResource(Res.string.variation_title, chordName(track.bars.first()), it.name) }
    val names = track.chords.map { chordName(it) }
    return if (names.size == 1) names[0] else names.dropLast(1).joinToString(", ") + stringResource(Res.string.practice_and) + names.last()
}

/**
 * The play-along lessons, scrolling sideways (decided on 2026-12-15), opened by the "Músicas infantis"
 * card. **Provisional** until there are Figma screens for it. Since 2026-12-17 each song is a card of the
 * team's element library, like the Home ([BardoLessonCard]): a melody shows its first notes on the
 * strings, a chord track the chart of each chord. The cards stay centred on any screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayAlongListScreen(
    onChordTrack: (ChordTrack) -> Unit,
    onMelody: (MelodyTrack) -> Unit = {},
    onExit: () -> Unit,
    bests: Map<String, Int> = emptyMap(),
    onEarQuiz: (() -> Unit)? = null,
    onLocked: (String) -> Unit = {},
    challengeDone: Boolean = false,
) {
    PlatformBackHandler(enabled = true, onBack = onExit)
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    // Where each section starts, for the shortcuts on top (2026-12-18: the list grew long).
    val anchors = remember { mutableStateMapOf<Section, Int>() }
    // After a shortcut, the keyboard and the screen reader land on the section's title (2026-12-18,
    // WCAG 2.4.3 focus order): Tab goes on from there, not from the shortcuts on top.
    val requesters = remember { Section.entries.associateWith { FocusRequester() } }
    var landed by remember { mutableStateOf<Section?>(null) }
    val focusScope = rememberCoroutineScope()
    // The list's own layout, so a title inside a row (2026-12-22, a phone lying down) still gives its
    // place in the whole list, not in that row.
    val list = remember { arrayOfNulls<LayoutCoordinates>(1) }
    @Composable
    fun anchor(section: Section): Modifier {
        val source = remember { MutableInteractionSource() }
        return Modifier.onGloballyPositioned { title ->
            val inList = list[0]?.takeIf { it.isAttached }?.localPositionOf(title, Offset.Zero)?.y
            anchors[section] = (inList ?: title.positionInParent().y).toInt()
        }
            .focusRing(source, RoundedCornerShape(8.dp), colors.secondary)
            .focusRequester(requesters.getValue(section))
            .focusable(enabled = landed == section, interactionSource = source)
    }
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(scroll)
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 1100.dp).padding(16.dp)
                .onGloballyPositioned { list[0] = it },
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackArrowButton(onClick = onExit)
                Text(
                    stringResource(Res.string.play_along_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inverseOnSurface,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            // On a phone lying down the intro hid the first card; the Tom's balloon says what to do (2026-12-18).
            if (!isShortWindow()) Text(stringResource(Res.string.play_along_intro), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            // Scaffolding (2026-12-17): one song at a time, so each new thing comes alone.
            // On a phone lying down the intro hid the first card; the Tom's balloon says what to do (2026-12-18).
            // Also on a computer screen (2026-12-22): each locked card already says what opens it.
            if (!isShortWindow() && !isLowWideWindow()) Text(stringResource(Res.string.play_along_unlock_rule), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            SectionJumps(scroll, anchors, hasEarQuiz = onEarQuiz != null, bests = bests) { section ->
                landed = section
                focusScope.launch {
                    withFrameNanos { }
                    runCatching { requesters.getValue(section).requestFocus() }
                }
            }
            // Songs as lessons, unit after unit, going down (2026-12-18).
            SongPathSection(bests, onSong = onChordTrack, onLocked = onLocked, titleModifier = anchor(Section.PATH), challengeDone = challengeDone)
            // The Tom points to the next melody to work on (2026-12-18).
            val melodyCheer = PlayAlongCatalog.melodyCheer(bests)
            SectionHeader(stringResource(Res.string.play_along_melody_section), anchor(Section.MELODIES)) { tomModifier ->
            TomSpeech(
                when (melodyCheer) {
                    is PlayAlongCatalog.ListCheer.Start -> stringResource(Res.string.play_along_melody_cheer_start, melodyTitle(melodyCheer.item))
                    is PlayAlongCatalog.ListCheer.EarnStar -> stringResource(Res.string.play_along_melody_cheer_star, melodyTitle(melodyCheer.item))
                    is PlayAlongCatalog.ListCheer.GoForThree -> stringResource(Res.string.play_along_melody_cheer_three, melodyTitle(melodyCheer.item))
                    is PlayAlongCatalog.ListCheer.Locked -> PlayAlongUnlocks.opensAfter(melodyCheer.item.id)
                        ?.let { stringResource(Res.string.play_along_tracks_cheer_locked, songTitle(it)) }.orEmpty()
                    PlayAlongCatalog.ListCheer.AllDone -> stringResource(Res.string.play_along_melody_cheer_all)
                },
                if (melodyCheer == PlayAlongCatalog.ListCheer.AllDone) TomMood.HAPPY else TomMood.CALM,
                tomModifier,
            )
            }
            CardGrid(PlayAlongCatalog.melodies.size) { width ->
                PlayAlongCatalog.melodies.forEach { melody ->
                    val title = melodyTitle(melody)
                    // The best of any speed: the record shown on the card.
                    val lock = lockOf(bests, melody.id)
                    // Once it has a star, the card says the fastest speed with one (2026-12-18).
                    val subtitle = MelodySpeed.fastestStarred(bests, melody.id)?.let { speed ->
                        stringResource(Res.string.play_along_melody_star_speed, stringResource(speedLabel(speed)))
                    } ?: stringResource(Res.string.play_along_melody_subtitle)
                    SongCard(
                        title, subtitle, PlayAlongCatalog.melodyBest(bests, melody.id),
                        onClick = { onMelody(melody) }, modifier = Modifier.width(width).fillMaxRowHeight(), growToFit = true, locked = lock, onLocked = onLocked,
                    ) { MelodyTab(melody, Modifier.padding(horizontal = 18.dp, vertical = 16.dp).fillMaxSize()) }
                }
            }
            // Four ways to play each chord (2026-12-18): pick the chord, then its variations open one
            // after the other from the first.
            var chosen by rememberSaveable { mutableStateOf(ChordLessonCatalog.E_MINOR.chord.id) }
            // Until the student picks one, show the first chord with a variation still to star (2026-12-18).
            var picked by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(bests) { if (!picked) chosen = ChordVariations.chordToPlay(bests).id }
            val chosenLesson = ChordLessonCatalog.byChordId(chosen) ?: ChordLessonCatalog.E_MINOR
            // The Tom says how many variations of the chosen chord still lack a star (2026-12-18).
            val left = ChordVariations.forChord(chosenLesson.chord).size - ChordVariations.starred(chosenLesson.chord, bests)
            val chosenName = chordName(chosenLesson.chord)
            val variationsTom = @Composable { tomModifier: Modifier ->
                TomSpeech(
                    when (left) {
                        0 -> stringResource(Res.string.play_along_variations_cheer_all, chosenName)
                        1 -> stringResource(Res.string.play_along_variations_cheer_one, chosenName)
                        else -> stringResource(Res.string.play_along_variations_cheer_left, left, chosenName)
                    },
                    if (left == 0) TomMood.HAPPY else TomMood.CALM,
                    tomModifier,
                )
            }
            if (isShortWindow()) {
                // A phone lying down (2026-12-22): the Tom beside the title, so the cards come up sooner.
                SectionHeader(stringResource(Res.string.play_along_variations_section), anchor(Section.VARIATIONS), variationsTom)
                ChordPicker(chosen, onPick = { chosen = it; picked = true }, bests = bests)
            } else {
                SectionTitle(stringResource(Res.string.play_along_variations_section), anchor(Section.VARIATIONS))
                Text(stringResource(Res.string.play_along_variations_pick), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                ChordPicker(chosen, onPick = { chosen = it; picked = true }, bests = bests)
                variationsTom(Modifier.align(Alignment.CenterHorizontally))
            }
            val variations = ChordVariations.forChord(chosenLesson.chord)
            CardGrid(variations.size) { width ->
                variations.forEach { variation ->
                    val track = variation.track
                    val words = variationWords(track) ?: return@forEach
                    val lock = lockOf(bests, track.id)
                    SongCard(
                        words.name, words.subtitle, bests[PlayAlongCatalog.trackSongId(track)],
                        onClick = { onChordTrack(track) }, modifier = Modifier.width(width).fillMaxRowHeight(), growToFit = true, locked = lock, onLocked = onLocked,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                track.chords.forEach { ChordBox(it, Modifier.size(width = 52.dp, height = 58.dp)) }
                            }
                            BeatPattern(track)
                        }
                    }
                }
            }
            // The Tom points to the next chord-changing track (2026-12-18).
            val trackCheer = PlayAlongCatalog.trackCheer(bests)
            SectionHeader(stringResource(Res.string.play_along_chords_section), anchor(Section.TRACKS)) { tomModifier ->
            TomSpeech(
                when (trackCheer) {
                    is PlayAlongCatalog.ListCheer.Start -> stringResource(Res.string.play_along_tracks_cheer_start, trackCheer.item.chords.map { chordName(it) }.joinToString(" e "))
                    is PlayAlongCatalog.ListCheer.EarnStar -> stringResource(Res.string.play_along_tracks_cheer_star, trackCheer.item.chords.joinToString(" · ") { it.symbol })
                    is PlayAlongCatalog.ListCheer.GoForThree -> stringResource(Res.string.play_along_tracks_cheer_three, trackCheer.item.chords.joinToString(" · ") { it.symbol })
                    is PlayAlongCatalog.ListCheer.Locked -> PlayAlongUnlocks.opensAfter(trackCheer.item.id)
                        ?.let { stringResource(Res.string.play_along_tracks_cheer_locked, songTitle(it)) }.orEmpty()
                    PlayAlongCatalog.ListCheer.AllDone -> stringResource(Res.string.play_along_tracks_cheer_all)
                },
                if (trackCheer == PlayAlongCatalog.ListCheer.AllDone) TomMood.HAPPY else TomMood.CALM,
                tomModifier,
            )
            }
            CardGrid(PlayAlongCatalog.chordTracks.size) { width ->
                PlayAlongCatalog.chordTracks.forEach { track ->
                    val chords = track.chords
                    val lock = lockOf(bests, track.id)
                    SongCard(
                        chords.joinToString(" · ") { it.symbol }, trackTitle(track), bests[PlayAlongCatalog.trackSongId(track)],
                        onClick = { onChordTrack(track) }, modifier = Modifier.width(width).fillMaxRowHeight(), growToFit = true, locked = lock, onLocked = onLocked,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            // Three charts get smaller, so the third isn't cut at the card's edge (2026-12-18).
                            val three = chords.size >= 3
                            chords.take(3).forEach { ChordBox(it, Modifier.size(width = if (three) 46.dp else 58.dp, height = if (three) 52.dp else 66.dp)) }
                        }
                    }
                }
            }
            if (onEarQuiz != null) {
                // A lesson variation without the microphone (2026-12-17), after the chord tracks that open it: hear a chord and pick its chart.
                SectionTitle(stringResource(Res.string.ear_quiz_section), anchor(Section.EAR_QUIZ))
                CardGrid(1) { width ->
                    val title = stringResource(Res.string.ear_quiz_title)
                    val subtitle = stringResource(Res.string.ear_quiz_card_subtitle)
                    // Opens with the first star in a chord track (scaffolding, 2026-12-17).
                    val open = PlayAlongUnlocks.earQuizOpen(bests)
                    val lockedText = stringResource(Res.string.ear_quiz_locked)
                    // The chords this quiz will ask for (2026-12-18, EarQuiz.familiarPool): symbols on screen, full names for TalkBack.
                    val pool = EarQuiz.familiarPool(bests)
                    val and = stringResource(Res.string.practice_and)
                    val poolShown = stringResource(Res.string.ear_quiz_card_chords, pool.joinToString(" · ") { it.symbol })
                    val poolNames = pool.map { chordName(it) }
                    val poolSpoken = stringResource(Res.string.ear_quiz_card_chords, poolNames.dropLast(1).joinToString(", ") + and + poolNames.last())
                    BardoLessonCard(
                        title = title,
                        subtitle = subtitle,
                        description = if (open) "$title. $subtitle. $poolSpoken" else "$title. $subtitle. $lockedText",
                        clickLabel = title,
                        onClick = if (open) onEarQuiz else ({ onLocked(lockedText) }),
                        modifier = Modifier.width(width).fillMaxRowHeight().then(if (open) Modifier else Modifier.greyedOut()),
                        picture = {
                            if (open) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TomHead(TomMood.CALM, Modifier.size(56.dp))
                                    pool.take(2).forEach { ChordBox(it, Modifier.size(width = 58.dp, height = 66.dp)) }
                                }
                            } else {
                                TomHead(TomMood.CALM, Modifier.size(96.dp))
                                LockBadge()
                            }
                        },
                    ) {
                        if (open) {
                            // The quiz screen itself says it is outside the BKT (ear_quiz_not_in_bkt).
                            Text(poolShown, style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer, maxLines = 2)
                        } else {
                            LockedFooter(stringResource(Res.string.ear_quiz_locked_footer))
                        }
                    }
                }
            }
        }
    }
}

/**
 * A section title with the Tom's line under it; on a phone lying down (under 480 dp high, 2026-12-22),
 * side by side, so the section's first cards show without scrolling.
 */
@Composable
private fun ColumnScope.SectionHeader(title: String, titleModifier: Modifier, tom: @Composable (Modifier) -> Unit) {
    if (isShortWindow()) {
        Row(
            Modifier.widthIn(max = SHORT_HEADER_MAX_WIDTH).fillMaxWidth().align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionTitle(title, titleModifier.weight(1f))
            tom(Modifier.weight(1.6f))
        }
    } else {
        SectionTitle(title, titleModifier)
        tom(Modifier.align(Alignment.CenterHorizontally))
    }
}

private val SHORT_HEADER_MAX_WIDTH = 900.dp

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.inverseOnSurface,
        textAlign = TextAlign.Center,
        // The focus ring after a shortcut wraps the title with room around it (2026-12-18: it clipped the text),
        // and hugs the title, in the middle of the row, instead of spanning the whole column (2026-12-22: on a
        // computer it ran past the cards on both sides).
        modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).padding(top = 4.dp).then(modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp).semantics { heading() },
    )
}

/** The sections of the list, in order, for the shortcuts on top. */
internal enum class Section { PATH, MELODIES, VARIATIONS, TRACKS, EAR_QUIZ }

/**
 * Shortcuts to each section (2026-12-18, ISO 9241-110: the student finds the way without scrolling the
 * whole list): a row of chips that wraps; a tap scrolls to the section, at once when the student asked
 * for less motion (WCAG 2.3.3).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionJumps(
    scroll: ScrollState,
    anchors: Map<Section, Int>,
    hasEarQuiz: Boolean,
    bests: Map<String, Int>,
    onLanded: (Section) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val still = reduceMotion()
    val labels = listOf(
        Section.PATH to stringResource(Res.string.song_path_section),
        Section.MELODIES to stringResource(Res.string.play_along_jump_melodies),
        Section.VARIATIONS to stringResource(Res.string.play_along_jump_variations),
        Section.TRACKS to stringResource(Res.string.play_along_chords_section),
        Section.EAR_QUIZ to stringResource(Res.string.ear_quiz_section),
    ).filter { hasEarQuiz || it.first != Section.EAR_QUIZ }
    val goTo = stringResource(Res.string.play_along_jump_to)
    // On a small phone the chips get smaller and never break inside (2026-12-18): they took 5 rows at 320 dp.
    // A phone lying down gets the same single sliding row: two rows of chips filled half of its low window.
    // Any phone held upright too (under 480 dp wide, 2026-12-22): at 412 dp the chips took five rows, and
    // "Começar" fell to the bottom of a 412 x 915 screen.
    val narrow = isNarrowWindow() || isShortWindow() || windowWidth() < PHONE_WIDTH
    // How many songs of each section have a star (2026-12-18, ISO 9241-110: the student sees where to go).
    val sectionSongs = mapOf(
        Section.PATH to PlayAlongCatalog.pathSongs.map { PlayAlongSong.Chords(it) },
        Section.MELODIES to PlayAlongCatalog.melodies.map { PlayAlongSong.Melody(it) },
        Section.VARIATIONS to PlayAlongCatalog.variations.map { PlayAlongSong.Chords(it) },
        Section.TRACKS to PlayAlongCatalog.chordTracks.map { PlayAlongSong.Chords(it) },
    )
    val chips: @Composable () -> Unit = {
        labels.forEach { (section, label) ->
            val focus = remember { MutableInteractionSource() }
            val list = sectionSongs[section]
            val starred = list?.let { PlayAlongCatalog.starredOf(it, bests) }
            // A section with a star on every song is filled, like a finished unit (2026-12-18).
            val full = list != null && starred == list.size
            val shown = if (list == null) label else "$label  ★ $starred/${list.size}"
            val spoken = if (list == null) label else "$label, " + stringResource(Res.string.play_along_jump_count_spoken, starred ?: 0, list.size)
            Text(
                shown,
                style = if (narrow) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                color = if (full) colors.onSecondary else colors.inverseOnSurface,
                modifier = Modifier
                    .focusRing(focus, RoundedCornerShape(20.dp), if (full) colors.onSecondary else colors.secondary)
                    .border(1.dp, if (full) colors.secondary else colors.inverseOnSurface.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .then(if (full) Modifier.background(colors.secondary) else Modifier)
                    .semantics { contentDescription = spoken }
                    .clickable(interactionSource = focus, indication = LocalIndication.current, role = Role.Button, onClickLabel = "$goTo $label") {
                        val y = anchors[section] ?: return@clickable
                        scope.launch {
                            if (still) scroll.scrollTo(y) else scroll.animateScrollTo(y)
                            onLanded(section)
                        }
                    }
                    .padding(horizontal = if (narrow) 12.dp else 16.dp, vertical = if (narrow) 10.dp else 12.dp),
            )
        }
    }
    if (narrow) {
        // One line that slides sideways on a small phone, instead of five rows of chips.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) { chips() }
    } else {
        // Five chips never fit one line (the list stops at 1100 dp): three over two, so "Treino de ouvido"
        // is not left alone on the second line, as on a computer (2026-12-22).
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (labels.size == 5) 3 else Int.MAX_VALUE,
        ) { chips() }
    }
}

/** Under this width (a phone standing up), the section shortcuts slide in one line. */
private val PHONE_WIDTH = 480.dp

/** The cards of a section, centred, as many per row as fit (at least 160 dp each, at most 230 dp). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardGrid(count: Int, content: @Composable FlowRowScope.(Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 16.dp
        var columns = ((maxWidth + gap) / (160.dp + gap)).toInt().coerceIn(1, maxOf(1, count))
        fun widthFor(c: Int) = (maxWidth - gap * (c - 1)) / c
        // On a tablet in portrait (2026-12-18): beyond two per row, fewer and wider cards rather than
        // names broken in two ("Duas batidas"), and no card left alone on the last row.
        while (columns > 2 && widthFor(columns) < 200.dp) columns--
        if (columns > 2 && count % columns == 1) columns--
        // 1 dp short of the exact share: rounded to pixels, the exact share could overflow the row and push the last card down alone (2026-12-22).
        val width = minOf(230.dp, widthFor(columns) - 1.dp)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(gap),
            maxItemsInEachRow = columns,
        ) { content(width) }
    }
}

/** The name of a melody ("Brilha, brilha, estrelinha"), from strings.xml. */
@Composable
fun melodyTitle(melody: MelodyTrack): String = stringResource(
    when (melody.id) {
        "ode_to_joy" -> Res.string.melody_ode_to_joy
        else -> Res.string.melody_twinkle
    },
)

/** The name of a melody speed, as the speed buttons show it. */
internal fun speedLabel(speed: MelodySpeed) = when (speed) {
    MelodySpeed.SLOW -> Res.string.melody_speed_slow
    MelodySpeed.NORMAL -> Res.string.melody_speed_normal
    MelodySpeed.FAST -> Res.string.melody_speed_fast
}

/** Whether the song [id] is still closed, and the message that says what opens it; null when open. */
@Composable
internal fun lockOf(bests: Map<String, Int>, id: String): String? {
    if (PlayAlongUnlocks.isOpen(bests, id)) return null
    val before = PlayAlongUnlocks.opensAfter(id) ?: return null
    return stringResource(Res.string.play_along_locked, songTitle(before))
}

/** The name of a song of the list, as its card shows it to TalkBack. */
@Composable
fun songTitle(song: PlayAlongSong): String = when (song) {
    is PlayAlongSong.Melody -> melodyTitle(song.track)
    is PlayAlongSong.Chords -> trackTitle(song.track)
}

/** A padlock in the corner of a card's picture. */
@Composable
internal fun BoxScope.LockBadge() {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.align(Alignment.TopEnd).padding(8.dp).size(34.dp).background(colors.tertiaryContainer, RoundedCornerShape(17.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(Res.drawable.ic_lock), contentDescription = null, tint = colors.onTertiaryContainer, modifier = Modifier.size(19.dp))
    }
}

/** "Novo!": a song already open that was never played. */
@Composable
private fun BoxScope.NewBadge() {
    val colors = MaterialTheme.colorScheme
    Text(
        stringResource(Res.string.play_along_new),
        style = MaterialTheme.typography.labelLarge,
        color = colors.onSecondary,
        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
            .background(colors.secondary, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

@Composable
private fun LockedFooter(text: String) {
    val colors = MaterialTheme.colorScheme
    // The lock grows with big system text (WCAG 1.4.4, 2026-12-22), so it stays as big as the words beside it.
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(painterResource(Res.drawable.ic_lock), contentDescription = null, tint = colors.onTertiaryContainer, modifier = Modifier.size(16.dp * LocalDensity.current.fontScale.coerceIn(1f, 2f)))
        Text(text, style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer, maxLines = 2)
    }
}

@Composable
internal fun SongCard(
    title: String,
    subtitle: String,
    best: Int?,
    onClick: () -> Unit,
    modifier: Modifier,
    locked: String? = null,
    onLocked: (String) -> Unit = {},
    compact: Boolean = false,
    growToFit: Boolean = false,
    picture: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val record = best?.let { ". " + stringResource(Res.string.reward_best, it) } ?: ""
    val isNew = locked == null && best == null
    val extra = when {
        locked != null -> ". $locked"
        isNew -> ". " + stringResource(Res.string.play_along_new_label)
        else -> record
    }
    BardoLessonCard(
        title = title,
        subtitle = subtitle,
        description = "$title. $subtitle$extra",
        clickLabel = stringResource(Res.string.play_along_open, subtitle.takeIf { title.contains('·') } ?: title),
        onClick = if (locked == null) onClick else ({ onLocked(locked) }),
        modifier = modifier.then(if (locked == null) Modifier else Modifier.greyedOut()),
        compact = compact,
        growToFit = growToFit,
        picture = {
            // With a padlock or "Novo!" in the corner, the drawing moves down a little, so the badge
            // doesn't cover the top of the last chord chart (three charts on a wide card, 2026-12-22).
            val badge = locked != null || isNew
            Box(
                Modifier.fillMaxSize().then(if (badge && !compact) Modifier.padding(top = 24.dp) else Modifier),
                contentAlignment = Alignment.Center,
            ) { picture() }
            when {
                locked != null -> LockBadge()
                isNew -> NewBadge()
            }
        },
    ) {
        when {
            locked != null -> LockedFooter(stringResource(Res.string.play_along_locked_footer))
            best != null -> RecordStars(best, ink = colors.onTertiaryContainer, emptyStar = colors.onTertiaryContainer.copy(alpha = 0.45f))
            else -> Text(stringResource(Res.string.chord_list_not_started), style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer)
        }
    }
}

/**
 * The chords that have variations, as a row of chips that wraps: the chosen one filled. Each chip says
 * the chord's full name to TalkBack ("Lá menor").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordPicker(chosen: String, onPick: (String) -> Unit, bests: Map<String, Int>) {
    val colors = MaterialTheme.colorScheme
    // A phone lying down: one sliding row, so the variation cards show without scrolling (2026-12-18).
    val sliding = isShortWindow()
    val chip: @Composable (ChordLesson) -> Unit = { lesson ->
        val chord = lesson.chord
        val selected = chord.id == chosen
        val total = ChordVariations.forChord(chord).size
        val starred = ChordVariations.starred(chord, bests)
        val label = stringResource(Res.string.play_along_variations_chord, chordName(chord))
        val progress = stringResource(Res.string.play_along_variations_progress, starred, total)
        val ink = if (selected) colors.onSecondary else colors.inverseOnSurface
        val shape = RoundedCornerShape(20.dp)
        val source = remember { MutableInteractionSource() }
        Column(
            Modifier
                .widthIn(min = 56.dp)
                .background(if (selected) colors.secondary else colors.tertiaryContainer, shape)
                .border(1.dp, if (selected) colors.secondary else colors.inverseOnSurface.copy(alpha = 0.5f), shape)
                .focusRing(source, shape, if (selected) colors.onSecondary else colors.secondary)
                .clickable(interactionSource = source, indication = LocalIndication.current, role = Role.Tab, onClickLabel = label) { onPick(chord.id) }
                .semantics(mergeDescendants = true) { contentDescription = "$label. $progress"; this.selected = selected }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(chord.symbol, style = MaterialTheme.typography.titleMedium, color = ink, textAlign = TextAlign.Center)
            // One dot per variation, filled when it has a star (2026-12-18).
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(total) { i ->
                    Box(
                        Modifier.size(6.dp).then(
                            if (i < starred) Modifier.background(ink, CircleShape) else Modifier.border(1.dp, ink.copy(alpha = 0.6f), CircleShape),
                        ),
                    )
                }
            }
        }
    }
    val buttons: @Composable () -> Unit = { ChordLessonCatalog.all.forEach { chip(it) } }
    if (sliding) {
        // The chosen chord starts in view (only this row scrolls, not the list).
        val row = rememberScrollState()
        val index = ChordLessonCatalog.all.indexOfFirst { it.chord.id == chosen }.coerceAtLeast(0)
        val step = with(LocalDensity.current) { 72.dp.toPx() }
        LaunchedEffect(chosen) { row.scrollTo(((index - 1).coerceAtLeast(0) * step).toInt()) }
        Row(Modifier.fillMaxWidth().horizontalScroll(row), horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
    } else {
        // The rows come out even (7 and 6 on an upright tablet), instead of a full row and a short one
        // with three chords left alone (2026-12-22). The longer rows come first, and no row is more than one
        // chord longer than another: 5, 4 and 4 on a phone held upright, not 5, 5 and 3.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val all = ChordLessonCatalog.all
            val fit = ((maxWidth + 8.dp) / PICKER_CHIP_STEP).toInt().coerceAtLeast(1)
            val rows = (all.size + fit - 1) / fit
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                var start = 0
                for (r in 0 until rows) {
                    val size = all.size / rows + if (r < all.size % rows) 1 else 0
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) { all.subList(start, start + size).forEach { chip(it) } }
                    start += size
                }
            }
        }
    }
}

/** About how much room one chord chip takes in the picker, gap included. */
private val PICKER_CHIP_STEP = 72.dp
