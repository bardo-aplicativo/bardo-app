package app.bardo.learner.profile

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Keeps the personalization answers of one account in a small JSON file on the phone.
 *
 * Writes go through a temporary file, like [app.bardo.learner.FileLearnerStore], so a crash
 * mid-write never leaves half a file behind. A damaged file counts as "not answered yet".
 */
class FilePersonalizationStore(private val file: File) : PersonalizationStore {

    @Synchronized
    override fun load(): Map<String, String>? {
        if (!file.exists()) return null
        return try {
            Json.parseToJsonElement(file.readText()).jsonObject
                .getValue(ANSWERS).jsonObject
                .mapValues { it.value.jsonPrimitive.content }
        } catch (e: Exception) {
            null
        }
    }

    @Synchronized
    override fun save(answers: Map<String, String>) = write(answers, synced = false)

    @Synchronized
    override fun isSynced(): Boolean = try {
        file.exists() && Json.parseToJsonElement(file.readText()).jsonObject[SYNCED]?.jsonPrimitive?.content == "true"
    } catch (e: Exception) {
        false
    }

    @Synchronized
    override fun markSynced() {
        val answers = load() ?: return
        write(answers, synced = true)
    }

    private fun write(answers: Map<String, String>, synced: Boolean) {
        val root = JsonObject(
            mapOf(
                VERSION to JsonPrimitive(FORMAT_VERSION),
                ANSWERS to JsonObject(answers.mapValues { JsonPrimitive(it.value) }),
                SYNCED to JsonPrimitive(synced),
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
        const val ANSWERS = "answers"

        /** The answers are also on the server. Files written before 2026-12-05 have no such field: not yet. */
        const val SYNCED = "synced"
    }
}
