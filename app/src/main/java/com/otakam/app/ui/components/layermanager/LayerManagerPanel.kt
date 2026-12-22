package com.otakam.app.ui.components.layermanager

import com.otakam.app.ui.components.basemapDisplayName
import com.otakam.app.ui.tour.TourScene
import com.otakam.app.ui.tour.TourPlace
import com.otakam.app.ui.tour.LocalGuidedTour
import com.otakam.app.ui.tour.tourTarget
import com.otakam.app.ui.tour.TourTarget
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otakam.app.R
import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.ui.offline.basemapLabel
import com.otakam.app.ui.offline.offlineDownloadAvailable
import java.io.File

/**
 * Ce que le gestionnaire de couches demande a l'ecran qui le porte. Ce qui se regle ici s'enregistre par la ;
 * le panneau ne connait pas la base.
 */
internal class LayerManagerActions(
    val onSelect: (basemapId: String) -> Unit,
    val onReorder: (orderedKeys: List<String>) -> Unit,
    val onToggleRelief: () -> Unit,
    val onClose: () -> Unit,
    val onGridChange: (mainPage: Boolean, grid: Boolean) -> Unit,
    val onSaveProvider: (ProviderEntity) -> Unit,
    val onDeleteProvider: (ProviderEntity) -> Unit,
    val onSaveComposite: (CompositeEntity) -> Unit,
    val onDeleteComposite: (CompositeEntity) -> Unit,
    val onImportMbtiles: () -> Unit,
    val onDownloadArea: () -> Unit,
    /** Efface une zone hors ligne du fond Otakam (TL-16). */
    val onDeleteOtakamZone: (zoneId: String) -> Unit = {},
)

/**
 * Ce que le panneau affiche des reglages. Ses largeurs (page principale, pages de cartes) et son opacite se
 * reglent dans l'onglet Parcours des reglages, plus dans son en-tete.
 */
internal data class LayerManagerSettings(
    val currentBasemapId: String,
    val mainWidthPct: Int,
    val catalogWidthPct: Int,
    val opacityPct: Int,
    val mainGrid: Boolean,
    val catalogGrid: Boolean,
    val reliefOn: Boolean,
    /** Une courte etiquette d'etat par fond (cf. [LayerDrawingContext.captions]). */
    val basemapCaptions: Map<String, String> = emptyMap(),
    /** Le droit au fond Otakam est en cours : ses zones hors ligne se telechargent. */
    val otakamEntitled: Boolean = false,
    /** Les zones hors ligne du fond Otakam, en tete des cartes hors ligne. */
    val otakamZones: List<OtakamZoneItem> = emptyList(),
)

/** Les etiquettes de test du panneau. */
internal object LayerManagerTags {
    const val Panel = "layer_manager"
    const val Relief = "layer_header_relief"
    const val Add = "layer_header_add"
    const val Back = "layer_header_back"
    const val Close = "layer_header_close"
    const val ViewToggle = "layer_header_view_toggle"
    /** La page composee mais cachee (cf. shownPage) : ce qu'elle contient n'est pas a l'ecran. */
    const val HiddenPage = "layer_hidden_page"
    const val TabRow = "layer_tab_row"
    const val Toolbar = "layer_catalog_toolbar"
    fun tab(tab: CatalogTab) = "layer_tab_${tab.name.lowercase()}"
    fun tabLabel(tab: CatalogTab) = "layer_tab_label_${tab.name.lowercase()}"
    /** Le trait sous l'onglet choisi. */
    const val ActiveTabIndicator = "layer_tab_active_indicator"
    fun tabIndicator(tab: CatalogTab) = "layer_tab_indicator_${tab.name.lowercase()}"
    const val EmptyMessage = "layer_empty_message"
    /** Les cartes d'action d'une page vide, sous son message. */
    const val EmptyImport = "layer_empty_import"
    const val EmptyDownload = "layer_empty_download"
    const val EmptyCreate = "layer_empty_create"
    fun scope(scope: OnlineScope) = "layer_scope_${scope.name.lowercase()}"
    const val ActionImport = "layer_action_import"
    const val ActionDownload = "layer_action_download"
    const val ActionCreate = "layer_action_create"
    const val ActionAddOnline = "layer_action_add_online"
    fun actionLabel(tag: String) = "${tag}_label"
}

/**
 * Le gestionnaire de couches : le panneau lateral droit de la carte.
 *
 * - **Page principale** : les cartes activees, en mosaique d'une seule colonne ou en liste. Un tap rend une
 *   carte active ; un appui long la saisit pour la ranger. L'en-tete porte le relief, le « + » des pages de
 *   cartes, la bascule mosaique/liste et la croix.
 * - **Pages de cartes** : toutes les cartes, en ligne (Monde / Pays), hors ligne, composites - la barre du
 *   bas passe de l'une a l'autre. On y active ou desactive ce qui parait sur la page principale ; l'en-tete
 *   porte le retour et la bascule.
 *
 * Chaque page a sa largeur (cf. [layerPanelWidthPct]) : le panneau s'elargit en passant aux pages de cartes
 * et se resserre au retour, du mouvement de son ouverture (cf. [LayerPanelMotion]).
 *
 * Aucun texte dans l'en-tete : des icones, chacune decrite pour le lecteur d'ecran. Les couleurs et les
 * composants sont ceux du theme de l'application.
 */
@Composable
internal fun LayerManagerPanel(
    providers: List<ProviderEntity>,
    composites: List<CompositeEntity>,
    settings: LayerManagerSettings,
    mbtilesDir: File,
    actions: LayerManagerActions,
    /**
     * Le panneau est-il ouvert ? Il reste compose une fois ferme (cf. MainScreen) : a la fermeture, il
     * revient a sa page principale et ferme ce qu'il avait ouvert, comme s'il etait recree.
     */
    open: Boolean = true,
    /**
     * Ferme, le panneau garde sa page (onglet, defilement) au lieu de revenir a sa page principale : le
     * temps du telechargement d'une zone lance depuis ses cartes hors ligne, dont il doit sembler n'avoir
     * jamais bouge au retour.
     */
    keepPageWhileClosed: Boolean = false,
) {
    var catalogOpen by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(CatalogTab.ONLINE) }
    var scope by rememberSaveable { mutableStateOf(OnlineScope.WORLD) }
    val opacity = settings.opacityPct.coerceIn(LayerPanelBounds.OpacityPct)
    var detailsKey by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<LayerItem?>(null) }
    var creatingComposite by remember { mutableStateOf(false) }
    var creatingOnlineMap by remember { mutableStateOf(false) }
    var downloadRefused by remember { mutableStateOf(false) }

    LaunchedEffect(open, keepPageWhileClosed) {
        if (!open && !keepPageWhileClosed) {
            catalogOpen = false
            tab = CatalogTab.ONLINE
            scope = OnlineScope.WORLD
            detailsKey = null
            editing = null
            creatingComposite = false
            creatingOnlineMap = false
            downloadRefused = false
        }
    }

    // Une visite guidee ouvre la page dont elle parle.
    val tourScene = LocalGuidedTour.current?.scene
    LaunchedEffect(tourScene) {
        if (tourScene?.place != TourPlace.LAYERS) return@LaunchedEffect
        val tourTab = when (tourScene) {
            TourScene.LAYERS_ONLINE -> CatalogTab.ONLINE
            TourScene.LAYERS_OFFLINE -> CatalogTab.OFFLINE
            TourScene.LAYERS_HYBRID, TourScene.HYBRID_EDITOR -> CatalogTab.COMPOSITES
            else -> null
        }
        catalogOpen = tourTab != null
        if (tourTab != null) tab = tourTab
    }

    BackHandler(enabled = open && catalogOpen) { catalogOpen = false }

    /*
     * La largeur suit la page montree en 256 ms, et le contenu se remet en page a chaque image : la
     * mosaique passe d'une colonne a deux en s'elargissant, comme sous l'ancien curseur. Cette largeur n'est
     * lue qu'a la mise en page (cf. le layout du Surface) : l'animation ne recompose pas le panneau.
     */
    val targetWidthPct = layerPanelWidthPct(catalogOpen, settings.mainWidthPct, settings.catalogWidthPct)
    val shownFraction = remember { Animatable(targetWidthPct / 100f) }
    LaunchedEffect(targetWidthPct, open) {
        if (open) {
            shownFraction.animateTo(targetWidthPct / 100f,
                tween(LayerPanelMotion.SLIDE_DURATION_MS, easing = FastOutSlowInEasing))
        } else {
            // A la fermeture, le panneau revient a sa page principale : il sort de l'ecran a sa largeur du
            // moment et ne prend celle de la page principale qu'une fois sorti - se resserrer en glissant
            // ferait sauter son bord gauche.
            delay(LayerPanelMotion.SLIDE_DURATION_MS.toLong())
            shownFraction.snapTo(targetWidthPct / 100f)
        }
    }
    /*
     * Les cartes des pages de cartes sont composees d'avance, cachees sous la page principale, des que le
     * panneau a fini de s'ouvrir : au « + », leurs miniatures sont deja la et le mouvement part aussitot. Les
     * composer dans l'image de l'appui retardait le debut du mouvement ; les composer a l'ouverture du
     * panneau en saccaderait le glissement.
     */
    var catalogComposed by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open && !catalogComposed) {
            delay(LayerPanelMotion.SLIDE_DURATION_MS.toLong())
            catalogComposed = true
        }
    }

    // Les contraintes de chaque page figees pendant qu'elle est cachee (cf. shownPage).
    val catalogPageConstraints = remember { HiddenPageConstraints { shownFraction.isRunning } }
    val mainPageConstraints = remember { HiddenPageConstraints { shownFraction.isRunning } }

    // Memorises : a l'appui sur « + », seul catalogOpen change, et les deux pages, deja composees, n'ont
    // alors rien a recomposer (une nouvelle liste ou un nouveau contexte les recomposerait en entier).
    val drawing = remember(providers, mbtilesDir, settings.currentBasemapId, settings.basemapCaptions) {
        LayerDrawingContext(providers, mbtilesDir, settings.currentBasemapId, settings.basemapCaptions)
    }
    val mainItems = remember(providers, composites) { mainPageItems(providers, composites) }
    val catalogPageItems = remember(tab, scope, providers, composites) { catalogItems(tab, scope, providers, composites) }
    // La largeur de l'ecran, relevee a la mise en page du panneau : la mosaique des pages de cartes en tire
    // son nombre de colonnes a la largeur finale (cf. ColumnsAtFinalWidth).
    val screenWidthPx = remember { IntArray(1) }
    val catalogWidthPct = settings.catalogWidthPct
    val catalogColumns = remember(catalogWidthPct) {
        ColumnsAtFinalWidth(GridTileMinSize) {
            screenWidthPx[0] * catalogWidthPct / 100 - (CatalogGridPaddingH * 2).roundToPx()
        }
    }

    val palette = layerPanelPalette()
    // Surface (et non Box+background) : elle fournit la couleur de contenu aux textes et icones. L'opacite
    // ne touche que le fond, jamais le contenu.
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = opacity / 100f),
        contentColor = palette.content,
        modifier = Modifier
            .layout { measurable, constraints ->
                screenWidthPx[0] = constraints.maxWidth
                val width = (constraints.maxWidth * shownFraction.value).roundToInt()
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(width, placeable.height) { placeable.place(0, 0) }
            }
            .fillMaxHeight().testTag(LayerManagerTags.Panel),
    ) {
        // Sans le plancher tactile de 48 dp de Material : l'en-tete doit tenir a 40 % de la largeur.
        CompositionLocalProvider(
            LocalMinimumInteractiveComponentSize provides Dp.Unspecified,
            LocalLayerPanelLook provides layerPanelLook(opacity),
            LocalLayerPanelPalette provides palette,
        ) {
            /*
             * Chaque page porte son en-tete (et ses onglets pour les pages de cartes), et les deux sont composees ensemble (cf.
             * catalogComposed) : celle qu'on ne montre pas n'est pas posee (cf. [shownPage]). Au « + », rien
             * ne se compose : l'appui ne fait que changer la page posee, et le mouvement part aussitot.
             */
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                if (catalogComposed || catalogOpen) {
                    Column(Modifier.fillMaxSize().shownPage(catalogOpen, catalogPageConstraints)) {
                        val downloadArea = {
                            if (offlineDownloadAvailable(settings.currentBasemapId, providers, settings.otakamEntitled)) actions.onDownloadArea()
                            else downloadRefused = true
                        }
                        val createComposite = { creatingComposite = true }
                        CatalogHeader(tab, onBack = { catalogOpen = false }, onSelectTab = { tab = it })
                        CatalogToolbar(
                            scope = if (tab == CatalogTab.ONLINE) scope else null,
                            onScope = { scope = it },
                            grid = settings.catalogGrid,
                            onToggleGrid = { actions.onGridChange(false, !settings.catalogGrid) },
                        ) {
                            CatalogActions(
                                tab = tab,
                                onImport = actions.onImportMbtiles,
                                onDownload = downloadArea,
                                onCreate = createComposite,
                                onAddOnlineMap = { creatingOnlineMap = true },
                            )
                        }
                        val zonesShown = tab == CatalogTab.OFFLINE && settings.otakamZones.isNotEmpty()
                        if (zonesShown) OtakamZonesSection(settings.otakamZones, actions.onDeleteOtakamZone)
                        // La barre de navigation du telephone : les onglets ne sont plus en bas pour la reserver.
                        Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
                            if (catalogPageItems.isEmpty() && tab != CatalogTab.ONLINE && !zonesShown) {
                                EmptyCatalogPage(tab, onImport = actions.onImportMbtiles, onDownload = downloadArea,
                                    onCreate = createComposite)
                            } else {
                                CatalogCollection(
                                    catalogPageItems, settings.catalogGrid, drawing,
                                    onToggle = { toggle(it, actions) },
                                    onDetails = { detailsKey = it.key },
                                    columns = catalogColumns,
                                )
                            }
                        }
                    }
                }
                Column(Modifier.fillMaxSize().shownPage(!catalogOpen, mainPageConstraints)) {
                    MainHeader(
                        grid = settings.mainGrid, reliefAvailable = reliefAvailable(providers), reliefOn = settings.reliefOn,
                        onToggleRelief = actions.onToggleRelief,
                        onOpenCatalog = { catalogOpen = true },
                        onToggleGrid = { actions.onGridChange(true, !settings.mainGrid) },
                        onClose = actions.onClose,
                    )
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        MainLayerCollection(
                            mainItems, settings.mainGrid, drawing,
                            onSelect = { actions.onSelect(it.basemapId) },
                            onReorder = actions.onReorder,
                        )
                    }
                }
            }
        }
    }

    // L'info-bulle relit la carte a chaque composition : activee ou non, elle suit ce que la base dit.
    val details = detailsKey?.let { key -> allItems(providers, composites).firstOrNull { it.key == key } }
    if (detailsKey != null && details == null) detailsKey = null
    details?.let { item ->
        MapDetailsDialog(
            item, drawing,
            onEdit = { detailsKey = null; editing = item },
            onToggle = { toggle(item, actions) },
            onDelete = deleteActionOf(item, actions)?.let { delete -> { detailsKey = null; delete() } },
            onDismiss = { detailsKey = null },
        )
    }
    when (val item = editing) {
        is LayerItem.Provider -> ProviderEditorDialog(item.provider, mbtilesDir,
            onSave = actions.onSaveProvider, onDismiss = { editing = null },
            onDelete = item.provider.takeIf { isOnlineMap(it) }?.let { provider -> { actions.onDeleteProvider(provider) } })
        is LayerItem.Composite -> CompositeEditor(item.composite, providers,
            onSave = { actions.onSaveComposite(it); editing = null }, onDismiss = { editing = null })
        null -> Unit
    }
    if (creatingOnlineMap) {
        NewOnlineMapDialog(providers, initialCountry = scope == OnlineScope.COUNTRY,
            onSave = actions.onSaveProvider, onDismiss = { creatingOnlineMap = false })
    }
    if (creatingComposite) {
        CompositeEditor(null, providers,
            onSave = { actions.onSaveComposite(it); creatingComposite = false },
            onDismiss = { creatingComposite = false })
    }
    if (downloadRefused) {
        val name = basemapDisplayName(settings.currentBasemapId, basemapLabel(settings.currentBasemapId, providers, composites))
        AlertDialog(
            onDismissRequest = { downloadRefused = false },
            title = { Text(stringResource(R.string.offline_action_download)) },
            text = {
                Text(if (name.isBlank()) stringResource(R.string.offline_unavailable)
                    else stringResource(R.string.offline_unavailable_named, name))
            },
            confirmButton = { TextButton(onClick = { downloadRefused = false }) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}

/**
 * Une des deux pages du panneau, montree ou cachee sans etre retiree de la composition.
 *
 * Cachee, elle est mesuree et posee - ses cartes se composent, leurs miniatures se chargent, elle se dessine
 * - mais rognee a rien : invisible, ni touchable (le toucher ne traverse pas un calque rogne), ni lue par le
 * lecteur d'ecran. Posee, elle reste a jour : Compose remet a plus tard ce qui change dans un noeud qu'il ne
 * pose pas, et ce retard tombait dans l'image de l'appui sur « + » (la page des cartes entiere a remettre
 * en page et a dessiner).
 *
 * Pendant le mouvement du panneau, elle garde ses contraintes ([frozen]) : Compose saute sa mesure au lieu
 * de remettre en page, a chaque image, une page que personne ne voit.
 */
internal fun Modifier.shownPage(shown: Boolean, frozen: HiddenPageConstraints): Modifier =
    then(if (shown) frozen.shownModifier else frozen.hiddenModifier)

/**
 * Les contraintes figees d'une page cachee (cf. [shownPage]) ; null tant qu'elle est montree. Elles ne
 * tiennent que pendant le mouvement du panneau ([widthAnimating]) : au repos, la page cachee suit la largeur
 * du panneau, celle d'ou elle partira quand on la montrera. Figee a la largeur des pages de cartes au retour
 * a la page principale, la page des cartes etait toute a remettre en page a l'appui suivant sur « + ». Les deux
 * modificateurs sont crees une fois pour toutes : recrees a chaque composition, ils remettraient la page en
 * page alors meme que ses contraintes n'ont pas change.
 */
internal class HiddenPageConstraints(private val widthAnimating: () -> Boolean) {
    var value: Constraints? = null

    val shownModifier: Modifier = Modifier.layout { measurable, constraints ->
        value = null
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    val hiddenModifier: Modifier = Modifier.clearAndSetSemantics { testTag = LayerManagerTags.HiddenPage }
        .graphicsLayer { clip = true; shape = NothingShape }
        .layout { measurable, constraints ->
            // Lu a la mise en page : la fin du mouvement remet la page cachee a la largeur du panneau.
            val frozenConstraints = if (widthAnimating()) value?.takeIf { it.maxHeight == constraints.maxHeight } else null
            val pageConstraints = frozenConstraints ?: constraints
            value = pageConstraints
            val placeable = measurable.measure(pageConstraints)
            layout(constraints.constrainWidth(placeable.width), constraints.constrainHeight(placeable.height)) {
                placeable.place(0, 0)
            }
        }
}

/** Une forme vide : un calque rogne a cette forme ne montre rien et ne recoit aucun toucher. */
private object NothingShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect.Zero)
}

/** Le bouton du relief s'affiche si un fond de relief est active : sans lui, il n'y a rien a ombrer. */
internal fun reliefAvailable(providers: List<ProviderEntity>): Boolean = providers.any { it.enabled && it.type == "DEM" }

private fun allItems(providers: List<ProviderEntity>, composites: List<CompositeEntity>): List<LayerItem> =
    providers.map { LayerItem.Provider(it) } + composites.map { LayerItem.Composite(it) }

private fun toggle(item: LayerItem, actions: LayerManagerActions) = when (item) {
    is LayerItem.Provider -> actions.onSaveProvider(item.provider.copy(enabled = !item.provider.enabled))
    is LayerItem.Composite -> actions.onSaveComposite(item.composite.copy(enabled = !item.composite.enabled))
}

/** Ce qui se supprime : une carte hors ligne importee ou telechargee, un composite. */
/** Une carte en ligne : ni un fichier hors ligne, ni le relief. Elle se supprime depuis son editeur. */
internal fun isOnlineMap(provider: ProviderEntity): Boolean = provider.type != "MBTILES" && provider.type != "DEM"

private fun deleteActionOf(item: LayerItem, actions: LayerManagerActions): (() -> Unit)? = when (item) {
    is LayerItem.Provider -> item.provider.takeIf { it.type == "MBTILES" && !it.builtin }
        ?.let { provider -> { actions.onDeleteProvider(provider) } }
    is LayerItem.Composite -> { { actions.onDeleteComposite(item.composite) } }
}

/* ------------------------------------------------------------------------------------------------ */
/* En-tetes                                                                                         */
/* ------------------------------------------------------------------------------------------------ */

private val HeaderButtonSize = 36.dp
private val HeaderIconSize = 22.dp

@Composable
private fun HeaderRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun HeaderIcon(icon: ImageVector, description: String, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = modifier.size(HeaderButtonSize).testTag(tag)) {
        HaloIcon(rememberVectorPainter(icon), description, Modifier.size(HeaderIconSize))
    }
}

/**
 * Une page de cartes vide (hors ligne ou hybrides) : une ligne qui le dit, puis une carte par action de la
 * page, celles de son en-tete en plus grand. Hors ligne : importer un fichier MBTiles, telecharger une zone.
 * Hybrides : en creer une.
 */
@Composable
private fun EmptyCatalogPage(tab: CatalogTab, onImport: () -> Unit, onDownload: () -> Unit, onCreate: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val message = if (tab == CatalogTab.OFFLINE) R.string.layer_offline_none else R.string.layer_composites_none
        HaloText(stringResource(message), style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 2.dp).testTag(LayerManagerTags.EmptyMessage))
        if (tab == CatalogTab.OFFLINE) {
            EmptyActionCard(Icons.Outlined.FileUpload, stringResource(R.string.layer_empty_import), LayerManagerTags.EmptyImport, onImport)
            EmptyActionCard(Icons.Outlined.FileDownload, stringResource(R.string.layer_empty_download), LayerManagerTags.EmptyDownload, onDownload)
        } else {
            EmptyActionCard(Icons.Filled.Add, stringResource(R.string.layer_action_create_composite), LayerManagerTags.EmptyCreate, onCreate)
        }
    }
}

/** Le fond des cartes d'action d'une page vide : un voile de la couleur du texte, discret sur le panneau. */
private const val EmptyActionCardFillAlpha = 0.06f
private val EmptyActionIconSize = 32.dp

/**
 * Une carte d'action : l'icone a gauche, centree sur la hauteur de la carte, le texte a droite sur une ou
 * plusieurs lignes. Toute la carte repond a l'appui.
 */
@Composable
private fun EmptyActionCard(icon: ImageVector, text: String, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(LocalLayerPanelPalette.current.content.copy(alpha = EmptyActionCardFillAlpha), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sans halo : la carte a son propre fond, et le halo clair y dessinait une auree autour des lettres.
        val content = LocalLayerPanelPalette.current.content
        Icon(rememberVectorPainter(icon), null, Modifier.size(EmptyActionIconSize), tint = content)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = content, modifier = Modifier.weight(1f))
    }
}

/** L'icone de la bascule montre le mode vers lequel on bascule. */
@Composable
private fun ViewToggle(grid: Boolean, onToggle: () -> Unit) {
    if (grid) HeaderIcon(LayerManagerIcons.ThumbnailList, stringResource(R.string.layer_manager_show_list), LayerManagerTags.ViewToggle, onClick = onToggle)
    else HeaderIcon(Icons.Filled.GridView, stringResource(R.string.layer_manager_show_grid), LayerManagerTags.ViewToggle, onClick = onToggle)
}

@Composable
private fun MainHeader(
    grid: Boolean, reliefAvailable: Boolean, reliefOn: Boolean,
    onToggleRelief: () -> Unit, onOpenCatalog: () -> Unit, onToggleGrid: () -> Unit, onClose: () -> Unit,
) {
    HeaderRow {
        if (reliefAvailable) ReliefToggle(reliefOn, onToggleRelief)
        HeaderIcon(Icons.Filled.Add, stringResource(R.string.layer_manager_maps_available), LayerManagerTags.Add,
            Modifier.tourTarget(TourTarget.LAYERS_ADD), onClick = onOpenCatalog)
        Spacer(Modifier.weight(1f))
        ViewToggle(grid, onToggleGrid)
        Spacer(Modifier.width(2.dp))
        // La croix, comme celle du menu lateral et les autres icones de l'en-tete : sans fond, au trait de 22 dp.
        HeaderIcon(Icons.Filled.Close, stringResource(R.string.action_close), LayerManagerTags.Close, onClick = onClose)
    }
}

/**
 * L'en-tete d'une page de cartes : le retour a gauche, puis les onglets sur le reste de la ligne (demande de Luc,
 * 2026-12-21 : les onglets formaient une 2e ligne sous le retour). Le filet sous les onglets court sur toute la
 * largeur, retour compris.
 */
@Composable
private fun CatalogHeader(tab: CatalogTab, onBack: () -> Unit, onSelectTab: (CatalogTab) -> Unit) {
    val palette = LocalLayerPanelPalette.current
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(TabRowHeight).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderIcon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), LayerManagerTags.Back, onClick = onBack)
            CatalogTabRow(tab, onSelectTab, Modifier.weight(1f).tourTarget(TourTarget.LAYERS_TABS))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.content.copy(alpha = TabDividerAlpha)))
    }
}

/**
 * Sous les onglets, la ligne d'outils de l'onglet choisi : a gauche les puces Monde / Pays des cartes en ligne
 * ([scope] nul ailleurs) ; a droite les actions de l'onglet ([actions] : Importer, le « + »), puis la bascule
 * mosaique / liste. Le « + » ouvre une fenetre differente selon l'onglet : il se place sous les onglets, dans ce
 * qu'il concerne (demande de Luc, 2026-12-21). Les puces defilent si la largeur manque, les boutons restent.
 */
@Composable
private fun CatalogToolbar(
    scope: OnlineScope?, onScope: (OnlineScope) -> Unit, grid: Boolean, onToggleGrid: () -> Unit,
    actions: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).padding(start = 10.dp, end = 4.dp).testTag(LayerManagerTags.Toolbar),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (scope != null) ScopeChips(scope, onScope)
        }
        actions()
        ViewToggle(grid, onToggleGrid)
    }
}

/**
 * Le relief, en icone seule : allume, la montagne prend la couleur d'accent sur une pastille teintee ;
 * eteint, elle reste au trait, sans fond. Un interrupteur pour le lecteur d'ecran.
 */
@Composable
private fun ReliefToggle(on: Boolean, onToggle: () -> Unit) {
    IconToggleButton(
        checked = on, onCheckedChange = { onToggle() },
        modifier = Modifier.size(HeaderButtonSize).testTag(LayerManagerTags.Relief),
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = LocalContentColor.current,
            checkedContentColor = MaterialTheme.colorScheme.primary,
            checkedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        ),
    ) {
        HaloIcon(rememberVectorPainter(if (on) Icons.Filled.Terrain else Icons.Outlined.Terrain),
            stringResource(R.string.content_desc_relief_toggle), Modifier.size(HeaderIconSize))
    }
}

/* ------------------------------------------------------------------------------------------------ */
/* Actions, onglets et puces des pages de cartes                                                    */
/* ------------------------------------------------------------------------------------------------ */

/**
 * Les actions d'une page de cartes, dans sa ligne d'outils sous les onglets : un « + » pour une nouvelle carte en
 * ligne ou un nouveau composite ; sur la page des cartes hors ligne, Importer puis Telecharger une zone.
 */
@Composable
private fun CatalogActions(
    tab: CatalogTab, onImport: () -> Unit, onDownload: () -> Unit, onCreate: () -> Unit, onAddOnlineMap: () -> Unit,
) {
    when (tab) {
        CatalogTab.ONLINE -> HeaderIcon(Icons.Filled.Add, stringResource(R.string.layer_add_online_map),
            LayerManagerTags.ActionAddOnline, onClick = onAddOnlineMap)
        CatalogTab.OFFLINE -> {
            // "Importer" : une icone seule, comme celle qui la suit ; son nom reste lu par la lecture d'ecran.
            HeaderIcon(Icons.Outlined.FileUpload, stringResource(R.string.action_import), LayerManagerTags.ActionImport,
                onClick = onImport)
            // Une fleche vers le bas, le pendant de l'import : le « + » dit ailleurs ajouter une carte.
            HeaderIcon(Icons.Outlined.FileDownload, stringResource(R.string.offline_action_download), LayerManagerTags.ActionDownload,
                Modifier.tourTarget(TourTarget.OFFLINE_DOWNLOAD), onClick = onDownload)
        }
        CatalogTab.COMPOSITES -> HeaderIcon(Icons.Filled.Add, stringResource(R.string.layer_action_create_composite),
            LayerManagerTags.ActionCreate, Modifier.tourTarget(TourTarget.HYBRID_CREATE), onClick = onCreate)
    }
}

/** Les puces Monde / Pays des cartes en ligne, dans la ligne d'outils. Les autres onglets n'en ont pas. */
@Composable
private fun ScopeChips(scope: OnlineScope, onScope: (OnlineScope) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OnlineScope.entries.forEach { option ->
            LayerChip(
                label = stringResource(if (option == OnlineScope.WORLD) R.string.layer_scope_world else R.string.layer_scope_country),
                selected = scope == option, role = Role.Tab, onClick = { onScope(option) },
                modifier = Modifier.testTag(LayerManagerTags.scope(option)),
            )
        }
    }
}

private val ChipShape = RoundedCornerShape(12.dp)

/**
 * Une puce du panneau (Monde, Pays) : un fond opaque qui suit exactement son contour arrondi, une
 * bordure fine, sans halo exterieur. Le formulaire "Bug ou suggestion" reprend la meme (demande de Luc). La puce choisie prend le fond d'accent clair
 * (cf. [LayerPanelPalette.activeFill]), son libelle n'a pas de halo ; les graisses sont celles des onglets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LayerChip(label: String, selected: Boolean, role: Role, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalLayerPanelPalette.current
    val style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp,
        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold)
    CompositionLocalProvider(LocalRippleConfiguration provides layerPanelRipple(palette)) {
        Box(
            modifier.clip(ChipShape)
                .background(if (selected) palette.activeFill else palette.chipFill, ChipShape)
                .border(ChipBorderWidth, palette.chipBorder, ChipShape)
                .selectable(selected = selected, role = role, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Text(label, style = style, color = palette.onActive, maxLines = 1)
            else HaloText(label, style = style, color = palette.content, maxLines = 1)
        }
    }
}

/** Le contour d'une puce : le trait fin des boutons secondaires de l'application (cf. secondaryButtonBorder). */
internal val ChipBorderWidth = 1.dp

/** Hauteur fixe de la rangee d'onglets, libelles ou non. */
private val TabRowHeight = 52.dp

/** L'icone d'un onglet, au-dessus de son libelle. */
private val TabIconSize = 22.dp

/** Les tailles essayees pour les libelles des onglets, de la plus grande a la plus petite encore lisible. */
private val TabLabelFontSizes = listOf(12.sp, 11.sp, 10.sp)

/** Le trait sous l'onglet choisi. */
private val TabIndicatorHeight = 3.dp

/**
 * Les onglets des pages de cartes, dans l'en-tete a droite du retour (cf. [CatalogHeader]) : En ligne, Hors ligne,
 * Hybride, en parts egales, ou a la mesure de leurs libelles quand l'un d'eux est trop long (cf. [tabSlotWidths]).
 * Dans chaque onglet, l'icone au-dessus de son libelle (cote a cote, les libelles tombaient des 75 % de largeur) ;
 * les libelles, sur une seule ligne, rapetissent un peu s'il le faut, et les icones ne restent seules que si meme
 * ainsi les trois ne tiennent pas. L'onglet choisi est souligne d'un trait, au lieu du fond plein de
 * l'ancienne barre, qui pesait trop en haut du panneau ; un filet fin separe les onglets de ce qu'ils montrent.
 */
@Composable
private fun CatalogTabRow(selected: CatalogTab, onSelect: (CatalogTab) -> Unit, modifier: Modifier = Modifier) {
    val labels = CatalogTab.entries.associateWith {
        stringResource(when (it) {
            CatalogTab.ONLINE -> R.string.layer_tab_online
            CatalogTab.OFFLINE -> R.string.layer_tab_offline
            CatalogTab.COMPOSITES -> R.string.layer_tab_composite
        })
    }
    val icons: Map<CatalogTab, Painter> = mapOf(
        CatalogTab.ONLINE to rememberVectorPainter(Icons.Outlined.Public),
        CatalogTab.OFFLINE to rememberVectorPainter(Icons.Outlined.DownloadForOffline),
        // L'icone des couches empilees, celle des lignes de cartes composites.
        CatalogTab.COMPOSITES to painterResource(R.drawable.ic_settings_layers),
    )
    // Ni fond propre : la rangee fait partie du panneau, a sa couleur et a son opacite.
    BoxWithConstraints(modifier.height(TabRowHeight).testTag(LayerManagerTags.TabRow)) {
        val measurer = rememberTextMeasurer()
        val widestStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
        val paddingPx = with(LocalDensity.current) { (TabItemPaddingH * 2).roundToPx() }
        val fitted = TabLabelFontSizes.firstNotNullOfOrNull { fontSize ->
            val labelWidths = labels.values.map { measurer.measure(it, widestStyle.copy(fontSize = fontSize)).size.width }
            tabSlotWidths(constraints.maxWidth, labelWidths, paddingPx)?.let { fontSize to it }
        }
        Row(Modifier.fillMaxSize()) {
            CatalogTab.entries.forEachIndexed { index, tab ->
                CatalogTabItem(
                    icon = icons.getValue(tab), label = labels.getValue(tab), labelFontSize = fitted?.first,
                    selected = tab == selected, onClick = { onSelect(tab) },
                    modifier = Modifier.weight(fitted?.second?.get(index)?.toFloat() ?: 1f).testTag(LayerManagerTags.tab(tab)),
                    labelTag = LayerManagerTags.tabLabel(tab),
                    indicatorTag = LayerManagerTags.tabIndicator(tab),
                )
            }
        }
    }
}

/** Le filet sous les onglets : a peine visible, il ne fait que poser la rangee. */
private const val TabDividerAlpha = 0.14f

/** La petite marge laissee de part et d'autre du contenu d'un onglet, pour juger si son libelle tient. */
private val TabItemPaddingH = 4.dp

/**
 * Un onglet : l'icone au-dessus du libelle, au centre de sa part. Le choisi prend la couleur pleine du panneau,
 * en gras, et un trait dessous sur toute sa largeur ; les autres restent dans la couleur secondaire. Tous gardent
 * leur halo : sans fond, ils se lisent sur la carte que le panneau laisse voir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogTabItem(
    icon: Painter, label: String,
    /** La taille du libelle, ou null pour l'icone seule. */
    labelFontSize: TextUnit?,
    selected: Boolean, onClick: () -> Unit, modifier: Modifier, labelTag: String, indicatorTag: String,
) {
    val palette = LocalLayerPanelPalette.current
    val content = if (selected) palette.content else palette.inactiveContent
    val look = LocalLayerPanelLook.current
    CompositionLocalProvider(LocalRippleConfiguration provides layerPanelRipple(palette)) {
        Box(
            modifier.fillMaxHeight().selectable(selected = selected, role = Role.Tab, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.padding(start = TabItemPaddingH, end = TabItemPaddingH, bottom = TabIndicatorHeight)
                    .testTag(indicatorTag),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HaloIcon(icon, if (labelFontSize != null) null else label, Modifier.size(TabIconSize), tint = content, haloRadius = look.iconHalo)
                if (labelFontSize != null) {
                    HaloText(
                        label, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = labelFontSize),
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = content, haloRadius = look.textHalo,
                        modifier = Modifier.padding(top = 1.dp).testTag(labelTag),
                    )
                }
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 10.dp)
                        .height(TabIndicatorHeight)
                        .background(palette.content, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .testTag(LayerManagerTags.ActiveTabIndicator),
                )
            }
        }
    }
}
