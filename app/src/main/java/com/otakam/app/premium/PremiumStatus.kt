package com.otakam.app.premium

import com.otakam.app.account.AccountState
import com.otakam.app.basemap.BasemapAccessState

/**
 * Ce que le compte connecte ouvre dans l'application.
 *
 * [premium] : l'abonnement. Il ouvre les fonctions premium (itineraire hors ligne, retouche des traces,
 * points d'interet, alerte d'eloignement, recherche de lieu, tableau de bord) et les reglages avances, qui
 * etaient le mode expert. Le serveur le dit par le droit au fond (cf. BasemapAccess), seul a le connaitre.
 *
 * [watchApp] : l'application de la montre a ete achetee. L'envoi a la montre n'est propose qu'avec elle.
 */
data class PremiumStatus(val premium: Boolean = false, val watchApp: Boolean = false) {
    companion object {
        fun of(access: BasemapAccessState, account: AccountState, nowMs: Long): PremiumStatus = PremiumStatus(
            premium = access.premiumAt(nowMs),
            watchApp = (account as? AccountState.SignedIn)?.account?.watchApp == true,
        )
    }
}
