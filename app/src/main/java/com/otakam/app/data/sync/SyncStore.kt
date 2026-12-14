package com.otakam.app.data.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.UUID

/**
 * Ce que la synchronisation garde entre deux passages, hors de la base : le compte suivi, le curseur du
 * serveur, l'installation, le dernier resultat et le reglage "seulement en Wi-Fi".
 *
 * Hors de la base expres : une sauvegarde restauree ne doit pas rapporter le curseur d'un autre telephone.
 */
class SyncStore(private val preferences: SharedPreferences) {

    constructor(context: Context) : this(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

    /** Tire au premier usage, garde ensuite : le serveur compte les envois initiaux par installation. */
    val installationId: String
        get() = preferences.getString(KEY_INSTALLATION, null) ?: UUID.randomUUID().toString().also {
            preferences.edit(commit = true) { putString(KEY_INSTALLATION, it) }
        }

    /** Le compte dont la bibliotheque suit le serveur ; null : aucun. */
    val accountId: Long? get() = preferences.getLong(KEY_ACCOUNT, -1).takeIf { it >= 0 }

    /** La revision du serveur deja lue. */
    val cursor: Long get() = preferences.getLong(KEY_CURSOR, 0)

    /** Vrai tant que le premier envoi de cette installation sur ce compte n'a pas abouti. */
    val initialPending: Boolean get() = preferences.getBoolean(KEY_INITIAL, true)

    val lastSuccessAt: Long? get() = preferences.getLong(KEY_LAST_SUCCESS, -1).takeIf { it >= 0 }

    /** Le code de la derniere erreur (cf. SyncError), effacee par un passage reussi. */
    val lastError: String? get() = preferences.getString(KEY_LAST_ERROR, null)

    var wifiOnly: Boolean
        get() = preferences.getBoolean(KEY_WIFI_ONLY, false)
        set(value) = preferences.edit { putBoolean(KEY_WIFI_ONLY, value) }

    /** Le droit lu au dernier passage : null jamais lu, sinon (actif, fin en millisecondes ou null). */
    val entitlement: Pair<Boolean, Long?>?
        get() = if (!preferences.contains(KEY_ENTITLED)) null
        else preferences.getBoolean(KEY_ENTITLED, false) to preferences.getLong(KEY_UNTIL, -1).takeIf { it >= 0 }

    /** Un autre compte (ou aucun avant) : on repart de zero avec lui. */
    fun follow(accountId: Long) = preferences.edit(commit = true) {
        putLong(KEY_ACCOUNT, accountId)
        putLong(KEY_CURSOR, 0)
        putBoolean(KEY_INITIAL, true)
        remove(KEY_LAST_SUCCESS)
        remove(KEY_LAST_ERROR)
        remove(KEY_ENTITLED)
        remove(KEY_UNTIL)
    }

    /** La deconnexion : plus aucun compte suivi. Le reglage Wi-Fi et l'installation restent. */
    fun forget() = preferences.edit(commit = true) {
        remove(KEY_ACCOUNT)
        remove(KEY_CURSOR)
        remove(KEY_INITIAL)
        remove(KEY_LAST_SUCCESS)
        remove(KEY_LAST_ERROR)
        remove(KEY_ENTITLED)
        remove(KEY_UNTIL)
    }

    fun saveCursor(cursor: Long) = preferences.edit(commit = true) { putLong(KEY_CURSOR, cursor) }

    fun markInitialDone() = preferences.edit(commit = true) { putBoolean(KEY_INITIAL, false) }

    fun saveEntitlement(entitled: Boolean, until: Long?) = preferences.edit(commit = true) {
        putBoolean(KEY_ENTITLED, entitled)
        if (until != null) putLong(KEY_UNTIL, until) else remove(KEY_UNTIL)
    }

    fun saveSuccess(at: Long) = preferences.edit(commit = true) {
        putLong(KEY_LAST_SUCCESS, at)
        remove(KEY_LAST_ERROR)
    }

    fun saveError(code: String) = preferences.edit(commit = true) { putString(KEY_LAST_ERROR, code) }

    // ---------- les photos deja preparees : nom du fichier local -> empreinte de la copie envoyee ----------

    fun photoHash(fileName: String): String? = preferences.getString(PHOTO_PREFIX + fileName, null)

    fun savePhotoHash(fileName: String, sha256: String) = preferences.edit { putString(PHOTO_PREFIX + fileName, sha256) }

    private companion object {
        const val PREFS_NAME = "sync"
        const val KEY_INSTALLATION = "installation_id"
        const val KEY_ACCOUNT = "account_id"
        const val KEY_CURSOR = "cursor"
        const val KEY_INITIAL = "initial_pending"
        const val KEY_LAST_SUCCESS = "last_success_at"
        const val KEY_LAST_ERROR = "last_error"
        const val KEY_WIFI_ONLY = "wifi_only"
        const val KEY_ENTITLED = "entitled"
        const val KEY_UNTIL = "entitled_until"
        const val PHOTO_PREFIX = "photo:"
    }
}
