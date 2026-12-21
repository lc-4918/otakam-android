package com.otakam.app.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.otakam.app.OtakamApp
import com.otakam.app.R
import com.otakam.app.basemap.BasemapAccess
import com.otakam.app.basemap.BasemapAccessState
import com.otakam.app.map.offline.OfflineQuota
import com.otakam.app.map.offline.TileMath
import com.otakam.app.ui.settings.ColumnScopeMarker
import com.otakam.app.ui.settings.SetRow
import java.text.DateFormat
import java.util.Date

/** Le droit au fond Otakam de l'application, ou null hors de l'application (tests d'ecran isoles). */
@Composable
fun rememberBasemapAccess(): BasemapAccess? {
    val context = LocalContext.current
    return remember(context) { (context.applicationContext as? OtakamApp)?.basemapAccess }
}

/**
 * Ce que dit la ligne des cartes hors ligne : le fond Otakam est gratuit pour tous, un compte premium leve la
 * limite de taille des cartes telechargees (cf. OfflineQuota).
 */
@Composable
internal fun otakamStatusText(state: BasemapAccessState, nowMs: Long): String {
    val until = state.untilMs
    return when {
        !state.premiumAt(nowMs) -> stringResource(R.string.otakam_status_free, TileMath.formatSizeRound(OfflineQuota.FREE_LIMIT_BYTES))
        until != null -> stringResource(R.string.otakam_status_premium_until,
            DateFormat.getDateInstance(DateFormat.LONG).format(Date(until)))
        else -> stringResource(R.string.otakam_status_premium)
    }
}

/** La ligne des cartes hors ligne dans l'onglet Profil. */
@Composable
fun ColumnScopeMarker.OtakamBasemapRow(access: BasemapAccess) {
    val state by access.state.collectAsState()
    SetRow(stringResource(R.string.profile_basemap), sub = otakamStatusText(state, System.currentTimeMillis()))
}
