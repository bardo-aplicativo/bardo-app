package app.bardo.learner.profile

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * Where the app finds the personalization answers of an account on this phone: one file per account,
 * in files/learner/, next to the learner model.
 *
 * The file is named after the account's e-mail, scrambled (SHA-256), so the e-mail itself is not
 * written in a file name. The questionnaire is answered right after sign-up, when the app knows the
 * e-mail but not yet the account id that the attempts use (app.bardo.learner.sync).
 */
object PersonalizationStores {

    fun forAccount(context: Context, email: String): PersonalizationStore =
        FilePersonalizationStore(File(context.applicationContext.filesDir, "learner/${fileNameFor(email)}"))

    /** Same e-mail, same file, whatever the capital letters or spaces around it. */
    fun fileNameFor(email: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(email.trim().lowercase().toByteArray())
        return "personalization-" + digest.joinToString("") { "%02x".format(it) } + ".json"
    }
}
