package com.otakam.app.data.admin

import com.otakam.app.data.db.SettingsDao
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.data.db.routePrefs
import com.otakam.app.domain.model.HillPref
import com.otakam.app.domain.model.RoutingPrefs
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.SurfacePref
import com.otakam.app.domain.model.WayPref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class MobileAdminSettingsTest {

    private val assetFile = File("src/main/assets/${MobileAdminSettings.ASSET_NAME}")

    // ---------- Le fichier livre ----------

    /**
     * Le fichier livre se lit, et porte toutes les cles : c'est le site qui l'ecrit, une cle manquante ou
     * mal orthographiee y passerait inapercue (le defaut du code la remplacerait en silence).
     */
    @Test fun `the shipped file parses and names every key`() {
        val text = assetFile.readText()
        MobileAdminSettings.parse(text)
        val root = Json.parseToJsonElement(text).jsonObject
        assertEquals(setOf("routeEngine", "routePreferences", "services", "layerManager"), root.keys)
        assertEquals(RoutingProfile.entries.map { it.key }.toSet(), root.objectAt("routePreferences").keys)
        RoutingProfile.entries.forEach { profile ->
            assertEquals(setOf("ways", "hills", "surface"), root.objectAt("routePreferences").objectAt(profile.key).keys)
        }
        assertEquals(
            setOf(
                "geocodingUrl", "poiOsmUrl", "valhallaUrl", "brouterUrl",
                "elevationFranceUrl", "elevationWorldUrl", "elevationWorldKey",
            ),
            root.objectAt("services").keys,
        )
        assertEquals(setOf("opacityPct", "mainWidthPct", "catalogWidthPct"), root.objectAt("layerManager").keys)
    }

    /** Le fichier livre ne porte que des valeurs connues : aucune ne retombe sur un defaut. */
    @Test fun `the shipped file holds only valid values`() {
        val settings = MobileAdminSettings.parse(assetFile.readText())
        val applied = settings.applyTo(SettingsEntity())
        assertEquals(settings.routeEngine, applied.routeEngine)
        RoutingProfile.entries.forEach { profile ->
            val written = settings.routePreferences.of(profile)
            assertEquals("${written.ways},${written.hills},${written.surface}", applied.routePrefs(profile).asCsv())
        }
        assertEquals(settings.layerManager.opacityPct, applied.basemapControlOpacityPct)
        assertEquals(settings.layerManager.mainWidthPct, applied.basemapControlWidthPct)
        assertEquals(settings.layerManager.catalogWidthPct, applied.layerCatalogWidthPct)
    }

    // ---------- Application aux reglages ----------

    @Test fun `admin values replace the stored ones`() {
        val admin = MobileAdminSettings(
            routeEngine = "valhalla",
            routePreferences = MobileAdminSettings.RoutePreferences(
                road = MobileAdminSettings.Preferences("roads", "avoid", "paved"),
            ),
            services = MobileAdminSettings.Services(
                geocodingUrl = " https://photon.example.org/api ",
                poiOsmUrl = "https://overpass.example.org/api/interpreter",
                valhallaUrl = "https://valhalla.example.org",
                brouterUrl = "https://brouter.example.org",
                elevationFranceUrl = "https://alti.example.fr",
                elevationWorldUrl = "https://topo.example.org",
                elevationWorldKey = "secret",
            ),
            layerManager = MobileAdminSettings.LayerManager(opacityPct = 80, mainWidthPct = 60, catalogWidthPct = 90),
        )
        val stored = SettingsEntity(
            routeEngine = "brouter", routePrefsRoad = "soft,seek,rough", geocodingUrl = "https://old",
            elevationWorldKey = "old-key", basemapControlOpacityPct = 30, theme = "dark",
        )
        val applied = admin.applyTo(stored)
        assertEquals("valhalla", applied.routeEngine)
        assertEquals(RoutingPrefs(WayPref.ROADS, HillPref.AVOID, SurfacePref.PAVED), applied.routePrefs(RoutingProfile.ROAD_BIKE))
        assertEquals("https://photon.example.org/api", applied.geocodingUrl)
        assertEquals("https://overpass.example.org/api/interpreter", applied.poiOsmUrl)
        assertEquals("https://valhalla.example.org", applied.routingUrl)
        assertEquals("https://brouter.example.org", applied.routingUrlBrouter)
        assertEquals("https://alti.example.fr", applied.elevationIgnUrl)
        assertEquals("https://topo.example.org", applied.elevationWorldUrl)
        assertEquals("secret", applied.elevationWorldKey)
        assertEquals(80, applied.basemapControlOpacityPct)
        assertEquals(60, applied.basemapControlWidthPct)
        assertEquals(90, applied.layerCatalogWidthPct)
        // Ce que l'administration ne fixe pas reste celui de l'utilisateur.
        assertEquals("dark", applied.theme)
    }

    @Test fun `unknown keys and out of range values fall back field by field`() {
        val admin = MobileAdminSettings(
            routeEngine = "osrm",
            routePreferences = MobileAdminSettings.RoutePreferences(
                gravel = MobileAdminSettings.Preferences("roads", "uphill", "gravel"),
            ),
            layerManager = MobileAdminSettings.LayerManager(opacityPct = 5, mainWidthPct = 150, catalogWidthPct = 10),
        )
        val applied = admin.applyTo(SettingsEntity())
        assertEquals("brouter", applied.routeEngine)
        val gravelDefault = RoutingPrefs.defaultFor(RoutingProfile.GRAVEL)
        assertEquals(RoutingPrefs(WayPref.ROADS, gravelDefault.hills, gravelDefault.surface), applied.routePrefs(RoutingProfile.GRAVEL))
        assertEquals(20, applied.basemapControlOpacityPct)
        assertEquals(100, applied.basemapControlWidthPct)
        assertEquals(40, applied.layerCatalogWidthPct)
    }

    /** Un fichier partiel se lit : ce qui manque prend les defauts du code. */
    @Test fun `a partial file takes the code defaults for what it lacks`() {
        val settings = MobileAdminSettings.parse("""{ "routeEngine": "valhalla", "future": 1 }""")
        assertEquals("valhalla", settings.routeEngine)
        assertEquals(MobileAdminSettings.LayerManager(), settings.layerManager)
        assertEquals(
            RoutingPrefs.defaultFor(RoutingProfile.FOOT),
            settings.applyTo(SettingsEntity()).routePrefs(RoutingProfile.FOOT),
        )
    }

    /** Les defauts du code sont ceux des reglages d'origine : sans fichier, rien ne change pour personne. */
    @Test fun `code defaults match the original settings`() {
        val original = SettingsEntity()
        assertEquals(original, MobileAdminSettings().applyTo(original))
    }

    // ---------- La table vue a travers l'administration ----------

    @Test fun `the administered dao applies admin values on read and writes through`() = runBlocking {
        val stored = FakeSettingsDao()
        val dao = AdministeredSettingsDao(stored) { MobileAdminSettings(routeEngine = "valhalla") }
        assertNull(dao.get())
        assertNull(dao.flow().first())
        dao.upsert(SettingsEntity(routeEngine = "brouter", theme = "dark"))
        assertEquals("brouter", stored.row.value?.routeEngine)
        assertEquals("valhalla", dao.get()?.routeEngine)
        assertEquals("valhalla", dao.flow().first()?.routeEngine)
        assertEquals("dark", dao.get()?.theme)
    }

    @Test fun `without admin settings the stored row reads as is`() = runBlocking {
        val stored = FakeSettingsDao()
        val dao = AdministeredSettingsDao(stored) { null }
        dao.upsert(SettingsEntity(routeEngine = "valhalla", routingUrlBrouter = "http://127.0.0.1:1"))
        assertEquals("valhalla", dao.get()?.routeEngine)
        assertEquals("http://127.0.0.1:1", dao.flow().first()?.routingUrlBrouter)
    }

    private class FakeSettingsDao : SettingsDao {
        val row = MutableStateFlow<SettingsEntity?>(null)
        override fun flow(): Flow<SettingsEntity?> = row
        override suspend fun get(): SettingsEntity? = row.value
        override suspend fun upsert(s: SettingsEntity) { row.value = s }
    }

    private fun JsonObject.objectAt(key: String): JsonObject = getValue(key).jsonObject
}
