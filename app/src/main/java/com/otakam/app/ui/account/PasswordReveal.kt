package com.otakam.app.ui.account

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.otakam.app.R

/** Plus petit que les 24 dp d'usage : l'oeil accompagne le champ sans peser plus que le texte saisi. La
 *  cible du doigt reste de 48 dp. */
private val RevealIconSize = 18.dp

/** Ce qu'affiche un champ de mot de passe : des points tant que [shown] est faux. */
internal fun passwordTransformation(shown: Boolean): VisualTransformation =
    if (shown) VisualTransformation.None else PasswordVisualTransformation()

/**
 * L'oeil au bout d'un champ de mot de passe : il affiche ou masque ce qui est saisi. Le mot de passe est
 * masque par defaut, l'icone montre le geste a faire (oeil ouvert pour afficher, barre pour masquer).
 */
@Composable
internal fun PasswordRevealButton(shown: Boolean, fieldTag: String, onToggle: () -> Unit) {
    IconButton(onClick = onToggle, modifier = Modifier.testTag("${fieldTag}_reveal")) {
        Icon(if (shown) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
            contentDescription = stringResource(if (shown) R.string.content_desc_hide_password else R.string.content_desc_show_password),
            modifier = Modifier.size(RevealIconSize))
    }
}
