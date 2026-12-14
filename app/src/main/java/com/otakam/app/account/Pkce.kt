package com.otakam.app.account

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Le secret de la connexion par Google ou Apple (RFC 7636, methode S256).
 *
 * L'application tire un secret (le "verifier"), n'envoie au navigateur que son empreinte (le "challenge"),
 * et ne montre le secret qu'au moment d'echanger le code recu au retour. Une autre application qui
 * intercepterait ce retour aurait le code, pas le secret : le serveur refuserait l'echange.
 *
 * Sans dependance Android, pour rester verifiable sans emulateur.
 */
object Pkce {
    private val random = SecureRandom()
    private val encoder = Base64.getUrlEncoder().withoutPadding()

    /** 32 octets aleatoires en base64url : 43 caracteres, le minimum de la RFC. */
    fun newVerifier(): String = ByteArray(32).also(random::nextBytes).let(encoder::encodeToString)

    /** L'empreinte SHA-256 du secret, en base64url sans remplissage. */
    fun challengeOf(verifier: String): String =
        encoder.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))
}
