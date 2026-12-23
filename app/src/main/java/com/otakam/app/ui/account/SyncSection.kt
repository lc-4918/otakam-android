package com.otakam.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.otakam.app.OtakamApp
import com.otakam.app.R
import com.otakam.app.data.sync.SyncCoordinator
import com.otakam.app.data.sync.SyncEngine
import com.otakam.app.data.sync.SyncState
import com.otakam.app.ui.premium.LocalPremiumGate
import com.otakam.app.ui.premium.PremiumFeature
import com.otakam.app.ui.settings.ColumnScopeMarker
import com.otakam.app.ui.settings.RowDivider
import com.otakam.app.ui.settings.SetRow
import com.otakam.app.ui.settings.SettingsSwitch
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** La synchronisation de l'application, ou null si l'application en cours n'en a pas (tests d'ecran isoles). */
@Composable
fun rememberSyncCoordinator(): SyncCoordinator? {
    val context = LocalContext.current
    return remember(context) { (context.applicationContext as? OtakamApp)?.syncCoordinator }
}

/** Le message d'une erreur de synchronisation (cf. SyncStore.lastError). */
internal fun syncErrorText(code: String): Int? = when (code) {
    SyncEngine.ERROR_OFFLINE -> R.string.sync_error_offline
    "too_many_routes" -> R.string.sync_error_daily_limit
    "too_many_folders" -> R.string.sync_error_folders
    "photo_quota_exceeded" -> R.string.sync_error_photo_quota
    "http_426" -> R.string.account_error_update
    else -> null
}

/** Ce que dit la ligne d'etat : le droit, et sa fin s'il en a une. */
@Composable
private fun entitlementText(state: SyncState): String = when (state.entitled) {
    true -> state.until?.let {
        stringResource(R.string.sync_active_until, DateFormat.getDateInstance(DateFormat.LONG).format(Date(it)))
    } ?: stringResource(R.string.sync_active)
    false -> stringResource(R.string.sync_inactive)
    null -> stringResource(R.string.sync_unknown)
}

/**
 * Les lignes de la synchronisation dans l'onglet Profil : le droit, le dernier passage avec son bouton
 * "Synchroniser", et le reglage Wi-Fi. Rien a acheter ici tant que l'abonnement n'existe pas dans l'application.
 */
@Composable
fun ColumnScopeMarker.SyncRows(coordinator: SyncCoordinator) {
    val scope = rememberCoroutineScope()
    val state by coordinator.state.collectAsState()
    val gate = LocalPremiumGate.current
    // Refusee par le serveur faute d'abonnement : un appui presente l'offre premium, et un passage se lance
    // si le premium est deja la (abonnement pris depuis le dernier refus).
    SetRow(
        stringResource(R.string.profile_sync), sub = entitlementText(state),
        onClick = if (state.entitled == false) ({ gate.require(PremiumFeature.SYNC) { scope.launch { coordinator.runNow() } } }) else null,
    )
    if (state.entitled == false) return
    RowDivider()
    val last = state.lastSuccessAt?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) }
        ?: stringResource(R.string.sync_never)
    val error = state.lastError?.let { code -> syncErrorText(code)?.let { stringResource(it) } ?: stringResource(R.string.sync_error_other, code) }
    SetRow(stringResource(R.string.sync_last), sub = if (error != null) "$last\n$error" else last) {
        SyncNowButton(state.running) { scope.launch { coordinator.runNow() } }
    }
    RowDivider()
    SetRow(stringResource(R.string.sync_wifi_only), info = stringResource(R.string.sync_wifi_only_info),
        onClick = { coordinator.setWifiOnly(!state.wifiOnly) }) {
        SettingsSwitch(state.wifiOnly) { coordinator.setWifiOnly(it) }
    }
}

/** Un passage sans rien a envoyer dure environ 0,2 s : sans ce minimum, le spinner ne ferait que clignoter. */
internal const val SYNC_SPINNER_MIN_MS = 800L

/**
 * "Synchroniser", au bout de la ligne du dernier passage. Pendant un passage, le bouton est desactive et le
 * spinner, lui dans la couleur active, prend la place du texte : la largeur ne bouge pas.
 */
@Composable
internal fun SyncNowButton(syncing: Boolean, onSync: () -> Unit) {
    var running by remember { mutableStateOf(syncing) }
    val latestSyncing by rememberUpdatedState(syncing)
    LaunchedEffect(Unit) {
        // La fin du passage n'est lue qu'une fois le minimum ecoule.
        snapshotFlow { latestSyncing }.collect { nowSyncing ->
            running = nowSyncing
            if (nowSyncing) delay(SYNC_SPINNER_MIN_MS)
        }
    }
    val runningText = stringResource(R.string.sync_running)
    OutlinedButton(
        onClick = onSync, enabled = !running, colors = secondaryButtonColors(),
        border = if (running) ButtonDefaults.outlinedButtonBorder(enabled = false) else secondaryButtonBorder(),
        modifier = Modifier.testTag("sync_now").semantics { if (running) stateDescription = runningText },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.sync_now), Modifier.alpha(if (running) 0f else 1f), maxLines = 1)
            if (running) CircularProgressIndicator(Modifier.size(18.dp).testTag("sync_spinner"),
                color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
        }
    }
}

/**
 * La deconnexion, une fois la synchronisation passee au moins une fois : garder les parcours du compte sur
 * le telephone, ou les effacer. Des modifications en attente : on propose de les envoyer d'abord.
 */
@Composable
fun SignOutDialog(coordinator: SyncCoordinator, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val state by coordinator.state.collectAsState()
    var pending by remember { mutableStateOf(false) }
    LaunchedEffect(state.running) { pending = coordinator.hasPendingChanges() }
    fun signOut(keep: Boolean) = scope.launch {
        coordinator.signOut(keep)
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("sign_out_dialog"),
        title = { Text(stringResource(R.string.sign_out_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sign_out_text))
                if (pending) {
                    Text(stringResource(R.string.sign_out_pending), color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { scope.launch { coordinator.runNow() } }, enabled = !state.running,
                        colors = secondaryButtonColors(), border = secondaryButtonBorder(),
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_sync_first")) {
                        Text(stringResource(if (state.running) R.string.sync_running else R.string.sign_out_sync_first))
                    }
                }
                Button(onClick = { signOut(keep = true) }, enabled = !state.running,
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_keep")) {
                    Text(stringResource(R.string.sign_out_keep))
                }
                OutlinedButton(onClick = { signOut(keep = false) }, enabled = !state.running,
                    colors = secondaryButtonColors(), border = secondaryButtonBorder(),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_erase")) {
                    Text(stringResource(R.string.sign_out_erase))
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/**
 * Se deconnecter : directement si la bibliotheque n'a jamais suivi le compte, sinon par [SignOutDialog].
 * Rend vrai quand la fenetre est a ouvrir.
 */
fun needsSignOutChoice(state: SyncState): Boolean = state.lastSuccessAt != null
