package com.otakam.app.ui.onboarding

import android.content.Context
import androidx.core.content.edit

/**
 * L'accueil : a montrer, ou deja passe.
 *
 * Il se montre a l'installation, puis a chaque nouvelle version, a tout le monde, connecte et premium compris
 * (demande de Luc, 2026-12-23). La page des boutons et la mini-visite ne viennent qu'a l'installation neuve :
 * apres une mise a jour, l'utilisateur les connait deja.
 */
object OnboardingPrefs {
    private const val PREFS_NAME = "onboarding_prefs"
    private const val KEY_PENDING = "pending"
    private const val KEY_FRESH_INSTALL = "fresh_install"

    /** Le versionCode pour lequel l'accueil a deja ete propose. */
    private const val KEY_OFFERED_VERSION = "offered_version"

    /** A appeler au demarrage, AVANT que la base ne s'ouvre : c'est son absence qui dit l'installation neuve. */
    fun decide(context: Context, databaseExists: Boolean, versionCode: Int) {
        val preferences = preferences(context)
        if (preferences.getInt(KEY_OFFERED_VERSION, 0) == versionCode) return
        // Un accueil quitte en route avant la mise a jour garde ses pages.
        val freshInstall = if (preferences.contains(KEY_PENDING)) pending(context) && isFreshInstall(context) else !databaseExists
        preferences.edit(commit = true) {
            putInt(KEY_OFFERED_VERSION, versionCode)
            putBoolean(KEY_PENDING, true)
            putBoolean(KEY_FRESH_INSTALL, freshInstall)
        }
    }

    fun pending(context: Context): Boolean = preferences(context).getBoolean(KEY_PENDING, false)

    /** L'accueil d'une installation neuve : lui seul a la page des boutons et enchaine sur la mini-visite. */
    fun isFreshInstall(context: Context): Boolean = preferences(context).getBoolean(KEY_FRESH_INSTALL, true)

    fun markDone(context: Context) = preferences(context).edit { putBoolean(KEY_PENDING, false) }

    private fun preferences(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
