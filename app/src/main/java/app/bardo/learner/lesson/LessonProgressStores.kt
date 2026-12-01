package app.bardo.learner.lesson

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * Where the app finds the lesson progress of an account on this phone: one file per account in
 * files/learner/, named after the scrambled e-mail (SHA-256), like the personalization answers.
 */
object LessonProgressStores {

    fun forAccount(context: Context, email: String): LessonProgressStore =
        FileLessonProgressStore(File(context.applicationContext.filesDir, "learner/${fileNameFor(email)}"))

    /** Same e-mail, same file, whatever the capital letters or spaces around it. */
    fun fileNameFor(email: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(email.trim().lowercase().toByteArray())
        return "lessons-" + digest.joinToString("") { "%02x".format(it) } + ".json"
    }
}
