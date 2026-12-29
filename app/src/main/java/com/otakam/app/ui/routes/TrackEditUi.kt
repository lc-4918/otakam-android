package com.otakam.app.ui.routes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.otakam.app.R
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.repo.OtakamRepository
import com.otakam.app.domain.geo.Format
import com.otakam.app.domain.geo.TrackEdit
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.ui.components.EditOverlay
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.edit.CutBubblePlacement
import com.otakam.app.ui.edit.EditTool
import com.otakam.app.ui.edit.JoinBridge
import com.otakam.app.ui.edit.RoutedPreview
import com.otakam.app.ui.edit.SegmentRef
import com.otakam.app.ui.edit.TrackEditState
import com.otakam.app.ui.settings.DisciplineMenu
import com.otakam.app.ui.settings.routingProfileIcon
import com.otakam.app.ui.settings.routingProfileShortLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

/**
 * La retouche d'une trace, cote ecran (Luc, 2026-12-15, d'apres la maquette docs/test-retouche-traces.html) :
 *
 * - [TrackEditMapEffect] lit ce que l'apercu demande (geometrie de la trace choisie, couleur du futur
 *   morceau, trace voisine a proposer, chemin de la jonction) et le pose sur la carte ;
 * - [CutHandleLayer] : les ciseaux, poignee posee sur la trace qu'on fait glisser le long d'elle ;
 * - [TrackEditSheet] : la feuille du bas, qui porte au meme endroit les outils, la consigne et les
 *   boutons - a portee du pouce, la ou le regard est deja ;
 * - [TrackEditNotice] : le bandeau "fait, Annuler" au-dessus d'elle.
 *
 * Les calculs, eux, sont dans `domain/geo/TrackEdit` et `ui/edit` : ce fichier ne porte que ce qui se voit.
 */

/*
 * Bulle des ciseaux. Sa POINTE vise la poignee, le corps se tenant a cote - au-dessus, en dessous, a
 * gauche ou a droite selon ce que la trace laisse libre (cf. CutBubblePlacement) : c'est la seule facon
 * de designer un endroit sans le masquer.
 */
internal val CutBubbleWidth = 30.dp

internal val CutBubbleHeight = 28.dp

internal val CutTailHeight = 8.dp

internal val CutTailWidth = 11.dp

/** Air laisse autour de la bulle quand la carte se decale pour la degager. */
internal val CutBubbleMargin = 12.dp

/** Rayon de la poignee posee sur le point de coupe : assez grande pour se voir sous le doigt qui arrive. */
internal val CutHandleRadius = 11.dp

/** Zone tactile de la poignee : 48 dp, la cible de Material, centree sur le point. */
internal val CutHandleTouch = 48.dp

/** Hauteur d'un outil de la feuille : icone, libelle, et la cible que demande un pouce gante. */
internal val EditTabHeight = 56.dp

/** Temps pendant lequel le bandeau "fait, Annuler" reste a l'ecran. */
internal const val EditNoticeMillis = 6_000L

/** Ecart minimal entre deux envois de l'apercu a la carte pendant un glisser, en millisecondes. */
private const val LivePreviewThrottleMs = 50L

/**
 * Marqueur de coupe : les ciseaux dans une bulle dont la pointe vise le point de coupe.
 *
 * Pose par son coin haut-gauche (cf. son appelant).
 */
@Composable
internal fun CutMarkerBubble(
    side: CutBubblePlacement.Side, bg: Color, fg: Color, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    // La pointe change de cote AVEC le cote retenu : bulle en haut, elle descend de son bord bas ; bulle a
    // droite, elle part de son bord gauche.
    val shape = remember(density, side) {
        val tail = with(density) { CutTailHeight.toPx() }
        val tailW = with(density) { CutTailWidth.toPx() }
        val radius = with(density) { 8.dp.toPx() }
        GenericShape { size, _ ->
            val left = if (side == CutBubblePlacement.Side.RIGHT) tail else 0f
            val top = if (side == CutBubblePlacement.Side.BOTTOM) tail else 0f
            val right = size.width - if (side == CutBubblePlacement.Side.LEFT) tail else 0f
            val bottom = size.height - if (side == CutBubblePlacement.Side.TOP) tail else 0f
            addRoundRect(RoundRect(Rect(left, top, right, bottom), CornerRadius(radius, radius)))
            val cx = (left + right) / 2
            val cy = (top + bottom) / 2
            when (side) {
                CutBubblePlacement.Side.TOP -> {
                    moveTo(cx - tailW / 2, bottom); lineTo(cx, size.height); lineTo(cx + tailW / 2, bottom)
                }
                CutBubblePlacement.Side.BOTTOM -> {
                    moveTo(cx - tailW / 2, top); lineTo(cx, 0f); lineTo(cx + tailW / 2, top)
                }
                CutBubblePlacement.Side.LEFT -> {
                    moveTo(right, cy - tailW / 2); lineTo(size.width, cy); lineTo(right, cy + tailW / 2)
                }
                CutBubblePlacement.Side.RIGHT -> {
                    moveTo(left, cy - tailW / 2); lineTo(0f, cy); lineTo(left, cy + tailW / 2)
                }
            }
            close()
        }
    }
    val horizontal = side == CutBubblePlacement.Side.LEFT || side == CutBubblePlacement.Side.RIGHT
    Box(
        modifier
            .size(
                width = CutBubbleWidth + if (horizontal) CutTailHeight else 0.dp,
                height = CutBubbleHeight + if (horizontal) 0.dp else CutTailHeight,
            )
            .shadow(3.dp, shape)
            // Les couleurs des boutons poses sur la carte : la bulle est un ornement de carte comme eux.
            .background(bg, shape)
            .padding(
                start = if (side == CutBubblePlacement.Side.RIGHT) CutTailHeight else 0.dp,
                top = if (side == CutBubblePlacement.Side.BOTTOM) CutTailHeight else 0.dp,
                end = if (side == CutBubblePlacement.Side.LEFT) CutTailHeight else 0.dp,
                bottom = if (side == CutBubblePlacement.Side.TOP) CutTailHeight else 0.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.ContentCut, null, Modifier.size(16.dp), tint = fg)
    }
}

// ---------------------------------------------------------------------------------------------------
// Apercu sur la carte
// ---------------------------------------------------------------------------------------------------

/**
 * Ce que l'apercu demande, lu en arriere-plan, et pose sur la carte.
 *
 * - la geometrie de la trace choisie, relue a chaque changement de sa couche (une retouche la reecrit),
 *   les ciseaux et la selection se reprojetant aussitot dessus ;
 * - la couleur que prendra le second morceau d'une coupe ;
 * - la trace voisine a proposer pour une jonction, et la geometrie du second morceau ;
 * - le chemin de liaison, demande au moteur d'itineraire quand on choisit une discipline.
 *
 * Deux sources sur la carte (cf. MapController.setEditOverlay et setEditPreview) : la trace choisie, posee
 * une fois ; et ce qui suit le doigt, renvoye au plus toutes les [LivePreviewThrottleMs] pendant un
 * glisser - renvoyer une trace de dix mille points a chaque image figerait l'ecran.
 */
@Composable
internal fun TrackEditMapEffect(
    edit: TrackEditState,
    layers: List<LayerEntity>,
    defaultProfile: RoutingProfile,
    controller: MapController,
    styleTick: Int,
    vm: MainViewModel,
) {
    val currentLayers by rememberUpdatedState(layers)
    val selected = edit.selection?.let { s -> layers.firstOrNull { it.id == s.layerId } }
    // La trace choisie a disparu (supprimee, masquee depuis le menu) : rien a retoucher.
    LaunchedEffect(edit.selection?.layerId, selected == null) {
        if (edit.selection != null && selected == null) edit.clearSelection()
    }
    LaunchedEffect(selected) {
        if (selected == null) { edit.geometry = emptyList(); edit.geometryLayerId = null; return@LaunchedEffect }
        val lines = vm.trackLines(selected)
        edit.geometry = lines
        edit.geometryLayerId = selected.id
        edit.refreshHits(selected.id, lines)
    }
    val secondLayer = edit.second?.let { s -> layers.firstOrNull { it.id == s.layerId } }
    LaunchedEffect(secondLayer) {
        if (secondLayer == null) { edit.secondGeometry = emptyList(); edit.secondGeometryLayerId = null; return@LaunchedEffect }
        edit.secondGeometry = vm.trackLines(secondLayer)
        edit.secondGeometryLayerId = secondLayer.id
    }
    val cutLayer = edit.cut?.let { c -> layers.firstOrNull { it.id == c.layerId } }
    LaunchedEffect(cutLayer?.id, cutLayer?.folderId, layers.size) {
        edit.partColor = cutLayer?.let { vm.nextPartColor(it) }
    }
    // Proposition d'office du second morceau : la trace la plus proche, sans attendre qu'on la cherche.
    LaunchedEffect(edit.tool, edit.first) {
        val first = edit.first ?: return@LaunchedEffect
        if (edit.tool != EditTool.JOIN) return@LaunchedEffect
        val layer = currentLayers.firstOrNull { it.id == first.layerId } ?: return@LaunchedEffect
        val candidate = vm.nearestJoinCandidate(layer, first.segment)
        val name = candidate?.let { c -> currentLayers.firstOrNull { it.id == c.key }?.name }
        edit.suggestSecond(candidate?.let { c -> name?.let { SegmentRef(c.key, it, c.segment) } })
    }
    // Le chemin de liaison n'est demande qu'une fois ce mode choisi : c'est un appel reseau.
    val joinProfile = edit.joinProfile(trackProfile(layers.firstOrNull { it.id == edit.first?.layerId }, defaultProfile))
    LaunchedEffect(edit.joinBridge, edit.first, edit.second, joinProfile) {
        val first = edit.first; val second = edit.second
        if (edit.joinBridge != JoinBridge.ROUTED || first == null || second == null) {
            edit.routed = null; return@LaunchedEffect
        }
        val la = currentLayers.firstOrNull { it.id == first.layerId }
        val lb = currentLayers.firstOrNull { it.id == second.layerId }
        if (la == null || lb == null) { edit.routed = null; return@LaunchedEffect }
        edit.routed = RoutedPreview.Loading
        val bridge = vm.routedBridge(la, first.segment, lb, second.segment, joinProfile)
        edit.routed = if (bridge != null) RoutedPreview.Ready(bridge) else RoutedPreview.Failed
    }

    // La trace choisie, et la seconde d'une jonction : leur sens, leurs extremites.
    LaunchedEffect(styleTick) {
        snapshotFlow { staticOverlayInputs(edit) }
            .collect { inputs ->
                val overlay = withContext(Dispatchers.Default) { inputs?.let(::staticOverlay) }
                controller.setEditOverlay(overlay)
            }
    }
    // Ce qui suit le doigt : le second morceau de la coupe, la jonction.
    LaunchedEffect(styleTick) {
        snapshotFlow { liveOverlayInputs(edit) }
            .conflate()
            .collect { inputs ->
                val overlay = withContext(Dispatchers.Default) { inputs?.let(::liveOverlay) }
                controller.setEditPreview(overlay)
                delay(LivePreviewThrottleMs)
            }
    }
    DisposableEffect(controller) {
        onDispose { controller.setEditOverlay(null); controller.setEditPreview(null) }
    }
}

/** Les segments de la couche d'un morceau, s'ils sont lus. */
private fun linesOf(edit: TrackEditState, layerId: Long): List<List<TrackPoint>>? = when (layerId) {
    edit.geometryLayerId -> edit.geometry
    edit.secondGeometryLayerId -> edit.secondGeometry
    else -> null
}

private data class StaticInputs(val lines: List<List<TrackPoint>>)

private fun staticOverlayInputs(edit: TrackEditState): StaticInputs? {
    if (!edit.open) return null
    val selection = edit.selection ?: return null
    val own = edit.geometryFor(selection.layerId) ?: return null
    val second = edit.second
    val other = second?.takeIf { it.layerId != selection.layerId }
        ?.let { s -> linesOf(edit, s.layerId)?.getOrNull(s.segment) }
    return StaticInputs(own + listOfNotNull(other))
}

private fun staticOverlay(inputs: StaticInputs): EditOverlay {
    val drawn = inputs.lines.filter { it.size >= 2 }
    return EditOverlay(
        directionLines = drawn,
        starts = drawn.map { it.first() },
        ends = drawn.map { it.last() },
    )
}

private data class LiveInputs(
    val cutLines: List<List<TrackPoint>>?, val cutHit: TrackEdit.Hit?, val partColor: String?,
    val first: List<TrackPoint>?, val second: List<TrackPoint>?, val bridge: JoinBridge,
    val routed: RoutedPreview?, val bridgeColor: String,
)

private fun liveOverlayInputs(edit: TrackEditState): LiveInputs? {
    if (!edit.open) return null
    val cut = edit.cut
    val first = edit.first
    val second = edit.second
    if (cut == null && (first == null || second == null)) return null
    return LiveInputs(
        cutLines = cut?.let { edit.geometryFor(it.layerId) },
        cutHit = cut?.hit,
        partColor = edit.partColor,
        first = first?.let { f -> linesOf(edit, f.layerId)?.getOrNull(f.segment) },
        second = second?.let { s -> linesOf(edit, s.layerId)?.getOrNull(s.segment) },
        bridge = edit.joinBridge,
        routed = edit.routed,
        bridgeColor = "#E8590C",
    )
}

private fun liveOverlay(inputs: LiveInputs): EditOverlay {
    val part = if (inputs.cutLines != null && inputs.cutHit != null && inputs.partColor != null)
        TrackEdit.splitAtHit(inputs.cutLines, inputs.cutHit)?.second.orEmpty() else emptyList()
    val ends = if (inputs.first != null && inputs.second != null) TrackEdit.joinPoints(inputs.first, inputs.second) else null
    val bridge = when {
        ends == null -> emptyList()
        inputs.bridge == JoinBridge.STRAIGHT -> listOf(ends.first, ends.second)
        inputs.routed is RoutedPreview.Ready -> listOf(ends.first) + inputs.routed.points + ends.second
        else -> emptyList()
    }
    return EditOverlay(
        partLines = part,
        partColor = inputs.partColor ?: "#2F9E44",
        bridge = bridge,
        bridgeColor = inputs.bridgeColor,
        bridgeEnds = ends?.toList().orEmpty(),
    )
}

// ---------------------------------------------------------------------------------------------------
// Ciseaux
// ---------------------------------------------------------------------------------------------------

/**
 * Les ciseaux : une poignee posee sur le point de coupe, et la bulle qui la designe.
 *
 * **On les fait glisser.** Le doigt tire la poignee, qui reste collee a la trace : le point retenu est le
 * projete du doigt sur la geometrie complete (cf. TrackEdit.locate). Viser a nouveau au doigt pres, sur
 * une trace qui se croise elle-meme, etait le seul moyen d'ajuster ; un tap ailleurs sur la trace reste
 * le moyen d'un grand saut.
 *
 * Le COTE de la bulle ne se recalcule pas pendant le geste (elle tremblerait) : a la pose, a la fin d'un
 * glisser, et a la fin d'un deplacement de carte qui n'est pas un zoom avant. La carte ne se decale pour
 * la degager qu'a la pose des ciseaux, jamais ensuite.
 */
@Composable
internal fun BoxWithConstraintsScope.CutHandleLayer(
    edit: TrackEditState,
    controller: MapController,
    chromeBg: Color,
    chromeFg: Color,
    /** Deplacement de carte en cours : la poignee suit le terrain, image par image. */
    moveTick: Int,
    /** Fin d'un deplacement : le cote de la bulle se revoit a ce moment-la. */
    idleTick: Int,
    /** Ce que la feuille recouvre en bas de l'ecran : la bulle ne s'y pose pas. */
    bottomCoverPx: Int,
) {
    val target = edit.cut ?: return
    val density = LocalDensity.current
    val session = target.layerId
    val p = target.hit.point
    val off = remember(moveTick, target) { controller.screenOf(p.lon, p.lat) }

    var side by remember(session) { mutableStateOf<CutBubblePlacement.Side?>(null) }
    var sideZoom by remember(session) { mutableDoubleStateOf(Double.MAX_VALUE) }
    var dragging by remember(session) { mutableStateOf(false) }
    var dragEnds by remember(session) { mutableIntStateOf(0) }
    var panned by remember(session) { mutableStateOf(false) }
    val bubbleWpx = with(density) { CutBubbleWidth.roundToPx() }
    val bubbleHpx = with(density) { CutBubbleHeight.roundToPx() }
    val tailPx = with(density) { CutTailHeight.roundToPx() }
    val radiusPx = with(density) { CutHandleRadius.roundToPx() }
    val marginPx = with(density) { CutBubbleMargin.roundToPx() }
    val touchPx = with(density) { CutHandleTouch.roundToPx() }
    val topInsetPx = WindowInsets.statusBars.getTop(density)
    val viewH = constraints.maxHeight - bottomCoverPx
    val viewW = constraints.maxWidth

    LaunchedEffect(session, idleTick, dragEnds) {
        if (dragging) return@LaunchedEffect
        val current = edit.cut ?: return@LaunchedEffect
        val geometry = edit.geometryFor(current.layerId) ?: edit.geometry
        val zoom = controller.cameraState()?.third ?: return@LaunchedEffect
        // Un zoom avant ne change rien a ce qui etait degage : la trace ne fait que s'ecarter d'elle-meme.
        if (side != null && zoom > sideZoom && dragEnds == 0) return@LaunchedEffect
        val q = current.hit.point
        val here = controller.screenOf(q.lon, q.lat) ?: return@LaunchedEffect
        val reachPx = kotlin.math.hypot(
            (bubbleWpx + tailPx + radiusPx).toDouble(), (bubbleHpx + tailPx + radiusPx).toDouble(),
        ) + marginPx
        val radiusM = reachPx / density.density * controller.metersPerDp(q.lat)
        val runs = withContext(Dispatchers.Default) { TrackEdit.nearbyRuns(geometry, q.lon, q.lat, radiusM) }
        val screenRuns = runs.map { run ->
            run.mapNotNull { r -> controller.screenOf(r.lon, r.lat)?.let { it.x to it.y } }
        }.filter { it.size >= 2 }
        // La pointe s'arrete au bord de la poignee : elle compte dans la pointe pour le choix du cote.
        val placement = CutBubblePlacement.choose(
            pointX = here.x.toInt(), pointY = here.y.toInt(), track = screenRuns,
            bubbleW = bubbleWpx, bubbleH = bubbleHpx, tail = tailPx + radiusPx,
            viewW = viewW, viewH = viewH, topInset = topInsetPx, margin = marginPx,
        )
        side = placement.side
        sideZoom = zoom
        if (!panned) {
            panned = true
            if (placement.panX != 0 || placement.panY != 0) {
                controller.panByScreen(placement.panX.toFloat(), placement.panY.toFloat())
            }
        }
    }

    if (off == null) return
    val cx = off.x.toInt()
    val cy = off.y.toInt()
    val handleLabel = stringResource(R.string.edit_cut_handle)
    // La poignee, et sa zone tactile de 48 dp : c'est elle qu'on tire.
    Box(
        Modifier
            .offset { IntOffset(cx - touchPx / 2, cy - touchPx / 2) }
            .size(CutHandleTouch)
            .semantics { contentDescription = handleLabel }
            .testTag("cut_handle")
            .pointerInput(session) {
                var finger = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        dragging = true
                        val q = edit.cut?.hit?.point
                        val start = q?.let { controller.screenOf(it.lon, it.lat) }
                        finger = if (start != null) Offset(start.x, start.y) else Offset.Zero
                    },
                    onDragEnd = { dragging = false; dragEnds += 1 },
                    onDragCancel = { dragging = false; dragEnds += 1 },
                ) { change, delta ->
                    change.consume()
                    finger += delta
                    val lonLat = controller.lonLatAt(finger.x, finger.y) ?: return@detectDragGestures
                    val current = edit.cut ?: return@detectDragGestures
                    val geometry = edit.geometryFor(current.layerId) ?: return@detectDragGestures
                    TrackEdit.locate(geometry, lonLat.first, lonLat.second)?.let { edit.moveCut(it) }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(CutHandleRadius * 2)
                .shadow(3.dp, CircleShape)
                .background(chromeBg, CircleShape)
                .border(2.5.dp, chromeFg, CircleShape),
        )
    }
    val chosen = side ?: return
    val horizontal = chosen == CutBubblePlacement.Side.LEFT || chosen == CutBubblePlacement.Side.RIGHT
    val totalW = if (horizontal) bubbleWpx + tailPx else bubbleWpx
    val totalH = if (horizontal) bubbleHpx else bubbleHpx + tailPx
    val bx = when (chosen) {
        CutBubblePlacement.Side.LEFT -> cx - radiusPx - totalW
        CutBubblePlacement.Side.RIGHT -> cx + radiusPx
        else -> cx - totalW / 2
    }
    val by = when (chosen) {
        CutBubblePlacement.Side.TOP -> cy - radiusPx - totalH
        CutBubblePlacement.Side.BOTTOM -> cy + radiusPx
        else -> cy - totalH / 2
    }
    CutMarkerBubble(side = chosen, bg = chromeBg, fg = chromeFg, modifier = Modifier.offset { IntOffset(bx, by) })
}

// ---------------------------------------------------------------------------------------------------
// Feuille du bas
// ---------------------------------------------------------------------------------------------------

/**
 * La feuille de retouche : en haut ce qui concerne la trace choisie (son nom, ou la consigne, ou la
 * confirmation de la coupe et de la jonction), en bas les quatre outils avec leur libelle.
 *
 * Outils, consigne et confirmation au MEME endroit, en bas, a portee du pouce : la barre verticale d'avant
 * etait a mi-hauteur a gauche, et la confirmation en bas ; le regard traversait l'ecran a chaque geste.
 * Les outils ne s'allument qu'une trace choisie : avant, ils ne sauraient sur quoi agir.
 *
 * Prend le ViewModel plutot qu'une poignee de rappels : couper et joindre lui demandent une trace, un
 * segment, un mode et une suite a donner (meme raison que `DrawerContent`).
 */
@Composable
internal fun BoxWithConstraintsScope.TrackEditSheet(
    edit: TrackEditState,
    layers: List<LayerEntity>,
    defaultProfile: RoutingProfile,
    canUndo: Boolean,
    imperial: Boolean,
    insets: MapInsetsState,
    vm: MainViewModel,
) {
    DisposableEffect(Unit) {
        onDispose { insets.editSheetPx = 0; insets.editSheetCoverTopPx = null }
    }
    val texts = EditTexts.current()
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .onGloballyPositioned {
                insets.editSheetPx = it.size.height
                insets.editSheetCoverTopPx = it.positionInRoot().y.toInt()
            }
            // Sans decoupe : le fond porte deja la forme, et une ombre qui decoupe derangeait le test de
            // toucher sous Robolectric (aucun appui n'atteignait les boutons de la feuille).
            .shadow(8.dp, shape, clip = false)
            .background(MaterialTheme.colorScheme.surface, shape)
            // La feuille garde ses touchers : un appui a cote d'un bouton ne doit pas tomber sur la carte,
            // ou il choisirait la trace qui passe dessous.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false); waitForUpOrCancellation() } }
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp)
            .testTag("edit_sheet"),
    ) {
        EditContext(edit, layers, defaultProfile, imperial, texts, vm)
        HorizontalDivider(Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val chosen = edit.selection != null && !edit.busy
            EditTab(Icons.Filled.SyncAlt, stringResource(R.string.edit_tool_reverse), active = false,
                enabled = chosen, tag = "edit_reverse") { reverseSelected(edit, layers, texts, vm) }
            EditTab(Icons.Filled.ContentCut, stringResource(R.string.edit_tool_cut),
                active = edit.tool == EditTool.CUT, enabled = chosen, tag = "edit_cut") { edit.startCut() }
            EditTab(Icons.Filled.Link, stringResource(R.string.edit_tool_join),
                active = edit.tool == EditTool.JOIN, enabled = chosen, tag = "edit_join") { edit.startJoin() }
            // Un filet entre les outils et l'annulation : celle-ci n'attend rien, elle s'applique.
            Box(Modifier.padding(horizontal = 2.dp).size(width = 1.dp, height = 36.dp)
                .background(MaterialTheme.colorScheme.outlineVariant))
            EditTab(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.edit_tool_undo), active = false,
                enabled = canUndo && !edit.busy, tag = "edit_undo") { undoLast(edit, texts, vm) }
        }
    }
}

/** Les textes que les rappels emploient hors composition (bandeaux, refus), lus une fois. */
internal class EditTexts(
    val reversed: String, val reversedTimed: String, val cutDone: String, val partTwo: String,
    val joinedStraight: String, val joinedRouted: String, val grouped: String, val fellBack: String,
    val cutRefused: String, val undone: String,
) {
    companion object {
        @Composable
        fun current() = EditTexts(
            reversed = stringResource(R.string.edit_done_reverse),
            reversedTimed = stringResource(R.string.edit_done_reverse_timed),
            cutDone = stringResource(R.string.edit_done_cut),
            partTwo = stringResource(R.string.layer_part_two),
            joinedStraight = stringResource(R.string.edit_done_join_straight),
            joinedRouted = stringResource(R.string.edit_done_join_routed),
            grouped = stringResource(R.string.edit_done_group),
            fellBack = stringResource(R.string.join_fell_back_straight),
            cutRefused = stringResource(R.string.split_impossible),
            undone = stringResource(R.string.edit_undone),
        )
    }
}

/**
 * Inverse la trace choisie, sans rien demander : le bandeau dit ce qui a ete fait - et que les horaires
 * sont effaces - avec Annuler. La trace reste choisie, pour qu'on voie son nouveau sens.
 */
private fun reverseSelected(edit: TrackEditState, layers: List<LayerEntity>, texts: EditTexts, vm: MainViewModel) {
    val selection = edit.selection ?: return
    val layer = layers.firstOrNull { it.id == selection.layerId } ?: return
    edit.clearTool()
    val text = (if (layer.hasTime) texts.reversedTimed else texts.reversed).format(layer.name)
    vm.reverseLayer(layer) { edit.notify(text, undoable = true) }
}

private fun undoLast(edit: TrackEditState, texts: EditTexts, vm: MainViewModel) {
    vm.undoLastEdit()
    // La geometrie d'avant revient, et avec elle des couches qui peuvent disparaitre (le second morceau
    // d'une coupe) : la selection repart de zero plutot que de designer ce qui n'existe plus.
    edit.clearSelection()
    edit.notify(texts.undone, undoable = false)
}

/** Un outil de la feuille : icone et libelle, fond tonal quand il attend quelque chose. */
@Composable
private fun RowScope.EditTab(
    icon: ImageVector, label: String, active: Boolean, enabled: Boolean, tag: String, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        active -> colors.primary
        else -> colors.onSurface
    }
    Column(
        Modifier.weight(1f).height(EditTabHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) colors.secondaryContainer else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = tint)
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

/** Le haut de la feuille, selon ce qui est en cours. */
@Composable
private fun EditContext(
    edit: TrackEditState, layers: List<LayerEntity>, defaultProfile: RoutingProfile, imperial: Boolean,
    texts: EditTexts, vm: MainViewModel,
) {
    val cut = edit.cut
    val first = edit.first
    val second = edit.second
    val selection = edit.selection
    when {
        edit.busy -> ContextRow(title = null, subtitle = stringResource(R.string.edit_reading), busy = true) {
            FinishButton(edit)
        }
        cut != null -> CutContext(edit, layers, imperial, texts, vm)
        edit.tool == EditTool.JOIN && first != null && second != null ->
            JoinContext(edit, layers, defaultProfile, imperial, texts, vm)
        edit.tool == EditTool.JOIN && first != null -> ContextRow(title = null, subtitle = stringResource(R.string.edit_join_pick)) {
            TextButton(onClick = { edit.clearTool() }) { Text(stringResource(R.string.action_cancel)) }
        }
        selection != null -> {
            val layer = layers.firstOrNull { it.id == selection.layerId }
            val segments = edit.geometryFor(selection.layerId)?.count { it.size >= 2 } ?: 1
            val length = Format.distance(layer?.distance ?: 0.0, imperial)
            val base = if (segments > 1) pluralStringResource(R.plurals.edit_length_segments, segments, length, segments) else length
            val subtitle = if (layer?.hasTime == true) "$base, ${stringResource(R.string.edit_timed)}" else base
            ContextRow(title = selection.layerName, subtitle = subtitle) { FinishButton(edit) }
        }
        else -> ContextRow(title = null, subtitle = stringResource(R.string.edit_sheet_pick)) { FinishButton(edit) }
    }
}

@Composable
private fun FinishButton(edit: TrackEditState) {
    TextButton(onClick = { edit.close() }, modifier = Modifier.testTag("edit_finish")) {
        Text(stringResource(R.string.edit_finish), fontWeight = FontWeight.SemiBold)
    }
}

/** Une ligne de contexte : un titre (le nom de la trace), un sous-titre, et ce qu'on met a droite. */
@Composable
private fun ContextRow(
    title: String?, subtitle: String, busy: Boolean = false, trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(subtitle, style = if (title == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                color = if (title == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** La coupe : longueur des deux morceaux sous leur couleur, puis Annuler et Couper ici. */
@Composable
private fun CutContext(
    edit: TrackEditState, layers: List<LayerEntity>, imperial: Boolean, texts: EditTexts, vm: MainViewModel,
) {
    val cut = edit.cut ?: return
    val layer = layers.firstOrNull { it.id == cut.layerId }
    val geometry = edit.geometryFor(cut.layerId)
    val lengths = remember(cut.hit, geometry) { geometry?.let { TrackEdit.cutLengths(it, cut.hit) } }
    val allowed = TrackEdit.cutAllowed(lengths)
    ContextRow(title = stringResource(R.string.edit_cut_title, cut.layerName), subtitle = stringResource(R.string.edit_cut_hint))
    if (lengths != null) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LengthChip(stringResource(R.string.edit_cut_before), Format.shortDistance(lengths.first, imperial),
                layer?.color, Modifier.weight(1f))
            LengthChip(stringResource(R.string.edit_cut_after), Format.shortDistance(lengths.second, imperial),
                edit.partColor, Modifier.weight(1f))
        }
    }
    if (geometry != null && !allowed) {
        Text(stringResource(R.string.edit_cut_too_close), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
    }
    ActionRow(
        confirmLabel = stringResource(R.string.edit_cut_here), confirmIcon = Icons.Filled.ContentCut,
        confirmEnabled = allowed && layer != null, confirmTag = "edit_cut_confirm",
        onCancel = { edit.clearTool() },
    ) {
        val target = layer ?: return@ActionRow
        val color = edit.partColor
        edit.clearTool()
        vm.splitLayerAt(target, cut.hit, color) { created ->
            if (created == null) edit.notify(texts.cutRefused, undoable = false)
            else edit.notify(texts.cutDone.format(target.name, texts.partTwo.format(target.name)), undoable = true)
        }
    }
}

@Composable
private fun LengthChip(label: String, value: String, color: String?, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val swatch = color?.let { runCatching { Color(it.toColorInt()) }.getOrNull() }
        if (swatch != null) {
            Box(Modifier.size(width = 14.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(swatch))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(6.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Annuler en contour, l'action en plein : la regle des boutons a cote d'un bouton plein. */
@Composable
private fun ActionRow(
    confirmLabel: String, confirmIcon: ImageVector, confirmEnabled: Boolean, confirmTag: String,
    onCancel: () -> Unit, onConfirm: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
            Text(stringResource(R.string.action_cancel))
        }
        Button(onClick = onConfirm, enabled = confirmEnabled, modifier = Modifier.weight(1f).testTag(confirmTag)) {
            Icon(confirmIcon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(confirmLabel)
        }
    }
}

/**
 * La jonction : la trace proposee (ou touchee), deux facons de relier avec la longueur qu'elles ajoutent - en
 * ligne droite, ou par un chemin de la discipline affichee -, puis Joindre. "Regrouper sans relier", rare, attend
 * dans le menu.
 *
 * La discipline est celle de la premiere trace. Un premier appui la retient et montre le chemin, un appui de plus
 * ouvre le menu des cinq disciplines (choix de Luc, 2026-12-22).
 */
@Composable
private fun JoinContext(
    edit: TrackEditState, layers: List<LayerEntity>, defaultProfile: RoutingProfile, imperial: Boolean,
    texts: EditTexts, vm: MainViewModel,
) {
    val first = edit.first ?: return
    val second = edit.second ?: return
    val la = layers.firstOrNull { it.id == first.layerId }
    val lb = layers.firstOrNull { it.id == second.layerId }
    val firstLine = linesOf(edit, first.layerId)?.getOrNull(first.segment)
    val secondLine = linesOf(edit, second.layerId)?.getOrNull(second.segment)
    val ends = remember(firstLine, secondLine) {
        if (firstLine != null && secondLine != null) TrackEdit.joinPoints(firstLine, secondLine) else null
    }
    val straightM = ends?.let { (a, b) -> TrackEdit.lengthM(listOf(a, b)) }
    val routed = edit.routed
    val routedM = (routed as? RoutedPreview.Ready)?.let { r -> ends?.let { (a, b) -> TrackEdit.lengthM(listOf(a) + r.points + b) } }
    ContextRow(
        title = stringResource(R.string.edit_join_title, second.layerName),
        subtitle = if (edit.secondSuggested) stringResource(R.string.edit_join_suggested) else "",
    )
    val profile = edit.joinProfile(trackProfile(la, defaultProfile))
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val routedDetail = when {
            edit.joinBridge != JoinBridge.ROUTED -> null
            routed is RoutedPreview.Loading -> "..."
            routed is RoutedPreview.Failed -> stringResource(R.string.edit_join_no_route)
            routedM != null -> "+ " + Format.shortDistance(routedM, imperial)
            else -> null
        }
        JoinBridgeChoice(
            bridge = edit.joinBridge, profile = profile,
            straightDetail = straightM?.let { "+ " + Format.shortDistance(it, imperial) }, routedDetail = routedDetail,
            onBridge = { edit.joinBridge = it }, onProfile = edit::chooseJoinProfile, modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.testTag("edit_join_more")) {
                Icon(Icons.Filled.MoreVert, stringResource(R.string.edit_join_more))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit_join_group)) },
                    onClick = {
                        menu = false
                        if (la != null && lb != null) applyJoin(edit, la, first, lb, second, OtakamRepository.JoinMode.NONE, profile, null, 0.0, imperial, texts, vm)
                    },
                    modifier = Modifier.testTag("edit_join_group"),
                )
            }
        }
    }
    val routedPoints = (routed as? RoutedPreview.Ready)?.points
    ActionRow(
        confirmLabel = stringResource(R.string.edit_join_confirm), confirmIcon = Icons.Filled.Link,
        confirmEnabled = la != null && lb != null && !(edit.joinBridge == JoinBridge.ROUTED && routed is RoutedPreview.Loading),
        confirmTag = "edit_join_confirm",
        onCancel = { edit.clearTool() },
    ) {
        if (la == null || lb == null) return@ActionRow
        val routedChosen = edit.joinBridge == JoinBridge.ROUTED
        val mode = if (routedChosen) OtakamRepository.JoinMode.ROUTED else OtakamRepository.JoinMode.STRAIGHT
        val added = (if (routedChosen) routedM else straightM) ?: 0.0
        applyJoin(edit, la, first, lb, second, mode, profile, routedPoints.takeIf { routedChosen }, added, imperial, texts, vm)
    }
}

/**
 * Les deux facons de relier : en ligne droite, ou par un chemin de la discipline [profile]. Un premier appui sur la
 * discipline la retient, un appui de plus ouvre le menu des cinq.
 */
@Composable
internal fun JoinBridgeChoice(
    bridge: JoinBridge, profile: RoutingProfile, straightDetail: String?, routedDetail: String?,
    onBridge: (JoinBridge) -> Unit, onProfile: (RoutingProfile) -> Unit, modifier: Modifier = Modifier,
) {
    var disciplineMenu by remember { mutableStateOf(false) }
    val routed = bridge == JoinBridge.ROUTED
    // Une seule hauteur : la longueur ajoutee, sous un seul des deux libelles, faisait deborder son bouton.
    SingleChoiceSegmentedButtonRow(modifier.height(IntrinsicSize.Min)) {
        SegmentedButton(
            selected = !routed,
            onClick = { onBridge(JoinBridge.STRAIGHT) },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            modifier = Modifier.fillMaxHeight().testTag("edit_join_straight"),
            icon = {},
        ) {
            BridgeLabel(stringResource(R.string.join_straight), straightDetail)
        }
        SegmentedButton(
            selected = routed,
            onClick = { if (routed) disciplineMenu = true else onBridge(JoinBridge.ROUTED) },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            modifier = Modifier.fillMaxHeight().testTag("edit_join_routed"),
            icon = {},
        ) {
            val label = routingProfileShortLabel(profile)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(routingProfileIcon(profile), null, Modifier.size(18.dp))
                BridgeLabel(label, routedDetail, Modifier.weight(1f, fill = false),
                    description = stringResource(R.string.planner_discipline, label))
                Icon(Icons.Filled.ExpandMore, null, Modifier.size(16.dp))
            }
            DisciplineMenu(expanded = disciplineMenu, current = profile, onDismiss = { disciplineMenu = false },
                onSelect = onProfile)
        }
    }
}

@Composable
private fun BridgeLabel(label: String, detail: String?, modifier: Modifier = Modifier, description: String = label) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis,
            // "Bicicleta hibrida" ne tient pas sur une ligne a cote de son icone.
            textAlign = TextAlign.Center, modifier = Modifier.semantics { contentDescription = description })
        if (detail != null) Text(detail, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** La discipline d'une trace, celle des reglages si elle n'en a pas (cf. [layerDiscipline]). */
private fun trackProfile(layer: LayerEntity?, defaultProfile: RoutingProfile): RoutingProfile =
    layer?.let { layerDiscipline(it, defaultProfile) } ?: defaultProfile

/** Fait la jonction, puis le dit - y compris quand le moteur, muet, l'a ramenee a une ligne droite. */
private fun applyJoin(
    edit: TrackEditState, la: LayerEntity, first: SegmentRef, lb: LayerEntity, second: SegmentRef,
    mode: OtakamRepository.JoinMode, profile: RoutingProfile, bridge: List<TrackPoint>?, addedM: Double, imperial: Boolean,
    texts: EditTexts, vm: MainViewModel,
) {
    edit.clearTool()
    vm.joinSegments(la, first.segment, lb, second.segment, mode, profile, bridge) { applied ->
        val added = Format.shortDistance(addedM, imperial)
        val text = when {
            applied == OtakamRepository.JoinMode.NONE -> texts.grouped.format(la.name, lb.name)
            applied != mode -> texts.fellBack
            applied == OtakamRepository.JoinMode.ROUTED -> texts.joinedRouted.format(la.name, lb.name, added)
            else -> texts.joinedStraight.format(la.name, lb.name, added)
        }
        edit.notify(text, undoable = true)
    }
}

// ---------------------------------------------------------------------------------------------------
// Bandeau
// ---------------------------------------------------------------------------------------------------

/**
 * Le bandeau "fait, Annuler", pose juste au-dessus de la feuille. Il s'efface seul apres
 * [EditNoticeMillis] ; un nouveau bandeau remplace l'ancien et relance le delai.
 */
@Composable
internal fun BoxWithConstraintsScope.TrackEditNotice(
    edit: TrackEditState, bottomPx: Int, canUndo: Boolean, vm: MainViewModel,
) {
    val notice = edit.notice ?: return
    val texts = EditTexts.current()
    LaunchedEffect(notice.id) {
        delay(EditNoticeMillis)
        edit.dismissNotice(notice.id)
    }
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.align(Alignment.BottomCenter)
            .padding(bottom = with(density) { bottomPx.toDp() } + 8.dp, start = 12.dp, end = 12.dp)
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .background(colors.inverseSurface, RoundedCornerShape(10.dp))
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            .heightIn(min = 44.dp)
            .testTag("edit_notice"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(notice.text, color = colors.inverseOnSurface, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(vertical = 6.dp))
        if (notice.undoable && canUndo) {
            TextButton(onClick = { edit.dismissNotice(notice.id); undoLast(edit, texts, vm) },
                modifier = Modifier.testTag("edit_notice_undo")) {
                Text(stringResource(R.string.edit_tool_undo), color = colors.inversePrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
