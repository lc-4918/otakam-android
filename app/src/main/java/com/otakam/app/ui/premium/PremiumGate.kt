package com.otakam.app.ui.premium

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.otakam.app.account.Account
import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountState
import com.otakam.app.account.TrialOutcome
import com.otakam.app.premium.PremiumStatus
import com.otakam.app.ui.account.SignInDialog
import com.otakam.app.ui.account.rememberAccountSession
import com.otakam.app.ui.theme.brandedText
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.launch

/**
 * Les fonctions premium qu'un appui peut demander, chacune avec le nom que lui donnent les reglages.
 * [trial] : elle s'ouvre aussi pendant l'essai de 7 jours ; l'itineraire hors ligne, non (decision de Luc du
 * 2026-12-15). Le tableau de bord, l'alerte d'eloignement et la recherche de lieu sont redevenus gratuits
 * le meme jour, la retouche des traces le 2026-12-22 : seuls les points d'interet s'essaient encore.
 */
enum class PremiumFeature(@StringRes val label: Int, val trial: Boolean) {
    POI(R.string.settings_sw_poi, trial = true),
    /**
     * La synchronisation des parcours avec le site, sans essai : le serveur la refuse sans abonnement (402
     * subscription_required, cf. SyncEngine), et l'essai du compte ne l'ouvre pas (otakam-web,
     * PremiumEntitlements). Seule fonction premium entre l'app et le site, le compte restant gratuit (Luc,
     * 2026-12-21).
     */
    SYNC(R.string.premium_feature_sync, trial = false),
    /** Publier une trace sur otakam.com, sans essai comme la synchro : le serveur la refuse sans abonnement. */
    PUBLISH(R.string.premium_showcase_publish_title, trial = false),
}

/** Le premium, ou l'essai en cours pour une fonction qui s'essaie. */
fun PremiumStatus.unlocks(feature: PremiumFeature): Boolean = premium || (feature.trial && trialActive)

/** Ce que le compte connecte ouvre, suivi en direct ; rien d'ouvert hors de l'application (tests isoles). */
@Composable
fun rememberPremiumStatus(): PremiumStatus {
    val context = LocalContext.current
    val flow = remember(context) { (context.applicationContext as? OtakamApp)?.premiumStatus }
    return flow?.collectAsState()?.value ?: PremiumStatus()
}

/**
 * La porte des fonctions premium : ouverte (premium, ou essai en cours pour une fonction qui s'essaie),
 * l'action passe ; sinon la popup d'Otakam Premium s'ouvre a sa place (cf. [PremiumOfferHost]). Les boutons
 * et les interrupteurs restent visibles hors premium : c'est leur appui qui presente l'offre, ou l'essai,
 * choix de Luc (2026-12-15).
 */
@Stable
class PremiumGate(private val currentStatus: () -> PremiumStatus) {
    /** La fonction dont la popup parle, ou null quand elle est fermee. */
    var offered by mutableStateOf<PremiumFeature?>(null)
        private set

    /** L'action demandee, a lancer si l'essai commence depuis la popup. */
    internal var pendingAction: (() -> Unit)? = null
        private set

    val status: PremiumStatus get() = currentStatus()

    /** L'abonnement seul (itineraire hors ligne). */
    val premium: Boolean get() = status.premium

    /** Le premium ou l'essai en cours : les fonctions qui s'essaient, et les parametres avances. */
    val trialFeaturesOpen: Boolean get() = status.trialFeaturesOpen

    fun unlocks(feature: PremiumFeature): Boolean = status.unlocks(feature)

    fun require(feature: PremiumFeature, action: () -> Unit) {
        if (unlocks(feature)) {
            action()
        } else {
            pendingAction = action
            offered = feature
        }
    }

    /**
     * La presentation seule, sans fonction demandee : "Decouvrir Otakam Premium" des reglages. Elle ouvre la
     * meme popup, tout replie, sans offre d'essai.
     */
    var browsing by mutableStateOf(false)
        private set

    fun browse() {
        pendingAction = null
        offered = null
        browsing = true
    }

    fun dismiss() {
        offered = null
        pendingAction = null
        browsing = false
    }
}

@Composable
fun rememberPremiumGate(): PremiumGate {
    val status by rememberUpdatedState(rememberPremiumStatus())
    return remember { PremiumGate { status } }
}

/**
 * L'essai demande avant la connexion commence-t-il avec ce compte ? Lu sur le compte et non sur
 * [PremiumGate.status], qui se met a jour un instant plus tard : la popup restait alors ouverte. Un compte
 * premium garde son essai.
 */
internal fun startsTrialAfterSignIn(account: Account): Boolean = account.trialAvailable && !account.premium

/**
 * La popup de [gate], quand elle a une fonction a presenter.
 *
 * Pour une fonction qui s'essaie, tant que l'essai du compte n'a pas eu lieu (ou sans connexion, qui seule
 * permet de le savoir), elle propose l'essai de 7 jours : "Essayer 7 jours" le commence sur le serveur, apres
 * la connexion s'il le faut, puis lance l'action demandee. Sinon, "Ouvrir mon compte" mene au compte : la
 * connexion si on ne l'est pas, sinon [onProfile] (l'onglet Profil des reglages). L'achat lui-meme viendra
 * avec l'abonnement dans l'application (TL-33).
 */
@Composable
fun PremiumOfferHost(gate: PremiumGate, onProfile: () -> Unit, session: AccountSession? = rememberAccountSession()) {
    val accountState = session?.state?.collectAsState()?.value
    val scope = rememberCoroutineScope()
    var signInOpen by remember { mutableStateOf(false) }
    // La connexion demandee pour commencer l'essai : il commence des qu'elle aboutit.
    var trialAfterSignIn by remember { mutableStateOf(false) }
    var trialStarting by remember { mutableStateOf(false) }
    var trialProblem by remember { mutableStateOf<TrialOutcome?>(null) }

    fun startTrial() {
        val currentSession = session ?: return
        val action = gate.pendingAction
        trialStarting = true
        trialProblem = null
        scope.launch {
            val outcome = currentSession.startTrial()
            trialStarting = false
            if (outcome == TrialOutcome.STARTED) {
                gate.dismiss()
                action?.invoke()
            } else {
                trialProblem = outcome
            }
        }
    }

    LaunchedEffect(accountState, trialAfterSignIn) {
        val account = (accountState as? AccountState.SignedIn)?.account
        if (trialAfterSignIn && account != null) {
            trialAfterSignIn = false
            signInOpen = false
            if (gate.offered != null && startsTrialAfterSignIn(account)) startTrial()
        }
    }

    // Se connecter a un compte premium depuis la popup suffit : l'action demandee part, sans essai.
    val offeredFeature = gate.offered
    val offerObsolete = offeredFeature != null && gate.unlocks(offeredFeature)
    LaunchedEffect(offerObsolete, trialStarting) {
        if (offerObsolete && !trialStarting) {
            val action = gate.pendingAction
            gate.dismiss()
            trialProblem = null
            action?.invoke()
        }
    }

    if (gate.offered != null || gate.browsing) {
        val feature = gate.offered
        val status = gate.status
        val offersTrial = feature != null && feature.trial && session != null && !status.trialActive &&
            (!status.signedIn || status.trialAvailable)
        PremiumOfferDialog(
            feature = feature,
            offersTrial = offersTrial,
            trialEnded = feature != null && feature.trial && status.trialEnded,
            trialStarting = trialStarting,
            trialProblem = trialProblem,
            onStartTrial = {
                if (accountState is AccountState.SignedIn) {
                    startTrial()
                } else {
                    trialAfterSignIn = true
                    signInOpen = true
                }
            },
            onOpenAccount = {
                gate.dismiss()
                trialProblem = null
                if (accountState is AccountState.SignedIn || session == null) onProfile() else signInOpen = true
            },
            onDismiss = {
                gate.dismiss()
                trialProblem = null
                trialAfterSignIn = false
            },
        )
    }
    if (signInOpen && session != null) {
        SignInDialog(session, onDismiss = {
            signInOpen = false
            // La fenetre se ferme aussi apres une connexion reussie : l'essai demande doit alors partir.
            if (session.state.value !is AccountState.SignedIn) trialAfterSignIn = false
        })
    }
}

/**
 * La popup d'Otakam Premium : la phrase de la fonction demandee, puis l'accordeon des fonctions (cf.
 * PremiumShowcase), qui defile. [feature] nulle : ouverte par "Decouvrir Otakam Premium", sans phrase.
 */
@Composable
private fun PremiumOfferDialog(
    feature: PremiumFeature?,
    offersTrial: Boolean,
    trialEnded: Boolean,
    trialStarting: Boolean,
    trialProblem: TrialOutcome?,
    onStartTrial: () -> Unit,
    onOpenAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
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
        title = {
            Text(brandedText(stringResource(if (offersTrial) R.string.premium_trial_title else R.string.premium_offer_title)))
        },
        text = {
            // Tout defile, accordeon compris : une fonction depliee depasse vite la hauteur de l'ecran.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (feature != null) Text(
                    stringResource(
                        if (offersTrial) R.string.premium_offer_trial_lead else R.string.premium_offer_feature,
                        stringResource(feature.label),
                    ),
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("premium_offer_feature"),
                )
                if (trialEnded) {
                    Text(
                        stringResource(R.string.premium_trial_ended), style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag("premium_trial_ended"),
                    )
                }
                PremiumShowcase(feature, offersTrial, Modifier.padding(top = 4.dp))
                if (offersTrial) {
                    Text(stringResource(R.string.premium_trial_terms), style = MaterialTheme.typography.bodySmall)
                }
                trialProblem?.let { problem ->
                    Text(
                        stringResource(
                            when (problem) {
                                TrialOutcome.OFFLINE -> R.string.premium_trial_offline
                                TrialOutcome.ALREADY_USED -> R.string.premium_trial_ended
                                else -> R.string.premium_trial_failed
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("premium_trial_problem"),
                    )
                }
            }
        },
        confirmButton = {
            if (offersTrial && trialProblem != TrialOutcome.ALREADY_USED) {
                Button(onClick = onStartTrial, enabled = !trialStarting, modifier = Modifier.testTag("premium_offer_trial")) {
                    Text(stringResource(R.string.premium_trial_start))
                }
            } else {
                Button(onClick = onOpenAccount, modifier = Modifier.testTag("premium_offer_account")) {
                    Text(stringResource(R.string.premium_offer_open_account))
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.premium_offer_later))
            }
        },
    )
}
