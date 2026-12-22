package com.otakam.app.ui.nav

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.otakam.app.ui.components.MapLibreSurface
import com.otakam.app.ui.components.MapSurface
import com.otakam.app.ui.routes.MainScreen
import com.otakam.app.routing.offline.ZoneUpdateNotice
import com.otakam.app.ui.settings.SETTINGS_TAB_PROFILE
import com.otakam.app.ui.settings.SETTINGS_TAB_ZONES
import com.otakam.app.ui.settings.SettingsScreen
import com.otakam.app.ui.tour.GuidedTourDialogs
import com.otakam.app.ui.tour.GuidedTourOverlay
import com.otakam.app.ui.tour.GuidedTourState
import com.otakam.app.ui.tour.LocalGuidedTour
import com.otakam.app.update.ReleaseInfo
import com.otakam.app.update.UpdateCheck
import com.otakam.app.update.UpdateFlow
import com.otakam.app.update.UpdateManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * Les réglages s'affichent en superposition (Box), sans détruire MainScreen ni la carte.
 * Évite la réinitialisation de la MapView (zoom/flicker) et les transitions de NavHost.
 */
@Composable
fun AppRoot(
    autoCheckUpdates: Boolean,
    // La carte, en parametre pour les tests (cf. MainScreen).
    map: MapSurface = MapLibreSurface,
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    // La notification "zone a mettre a jour" touchee : les reglages s'ouvrent sur l'onglet Carte, sous le calcul d'itineraire,
    // ou sont les zones (cf. ZoneUpdateCheck).
    var requestedSettingsTab by rememberSaveable { mutableStateOf<Int?>(null) }
    val openZonesPending by ZoneUpdateNotice.openZonesPending.collectAsState()
    LaunchedEffect(openZonesPending) {
        if (openZonesPending && ZoneUpdateNotice.consumeOpenZones()) {
            requestedSettingsTab = SETTINGS_TAB_ZONES
            showSettings = true
        }
    }
    val tour: GuidedTourState = viewModel()
    CompositionLocalProvider(LocalGuidedTour provides tour) { androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        MainScreen(
            onSettings = { showSettings = true },
            onProfile = { requestedSettingsTab = SETTINGS_TAB_PROFILE; showSettings = true },
            settingsOpen = showSettings,
            map = map,
        )
        if (showSettings) {
            BackHandler { showSettings = false }
            SettingsScreen(
                onBack = { showSettings = false },
                requestedTab = requestedSettingsTab,
                onRequestedTabShown = { requestedSettingsTab = null },
                onGuidedTours = { tour.listOpen = true },
            )
        }
        // Declaree apres l'ecran et les reglages : elle les recouvre, et son retour passe avant les leurs.
        GuidedTourOverlay(tour)
    } }
    // Une visite se joue sur la carte : les reglages, d'ou l'on vient, se referment.
    GuidedTourDialogs(tour, onStart = { showSettings = false })

    // Verification au demarrage, une seule fois par lancement : la cle du remember ne depend de rien, donc
    // ni un aller-retour dans les reglages ni une rotation ne la relancent. Silencieuse par nature : ni
    // erreur reseau ni "aucune mise a jour" ne sont montrees ici, contrairement au bouton des reglages.
    var pending by remember { mutableStateOf<ReleaseInfo?>(null) }
    var done by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autoCheckUpdates) {
        if (!autoCheckUpdates || done || !UpdateManager.isSupported) return@LaunchedEffect
        done = true
        (UpdateManager.check() as? UpdateCheck.Available)?.let { pending = it.release }
    }
    UpdateFlow(release = pending, onDone = { pending = null })
}
