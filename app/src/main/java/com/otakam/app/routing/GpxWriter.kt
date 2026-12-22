package com.otakam.app.routing

import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import com.otakam.app.domain.model.Sample
import com.otakam.app.domain.model.TrackPoint
import java.time.Instant

/**
 * Écriture d'un itinéraire calculé en GPX 1.1.
 *
 * Un seul écrivain sert les deux sorties du planificateur : le téléchargement du fichier, et l'import du
 * parcours en couche - l'import de l'application prend des octets de fichier et sait déjà lire le GPX
 * (cf. `LayerImporter`). Passer par le même format évite un second chemin d'entrée dans la base, et
 * garantit qu'un parcours importé est exactement celui qu'on aurait téléchargé.
 *
 * Une trace (`trk`), et non une route (`rte`) : le GPX distingue l'itinéraire à suivre, réduit à ses
 * points de passage, du chemin réellement parcouru, point par point. Ce que rend le moteur est une
 * polyligne complète avec ses altitudes ; c'est une trace, et c'est ce que l'application sait profiler.
 *
 * Sans dépendance Android : vérifiable sans émulateur.
 */
object GpxWriter {

    /** L'espace de noms des champs propres a l'application, relus par `LayerImporter`. */
    const val FIELD_NAMESPACE = "https://otakam.com/gpx/1"

    /** L'element d'un champ libre, dans [FIELD_NAMESPACE] : attribut `name`, et `href` pour un lien. */
    const val FIELD_ELEMENT = "field"

    /**
     * Document GPX d'un parcours, [name] en titre.
     *
     * Les coordonnées et altitudes passent par `toString()`, insensible à la locale : `format()` écrirait
     * une virgule décimale en français, et le fichier serait refusé par tout lecteur de GPX - à commencer
     * par celui de l'application.
     *
     * Aucun horodatage : un itinéraire planifié n'a pas été parcouru, et dater ses points en ferait passer
     * le calcul pour un enregistrement. Le profil s'en accommode, le temps y étant facultatif.
     */
    fun write(name: String, samples: List<Sample>, hasElevation: Boolean): ByteArray = buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        append("""<gpx version="1.1" creator="Otakam" xmlns="http://www.topografix.com/GPX/1/1">""").append('\n')
        append("  <metadata><name>").append(escape(name)).append("</name></metadata>\n")
        append("  <trk>\n    <name>").append(escape(name)).append("</name>\n    <trkseg>\n")
        for (s in samples) {
            append("""      <trkpt lat="${s.lat}" lon="${s.lon}">""")
            if (hasElevation) append("<ele>${s.z}</ele>")
            append("</trkpt>\n")
        }
        append("    </trkseg>\n  </trk>\n</gpx>\n")
    }.toByteArray(Charsets.UTF_8)

    /**
     * Document GPX d'une **couche** : ses waypoints, puis ses traces, un segment par ligne.
     *
     * Le même écrivain que pour un parcours calculé, et non un second : ce qui sort de l'application doit
     * être lisible par elle (cf. `LayerImporter`), et deux écrivains finiraient par diverger sur un détail
     * - l'ordre des éléments, l'échappement - qu'aucun test ne rattraperait des deux côtés à la fois.
     *
     * Les champs standard d'un waypoint (nom, commentaire, description, symbole, type, altitude) ont leur
     * balise. Les liens et les champs libres partent aussi (Luc, 2026-12-22), sans perdre leur nom : tout ce
     * qui n'a pas de balise va dans `<extensions>`, l'endroit que le format prevoit pour cela, et un lien
     * s'ecrit EN PLUS en `<link>`, que les autres applications savent lire. **Seules les photos ne sortent
     * pas** : ce sont des fichiers, et le GPX n'est que du texte.
     *
     * L'ordre des éléments n'est pas libre : le schéma GPX 1.1 impose `ele` puis `time`, puis le nom, le
     * commentaire, la description, les liens, le symbole, le type, et les extensions en dernier. Un lecteur
     * strict refuse le fichier entier pour une inversion.
     */
    fun writeLayer(
        name: String,
        points: List<PointFeature>,
        lines: List<List<TrackPoint>>,
    ): ByteArray = buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        val declaration = if (points.any { hasExtraFields(it) }) " xmlns:otakam=\"$FIELD_NAMESPACE\"" else ""
        append("""<gpx version="1.1" creator="Otakam" xmlns="http://www.topografix.com/GPX/1/1"$declaration>""").append('\n')
        append("  <metadata><name>").append(escape(name)).append("</name></metadata>\n")
        points.forEach { appendWaypoint(it) }
        if (lines.isNotEmpty()) {
            append("  <trk>\n    <name>").append(escape(name)).append("</name>\n")
            lines.forEach { seg ->
                append("    <trkseg>\n")
                seg.forEach { pt ->
                    append("""      <trkpt lat="${pt.lat}" lon="${pt.lon}">""")
                    pt.ele?.let { append("<ele>").append(it).append("</ele>") }
                    pt.timeMs?.let { append("<time>").append(Instant.ofEpochMilli(it)).append("</time>") }
                    append("</trkpt>\n")
                }
                append("    </trkseg>\n")
            }
            append("  </trk>\n")
        }
        append("</gpx>\n")
    }.toByteArray(Charsets.UTF_8)

    /** Un waypoint : ses balises standard, ses liens, puis le reste en extensions. */
    private fun StringBuilder.appendWaypoint(point: PointFeature) {
        append("""  <wpt lat="${point.lat}" lon="${point.lon}">""").append('\n')
        elevation(point)?.let { append("    <ele>").append(it).append("</ele>\n") }
        appendStandardTags(point, TAGS_BEFORE_LINKS)
        val extraFields = extraFields(point)
        extraFields.values.filterIsInstance<PropValue.Link>().filter { it.url.isNotBlank() }.forEach { link ->
            append("    <link href=\"").append(escape(link.url.trim())).append("\">")
            if (link.text.isNotBlank()) append("<text>").append(escape(link.text.trim())).append("</text>")
            append("</link>\n")
        }
        appendStandardTags(point, TAGS_AFTER_LINKS)
        if (extraFields.isNotEmpty()) {
            append("    <extensions>\n")
            extraFields.forEach { (key, value) ->
                append("      <otakam:").append(FIELD_ELEMENT).append(" name=\"").append(escape(key)).append('"')
                if (value is PropValue.Link) append(" href=\"").append(escape(value.url.trim())).append('"')
                val content = if (value is PropValue.Link) value.text else (value as PropValue.Text).value
                append('>').append(escape(content.trim())).append("</otakam:").append(FIELD_ELEMENT).append(">\n")
            }
            append("    </extensions>\n")
        }
        append("  </wpt>\n")
    }

    private fun StringBuilder.appendStandardTags(point: PointFeature, tags: List<Pair<String, List<String>>>) =
        tags.forEach { (tag, keys) ->
            val key = keys.firstOrNull { text(point, it) != null } ?: return@forEach
            append("    <").append(tag).append('>').append(escape(text(point, key).orEmpty()))
                .append("</").append(tag).append(">\n")
        }

    /** Les balises standard d'un waypoint, **dans l'ordre qu'impose le schéma**, et les propriétés d'où elles
     *  sortent : "description" est le nom que donne le KML à ce que le GPX appelle "desc", et le premier
     *  trouvé l'emporte. `ele` est écrit avant elles, séparément : c'est le seul qui soit un nombre. */
    private val TAGS_BEFORE_LINKS = listOf(
        "name" to listOf("name"),
        "cmt" to listOf("cmt"),
        "desc" to listOf("desc", "description"),
    )
    private val TAGS_AFTER_LINKS = listOf("sym" to listOf("sym"), "type" to listOf("type"))

    private fun elevation(point: PointFeature): Double? = text(point, "ele")?.toDoubleOrNull()?.takeIf { it.isFinite() }

    /** Ce qu'aucune balise standard ne porte, sous le nom du champ : liens et textes. Ni photo, ni champ vide. */
    private fun extraFields(point: PointFeature): Map<String, PropValue> {
        val written = (TAGS_BEFORE_LINKS + TAGS_AFTER_LINKS)
            .mapNotNullTo(HashSet()) { (_, keys) -> keys.firstOrNull { text(point, it) != null } }
        if (elevation(point) != null) written += "ele"
        return point.props.filter { (key, value) ->
            key !in written && when (value) {
                is PropValue.Text -> value.value.isNotBlank()
                is PropValue.Link -> value.url.isNotBlank() || value.text.isNotBlank()
                is PropValue.Image -> false
            }
        }
    }

    private fun hasExtraFields(point: PointFeature): Boolean = extraFields(point).isNotEmpty()

    /** La valeur texte d'une propriété de waypoint, ou null : une image ou un lien n'a pas de place dans
     *  les champs standard du GPX. */
    private fun text(p: PointFeature, key: String): String? =
        (p.props[key] as? PropValue.Text)?.value?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * Nom de fichier tiré du titre : tout ce qui n'est ni lettre, ni chiffre, ni tiret devient un tiret.
     *
     * Le titre est libre, et l'utilisateur y met volontiers une barre oblique ("Grenoble / Vizille") ou
     * deux-points, qu'un système de fichiers refuse ou interprète comme un chemin.
     */
    fun fileName(name: String, extension: String = "gpx"): String = safeName(name) + "." + extension

    /** Le titre ramene a des caracteres que tout systeme de fichiers accepte ; "itineraire" s'il n'en reste rien. */
    fun safeName(name: String, fallback: String = "itineraire"): String {
        val base = name.trim().map { if (it.isLetterOrDigit() || it == '-') it else '-' }
            .joinToString("").trim('-').replace(Regex("-{2,}"), "-")
        return base.ifBlank { fallback }
    }

    /** Les cinq entités XML. Le titre vient d'une saisie libre, une esperluette y suffit à casser le fichier.
     *  Un caractere de controle, colle depuis ailleurs, n'est permis sous aucune forme : il est retire. */
    private fun escape(s: String): String = s
        .filter { it >= ' ' || it == '\n' || it == '\r' || it == '\t' }
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")
}
