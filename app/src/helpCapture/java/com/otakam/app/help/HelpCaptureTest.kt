package com.otakam.app.help

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.otakam.app.MainActivity
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountState
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.domain.geo.RouteStepDeduction
import com.otakam.app.domain.model.PoiCategory
import com.otakam.app.domain.model.PoiFilters
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/**
 * Les captures de l'aide (cf. tools/help). Une scene par lancement : `-e scene library`. La langue est celle des
 * preferences de l'application, posee par le script avant le lancement.
 */
@RunWith(AndroidJUnit4::class)
class HelpCaptureTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as HelpCaptureApp
    private val scene = InstrumentationRegistry.getArguments().getString("scene") ?: error("-e scene")
    private val output = app.getExternalFilesDir("help")!!.apply { mkdirs() }
    private val pilot = AppPilot(instrumentation, output, scene)

    private fun text(@StringRes id: Int, vararg arguments: Any) = app.getString(id, *arguments)

    @Test fun capture() {
        File(output, "done-$scene").delete()
        try {
            runBlocking { prepareLibrary() }
            scenes.getValue(scene).invoke()
            File(output, "done-$scene").writeText("ok")
        } catch (failure: Throwable) {
            pilot.runCatching { shot("failed-$scene") }
            File(output, "failed-$scene.txt").writeText(failure.stackTraceToString())
        }
        // Sans fermer l'ecran : la carte n'est pas a detruire proprement, le processus s'arrete la.
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    // ---------- les donnees d'exemple ----------

    private lateinit var tracks: Map<String, LayerEntity>
    private lateinit var lines: Map<String, List<TrackPoint>>

    private suspend fun prepareLibrary() {
        app.repository.ensureSeed()
        val preferences = app.getSharedPreferences("help_capture", 0)
        if (!preferences.contains(TrackNames.first())) {
            val folder = app.repository.library.createFolder("Annecy", null, localOnly = true)
            TrackNames.forEach { name ->
                val bytes = instrumentation.context.assets.open("help/$name.gpx").use { it.readBytes() }
                val id = app.repository.importLayer(bytes, "$name.gpx", folder, localOnly = true).layerId
                preferences.edit().putLong(name, id).commit()
            }
        }
        tracks = TrackNames.associateWith { app.repository.layers.byId(preferences.getLong(it, -1))!! }
        lines = tracks.mapValues { (_, layer) -> app.repository.loadTrackLines(layer).first() }
    }

    private fun pointOf(track: String, fraction: Double) = lines.getValue(track).let { it[(it.lastIndex * fraction).toInt()] }

    /**
     * Ouvre l'application sur la carte, centree en [lat], [lon]. En premium d'ordinaire : sans lui le bouton des
     * points d'interet, que l'aide montre parmi ceux de la carte, n'y est pas.
     */
    private fun open(
        lat: Double = 45.845, lon: Double = 6.175, zoom: Double = 10.7, onboarding: Boolean = false,
        premium: Boolean = !onboarding, settings: SettingsEntity.() -> SettingsEntity = { this },
    ) {
        // Jamais la vraie position du telephone sur une image publique : la simulee est en place avant l'ouverture.
        simulateGps()
        if (!positionChosen) position(pointOf("tour-du-lac", 0.0))
        app.setPremium(premium)
        if (onboarding) app.showOnboarding()
        runBlocking {
            app.repository.settings.upsert(SettingsEntity(customTitle = app.repository.settings.get()!!.customTitle).copy(
                lastLat = lat, lastLon = lon, lastZoom = zoom, hasCamera = true, updateCheckMode = "manual",
                demoSeeded = true, geocodingEnabled = true, poiEnabled = true, trackMeasureEnabled = true,
                trackEditEnabled = true, offTrackAlertEnabled = true, selectionVibration = false,
                mapFollowPosition = false,
            ).settings())
        }
        app.startActivity(Intent(app, MainActivity::class.java)
            // La tache d'une scene precedente rendrait son itineraire et ses panneaux.
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        if (!onboarding) pilot.await(text(R.string.action_menu), 30_000)
        pilot.settle(6_000)
    }

    /** Le milieu de la carte a l'ecran : la ou se trouve le point sur lequel elle s'est ouverte. */
    private val centerX = 540
    private val centerY by lazy { mapCenterY() }
    private fun mapCenterY(): Int = (117 + 2280) / 2

    // ---------- la position simulee ----------

    private val locations = app.getSystemService(LocationManager::class.java)

    @Volatile private var current: Location? = null
    private var positionChosen = false

    /** La position choisie est redite chaque seconde, comme le ferait un vrai capteur. */
    private fun simulateGps() {
        if (current == null) position(pointOf("tour-du-lac", 0.0)).also { positionChosen = false }
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            runCatching { locations.removeTestProvider(provider) }
            locations.addTestProvider(provider, false, false, false, false, true, true, true,
                ProviderProperties.POWER_USAGE_LOW, ProviderProperties.ACCURACY_FINE)
            locations.setTestProviderEnabled(provider, true)
        }
        emit()
        thread(isDaemon = true) { while (true) { Thread.sleep(1_000); emit() } }
    }

    private fun emit() = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
        locations.setTestProviderLocation(provider, Location(current!!).apply {
            this.provider = provider
            time = System.currentTimeMillis(); elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        })
    }

    private fun position(point: TrackPoint, bearing: Float = 150f, speed: Float = 5.2f) {
        positionChosen = true
        current = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = point.lat; longitude = point.lon; altitude = point.ele ?: 450.0
            accuracy = 4f; this.bearing = bearing; this.speed = speed
        }
    }

    /** Avance sur la trace depuis [from] (fraction), [seconds] positions espacees de [step] points. */
    private fun ride(track: String, from: Double, seconds: Int, step: Int = 1) {
        val line = lines.getValue(track)
        val start = (line.lastIndex * from).toInt()
        repeat(seconds) { second ->
            val here = line[start + second * step]
            val next = line[start + (second + 1) * step]
            val bearing = FloatArray(2).also { Location.distanceBetween(here.lat, here.lon, next.lat, next.lon, it) }[1]
            position(here, bearing)
            Thread.sleep(1_000)
        }
    }

    // ---------- le compte de demonstration ----------

    /** Un compte fictif, pose dans l'application sans passer par le serveur. */
    private fun signInDemo() {
        val state = app.accountSession.javaClass.getDeclaredField("mutableState").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (state.get(app.accountSession) as MutableStateFlow<AccountState>).value =
            AccountState.SignedIn(Account(id = 1, username = demoUsername(), email = "${demoUsername().lowercase()}@example.com"))
    }

    /** "Utilisateur", dans la langue des captures (cf. tools/help/capture.sh, qui l'ecrit dans ces preferences). */
    private fun demoUsername(): String =
        when (app.getSharedPreferences("locale_prefs", 0).getString("language", "fr")) {
            "en" -> "User"
            "es" -> "Usuario"
            "de" -> "Benutzer"
            "it" -> "Utente"
            else -> "Utilisateur"
        }

    // ---------- les scenes ----------

    private val lakeTrack get() = tracks.getValue("tour-du-lac")

    /** Ouvre la carte sur un point de la trace, le touche, et attend son panneau. */
    private fun openTrack(track: String, fraction: Double, zoom: Double = 12.0, premium: Boolean = true) {
        val touched = pointOf(track, fraction)
        open(touched.lat, touched.lon, zoom, premium = premium)
        pilot.tapAt(centerX, centerY); pilot.settle(3_500)
    }

    /** Touche la trace [track] a sa [fraction], la carte etant centree sur [center] au zoom [zoom]. */
    private fun tapOnTrack(track: String, fraction: Double, center: TrackPoint, zoom: Double) =
        tapOnPlace(pointOf(track, fraction), center, zoom)

    private fun tapOnPlace(point: TrackPoint, center: TrackPoint, zoom: Double) {
        val worldPixels = 512 * 2.0.pow(zoom) * app.resources.displayMetrics.density
        fun mercatorY(lat: Double) = (1 - ln(tan(Math.toRadians(lat)) + 1 / cos(Math.toRadians(lat))) / PI) / 2
        val x = centerX + (point.lon - center.lon) / 360 * worldPixels
        val y = centerY + (mercatorY(point.lat) - mercatorY(center.lat)) * worldPixels
        pilot.tapAt(x.toInt(), y.toInt())
    }

    private fun openSettings(premium: Boolean = false, settings: SettingsEntity.() -> SettingsEntity = { this }) {
        open(premium = premium, settings = settings)
        pilot.tap(text(R.string.action_menu)); pilot.tap("#drawer_settings"); pilot.settle(1_200)
    }

    /** Amene [target] en haut de la liste des reglages. Un geste lent, pour que la liste ne file pas. */
    private fun bringToTop(target: String) {
        val list = pilot.boundsOf("#settings_list")
        val distance = pilot.boundsOf(target).top - list.top - 40
        if (distance > 40) {
            val from = list.bottom - 200
            pilot.drag(list.left + 30, from, list.left + 30, maxOf(from - distance, list.top + 60), 1_500)
        }
        pilot.settle(1_500)
    }

    private fun openLayers(add: Boolean = false, settings: SettingsEntity.() -> SettingsEntity = { this }) {
        open(settings = settings)
        pilot.tap(text(R.string.content_desc_basemap_control)); pilot.settle(3_000)
        if (add) { pilot.tap("#layer_header_add"); pilot.settle(4_000) }
    }

    /** Le menu d'une trace, bibliotheque ouverte. */
    private fun openTrackMenu(track: String, premium: Boolean = true, settings: SettingsEntity.() -> SettingsEntity = { this }) {
        open(premium = premium, settings = settings)
        pilot.tap(text(R.string.action_menu)); pilot.settle(1_000)
        pilot.tap("#layer_menu_${tracks.getValue(track).id}")
    }

    private fun shootAndDescribe(name: String, vararg marks: String) { describe(name); pilot.shot(name, *marks) }

    /**
     * Le canal de l'alerte, cree avant celui de l'application, en sourdine : la banniere cacherait la carte, et
     * elle suit la langue du telephone. L'application garde un canal qui existe deja.
     */
    private fun muteTrackAlerts() = app.getSystemService(NotificationManager::class.java)
        .createNotificationChannel(NotificationChannel("ecart-trace", "help", NotificationManager.IMPORTANCE_LOW))

    /** Une taille connue, dans les cinq langues : "3,9 Mo", "3.9 MB". */
    private val estimatedSize = Regex("""\d\s?(Mo|MB|Go|GB)\b""")

    /** Attend la reponse d'un service en ligne : une image prise avant montrerait un chargement. */
    private fun awaitText(expected: Regex) {
        repeat(40) { if (expected.containsMatchIn(pilot.describe())) return; pilot.settle(1_000) }
        error("texte jamais affiche : $expected")
    }

    /** Calcule un itineraire entre deux lieux, le panneau restant ouvert. */
    private fun openRoute() {
        open(45.87, 6.16, 11.0)
        pilot.tap(text(R.string.planner_title)); pilot.settle(1_000)
        // Le depart est deja la position : le seul champ libre est l'arrivee.
        pilot.typeInto(0, "Talloires"); pilot.settle(2_500)
        shootAndDescribe("planner-suggestions")
        pilot.tapStarting("Talloires"); pilot.await("#planner_totals", 90_000); pilot.settle(5_000)
    }

    /** L'etape [step], prise sur la carte et deposee en ([lat], [lon]). */
    private fun moveStep(step: RouteStep, lat: Double, lon: Double) {
        pilot.holdAndDrag(pilot.screenPointOf(step.lat, step.lon), pilot.screenPointOf(lat, lon))
    }

    /**
     * Le serveur public de BRouter met parfois une demi-minute a repondre. Le moteur vient d'ordinaire des reglages
     * de l'administration, livres avec l'application : ils sont ecartes, et l'ouverture en choisit un autre.
     */
    private fun useValhalla() { app.repository.adminSettingsApplied = false }

    /** Enregistrer, par les trois points : le bouton est sous le bord de l'ecran quand la trace a beaucoup d'etapes. */
    private fun saveEditedTrack() {
        pilot.tap("#planner_more"); pilot.tap("#planner_menu_save"); pilot.await("#save_edited_confirm")
    }

    private val scenes: Map<String, () -> Unit> = mapOf(
        "map" to {
            open { copy(mapFollowPosition = true) }
            pilot.settle(8_000)
            shootAndDescribe("map-buttons", text(R.string.action_menu), text(R.string.content_desc_geocode_search),
                text(R.string.poi_layer_title), text(R.string.measure_title), text(R.string.edit_toolbar),
                text(R.string.content_desc_basemap_control), text(R.string.action_follow_position_off),
                text(R.string.content_desc_dashboard), text(R.string.recording_action_record), text(R.string.planner_title))
        },
        "onboarding" to {
            // Les boutons eteints, comme les trouve un nouvel utilisateur.
            open(onboarding = true) {
                copy(geocodingEnabled = false, offTrackAlertEnabled = false, poiEnabled = false, trackMeasureEnabled = false,
                    trackEditEnabled = false)
            }
            pilot.shot("onboarding-account")
            pilot.tap("#onboarding_skip"); pilot.settle(1_500)
            pilot.shot("onboarding-buttons")
            pilot.tap("#onboarding_buttons_continue"); pilot.settle(1_500)
            pilot.shot("onboarding-tours")
        },
        "tours" to {
            openSettings()
            pilot.tap("#settings_logo"); shootAndDescribe("help-menu")
            pilot.tap("#menu_guided_tours"); pilot.settle(1_000); shootAndDescribe("tours-list")
            pilot.tap("#tour_row_LIBRARY"); pilot.settle(1_000)
            if (pilot.shown("#tour_start")) pilot.tap("#tour_start")
            pilot.settle(2_500); shootAndDescribe("tours-step")
        },
        "help" to {
            openSettings()
            pilot.tap("#settings_logo"); pilot.tap("#menu_feedback"); pilot.settle(1_000); shootAndDescribe("help-feedback")
        },
        "library" to {
            open()
            pilot.tap(text(R.string.action_menu)); pilot.settle(1_000)
            val track = lakeTrack.id
            val folder = lakeTrack.folderId
            pilot.shot("library", "#folder_toggle_$folder", "#layer_color_$track", "#layer_visible_$track", "#layer_menu_$track",
                "#drawer_import", "#drawer_new_folder", "#drawer_account", "#drawer_settings", "#drawer_search")
            pilot.tap("#layer_menu_$track"); pilot.shot("library-track-menu"); pilot.back()
            pilot.tap("#folder_menu_$folder"); pilot.shot("library-folder-menu")
            pilot.tap(text(R.string.action_folder_stats)); pilot.settle(1_500); shootAndDescribe("library-folder-stats"); pilot.back()
            pilot.tap("#drawer_import"); pilot.shot("library-import"); pilot.back()
            pilot.tap("#layer_color_$track"); pilot.shot("library-color"); pilot.back()
            pilot.tap("#drawer_search"); pilot.type("#drawer_search_field", "lac"); pilot.settle(800); pilot.shot("library-search")
        },
        "library-stats" to {
            openTrackMenu("tour-du-lac")
            pilot.tap(text(R.string.action_folder_stats)); pilot.settle(2_000)
            // La recherche des voies passe par un service en ligne.
            repeat(40) { if (pilot.shown(text(R.string.stats_ways_analyzing))) pilot.settle(1_000) }
            pilot.settle(1_000); pilot.shot("library-track-stats")
        },
        "library-move" to {
            openTrackMenu("tour-du-lac")
            pilot.tap(text(R.string.action_move)); pilot.settle(800); shootAndDescribe("library-move")
        },
        // Mode expert : le choix du format, avant le selecteur de fichiers du telephone, qui ne se photographie pas.
        "library-export" to {
            open { copy(expertMode = true) }
            pilot.tap(text(R.string.action_menu)); pilot.settle(1_000)
            pilot.tap("#layer_menu_${lakeTrack.id}")
            pilot.tap(text(R.string.action_export_layer)); pilot.settle(800); shootAndDescribe("library-export")
        },
        "track" to {
            openTrack("tour-du-lac", 0.35)
            shootAndDescribe("track-profile")
            val chart = pilot.boundsOf("#track_panel_chart_box")
            pilot.tapAt(chart.left + chart.width() * 4 / 10, chart.centerY()); pilot.settle(800)
            shootAndDescribe("track-cursor")
            pilot.pinch(chart.centerX(), chart.centerY(), 120, 420); pilot.settle(1_500)
            shootAndDescribe("track-zoom")
        },
        "track-details" to {
            openTrack("tour-du-lac", 0.35)
            pilot.tap("#track_viewer_select"); pilot.tap(text(R.string.planner_details_surfaces), -1); pilot.settle(1_500)
            // La recherche des voies passe par un service en ligne.
            repeat(40) { if (pilot.shown(text(R.string.stats_ways_analyzing))) pilot.settle(1_000) }
            shootAndDescribe("track-details")
        },
        "track-slope" to {
            openTrackMenu("col-de-la-forclaz")
            pilot.tap("#menu_slope_colored"); pilot.settle(1_500)
            pilot.tap("#layer_menu_${tracks.getValue("col-de-la-forclaz").id}")
            pilot.tap(text(R.string.action_zoom_to_layer)); pilot.settle(4_000)
            shootAndDescribe("track-slope")
            pilot.tap(text(R.string.action_menu)); pilot.settle(1_000)
            pilot.tap("#layer_menu_${tracks.getValue("col-de-la-forclaz").id}"); pilot.tap("#menu_slope_colored"); pilot.settle(1_500)
        },
        "waypoint" to {
            open(45.86397, 6.20360, 14.0)
            pilot.tapAt(centerX, centerY - 45); pilot.settle(2_000)
            shootAndDescribe("waypoint-bubble")
            pilot.tap(text(R.string.action_edit)); pilot.settle(1_500)
            shootAndDescribe("waypoint-editor")
        },
        "measure" to {
            val start = pointOf("tour-du-lac", 0.30)
            open(start.lat, start.lon, 12.0)
            pilot.tap(text(R.string.measure_title)); pilot.settle(800)
            shootAndDescribe("measure-start")
            pilot.tapAt(centerX, centerY); pilot.settle(2_500)
            tapOnTrack("tour-du-lac", 0.40, start, 12.0); pilot.settle(3_500)
            shootAndDescribe("measure-result")
        },
        "edit" to {
            val cut = pointOf("tour-du-lac", 0.27)
            open(cut.lat, cut.lon, 12.0)
            pilot.tap(text(R.string.edit_toolbar)); pilot.settle(1_000)
            pilot.tapAt(centerX, centerY); pilot.settle(2_000)
            shootAndDescribe("edit-tools")
            pilot.tap(text(R.string.edit_tool_cut)); pilot.settle(2_000)
            shootAndDescribe("edit-cut")
        },
        "edit-join" to {
            // Le Semnoz part d'Annecy comme le tour du lac : c'est lui qu'Otakam propose.
            val start = pointOf("semnoz", 0.0)
            open(start.lat, start.lon, 13.0)
            pilot.tap(text(R.string.edit_toolbar)); pilot.settle(1_000)
            tapOnTrack("semnoz", 0.05, start, 13.0); pilot.settle(2_000)
            pilot.tap(text(R.string.edit_tool_join)); pilot.settle(6_000)
            shootAndDescribe("edit-join")
        },
        "planner" to {
            openRoute()
            shootAndDescribe("planner-route", "#planner_discipline", "#planner_add_step", "#planner_save", "#planner_follow", "#planner_more")
            pilot.tap("#planner_details_toggle"); pilot.settle(2_000); shootAndDescribe("planner-details")
            pilot.tap("#planner_tab_profile")
            pilot.tap("#planner_more"); shootAndDescribe("planner-menu"); pilot.back()
            pilot.tap("#planner_discipline"); shootAndDescribe("planner-discipline")
        },
        // Rien n'est enregistre : la trace d'exemple reste la meme pour les scenes suivantes.
        "track-steps" to {
            useValhalla()
            openTrackMenu("tour-du-lac") { copy(routeEngine = "valhalla") }
            pilot.tap("#menu_edit_steps"); pilot.await("#planner_totals", 30_000)
            // Les adresses arrivent l'une apres l'autre et remplacent "km 5".
            repeat(40) { if (Regex("""\bkm \d""").containsMatchIn(pilot.describe())) pilot.settle(1_000) }
            pilot.settle(3_000)
            shootAndDescribe("planner-track-steps")
            val points = runBlocking { app.repository.loadLayer(lakeTrack).features }
            val step = RouteStepDeduction.deduce(lines.getValue("tour-du-lac"), points)[2]
            moveStep(step, step.lat, step.lon + 0.02); pilot.settle(6_000)
            saveEditedTrack(); pilot.settle(1_500)
            shootAndDescribe("planner-track-save")
        },
        // Du calcul au suivi : le parcours part de la position, le suivi commence donc aussitot.
        "planner-follow" to {
            muteTrackAlerts()
            openRoute()
            pilot.tap("#planner_follow"); pilot.await("#dashboard_track", 20_000); pilot.settle(5_000)
            shootAndDescribe("planner-follow")
        },
        // Le meme geste, une fois eloigne du depart : le tableau de bord donne la distance.
        "planner-join" to {
            muteTrackAlerts()
            openRoute()
            val start = pointOf("tour-du-lac", 0.0)
            position(TrackPoint(lat = start.lat, lon = start.lon - 0.011, ele = start.ele)); pilot.settle(4_000)
            pilot.tap("#planner_follow"); pilot.await("#dashboard_join", 20_000); pilot.settle(5_000)
            shootAndDescribe("planner-join")
        },
        "track-follow" to {
            muteTrackAlerts()
            position(pointOf("tour-du-lac", 0.35))
            openTrackMenu("tour-du-lac")
            pilot.tap("#menu_follow"); pilot.await("#dashboard_track", 20_000)
            ride("tour-du-lac", 0.35, 25)
            shootAndDescribe("outing-follow")
        },
        "gps" to {
            position(pointOf("tour-du-lac", 0.35))
            open(zoom = 14.0) { copy(mapFollowPosition = true) }
            ride("tour-du-lac", 0.35, 8)
            shootAndDescribe("outing-position")
        },
        "dashboard" to {
            muteTrackAlerts()
            position(pointOf("tour-du-lac", 0.35))
            open(zoom = 14.0) { copy(mapFollowPosition = true) }
            pilot.tap(text(R.string.content_desc_dashboard)); pilot.settle(1_000)
            ride("tour-du-lac", 0.35, 25)
            shootAndDescribe("outing-dashboard")
            if (pilot.shown("#dashboard_bell")) {
                pilot.tap("#dashboard_bell"); pilot.settle(1_000)
                val away = pointOf("tour-du-lac", 0.40)
                position(TrackPoint(lat = away.lat + 0.004, lon = away.lon + 0.004, ele = away.ele)); pilot.settle(9_000)
                shootAndDescribe("outing-alert")
            }
        },
        "recording" to {
            position(pointOf("tour-du-lac", 0.35))
            open(zoom = 14.0) { copy(mapFollowPosition = true) }
            pilot.tap(text(R.string.recording_action_record))
            ride("tour-du-lac", 0.35, 22, step = 2)
            pilot.tap(text(R.string.recording_action_pause)); shootAndDescribe("recording-bubble")
            pilot.tap(text(R.string.recording_action_finish)); pilot.settle(1_500)
            // Le nom propose attend deux adresses, et le service met parfois une quinzaine de secondes pour chacune.
            repeat(60) { if ("_20" !in pilot.describe()) pilot.settle(1_000) }
            shootAndDescribe("recording-finish")
            pilot.tap("#recording_discard"); pilot.tap("#recording_discard_confirm"); pilot.settle(1_000)
        },
        "layers" to {
            openLayers()
            pilot.shot("layers", "#layer_header_relief", "#layer_header_add", "#layer_header_view_toggle", "#layer_header_close")
            pilot.tap("#layer_header_add"); pilot.settle(12_000)
            pilot.shot("layers-online")
            pilot.tap("#layer_scope_country"); pilot.settle(3_000); shootAndDescribe("layers-country")
            pilot.tap("#layer_tab_offline"); pilot.settle(1_500); shootAndDescribe("layers-offline")
            pilot.tap("#layer_tab_composites"); pilot.settle(1_500); shootAndDescribe("layers-hybrid")
        },
        "layers-new" to {
            openLayers(add = true)
            pilot.tap("#layer_action_add_online"); pilot.settle(1_000); shootAndDescribe("layers-new-online"); pilot.back()
            pilot.tap("#layer_tab_composites"); pilot.settle(1_000)
            pilot.tap("#layer_action_create"); pilot.settle(1_000); shootAndDescribe("layers-new-hybrid")
        },
        "layers-details" to {
            openLayers(add = true)
            // Le nom ouvre les details, l'image ajoute ou retire la carte.
            pilot.tap("#layer_title_provider:osm"); pilot.await("#layer_details"); pilot.settle(3_000); shootAndDescribe("layers-details")
        },
        "relief" to {
            openLayers()
            pilot.tap("#layer_header_relief"); pilot.settle(1_000)
            pilot.tap("#layer_header_close"); pilot.settle(5_000); pilot.shot("map-relief")
        },
        "offline-area" to {
            openLayers(add = true)
            pilot.tap("#layer_tab_offline"); pilot.settle(1_000)
            pilot.tap("#layer_action_download"); pilot.settle(1_500); shootAndDescribe("offline-area")
            // Sans la ligne des points d'interet, reservee au premium : la carte de l'ecran suivant garde sa hauteur.
            app.setPremium(false)
            pilot.tap(text(R.string.action_next)); pilot.settle(2_000)
            pilot.typeInto(0, "Duingt"); pilot.settle(2_000); awaitText(estimatedSize); shootAndDescribe("offline-config")
        },
        "offline-track" to {
            openTrackMenu("tour-du-lac", premium = false)
            pilot.tap(text(R.string.action_download_map)); pilot.settle(5_000); awaitText(estimatedSize); shootAndDescribe("offline-track")
        },
        "search" to {
            // Sans les boutons qui repoussent le champ sous le clavier.
            open { copy(poiEnabled = false, trackMeasureEnabled = false, trackEditEnabled = false) }
            pilot.tap(text(R.string.content_desc_geocode_search)); pilot.settle(800)
            pilot.typeInto(0, "Talloires"); pilot.settle(2_000); awaitText(Regex("74290")); pilot.settle(1_000)
            shootAndDescribe("places-search")
            pilot.tapStarting("Talloires"); pilot.settle(3_500); shootAndDescribe("places-result")
        },
        "longpress" to {
            open(45.84, 6.215, 12.5)
            pilot.longPressAt(centerX, centerY); pilot.settle(5_000); shootAndDescribe("places-longpress")
        },
        "poi" to {
            open(45.8985, 6.129, 14.5, premium = true)
            pilot.tap(text(R.string.poi_layer_title)); pilot.settle(1_000); shootAndDescribe("poi-filter")
        },
        "premium" to {
            // Sans premium, l'offre s'ouvre par les reglages : le bouton n'est pas sur la carte.
            openSettings()
            pilot.tap(text(R.string.settings_sw_poi)); pilot.settle(1_000); shootAndDescribe("premium-offer")
        },
        "account" to {
            open(premium = false)
            pilot.tap(text(R.string.action_menu)); pilot.tap("#drawer_account"); pilot.settle(2_000); shootAndDescribe("account-sign-in")
        },
        "profile" to {
            openSettings(premium = true)
            signInDemo()
            pilot.tap(text(R.string.settings_tab_profile)); pilot.settle(2_000)
            signInDemo(); pilot.settle(400); shootAndDescribe("account-profile")
            app.setPremium(false); signInDemo(); pilot.settle(800); shootAndDescribe("account-profile-free")
        },
        "publish" to {
            openTrackMenu("tour-du-lac", premium = true)
            signInDemo()
            pilot.tap("#menu_publish"); pilot.settle(1_500); shootAndDescribe("account-publish")
        },
        // Les donnees d'itineraire hors ligne, puis la fenetre de la sauvegarde.
        "planner-offline" to {
            openSettings()
            pilot.tap("#accordion_chevron_${text(R.string.settings_sw_planner)}"); pilot.settle(800)
            pilot.tap(text(R.string.routing_zones_add)); pilot.settle(4_000); shootAndDescribe("planner-offline")
        },
        "backup" to {
            openSettings()
            pilot.tap(text(R.string.settings_tab_general)); pilot.settle(800)
            pilot.scrollTo(text(R.string.settings_section_backup), "#settings_list")
            pilot.tap(text(R.string.settings_section_backup)); pilot.settle(800)
            pilot.scrollTo(text(R.string.settings_backup_create), "#settings_list")
            // Sans toucher Enregistrer : il ouvre les dossiers du telephone.
            shootAndDescribe("backup-content")
        },
        // Les filtres sont poses d'avance : la couche ne masque que ce que l'aide ne montre pas.
        "poi-map" to {
            val shown = setOf(PoiCategory.WATER, PoiCategory.TOILETS, PoiCategory.RESTAURANTS, PoiCategory.BIKE_SHOPS, PoiCategory.PICNIC)
            val center = TrackPoint(lat = 45.8985, lon = 6.129)
            open(center.lat, center.lon, 15.0, premium = true) {
                copy(poiHiddenCategories = PoiFilters(PoiCategory.entries.toSet() - shown).hiddenCsv(),
                    // Une instance designee : la cascade des secours peut depasser la minute.
                    poiOsmUrl = "https://overpass.private.coffee/api/interpreter")
            }
            // Le milieu de l'ecran seul : un lieu du bord serait sous un bouton de la carte.
            fun centralRestaurants() = runBlocking {
                AppDatabase.get(app).pois().inBounds(center.lat + 0.0015, center.lon - 0.0015, center.lat - 0.0015, center.lon + 0.0015)
            }.filter { it.categoryKey == PoiCategory.RESTAURANTS.key }
            repeat(60) { if (centralRestaurants().isEmpty()) pilot.settle(1_500) }
            pilot.settle(4_000); shootAndDescribe("poi-map")
            val restaurant = centralRestaurants().minBy { abs(it.lat - center.lat) + abs(it.lon - center.lon) }
            tapOnPlace(TrackPoint(lat = restaurant.lat, lon = restaurant.lon), center, 15.0); pilot.settle(3_000)
            shootAndDescribe("poi-bubble")
        },
        "settings" to {
            openSettings()
            pilot.shot("settings-map")
            pilot.tap(text(R.string.settings_tab_general)); pilot.shot("settings-system")
        },
        // Les deux listes de chiffres du profil, ouvertes l'une sous l'autre en bas de l'onglet Carte.
        "settings-profile" to {
            openSettings { copy(expertMode = true) }
            listOf(R.string.settings_section_title_line_info, R.string.settings_label_current_point).forEach { section ->
                pilot.scrollTo(text(section), "#settings_list")
                pilot.tap(text(section)); pilot.settle(1_000)
            }
            bringToTop(text(R.string.settings_group_elevation_profile))
            shootAndDescribe("settings-profile")
        },
        "settings-dashboard" to {
            openSettings()
            val dashboard = text(R.string.settings_sw_track_follow)
            pilot.scrollTo("#accordion_chevron_$dashboard", "#settings_list")
            pilot.tap("#accordion_chevron_$dashboard"); pilot.settle(1_000)
            bringToTop("#accordion_chevron_$dashboard")
            shootAndDescribe("settings-dashboard")
        },
        "settings-expert" to {
            openSettings { copy(expertMode = true) }
            shootAndDescribe("settings-expert-map")
            pilot.tap(text(R.string.settings_tab_general)); shootAndDescribe("settings-expert-system")
        },
    )

    private fun describe(name: String) = File(output, "describe-$name.txt").writeText(pilot.describe())

    private companion object {
        val TrackNames = listOf("tour-du-lac", "col-de-la-forclaz", "semnoz")
    }
}
