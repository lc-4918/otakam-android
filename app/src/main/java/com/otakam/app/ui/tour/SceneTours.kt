package com.otakam.app.ui.tour

import com.otakam.app.R

/*
 * Les etapes des visites faites de scenes (cf. SceneTourScript). Le calcul d'itineraire a les siennes, dans
 * RoutePlannerTour : il se joue sur un planificateur d'exemple.
 */

val LibraryTourSteps = listOf(
    TourStep(TourTarget.LIBRARY_IMPORT, R.string.tour_library_import_title, R.string.tour_library_import_text,
        R.string.tour_library_import_hint, showsGesture = false, intercepted = true, scene = TourScene.LIBRARY),
    TourStep(TourTarget.LIBRARY_SEARCH, R.string.tour_library_search_title, R.string.tour_library_search_text,
        R.string.tour_library_search_hint, intercepted = true, scene = TourScene.LIBRARY,
        result = TourScene.LIBRARY_SEARCH, resultTarget = TourTarget.LIBRARY_RESULTS),
    TourStep(TourTarget.LIBRARY_TRACK_MENU, R.string.tour_library_menu_title, R.string.tour_library_menu_text,
        R.string.tour_library_menu_hint, intercepted = true, scene = TourScene.LIBRARY,
        result = TourScene.LIBRARY_MENU, resultTarget = TourTarget.TRACK_MENU),
    TourStep(TourTarget.LIBRARY_SETTINGS, R.string.tour_library_settings_title, R.string.tour_library_settings_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.LIBRARY),
)

val TrackTourSteps = listOf(
    TourStep(TourTarget.MAP_TRACK, R.string.tour_track_touch_title, R.string.tour_track_touch_text,
        R.string.tour_track_touch_hint, intercepted = true, scene = TourScene.TRACK),
    TourStep(TourTarget.PROFILE_CHART, R.string.tour_track_profile_title, R.string.tour_track_profile_text,
        R.string.tour_track_profile_hint, scene = TourScene.TRACK_PROFILE),
    TourStep(TourTarget.PROFILE_VIEWS, R.string.tour_track_details_title, R.string.tour_track_details_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.TRACK_PROFILE),
)

val WaypointTourSteps = listOf(
    TourStep(TourTarget.MAP_WAYPOINT, R.string.tour_waypoint_touch_title, R.string.tour_waypoint_touch_text,
        R.string.tour_waypoint_touch_hint, intercepted = true, scene = TourScene.WAYPOINT),
    TourStep(TourTarget.WAYPOINT_BUBBLE, R.string.tour_waypoint_bubble_title, R.string.tour_waypoint_bubble_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.WAYPOINT_BUBBLE),
    TourStep(TourTarget.WAYPOINT_EDIT, R.string.tour_waypoint_edit_title, R.string.tour_waypoint_edit_text,
        R.string.tour_waypoint_edit_hint, intercepted = true, scene = TourScene.WAYPOINT_BUBBLE,
        result = TourScene.WAYPOINT_EDITOR, resultTarget = TourTarget.WAYPOINT_ADD_FIELD),
)

val BasemapTourSteps = listOf(
    TourStep(TourTarget.LAYERS_BUTTON, R.string.tour_basemap_open_title, R.string.tour_basemap_open_text,
        R.string.tour_basemap_open_hint, intercepted = true, scene = TourScene.MAP),
    TourStep(TourTarget.LAYERS_FIRST_MAP, R.string.tour_basemap_choose_title, R.string.tour_basemap_choose_text,
        R.string.tour_basemap_choose_hint, showsGesture = false, intercepted = true, scene = TourScene.LAYERS),
    TourStep(TourTarget.LAYERS_ADD, R.string.tour_basemap_add_title, R.string.tour_basemap_add_text,
        R.string.tour_touch_plus_hint, intercepted = true, scene = TourScene.LAYERS,
        result = TourScene.LAYERS_ONLINE, resultTarget = TourTarget.LAYERS_TABS),
)

val HybridMapTourSteps = listOf(
    TourStep(TourTarget.HYBRID_CREATE, R.string.tour_hybrid_create_title, R.string.tour_hybrid_create_text,
        R.string.tour_touch_plus_hint, intercepted = true, scene = TourScene.LAYERS_HYBRID),
    TourStep(TourTarget.HYBRID_FOREGROUND, R.string.tour_hybrid_top_title, R.string.tour_hybrid_top_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.HYBRID_EDITOR),
    TourStep(TourTarget.HYBRID_BACKGROUND, R.string.tour_hybrid_bottom_title, R.string.tour_hybrid_bottom_text,
        R.string.tour_hybrid_bottom_hint, showsGesture = false, intercepted = true, scene = TourScene.HYBRID_EDITOR),
    TourStep(TourTarget.LAYERS_FIRST_MAP, R.string.tour_hybrid_find_title, R.string.tour_hybrid_find_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.LAYERS_WITH_HYBRID),
)

val DownloadAreaTourSteps = listOf(
    TourStep(TourTarget.OFFLINE_DOWNLOAD, R.string.tour_area_open_title, R.string.tour_area_open_text,
        R.string.tour_touch_plus_hint, intercepted = true, scene = TourScene.LAYERS_OFFLINE),
    TourStep(TourTarget.AREA_FRAME, R.string.tour_area_frame_title, R.string.tour_area_frame_text,
        R.string.tour_area_frame_hint, scene = TourScene.AREA_FRAME),
    TourStep(TourTarget.DOWNLOAD_START, R.string.tour_area_start_title, R.string.tour_area_start_text,
        R.string.tour_area_start_hint, intercepted = true, scene = TourScene.AREA_DOWNLOAD),
    TourStep(TourTarget.LAYERS_FIRST_MAP, R.string.tour_area_find_title, R.string.tour_area_find_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.LAYERS_WITH_AREA),
)

val DownloadAlongTrackTourSteps = listOf(
    TourStep(TourTarget.TRACK_MENU, R.string.tour_along_menu_title, R.string.tour_along_menu_text,
        R.string.tour_along_menu_hint, intercepted = true, scene = TourScene.LIBRARY_MENU,
        menuEntry = TourTarget.TRACK_MENU_DOWNLOAD),
    TourStep(TourTarget.DOWNLOAD_WIDTH, R.string.tour_along_width_title, R.string.tour_along_width_text,
        R.string.tour_along_width_hint, showsGesture = false, intercepted = true, scene = TourScene.TRACK_DOWNLOAD),
    TourStep(TourTarget.DOWNLOAD_START, R.string.tour_along_start_title, R.string.tour_along_start_text,
        R.string.tour_along_start_hint, showsGesture = false, intercepted = true, scene = TourScene.TRACK_DOWNLOAD),
)

val FollowTrackTourSteps = listOf(
    TourStep(TourTarget.DASHBOARD_BUTTON, R.string.tour_follow_open_title, R.string.tour_follow_open_text,
        R.string.tour_follow_open_hint, intercepted = true, scene = TourScene.MAP),
    TourStep(TourTarget.DASHBOARD, R.string.tour_follow_dashboard_title, R.string.tour_follow_dashboard_text,
        R.string.tour_follow_dashboard_hint, scene = TourScene.DASHBOARD),
    TourStep(TourTarget.DASHBOARD_TRACK, R.string.tour_follow_near_title, R.string.tour_follow_near_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.DASHBOARD),
    TourStep(TourTarget.DASHBOARD_TRACK_DETAILS, R.string.tour_follow_track_title, R.string.tour_follow_track_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.DASHBOARD),
)

val RecordingTourSteps = listOf(
    TourStep(TourTarget.RECORD_BUTTON, R.string.tour_record_start_title, R.string.tour_record_start_text,
        R.string.tour_basemap_open_hint, intercepted = true, scene = TourScene.RECORDING_READY),
    TourStep(TourTarget.RECORD_BUTTON, R.string.tour_record_pause_title, R.string.tour_record_pause_text,
        R.string.tour_record_pause_hint, intercepted = true, scene = TourScene.RECORDING,
        result = TourScene.RECORDING_MENU, resultTarget = TourTarget.RECORDING_MENU),
    TourStep(TourTarget.RECORDING_FINISH, R.string.tour_record_finish_title, R.string.tour_record_finish_text,
        R.string.tour_planner_save_hint, showsGesture = false, intercepted = true, scene = TourScene.RECORDING_FINISH),
    TourStep(TourTarget.LIBRARY_TRACK, R.string.tour_record_find_title, R.string.tour_record_find_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.LIBRARY),
)

/** Les boutons de la carte, puis de vrais reglages : la, les touchers passent et les changements sont gardes. */
val PersonalizeTourSteps = listOf(
    TourStep(TourTarget.MAP_LEFT_BUTTONS, R.string.tour_perso_left_title, R.string.tour_perso_left_text,
        R.string.tour_perso_left_hint, showsGesture = false, intercepted = true, scene = TourScene.MAP),
    TourStep(TourTarget.LAYERS_BUTTON, R.string.tour_perso_layers_title, R.string.tour_perso_layers_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.MAP),
    TourStep(TourTarget.MAP_BOTTOM_BUTTONS, R.string.tour_perso_bottom_title, R.string.tour_perso_bottom_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.MAP),
    // Voir les boutons peut suffire : on demande avant d'entrer dans les parametres (demande de Luc, 2026-12-22).
    TourStep(target = null, R.string.tour_perso_ask_title, R.string.tour_perso_ask_text,
        hint = null, showsGesture = false, intercepted = true, scene = TourScene.MAP, offersExit = true),
    TourStep(TourTarget.SETTINGS_MAP_BUTTONS, R.string.tour_perso_choose_title, R.string.tour_perso_choose_text,
        R.string.tour_perso_choose_hint, scene = TourScene.SETTINGS),
    TourStep(TourTarget.SETTINGS_ACCESS, R.string.tour_perso_access_title, R.string.tour_perso_access_text,
        R.string.tour_perso_access_hint, scene = TourScene.SETTINGS_SYSTEM),
    TourStep(TourTarget.SETTINGS_SCREEN_ON, R.string.settings_sw_keep_screen_on, R.string.tour_perso_screen_text,
        R.string.tour_perso_switch_hint, scene = TourScene.SETTINGS_SYSTEM),
    TourStep(TourTarget.SETTINGS_STATUS_BAR, R.string.tour_perso_status_title, R.string.tour_perso_status_text,
        R.string.tour_perso_switch_hint, scene = TourScene.SETTINGS_SYSTEM),
    TourStep(TourTarget.SETTINGS_TRACK_STATS, R.string.settings_section_drawer_track_stats, R.string.tour_perso_stats_text,
        R.string.tour_perso_stats_hint, scene = TourScene.SETTINGS_SYSTEM),
)

/** La mini-visite qui suit "Aller a la carte", dans l'accueil du premier lancement. */
val FindToursSteps = listOf(
    TourStep(TourTarget.MENU_BUTTON, R.string.tour_find_menu_title, R.string.tour_find_menu_text,
        R.string.tour_basemap_open_hint, intercepted = true, scene = TourScene.MAP),
    TourStep(TourTarget.LIBRARY_SETTINGS, R.string.tour_library_settings_title, R.string.tour_find_settings_text,
        R.string.tour_basemap_open_hint, intercepted = true, scene = TourScene.LIBRARY),
    TourStep(TourTarget.SETTINGS_LOGO, R.string.tour_find_logo_title, R.string.tour_find_logo_text,
        R.string.tour_find_logo_hint, intercepted = true, scene = TourScene.SETTINGS,
        result = TourScene.SETTINGS_LOGO_MENU, resultTarget = TourTarget.SETTINGS_LOGO_MENU,
        menuEntry = TourTarget.SETTINGS_LOGO_MENU_TOURS),
)
