package app.bardo.ui.practice

import app.bardo.ui.platform.reduceMotion
import kotlin.random.Random
import app.bardo.ui.theme.FretboardColors
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.gamification.Achievement
import app.bardo.tutoring.gamification.Reward
import app.bardo.tutoring.gamification.XpRules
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
    val still = reduceMotion()
    val counted = remember(reward) { Animatable(if (still) reward.xp.toFloat() else 0f) }
    LaunchedEffect(reward) { counted.animateTo(reward.xp.toFloat(), tween(900)) }
    val level = remember(reward) { Animatable(if (still) reward.levelProgress else 0f) }
    LaunchedEffect(reward) { level.animateTo(reward.levelProgress, tween(1100)) }
    val stars = reward.stars?.let { stringResource(Res.string.reward_stars, it) + ". " } ?: ""
    val record = if (reward.newRecord) stringResource(Res.string.reward_new_record) + " " else ""
    val description = stars + record + stringResource(Res.string.reward_description, reward.xp, reward.level, reward.daysInARow)
    // Confetti over the card for the big moments: a new level, a new record or 3 stars.
    val celebrate = !still && (reward.levelUp || reward.newRecord || reward.stars == 3 || reward.dailyGoalReached || reward.challengeDone || reward.streakExtended)
    val confetti = remember(reward) { Animatable(if (celebrate) 0f else 1f) }
    LaunchedEffect(reward) { if (celebrate) confetti.animateTo(1f, tween(CONFETTI_MILLIS, easing = LinearEasing)) }
    val confettiColors = listOf(colors.secondary, colors.primary, colors.tertiary, FretboardColors.toPlay)
    Column(
        modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .drawWithContent {
                drawContent()
                if (confetti.value < 1f) drawConfetti(confetti.value, confettiColors)
            }
            .padding(16.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        reward.stars?.let { PassStars(it) }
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
            if (reward.streakExtended) Pill(stringResource(Res.string.reward_streak_extended, reward.daysInARow))
            else if (reward.daysInARow > 1) Pill(stringResource(Res.string.reward_days, reward.daysInARow))
            if (reward.dailyGoalReached) Pill(stringResource(Res.string.reward_daily_goal))
            if (reward.challengeDone) Pill(stringResource(Res.string.reward_challenge_done, XpRules.DAILY_CHALLENGE))
            if (reward.newRecord) Pill(stringResource(Res.string.reward_new_record))
            else reward.bestPercent?.let {
                // Short of the record (2026-12-18): say by how much, so the next pass has a clear target.
                val text = reward.shortOfRecord?.let { short -> stringResource(Res.string.reward_short_of_record, short, it) }
                    ?: stringResource(Res.string.reward_best, it)
                Text(text, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(Res.string.reward_level, reward.level), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            LinearProgressIndicator(
                progress = { level.value },
                modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(50)),
                color = colors.tertiary, // 7:1 against the white card (WCAG 1.4.11); yellow was 1.6:1
                trackColor = colors.surfaceVariant,
            )
        }
        Text(
            stringResource(Res.string.reward_to_next_level, XpRules.toNextLevel(reward.totalXp), reward.level + 1),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
        // Today's goal after the pass (2026-12-18), until it is reached: a nudge to play once more.
        if (reward.todayXp < XpRules.DAILY_GOAL) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(Res.string.home_daily_goal, reward.todayXp, XpRules.DAILY_GOAL),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                )
                LinearProgressIndicator(
                    progress = { reward.todayXp.toFloat() / XpRules.DAILY_GOAL },
                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)),
                    color = colors.tertiary,
                    trackColor = colors.surfaceVariant,
                )
            }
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

/** Pieces of paper falling and turning over the card; [t] goes from 0 to 1. */
private fun DrawScope.drawConfetti(t: Float, palette: List<Color>) {
    val random = Random(7)
    repeat(CONFETTI_PIECES) { i ->
        val startX = random.nextFloat() * size.width
        val drift = (random.nextFloat() - 0.5f) * size.width * 0.3f
        val delay = random.nextFloat() * 0.35f
        val p = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (p <= 0f) return@repeat
        val y = -12f + p * (size.height + 24f)
        val x = startX + drift * p
        val w = (6f + random.nextFloat() * 6f) * density
        rotate(degrees = 360f * p * (1 + i % 3), pivot = Offset(x, y)) {
            drawRect(
                palette[i % palette.size].copy(alpha = 1f - p * p),
                topLeft = Offset(x - w / 2, y - w / 4),
                size = Size(w, w / 2),
            )
        }
    }
}

private const val CONFETTI_PIECES = 40
private const val CONFETTI_MILLIS = 1800

/** Three big stars that pop in one after the other, as many lit as the pass earned. */
@Composable
private fun PassStars(stars: Int) {
    val description = stringResource(Res.string.reward_stars, stars)
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        repeat(3) { i ->
            val still = reduceMotion()
            val pop = remember(stars) { Animatable(if (still) 1f else 0f) }
            LaunchedEffect(stars) {
                if (still) return@LaunchedEffect
                delay(250L + 300L * i)
                pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
            }
            Image(
                painterResource(if (i < stars) Res.drawable.ic_star_filled else Res.drawable.ic_star_outline),
                contentDescription = null,
                // An unlit star in grey, so it still shows on the white card (WCAG 1.4.11).
                colorFilter = if (i < stars) null else ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.size(if (i == 1) 52.dp else 42.dp).scale(pop.value),
            )
        }
    }
}

/** One achievement: a star and its name. */
@Composable
fun AchievementBadge(achievement: Achievement, unlocked: Boolean = true, progress: Pair<Int, Int>? = null, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val name = stringResource(achievement.nameRes)
    val toGo = progress?.takeIf { !unlocked }
    val spoken = toGo?.let { stringResource(Res.string.achievement_progress_spoken, name, it.first, it.second) }
    Row(
        modifier
            .then(if (spoken != null) Modifier.semantics(mergeDescendants = true) { contentDescription = spoken } else Modifier)
            .background(if (unlocked) colors.tertiaryContainer else colors.surfaceVariant, RoundedCornerShape(50))
            .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painterResource(if (unlocked) Res.drawable.ic_star_filled else Res.drawable.ic_star_outline),
            contentDescription = null,
            colorFilter = if (unlocked) null else ColorFilter.tint(colors.onSurfaceVariant), // visible on grey (WCAG 1.4.11)
            modifier = Modifier.size(20.dp),
        )
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            color = if (unlocked) colors.inverseOnSurface else colors.onSurfaceVariant,
        )
        // How close a badge that counts up is (2026-12-18): "1/3", in bold, after the name.
        toGo?.let {
            Text(
                "${it.first}/${it.second}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** How to win an achievement, from strings.xml (shown when its badge is tapped on the Home). */
val Achievement.howRes: StringResource
    get() = when (this) {
        Achievement.FIRST_SONG -> Res.string.achievement_first_song_how
        Achievement.PERFECT -> Res.string.achievement_perfect_how
        Achievement.CHORD_CHANGER -> Res.string.achievement_chord_changer_how
        Achievement.MELODIST -> Res.string.achievement_melodist_how
        Achievement.STREAK_10 -> Res.string.achievement_streak_10_how
        Achievement.DAYS_3 -> Res.string.achievement_days_3_how
        Achievement.DAYS_7 -> Res.string.achievement_days_7_how
        Achievement.LEVEL_5 -> Res.string.achievement_level_5_how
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
