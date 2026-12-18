package app.bardo.ui.playalong

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.domain.ChordCatalog
import app.bardo.tutoring.lesson.ChordVariations
import app.bardo.tutoring.lesson.ChordVariations.Kind
import app.bardo.ui.practice.chordName
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.beat_pattern_description
import app.bardo.ui.resources.beat_pattern_rest
import app.bardo.ui.resources.beat_pattern_strum
import app.bardo.ui.resources.variation_em_e
import app.bardo.ui.resources.variation_em_e_hint
import app.bardo.ui.resources.variation_neighbour
import app.bardo.ui.resources.variation_pair_hint
import app.bardo.ui.resources.variation_pair_subtitle
import app.bardo.ui.resources.variation_seventh
import app.bardo.ui.resources.variation_em_half
import app.bardo.ui.resources.variation_em_half_hint
import app.bardo.ui.resources.variation_em_half_subtitle
import app.bardo.ui.resources.variation_em_long
import app.bardo.ui.resources.variation_em_long_hint
import app.bardo.ui.resources.variation_em_long_subtitle
import app.bardo.ui.resources.variation_em_waltz
import app.bardo.ui.resources.variation_em_waltz_hint
import app.bardo.ui.resources.variation_em_waltz_subtitle
import org.jetbrains.compose.resources.stringResource

/** The words of a lesson variation (2026-12-18): its name, a line for its card and what it asks for. */
class VariationWords(val name: String, val subtitle: String, val hint: String)

/** The words of [track] when it is a variation of a chord lesson ([ChordVariations]), or null. */
@Composable
fun variationWords(track: ChordTrack): VariationWords? {
    val v = ChordVariations.byTrackId(track.id) ?: return null
    val partner = v.partner
    val pairSubtitle = partner?.let { stringResource(Res.string.variation_pair_subtitle, chordName(v.chord), chordName(it)) }
    return when (v.kind) {
        Kind.LONG -> VariationWords(stringResource(Res.string.variation_em_long), stringResource(Res.string.variation_em_long_subtitle), stringResource(Res.string.variation_em_long_hint))
        Kind.HALF -> VariationWords(stringResource(Res.string.variation_em_half), stringResource(Res.string.variation_em_half_subtitle), stringResource(Res.string.variation_em_half_hint))
        Kind.WALTZ -> VariationWords(stringResource(Res.string.variation_em_waltz), stringResource(Res.string.variation_em_waltz_subtitle), stringResource(Res.string.variation_em_waltz_hint))
        Kind.MINOR_MAJOR -> VariationWords(
            stringResource(Res.string.variation_em_e), pairSubtitle.orEmpty(),
            // Mi menor to Mi maior has its own words: one finger, said exactly.
            stringResource(if (v.chord.id == ChordCatalog.E_MINOR.id) Res.string.variation_em_e_hint else Res.string.variation_pair_hint),
        )
        Kind.SEVENTH -> VariationWords(stringResource(Res.string.variation_seventh), pairSubtitle.orEmpty(), stringResource(Res.string.variation_pair_hint))
        Kind.NEIGHBOUR -> VariationWords(stringResource(Res.string.variation_neighbour), pairSubtitle.orEmpty(), stringResource(Res.string.variation_pair_hint))
    }
}

/**
 * One bar of [track]'s rhythm, as dots: a full dot on each beat that asks for a strum, a ring on each
 * beat that is only counted. Read by TalkBack as "Ritmo: toca, conta, toca, conta".
 */
@Composable
fun BeatPattern(track: ChordTrack, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val strum = stringResource(Res.string.beat_pattern_strum)
    val rest = stringResource(Res.string.beat_pattern_rest)
    val spoken = (0 until track.beatsPerBar).joinToString(", ") { if (it in track.strumBeats) strum else rest }
    val description = stringResource(Res.string.beat_pattern_description, spoken)
    Row(
        modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(track.beatsPerBar) { beat ->
            val played = beat in track.strumBeats
            Canvas(Modifier.size(14.dp)) {
                val r = size.minDimension / 2
                if (played) drawCircle(ink, r) else drawCircle(ink, r - 1.5.dp.toPx(), center = Offset(r, r), style = Stroke(2.dp.toPx()))
            }
        }
    }
}
