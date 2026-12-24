package com.otakam.app.ui.routes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otakam.app.R
import com.otakam.app.account.ExternalBrowser
import com.otakam.app.map.MapAttribution
import kotlinx.coroutines.delay

/**
 * Duree d'affichage de la mention au lancement. OpenStreetMap n'accepte un repli automatique qu'apres cinq secondes
 * (https://osmfoundation.org/wiki/Licence/Attribution_Guidelines, lu le 2026-12-23) : ne pas la raccourcir.
 */
internal const val LaunchAttributionMs = 5_000L

/** Largeur laissee libre a cote de la mention : sa marge de gauche, et la colonne de boutons de droite. */
internal val AttributionSideMargin = 88.dp

/** La marge de l'echelle au bord gauche, quand aucun bouton ne la pousse. */
internal val ScaleStartMargin = 16.dp

/** La hauteur de la rangee de l'echelle, donnee par la cible du "i". */
internal val ScaleRowHeight = 48.dp

internal const val AttributionButtonTag = "map_attribution_button"
internal const val AttributionPanelTag = "map_attribution_panel"

/**
 * La mention des sources de la carte : depliee au lancement, puis repliee en "i". Tenue par le ViewModel : un
 * retour des reglages ou une rotation n'est pas un lancement.
 */
internal class MapAttributionState {
    var expanded by mutableStateOf(true)
        private set

    /** Vrai tant que la mention du lancement n'a pas ete repliee : elle seule se replie d'elle-meme. */
    var launchMention by mutableStateOf(true)
        private set

    fun collapse() { expanded = false; launchMention = false }
    fun toggle() { if (expanded) collapse() else expanded = true }
}

/** Le "i" a cote de l'echelle, de la meme encre qu'elle. */
@Composable
internal fun MapAttributionButton(state: MapAttributionState, dark: Boolean, modifier: Modifier = Modifier) {
    // La cible fait 48 dp, le pictogramme se pose en bas a gauche, contre l'echelle.
    Box(
        modifier.size(ScaleRowHeight).testTag(AttributionButtonTag)
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { state.toggle() },
        contentAlignment = Alignment.BottomStart,
    ) {
        Icon(Icons.Outlined.Info, stringResource(R.string.content_desc_map_sources),
            Modifier.size(20.dp).background((if (dark) Color.Black else Color.White).copy(alpha = 0.7f), CircleShape),
            tint = scaleBarInk(dark).ink)
    }
}

/** La mention depliee, liens compris. Un appui a cote d'un lien la replie. */
@Composable
internal fun MapAttributionPanel(state: MapAttributionState, credits: List<String>, maxWidth: Dp, modifier: Modifier = Modifier) {
    if (state.launchMention) LaunchedEffect(state) {
        delay(LaunchAttributionMs)
        state.collapse()
    }
    if (!state.expanded) return
    AttributionText(credits,
        modifier.widthIn(max = maxWidth).clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            .clickable(remember { MutableInteractionSource() }, indication = null) { state.collapse() }
            .testTag(AttributionPanelTag).padding(horizontal = 8.dp, vertical = 6.dp))
}

/** Les mentions [credits] sur le fond courant, leurs liens ouverts dans le navigateur. */
@Composable
private fun AttributionText(credits: List<String>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val text = remember(credits, colors.primary, context) {
        attributionText(credits, colors.primary) { url -> ExternalBrowser.open(context, url) }
    }
    Text(text, modifier, color = colors.onSurface, fontSize = 11.sp, lineHeight = 15.sp)
}

private fun attributionText(credits: List<String>, linkColor: Color, onOpen: (String) -> Unit): AnnotatedString =
    buildAnnotatedString {
        val styles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
        credits.forEachIndexed { index, credit ->
            if (index > 0) append(MapAttribution.SEPARATOR)
            MapAttribution.segments(credit).forEach { segment ->
                val url = segment.url
                if (url == null) append(segment.text)
                else withLink(LinkAnnotation.Clickable(url, styles) { onOpen(url) }) { append(segment.text) }
            }
        }
    }
