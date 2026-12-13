import os
import unittest

from zone import Zone, load_zone

SQUARE = [[5.0, 45.0], [6.0, 45.0], [6.0, 46.0], [5.0, 46.0], [5.0, 45.0]]


class ZoneTest(unittest.TestCase):
    def test_contains_inside_margin_and_outside(self):
        zone = Zone([SQUARE], margin_km=5)
        self.assertTrue(zone.contains(45.5, 5.5))
        self.assertTrue(zone.contains(46.03, 5.5))
        self.assertFalse(zone.contains(46.1, 5.5))
        self.assertFalse(zone.contains(45.5, 6.2))

    def test_touches(self):
        zone = Zone([SQUARE], margin_km=0)
        self.assertTrue(zone.touches(5.9, 45.9, 6.3, 46.3))
        self.assertFalse(zone.touches(6.5, 45.0, 6.9, 45.3))

    def test_france_keeps_border_ridges_and_corsica_but_not_neighbour_cities(self):
        france = load_zone(os.path.join(os.path.dirname(os.path.abspath(__file__)), "france.geojson"), 5)
        for lat, lon in ((45.833, 6.865), (42.22, 9.07), (48.4, -4.5), (42.774, -0.147)):
            self.assertTrue(france.contains(lat, lon), (lat, lon))
        for lat, lon in ((45.07, 7.68), (51.5, -0.12), (41.38, 2.17), (45.0, -3.0)):
            self.assertFalse(france.contains(lat, lon), (lat, lon))


if __name__ == "__main__":
    unittest.main()
