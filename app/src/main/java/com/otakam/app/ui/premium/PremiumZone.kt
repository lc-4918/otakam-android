package com.otakam.app.ui.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.premium.PremiumStatus

/** La porte des fonctions premium de l'ecran en cours ; par defaut, rien n'est ouvert et rien ne s'affiche. */
val LocalPremiumGate = staticCompositionLocalOf { PremiumGate { PremiumStatus() } }

/**
 * Les ors du contour, du plus sombre au reflet clair : un degrade fixe en diagonale, qui donne au trait
 * l'aspect d'un metal dore sans animation (Luc, 2026-12-15 : l'arc-en-ciel anime ecarte).
 */
private val GoldColors = listOf(
    Color(0xFFA67C1B), Color(0xFFD4AF37), Color(0xFFF3DC8C), Color(0xFFD4AF37), Color(0xFFA67C1B),
)

/** La hauteur de la puce : celle d'un petit bouton plein. */
private val ChipHeight = 32.dp

/**
 * La zone des fonctions premium : un contour dore, fixe (l'arc-en-ciel anime de la maquette a ete ecarte par
 * Luc le 2026-12-15), et la puce "Premium" posee sur le trait en haut a gauche, a l'aspect d'un bouton plein
 * du theme. Le contenu commence sous la puce, qui ne recouvre rien.
 *
 * [thin] : la variante fine, posee dans une carte (l'itineraire hors ligne, dans l'accordeon du calcul
 * d'itineraire) - trait de 2 dp au lieu de 2,5, coins plus serres.
 */
@Composable
fun PremiumZone(
    modifier: Modifier = Modifier,
    thin: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val stroke: Dp = if (thin) 2.dp else 2.5.dp
    val corner: Dp = if (thin) 16.dp else 22.dp
    Box(modifier.fillMaxWidth().testTag("premium_zone")) {
        Column(
            Modifier
                .padding(top = ChipHeight / 2)
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val width = stroke.toPx()
                    val brush = Brush.linearGradient(GoldColors, start = Offset.Zero, end = Offset(size.width, size.height))
                    val inset = width / 2
                    drawRoundRect(
                        brush, Offset(inset, inset), Size(size.width - width, size.height - width),
                        CornerRadius(corner.toPx()), style = Stroke(width),
                    )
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

/** Les ors de la puce d'un compte premium, plus clairs que ceux du contour : un texte sombre s'y lit. */
private val BadgeGold = Brush.linearGradient(listOf(Color(0xFFD4AF37), Color(0xFFF3DC8C), Color(0xFFD4AF37)))
private val OnBadgeGold = Color(0xFF3A2B00)

/**
 * La mention d'un compte premium, sur la photo du profil : en or, la ou [PremiumChip] (verte) annonce une offre.
 */
@Composable
fun PremiumBadge(modifier: Modifier = Modifier) {
    Row(
        modifier.heightIn(min = 26.dp).background(BadgeGold, RoundedCornerShape(50)).padding(start = 8.dp, end = 11.dp)
            .testTag("premium_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp), tint = OnBadgeGold)
        Text(stringResource(R.string.premium_chip), color = OnBadgeGold, fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelLarge)
    }
}

/** L'icone d'une fonction premium dans son carre arrondi : la presentation et l'encart du profil. */
@Composable
internal fun PremiumFeatureIcon(icon: ImageVector) {
    Box(
        Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
