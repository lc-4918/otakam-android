package com.otakam.app.routing

/**
 * Ce qu'un calcul d'itineraire rend, et **pourquoi il ne rend rien** quand il ne rend rien.
 *
 * **Deux echecs que tout separe, et qui se disaient pareil.** Un moteur qui REPOND qu'il ne sait pas relier
 * ces etapes-la, et un moteur qu'on n'a pas pu joindre du tout - reseau absent, delai depasse, service
 * eteint -, rendaient l'un comme l'autre un `RouteResult` nul. L'ecran n'avait donc qu'un seul mot pour les
 * deux, "Aucun itineraire", qui envoie chercher la faute du cote du trajet : on change de discipline, on
 * deplace une etape, on recommence - alors que la requete n'est jamais partie et qu'il suffirait de
 * reessayer une fois le reseau revenu.
 *
 * La distinction est celle que [com.otakam.app.geocode.Photon] fait deja de son cote (null quand le
 * service n'a pas repondu, liste vide quand il a repondu qu'il ne trouvait rien) : deux causes qui
 * appellent deux gestes opposes ne peuvent pas partager un message.
 */
sealed interface RouteOutcome {
    /** [offline] : calcule sur le telephone, avec les donnees des zones telechargees (cf. BrouterLocal). */
    data class Done(val result: RouteResult, val offline: Boolean = false) : RouteOutcome

    /** Le service a REPONDU : ces etapes ne se relient pas dans cette discipline, ou il refuse le profil. */
    data object NoRoute : RouteOutcome

    /** Rien n'a repondu : reseau absent, liaison coupee, delai depasse. Seul cas qui merite qu'on redemande. */
    data object Unreachable : RouteOutcome

    /** Le parcours quand il y en a un, pour les appelants qu'une panne et un refus n'interessent pas
     *  separement - une mesure de distance affiche la meme chose dans les deux cas. */
    val routeOrNull: RouteResult? get() = (this as? Done)?.result

    companion object {
        /**
         * Le statut HTTP d'une requete sans parcours est-il un vrai REFUS du moteur ?
         *
         * BRouter et Valhalla disent "pas de chemin entre ces etapes" par un 400, avec la raison. Tout le
         * reste ne dit rien du trajet : 0 (rien n'a abouti), 408 et 429 (delai, trop de demandes), 5xx (le
         * service ou un relais en panne, un 504 de passerelle sur un reseau faible), une page de portail
         * Wi-Fi renvoyee en 200. Ces cas se disaient "Aucun itineraire" la ou la faute etait au reseau
         * (retour de Luc du 21/12/2026, en zone de mauvaise couverture).
         */
        fun isRefusal(status: Int): Boolean = status in 400..499 && status != 408 && status != 429

        /**
         * Ce qui se dit au bout du compte, une fois connus la reponse en ligne [online], l'acces a Internet
         * du telephone [internet] et ce qu'a repondu le calcul sur le telephone [localAnsweredNoRoute] (vrai :
         * il avait toutes ses donnees et n'a pas trouve de chemin).
         *
         * Sans acces a Internet valide, un refus en ligne n'est pas cru : la reponse a pu venir d'un relais
         * ou d'un portail, et le message doit parler du reseau. Mais le telephone qui a repondu avec toutes
         * ses donnees l'emporte sur le reseau absent : attendre un signal n'y changerait rien.
         */
        fun settle(online: RouteOutcome, internet: Boolean, localAnsweredNoRoute: Boolean): RouteOutcome {
            val classified = if (online is NoRoute && !internet) Unreachable else online
            return if (classified is Unreachable && localAnsweredNoRoute) NoRoute else classified
        }
    }
}
