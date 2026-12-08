package app.bardo.learner.sync

import app.bardo.account.BardoSupabase
import app.bardo.concurrency.guarded
import app.bardo.concurrency.ioDispatcher
import app.bardo.concurrency.newGuard
import app.bardo.learner.FileLearnerStore
import app.bardo.learner.LearnerRepository
import app.bardo.platform.BardoDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext

/**
 * Where the app gets the learner model of the signed-in account. Each account has its own file on
 * the device (files/learner/<account id>.json on the phone), so two people sharing a phone never mix progress.
 */
object LearnerServices {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val uploader by lazy { SupabaseAttemptUploader(BardoSupabase.client) }
    private val sessions = mutableMapOf<String, LearnerSession>()
    private val guard = newGuard()

    /** The learner model of the signed-in account, or null if nobody is signed in. */
    suspend fun forSignedInUser(): LearnerSession? {
        val userId = uploader.currentUserId() ?: return null
        return withContext(ioDispatcher) {
            guard.guarded {
                sessions.getOrPut(userId) {
                    val store = FileLearnerStore(BardoDevice.learnerFiles.file("$userId.json"))
                    LearnerSession(
                        repository = LearnerRepository(store),
                        sync = LearnerSync(store, userId, uploader),
                        scope = scope,
                    )
                }
            }
        }
    }
}
