package com.otakam.app.premium

import com.otakam.app.account.AccountState
import com.otakam.app.basemap.BasemapAccessState
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * Ce que le compte connecte ouvre dans l'application.
 *
 * [premium] : l'abonnement. Il ouvre toutes les fonctions premium, dont l'itineraire hors ligne, et les
 * parametres avances (l'ancien mode expert). Le serveur le dit par le droit au fond (cf. BasemapAccess), seul a
 * le connaitre.
 *
 * [trialActive] : l'essai de 7 jours du compte est en cours (decision de Luc du 2026-12-15). Il ouvre
 * l'alerte d'eloignement, le tableau de bord, la recherche de lieux, les points d'interet, la retouche des
 * traces et les parametres avances, pas l'itineraire hors ligne ni les cartes au-dela de 1 Go.
 *
 * [trialAvailable] : le compte connecte n'a encore jamais commence son essai.
 *
 * [watchApp] : l'application de la montre a ete achetee. L'envoi a la montre n'est propose qu'avec elle.
 */
data class PremiumStatus(
    val premium: Boolean = false,
    val watchApp: Boolean = false,
    val signedIn: Boolean = false,
    val trialAvailable: Boolean = false,
    val trialActive: Boolean = false,
    /** La fin de l'essai commence, passee ou non ; null sans essai. */
    val trialUntilMs: Long? = null,
) {
    /** Les fonctions qui s'essaient : ouvertes par le premium ou par l'essai en cours. */
    val trialFeaturesOpen: Boolean get() = premium || trialActive

    /** L'essai a eu lieu et il est fini. */
    val trialEnded: Boolean get() = trialUntilMs != null && !trialActive

    companion object {
        fun of(access: BasemapAccessState, account: AccountState, nowMs: Long): PremiumStatus {
            val signedInAccount = (account as? AccountState.SignedIn)?.account
            val trialUntilMs = trialEndOf(account)
            return PremiumStatus(
                premium = access.premiumAt(nowMs),
                watchApp = signedInAccount?.watchApp == true,
                signedIn = signedInAccount != null,
                trialAvailable = signedInAccount?.trialAvailable == true,
                trialActive = trialUntilMs != null && trialUntilMs > nowMs,
                trialUntilMs = trialUntilMs,
            )
        }

        /** La fin de l'essai du compte, a guetter pour fermer ses fonctions a l'heure dite ; null sinon. */
        fun trialEndOf(account: AccountState): Long? =
            (account as? AccountState.SignedIn)?.account?.trialUntil?.let(::parseInstantMs)

        private fun parseInstantMs(text: String): Long? = try {
            Instant.parse(text).toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
