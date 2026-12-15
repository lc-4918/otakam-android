package com.otakam.app.ui.measure

/**
 * Le cadrage de la portion mesuree quand la feuille du resultat apparait (Luc, 2026-12-15).
 *
 * La feuille recouvre le bas de la carte : B, qu'on vient de toucher, finissait souvent dessous. La regle
 * retenue est celle du moindre mouvement :
 *
 * - tout est deja visible au-dessus de la feuille : la carte ne bouge pas, le regard garde ses reperes ;
 * - la portion tient a ce zoom mais deborde : la carte glisse juste assez ([Plan.Pan]) ;
 * - elle ne tient pas a ce zoom : on recule pour la cadrer entiere ([Plan.Fit]). Jamais de zoom avant.
 *
 * Meme regle quand on lache A ou B sous la feuille ou hors de l'ecran. Le calcul se fait en pixels
 * d'ecran, sur des points deja projetes : il ne sait rien de la carte, et se verifie sans elle.
 */
object MeasureFraming {

    /** La part de l'ecran ou A, B et la portion doivent tenir, en pixels. */
    data class Area(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
    }

    sealed interface Plan {
        /** Tout est visible : rien a faire. */
        data object Stay : Plan

        /** Decaler le contenu de la carte de ([dx], [dy]) pixels. */
        data class Pan(val dx: Float, val dy: Float) : Plan

        /** Trop grand pour ce zoom : cadrer la portion entiere dans [Area]. */
        data object Fit : Plan
    }

    fun plan(points: List<Pair<Float, Float>>, area: Area): Plan {
        if (points.isEmpty() || area.width <= 0f || area.height <= 0f) return Plan.Stay
        val minX = points.minOf { it.first }
        val maxX = points.maxOf { it.first }
        val minY = points.minOf { it.second }
        val maxY = points.maxOf { it.second }
        if (maxX - minX > area.width || maxY - minY > area.height) return Plan.Fit
        val dx = nudge(minX, maxX, area.left, area.right)
        val dy = nudge(minY, maxY, area.top, area.bottom)
        return if (dx == 0f && dy == 0f) Plan.Stay else Plan.Pan(dx, dy)
    }

    /** Le plus petit decalage qui fait tenir [low, high] dans [min, max], sachant qu'il y tient en taille. */
    private fun nudge(low: Float, high: Float, min: Float, max: Float): Float = when {
        low < min -> min - low
        high > max -> max - high
        else -> 0f
    }
}
