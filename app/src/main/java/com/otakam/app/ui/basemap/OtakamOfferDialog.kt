package com.otakam.app.ui.basemap

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.basemap.BasemapAccessState
import com.otakam.app.basemap.BasemapRight
import com.otakam.app.basemap.TrialOutcome
import com.otakam.app.ui.routes.OtakamOffer
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors

/** Le message d'un essai qui n'a pas abouti. */
@StringRes
internal fun trialOutcomeText(outcome: TrialOutcome): Int? = when (outcome) {
    TrialOutcome.STARTED -> null
    TrialOutcome.ALREADY_USED -> R.string.otakam_offer_trial_used
    TrialOutcome.NOT_GENUINE -> R.string.otakam_trial_not_genuine
    TrialOutcome.UNAVAILABLE -> R.string.otakam_trial_unavailable
    TrialOutcome.OFFLINE -> R.string.otakam_trial_offline
    TrialOutcome.FAILED -> R.string.otakam_trial_failed
}

/**
 * La page d'apercu du fond Otakam, ouverte quand on le choisit sans y avoir droit : deux captures, ce qu'il
 * montre, et le bouton "Essayer 7 jours" si ce telephone n'a pas encore eu son essai (decision de Luc du
 * 2026-12-14 : l'essai se lance par la personne, pas au premier affichage). Essai fini : le fond est reserve
 * aux comptes premium, rien a acheter ici tant que l'abonnement n'existe pas dans l'application.
 */
@Composable
fun OtakamOfferDialog(
    offer: OtakamOffer, trialAvailable: Boolean, onTry: () -> Unit, onDismiss: () -> Unit,
) {
    val canTry = trialAvailable && offer.outcome != TrialOutcome.ALREADY_USED
    AlertDialog(
        onDismissRequest = { if (!offer.busy) onDismiss() },
        modifier = Modifier.testTag("otakam_offer"),
        title = { Text(stringResource(R.string.otakam_offer_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreviewImage(R.drawable.otakam_preview_mountain, Modifier.weight(1f))
                    PreviewImage(R.drawable.otakam_preview_lake, Modifier.weight(1f))
                }
                Text(stringResource(R.string.otakam_offer_text), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(if (canTry) R.string.otakam_offer_trial_note else R.string.otakam_offer_trial_used),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("otakam_offer_note"),
                )
                offer.outcome?.takeIf { it != TrialOutcome.ALREADY_USED }?.let(::trialOutcomeText)?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("otakam_offer_error"))
                }
            }
        },
        confirmButton = {
            if (canTry) {
                Button(onClick = onTry, enabled = !offer.busy, modifier = Modifier.testTag("otakam_offer_try")) {
                    if (offer.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.otakam_offer_try))
                }
            }
        },
        dismissButton = {
            // A cote d'un bouton plein, Annuler en contour ; seul, un simple Fermer.
            if (canTry) {
                OutlinedButton(onClick = onDismiss, enabled = !offer.busy, colors = secondaryButtonColors(),
                    border = secondaryButtonBorder(), modifier = Modifier.testTag("otakam_offer_dismiss")) {
                    Text(stringResource(R.string.action_cancel))
                }
            } else {
                androidx.compose.material3.TextButton(onClick = onDismiss, modifier = Modifier.testTag("otakam_offer_dismiss")) {
                    Text(stringResource(R.string.action_close))
                }
            }
        },
    )
}

@Composable
private fun PreviewImage(drawable: Int, modifier: Modifier) {
    Image(
        painterResource(drawable), contentDescription = null, contentScale = ContentScale.Crop,
        modifier = modifier.aspectRatio(1f).clip(RoundedCornerShape(10.dp)),
    )
}

/**
 * Ce que dit la carte du fond Otakam dans le gestionnaire de couches : les jours d'essai qui restent, compte
 * premium, essai a prendre, ou reserve aux comptes premium.
 */
@Composable
fun otakamCaption(state: BasemapAccessState, nowMs: Long): String {
    val daysLeft = state.trialDaysLeft(nowMs)
    return when {
        daysLeft != null -> pluralStringResource(R.plurals.otakam_caption_trial_left, daysLeft, daysLeft)
        state.entitledAt(nowMs) && state.right == BasemapRight.PREMIUM -> stringResource(R.string.otakam_caption_premium)
        state.trialAvailable -> stringResource(R.string.otakam_caption_trial_available)
        else -> stringResource(R.string.otakam_caption_reserved)
    }
}
