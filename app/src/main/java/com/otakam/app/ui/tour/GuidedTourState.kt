package com.otakam.app.ui.tour

import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionOnScreen
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import com.otakam.app.ui.planner.RoutePlannerState

/**
 * La visite guidee en cours, et la liste d'ou l'on en choisit une.
 *
 * Un ViewModel, comme le travail en cours de la carte (cf. MapScreenStates) : une rotation recree l'activite, et
 * la visite doit reprendre a la meme etape.
 */
@Stable
class GuidedTourState : ViewModel() {

    /** La fenetre "Par ou commencer ?" (cf. [TourStartDialog]). */
    var startOpen by mutableStateOf(false)

    /** La liste de toutes les visites. */
    var listOpen by mutableStateOf(false)

    /**
     * La visite a ete choisie dans l'accueil du premier lancement : la carte s'ouvre avec elle, et doit etre
     * placee avant que la visite ne la deplace a son tour (cf. TourStageEffects).
     */
    var opensMap = false
        private set

    var running by mutableStateOf<GuidedTour?>(null)
        private set

    var stepIndex by mutableIntStateOf(0)
        private set

    /** Le deroule de la visite en cours ; null tant que l'ecran ne l'a pas prepare. */
    var script by mutableStateOf<TourScript?>(null)
        private set

    /** La trace d'exemple des visites qui en montrent une (cf. [GuidedTour.needsDemoTrack]). */
    var demoTrack by mutableStateOf<DemoTrack?>(null)
        private set

    val plannerScript: RoutePlannerTourScript? get() = script as? RoutePlannerTourScript

    /** Ce que l'ecran doit montrer ; null hors d'une visite faite de scenes. */
    val scene: TourScene? get() = (script as? SceneTourScript)?.scene

    /** L'ecran a ete degage pour une visite : il reste a fermer sa derniere scene. */
    var stageOpen = false

    /** Ou regardait la carte avant la visite, en latitude, longitude et zoom : elle y revient ensuite. */
    var cameraBefore: Triple<Double, Double, Double>? = null

    val step: TourStep? get() = running?.steps?.getOrNull(stepIndex)

    /** Toutes les etapes sont passees : il ne reste que la fenetre de fin. */
    val ended: Boolean get() = running != null && step == null

    /** Le planificateur que la carte montre a la place du vrai, ou null hors de sa visite. */
    val demoPlanner: RoutePlannerState? get() = plannerScript?.planner

    /** Le geste de l'etape est fait, et son resultat se montre : Suivant n'a plus rien a faire. */
    val showingResult: Boolean get() = step != null && script?.progressed(stepIndex) == true

    /** L'element montre en ce moment : celui de l'etape, ou celui de son resultat. */
    val target: TourTarget? get() = step?.let { current -> current.resultTarget?.takeIf { showingResult } ?: current.target }

    /** Le coin haut-gauche de l'ecran de la visite, en pixels de l'ecran du telephone (cf. [boundsOf]). */
    internal var originOnScreen = Offset.Zero

    private val coordinates = HashMap<Pair<TourTarget, Any>, LayoutCoordinates>()

    /** Les elements dessines par la carte : ils n'ont pas de noeud Compose, leur cadre se recalcule. */
    private val drawnElements = HashMap<TourTarget, () -> Rect?>()

    fun start(tour: GuidedTour, opensMap: Boolean = false) {
        startOpen = false
        listOpen = false
        this.opensMap = opensMap
        script = null
        stepIndex = 0
        running = tour
    }

    /** L'ecran de carte a fait place nette pour [tour] : elle commence, ou reprend apres une rotation. */
    fun prepare(tour: GuidedTour, prepared: TourScript, track: DemoTrack? = null) {
        if (running != tour || script != null) return
        opensMap = false
        demoTrack = track
        if (stepIndex < tour.steps.size) prepared.enter(stepIndex)
        script = prepared
    }

    fun next() {
        val tour = running ?: return
        if (stepIndex >= tour.steps.size) return
        stepIndex++
        if (stepIndex < tour.steps.size) script?.enter(stepIndex)
    }

    fun previous() {
        if (stepIndex == 0) return
        stepIndex--
        script?.enter(stepIndex)
    }

    /** Suivant, ou un toucher que la visite prend pour elle (cf. [TourStep.intercepted]). */
    fun perform(verticalFraction: Float? = null) {
        val current = script ?: return
        if (step == null) return
        when {
            // Le resultat se lit, et Suivant continue ; ou la visite avance deja d'elle-meme.
            showingResult -> if (!current.advancesAlone(stepIndex)) next()
            current.hasGesture(stepIndex) -> current.perform(stepIndex, verticalFraction)
            else -> next()
        }
    }

    /** Une entree touchee dans un menu ouvert par la visite : seule celle que l'etape montre repond. */
    internal fun menuEntryTouched(entry: TourTarget?) {
        if (entry != null && entry == step?.menuEntry) perform()
    }

    /** La croix, le retour du telephone, ou la fenetre de fin : l'ecran redevient celui d'avant. */
    fun quit() {
        opensMap = false
        running = null
        script = null
        demoTrack = null
        stepIndex = 0
        coordinates.clear()
        drawnElements.clear()
    }

    internal fun place(target: TourTarget, key: Any, position: LayoutCoordinates) { coordinates[target to key] = position }

    /** Le cadre d'un element que la carte dessine, relu a chaque mesure de la visite. */
    internal fun placeDrawn(target: TourTarget, bounds: () -> Rect?) { drawnElements[target] = bounds }

    /** Le cadre de l'element montre, tel qu'il se voit, en pixels de la racine ; null s'il n'est pas a l'ecran. */
    internal fun boundsOf(target: TourTarget): Rect? = drawnElements[target]?.invoke() ?: coordinates
        .filter { (id, position) -> id.first == target && position.isAttached }
        .map { (_, position) ->
            // Un menu ouvert est une autre fenetre, avec sa propre racine : tout passe par l'ecran du telephone.
            val windowOrigin = position.positionOnScreen() - position.positionInRoot()
            position.boundsInRoot().translate(windowOrigin - originOnScreen)
        }
        .filter { !it.isEmpty }
        .reduceOrNull { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }
}

/** La visite en cours, pour les elements qu'elle montre du doigt ; null ou il n'y en a jamais (les apercus). */
val LocalGuidedTour = staticCompositionLocalOf<GuidedTourState?> { null }

/**
 * L'element que les visites designent par [target]. Plusieurs peuvent porter la meme valeur, chacun sous sa
 * [key] : la visite montre alors le cadre qui les contient tous.
 *
 * Un element montre qui se trouve plus bas dans une page y defile de lui-meme. Sans effet hors d'une visite.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.tourTarget(target: TourTarget, key: Any = Unit): Modifier {
    val tour = LocalGuidedTour.current ?: return this
    if (tour.running == null) return this
    val requester = remember { BringIntoViewRequester() }
    val pointedOut = tour.target == target
    LaunchedEffect(pointedOut) { if (pointedOut) requester.bringIntoView() }
    return bringIntoViewRequester(requester).onGloballyPositioned { tour.place(target, key, it) }
}

/** Les visites menees au bout, gardees d'un lancement a l'autre : la liste les coche. */
object GuidedTourPrefs {
    private const val PREFS_NAME = "guided_tour_prefs"
    private const val KEY_COMPLETED = "completed_tours"

    fun completed(context: Context): Set<GuidedTour> {
        val names = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getStringSet(KEY_COMPLETED, emptySet()).orEmpty()
        return GuidedTour.entries.filterTo(LinkedHashSet()) { it.name in names }
    }

    fun markCompleted(context: Context, tour: GuidedTour) {
        val names = (completed(context) + tour).mapTo(HashSet()) { it.name }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit { putStringSet(KEY_COMPLETED, names) }
    }
}
