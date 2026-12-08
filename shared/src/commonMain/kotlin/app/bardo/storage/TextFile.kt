package app.bardo.storage

/**
 * One small text file kept on the device: a real file on Android, an entry of the browser's local
 * storage on the web (CLAUDE.md, sections 16 and 17). The learner stores keep their JSON in it.
 */
interface TextFile {
    /** The name, to tell files apart in errors. */
    val name: String

    fun exists(): Boolean

    fun readText(): String

    /** Replaces the whole content at once: a crash mid-write never leaves half a file behind. */
    fun writeAtomically(text: String)

    fun delete()

    /** Keeps a damaged file aside, under its name plus [suffix], and frees the name. */
    fun setAside(suffix: String)
}

/** Where the files of the learner model live on this device ("learner/" on Android). */
fun interface LearnerFiles {
    fun file(name: String): TextFile
}
