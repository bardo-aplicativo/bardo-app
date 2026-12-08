package app.bardo.account

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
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
 * - The session stays saved on the phone until "Sair": [savedSessionEmail] lets the app open straight
 *   on the home screen.
 * - Every new account confirms its e-mail with a 6-digit code made by the database and e-mailed by
 *   Brevo (decided on 2026-12-04, supabase/migrations/20261204120000_codigo_de_confirmacao.sql).
 *   [confirmSignUp] and [resendSignUpCode] call the database functions [CONFIRM_CODE] and
 *   [RESEND_CODE]; [signIn] asks [CHECK_CONFIRMATION] and refuses accounts not confirmed yet.
 *   Supabase's own "Confirm email" must stay OFF: the Bardo code replaces it.
 *
 * Any answer that is not a known error (no internet, too many tries, server down) becomes
 * [AuthFailure.UNAVAILABLE], so the screens never blame the user for a network problem. In the browser
 * a failed request is a kotlin.Error, not an Exception, so the catches take any Throwable.
 */
class SupabaseAuthRepository(private val supabase: SupabaseClient) : AuthRepository {

    override suspend fun signUp(username: String, email: String, password: String): AuthResult {
        CredentialRules.checkUsername(username)?.let { return AuthResult.Failure(AuthFailure.INVALID_USERNAME) }
        CredentialRules.checkEmail(email)?.let { return AuthResult.Failure(AuthFailure.INVALID_EMAIL) }
        CredentialRules.checkPassword(password)?.let { return AuthResult.Failure(AuthFailure.INVALID_PASSWORD) }
        val name = username.trim()
        return call {
            if (isTaken(name)) return@call AuthResult.Failure(AuthFailure.USERNAME_TAKEN)
            // Null when the account is ready at once ("Confirm email" OFF); a user waiting for the code otherwise.
            val waiting = try {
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
            // With "Confirm email" ON, an e-mail that already has an account comes back with no
            // identities (Supabase hides it this way instead of answering an error).
            if (waiting != null && waiting.identities?.isEmpty() == true) {
                return@call AuthResult.Failure(AuthFailure.EMAIL_ALREADY_USED)
            }
            signOutQuietly()
            // The database made the code and asked Brevo to e-mail it when the account was created.
            AuthResult.Success(UserAccount(name, email.trim()), needsEmailConfirmation = true)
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
        } catch (e: Throwable) {
            supabase.auth.clearSession()
        }
    }

    override suspend fun confirmSignUp(email: String, code: String): AuthResult {
        CredentialRules.checkEmail(email)?.let { return AuthResult.Failure(AuthFailure.INVALID_EMAIL) }
        CredentialRules.checkResetCode(code)?.let { return AuthResult.Failure(AuthFailure.INVALID_CODE) }
        return call {
            val answer = supabase.postgrest.rpc(
                CONFIRM_CODE,
                buildJsonObject {
                    put("account_email", email.trim())
                    put("typed_code", code.filterNot(Char::isWhitespace))
                },
            ).decodeAs<String>()
            when (answer) {
                "confirmed", "already_confirmed" -> AuthResult.Success()
                "expired" -> AuthResult.Failure(AuthFailure.CODE_EXPIRED)
                "wrong_code" -> AuthResult.Failure(AuthFailure.INVALID_CODE)
                else -> AuthResult.Failure(AuthFailure.UNAVAILABLE)
            }
        }
    }

    override suspend fun resendSignUpCode(email: String): AuthResult {
        CredentialRules.checkEmail(email)?.let { return AuthResult.Failure(AuthFailure.INVALID_EMAIL) }
        return call {
            val answer = supabase.postgrest.rpc(RESEND_CODE, buildJsonObject { put("account_email", email.trim()) }).decodeAs<String>()
            when (answer) {
                // "wait": a code went out less than a minute ago and is still on its way.
                "sent", "wait", "already_confirmed" -> AuthResult.Success()
                "limit" -> AuthResult.Failure(AuthFailure.TOO_MANY_CODES)
                else -> AuthResult.Failure(AuthFailure.UNAVAILABLE)
            }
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
            // Accounts that have not typed their code yet stay out (a fresh code is sent if needed).
            val confirmation = try {
                supabase.postgrest.rpc(CHECK_CONFIRMATION).decodeAs<String>()
            } catch (e: Throwable) {
                signOutQuietly()
                throw e
            }
            if (confirmation != "confirmed") {
                signOutQuietly()
                return@call AuthResult.Failure(AuthFailure.EMAIL_NOT_CONFIRMED)
            }
            val username = supabase.auth.currentUserOrNull()
                ?.userMetadata?.get(USERNAME_KEY)?.jsonPrimitive?.contentOrNull
                ?: email.trim().substringBefore("@")
            AuthResult.Success(UserAccount(username, email.trim()))
        }
    }

    override suspend fun savedSessionEmail(): String? = try {
        // supabase-kt saves the session on the phone and loads it in the background when the app opens.
        withTimeoutOrNull(SESSION_LOAD_TIMEOUT_MILLIS) { supabase.auth.awaitInitialization() }
        when (supabase.auth.sessionStatus.value) {
            is SessionStatus.Authenticated -> supabase.auth.currentUserOrNull()?.email
            // Offline with an old access token: the session is still saved and is renewed once the
            // internet is back, so the student is still signed in.
            is SessionStatus.RefreshFailure -> supabase.auth.sessionManager.loadSession()?.user?.email
            else -> null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        null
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

    override suspend fun deleteAccount(): AuthResult = call {
        supabase.postgrest.rpc(DELETE_ACCOUNT)
        // The account no longer exists, so the server may refuse the sign-out: forget the session here.
        signOutQuietly()
        AuthResult.Success()
    }

    /** Runs a server call and turns any error into an [AuthResult.Failure]. */
    private suspend fun call(block: suspend () -> AuthResult): AuthResult = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: AuthRestException) {
        AuthResult.Failure(SupabaseErrors.toAuthFailure(e.error))
    } catch (e: Throwable) {
        AuthResult.Failure(AuthFailure.UNAVAILABLE)
    }

    private companion object {
        const val USERNAME_KEY = "username"

        /** Database function: is this user name still free? */
        const val USERNAME_AVAILABLE = "username_available"

        /** Database functions of the sign-up code (migration 20261204120000). */
        const val CONFIRM_CODE = "confirm_email_code"
        const val RESEND_CODE = "resend_email_code"
        const val CHECK_CONFIRMATION = "check_my_email_confirmation"

        /** Database function of the temporary "Excluir conta". */
        const val DELETE_ACCOUNT = "delete_my_account"

        /** The splash does not wait longer than this for the saved session; after it, nobody is signed in. */
        const val SESSION_LOAD_TIMEOUT_MILLIS = 3000L
    }
}
