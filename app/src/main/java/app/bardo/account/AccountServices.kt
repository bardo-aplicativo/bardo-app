package app.bardo.account

import android.content.Context

/**
 * Where the app gets its account helpers. Today the login is the fake one; when the real server
 * exists, only [authRepository] changes.
 */
object AccountServices {
    val authRepository: AuthRepository by lazy { FakeAuthRepository() }

    fun knownAccountStore(context: Context): KnownAccountStore = SharedPreferencesKnownAccountStore(context)
}
