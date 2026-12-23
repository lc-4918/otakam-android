package com.otakam.app.update

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Tout ce que le code commun connait de la mise a jour de l'application. Chaque variante a le sien : ici
 * l'application se met a jour elle-meme depuis GitHub, dans `play` rien ne se passe (cf. src/play).
 */
object AppUpdates {
    fun setAppVisible(visible: Boolean) {
        UpdateInstaller.appVisible = visible
    }

    /** "Installer" dans la notification "mise a jour telechargee" : le telechargement fini passe a l'installation. */
    fun resumeInstallIfAsked(context: Context, intent: Intent?) {
        if (intent?.action == UpdateDone.ACTION_INSTALL_UPDATE) UpdateInstaller.resumeInstall(context)
    }

    /**
     * Ménage des APK de mise à jour : DownloadManager les dépose dans le dossier privé de l'application et
     * rien ne les en retirait, si bien qu'il en restait un par mise à jour - 176 Mo relevés sur un téléphone,
     * presque trois fois le poids de l'application. Au démarrage et non après l'installation : à ce moment-là
     * l'installateur système lit encore le fichier, et l'application est de toute façon remplacée puis
     * relancée (cf. UpdateManager.sweepDownloads).
     */
    fun sweepDownloads(context: Context) {
        UpdateManager.sweepDownloads(context)
    }

    /**
     * Verification au demarrage, une seule fois par lancement : ni un aller-retour dans les reglages ni une
     * rotation ne la relancent. Silencieuse par nature : ni erreur reseau ni "aucune mise a jour" ne sont
     * montrees ici, contrairement au bouton des reglages. [postponed] : trouvee, elle attend pour s'annoncer.
     */
    @Composable
    fun StartupCheck(enabled: Boolean, postponed: Boolean) {
        var pending by remember { mutableStateOf<ReleaseInfo?>(null) }
        var done by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(enabled) {
            if (!enabled || done || !UpdateManager.isSupported) return@LaunchedEffect
            done = true
            (UpdateManager.check() as? UpdateCheck.Available)?.let { pending = it.release }
        }
        UpdateFlow(release = pending.takeUnless { postponed }, onDone = { pending = null })
    }
}
