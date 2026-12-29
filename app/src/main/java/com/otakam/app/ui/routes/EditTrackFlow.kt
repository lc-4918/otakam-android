package com.otakam.app.ui.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.otakam.app.R
import com.otakam.app.data.db.FolderEntity
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.domain.geo.TrackEdit
import com.otakam.app.location.FollowCatalog
import com.otakam.app.location.LocationHub
import com.otakam.app.location.TrackWatch
import com.otakam.app.ui.components.RenderLayer
import com.otakam.app.ui.edit.EditSelection
import com.otakam.app.ui.edit.TrackEditState
import com.otakam.app.ui.planner.QuitEditDialog
import com.otakam.app.ui.planner.ReplaceRouteDialog
import com.otakam.app.ui.planner.RoutePlannerState
import com.otakam.app.ui.planner.SaveEditedTrackDialog
import com.otakam.app.ui.planner.SeveralPartsDialog
import com.otakam.app.ui.planner.TrackOpening
import com.otakam.app.ui.routes.MainViewModel.EditedTrackContent
import com.otakam.app.ui.routes.MainViewModel.TrackOpeningOutcome

/** "Modifier les etapes", du menu d'une trace a son ouverture dans le planificateur : ce que l'ecran doit demander. */
class EditTrackFlow {
    /** Une trace prete a s'ouvrir, en attente : le panneau porte un itineraire qu'elle effacerait. */
    var waiting by mutableStateOf<TrackOpening?>(null)
        private set

    /** Une trace en plusieurs morceaux, a joindre d'abord. */
    var severalParts by mutableStateOf<LayerEntity?>(null)
        private set

    /** L'enregistrement est en cours. */
    var saving by mutableStateOf(false)

    /** [opening] s'ouvre tout de suite si [planner] n'a rien a perdre, sinon apres confirmation. */
    fun open(opening: TrackOpening, planner: RoutePlannerState) {
        val losesSomething = if (planner.edited != null) planner.editUnsaved else planner.open && !planner.isEmpty
        if (losesSomething) waiting = opening else openNow(opening, planner)
    }

    fun openWaiting(planner: RoutePlannerState) { waiting?.let { openNow(it, planner) } }

    fun askToJoin(layer: LayerEntity) { severalParts = layer }

    fun dismiss() {
        waiting = null
        severalParts = null
    }

    private fun openNow(opening: TrackOpening, planner: RoutePlannerState) {
        dismiss()
        // Le suivi de l'itineraire remplace s'arrete : la trace ouverte n'est pas celui qu'on suivait.
        if (TrackWatch.followed.value?.layerId == FollowCatalog.ROUTE_ID) TrackWatch.stop()
        if (TrackWatch.requested.value?.layerId == FollowCatalog.ROUTE_ID) TrackWatch.cancelRequest()
        planner.openTrack(opening)
    }
}

/** La carte sans la ligne de la trace modifiee, que le planificateur dessine : elle ferait double. Ses points restent. */
internal fun withoutEditedLine(renderLayers: List<RenderLayer>, editedLayerId: Long?): List<RenderLayer> =
    if (editedLayerId == null) renderLayers
    else renderLayers.map { if (it.key == "ly$editedLayerId") it.copy(lineHidden = true) else it }

/** La trace modifiee, telle qu'elle s'enregistre, ou null si le parcours affiche n'est pas a jour. */
internal fun editedContentOf(planner: RoutePlannerState): EditedTrackContent? {
    val edited = planner.edited?.takeIf { planner.canSaveEdit } ?: return null
    return EditedTrackContent(
        layerId = edited.layerId, line = edited.legs.assemble().points, steps = planner.editedSteps(),
        profile = edited.legsProfile, profileChanged = edited.legsProfile != edited.openedProfile,
        // Une portion d'origine encore la : ses points et ses altitudes ne changent pas.
        fillElevation = edited.legs.legs.none { it.source.original },
    )
}

/**
 * La trace [layer] suivie vient d'etre remplacee : le suivi passe au nouveau trace, ou s'arrete si l'on n'est pas
 * dessus. Sans cela, l'alerte sonnerait sur l'ancien.
 */
internal suspend fun followReplacedTrack(layer: LayerEntity, vm: MainViewModel) {
    if (TrackWatch.requested.value?.layerId == layer.id) TrackWatch.cancelRequest()
    if (TrackWatch.followed.value?.layerId != layer.id) return
    val candidate = vm.followRequest(layer)?.candidates?.firstOrNull()
    val fix = LocationHub.fix.value
    if (candidate == null || fix == null) TrackWatch.stop() else TrackWatch.replaceRoute(candidate, fix.lat, fix.lon)
}

/** Ouvre la retouche sur [layer], son premier morceau choisi et Joindre en cours : reste a toucher le second. */
internal suspend fun startJoining(layer: LayerEntity, edit: TrackEditState, vm: MainViewModel) {
    if (!layer.visible) vm.setLayerVisible(layer, true)
    val end = vm.trackLines(layer).firstOrNull { it.size >= 2 } ?: return
    val hit = TrackEdit.locate(listOf(end), end.last().lon, end.last().lat) ?: return
    if (!edit.open) edit.toggleBar()
    edit.select(EditSelection(layer.id, layer.name, hit))
    edit.startJoin()
}

/** Les fenetres de l'edition d'une trace, et ce qui la garde d'accord avec la bibliotheque. */
@Composable
internal fun EditTrackDialogs(
    flow: EditTrackFlow,
    planner: RoutePlannerState,
    layers: List<LayerEntity>,
    folders: List<FolderEntity>,
    dark: Boolean,
    vm: MainViewModel,
    dialogs: MainDialogState,
    /** Joindre les morceaux d'une trace ; null quand la retouche est eteinte. */
    onJoin: ((LayerEntity) -> Unit)?,
    onSaved: (layerId: Long, bounds: DoubleArray) -> Unit,
) {
    val edited = planner.edited
    val original = edited?.let { track -> layers.firstOrNull { it.id == track.layerId } }
    LaunchedEffect(original?.name) { original?.let { planner.renameEditedTrack(it.name) } }

    flow.severalParts?.let { layer ->
        SeveralPartsDialog(onJoin = onJoin?.let { join -> { flow.dismiss(); join(layer) } }, onDismiss = { flow.dismiss() })
    }
    if (flow.waiting != null) ReplaceRouteDialog(onReplace = { flow.openWaiting(planner) }, onDismiss = { flow.dismiss() })
    if (edited == null) return
    if (planner.quitDialog) QuitEditDialog(edited.name, onQuit = { planner.close() }, onDismiss = { planner.quitDialog = false })
    if (planner.importDialog) SaveEditedTrackDialog(
        edited = edited, original = original, layers = layers, folders = folders, dark = dark, saving = flow.saving,
        onSave = { destination ->
            editedContentOf(planner)?.let { content ->
                flow.saving = true
                vm.saveEditedTrack(
                    content, destination,
                    // Le panneau ne se ferme qu'une fois la trace ecrite : un echec ne perd pas les modifications.
                    onSaved = { layerId, bounds ->
                        flow.saving = false
                        planner.importDialog = false
                        planner.close()
                        onSaved(layerId, bounds)
                    },
                    onFailed = {
                        flow.saving = false
                        planner.importDialog = false
                        dialogs.failed(R.string.steps_edit_failed)
                    },
                )
            }
        },
        onDismiss = { if (!flow.saving) planner.importDialog = false },
    )
}
