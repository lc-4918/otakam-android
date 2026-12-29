package com.otakam.app.ui.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.otakam.app.R
import com.otakam.app.data.db.FolderEntity
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.repo.OtakamRepository
import com.otakam.app.domain.geo.RecordingName
import com.otakam.app.ui.components.CompactOutlinedTextField
import com.otakam.app.ui.routes.MainViewModel.EditedTrackDestination
import com.otakam.app.ui.settings.PickRow
import com.otakam.app.ui.settings.ProvideSettingsPalette
import com.otakam.app.ui.settings.SettingsCard
import com.otakam.app.ui.settings.settingsPalette
import com.otakam.app.ui.theme.Spacing

/** "Nouvelle trace" d'office pour une sortie enregistree, qu'on ne veut pas perdre, et si la trace a disparu. */
internal fun replacesByDefault(original: LayerEntity?): Boolean =
    original != null && original.source != OtakamRepository.RECORDING_SOURCE

/**
 * "Enregistrer la trace" : la remplacer, ou en creer une nouvelle, dans une seule fenetre (choix de Luc du
 * 2026-12-29).
 *
 * [original] est la trace de la bibliotheque, null si elle a ete supprimee entre-temps, ici ou par la
 * synchronisation : seule une nouvelle trace est alors possible.
 */
@Composable
internal fun SaveEditedTrackDialog(
    edited: EditedTrack,
    original: LayerEntity?,
    layers: List<LayerEntity>,
    folders: List<FolderEntity>,
    dark: Boolean,
    /** L'enregistrement est en cours : la fenetre attend, sans pouvoir repartir une seconde fois. */
    saving: Boolean,
    onSave: (EditedTrackDestination) -> Unit,
    onDismiss: () -> Unit,
) {
    var replacing by remember(original == null) { mutableStateOf(replacesByDefault(original)) }
    var folderId by remember { mutableStateOf(original?.folderId) }
    var typedName by remember { mutableStateOf<String?>(null) }
    val suggestedName = remember(folderId, layers) {
        RecordingName.unique(edited.name, layers.filter { it.folderId == folderId }.map { it.name })
    }
    val newName = typedName ?: suggestedName
    val rootName = stringResource(R.string.label_root)
    ProvideSettingsPalette(dark = dark) {
        val palette = settingsPalette
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = palette.screen,
            title = { Text(stringResource(R.string.steps_edit_save_title), color = palette.label) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    if (original == null) Text(stringResource(R.string.steps_edit_save_gone), color = palette.label)
                    else Column(Modifier.selectableGroup()) {
                        SaveChoice(
                            selected = replacing, testTag = "save_edited_replace",
                            title = stringResource(R.string.steps_edit_save_replace, edited.name),
                            hint = stringResource(R.string.steps_edit_save_replace_hint),
                        ) { replacing = true }
                        SaveChoice(
                            selected = !replacing, testTag = "save_edited_new",
                            title = stringResource(R.string.steps_edit_save_new),
                            hint = listOfNotNull(
                                stringResource(R.string.steps_edit_save_new_hint, edited.name),
                                if (original.hasPoints) stringResource(R.string.steps_edit_save_new_points) else null,
                            ).joinToString(" "),
                        ) { replacing = false }
                    }
                    if (replacing) {
                        if (edited.losesTimes) Text(stringResource(R.string.steps_edit_save_times),
                            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.testTag("save_edited_times"))
                        if (original?.publicationId != null) Text(stringResource(R.string.steps_edit_save_published),
                            color = palette.subtle, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.testTag("save_edited_published"))
                    } else {
                        CompactOutlinedTextField(
                            value = newName, onValueChange = { typedName = it }, singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("save_edited_name"),
                            label = { Text(stringResource(R.string.recording_finish_name)) },
                        )
                        if (folders.isNotEmpty()) SettingsCard {
                            PickRow(
                                stringResource(R.string.recording_finish_folder), folderId,
                                listOf<Long?>(null) + folders.map { it.id },
                                optionLabel = { id -> folders.firstOrNull { it.id == id }?.name ?: rootName },
                            ) { folderId = it }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSave(if (replacing) EditedTrackDestination.Replace(edited.name)
                            else EditedTrackDestination.NewTrack(newName, folderId))
                    },
                    enabled = !saving && (replacing || newName.isNotBlank()),
                    modifier = Modifier.testTag("save_edited_confirm"),
                ) { Text(stringResource(R.string.planner_action_save)) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss, enabled = !saving) {
                    Text(stringResource(R.string.action_cancel), color = palette.accent)
                }
            },
        )
    }
}

@Composable
private fun SaveChoice(selected: Boolean, title: String, hint: String, testTag: String, onSelect: () -> Unit) {
    val palette = settingsPalette
    Row(
        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = Spacing.s).testTag(testTag),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.label, style = MaterialTheme.typography.bodyLarge)
            Text(hint, color = palette.subtle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Une question a deux reponses, texte seul des deux cotes : aucun bouton plein. */
@Composable
private fun QuestionDialog(
    title: String, text: String, confirm: String?, dismiss: String, onConfirm: () -> Unit, onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = {
        if (confirm != null) TextButton(onClick = onConfirm, modifier = Modifier.testTag("edit_question_confirm")) { Text(confirm) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(dismiss) } },
)

/** Quitter une trace modifiee sans l'enregistrer. */
@Composable
internal fun QuitEditDialog(name: String, onQuit: () -> Unit, onDismiss: () -> Unit) = QuestionDialog(
    title = stringResource(R.string.steps_edit_quit_title), text = stringResource(R.string.steps_edit_quit_text, name),
    confirm = stringResource(R.string.steps_edit_quit_confirm), dismiss = stringResource(R.string.action_continue),
    onConfirm = onQuit, onDismiss = onDismiss,
)

/** Le panneau porte deja un itineraire, que l'ouverture de la trace effacerait. */
@Composable
internal fun ReplaceRouteDialog(onReplace: () -> Unit, onDismiss: () -> Unit) = QuestionDialog(
    title = stringResource(R.string.steps_edit_busy_title), text = stringResource(R.string.steps_edit_busy_text),
    confirm = stringResource(R.string.steps_edit_busy_confirm), dismiss = stringResource(R.string.action_cancel),
    onConfirm = onReplace, onDismiss = onDismiss,
)

/** Une trace en plusieurs morceaux se joint d'abord. [onJoin] nul quand la retouche est eteinte dans les reglages. */
@Composable
internal fun SeveralPartsDialog(onJoin: (() -> Unit)?, onDismiss: () -> Unit) = QuestionDialog(
    title = stringResource(R.string.steps_edit_several_title), text = stringResource(R.string.steps_edit_several_text),
    confirm = if (onJoin == null) null else stringResource(R.string.edit_join_confirm),
    dismiss = stringResource(R.string.action_cancel), onConfirm = { onJoin?.invoke() }, onDismiss = onDismiss,
)

/** Changer de discipline refait toute la trace. */
@Composable
internal fun ChangeDisciplineDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = QuestionDialog(
    title = stringResource(R.string.steps_edit_discipline_title), text = stringResource(R.string.steps_edit_discipline_text),
    confirm = stringResource(R.string.steps_edit_discipline_confirm), dismiss = stringResource(R.string.action_cancel),
    onConfirm = onConfirm, onDismiss = onDismiss,
)
