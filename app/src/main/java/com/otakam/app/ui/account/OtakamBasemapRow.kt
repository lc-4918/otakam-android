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
import com.otakam.app.basemap.BasemapRight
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

/** Ce que dit la ligne du fond Otakam : compte premium, essai en cours, essai a prendre, ou reserve. */
@Composable
internal fun otakamStatusText(state: BasemapAccessState, nowMs: Long): String {
    fun date(ms: Long) = DateFormat.getDateInstance(DateFormat.LONG).format(Date(ms))
    val until = state.untilMs
    return when {
        !state.entitledAt(nowMs) ->
            stringResource(if (state.trialAvailable) R.string.otakam_status_trial_available else R.string.otakam_status_reserved)
        state.right == BasemapRight.TRIAL && until != null -> stringResource(R.string.otakam_status_trial_until, date(until))
        until != null -> stringResource(R.string.otakam_status_premium_until, date(until))
        else -> stringResource(R.string.otakam_status_premium)
    }
}

/** La ligne du fond Otakam dans l'onglet Profil. */
@Composable
fun ColumnScopeMarker.OtakamBasemapRow(access: BasemapAccess) {
    val state by access.state.collectAsState()
    SetRow(stringResource(R.string.profile_basemap), sub = otakamStatusText(state, System.currentTimeMillis()))
}
