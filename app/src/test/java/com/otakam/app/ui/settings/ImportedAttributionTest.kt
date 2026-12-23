package com.otakam.app.ui.settings

import com.otakam.app.data.backup.ProviderExportEntry
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.data.seed.Providers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Restaurer un export d'avant les mentions ne doit pas les effacer. */
class ImportedAttributionTest {
    private fun entry(id: String, attribution: String?, builtin: Boolean = true) = ProviderExportEntry(id = id, name = id,
        groupName = "Monde", type = "XYZ", urlTemplate = "https://t", attribution = attribution, builtin = builtin)

    private val existing = ProviderEntity(id = "osm", name = "osm", groupName = "Monde", type = "XYZ",
        urlTemplate = "https://t", attribution = "En place")

    @Test fun `the file wins, then the installed map, then the shipped one`() {
        assertEquals("Du fichier", importedAttribution(entry("osm", "Du fichier"), existing))
        assertEquals("En place", importedAttribution(entry("osm", ""), existing))
        assertNotNull(Providers.attributionOf("osm"))
        assertEquals(Providers.attributionOf("osm"), importedAttribution(entry("osm", null), null))
    }

    @Test fun `a map added by hand gets no invented source`() {
        assertNull(importedAttribution(entry("osm", null, builtin = false), null))
        assertNull(importedAttribution(entry("inconnue", null), null))
    }

    /** Retiree de l'application, la carte revient avec sa source. */
    @Test fun `restoring a retired map keeps its source`() {
        assertEquals(Providers.retired().first { it.id == "af3v" }.attribution, importedAttribution(entry("af3v", null), null))
        assertNotNull(importedAttribution(entry("hu", null), null))
    }

    /** Une ancienne liste de cartes restauree remet la carte de l'AF3V avec sa legende. */
    @Test fun `restoring a list of maps keeps the legend`() {
        val installed = Providers.retired().first { it.id == "af3v" }
        assertEquals("legends/af3v.png", importedLegendAsset(entry("af3v", null), installed))
        assertEquals("legends/af3v.png", importedLegendAsset(entry("af3v", null), null))
        assertNull(importedLegendAsset(entry("af3v", null, builtin = false), null))
        assertNull(importedLegendAsset(entry("osm", null), existing))
    }
}
