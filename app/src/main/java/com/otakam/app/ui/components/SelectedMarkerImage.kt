package com.otakam.app.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * La mise en evidence du marqueur selectionne, telle que reglee sur la maquette
 * docs/test-selection-marqueur.html (Luc, 2026-12-15) : agrandi, borde de blanc, souleve par une ombre.
 *
 * **Pourquoi une image a part.** Dans un amas de marqueurs, l'ombre d'avant - posee sous les pins de la
 * trace - etait recouverte par les voisins, et le pin choisi, a la meme taille qu'eux, ne se trouvait pas.
 * Le lisere et l'ombre sont donc dessines DANS l'image du pin, au premier plan avec lui : rien ne peut
 * plus passer entre eux.
 *
 * **Pourquoi dessinee a la taille agrandie.** L'animation fait varier la taille du symbole de
 * 1 / [SCALE] a 1 : l'image est nette a l'arrivee, la ou on la regarde, et le lisere y mesure exactement
 * [HALO_DP].
 */
object SelectedMarkerStyle {
    /** Agrandissement du pin selectionne : 36 dp deviennent 45 dp. */
    const val SCALE = 1.25f

    /** Lisere blanc autour de la silhouette du pin. */
    const val HALO_DP = 1f

    /** Ombre portee : decalage vers le bas a droite, flou, opacite. */
    const val SHADOW_DX_DP = 2f
    const val SHADOW_DY_DP = 4f
    const val SHADOW_BLUR_DP = 2.5f
    const val SHADOW_ALPHA = 0.45f

    /** Duree de l'agrandissement, et tension du leger rebond (OvershootInterpolator). */
    const val GROW_MS = 160L
    const val GROW_TENSION = 2f

    /** Taille du symbole au depart de l'animation : celle des autres marqueurs. */
    const val START_ICON_SIZE = 1f / SCALE
}

/**
 * Les dimensions de l'image du marqueur selectionne, en pixels.
 *
 * @property pinSize cote du pin agrandi.
 * @property margin marge autour du pin, de quoi loger le lisere et l'ombre floutee.
 * @property imageSize cote de l'image entiere.
 * @property anchorOffset decalage vers le bas a donner au symbole, en pixels logiques (dp) : l'image est
 *   ancree par son bas, et c'est la pointe du pin, [margin] plus haut, qui doit tomber sur le point.
 */
data class SelectedMarkerFrame(val pinSize: Int, val margin: Int, val imageSize: Int, val anchorOffset: Float)

/** Les dimensions de l'image pour un marqueur de [baseHeightPx] pixels (reglage Carte), a la [density] donnee. */
fun selectedMarkerFrame(baseHeightPx: Float, density: Float): SelectedMarkerFrame {
    val pinSize = (baseHeightPx * SelectedMarkerStyle.SCALE).roundToInt().coerceAtLeast(1)
    // L'ombre deborde le plus : son decalage plus deux fois son flou. Le lisere tient dedans.
    val reachDp = maxOf(
        SelectedMarkerStyle.HALO_DP,
        maxOf(SelectedMarkerStyle.SHADOW_DX_DP, SelectedMarkerStyle.SHADOW_DY_DP) + 2 * SelectedMarkerStyle.SHADOW_BLUR_DP,
    )
    val margin = ceil(reachDp * density).toInt()
    return SelectedMarkerFrame(pinSize, margin, pinSize + 2 * margin, margin / density)
}

/**
 * L'image du marqueur selectionne : l'ombre, puis le lisere blanc, puis [pin] par-dessus.
 *
 * [pin] est le dessin du marqueur (pin de trace ou bulle de point d'interet) a la taille
 * [SelectedMarkerFrame.pinSize] ; il n'est pas recycle.
 */
fun selectedMarkerBitmap(pin: Bitmap, frame: SelectedMarkerFrame, density: Float): Bitmap {
    val out = createBitmap(frame.imageSize, frame.imageSize)
    val canvas = Canvas(out)
    val origin = frame.margin.toFloat()
    val silhouette = pin.extractAlpha()

    // Ombre : la silhouette floutee, decalee vers le bas a droite.
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        alpha = (SelectedMarkerStyle.SHADOW_ALPHA * 255).roundToInt()
        maskFilter = BlurMaskFilter(SelectedMarkerStyle.SHADOW_BLUR_DP * density, BlurMaskFilter.Blur.NORMAL)
    }
    canvas.drawBitmap(
        silhouette,
        origin + SelectedMarkerStyle.SHADOW_DX_DP * density,
        origin + SelectedMarkerStyle.SHADOW_DY_DP * density,
        shadowPaint,
    )

    // Lisere : la silhouette en blanc, repetee tout autour sur un cercle du rayon du lisere (une dilatation).
    val haloPx = SelectedMarkerStyle.HALO_DP * density
    // Une image ALPHA_8 se dessine a la couleur du pinceau.
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    for (step in 0 until HALO_STEPS) {
        val angle = 2 * Math.PI * step / HALO_STEPS
        canvas.drawBitmap(
            silhouette,
            origin + (haloPx * cos(angle)).toFloat(),
            origin + (haloPx * sin(angle)).toFloat(),
            haloPaint,
        )
    }

    canvas.drawBitmap(pin, origin, origin, null)
    silhouette.recycle()
    return out
}

/** Nombre de copies qui forment le lisere : assez pour un bord continu a quelques pixels de rayon. */
private const val HALO_STEPS = 16
