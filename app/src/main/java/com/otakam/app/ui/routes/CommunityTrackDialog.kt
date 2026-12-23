package com.otakam.app.ui.routes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.otakam.app.OtakamApp
import com.otakam.app.R
import com.otakam.app.account.AccountState
import com.otakam.app.account.ExternalBrowser
import com.otakam.app.data.publication.CommunityOutcome
import com.otakam.app.data.publication.CommunityTrack
import com.otakam.app.data.publication.CommunityTrackDetail
import com.otakam.app.data.publication.CommunityTrackService
import com.otakam.app.data.publication.CommunityTracks
import com.otakam.app.data.publication.HiddenAuthor
import com.otakam.app.data.publication.PublicationDiscipline
import com.otakam.app.domain.geo.Format
import com.otakam.app.ui.components.CompactOutlinedTextField
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.launch

/**
 * La fiche d'une trace de la Communaute : son nom, son auteur, sa discipline, sa longueur, puis, une fois le trace
 * complet recu, ses denivelees et sa description. Ajouter a ma bibliotheque en fait une couche ordinaire, copie
 * figee qui cite l'auteur et la licence (cf. CommunityTracks.libraryDocument) ; Signaler est reserve aux comptes
 * connectes. Masquer cet auteur ne demande pas de compte (cf. HiddenAuthors).
 *
 * [onAdd] recoit le GeoJSON de la couche et sa discipline (cle de RoutingProfile).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CommunityTrackDialog(
    track: CommunityTrack,
    imperial: Boolean,
    onDismiss: () -> Unit,
    onAdd: (geoJson: String, routingProfile: String?) -> Unit,
    onHideAuthor: (author: HiddenAuthor) -> Unit,
    service: CommunityTrackService? = null,
    signedIn: Boolean? = null,
) {
    val context = LocalContext.current
    val app = context.applicationContext as? OtakamApp
    val trackService = service ?: app?.communityTrackService
    val accountSignedIn = signedIn ?: (app?.accountSession?.state?.collectAsState()?.value is AccountState.SignedIn)
    var detail by remember(track.id) { mutableStateOf<CommunityTrackDetail?>(null) }
    var problem by remember(track.id) { mutableStateOf<CommunityOutcome<*>?>(null) }
    var reporting by remember(track.id) { mutableStateOf(false) }
    var hidingAuthor by remember(track.id) { mutableStateOf(false) }
    val attribution = stringResource(R.string.community_attribution, track.author)

    LaunchedEffect(track.id, trackService) {
        when (val outcome = trackService?.detail(track.id) ?: CommunityOutcome.Offline) {
            is CommunityOutcome.Done -> detail = outcome.value
            else -> problem = outcome
        }
    }

    if (reporting) {
        ReportCommunityTrackDialog(track, trackService, onDismiss = { reporting = false })
        return
    }

    if (hidingAuthor) {
        HideAuthorDialog(track.author, onConfirm = { onHideAuthor(HiddenAuthor(track.authorId, track.author)) }, onDismiss = { hidingAuthor = false })
        return
    }

    val publication = detail?.publication
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(track.name, Modifier.testTag("community_name")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.community_by_author, track.author),
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("community_author"))
                val facts = buildList {
                    track.discipline?.let { add(stringResource(disciplineName(it))) }
                    add(Format.distance(track.lengthMeters.toDouble(), imperial))
                    publication?.ascentMeters?.let { add("D+ " + Format.elevation(it.toDouble(), imperial)) }
                    publication?.descentMeters?.let { add("D- " + Format.elevation(it.toDouble(), imperial)) }
                }
                Text(facts.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("community_facts"))
                publication?.description?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("community_description"))
                }
                Text(stringResource(R.string.community_license), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                problem?.let { outcome ->
                    Text(communityProblem(outcome), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("community_problem"))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    publication?.pageUrl?.let { page ->
                        TextButton(onClick = { ExternalBrowser.open(context, page) }, Modifier.testTag("community_open_page")) {
                            Text(stringResource(R.string.community_open_page))
                        }
                    }
                    if (accountSignedIn) {
                        TextButton(onClick = { reporting = true }, Modifier.testTag("community_report")) {
                            Text(stringResource(R.string.community_report))
                        }
                    }
                    if (track.author.isNotBlank()) {
                        TextButton(onClick = { hidingAuthor = true }, Modifier.testTag("community_hide_author")) {
                            Text(stringResource(R.string.community_hide_author))
                        }
                    }
                }
            }
        },
        confirmButton = {
            val current = detail
            Button(
                enabled = current != null,
                onClick = {
                    val document = current?.let { CommunityTracks.libraryDocument(it, attribution) }
                    if (document == null) problem = CommunityOutcome.Refused("invalid_geometry")
                    else onAdd(document, CommunityTracks.routingProfileOf(track.discipline))
                },
                modifier = Modifier.testTag("community_add"),
            ) { Text(stringResource(R.string.community_add)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

/** Confirmer qu'un auteur ne doit plus etre vu, en disant ou revenir en arriere. */
@Composable
private fun HideAuthorDialog(author: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.community_hide_author_title, author)) },
        text = {
            Text(stringResource(R.string.community_hide_author_text, stringResource(R.string.settings_tab_general),
                stringResource(R.string.settings_hidden_authors)))
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("community_hide_author_confirm")) {
                Text(stringResource(R.string.community_hide_author))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/** Signaler une trace de la Communaute : un motif, un commentaire facultatif. Le site seul decide de la suite. */
@Composable
internal fun ReportCommunityTrackDialog(track: CommunityTrack, service: CommunityTrackService?, onDismiss: () -> Unit) {
    var reason by remember { mutableStateOf<String?>(null) }
    var comment by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<CommunityOutcome<*>?>(null) }
    var sent by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (sent) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.community_report)) },
            text = { Text(stringResource(R.string.community_report_sent), Modifier.testTag("community_report_sent")) },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text(stringResource(R.string.community_report_title, track.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CommunityTrackService.REPORT_REASONS.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = reason == option, role = Role.RadioButton) { reason = option }
                            .testTag("community_reason_$option"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = reason == option, onClick = null)
                        Text(stringResource(reasonLabel(option)), Modifier.padding(start = 8.dp))
                    }
                }
                CompactOutlinedTextField(comment, { comment = it.take(CommunityTrackService.MAX_REPORT_COMMENT) },
                    label = { Text(stringResource(R.string.community_report_comment)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).testTag("community_report_comment"))
                problem?.let { Text(communityProblem(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = !sending && reason != null,
                onClick = {
                    val chosen = reason ?: return@Button
                    sending = true
                    problem = null
                    scope.launch {
                        val outcome = service?.report(track, chosen, comment) ?: CommunityOutcome.Offline
                        sending = false
                        if (outcome is CommunityOutcome.Done) sent = true else problem = outcome
                    }
                },
                modifier = Modifier.testTag("community_report_send"),
            ) { Text(stringResource(R.string.community_report_send)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !sending,
                colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun disciplineName(discipline: PublicationDiscipline): Int = when (discipline) {
    PublicationDiscipline.HIKING -> R.string.publish_discipline_hiking
    PublicationDiscipline.MOUNTAIN_BIKE -> R.string.publish_discipline_mtb
    PublicationDiscipline.TREKKING_BIKE -> R.string.publish_discipline_trekking
}

private fun reasonLabel(reason: String): Int = when (reason) {
    "COPYRIGHT" -> R.string.community_reason_copyright
    "PRIVACY" -> R.string.community_reason_privacy
    "WRONG" -> R.string.community_reason_wrong
    CommunityTrackService.AUTHOR_REASON -> R.string.community_reason_author
    else -> R.string.community_reason_other
}

/** Le message d'un echec de la fiche ou du signalement. */
@Composable
private fun communityProblem(outcome: CommunityOutcome<*>): String = when (outcome) {
    CommunityOutcome.Offline -> stringResource(R.string.community_error_offline)
    CommunityOutcome.Gone -> stringResource(R.string.community_error_gone)
    CommunityOutcome.SignedOut -> stringResource(R.string.community_error_signed_out)
    is CommunityOutcome.Refused -> when (outcome.code) {
        "already_reported" -> stringResource(R.string.community_error_already_reported)
        "own_publication" -> stringResource(R.string.community_error_own)
        "invalid_geometry" -> stringResource(R.string.publication_error_no_line)
        else -> stringResource(R.string.community_error_other, outcome.code ?: "?")
    }
    is CommunityOutcome.Done -> ""
}
