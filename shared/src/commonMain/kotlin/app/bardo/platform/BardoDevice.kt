package app.bardo.platform

import app.bardo.account.KnownAccountStore
import app.bardo.domain.audio.PitchDetector
import app.bardo.storage.LearnerFiles

/**
 * What each system gives the shared code in place of Android's Context (CLAUDE.md, sections 16 and 17):
 * where the learner files live, where the last account is remembered and how to open the microphone. The Android app sets it in
 * MainActivity; the site, when it opens.
 */
object BardoDevice {

    private var files: LearnerFiles? = null
    private var accounts: KnownAccountStore? = null
    private var openMicrophone: (() -> PitchDetector)? = null

    fun init(learnerFiles: LearnerFiles, knownAccounts: KnownAccountStore, microphone: () -> PitchDetector) {
        files = learnerFiles
        accounts = knownAccounts
        openMicrophone = microphone
    }

    val learnerFiles: LearnerFiles get() = checkNotNull(files) { "BardoDevice.init was not called" }

    val knownAccounts: KnownAccountStore get() = checkNotNull(accounts) { "BardoDevice.init was not called" }

    /** A new detector on the real microphone (Android: TarsosDSP; site: the browser's microphone). */
    fun microphone(): PitchDetector = checkNotNull(openMicrophone) { "BardoDevice.init was not called" }()
}
