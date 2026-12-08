package app.bardo.account

import app.bardo.platform.BardoDevice

/** Where the app gets its account helpers. Accounts live on Supabase (CLAUDE.md, section 10). */
object AccountServices {
    val authRepository: AuthRepository by lazy { SupabaseAuthRepository(BardoSupabase.client) }

    /** The last account that signed in on this device (Android: SharedPreferences; site: the browser). */
    fun knownAccountStore(): KnownAccountStore = BardoDevice.knownAccounts
}
