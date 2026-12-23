package com.otakam.app.ui.location

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.otakam.app.R
import com.otakam.app.ui.theme.brandedText

/**
 * A quoi sert la position, dit juste avant la demande d'Android.
 *
 * Google l'exige d'une application qui lit la position ecran eteint : dans l'application meme, avant
 * l'autorisation, avec un accord donne d'un geste. Quitter la boite n'est pas un accord.
 */
@Composable
fun LocationDisclosureDialog(onAccept: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.location_disclosure_title)) },
        text = {
            Text(brandedText(stringResource(R.string.location_disclosure_text)), Modifier.verticalScroll(rememberScrollState()))
        },
        confirmButton = { TextButton(onClick = onAccept) { Text(stringResource(R.string.action_continue)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.update_action_later)) } },
    )
}
