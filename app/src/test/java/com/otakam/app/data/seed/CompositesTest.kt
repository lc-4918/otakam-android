package com.otakam.app.data.seed

import com.otakam.app.data.db.CompositeSortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Integrite des composites livres avec l'app. Un composite ne porte que des identifiants de
 *  fournisseurs : une faute de frappe n'echoue nulle part, elle donne une couche muette a l'ecran. */
class CompositesTest {
    private val all = Composites.defaults()
    private val providers = Providers.defaults().associateBy { it.id }

    @Test fun `les deux couches referencent des fonds du catalogue`() {
        all.forEach {
            assertTrue("${it.name} : arriere-plan ${it.backgroundProviderId} inconnu",
                it.backgroundProviderId in providers)
            assertTrue("${it.name} : premier plan ${it.foregroundProviderId} inconnu",
                it.foregroundProviderId in providers)
        }
    }

    /** Un premier plan opaque masquerait entierement son arriere-plan : le composite n'aurait plus d'objet. */
    @Test fun `le premier plan est une surcouche transparente`() {
        all.forEach {
            val fg = providers.getValue(it.foregroundProviderId)
            assertTrue("${it.name} : ${fg.id} n'est pas transparent", fg.transparent)
        }
    }

    @Test fun `les opacites sont dans la plage attendue`() {
        all.forEach { assertTrue("${it.name} : ${it.foregroundOpacity}", it.foregroundOpacity in 0f..1f) }
    }

    /** Contigus, mais a partir de [CompositeSortOrder] : les composites se rangent apres tous les fonds,
     *  semes comme importes, et leurs ordres partent donc de ce rang-la et non de zero. */
    @Test fun `les ordres de tri sont uniques et contigus`() {
        val orders = all.map { it.sortOrder }.sorted()
        assertEquals((CompositeSortOrder until CompositeSortOrder + all.size).toList(), orders)
    }

    /** La Communaute sur le fond Otakam, prete mais decochee (Luc, 2026-12-22). */
    @Test fun `the community composite is seeded unchecked`() {
        val community = all.single { it.name == Composites.COMMUNITY_NAME }
        assertEquals("Otakam + Communauté", community.name)
        assertEquals("otakam" to "community", community.backgroundProviderId to community.foregroundProviderId)
        assertEquals(1f, community.foregroundOpacity, 0f)
        assertEquals(false, community.enabled)
    }

    /** Composite semé par défaut : l'AF3V par-dessus le fond Otakam, a pleine opacite. */
    @Test fun `le composite af3v est seme tel quel`() {
        val c = all.single { it.name == Composites.DEFAULT_NAME }
        assertEquals("otakam", c.backgroundProviderId)
        assertEquals("Otakam + Af3v", c.name)
        assertEquals("af3v", c.foregroundProviderId)
        assertEquals(1f, c.foregroundOpacity, 0f)
        assertTrue(c.enabled)
    }
}
