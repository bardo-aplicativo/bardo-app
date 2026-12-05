package app.bardo.tutoring.personalization

import android.content.Context
import app.bardo.learner.profile.PersonalizationStore
import app.bardo.learner.profile.PersonalizationStores
import app.bardo.learner.sync.PersonalizationRemote
import app.bardo.learner.sync.SupabasePersonalizationRemote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** How long to wait for the server before deciding without it. */
private const val SERVER_TIMEOUT_MILLIS = 8_000L

/**
 * Reads the answers to "Personalizando o Bardo" of an account. No answers means the student has not
 * been through the questionnaire yet: it is their first time.
 *
 * Since 2026-12-05 the answers are also on the server: on a new version of the app, or another phone,
 * the answers come from there and are kept on the phone, so the questionnaire is not asked again.
 * Answers saved on the phone that never reached the server (no internet then) are sent now.
 * Without internet, the phone's copy decides, as before.
 */
class GetPersonalizationUseCase(
    private val store: PersonalizationStore,
    private val remote: PersonalizationRemote? = null,
) {
    suspend operator fun invoke(): PersonalizationAnswers? = withContext(Dispatchers.IO) {
        val local = store.load()
        if (local != null) {
            if (remote != null && !store.isSynced()) {
                val sent = withTimeoutOrNull(SERVER_TIMEOUT_MILLIS) { runCatching { remote.save(local) }.getOrDefault(false) }
                if (sent == true) store.markSynced()
            }
            return@withContext PersonalizationAnswers.fromStored(local)
        }
        val fromServer = remote?.let { server ->
            withTimeoutOrNull(SERVER_TIMEOUT_MILLIS) { runCatching { server.fetch() }.getOrNull() }
        } ?: return@withContext null
        val answers = PersonalizationAnswers.fromStored(fromServer) ?: return@withContext null
        store.save(fromServer)
        store.markSynced()
        answers
    }

    companion object {
        fun forAccount(context: Context, email: String) = GetPersonalizationUseCase(
            PersonalizationStores.forAccount(context, email),
            SupabasePersonalizationRemote.instance,
        )
    }
}
