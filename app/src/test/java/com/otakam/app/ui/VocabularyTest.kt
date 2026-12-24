package com.otakam.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Un seul mot par objet dans chaque langue (liste validee par Luc le 2026-12-22,
 * docs/roadmap/coherence-et-aide/SUIVI.md). Un mot ecarte qui revient dans un texte fait echouer ce test.
 */
class VocabularyTest {

    private val languages = listOf("", "en", "de", "es", "it", "ca", "pt", "eu")

    /** La couche ne designe plus que les deux etages d'une carte hybride. */
    private val hybridMapKeys = setOf("field_foreground_opacity", "label_foreground_layer", "label_background_layer",
        "map_desc_composite", "tour_hybrid_top_title", "tour_hybrid_bottom_title")

    /** Le mot y a un autre sens : chemin d'un fichier, voie pietonne, participe, niveau de zoom, fond des boutons. */
    private val otherMeaningKeys = mapOf(
        "it" to setOf("export_format_geojson_hint", "way_footway", "tour_track_details_text"),
        "ca" to setOf("export_format_gpx_hint"),
    )

    private val discardedWords = mapOf(
        "" to """\bparcours\b|\btrajets?\b|\bcouches?\b|\bfonds? (de|otakam|hors)\b|^à pied$""",
        "en" to """\bbasemaps?\b|\blayers?\b|\btrekking\b|^on foot$|colour|\bcentre|recentre|metres\b|customis|personalis|organis|recognis|synchronis""",
        "de" to """\bspur(en)?\b|sehenswürdig|points of interest|kartengrundlage|hintergrundkarte|basiskarte|\bebenen?\b|\betappen?\b|^zu fuß$""",
        "es" to """\btracks?\b|itinerarios?\b|\brecorridos?\b|\bmapas? base\b|\bcapas?\b|punto intermedio|\busted\b|\btoque (un|el|la|aquí|otr[oa])\b|trekking|^a pie$""",
        "it" to """\bpercors[oi]\b|mapp[ae] di base|\btragitti\b|\blivell[oi]\b(?! di zoom)|trekking|^a piedi$""",
        "ca" to """\btracks?\b|\brecorreguts?\b|\brut(a|es)\b|map(a|es) base|\bcap(a|es)\b|\bvoleu\b|\btoqueu\b|trekking|^a peu$""",
        "pt" to """\btracks?\b|\bpercursos?\b|\brotas?\b|\btrajetos?\b|\btrilhas?\b|mapas? base|\bcamadas?\b|ponto intermédio|trekking|^a pé$""",
        "eu" to """\btrack|\btraza|aztarna|waypoint|oinarrizko map|oinarri-map|\bgeruz|intereseko puntu|trekking|^oinez$""",
    )

    /** Allemand : le vouvoiement ne se distingue de "sie" qu'apres un imperatif. */
    private val germanFormalAddress = Regex("""\p{L}+en Sie\b|\b(Ihnen|Ihre[mnrs]?|Ihr)\b (?!Deckkraft)|\bSie (sind|haben|müssen|möchten)\b""")

    /** Les textes communs et ceux de la mise a jour, propres a la variante github. */
    private fun textsOf(language: String): List<Pair<String, String>> =
        listOf("main", "github").flatMap { textsOf(it, language) }

    private fun textsOf(sourceSet: String, language: String): List<Pair<String, String>> {
        val folder = if (language.isEmpty()) "values" else "values-$language"
        val file = File("src/$sourceSet/res/$folder/strings.xml")
        assertTrue("ressources introuvables : ${file.absolutePath}", file.exists())
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        return (0 until root.childNodes.length).mapNotNull { root.childNodes.item(it) as? Element }.flatMap { element ->
            val name = element.getAttribute("name")
            if (element.tagName == "string") listOf(name to element.textContent)
            else element.getElementsByTagName("item").let { items ->
                (0 until items.length).map { name to items.item(it).textContent }
            }
        }
    }

    private fun textOf(language: String, key: String): String = textsOf(language).first { it.first == key }.second

    /** Android 12 coupe un message a deux lignes : a 59 caracteres, la fin manquait sur le S10e. */
    @Test fun `le message de fin de visite tient sur deux lignes`() {
        languages.forEach { language ->
            val message = textsOf("main", language).first { it.first == "tour_quit_message" }.second
            assertTrue("$language : ${message.length} caracteres", message.length <= 48)
        }
    }

    /** Une seule ligne, dans une case etroite : a 15 caracteres, la fin manquait sur le S10e (basque, italien). */
    @Test fun `narrow labels fit on one line`() {
        val narrowKeys = listOf("dash_speed", "dash_distance", "dash_duration", "dash_ascent", "dash_descent", "dash_remaining",
            "dash_ascent_remaining", "dash_descent_remaining", "dash_eta",
            "edit_tool_reverse", "edit_tool_cut", "edit_tool_join", "edit_tool_undo")
        val tooLong = languages.flatMap { language ->
            narrowKeys.map { it to textOf(language, it) }.filter { it.second.length > 14 }
                .map { (key, text) -> "${language.ifEmpty { "fr" }} $key : $text" }
        }
        assertTrue(tooLong.joinToString("\n"), tooLong.isEmpty())
    }

    /** La case de la distance, dans la rangee de cinq, est la plus etroite : a 10 lettres, la derniere etait rognee. */
    @Test fun `the distance label fits its narrow cell`() {
        languages.forEach { language ->
            val label = textOf(language, "dash_distance")
            assertTrue("$language : $label", label.length <= 9)
        }
    }

    @Test fun `discarded words do not come back`() {
        val offending = languages.flatMap { language ->
            val discarded = Regex(discardedWords.getValue(language), RegexOption.IGNORE_CASE)
            val allowedKeys = hybridMapKeys + otherMeaningKeys[language].orEmpty()
            textsOf(language).filter { (key, text) -> key !in allowedKeys && discarded.containsMatchIn(text) }
                .map { (key, text) -> "${language.ifEmpty { "fr" }} $key : $text" }
        }
        assertTrue(offending.joinToString("\n"), offending.isEmpty())
    }

    @Test fun `german addresses the user informally`() {
        val offending = textsOf("de").filter { germanFormalAddress.containsMatchIn(it.second) }
        assertTrue(offending.joinToString("\n"), offending.isEmpty())
    }

    @Test fun `undo and cancel have different names`() {
        languages.forEach { assertNotEquals(it, textOf(it, "action_cancel"), textOf(it, "edit_tool_undo")) }
    }

    @Test fun `a discipline has the same name when planning and when publishing`() {
        languages.forEach { language ->
            assertEquals(language, textOf(language, "publish_discipline_hiking"), textOf(language, "profile_foot"))
            assertEquals(language, textOf(language, "publish_discipline_trekking"), textOf(language, "profile_hybrid_bike"))
        }
    }

    @Test fun `the missing zones message names the real path`() {
        languages.forEach { language ->
            val message = textOf(language, "dialog_no_route_data_text")
            listOf("settings_title", "settings_tab_map", "settings_sw_planner", "routing_zones_add").forEach { key ->
                val label = textOf(language, key)
                assertTrue("$language : \"$label\" absent de \"$message\"", message.contains(label))
            }
        }
    }
}
