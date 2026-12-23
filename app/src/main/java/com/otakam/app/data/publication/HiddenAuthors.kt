package com.otakam.app.data.publication

/** Un auteur masque. [id] : son identifiant public, vide si le serveur ne l'a pas donne ; [name] : son pseudonyme d'alors. */
data class HiddenAuthor(val id: String, val name: String)

/**
 * Les auteurs que l'utilisateur ne veut plus voir sur la carte Communaute : Google demande de pouvoir bloquer un
 * utilisateur quand une application montre du contenu publie par d'autres. Gardes sur le telephone, sans compte.
 *
 * Reconnus a leur identifiant public, qui ne change pas avec le pseudonyme ; au pseudonyme seulement s'il manque. Un
 * auteur par ligne, "identifiant tabulation pseudonyme" : un pseudonyme ne contient ni l'une ni l'autre.
 */
object HiddenAuthors {
    fun parse(stored: String): List<HiddenAuthor> = stored.lines().filter { it.isNotBlank() }.map { line ->
        HiddenAuthor(id = line.substringBefore('\t'), name = line.substringAfter('\t'))
    }

    fun hide(stored: String, author: HiddenAuthor): String {
        val current = parse(stored)
        val alreadyHidden = current.any { if (author.id.isEmpty()) it.name == author.name else it.id == author.id }
        return if (author.name.isBlank() || alreadyHidden) stored else write(current + author)
    }

    fun show(stored: String, author: HiddenAuthor): String = write(parse(stored) - author)

    private fun write(authors: List<HiddenAuthor>): String = authors.joinToString("\n") { "${it.id}\t${it.name}" }
}
