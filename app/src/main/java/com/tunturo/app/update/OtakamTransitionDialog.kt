package com.tunturo.app.update

import android.content.Intent
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.tunturo.app.R
import com.tunturo.app.ui.theme.brandedText

/**
 * L'annonce du passage a Otakam (cf. [OtakamTransition]). Trois choix : repousser, ouvrir les parametres
 * pour sauvegarder, et l'action de l'etape : installer Otakam (l'APK dans le navigateur, qui sait le
 * telecharger puis l'ouvrir dans l'installateur d'Android) ou l'ouvrir une fois installee.
 */
@Composable
fun OtakamTransitionDialog(stage: OtakamTransition.Stage, onBackup: () -> Unit, onLater: () -> Unit) {
    val context = LocalContext.current
    val installed = stage is OtakamTransition.Stage.Installed
    AlertDialog(
        onDismissRequest = onLater,
        title = {
            Text(brandedText(stringResource(
                if (installed) R.string.otakam_transition_installed_title else R.string.otakam_transition_title)))
        },
        text = {
            Text(brandedText(stringResource(
                if (installed) R.string.otakam_transition_installed_text else R.string.otakam_transition_install_text)))
        },
        confirmButton = {
            TextButton(onClick = {
                onLater()
                val intent = when (stage) {
                    is OtakamTransition.Stage.Install -> Intent(Intent.ACTION_VIEW, stage.apkUrl.toUri())
                    else -> context.packageManager.getLaunchIntentForPackage(OtakamTransition.OTAKAM_PACKAGE)
                }
                intent?.let { runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            }) {
                Text(stringResource(
                    if (installed) R.string.otakam_transition_action_open else R.string.otakam_transition_action_install))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onLater) { Text(stringResource(R.string.update_action_later)) }
                TextButton(onClick = onBackup) { Text(stringResource(R.string.otakam_transition_action_backup)) }
            }
        },
    )
}
