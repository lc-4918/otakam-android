package com.otakam.app.ui.points

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** L'altitude d'un waypoint : le separateur de la langue a l'ecran, le point dans le fichier. */
class FieldMetaTest {

    @Test fun `l'altitude s'ecrit avec le separateur de la langue`() {
        assertEquals("788,3", localizedElevation("788.3", Locale.FRANCE))
        assertEquals("788.3", localizedElevation("788.3", Locale.US))
        assertEquals("1788,3", localizedElevation("1788.2999", Locale.GERMANY))
        assertEquals("2100", localizedElevation("2100.0", Locale.FRANCE))
    }

    @Test fun `ce qui n'est pas un nombre reste tel quel`() {
        assertEquals("environ 800", localizedElevation("environ 800", Locale.FRANCE))
        assertEquals("NaN", localizedElevation("NaN", Locale.FRANCE))
    }

    @Test fun `l'editeur rend l'altitude au format du fichier, sans la changer`() {
        val shown = fieldEditValue("ele", "788.3125", Locale.FRANCE)
        assertEquals("788,3125", shown)
        assertEquals("788.3125", fieldStoredValue("ele", shown))
        assertEquals("environ 800,5", fieldStoredValue("ele", "environ 800,5"))
    }

    @Test fun `les autres champs ne changent pas`() {
        assertEquals("1.5", fieldEditValue("debit", "1.5", Locale.FRANCE))
        assertEquals("1,5", fieldStoredValue("debit", "1,5"))
    }
}
