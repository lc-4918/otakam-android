package com.otakam.app.ui.tour

import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.otakam.app.R
import com.otakam.app.ui.components.BusySpinner
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/** Le voile autour de l'element montre : 65 % de noir, choix de Luc du 2026-12-22 (maquette). */
internal const val TourDimAlpha = 0.65f

/** Le contour de l'element montre : clair dans les deux themes, il se detache du voile. */
private val RingColor = Color(0xFFD5EC9C)

private val HolePadding = 6.dp
private val HoleCorner = 14.dp
private val BubbleGap = 14.dp
private val BubbleMaxWidth = 340.dp
private val BubbleSideMargin = 12.dp
private val TailSize = 16.dp

/** Pas entre deux lectures de la place de l'element montre : la bande glisse, la liste defile. */
private const val TargetPollMs = 50L

/** Au-dela, l'element n'est pas a l'ecran : la bulle se montre quand meme, on n'attend jamais dans le noir. */
private const val TargetWaitMs = 1_500L

/** Le temps de voir la ligne vierge apparaitre avant que la visite ne la remplisse. */
private const val FillDelayMs = 450L

/**
 * La visite en cours, posee par-dessus l'ecran : le voile, le trou autour de l'element montre, et la bulle.
 *
 * L'element reste celui de l'application, sous le voile : les touchers passent par le trou et par lui seul.
 */
@Composable
fun GuidedTourOverlay(tour: GuidedTourState) {
    val running = tour.running ?: return
    val step = tour.step ?: return
    val index = tour.stepIndex
    val context = LocalContext.current

    fun quit() {
        tour.quit()
        // Court : Android coupe un message a deux lignes.
        Toast.makeText(context, R.string.tour_quit_message, Toast.LENGTH_LONG).show()
    }
    BackHandler { quit() }

    // La visite se prepare : sa trace d'exemple s'importe, la carte se degage. Le rond d'attente de
    // l'application le dit, et rien ne se touche en attendant.
    val script = tour.script
    if (script == null) {
        Box(Modifier.fillMaxSize().blockTouches()) { BusySpinner() }
        return
    }

    // Le geste fait, on laisse voir ce qu'il change, puis la visite avance d'elle-meme.
    LaunchedEffect(running, index, script) {
        if (!script.advancesAlone(index)) return@LaunchedEffect
        snapshotFlow { script.progressed(index) }.first { it }
        delay(FillDelayMs.coerceAtMost(script.resultMs(index)))
        script.complete(index)
        delay(script.resultMs(index))
        tour.next()
    }

    key(running, index) {
        var target by remember { mutableStateOf<Rect?>(null) }
        var shown by remember { mutableStateOf(false) }
        var screen by remember { mutableStateOf(Rect.Zero) }
        LaunchedEffect(Unit) {
            var previous: Rect? = null
            var waitedMs = 0L
            while (true) {
                val current = tour.target?.let { tour.boundsOf(it) }?.intersect(screen)?.takeIf { !it.isEmpty }
                // Pose, et non en train de glisser : la bulle n'apparait qu'une fois l'element a sa place.
                if (tour.target == null || (current != null && current == previous) || waitedMs >= TargetWaitMs) shown = true
                if (shown) target = current
                previous = current
                delay(TargetPollMs)
                waitedMs += TargetPollMs
            }
        }
        val holePaddingPx = with(LocalDensity.current) { HolePadding.toPx() }
        val hole = target?.inflate(holePaddingPx)
        Box(Modifier.fillMaxSize().testTag("tour_overlay").onGloballyPositioned {
            tour.originOnScreen = it.positionOnScreen()
            screen = Rect(Offset.Zero, it.size.toSize())
        }) {
            Veil(hole, round = tour.target?.round == true)
            TouchBlocker(
                hole = hole,
                passes = !step.intercepted && !tour.showingResult,
                // Le resultat d'un geste se lit : un second appui, trop rapide, ne le fait pas disparaitre.
                onTap = { verticalFraction -> if (step.intercepted && !tour.showingResult) tour.perform(verticalFraction) },
            )
            // Le premier element met parfois un instant a se poser : l'attente se lit jusqu'a la premiere bulle.
            if (!shown && index == 0) BusySpinner()
            if (shown) PlacedBubble(hole) {
                TourBubble(
                    step = step, index = index, count = running.steps.size,
                    finishes = index == running.steps.lastIndex && (!script.hasGesture(index) || tour.showingResult),
                    showsHint = !tour.showingResult || script.advancesAlone(index),
                    onQuit = { quit() }, onExit = {
                        // Un choix de la visite, et non un abandon : elle est vue, et la carte revient sans message.
                        GuidedTourPrefs.markCompleted(context, running)
                        tour.quit()
                    }, onBack = { tour.previous() }, onNext = { tour.perform() },
                )
            }
        }
    }
}

/** Le voile et son trou, avec le contour et l'onde qui attirent l'oeil. */
@Composable
private fun Veil(hole: Rect?, round: Boolean) {
    val context = LocalContext.current
    val animated = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    // Lue dans le dessin seul : l'onde ne recompose rien.
    val wave = if (!animated) null else rememberInfiniteTransition(label = "tour_ring").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1_600, easing = FastOutSlowInEasing)), label = "tour_ring_wave",
    )
    Canvas(Modifier.fillMaxSize()) {
        val veil = Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, size)) }
        val corner = if (hole == null) 0f else if (round) hole.minDimension / 2 else minOf(HoleCorner.toPx(), hole.minDimension / 2)
        if (hole != null) veil.addRoundRect(RoundRect(hole, CornerRadius(corner)))
        drawPath(veil, Color.Black.copy(alpha = TourDimAlpha))
        if (hole == null) return@Canvas
        drawRoundRect(RingColor, hole.topLeft, hole.size, CornerRadius(corner), style = Stroke(2.dp.toPx()))
        val progress = wave?.value ?: return@Canvas
        val spread = 12.dp.toPx() * progress
        drawRoundRect(
            RingColor.copy(alpha = 0.7f * (1f - progress)), hole.topLeft - Offset(spread, spread),
            Size(hole.width + 2 * spread, hole.height + 2 * spread), CornerRadius(corner + spread), style = Stroke(3.dp.toPx()),
        )
    }
}

/**
 * Ce qui arrete les touchers : tout l'ecran, sauf le trou quand [passes]. Un toucher dans le trou qui ne passe
 * pas va a [onTap], avec sa hauteur dans l'element (0 en haut, 1 en bas).
 */
@Composable
private fun TouchBlocker(hole: Rect?, passes: Boolean, onTap: (Float) -> Unit) {
    if (hole == null) {
        Box(Modifier.fillMaxSize().blockTouches())
        return
    }
    Layout(
        content = {
            repeat(4) { Box(Modifier.blockTouches()) }
            if (!passes) Box(
                Modifier.testTag("tour_hole").pointerInput(onTap) {
                    detectTapGestures { position -> onTap((position.y / size.height).coerceIn(0f, 1f)) }
                },
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val left = hole.left.roundToInt().coerceIn(0, width)
        val right = hole.right.roundToInt().coerceIn(left, width)
        val top = hole.top.roundToInt().coerceIn(0, height)
        val bottom = hole.bottom.roundToInt().coerceIn(top, height)
        val placed = listOf(
            IntOffset(0, 0) to Constraints.fixed(width, top),
            IntOffset(0, bottom) to Constraints.fixed(width, height - bottom),
            IntOffset(0, top) to Constraints.fixed(left, bottom - top),
            IntOffset(right, top) to Constraints.fixed(width - right, bottom - top),
            IntOffset(left, top) to Constraints.fixed(right - left, bottom - top),
        )
        val placeables = measurables.mapIndexed { i, measurable -> measurable.measure(placed[i].second) }
        layout(width, height) { placeables.forEachIndexed { i, placeable -> placeable.place(placed[i].first) } }
    }
}

private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
}

/** Pose la bulle et sa pointe autour de [hole] (cf. [TourPlacement]). */
@Composable
private fun PlacedBubble(hole: Rect?, bubble: @Composable () -> Unit) {
    val density = LocalDensity.current
    val topInset = WindowInsets.statusBars.getTop(density)
    val bottomInset = WindowInsets.navigationBars.getBottom(density)
    val surface = MaterialTheme.colorScheme.surface
    Layout(content = {
        Box(Modifier.size(TailSize).rotate(45f).background(surface, RoundedCornerShape(3.dp)))
        bubble()
    }) { measurables, constraints ->
        val margin = BubbleSideMargin.roundToPx()
        val top = topInset + margin
        val bottom = constraints.maxHeight - bottomInset - margin
        val width = minOf(BubbleMaxWidth.roundToPx(), constraints.maxWidth - 2 * margin).coerceAtLeast(0)
        val tail = measurables[0].measure(Constraints())
        val body = measurables[1].measure(Constraints(minWidth = width, maxWidth = width, maxHeight = (bottom - top).coerceAtLeast(0)))
        val place = TourPlacement.bubble(
            hole, body.width, body.height, constraints.maxWidth, top, bottom,
            gap = BubbleGap.roundToPx(), sideMargin = margin, tailMargin = 28.dp.roundToPx(),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            if (place.side != TourPlacement.Side.OVER) {
                val edge = if (place.side == TourPlacement.Side.ABOVE) place.top + body.height else place.top
                tail.place(place.left + place.tailX - tail.width / 2, edge - tail.height / 2)
            }
            body.place(place.left, place.top)
        }
    }
}

@Composable
private fun TourBubble(
    step: TourStep, index: Int, count: Int,
    /** Suivant termine la visite. */
    finishes: Boolean,
    /** Le geste reste a faire : une fois son resultat a l'ecran, le demander encore tromperait. */
    showsHint: Boolean,
    onQuit: () -> Unit,
    /** S'arreter la, a une etape qui le propose (cf. [TourStep.offersExit]). */
    onExit: () -> Unit,
    onBack: () -> Unit, onNext: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        Modifier.testTag("tour_bubble").semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp), color = scheme.surface, contentColor = scheme.onSurface,
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(step.title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                IconButton(onClick = onQuit, modifier = Modifier.size(40.dp).testTag("tour_quit")) {
                    Icon(Icons.Filled.Close, stringResource(R.string.tour_quit), Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(end = 8.dp)) {
                Text(stringResource(step.text), style = MaterialTheme.typography.bodyMedium)
                if (showsHint && step.hint != null) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (step.showsGesture) {
                        Icon(Icons.Outlined.TouchApp, null, Modifier.size(20.dp), tint = scheme.primary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(step.hint), style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold, color = scheme.primary)
                }
            }
            if (step.offersExit) Column(Modifier.padding(top = 12.dp, end = 8.dp)) {
                Button(onClick = onNext, modifier = Modifier.fillMaxWidth().testTag("tour_next")) {
                    Text(stringResource(R.string.tour_perso_ask_continue))
                }
                OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth().testTag("tour_exit"),
                    colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                    Text(stringResource(R.string.tour_perso_ask_exit))
                }
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.tour_step_progress, index + 1, count), Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                if (index > 0) TextButton(onClick = onBack, modifier = Modifier.testTag("tour_back")) {
                    Text(stringResource(R.string.action_back))
                }
                if (!step.offersExit) Button(onClick = onNext, modifier = Modifier.testTag("tour_next")) {
                    Text(stringResource(if (finishes) R.string.edit_finish else R.string.action_next))
                }
            }
        }
    }
}
