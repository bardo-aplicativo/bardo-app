package app.bardo.learner

import android.content.Context
import app.bardo.learner.lesson.LessonProgressStores
import app.bardo.learner.profile.PersonalizationStores
import java.io.File

/** What this phone keeps about a student, outside the account server. */
object LocalLearnerData {

    /**
     * TEMPORARY "Excluir conta" (decided on 2026-12-04): forgets the questionnaire answers and the
     * finished lessons of [email], so the same e-mail can sign up again as a new student. Attempts
     * are kept by account id ("learner/<id>.json"); a new account never reuses it.
     */
    fun forget(context: Context, email: String) {
        val folder = File(context.applicationContext.filesDir, "learner")
        File(folder, PersonalizationStores.fileNameFor(email)).delete()
        File(folder, LessonProgressStores.fileNameFor(email)).delete()
    }
}
