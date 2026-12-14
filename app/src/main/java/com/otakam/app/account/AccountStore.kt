package com.otakam.app.account

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.content.edit
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Chiffre et dechiffre le jeton de session. Une interface : Robolectric n'a pas de Keystore Android, les
 * tests en prennent une autre.
 */
interface TokenCipher {
    fun encrypt(plain: String): String

    /** Null si le texte ne se dechiffre pas (cle perdue, donnees venues d'un autre telephone). */
    fun decrypt(encrypted: String): String?
}

/**
 * AES-GCM avec une cle de l'Android Keystore, qui ne quitte jamais le telephone. Un jeton recopie ailleurs
 * (sauvegarde Android restauree sur un autre appareil) ne se dechiffre donc pas : il faut se reconnecter.
 */
class KeystoreTokenCipher : TokenCipher {

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
        }.generateKey()
    }

    override fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val sealed = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(sealed)
    }

    override fun decrypt(encrypted: String): String? = try {
        val sealed = Base64.getDecoder().decode(encrypted)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, sealed, 0, IV_LENGTH))
        }
        cipher.doFinal(sealed, IV_LENGTH, sealed.size - IV_LENGTH).toString(Charsets.UTF_8)
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "otakam_account_session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
    }
}

/**
 * Ce que l'application garde du compte, en SharedPreferences : le jeton CHIFFRE, le compte (pour l'afficher
 * sans attendre le reseau), et le secret d'une connexion par navigateur en cours.
 *
 * Rien de tout cela n'entre dans la sauvegarde ZIP de l'application, qui ne prend que la base, les
 * geometries et les images (cf. OtakamRepository).
 */
class AccountStore(private val preferences: SharedPreferences, private val cipher: TokenCipher) {

    constructor(context: Context, cipher: TokenCipher = KeystoreTokenCipher()) :
        this(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE), cipher)

    private val json = Json { ignoreUnknownKeys = true }

    /** La session enregistree, ou null. Un jeton qui ne se dechiffre plus est oublie. */
    fun session(): Pair<String, Account>? {
        val encrypted = preferences.getString(KEY_TOKEN, null) ?: return null
        val account = preferences.getString(KEY_ACCOUNT, null)?.let {
            try {
                json.decodeFromString(Account.serializer(), it)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        val token = cipher.decrypt(encrypted)
        if (token == null || account == null) {
            clearSession()
            return null
        }
        return token to account
    }

    fun saveSession(token: String, account: Account) {
        preferences.edit(commit = true) {
            putString(KEY_TOKEN, cipher.encrypt(token))
            putString(KEY_ACCOUNT, json.encodeToString(Account.serializer(), account))
        }
    }

    fun saveAccount(account: Account) {
        preferences.edit(commit = true) { putString(KEY_ACCOUNT, json.encodeToString(Account.serializer(), account)) }
    }

    fun clearSession() {
        preferences.edit(commit = true) {
            remove(KEY_TOKEN)
            remove(KEY_ACCOUNT)
        }
    }

    /**
     * Le secret de la connexion par navigateur en cours. Ecrit sur disque et non garde en memoire :
     * Android peut arreter l'application pendant qu'on est chez Google.
     */
    fun savePendingVerifier(verifier: String) {
        preferences.edit(commit = true) {
            putString(KEY_PENDING_VERIFIER, verifier)
            putLong(KEY_PENDING_SINCE, System.currentTimeMillis())
        }
    }

    /** Le secret en cours, une seule fois, s'il a moins de [maxAgeMillis]. */
    fun takePendingVerifier(maxAgeMillis: Long = PENDING_MAX_AGE_MS, now: Long = System.currentTimeMillis()): String? {
        val verifier = preferences.getString(KEY_PENDING_VERIFIER, null)
        val since = preferences.getLong(KEY_PENDING_SINCE, 0)
        preferences.edit(commit = true) {
            remove(KEY_PENDING_VERIFIER)
            remove(KEY_PENDING_SINCE)
        }
        return verifier?.takeIf { now - since in 0..maxAgeMillis }
    }

    private companion object {
        const val PREFS_NAME = "account_prefs"
        const val KEY_TOKEN = "session_token"
        const val KEY_ACCOUNT = "account"
        const val KEY_PENDING_VERIFIER = "pending_verifier"
        const val KEY_PENDING_SINCE = "pending_since"

        /** Le serveur garde la demande 5 minutes : au-dela, le retour ne peut plus aboutir. */
        const val PENDING_MAX_AGE_MS = 10 * 60 * 1000L
    }
}
