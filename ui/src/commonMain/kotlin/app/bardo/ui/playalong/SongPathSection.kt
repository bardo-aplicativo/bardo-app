package app.bardo.ui.playalong

import app.bardo.ui.audio.rememberSoundPlayer
import app.bardo.ui.audio.ReferenceTrack
import app.bardo.ui.audio.GuitarSamples
import app.bardo.domain.Chord
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import org.jetbrains.compose.resources.getString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.gamification.RewardUseCase
import app.bardo.tutoring.gamification.XpRules
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.PlayAlongUnlocks
import app.bardo.tutoring.lesson.SongPath
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.ui.chords.ChordBox
import app.bardo.ui.chords.StartHereSign
import app.bardo.ui.practice.chordName
import app.bardo.ui.practice.TomHead
import app.bardo.ui.practice.TomSpeech
import app.bardo.ui.practice.TomMood
import app.bardo.ui.components.WindingPath
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.BardoSecondaryButton
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.isNarrowWindow
import app.bardo.ui.components.windowWidth
import app.bardo.ui.components.isLowWideWindow
import app.bardo.ui.components.greyedOut
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The name of a song of the path ("Ciranda da lua"); null for a track that is not on the path. */
@Composable
fun pathSongTitle(track: ChordTrack): String? {
    val song = SongPath.byId(track.id) ?: return null
    // Loaded with getString, not stringResource: on the web a Home opened first could keep the title empty (2026-12-18).
    val title by produceState("", song.id) { value = getString(songTitleRes(song.id)) }
    return title
}

/** "Sequência: Em, Am, Em, Am, Em": the chords of a song as they change, for the hint before playing. */
@Composable
fun pathSongHint(track: ChordTrack): String? {
    if (SongPath.byId(track.id) == null) return null
    val changes = track.bars.fold(emptyList<String>()) { acc, chord -> if (acc.lastOrNull() == chord.symbol) acc else acc + chord.symbol }
    return stringResource(Res.string.song_path_progression, changes.joinToString(" → "))
}

private fun songTitleRes(id: String): StringResource = when (id) {
    "song_lua" -> Res.string.song_lua
    "song_barquinho" -> Res.string.song_barquinho
    "song_serenata" -> Res.string.song_serenata
    "song_sol" -> Res.string.song_sol
    "song_quadrilha" -> Res.string.song_quadrilha
    "song_riacho" -> Res.string.song_riacho
    "song_quatro" -> Res.string.song_quatro
    "song_estrada" -> Res.string.song_estrada
    "song_ninar" -> Res.string.song_ninar
    "song_valsinha" -> Res.string.song_valsinha
    "song_vaqueiro" -> Res.string.song_vaqueiro
    "song_choro" -> Res.string.song_choro
    else -> Res.string.song_blues
}

/** "Primeiros acordes menores": the name of a unit of the path. */
@Composable
fun songUnitTitle(unit: SongPath.Unit): String = stringResource(unit.titleRes)

private val SongPath.Unit.titleRes: StringResource
    get() = when (this) {
        SongPath.Unit.MINOR -> Res.string.song_unit_minor
        SongPath.Unit.MAJOR -> Res.string.song_unit_major
        SongPath.Unit.SEVENTH -> Res.string.song_unit_seventh
        SongPath.Unit.BARRE -> Res.string.song_unit_barre
    }

/**
 * Songs as lessons (asked by the team on 2026-12-18), on a path going down, unit after unit, as in
 * game-like learning apps: a banner for each unit, then its songs winding from side to side, each
 * opening with one star on the one before ([PlayAlongUnlocks]). "Comece aqui" marks the first open song
 * never played. The barre unit is shown closed, "Em breve" (CLAUDE.md, section 11).
 */
@Composable
fun ColumnScope.SongPathSection(
    bests: Map<String, Int>,
    onSong: (ChordTrack) -> Unit,
    onLocked: (String) -> Unit,
    titleModifier: Modifier = Modifier,
    challengeDone: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    SectionTitle(stringResource(Res.string.song_path_section), titleModifier)
    // On a phone lying down the intro hid the first card; the Tom's balloon says what to do (2026-12-18).
    // On a computer screen too (2026-12-22), so the first song of the path shows without scrolling.
    if (!isShortWindow() && !isLowWideWindow()) Text(stringResource(Res.string.song_path_intro), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    // A phone lying down: lower cards and a smaller swing, so the path does not take a screen per song.
    val lowWide = isLowWideWindow()
    val short = isShortWindow() || lowWide
    // One big button that opens the song to play next, as the "continue" button of game-like learning apps
    // (2026-12-18): the first song still without a star, always open (SongPath.nextToEarn).
    val next = SongPath.nextToEarn(bests)
    val nextButton: @Composable (Modifier) -> Unit = { modifier ->
        next?.let { next ->
            val played = bests[PlayAlongCatalog.trackSongId(next.track)] != null || next != SongPath.songs.first()
            val title = stringResource(songTitleRes(next.id))
            BardoPrimaryButton(
                text = stringResource(if (played) Res.string.song_path_continue else Res.string.song_path_begin, title),
                onClick = { onSong(next.track) },
                modifier = modifier,
            )
        }
    }
    // A phone lying down (2026-12-22): the Tom and the button side by side, so the first unit of the path
    // shows without scrolling instead of half the screen going to them. Also on a computer or tablet lying down
    // (isLowWideWindow, 2026-12-22): at 1024 × 600 the first unit started at the bottom edge.
    if (short && next != null) {
        Row(
            // No wider than the unit banner and its swing (2026-12-22): at 915 dp the button stuck out past the cards.
            Modifier.widthIn(max = 720.dp).fillMaxWidth().align(Alignment.CenterHorizontally).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TomCheer(SongPath.cheer(bests), Modifier.weight(1f))
            nextButton(Modifier.weight(1f).widthIn(max = 420.dp))
        }
    } else {
        TomCheer(SongPath.cheer(bests), Modifier.align(Alignment.CenterHorizontally))
        nextButton(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 420.dp).fillMaxWidth())
    }
    val today = remember { RewardUseCase.today() }
    val challenge = SongPath.dailyChallenge(bests, today)
    // A song with just one star, to practise again for more (spaced review, 2026-12-18; SongPath.toReview).
    // When it is also today's challenge, the challenge card below asks for it instead.
    SongPath.toReview(bests)?.takeIf { it != challenge || challengeDone }?.let { review ->
        BardoSecondaryButton(
            text = stringResource(Res.string.song_path_review, stringResource(songTitleRes(review.id))),
            onClick = { onSong(review.track) },
            modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 420.dp).fillMaxWidth(),
        )
        Text(stringResource(Res.string.song_path_review_hint), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    // Today's challenge: a starred song to play again for bonus points (2026-12-18; SongPath.dailyChallenge).
    challenge?.let { challenge ->
        DailyChallengeCard(stringResource(songTitleRes(challenge.id)), challengeDone, onPlay = { onSong(challenge.track) }, Modifier.align(Alignment.CenterHorizontally))
    }
    val challengeSign = stringResource(Res.string.play_along_challenge_title)
    val played = { song: SongPath.Song -> bests[PlayAlongCatalog.trackSongId(song.track)] != null }
    val start = SongPath.nextToStart(played)?.takeIf { PlayAlongUnlocks.isOpen(bests, it.id) }
    SongPath.units.forEachIndexed { index, unit ->
        val songs = SongPath.of(unit)
        val starred = SongPath.starred(unit, bests)
        // On a computer (2026-12-22) the banner is as wide as the staircase of songs under it (three cards and
        // their gaps), so the cards that step to the sides end where it ends instead of sticking out past it.
        UnitBanner(index + 1, unit, starred, songs.size, Modifier.align(Alignment.CenterHorizontally), if (lowWide) STAIRCASE_BANNER_WIDTH else UNIT_WIDTH)
        if (songs.isEmpty()) return@forEachIndexed
        // Upright on a tablet or foldable, the path keeps to the unit banner's width, so the cards that swing
        // to the side end where the banner ends instead of sticking out past it (2026-12-22).
        BoxWithConstraints(Modifier.widthIn(max = if (lowWide) 900.dp else UNIT_WIDTH).fillMaxWidth().align(Alignment.CenterHorizontally).padding(vertical = 4.dp)) {
            // On a tablet or computer the cards grow a little, so long song names and the lock line fit (2026-12-18).
            // On a phone held upright the cards take a bit more of the width (up to 260 dp), so names like
            // "Barquinho na lagoa" fit on one line; the path still swings a little (2026-12-22).
            val cardWidth = when {
                short -> minOf(260.dp, maxWidth * 0.66f)
                maxWidth >= 700.dp -> minOf(280.dp, maxWidth * 0.66f)
                else -> minOf(260.dp, maxWidth * 0.8f)
            }
            // A computer: the songs step down like a staircase, like the chord lists (2026-12-19).
            val staircase = lowWide && maxWidth >= cardWidth * 3 + 80.dp
            WindingPath(
                count = songs.size,
                done = { (bests[PlayAlongCatalog.trackSongId(songs[it].track)] ?: 0) >= XpRules.ONE_STAR_PERCENT },
                doneColor = colors.secondary,
                todoColor = colors.onTertiary.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth(),
                gap = if (short) 20.dp else 36.dp,
                stagger = staircase,
                maxSwing = if (staircase) cardWidth + 40.dp else 210.dp,
            ) { i ->
                val song = songs[i]
                val track = song.track
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (song == start) StartHereSign()
                    // Today's challenge marked on its own card too (2026-12-18), until it is done.
                    else if (song == challenge && !challengeDone) StartHereSign(challengeSign, spoken = true)
                    SongCard(
                        stringResource(songTitleRes(song.id)), track.chords.joinToString(" · ") { it.symbol },
                        bests[PlayAlongCatalog.trackSongId(track)],
                        onClick = { onSong(track) },
                        // Opaque behind a closed (faded) card, so the trail does not show through it.
                        modifier = Modifier.width(cardWidth).background(colors.tertiary, RoundedCornerShape(CARD_CORNER)),
                        locked = lockOf(bests, track.id), onLocked = onLocked, compact = short,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (short) 4.dp else 8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                track.chords.take(4).forEach { ChordBox(it, Modifier.size(width = if (short) 36.dp else 44.dp, height = if (short) 40.dp else 50.dp)) }
                            }
                            BeatPattern(track)
                        }
                    }
                }
            }
        }
    }
}

/** The banner on top of a unit: "Unidade 1", its name and how many of its songs have a star; closed for one still to come. */
@Composable
private fun UnitBanner(number: Int, unit: SongPath.Unit, starred: Int, total: Int, modifier: Modifier, maxWidth: Dp = UNIT_WIDTH) {
    val colors = MaterialTheme.colorScheme
    val soon = SongPath.comingSoon(unit)
    val label = stringResource(Res.string.song_path_unit, number)
    val title = stringResource(unit.titleRes)
    val done = !soon && starred == total
    val detail = when {
        soon -> stringResource(Res.string.song_path_coming_soon) + ". " + stringResource(Res.string.song_path_barre_text)
        done -> stringResource(Res.string.song_path_unit_complete)
        else -> stringResource(Res.string.song_path_unit_progress, starred, total)
    }
    // The chords this unit brings in: symbols on screen, full names for TalkBack.
    val fresh = SongPath.newChords(unit)
    val and = stringResource(Res.string.practice_and)
    val freshShown = fresh.takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.song_path_new_chords, it.joinToString(" · ") { c -> c.symbol }) }
    val freshSpoken = fresh.map { chordName(it) }.takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.song_path_new_chords, (if (it.size == 1) it.first() else it.dropLast(1).joinToString(", ") + and + it.last())) }
    val ink = if (soon) colors.onTertiaryContainer else colors.onSecondary
    Column(
        modifier.padding(top = 12.dp).widthIn(max = maxWidth).fillMaxWidth()
            .then(if (soon) Modifier.greyedOut() else Modifier)
            .background(if (soon) colors.tertiaryContainer else colors.secondary, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
    Row(
        Modifier.fillMaxWidth()
            .semantics(mergeDescendants = true) { heading(); contentDescription = listOfNotNull(label, title, freshSpoken, detail).joinToString(". ") },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f).clearAndSetSemantics { }) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = 0.8f))
            Text(title, style = MaterialTheme.typography.titleLarge, color = ink)
            freshShown?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = ink) }
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = ink)
            if (!soon) UnitProgressBar(starred, total, ink, Modifier.padding(top = 8.dp))
        }
        if (soon) {
            Icon(painterResource(Res.drawable.ic_lock), contentDescription = null, tint = ink, modifier = Modifier.size(28.dp))
        } else if (done) {
            // The count already sits under the title ("1 de 3 músicas com estrela"): the right column only
            // marks a finished unit, so the title and the new chords get the whole width (2026-12-18).
            Text("✓", style = MaterialTheme.typography.titleLarge, color = ink, modifier = Modifier.clearAndSetSemantics { })
        }
    }
    // Hear each new chord before playing it (2026-12-18): one button per chord, the same guitar sound as the track.
    if (!soon && fresh.isNotEmpty()) NewChordButtons(fresh)
    }
}

/** "Ouvir:" and one round button per chord; each plays its chord strummed once. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewChordButtons(chords: List<Chord>) {
    val colors = MaterialTheme.colorScheme
    val player = rememberSoundPlayer()
    val label = @Composable {
        Text(stringResource(Res.string.song_path_listen_chords), style = MaterialTheme.typography.labelLarge, color = colors.onSecondary)
    }
    // On the narrowest phones (under 300 dp, a folding phone closed; 2026-12-22) the chips are slimmer,
    // so the three chords of a unit still fit on one line.
    // On a phone standing up, a unit with five new chords (2026-12-22) puts "Ouvir:" above them, three chords
    // per line: at 412 dp, the fifth chord dropped alone to a second line.
    val many = chords.size > 3 && windowWidth() < PHONE_WIDTH
    val slim = windowWidth() < SLIM_CHIPS_WIDTH
    val row = @Composable { withLabel: Boolean ->
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(if (slim) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            maxItemsInEachRow = if (many) MANY_PER_ROW else Int.MAX_VALUE,
        ) {
            if (withLabel) label()
            chords.forEach { chord -> ListenChordChip(chord, player, horizontalPadding = if (slim) 6.dp else 14.dp) }
        }
    }
    // On a small phone (2026-12-22), "Ouvir:" sits on its own line: beside it, the third chord of a unit
    // (Dm, at 360 dp) dropped alone to a second line.
    if (isNarrowWindow() || many) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            label()
            row(false)
        }
    } else {
        row(true)
    }
}

private val CARD_CORNER = 32.dp
private val SLIM_CHIPS_WIDTH = 300.dp
private val PHONE_WIDTH = 480.dp
private val UNIT_WIDTH = 560.dp

/** Three compact song cards (260 dp) and the two 40 dp gaps of the staircase on a computer. */
private val STAIRCASE_BANNER_WIDTH = 860.dp
private const val MANY_PER_ROW = 3

/** "Desafio do dia": today's song and its bonus, or that today's is done. */
@Composable
private fun DailyChallengeCard(title: String, done: Boolean, onPlay: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val heading = stringResource(Res.string.play_along_challenge_title)
    val body = if (done) stringResource(Res.string.play_along_challenge_done, title)
    else stringResource(Res.string.play_along_challenge_body, title, XpRules.DAILY_CHALLENGE)
    Column(
        modifier.padding(top = 4.dp).widthIn(max = 420.dp).fillMaxWidth()
            .background(colors.tertiaryContainer, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { contentDescription = "$heading. $body" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (done) "✓" else "+${XpRules.DAILY_CHALLENGE}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.size(48.dp).background(colors.secondary, RoundedCornerShape(24.dp)).padding(top = 12.dp).clearAndSetSemantics { },
            )
            Column(Modifier.weight(1f).clearAndSetSemantics { }) {
                Text(heading.uppercase(), style = MaterialTheme.typography.labelLarge, color = colors.onTertiaryContainer)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.onTertiaryContainer)
            }
        }
        if (!done) BardoSecondaryButton(text = stringResource(Res.string.play_along_challenge_play), onClick = onPlay, modifier = Modifier.fillMaxWidth())
    }
}

/** How far the unit is, as a bar that fills song by song . */
@Composable
private fun UnitProgressBar(starred: Int, total: Int, ink: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    val fraction = if (total == 0) 0f else starred.toFloat() / total
    androidx.compose.foundation.layout.Box(
        modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(ink.copy(alpha = 0.2f)),
    ) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(fraction).height(8.dp).clip(RoundedCornerShape(4.dp)).background(ink))
    }
}

/** The Tom with a speech bubble: a line that cheers the student on from where they are on the path. */
@Composable
private fun TomCheer(cheer: SongPath.Cheer, modifier: Modifier) {
    val line = when (cheer) {
        is SongPath.Cheer.Start -> stringResource(
            Res.string.song_path_cheer_start, stringResource(songTitleRes(cheer.song.id)),
            cheer.song.track.chords.joinToString(stringResource(Res.string.practice_and)) { it.symbol },
        )
        is SongPath.Cheer.KeepGoing -> if (cheer.left == 1) stringResource(Res.string.song_path_cheer_one_left, songUnitTitle(cheer.unit))
        else stringResource(Res.string.song_path_cheer_left, cheer.left, songUnitTitle(cheer.unit))
        SongPath.Cheer.AllDone -> stringResource(Res.string.song_path_cheer_all_done)
    }
    TomSpeech(line, if (cheer is SongPath.Cheer.AllDone) TomMood.HAPPY else TomMood.CALM, modifier)
}
