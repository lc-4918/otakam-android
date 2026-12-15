package com.otakam.app.ui.premium

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otakam.app.OtakamApp
import com.otakam.app.R
import com.otakam.app.account.AccountState
import com.otakam.app.map.offline.OfflineQuota
import com.otakam.app.map.offline.TileMath
import com.otakam.app.premium.PremiumStatus
import com.otakam.app.ui.account.SignInDialog
import com.otakam.app.ui.account.rememberAccountSession
import com.otakam.app.ui.theme.brandedText
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors

/** Les fonctions premium qu'un appui peut demander, chacune avec le nom que lui donnent les reglages. */
enum class PremiumFeature(@StringRes val label: Int) {
    OFFLINE_ROUTING(R.string.premium_feature_offline_routing),
    TRACK_EDIT(R.string.settings_sw_track_edit),
    POI(R.string.settings_sw_poi),
    OFF_TRACK_ALERT(R.string.settings_section_off_track),
    PLACE_SEARCH(R.string.settings_sw_geocoding),
    DASHBOARD(R.string.settings_sw_track_follow),
}

/** Ce que le compte connecte ouvre, suivi en direct ; rien d'ouvert hors de l'application (tests isoles). */
@Composable
fun rememberPremiumStatus(): PremiumStatus {
    val context = LocalContext.current
    val flow = remember(context) { (context.applicationContext as? OtakamApp)?.premiumStatus }
    return flow?.collectAsState()?.value ?: PremiumStatus()
}

/**
 * La porte des fonctions premium : en premium, l'action passe ; sinon la popup d'Otakam Premium s'ouvre a sa
 * place (cf. [PremiumOfferHost]). Les boutons et les interrupteurs restent visibles hors premium : c'est
 * leur appui qui presente l'offre, choix de Luc (2026-12-15).
 */
@Stable
class PremiumGate(private val isPremium: () -> Boolean) {
    /** La fonction dont la popup parle, ou null quand elle est fermee. */
    var offered by mutableStateOf<PremiumFeature?>(null)
        private set

    val premium: Boolean get() = isPremium()

    fun require(feature: PremiumFeature, action: () -> Unit) {
        if (isPremium()) action() else offered = feature
    }

    fun dismiss() {
        offered = null
    }
}

@Composable
fun rememberPremiumGate(): PremiumGate {
    val status by rememberUpdatedState(rememberPremiumStatus())
    return remember { PremiumGate { status.premium } }
}

/**
 * La popup de [gate], quand elle a une fonction a presenter. "Ouvrir mon compte" mene au compte : la
 * connexion si on ne l'est pas, sinon [onProfile] (l'onglet Profil des reglages). L'achat lui-meme viendra
 * avec l'abonnement dans l'application (TL-33).
 */
@Composable
fun PremiumOfferHost(gate: PremiumGate, onProfile: () -> Unit) {
    val session = rememberAccountSession()
    val accountState = session?.state?.collectAsState()?.value
    var signInOpen by remember { mutableStateOf(false) }
    gate.offered?.let { feature ->
        PremiumOfferDialog(
            feature = feature,
            onOpenAccount = {
                gate.dismiss()
                if (accountState is AccountState.SignedIn || session == null) onProfile() else signInOpen = true
            },
            onDismiss = { gate.dismiss() },
        )
    }
    if (signInOpen && session != null) SignInDialog(session, onDismiss = { signInOpen = false })
}

@Composable
private fun PremiumOfferDialog(feature: PremiumFeature, onOpenAccount: () -> Unit, onDismiss: () -> Unit) {
    val included = listOf(
        stringResource(R.string.premium_feature_offline_routing),
        stringResource(R.string.settings_sw_track_edit),
        stringResource(R.string.settings_sw_poi),
        stringResource(R.string.settings_section_off_track),
        stringResource(R.string.settings_sw_geocoding),
        stringResource(R.string.settings_sw_track_follow),
        stringResource(R.string.premium_feature_advanced_settings),
        stringResource(R.string.premium_feature_offline_maps, TileMath.formatSize(OfflineQuota.FREE_LIMIT_BYTES)),
        stringResource(R.string.premium_feature_sync),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("premium_offer"),
        icon = {
            Box(
                Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.AutoAwesome, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            }
        },
        title = { Text(brandedText(stringResource(R.string.premium_offer_title))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.premium_offer_feature, stringResource(feature.label)),
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("premium_offer_feature"),
                )
                Text(stringResource(R.string.premium_offer_includes), style = MaterialTheme.typography.bodyMedium)
                included.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(line, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onOpenAccount, modifier = Modifier.testTag("premium_offer_account")) {
                Text(stringResource(R.string.premium_offer_open_account))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.premium_offer_later))
            }
        },
    )
}
