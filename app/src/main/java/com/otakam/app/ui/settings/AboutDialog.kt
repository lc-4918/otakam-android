package com.otakam.app.ui.settings

import com.otakam.app.ui.theme.brandedText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.otakam.app.BuildConfig
import com.otakam.app.R
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors

/**
 * "A propos" : le nom, la version installee, et ou signaler un probleme.
 *
 * La VERSION est ce qu'on vient chercher ici : sans elle, un rapport de bug ne dit pas sur quoi il porte,
 * et l'on ne sait pas si le defaut est deja corrige. Elle vient de la compilation, donc du tag Git qui l'a
 * produite (cf. build.gradle.kts), et non d'une constante qu'on oublierait d'incrementer.
 *
 * @param onFeedback ouvre "Bug ou suggestion" : le formulaire ne demande pas de compte GitHub.
 * @param onPrivacy ouvre la politique de confidentialite, que Google demande de pouvoir lire depuis l'application.
 */
@Composable
fun AboutDialog(onFeedback: () -> Unit, onPrivacy: () -> Unit, onDismiss: () -> Unit) {
    var licensesShown by remember { mutableStateOf(false) }
    if (licensesShown) {
        LicensesDialog(onDismiss = { licensesShown = false })
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(brandedText(stringResource(R.string.app_name))) },
        text = {
            Column {
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.about_report_intro))
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onFeedback, colors = secondaryButtonColors(), border = secondaryButtonBorder(),
                    modifier = Modifier.testTag("about_feedback"),
                ) { Text(stringResource(R.string.feedback_title)) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPrivacy, colors = secondaryButtonColors(), border = secondaryButtonBorder(),
                    modifier = Modifier.testTag("about_privacy"),
                ) { Text(stringResource(R.string.about_privacy)) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { licensesShown = true }, colors = secondaryButtonColors(), border = secondaryButtonBorder(),
                    modifier = Modifier.testTag("about_licenses"),
                ) { Text(stringResource(R.string.about_licenses)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}
