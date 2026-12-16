package app.bardo.learner.lesson

import app.bardo.learner.progress.FilePracticeStatsStore
import app.bardo.learner.progress.PracticeStatsStore

import app.bardo.platform.BardoDevice
import app.bardo.storage.Sha256

/**
 * Where the app finds the lesson progress of an account on this device: one file per account in
 * files/learner/ (on the phone), named after the scrambled e-mail (SHA-256), like the personalization answers.
 */
object LessonProgressStores {

    fun forAccount(email: String): LessonProgressStore =
        FileLessonProgressStore(BardoDevice.learnerFiles.file(fileNameFor(email)))

    /** The tutorials of lesson 1 ("Partes do violão"), in their own file next to the lessons. */
    fun tutorialsForAccount(email: String): TutorialProgressStore =
        FileTutorialProgressStore(BardoDevice.learnerFiles.file(tutorialsFileNameFor(email)))

    /** Points, practice days and achievements (2026-12-16), in their own file next to the lessons. */
    fun practiceStatsForAccount(email: String): PracticeStatsStore =
        FilePracticeStatsStore(BardoDevice.learnerFiles.file(practiceStatsFileNameFor(email)))

    fun practiceStatsFileNameFor(email: String): String = "practice-" + scrambled(email) + ".json"

    /** Same e-mail, same file, whatever the capital letters or spaces around it. */
    fun fileNameFor(email: String): String = "lessons-" + scrambled(email) + ".json"

    fun tutorialsFileNameFor(email: String): String = "tutorials-" + scrambled(email) + ".json"

    private fun scrambled(email: String): String = Sha256.hex(email.trim().lowercase())
}
