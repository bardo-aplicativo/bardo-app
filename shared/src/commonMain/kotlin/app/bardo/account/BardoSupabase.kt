package app.bardo.account

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/**
 * The single connection to the Bardo project on Supabase, for the Android app and the site. Only the
 * account package and the learner sync (app.bardo.learner.sync) use it (CLAUDE.md, section 10).
 */
object BardoSupabase {

    /**
     * Account server (CLAUDE.md, section 10). The publishable key is public by design: it goes inside
     * every APK and the site, and only allows what the database rules allow. The SECRET key
     * (sb_secret_...) must never be written here, in the repository or in the app.
     */
    const val URL = "https://xxbqftyhyehxlmsznakf.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_LiYS77CKS_xFCIWsYhQTwQ_7dmXpq1W"

    val client: SupabaseClient by lazy {
        createSupabaseClient(supabaseUrl = URL, supabaseKey = PUBLISHABLE_KEY) {
            install(Auth)
            install(Postgrest) // tables: the learner sync saves attempts and mastery
        }
    }
}
