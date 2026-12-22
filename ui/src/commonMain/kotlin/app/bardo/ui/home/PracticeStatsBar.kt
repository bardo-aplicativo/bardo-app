package app.bardo.ui.home

import app.bardo.tutoring.gamification.XpRules
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import app.bardo.ui.components.focusRing
import androidx.compose.ui.semantics.liveRegion
import app.bardo.ui.practice.howRes
import app.bardo.ui.practice.nameRes
import androidx.compose.foundation.shape.CircleShape
import kotlinx.datetime.isoDayNumber
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.bardo.ui.components.rememberFormattedString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.gamification.Achievement
import app.bardo.tutoring.gamification.RewardUseCase
import app.bardo.tutoring.lesson.SongPath
import app.bardo.ui.playalong.pathSongTitle
import app.bardo.ui.practice.AchievementBadge
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * The student's points on the Home (gamification, 2026-12-16): level and its bar, total points,
 * days in a row and every achievement, the ones not won yet in grey. Presentation only; nothing
 * here comes from the BKT.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeStatsBar(summary: RewardUseCase.Summary, modifier: Modifier = Modifier, onChallenge: (() -> Unit)? = null, maxCardWidth: Dp = 720.dp, wrapBadges: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val won = summary.achievements.toSet()
    val description = stringResource(
        Res.string.home_stats_description,
        summary.level, summary.totalXp, summary.daysInARow, won.size, Achievement.entries.size,
    ) + " " + stringResource(Res.string.home_daily_goal, summary.todayXp.coerceAtMost(XpRules.DAILY_GOAL), XpRules.DAILY_GOAL) +
        (summary.challengeSongId?.let { SongPath.byId(it) }?.let { song ->
            " " + if (summary.challengeDone) stringResource(Res.string.home_challenge_done)
            else rememberFormattedString(Res.string.home_challenge, pathSongTitle(song.track).orEmpty(), XpRules.DAILY_CHALLENGE)
        } ?: "") +
        (if (summary.week.isNotEmpty()) " " + stringResource(Res.string.home_week_description, summary.week.count { it }) else "") +
        (if (summary.weekXp.any { it > 0 }) " " + stringResource(Res.string.home_week_xp_description, summary.weekXp.sum()) else "")
    val weekLetters = stringResource(Res.string.home_week_letters).split(',')
    var chosen by remember { mutableStateOf<Achievement?>(null) }
    Column(
        modifier
            .widthIn(max = maxCardWidth)
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .padding(14.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.reward_level, summary.level),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface, // teal on white is 3.2:1, too little for this size (WCAG 1.4.3)
            )
            Text(
                stringResource(Res.string.home_stats_xp, summary.totalXp),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (summary.daysInARow > 0) {
                Text(
                    stringResource(Res.string.home_stats_days, summary.daysInARow),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSecondary,
                    modifier = Modifier.background(colors.secondary, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        val hasWeek = summary.week.size == XpRules.WEEK_DAYS && weekLetters.size == 7
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // On a wide card (a tablet or a computer), the daily goal and the week share one line, so the
            // modules below come into view sooner on a low screen (1366 × 768; 2026-12-22).
            if (hasWeek && maxWidth >= GOAL_BESIDE_WEEK_WIDTH) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Box(Modifier.weight(1f)) { DailyGoal(summary.todayXp, summary.dailyGoalProgress) }
                    Box(Modifier.width(WEEK_MAX_WIDTH)) { WeekStrip(summary.week, summary.weekXp, weekLetters) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DailyGoal(summary.todayXp, summary.dailyGoalProgress)
                    if (hasWeek) WeekStrip(summary.week, summary.weekXp, weekLetters)
                }
            }
        }
        summary.challengeSongId?.let { id -> SongPath.byId(id)?.let { DailyChallengeLine(pathSongTitle(it.track).orEmpty(), summary.challengeDone, onChallenge) } }
        // The bar gets its own line, so it keeps its width on a narrow phone.
        LinearProgressIndicator(
            progress = { summary.levelProgress },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
            color = colors.tertiary, // 7:1 against the white card (WCAG 1.4.11); yellow was 1.6:1
            trackColor = colors.surfaceVariant,
        )
        Text(
            stringResource(Res.string.reward_to_next_level, XpRules.toNextLevel(summary.totalXp), summary.level + 1),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
        // On a wide card (a tablet or a computer) every badge shows, in wrapping lines: a mouse
        // cannot drag a row sideways (2026-12-18). On a phone, one sliding line keeps the card short.
        val badges: @Composable () -> Unit = {
            // Won first, so the student sees what they already have; then the ones that count up,
            // closest first, so the next one in reach is in view on a phone.
            val progress = Achievement.entries.associateWith { XpRules.progressTo(it, summary.level, summary.daysInARow) }
            Achievement.entries
                .sortedWith(compareBy({ it !in won }, { p -> progress[p]?.let { -it.first.toFloat() / it.second } ?: 1f }))
                .forEach { a ->
                    // A thick dark ring while the keyboard is on the badge (2026-12-18, WCAG 2.4.7): yellow on the white card is 1.6:1.
                    val focus = remember { MutableInteractionSource() }
                    AchievementBadge(
                        a, unlocked = a in won, progress = progress[a],
                        modifier = Modifier
                            .focusRing(focus, RoundedCornerShape(50), colors.tertiary)
                            .clip(RoundedCornerShape(50))
                            .border(2.dp, if (a == chosen) colors.tertiary else Color.Transparent, RoundedCornerShape(50))
                            .clickable(interactionSource = focus, indication = LocalIndication.current, role = Role.Button) {
                                chosen = if (chosen == a) null else a
                            },
                    )
                }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // wrapBadges: the Home on a computer or tablet, where a mouse can't drag the row sideways even when
            // the card is narrower (a 1100 × 700 window cut "Uma semana tocando" in half; 2026-12-22).
            if (wrapBadges || maxWidth >= WRAP_BADGES_WIDTH) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { badges() }
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { badges() }
            }
        }
        // Tapping a badge says how to win it (2026-12-18; ISO 9241-110, self-descriptiveness).
        Text(
            chosen?.let { a ->
                stringResource(a.nameRes) + ": " +
                    if (a in won) stringResource(Res.string.achievement_won) else stringResource(a.howRes)
            } ?: stringResource(Res.string.achievement_tap_hint),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (chosen != null) FontWeight.Bold else FontWeight.Normal,
            color = colors.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** "Desafio do dia" on the Home (2026-12-18): today's song and its bonus, or a check once it is done. */
@Composable
private fun DailyChallengeLine(title: String, done: Boolean, onPlay: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    // Until it is done, the line opens the Tocar junto, where the challenge card is (2026-12-18).
    val playable = onPlay != null && !done
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (playable) Modifier.clickable(role = Role.Button, onClick = onPlay!!) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (done) "✓" else "+${XpRules.DAILY_CHALLENGE}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = colors.onSecondary,
            textAlign = TextAlign.Center,
            // As wide as the daily-goal ring above, so the two lines start together.
            modifier = Modifier.widthIn(min = 36.dp).background(colors.secondary, RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 4.dp),
        )
        Text(
            if (done) stringResource(Res.string.home_challenge_done)
            else rememberFormattedString(Res.string.home_challenge, title, XpRules.DAILY_CHALLENGE),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (playable) {
            Text(
                stringResource(Res.string.home_challenge_play),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onTertiary,
                modifier = Modifier.background(colors.tertiary, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

/** "Meta do dia": a small ring that fills with today's points, up to [XpRules.DAILY_GOAL]. */
@Composable
private fun DailyGoal(todayXp: Int, progress: Float) {
    val colors = MaterialTheme.colorScheme
    val done = progress >= 1f
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(36.dp),
                color = colors.tertiary,
                trackColor = colors.surfaceVariant,
                strokeWidth = 5.dp,
            )
            if (done) Text("✓", style = MaterialTheme.typography.labelLarge, color = colors.tertiary, fontWeight = FontWeight.Bold)
        }
        Text(
            if (done) stringResource(Res.string.home_daily_goal_done)
            else stringResource(Res.string.home_daily_goal, todayXp.coerceAtMost(XpRules.DAILY_GOAL), XpRules.DAILY_GOAL),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
        )
    }
}

/**
 * The last 7 days, today last (2026-12-18, like the week of practice in apps that teach by playing):
 * a filled circle with a check on each day with practice, an empty one otherwise; today has a
 * thicker ring. The check is there besides the colour (WCAG 1.4.1). Under each day, the points won
 * that day (2026-12-18), so the student sees which days counted most.
 */
@Composable
private fun WeekStrip(week: List<Boolean>, weekXp: List<Int>, letters: List<String>) {
    val colors = MaterialTheme.colorScheme
    val todayNumber = RewardUseCase.today().dayOfWeek.isoDayNumber // 1 = Monday
    // On a wide card (tablet or computer) the days stay close together, not spread across it (2026-12-18).
    Row(Modifier.widthIn(max = WEEK_MAX_WIDTH).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        week.forEachIndexed { i, practised ->
            val isToday = i == week.lastIndex
            val dayNumber = ((todayNumber - 1 - (week.lastIndex - i)) % 7 + 7) % 7
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    letters[dayNumber],
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = colors.onSurface,
                )
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (practised) colors.secondary else colors.surface)
                        .border(if (isToday) 3.dp else 1.5.dp, if (practised) colors.secondary else colors.tertiary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (practised) Text("✓", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSecondary)
                }
                val xp = weekXp.getOrNull(i) ?: 0
                Text(
                    if (xp > 0) xp.toString() else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = colors.onSurface,
                )
            }
        }
    }
}

/** From this card width on, the achievement badges wrap instead of sliding (2026-12-18). */
private val WRAP_BADGES_WIDTH = 560.dp

/** The widest the week strip gets: about seven 56 dp columns. */
private val WEEK_MAX_WIDTH = 400.dp

/** From this width inside the card, the daily goal and the week share one line (2026-12-22); at 692 dp (a 720 dp card on a tablet standing up) "XP" wrapped alone. */
private val GOAL_BESIDE_WEEK_WIDTH = 720.dp
