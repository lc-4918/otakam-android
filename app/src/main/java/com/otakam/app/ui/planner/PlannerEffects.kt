package com.otakam.app.ui.planner

import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.otakam.app.R
import com.otakam.app.domain.geo.RouteDetails
import com.otakam.app.domain.geo.TrackMath
import com.otakam.app.domain.model.SurfaceKind
import com.otakam.app.domain.model.WayKind
import com.otakam.app.domain.model.ComputedTrack
import com.otakam.app.domain.model.RouteEngine
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.RoutingPrefs
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.WaySegment
import com.otakam.app.geocode.PlaceSearch
import com.otakam.app.geocode.RouteStepNaming
import com.otakam.app.routing.LegRouting
import com.otakam.app.routing.RouteOutcome
import com.otakam.app.routing.Router
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.PlannerRouteColor
import com.otakam.app.ui.components.TrackEmphasis
import com.otakam.app.ui.profile.SlopeRamp
import com.otakam.app.ui.tour.DemoRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Ce que le planificateur calcule, et ce qu'il demande a la carte en retour.
 *
 * Un parcours d'abord : les etapes designees partent au moteur, et ce qu'il rend passe par le meme calcul
 * que les traces importees - distance cumulee, lissage de l'altitude, pente par point -, de sorte qu'une
 * pente se lise pareil sur un itineraire compose et sur une trace ouverte.
 *
 * Puis trois mouvements de camera : le cadrage du parcours neuf, celui de la portion zoomee dans son
 * profil, et le curseur qui suit le doigt sur le graphique.
 *
 * Enfin le trace lui-meme, pose sur la carte - avec ceux des distances mesurees depuis un point, qui
 * partagent son calque : ils ont meme style, et rien n'impose d'ordre entre eux.
 *
 * @param routeTracks les itineraires mesures depuis un point de la carte, poses sur le meme calque.
 * @param routeRevision numero d'ordre de ces mesures : c'est lui qui relance le trace, et non les
 *   itineraires eux-memes.
 * @param currentPosition une position ponctuelle demandee au capteur, pour l'etape "d'ou je suis".
 * @param bandHeightPx hauteur de la bande, qui masque le bas de la carte : le cadrage doit s'en degager.
 * @param geocodingBase l'instance Photon a interroger, pour l'adresse d'une etape montree du doigt.
 */
@Composable
fun PlannerEffects(
    state: RoutePlannerState,
    controller: MapController,
    routeEngine: RouteEngine,
    routingUrl: String,
    prefs: RoutingPrefs,
    smoothingM: Double,
    slopeTint: Boolean,
    /** Compteur de styles prets : un fond de carte recharge emporte le trace avec lui. */
    styleTick: Int,
    /** Le reglage qui autorise le planificateur : l'eteindre pendant qu'il est ouvert le referme. */
    enabled: Boolean?,
    topPaddingPx: Int,
    /** La largeur des colonnes de boutons, degagee des deux cotes d'un cadrage (cf. MapController.fitTo). */
    sidePaddingPx: Int = 0,
    bandHeightPx: Int,
    routeTracks: List<ComputedTrack>,
    routeRevision: Int,
    geocodingBase: String,
    currentPosition: suspend () -> Pair<Double, Double>?,
    /** Le parcours se montre comme la trace suivie (cf. TrackEmphasis.routeShownAsFollowed). */
    shownAsFollowed: Boolean = false,
    /** Le parcours d'exemple d'une visite guidee : ni reseau ni position, et rien n'est ecrit sur le disque. */
    demoRoute: DemoRoute? = null,
    /** L'adresse d'une etape deduite d'une trace (cf. PlaceSearch.trackAddressAt), null si rien n'a pu repondre. */
    trackAddressAt: suspend (lon: Double, lat: Double) -> List<String>? = { _, _ -> null },
    /** Les voies de la trace en cours d'edition, vides si rien n'a pu les donner. */
    originalWaysOf: suspend (layerId: Long) -> List<WaySegment> = { emptyList() },
) {
    val ctx = LocalContext.current

    /*
     * Adresse d'une etape MONTREE DU DOIGT (geocodage inverse), qui remplace ses coordonnees dans le champ.
     *
     * **Apres coup, et non avant.** L'etape est posee des le tap et le parcours part aussitot au moteur :
     * il ne demande que des coordonnees, et il les a. Attendre le geocodeur pour calculer ferait payer une
     * requete de plus - et son silence - a un trajet qui n'en a pas besoin. Le nom arrive quand il arrive ;
     * s'il ne vient pas, l'etape garde ses coordonnees et reste parfaitement valable (cf. nameMapPoint).
     *
     * ICI plutot que dans la bande : celle-ci ne compose plus rien une fois rangee (cf. RoutePlannerBand),
     * et un effet qui y vivrait serait annule par le repli - c'est-a-dire par le geste meme qui sert a
     * designer le point suivant.
     *
     * Une seconde tentative avant d'abandonner, comme partout ailleurs face a ce service : le premier appel
     * paie l'ouverture de la liaison et echoue parfois au delai.
     */
    state.steps.forEach { step ->
        key(step.id) {
            LaunchedEffect(step.pickedOnMap, step.addressPending) {
                val point = step.pickedOnMap ?: return@LaunchedEffect
                if (!step.addressPending) return@LaunchedEffect
                val (lon, lat) = point
                val lang = ctx.resources.configuration.locales[0].language
                val r = PlaceSearch.reverse(ctx, geocodingBase, lon, lat, lang)
                    ?: PlaceSearch.reverse(ctx, geocodingBase, lon, lat, lang)
                // L'etape a pu changer de point pendant l'appel : l'adresse d'alors ne la nomme plus.
                if (step.pickedOnMap != point) return@LaunchedEffect
                state.nameMapPoint(step, r?.firstOrNull()?.lines)
            }
        }
    }
    /*
     * Le parcours calcule, "Position actuelle" devient l'adresse d'ou il part (cf. fixCurrentPosition).
     *
     * Le champ garde "Position actuelle" le temps de la trouver, plutot que de passer par des coordonnees.
     * Un parcours repris du disque avant que son adresse n'arrive la recoit de la meme facon.
     */
    LaunchedEffect(state.route, state.recomputing, state.usesCurrentPosition, state.currentPositionUsed) {
        val point = state.currentPositionUsed ?: return@LaunchedEffect
        if (state.done == null || state.recomputing || !state.usesCurrentPosition) return@LaunchedEffect
        val (lon, lat) = point
        val lang = ctx.resources.configuration.locales[0].language
        val found = PlaceSearch.reverse(ctx, geocodingBase, lon, lat, lang)
            ?: PlaceSearch.reverse(ctx, geocodingBase, lon, lat, lang)
        state.fixCurrentPosition(point, found?.firstOrNull()?.lines, "%.5f, %.5f".format(java.util.Locale.US, lat, lon))
    }
    // Les etapes deduites d'une trace s'ouvrent sous "km 12" : leur adresse remplace ce nom en arrivant.
    LaunchedEffect(state.unnamedSteps) {
        val unnamed = state.unnamedSteps
        if (unnamed.isEmpty()) return@LaunchedEffect
        val named = RouteStepNaming.name(
            unnamed.map { RouteStep(emptyList(), it.lon, it.lat, alongM = it.alongM) },
            // Sans adresse, le nom provisoire reste.
            distanceLabel = { alongM -> unnamed.first { it.alongM == alongM }.label },
            addressOf = trackAddressAt,
        )
        state.nameUnnamedSteps(unnamed, named.map { it.lines })
    }
    // Les voies de la trace d'origine demandent deux services et quelques secondes : seulement si on ouvre les
    // details. Un calcul lance entre-temps les reprend a son arrivee (cf. RoutePlannerState.publishEdit).
    val editedLayerId = state.edited?.layerId
    LaunchedEffect(editedLayerId, state.detailsShown) {
        val edited = state.edited ?: return@LaunchedEffect
        if (!state.detailsShown || !edited.legs.originalWaysMissing) return@LaunchedEffect
        // Une recherche interrompue par la fermeture des details reprend a leur reouverture.
        if (edited.waysState == OriginalWaysState.UNAVAILABLE) return@LaunchedEffect
        state.searchingOriginalWays()
        val ways = originalWaysOf(edited.layerId)
        if (state.edited?.layerId == edited.layerId) state.attachOriginalWays(ways)
    }
    // Le parcours affiche a-t-il deja ete cadre. Un recalcul ne doit pas redeplacer la carte : on ne cadre
    // qu'a la premiere version d'un trajet, pas a chacune de ses retouches.
    var routeFramed by remember { mutableStateOf(false) }
    var framePending by remember { mutableStateOf(false) }

    /*
     * L'itineraire temporaire d'AVANT la mort du processus, repris du disque - une seule fois, et avant
     * tout calcul (cf. PlannerStore).
     *
     * Le planificateur vit dans un ViewModel, ce qui lui fait traverser une rotation mais pas la reprise
     * de memoire que le systeme s'accorde des que l'application passe assez longtemps derriere, ecran
     * eteint au premier chef. Le trajet qu'on suivait disparaissait alors sans un mot, pendant que la
     * veille, elle, revenait du disque : une cloche qui surveillait un parcours que plus rien ne montrait.
     *
     * [reprise] retient le calcul jusque-la : sans ce verrou, l'effet ci-dessous verrait des etapes vides,
     * publierait Idle, et l'effet d'ecriture effacerait le fichier avant meme qu'on l'ait lu.
     */
    var reprise by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (demoRoute == null) state.restore(PlannerStore.load(ctx))
        reprise = true
    }
    // Le parcours calcule survit a la mort du processus, et disparait avec le trajet qu'on abandonne :
    // la meme ecriture dit les deux (cf. RoutePlannerState.snapshot).
    LaunchedEffect(reprise, state.route, state.open, state.collapsed, state.positionsFixed) {
        if (reprise && demoRoute == null) PlannerStore.save(ctx, state.snapshot())
    }

    // Les préférences suivent la discipline CHOISIE DANS LA BANDE, non celle des réglages : le planificateur
    // change de discipline sans quitter la carte, et passer au VTT doit amener avec lui ce qu'on demande à
    // un VTT. Changer un réglage pendant qu'un parcours est affiché le recalcule (il entre dans l'empreinte).
    val inputs = RouteInputs(state.revision, routingUrl, state.profile, prefs, smoothingM)
    // Une trace en cours d'edition ne depend d'aucun reglage : seuls ses etapes et sa discipline la recalculent.
    val editing = state.edited != null
    LaunchedEffect(if (editing) EditInputs(state.revision, state.profile) else inputs, reprise) {
        if (!reprise) return@LaunchedEffect
        if (editing) {
            val failure = computeEdit(state, smoothingM, currentPosition) { points ->
                Router.route(ctx, routeEngine, routingUrl, points, state.profile, prefs)
            }
            if (failure != null) Toast.makeText(ctx, failure, Toast.LENGTH_LONG).show()
            return@LaunchedEffect
        }
        // Le parcours a l'ecran repond deja a ce qu'on demande : rien a faire. C'est ce qui empeche une
        // rotation - ou une reprise du disque - de renvoyer au moteur un itineraire intact, et de le
        // perdre si le service ne repond pas (cf. RouteInputs).
        if (state.adopt(inputs)) return@LaunchedEffect
        val targets = state.targets
        if (targets.size < 2) {
            state.publish(RouteState.Idle); routeFramed = false; framePending = false
            return@LaunchedEffect
        }
        state.beginRecompute()
        // Un echec d'Actualiser garde le parcours affiche : la raison se dit alors dans un message bref, la
        // bande montrant toujours les totaux (cf. RoutePlannerState.publishFailure).
        fun fail(failure: RouteState, message: Int) {
            if (state.publishFailure(failure, inputs)) Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
            else routeFramed = false
        }
        val pts = targets.map { t ->
            when (t) {
                is StepTarget.Place -> t.place.lat to t.place.lon
                // Demandee au capteur, que le repere soit affiche ou non : composer un parcours depuis chez
                // soi n'oblige pas a poser sa position sur la carte.
                // Position introuvable : on le DIT comme tel, et non "aucun itineraire" - le moteur n'a
                // meme pas ete interroge, et chercher la faute du cote du trajet ne menerait nulle part.
                StepTarget.CurrentPosition -> (currentPosition() ?: run {
                    fail(RouteState.NoPosition, R.string.planner_no_position); return@LaunchedEffect
                }).also { state.rememberCurrentPosition(it) }
            }
        }
        // Le moteur injoignable se DIT comme tel, et non "aucun itineraire" : la requete n'est jamais
        // partie, et chercher la faute du cote des etapes ou de la discipline ne menerait nulle part. Le
        // message porte de quoi redemander une fois le reseau revenu (cf. RoutePlannerState.retryRoute).
        val issue = demoRoute?.route(targets) ?: Router.route(ctx, routeEngine, routingUrl, pts, state.profile, prefs)
        val r = when (issue) {
            is RouteOutcome.Done -> issue.result
            RouteOutcome.Unreachable -> {
                fail(RouteState.NoNetwork, R.string.planner_no_network); return@LaunchedEffect
            }
            RouteOutcome.NoRoute -> null
        }
        if (r == null || r.points.size < 2) {
            fail(RouteState.Failed, R.string.geocode_no_route); return@LaunchedEffect
        }
        val track = withContext(Dispatchers.Default) {
            TrackMath.compute(r.points, smoothingM = smoothingM, maxPoints = 0, ignoreStops = false)
        }
        state.publish(RouteState.Done(r.meters, r.seconds, track,
            offline = (issue as? RouteOutcome.Done)?.offline == true, segments = r.segments), inputs)
        if (!routeFramed) framePending = true
    }
    /*
     * Cadrage differe, et non enchaine au calcul : au moment ou le parcours arrive, la bande n'a pas encore
     * grandi de sa zone resultats, et sa hauteur mesuree est celle d'AVANT. Cadrer tout de suite laissait
     * donc la fin du trajet cachee derriere la bande, qui s'etendait juste apres.
     *
     * L'effet depend de la hauteur de la bande : il se relance a chaque etape de sa croissance, et le court
     * delai annule les passes intermediaires. Le cadrage n'a lieu qu'une fois la bande stabilisee.
     */
    // Un tap sur le parcours, le depart ou l'arrivee demande le cadrage sur tout le trajet (cf.
    // RoutePlannerState.showWholeRoute) : meme chemin differe, la bande pouvant etre en train de se redeployer.
    LaunchedEffect(state.frameRequest) {
        if (state.frameRequest > 0 && state.done != null) framePending = true
    }
    /*
     * Le resultat arrive, et le panneau grandit APRES le cadrage : le bloc des totaux (distance, duree,
     * Profil, Details) s'y ajoute, et la feuille ne donne sa nouvelle hauteur qu'une fois posee, bien apres
     * les 120 ms. La fin du trajet restait alors sous le panneau (retour de Luc du 21/12/2026). Une hauteur
     * qui change peu apres un cadrage le refait donc une fois (cf. RouteFraming.followsBand).
     */
    var framedAtMs by remember { mutableLongStateOf(Long.MIN_VALUE) }
    var framedBandPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(framePending, state.frameRequest, bandHeightPx, state.route) {
        val follow = !framePending && RouteFraming.followsBand(
            SystemClock.uptimeMillis(), framedAtMs, framedBandPx, bandHeightPx,
        )
        if (!framePending && !follow) return@LaunchedEffect
        val s = state.done?.track?.samples ?: return@LaunchedEffect
        delay(RouteFraming.settleDelayMs(state.expanded, bandHeightPx))
        controller.fitTo(
            s.minOf { it.lon }, s.minOf { it.lat }, s.maxOf { it.lon }, s.maxOf { it.lat },
            topPaddingPx = topPaddingPx, bottomPaddingPx = bandHeightPx, sidePaddingPx = sidePaddingPx,
        )
        // Le recadrage de suivi ne rouvre pas la fenetre : il n'a lieu qu'une fois par cadrage.
        framedAtMs = if (framePending) SystemClock.uptimeMillis() else Long.MIN_VALUE
        framedBandPx = bandHeightPx
        routeFramed = true
        framePending = false
    }
    /*
     * La carte suit le zoom du profil : grossir une portion du graphique recadre la carte sur cette
     * portion, revenir a la vue complete la recadre sur tout le parcours. Les deux representent le meme
     * trajet, et regarder de pres sur l'un sans l'autre oblige a refaire le rapprochement de tete.
     *
     * Relance sur la seule fenetre de zoom, et non sur le parcours : un recalcul ne doit pas deplacer la
     * carte (cf. routeFramed), et la fenetre retombant a null au meme moment, la cle ne change pas.
     */
    LaunchedEffect(state.zoomRange) {
        val all = state.done?.track?.samples ?: return@LaunchedEffect
        val s = state.zoomRange?.let { z -> all.subList(z.first, (z.last + 1).coerceAtMost(all.size)) } ?: all
        if (s.size < 2) return@LaunchedEffect
        controller.fitTo(
            s.minOf { it.lon }, s.minOf { it.lat }, s.maxOf { it.lon }, s.maxOf { it.lat },
            topPaddingPx = topPaddingPx, bottomPaddingPx = bandHeightPx, sidePaddingPx = sidePaddingPx,
        )
    }
    /*
     * Entrer dans un VIEWER - ou passer de l'un a l'autre - cadre la carte sur TOUT le parcours, au-dessus
     * du panneau qui remplace la bande. Differe comme le cadrage d'un trajet neuf, et pour la meme raison :
     * a l'instant du basculement, la hauteur mesuree est encore celle de la bande, bien plus haute que le
     * panneau. L'effet se relance a chaque mesure, et le delai ne laisse passer que la derniere.
     */
    LaunchedEffect(state.viewer, bandHeightPx) {
        if (state.viewer == null) return@LaunchedEffect
        val s = state.done?.track?.samples ?: return@LaunchedEffect
        if (s.size < 2) return@LaunchedEffect
        delay(150)
        controller.fitTo(
            s.minOf { it.lon }, s.minOf { it.lat }, s.maxOf { it.lon }, s.maxOf { it.lat },
            topPaddingPx = topPaddingPx, bottomPaddingPx = bandHeightPx, sidePaddingPx = sidePaddingPx,
        )
    }
    // La categorie choisie dans un VIEWER des surfaces ou des types de voies, mise en evidence sur le trace.
    var segmentsHighlighted by remember { mutableStateOf(false) }
    LaunchedEffect(state.viewer, state.highlight, state.route, styleTick) {
        val fait = state.done
        val kind = state.highlight
        val pieces = if (fait == null || kind == null || state.viewer == null) emptyList() else {
            val s = fait.track.samples
            val totalX = s.lastOrNull()?.x ?: 0.0
            val ranges = when (kind) {
                is SurfaceKind -> RouteDetails.ranges(fait.segments, totalX, { RouteDetails.surfaceOf(it) }, kind)
                is WayKind -> RouteDetails.ranges(fait.segments, totalX, { RouteDetails.wayOf(it) }, kind)
                else -> emptyList()
            }
            withContext(Dispatchers.Default) { RouteDetails.pieces(s, ranges) }
        }
        controller.setRouteHighlight(pieces)
        segmentsHighlighted = pieces.any { it.size >= 2 }
    }
    // Le planificateur désactivé dans les réglages pendant qu'il est ouvert le referme : sans cela sa bande
    // survivrait au réglage qui l'a fait naître.
    LaunchedEffect(enabled) {
        if (enabled == false && state.open) state.close()
    }
    // Tracés posés sur la carte, teintés par classe de pente comme l'aire du profil : le parcours du
    // planificateur, et les itinéraires mesurés depuis un point de la carte. Un seul calque pour les trois :
    // ils ont même style, et rien n'impose d'ordre entre eux.
    // Le trace du planificateur prend le bleu des segments, pali sous ceux-ci ; la coloration par pente l'emporte.
    val plannerColor = PlannerRouteColor.of(segmentsHighlighted)
    LaunchedEffect(state.revision, state.route, routeRevision, styleTick, slopeTint, plannerColor) {
        controller.setRouteLines(state.done?.track, routeTracks, slopeTint, SlopeRamp.DefaultClassTenths, plannerColor)
    }
    // Bande deployee sur un parcours - ouverte d'un tap sur lui ou par son bouton : il passe au premier plan.
    // Suivi par le tableau de bord, il y est aussi, avec le reflet des traces suivies.
    val routeForeground = TrackEmphasis.routeInForeground(state.expanded, state.done != null, shownAsFollowed)
    LaunchedEffect(routeForeground) { controller.setRouteForeground(routeForeground) }
    val followedSamples = state.done?.track?.samples?.takeIf { shownAsFollowed }
    LaunchedEffect(followedSamples) { controller.setRouteFollowed(followedSamples) }
    // Curseur du profil du planificateur : il n'entre pas en concurrence avec celui d'une trace, le
    // planificateur fermant le profil ouvert quand il s'ouvre.
    val couverture by rememberUpdatedState(topPaddingPx to bandHeightPx)
    LaunchedEffect(state.cursor, state.route) {
        val s = state.done?.track?.samples ?: return@LaunchedEffect
        val p = state.cursor?.let { TrackMath.sampleAt(s, it) }
        if (p != null) {
            controller.setCursor(p.lon, p.lat)
            // Comme le profil d'une trace : un point sorti de la vue - ou glisse sous la bande, sous le
            // panneau du profil en grand - fait suivre la carte (cf. ProfileCursorEffects).
            val (haut, bas) = couverture
            if (!controller.isInView(p.lon, p.lat, haut, bas)) controller.centerInView(p.lat, p.lon, haut, bas)
        } else controller.clearCursor()
    }
}

/** Ce qui relance le calcul d'une trace en cours d'edition (cf. RouteInputs pour un itineraire ordinaire). */
private data class EditInputs(val revision: Int, val profile: RoutingProfile)

/**
 * Met le parcours d'une trace en cours d'edition a jour de ses etapes, en ne demandant a [route] que les troncons qui
 * ont change (cf. RouteLegs.plan), ou tous si la discipline a change.
 *
 * Rend le message a afficher quand rien n'a pu etre calcule. Les etapes reviennent alors a celles du parcours affiche.
 */
internal suspend fun computeEdit(
    state: RoutePlannerState,
    smoothingM: Double,
    currentPosition: suspend () -> Pair<Double, Double>?,
    route: suspend (List<Pair<Double, Double>>) -> RouteOutcome,
): Int? {
    val edited = state.edited ?: return null
    // Moins de deux etapes le temps d'une saisie : le parcours affiche reste, sans pouvoir s'enregistrer.
    if (state.editSettled || state.targets.size < 2) {
        state.endRecompute()
        return null
    }
    state.beginRecompute()
    if (state.usesCurrentPosition) {
        val position = currentPosition()
        if (position == null) {
            state.revertEdit()
            return R.string.planner_no_position
        }
        state.rememberCurrentPosition(position)
    }
    val stops = state.wantedStops()
    if (stops == null) {
        state.endRecompute()
        return null
    }
    val profile = state.profile
    val outcome = withContext(Dispatchers.Default) {
        LegRouting.complete(if (profile == edited.legsProfile) edited.legs.plan(stops) else edited.legs.planAll(stops), route)
    }
    val legs = when (outcome) {
        is LegRouting.Outcome.Done -> outcome.route
        LegRouting.Outcome.NoRoute -> { state.revertEdit(); return R.string.geocode_no_route }
        LegRouting.Outcome.Unreachable -> { state.revertEdit(); return R.string.planner_no_network }
    }
    val (assembled, track) = withContext(Dispatchers.Default) {
        val assembled = legs.assemble()
        assembled to TrackMath.compute(assembled.points, smoothingM = smoothingM, maxPoints = 0, ignoreStops = false)
    }
    state.publishEdit(legs, profile, track, assembled.seconds, assembled.offline)
    return null
}

/** Quand cadrer la carte sur le parcours (cf. le cadrage differe de PlannerEffects). */
internal object RouteFraming {
    const val SettledMs = 120L
    /** Recours, si la bande ne donnait jamais sa hauteur : cadrer tard vaut mieux que ne pas cadrer. */
    const val UnmeasuredMs = 1_500L

    /**
     * La bande ne donne sa hauteur qu'une fois posee, et zero d'ici la : redeployee par un tap sur le
     * parcours, 120 ms ne suffisaient pas, et le cadrage se faisait comme si elle n'etait pas la.
     */
    fun settleDelayMs(bandExpanded: Boolean, bandHeightPx: Int): Long =
        if (bandExpanded && bandHeightPx == 0) UnmeasuredMs else SettledMs

    /** Le temps, apres un cadrage, pendant lequel le panneau qui change de hauteur le fait refaire. */
    const val FollowWindowMs = 1_500L

    /**
     * La bande a-t-elle change de hauteur ([bandHeightPx], cadree avec [framedBandPx]) assez peu de temps
     * apres le cadrage ([framedAtMs], a [nowMs]) pour qu'il faille le refaire ? C'est le panneau qui se pose a
     * sa taille avec les totaux du parcours, et non un geste plus tard sur la feuille.
     */
    fun followsBand(nowMs: Long, framedAtMs: Long, framedBandPx: Int, bandHeightPx: Int): Boolean =
        framedAtMs != Long.MIN_VALUE && bandHeightPx > 0 && bandHeightPx != framedBandPx &&
            nowMs - framedAtMs in 0..FollowWindowMs
}
