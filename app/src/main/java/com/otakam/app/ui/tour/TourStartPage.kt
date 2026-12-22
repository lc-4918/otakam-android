package com.otakam.app.ui.tour

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.ui.theme.smallButtonBackground
import com.otakam.app.ui.theme.smallButtonContent

/** Les velos, au cadrage regle par Luc sur la maquette (zoom 100, x 50, y 84). */
private val BikesAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = 0.68f)

/**
 * "Par ou commencer ?" : les velos, les visites de l'essentiel, et toutes les autres a un geste.
 *
 * Commune a l'accueil du premier lancement et a la fenetre qu'ouvre "Visites guidees" dans les reglages.
 */
@Composable
internal fun TourStartContent(
    completed: Set<GuidedTour>,
    onChoose: (GuidedTour) -> Unit,
    onAllTours: () -> Unit,
    photoHeight: Dp,
    rowColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // Assombrie en haut : la barre de statut passe dessus.
        Image(
            painterResource(R.drawable.onboarding_bikes), null,
            Modifier.fillMaxWidth().height(photoHeight).drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.47f), 0.3f to Color.Transparent))
            },
            alignment = BikesAlignment, contentScale = ContentScale.Crop,
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).widthIn(max = 528.dp).fillMaxWidth()
                .padding(horizontal = 24.dp).padding(top = 16.dp).testTag("tour_start"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.onboarding_tours_title), Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.onboarding_tours_text), Modifier.padding(bottom = 4.dp),
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GuidedTour.entries.filter { it.group == TourGroup.ESSENTIAL }.forEach { tour ->
                TourRow(tour, completed = tour in completed, onClick = { onChoose(tour) }, color = rowColor, showsSteps = false)
            }
            TextButton(onClick = onAllTours, modifier = Modifier.align(Alignment.CenterHorizontally).testTag("tour_start_all")) {
                Text(stringResource(R.string.onboarding_all_tours, GuidedTour.listed.size))
            }
        }
    }
}

/** La meme page, en fenetre : "Visites guidees", au menu du logo dans les reglages (demande de Luc, 2026-12-22). */
@Composable
internal fun TourStartDialog(
    completed: Set<GuidedTour>, onChoose: (GuidedTour) -> Unit, onAllTours: () -> Unit, onDismiss: () -> Unit,
) {
    TourDialog(onDismiss) {
        Box(Modifier.testTag("tour_start_dialog")) {
            TourStartContent(completed, onChoose, onAllTours, photoHeight = 180.dp, rowColor = MaterialTheme.colorScheme.surface)
            // Sur une photo, la croix garde son fond.
            IconButton(
                onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                colors = IconButtonDefaults.iconButtonColors(smallButtonBackground(translucent = true), smallButtonContent()),
            ) { Icon(Icons.Filled.Close, stringResource(R.string.action_close)) }
        }
    }
}
