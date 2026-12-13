import math
import unittest

from photo_ranking import (MAX_ZOOM, SPACING_DP, WORLD_DP, Photo, is_unwanted_subject, is_usable, project, score,
                           select, series_key)


class UsableTest(unittest.TestCase):
    def test_keeps_a_landscape_photo(self):
        self.assertTrue(is_usable("Mont Aiguille 10.jpg", "image/jpeg", 4000, 3000, ["Mont Aiguille"]))

    def test_rejects_small_images_and_drawings(self):
        self.assertFalse(is_usable("Mont Aiguille.jpg", "image/jpeg", 640, 480, []))
        self.assertFalse(is_usable("Mont Aiguille.png", "image/png", 4000, 3000, []))

    def test_rejects_space_views_maps_and_species(self):
        self.assertFalse(is_usable("ISS051-E-12831 - View of Earth.jpg", "image/jpeg", 4000, 3000, []))
        self.assertFalse(is_usable("Carte de la Chartreuse.jpg", "image/jpeg", 4000, 3000, []))
        self.assertFalse(is_usable("Evernia 254.jpg", "image/jpeg", 4000, 3000, ["Photos from iNaturalist"]))

    def test_rejects_roads_and_transport(self):
        for title in ("Autoroute A48.jpg", "Tramway-grenoble.JPG", "D 523 Le Cheylas (Isère).JPG"):
            self.assertFalse(is_usable(title, "image/jpeg", 4000, 3000, []), title)

    def test_rejects_churches_but_not_villages_named_after_them(self):
        for title in ("Église de Coublevie.jpg", "Corps - Chapelle St Roch 04.jpg", "Clocher la croix.jpg"):
            self.assertFalse(is_usable(title, "image/jpeg", 4000, 3000, []), title)
        self.assertTrue(is_usable("La Chapelle-en-Vercors.jpg", "image/jpeg", 4000, 3000, []))

    def test_excluded_words_do_not_match_inside_other_words(self):
        self.assertTrue(is_usable("Planpraz.jpg", "image/jpeg", 4000, 3000, []))


class UnwantedSubjectTest(unittest.TestCase):
    def test_rejects_everyday_buildings_and_graves(self):
        for title in ("Bouclans-mairie01.JPG", "Lycee Montebello.jpg", "Ecole primaire de Voreppe.jpg",
                      "Caserne courbevoie.jpg", "Piscine Bègles entrée.jpg", "Tombe de Jean Moulin.jpg",
                      "Buffet grand-orgue.jpg", "Croix du cimetière de Vif.jpg", "Hôtel de ville de Béthune.jpg"):
            self.assertTrue(is_unwanted_subject(Photo(title, 45.0, 5.7, usage=3)), title)

    def test_rejects_a_place_named_after_its_kind(self):
        building = Photo("Villa à l'italienne Toulouse.jpg", 43.6, 1.4, place="immeuble, 2 avenue de Lombez")
        self.assertTrue(is_unwanted_subject(building))

    def test_keeps_places_that_only_carry_the_word(self):
        for title, place in (("Col de la Croix-de-Fer.jpg", "col de la Croix-de-Fer"),
                             ("Bort-les-Orgues barrage.JPG", "barrage de Bort-les-Orgues"),
                             ("TeyjatCave.jpg", "grotte de la Mairie"),
                             ("Pointe de Grave (Gironde)-4.JPG", "pointe de Grave"),
                             ("German military cemetery Normandy 1.jpg", "cimetière militaire allemand de La Cambe"),
                             ("Menen - Town hall and belfry 2.jpg", "beffroi de Menin"),
                             ("Bort-les-Orgues - vue générale depuis les orgues.jpg", "")):
            self.assertFalse(is_unwanted_subject(Photo(title, 45.0, 5.7, place=place)), title)

    def test_keeps_natural_and_famous_places(self):
        organs = Photo("Orgues d'Ille-sur-Tet.jpg", 42.67, 2.6, place="Orgues d'Ille-sur-Têt", is_natural=True)
        town_hall = Photo("Hôtel de ville de Paris.jpg", 48.86, 2.35, place="hôtel de ville de Paris", sitelinks=40)
        self.assertFalse(is_unwanted_subject(organs))
        self.assertFalse(is_unwanted_subject(town_hall))

    def test_rejects_airports_even_famous_ones(self):
        roissy = Photo("Aeroport de Roissy.JPG", 49.0, 2.55, place="aéroport Paris-Charles-de-Gaulle", sitelinks=80)
        tower = Photo("Tour Pau.jpg", 43.38, -0.42, place="aéroport de Pau-Pyrénées", sitelinks=20)
        runway = Photo("Aerial image of the Courchevel airfield.jpg", 45.4, 6.63)
        glued = Photo("AltiPortMeribel.jpg", 45.41, 6.58)
        for photo in (roissy, tower, runway, glued):
            self.assertTrue(is_unwanted_subject(photo), photo.title)

    def test_a_school_leaves_its_spot_to_a_neighbour(self):
        school = Photo("Ecole de Voreppe.jpg", 45.29, 5.63, usage=16)
        view = Photo("Voreppe vue.jpg", 45.2901, 5.63, usage=4)
        self.assertEqual(["Voreppe vue.jpg"], [photo.title for photo in select([school, view])])


class SelectionTest(unittest.TestCase):
    def test_a_known_place_outranks_a_plain_photo(self):
        known = Photo("Aiguille.jpg", 44.84, 5.55, place="mont Aiguille", sitelinks=17)
        self.assertGreater(score(known), score(Photo("Chemin.jpg", 44.84, 5.55)))

    def test_a_pass_outranks_a_village_church(self):
        mountain_pass = Photo("Col.jpg", 45.3, 5.8, place="col", sitelinks=3, is_natural=True)
        self.assertGreater(score(mountain_pass), score(Photo("Eglise.jpg", 45.3, 5.8, place="eglise", sitelinks=3)))

    def test_series_key_ignores_numbers(self):
        self.assertEqual(series_key("Chamonix - panoramio (50).jpg"), series_key("Chamonix - panoramio (5).jpg"))

    def test_a_series_keeps_one_photo_per_spot(self):
        near = [Photo(f"Monastere ({number}).jpg", 45.36 + number * 1e-5, 5.79, usage=1) for number in range(20)]
        far = Photo("Monastere (99).jpg", 45.40, 5.79, usage=1)
        self.assertEqual(2, len(select(near + [far])))

    def test_famous_place_shows_first_and_neighbour_later(self):
        famous = Photo("Ecrins.jpg", 44.92, 6.36, place="barre des Ecrins", sitelinks=30, is_natural=True)
        neighbour = Photo("Sentier.jpg", 44.925, 6.36, usage=1)
        select([neighbour, famous])
        self.assertEqual(8, famous.min_zoom)
        self.assertGreater(neighbour.min_zoom, 12)

    def test_a_photo_nobody_uses_is_left_out(self):
        self.assertEqual([], select([Photo("Rue.jpg", 45.0, 5.7)]))

    def test_markers_never_crowd_at_any_zoom(self):
        names = "abcdefghijklmnopqrstuvwxyz"
        photos = [Photo(f"{first}{second}.jpg", 45 + row * 0.002, 5.7 + column * 0.002, usage=row)
                  for row, first in enumerate(names) for column, second in enumerate(names)]
        shown = select(photos)
        for zoom in range(13, MAX_ZOOM + 1):
            spacing = SPACING_DP / (WORLD_DP * 2 ** zoom)
            points = [project(photo) for photo in shown if photo.min_zoom <= zoom]
            for index, point in enumerate(points):
                for other in points[index + 1:]:
                    self.assertGreaterEqual(math.dist(point, other), spacing * 0.999999)


if __name__ == "__main__":
    unittest.main()
