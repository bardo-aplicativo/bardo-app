package app.bardo.account

/** What is wrong with a typed password ([CredentialRules.checkPassword], [CredentialRules.checkNewPassword]). */
enum class PasswordProblem { EMPTY, TOO_SHORT, DOES_NOT_MATCH }
