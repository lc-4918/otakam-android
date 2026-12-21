package com.otakam.app.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otakam.app.R

/** La hauteur du bouton "Importer", celle des boutons de la barre du bas du menu lateral. */
internal val ImportButtonHeight = 42.dp

/**
 * Le bouton "Importer" : une pilule pleine a la couleur d'accent, l'icone d'import et le libelle en gras.
 * Celui de la barre du bas du menu lateral (la bibliotheque), et "Enregistrer" du calcul d'itineraire, qui
 * range le parcours dans la bibliotheque : un seul aspect pour ce geste dans toute l'app.
 *
 * [enabled] faux : grise a sa place, sans ombre (le calcul d'itineraire, tant qu'aucun parcours n'est calcule).
 */
@Composable
internal fun ImportButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.action_import),
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(ImportButtonHeight),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Icon(painterResource(R.drawable.ic_settings_import), null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
