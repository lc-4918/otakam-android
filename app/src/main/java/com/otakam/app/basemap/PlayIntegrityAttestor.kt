package com.otakam.app.basemap

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.core.content.edit
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.SecureRandom
import kotlin.coroutines.resume

/**
 * L'attestation Play Integrity (requete "classique", avec le defi du serveur). Le jeton rendu par Google ne
 * se lit pas ici : seul le serveur le fait dechiffrer et juge.
 *
 * Une application installee hors du Play Store (APK de GitHub, version de developpement) obtient bien un
 * jeton, mais son verdict la dit non reconnue : le serveur refuse alors l'essai.
 */
class PlayIntegrityAttestor(context: Context, private val cloudProjectNumber: Long) : IntegrityAttestor {
    private val manager = IntegrityManagerFactory.create(context.applicationContext)

    override suspend fun attest(nonce: String): String? = suspendCancellableCoroutine { continuation ->
        val request = IntegrityTokenRequest.builder().setNonce(nonce)
            .apply { if (cloudProjectNumber != 0L) setCloudProjectNumber(cloudProjectNumber) }
            .build()
        manager.requestIntegrityToken(request)
            .addOnSuccessListener { if (continuation.isActive) continuation.resume(it.token()) }
            .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
    }
}

/**
 * L'identifiant du telephone pour l'essai : l'ANDROID_ID, propre a l'application signee et au telephone. Il
 * reste le meme apres une reinstallation et change a la reinitialisation du telephone. Le serveur n'en garde
 * que l'empreinte.
 */
object DeviceIdentity {
    /** Ce que le serveur accepte : des chiffres hexadecimaux (seize sur un telephone). */
    private val AndroidIdPattern = Regex("[0-9a-fA-F]{8,64}")

    @SuppressLint("HardwareIds")
    fun of(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        if (androidId != null && AndroidIdPattern.matches(androidId)) return androidId
        // Tres rare (systemes modifies) : un identifiant tire une fois et garde. Une reinstallation en tire un
        // autre, mais le serveur ne lance pas d'essai sans l'attestation de Google.
        val preferences = context.getSharedPreferences("basemap_access", Context.MODE_PRIVATE)
        preferences.getString("fallback_device_id", null)?.let { return it }
        val bytes = ByteArray(8).also { SecureRandom().nextBytes(it) }
        val drawn = bytes.joinToString("") { "%02x".format(it) }
        preferences.edit { putString("fallback_device_id", drawn) }
        return drawn
    }
}
