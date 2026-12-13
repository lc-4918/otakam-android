"""
La zone a couvrir : les polygones d'un GeoJSON, elargis d'une marge pour garder les cretes frontalieres.
"""
import json
import math

KM_PER_DEGREE = 111.32


class Zone:
    def __init__(self, rings, margin_km):
        self.rings = rings
        self.margin_km = margin_km
        points = [point for ring in rings for point in ring]
        margin_lat = margin_km / KM_PER_DEGREE
        margin_lon = margin_lat / math.cos(math.radians(max(abs(lat) for _, lat in points)))
        self.west = min(lon for lon, _ in points) - margin_lon
        self.east = max(lon for lon, _ in points) + margin_lon
        self.south = min(lat for _, lat in points) - margin_lat
        self.north = max(lat for _, lat in points) + margin_lat

    def contains(self, lat, lon):
        """Dans un des polygones, ou a moins de la marge d'un de leurs bords."""
        lon_scale = KM_PER_DEGREE * math.cos(math.radians(lat))
        inside = False
        for ring in self.rings:
            for (start_lon, start_lat), (end_lon, end_lat) in zip(ring, ring[1:]):
                start_x, start_y = (start_lon - lon) * lon_scale, (start_lat - lat) * KM_PER_DEGREE
                end_x, end_y = (end_lon - lon) * lon_scale, (end_lat - lat) * KM_PER_DEGREE
                if (start_y > 0) != (end_y > 0) and start_x - start_y * (end_x - start_x) / (end_y - start_y) > 0:
                    inside = not inside
                if min(abs(start_x), abs(end_x)) > 100 or min(abs(start_y), abs(end_y)) > 100:
                    continue
                length_squared = (end_x - start_x) ** 2 + (end_y - start_y) ** 2
                along = 0.0 if length_squared == 0 else max(0.0, min(1.0, -(
                    start_x * (end_x - start_x) + start_y * (end_y - start_y)) / length_squared))
                if math.hypot(start_x + along * (end_x - start_x),
                              start_y + along * (end_y - start_y)) <= self.margin_km:
                    return True
        return inside

    def touches(self, west, south, east, north):
        """Vrai si un point au moins d'un semis de la case est dans la zone."""
        return any(self.contains(south + (north - south) * row / 4, west + (east - west) * column / 4)
                   for row in range(5) for column in range(5))


def load_zone(path, margin_km):
    with open(path, encoding="utf-8") as source:
        geometry = json.load(source)["geometry"]
    polygons = geometry["coordinates"] if geometry["type"] == "MultiPolygon" else [geometry["coordinates"]]
    return Zone([ring for polygon in polygons for ring in polygon], margin_km)
