package com.otakam.app.ui.location

import android.content.Context
import androidx.core.content.edit

/** L'explication de l'usage de la position a deja recu une reponse, quelle qu'elle soit. */
object LocationDisclosurePrefs {
    private const val PREFS_NAME = "location_disclosure"
    private const val KEY_ANSWERED = "answered"

    fun answered(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ANSWERED, false)

    fun markAnswered(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit { putBoolean(KEY_ANSWERED, true) }
}
