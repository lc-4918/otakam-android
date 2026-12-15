package com.otakam.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.otakam.app.domain.model.TrackPoint

/**
 * Ce que la retouche des traces dessine SUR la carte, en plus des traces elles-memes.
 *
 * - [directionLines] : la trace choisie, dont on montre le sens par des chevrons ;
 * - [starts], [ends] : ses pastilles de depart et d'arrivee ;
 * - [partLines], [partColor] : le second morceau d'une coupe, dans la couleur qu'il prendra ;
 * - [bridge], [bridgeColor] : la jonction proposee, en pointilles, et ses deux bouts ([bridgeEnds]).
 *
 * Calques de carte et non surcouche Compose : une trace de plusieurs milliers de points suit seule le
 * deplacement et le zoom, sans etre reprojetee a chaque image.
 */
data class EditOverlay(
    val directionLines: List<List<TrackPoint>> = emptyList(),
    val starts: List<TrackPoint> = emptyList(),
    val ends: List<TrackPoint> = emptyList(),
    val partLines: List<List<TrackPoint>> = emptyList(),
    val partColor: String = "#2F9E44",
    val bridge: List<TrackPoint> = emptyList(),
    val bridgeColor: String = "#E8590C",
    val bridgeEnds: List<TrackPoint> = emptyList(),
) {
    val isEmpty: Boolean
        get() = directionLines.isEmpty() && starts.isEmpty() && ends.isEmpty() && partLines.isEmpty() &&
            bridge.size < 2 && bridgeEnds.isEmpty()

    /**
     * Une seule collection GeoJSON : chaque objet porte son role dans "kind", et chaque calque filtre le
     * sien. Les roles changent ensemble (choisir une trace, poser les ciseaux), une source suffit.
     */
    fun toGeoJson(): String {
        val features = ArrayList<String>()
        fun coords(line: List<TrackPoint>) = line.joinToString(",", "[", "]") { "[${it.lon},${it.lat}]" }
        fun line(kind: String, l: List<TrackPoint>, color: String? = null) {
            if (l.size < 2) return
            val props = if (color != null) """{"kind":"$kind","color":"$color"}""" else """{"kind":"$kind"}"""
            features += """{"type":"Feature","geometry":{"type":"LineString","coordinates":${coords(l)}},"properties":$props}"""
        }
        fun point(kind: String, p: TrackPoint) {
            features += """{"type":"Feature","geometry":{"type":"Point","coordinates":[${p.lon},${p.lat}]},"properties":{"kind":"$kind"}}"""
        }
        directionLines.forEach { line(KIND_DIRECTION, it) }
        partLines.forEach { line(KIND_PART, it, partColor) }
        line(KIND_BRIDGE, bridge, bridgeColor)
        starts.forEach { point(KIND_START, it) }
        ends.forEach { point(KIND_END, it) }
        bridgeEnds.forEach { point(KIND_JOINT, it) }
        return """{"type":"FeatureCollection","features":[${features.joinToString(",")}]}"""
    }

    companion object {
        const val KIND_DIRECTION = "dir"
        const val KIND_PART = "part"
        const val KIND_BRIDGE = "bridge"
        const val KIND_START = "start"
        const val KIND_END = "end"
        const val KIND_JOINT = "joint"

        /** Vert du theme (primary) pour le depart, rouge d'erreur pour l'arrivee : les couleurs que l'app
         *  donne deja a "aller" et "s'arreter", et non deux teintes de plus. */
        const val StartColor = "#536525"
        const val EndColor = "#BA1A1A"

        /** Diametre des pastilles, en dp : lisibles sans masquer le bout de trace qu'elles marquent. */
        const val PinDp = 18f

        /**
         * Pastille de depart (triangle "lecture") ou d'arrivee (carre "arret"), bordee de blanc ; ou bout
         * de jonction (rond blanc cerne de sombre), plus petit.
         */
        fun pinBitmap(kind: String, density: Float): Bitmap {
            val size = (PinDp * density * if (kind == KIND_JOINT) 0.6f else 1f).toInt().coerceAtLeast(8)
            val bmp = createBitmap(size, size)
            val c = AndroidCanvas(bmp)
            val half = size / 2f
            val ring = size * 0.12f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            if (kind == KIND_JOINT) {
                paint.color = "#303129".toColorInt(); c.drawCircle(half, half, half, paint)
                paint.color = android.graphics.Color.WHITE; c.drawCircle(half, half, half - ring * 1.6f, paint)
                return bmp
            }
            paint.color = android.graphics.Color.WHITE; c.drawCircle(half, half, half, paint)
            paint.color = (if (kind == KIND_START) StartColor else EndColor).toColorInt()
            c.drawCircle(half, half, half - ring, paint)
            paint.color = android.graphics.Color.WHITE
            val g = size * 0.18f
            if (kind == KIND_START) {
                c.drawPath(Path().apply {
                    moveTo(half - g * 0.8f, half - g); lineTo(half + g * 1.1f, half); lineTo(half - g * 0.8f, half + g); close()
                }, paint)
            } else {
                c.drawRect(half - g * 0.85f, half - g * 0.85f, half + g * 0.85f, half + g * 0.85f, paint)
            }
            return bmp
        }
    }
}
