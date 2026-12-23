package com.otakam.app.data.publication

/**
 * Les auteurs que l'utilisateur ne veut plus voir sur la carte Communaute : Google demande de pouvoir bloquer un
 * utilisateur quand une application montre du contenu publie par d'autres. Gardes sur le telephone, sans compte.
 *
 * Reconnus a leur pseudonyme, seul nom que le serveur publie. Il ne contient pas de retour a la ligne, qui separe
 * donc les noms dans le reglage.
 */
object HiddenAuthors {
    private const val SEPARATOR = "\n"

    fun parse(stored: String): List<String> = stored.split(SEPARATOR).filter { it.isNotBlank() }

    fun hide(stored: String, author: String): String =
        if (author.isBlank()) stored else (parse(stored) + author).distinct().joinToString(SEPARATOR)

    fun show(stored: String, author: String): String = (parse(stored) - author).joinToString(SEPARATOR)
}
