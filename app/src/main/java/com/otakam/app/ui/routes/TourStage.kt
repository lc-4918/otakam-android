package com.otakam.app.ui.routes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.DrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.toColorInt
import com.otakam.app.R
import com.otakam.app.data.db.BasemapControlMode
import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.domain.geo.RecordedPoint
import com.otakam.app.domain.geo.RecordingPhase
import com.otakam.app.domain.geo.Trip
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.Sample
import com.otakam.app.map.offline.Bbox
import com.otakam.app.ui.alert.Dashboard
import com.otakam.app.ui.alert.FollowProgressMath
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.layermanager.CompositeEditor
import com.otakam.app.ui.offline.OfflineDownloadConfigScreen
import com.otakam.app.ui.offline.OfflineFlowState
import com.otakam.app.ui.recording.RecordingFinishDialog
import com.otakam.app.ui.settings.LocalInlinePopups
import com.otakam.app.ui.tour.DemoMaps
import com.otakam.app.ui.tour.DemoRoute
import com.otakam.app.ui.tour.DemoTrack
import com.otakam.app.ui.tour.GuidedTour
import com.otakam.app.ui.tour.GuidedTourState
import com.otakam.app.ui.tour.RoutePlannerTourScript
import com.otakam.app.ui.tour.SceneTourScript
import com.otakam.app.ui.tour.TourPlace
import com.otakam.app.ui.tour.TourScene
import com.otakam.app.ui.tour.TourTarget
import com.otakam.app.ui.tour.tourTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import com.otakam.app.premium.PremiumStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/*
 * L'ecran de carte pendant une visite guidee : ce qui se degage avant, ce qui s'ouvre a chaque scene (cf.
 * TourScene), et ce qui se remet en place apres.
 */

/** Les boutons que la visite [tour] montre sont sur la carte, meme retires par les reglages. */
internal fun settingsDuringTour(settings: SettingsEntity, tour: GuidedTour?): SettingsEntity = when (tour) {
    GuidedTour.ROUTE_PLANNER -> settings.copy(routePlannerEnabled = true)
    GuidedTour.FOLLOW_TRACK -> settings.copy(offTrackAlertEnabled = true)
    GuidedTour.RECORDING -> settings.copy(recordingButtonEnabled = true)
    GuidedTour.BASEMAP -> withLayersButton(settings)
    // Tous les boutons, pour choisir en connaissance de cause : les reglages, eux, montrent les vrais choix.
    GuidedTour.PERSONALIZE -> withLayersButton(settings).copy(
        sideMenuMode = if (settings.sideMenuMode == "swipe") "both" else settings.sideMenuMode,
        geocodingEnabled = true, poiEnabled = true, trackMeasureEnabled = true, trackEditEnabled = true,
        offTrackAlertEnabled = true, recordingButtonEnabled = true, routePlannerEnabled = true,
    )
    else -> settings
}

/**
 * Le bouton des points d'interet, premium : allume dans les reglages, et ouvert par le compte (Luc, 2026-12-25).
 * La visite "Personnaliser" le montre a tous.
 */
internal fun poiButtonShown(settings: SettingsEntity, premium: PremiumStatus, tour: GuidedTour?): Boolean =
    settings.poiEnabled && (premium.trialFeaturesOpen || tour == GuidedTour.PERSONALIZE)

private fun withLayersButton(settings: SettingsEntity): SettingsEntity =
    if (BasemapControlMode.buttonVisible(settings.basemapControlMode)) settings
    else settings.copy(basemapControlMode = BasemapControlMode.BOTH)

/** Le parcours dessine en rouge : le vrai, ou le debut de la trace d'exemple pendant la visite de l'enregistrement. */
@Composable
internal fun recordedSegmentsDuringTour(tour: GuidedTourState?, recorded: List<List<RecordedPoint>>): List<List<RecordedPoint>> {
    val phase = tour?.scene?.recordingPhase
    val samples = tour?.demoTrack?.samples
    val demo = remember(samples) {
        samples?.let { all -> listOf(all.filter { it.x <= all.last().x * DemoProgress }.map { RecordedPoint(it.lat, it.lon, timeMs = 0L) }) }
    }
    return if (demo != null && phase != null && phase != RecordingPhase.IDLE) demo else recorded
}

/** Part de l'ecran laissee libre sous la trace d'exemple : la bulle de la visite s'y pose. */
private const val BubbleRoomFraction = 0.45f

/** Le zoom sur le waypoint d'exemple : assez pres pour que la trace se lise autour de lui. */
private const val WaypointZoom = 13.0

/**
 * Prepare la visite qui commence, met chaque scene en place, et rend l'ecran a la fin.
 *
 * [clearMap] ferme ce qui occupe la carte ; il vient de l'ecran, qui seul sait tout ce qu'il a d'ouvert.
 */
@Composable
internal fun TourStageEffects(
    tour: GuidedTourState,
    vm: MainViewModel,
    controller: MapController,
    drawerState: DrawerState,
    chromeState: MapChromeState,
    offline: OfflineFlowState,
    dialogs: MainDialogState,
    defaultProfile: RoutingProfile,
    mapPlaced: Boolean,
    screenHeightPx: Int,
    topPaddingPx: Int,
    sidePaddingPx: Int,
    clearMap: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val running = tour.running
    val currentMapPlaced by rememberUpdatedState(mapPlaced)

    LaunchedEffect(running) {
        // Une scene d'une visite quittee ou finie ne reste pas ouverte, ni sous la suivante.
        suspend fun closeScene() {
            dialogs.editingFeature = false
            offline.cancelDrawing()
            chromeState.basemapControlOpen = false
            drawerState.close()
        }
        if (running == null) {
            if (tour.stageOpen) {
                vm.closeOnEmpty()
                closeScene()
            }
            tour.stageOpen = false
            tour.cameraBefore?.let { (lat, lon, zoom) -> controller.moveTo(lat, lon, zoom) }
            tour.cameraBefore = null
            // Aussi au lancement : l'application a pu etre fermee en pleine visite (cf. DemoTrackStore).
            vm.demoTrackStore.remove()
            return@LaunchedEffect
        }
        // Une rotation recompose l'ecran en pleine visite : sa scene se remet seule, il n'y a rien a degager.
        if (tour.script != null) return@LaunchedEffect
        // La carte vient de naitre avec la visite : la laisser se placer, sans quoi son premier cadrage deferait
        // celui de la visite. Une carte qui tarde (pas de reseau) ne retient pas la visite pour autant.
        if (tour.opensMap && running.usesMap) {
            val placed = withTimeoutOrNull(MapPlacementWaitMs) { snapshotFlow { currentMapPlaced }.first { it } }
            if (placed != null) delay(MapPlacementEaseMs)
        }
        if (running.usesMap && tour.cameraBefore == null) tour.cameraBefore = controller.cameraState() ?: DefaultCamera
        tour.stageOpen = true
        clearMap()
        offline.closeFlow()
        closeScene()
        if (!running.usesMap) {
            tour.prepare(running, SceneTourScript(running.steps))
            return@LaunchedEffect
        }
        val route = withContext(Dispatchers.IO) { DemoRoute.load(context) }
        val track = try {
            if (running.needsDemoTrack) vm.demoTrackStore.obtain(route).also { vm.awaitLayer(it.layer.id) } else null
        } catch (failure: IOException) {
            // Plus de place, le plus souvent : sans sa trace, la visite n'a rien a montrer.
            tour.quit()
            return@LaunchedEffect
        }
        // Sur le fil principal, ou l'effet est deja sur un telephone. Le banc de test de Compose, lui, le reprend sur le
        // fil du chargement : l'annonce de ce changement se perdait parfois en pleine composition, et la bulle ne venait pas.
        withContext(Dispatchers.Main.immediate) {
            tour.prepare(
                running,
                if (running == GuidedTour.ROUTE_PLANNER) RoutePlannerTourScript(defaultProfile, route) else SceneTourScript(running.steps),
                track,
            )
        }
    }

    val scene = tour.scene
    val track = tour.demoTrack
    LaunchedEffect(scene, track) {
        if (scene == null) return@LaunchedEffect
        val key = track?.let { "ly${it.layer.id}" }
        if (track != null && key != null) {
            tour.placeDrawn(TourTarget.MAP_TRACK) { trackBounds(track, controller) }
            tour.placeDrawn(TourTarget.MAP_WAYPOINT) { waypointBounds(track, controller, with(density) { 24.dp.toPx() }) }
            if (!scene.showsProfile) vm.closeProfile()
            else if (vm.activeLayerId.value != track.layer.id) {
                val middle = track.samples[track.samples.size / 2]
                vm.onPickLine(key, middle.lon, middle.lat)
            }
            if (!scene.showsWaypoint) vm.closeMarker()
            else vm.onPickPoint(key, track.waypoint.id, track.waypoint.lon, track.waypoint.lat)
        }
        dialogs.editingFeature = scene == TourScene.WAYPOINT_EDITOR
        if (scene == TourScene.AREA_FRAME) offline.drawingActive = true else offline.cancelDrawing()
        chromeState.basemapControlOpen = scene.place == TourPlace.LAYERS
        when (scene) {
            TourScene.TRACK, TourScene.TRACK_PROFILE, TourScene.DASHBOARD, TourScene.RECORDING_READY, TourScene.RECORDING -> track?.layer?.let {
                controller.fitTo(it.west, it.south, it.east, it.north, topPaddingPx = topPaddingPx,
                    bottomPaddingPx = (screenHeightPx * BubbleRoomFraction).toInt(), sidePaddingPx = sidePaddingPx)
            }
            TourScene.WAYPOINT -> track?.waypoint?.let { controller.moveTo(it.lat, it.lon, WaypointZoom) }
            else -> Unit
        }
        if (scene.place == TourPlace.LIBRARY) drawerState.open() else if (drawerState.isOpen) drawerState.close()
    }
}

/** L'attente la plus longue du premier placement de la carte, et la duree du glissement qui le termine. */
private const val MapPlacementWaitMs = 4_000L
private const val MapPlacementEaseMs = 400L

/** La vue de la France, pour une carte qui n'a pas encore de camera a rendre. */
private val DefaultCamera = Triple(46.6, 2.4, 5.0)

private fun trackBounds(track: DemoTrack, controller: MapController): Rect? {
    val layer = track.layer
    val topLeft = controller.screenOf(layer.west, layer.north) ?: return null
    val bottomRight = controller.screenOf(layer.east, layer.south) ?: return null
    return Rect(topLeft.x, topLeft.y, bottomRight.x, bottomRight.y)
}

/** L'epingle se dresse au-dessus de son point : le cadre est centre sur elle, et non sur la pointe. */
private fun waypointBounds(track: DemoTrack, controller: MapController, radiusPx: Float): Rect? =
    controller.screenOf(track.waypoint.lon, track.waypoint.lat)?.let { Rect(Offset(it.x, it.y - radiusPx * 0.6f), radiusPx) }

/** Les cartes du gestionnaire pendant une visite : les siennes, et celle d'exemple que la scene montre. */
@Composable
internal fun providersDuringTour(providers: List<ProviderEntity>, scene: TourScene?): List<ProviderEntity> {
    val name = stringResource(R.string.tour_demo_area_name)
    return remember(providers, scene == TourScene.LAYERS_WITH_AREA, name) {
        if (scene == TourScene.LAYERS_WITH_AREA) listOf(DemoMaps.downloadedArea(name)) + providers else providers
    }
}

@Composable
internal fun compositesDuringTour(
    composites: List<CompositeEntity>, providers: List<ProviderEntity>, scene: TourScene?,
): List<CompositeEntity> {
    val name = stringResource(R.string.tour_demo_hybrid_name)
    return remember(composites, providers, scene == TourScene.LAYERS_WITH_HYBRID, name) {
        if (scene == TourScene.LAYERS_WITH_HYBRID) listOf(DemoMaps.hybrid(providers, name)) + composites else composites
    }
}

/** Ce qu'une scene pose par-dessus la carte : les vraies fenetres, avec des valeurs d'exemple et sans effet. */
@Composable
internal fun BoxScope.TourStageLayer(
    tour: GuidedTourState,
    settings: SettingsEntity,
    providers: List<ProviderEntity>,
    dark: Boolean,
    imperial: Boolean,
    styleJson: String?,
    /** La vraie carte est composee ; faux dans les tests, ou l'apercu de la zone n'existe pas non plus. */
    realMap: Boolean,
    /** Le haut du tableau de bord d'exemple, en pixels : les boutons qu'il recouvre s'effacent. Null une fois parti. */
    onDashboardTop: (Int?) -> Unit,
) {
    when (tour.scene) {
        TourScene.HYBRID_EDITOR -> CompositionLocalProvider(LocalInlinePopups provides true) {
            val name = stringResource(R.string.tour_demo_hybrid_name)
            CompositeEditor(null, providers, onSave = {}, onDismiss = {},
                initial = remember(providers, name) { DemoMaps.hybrid(providers, name) })
        }
        TourScene.AREA_DOWNLOAD -> TourDownloadScreen(null, dark, styleJson, realMap)
        TourScene.TRACK_DOWNLOAD -> TourDownloadScreen(tour.demoTrack, dark, styleJson, realMap)
        TourScene.RECORDING_FINISH -> tour.demoTrack?.let { track ->
            CompositionLocalProvider(LocalInlinePopups provides true) {
                RecordingFinishDialog(
                    dark = dark, folders = emptyList(), defaultProfile = RoutingProfile.of(settings.routingProfile),
                    smoothByDefault = settings.recordingSmoothElevation, provisionalName = track.layer.name, suggestName = { track.layer.name },
                    onSave = {}, onDismiss = {}, onDiscard = {},
                )
            }
        }
        TourScene.DASHBOARD -> tour.demoTrack?.let { TourDashboard(tour, it, settings, imperial, onDashboardTop) }
        else -> Unit
    }
}

/** Les niveaux de zoom d'une carte a tuiles image courante, pour l'exemple. */
private const val DemoMinZoom = 6
private const val DemoMaxZoom = 16

/** Le lac d'Annecy : la zone telechargee en exemple. */
private val DemoArea = Bbox.of(6.10, 45.77, 6.26, 45.92)

@Composable
private fun TourDownloadScreen(track: DemoTrack?, dark: Boolean, styleJson: String?, realMap: Boolean) {
    val points = remember(track) { track?.samples?.map { it.lon to it.lat } }
    val bbox = track?.layer?.let { Bbox.of(it.west, it.south, it.east, it.north) } ?: DemoArea
    val name = track?.layer?.name ?: stringResource(R.string.tour_demo_area_name)
    if (realMap) OfflineDownloadConfigScreen(
        bbox = bbox, providerMinZoom = DemoMinZoom, providerMaxZoom = DemoMaxZoom, dark = dark, styleJson = styleJson,
        onDismiss = {}, onDownload = {}, corridorPoints = points, corridorName = name,
    ) else OfflineDownloadConfigScreen(
        bbox = bbox, providerMinZoom = DemoMinZoom, providerMaxZoom = DemoMaxZoom, dark = dark, styleJson = styleJson,
        onDismiss = {}, onDownload = {}, corridorPoints = points, corridorName = name, overview = {},
    )
}

/** Ou l'on en est de la trace d'exemple, et a quelle allure. */
private const val DemoProgress = 0.4
private const val DemoSpeedMps = 4.2f

/** Une sortie d'exemple : la trace [samples] parcourue jusqu'a [alongM], sans arret. */
internal fun demoTrip(samples: List<Sample>, alongM: Double): Trip {
    val done = samples.filter { it.x <= alongM }
    val climbs = done.zipWithNext { from, to -> to.z - from.z }
    return Trip(
        distanceM = alongM, ascentM = climbs.filter { it > 0 }.sum(), descentM = -climbs.filter { it < 0 }.sum(),
        movingMs = (alongM / DemoSpeedMps * 1_000).toLong(),
    )
}

@Composable
private fun BoxScope.TourDashboard(
    tour: GuidedTourState, track: DemoTrack, settings: SettingsEntity, imperial: Boolean, onTop: (Int?) -> Unit,
) {
    DisposableEffect(Unit) { onDispose { onTop(null) } }
    val samples = track.samples
    val alongM = remember(track) { samples.last().x * DemoProgress }
    // Range ou ferme, il remonte : la visite en a encore besoin. Chaque etape le retrouve deplie.
    var reopened by remember { mutableIntStateOf(0) }
    var armed by remember { mutableStateOf(false) }
    key(reopened, tour.stepIndex) {
        Box(Modifier.align(Alignment.BottomCenter)) {
            Dashboard(
                trip = remember(track) { demoTrip(samples, alongM) },
                speedMps = DemoSpeedMps,
                progress = remember(track) { FollowProgressMath.of(samples, alongM, DemoSpeedMps, 0L, 0L) },
                trackName = track.layer.name,
                armed = armed, alerting = false, hidden = emptySet(), imperial = imperial,
                onBell = { armed = !armed }, onReset = {}, onCollapse = { reopened++ }, onClose = { reopened++ },
                onCoverTop = { onTop(it) },
                modifier = Modifier.tourTarget(TourTarget.DASHBOARD),
                tripProfile = remember(track) { samples.filter { it.x <= alongM } },
                trackSamples = samples, trackPositionM = alongM,
                trackColor = remember(track) { runCatching { Color(track.layer.color.toColorInt()) }.getOrDefault(Color.Unspecified) },
                profileGrid = settings.profileGrid, cursorInfosCsv = settings.cursorInfos,
                profileVerticalScale = settings.profileVerticalScale,
            )
        }
    }
}
