"""Tests de social_preview.py : python3 -m unittest discover -s tools/app-icon (Pillow requis)."""
import unittest

from social_preview import HEIGHT, PRIMARY_CONTAINER, WIDTH, render


class SocialPreviewTest(unittest.TestCase):

    def test_image_has_the_size_github_and_social_networks_expect(self):
        image = render("otakam.com")
        self.assertEqual((WIDTH, HEIGHT), image.size)
        self.assertEqual("RGB", image.mode)

    def test_longest_address_pill_stays_left_of_the_logo(self):
        image = render("github.com/lc-4918/otakam-android")
        # La pastille est claire (primaryContainer) ; le logo commence vers x = 830.
        pill_row = [image.getpixel((x, 469)) for x in range(0, 790)]
        light = [x for x, color in enumerate(pill_row)
                 if sum(abs(channel - target) for channel, target in zip(color, PRIMARY_CONTAINER)) < 30]
        self.assertTrue(light, "pastille introuvable")
        self.assertLess(max(light), 780)


if __name__ == "__main__":
    unittest.main()
