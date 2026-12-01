package app.bardo.tutoring.personalization

import android.content.Context
import app.bardo.learner.profile.PersonalizationStore
import app.bardo.learner.profile.PersonalizationStores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Saves the answers to "Personalizando o Bardo" in the learner model of the account, on the phone. */
class SavePersonalizationUseCase(private val store: PersonalizationStore) {

    suspend operator fun invoke(answers: PersonalizationAnswers) = withContext(Dispatchers.IO) {
        store.save(answers.toStored())
    }

    companion object {
        /** The store of the account that has just signed up, found by its e-mail. */
        fun forAccount(context: Context, email: String) =
            SavePersonalizationUseCase(PersonalizationStores.forAccount(context, email))
    }
}
