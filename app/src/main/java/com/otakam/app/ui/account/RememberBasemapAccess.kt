package com.otakam.app.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.otakam.app.OtakamApp
import com.otakam.app.basemap.BasemapAccess

/** Le droit au fond Otakam de l'application, ou null hors de l'application (tests d'ecran isoles). */
@Composable
fun rememberBasemapAccess(): BasemapAccess? {
    val context = LocalContext.current
    return remember(context) { (context.applicationContext as? OtakamApp)?.basemapAccess }
}
