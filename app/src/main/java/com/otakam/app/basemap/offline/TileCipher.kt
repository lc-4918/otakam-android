package com.otakam.app.basemap.offline

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Le chiffrement des tuiles d'une zone hors ligne du fond Otakam : AES-256-GCM, un vecteur tire au hasard par
 * tuile, et la position de la tuile liee au chiffre (donnees associees) : une tuile deplacee dans le fichier ne
 * se dechiffre plus.
 *
 * La cle reste en memoire le temps de l'affichage seulement ; sur le disque, elle n'existe qu'enveloppee par le
 * Keystore du telephone (cf. [ZoneKeyVault]).
 */
class TileCipher(key: ByteArray) {
    init {
        require(key.size == KEY_BYTES) { "une cle de zone fait $KEY_BYTES octets" }
    }

    private val secretKey = SecretKeySpec(key.copyOf(), "AES")
    private val random = SecureRandom()

    /** Le vecteur et le chiffre de [plain]. */
    fun encrypt(plain: ByteArray, archive: String, z: Int, x: Int, y: Int): Sealed {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(position(archive, z, x, y))
        return Sealed(iv, cipher.doFinal(plain))
    }

    /** La tuile en clair ; null si le chiffre a ete altere, deplace ou chiffre avec une autre cle. */
    fun decrypt(sealed: Sealed, archive: String, z: Int, x: Int, y: Int): ByteArray? = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, sealed.iv))
        cipher.updateAAD(position(archive, z, x, y))
        cipher.doFinal(sealed.data)
    } catch (_: java.security.GeneralSecurityException) {
        null
    }

    class Sealed(val iv: ByteArray, val data: ByteArray)

    private fun position(archive: String, z: Int, x: Int, y: Int) = "$archive/$z/$x/$y".toByteArray()

    companion object {
        const val KEY_BYTES = 32
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
