package com.otakam.app.ui.poi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoiSymbolTest {
    @Test fun `la valeur en base donne le symbole`() {
        assertEquals(PoiSymbol.PIN, PoiSymbol.of("pin"))
        assertEquals(PoiSymbol.DISC, PoiSymbol.of("disc"))
    }

    /** Une valeur inconnue (base venue d'une version future, ou abimee) retombe sur la pastille, le defaut. */
    @Test fun `une valeur inconnue retombe sur la pastille`() {
        assertEquals(PoiSymbol.DISC, PoiSymbol.of(""))
        assertEquals(PoiSymbol.DISC, PoiSymbol.of("square"))
    }

    @Test fun `les cles sont distinctes et la pastille tient dans l image`() {
        assertEquals(PoiSymbol.entries.size, PoiSymbol.entries.map { it.key }.toSet().size)
        assertTrue(PoiSymbol.DISC_SCALE in 0.5f..1f)
        assertTrue(PoiSymbol.DISC_ICON_SCALE < 1f)
    }
}
