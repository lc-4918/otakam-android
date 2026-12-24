package com.otakam.app.ui.routes

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Ce que les bandes de l'ecran RECOUVRENT, mesure a l'affichage.
 *
 * **Pourquoi mesurer plutot que calculer.** Aucune de ces hauteurs n'est connue d'avance : la colonne de
 * boutons du haut grandit avec le nombre de fonctions activees, la bande du planificateur avec le nombre
 * d'etapes et la presence de son profil, la barre de consigne avec la longueur de sa phrase dans la langue
 * du telephone. Elles se relevent donc a la pose, par `onGloballyPositioned`, et se lisent ici.
 *
 * **Pourquoi un porteur.** Ces cinq nombres sont ecrits a un endroit et lus a trois autres, tres eloignes
 * dans l'ecran : l'echelle graphique se decale au-dessus de la barre de consigne du moment, le cadrage
 * d'un parcours degage la colonne du haut ET la bande du bas, la barre de retouche ne descend jamais sous
 * les boutons. Chacun de ces accords se defait en silence - rien ne plante, une chose en recouvre une
 * autre - et c'est exactement le genre de reglage qui doit tenir en un seul endroit.
 */
@Stable
class MapInsetsState {

    /**
     * La colonne de boutons du coin haut-gauche, marge de barre de statut comprise.
     *
     * C'est elle et non la barre de statut qui dit ce qu'il faut degager en haut : un parcours cadre au
     * plus juste passait sous les boutons, qui recouvrent la carte bien plus bas qu'elle.
     */
    var topControlsPx by mutableIntStateOf(0)

    /**
     * Le bas de la PREMIERE rangee de boutons (menu a gauche, couches a droite), en pixels de la racine, barre de
     * statut comprise. C'est ce qu'un cadrage degage en haut : la colonne de gauche descend bien plus bas, mais
     * n'occupe qu'une bande etroite, que [sideControlsPx] degage sur les cotes. Degager toute la colonne en haut
     * ne laissait au trajet qu'un tiers de la carte (retour de Luc du 21/12/2026 : 792 px pris en haut, 345 px
     * laisses au trajet).
     */
    var topRowBottomPx by mutableIntStateOf(0)

    /** Du bord gauche de l'ecran au bord droit de la colonne de boutons de gauche, en pixels. */
    var sideControlsPx by mutableIntStateOf(0)

    /** Le bas de la colonne de boutons de gauche, en pixels de la racine. */
    var leftButtonsBottomPx by mutableIntStateOf(0)

    /** Le bord droit d'UN bouton de cette colonne : sa premiere rangee, plus large, n'atteint jamais l'echelle. */
    var leftButtonsRightPx by mutableIntStateOf(0)

    /**
     * Ou commence l'echelle : a [marginPx] du bord, ou a droite des boutons de gauche quand ce qui occupe le bas de la
     * carte la fait monter a leur hauteur. [rowPx] est la place qu'elle prend au-dessus de ce bas.
     */
    fun scaleStartPx(screenHeightPx: Int, rowPx: Int, marginPx: Int, gapPx: Int): Int =
        if (screenHeightPx - bottomBarPx - rowPx < leftButtonsBottomPx) maxOf(marginPx, leftButtonsRightPx + gapPx)
        else marginPx

    /** Ce qu'un cadrage sur emprise degage en haut : la premiere rangee de boutons, ou la barre de statut. */
    fun framingTopPx(statusBarPx: Int): Int = maxOf(statusBarPx, topRowBottomPx)

    /** Le panneau de profil, superpose a la carte, qui garde toujours sa taille pleine. */
    var profilePanelPx by mutableIntStateOf(0)

    /**
     * Le haut de ce qui recouvre le coin bas-droit quand le profil d'une trace est ouvert - le panneau, ou
     * au-dessus de lui les infos du point courant -, en pixels de la racine ; null sans profil. Les boutons
     * du coin qui passent dessous, meme en partie, s'effacent (cf. coveredBy).
     */
    var bottomRightCoverTopPx by mutableStateOf<Int?>(null)

    /** La bande du planificateur, dont le cadrage du parcours doit degager ce qu'elle recouvre. */
    var plannerBandPx by mutableIntStateOf(0)

    /**
     * La meme, bornee au plafond de la bande : c'est elle que le cadrage du parcours degage. Agrandie au doigt
     * presque jusqu'en haut, la bande ne laisserait qu'un filet de carte ou cadrer le parcours.
     */
    var plannerFramingPx by mutableIntStateOf(0)

    /** La bande montre [heightPx], dont [framingMaxPx] au plus comptent pour le cadrage. */
    fun plannerShown(heightPx: Int, framingMaxPx: Int = heightPx) {
        plannerBandPx = heightPx
        plannerFramingPx = minOf(heightPx, framingMaxPx)
    }

    /**
     * Le haut de la bande du planificateur en pixels de la racine, suivi a chaque image de ses mouvements ;
     * null sans bande. [plannerBandPx], lui, ne change qu'une fois la bande posee : le cadrage de la carte
     * ne doit pas se relancer a chaque image. Les boutons du coin, eux, doivent reparaitre au moment exact
     * ou la bande qui descend les degage.
     */
    var plannerCoverTopPx by mutableStateOf<Int?>(null)

    // ---------- Les barres de consigne ----------
    // Elles ne sont jamais affichees ensemble : chacune est un mode de saisie exclusif, et celui qui
    // occupe l'ecran a ferme les autres. D'ou [promptBarPx], qui n'a pas a les departager.

    /** Le trace de l'emprise hors-ligne. */
    var offlineBarPx by mutableIntStateOf(0)

    /** La mesure sur trace : la bande qui demande les points, puis la feuille du resultat. */
    var measureBarPx by mutableIntStateOf(0)

    /** Le haut de la feuille du resultat d'une mesure en pixels de la racine ; null sans elle. */
    var measureSheetCoverTopPx by mutableStateOf<Int?>(null)

    /** Le choix du point de reference d'une distance. */
    var pointBarPx by mutableIntStateOf(0)

    /**
     * La barre de consigne affichee, ou 0 s'il n'y en a aucune.
     *
     * Se lit sur la hauteur relevee et non sur le mode en cours : lire l'etat des trois modes ici obligerait
     * ce porteur a connaitre trois autres porteurs pour repondre a une question de geometrie. Chaque barre
     * remet donc sa hauteur a zero en quittant l'ecran - ce qu'elle ne faisait pas, et l'echelle de la
     * carte restait alors calee au-dessus d'une barre disparue, au milieu de l'ecran.
     */
    val promptBarPx: Int get() = maxOf(offlineBarPx, measureBarPx, pointBarPx, editSheetPx)

    /** La feuille de retouche des traces, barre de navigation comprise, ou 0 hors retouche. */
    var editSheetPx by mutableIntStateOf(0)

    /** Le haut de la feuille de retouche en pixels de la racine ; null hors retouche. */
    var editSheetCoverTopPx by mutableStateOf<Int?>(null)

    /**
     * Le tableau de bord, barre de navigation comprise, ou 0 s'il n'est pas affiche. Il s'efface devant
     * une barre de consigne (cf. MainScreen) : les deux ne se superposent jamais.
     */
    var dashboardPx by mutableIntStateOf(0)

    /** Le haut du tableau de bord en pixels de la racine, a chaque image ; null sans tableau de bord. */
    var dashboardCoverTopPx by mutableStateOf<Int?>(null)

    /**
     * Le plus haut de ce qui recouvre le coin bas-droit - profil, bande du planificateur, tableau de bord -,
     * ou null si rien ne le recouvre : les boutons qui passent dessous s'effacent (cf. coveredBy).
     */
    val bottomRightCoverPx: Int?
        get() = listOfNotNull(
            bottomRightCoverTopPx, plannerCoverTopPx, dashboardCoverTopPx, editSheetCoverTopPx, measureSheetCoverTopPx,
        ).minOrNull()

    /**
     * Ce qui recouvre le bouton de suivi : le meme, tableau de bord excepte. La colonne remonte pour le
     * garder au-dessus de lui (cf. followLiftPx), et les deux mesures, prises a une image d'ecart, ne
     * doivent pas l'effacer le temps d'un clignement.
     */
    val followCoverPx: Int?
        get() = listOfNotNull(bottomRightCoverTopPx, plannerCoverTopPx).minOrNull()

    /** Ce qui occupe le bas de la carte, consigne ou tableau de bord : l'echelle se pose au-dessus. */
    val bottomBarPx: Int get() = maxOf(promptBarPx, dashboardPx)

    /** Ce qu'il faut degager en haut d'un cadrage : les boutons, ou la barre de statut si elle depasse. */
    fun topCoverPx(statusBarPx: Int): Int = maxOf(statusBarPx, topControlsPx)
}
