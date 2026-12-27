package com.otakam.app.ui.points

import com.otakam.app.domain.model.BubblePosition

/**
 * Ce qui ne change pas d'une infobulle a l'autre : les bords qu'elles respectent, et l'epingle a degager.
 *
 * L'ecran principal en porte quatre, toutes posees dans la meme geometrie - la barre de statut a laisser
 * libre, l'air qu'elles gardent au bord, l'ecart qui les separe du point, la hauteur de l'epingle reglee.
 * Ces quatre nombres se recalculaient a l'identique quatre fois, et les passer un par un a chaque appel
 * noyait la seule chose qui distingue vraiment les bulles : le coin ou elles s'ouvrent.
 *
 * [discRadius] : le marqueur est une pastille de ce rayon, CENTREE sur le point, et non une epingle posee
 * dessus par sa pointe. Sa moitie basse depasse donc sous le point, et une bulle placee comme pour une
 * epingle la recouvrait. Nul pour une epingle.
 */
data class BubbleGeometry(
    val topInset: Int,
    val margin: Int,
    val gap: Int,
    val markerHeight: Int,
    val discRadius: Int = 0,
) {
    /** La hauteur a degager : celle de l'epingle, ou le diametre de la pastille. */
    private val clearHeight: Int get() = if (discRadius > 0) 2 * discRadius else markerHeight

    /**
     * A la position reglee pour les infobulles, autour du point (cf. [computeBubblePlacement]).
     * [previous] et [canPan] ne servent qu'en AUTO (cf. [computeAutoPlacement]).
     */
    fun at(
        pos: BubblePosition, anchorX: Int, anchorY: Int, bubbleW: Int, bubbleH: Int, viewW: Int, viewH: Int,
        previous: BubblePlacement? = null, canPan: Boolean = true,
    ): BubblePlacement {
        // A cote du point, c'est en largeur que la pastille est a degager, et la bulle reste centree sur elle.
        val sideX = when (pos) {
            BubblePosition.MIDDLE_LEFT -> anchorX - discRadius
            BubblePosition.MIDDLE_RIGHT -> anchorX + discRadius
            else -> anchorX
        }
        // Une epingle posee un rayon plus bas occupe exactement le carre de la pastille : le calcul de
        // l'epingle sert donc aux deux.
        val bottomY = when (pos) {
            BubblePosition.MIDDLE_LEFT, BubblePosition.CENTER, BubblePosition.MIDDLE_RIGHT -> anchorY
            else -> anchorY + discRadius
        }
        return computeBubblePlacement(
            pos, sideX, bottomY, bubbleW, bubbleH, viewW, viewH, topInset, margin, gap, clearHeight, previous, canPan,
            pointY = anchorY,
        )
    }

    /** Dans celui des quatre coins du point qui deplace le moins la carte (cf. [computeGeocodePlacement]). */
    fun atNearestCorner(anchorX: Int, anchorY: Int, bubbleW: Int, bubbleH: Int, viewW: Int, viewH: Int) =
        computeGeocodePlacement(
            anchorX, anchorY + discRadius, bubbleW, bubbleH, viewW, viewH, topInset, margin, gap, clearHeight,
            pointY = anchorY,
        )
}

/** Placement calculé de l'infobulle : coin haut-gauche dans la vue, et décalage de carte à appliquer.
 *  [panX]/[panY] = de combien le marqueur doit se déplacer à l'écran pour que le placement demandé tienne
 *  entièrement ; 0 quand le placement demandé tient déjà. [side] : le côté du point où la bulle s'est
 *  posée en AUTO, retenu pour le placement suivant (cf. [computeAutoPlacement]) ; nul ailleurs. */
data class BubblePlacement(val x: Int, val y: Int, val panX: Int, val panY: Int, val side: BubbleSide? = null)

/** Les quatre côtés de l'épingle où l'AUTO pose une infobulle, dans l'ordre des préférences. */
enum class BubbleSide { BELOW, ABOVE, RIGHT, LEFT }

/**
 * Où poser l'infobulle d'un marqueur affiché en (markerX, markerY), en pixels de la vue.
 *
 * AUTO : celui des quatre côtés de l'épingle où la bulle tient sans couvrir le marqueur, la carte ne
 * bougeant que si aucun ne tient (cf. [computeAutoPlacement]).
 *
 * Grille 3x3 : placement fixe autour du point. S'il déborde, la bulle est ramenée dans l'écran ET on
 * renvoie le décalage de carte correspondant : une fois la carte décalée, le marqueur s'est déplacé de
 * (panX, panY) et la bulle se retrouve exactement au placement demandé, sans avoir bougé à l'écran.
 *
 * [gap] : écart entre le point et la bulle. [markerHeight] : hauteur de l'épingle, ancrée par le bas sur
 * le point (elle occupe donc l'espace au-dessus), à dégager pour la rangée haute. [pointY] : le lieu
 * désigné, quand le bas du marqueur ([markerY]) descend plus bas que lui ; il dit seul si le lieu est à l'écran.
 */
fun computeBubblePlacement(
    pos: BubblePosition,
    markerX: Int,
    markerY: Int,
    bubbleW: Int,
    bubbleH: Int,
    viewW: Int,
    viewH: Int,
    topInset: Int,
    margin: Int,
    gap: Int,
    markerHeight: Int,
    previous: BubblePlacement? = null,
    canPan: Boolean = true,
    pointY: Int = markerY,
): BubblePlacement {
    if (pos == BubblePosition.AUTO) {
        return computeAutoPlacement(
            markerX, markerY, bubbleW, bubbleH, viewW, viewH, topInset, margin, gap, markerHeight, previous, canPan,
            pointY,
        )
    }
    val minX = margin
    val maxX = (viewW - bubbleW - margin).coerceAtLeast(margin)
    val minY = topInset + margin
    val maxY = (viewH - bubbleH - margin).coerceAtLeast(minY)

    val x = when (pos) {
        BubblePosition.TOP_LEFT, BubblePosition.MIDDLE_LEFT, BubblePosition.BOTTOM_LEFT -> markerX - gap - bubbleW
        BubblePosition.TOP_RIGHT, BubblePosition.MIDDLE_RIGHT, BubblePosition.BOTTOM_RIGHT -> markerX + gap
        else -> markerX - bubbleW / 2
    }
    val y = when (pos) {
        BubblePosition.TOP_LEFT, BubblePosition.TOP, BubblePosition.TOP_RIGHT -> markerY - markerHeight - gap - bubbleH
        BubblePosition.BOTTOM_LEFT, BubblePosition.BOTTOM, BubblePosition.BOTTOM_RIGHT -> markerY + gap
        else -> markerY - bubbleH / 2
    }
    val panX = when {
        x < minX -> minX - x
        x + bubbleW > viewW - margin -> (viewW - margin) - (x + bubbleW)
        else -> 0
    }
    val panY = when {
        y < minY -> minY - y
        y + bubbleH > viewH - margin -> (viewH - margin) - (y + bubbleH)
        else -> 0
    }
    return BubblePlacement((x + panX).coerceIn(minX, maxX), (y + panY).coerceIn(minY, maxY), panX, panY)
}

/**
 * Placement AUTO : à côté de l'épingle, jamais dessus, et la carte qui bouge le moins possible.
 *
 * L'ancien AUTO posait la bulle dessous, sinon dessus, puis la bornait à l'écran. Deux défauts en
 * découlaient, visibles à chaque marqueur près d'un bord : au-dessus, la bulle ne dégageait pas la
 * hauteur de l'épingle (posée par sa pointe sur le point, donc entièrement au-dessus de lui) et la
 * couvrait ; et le bornage final la ramenait sur le marqueur dès qu'il approchait d'un bord - ce qui
 * arrive justement après un petit déplacement de la carte, quand la bulle se recalcule à l'arrêt.
 *
 * Désormais :
 * - quatre côtés sont essayés, dessous, dessus, droite, gauche (cf. [BubbleSide]), chacun pouvant glisser
 *   le long de son côté pour rester à l'écran, jamais vers l'épingle ;
 * - le côté [previous] passe en tête s'il tient encore : un petit déplacement ne fait pas sauter la bulle
 *   de dessous à dessus ;
 * - si aucun ne tient, la carte bouge du plus petit décalage qui fait tenir l'épingle ET la bulle, mais
 *   seulement quand [canPan] (à l'ouverture : un geste de l'utilisateur ne doit jamais être défait) ;
 * - sans ce droit, la bulle garde sa place précédente si elle dégage encore l'épingle, sinon prend le côté
 *   qui déborde le moins de l'écran ;
 * - point hors de l'écran, enfin - on s'est éloigné : la bulle reste où elle était, ramenée dans l'écran.
 *
 * [markerHeight] est la hauteur de l'épingle telle qu'elle est dessinée, agrandissement de la sélection
 * compris.
 */
fun computeAutoPlacement(
    markerX: Int,
    markerY: Int,
    bubbleW: Int,
    bubbleH: Int,
    viewW: Int,
    viewH: Int,
    topInset: Int,
    margin: Int,
    gap: Int,
    markerHeight: Int,
    previous: BubblePlacement?,
    canPan: Boolean,
    pointY: Int = markerY,
): BubblePlacement {
    val minX = margin
    val maxX = viewW - margin
    val minY = topInset + margin
    val maxY = viewH - margin
    val pinLeft = markerX - markerHeight / 2
    val pinRight = markerX + markerHeight / 2
    val pinTop = markerY - markerHeight
    val pinBottom = markerY
    // Bornes du coin haut-gauche pour une bulle entierement a l'ecran (la plus a gauche si elle est trop
    // large, la plus haute si elle est trop haute).
    val maxLeft = (maxX - bubbleW).coerceAtLeast(minX)
    val maxTop = (maxY - bubbleH).coerceAtLeast(minY)

    fun at(side: BubbleSide): BubblePlacement = when (side) {
        BubbleSide.BELOW, BubbleSide.ABOVE -> BubblePlacement(
            x = (markerX - bubbleW / 2).coerceIn(minX, maxLeft),
            y = if (side == BubbleSide.BELOW) pinBottom + gap else pinTop - gap - bubbleH,
            panX = 0, panY = 0, side = side,
        )
        BubbleSide.RIGHT, BubbleSide.LEFT -> BubblePlacement(
            x = if (side == BubbleSide.RIGHT) pinRight + gap else pinLeft - gap - bubbleW,
            y = ((pinTop + pinBottom) / 2 - bubbleH / 2).coerceIn(minY, maxTop),
            panX = 0, panY = 0, side = side,
        )
    }
    fun fits(p: BubblePlacement) = p.x >= minX && p.x + bubbleW <= maxX && p.y >= minY && p.y + bubbleH <= maxY
    fun coversPin(p: BubblePlacement) =
        p.x < pinRight && p.x + bubbleW > pinLeft && p.y < pinBottom && p.y + bubbleH > pinTop

    val visible = markerX in 0..viewW && pointY in 0..viewH
    if (!visible) {
        val base = previous ?: at(BubbleSide.BELOW)
        return BubblePlacement(base.x.coerceIn(minX, maxLeft), base.y.coerceIn(minY, maxTop), 0, 0, base.side)
    }
    val sides = BubbleSide.entries
    val order = previous?.side?.let { listOf(it) + sides.filter { s -> s != it } } ?: sides
    order.map(::at).firstOrNull(::fits)?.let { return it }

    if (canPan) {
        return sides.map { side ->
            val p = at(side)
            val panX = shiftToFit(minOf(p.x, pinLeft), maxOf(p.x + bubbleW, pinRight), minX, maxX)
            val panY = shiftToFit(minOf(p.y, pinTop), maxOf(p.y + bubbleH, pinBottom), minY, maxY)
            BubblePlacement(p.x + panX, p.y + panY, panX, panY, side)
        }.minBy { kotlin.math.abs(it.panX) + kotlin.math.abs(it.panY) }
    }
    if (previous != null && fits(previous) && !coversPin(previous)) return previous.copy(panX = 0, panY = 0)
    return order.map(::at).minBy { p ->
        maxOf(0, minX - p.x) + maxOf(0, p.x + bubbleW - maxX) + maxOf(0, minY - p.y) + maxOf(0, p.y + bubbleH - maxY)
    }
}

/** Le plus petit decalage qui fait tenir [a, b] dans [min, max] ; centre si l'intervalle est trop grand. */
private fun shiftToFit(a: Int, b: Int, min: Int, max: Int): Int = when {
    b - a > max - min -> (min + max) / 2 - (a + b) / 2
    a < min -> min - a
    b > max -> max - b
    else -> 0
}

/**
 * Les quatre coins ou peut se poser une infobulle de géocodage, dans l'ordre des préférences à égalité.
 *
 * En bas d'abord : la rangée haute doit dégager la hauteur de l'épingle, et éloigne donc la bulle du
 * point qu'elle décrit. À droite d'abord : c'est le sens de lecture, la bulle prolonge le point.
 */
private val GeocodeCorners = listOf(
    BubblePosition.BOTTOM_RIGHT, BubblePosition.BOTTOM_LEFT,
    BubblePosition.TOP_RIGHT, BubblePosition.TOP_LEFT,
)

/**
 * Placement d'une infobulle de géocodage : le coin qui **déplace le moins la carte**.
 *
 * Ces infobulles-là ne suivent pas le réglage de position (cf. [computeBubblePlacement]), et c'est
 * voulu : celui-ci vaut pour un marqueur qu'on a soi-même posé sur une trace, où l'on sait ce qui
 * entoure le point et où l'on tient à voir la bulle toujours au même endroit. Un point désigné du doigt
 * ou un lieu trouvé par sa recherche tombent, eux, n'importe où - souvent près d'un bord - et une
 * position imposée y demanderait un recentrage à chaque fois. Le geste compte alors plus que l'habitude :
 * la carte doit rester où l'utilisateur l'a mise.
 *
 * Les quatre coins sont donc essayés, et l'on garde celui dont le décalage de carte est le plus faible -
 * nul dès qu'un coin tient à l'écran, ce qui est le cas ordinaire. À égalité, l'ordre de [GeocodeCorners]
 * tranche, sans quoi la bulle changerait de coin d'un point à l'autre sans raison visible.
 *
 * Ce qui doit tenir à l'écran, c'est **l'épingle ET la bulle** : l'épingle est un carré de [markerHeight]
 * de côté posé par sa pointe sur le point, donc entièrement au-dessus de lui (cf. `setBlackPins`). Un
 * appui long contre le bord haut de la carte laissait sans cela une épingle coupée en deux, et l'on ne
 * voyait plus ce que la bulle décrivait.
 *
 * Point hors de la carte enfin - un lieu trouvé loin de la vue courante : le rapprocher du bord le plus
 * proche le poserait dans un coin, à moitié sous les commandes. L'ensemble épingle + bulle est alors
 * **centré**, ce qui est aussi la seule réponse quand il est trop grand pour l'écran.
 */
fun computeGeocodePlacement(
    markerX: Int,
    markerY: Int,
    bubbleW: Int,
    bubbleH: Int,
    viewW: Int,
    viewH: Int,
    topInset: Int,
    margin: Int,
    gap: Int,
    markerHeight: Int,
    pointY: Int = markerY,
): BubblePlacement {
    val minX = margin
    val maxX = viewW - margin
    val minY = topInset + margin
    val maxY = viewH - margin
    // Boite de l'epingle : carree, posee par sa pointe sur le point, donc entierement au-dessus de lui.
    val pinLeft = markerX - markerHeight / 2
    val pinRight = markerX + markerHeight / 2
    val pinTop = markerY - markerHeight
    // Le point est-il sur la carte ? Testé sur la vue entière et non sur les marges : un appui long tout
    // contre un bord y tombe, et mérite le petit décalage qui dégage son épingle, pas un recentrage.
    val visible = markerX in 0..viewW && pointY in 0..viewH
    return GeocodeCorners.map { pos ->
        val x = when (pos) {
            BubblePosition.BOTTOM_RIGHT, BubblePosition.TOP_RIGHT -> markerX + gap
            else -> markerX - gap - bubbleW
        }
        val y = when (pos) {
            BubblePosition.BOTTOM_RIGHT, BubblePosition.BOTTOM_LEFT -> markerY + gap
            else -> markerY - markerHeight - gap - bubbleH
        }
        val panX = shift(minOf(x, pinLeft), maxOf(x + bubbleW, pinRight), minX, maxX, visible)
        val panY = shift(minOf(y, pinTop), maxOf(y + bubbleH, markerY), minY, maxY, visible)
        BubblePlacement(x + panX, y + panY, panX, panY)
    }.minBy { kotlin.math.abs(it.panX) + kotlin.math.abs(it.panY) }
}

/**
 * De combien décaler la carte pour que l'intervalle [a, b] tienne dans [min, max].
 *
 * Le plus petit décalage qui suffit quand le point est [visible] : la carte ne bouge que de ce qu'il
 * faut, et pas du tout si l'ensemble tient déjà. Sinon - point hors de la carte, ou ensemble trop grand
 * pour elle - on centre : il n'y a pas de "plus petit décalage" qui vaille, seulement un endroit où tout
 * se voit au mieux.
 */
private fun shift(a: Int, b: Int, min: Int, max: Int, visible: Boolean): Int = when {
    !visible || b - a > max - min -> (min + max) / 2 - (a + b) / 2
    a < min -> min - a
    b > max -> max - b
    else -> 0
}
