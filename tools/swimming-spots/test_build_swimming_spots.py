import unittest

from build_swimming_spots import EXCLUDED_NAMES, MEANINGLESS_NAMES, read_spots


def folder(name, *placemarks):
    body = "".join(
        f"<Placemark><name>{label}</name><Point><coordinates>{longitude},{latitude},0</coordinates></Point></Placemark>"
        for label, latitude, longitude in placemarks)
    return f"<Folder><name>{name}</name>{body}</Folder>"


def document(*folders):
    return f'<kml xmlns="http://www.opengis.net/kml/2.2"><Document>{"".join(folders)}</Document></kml>'


class ReadSpotsTest(unittest.TestCase):
    def test_only_the_bathing_folder_is_read(self):
        text = document(folder("Zonas de baño", ("Chelva", 39.7, -1.0)), folder("Els millors gorgs", ("Gorg", 42.0, 2.0)))
        self.assertEqual([("Chelva", 39.7, -1.0)], read_spots(text))

    def test_duplicates_are_merged_but_homonyms_stay(self):
        text = document(folder("Zonas de baño", ("Playa", 40.0, -4.0), ("Playa\n", 40.0001, -4.0), ("Playa", 41.0, -4.0)))
        self.assertEqual(2, len(read_spots(text)))

    def test_bad_names(self):
        text = document(folder("Zonas de baño", (min(EXCLUDED_NAMES), 28.0, -16.7), (min(MEANINGLESS_NAMES), 40.0, -4.0)))
        self.assertEqual([("", 40.0, -4.0)], read_spots(text))


if __name__ == "__main__":
    unittest.main()
