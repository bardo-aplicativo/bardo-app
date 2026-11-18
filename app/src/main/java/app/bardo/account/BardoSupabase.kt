package app.bardo.account

import app.bardo.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient

/**
 * The single connection to the Bardo project on Supabase. The address and the publishable key come
 * from app/build.gradle.kts. Only the account package talks to Supabase.
 */
internal object BardoSupabase {
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        ) {
            install(Auth)
        }
    }
}
