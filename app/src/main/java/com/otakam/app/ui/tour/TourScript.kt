package com.otakam.app.ui.tour

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.otakam.app.domain.geo.RecordingPhase

/** Le deroule d'une visite : ce que l'ecran montre a chaque etape, et ce que fait son geste. */
interface TourScript {
    /** Met l'ecran dans l'etat ou l'etape [index] commence, d'ou qu'on arrive (Retour compris). */
    fun enter(index: Int)

    /** L'etape [index] a un geste a faire ; sinon Suivant et le toucher menent droit a la suite. */
    fun hasGesture(index: Int): Boolean

    /**
     * Fait le geste de l'etape [index] a la place de l'utilisateur : le bouton Suivant, ou un toucher que la
     * visite a pris pour elle. [verticalFraction] : la hauteur de ce toucher dans l'element, de 0 a 1.
     */
    fun perform(index: Int, verticalFraction: Float? = null)

    /** Le geste de l'etape [index] est fait. Lu dans un snapshotFlow : rien que de l'etat observable. */
    fun progressed(index: Int): Boolean

    /** La visite passe seule a la suite une fois le geste fait ; sinon elle laisse lire son resultat. */
    fun advancesAlone(index: Int): Boolean

    /** Ce que la visite ajoute au geste, juste avant d'avancer seule. */
    fun complete(index: Int) = Unit

    /** Le temps de voir le resultat du geste avant d'avancer seule. */
    fun resultMs(index: Int): Long = 0L
}

/** Ou se joue une scene : sur la carte, dans le menu de la bibliotheque, le gestionnaire de couches ou les reglages. */
enum class TourPlace { MAP, LIBRARY, LAYERS, SETTINGS }

/**
 * Ce que l'ecran montre pendant une etape. La carte le met en place (cf. TourStage) : c'est la vraie interface,
 * ouverte la ou il faut, et jamais une image.
 */
enum class TourScene(val place: TourPlace) {
    MAP(TourPlace.MAP),
    LIBRARY(TourPlace.LIBRARY),
    /** La recherche ouverte, le nom de la trace d'exemple deja tape. */
    LIBRARY_SEARCH(TourPlace.LIBRARY),
    /** Le menu de la trace d'exemple ouvert. */
    LIBRARY_MENU(TourPlace.LIBRARY),
    /** La carte cadree sur la trace d'exemple. */
    TRACK(TourPlace.MAP),
    TRACK_PROFILE(TourPlace.MAP),
    /** La carte cadree sur le waypoint d'exemple. */
    WAYPOINT(TourPlace.MAP),
    WAYPOINT_BUBBLE(TourPlace.MAP),
    WAYPOINT_EDITOR(TourPlace.MAP),
    LAYERS(TourPlace.LAYERS),
    LAYERS_ONLINE(TourPlace.LAYERS),
    LAYERS_OFFLINE(TourPlace.LAYERS),
    LAYERS_HYBRID(TourPlace.LAYERS),
    /** La fenetre de creation d'une carte hybride, les deux couches deja choisies. */
    HYBRID_EDITOR(TourPlace.LAYERS),
    /** La page principale du gestionnaire, une carte hybride d'exemple en tete. */
    LAYERS_WITH_HYBRID(TourPlace.LAYERS),
    /** Le cadre de la zone a telecharger. */
    AREA_FRAME(TourPlace.MAP),
    AREA_DOWNLOAD(TourPlace.MAP),
    /** La page principale du gestionnaire, une carte telechargee d'exemple en tete. */
    LAYERS_WITH_AREA(TourPlace.LAYERS),
    /** Le telechargement le long de la trace d'exemple. */
    TRACK_DOWNLOAD(TourPlace.MAP),
    /** Le tableau de bord, nourri de chiffres d'exemple. */
    DASHBOARD(TourPlace.MAP),
    /** L'enregistrement, joue sans en demarrer un : le bouton eteint, allume, puis sa bulle ouverte. */
    RECORDING_READY(TourPlace.MAP),
    RECORDING(TourPlace.MAP),
    RECORDING_MENU(TourPlace.MAP),
    /** La fenetre de fin d'enregistrement, au nom de la trace d'exemple. */
    RECORDING_FINISH(TourPlace.MAP),
    /** Les reglages, onglet Carte. */
    SETTINGS(TourPlace.SETTINGS),
    /** Les reglages, onglet Systeme. */
    SETTINGS_SYSTEM(TourPlace.SETTINGS),
    /** Le menu du logo ouvert, dans les reglages. */
    SETTINGS_LOGO_MENU(TourPlace.SETTINGS);

    val showsProfile: Boolean get() = this == TRACK_PROFILE
    val showsWaypoint: Boolean get() = this == WAYPOINT_BUBBLE || this == WAYPOINT_EDITOR

    /** L'enregistrement que le bouton de la carte montre a la place du vrai ; null hors de sa visite. */
    val recordingPhase: RecordingPhase? get() = when (this) {
        RECORDING_READY -> RecordingPhase.IDLE
        RECORDING, RECORDING_MENU -> RecordingPhase.RECORDING
        RECORDING_FINISH -> RecordingPhase.PAUSED
        else -> null
    }
}

/**
 * Le deroule d'une visite faite de scenes : chaque etape montre la sienne ([TourStep.scene]), et son geste, s'il
 * change l'ecran sur place, montre [TourStep.result] - on lit alors ce qui s'est ouvert avant de continuer.
 *
 * Rien n'y touche aux donnees de l'utilisateur : les touchers vont a la visite, qui change de scene.
 */
class SceneTourScript(private val steps: List<TourStep>) : TourScript {

    var scene by mutableStateOf(steps.first().scene)
        private set

    private var gestureDone by mutableStateOf(false)

    override fun enter(index: Int) {
        gestureDone = false
        scene = steps[index].scene
    }

    override fun hasGesture(index: Int): Boolean = steps[index].result != null

    override fun perform(index: Int, verticalFraction: Float?) {
        scene = steps[index].result ?: return
        gestureDone = true
    }

    override fun progressed(index: Int): Boolean = gestureDone

    override fun advancesAlone(index: Int): Boolean = false
}
