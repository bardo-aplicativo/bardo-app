package app.bardo.tutoring

import android.content.Context
import app.bardo.learner.LocalLearnerData

/**
 * After the TEMPORARY "Excluir conta" (decided on 2026-12-04): this phone forgets what it kept about
 * the student, so the same e-mail starts again as a new student (questionnaire, lessons).
 */
class ForgetStudentUseCase(private val forget: () -> Unit) {

    operator fun invoke() = forget()

    companion object {
        fun forAccount(context: Context, email: String) = ForgetStudentUseCase { LocalLearnerData.forget(context, email) }
    }
}
