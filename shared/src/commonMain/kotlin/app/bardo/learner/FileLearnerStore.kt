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
import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.storage.TextFile
import app.bardo.storage.newRandomId
import app.bardo.time.currentTimeMillis

/**
 * The learner model of one account, kept in a file on the phone: P(L) per chord and the attempts not
 * yet sent to the server. Nothing is lost when the app closes or there is no internet; the sync
 * (app.bardo.learner.sync) sends the queue when it can.
 *
 * Every change rewrites the whole file through a temporary file, so a crash mid-write never leaves
 * half a file behind.
 */
class FileLearnerStore(
    private val file: TextFile,
    private val newId: () -> String = { newRandomId() },
) : LearnerStore, PendingAttemptQueue {

    private val guard = newGuard()

    private val mastery = mutableMapOf<String, Double>()
    private val queue = mutableListOf<PendingAttempt>()
    private val rejected = mutableListOf<PendingAttempt>()

    init {
        load()
    }

    override fun pKnown(chordId: String): Double? = guard.guarded { mastery[chordId] }

    override fun save(record: AttemptRecord, pKnownAfter: Double) = guard.guarded {
        mastery[record.chordId] = pKnownAfter
        queue += PendingAttempt(newId(), record, pKnownAfter)
        write()
    }

    override fun pending(): List<PendingAttempt> = guard.guarded { queue.toList() }

    override fun markSent(id: String) = guard.guarded {
        if (queue.removeAll { it.id == id }) write()
    }

    override fun markRejected(id: String) = guard.guarded {
        val attempt = queue.firstOrNull { it.id == id } ?: return@guarded
        queue.remove(attempt)
        rejected += attempt
        write()
    }

    /** Attempts the server refused for good, kept to find out why. */
    fun rejected(): List<PendingAttempt> = guard.guarded { rejected.toList() }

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
            file.setAside("damaged-${currentTimeMillis()}")
        }
    }

    private fun write() {
        val root = buildJsonObject {
            put("version", FORMAT_VERSION)
            put("mastery", JsonObject(mastery.mapValues { JsonPrimitive(it.value) }))
            put("pending", JsonArray(queue.map(::pendingJson)))
            put("rejected", JsonArray(rejected.map(::pendingJson)))
        }
        file.writeAtomically(root.toString())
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
