package app.bardo.learner

import app.bardo.domain.audio.StringErrorType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import java.io.File
import java.util.UUID

/**
 * The learner model of one account, kept in a file on the phone: P(L) per chord and the attempts not
 * yet sent to the server. Nothing is lost when the app closes or there is no internet; the sync
 * (app.bardo.learner.sync) sends the queue when it can.
 *
 * Every change rewrites the whole file through a temporary file, so a crash mid-write never leaves
 * half a file behind.
 */
class FileLearnerStore(
    private val file: File,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : LearnerStore, PendingAttemptQueue {

    private val mastery = mutableMapOf<String, Double>()
    private val queue = mutableListOf<PendingAttempt>()
    private val rejected = mutableListOf<PendingAttempt>()

    init {
        load()
    }

    @Synchronized
    override fun pKnown(chordId: String): Double? = mastery[chordId]

    @Synchronized
    override fun save(record: AttemptRecord, pKnownAfter: Double) {
        mastery[record.chordId] = pKnownAfter
        queue += PendingAttempt(newId(), record, pKnownAfter)
        write()
    }

    @Synchronized
    override fun pending(): List<PendingAttempt> = queue.toList()

    @Synchronized
    override fun markSent(id: String) {
        if (queue.removeAll { it.id == id }) write()
    }

    @Synchronized
    override fun markRejected(id: String) {
        val attempt = queue.firstOrNull { it.id == id } ?: return
        queue.remove(attempt)
        rejected += attempt
        write()
    }

    /** Attempts the server refused for good, kept to find out why. */
    @Synchronized
    fun rejected(): List<PendingAttempt> = rejected.toList()

    private fun load() {
        if (!file.exists()) return
        try {
            val root = Json.parseToJsonElement(file.readText()).jsonObject
            root.getValue("mastery").jsonObject.forEach { (chord, p) -> mastery[chord] = p.jsonPrimitive.double }
            root.getValue("pending").jsonArray.mapTo(queue) { pendingFrom(it.jsonObject) }
            root["rejected"]?.jsonArray?.mapTo(rejected) { pendingFrom(it.jsonObject) }
        } catch (e: Exception) {
            // A damaged file must not stop the app. Keep it aside for inspection and start over.
            mastery.clear()
            queue.clear()
            rejected.clear()
            file.renameTo(File(file.parentFile, "${file.name}.damaged-${System.currentTimeMillis()}"))
        }
    }

    private fun write() {
        val root = buildJsonObject {
            put("version", FORMAT_VERSION)
            put("mastery", JsonObject(mastery.mapValues { JsonPrimitive(it.value) }))
            put("pending", JsonArray(queue.map(::pendingJson)))
            put("rejected", JsonArray(rejected.map(::pendingJson)))
        }
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(root.toString())
        if (!temp.renameTo(file)) {
            file.delete()
            check(temp.renameTo(file)) { "could not save ${file.name}" }
        }
    }

    private fun pendingJson(p: PendingAttempt): JsonObject = buildJsonObject {
        put("id", p.id)
        put("pKnownAfter", p.pKnownAfter)
        put("chordId", p.record.chordId)
        put("correct", p.record.correct)
        put("attemptedAtMillis", p.record.attemptedAtMillis)
        put("strings", buildJsonArray {
            p.record.strings.forEach { s ->
                add(buildJsonObject {
                    put("stringNumber", s.stringNumber)
                    put("firstResultCorrect", s.firstResultCorrect)
                    put("errorType", s.errorType?.name)
                    put("heardHz", s.heardHz)
                    put("expectedHz", s.expectedHz)
                    put("repeated", s.repeated)
                    put("skipped", s.skipped)
                })
            }
        })
    }

    private fun pendingFrom(o: JsonObject) = PendingAttempt(
        id = o.getValue("id").jsonPrimitive.content,
        pKnownAfter = o.getValue("pKnownAfter").jsonPrimitive.double,
        record = AttemptRecord(
            chordId = o.getValue("chordId").jsonPrimitive.content,
            correct = o.getValue("correct").jsonPrimitive.boolean,
            attemptedAtMillis = o.getValue("attemptedAtMillis").jsonPrimitive.long,
            strings = o.getValue("strings").jsonArray.map { e ->
                val s = e.jsonObject
                StringResultRecord(
                    stringNumber = s.getValue("stringNumber").jsonPrimitive.int,
                    firstResultCorrect = s.nullable("firstResultCorrect")?.booleanOrNull,
                    errorType = s.nullable("errorType")?.content?.let(StringErrorType::valueOf),
                    heardHz = s.nullable("heardHz")?.doubleOrNull,
                    expectedHz = s.getValue("expectedHz").jsonPrimitive.double,
                    repeated = s.getValue("repeated").jsonPrimitive.boolean,
                    skipped = s.getValue("skipped").jsonPrimitive.boolean,
                )
            },
        ),
    )

    private fun JsonObject.nullable(key: String): JsonPrimitive? =
        (this[key] as JsonElement?)?.takeUnless { it is JsonNull }?.jsonPrimitive

    private companion object {
        const val FORMAT_VERSION = 1
    }
}
