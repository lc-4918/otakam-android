package com.tunturo.app.ui.poi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.tunturo.app.poi.PhotoIndex
import com.tunturo.app.ui.components.MapController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * La couche Photos : tout l'index pose d'un coup, la carte choisissant d'elle-meme ce qu'elle montre a
 * chaque zoom (cf. MapController.setPhotoMarkers). Ni couloir des traces, ni requete.
 *
 * @param styleTick compteur de styles prets : un fond de carte recharge emporte les marqueurs avec lui.
 */
@Composable
fun PhotoEffects(state: PoiState, controller: MapController, styleTick: Int) {
    val context = LocalContext.current
    LaunchedEffect(state.photosVisible) {
        if (!state.photosVisible || state.photos.isNotEmpty()) return@LaunchedEffect
        state.photos = withContext(Dispatchers.IO) {
            context.assets.open(PhotoIndex.ASSET).bufferedReader().useLines { PhotoIndex.parse(it) }
        }
    }
    LaunchedEffect(state.photos, state.showingPhotos, styleTick) {
        controller.setPhotoMarkers(if (state.showingPhotos) state.photos else emptyList())
    }
}
