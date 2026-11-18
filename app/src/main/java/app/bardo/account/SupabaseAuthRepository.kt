package app.bardo.account

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * [AuthRepository] on Supabase Auth (CLAUDE.md, section 10). Protected zone "Integração".
 *
 * - The user name chosen on "Criando a sua conta" is saved in the account itself (user metadata,
 *   key [USERNAME_KEY]); no database table is needed for it.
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
        return call {
            supabase.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                data = buildJsonObject { put(USERNAME_KEY, username.trim()) }
            }
            AuthResult.Success(UserAccount(username.trim(), email.trim()))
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
    }
}
