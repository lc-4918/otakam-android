package com.otakam.app.elevation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Requetes et reponses des deux services altimetriques.
 *
 * Memes raisons de les verrouiller que pour le geocodeur et le moteur d'itineraire : une URL mal formee ou
 * une reponse mal lue ne leve rien. La couche s'importe alors sans altitude, ce qui est exactement ce qui
 * arrive quand le fichier n'en portait pas - la faute serait invisible.
 */
class ElevationSourcesTest {

    private val alpe = LonLat(6.0833, 45.1833)

    // ---------- IGN ----------

    @Test fun `la requete IGN aligne les points dans l'ordre, lon d'un cote lat de l'autre`() {
        val u = IgnElevation.url(IgnElevation.DEFAULT_URL, listOf(alpe, LonLat(2.5, 48.8)))
        assertTrue(u, "lon=6.083300|2.500000" in u)
        assertTrue(u, "lat=45.183300|48.800000" in u)
        assertTrue(u, "delimiter=|" in u)
        assertTrue(u, "zonly=true" in u)
    }

    /** Sans ressource nommee, le service repond 405 : ce n'est pas un parametre facultatif. */
    @Test fun `la requete IGN nomme sa ressource`() {
        assertTrue("resource=ign_rge_alti_wld" in IgnElevation.url(IgnElevation.DEFAULT_URL, listOf(alpe)))
    }

    @Test fun `la requete IGN garde le point decimal en locale francaise`() {
        val defaut = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            val u = IgnElevation.url(IgnElevation.DEFAULT_URL, listOf(alpe))
            assertTrue("virgule decimale dans l'URL", "6,08" !in u)
            assertTrue(u, "lon=6.083300" in u)
        } finally {
            Locale.setDefault(defaut)
        }
    }

    /** Une base deja porteuse d'une chaine de requete (instance derriere un proxy) garde la sienne. */
    @Test fun `la requete IGN se colle a une base deja parametree`() {
        val u = IgnElevation.url("https://exemple.fr/alti?token=abc", listOf(alpe))
        assertTrue(u, "token=abc&resource=" in u)
    }

    @Test fun `la reponse IGN rend une altitude par point demande`() {
        val z = IgnElevation.parse("""{"elevations": [2256.6, 1024.0]}""", 2)
        assertEquals(listOf(2256.6, 1024.0), z)
    }

    /** Hors couverture, le service ne repond pas une erreur mais cette valeur : c'est elle qui envoie le
     *  point vers le modele mondial, sans qu'aucune frontiere soit codee dans l'application. */
    @Test fun `hors couverture, l'IGN rend un trou et non une altitude`() {
        val z = IgnElevation.parse("""{"elevations": [-99999.0, 1024.0]}""", 2)
        assertEquals(listOf(null, 1024.0), z)
    }

    /** Une reponse dont on ne sait plus a quel point chaque valeur se rapporte poserait des altitudes sur
     *  les mauvais points : elle est rejetee en bloc. */
    @Test fun `une reponse IGN de taille inattendue est refusee en entier`() {
        assertNull(IgnElevation.parse("""{"elevations": [2256.6]}""", 2))
        assertNull(IgnElevation.parse("""<html>Service indisponible</html>""", 1))
    }
}
