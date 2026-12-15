package com.otakam.app.ui.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.ui.components.MapController
import com.otakam.app.domain.geo.TrackEdit
import com.otakam.app.ui.edit.EditSelection
import com.otakam.app.ui.edit.EditTool
import com.otakam.app.ui.edit.SegmentRef
import com.otakam.app.ui.edit.TrackEditState
import com.otakam.app.ui.mappoint.MapPointState
import com.otakam.app.ui.mappoint.PointMeasures
import com.otakam.app.ui.measure.TrackMeasureState
import com.otakam.app.ui.offline.OfflineFlowState
import com.otakam.app.ui.planner.RoutePlannerState

/**
 * A QUI revient un tap sur la carte.
 *
 * **Le probleme que cela resout.** Six choses veulent les taps, et jamais dans le meme sens : le trace
 * de l'emprise hors-ligne, le choix des deux points d'une mesure, le choix du point de reference d'une
 * distance, le choix d'une etape d'itineraire montree du doigt, la retouche des traces, et - a defaut - la
 * selection habituelle qui ouvre un profil ou une infobulle. Ce sont des MODES exclusifs, et l'ordre dans
 * lequel on les departage est une regle a part entiere : disperse dans l'ecran, il se serait defait au
 * premier mode ajoute.
 *
 * Ils ne sont de fait jamais actifs ensemble - le trace d'emprise part du menu lateral, qui ferme la
 * carte ; les deux suivants partent d'une barre ou d'une infobulle que l'autre a fait disparaitre - mais
 * l'ordre reste ecrit : celui qui occupe deja l'ecran garde les taps.
 */
@Composable
internal fun MapTapRouting(
    controller: MapController,
    offline: OfflineFlowState,
    measure: TrackMeasureState,
    mapPoint: MapPointState,
    /** Les deux paires de mesures qui peuvent attendre un point de reference : celle de l'appui long, et
     *  celle du point d'interet ouvert. Une seule attend a la fois - le choix efface la bulle qui l'a
     *  demande - mais l'ecran n'a pas a savoir laquelle. */
    measures: List<PointMeasures>,
    planner: RoutePlannerState,
    edit: TrackEditState,
    layers: List<LayerEntity>,
    vm: MainViewModel,
    /** La bande va se redeployer : fermer ce qu'elle recouvrirait (cf. closeUnderPlanner). */
    onReopenPlanner: () -> Unit = {},
) {
    // Libelle provisoire d'une etape montree du doigt : ses coordonnees, le temps que le geocodeur en
    // rende l'adresse (cf. RoutePlannerState.pickOnMap). Point decimal impose, comme partout ou l'on ecrit
    // un couple de coordonnees : la virgule d'une locale francaise separerait a la fois les decimales et
    // les deux valeurs, et donnerait "44,56, 6,08".
    // Lue au moment du tap et non a la pose des rappels : une coupe ajoute une couche, et le second
    // morceau doit pouvoir etre touche aussitot, sans attendre qu'un autre mode relance cet effet.
    val currentLayers by rememberUpdatedState(layers)
    fun coordLabel(lon: Double, lat: Double) = "%.5f, %.5f".format(java.util.Locale.US, lat, lon)

    // Modes de saisie exclusifs (tracé de la bounding box hors-ligne, choix des points de mesure, choix du
    // point de référence d'une distance) : tout tap leur revient, y compris sur une trace ou un marqueur,
    // qui n'ouvrent alors ni profil ni infobulle. Hors de ces modes, la sélection habituelle reprend.
    //
    // Ils ne sont jamais actifs ensemble (le tracé de bbox part du menu latéral, qui ferme la carte ; les
    // deux autres partent d'une barre ou d'une infobulle que l'autre a fait disparaître), mais l'ordre
    // reste explicite : celui qui occupe déjà l'écran garde les taps.
    LaunchedEffect(controller, offline.drawingActive, measure.active, measures.map { it.pickingPoint },
        planner.pickingOnMap, edit.awaitingTap) {
        // La trace touchee se met en avant des le lever du doigt, sauf en retouche ou le tap designe un segment.
        controller.previewLineOnTap = !edit.awaitingTap
        when {
            // L'emprise se regle a ses poignees, et la carte se deplace dessous : un tap n'a rien a faire, et
            // ne doit pas ouvrir de profil ni d'infobulle pendant qu'on cadre.
            offline.drawingActive -> controller.onRawTap = { _, _ -> }
            // Le point retenu n'est pas celui du doigt mais son projeté sur la trace : le calcul passe par
            // le ViewModel, seul à savoir lire les profils des couches (cf. pickMeasureStart).
            //
            // La mesure garde les taps tant qu'elle est ouverte, resultat compris : un tap sur une trace
            // commence alors une nouvelle mesure (Luc, 2026-12-15). Un tap loin de toute trace le dit.
            measure.active -> controller.onRawTap = { lon, lat -> onMeasureTap(measure, controller, vm, lon, lat) }
            measures.any { it.pickingPoint } -> controller.onRawTap = { lon, lat ->
                measures.firstOrNull { it.pickingPoint }?.chooseRefPoint(lon, lat)
            }
            // Etape du planificateur montree du doigt : le tap lui revient ENTIER, y compris sur un
            // marqueur, un point d'interet ou une trace - on designe un ENDROIT, et ouvrir une infobulle
            // ou un profil par-dessus la consigne repondrait a une question qu'on n'a pas posee.
            planner.pickingOnMap -> controller.onRawTap = { lon, lat ->
                planner.pickOnMap(lon, lat, coordLabel(lon, lat))
            }
            // Retouche : les taps sur une trace lui reviennent, et n'ouvrent donc pas de profil.
            edit.awaitingTap -> {
                controller.onRawTap = null
                controller.onPickPoint = null
                controller.onPickLine = { key, lon, lat -> onEditTap(key, lon, lat, edit, currentLayers, vm) }
                // Un tap dans le vide rend la trace choisie : c'est le geste de toutes les cartes pour
                // "rien de selectionne". Sortir du mode, lui, passe par Terminer ou par le crayon.
                controller.onTapEmpty = { edit.clearSelection() }
                controller.onPlannerRouteTap = null
            }
            else -> {
                controller.onRawTap = null
                controller.onPickPoint = { key, fid, lon, lat -> vm.onPickPoint(key, fid, lon, lat) }
                controller.onPickLine = { key, lon, lat -> controller.bringLayerToFront(key); vm.onPickLine(key, lon, lat) }
                controller.onTapEmpty = { vm.closeOnEmpty() }
                // Trace du planificateur, son depart ou son arrivee : la bande se redeploie et la carte se cadre
                // sur tout le parcours (cf. RoutePlannerState.showWholeRoute). Le profil d'une trace et les
                // infobulles restes ouverts se ferment : on revient au calcul.
                controller.onPlannerRouteTap = {
                    if (planner.open) {
                        onReopenPlanner()
                        planner.showWholeRoute()
                    }
                    planner.open
                }
            }
        }
    }
}

/**
 * Tap sur une trace en mode retouche.
 *
 * - les ciseaux poses, un tap sur la MEME trace les deplace : c'est le grand saut, le glisser etant le
 *   reglage fin ;
 * - une jonction qui attend son second morceau le recoit ;
 * - sinon, la trace touchee devient la trace choisie, ce qui abandonne ce qui etait en cours sur une autre.
 *
 * Le point retenu n'est jamais celui du doigt mais son PROJETE sur la geometrie complete (cf.
 * TrackEdit.locate) : c'est ce qui permet de couper entre deux sommets. La geometrie deja lue pour la
 * trace choisie sert directement ; une autre trace se lit, et la feuille le dit pendant ce temps.
 */
private fun onEditTap(
    key: String,
    lon: Double,
    lat: Double,
    edit: TrackEditState,
    layers: List<LayerEntity>,
    vm: MainViewModel,
) {
    val id = key.removePrefix("ly").toLongOrNull() ?: return
    val layer = layers.firstOrNull { it.id == id }?.takeIf { it.hasLine } ?: return
    val cut = edit.cut
    if (edit.tool == EditTool.CUT && cut != null && cut.layerId == layer.id) {
        val known = edit.geometryFor(layer.id)
        if (known != null) TrackEdit.locate(known, lon, lat)?.let { edit.moveCut(it) }
        else vm.locateOnLayer(layer, lon, lat) { hit -> if (hit != null) edit.moveCut(hit) }
        return
    }
    val first = edit.first
    if (edit.tool == EditTool.JOIN && first != null) {
        val known = if (layer.id == first.layerId) edit.geometryFor(layer.id) else null
        if (known != null) {
            TrackEdit.locate(known, lon, lat)?.let { edit.pickSecond(SegmentRef(layer.id, layer.name, it.segment)) }
        } else {
            edit.busy = true
            vm.locateOnLayer(layer, lon, lat) { hit ->
                edit.busy = false
                if (hit != null) edit.pickSecond(SegmentRef(layer.id, layer.name, hit.segment))
            }
        }
        return
    }
    val known = edit.geometryFor(layer.id)
    if (known != null) {
        TrackEdit.locate(known, lon, lat)?.let { edit.select(EditSelection(layer.id, layer.name, it)) }
        return
    }
    edit.busy = true
    vm.locateOnLayer(layer, lon, lat) { hit ->
        edit.busy = false
        if (hit != null && edit.open) edit.select(EditSelection(layer.id, layer.name, hit))
    }
}

/**
 * Un tap pendant la mesure.
 *
 * - B attendu : le tap se rabat sur la trace du depart, ou qu'il tombe ;
 * - A attendu, ou resultat affiche : il se pose sur la trace sous le doigt - sur la trace imposee par le
 *   profil s'il y en a une -, et commence une nouvelle mesure. Loin de toute trace, rien ne change et un
 *   message le dit : le resultat affiche n'est pas perdu sur un tap rate.
 *
 * Un tap pendant la lecture d'une trace est ignore : il repondrait a une question deja posee.
 */
private fun onMeasureTap(
    measure: TrackMeasureState, controller: MapController, vm: MainViewModel, lon: Double, lat: Double,
) {
    if (measure.reading != null) return
    val started = measure.start
    if (measure.picking && started != null) {
        vm.pickMeasureEnd(started, lon, lat) { p -> if (measure.picking && measure.start == started) measure.chooseEnd(p) }
        return
    }
    val locked = measure.locked
    // Couches candidates demandées d'abord à l'index de rendu de la carte : lui seul sait dire, sans rien
    // lire, quelles traces passent vraiment sous le doigt.
    val keys = if (locked != null) emptyList() else controller.lineKeysNear(lon, lat)
    if (locked == null && keys.isEmpty()) { measure.noTrackHere(); return }
    measure.beginReading(lon, lat)
    vm.pickMeasureStart(lon, lat, keys, locked?.layerId) { p ->
        measure.endReading()
        if (!measure.active) return@pickMeasureStart
        if (p == null) measure.noTrackHere() else measure.chooseStart(p)
    }
}
