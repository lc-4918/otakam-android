package com.otakam.app.ui.routes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.otakam.app.OtakamApp
import com.otakam.app.R
import com.otakam.app.account.ExternalBrowser
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.publication.PublicationDiscipline
import com.otakam.app.data.publication.PublicationDocument
import com.otakam.app.data.publication.PublicationDraft
import com.otakam.app.data.publication.PublicationOutcome
import com.otakam.app.ui.components.CompactOutlinedTextField
import com.otakam.app.ui.settings.ProvideSettingsPalette
import com.otakam.app.ui.settings.SettingsSwitch
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.launch

/** Les limites du serveur (PublicationService) : au-dela, il refuse. */
internal const val PUBLICATION_MAX_NAME = 120
internal const val PUBLICATION_MAX_DESCRIPTION = 2000

/** Le site, pour les conditions d'utilisation et la page d'une trace ; vide hors de l'application. */
private fun sitePage(app: OtakamApp?, path: String): String? = app?.accountSession?.sitePage(path)

/**
 * Publier une trace sur otakam.com, ou mettre a jour sa publication (meme fenetre, preremplie depuis la
 * couche) : nom, description, discipline, l'avertissement sur le depart et l'arrivee, et la licence a
 * accepter. Comme sur le site (Mes parcours), l'interrupteur de la licence est a allumer a chaque envoi : le serveur
 * la demande a chaque fois.
 *
 * [send] : l'envoi, par defaut celui de l'application (cf. LayerPublisher) ; les tests en donnent un autre.
 */
@Composable
internal fun PublishLayerDialog(
    layer: LayerEntity,
    defaultProfile: String?,
    onDismiss: () -> Unit,
    send: (suspend (PublicationDraft) -> PublicationOutcome)? = null,
) {
    val context = LocalContext.current
    val app = context.applicationContext as? OtakamApp
    val publish: suspend (PublicationDraft) -> PublicationOutcome = send ?: { draft ->
        app?.layerPublisher?.publish(layer, draft) ?: PublicationOutcome.Offline
    }
    val updating = layer.publicationId != null
    var name by remember { mutableStateOf(layer.name.take(PUBLICATION_MAX_NAME)) }
    var description by remember { mutableStateOf(layer.description.orEmpty().take(PUBLICATION_MAX_DESCRIPTION)) }
    var discipline by remember { mutableStateOf(PublicationDocument.disciplineOf(layer.routingProfile, defaultProfile)) }
    var licenseAccepted by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<PublicationOutcome?>(null) }
    var done by remember { mutableStateOf<PublicationOutcome.Published?>(null) }
    val scope = rememberCoroutineScope()

    done?.let { published ->
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(if (updating) R.string.publish_updated_title else R.string.publish_done_title)) },
            text = { Text(stringResource(R.string.publish_done_body)) },
            confirmButton = {
                val page = published.pageUrl
                if (page != null) {
                    Button(onClick = { ExternalBrowser.open(context, page); onDismiss() },
                        modifier = Modifier.testTag("publish_open_page")) {
                        Text(stringResource(R.string.publish_open_page))
                    }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismiss, colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
        return
    }

    val canSend = !sending && licenseAccepted && name.isNotBlank()
    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text(stringResource(if (updating) R.string.action_update_publication else R.string.action_publish_layer)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.publish_intro), style = MaterialTheme.typography.bodyMedium)
                CompactOutlinedTextField(name, { name = it.take(PUBLICATION_MAX_NAME) }, singleLine = true,
                    label = { Text(stringResource(R.string.publish_name)) },
                    modifier = Modifier.fillMaxWidth().testTag("publish_name"))
                CompactOutlinedTextField(description, { description = it.take(PUBLICATION_MAX_DESCRIPTION) },
                    label = { Text(stringResource(R.string.publish_description)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).testTag("publish_description"))
                Text(stringResource(R.string.publish_discipline), style = MaterialTheme.typography.labelLarge)
                Column {
                    PublicationDiscipline.entries.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(selected = discipline == option, role = Role.RadioButton) { discipline = option }
                                .testTag("publish_discipline_${option.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = discipline == option, onClick = null)
                            Text(stringResource(disciplineLabel(option)), Modifier.padding(start = 8.dp))
                        }
                    }
                }
                Text(
                    stringResource(R.string.publish_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                )
                Row(
                    Modifier.fillMaxWidth()
                        .toggleable(value = licenseAccepted, role = Role.Switch) { licenseAccepted = it }
                        .testTag("publish_license"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.publish_license), style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 12.dp))
                    // La fenetre s'ouvre hors des reglages : sans leur palette, l'interrupteur garderait celle du theme clair.
                    ProvideSettingsPalette(dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                        SettingsSwitch(licenseAccepted, offTrack = MaterialTheme.colorScheme.outline)
                    }
                }
                sitePage(app, "/terms")?.let { terms ->
                    TextButton(onClick = { ExternalBrowser.open(context, terms) }) {
                        Text(stringResource(R.string.publish_terms))
                    }
                }
                problem?.let { outcome ->
                    Text(publicationProblem(outcome), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("publish_problem"))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSend,
                onClick = {
                    sending = true
                    problem = null
                    scope.launch {
                        val outcome = publish(PublicationDraft(name, description, discipline, licenseAccepted))
                        sending = false
                        when (outcome) {
                            is PublicationOutcome.Published -> done = outcome
                            else -> problem = outcome
                        }
                    }
                },
                modifier = Modifier.testTag("publish_send"),
            ) {
                Text(stringResource(if (updating) R.string.publish_update_button else R.string.publish_button))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !sending,
                colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * Retirer la publication d'une trace, apres confirmation : elle quitte tout de suite la carte de tous, la
 * couche reste dans la bibliotheque du telephone.
 */
@Composable
internal fun WithdrawPublicationDialog(
    layer: LayerEntity,
    onDismiss: () -> Unit,
    withdraw: (suspend () -> PublicationOutcome)? = null,
) {
    val app = LocalContext.current.applicationContext as? OtakamApp
    val send: suspend () -> PublicationOutcome = withdraw ?: { app?.layerPublisher?.withdraw(layer) ?: PublicationOutcome.Offline }
    var sending by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<PublicationOutcome?>(null) }
    var finished by remember { mutableStateOf<PublicationOutcome?>(null) }
    val scope = rememberCoroutineScope()

    finished?.let { outcome ->
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.action_withdraw_publication)) },
            text = {
                Text(stringResource(if (outcome == PublicationOutcome.Gone) R.string.publication_gone
                    else R.string.publication_withdrawn), Modifier.testTag("withdraw_result"))
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text(stringResource(R.string.withdraw_publication_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.withdraw_publication_body, layer.name))
                problem?.let { Text(publicationProblem(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = !sending,
                onClick = {
                    sending = true
                    problem = null
                    scope.launch {
                        val outcome = send()
                        sending = false
                        if (outcome == PublicationOutcome.Withdrawn || outcome == PublicationOutcome.Gone) finished = outcome
                        else problem = outcome
                    }
                },
                modifier = Modifier.testTag("withdraw_confirm"),
            ) { Text(stringResource(R.string.withdraw_publication_button)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !sending,
                colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun disciplineLabel(discipline: PublicationDiscipline): Int = when (discipline) {
    PublicationDiscipline.HIKING -> R.string.publish_discipline_hiking
    PublicationDiscipline.MOUNTAIN_BIKE -> R.string.publish_discipline_mtb
    PublicationDiscipline.TREKKING_BIKE -> R.string.publish_discipline_trekking
}

/** Le message d'un echec, d'apres le code stable du serveur. */
@Composable
internal fun publicationProblem(outcome: PublicationOutcome): String = when (outcome) {
    PublicationOutcome.Offline -> stringResource(R.string.publication_error_offline)
    PublicationOutcome.SignedOut -> stringResource(R.string.publication_error_signed_out)
    PublicationOutcome.NoLine -> stringResource(R.string.publication_error_no_line)
    PublicationOutcome.Gone -> stringResource(R.string.publication_gone)
    is PublicationOutcome.Refused -> when (outcome.code) {
        "subscription_required" -> stringResource(R.string.publication_error_premium)
        "publication_forbidden" -> stringResource(R.string.publication_error_forbidden)
        "outside_coverage" -> stringResource(R.string.publication_error_outside)
        "too_short" -> stringResource(R.string.publication_error_too_short)
        "too_long" -> stringResource(R.string.publication_error_too_long)
        "daily_limit" -> stringResource(R.string.publication_error_daily_limit)
        "invalid_name" -> stringResource(R.string.publication_error_name)
        "description_too_long" -> stringResource(R.string.publication_error_description)
        "invalid_geometry" -> stringResource(R.string.publication_error_no_line)
        else -> stringResource(R.string.publication_error_other, outcome.code ?: "?")
    }
    else -> stringResource(R.string.publication_error_other, "?")
}
