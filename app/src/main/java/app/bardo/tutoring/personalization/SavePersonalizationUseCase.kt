package app.bardo.tutoring.personalization

import android.content.Context
import app.bardo.learner.profile.PersonalizationStore
import app.bardo.learner.profile.PersonalizationStores
import app.bardo.learner.sync.PersonalizationRemote
import app.bardo.learner.sync.SupabasePersonalizationRemote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** How long to wait for the server before leaving the answers to be sent later. */
private const val SERVER_TIMEOUT_MILLIS = 8_000L

/**
 * Saves the answers to "Personalizando o Bardo": first on the phone, then on the server (since
 * 2026-12-05). Without internet they stay on the phone and [GetPersonalizationUseCase] sends them later.
 */
class SavePersonalizationUseCase(
    private val store: PersonalizationStore,
    private val remote: PersonalizationRemote? = null,
) {
    suspend operator fun invoke(answers: PersonalizationAnswers) = withContext(Dispatchers.IO) {
        val stored = answers.toStored()
        store.save(stored)
        if (remote != null) {
            val sent = withTimeoutOrNull(SERVER_TIMEOUT_MILLIS) { runCatching { remote.save(stored) }.getOrDefault(false) }
            if (sent == true) store.markSynced()
        }
    }

    companion object {
        /** The answers of the account that is signed in, found by its e-mail. */
        fun forAccount(context: Context, email: String) = SavePersonalizationUseCase(
            PersonalizationStores.forAccount(context, email),
            SupabasePersonalizationRemote.instance,
        )
    }
}
