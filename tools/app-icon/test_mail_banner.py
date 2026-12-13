"""Tests de mail_banner.py : python3 -m unittest discover -s tools/app-icon (Pillow requis)."""
import unittest

from mail_banner import BANNER_HEIGHT, BANNER_WIDTH, render
from social_preview import PRIMARY, PRIMARY_CONTAINER, SURFACE


def close(color, target, tolerance=30):
    return sum(abs(channel - expected) for channel, expected in zip(color, target)) < tolerance


class MailBannerTest(unittest.TestCase):

    def test_banner_has_the_double_size_the_email_displays_at_half(self):
        image = render()
        self.assertEqual((BANNER_WIDTH, BANNER_HEIGHT), image.size)
        self.assertEqual("RGB", image.mode)

    def test_background_is_the_flat_primary_of_the_banner_cell(self):
        image = render()
        for corner in [(0, 0), (BANNER_WIDTH - 1, 0), (0, BANNER_HEIGHT - 1), (BANNER_WIDTH - 1, BANNER_HEIGHT - 1)]:
            self.assertEqual(PRIMARY, image.getpixel(corner))

    def test_logo_on_the_left_and_name_on_the_right(self):
        image = render()
        pixels = [(x, image.getpixel((x, y))) for x in range(BANNER_WIDTH) for y in range(BANNER_HEIGHT)]
        logo = [x for x, color in pixels if close(color, PRIMARY_CONTAINER)]
        name = [x for x, color in pixels if close(color, SURFACE)]
        self.assertTrue(logo and name)
        self.assertLess(max(logo), min(name))
        self.assertLess(max(name), BANNER_WIDTH - 8, "nom coupe a droite")


if __name__ == "__main__":
    unittest.main()
