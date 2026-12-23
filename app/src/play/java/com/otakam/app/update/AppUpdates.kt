package com.otakam.app.update

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable

/**
 * La variante du Play Store ne se met pas a jour elle-meme : Google l'interdit et s'en charge. Memes
 * fonctions que dans src/github, sans effet.
 */
@Suppress("UNUSED_PARAMETER")
object AppUpdates {
    fun setAppVisible(visible: Boolean) = Unit

    fun resumeInstallIfAsked(context: Context, intent: Intent?) = Unit

    fun sweepDownloads(context: Context) = Unit

    @Composable
    fun StartupCheck(enabled: Boolean, postponed: Boolean) = Unit
}
