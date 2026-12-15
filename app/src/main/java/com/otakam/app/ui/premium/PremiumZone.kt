package com.otakam.app.ui.premium

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.premium.PremiumStatus

/** La porte des fonctions premium de l'ecran en cours ; par defaut, rien n'est ouvert et rien ne s'affiche. */
val LocalPremiumGate = staticCompositionLocalOf { PremiumGate { PremiumStatus() } }

/** Les couleurs du contour, dans l'ordre de l'arc-en-ciel, la premiere reprise a la fin pour boucler. */
private val RainbowColors = listOf(
    Color(0xFFFF5F6D), Color(0xFFFFB347), Color(0xFFF9F871), Color(0xFF7BE495),
    Color(0xFF4FC3F7), Color(0xFF9575CD), Color(0xFFFF5F6D),
)

/** Duree d'un tour du degrade : lent, il brille sans attirer l'oeil comme un clignotement. */
private const val ShineCycleMs = 6_000

/** La hauteur de la puce : celle d'un petit bouton plein. */
private val ChipHeight = 32.dp

/**
 * La zone des fonctions premium, maquette validee par Luc le 2026-12-15 (variante A) : un contour arc-en-ciel
 * dont le degrade defile lentement, avec un leger halo, et la puce "Premium" posee sur le trait en haut a
 * gauche, a l'aspect d'un bouton plein du theme. Le contenu commence sous la puce, qui ne recouvre rien.
 *
 * [thin] : la variante fine, posee dans une carte (l'itineraire hors ligne, dans l'accordeon du calcul
 * d'itineraire) - trait de 2 dp au lieu de 2,5, coins plus serres.
 *
 * Le degrade se lit a l'etape du dessin : il defile sans recomposer la zone.
 */
@Composable
fun PremiumZone(
    modifier: Modifier = Modifier,
    thin: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val stroke: Dp = if (thin) 2.dp else 2.5.dp
    val corner: Dp = if (thin) 16.dp else 22.dp
    val shift = rememberInfiniteTransition(label = "premium_shine").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(ShineCycleMs, easing = LinearEasing), RepeatMode.Restart),
        label = "premium_shine_shift",
    )
    Box(modifier.fillMaxWidth().testTag("premium_zone")) {
        Column(
            Modifier
                .padding(top = ChipHeight / 2)
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val width = stroke.toPx()
                    val period = size.width * 1.5f
                    val start = shift.value * period
                    val brush = Brush.linearGradient(
                        RainbowColors, start = Offset(start, 0f), end = Offset(start + period, 0f),
                        tileMode = TileMode.Repeated,
                    )
                    val radius = CornerRadius(corner.toPx())
                    val inset = width / 2
                    val frame = Size(size.width - width, size.height - width)
                    // Le halo d'abord, large et transparent, puis le trait net par-dessus.
                    drawRoundRect(brush, Offset(inset, inset), frame, radius, alpha = 0.22f, style = Stroke(width * 3.5f))
                    drawRoundRect(brush, Offset(inset, inset), frame, radius, style = Stroke(width))
                }
                .padding(
                    start = if (thin) 2.dp else 10.dp, end = if (thin) 2.dp else 10.dp,
                    top = ChipHeight / 2 + if (thin) 6.dp else 12.dp, bottom = if (thin) 4.dp else 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (thin) 0.dp else 10.dp),
            content = content,
        )
        PremiumChip(Modifier.offset(x = if (thin) 14.dp else 18.dp))
    }
}

/** La puce "Premium" : un petit bouton plein du theme, etoile comprise, qui ne fait rien d'autre que dire. */
@Composable
fun PremiumChip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(ChipHeight).testTag("premium_chip"),
        shape = RoundedCornerShape(ChipHeight / 2),
        color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 1.dp,
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
            Text(stringResource(R.string.premium_chip), style = MaterialTheme.typography.labelLarge)
        }
    }
}
