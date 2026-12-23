package com.otakam.app.ui.tour

import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.data.imp.LayerImporter
import com.otakam.app.data.repo.LocalImagePath
import com.otakam.app.domain.model.PropValue
import com.otakam.app.elevation.ElevationFiller
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.routes.demoTrip
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = TestOtakamApp::class)
class DemoTrackTest {
    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val route = DemoRoute.load(app)
    private val store = DemoTrackStore(app, app.repository)

    @Test fun `la trace d'exemple a un profil et un waypoint rempli, et s'en va avec sa photo`() = runBlocking {
        val track = store.obtain(route)
        assertTrue("jamais envoyee au compte", track.layer.localOnly)
        assertTrue(track.samples.size > 100 && track.samples.any { it.z > 0 })
        val values = track.waypoint.props.values
        val photo = values.filterIsInstance<PropValue.Image>().single().let { File(LocalImagePath.resolve(it.path)) }
        assertTrue(photo.isFile)
        assertTrue("un lien", values.any { it is PropValue.Link })
        assertEquals("deja la, elle n'est pas importee deux fois", track.layer.id, store.obtain(route).layer.id)

        store.remove()
        assertNull(app.repository.layers.byId(track.layer.id))
        assertFalse(photo.exists())
        store.remove()
    }

    /** Un seul trou, et l'import interroge le service d'altitude : la visite attendait un serveur, parfois 30 s. */
    @Test fun `la trace d'exemple s'importe sans rien demander au reseau`() {
        val gpx = DemoTrackGpx.write(DemoTrackGpx.points(route), "Eau", "Texte", "photo.jpg")
        val parsed = LayerImporter.parse(gpx.toByteArray(), "exemple.gpx")
        assertTrue(parsed.points.isNotEmpty() && parsed.lines.isNotEmpty())
        assertFalse(ElevationFiller.hasHoles(parsed.points, parsed.lines))
    }

    @Test fun `la sortie d'exemple s'arrete ou l'on en est`() = runBlocking {
        val samples = store.obtain(route).samples
        val trip = demoTrip(samples, samples.last().x / 2)
        assertEquals(samples.last().x / 2, trip.distanceM, 0.1)
        assertTrue(trip.ascentM > 0 && trip.descentM > 0 && trip.movingMs > 0)
        store.remove()
    }

    @Test fun `la carte hybride d'exemple pose une couche transparente sur un fond, meme sans les cartes livrees`() {
        val base = ProviderEntity("base", "Base", "Monde", "XYZ", "")
        val overlay = ProviderEntity("overlay", "Overlay", "Overlays", "XYZ", "", transparent = true)
        val hybrid = DemoMaps.hybrid(listOf(overlay, base), "Exemple")
        assertEquals("overlay", hybrid.foregroundProviderId)
        assertEquals("base", hybrid.backgroundProviderId)
        assertNotNull(DemoMaps.fixedThumbnail(DemoMaps.downloadedArea("Zone").id))
        assertNull(DemoMaps.fixedThumbnail("base"))
    }
}
