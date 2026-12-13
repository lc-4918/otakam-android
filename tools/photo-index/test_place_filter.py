import unittest

from place_filter import is_natural, is_wanted

SUMMIT, STRUCTURE, ADMINISTRATIVE, HOUSE, RELIGIOUS = "Q271669", "Q811979", "Q56061", "Q3947", "Q16970"


class PlaceFilterTest(unittest.TestCase):
    def test_summit_is_kept_and_unrelated_item_is_not(self):
        self.assertTrue(is_wanted("Q1", {"Q8502"}, {SUMMIT}, 0))
        self.assertFalse(is_wanted("Q1", {"Q5"}, set(), 100))

    def test_castle_is_kept_but_commune_is_not(self):
        self.assertTrue(is_wanted("Q1", {"Q23413"}, {STRUCTURE, ADMINISTRATIVE}, 1))
        self.assertFalse(is_wanted("Q1", {"Q484170"}, {STRUCTURE, ADMINISTRATIVE}, 80))
        self.assertFalse(is_wanted("Q1", {"Q484170"}, {SUMMIT, ADMINISTRATIVE}, 80))

    def test_only_famous_houses_are_kept(self):
        self.assertTrue(is_wanted("Q1", {"Q16560"}, {STRUCTURE, HOUSE}, 10))
        self.assertFalse(is_wanted("Q1", {"Q3947"}, {STRUCTURE, HOUSE}, 9))

    def test_churches_stay_out_however_famous(self):
        self.assertFalse(is_wanted("Q1", {"Q2977"}, {STRUCTURE, RELIGIOUS}, 125))

    def test_major_sites_are_kept_despite_their_classes(self):
        self.assertTrue(is_wanted("Q189764", set(), {STRUCTURE, "Q355304"}, 59))

    def test_a_dam_is_not_natural(self):
        self.assertTrue(is_natural({"Q15324"}))
        self.assertFalse(is_natural({"Q15324", STRUCTURE}))


if __name__ == "__main__":
    unittest.main()
