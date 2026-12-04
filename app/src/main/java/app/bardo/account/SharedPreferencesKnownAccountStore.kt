package app.bardo.account

import android.content.Context
import androidx.core.content.edit

/** [KnownAccountStore] kept in the phone's private app storage (SharedPreferences). */
class SharedPreferencesKnownAccountStore(context: Context) : KnownAccountStore {

    private val preferences = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun load(): UserAccount? {
        val username = preferences.getString(KEY_USERNAME, null) ?: return null
        val email = preferences.getString(KEY_EMAIL, null) ?: return null
        return UserAccount(username, email)
    }

    override fun save(account: UserAccount) = preferences.edit {
        putString(KEY_USERNAME, account.username)
        putString(KEY_EMAIL, account.email)
    }

    override fun clear() = preferences.edit { clear() }

    private companion object {
        const val FILE_NAME = "known_account"
        const val KEY_USERNAME = "username"
        const val KEY_EMAIL = "email"
    }
}
