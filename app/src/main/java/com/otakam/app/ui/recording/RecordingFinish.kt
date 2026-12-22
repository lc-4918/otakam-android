package com.otakam.app.ui.recording

import androidx.compose.foundation.layout.PaddingValues
import com.otakam.app.ui.components.DeleteIconButton
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.data.db.FolderEntity
import com.otakam.app.data.repo.OtakamRepository.RecordingFolder
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.location.RecordingSession
import com.otakam.app.ui.components.AnchoredBubble
import com.otakam.app.ui.components.CompactOutlinedTextField
import com.otakam.app.ui.settings.FieldRow
import com.otakam.app.ui.settings.LocalInlinePopups
import com.otakam.app.ui.settings.PickRow
import com.otakam.app.ui.settings.ProvideSettingsPalette
import com.otakam.app.ui.settings.RoutingProfilePicker
import com.otakam.app.ui.settings.RowDivider
import com.otakam.app.ui.settings.SettingsCard
import com.otakam.app.ui.settings.SwitchLine
import com.otakam.app.ui.settings.settingsPalette
import com.otakam.app.ui.settings.TourAwareDialog
import com.otakam.app.ui.tour.TourTarget
import com.otakam.app.ui.tour.tourTarget

/**
 * Largeur de la bulle : la moitie de celle des points d'interet. Deux boutons cote a cote y tiennent, et
 * rien d'autre n'a a y tenir.
 */
private val RecordingBubbleWidth = 168.dp

/**
 * La bulle du bouton d'enregistrement : "Pause" et "Terminer" en enregistrement, "Reprendre" et
 * "Terminer" en pause, cote a cote.
 *
 * La meme bulle que celle des points d'interet (cf. AnchoredBubble) : elle sort du bouton qui l'ouvre, sa
 * pointe le vise. Les deux gestes ont le dessin de ceux du calcul d'itineraire - une icone sur son
 * libelle -, un peu plus grands : on les touche en marchant.
 */
@Composable
fun RecordingMenuBubble(
    open: Boolean,
    paused: Boolean,
    tailFromBottom: Dp,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnchoredBubble(open, RecordingBubbleWidth, tailFromBottom, modifier) { bubbleModifier ->
        Card(
            modifier = bubbleModifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (paused) BubbleAction(Icons.Filled.PlayArrow, stringResource(R.string.recording_action_resume_short), onResume)
                else BubbleAction(Icons.Filled.Pause, stringResource(R.string.recording_action_pause_short), onPause)
                BubbleAction(Icons.Filled.Stop, stringResource(R.string.recording_action_finish), onFinish)
            }
        }
    }
}

/** Un geste de la bulle : l'icone sur son libelle, comme Enregistrer et Exporter du calcul d'itineraire. */
@Composable
private fun BubbleAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.width(72.dp).height(60.dp).clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Les dossiers proposes a la fin d'un enregistrement : la racine d'abord, puis les dossiers existants. */
internal fun recordingFolderOptions(folders: List<FolderEntity>): List<RecordingFolder> =
    listOf(RecordingFolder.Root) + folders.map { RecordingFolder.Existing(it.id) }

/**
 * La boite de fin : le nom du parcours, pre-rempli, et sous "Details" ce qui se regle moins souvent - la
 * discipline, le lissage des altitudes, le dossier (la racine par defaut).
 *
 * [provisionalName] est la des l'ouverture : on peut enregistrer sans attendre. [suggestName] cherche les
 * communes de depart et d'arrivee, parfois longtemps, et son nom prend la place du premier, sauf si l'on a
 * deja touche au champ. Un champ vide reprend le nom propose.
 *
 * Trois issues, en bas, d'apres la maquette de Luc : la corbeille (le parcours est jete, apres
 * confirmation - une sortie perdue d'un appui malheureux ne se rattrape pas), "Continuer" (la boite se
 * ferme, le parcours reste en pause : rien n'est perdu) et "Enregistrer" (il est range).
 */
@Composable
fun RecordingFinishDialog(
    dark: Boolean,
    folders: List<FolderEntity>,
    defaultProfile: RoutingProfile,
    smoothByDefault: Boolean,
    provisionalName: String,
    suggestName: suspend () -> String,
    onSave: (RecordingSession.FinishChoice) -> Unit,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit,
) {
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var suggestedName by rememberSaveable { mutableStateOf(provisionalName) }
    var name by rememberSaveable { mutableStateOf(provisionalName) }
    var typed by rememberSaveable { mutableStateOf(false) }
    var detailsOpen by rememberSaveable { mutableStateOf(false) }
    var profile by remember { mutableStateOf(defaultProfile) }
    var smooth by remember { mutableStateOf(smoothByDefault) }
    var folder by remember { mutableStateOf<RecordingFolder>(RecordingFolder.Root) }
    LaunchedEffect(Unit) {
        val suggested = runCatching { suggestName() }.getOrNull() ?: return@LaunchedEffect
        suggestedName = suggested
        if (!typed) name = suggested
    }
    val rootName = stringResource(R.string.label_root)
    val options = remember(folders) { recordingFolderOptions(folders) }
    ProvideSettingsPalette(dark = dark) {
        val palette = settingsPalette
        FinishWindow(
            onDismiss = onDismiss,
            containerColor = palette.screen,
            title = { Text(stringResource(R.string.recording_finish_title), color = palette.label) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    CompactOutlinedTextField(
                        value = name, onValueChange = { name = it; typed = true }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.recording_finish_name)) },
                    )
                    Spacer(Modifier.height(8.dp))
                    val chevron by animateFloatAsState(if (detailsOpen) 180f else 0f, label = "details")
                    Row(
                        Modifier.clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.Button) { detailsOpen = !detailsOpen }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.recording_finish_details), color = palette.accent,
                            style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(20.dp).rotate(chevron), tint = palette.accent)
                    }
                    AnimatedVisibility(
                        visible = detailsOpen,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                    ) {
                        Column(Modifier.padding(top = 4.dp)) {
                            SettingsCard {
                                FieldRow(stringResource(R.string.recording_finish_discipline)) {
                                    RoutingProfilePicker(profile) { profile = it }
                                }
                                RowDivider()
                                SwitchLine(
                                    stringResource(R.string.settings_label_recording_smooth_elevation), smooth,
                                    info = stringResource(R.string.settings_recording_smooth_elevation_hint),
                                ) { smooth = it }
                                RowDivider()
                                PickRow(
                                    stringResource(R.string.recording_finish_folder), folder, options,
                                    optionLabel = { option ->
                                        when (option) {
                                            RecordingFolder.Root -> rootName
                                            is RecordingFolder.Existing -> folders.firstOrNull { it.id == option.id }?.name.orEmpty()
                                        }
                                    },
                                ) { folder = it }
                            }
                        }
                    }
                }
            },
            buttons = {
                // Les trois boutons repartis sur toute la largeur, avec le meme ecart entre eux.
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // La poubelle de l'application, sans aplat (cf. DeleteIconButton).
                    DeleteIconButton(stringResource(R.string.action_delete), onClick = { confirmDiscard = true },
                        modifier = Modifier.testTag("recording_discard"))
                    // Marges resserrees et libelles sur une ligne : "Enregistrer" se coupait en deux sur un
                    // telephone etroit. "Continuer" est un bouton secondaire : contour et texte verts, sans fond.
                    OutlinedButton(
                        onClick = onDismiss,
                        colors = secondaryButtonColors(),
                        border = secondaryButtonBorder(),
                        contentPadding = FinishButtonPadding,
                    ) {
                        Text(stringResource(R.string.action_continue), maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onSave(RecordingSession.FinishChoice(name.trim().ifBlank { suggestedName }, folder, profile.key, smooth)) },
                        contentPadding = FinishButtonPadding,
                    ) { Text(stringResource(R.string.action_save), maxLines = 1, softWrap = false) }
                }
            },
        )
        if (confirmDiscard) DiscardRecordingDialog(
            onConfirm = { confirmDiscard = false; onDiscard() },
            onDismiss = { confirmDiscard = false },
        )
    }
}

/** La boite de fin ; pendant une visite guidee, la meme posee dans l'ecran (cf. LocalInlinePopups). */
@Composable
private fun FinishWindow(
    onDismiss: () -> Unit, containerColor: Color,
    title: @Composable () -> Unit, text: @Composable () -> Unit, buttons: @Composable () -> Unit,
) {
    if (!LocalInlinePopups.current) {
        AlertDialog(onDismissRequest = onDismiss, containerColor = containerColor, title = title, text = text, confirmButton = buttons)
        return
    }
    TourAwareDialog(onDismiss) {
        Surface(
            Modifier.padding(horizontal = 24.dp).widthIn(max = 560.dp).tourTarget(TourTarget.RECORDING_FINISH),
            shape = MaterialTheme.shapes.extraLarge, color = containerColor,
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ProvideTextStyle(MaterialTheme.typography.headlineSmall, title)
                text()
                buttons()
            }
        }
    }
}

/** Les marges des deux boutons de la fin d'enregistrement : moins larges que celles de Material (24 dp). */
private val FinishButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

/**
 * La confirmation de la corbeille : le parcours ne sera pas range, et ne se recupere pas. "Supprimer" est
 * un bouton plein aux couleurs du theme, donc "Annuler" a cote est un bouton secondaire en contour vert
 * (regle des boutons Annuler a cote d'un bouton plein, cf. secondaryButtonColors).
 */
@Composable
private fun DiscardRecordingDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recording_discard_title)) },
        text = { Text(stringResource(R.string.recording_discard_text)) },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("recording_discard_confirm")) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
