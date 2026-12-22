package app.bardo.tutoring.gamification

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * How many points each thing is worth, the levels and the days in a row (decided on 2026-12-16, to
 * make practising feel like a game). **Provisional** numbers: change only here. Nothing here reads
 * or changes the BKT.
 */
object XpRules {
    /** Each beat or note right and in time. */
    const val PER_RIGHT = 10

    /** Each string right on the first try. */
    const val PER_STRING = 10

    /** Finishing a pass, right or not: trying counts. */
    const val FINISHED = 20

    /** A right pass (80%, as in the BKT attempt). */
    const val CORRECT_BONUS = 50

    /** Every beat or note right. */
    const val PERFECT_BONUS = 50

    /** The first practice of the day. */
    const val FIRST_OF_DAY = 25

    /** Bonus for one star in today's challenge song, once a day ([app.bardo.tutoring.lesson.SongPath.dailyChallenge]). */
    const val DAILY_CHALLENGE = 30

    /** Points a day for the daily goal (provisional). */
    const val DAILY_GOAL = 100

    /** How many recent days of points are kept for the daily goal. */
    const val DAYS_KEPT = 14

    /** Points to go up one level. */
    const val PER_LEVEL = 300

    fun xpFor(event: PracticeEvent): Int = when (event) {
        is PracticeEvent.PlayAlong -> FINISHED + event.right * PER_RIGHT +
            (if (event.correct) CORRECT_BONUS else 0) +
            (if (event.total > 0 && event.right == event.total) PERFECT_BONUS else 0)
        is PracticeEvent.StringPass -> FINISHED + event.right * PER_STRING +
            (if (event.correct) CORRECT_BONUS else 0)
    }

    /** The least percent for 1 and 2 stars; 3 stars is everything right (provisional). */
    const val ONE_STAR_PERCENT = 50
    const val TWO_STARS_PERCENT = 80

    /** 0 to 3 stars for a play-along pass, by the percent right and in time. */
    fun starsFor(event: PracticeEvent.PlayAlong): Int =
        if (event.total > 0 && event.right == event.total) 3 else starsForPercent(event.percent)

    /** The stars of a score in percent (100: 3 stars). */
    fun starsForPercent(percent: Int): Int = when {
        percent >= 100 -> 3
        percent >= TWO_STARS_PERCENT -> 2
        percent >= ONE_STAR_PERCENT -> 1
        else -> 0
    }

    /** Level 1 from 0 points, one more every [PER_LEVEL]. */
    fun level(xp: Int): Int = 1 + xp / PER_LEVEL

    /** How far into the current level, from 0 to 1. */
    fun levelProgress(xp: Int): Float = (xp % PER_LEVEL).toFloat() / PER_LEVEL

    /** The points still missing for the next level (2026-12-18: "Faltam 40 XP para o nível 3"). */
    fun toNextLevel(xp: Int): Int = PER_LEVEL - xp % PER_LEVEL

    /** How many days the week strip on the Home shows ([lastWeek]). */
    const val WEEK_DAYS = 7

    /** The days in a row with practice, ending [today] (or yesterday, if there is none today yet). */
    fun daysInARow(days: Set<String>, today: LocalDate): Int {
        val set = days.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        var day = if (today in set) today else today.minus(DatePeriod(days = 1))
        var count = 0
        while (day in set) {
            count++
            day = day.minus(DatePeriod(days = 1))
        }
        return count
    }

    /**
     * The last [WEEK_DAYS] days, oldest first and today last: whether each one had practice
     * (the week strip on the Home, 2026-12-18). Presentation only; nothing here changes the BKT.
     */
    fun lastWeek(days: Set<String>, today: LocalDate): List<Boolean> =
        (WEEK_DAYS - 1 downTo 0).map { back -> today.minus(DatePeriod(days = back)).toString() in days }

    /** The points of each of the last [WEEK_DAYS] days, in the same order as [lastWeek] (0 = none kept). */
    fun lastWeekXp(dayXp: Map<String, Int>, today: LocalDate): List<Int> =
        (WEEK_DAYS - 1 downTo 0).map { back -> dayXp[today.minus(DatePeriod(days = back)).toString()] ?: 0 }

    /**
     * How far the student is from an achievement that counts up (days in a row, level), as
     * (now, needed); null for the achievements won in a single pass. Shown on the locked badges
     * of the Home (2026-12-18), so the student sees how close the next one is.
     */
    fun progressTo(achievement: Achievement, level: Int, daysInARow: Int): Pair<Int, Int>? = when (achievement) {
        Achievement.DAYS_3 -> daysInARow.coerceAtMost(3) to 3
        Achievement.DAYS_7 -> daysInARow.coerceAtMost(7) to 7
        Achievement.LEVEL_5 -> level.coerceAtMost(5) to 5
        else -> null
    }

    /** The achievements an event wins, given the state after it. */
    fun achievementsFor(event: PracticeEvent, level: Int, daysInARow: Int): Set<Achievement> = buildSet {
        if (event is PracticeEvent.PlayAlong) {
            add(Achievement.FIRST_SONG)
            if (event.total > 0 && event.right == event.total) add(Achievement.PERFECT)
            if (event.correct && event.kind == PracticeEvent.Kind.CHORD_TRACK) add(Achievement.CHORD_CHANGER)
            if (event.correct && event.kind == PracticeEvent.Kind.MELODY) add(Achievement.MELODIST)
            if (event.bestRun >= 10) add(Achievement.STREAK_10)
        }
        if (daysInARow >= 3) add(Achievement.DAYS_3)
        if (daysInARow >= 7) add(Achievement.DAYS_7)
        if (level >= 5) add(Achievement.LEVEL_5)
    }
}
