#!/usr/bin/env python3
"""Fabrique l'index embarque des lieux de baignade d'Espagne a partir d'un export KML.

Usage : build_swimming_spots.py carte.kml ../../app/src/main/assets/poi/swimming_spots.tsv
"""
import math
import sys
import xml.etree.ElementTree as ElementTree

KML = {"kml": "http://www.opengis.net/kml/2.2"}
FOLDER_NAME = "Zonas de baño"
# Un commerce pose par erreur dans la couche.
EXCLUDED_NAMES = {"Premier Cosméticos Playa de las Américas - Cosmética Natural"}
# Un credit saisi a la place du nom : le lieu reste, sans nom, et l'application affiche sa categorie.
MEANINGLESS_NAMES = {"publicado en espormadrid.es"}
DUPLICATE_METERS = 50


def distance_meters(first, second):
    """Distance entre deux lieux (nom, latitude, longitude), exacte a l'echelle d'un doublon."""
    longitude_scale = math.cos(math.radians(first[1]))
    return 111_320 * math.hypot(first[1] - second[1], (first[2] - second[2]) * longitude_scale)


def read_spots(kml_text):
    """Les lieux de la seule couche des zones de baignade, sans doublon : (nom, latitude, longitude)."""
    spots = []
    for folder in ElementTree.fromstring(kml_text).iterfind(".//kml:Folder", KML):
        if folder.findtext("kml:name", "", KML).strip() != FOLDER_NAME:
            continue
        for placemark in folder.iterfind("kml:Placemark", KML):
            coordinates = placemark.findtext("kml:Point/kml:coordinates", "", KML).strip()
            name = " ".join(placemark.findtext("kml:name", "", KML).split())
            if not coordinates or name in EXCLUDED_NAMES:
                continue
            longitude, latitude = (float(value) for value in coordinates.split(",")[:2])
            spot = ("" if name in MEANINGLESS_NAMES else name, latitude, longitude)
            if any(known[0] == spot[0] and distance_meters(known, spot) < DUPLICATE_METERS for known in spots):
                continue
            spots.append(spot)
    return spots


def main():
    source_path, target_path = sys.argv[1:3]
    with open(source_path, encoding="utf-8") as source:
        spots = read_spots(source.read())
    if not spots:
        sys.exit(f"aucun lieu dans la couche {FOLDER_NAME}")
    with open(target_path, "w", encoding="utf-8") as target:
        for name, latitude, longitude in sorted(spots):
            target.write(f"{name}\t{latitude:.6f}\t{longitude:.6f}\n")
    print(f"{len(spots)} lieux ecrits")


if __name__ == "__main__":
    main()
