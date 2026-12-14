package com.otakam.app.account

/**
 * Les regles du serveur sur ce qu'on saisit, verifiees avant l'envoi pour dire tout de suite ce qui ne va
 * pas. Le serveur reste juge : ces regles recopient les siennes (AccountRequests, AccountService).
 */
object AccountRules {
    const val PASSWORD_MIN_LENGTH = 10
    const val PASSWORD_MAX_LENGTH = 128

    private val usernamePattern = Regex("^[\\p{L}\\p{N}._-]{3,40}$")

    fun isValidUsername(username: String): Boolean = usernamePattern.matches(username.trim())

    /** Ce que le serveur admettra a peu pres : un @ entoure de texte, sans espace. */
    fun isPlausibleEmail(email: String): Boolean {
        val trimmed = email.trim()
        val at = trimmed.indexOf('@')
        return at > 0 && at < trimmed.length - 1 && trimmed.none { it.isWhitespace() } && trimmed.length <= 254
    }

    fun isValidNewPassword(password: String): Boolean = password.length in PASSWORD_MIN_LENGTH..PASSWORD_MAX_LENGTH
}
