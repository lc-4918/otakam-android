"""python3 -m unittest discover tools/play-store"""
import json
import sys
import tempfile
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import store_listing  # noqa: E402


class StoreListingTest(unittest.TestCase):
    def setUp(self):
        workspace = tempfile.TemporaryDirectory()
        self.addCleanup(workspace.cleanup)
        self.workspace = Path(workspace.name)

    def locale(self, title="Otakam", screenshot_count=4):
        folder = self.workspace / "fr-FR"
        folder.mkdir()
        (folder / "title.txt").write_text(title + "\n")
        (folder / "short-description.txt").write_text("Cartes\n")
        (folder / "full-description.txt").write_text("Cartes et traces\n")
        screenshots = [{"capture": "map", "title": "Carte", "alt": "Une carte"}] * screenshot_count
        (folder / "images.json").write_text(json.dumps({"slogan": "Cartes", "screenshots": screenshots}))
        return folder

    def test_title_limit_ignores_final_newline(self):
        self.assertEqual([], store_listing.text_problems(self.locale("a" * 30)))

    def test_title_too_long_is_refused(self):
        self.assertIn("31 caracteres", store_listing.text_problems(self.locale("a" * 31))[0])

    def test_too_few_screenshots_are_refused(self):
        self.assertIn("3 captures", store_listing.text_problems(self.locale(screenshot_count=3))[0])

    def test_wrap_keeps_every_word_within_width(self):
        chosen_font = store_listing.font("semibold", 72)
        text = "Calculez un itinéraire à pied ou à vélo"
        lines = store_listing.wrap(text, chosen_font, 960)
        self.assertEqual(text, " ".join(lines))
        self.assertLessEqual(max(map(chosen_font.getlength, lines)), 960)

    def test_screenshot_drops_the_status_bar(self):
        capture = Image.new("RGB", (1080, 2280), "#0000FF")
        capture.paste("#FF0000", (0, 0, 1080, store_listing.STATUS_BAR))
        image = store_listing.screenshot_image(capture, "Carte")
        self.assertEqual(store_listing.SCREENSHOT_SIZE, image.size)
        red, _, blue = image.getpixel((540, store_listing.HEADER_HEIGHT + 2))
        self.assertGreater(blue, red)

    def test_title_on_three_lines_is_refused(self):
        with self.assertRaises(ValueError):
            store_listing.screenshot_image(Image.new("RGB", (1080, 2280)), "Calculez un itinéraire " * 5)

    def test_missing_image_is_reported(self):
        self.assertIn("icon.png : absente", store_listing.image_problems([], self.workspace))

    def test_published_listing_is_valid(self):
        locales = sorted((store_listing.LISTING / "textes").iterdir())
        self.assertEqual(["de-DE", "en-US", "es-ES", "fr-FR", "it-IT"], [folder.name for folder in locales])
        problems = [problem for folder in locales for problem in store_listing.text_problems(folder)]
        self.assertEqual([], problems + store_listing.image_problems(locales, store_listing.LISTING / "images"))


if __name__ == "__main__":
    unittest.main()
