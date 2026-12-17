package app.bardo.ui.home

import app.bardo.tutoring.gamification.XpRules
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.gamification.Achievement
import app.bardo.tutoring.gamification.RewardUseCase
import app.bardo.ui.practice.AchievementBadge
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * The student's points on the Home (gamification, 2026-12-16): level and its bar, total points,
 * days in a row and every achievement, the ones not won yet in grey. Presentation only; nothing
 * here comes from the BKT.
 */
@Composable
fun PracticeStatsBar(summary: RewardUseCase.Summary, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val won = summary.achievements.toSet()
    val description = stringResource(
        Res.string.home_stats_description,
        summary.level, summary.totalXp, summary.daysInARow, won.size, Achievement.entries.size,
    ) + " " + stringResource(Res.string.home_daily_goal, summary.todayXp.coerceAtMost(XpRules.DAILY_GOAL), XpRules.DAILY_GOAL)
    Column(
        modifier
            .widthIn(max = 720.dp)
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
        DailyGoal(summary.todayXp, summary.dailyGoalProgress)
        // The bar gets its own line, so it keeps its width on a narrow phone.
        LinearProgressIndicator(
            progress = { summary.levelProgress },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
            color = colors.tertiary, // 7:1 against the white card (WCAG 1.4.11); yellow was 1.6:1
            trackColor = colors.surfaceVariant,
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Won first, so the student sees what they already have.
            Achievement.entries.sortedBy { it !in won }.forEach { AchievementBadge(it, unlocked = it in won) }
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
