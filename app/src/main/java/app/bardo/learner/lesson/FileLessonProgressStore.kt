package app.bardo.learner.lesson

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Keeps the completed lessons of one account in a small JSON file on the phone. Writes go through a
 * temporary file, like the other learner files; a damaged file counts as "nothing completed yet".
 */
class FileLessonProgressStore(private val file: File) : LessonProgressStore {

    @Synchronized
    override fun completed(): Set<Int> {
        if (!file.exists()) return emptySet()
        return try {
            Json.parseToJsonElement(file.readText()).jsonObject
                .getValue(COMPLETED).jsonArray
                .map { it.jsonPrimitive.int }
                .toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    @Synchronized
    override fun markCompleted(number: Int) {
        val all = completed() + number
        val root = JsonObject(
            mapOf(
                VERSION to JsonPrimitive(FORMAT_VERSION),
                COMPLETED to JsonArray(all.sorted().map { JsonPrimitive(it) }),
            ),
        )
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(root.toString())
        if (!temp.renameTo(file)) {
            file.delete()
            check(temp.renameTo(file)) { "could not save ${file.name}" }
        }
    }

    private companion object {
        const val FORMAT_VERSION = 1
        const val VERSION = "version"
        const val COMPLETED = "completed"
    }
}
