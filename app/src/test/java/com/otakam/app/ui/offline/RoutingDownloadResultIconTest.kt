package com.otakam.app.ui.offline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.otakam.app.R
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** La fin d'un telechargement se dessine de la couleur des autres boutons, et annonce l'echec comme la reussite. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class RoutingDownloadResultIconTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun `la reussite et l'echec prennent la couleur donnee`() {
        var failed by mutableStateOf(false)
        compose.setContent {
            MaterialTheme { Box(Modifier.background(Color.Black)) { RoutingDownloadResultIcon(failed, tint = Color.White) } }
        }
        assertDrawnInWhite(R.string.routing_download_done_title)
        compose.runOnIdle { failed = true }
        assertDrawnInWhite(R.string.routing_download_failed_title)
    }

    private fun assertDrawnInWhite(description: Int) {
        val bounds = compose.onNodeWithContentDescription(compose.activity.getString(description))
            .fetchSemanticsNode().boundsInRoot
        // Dessin direct de la vue : captureToImage attend une image que Robolectric ne produit pas.
        val bitmap = compose.runOnIdle {
            val view = compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        val whitePixels = (bounds.left.toInt() until bounds.right.toInt()).sumOf { x ->
            (bounds.top.toInt() until bounds.bottom.toInt()).count { y -> bitmap.getPixel(x, y) == Color.White.toArgb() }
        }
        assertTrue("pixels blancs : $whitePixels", whitePixels > bounds.width * bounds.height / 10)
    }
}
