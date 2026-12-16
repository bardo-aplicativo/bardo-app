package app.bardo.ui.practice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.gamification.Achievement
import app.bardo.tutoring.gamification.Reward
import app.bardo.ui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The points of a pass, on the result screen (gamification, 2026-12-16): "+145 XP" counting up, the
 * level with its bar, the days in a row and the achievements just won. Presentation only.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun RewardCard(reward: Reward, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val counted = remember(reward) { Animatable(0f) }
    LaunchedEffect(reward) { counted.animateTo(reward.xp.toFloat(), tween(900)) }
    val level = remember(reward) { Animatable(0f) }
    LaunchedEffect(reward) { level.animateTo(reward.levelProgress, tween(1100)) }
    val description = stringResource(Res.string.reward_description, reward.xp, reward.level, reward.daysInARow)
    Column(
        modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .padding(16.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.reward_xp, counted.value.toInt()),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
            )
            if (reward.levelUp) Pill(stringResource(Res.string.reward_level_up, reward.level))
            if (reward.daysInARow > 1) Pill(stringResource(Res.string.reward_days, reward.daysInARow))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(Res.string.reward_level, reward.level), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            LinearProgressIndicator(
                progress = { level.value },
                modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(50)),
                color = colors.secondary,
                trackColor = colors.surfaceVariant,
            )
        }
        if (reward.newAchievements.isNotEmpty()) {
            Text(stringResource(Res.string.reward_new_achievements), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reward.newAchievements.forEach { AchievementBadge(it) }
            }
        }
    }
}

@Composable
private fun Pill(text: String) {
    val colors = MaterialTheme.colorScheme
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = colors.onSecondary,
        modifier = Modifier.background(colors.secondary, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** One achievement: a star and its name. */
@Composable
fun AchievementBadge(achievement: Achievement, unlocked: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .background(if (unlocked) colors.tertiaryContainer else colors.surfaceVariant, RoundedCornerShape(50))
            .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painterResource(if (unlocked) Res.drawable.ic_star_filled else Res.drawable.ic_star_outline),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Text(
            stringResource(achievement.nameRes),
            style = MaterialTheme.typography.labelLarge,
            color = if (unlocked) colors.inverseOnSurface else colors.onSurfaceVariant,
        )
    }
}

/** The name of an achievement, from strings.xml. */
val Achievement.nameRes: StringResource
    get() = when (this) {
        Achievement.FIRST_SONG -> Res.string.achievement_first_song
        Achievement.PERFECT -> Res.string.achievement_perfect
        Achievement.CHORD_CHANGER -> Res.string.achievement_chord_changer
        Achievement.MELODIST -> Res.string.achievement_melodist
        Achievement.STREAK_10 -> Res.string.achievement_streak_10
        Achievement.DAYS_3 -> Res.string.achievement_days_3
        Achievement.DAYS_7 -> Res.string.achievement_days_7
        Achievement.LEVEL_5 -> Res.string.achievement_level_5
    }
