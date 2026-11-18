package app.bardo.learner.sync

import android.content.Context
import app.bardo.account.BardoSupabase
import app.bardo.learner.FileLearnerStore
import app.bardo.learner.LearnerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Where the app gets the learner model of the signed-in account. Each account has its own file on
 * the phone (files/learner/<account id>.json), so two people sharing a phone never mix progress.
 */
object LearnerServices {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val uploader by lazy { SupabaseAttemptUploader(BardoSupabase.client) }
    private val sessions = mutableMapOf<String, LearnerSession>()

    /** The learner model of the signed-in account, or null if nobody is signed in. */
    suspend fun forSignedInUser(context: Context): LearnerSession? {
        val userId = uploader.currentUserId() ?: return null
        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            synchronized(sessions) {
                sessions.getOrPut(userId) {
                    val store = FileLearnerStore(File(appContext.filesDir, "learner/$userId.json"))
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
