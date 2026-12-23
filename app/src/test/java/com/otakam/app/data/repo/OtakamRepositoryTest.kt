package com.otakam.app.data.repo

import org.junit.Before
import kotlinx.coroutines.runBlocking
import com.otakam.app.data.db.SettingsEntity
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.imp.EmptyLayerException
import kotlinx.coroutines.flow.first
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.db.FolderEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Import bout en bout : parsing, ecriture des fichiers, stats et ligne en base. C'est le chemin que suit
 * chaque fichier depose par l'utilisateur.
 */
@RunWith(RobolectricTestRunner::class)
class OtakamRepositoryTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val repo = OtakamRepository(ctx)
    private val db = AppDatabase.get(ctx)

    private fun bytes(name: String): ByteArray =
        javaClass.classLoader!!.getResourceAsStream("fichiers/$name")!!.readBytes()

    /** Derniere couche inseree. La base est partagee par les methodes de la classe : se fier a l'ordre
     *  de la liste rendrait les tests dependants les uns des autres. */
    private suspend fun derniereCouche(): LayerEntity = db.layers().all().first().maxByOrNull { it.id }!!

    /**
     * Le completement de l'altitude est ETEINT pour ces tests : il est allume par defaut depuis que
     * l'application le propose d'emblee, et il interroge des services d'altimetrie. Ce qu'on eprouve ici
     * est la lecture des fichiers, pas le reseau - et un test qui sort de la machine ne vaut rien.
     */
    @Before fun sansCompletementAltimetrique() = runBlocking {
        val s = db.settings().get() ?: SettingsEntity()
        db.settings().upsert(s.copy(fillMissingElevation = false))
    }

    // ---------- Import nominal ----------

    @Test fun `un gpx 3D importe cree une couche avec ses stats`() = runTest {
        val bounds = repo.importLayer(bytes("wikiloc_soreze-fontbruno-arfons-berniquaut.gpx"),
            "wikiloc.gpx", folderId = null).bounds
        val l = derniereCouche()
        assertTrue("la trace doit etre marquee", l.hasLine)
        assertTrue("les waypoints doivent etre marques", l.hasPoints)
        assertTrue("altitude detectee", l.hasZ)
        assertTrue("temps detecte", l.hasTime)
        assertTrue("distance calculee", l.distance > 1000.0)
        assertTrue("denivele positif calcule", l.ascent > 0.0)
        // bounds : Montagne Noire
        assertEquals(4, bounds.size)
        assertTrue(bounds[0] in 1.5..2.5 && bounds[1] in 43.0..44.0)
        assertTrue(bounds[0] <= bounds[2] && bounds[1] <= bounds[3])
    }

    /** Cas 2D : la trace s'importe, mais hasZ reste faux. C'est lui qui declenche la banniere
     *  "Parcours sans altimetrie" a l'affichage du profil. */
    @Test fun `un gpx 2D importe sans altimetrie`() = runTest {
        repo.importLayer(bytes("test_locus.gpx"), "locus.gpx", folderId = null)
        val l = derniereCouche()
        assertTrue(l.hasLine)
        assertFalse("aucune altitude dans ce fichier", l.hasZ)
        assertEquals("altitude min sans Z", 0.0, l.minEle, 1e-9)
        assertEquals("altitude max sans Z", 0.0, l.maxEle, 1e-9)
    }

    /** La discipline choisie dans "Importer une trace" se garde sur la couche, comme pour un enregistrement. */
    @Test fun `la discipline choisie a l'import est gardee sur la couche`() = runTest {
        repo.importLayer(bytes("test_locus.gpx"), "locus.gpx", folderId = null, routingProfile = "foot")
        assertEquals("foot", derniereCouche().routingProfile)
    }

    @Test fun `l'import ecrit le fichier de geometrie et son rendu`() = runTest {
        repo.importLayer(bytes("test_locus.gpx"), "locus.gpx", folderId = null)
        val l = derniereCouche()
        val src = java.io.File(java.io.File(ctx.filesDir, "layers"), l.geometryFile)
        val map = java.io.File(java.io.File(ctx.filesDir, "layers"), l.geometryFile + ".map")
        assertTrue("fichier source absent", src.exists() && src.length() > 0)
        assertTrue("fichier de rendu absent", map.exists() && map.length() > 0)
    }

    @Test fun `un kmz s'importe comme son kml`() = runTest {
        repo.importLayer(bytes("test.kmz"), "test.kmz", folderId = null)
        val l = derniereCouche()
        assertTrue(l.hasLine)
    }

    // ---------- Fichiers refuses ----------

    /** Un fichier lisible mais sans geometrie est refuse AVANT toute ecriture : une couche vide
     *  n'apparaitrait nulle part sur la carte et polluerait l'arborescence. */
    @Test fun `un fichier vide leve EmptyLayerException`() = runTest {
        val avant = db.layers().all().first().size
        assertThrows(EmptyLayerException::class.java) {
            kotlinx.coroutines.runBlocking {
                repo.importLayer("""{"type":"FeatureCollection","features":[]}""".toByteArray(),
                    "vide.geojson", null)
            }
        }
        assertEquals("aucune couche ne doit avoir ete creee", avant, db.layers().all().first().size)
    }

    @Test fun `EmptyLayerException porte le nom du fichier fautif`() = runTest {
        val e = assertThrows(EmptyLayerException::class.java) {
            kotlinx.coroutines.runBlocking {
                repo.importLayer("""{"type":"FeatureCollection","features":[]}""".toByteArray(),
                    "ma_rando.geojson", null)
            }
        }
        assertEquals("ma_rando.geojson", e.fileName)
    }

    @Test fun `un fichier mal forme leve, sans rien ecrire`() = runTest {
        val avant = db.layers().all().first().size
        assertThrows(Exception::class.java) {
            kotlinx.coroutines.runBlocking { repo.importLayer("{pas du json".toByteArray(), "x.geojson", null) }
        }
        assertEquals(avant, db.layers().all().first().size)
    }

    // ---------- Amorcage ----------

    /**
     * Les echantillons complets gardent TOUS les points de la trace, avec le meme kilometrage que le
     * profil decime : le point courant et la mesure s'y posent sans changer de kilometrage (cf.
     * TrackCursor), et une trace qui change de fichier n'est pas servie depuis un cache perime.
     */
    @Test fun `les echantillons complets gardent tous les points avec le kilometrage du profil`() = runTest {
        repo.importLayer(bytes("wikiloc_soreze-fontbruno-arfons-berniquaut.gpx"), "wikiloc.gpx", folderId = null)
        val layer = derniereCouche()
        val lines = repo.loadTrackLines(layer)
        val detailed = repo.loadDetailedSamples(layer)
        val profiles = repo.loadProfiles(layer)
        assertEquals(lines.size, detailed.size)
        assertEquals(lines.map { it.size }, detailed.map { it.size })
        detailed.zip(profiles).forEach { (samples, profile) ->
            assertEquals(profile.samples.last().x, samples.last().x, 1e-6)
        }
        assertTrue("servi par le cache au second appel", repo.loadDetailedSamples(layer) === detailed)
    }

    @Test fun `l'amorcage installe les fonds et les reglages`() = runTest {
        repo.ensureSeed()
        assertTrue("aucun fond seme", db.providers().count() > 0)
        assertTrue("fond par defaut absent", db.providers().byId("osm") != null)
        assertTrue("une carte retiree ne se seme plus", db.providers().byId("af3v") == null)
        assertTrue("reglages absents", db.settings().get() != null)
    }

    /** A l'installation, la carte par defaut est le fond Otakam seul, pas le composite livre (Luc, 2026-12-22). */
    @Test fun `a l'installation la carte par defaut est le fond Otakam`() = runTest {
        db.openHelper.writableDatabase.apply {
            execSQL("DELETE FROM settings")
            execSQL("DELETE FROM composites")
            execSQL("DELETE FROM providers")
        }
        repo.ensureSeed()
        val hybrid = db.composites().all().first().single { it.name == com.otakam.app.data.seed.Composites.COMMUNITY_NAME }
        assertEquals("otakam", hybrid.backgroundProviderId)
        assertEquals("community", hybrid.foregroundProviderId)
        assertEquals("otakam", db.settings().get()!!.defaultBasemapId)
    }

    /** Amorcage idempotent : il ne doit pas ressusciter les fonds que l'utilisateur a supprimes. */
    @Test fun `l'amorcage ne rejoue pas sur une base deja semee`() = runTest {
        repo.ensureSeed()
        val n = db.providers().count()
        db.providers().byId("osm")?.let { db.providers().delete(it) }
        repo.ensureSeed()
        assertEquals("le fond supprime ne doit pas revenir", n - 1, db.providers().count())
    }

    // ---------- Voies retrouvees (recalage) ----------

    private val voies = com.otakam.app.domain.model.LayerWays(
        lines = listOf(listOf(com.otakam.app.domain.model.WaySegment(120.0, "highway=track surface=gravel"))),
        offNetworkMeters = 12.0,
    )

    @Test fun `les voies d'une couche se gardent et se relisent`() = runTest {
        repo.importLayer(bytes("test_locus.gpx"), "locus.gpx", folderId = null)
        val l = derniereCouche()
        assertEquals(null, repo.loadWays(l))
        repo.saveWays(l, voies)
        assertEquals(voies, repo.loadWays(l))
    }

    /** Des voies gardees decrivaient la trace d'avant : une retouche doit les faire retrouver. */
    @Test fun `retoucher la geometrie oublie les voies`() = runTest {
        repo.importLayer(bytes("test_locus.gpx"), "locus.gpx", folderId = null)
        val l = derniereCouche()
        repo.saveWays(l, voies)
        repo.restoreLayers(listOf(repo.snapshotLayer(l)), emptyList())
        assertEquals(null, repo.loadWays(l))
    }

    @Test fun `supprimer la couche supprime ses voies`() = runTest {
        repo.importLayer(bytes("test_locus.gpx"), "locus.gpx", folderId = null)
        val l = derniereCouche()
        repo.saveWays(l, voies)
        repo.deleteLayer(l)
        val f = java.io.File(java.io.File(ctx.filesDir, "layers"), l.geometryFile + ".ways")
        assertFalse(f.exists())
    }

    // ---------- Suppression du fond par defaut ----------

    private suspend fun fondParDefaut(id: String) {
        db.settings().upsert((db.settings().get() ?: SettingsEntity()).copy(defaultBasemapId = id))
    }

    /** Le fond par defaut supprime : celui des parametres d'origine le remplace. */
    @Test fun `supprimer le fond composite par defaut rend le fond d'origine`() = runTest {
        val id = db.composites().let { dao ->
            dao.upsert(com.otakam.app.data.db.CompositeEntity(id = 4242, name = "Mix",
                backgroundProviderId = "osm", foregroundProviderId = "mapbox_outdoors"))
            4242L
        }
        fondParDefaut(com.otakam.app.map.compositeBasemapId(id))
        repo.deleteComposite(db.composites().all().first().first { it.id == id })
        assertEquals(SettingsEntity().defaultBasemapId, db.settings().get()!!.defaultBasemapId)
    }

    @Test fun `supprimer le fond telecharge par defaut rend le fond d'origine`() = runTest {
        val fond = com.otakam.app.data.db.ProviderEntity(id = "mbtiles_test", name = "Pyrenees",
            groupName = "Local", type = "MBTILES", urlTemplate = "file:///x.mbtiles")
        db.providers().upsert(fond)
        fondParDefaut(fond.id)
        repo.deleteProvider(fond)
        assertEquals(SettingsEntity().defaultBasemapId, db.settings().get()!!.defaultBasemapId)
    }

    /** Un autre fond supprime ne touche pas au fond par defaut. */
    @Test fun `supprimer un autre fond garde le fond par defaut`() = runTest {
        val fond = com.otakam.app.data.db.ProviderEntity(id = "mbtiles_autre", name = "Alpes",
            groupName = "Local", type = "MBTILES", urlTemplate = "file:///y.mbtiles")
        db.providers().upsert(fond)
        fondParDefaut("osm")
        repo.deleteProvider(fond)
        assertEquals("osm", db.settings().get()!!.defaultBasemapId)
    }

    // ---------- Jeu de demonstration ----------

    private val demo get() = ctx.getString(com.otakam.app.R.string.demo_folder_name)

    private suspend fun dossiersDemo() = db.folders().all().first().filter { it.name == demo }

    /** Etat d'une installation neuve : ni drapeau, ni dossier Demo. */
    private suspend fun installationNeuve() {
        ctx.getSharedPreferences("demo_prefs", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        dossiersDemo().forEach { db.folders().erase(it.id) }
        db.settings().upsert((db.settings().get() ?: SettingsEntity()).copy(demoSeeded = false))
    }

    /** Ce que faisaient une copie perimee des reglages, ou "Reinitialiser les reglages" : drapeau a faux. */
    private suspend fun reglagesReecrits() {
        db.settings().upsert(db.settings().get()!!.copy(demoSeeded = false))
    }

    /** Le cas d'un testeur : trois dossiers Demo au fil des mises a jour. */
    @Test fun `la demo n'est posee qu'une fois, meme si les reglages perdent leur drapeau`() = runTest {
        installationNeuve()
        repo.ensureSeed()
        assertEquals(1, dossiersDemo().size)
        reglagesReecrits()
        repo.ensureSeed()
        reglagesReecrits()
        repo.ensureSeed()
        assertEquals(1, dossiersDemo().size)
    }

    /** Une base d'avant, dont le drapeau s'etait deja perdu : le dossier Demo present suffit a le dire. */
    @Test fun `une base d'avant qui a deja sa demo n'en recoit pas d'autre`() = runTest {
        installationNeuve()
        db.folders().insert(FolderEntity(name = demo))
        repo.ensureSeed()
        assertEquals(1, dossiersDemo().size)
    }

    /** Qui supprime la demo ne la voit pas revenir, reglages reinitialises ou non. */
    @Test fun `une demo supprimee ne revient pas`() = runTest {
        installationNeuve()
        repo.ensureSeed()
        dossiersDemo().forEach { db.folders().erase(it.id) }
        reglagesReecrits()
        repo.ensureSeed()
        assertEquals(0, dossiersDemo().size)
    }

    /** TL-27 : l'ancien "Mes parcours", meme renomme, rend son contenu a la racine, une seule fois. */
    @Test fun `l'ancien dossier Mes parcours rend son contenu a la racine`() = runTest {
        val folderId = repo.library.createFolder("Mes sorties renommees", null)
        val layerId = repo.library.insertNewLayer(LayerEntity(name = "Sortie de mai", folderId = folderId, geometryFile = "mai.geojson"))
        com.otakam.app.data.RecordingPrefs.setFolderId(ctx, folderId)
        repo.ensureSeed()
        assertEquals(null, db.folders().byIdIncludingDeleted(folderId))
        assertEquals(null, db.layers().byId(layerId)!!.folderId)
        assertEquals(null, com.otakam.app.data.RecordingPrefs.folderId(ctx))
    }

    /** La demonstration posee au premier lancement reste sur le telephone. */
    @Test fun `la demo importee est locale`() = runTest {
        installationNeuve()
        repo.ensureSeed()
        val demoFolder = dossiersDemo().single()
        assertTrue(demoFolder.localOnly)
        assertFalse(demoFolder.pendingSync)
        val demoLayers = db.layers().all().first().filter { it.folderId == demoFolder.id }
        assertTrue(demoLayers.isNotEmpty())
        assertTrue(demoLayers.all { it.localOnly && !it.pendingSync })
    }

    /** Une demonstration importee avant la base 95 est reconnue et devient locale ; le reste du dossier non. */
    @Test fun `la demo d'une base d'avant devient locale`() = runTest {
        installationNeuve()
        com.otakam.app.data.DemoPrefs.markSeeded(ctx)
        val folderId = repo.library.createFolder(demo, null)
        val demoLayer = repo.library.insertNewLayer(LayerEntity(name = com.otakam.app.data.seed.DemoData.LAYER_NAME, folderId = folderId, geometryFile = "ev1.geojson"))
        val ownLayer = repo.library.insertNewLayer(LayerEntity(name = "A moi", folderId = folderId, geometryFile = "moi.geojson"))
        repo.ensureSeed()
        assertTrue(db.folders().byIdIncludingDeleted(folderId)!!.localOnly)
        assertTrue(db.layers().byId(demoLayer)!!.localOnly)
        assertFalse(db.layers().byId(ownLayer)!!.localOnly)
        assertTrue(db.layers().byId(ownLayer)!!.pendingSync)
    }

    // ---------- la synchronisation des parcours ----------

    /** Un trace recu du compte s'ecrit comme un import : trois fichiers neufs, et des mesures qui le decrivent. */
    @Test fun `a received trace is written under a new file and measured like an import`() = runTest {
        val geoJson = """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},""" +
            """"geometry":{"type":"LineString","coordinates":[[2.0,45.0,100.0],[2.01,45.01,150.0]]}},""" +
            """{"type":"Feature","properties":{"name":"Col"},"geometry":{"type":"Point","coordinates":[2.0,45.0]}}]}"""
        val draft = LayerEntity(name = "Recue", folderId = null, geometryFile = "")
        val described = repo.writeReceivedGeometry(draft, geoJson)
        assertTrue(described.geometryFile.startsWith("layer_sync_"))
        assertTrue(described.hasLine)
        assertTrue(described.hasPoints)
        assertTrue(described.distance > 1000.0)
        assertTrue(described.ascent > 0.0)
        assertTrue(repo.readLayerGeoJson(described)!!.contains("Col"))
        repo.deleteLayerFiles(described.geometryFile)
        assertEquals(null, repo.readLayerGeoJson(described))
    }

    @Test fun `an unreadable received trace is refused`() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.writeReceivedGeometry(LayerEntity(name = "x", folderId = null, geometryFile = ""), "pas du json") }
        }
    }

    @Test fun `une photo retrouvee est copiee dans l'application, une autre garde son chemin`() = runBlocking {
        val photo = java.io.File.createTempFile("photo", ".jpg").apply { writeText("contenu"); deleteOnExit() }
        val gpx = """<gpx version="1.1"><wpt lat="43" lon="1"><link href="/sdcard/a.jpg"/></wpt>
            <wpt lat="43" lon="1"><link href="/sdcard/b.jpg"/></wpt></gpx>"""
        val layerId = repo.importLayer(gpx.toByteArray(), "photos.gpx", folderId = null,
            photos = mapOf("/sdcard/a.jpg" to android.net.Uri.fromFile(photo))).layerId
        val layer = db.layers().byId(layerId)!!
        val paths = LayerGeoJson.parse(java.io.File(ctx.filesDir, "layers/${layer.geometryFile}").readText()).points
            .flatMap { it.props.values }.filterIsInstance<com.otakam.app.domain.model.PropValue.Image>().map { it.path }
        assertEquals("contenu", java.io.File(paths[0]).readText())
        assertTrue(paths[0].endsWith("a.jpg"))
        assertEquals("/sdcard/b.jpg", paths[1])
    }
}
