package com.otakam.app.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.ui.settings.ProvideSettingsPalette
import com.otakam.app.ui.settings.SettingsSwitch

/** Les boutons de la carte masques a l'installation, que l'accueil propose d'allumer. */
internal enum class OptionalMapButton(
    val icon: ImageVector,
    @param:StringRes val label: Int,
    @param:StringRes val purpose: Int,
    val isShown: (SettingsEntity) -> Boolean,
    val withShown: SettingsEntity.(Boolean) -> SettingsEntity,
) {
    PLACE_SEARCH(Icons.Filled.Search, R.string.settings_sw_geocoding, R.string.onboarding_button_search,
        { it.geocodingEnabled }, { copy(geocodingEnabled = it) }),
    DASHBOARD(Icons.Filled.Speed, R.string.settings_sw_track_follow, R.string.onboarding_button_dashboard,
        { it.offTrackAlertEnabled }, { copy(offTrackAlertEnabled = it) }),
    POINTS_OF_INTEREST(Icons.Outlined.BookmarkBorder, R.string.settings_sw_poi, R.string.onboarding_button_poi,
        { it.poiEnabled }, { copy(poiEnabled = it) }),
    MEASURE(Icons.Filled.Straighten, R.string.settings_sw_measure, R.string.onboarding_button_measure,
        { it.trackMeasureEnabled }, { copy(trackMeasureEnabled = it) }),
    TRACK_EDIT(Icons.Outlined.Edit, R.string.settings_sw_track_edit, R.string.onboarding_button_edit,
        { it.trackEditEnabled }, { copy(trackEditEnabled = it) });

    companion object {
        fun shownIn(settings: SettingsEntity): Set<OptionalMapButton> = entries.filterTo(mutableSetOf()) { it.isShown(settings) }
    }
}

/** Les memes reglages, avec ces boutons allumes et les autres boutons facultatifs masques. */
internal fun SettingsEntity.withOptionalButtons(shown: Set<OptionalMapButton>): SettingsEntity =
    OptionalMapButton.entries.fold(this) { settings, button -> button.withShown(settings, button in shown) }

/** "Vos boutons sur la carte" : entre le compte et les visites (choix de Luc, 2026-12-22). */
@Composable
internal fun ButtonsPage(shown: Set<OptionalMapButton>, onChange: (Set<OptionalMapButton>) -> Unit, onContinue: () -> Unit) {
    Surface(Modifier.fillMaxSize().testTag("onboarding_buttons"), color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints {
            val photoHeight = (maxHeight * 0.2f).coerceAtMost(220.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Assombrie en haut : la barre de statut passe dessus.
                Image(
                    painterResource(R.drawable.onboarding_ridge), null,
                    Modifier.fillMaxWidth().height(photoHeight).drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.47f), 0.4f to Color.Transparent))
                    },
                    alignment = Alignment.Center, contentScale = ContentScale.Crop,
                )
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).widthIn(max = 528.dp).fillMaxWidth()
                        .padding(horizontal = 24.dp).padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.onboarding_buttons_title), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge)
                    Text(
                        stringResource(R.string.onboarding_buttons_text, stringResource(R.string.settings_title),
                            stringResource(R.string.settings_tab_map)),
                        Modifier.padding(bottom = 4.dp),
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProvideSettingsPalette(dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                        OptionalMapButton.entries.forEach { button ->
                            ButtonRow(button, button in shown) { on -> onChange(if (on) shown + button else shown - button) }
                        }
                    }
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp).widthIn(max = 480.dp)
                        .fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_buttons_continue"),
                ) { Text(stringResource(R.string.action_continue), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
private fun ButtonRow(button: OptionalMapButton, shown: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer)
            .toggleable(value = shown, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 10.dp).testTag("onboarding_button_${button.name}"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(button.icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(stringResource(button.label), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(button.purpose), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SettingsSwitch(shown)
    }
}
