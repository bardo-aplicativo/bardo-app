package app.bardo.storage

import java.io.File

/** A [TextFile] that is a real file on the phone: the learner files of the Android app. */
class JavaTextFile(private val file: File) : TextFile {

    override val name: String get() = file.name

    override fun exists(): Boolean = file.exists()

    override fun readText(): String = file.readText()

    override fun writeAtomically(text: String) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(text)
        if (!temp.renameTo(file)) {
            file.delete()
            check(temp.renameTo(file)) { "could not save ${file.name}" }
        }
    }

    override fun delete() {
        file.delete()
    }

    override fun setAside(suffix: String) {
        file.renameTo(File(file.parentFile, "${file.name}.$suffix"))
    }
}

/** The learner files of the Android app, in one folder ("files/learner/"). */
fun learnerFilesIn(folder: File): LearnerFiles = LearnerFiles { name -> JavaTextFile(File(folder, name)) }
