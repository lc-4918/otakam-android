package com.otakam.app.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.otakam.app.domain.geo.TrackEdit
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.domain.model.RoutingProfile

/** Un segment designe du doigt : dans quelle couche, et lequel. */
data class SegmentRef(val layerId: Long, val layerName: String, val segment: Int)

/** Un endroit de coupe retenu : la couche, et le point vise sur sa geometrie. */
data class CutTarget(val layerId: Long, val layerName: String, val hit: TrackEdit.Hit)

/** La trace touchee en mode retouche : sa couche, et l'endroit exact du doigt, projete sur elle. */
data class EditSelection(val layerId: Long, val layerName: String, val hit: TrackEdit.Hit)

/**
 * L'action en cours sur la trace choisie. Inverser n'en est pas une : il s'applique d'un appui, et se
 * defait de meme. Couper et joindre attendent encore quelque chose - un point a regler, un second morceau.
 */
enum class EditTool { NONE, CUT, JOIN }

/** Comment relier les deux morceaux d'une jonction. "Sans les relier" est a part : c'est un choix rare,
 *  range dans un menu, qui s'applique sans passer par ce reglage. */
enum class JoinBridge { STRAIGHT, ROUTED }

/** Le pont "par les chemins" de l'apercu : en calcul, trouve, ou introuvable. */
sealed interface RoutedPreview {
    data object Loading : RoutedPreview
    data class Ready(val points: List<TrackPoint>) : RoutedPreview
    data object Failed : RoutedPreview
}

/**
 * Ce que la retouche vient de faire, ou de refuser : un bandeau au-dessus de la feuille, qui s'efface
 * seul. [undoable] : il porte "Annuler", qui defait la derniere retouche. [id] distingue deux bandeaux au
 * meme texte, pour que le second relance le delai d'effacement.
 */
data class EditNotice(val text: String, val undoable: Boolean, val id: Long)

/**
 * Etat de la retouche des traces.
 *
 * **La trace d'abord, l'action ensuite** (Luc, 2026-12-15). On touche une trace : elle s'allume, montre
 * son sens, sa longueur, et les trois actions s'offrent pour elle. Le point touche sert directement de
 * point de coupe ; la trace touchee, de premier morceau a joindre. Avant, il fallait choisir un outil a
 * l'aveugle, puis viser.
 *
 * Le mode reste un MODE : tant qu'il est ouvert, les taps sur une trace lui reviennent au lieu d'ouvrir un
 * profil. C'est ce qui le rend previsible, et c'est pourquoi il s'ouvre par un bouton.
 *
 * **Annuler plutot que confirmer.** Aucune boite de dialogue : l'action se fait, un bandeau dit ce qui a
 * ete fait, avec Annuler. L'annulation existait deja ; demander avant ne protegeait de rien de plus.
 */
class TrackEditState {

    /** Mode ouvert : la carte est en retouche. */
    var open by mutableStateOf(false)
        private set

    /** La trace touchee, ou null. Les actions ne s'offrent qu'une fois une trace choisie. */
    var selection by mutableStateOf<EditSelection?>(null)
        private set

    var tool by mutableStateOf(EditTool.NONE)
        private set

    /** Les ciseaux poses, en attente de confirmation. */
    var cut by mutableStateOf<CutTarget?>(null)
        private set

    /** Premier et second morceau d'une jonction. Le premier est la trace choisie. */
    var first by mutableStateOf<SegmentRef?>(null)
        private set
    var second by mutableStateOf<SegmentRef?>(null)
        private set

    /** Le second morceau a ete propose d'office (le plus proche), et non touche. */
    var secondSuggested by mutableStateOf(false)
        private set

    var joinBridge by mutableStateOf(JoinBridge.STRAIGHT)

    /** La discipline choisie pour ce chemin de liaison, ou null : celle de la premiere trace (cf. [joinProfile]). */
    var chosenJoinProfile by mutableStateOf<RoutingProfile?>(null)
        private set

    /** Une lecture est en cours (geometrie d'une longue trace) : la feuille le dit. */
    var busy by mutableStateOf(false)

    /** Ce que la retouche vient de faire ou de refuser, ou null. */
    var notice by mutableStateOf<EditNotice?>(null)
        private set
    private var noticeCount by mutableLongStateOf(0L)

    // ---------- donnees de l'apercu, chargees par TrackEditMapEffect ----------

    /** Segments de la trace choisie, geometrie complete : sens, extremites, coupe et longueurs. */
    var geometry by mutableStateOf<List<List<TrackPoint>>>(emptyList())
    /** Couche dont [geometry] est la geometrie : ne la lire que si elle est bien celle de la selection. */
    var geometryLayerId by mutableStateOf<Long?>(null)
    /** Segments de la couche du second morceau d'une jonction. */
    var secondGeometry by mutableStateOf<List<List<TrackPoint>>>(emptyList())
    var secondGeometryLayerId by mutableStateOf<Long?>(null)
    /** Couleur que prendra le second morceau d'une coupe. */
    var partColor by mutableStateOf<String?>(null)
    /** Pont "par les chemins" de la jonction affichee, ou null tant qu'on ne l'a pas demande. */
    var routed by mutableStateOf<RoutedPreview?>(null)

    /** Le mode attend-il des taps sur la carte ? C'est ce qui detourne les taps du profil. */
    val awaitingTap: Boolean get() = open

    fun toggleBar() {
        open = !open
        if (!open) reset()
    }

    fun close() { open = false; reset() }

    /** Choisit une trace (le doigt l'a touchee) : ce qui etait en cours sur une autre est abandonne. */
    fun select(target: EditSelection) {
        selection = target
        clearTool()
    }

    /** Un tap dans le vide : plus de trace choisie. */
    fun clearSelection() {
        selection = null
        clearTool()
    }

    /** La geometrie lue est-elle celle de la trace choisie ? */
    fun geometryFor(layerId: Long?): List<List<TrackPoint>>? =
        geometry.takeIf { layerId != null && geometryLayerId == layerId }

    /**
     * Pose les ciseaux au point touche de la trace choisie. Un second appui sur Couper les retire, ce qui
     * evite d'avoir a chercher comment en sortir.
     */
    fun startCut() {
        val target = selection ?: return
        if (tool == EditTool.CUT) { clearTool(); return }
        clearTool()
        tool = EditTool.CUT
        cut = CutTarget(target.layerId, target.layerName, target.hit)
    }

    /** Deplace les ciseaux : le doigt les fait glisser, ou un tap les pose ailleurs sur la meme trace. */
    fun moveCut(hit: TrackEdit.Hit) {
        val current = cut ?: return
        cut = current.copy(hit = hit)
    }

    /** La trace choisie devient le premier morceau d'une jonction ; reste a designer le second. */
    fun startJoin() {
        val target = selection ?: return
        if (tool == EditTool.JOIN) { clearTool(); return }
        clearTool()
        tool = EditTool.JOIN
        first = SegmentRef(target.layerId, target.layerName, target.hit.segment)
    }

    /**
     * Le second morceau, propose d'office (le plus proche). Ignore si on en a deja touche un : la
     * proposition, calculee en arriere-plan, ne doit pas ecraser un choix.
     */
    fun suggestSecond(ref: SegmentRef?) {
        if (tool != EditTool.JOIN || first == null) return
        if (second != null && !secondSuggested) return
        second = ref
        secondSuggested = ref != null
        routed = null
    }

    /**
     * Le second morceau, touche du doigt. Faux si c'est le premier : un segment joint a lui-meme n'a pas
     * de sens, et le tap est simplement ignore.
     */
    fun pickSecond(ref: SegmentRef): Boolean {
        val a = first ?: return false
        if (a.layerId == ref.layerId && a.segment == ref.segment) return false
        second = ref
        secondSuggested = false
        routed = null
        return true
    }

    /** La discipline du chemin de liaison : celle qu'on a choisie, sinon [trackProfile], celle de la premiere trace. */
    fun joinProfile(trackProfile: RoutingProfile): RoutingProfile = chosenJoinProfile ?: trackProfile

    /** Choisit la discipline du chemin de liaison, et donc de relier par un chemin. L'ancien chemin est oublie. */
    fun chooseJoinProfile(profile: RoutingProfile) {
        if (chosenJoinProfile != profile) routed = null
        chosenJoinProfile = profile
        joinBridge = JoinBridge.ROUTED
    }

    /** Abandonne la coupe ou la jonction en cours ; la trace reste choisie. */
    fun clearTool() {
        tool = EditTool.NONE
        cut = null
        first = null
        second = null
        secondSuggested = false
        routed = null
        joinBridge = JoinBridge.STRAIGHT
        chosenJoinProfile = null
    }

    /**
     * La geometrie de [layerId] vient d'etre (re)lue : la trace choisie et les ciseaux se reprojettent
     * dessus, au meme endroit du terrain. Apres une inversion ou une coupe, les rangs des sommets ont
     * change ; le point vise, lui, n'a pas bouge.
     */
    fun refreshHits(layerId: Long, lines: List<List<TrackPoint>>) {
        selection?.takeIf { it.layerId == layerId }?.let { s ->
            TrackEdit.locate(lines, s.hit.point.lon, s.hit.point.lat)?.let { selection = s.copy(hit = it) }
        }
        cut?.takeIf { it.layerId == layerId }?.let { c ->
            TrackEdit.locate(lines, c.hit.point.lon, c.hit.point.lat)?.let { cut = c.copy(hit = it) }
        }
    }

    /** Annonce ce qui vient d'etre fait (avec Annuler) ou refuse (sans). */
    fun notify(text: String, undoable: Boolean) {
        noticeCount += 1
        notice = EditNotice(text, undoable, noticeCount)
    }

    fun dismissNotice(id: Long) {
        if (notice?.id == id) notice = null
    }

    fun reset() {
        selection = null
        clearTool()
        busy = false
        notice = null
        geometry = emptyList(); geometryLayerId = null
        secondGeometry = emptyList(); secondGeometryLayerId = null
        partColor = null
    }
}
