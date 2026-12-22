package com.otakam.app.ui.tour

import androidx.annotation.StringRes
import com.otakam.app.R

/** Les groupes de la liste des visites : l'essentiel d'abord (choix de Luc, 2026-12-22), puis le detail. */
enum class TourGroup(@StringRes val label: Int) {
    ESSENTIAL(R.string.tour_group_essential),
    TRACKS(R.string.tour_group_tracks),
    MAPS(R.string.tour_group_maps),
}

/**
 * Les visites guidees.
 *
 * [needsDemoTrack] : la visite montre la trace d'exemple, rangee dans la bibliotheque le temps qu'elle dure (cf.
 * DemoTrackStore).
 *
 * [group] nul : hors de la liste. C'est la mini-visite qui suit l'accueil du premier lancement, sans fenetre de fin,
 * et qui n'est jamais proposee ni cochee.
 *
 * L'ordre est celui de la liste, groupe par groupe ; c'est aussi celui des visites proposees a la suite.
 */
enum class GuidedTour(
    val group: TourGroup?,
    @StringRes val title: Int,
    @StringRes val summary: Int,
    @StringRes val endTitle: Int,
    val steps: List<TourStep>,
    val needsDemoTrack: Boolean = false,
) {
    /** La seule visite dont les gestes comptent : les parametres qu'on y change le restent (demande de Luc, 2026-12-22). */
    PERSONALIZE(TourGroup.ESSENTIAL, R.string.tour_perso_title, R.string.tour_perso_summary, R.string.tour_perso_end, PersonalizeTourSteps),
    BASEMAP(TourGroup.ESSENTIAL, R.string.tour_basemap_title, R.string.tour_basemap_summary, R.string.tour_basemap_end, BasemapTourSteps),
    LIBRARY(TourGroup.ESSENTIAL, R.string.tour_library_title, R.string.tour_library_summary, R.string.tour_library_end, LibraryTourSteps,
        needsDemoTrack = true),
    ROUTE_PLANNER(TourGroup.ESSENTIAL, R.string.tour_planner_title, R.string.tour_planner_summary, R.string.tour_planner_end, RoutePlannerTourSteps),
    RECORDING(TourGroup.ESSENTIAL, R.string.tour_record_title, R.string.tour_record_summary, R.string.tour_record_end, RecordingTourSteps,
        needsDemoTrack = true),
    FOLLOW_TRACK(TourGroup.ESSENTIAL, R.string.tour_follow_title, R.string.tour_follow_summary, R.string.tour_follow_end, FollowTrackTourSteps,
        needsDemoTrack = true),
    TRACK(TourGroup.TRACKS, R.string.tour_track_title, R.string.tour_track_summary, R.string.tour_track_end, TrackTourSteps,
        needsDemoTrack = true),
    WAYPOINT(TourGroup.TRACKS, R.string.tour_waypoint_title, R.string.tour_waypoint_summary, R.string.tour_waypoint_end, WaypointTourSteps,
        needsDemoTrack = true),
    HYBRID_MAP(TourGroup.MAPS, R.string.tour_hybrid_title, R.string.tour_hybrid_summary, R.string.tour_hybrid_end, HybridMapTourSteps),
    DOWNLOAD_AREA(TourGroup.MAPS, R.string.tour_area_title, R.string.tour_area_summary, R.string.tour_area_end, DownloadAreaTourSteps),
    DOWNLOAD_ALONG_TRACK(TourGroup.MAPS, R.string.tour_along_title, R.string.tour_along_summary, R.string.tour_along_end, DownloadAlongTrackTourSteps,
        needsDemoTrack = true),

    /** Ou retrouver les visites : le menu, les reglages, puis leur logo (demande de Luc, 2026-12-22). */
    FIND_TOURS(null, R.string.tours_title, R.string.tour_end_text, R.string.tours_title, FindToursSteps);

    /** La visite deplace la carte ou y montre un exemple. La mini-visite, non : elle commence sans attendre la carte. */
    val usesMap: Boolean get() = this != FIND_TOURS

    companion object {
        /** Les visites de la liste, celles que l'on choisit. */
        val listed: List<GuidedTour> = entries.filter { it.group != null }
    }
}

/** Ce qu'une visite peut montrer du doigt : l'element qui porte [tourTarget] avec cette valeur. */
enum class TourTarget {
    PLANNER_BUTTON, PLANNER_DISCIPLINE, PLANNER_STEPS, PLANNER_ADD_STEP, PLANNER_SAVE,
    LIBRARY_IMPORT, LIBRARY_SEARCH, LIBRARY_RESULTS, LIBRARY_TRACK, LIBRARY_TRACK_MENU, LIBRARY_SETTINGS, TRACK_MENU, TRACK_MENU_DOWNLOAD,
    MAP_TRACK, PROFILE_CHART, PROFILE_VIEWS,
    MAP_WAYPOINT, WAYPOINT_BUBBLE, WAYPOINT_EDIT, WAYPOINT_ADD_FIELD,
    LAYERS_BUTTON, LAYERS_FIRST_MAP, LAYERS_ADD, LAYERS_TABS, HYBRID_CREATE, HYBRID_FOREGROUND, HYBRID_BACKGROUND,
    OFFLINE_DOWNLOAD, AREA_FRAME, DOWNLOAD_WIDTH, DOWNLOAD_START,
    DASHBOARD_BUTTON, DASHBOARD, DASHBOARD_TRACK, DASHBOARD_TRACK_DETAILS,
    RECORD_BUTTON, RECORDING_MENU, RECORDING_FINISH,
    MAP_LEFT_BUTTONS, MAP_BOTTOM_BUTTONS, SETTINGS_MAP_BUTTONS, SETTINGS_ACCESS, SETTINGS_SCREEN_ON, SETTINGS_STATUS_BAR, SETTINGS_TRACK_STATS,
    MENU_BUTTON, SETTINGS_LOGO, SETTINGS_LOGO_MENU, SETTINGS_LOGO_MENU_TOURS;

    /** Un bouton rond de la carte : le trou du voile l'est aussi. */
    val round: Boolean get() = this == PLANNER_BUTTON || this == LAYERS_BUTTON || this == DASHBOARD_BUTTON || this == MAP_WAYPOINT ||
        this == MENU_BUTTON || this == SETTINGS_LOGO || this == RECORD_BUTTON
}

/**
 * Une etape d'une visite.
 *
 * @param target l'element montre ; null si l'etape n'en montre aucun, sa bulle est alors au milieu.
 * @param hint le geste a faire, en une ligne.
 * @param showsGesture faux : [hint] n'est pas un geste mais une precision, sans la main devant.
 * @param intercepted le toucher va a la visite et non a l'element montre : ouvrir le clavier, demander le
 *   reseau ou enregistrer pour de bon n'aurait pas sa place dans un exemple.
 * @param scene ce que l'ecran montre a cette etape (cf. [SceneTourScript]).
 * @param result ce qu'il montre une fois le geste fait ; null si le geste mene droit a l'etape suivante.
 * @param resultTarget l'element montre avec [result], a la place de [target].
 * @param menuEntry l'entree du menu ouvert qui fait le geste : elle se colore, et les autres ne font rien.
 * @param offersExit l'etape demande s'il faut continuer : personnaliser, ou s'arreter la et revenir a la carte.
 */
class TourStep(
    val target: TourTarget?,
    @StringRes val title: Int,
    @StringRes val text: Int,
    @StringRes val hint: Int?,
    val showsGesture: Boolean = true,
    val intercepted: Boolean = false,
    val scene: TourScene = TourScene.MAP,
    val result: TourScene? = null,
    val resultTarget: TourTarget? = null,
    val menuEntry: TourTarget? = null,
    val offersExit: Boolean = false,
)
