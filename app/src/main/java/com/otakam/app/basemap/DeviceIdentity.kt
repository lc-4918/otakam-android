package com.otakam.app.basemap

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.core.content.edit
import java.security.SecureRandom

/**
 * L'identifiant du telephone pour le fond Otakam : l'ANDROID_ID, propre a l'application signee et au telephone.
 * Il reste le meme apres une reinstallation et change a la reinitialisation du telephone. Le serveur n'en garde
 * que l'empreinte, et s'en sert pour plafonner les lectures de tuiles de chaque appareil.
 */
object DeviceIdentity {
    /** Ce que le serveur accepte : des chiffres hexadecimaux (seize sur un telephone). */
    private val AndroidIdPattern = Regex("[0-9a-fA-F]{8,64}")

    @SuppressLint("HardwareIds")
    fun of(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        if (androidId != null && AndroidIdPattern.matches(androidId)) return androidId
        // Tres rare (systemes modifies) : un identifiant tire une fois et garde.
        val preferences = context.getSharedPreferences("basemap_access", Context.MODE_PRIVATE)
        preferences.getString("fallback_device_id", null)?.let { return it }
        val bytes = ByteArray(8).also { SecureRandom().nextBytes(it) }
        val drawn = bytes.joinToString("") { "%02x".format(it) }
        preferences.edit { putString("fallback_device_id", drawn) }
        return drawn
    }
}
