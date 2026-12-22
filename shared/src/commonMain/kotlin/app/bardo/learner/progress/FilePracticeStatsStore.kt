package app.bardo.learner.progress

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.storage.TextFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Keeps the [PracticeStats] of one account in a small JSON file, like the lesson progress: writes go
 * through a temporary file and a damaged file counts as "nothing yet".
 */
class FilePracticeStatsStore(private val file: TextFile) : PracticeStatsStore {

    private val guard = newGuard()

    override fun load(): PracticeStats = guard.guarded {
        if (!file.exists()) return PracticeStats()
        return try {
            val root = Json.parseToJsonElement(file.readText()).jsonObject
            PracticeStats(
                xp = root[XP]?.jsonPrimitive?.int ?: 0,
                days = root[DAYS]?.jsonArray?.map { it.jsonPrimitive.content }?.toSet() ?: emptySet(),
                achievements = root[ACHIEVEMENTS]?.jsonArray?.map { it.jsonPrimitive.content }?.toSet() ?: emptySet(),
                bests = root[BESTS]?.jsonObject?.mapValues { it.value.jsonPrimitive.int } ?: emptyMap(),
                dayXp = root[DAY_XP]?.jsonObject?.mapValues { it.value.jsonPrimitive.int } ?: emptyMap(),
                challengeDays = root[CHALLENGE_DAYS]?.jsonArray?.map { it.jsonPrimitive.content }?.toSet() ?: emptySet(),
            )
        } catch (e: Exception) {
            PracticeStats()
        }
    }

    override fun save(stats: PracticeStats) = guard.guarded {
        val root = JsonObject(
            mapOf(
                VERSION to JsonPrimitive(FORMAT_VERSION),
                XP to JsonPrimitive(stats.xp),
                DAYS to JsonArray(stats.days.sorted().map { JsonPrimitive(it) }),
                ACHIEVEMENTS to JsonArray(stats.achievements.sorted().map { JsonPrimitive(it) }),
                BESTS to JsonObject(stats.bests.entries.sortedBy { it.key }.associate { it.key to JsonPrimitive(it.value) }),
                DAY_XP to JsonObject(stats.dayXp.entries.sortedBy { it.key }.associate { it.key to JsonPrimitive(it.value) }),
                CHALLENGE_DAYS to JsonArray(stats.challengeDays.sorted().map { JsonPrimitive(it) }),
            ),
        )
        file.writeAtomically(root.toString())
    }

    private companion object {
        const val FORMAT_VERSION = 1
        const val VERSION = "version"
        const val XP = "xp"
        const val DAYS = "days"
        const val ACHIEVEMENTS = "achievements"
        const val BESTS = "bests"
        const val DAY_XP = "day_xp"
        const val CHALLENGE_DAYS = "challenge_days"
    }
}
