package com.tunturo.app.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Le passage de Tunturo a Otakam (decision du 2026-12-12) : Otakam est une AUTRE application (com.otakam.app),
 * que la mise a jour de Tunturo ne peut pas installer (son installateur est lie a son propre paquet, cf.
 * UpdateInstaller). Tunturo l'annonce donc lui-meme, a chaque demarrage :
 * - tant qu'Otakam n'est pas publiee, rien ;
 * - publiee mais pas installee : sauvegarder, puis installer Otakam (l'APK s'ouvre dans le navigateur) ;
 * - installee : restaurer la sauvegarde dans Otakam, puis desinstaller Tunturo.
 *
 * "Publiee" se lit au fichier otakam-release.json que la CI d'Otakam joint a chacune de ses releases, sur le
 * meme depot (GitHub redirige l'ancienne adresse quand le depot est renomme).
 */
object OtakamTransition {
    const val OTAKAM_PACKAGE = "com.otakam.app"
    internal const val MANIFEST_URL = "https://github.com/lc-4918/tunturo/releases/latest/download/otakam-release.json"

    sealed interface Stage {
        /** Otakam n'est pas encore publiee (ou le reseau manque) : on ne dit rien. */
        data object Silent : Stage

        /** Otakam est publiee : l'installer, apres avoir sauvegarde. [apkUrl] : l'APK pour cet appareil. */
        data class Install(val apkUrl: String) : Stage

        /** Otakam est sur le telephone : y restaurer la sauvegarde, puis desinstaller Tunturo. */
        data object Installed : Stage
    }

    /** L'etape ou en est l'utilisateur. Otakam installee l'emporte : elle se voit meme sans reseau. */
    fun stage(release: ReleaseInfo?, otakamInstalled: Boolean, abis: List<String>): Stage = when {
        otakamInstalled -> Stage.Installed
        release != null -> Stage.Install(release.urlFor(abis))
        else -> Stage.Silent
    }

    fun isOtakamInstalled(context: Context): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(OTAKAM_PACKAGE, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(OTAKAM_PACKAGE, 0)
        }
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** Lit le reseau si besoin : a appeler une fois par demarrage. */
    suspend fun current(context: Context): Stage = withContext(Dispatchers.IO) {
        val installed = isOtakamInstalled(context)
        val release = if (installed) null else UpdateManager.fetchRelease(MANIFEST_URL)
        stage(release, installed, Build.SUPPORTED_ABIS.orEmpty().toList())
    }
}
