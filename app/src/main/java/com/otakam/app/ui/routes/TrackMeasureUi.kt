package com.otakam.app.ui.routes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.otakam.app.R
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.domain.geo.Format
import com.otakam.app.domain.geo.TrackMeasure
import com.otakam.app.domain.model.Sample
import com.otakam.app.ui.components.EditOverlay
import com.otakam.app.ui.components.MapBanner
import com.otakam.app.ui.components.MapBannerTone
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.measure.MeasureEnd
import com.otakam.app.ui.measure.MeasureFraming
import com.otakam.app.ui.measure.MeasureMode
import com.otakam.app.ui.measure.MeasureTrack
import com.otakam.app.ui.measure.TrackMeasureState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * La mesure sur trace, cote ecran (Luc, 2026-12-15, d'apres la maquette docs/test-mesure-trace.html,
 * preset "Ma proposition" retenu tel quel) :
 *
 * - [MeasureMapEffect] : la portion mesuree surlignee, les autres traces attenuees ;
 * - [MeasureHandlesLayer] : les pastilles A et B, qu'on fait glisser le long de la trace ;
 * - [MeasurePromptBar] : la bande qui demande A, puis B ;
 * - [MeasureSheet] : la feuille du resultat, et le cadrage qui garde la portion au-dessus d'elle ;
 * - [MeasureNotice] : "aucune trace ici", quand un tap ne tombe pres d'aucune.
 *
 * Les calculs sont dans `domain/geo/TrackMeasure` et `ui/measure` : ce fichier ne porte que ce qui se voit.
 */

/** Rayon d'une pastille A ou B : celui des pastilles de depart et d'arrivee de la retouche. */
internal val MeasureHandleRadius = 12.dp

/** Zone tactile d'une pastille : 48 dp, la cible de Material, centree sur le point. */
internal val MeasureHandleTouch = 48.dp

/** Marge laissee autour de la portion quand la carte se decale pour la montrer : le rayon des pastilles et un peu d'air. */
internal val MeasureFrameMargin = 28.dp

/** Bord gauche et droit a degager : les colonnes de boutons de la carte. */
internal val MeasureFrameSide = 64.dp

/** Haut a degager sous la barre de statut : la premiere rangee de boutons (menu, couches). */
internal val MeasureFrameTop = 64.dp

/** Temps pendant lequel "aucune trace ici" reste affiche. */
private const val NoticeMillis = 3_000L

/** Delai avant d'afficher la roue de lecture : une trace en cache repond avant, sans clignement. */
private const val ReadingSpinnerDelayMs = 150L

/** Ecart minimal entre deux envois de la portion a la carte pendant un glisser, en millisecondes. */
private const val HighlightThrottleMs = 50L

/** Points de la portion surlignee au plus, pendant un glisser : une trace entiere figerait l'ecran. */
private const val DragHighlightMaxPoints = 3_000

/** Points de la portion projetes pour le cadrage, et dessines dans le mini-profil. */
private const val FramingPoints = 400
private const val MiniProfilePoints = 160

// ---------------------------------------------------------------------------------------------------
// Carte
// ---------------------------------------------------------------------------------------------------

/**
 * Lit le segment mesure des que le depart est pose, et pose sur la carte la portion surlignee et
 * l'attenuation des autres traces.
 *
 * La trace mesuree s'allume des le premier point, ou des l'ouverture quand elle vient du profil : c'est
 * elle que le second tap visera. La portion, elle, n'apparait qu'avec B, et suit le doigt pendant qu'on
 * fait glisser une pastille - au plus toutes les [HighlightThrottleMs].
 */
@Composable
internal fun MeasureMapEffect(
    measure: TrackMeasureState,
    layers: List<LayerEntity>,
    controller: MapController,
    styleTick: Int,
    vm: MainViewModel,
) {
    val currentLayers by rememberUpdatedState(layers)
    val start = measure.start
    LaunchedEffect(start?.layerId, start?.trackIndex) {
        val point = start ?: return@LaunchedEffect
        if (measure.track?.matches(point) == true) return@LaunchedEffect
        val layer = currentLayers.firstOrNull { it.id == point.layerId } ?: return@LaunchedEffect
        val loaded = vm.loadMeasureTrack(layer, point.trackIndex)
        if (measure.active && loaded?.matches(measure.start) == true) measure.track = loaded
    }
    val litLayerId = if (measure.active) start?.layerId ?: measure.locked?.layerId else null
    LaunchedEffect(styleTick, litLayerId) {
        controller.setDimmedTracks(litLayerId != null, litLayerId?.let { "ly$it" })
    }
    LaunchedEffect(styleTick) {
        var placedColor: String? = null
        snapshotFlow { highlightInputs(measure) }
            .conflate()
            .collect { inputs ->
                val pieces = withContext(Dispatchers.Default) { inputs?.let(::highlightPieces) }.orEmpty()
                // La couleur ne se pose qu'a la creation du calque : une autre trace le recree.
                if (inputs?.color != placedColor) controller.setRouteHighlight(emptyList(), key = HighlightKey)
                controller.setRouteHighlight(pieces, key = HighlightKey, color = inputs?.color ?: "#000000")
                placedColor = inputs?.color
                delay(HighlightThrottleMs)
            }
    }
    DisposableEffect(controller) {
        onDispose {
            controller.setDimmedTracks(false, null)
            controller.setRouteHighlight(emptyList(), key = HighlightKey)
        }
    }
}

private const val HighlightKey = "measure"

private data class HighlightInputs(
    val samples: List<Sample>, val fromM: Double, val toM: Double, val color: String, val dragging: Boolean,
)

private fun highlightInputs(measure: TrackMeasureState): HighlightInputs? {
    if (measure.mode != MeasureMode.RESULT) return null
    val a = measure.start ?: return null
    val b = measure.end ?: return null
    val track = measure.currentTrack ?: return null
    return HighlightInputs(track.detailed, a.alongM, b.alongM, track.color, measure.dragging != null)
}

private fun highlightPieces(inputs: HighlightInputs): List<List<Pair<Double, Double>>> {
    val portion = TrackMeasure.slice(inputs.samples, inputs.fromM, inputs.toM)
    val drawn = if (inputs.dragging) thin(portion, DragHighlightMaxPoints) else portion
    return listOf(drawn.map { it.lon to it.lat })
}

/** Au plus [max] elements regulierement espaces, les deux bouts toujours gardes. */
private fun <T> thin(list: List<T>, max: Int): List<T> {
    if (list.size <= max || max < 2) return list
    val step = (list.size - 1).toDouble() / (max - 1)
    return List(max) { i -> list[(i * step).toInt().coerceAtMost(list.size - 1)] }
}

// ---------------------------------------------------------------------------------------------------
// Pastilles A et B
// ---------------------------------------------------------------------------------------------------

/**
 * Les pastilles A et B, posees sur la trace, et la roue de lecture a l'endroit touche.
 *
 * **On les fait glisser** une fois le resultat affiche : la pastille reste collee a la trace (le point
 * retenu est le projete du doigt sur le segment complet, cf. TrackMeasure.project), et les chiffres de la
 * feuille suivent. Pendant le choix des points, A n'est qu'un repere : les taps passent a travers, vers
 * la carte, qui attend B.
 */
@Composable
internal fun BoxWithConstraintsScope.MeasureHandlesLayer(
    measure: TrackMeasureState,
    controller: MapController,
    /** Deplacement de carte en cours : les pastilles suivent le terrain, image par image. */
    moveTick: Int,
) {
    if (!measure.active) return
    val density = LocalDensity.current
    val touchPx = with(density) { MeasureHandleTouch.roundToPx() }

    measure.reading?.let { (lon, lat) ->
        var shown by remember(lon, lat) { mutableStateOf(false) }
        LaunchedEffect(lon, lat) { delay(ReadingSpinnerDelayMs); shown = true }
        val at = remember(moveTick, lon, lat) { controller.screenOf(lon, lat) }
        if (shown && at != null) {
            val size = with(density) { 28.dp.roundToPx() }
            CircularProgressIndicator(
                Modifier.offset { IntOffset(at.x.toInt() - size / 2, at.y.toInt() - size / 2) }.size(28.dp)
                    .testTag("measure_reading"),
                strokeWidth = 3.dp,
            )
        }
    }

    val draggable = measure.mode == MeasureMode.RESULT
    listOf(MeasureEnd.A to measure.start, MeasureEnd.B to measure.end).forEach { (which, point) ->
        if (point == null) return@forEach
        val at = remember(moveTick, point) { controller.screenOf(point.lon, point.lat) } ?: return@forEach
        val label = stringResource(if (which == MeasureEnd.A) R.string.measure_handle_a else R.string.measure_handle_b)
        Box(
            Modifier
                .offset { IntOffset(at.x.toInt() - touchPx / 2, at.y.toInt() - touchPx / 2) }
                .size(MeasureHandleTouch)
                .semantics { contentDescription = label }
                .testTag(if (which == MeasureEnd.A) "measure_handle_a" else "measure_handle_b")
                .then(if (draggable) Modifier.pointerInput(which) { dragAlongTrack(which, measure, controller) } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            MeasureDot(which, enlarged = measure.dragging == which)
        }
    }
}

/** Le glisser d'une pastille : le doigt est suivi a l'ecran, et chaque position rabattue sur la trace. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.dragAlongTrack(
    which: MeasureEnd, measure: TrackMeasureState, controller: MapController,
) {
    var finger = Offset.Zero
    detectDragGestures(
        onDragStart = {
            val point = if (which == MeasureEnd.A) measure.start else measure.end
            val at = point?.let { controller.screenOf(it.lon, it.lat) }
            finger = if (at != null) Offset(at.x, at.y) else Offset.Zero
            measure.beginDrag(which)
        },
        onDragEnd = { measure.endDrag() },
        onDragCancel = { measure.endDrag() },
    ) { change, delta ->
        change.consume()
        finger += delta
        val track = measure.currentTrack ?: return@detectDragGestures
        val point = (if (which == MeasureEnd.A) measure.start else measure.end) ?: return@detectDragGestures
        val (lon, lat) = controller.lonLatAt(finger.x, finger.y) ?: return@detectDragGestures
        val projected = TrackMeasure.project(track.detailed, lon, lat) ?: return@detectDragGestures
        measure.move(which, point.copy(lon = projected.lon, lat = projected.lat, alongM = projected.alongM))
    }
}

/** Une pastille : la lettre blanche sur le vert du depart ou le rouge de l'arrivee, cerclee de blanc. */
@Composable
private fun MeasureDot(which: MeasureEnd, enlarged: Boolean) {
    val fill = Color((if (which == MeasureEnd.A) EditOverlay.StartColor else EditOverlay.EndColor).toColorInt())
    val radius = if (enlarged) MeasureHandleRadius + 3.dp else MeasureHandleRadius
    Box(
        Modifier.size(radius * 2)
            .shadow(3.dp, CircleShape)
            .background(fill, CircleShape)
            .border(2.5.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (which == MeasureEnd.A) "A" else "B", color = Color.White, fontWeight = FontWeight.SemiBold,
            fontSize = if (enlarged) 15.sp else 13.sp)
    }
}

// ---------------------------------------------------------------------------------------------------
// Bande de consigne
// ---------------------------------------------------------------------------------------------------

/**
 * La bande qui demande les points : l'etape (1/2, 2/2), ce qu'il faut toucher, la roue pendant la
 * lecture d'une longue trace, et "Changer A" une fois le depart pose. On la ferme en la touchant, comme
 * tous les bandeaux de la carte (cf. MapBanner) : cela referme la mesure.
 */
@Composable
internal fun BoxWithConstraintsScope.MeasurePromptBar(measure: TrackMeasureState, insets: MapInsetsState) {
    val start = measure.start
    val locked = measure.locked
    val text = when {
        measure.reading != null -> stringResource(R.string.measure_reading)
        start != null -> stringResource(R.string.measure_pick_end, start.layerName)
        locked != null -> stringResource(R.string.measure_pick_start_on, locked.layerName)
        else -> stringResource(R.string.measure_pick_start)
    }
    MapBanner(
        MapBannerTone.PROMPT,
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            .onGloballyPositioned { insets.measureBarPx = it.size.height }
            .testTag("measure_prompt"),
        onClose = { measure.close() },
    ) { fg ->
        Row(Modifier.fillMaxWidth().heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (start == null) "1/2" else "2/2",
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = fg,
                modifier = Modifier.background(fg.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            if (measure.reading != null) {
                Spacer(Modifier.width(10.dp))
                CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.dp)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, color = fg, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            if (start != null && measure.reading == null) {
                TextButton(onClick = { measure.changeStart() }, modifier = Modifier.testTag("measure_change_start")) {
                    Text(stringResource(R.string.measure_change_start),
                        color = MaterialTheme.colorScheme.inversePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    // Sa hauteur retombe a zero quand elle se retire : sans cela, l'echelle restait calee au-dessus d'une
    // barre disparue (cf. MapInsetsState.promptBarPx).
    DisposableEffect(Unit) { onDispose { insets.measureBarPx = 0 } }
}

// ---------------------------------------------------------------------------------------------------
// Feuille du resultat
// ---------------------------------------------------------------------------------------------------

/**
 * La feuille du resultat : la trace mesuree, la distance et la duree d'abord (ce qu'on lit en premier),
 * puis D+ et D- de A vers B, le kilometrage des deux points, le mini-profil de la portion, et "Nouvelle
 * mesure". Une place fixe, a portee du pouce : l'infobulle d'avant suivait la carte et pouvait se cacher.
 *
 * Elle porte aussi le CADRAGE (cf. MeasureFraming) : a son arrivee, et chaque fois qu'on lache une
 * pastille, la carte se decale juste assez pour que A, B et la portion tiennent au-dessus d'elle.
 */
@Composable
internal fun BoxWithConstraintsScope.MeasureSheet(
    measure: TrackMeasureState,
    layers: List<LayerEntity>,
    imperial: Boolean,
    insets: MapInsetsState,
    controller: MapController,
) {
    val a = measure.start ?: return
    val b = measure.end ?: return
    if (measure.mode != MeasureMode.RESULT) return
    DisposableEffect(Unit) {
        onDispose { insets.measureBarPx = 0; insets.measureSheetCoverTopPx = null }
    }
    val track = measure.currentTrack
    val layer = layers.firstOrNull { it.id == a.layerId }
    val stats = remember(track, a.alongM, b.alongM) {
        track?.let { TrackMeasure.stats(TrackMeasure.slice(it.profile, a.alongM, b.alongM), it.hasZ, it.hasTime) }
    }
    val meters = stats?.meters ?: measure.meters ?: 0.0
    MeasureFramingEffect(measure, insets, controller, viewWidthPx = constraints.maxWidth, viewHeightPx = constraints.maxHeight)

    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .onGloballyPositioned {
                insets.measureBarPx = it.size.height
                insets.measureSheetCoverTopPx = it.positionInRoot().y.toInt()
            }
            .shadow(8.dp, shape, clip = false)
            .background(colors.surface, shape)
            // La feuille garde ses touchers : un appui a cote d'un bouton ne doit pas tomber sur la carte,
            // ou il commencerait une nouvelle mesure sur la trace qui passe dessous.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false); waitForUpOrCancellation() } }
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag("measure_sheet"),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.measure_sheet_title), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val trackColor = runCatching { Color((track?.color ?: layer?.color ?: "#E8590C").toColorInt()) }
                        .getOrDefault(colors.primary)
                    Box(Modifier.size(width = 14.dp, height = 4.dp).background(trackColor, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(6.dp))
                    Text(a.layerName, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = { measure.swap() }, modifier = Modifier.testTag("measure_swap")) {
                Icon(Icons.Filled.SwapVert, stringResource(R.string.measure_swap))
            }
            IconButton(onClick = { measure.close() }, modifier = Modifier.testTag("measure_close")) {
                Icon(Icons.Filled.Close, stringResource(R.string.action_close))
            }
        }
        MeasureFigures(
            distance = Format.distance(meters, imperial),
            duration = stats?.seconds?.let { (if (stats.estimated) "~" else "") + Format.duration(it) },
            ascent = stats?.ascentM?.let { Format.elevation(it, imperial) },
            descent = stats?.descentM?.let { Format.elevation(it, imperial) },
            modifier = Modifier.padding(top = 4.dp, end = 6.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 8.dp)) {
            Text(pointLabel("A", a.alongM, imperial), style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(pointLabel("B", b.alongM, imperial), style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        }
        if (track != null && track.hasZ) MiniProfile(track, a.alongM, b.alongM, imperial)
        Text(stringResource(R.string.measure_drag_hint), style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp))
        OutlinedButton(onClick = { measure.restart() },
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, end = 6.dp).testTag("measure_new")) {
            Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.measure_new))
        }
    }
}

/** "A : km 5,6" : ou le point tombe sur la trace, pour se reperer sur un topo. */
@Composable
private fun pointLabel(letter: String, alongM: Double, imperial: Boolean): String {
    val value = if (imperial) alongM / 1609.344 else alongM / 1000.0
    val number = String.format(Locale.getDefault(), "%.1f", value)
    return stringResource(if (imperial) R.string.measure_point_mi else R.string.measure_point_km, letter, number)
}

/**
 * Les chiffres de la mesure, deux par ligne : distance et duree, puis montee et descente. A quatre sur une
 * ligne, "2,66 km" et "~1 h 48 min" n'avaient pas la place et perdaient leur unite.
 */
@Composable
internal fun MeasureFigures(
    distance: String, duration: String?, ascent: String?, descent: String?, modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatCell(stringResource(R.string.chip_distance), distance, "measure_distance")
            duration?.let { StatCell(stringResource(R.string.chip_duration), it, "measure_duration") }
        }
        if (ascent != null || descent != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ascent?.let { StatCell(stringResource(R.string.chip_ascent), it, "measure_ascent") }
            descent?.let { StatCell(stringResource(R.string.chip_descent), it, "measure_descent") }
        }
    }
}

/** Un chiffre : son nom a gauche, sa valeur a droite. La valeur ne se coupe jamais, c'est le nom qui cede. */
@Composable
private fun RowScope.StatCell(label: String, value: String, tag: String) {
    Row(
        Modifier.weight(1f)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            maxLines = 1, softWrap = false)
    }
}

/** Le profil de la portion, de A vers B : ou est la montee. Altitudes extremes en marge. */
@Composable
private fun MiniProfile(track: MeasureTrack, fromM: Double, toM: Double, imperial: Boolean) {
    val portion = remember(track, fromM, toM) { thin(TrackMeasure.slice(track.profile, fromM, toM), MiniProfilePoints) }
    if (portion.size < 2) return
    val low = portion.minOf { it.z }
    val high = portion.maxOf { it.z }
    val color = runCatching { Color(track.color.toColorInt()) }.getOrDefault(MaterialTheme.colorScheme.primary)
    val labelStyle = MaterialTheme.typography.labelSmall
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.fillMaxWidth().height(64.dp).padding(top = 4.dp, end = 6.dp).testTag("measure_profile")) {
        Canvas(Modifier.fillMaxSize()) {
            val length = portion.last().x.takeIf { it > 0.0 } ?: 1.0
            // Au moins 30 m d'amplitude : une portion presque plate ne doit pas se dessiner en dents de scie.
            val range = maxOf(30.0, high - low)
            val top = 4.dp.toPx()
            val usable = size.height - top
            fun yOf(z: Double) = (size.height - (z - low) / range * usable).toFloat()
            val line = Path().apply {
                portion.forEachIndexed { i, s ->
                    val x = (s.x / length * size.width).toFloat()
                    if (i == 0) moveTo(x, yOf(s.z)) else lineTo(x, yOf(s.z))
                }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(size.width, size.height); lineTo(0f, size.height); close()
            }
            drawPath(area, color.copy(alpha = 0.18f))
            drawPath(line, color, style = Stroke(width = 2.dp.toPx()))
        }
        Text(Format.elevation(high, imperial), style = labelStyle, color = labelColor, modifier = Modifier.align(Alignment.TopStart))
        Text(Format.elevation(low, imperial), style = labelStyle, color = labelColor, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/**
 * Le cadrage de la portion au-dessus de la feuille, a chaque demande (cf. TrackMeasureState.frameRequests).
 *
 * Attend que la feuille soit posee - sa hauteur n'est connue qu'a ce moment - et que le segment soit lu,
 * puis projette la portion a l'ecran et applique le plan de MeasureFraming : rien, un decalage minimal,
 * ou un recul pour tout cadrer.
 */
@Composable
private fun MeasureFramingEffect(
    measure: TrackMeasureState, insets: MapInsetsState, controller: MapController,
    viewWidthPx: Int, viewHeightPx: Int,
) {
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density)
    val marginPx = with(density) { MeasureFrameMargin.toPx() }
    val sidePx = with(density) { MeasureFrameSide.toPx() }
    val topPx = with(density) { MeasureFrameTop.toPx() }
    val request = measure.frameRequests
    LaunchedEffect(request) {
        if (request == 0) return@LaunchedEffect
        val sheetPx = snapshotFlow { insets.measureBarPx }.first { it > 0 }
        val track = snapshotFlow { measure.currentTrack }.first { it != null } ?: return@LaunchedEffect
        if (measure.dragging != null) return@LaunchedEffect
        val a = measure.start ?: return@LaunchedEffect
        val b = measure.end ?: return@LaunchedEffect
        val portion = withContext(Dispatchers.Default) {
            thin(TrackMeasure.slice(track.detailed, a.alongM, b.alongM), FramingPoints)
        }
        val screen = portion.mapNotNull { s -> controller.screenOf(s.lon, s.lat)?.let { it.x to it.y } }
        val area = MeasureFraming.Area(
            left = sidePx, top = statusBarPx + topPx,
            right = viewWidthPx - sidePx, bottom = viewHeightPx - sheetPx - marginPx,
        )
        when (val plan = MeasureFraming.plan(screen, area)) {
            MeasureFraming.Plan.Stay -> Unit
            is MeasureFraming.Plan.Pan -> controller.panByScreen(plan.dx, plan.dy)
            MeasureFraming.Plan.Fit -> controller.fitBoundsWithin(
                west = portion.minOf { it.lon }, south = portion.minOf { it.lat },
                east = portion.maxOf { it.lon }, north = portion.maxOf { it.lat },
                leftPx = area.left.toInt(), topPx = area.top.toInt(),
                rightPx = (viewWidthPx - area.right).toInt(), bottomPx = (viewHeightPx - area.bottom).toInt(),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------------
// Message
// ---------------------------------------------------------------------------------------------------

/** "Aucune trace ici" pendant [NoticeMillis], au-dessus de la bande ou de la feuille, avec une vibration breve. */
@Composable
internal fun BoxWithConstraintsScope.MeasureNotice(measure: TrackMeasureState, bottomPx: Int) {
    val haptic = LocalHapticFeedback.current
    var shown by remember { mutableIntStateOf(0) }
    val taps = measure.noTrackTaps
    LaunchedEffect(taps) {
        if (taps == 0) return@LaunchedEffect
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        shown = taps
        delay(NoticeMillis)
        if (shown == taps) shown = 0
    }
    if (shown == 0 || !measure.active) return
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    Text(
        stringResource(R.string.measure_no_track),
        color = colors.inverseOnSurface, style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.align(Alignment.BottomCenter)
            .padding(bottom = with(density) { bottomPx.toDp() } + 8.dp, start = 12.dp, end = 12.dp)
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .background(colors.inverseSurface, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("measure_notice"),
    )
}
