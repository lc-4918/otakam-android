package com.otakam.app.elevation

import android.graphics.BitmapFactory
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/** Un endroit dont on cherche l'altitude. Un couple nomme plutot qu'un `Pair` : lon/lat s'inversent d'un
 *  service a l'autre, et c'est la faute la plus facile a commettre ici. */
data class LonLat(val lon: Double, val lat: Double)

/**
 * Les altitudes du monde, lues dans les tuiles Terrain Tiles d'AWS : celles-la memes qui dessinent le relief ombre.
 *
 * Elles remplacent OpenTopography, dont les conditions interdisent de livrer une cle dans une application et tout usage
 * commercial sans cle Entreprise (lues le 2026-12-23). Celles-ci sont publiques, sans cle, et leurs sources sont deja
 * citees avec le relief.
 *
 * Une tuile est une image de 256 pixels de cote au codage "terrarium" : altitude = rouge * 256 + vert + bleu / 256 - 32768.
 */
object TerrainTiles {
    const val DEFAULT_URL = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"
    const val TILE_SIZE = 256

    /**
     * Les zooms essayes, du plus fin au plus large. Au 12, un pixel fait environ 27 m a 45 degres de latitude : le pas
     * des modeles de terrain mondiaux, au-dela duquel une tuile n'apporte plus rien hors des pays mieux couverts.
     */
    val ZOOMS = listOf(12, 11)

    /** Tuiles qu'on s'autorise pour un import, une centaine de kilo-octets chacune. */
    const val MAX_TILES = 64

    /**
     * En dessous, c'est le fond de la mer et non un terrain : ces tuiles portent la bathymetrie, et un pont ou un bac
     * y plongerait de plusieurs centaines de metres. Les polders (-7 m) restent. Le prix : les rares terres plus
     * basses, comme les rives de la mer Morte, sont rendues a zero.
     */
    private const val LOWEST_LAND_METERS = -15.0

    data class Tile(val zoom: Int, val x: Int, val y: Int)

    /** Altitudes d'une tuile, ligne par ligne depuis le nord-ouest. */
    class Heights(private val meters: FloatArray) {
        init { require(meters.size == TILE_SIZE * TILE_SIZE) }

        /**
         * L'altitude au point ([column], [row]), en pixels depuis le coin nord-ouest, entre les quatre pixels voisins.
         * La valeur d'un pixel est celle de son centre. Au bord, le pixel du bord vaut pour son voisin absent : moins
         * d'un demi-pixel d'ecart, contre une tuile de plus a telecharger.
         */
        fun sample(column: Double, row: Double): Double {
            val last = (TILE_SIZE - 1).toDouble()
            val x = (column - 0.5).coerceIn(0.0, last)
            val y = (row - 0.5).coerceIn(0.0, last)
            val left = floor(x).toInt().coerceAtMost(TILE_SIZE - 2)
            val top = floor(y).toInt().coerceAtMost(TILE_SIZE - 2)
            fun at(c: Int, r: Int) = meters[r * TILE_SIZE + c].toDouble().let { if (it < LOWEST_LAND_METERS) 0.0 else it }
            val north = at(left, top) + (at(left + 1, top) - at(left, top)) * (x - left)
            val south = at(left, top + 1) + (at(left + 1, top + 1) - at(left, top + 1)) * (x - left)
            return north + (south - north) * (y - top)
        }
    }

    /** L'adresse d'une tuile. Un gabarit sans jeton (une adresse d'un ancien service) laisse la place au defaut. */
    fun url(template: String, tile: Tile): String =
        (if (listOf("{z}", "{x}", "{y}").all { it in template }) template else DEFAULT_URL)
            .replace("{z}", tile.zoom.toString()).replace("{x}", tile.x.toString()).replace("{y}", tile.y.toString())

    private fun pixelColumn(lon: Double, zoom: Int): Double = (lon + 180.0) / 360.0 * TILE_SIZE * (1 shl zoom)

    private fun pixelRow(lat: Double, zoom: Int): Double {
        val radians = Math.toRadians(lat.coerceIn(-85.05, 85.05))
        return (1.0 - ln(tan(radians) + 1.0 / kotlin.math.cos(radians)) / PI) / 2.0 * TILE_SIZE * (1 shl zoom)
    }

    fun tileOf(point: LonLat, zoom: Int): Tile {
        val last = (1 shl zoom) - 1
        return Tile(
            zoom,
            floor(pixelColumn(point.lon, zoom) / TILE_SIZE).toInt().coerceIn(0, last),
            floor(pixelRow(point.lat, zoom) / TILE_SIZE).toInt().coerceIn(0, last),
        )
    }

    /** L'altitude de [point] dans sa tuile [tile]. */
    fun elevationAt(point: LonLat, tile: Tile, heights: Heights): Double = heights.sample(
        pixelColumn(point.lon, tile.zoom) - tile.x * TILE_SIZE, pixelRow(point.lat, tile.zoom) - tile.y * TILE_SIZE,
    )

    /**
     * Les points de [points] (leurs rangs), par tuile a telecharger, au zoom le plus fin qui tienne dans [MAX_TILES].
     * Null si meme le plus large n'y tient pas : on renonce alors avant la premiere requete.
     */
    fun plan(points: List<LonLat>): Map<Tile, List<Int>>? =
        ZOOMS.firstNotNullOfOrNull { zoom ->
            points.indices.groupBy { tileOf(points[it], zoom) }.takeIf { it.size <= MAX_TILES }
        }

    fun metersOf(pixel: Int): Float =
        ((pixel shr 16 and 0xFF) * 256 + (pixel shr 8 and 0xFF)) + (pixel and 0xFF) / 256f - 32768f

    /** Les altitudes d'une tuile recue, ou null si ce n'est pas une image de la taille attendue. */
    fun decode(png: ByteArray): Heights? {
        val bitmap = BitmapFactory.decodeByteArray(png, 0, png.size) ?: return null
        if (bitmap.width != TILE_SIZE || bitmap.height != TILE_SIZE) return null
        val pixels = IntArray(TILE_SIZE * TILE_SIZE)
        bitmap.getPixels(pixels, 0, TILE_SIZE, 0, 0, TILE_SIZE, TILE_SIZE)
        bitmap.recycle()
        return Heights(FloatArray(pixels.size) { metersOf(pixels[it]) })
    }
}
