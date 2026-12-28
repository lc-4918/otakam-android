"""python3 -m unittest discover tools/help"""
import json
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import build  # noqa: E402
import videos  # noqa: E402


def read_search(folder):
    return json.loads((folder / "search-data.js").read_text().removeprefix("const helpSections = ").rstrip(";\n"))


class RendererTest(unittest.TestCase):
    def setUp(self):
        self.renderer = build.Renderer("fr", {"action_save": "Enregistrer & fermer"}, {"carte": [[0.5, 0.25]]}, {})

    def test_label_comes_from_the_application(self):
        self.assertEqual('Touchez <span class="label">Enregistrer &amp; fermer</span>.', self.renderer.inline("Touchez {{action_save}}."))

    def test_unknown_label_is_refused(self):
        with self.assertRaisesRegex(build.SourceError, "action_absente"):
            self.renderer.inline("{{action_absente}}")

    def test_forbidden_characters_are_refused(self):
        for text in ("un \u2014 deux", "l\u2019eau", "un ; deux", "suite\u2026", "ici \u2192"):
            with self.subTest(text), self.assertRaises(build.SourceError):
                self.renderer.inline(text)

    def test_tile_address_braces_stay_as_written(self):
        self.assertEqual("{z}, {x} et {y}", self.renderer.inline("{z}, {x} et {y}"))

    def test_link_to_another_chapter(self):
        self.assertEqual('<a href="maps.html#offline">carte</a>', self.renderer.inline("[carte](maps#offline)"))
        self.assertEqual(["maps#offline"], self.renderer.links)

    def test_link_inside_the_page_is_checked_with_its_chapter(self):
        self.renderer.chapter = "library"
        self.assertEqual('<a href="#menu">menu</a>', self.renderer.inline("[menu](#menu)"))
        self.assertEqual(["library#menu"], self.renderer.links)

    def test_text_and_figures_are_separated(self):
        text, figures = self.renderer.blocks(["1. Un", "2. Deux", "", "> Une note", "", "| A | B |", "| c | d |", "", "![La carte](carte)"])
        self.assertIn("<ol><li>Un</li><li>Deux</li></ol><aside>Une note</aside>", text)
        self.assertIn("<th>A</th><th>B</th>", text)
        self.assertIn("<td>c</td><td>d</td>", text)
        self.assertIn('<b style="left:50.0%;top:25.0%">1</b>', figures)

    def test_a_capture_shows_the_part_it_speaks_of(self):
        self.assertIn('class="plate to-bottom" style="--from:0.475;--to:1"', self.renderer.figure("planner-route", "Un parcours"))
        self.assertIn('class="plate from-top to-bottom" style="--from:0;--to:1"', self.renderer.figure("carte", "La carte"))

    def test_a_large_title_keeps_its_hyphenated_words_whole(self):
        self.assertEqual('Que <span class="word">voulez-vous</span> faire&nbsp;?', build.unbroken("Que voulez-vous faire ?"))

    def test_plain_text_keeps_punctuation_close(self):
        self.assertEqual("Touchez Suivre. Fin.", build.plain('<p>Touchez <span class="label">Suivre</span>.</p><p>Fin.</p>'))

    def test_sections_carry_their_identifier_and_badges(self):
        chapter = build.parse_chapter("# Titre\n\nIntro\n\n## Lieux {#poi premium}\n\nTexte\n", self.renderer)
        self.assertEqual(("Titre", "<p>Intro</p>"), (chapter["title"], chapter["intro"]))
        self.assertEqual(("poi", ["premium"], "<p>Texte</p>"), tuple(chapter["sections"][0][key] for key in ("id", "badges", "text")))

    def test_section_without_identifier_is_refused(self):
        with self.assertRaises(build.SourceError):
            build.parse_chapter("# Titre\n\n## Lieux\n", self.renderer)


class PublishedHelpTest(unittest.TestCase):
    """Les textes et les images du depot : c'est ce qui part en ligne."""

    @classmethod
    def setUpClass(cls):
        cls.folder = tempfile.TemporaryDirectory()
        cls.output = Path(cls.folder.name) / "help"
        build.build(cls.output)

    @classmethod
    def tearDownClass(cls):
        cls.folder.cleanup()

    def test_every_language_has_every_page(self):
        for language in build.LANGUAGE_NAMES:
            for page in ["index", *build.CHAPTERS]:
                self.assertTrue((self.output / language / f"{page}.html").exists(), f"{language}/{page}")

    def test_a_chapter_has_its_video_in_the_filmed_languages_only(self):
        for language in build.LANGUAGE_NAMES:
            for chapter in build.CHAPTERS:
                page = (self.output / language / f"{chapter}.html").read_text()
                filmed = language in ("fr", "en", "es")
                with self.subTest(f"{language}/{chapter}"):
                    self.assertEqual(1 if filmed else 0, page.count("<video"))
                    self.assertEqual(filmed, 'class="video"' in page)
                    self.assertEqual(filmed, "videos/android" in page)
                    if filmed:
                        self.assertIn(f'src="../../videos/android/{language}/{chapter}.mp4"', page)
                        self.assertIn(f'poster="videos/{chapter}.webp"', page)
                        video_figure = re.search(r'<figure class="video">.*?</figure>', page, re.DOTALL).group()
                        self.assertNotIn("<figcaption", video_figure)
                        self.assertTrue((self.output / language / "videos" / f"{chapter}.webp").exists())
            self.assertNotIn("<video", (self.output / language / "index.html").read_text())

    def test_nothing_of_a_video_is_loaded_before_it_is_played(self):
        for tag in re.findall(r"<video[^>]*>", (self.output / "fr/map.html").read_text()):
            for attribute in ("controls", "playsinline", "muted", 'preload="none"', 'aria-label="Vidéo : La carte"'):
                self.assertIn(attribute, tag)
            self.assertNotIn("autoplay", tag)

    def test_every_number_stays_in_the_part_shown(self):
        for language in build.LANGUAGE_NAMES:
            marks = json.loads((build.SOURCE / "images" / language / "marks.json").read_text())
            for name, points in marks.items():
                top, bottom = build.FOCUS.get(name, (0, 1))
                for _, height in points:
                    # Le rond depasse son point vers le haut : il lui faut un peu de place.
                    self.assertTrue(top == 0 or height > top + 0.02, f"{language}/{name} {height}")
                    self.assertLess(height, bottom, f"{language}/{name}")

    def test_the_numbers_of_the_map_panel_header_stay_on_its_row(self):
        for language in build.LANGUAGE_NAMES:
            marks = json.loads((build.SOURCE / "images" / language / "marks.json").read_text())["layers"]
            self.assertEqual(1, len({top for _, top in marks}), f"{language} {marks}")
            self.assertEqual(sorted(left for left, _ in marks), [left for left, _ in marks], language)

    def test_the_parts_shown_name_real_captures(self):
        for name, (top, bottom) in build.FOCUS.items():
            self.assertTrue((build.SOURCE / "images/fr" / f"{name}.webp").exists(), name)
            self.assertTrue(0 <= top < bottom <= 1, name)

    def test_every_page_has_one_search_field_and_no_identifier_twice(self):
        for language in build.LANGUAGE_NAMES:
            for page in ["index", *build.CHAPTERS]:
                identifiers = re.findall(r' id="([^"]+)"', (self.output / language / f"{page}.html").read_text())
                self.assertIn("help-search", identifiers)
                self.assertEqual(len(set(identifiers)), len(identifiers), f"{language}/{page}")

    def test_the_help_has_the_name_of_the_menu_entry(self):
        for language in build.LANGUAGE_NAMES:
            name = build.read_labels(language)["help_title"]
            home = (self.output / language / "index.html").read_text()
            self.assertIn(f"<h1>{name}</h1>", home)
            self.assertIn(f"<span>{name}</span></a>", (self.output / language / "maps.html").read_text())
            self.assertIn(f"<title>{name} - Otakam</title>", home)

    def test_search_covers_every_section(self):
        for language in build.LANGUAGE_NAMES:
            entries = read_search(self.output / language)
            self.assertEqual(set(build.CHAPTERS), {entry["page"] for entry in entries})
            self.assertTrue(all(entry["text"] for entry in entries))

    @unittest.skipUnless(shutil.which("node"), "node absent")
    def test_questions_find_their_answer(self):
        run = subprocess.run(["node", str(Path(__file__).parent / "test_search.mjs"), str(self.output)], capture_output=True, text=True)
        self.assertEqual(0, run.returncode, run.stdout + run.stderr)

    def test_a_foreign_folder_is_never_emptied(self):
        with tempfile.TemporaryDirectory() as other:
            (Path(other) / "photo.jpg").write_text("a garder")
            with self.assertRaises(build.SourceError):
                build.build(Path(other))
            self.assertTrue((Path(other) / "photo.jpg").exists())


class DeliveredVideosTest(unittest.TestCase):
    """Les videos livrees, avec des fichiers d'exemple : les vraies ne sont pas dans le depot."""

    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.delivery = Path(folder.name) / "delivery"
        self.delivery.mkdir()
        self.entries = [{"language": language, "chapter": chapter, "file": f"{language}_{chapter}.mp4"}
                        for language in build.VIDEO_LANGUAGES for chapter in build.CHAPTERS]
        for entry in self.entries:
            (self.delivery / entry["file"]).write_text(entry["file"])

    def read_delivery(self):
        (self.delivery / "videos.json").write_text(json.dumps(self.entries))
        return videos.read_delivery(self.delivery)

    def test_each_video_is_staged_under_its_public_address(self):
        staging = self.delivery.parent / "staging"
        videos.stage(self.read_delivery(), staging)
        self.assertEqual(36, sum(1 for _ in staging.rglob("*.mp4")))
        self.assertEqual("es_maps.mp4", (staging / "es/maps.mp4").read_text())

    def test_a_missing_video_is_refused(self):
        self.entries.pop()
        with self.assertRaisesRegex(build.SourceError, "support"):
            self.read_delivery()

    def test_a_missing_file_is_refused(self):
        (self.delivery / "fr_map.mp4").unlink()
        with self.assertRaisesRegex(build.SourceError, "fr_map"):
            self.read_delivery()

    def test_every_chapter_has_the_moment_of_its_poster(self):
        self.assertEqual(set(build.CHAPTERS), set(videos.POSTER_SECONDS))


if __name__ == "__main__":
    unittest.main()
