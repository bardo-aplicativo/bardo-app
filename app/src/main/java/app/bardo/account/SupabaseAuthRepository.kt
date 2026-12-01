package app.bardo.account

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * [AuthRepository] on Supabase Auth (CLAUDE.md, section 10). Protected zone "Integração".
 *
 * - The user name chosen on "Criando a sua conta" goes in the account (user metadata, key
 *   [USERNAME_KEY]) and the database copies it to the profiles table. Each name belongs to one
 *   account only: the app asks the database first ([USERNAME_AVAILABLE]) and the database refuses a
 *   name taken in the meantime (supabase/migrations/20261130120000_nome_de_usuario_unico.sql).
 * - Right after "Criar conta" the new account is signed out: the student signs in on "Entrar" like
 *   everyone else (CLAUDE.md, section 12).
 * - "Redefinir senha" works with a code: Supabase e-mails it, [resetPassword] checks it, saves the
 *   new password and signs out, so the user signs in again with it.
 * - Sign-up expects "Confirm email" to be OFF on Supabase (docs/supabase-configuracao.md).
 *
 * Any answer that is not a known error (no internet, too many tries, server down) becomes
 * [AuthFailure.UNAVAILABLE], so the screens never blame the user for a network problem.
 */
class SupabaseAuthRepository(private val supabase: SupabaseClient) : AuthRepository {

    override suspend fun signUp(username: String, email: String, password: String): AuthResult {
        CredentialRules.checkUsername(username)?.let { return AuthResult.Failure(AuthFailure.INVALID_USERNAME) }
        CredentialRules.checkEmail(email)?.let { return AuthResult.Failure(AuthFailure.INVALID_EMAIL) }
        CredentialRules.checkPassword(password)?.let { return AuthResult.Failure(AuthFailure.INVALID_PASSWORD) }
        val name = username.trim()
        return call {
            if (isTaken(name)) return@call AuthResult.Failure(AuthFailure.USERNAME_TAKEN)
            try {
                supabase.auth.signUpWith(Email) {
                    this.email = email.trim()
                    this.password = password
                    data = buildJsonObject { put(USERNAME_KEY, name) }
                }
            } catch (e: AuthRestException) {
                // Someone took the name a moment ago and the database stopped the sign-up.
                if (isTaken(name)) return@call AuthResult.Failure(AuthFailure.USERNAME_TAKEN)
                throw e
            }
            signOutQuietly()
            AuthResult.Success(UserAccount(name, email.trim()))
        }
    }

    /**
     * True only when the database says another account has [username]. If the database cannot tell
     * (its rules were not updated yet), the sign-up goes on. No internet throws, as any other call.
     */
    private suspend fun isTaken(username: String): Boolean = try {
        !supabase.postgrest.rpc(USERNAME_AVAILABLE, buildJsonObject { put("wanted", username) }).decodeAs<Boolean>()
    } catch (e: PostgrestRestException) {
        false
    }

    /** Ends the session on this phone even when the server cannot be told (no internet). */
    override suspend fun signOut() = signOutQuietly()

    private suspend fun signOutQuietly() {
        try {
            supabase.auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            supabase.auth.clearSession()
        }
    }

    override suspend fun signIn(email: String, password: String): AuthResult {
        CredentialRules.checkEmail(email)?.let { return AuthResult.Failure(AuthFailure.INVALID_EMAIL) }
        CredentialRules.checkPassword(password)?.let { return AuthResult.Failure(AuthFailure.INVALID_PASSWORD) }
        return call {
            supabase.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            val username = supabase.auth.currentUserOrNull()
                ?.userMetadata?.get(USERNAME_KEY)?.jsonPrimitive?.contentOrNull
                ?: email.trim().substringBefore("@")
            AuthResult.Success(UserAccount(username, email.trim()))
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        CredentialRules.checkEmail(email)?.let { return AuthResult.Failure(AuthFailure.INVALID_EMAIL) }
        return call {
            supabase.auth.resetPasswordForEmail(email.trim())
            AuthResult.Success()
        }
    }

    override suspend fun resetPassword(email: String, code: String, newPassword: String): AuthResult {
        CredentialRules.checkEmail(email)?.let { return AuthResult.Failure(AuthFailure.INVALID_EMAIL) }
        CredentialRules.checkResetCode(code)?.let { return AuthResult.Failure(AuthFailure.INVALID_CODE) }
        CredentialRules.checkPassword(newPassword)?.let { return AuthResult.Failure(AuthFailure.INVALID_PASSWORD) }
        return call {
            // A right code opens a short session that is allowed to change the password.
            supabase.auth.verifyEmailOtp(
                type = OtpType.Email.RECOVERY,
                email = email.trim(),
                token = code.filterNot(Char::isWhitespace),
            )
            supabase.auth.updateUser { password = newPassword }
            supabase.auth.signOut()
            AuthResult.Success()
        }
    }

    /** Runs a server call and turns any error into an [AuthResult.Failure]. */
    private suspend fun call(block: suspend () -> AuthResult): AuthResult = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: AuthRestException) {
        AuthResult.Failure(SupabaseErrors.toAuthFailure(e.error))
    } catch (e: Exception) {
        AuthResult.Failure(AuthFailure.UNAVAILABLE)
    }

    private companion object {
        const val USERNAME_KEY = "username"

        /** Database function: is this user name still free? */
        const val USERNAME_AVAILABLE = "username_available"
    }
}
