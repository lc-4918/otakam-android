package com.otakam.app.ui.offline

import com.otakam.app.ui.tour.tourTarget
import com.otakam.app.ui.tour.TourTarget
import com.otakam.app.basemap.offline.ZoneEstimate
import com.otakam.app.map.offline.OfflineQuota
import com.otakam.app.basemap.offline.ZoneFailure
import com.otakam.app.basemap.offline.ZoneResult
import com.otakam.app.map.offline.CorridorShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.CircularProgressIndicator
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import java.text.NumberFormat
import java.time.LocalDate
import com.otakam.app.ui.settings.TextWithInfo
import androidx.compose.foundation.layout.width
import com.otakam.app.ui.settings.InfoTip
import com.otakam.app.ui.theme.Spacing
import com.otakam.app.ui.points.OverlayInset
import com.otakam.app.ui.points.OverlayIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import com.otakam.app.map.offline.Bbox
import com.otakam.app.map.offline.OfflineCorridor
import com.otakam.app.map.offline.TrackSection
import com.otakam.app.map.offline.OfflineDownloadRequest
import com.otakam.app.map.offline.TileMath
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.MapLibreView
import com.otakam.app.ui.settings.ProvideSettingsPalette
import com.otakam.app.ui.settings.RowDivider
import com.otakam.app.ui.settings.SetRow
import com.otakam.app.ui.settings.BubbleValueRow
import com.otakam.app.ui.settings.RangeBubbleValueRow
import com.otakam.app.ui.settings.SettingsCard
import com.otakam.app.ui.settings.SettingsSwitch
import com.otakam.app.ui.settings.SettingsTextField
import com.otakam.app.ui.settings.ValueText
import com.otakam.app.ui.settings.settingsPalette

/**
 * Étape 2 (SPEC offline_map.md section 3) : plage de zoom, statistiques live (tuiles/taille), nom de la
 * couche, gestion des erreurs. Le calcul (domaine A) et le téléchargement réel (domaine B, pas
 * encore branché) sont volontairement séparés : [onDownload] ne fait que remonter la requête validée.
 *
 * L'écran emprunte la grammaire des réglages (cf. `SettingsPalette`) : c'est le même genre d'objet, un
 * formulaire plein écran posé par-dessus la carte et non un panneau qui flotte au-dessus d'elle. Les
 * mesures et les briques viennent donc de `SettingsStyle`, sans rien redessiner ici.
 *
 * [dark] suit le thème choisi dans les réglages, [styleJson] est celui du fond de carte
 * courant, pour la vue d'ensemble de l'emprise : l'écran n'a accès ni aux préférences ni au style, mais
 * l'appelant les a déjà sous la main.
 */
/**
 * Largeurs proposees de chaque cote du parcours, en kilometres : de 1 a 20, par kilometre. En deca, la
 * carte s'arretait au bord du chemin, et le moindre detour sortait de ce qu'on avait emporte.
 */
private val CorridorWidthKm = (1..20).map { it.toDouble() }

/** "500 m" en deca du kilometre, "2 km" au-dela : on ne dit pas "0,5 km". */
private fun formatKm(km: Double): String = when {
    km < 1.0 -> "${(km * 1000).toInt()} m"
    km == Math.floor(km) -> "${km.toInt()} km"
    else -> "%.1f km".format(km)
}

/**
 * Ce que montre l'apercu du telechargement : la zone, et la trace quand on en suit une.
 *
 * [bbox] cadre la carte. [track] est la trace entiere, dessinee toute. Autour d'elle, ce qu'on emporte vraiment :
 * une zone tampon de [radiusM] metres le long de [corridor].
 */
data class DownloadPreview(
    val bbox: Bbox,
    val track: List<Pair<Double, Double>>? = null,
    val corridor: List<Pair<Double, Double>>? = null,
    val radiusM: Double = 0.0,
)

@Composable
fun OfflineDownloadConfigScreen(
    bbox: Bbox,
    providerMinZoom: Int,
    providerMaxZoom: Int,
    dark: Boolean,
    styleJson: String?,
    onDismiss: () -> Unit,
    onDownload: (OfflineDownloadRequest) -> Unit,
    /** La couche des points d'interet est allumee dans les reglages : sans elle, rien a proposer
     *  d'emporter - la case ne s'affiche pas. */
    poiAvailable: Boolean = false,
    /** Parcours a border, quand le telechargement suit une trace ; null pour une emprise rectangulaire. */
    corridorPoints: List<Pair<Double, Double>>? = null,
    corridorName: String = "",
    /**
     * L'apercu de ce qu'on emporte : une vraie carte MapLibre, dont les bibliotheques natives n'existent
     * pas sur la JVM des tests - ceux-ci la remplacent (cf. MainScreenUiTest, meme frontiere).
     */
    overview: @Composable (DownloadPreview) -> Unit = { BboxOverview(it, styleJson) },
    /**
     * Le fond Otakam (TL-16) : le poids exact d'une zone, dit par le serveur, a la bande et aux niveaux de zoom
     * choisis. La bande est null pour une emprise rectangulaire. Null pour les autres fonds.
     */
    otakamEstimate: (suspend (Bbox, OfflineCorridor?, IntRange) -> ZoneResult<ZoneEstimate>)? = null,
    /**
     * Ce qui reste de la limite des cartes telechargees sans compte premium (cf. OfflineQuota), null sans limite.
     * La fonction elle-meme nulle : pas de limite (tests d'ecran).
     */
    remainingBytes: (suspend () -> Long?)? = null,
    /** La commune d'un point (lon, lat), pour nommer une zone ; null quand elle ne se trouve pas. */
    townAt: (suspend (Double, Double) -> String?)? = null,
    /** Le nombre de tuiles que le service de la carte accepte par telechargement ; null quand il n'en fixe pas. */
    tileLimit: Long? = null,
) {
    val zoomBounds = providerMinZoom.toFloat()..providerMaxZoom.toFloat().coerceAtLeast(providerMinZoom.toFloat())
    // plage par défaut raisonnable : [min, min+6] bornée à la plage du provider (cf. SPEC section 3, "Détermination des niveaux").
    var zoomRange by remember {
        // Le fond Otakam propose d'office tous ses niveaux : le dernier porte le detail des chemins.
        val defaultMaxZoom = if (otakamEstimate != null) providerMaxZoom else (providerMinZoom + 6).coerceAtMost(providerMaxZoom)
        mutableStateOf(providerMinZoom.toFloat()..defaultMaxZoom.toFloat())
    }
    // Le nom est propose d'office : celui de la trace, sinon la commune au centre de la zone. La commune peut
    // se faire attendre ou ne pas venir : la date tient lieu de nom jusque-la, et rien ne bloque le bouton. Ce
    // qu'on tape l'emporte, et un champ vide reprend la proposition.
    val datedName = stringResource(R.string.offline_config_default_name, remember { LocalDate.now().toString() })
    var townName by remember { mutableStateOf<String?>(null) }
    var typedName by remember { mutableStateOf<String?>(null) }
    val suggestedName = corridorName.ifBlank { townName ?: datedName }
    if (townAt != null && corridorName.isBlank()) {
        LaunchedEffect(bbox) {
            townName = townAt((bbox.west + bbox.east) / 2, (bbox.south + bbox.north) / 2)?.takeIf { it.isNotBlank() }
        }
    }
    // Decochee d'office : c'est une requete de plus a des services tiers, et la carte se telecharge tres
    // souvent sans qu'on ait besoin de ses lieux. Qui les veut coche la case.
    var withPois by remember { mutableStateOf(false) }
    // Largeur telechargee de chaque cote du parcours. En kilometres parce que c'est l'unite dans laquelle
    // on se represente un ecart de route : "500 m autour" ne dit pas grand-chose, "un kilometre de chaque
    // cote" se voit.
    var halfWidthKm by remember { mutableStateOf<Double>(CorridorWidthKm.first()) }
    /*
     * La portion de la trace a emporter, en kilometres, toute la trace par defaut. On ne part pas toujours
     * pour tout un GR : la semaine qui vient en couvre une partie, et emporter le reste coute du poids pour
     * rien. Les bouts sont arrondis au kilometre, sauf le dernier, qui vaut la longueur exacte.
     */
    val totalKm = remember(corridorPoints) { corridorPoints?.let { (TrackSection.length(it) / 1000.0).toFloat() } ?: 0f }
    var sectionKm by remember(corridorPoints) { mutableStateOf(0f..totalKm) }
    val portion = remember(corridorPoints, sectionKm) {
        // Les bouts du curseur valent les bouts de la trace, exactement : la longueur passe par un Float, et
        // "toute la trace" s'arretait sinon a quelques millimetres de sa fin.
        corridorPoints?.let {
            TrackSection.slice(
                it,
                if (sectionKm.start <= 0f) 0.0 else sectionKm.start * 1000.0,
                if (sectionKm.endInclusive >= totalKm) Double.MAX_VALUE else sectionKm.endInclusive * 1000.0,
            )
        }
    }
    // L'emprise suit la portion : c'est elle que decrit le fichier, et que les points d'interet couvrent.
    val emprise = remember(portion, bbox) { portion?.takeIf { it.size >= 2 }?.let { TrackSection.bboxOf(it) } ?: bbox }

    // Arrondi, et non tronque : un cran du curseur tombe parfois juste sous l'entier (11,999999 pour 12).
    val minZ = Math.round(zoomRange.start)
    val maxZ = Math.round(zoomRange.endInclusive)
    // Le compte suit le mode : le couloir ne prend que ce qui borde la trace, et une meme tuile n'y compte
    // qu'une fois meme quand le parcours repasse dessus.
    //
    // Hors du fil de l'interface, et un instant apres le dernier cran du curseur : sur une longue trace aux
    // grands zooms, le compte se chiffre en millions de tuiles, et le faire a chaque cran figeait l'ecran
    // jusqu'a ce qu'Android propose de fermer l'application. Null seulement avant le premier calcul : pendant
    // un recalcul, la valeur d'avant reste affichee, et le bouton garde son etat - les faire passer a "..." et
    // au gris a chaque cran les faisait clignoter tant que le curseur bougeait.
    var tileCount by remember { mutableStateOf<Long?>(null) }
    // Le calcul en cours se voit a la place de la taille, par un rond qui tourne : la valeur d'avant reste
    // gardee - le bouton en depend -, mais l'afficher laisserait croire qu'elle vaut pour le nouveau reglage.
    var calcul by remember { mutableStateOf(true) }
    LaunchedEffect(bbox, minZ, maxZ, portion, halfWidthKm) {
        calcul = true
        delay(300)
        tileCount = withContext(Dispatchers.Default) {
            // Interrompu des que le reglage change : le calcul n'est sinon pas annulable, et ceux des crans
            // successifs du curseur s'accumulaient en parallele jusqu'a saturer la memoire.
            val job = coroutineContext[Job]
            if (portion != null) TileMath.estimateTileCountAlong(portion, minZ, maxZ, halfWidthKm * 1000.0) { job?.ensureActive() }
            else TileMath.totalTileCount(bbox, minZ, maxZ)
        }
        calcul = false
    }
    // Le fond Otakam : le serveur pese la zone, exactement, et refuse au-dela de 2 Go.
    var otakamResult by remember { mutableStateOf<ZoneResult<ZoneEstimate>?>(null) }
    var otakamWeighing by remember { mutableStateOf(otakamEstimate != null) }
    if (otakamEstimate != null) {
        LaunchedEffect(emprise, portion, halfWidthKm, minZ, maxZ) {
            otakamWeighing = true
            delay(300)
            otakamResult = otakamEstimate(emprise, portion?.let { OfflineCorridor(it, halfWidthKm * 1000.0) }, minZ..maxZ)
            otakamWeighing = false
        }
    }
    val otakamTooLarge = (otakamResult as? ZoneResult.Done)?.value?.tooLarge == true ||
        (otakamResult as? ZoneResult.Failed)?.reason == ZoneFailure.TOO_LARGE
    // La limite hors premium : lue une fois a l'ouverture ; tant qu'elle ne l'est pas, le bouton attend.
    var remaining by remember { mutableStateOf<Long?>(null) }
    var quotaRead by remember { mutableStateOf(remainingBytes == null) }
    if (remainingBytes != null) {
        LaunchedEffect(Unit) {
            remaining = remainingBytes()
            quotaRead = true
        }
    }
    val estimateBytes: Long? = if (otakamEstimate != null) (otakamResult as? ZoneResult.Done)?.value?.bytes
        else tileCount?.let { TileMath.estimateSizeBytes(it) }
    val overQuota = quotaRead && estimateBytes != null && !OfflineQuota.fits(estimateBytes, remaining)
    val overTileLimit = tileLimit != null && (tileCount ?: 0L) > tileLimit
    val sizeLabel = when {
        otakamEstimate == null -> tileCount?.let { TileMath.formatSize(TileMath.estimateSizeBytes(it)) } ?: "..."
        otakamTooLarge -> stringResource(R.string.offline_config_otakam_too_large)
        otakamResult is ZoneResult.Done -> TileMath.formatSize((otakamResult as ZoneResult.Done<ZoneEstimate>).value.bytes)
        otakamResult is ZoneResult.Failed -> stringResource(R.string.offline_config_otakam_estimate_failed)
        else -> "..."
    }

    ProvideSettingsPalette(dark = dark) {
        val p = settingsPalette
        Surface(Modifier.fillMaxSize(), color = p.screen) {
            Column(Modifier.fillMaxSize()) {
                // Barre de titre : la surface blanche des cartes, comme celle des réglages, dont le fond
                // bleuté de l'écran se détache.
                Row(
                    Modifier.fillMaxWidth().background(p.card).statusBarsPadding()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    // En haut, et non centre : sous un titre de plusieurs lignes, la croix descendait au
                    // milieu du bloc. Elle reste au coin, ou l'on cherche a fermer.
                    verticalAlignment = Alignment.Top,
                ) {
                    // Le long d'une trace, le titre le dit, et ce qu'on regle ici se lit derriere un "i" : en
                    // toutes lettres sous le titre, l'explication poussait la taille estimee hors de l'ecran,
                    // alors que c'est elle qu'on vient lire en reglant. Decale d'un demi-bouton : la premiere
                    // ligne du titre reste alignee sur la croix.
                    val title = stringResource(
                        if (corridorPoints != null) R.string.offline_config_title_track
                        else R.string.offline_config_title,
                    )
                    // Le "i" suit le DERNIER mot du titre, sur sa derniere ligne (cf. TextWithInfo).
                    val titleModifier = Modifier.weight(1f).padding(top = 10.dp)
                    if (corridorPoints != null) {
                        TextWithInfo(title, MaterialTheme.typography.titleLarge, p.label, titleModifier) {
                            InfoTip(stringResource(R.string.offline_config_track_hint))
                        }
                    } else {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = p.label, modifier = titleModifier)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, stringResource(R.string.action_close), Modifier.size(22.dp),
                            tint = p.subtle)
                    }
                }
                /*
                 * Le nom d'abord, puis les reglages, enfin la carte de ce qu'on emporte, qui prend toute la
                 * hauteur qui reste. Les curseurs s'ouvrent dans une bulle d'un appui sur leur valeur, comme
                 * ceux des reglages : la place qu'ils tenaient revient a la carte. Le nom en haut tient
                 * au-dessus du clavier quand on le tape.
                 */
                Column(
                    Modifier.weight(1f).fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                ) {
                    SettingsCard {
                        // Le libelle a la taille de ceux des lignes de la carte d'en dessous : les deux cartes
                        // se lisent d'un meme oeil.
                        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
                            Text(stringResource(R.string.offline_config_name_label),
                                style = MaterialTheme.typography.bodyMedium, color = p.label,
                                modifier = Modifier.padding(bottom = 8.dp))
                            SettingsTextField(typedName ?: suggestedName, suggestedName) { typedName = it }
                        }
                        // Les tuiles seules laissent la couche vide precisement la ou l'on va : le cache
                        // ne retient que ce qu'on a survole CONNECTE (cf. PoiRepository.pinArea).
                        if (poiAvailable) {
                            RowDivider()
                            SetRow(
                                stringResource(R.string.offline_config_pois_label),
                                // Comme la largeur : l'explication derriere un "i", lue une fois.
                                info = stringResource(R.string.offline_config_pois_desc),
                            ) {
                                SettingsSwitch(withPois) { withPois = it }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // Dans l'ordre ou l'on decide : le zoom, la portion de la trace, la largeur - et le
                    // poids qui en decoule.
                    SettingsCard {
                        RangeBubbleValueRow(
                            label = stringResource(R.string.offline_config_zoom_label),
                            value = "$minZ - $maxZ",
                            range = zoomRange, bounds = zoomBounds,
                            onRange = { zoomRange = it },
                            tag = "offline_zoom",
                            steps = (providerMaxZoom - providerMinZoom - 1).coerceAtLeast(0),
                        )
                        if (corridorPoints != null && totalKm > 0f) {
                            RowDivider()
                            RangeBubbleValueRow(
                                label = stringResource(R.string.offline_config_section_label),
                                value = stringResource(R.string.offline_config_section_value,
                                    Math.round(sectionKm.start), Math.round(sectionKm.endInclusive)),
                                range = sectionKm, bounds = 0f..totalKm,
                                onRange = { r ->
                                    // Au kilometre ; le bout de la trace reste le bout, meme a 281,4 km.
                                    fun roundKm(v: Float) = if (v >= totalKm - 0.5f) totalKm else Math.round(v).toFloat()
                                    val startKm = roundKm(r.start)
                                    sectionKm = startKm..maxOf(startKm, roundKm(r.endInclusive))
                                },
                                tag = "offline_section",
                            )
                        }
                        if (corridorPoints != null) {
                            RowDivider()
                            // La largeur est dans la MEME carte que le zoom : les deux commandent le poids
                            // annonce juste dessous, et les separer ferait chercher laquelle agit.
                            Box(Modifier.tourTarget(TourTarget.DOWNLOAD_WIDTH)) {
                                BubbleValueRow(
                                    label = stringResource(R.string.offline_config_width_label),
                                    value = stringResource(R.string.offline_config_width_value, formatKm(halfWidthKm)),
                                    fraction = CorridorWidthKm.indexOf(halfWidthKm)
                                        .coerceAtLeast(0).toFloat() / (CorridorWidthKm.size - 1),
                                    steps = CorridorWidthKm.size - 2,
                                    onFraction = { f ->
                                        val index = Math.round(f * (CorridorWidthKm.size - 1)).coerceIn(0, CorridorWidthKm.lastIndex)
                                        halfWidthKm = CorridorWidthKm[index]
                                    },
                                    tag = "offline_width",
                                    // L'explication derriere un "i" : lue une fois, elle n'a pas a occuper
                                    // l'ecran a chaque telechargement.
                                    info = stringResource(R.string.offline_config_width_hint),
                                )
                            }
                        }
                        RowDivider()
                        // L'estimation suit les reglages dans la même carte : c'est leur conséquence, pas
                        // une rubrique de plus. Le poids seul dit ce que ça coûte.
                        // Hors premium, une zone qui ne tient plus dans la limite : la taille passe en rouge, et
                        // le texte dessous dit le maximum (demande de Luc du 21/12/2026, a la place de la jauge).
                        val danger = MaterialTheme.colorScheme.error
                        SetRow(
                            stringResource(R.string.offline_config_label_size),
                            info = if (otakamEstimate != null) stringResource(R.string.offline_config_otakam_hint) else null,
                            labelColor = if (overQuota || overTileLimit) danger else p.label,
                        ) {
                            if (if (otakamEstimate != null) otakamWeighing else calcul) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp,
                                color = p.accent)
                            else ValueText(sizeLabel, color = if (overQuota || overTileLimit) danger else p.accent)
                        }
                        if (overQuota) QuotaMaximumHint(remaining ?: 0L)
                        if (tileLimit != null && overTileLimit) LimitHint(tileLimitText(tileLimit), OfflineTileLimitHintTag)
                    }
                    Spacer(Modifier.height(12.dp))
                    // Cadree sur la trace ENTIERE, qui s'y dessine toute : seule la zone tampon suit la
                    // portion, et la carte ne saute pas a chaque cran du curseur.
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        overview(DownloadPreview(bbox, corridorPoints, portion, halfWidthKm * 1000.0))
                    }
                }
                // Action principale, hors du défilement : un bouton plein, arrondi de part en part, comme les
                // boutons pleins de l'application - c'est la seule action de l'écran.
                val enabled = quotaRead && !overQuota && if (otakamEstimate != null) {
                    !otakamWeighing && !otakamTooLarge && ((otakamResult as? ZoneResult.Done)?.value?.tiles ?: 0L) > 0
                } else {
                    // Une limite du service : le bouton attend le compte du nouveau reglage, pour ne pas la depasser.
                    (tileCount ?: 0L) > 0 && !overTileLimit && !(tileLimit != null && calcul)
                }
                Button(
                    onClick = {
                        onDownload(OfflineDownloadRequest(
                            // Toujours : une tuile manquante laisse un trou dans la carte, quand
                            // l'arret jetait tout ce qui avait ete telecharge. Ce n'est plus un choix.
                            emprise, minZ, maxZ, typedName.orEmpty().ifBlank { suggestedName }, continueOnError = true,
                            corridor = portion?.let { OfflineCorridor(it, halfWidthKm * 1000.0) },
                            withPois = poiAvailable && withPois,
                        ))
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(start = Spacing.l, end = Spacing.l, top = Spacing.s, bottom = Spacing.l).height(48.dp)
                        .tourTarget(TourTarget.DOWNLOAD_START),
                ) {
                    // Meme icone que le bouton "Telecharger" du menu lateral, d'ou l'on vient : c'est la
                    // meme action, menee a son terme.
                    Icon(Icons.Outlined.FileDownload, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(Spacing.s))
                    Text(stringResource(R.string.offline_action_download), style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Sous une taille qui ne tient pas dans la limite hors premium : "Maximum 4 Go", ou, des cartes etant deja
 * telechargees, ce qui reste avec la limite totale (cf. [OfflineQuota.remainingToMention]).
 */
@Composable
private fun QuotaMaximumHint(remainingBytes: Long) {
    val limitLabel = TileMath.formatSizeRound(OfflineQuota.FREE_LIMIT_BYTES)
    val text = OfflineQuota.remainingToMention(remainingBytes)?.let {
        stringResource(R.string.offline_quota_maximum_total, TileMath.formatSizeRound(it), limitLabel)
    } ?: stringResource(R.string.offline_quota_maximum, limitLabel)
    LimitHint(text, OfflineQuotaHintTag)
}

/** Sous la taille, en rouge : la limite que ce telechargement depasse. */
@Composable
private fun LimitHint(text: String, tag: String) = Text(
    text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).testTag(tag),
)

/** "Maximum 10 000 tuiles pour cette carte" : la limite que son service fixe (cf. BulkDownloadPolicy.limitsOf). */
@Composable
internal fun tileLimitText(maxTiles: Long): String =
    stringResource(R.string.offline_tile_limit, NumberFormat.getIntegerInstance().format(maxTiles))

/** L'etiquette de test de la limite de tuiles sous la taille. */
internal const val OfflineTileLimitHintTag = "offline_tile_limit_hint"

/** L'etiquette de test du texte "Maximum ..." sous la taille. */
internal const val OfflineQuotaHintTag = "offline_quota_hint"

/**
 * Vue d'ensemble de ce qu'on va telecharger : le rectangle, ou la trace et sa zone tampon.
 *
 * Une vraie carte, et non une image figee : le style du fond retenu est deja charge, et le cadrage revient
 * au [MapController.fitTo] qui sert partout ailleurs. Les gestes y sont coupes - c'est un repere, pas une
 * carte a explorer.
 *
 * **Le long d'une trace, on voit ce qu'on emporte** : la trace, et autour d'elle la zone tampon de la
 * largeur reglee, qui suit le curseur, ou le rectangle du fond Otakam. Pour l'un comme pour l'autre, un bouton au coin haut de la miniature ouvre
 * la meme carte en grand, ou l'on peut zoomer pour verifier qu'un col ou un village a l'ecart est bien dedans.
 */
@Composable
private fun BboxOverview(preview: DownloadPreview, styleJson: String?) {
    var enGrand by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().clip(MaterialTheme.shapes.large)
            .background(settingsPalette.card),
    ) {
        EmpriseMap(preview, styleJson, interactive = false)
        // Le bouton pose sur une image, comme ceux des photos des bulles : un rond sombre, l'icone en blanc.
        OverlayIconButton(Icons.Filled.Fullscreen, R.string.offline_thumb_expand, onClick = { enGrand = true },
            modifier = Modifier.align(Alignment.TopEnd).padding(OverlayInset))
    }
    if (enGrand) {
        Dialog(onDismissRequest = { enGrand = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.88f).clip(MaterialTheme.shapes.large)
                    .background(settingsPalette.card),
            ) {
                EmpriseMap(preview, styleJson, interactive = true)
                OverlayIconButton(Icons.Filled.Close, R.string.action_close, onClick = { enGrand = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.s))
            }
        }
    }
}

/**
 * La carte de l'emprise, cadree sur ce qu'on telecharge - la zone tampon comprise, le long d'une trace.
 *
 * La trace est allegee a deux mille points au plus : elle ne sert qu'a se voir, et une EuroVelo en porte des
 * dizaines de milliers.
 */
@Composable
private fun EmpriseMap(preview: DownloadPreview, styleJson: String?, interactive: Boolean) {
    val (bbox, track, corridor, radiusM) = preview
    val mini = remember { MapController() }
    var ready by remember { mutableIntStateOf(0) }
    val allegee = remember(corridor) { corridor?.let { allege(it) } }
    val trace = remember(track, allegee) { track?.let { allege(it) } ?: allegee }
    // Le cadrage ne suit que l'emprise, pas la largeur : deplacer le curseur ne doit pas faire sauter la
    // carte, seulement epaissir la zone tampon.
    LaunchedEffect(ready, bbox) {
        if (mini.style == null) return@LaunchedEffect
        if (allegee == null) {
            mini.showArea(bbox)
            mini.fitTo(bbox.west, bbox.south, bbox.east, bbox.north)
        } else {
            // L'emprise elargie de la zone tampon : sans cela, ses bords sortiraient du cadre.
            val dLat = radiusM / 111_320.0
            val dLon = dLat / kotlin.math.cos(Math.toRadians((bbox.south + bbox.north) / 2)).coerceAtLeast(0.1)
            mini.fitTo(bbox.west - dLon, bbox.south - dLat, bbox.east + dLon, bbox.north + dLat)
        }
    }
    // La zone tampon se calcule hors du fil de l'interface, comme le poids : sur une longue trace, elle se
    // chiffre en milliers de bandes.
    LaunchedEffect(ready, allegee, trace, radiusM) {
        if (mini.style == null) return@LaunchedEffect
        if (allegee == null) {
            // Un rectangle autour d'une trace : la trace seule, sans zone tampon.
            if (trace != null) mini.setCorridorPreview(trace, emptyList())
            return@LaunchedEffect
        }
        val bandes = withContext(Dispatchers.Default) { CorridorShape.bands(allegee, radiusM) }
        mini.setCorridorPreview(trace ?: allegee, bandes)
    }
    // Le rectangle suit la portion choisie, sans deplacer la carte.
    MapLibreView(
        modifier = Modifier.fillMaxSize(), controller = mini,
        styleJson = styleJson,
        gesturesEnabled = interactive, destroyOnDispose = true,
        onReady = { ready++ },
    )
}

/** Le cadre rouge d'une zone rectangulaire. */
private fun MapController.showArea(area: Bbox) =
    setBboxDraw(listOf(area.west to area.south, area.east to area.north), showPoints = false)

/** Deux mille points au plus, le dernier toujours garde : l'apercu ne sert qu'a se voir. */
private fun allege(c: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
    val pas = c.size / 2000 + 1
    return c.filterIndexed { i, _ -> i % pas == 0 || i == c.lastIndex }
}
