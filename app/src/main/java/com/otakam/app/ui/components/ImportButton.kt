package com.otakam.app.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.otakam.app.R

/** La hauteur du bouton "Importer", celle des boutons de la barre du bas du menu lateral. */
internal val ImportButtonHeight = 42.dp

/**
 * Le bouton "Importer" : une pilule pleine a la couleur d'accent, l'icone d'import et le libelle en gras.
 * Celui de la barre du bas du menu lateral (la bibliotheque).
 */
@Composable
internal fun ImportButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.action_import),
    enabled: Boolean = true,
) {
    FilledPillButton(onClick, painterResource(R.drawable.ic_settings_import), label, modifier, enabled)
}

/** La pilule pleine : le geste principal d'un panneau, avec son icone. */
@Composable
internal fun FilledPillButton(
    onClick: () -> Unit, icon: Painter, label: String, modifier: Modifier = Modifier, enabled: Boolean = true,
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
    ) { PillContent(icon, label) }
}

/** La meme pilule en contour : le second geste, a cote d'une pilule pleine. */
@Composable
internal fun OutlinedPillButton(
    onClick: () -> Unit, icon: Painter, label: String, modifier: Modifier = Modifier, enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(ImportButtonHeight),
        shape = CircleShape,
        border = BorderStroke(1.dp, if (enabled) scheme.primary else scheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.primary),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) { PillContent(icon, label) }
}

@Composable
private fun PillContent(icon: Painter, label: String) {
    Icon(icon, null, Modifier.size(20.dp))
    Spacer(Modifier.width(8.dp))
    Text(label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
