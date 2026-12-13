package com.tunturo.app.poi

import com.tunturo.app.domain.model.PoiCategory
import java.net.URLEncoder

/**
 * Ce qu'une photo de Wikimedia Commons porte de plus qu'un lieu : son fichier, le zoom a partir duquel elle
 * se montre, et le credit que sa licence impose d'afficher.
 */
data class PoiPhoto(val file: String, val minZoom: Int, val author: String, val license: String) {

    /** L'auteur et la licence, ou la licence seule pour une photo du domaine public sans auteur connu. */
    val credit: String get() = listOf(author, license).filter { it.isNotBlank() }.joinToString(", ")

    val pageUrl: String get() = "https://commons.wikimedia.org/wiki/File:${encodedFile()}"

    /** Commons ne sert que quelques largeurs (960, 1920...) : en demander une autre echoue. */
    fun imageUrl(width: Int): String =
        "https://commons.wikimedia.org/wiki/Special:FilePath/${encodedFile()}?width=$width"

    private fun encodedFile() = URLEncoder.encode(file, "UTF-8").replace("+", "%20")

    companion object {
        const val BUBBLE_WIDTH = 960
        const val FULLSCREEN_WIDTH = 1920
    }
}

/**
 * L'index des photos embarque dans l'application (cf. tools/photo-index) : choisies et classees a l'avance,
 * elles se posent sans requete. Seules les images viennent du reseau, quand on en ouvre une.
 */
object PhotoIndex {
    const val ASSET = "photos/photos.tsv"
    private const val FIELD_COUNT = 7

    /** Une ligne par photo : fichier, latitude, longitude, zoom, lieu, auteur, licence. Une ligne illisible est ignoree. */
    fun parse(lines: Sequence<String>): List<Poi> = lines.mapIndexedNotNull { index, line ->
        val fields = line.split('\t')
        if (fields.size != FIELD_COUNT) return@mapIndexedNotNull null
        val lat = fields[1].toDoubleOrNull() ?: return@mapIndexedNotNull null
        val lon = fields[2].toDoubleOrNull() ?: return@mapIndexedNotNull null
        val minZoom = fields[3].toIntOrNull() ?: return@mapIndexedNotNull null
        val photo = PoiPhoto(fields[0], minZoom, fields[5], fields[6])
        Poi(
            uuid = "photo:$index",
            label = labelOf(photo.file, fields[4]),
            lat = lat, lon = lon,
            // Sans effet sur une photo, qui ne suit pas le filtre des categories (cf. PoiState).
            category = PoiCategory.entries.first(),
            imageUrl = photo.imageUrl(PoiPhoto.BUBBLE_WIDTH),
            webUrl = photo.pageUrl,
            photo = photo,
        )
    }.toList()

    /** Le nom du lieu, ou a defaut celui du fichier sans son extension. */
    private fun labelOf(file: String, place: String): String =
        place.ifBlank { file.substringBeforeLast('.').replace('_', ' ') }.replaceFirstChar { it.uppercase() }
}
