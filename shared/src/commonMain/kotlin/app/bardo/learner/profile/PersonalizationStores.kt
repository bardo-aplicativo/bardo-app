package app.bardo.learner.profile

import app.bardo.platform.BardoDevice
import app.bardo.storage.Sha256

/**
 * Where the app finds the personalization answers of an account on this device: one file per account,
 * in files/learner/ (on the phone), next to the learner model.
 *
 * The file is named after the account's e-mail, scrambled (SHA-256), so the e-mail itself is not
 * written in a file name. The questionnaire is answered right after sign-up, when the app knows the
 * e-mail but not yet the account id that the attempts use (app.bardo.learner.sync).
 */
object PersonalizationStores {

    fun forAccount(email: String): PersonalizationStore =
        FilePersonalizationStore(BardoDevice.learnerFiles.file(fileNameFor(email)))

    /** Same e-mail, same file, whatever the capital letters or spaces around it. */
    fun fileNameFor(email: String): String = "personalization-" + Sha256.hex(email.trim().lowercase()) + ".json"
}
