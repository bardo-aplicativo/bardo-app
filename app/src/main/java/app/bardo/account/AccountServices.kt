package app.bardo.account

import android.content.Context

/** Where the app gets its account helpers. Accounts live on Supabase (CLAUDE.md, section 10). */
object AccountServices {
    val authRepository: AuthRepository by lazy { SupabaseAuthRepository(BardoSupabase.client) }

    fun knownAccountStore(context: Context): KnownAccountStore = SharedPreferencesKnownAccountStore(context)
}
