package app.bardo.account

/**
 * Remembers, on this phone, the last account that signed in, so the app can open on
 * "Bem vindo de volta, <nome>!" next time. Only the name and the e-mail: never the password.
 */
interface KnownAccountStore {
    fun load(): UserAccount?
    fun save(account: UserAccount)
}
