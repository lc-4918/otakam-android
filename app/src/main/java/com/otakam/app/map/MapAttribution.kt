package com.otakam.app.map

import com.otakam.app.data.db.ProviderEntity
import java.time.Year

/** Un morceau de mention : du texte, et l'adresse qu'il ouvre s'il est un lien. */
data class AttributionSegment(val text: String, val url: String? = null)

/**
 * Les mentions de source des cartes affichees (OpenStreetMap, IGN...), que leurs licences demandent sur la carte.
 *
 * Une mention est un texte ou les liens sont des balises `<a href>` : la forme des TileJSON et des .mbtiles, que
 * portent donc aussi les cartes importees. Une carte qui cite plusieurs sources les separe par [SEPARATOR].
 */
object MapAttribution {
    const val SEPARATOR = " · "

    /** Remplace par l'annee en cours : la carte allemande demande l'annee de lecture de ses donnees. */
    const val YEAR_TOKEN = "{YEAR}"

    private val anchor = Regex("""<a\b[^>]*?\bhref\s*=\s*(["'])(.*?)\1[^>]*>(.*?)</a\s*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val tag = Regex("<[^>]*>")
    private val bareUrl = Regex("""https?://[^\s<>"',)]+""")
    private val blanks = Regex("\\s+")
    private val numericEntity = Regex("&#(x?)([0-9a-fA-F]+);")
    private val namedEntities = mapOf("&copy;" to "©", "&nbsp;" to " ", "&middot;" to "·", "&quot;" to "\"",
        "&apos;" to "'", "&lt;" to "<", "&gt;" to ">", "&amp;" to "&")

    /** La mention de [provider], annee comprise, ou null s'il n'en a pas. */
    fun of(provider: ProviderEntity, year: Int = Year.now().value): String? =
        provider.attribution?.trim()?.ifEmpty { null }?.replace(YEAR_TOKEN, year.toString())

    /** Les sources citees par [providers], du dessous vers le dessus, chacune une seule fois. */
    fun credits(providers: List<ProviderEntity>): List<String> =
        providers.mapNotNull { of(it) }.flatMap { it.split(SEPARATOR) }
            .map { it.trim() }.filter { credit -> segments(credit).any { it.text.isNotBlank() } }.distinct()

    /**
     * [credit] en morceaux affichables. Seules les adresses web deviennent des liens : la mention d'un fichier
     * importe ne doit pas pouvoir lancer autre chose qu'une page.
     */
    fun segments(credit: String): List<AttributionSegment> {
        val segments = mutableListOf<AttributionSegment>()
        var position = 0
        for (match in anchor.findAll(credit)) {
            addText(segments, credit.substring(position, match.range.first))
            val url = decode(match.groupValues[2]).trim()
            val label = plain(match.groupValues[3])
            if (label.isNotEmpty()) segments += AttributionSegment(label, url.takeIf(::isWebAddress))
            position = match.range.last + 1
        }
        addText(segments, credit.substring(position))
        return segments
    }

    /** [credits] en texte simple, sans les liens. */
    fun plainText(credits: List<String>): String =
        credits.joinToString(SEPARATOR) { credit -> segments(credit).joinToString("") { it.text } }

    private fun addText(segments: MutableList<AttributionSegment>, raw: String) {
        val text = plain(raw)
        var position = 0
        for (match in bareUrl.findAll(text)) {
            if (match.range.first > position) segments += AttributionSegment(text.substring(position, match.range.first))
            segments += AttributionSegment(match.value, match.value)
            position = match.range.last + 1
        }
        if (position < text.length) segments += AttributionSegment(text.substring(position))
    }

    private fun isWebAddress(url: String) =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    private fun plain(html: String): String = decode(html.replace(tag, "")).replace(blanks, " ")

    private fun decode(text: String): String {
        val withCharacters = numericEntity.replace(text) { match ->
            val codePoint = match.groupValues[2].toIntOrNull(if (match.groupValues[1].isEmpty()) 10 else 16)
            if (codePoint != null && Character.isValidCodePoint(codePoint)) String(Character.toChars(codePoint)) else match.value
        }
        return namedEntities.entries.fold(withCharacters) { decoded, (entity, character) -> decoded.replace(entity, character) }
    }
}
