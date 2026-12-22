package com.otakam.app.ui.settings

import com.otakam.app.domain.geo.ProfileScale
import androidx.compose.foundation.background
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import com.otakam.app.R
import com.otakam.app.ui.profile.SlopeLegend
import com.otakam.app.ui.profile.SlopeRamp
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.data.db.routePrefs
import com.otakam.app.data.db.routeUrl
import com.otakam.app.data.db.withRoutePrefs
import com.otakam.app.data.db.withDefaultRoutePrefs
import com.otakam.app.data.db.withRouteUrl
import com.otakam.app.domain.model.GroupCheck
import com.otakam.app.domain.model.HillPref
import com.otakam.app.domain.model.PlannerHistory
import com.otakam.app.domain.model.PoiCategory
import com.otakam.app.domain.model.PoiFilters
import com.otakam.app.domain.model.PoiGroup
import com.otakam.app.domain.model.RouteEngine
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.SurfacePref
import com.otakam.app.domain.model.WayPref
import com.otakam.app.elevation.IgnElevation
import com.otakam.app.elevation.OpenTopo
import com.otakam.app.geocode.Photon
import com.otakam.app.poi.Overpass
import com.otakam.app.routing.Router
import com.otakam.app.ui.poi.poiCategoryLabel
import com.otakam.app.update.ReleaseInfo
import com.otakam.app.update.UpdateCheck
import com.otakam.app.update.UpdateFlow
import com.otakam.app.update.UpdateManager
import kotlinx.coroutines.launch

/**
 * Les reglages du profil et des mises a jour, poses dans l'onglet "Carte" et
 * l'onglet "Systeme".
 *
 * L'ancien onglet "Parcours" (preferences de trace, moteur d'itineraire, services, gestionnaire de
 * couches) a quitte l'application : ses reglages sont fixes par l'administration du site, rubrique
 * "Application mobile" (cf. MobileAdminSettings).
 *
 * Les libelles des enumerations de trace - discipline, voie, relief, revetement - sont ici et non dans le
 * domaine : ce sont des textes d'interface, traduits, et le domaine ne connait pas les ressources.
 */

/**
 * Reglages d'apparence du profil altimetrique, communs au profil d'une trace et a celui d'un itineraire
 * planifie. Composable a part, et non un onglet : ils tiennent desormais a la fin de l'onglet "Carte",
 * l'onglet qu'ils occupaient etant rendu au calcul d'itineraire.
 */
@Composable internal fun ProfileSettings(cur: SettingsEntity, vm: SettingsViewModel) {
    SettingsCard {
        SwitchLine(stringResource(R.string.settings_profile_grid), cur.profileGrid) { vm.save(cur.copy(profileGrid = it)) }
        // Ni coloration par pente ni largeur des classes ici : l'aire d'un profil se colorie des que sa
        // couche l'est (menu de la couche), et les classes gardent leur largeur par defaut
        // (SlopeRamp.DefaultClassTenths). Les colonnes profileSlope et slopeClassTenths ne sont plus lues.
        RowDivider()
        AccordionLine(stringResource(R.string.settings_section_title_line_info)) {
            // Un interrupteur par info, comme les champs du tableau de bord : on en allume autant qu'on veut.
            // Les noms ENTIERS, ceux des bulles du profil, et non les abreviations des colonnes.
            InfoSwitchRows(
                listOf(
                    "dist" to stringResource(R.string.info_name_distance),
                    "asc" to stringResource(R.string.info_name_ascent),
                    "desc" to stringResource(R.string.info_name_descent),
                    "dur" to stringResource(R.string.info_name_duration),
                    "min" to stringResource(R.string.info_name_alt_min),
                    "max" to stringResource(R.string.info_name_alt_max),
                ),
                cur.titleInfos,
            ) { vm.save(cur.copy(titleInfos = it)) }
        }
        RowDivider()
        AccordionLine(stringResource(R.string.settings_label_current_point)) {
            InfoSwitchRows(
                listOf("dist" to stringResource(R.string.chip_distance), "ele" to stringResource(R.string.chip_altitude),
                    "slope" to stringResource(R.string.chip_slope), "time" to stringResource(R.string.chip_time)),
                cur.cursorInfos,
            ) { vm.save(cur.copy(cursorInfos = it)) }
        }
        RowDivider()
        AccordionLine(stringResource(R.string.settings_section_font_sizes)) {
            FontSizeLine(stringResource(R.string.font_axes), cur.profAxisFont, 7, 28, tag = "profile_axis_font",
                bold = cur.profAxisBold, onBold = { vm.save(cur.copy(profAxisBold = it)) }) { vm.save(cur.copy(profAxisFont = it)) }
            RowDivider()
            FontSizeLine(stringResource(R.string.font_title), cur.profTitleFont, 7, 28, tag = "profile_title_font",
                bold = cur.profTitleBold, onBold = { vm.save(cur.copy(profTitleBold = it)) }) { vm.save(cur.copy(profTitleFont = it)) }
            RowDivider()
            FontSizeLine(stringResource(R.string.font_title_bar_info), cur.profBarFont, 7, 28, tag = "profile_bar_font",
                bold = cur.profBarBold, onBold = { vm.save(cur.copy(profBarBold = it)) }) { vm.save(cur.copy(profBarFont = it)) }
            RowDivider()
            FontSizeLine(stringResource(R.string.settings_profile_slope_legend), cur.profLegendFont, 7, 28, tag = "profile_legend_font",
                bold = cur.profLegendBold, onBold = { vm.save(cur.copy(profLegendBold = it)) }) { vm.save(cur.copy(profLegendFont = it)) }
            RowDivider()
            FontSizeLine(stringResource(R.string.font_cursor_point), cur.profCursorFont, 7, 28, tag = "profile_cursor_font",
                bold = cur.profCursorBold, onBold = { vm.save(cur.copy(profCursorBold = it)) }) { vm.save(cur.copy(profCursorFont = it)) }
            CardAction(stringResource(R.string.action_reset_defaults)) {
                vm.save(cur.copy(
                    profAxisFont = 9, profAxisBold = false,
                    profTitleFont = 16, profTitleBold = true,
                    profBarFont = 11, profBarBold = false,
                    profLegendFont = 9, profLegendBold = false,
                    profCursorFont = 11, profCursorBold = false,
                ))
            }
        }
        RowDivider()
        // Le lissage et l'echelle verticale : comment le profil se CALCULE, venus de l'onglet Trajets. Leur
        // bonne valeur ne se devine pas a l'oeil, et leurs defauts conviennent a qui ne les cherche pas.
        AccordionLine(stringResource(R.string.settings_section_profile_calc)) {
            // Valeurs autorisees : 1 m, puis pas de 5 jusqu'a 100 m (souvent ~1 point GPS tous les 80 m). Non
            // equidistantes (1->5) : le curseur parcourt un index et rend la valeur, plutot qu'une plage
            // continue. Un reglage existant hors liste est ramene a la valeur la plus proche.
            val smoothing = remember { listOf(1) + (5..100 step 5).toList() }
            val smoothingIdx = smoothing.indexOf(cur.profileSmoothingM).let { exact ->
                if (exact >= 0) exact
                else smoothing.indices.minByOrNull { kotlin.math.abs(smoothing[it] - cur.profileSmoothingM) } ?: 0
            }
            BubbleValueRow(
                stringResource(R.string.settings_label_smoothing), "${cur.profileSmoothingM} m",
                fractionOf(smoothingIdx, 0, smoothing.lastIndex), steps = smoothing.size - 2,
                onFraction = { vm.save(cur.copy(profileSmoothingM = smoothing[valueOf(it, 0, smoothing.lastIndex)])) },
                info = stringResource(R.string.settings_profile_smoothing_hint),
                tag = "profile_smoothing",
            )
            RowDivider()
            // Echelle verticale : Auto (0 = remplit la hauteur) ou "1 cm = N m" (metres d'altitude par cm
            // physique). Bornes choisies d'apres la hauteur du graphe (~1,6 cm). Valeurs non equidistantes,
            // donc curseur indexe, comme le lissage.
            /*
             * L'echelle verticale, en deux lignes : le REGIME, puis sa valeur.
             *
             * Les deux ne repondent pas a la meme question (cf. ProfileScale) : remplir la hauteur sans
             * dresser une pente douce en muraille, ou comparer des AMPLITUDES a la regle.
             *
             * Un troisieme regime, l'exageration fixe, a ete retire : il ne donnait un dessin lisible pour
             * aucune valeur sur la hauteur d'un telephone (cf. ProfileScale).
             */
            val vertical = remember(cur.profileVerticalScale) { ProfileScale.parse(cur.profileVerticalScale) }
            PickRow(
                stringResource(R.string.settings_label_vertical_scale), vertical.mode,
                ProfileScale.Mode.entries,
                optionLabel = { verticalModeLabel(it) },
                info = stringResource(R.string.settings_vertical_scale_hint),
            ) { mode ->
                val v = when (mode) {
                    ProfileScale.Mode.CAP -> ProfileScale.Vertical(mode, ProfileScale.DEFAULT_CAP)
                    ProfileScale.Mode.M_PER_CM -> ProfileScale.DEFAULT
                }
                vm.save(cur.copy(profileVerticalScale = ProfileScale.store(v)))
            }
            if (vertical.mode != ProfileScale.Mode.CAP) {
                RowDivider()
                val crans = VerticalScaleSteps
                val cran = crans.indexOf(vertical.value.toInt())
                    .let { if (it >= 0) it else crans.indices.minBy { i -> kotlin.math.abs(crans[i] - vertical.value) } }
                BubbleValueRow(
                    stringResource(R.string.settings_label_vertical_scale_value),
                    stringResource(R.string.settings_vertical_scale_value, vertical.value.toInt()),
                    fractionOf(cran, 0, crans.lastIndex), steps = crans.size - 2,
                    onFraction = {
                        val v = crans[valueOf(it, 0, crans.lastIndex)].toDouble()
                        vm.save(cur.copy(profileVerticalScale = ProfileScale.store(vertical.copy(value = v))))
                    },
                    tag = "profile_vertical_scale",
                )
            }
            // Ne remet a zero que les DEUX reglages ci-dessus, les seuls dont la bonne valeur ne se devine pas
            // a l'oeil : un lissage ou une echelle mal regles se remarquent longtemps apres, sur une autre
            // trace. Les autres reglages du profil se jugent immediatement et se defont seuls.
            CardAction(stringResource(R.string.action_reset_defaults)) {
                vm.save(cur.copy(
                    profileSmoothingM = 5,
                    profileVerticalScale = ProfileScale.store(ProfileScale.DEFAULT),
                ))
            }
        }
    }
}

/**
 * Reglage "Mises a jour" : mode Auto/Manuel, et en Manuel seulement le bouton de verification immediate.
 *
 * **Le bouton est SOUS la ligne, aligne a droite**, et non au bout de celle-ci. Il y etait, et la ligne
 * n'en voulait pas : son contenu de fin partage sa largeur avec le libelle, qui a le poids. Une troisieme
 * commande comprimait donc "Mises a jour" jusqu'a le faire disparaitre, et la ligne enflait en hauteur
 * pour loger le texte replie - un grand vide au-dessus de trois commandes sans intitule.
 *
 * En build debug, la verification est inoperante (cf. UpdateManager.isSupported) : on le dit plutot que de
 * laisser un bouton qui ne repondrait jamais rien.
 */
@Composable internal fun ColumnScopeMarker.UpdatesRow(cur: SettingsEntity, vm: SettingsViewModel) {
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<ReleaseInfo?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val upToDate = stringResource(R.string.update_none_available)
    val failed = stringResource(R.string.update_check_failed)

    // Un select plutot que deux puces : deux choix exclusifs, dont on ne lit que celui en cours.
    PickRow(
        stringResource(R.string.settings_label_updates),
        if (cur.updateCheckMode == "manual") "manual" else "auto", listOf("auto", "manual"),
        optionLabel = { stringResource(if (it == "manual") R.string.update_mode_manual else R.string.update_mode_auto) },
    ) { vm.save(cur.copy(updateCheckMode = it)) }
    if (UpdateManager.isSupported && cur.updateCheckMode == "manual") {
        RowTrailingBelow {
            if (checking) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                InlineButton(stringResource(R.string.update_action_check)) {
                    checking = true; message = null
                    scope.launch {
                        when (val r = UpdateManager.check()) {
                            is UpdateCheck.Available -> found = r.release
                            UpdateCheck.UpToDate -> message = upToDate
                            UpdateCheck.Failed -> message = failed
                        }
                        checking = false
                    }
                }
            }
        }
    }
    // En build debug, la verification est inoperante (cf. UpdateManager.isSupported) : on le dit plutot
    // que de laisser un bouton qui ne repondrait jamais rien.
    if (!UpdateManager.isSupported) Hint(stringResource(R.string.update_unsupported_debug))
    message?.let { Hint(it) }
    UpdateFlow(release = found, onDone = { found = null })
}

/** Autour du libelle d'une discipline, et entre deux disciplines. */
private val DisciplineCellPadding = 2.dp
private val DisciplineCellSpacing = 4.dp

/**
 * Combien de disciplines par rangee : cinq si le mot le plus long tient dans une case, sinon trois, deux ou une.
 * Un mot plus large que sa case se couperait au milieu ("Biciclet a de", vu en espagnol).
 */
internal fun disciplineColumns(longestWordPx: Float, availablePx: Float, spacingPx: Float, cellPaddingPx: Float): Int =
    listOf(5, 3, 2).firstOrNull { columns ->
        (availablePx - spacingPx * (columns - 1)) / columns - 2 * cellPaddingPx >= longestWordPx
    } ?: 1

/** Les morceaux d'un libelle entre lesquels une ligne peut se couper : apres une espace ou un trait d'union. */
internal fun unbreakableParts(label: String): List<String> =
    label.split(Regex("\\s+|(?<=-)")).filter { it.isNotEmpty() }

/**
 * Choix de la discipline a l'import et a la fin d'un enregistrement : les cinq icones d'un coup d'oeil, la retenue
 * sur un aplat. Une seule rangee quand les libelles y tiennent, plusieurs sinon (cf. [disciplineColumns]).
 */
@Composable internal fun RoutingProfilePicker(current: RoutingProfile, onSelect: (RoutingProfile) -> Unit) {
    val labelStyle = MaterialTheme.typography.labelSmall
    val textMeasurer = rememberTextMeasurer()
    val labels = RoutingProfile.entries.associateWith { routingProfileLabel(it) }
    // Marge egale sur les quatre cotes : la rangee se pose au milieu de la carte qui la porte, et les disciplines
    // des extremites gardent leurs angles arrondis.
    BoxWithConstraints(Modifier.fillMaxWidth().padding(DisciplineCellSpacing)) {
        val density = LocalDensity.current
        val columns = remember(labels, labelStyle, density, constraints.maxWidth) {
            val longestWordPx = labels.values.flatMap(::unbreakableParts)
                .maxOf { textMeasurer.measure(it, labelStyle, softWrap = false, maxLines = 1).size.width }
            with(density) {
                disciplineColumns(longestWordPx.toFloat(), constraints.maxWidth.toFloat(),
                    DisciplineCellSpacing.toPx(), DisciplineCellPadding.toPx())
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(DisciplineCellSpacing)) {
            RoutingProfile.entries.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DisciplineCellSpacing)) {
                    row.forEach { profile ->
                        DisciplineCell(profile, labels.getValue(profile), selected = profile == current, Modifier.weight(1f)) {
                            onSelect(profile)
                        }
                    }
                    // Une rangee incomplete garde la largeur de case des autres.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable private fun DisciplineCell(
    profile: RoutingProfile, label: String, selected: Boolean, modifier: Modifier, onSelect: () -> Unit,
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else LocalContentColor.current
    Column(
        modifier.clip(MaterialTheme.shapes.small)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 6.dp, horizontal = DisciplineCellPadding)
            .testTag("discipline_${profile.name}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(routingProfileIcon(profile), null, modifier = Modifier.size(24.dp), tint = color)
        Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = color)
    }
}

/**
 * Libellé COURT d'une discipline, pour le sélecteur de la bande d'itinéraire : il y partage sa ligne avec
 * trois boutons. Seul le vélo de route en a un à lui ("Route") ; les autres sont déjà brefs.
 */
@Composable fun routingProfileShortLabel(p: RoutingProfile): String =
    if (p == RoutingProfile.ROAD_BIKE) stringResource(R.string.profile_road_short) else routingProfileLabel(p)

/**
 * Le menu des cinq disciplines, chacune avec son icone, la retenue en aplat et cochee. Partage par la
 * pastille du planificateur, la jonction de deux traces et la ligne de la discipline par defaut des reglages : le
 * meme choix, sous la meme forme, partout.
 */
@Composable
internal fun DisciplineMenu(
    expanded: Boolean, current: RoutingProfile, onDismiss: () -> Unit, onSelect: (RoutingProfile) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.medium,
        containerColor = scheme.surfaceContainer,
        modifier = Modifier.width(212.dp),
    ) {
        RoutingProfile.entries.forEach { profile ->
            val isCurrent = profile == current
            DropdownMenuItem(
                text = {
                    Text(routingProfileShortLabel(profile), style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal)
                },
                leadingIcon = { Icon(routingProfileIcon(profile), null, Modifier.size(20.dp)) },
                trailingIcon = if (isCurrent) { { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) } } else null,
                onClick = { onDismiss(); onSelect(profile) },
                colors = MenuDefaults.itemColors(
                    textColor = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurface,
                    leadingIconColor = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    trailingIconColor = scheme.onPrimaryContainer,
                ),
                modifier = Modifier.padding(horizontal = 6.dp).clip(MaterialTheme.shapes.small)
                    .then(if (isCurrent) Modifier.background(scheme.primaryContainer) else Modifier),
            )
        }
    }
}

/** Libellé traduit d'une discipline d'itinéraire. */
@Composable fun routingProfileLabel(p: RoutingProfile): String = stringResource(
    when (p) {
        RoutingProfile.ROAD_BIKE -> R.string.profile_road_bike
        RoutingProfile.GRAVEL -> R.string.profile_gravel
        RoutingProfile.HYBRID_BIKE -> R.string.profile_hybrid_bike
        RoutingProfile.MOUNTAIN_BIKE -> R.string.profile_mtb
        RoutingProfile.FOOT -> R.string.profile_foot
    }
)

/** Icône d'une discipline. Le libellé l'accompagne toujours : les cinq pictogrammes se distinguent bien
 *  entre eux, mais aucun ne dit à lui seul "gravel" plutôt que "VTC". */
internal fun routingProfileIcon(p: RoutingProfile): ImageVector = when (p) {
    RoutingProfile.ROAD_BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
    RoutingProfile.GRAVEL -> Icons.Filled.Grain
    RoutingProfile.HYBRID_BIKE -> Icons.Filled.PedalBike
    RoutingProfile.MOUNTAIN_BIKE -> Icons.Filled.Terrain
    RoutingProfile.FOOT -> Icons.AutoMirrored.Filled.DirectionsWalk
}

/** Metres d'altitude par centimetre proposes : de la trace de vallee au massif entier. */
private val VerticalScaleSteps = listOf(50, 100, 150, 200, 250, 300, 500, 800, 1200)

/** Libelle traduit d'un regime d'echelle verticale (cf. ProfileScale.Mode). */
@Composable private fun verticalModeLabel(m: ProfileScale.Mode): String = stringResource(
    when (m) {
        ProfileScale.Mode.CAP -> R.string.settings_vertical_scale_auto
        ProfileScale.Mode.M_PER_CM -> R.string.settings_vertical_scale_absolute
    }
)
