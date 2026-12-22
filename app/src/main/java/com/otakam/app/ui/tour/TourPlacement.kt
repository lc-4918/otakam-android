package com.otakam.app.ui.tour

import androidx.compose.ui.geometry.Rect

/** Ou se posent la bulle d'une visite et sa pointe. Tout est en pixels de la racine. */
internal object TourPlacement {

    enum class Side { ABOVE, BELOW, OVER }

    /** [tailX] : l'abscisse de la pointe, depuis le bord gauche de la bulle. */
    data class Bubble(val left: Int, val top: Int, val side: Side, val tailX: Int)

    /**
     * La bulle se pose au-dessus de [hole], dessous sinon, sans jamais le couvrir quand l'un des deux cotes
     * suffit. Un ecran trop bas pour l'un et l'autre (telephone couche) la pose du cote le plus grand, contre
     * le bord. Sans [hole], l'element n'est pas a l'ecran : la bulle se met au milieu.
     *
     * @param top le premier pixel libre, sous la barre de statut ; [bottom] le dernier, sur celle du bas.
     */
    fun bubble(
        hole: Rect?, width: Int, height: Int, screenWidth: Int, top: Int, bottom: Int, gap: Int, sideMargin: Int, tailMargin: Int,
    ): Bubble {
        val maxLeft = (screenWidth - sideMargin - width).coerceAtLeast(0)
        if (hole == null) {
            return Bubble((screenWidth - width) / 2, (top + (bottom - top - height) / 2).coerceAtLeast(top), Side.OVER, width / 2)
        }
        val center = hole.center.x.toInt()
        val left = (center - width / 2).coerceIn(minOf(sideMargin, maxLeft), maxLeft)
        val tail = (center - left).coerceIn(tailMargin, (width - tailMargin).coerceAtLeast(tailMargin))
        val above = hole.top.toInt() - gap - height
        val below = hole.bottom.toInt() + gap
        return when {
            above >= top -> Bubble(left, above, Side.ABOVE, tail)
            below + height <= bottom -> Bubble(left, below, Side.BELOW, tail)
            hole.top - top >= bottom - hole.bottom -> Bubble(left, top, Side.OVER, tail)
            else -> Bubble(left, (bottom - height).coerceAtLeast(top), Side.OVER, tail)
        }
    }
}
