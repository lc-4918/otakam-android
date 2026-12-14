package com.otakam.app.basemap

import android.content.Context
import androidx.core.content.edit

/**
 * Le dernier etat connu du droit et le jeton en cours, gardes entre deux lancements : la carte s'affiche
 * avant que le serveur ait repondu, et un jeton encore valable sert tel quel.
 */
interface BasemapAccessStore {
    fun load(): Saved?
    fun save(saved: Saved)

    data class Saved(
        val right: BasemapRight,
        val untilMs: Long?,
        val token: String?,
        val tokenExpiresAtMs: Long?,
    )
}

/** Dans les preferences "basemap_access". */
class PreferencesBasemapAccessStore(context: Context) : BasemapAccessStore {
    private val preferences = context.getSharedPreferences("basemap_access", Context.MODE_PRIVATE)

    override fun load(): BasemapAccessStore.Saved? {
        val right = preferences.getString(RIGHT, null)?.let { name -> BasemapRight.entries.firstOrNull { it.name == name } }
            // NONE vient des versions de l'essai (essai fini ou jamais pris) : le fond est gratuit depuis, l'etat
            // de depart vaut mieux que lui. TRIAL, disparu, ne se lit plus et revient aussi au depart.
            ?.takeIf { it != BasemapRight.NONE }
            ?: return null
        return BasemapAccessStore.Saved(
            right = right,
            untilMs = preferences.getLong(UNTIL, -1).takeIf { it >= 0 },
            token = preferences.getString(TOKEN, null),
            tokenExpiresAtMs = preferences.getLong(TOKEN_EXPIRES_AT, -1).takeIf { it >= 0 },
        )
    }

    override fun save(saved: BasemapAccessStore.Saved) {
        preferences.edit {
            putString(RIGHT, saved.right.name)
            putLong(UNTIL, saved.untilMs ?: -1)
            remove(OLD_TRIAL_AVAILABLE)
            putString(TOKEN, saved.token)
            putLong(TOKEN_EXPIRES_AT, saved.tokenExpiresAtMs ?: -1)
        }
    }

    private companion object {
        const val RIGHT = "right"
        const val UNTIL = "until"
        /** L'essai de 7 jours, retire le 14/12/2026 : la cle s'efface a la premiere sauvegarde. */
        const val OLD_TRIAL_AVAILABLE = "trial_available"
        const val TOKEN = "token"
        const val TOKEN_EXPIRES_AT = "token_expires_at"
    }
}
