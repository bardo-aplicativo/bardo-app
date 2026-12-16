package app.bardo.learner

import app.bardo.learner.lesson.LessonProgressStores
import app.bardo.learner.profile.PersonalizationStores
import app.bardo.platform.BardoDevice

/** What this device keeps about a student, outside the account server. */
object LocalLearnerData {

    /**
     * TEMPORARY "Excluir conta" (decided on 2026-12-04): forgets the questionnaire answers, the
     * finished lessons and the tutorials of [email], so the same e-mail can sign up again as a new student. Attempts
     * are kept by account id ("learner/<id>.json"); a new account never reuses it.
     */
    fun forget(email: String) {
        val files = BardoDevice.learnerFiles
        files.file(PersonalizationStores.fileNameFor(email)).delete()
        files.file(LessonProgressStores.fileNameFor(email)).delete()
        files.file(LessonProgressStores.tutorialsFileNameFor(email)).delete()
        files.file(LessonProgressStores.practiceStatsFileNameFor(email)).delete()
    }
}
