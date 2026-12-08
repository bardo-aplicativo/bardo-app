package app.bardo.storage

import app.bardo.account.KnownAccountStore
import app.bardo.account.UserAccount

/**
 * The learner files of the site, in the browser's local storage (CLAUDE.md, section 17): one entry
 * per file, under "bardo.learner/<name>". Like the phone, they stay on this browser only; the
 * progress also goes to the server when there is internet.
 */
class BrowserTextFile(override val name: String) : TextFile {

    private val key = PREFIX + name

    override fun exists(): Boolean = storageGet(key) != null

    override fun readText(): String = storageGet(key) ?: error("$name does not exist")

    /** One call to local storage replaces the whole entry: there is no half-written file. */
    override fun writeAtomically(text: String) = storageSet(key, text)

    override fun delete() = storageRemove(key)

    override fun setAside(suffix: String) {
        storageGet(key)?.let { storageSet("$key.$suffix", it) }
        storageRemove(key)
    }

    companion object {
        const val PREFIX = "bardo.learner/"

        val files: LearnerFiles = LearnerFiles { name -> BrowserTextFile(name) }
    }
}

/** [KnownAccountStore] in the browser's local storage: the name and e-mail of the last account, never the password. */
object BrowserKnownAccountStore : KnownAccountStore {
    private const val USERNAME = "bardo.known_account/username"
    private const val EMAIL = "bardo.known_account/email"

    override fun load(): UserAccount? {
        val username = storageGet(USERNAME) ?: return null
        val email = storageGet(EMAIL) ?: return null
        return UserAccount(username, email)
    }

    override fun save(account: UserAccount) {
        storageSet(USERNAME, account.username)
        storageSet(EMAIL, account.email)
    }

    override fun clear() {
        storageRemove(USERNAME)
        storageRemove(EMAIL)
    }
}

// Local storage can be blocked (private windows, strict settings): then nothing is kept, and the
// site still works for this visit.
private fun storageGet(key: String): String? = js("(() => { try { return window.localStorage.getItem(key); } catch (e) { return null; } })()")

private fun storageSet(key: String, value: String): Unit = js("{ try { window.localStorage.setItem(key, value); } catch (e) {} }")

private fun storageRemove(key: String): Unit = js("{ try { window.localStorage.removeItem(key); } catch (e) {} }")
