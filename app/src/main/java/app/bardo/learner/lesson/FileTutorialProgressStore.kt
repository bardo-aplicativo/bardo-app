package app.bardo.learner.lesson

import java.io.File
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
class FileTutorialProgressStore(private val file: File) : TutorialProgressStore {

    @Synchronized
    override fun marks(): Set<String> {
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

    @Synchronized
    override fun add(mark: String) {
        val all = marks() + mark
        val root = JsonObject(
            mapOf(
                VERSION to JsonPrimitive(FORMAT_VERSION),
                MARKS to JsonArray(all.sorted().map { JsonPrimitive(it) }),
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
        const val MARKS = "marks"
    }
}
