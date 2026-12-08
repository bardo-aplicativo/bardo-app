package app.bardo.account

/** Who is signed in: the name chosen on "Criando a sua conta" and the e-mail. Never the password. */
data class UserAccount(val username: String, val email: String)
