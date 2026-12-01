package app.bardo.tutoring.personalization

import android.content.Context
import app.bardo.learner.profile.PersonalizationStore
import app.bardo.learner.profile.PersonalizationStores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the answers to "Personalizando o Bardo" saved for an account on this phone. No answers means
 * the student has not been through the questionnaire here yet: it is their first time.
 */
class GetPersonalizationUseCase(private val store: PersonalizationStore) {

    suspend operator fun invoke(): PersonalizationAnswers? = withContext(Dispatchers.IO) {
        store.load()?.let(PersonalizationAnswers::fromStored)
    }

    companion object {
        fun forAccount(context: Context, email: String) =
            GetPersonalizationUseCase(PersonalizationStores.forAccount(context, email))
    }
}
