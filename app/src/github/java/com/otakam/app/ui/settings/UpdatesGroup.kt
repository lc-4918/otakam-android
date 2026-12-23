package com.otakam.app.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.update.ReleaseInfo
import com.otakam.app.update.UpdateCheck
import com.otakam.app.update.UpdateFlow
import com.otakam.app.update.UpdateManager
import kotlinx.coroutines.launch

/** Les mises a jour, un groupe a elles : c'est l'application qui se renouvelle, rien d'autre. */
@Composable internal fun UpdatesGroup(cur: SettingsEntity, vm: SettingsViewModel) {
    GroupTitle(stringResource(R.string.settings_label_updates))
    SettingsCard { UpdatesRow(cur, vm) }
}

/**
 * Reglage "Mises a jour" : mode Auto/Manuel, et en Manuel seulement le bouton de verification immediate.
 *
 * **Le bouton est SOUS la ligne, aligne a droite**, et non au bout de celle-ci. Il y etait, et la ligne
 * n'en voulait pas : son contenu de fin partage sa largeur avec le libelle, qui a le poids. Une troisieme
 * commande comprimait donc "Mises a jour" jusqu'a le faire disparaitre, et la ligne enflait en hauteur
 * pour loger le texte replie - un grand vide au-dessus de trois commandes sans intitule.
 *
 * En build debug, la verification est inoperante (cf. UpdateManager.isSupported) : on le dit plutot que de
 * laisser un bouton qui ne repondrait jamais rien.
 */
@Composable private fun ColumnScopeMarker.UpdatesRow(cur: SettingsEntity, vm: SettingsViewModel) {
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<ReleaseInfo?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val upToDate = stringResource(R.string.update_none_available)
    val failed = stringResource(R.string.update_check_failed)

    // Un select plutot que deux puces : deux choix exclusifs, dont on ne lit que celui en cours.
    PickRow(
        stringResource(R.string.settings_label_updates),
        if (cur.updateCheckMode == "manual") "manual" else "auto", listOf("auto", "manual"),
        optionLabel = { stringResource(if (it == "manual") R.string.update_mode_manual else R.string.update_mode_auto) },
    ) { vm.save(cur.copy(updateCheckMode = it)) }
    if (UpdateManager.isSupported && cur.updateCheckMode == "manual") {
        RowTrailingBelow {
            if (checking) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                InlineButton(stringResource(R.string.update_action_check)) {
                    checking = true; message = null
                    scope.launch {
                        when (val r = UpdateManager.check()) {
                            is UpdateCheck.Available -> found = r.release
                            UpdateCheck.UpToDate -> message = upToDate
                            UpdateCheck.Failed -> message = failed
                        }
                        checking = false
                    }
                }
            }
        }
    }
    // En build debug, la verification est inoperante (cf. UpdateManager.isSupported) : on le dit plutot
    // que de laisser un bouton qui ne repondrait jamais rien.
    if (!UpdateManager.isSupported) Hint(stringResource(R.string.update_unsupported_debug))
    message?.let { Hint(it) }
    UpdateFlow(release = found, onDone = { found = null })
}
