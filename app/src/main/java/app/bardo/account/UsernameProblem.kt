package app.bardo.account

/** What is wrong with a typed user name ([CredentialRules.checkUsername]). */
enum class UsernameProblem { EMPTY, TOO_SHORT, INVALID_CHARACTERS }
