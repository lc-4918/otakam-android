package com.otakam.app.ui.premium

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.map.offline.OfflineQuota
import com.otakam.app.map.offline.TileMath

/**
 * Ce que le premium apporte, presente fonction par fonction dans la popup d'offre (cf. PremiumOfferDialog) :
 * un titre, une ligne courte, puis, deplies, une image et deux ou trois phrases. Choix de Luc du 2026-12-21
 * sur la maquette docs/test-premium.html : accordeon, la fonction demandee en tete et deja depliee.
 *
 * [feature] : la fonction qu'un appui peut demander (cf. PremiumGate.require), nulle pour ce qui ne se
 * demande pas (les cartes au-dela de la limite gratuite, la publication). [soon] : pas encore disponible.
 * Les images sont dans res/drawable-nodpi (640 x 320, WebP) : les remplacer suffit a les changer.
 */
enum class PremiumShowcaseItem(
    val feature: PremiumFeature?,
    val icon: ImageVector,
    @StringRes val title: Int,
    @StringRes val short: Int,
    @StringRes val body: Int,
    @DrawableRes val image: Int,
    val soon: Boolean = false,
) {
    POI(PremiumFeature.POI, Icons.Outlined.Place, R.string.settings_sw_poi,
        R.string.premium_showcase_poi_short, R.string.premium_showcase_poi_body, R.drawable.premium_showcase_poi),
    TRACK_EDIT(PremiumFeature.TRACK_EDIT, Icons.Outlined.ContentCut, R.string.settings_sw_track_edit,
        R.string.premium_showcase_edit_short, R.string.premium_showcase_edit_body, R.drawable.premium_showcase_edit),
    SYNC(PremiumFeature.SYNC, Icons.Outlined.Sync, R.string.premium_feature_sync,
        R.string.premium_showcase_sync_short, R.string.premium_showcase_sync_body, R.drawable.premium_showcase_sync),
    OFFLINE_ROUTING(PremiumFeature.OFFLINE_ROUTING, Icons.Outlined.Route, R.string.premium_showcase_routing_title,
        R.string.premium_showcase_routing_short, R.string.premium_showcase_routing_body, R.drawable.premium_showcase_routing),
    OFFLINE_MAPS(null, Icons.Outlined.Map, R.string.premium_showcase_maps_title,
        R.string.premium_showcase_maps_short, R.string.premium_showcase_maps_body, R.drawable.premium_showcase_maps),
    PUBLISH(null, Icons.Outlined.Groups, R.string.premium_showcase_publish_title,
        R.string.premium_showcase_publish_short, R.string.premium_showcase_publish_body, R.drawable.premium_showcase_publish,
        soon = true);

    companion object {
        /** L'ordre de la liste : la fonction demandee en tete, les autres a leur place. */
        fun ordered(asked: PremiumFeature?): List<PremiumShowcaseItem> =
            entries.sortedByDescending { asked != null && it.feature == asked }
    }
}

/**
 * L'accordeon des fonctions premium. [asked] : la fonction touchee, en tete, entouree et deja depliee ; nulle
 * quand on vient de "Decouvrir Otakam Premium", tout est alors replie. [trialOffer] : l'offre d'essai est
 * faite, les fonctions qui s'essaient portent "Dans l'essai" et les autres restent montrees. Une seule
 * fonction depliee a la fois.
 */
@Composable
fun PremiumShowcase(asked: PremiumFeature?, trialOffer: Boolean, modifier: Modifier = Modifier) {
    val items = PremiumShowcaseItem.ordered(asked)
    var openName by rememberSaveable(asked) { mutableStateOf(items.firstOrNull { asked != null && it.feature == asked }?.name) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            ShowcaseRow(
                item = item,
                asked = asked != null && item.feature == asked,
                inTrial = trialOffer && item.feature?.trial == true,
                open = openName == item.name,
                onToggle = { openName = if (openName == item.name) null else item.name },
            )
        }
    }
}

/** La taille rappelee dans les textes des cartes : la limite hors premium (cf. OfflineQuota). */
private val freeLimitText: String get() = TileMath.formatSizeRound(OfflineQuota.FREE_LIMIT_BYTES)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShowcaseRow(item: PremiumShowcaseItem, asked: Boolean, inTrial: Boolean, open: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val limit = freeLimitText
    Column(
        Modifier.fillMaxWidth().clip(shape).background(scheme.surface)
            .then(if (asked) Modifier.border(BorderStroke(1.dp, scheme.primary), shape) else Modifier)
            .testTag("premium_showcase_${item.name}"),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = onToggle)
                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(36.dp).background(scheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.icon, null, Modifier.size(20.dp), tint = scheme.primary)
            }
            Column(Modifier.weight(1f)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.Center) {
                    Text(stringResource(item.title), style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterVertically))
                    if (item.soon) ShowcaseTag(stringResource(R.string.premium_showcase_soon), Color(0xFFF3E6BF), Color(0xFF6B4E00))
                    if (inTrial) ShowcaseTag(stringResource(R.string.premium_showcase_in_trial), scheme.primaryContainer, scheme.primary)
                }
                Text(stringResource(item.short, limit), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ExpandMore, null, Modifier.size(24.dp).rotate(if (open) 180f else 0f), tint = scheme.onSurfaceVariant)
        }
        AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp).testTag("premium_showcase_detail_${item.name}")) {
                Image(
                    painterResource(item.image), null,
                    Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
                Text(
                    AnnotatedString.fromHtml(stringResource(item.body, limit)),
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ShowcaseTag(text: String, background: Color, content: Color) {
    Text(
        text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = content,
        modifier = Modifier.background(background, RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
    )
}
