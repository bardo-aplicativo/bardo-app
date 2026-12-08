package app.bardo.learner.sync

import app.bardo.domain.ChordCatalog
import app.bardo.learner.FileLearnerStore
import app.bardo.learner.LearnerRepository
import app.bardo.learner.LearnerTestAttempts
import app.bardo.learner.PendingAttempt
import app.bardo.learner.bkt.MasteryBand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/** Attempts made offline reach the server later, in order, in the right account. */
class LearnerSyncTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val chord = ChordCatalog.E_MINOR
    private var ids = 0
    private val store by lazy { FileLearnerStore(File(folder.root, "user-1.json")) { "id-${++ids}" } }

    /** Pretend server: records what arrived; can be offline or refuse one attempt. */
    private class FakeServer : AttemptUploader {
        var signedIn: String? = "user-1"
        var online = true
        var refuse: String? = null
        val saved = mutableListOf<Pair<String, PendingAttempt>>()

        override suspend fun currentUserId() = signedIn

        override suspend fun upload(attempt: PendingAttempt, userId: String) {
            if (!online) throw IOException("no internet")
            if (attempt.id == refuse) throw AttemptRejectedException("check constraint")
            saved += userId to attempt
        }
    }

    private val server = FakeServer()
    private val sync by lazy { LearnerSync(store, "user-1", server) }

    private fun play(n: Int) {
        val repo = LearnerRepository(store)
        repeat(n) { repo.recordAttempt(LearnerTestAttempts.correct(chord, it.toLong())) }
    }

    @Test
    fun `offline attempts wait on the phone and go later, in order`() = runBlocking {
        server.online = false
        play(3)
        assertEquals(0, sync.sendPending())
        assertEquals(3, store.pending().size)

        server.online = true
        assertEquals(3, sync.sendPending())
        assertEquals(listOf("id-1", "id-2", "id-3"), server.saved.map { it.second.id })
        assertTrue(server.saved.all { it.first == "user-1" })
        assertTrue(store.pending().isEmpty())
    }

    @Test
    fun `a failure in the middle stops there and resumes from the same attempt`() = runBlocking {
        play(3)
        var calls = 0
        val flaky = object : AttemptUploader by server {
            override suspend fun upload(attempt: PendingAttempt, userId: String) {
                if (++calls == 2) throw IOException("connection dropped")
                server.upload(attempt, userId)
            }
        }
        assertEquals(1, LearnerSync(store, "user-1", flaky).sendPending())
        assertEquals(listOf("id-2", "id-3"), store.pending().map { it.id })

        assertEquals(2, sync.sendPending())
        assertEquals(listOf("id-1", "id-2", "id-3"), server.saved.map { it.second.id })
    }

    @Test
    fun `a failed request in the browser (kotlin Error, not Exception) keeps the attempts for later`() = runBlocking {
        play(2)
        val browserOffline = object : AttemptUploader by server {
            override suspend fun upload(attempt: PendingAttempt, userId: String) {
                throw Error("Fail to fetch") // what Ktor throws in the browser without internet
            }
        }
        assertEquals(0, LearnerSync(store, "user-1", browserOffline).sendPending())
        assertEquals(listOf("id-1", "id-2"), store.pending().map { it.id })

        assertEquals(2, sync.sendPending())
    }

    @Test
    fun `nothing is sent when another account or nobody is signed in`() = runBlocking {
        play(2)
        server.signedIn = "user-2"
        assertEquals(0, sync.sendPending())
        server.signedIn = null
        assertEquals(0, sync.sendPending())
        assertTrue(server.saved.isEmpty())
        assertEquals(2, store.pending().size)
    }

    @Test
    fun `a refused attempt does not block the ones after it`() = runBlocking {
        play(3)
        server.refuse = "id-2"
        assertEquals(2, sync.sendPending())
        assertEquals(listOf("id-1", "id-3"), server.saved.map { it.second.id })
        assertEquals(listOf("id-2"), store.rejected().map { it.id })
        assertTrue(store.pending().isEmpty())
    }

    @Test
    fun `the session gives the band at once and sends in the background`() {
        server.online = false
        val session = LearnerSession(LearnerRepository(store), sync, CoroutineScope(Dispatchers.Unconfined))

        // docs/bkt-faixas-e-parametros.md, offline: 4 correct -> Mastered, 1 error -> Learning.
        val bands = (0 until 4).map { session.recordAttempt(LearnerTestAttempts.correct(chord, it.toLong())) }
        assertEquals(MasteryBand.MASTERED, bands.last())
        assertEquals(MasteryBand.LEARNING, session.recordAttempt(LearnerTestAttempts.thirdStringMuted(chord, 4L)))
        assertEquals(5, store.pending().size)

        server.online = true
        session.sendPending()
        assertEquals(5, server.saved.size)
        assertEquals(0.8513, server.saved.last().second.pKnownAfter, 1e-4)
        assertTrue(store.pending().isEmpty())
    }
}
