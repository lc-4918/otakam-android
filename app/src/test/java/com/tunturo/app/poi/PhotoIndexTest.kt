package com.tunturo.app.poi

import com.tunturo.app.ui.components.photoGeoJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhotoIndexTest {

    private fun parse(vararg lines: String) = PhotoIndex.parse(lines.asSequence())

    @Test fun `le lieu nomme la photo, le fichier a defaut`() {
        val photos = parse("Vue_1.jpg\t45.1\t5.7\t8\tmont Aiguille\tJean\tCC0", "Lac_bleu.jpg\t45.1\t5.7\t14\t\t\tCC0")
        assertEquals(listOf("Mont Aiguille", "Lac bleu"), photos.map { it.label })
        assertEquals(listOf("Jean, CC0", "CC0"), photos.map { it.photo?.credit })
    }

    @Test fun `une ligne illisible est ignoree`() {
        assertTrue(parse("", "a.jpg\tx\t5.7\t8\t\tJean\tCC0").isEmpty())
    }

    @Test fun `un nom de fichier accentue donne une adresse valide`() {
        val photo = PoiPhoto("Été & hiver.jpg", 8, "", "CC0")
        assertEquals("https://commons.wikimedia.org/wiki/Special:FilePath/%C3%89t%C3%A9%20%26%20hiver.jpg?width=960",
            photo.imageUrl(PoiPhoto.BUBBLE_WIDTH))
    }

    @Test fun `le zoom d'apparition part dans la couche`() {
        val geojson = photoGeoJson(parse("a.jpg\t45.1\t5.7\t11\t\tJean\tCC0"))
        assertTrue(geojson, "\"coordinates\":[5.7,45.1]" in geojson && "\"__minzoom\":11" in geojson)
    }

    /** L'index livre : chaque ligne se lit, porte sa licence, et tient entre les zooms 8 et 14. */
    @Test fun `l'index embarque est complet`() {
        val lines = File("src/main/assets/${PhotoIndex.ASSET}").readLines()
        val photos = PhotoIndex.parse(lines.asSequence())
        assertEquals(lines.size, photos.size)
        assertTrue(photos.size > 1000)
        assertTrue(photos.all { it.photo!!.license.isNotBlank() && it.photo.minZoom in 8..14 })
    }
}
