package app.bardo.learner.lesson

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.storage.TextFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Keeps the tutorial marks of one account in a small JSON file on the phone, like
 * [FileLessonProgressStore]: writes go through a temporary file and a damaged file counts as
 * "nothing done yet".
 */
class FileTutorialProgressStore(private val file: TextFile) : TutorialProgressStore {

    private val guard = newGuard()

    override fun marks(): Set<String> = guard.guarded {
        if (!file.exists()) return emptySet()
        return try {
            Json.parseToJsonElement(file.readText()).jsonObject
                .getValue(MARKS).jsonArray
                .map { it.jsonPrimitive.content }
                .toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    override fun add(mark: String) = guard.guarded {
        val all = marks() + mark
        val root = JsonObject(
            mapOf(
                VERSION to JsonPrimitive(FORMAT_VERSION),
                MARKS to JsonArray(all.sorted().map { JsonPrimitive(it) }),
            ),
        )
        file.writeAtomically(root.toString())
    }

    private companion object {
        const val FORMAT_VERSION = 1
        const val VERSION = "version"
        const val MARKS = "marks"
    }
}
