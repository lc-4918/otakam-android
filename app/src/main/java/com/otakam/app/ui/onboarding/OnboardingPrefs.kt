package com.otakam.app.ui.onboarding

import android.content.Context
import androidx.core.content.edit

/**
 * L'accueil du premier lancement : a montrer, ou deja passe.
 *
 * La question se tranche une fois pour toutes, au tout premier demarrage : une base deja presente est celle d'un
 * utilisateur qui met a jour, ou d'une sauvegarde restauree par Android, et l'accueil ne lui apprendrait rien.
 */
object OnboardingPrefs {
    private const val PREFS_NAME = "onboarding_prefs"
    private const val KEY_PENDING = "pending"

    /** A appeler au demarrage, AVANT que la base ne s'ouvre : c'est son absence qui dit l'installation neuve. */
    fun decide(context: Context, databaseExists: Boolean) {
        val preferences = preferences(context)
        if (!preferences.contains(KEY_PENDING)) preferences.edit(commit = true) { putBoolean(KEY_PENDING, !databaseExists) }
    }

    fun pending(context: Context): Boolean = preferences(context).getBoolean(KEY_PENDING, false)

    fun markDone(context: Context) = preferences(context).edit { putBoolean(KEY_PENDING, false) }

    private fun preferences(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
