package com.otakam.app.account

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.net.toUri

/**
 * Ouvre une adresse dans un onglet de navigateur ("Custom Tab"), par-dessus l'application.
 *
 * Sans la bibliotheque androidx.browser : un navigateur qui les sait faire ouvre un Custom Tab des qu'il
 * trouve l'extra de session dans l'intention, meme vide (protocole public des Custom Tabs). Un navigateur
 * qui ne les connait pas ignore l'extra et ouvre la page normalement : la connexion marche aussi.
 */
object ExternalBrowser {
    private const val EXTRA_SESSION = "android.support.customtabs.extra.SESSION"

    /** Faux si aucun navigateur n'est installe. */
    fun open(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            putExtras(Bundle().apply { putBinder(EXTRA_SESSION, null) })
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
