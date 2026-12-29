package com.otakam.app.ui.routes

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.otakam.app.R
import com.otakam.app.location.LocationHub
import com.otakam.app.location.PowerSave
import com.otakam.app.location.TrackWatch
import com.otakam.app.ui.alert.OffTrackAlertBar
import com.otakam.app.ui.location.LocationControls
import com.otakam.app.ui.location.LocationNoticeBar

/**
 * Les trois choses que la carte annonce D'ELLE-MEME : on quitte la trace suivie, le suivi s'est arrete
 * tout seul, le repere ne bouge plus.
 *
 * **Ce qui les reunit.** Toutes les trois disent la meme categorie d'ennui - "ce que tu regardes ne
 * correspond plus a ce qui se passe" - et aucune ne repond a un geste qu'on vient de faire.
 *
 * **Elles n'ont pourtant pas la meme place.** L'ecart a la trace suivie a rejoint le haut de l'ecran, au
 * cote de l'avertissement de zoom des points d'interet (cf. PoiStatusBanner) : les deux sont du meme ordre,
 * un fait que la carte constate d'elle-meme, indifferent a ce qui occupe le bas. L'arret du suivi, lui,
 * reste pose EN DERNIER au bas de l'ecran, par-dessus tout ce qui s'y trouve deja - profil, bande du
 * planificateur, consignes de saisie - la ou une alerte qu'un panneau recouvre n'alerte personne.
 *
 * **Elles ne se disputent jamais la place.** Un suivi arrete n'a plus d'ecart a mesurer.
 *
 * **Ce qui n'y est plus.** Une troisieme banniere annoncait la peremption du repere - "Position figee
 * depuis x". Elle disait un fait reel, mais au mauvais endroit : un trou de reception dure ce qu'il dure -
 * une gorge, un couvert, un tunnel - et la banniere occupait alors le bas de la carte sans que personne
 * puisse rien y faire. Une alerte qu'on ne peut ni corriger ni eviter finit par se lire comme un decor,
 * ce qui est exactement ce qu'une alerte ne doit pas devenir.
 *
 * Le repere qui passait au gris pour la meme raison a suivi : un cycliste s'arrete - un col, un
 * pique-nique, une reparation - et le gris annoncait alors un doute qui n'existait pas.
 *
 * L'ecart et le son ne se calculent pas ici mais dans le service (cf. LocationService.watchTrack) :
 * l'ecran eteint, la composition s'arrete, et une alerte qui ne se declenche que sous les yeux de celui
 * qu'elle doit prevenir n'alerte personne. Ce calque n'en lit que le resultat.
 *
 * @param alerting on est au-dela de l'ecart regle, et l'alerte n'a pas ete tue.
 * @param awayM l'ecart mesure, ou null tant que la premiere mesure n'est pas arrivee.
 * @param topControlsPx hauteur de la colonne de boutons du haut : la banniere s'y glisse juste dessous,
 *   au meme endroit que celle qui propose de zoomer pour voir les points d'interet (cf. PoiStatusBanner) -
 *   ce sont deux avertissements de meme nature, et le regard doit les trouver au meme endroit.
 * @param dashboardTopPx le haut du tableau de bord en pixels de la racine, null sans lui : la banniere remonte
 *   de quoi rester au-dessus (cf. alertBannerTopPx). Lu a la pose, il change a chaque image d'un glissement.
 */
/**
 * L'arret du suivi que la carte annonce dans son bandeau, ou null.
 *
 * La localisation coupee dans le telephone ([LocationHub.StopReason.SENSOR_OFF]) n'y parait plus : le
 * telephone le dit deja dans sa barre d'etat, et la notification du suivi le redit (cf.
 * LocationService.postStoppedAlert). Les autres arrets, dont l'application est souvent le seul temoin,
 * gardent leur bandeau.
 */
internal fun mapStopNotice(stopNotice: LocationHub.StopReason?): LocationHub.StopReason? =
    stopNotice?.takeIf { it != LocationHub.StopReason.SENSOR_OFF }

/**
 * Le haut de la banniere d'eloignement : sous les boutons du haut, sauf si le tableau de bord monte jusque la.
 * Des libelles longs (en allemand) ou une grande police font passer ses chiffres sur deux lignes, et la banniere
 * couvrait alors ceux qu'on regarde pour revenir. Panneau deplie presque en entier, il n'y a plus de place
 * au-dessus : elle s'arrete a la barre d'etat [minTopPx], une alerte cachee n'alertant personne.
 */
internal fun alertBannerTopPx(preferredTopPx: Int, bannerHeightPx: Int, dashboardTopPx: Int?, minTopPx: Int): Int {
    if (dashboardTopPx == null) return preferredTopPx
    return minOf(preferredTopPx, maxOf(minTopPx, dashboardTopPx - bannerHeightPx))
}

@Composable
internal fun BoxScope.MapNoticeLayer(
    location: LocationControls,
    followed: TrackWatch.Followed?,
    alerting: Boolean,
    awayM: Double?,
    alertDistanceM: Int,
    stopNotice: LocationHub.StopReason?,
    imperial: Boolean,
    topControlsPx: Int,
    dashboardTopPx: () -> Int? = { null },
) {
    /*
     * Bannière de l'alerte d'éloignement, sous les commandes du haut - au même endroit que celle
     * qui propose de zoomer pour voir les points d'intérêt (cf. PoiStatusBanner) : ce sont deux
     * avertissements que la carte se fait à elle-même, et non la réponse à un geste, d'où leur
     * position commune, à l'écart de ce qui occupe le bas de l'écran (profil, bande du
     * planificateur, consignes de saisie) et que ces boutons du bas recouvriraient sinon.
     */
    val statusBarPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    followed?.takeIf { alerting }?.let { suivie ->
        OffTrackAlertBar(
            trackName = suivie.layerName,
            awayM = awayM ?: alertDistanceM.toDouble(),
            imperial = imperial,
            onClose = { TrackWatch.silence() },
            modifier = Modifier.align(Alignment.TopCenter).layout { measurable, constraints ->
                val banner = measurable.measure(constraints)
                val top = alertBannerTopPx(topControlsPx + 16, banner.height, dashboardTopPx(), statusBarPx)
                layout(banner.width, top + banner.height) { banner.place(0, top) }
            },
        )
    }
    /*
     * Le suivi s'est arrete tout seul.
     *
     * Reste au bas de l'ecran, a la difference de l'alerte d'eloignement qui a rejoint le haut (cf. la
     * documentation de MapNoticeLayer) : elle porte un bouton "Reprendre", et se lit donc comme les autres
     * commandes du bas plutot que comme un simple constat. Aucun panneau ne doit la recouvrir pour autant.
     */
    val arret = mapStopNotice(stopNotice)
    if (arret != null) {
        val ctx = LocalContext.current
        /*
         * Le suivi qui se tait est le seul cas ou l'application connait souvent la cause : l'economie
         * d'energie eteint le GPS avec l'ecran, et c'est un reglage du telephone, pas une panne. On le
         * nomme, et le bouton mene la ou cela se corrige.
         *
         * Le meme silence sans economie d'energie n'a PAS de bouton : "Reprendre" rallumerait le suivi,
         * or il tourne toujours - le geste l'aurait arrete.
         */
        val economie = arret == LocationHub.StopReason.SENSOR_SILENT && PowerSave.cutsLocation(ctx)
        LocationNoticeBar(
            text = stringResource(
                when {
                    economie -> R.string.location_stopped_silent_power
                    arret == LocationHub.StopReason.SENSOR_SILENT -> R.string.location_stopped_silent
                    else -> R.string.location_stopped_system
                },
            ),
            onDismiss = { location.dismissStopNotice() },
            actionLabel = when {
                economie -> stringResource(R.string.location_stopped_power_settings)
                arret == LocationHub.StopReason.SENSOR_SILENT -> null
                else -> stringResource(R.string.location_stopped_resume)
            },
            onAction = when {
                economie -> ({ location.dismissStopNotice(); PowerSave.openSettings(ctx) })
                arret == LocationHub.StopReason.SENSOR_SILENT -> null
                else -> ({ location.dismissStopNotice(); location.resumeGps() })
            },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
