package com.otakam.app.ui.tour

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.otakam.app.R

/**
 * "Par ou commencer ?", la liste de toutes les visites et la fenetre de fin, l'une ou l'autre.
 *
 * [onStart] : l'ecran se degage pour la visite. [opensMap] : la carte n'est pas encore ouverte (cf.
 * [GuidedTourState.opensMap]).
 */
@Composable
fun GuidedTourDialogs(tour: GuidedTourState, opensMap: Boolean = false, onStart: () -> Unit) {
    val context = LocalContext.current
    fun start(chosen: GuidedTour) { onStart(); tour.start(chosen, opensMap) }
    if (tour.startOpen) {
        TourStartDialog(
            completed = remember { GuidedTourPrefs.completed(context) },
            onChoose = { start(it) },
            onAllTours = { tour.startOpen = false; tour.listOpen = true },
            onDismiss = { tour.startOpen = false },
        )
    }
    if (tour.listOpen) {
        GuidedTourListDialog(
            completed = remember { GuidedTourPrefs.completed(context) },
            onChoose = { start(it) },
            onDismiss = { tour.listOpen = false },
        )
    }
    val finished = tour.running?.takeIf { tour.ended } ?: return
    if (finished.group == null) {
        LaunchedEffect(finished) { tour.quit() }
        return
    }
    LaunchedEffect(finished) { GuidedTourPrefs.markCompleted(context, finished) }
    GuidedTourEndDialog(
        finished = finished,
        suggested = remember(finished) { nextTour(finished, GuidedTourPrefs.completed(context)) },
        onChoose = { start(it) },
        onAllTours = { tour.quit(); tour.listOpen = true },
        onDismiss = { tour.quit() },
    )
}

/** La visite a proposer apres [finished] : la premiere qui suit sans etre faite, puis en reprenant du debut. */
internal fun nextTour(finished: GuidedTour, completed: Set<GuidedTour>, tours: List<GuidedTour> = GuidedTour.listed): GuidedTour? {
    val (before, after) = tours.filter { it != finished && it !in completed }.partition { it.ordinal < finished.ordinal }
    return (after + before).firstOrNull()
}

@Composable
internal fun TourDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        // Le meme gris que le voile des visites.
        SideEffect { window?.setDimAmount(TourDimAlpha) }
        Surface(
            Modifier.padding(horizontal = 16.dp, vertical = 24.dp).widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, content = content,
        )
    }
}

@Composable
internal fun GuidedTourListDialog(completed: Set<GuidedTour>, onChoose: (GuidedTour) -> Unit, onDismiss: () -> Unit) {
    TourDialog(onDismiss) {
        Column {
            Row(Modifier.padding(start = 24.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.tours_title), Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, stringResource(R.string.action_close)) }
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 16.dp).testTag("tour_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TourGroup.entries.forEach { group ->
                    Text(
                        stringResource(group.label), Modifier.padding(start = 12.dp, top = 8.dp).semantics { heading() },
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    GuidedTour.entries.filter { it.group == group }.forEach { tour ->
                        TourRow(tour, completed = tour in completed, onClick = { onChoose(tour) })
                    }
                }
            }
        }
    }
}

@Composable
internal fun TourRow(
    tour: GuidedTour, completed: Boolean, onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.surface, showsSteps: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val steps = pluralStringResource(R.plurals.tour_step_count, tour.steps.size, tour.steps.size)
    val note = if (completed) stringResource(R.string.tour_steps_seen, steps) else steps
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(color)
            .clickable(onClick = onClick)
            .testTag("tour_row_${tour.name}").padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box {
            TourThumbnail(tour, Modifier.size(96.dp, 68.dp).clip(RoundedCornerShape(12.dp)))
            if (completed) Icon(
                Icons.Filled.Check, null,
                Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).background(scheme.primary, CircleShape).padding(3.dp),
                tint = scheme.onPrimary,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(tour.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(tour.summary), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            // Sans le nombre d'etapes, une visite deja vue n'est plus dite que par la coche, muette : TalkBack le lit ici.
            if (showsSteps || completed) Text(note, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun GuidedTourEndDialog(
    finished: GuidedTour, suggested: GuidedTour?, onChoose: (GuidedTour) -> Unit, onAllTours: () -> Unit, onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    TourDialog(onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Check, null, Modifier.size(48.dp).background(scheme.primary, CircleShape).padding(10.dp), tint = scheme.onPrimary)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(finished.endTitle), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.tour_end_text), Modifier.padding(top = 8.dp, bottom = 16.dp),
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
            if (suggested != null) {
                Text(stringResource(R.string.tour_end_next), Modifier.fillMaxWidth().padding(start = 12.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                TourRow(suggested, completed = false, onClick = { onChoose(suggested) })
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onAllTours, modifier = Modifier.testTag("tour_all")) { Text(stringResource(R.string.tour_end_all)) }
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("tour_close")) { Text(stringResource(R.string.action_close)) }
            }
        }
    }
}
