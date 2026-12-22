package com.otakam.app.ui.tour

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp

private const val ThumbnailWidth = 96f

private val TrackColor = Color(0xFFD0532F)
private val RecordColor = Color(0xFFB3261E)
private val PositionColor = Color(0xFF2F6FC9)

/** Un bout d'ecran stylise par visite, dessine dans un cadre de 96 x 68 (maquette docs/test-visites-guidees.html). */
@Composable
internal fun TourThumbnail(tour: GuidedTour, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val textMeasurer = rememberTextMeasurer()
    val letterStyle = MaterialTheme.typography.labelSmall.copy(color = scheme.onPrimary, fontWeight = FontWeight.Bold)
    val colors = ThumbnailColors(
        primary = scheme.primary, onPrimary = scheme.onPrimary, container = scheme.primaryContainer, surface = scheme.surface,
        high = scheme.surfaceContainerHigh, ink = scheme.onSurface, bar = scheme.outlineVariant,
        land = if (dark) Color(0xFF2A3022) else Color(0xFFE4EAD3),
        wood = if (dark) Color(0xFF333D28) else Color(0xFFCDDAB4),
        water = if (dark) Color(0xFF2F4A5B) else Color(0xFFA9C7DC),
    )
    Canvas(modifier) {
        // Le texte se mesure en sp : ramene ici au pixel, il suit l'echelle du dessin et non celle de la police.
        val letters = letterStyle.copy(fontSize = (8f / (density * fontScale)).sp, lineHeight = (8f / (density * fontScale)).sp)
        scale(size.width / ThumbnailWidth, Offset.Zero) { ThumbnailScope(this, colors, textMeasurer, letters).draw(tour) }
    }
}

private class ThumbnailColors(
    val primary: Color, val onPrimary: Color, val container: Color, val surface: Color, val high: Color, val ink: Color,
    val bar: Color, val land: Color, val wood: Color, val water: Color,
)

private class ThumbnailScope(
    private val scope: DrawScope, private val colors: ThumbnailColors, private val textMeasurer: TextMeasurer, private val letters: TextStyle,
) {
    fun draw(tour: GuidedTour) = when (tour) {
        GuidedTour.ROUTE_PLANNER -> routePlanner()
        GuidedTour.LIBRARY -> library()
        GuidedTour.TRACK -> track()
        GuidedTour.WAYPOINT -> waypoint()
        GuidedTour.BASEMAP -> basemap()
        GuidedTour.HYBRID_MAP -> hybridMap()
        GuidedTour.DOWNLOAD_AREA -> downloadArea()
        GuidedTour.DOWNLOAD_ALONG_TRACK -> downloadAlongTrack()
        GuidedTour.FOLLOW_TRACK -> followTrack()
        GuidedTour.RECORDING -> recording()
        GuidedTour.PERSONALIZE -> personalize()
        GuidedTour.FIND_TOURS -> Unit // hors de la liste, donc sans miniature
    }

    private fun routePlanner() {
        ground()
        line("M16 52Q28 22 48 34T80 14")
        dot(16f, 52f, "A"); dot(48f, 34f, "1"); dot(80f, 14f, "B")
    }

    private fun library() {
        box(0f, 0f, 96f, 68f, colors.high, 0f)
        listOf(TrackColor to 44f, PositionColor to 34f, Color(0xFF8A4FB0) to 50f).forEachIndexed { row, (color, width) ->
            val top = row * 19f
            box(8f, 7f + top, 80f, 15f)
            line("M14 ${17 + top}l5-5 5 4 4-4", color)
            bar(36f, 12f + top, width)
        }
    }

    private fun track() {
        ground()
        line("M6 24Q30 4 50 18T92 10", TrackColor)
        box(0f, 34f, 96f, 34f, colors.surface, 0f)
        val profile = "M6 64V56L22 46 34 52 52 39 68 50 90 44V64Z"
        fill(profile, colors.container); stroke(profile, colors.primary, 2f); stroke("M52 37V64", colors.ink, 1.5f)
        circle(52f, 39f, 3f, colors.ink)
    }

    private fun waypoint() {
        ground()
        box(26f, 5f, 62f, 40f, colors.surface, 6f); box(30f, 9f, 54f, 18f, colors.water, 3f)
        fill("M30 27l14-11 10 8 9-6 21 9z", colors.primary)
        bar(31f, 32f, 34f, colors.ink); bar(31f, 38f, 46f)
        fill("M16 62c-7-8-9-11-9-15a9 9 0 0 1 18 0c0 4-2 7-9 15z", TrackColor)
        circle(16f, 47f, 3f, Color.White)
    }

    private fun basemap() {
        ground()
        fill("M44 0H96V68H58Z", Color(0xFF7D8B6A))
        stroke("M60 0Q80 24 66 44T84 68M44 20Q70 14 96 26", Color(0xFF5E6C4C), 5f)
        stroke("M44 0L58 68", colors.surface, 3f)
        box(70f, 6f, 20f, 20f, colors.primary, 10f)
        stroke("M80 10l7 4-7 4-7-4zM73 18l7 4 7-4", colors.onPrimary, 1.5f)
    }

    private fun hybridMap() {
        box(0f, 0f, 96f, 68f, colors.high, 0f)
        slab(33, colors.wood); slab(8, colors.surface.copy(alpha = 0.6f))
        line("M28 21q12-8 20 0t20-2", TrackColor)
    }

    private fun downloadArea() {
        ground()
        box(20f, 12f, 56f, 42f, colors.container.copy(alpha = 0.45f), 0f)
        stroke("M20 12H76V54H20Z", colors.primary, 2.5f)
        for (x in listOf(20f, 76f)) for (y in listOf(12f, 54f)) circle(x, y, 4f, colors.primary, colors.surface)
        stroke("M48 22v18M40 33l8 8 8-8", colors.primary, 4f)
    }

    private fun downloadAlongTrack() {
        val path = "M10 56Q30 18 50 34T88 12"
        ground()
        stroke(path, colors.container.copy(alpha = 0.85f), 22f); line(path, TrackColor)
        box(66f, 42f, 24f, 20f, colors.primary, 10f)
        stroke("M78 46v9M74 52l4 4 4-4", colors.onPrimary, 2f)
    }

    private fun followTrack() {
        ground()
        line("M4 38Q26 6 48 22T92 6", TrackColor)
        circle(48f, 22f, 10f, PositionColor.copy(alpha = 0.25f)); circle(48f, 22f, 5.5f, PositionColor, Color.White, 2f)
        box(0f, 44f, 96f, 24f, colors.surface, 0f)
        for (x in listOf(6f, 38f, 70f)) { bar(x, 50f, 20f, colors.ink); bar(x, 58f, 14f) }
    }

    private fun recording() {
        ground()
        line("M8 54Q24 20 46 32T66 24", RecordColor)
        circle(66f, 24f, 5.5f, PositionColor, Color.White, 2f)
        circle(78f, 52f, 11f, colors.surface); circle(78f, 52f, 6f, RecordColor)
    }

    /** Les boutons de la carte a gauche, leurs interrupteurs a droite : deux allumes, un eteint. */
    private fun personalize() {
        ground()
        box(36f, 0f, 60f, 68f, colors.surface, 0f)
        listOf(true, true, false).forEachIndexed { row, on ->
            val top = row * 20f
            circle(18f, 14f + top, 7.5f, if (on) colors.primary else colors.surface)
            bar(43f, 12f + top, 24f, colors.ink)
            box(74f, 9f + top, 16f, 10f, if (on) colors.primary else colors.bar, 5f)
            circle(if (on) 85f else 79f, 14f + top, 3.5f, if (on) colors.onPrimary else colors.surface)
        }
    }

    private fun ground() {
        box(0f, 0f, 96f, 68f, colors.land, 0f)
        fill("M0 40Q24 28 50 42T96 34V68H0Z", colors.wood)
        stroke("M70 0Q58 20 78 38T86 68", colors.water, 4f)
    }

    private fun path(data: String) = PathParser().parsePathString(data).toPath()
    private fun fill(data: String, color: Color) = scope.drawPath(path(data), color)
    private fun stroke(data: String, color: Color, width: Float) =
        scope.drawPath(path(data), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    private fun line(data: String, color: Color = colors.primary) = stroke(data, color, 3.5f)
    private fun box(x: Float, y: Float, width: Float, height: Float, color: Color = colors.surface, radius: Float = 4f) =
        scope.drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(radius))
    private fun bar(x: Float, y: Float, width: Float, color: Color = colors.bar) = box(x, y, width, 4f, color, 2f)

    private fun slab(top: Int, color: Color) {
        val shape = "M48 ${top}l32 13-32 13-32-13z"
        fill(shape, color); stroke(shape, colors.surface, 1.5f)
    }

    private fun circle(x: Float, y: Float, radius: Float, color: Color, edge: Color? = null, edgeWidth: Float = 1.5f) {
        scope.drawCircle(color, radius, Offset(x, y))
        if (edge != null) scope.drawCircle(edge, radius, Offset(x, y), style = Stroke(edgeWidth))
    }

    private fun dot(x: Float, y: Float, letter: String) {
        circle(x, y, 7f, colors.primary, colors.surface)
        val measured = textMeasurer.measure(letter, letters)
        scope.drawText(measured, topLeft = Offset(x - measured.size.width / 2f, y - measured.size.height / 2f))
    }
}
