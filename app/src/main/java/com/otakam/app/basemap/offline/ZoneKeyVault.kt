package com.otakam.app.basemap.offline

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Date
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Garde la cle d'une zone hors ligne sans jamais l'ecrire en clair : elle est enveloppee par une cle du
 * Keystore du telephone, qui n'en sort pas, et qui ne sert plus apres [wrap]'s `validUntilMs` : la fin du droit
 * au fond. Apres cette date, meme hors ligne, [unwrap] ne rend plus rien et la zone ne se lit plus ; quand le
 * droit revient, le serveur redonne la cle et elle est enveloppee de nouveau.
 */
interface ZoneKeyVault {
    /** Enveloppe [key] jusqu'a [validUntilMs] ; rend ce qu'il faut garder sur le disque. */
    fun wrap(zoneId: String, key: ByteArray, validUntilMs: Long): ByteArray

    /** La cle de la zone ; null apres la fin de sa validite, ou si l'enveloppe ne s'ouvre plus. */
    fun unwrap(zoneId: String, wrapped: ByteArray): ByteArray?

    /** Oublie la cle du Keystore de la zone (zone effacee). */
    fun forget(zoneId: String)
}

/** Le vrai coffre : le Keystore Android, une cle AES par zone, bornee dans le temps par le Keystore lui-meme. */
class AndroidKeystoreVault : ZoneKeyVault {
    // Ouvert au premier usage : sans zone, le magasin de cles n'est jamais touche (ni dans les tests).
    private val keyStore: KeyStore by lazy { KeyStore.getInstance(PROVIDER).apply { load(null) } }

    override fun wrap(zoneId: String, key: ByteArray, validUntilMs: Long): ByteArray {
        val alias = alias(zoneId)
        keyStore.deleteEntry(alias)
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setKeyValidityEnd(Date(validUntilMs))
                .build(),
        )
        val wrappingKey = generator.generateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey)
        val iv = cipher.iv
        val sealed = cipher.doFinal(key)
        return byteArrayOf(iv.size.toByte()) + iv + sealed
    }

    override fun unwrap(zoneId: String, wrapped: ByteArray): ByteArray? = try {
        val wrappingKey = keyStore.getKey(alias(zoneId), null) as? SecretKey
        if (wrappingKey == null || wrapped.isEmpty()) {
            null
        } else {
            val ivLength = wrapped[0].toInt()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(128, wrapped.copyOfRange(1, 1 + ivLength)))
            cipher.doFinal(wrapped.copyOfRange(1 + ivLength, wrapped.size))
        }
    } catch (_: GeneralSecurityException) {
        // KeyExpiredException comprise : la fin du droit est passee.
        null
    } catch (_: IndexOutOfBoundsException) {
        null
    }

    override fun forget(zoneId: String) {
        runCatching { keyStore.deleteEntry(alias(zoneId)) }
    }

    private fun alias(zoneId: String) = "otakam-offline-zone-$zoneId"

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
