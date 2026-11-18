package app.bardo.account

import app.bardo.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/**
 * The single connection to the Bardo project on Supabase. The address and the publishable key come
 * from app/build.gradle.kts. Only the account package and the learner sync (app.bardo.learner.sync)
 * use it (CLAUDE.md, section 10).
 */
internal object BardoSupabase {
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        ) {
            install(Auth)
            install(Postgrest) // tables: the learner sync saves attempts and mastery
        }
    }
}
