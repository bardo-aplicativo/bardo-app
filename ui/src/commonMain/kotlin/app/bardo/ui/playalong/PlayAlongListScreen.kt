package app.bardo.ui.playalong

import app.bardo.ui.practice.RecordStars
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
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

/** "Mi menor e Lá menor": the chords of a track, in the order they come. */
@Composable
fun trackTitle(track: ChordTrack): String {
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
) {
    PlatformBackHandler(enabled = true, onBack = onExit)
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 1100.dp).padding(16.dp),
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
            Text(stringResource(Res.string.play_along_intro), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            SectionTitle(stringResource(Res.string.play_along_melody_section))
            CardGrid(PlayAlongCatalog.melodies.size) { width ->
                PlayAlongCatalog.melodies.forEach { melody ->
                    val title = melodyTitle(melody)
                    // The best of any speed: the record shown on the card.
                    SongCard(
                        title, stringResource(Res.string.play_along_melody_subtitle), PlayAlongCatalog.melodyBest(bests, melody.id),
                        onClick = { onMelody(melody) }, modifier = Modifier.width(width),
                    ) { MelodyTab(melody, Modifier.padding(horizontal = 18.dp, vertical = 16.dp).fillMaxSize()) }
                }
            }
            if (onEarQuiz != null) {
                // A lesson variation without the microphone (2026-12-17): hear a chord and pick its chart.
                SectionTitle(stringResource(Res.string.ear_quiz_section))
                CardGrid(1) { width ->
                    val title = stringResource(Res.string.ear_quiz_title)
                    val subtitle = stringResource(Res.string.ear_quiz_card_subtitle)
                    BardoLessonCard(
                        title = title,
                        subtitle = subtitle,
                        description = "$title. $subtitle",
                        clickLabel = title,
                        onClick = onEarQuiz,
                        modifier = Modifier.width(width),
                        picture = { TomHead(TomMood.CALM, Modifier.size(96.dp)) },
                    ) {
                        Text(stringResource(Res.string.ear_quiz_not_in_bkt), style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer, maxLines = 2)
                    }
                }
            }
            SectionTitle(stringResource(Res.string.play_along_chords_section))
            CardGrid(PlayAlongCatalog.chordTracks.size) { width ->
                PlayAlongCatalog.chordTracks.forEach { track ->
                    val chords = track.chords
                    SongCard(
                        chords.joinToString(" · ") { it.symbol }, trackTitle(track), bests[PracticeEvent.chordSongId(chords.map { it.symbol })],
                        onClick = { onChordTrack(track) }, modifier = Modifier.width(width),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            chords.take(3).forEach { ChordBox(it, Modifier.size(width = 58.dp, height = 66.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.inverseOnSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).semantics { heading() },
    )
}

/** The cards of a section, centred, as many per row as fit (at least 160 dp each, at most 230 dp). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardGrid(count: Int, content: @Composable (Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 16.dp
        val columns = ((maxWidth + gap) / (160.dp + gap)).toInt().coerceIn(1, maxOf(1, count))
        val width = minOf(230.dp, (maxWidth - gap * (columns - 1)) / columns)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(gap),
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

@Composable
private fun SongCard(
    title: String,
    subtitle: String,
    best: Int?,
    onClick: () -> Unit,
    modifier: Modifier,
    picture: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val record = best?.let { ". " + stringResource(Res.string.reward_best, it) } ?: ""
    BardoLessonCard(
        title = title,
        subtitle = subtitle,
        description = "$title. $subtitle$record",
        clickLabel = stringResource(Res.string.play_along_open, subtitle.takeIf { title.contains('·') } ?: title),
        onClick = onClick,
        modifier = modifier,
        picture = { picture() },
    ) {
        if (best != null) {
            RecordStars(best, ink = colors.onTertiaryContainer, emptyStar = colors.onTertiaryContainer.copy(alpha = 0.45f))
        } else {
            Text(stringResource(Res.string.chord_list_not_started), style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer)
        }
    }
}
