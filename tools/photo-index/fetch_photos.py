#!/usr/bin/env python3
"""
Collecte les photos d'une zone sur Wikimedia Commons et Wikidata, les trie, et ecrit :

  photos.tsv   l'index que l'application embarque : fichier, latitude, longitude, zoom d'apparition, lieu,
               auteur, licence, separes par des tabulations
  photos.json  les photos retenues avec leur note, pour preview.html

Wikidata donne les lieux a voir de toute la zone. Les photos de Commons sans lieu ne se cherchent que la ou
Wikidata connait des lieux naturels.

Commons n'accepte qu'une dizaine de requetes par minute : la France prend plusieurs heures. Les reponses se
gardent dans <sortie>/cache, une collecte interrompue reprend ou elle en etait, et relancer apres un reglage
du tri ne refait aucune requete.

Usage : fetch_photos.py zone.geojson dossier-de-sortie [--places-only]
"""
import hashlib
import http.client
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

from photo_credits import credit_of, has_required_credit, plain_text
from photo_ranking import MAX_ZOOM, MIN_ZOOM, Photo, is_usable, select
from place_filter import UNWANTED_CLASSES, WANTED_CLASSES, is_natural, is_wanted
from zone import load_zone

COMMONS = "https://commons.wikimedia.org/w/api.php"
SPARQL = "https://query.wikidata.org/sparql"
HEADERS = {"User-Agent": "hiking-map-prototype/0.1"}
ZONE_MARGIN_KM = 5
# Pause entre deux requetes : Commons refuse au-dela d'une dizaine par minute.
PAUSE_SECONDS = {COMMONS: 6.2, SPARQL: 1.0}
# Une reponse qui arrive au compte-gouttes ne declenche jamais le delai de la socket, qui ne compte que
# l'attente entre deux morceaux : la requete entiere a donc aussi sa limite, puis elle est redemandee.
SOCKET_TIMEOUT_SECONDS = 30
REQUEST_TIMEOUT_SECONDS = 180
READ_CHUNK_BYTES = 64 * 1024
PLACE_CELL_LAT, PLACE_CELL_LON = 0.3, 0.4
CELL_LAT, CELL_LON = 0.14, 0.24
MIN_NATURAL_PLACES = 2
GEOSEARCH_LIMIT = 500
MIN_CELL_LAT = 0.004
LABEL_CATEGORIES = ["Category:Quality images", "Category:Valued images sorted by promotion date",
                    "Category:Featured pictures on Wikimedia Commons"]

# Dans un ordre fixe : le texte d'une requete sert de cle au cache.
ROOT_CLASSES = sorted(WANTED_CLASSES | UNWANTED_CLASSES)


class ServiceFailure(RuntimeError):
    pass


def read_before(response, deadline, clock=None):
    """Lit toute la reponse, ou leve TimeoutError si elle n'est pas finie a l'instant deadline (time.monotonic)."""
    clock = clock or time.monotonic
    chunks = []
    while True:
        if clock() > deadline:
            raise TimeoutError("reponse trop lente, requete abandonnee")
        chunk = response.read(READ_CHUNK_BYTES)
        if not chunk:
            return b"".join(chunks)
        chunks.append(chunk)


def request_json(url, parameters, cache_dir, attempts=8):
    query = urllib.parse.urlencode(parameters)
    path = os.path.join(cache_dir, hashlib.sha1(f"{url}?{query}".encode()).hexdigest() + ".json")
    if os.path.exists(path):
        with open(path, encoding="utf-8") as cached:
            return json.load(cached)
    for attempt in range(attempts):
        delay = 5 * (attempt + 1)
        try:
            deadline = time.monotonic() + REQUEST_TIMEOUT_SECONDS
            request = urllib.request.Request(url, query.encode(), HEADERS)
            with urllib.request.urlopen(request, timeout=SOCKET_TIMEOUT_SECONDS) as response:
                answer = json.loads(read_before(response, deadline))
            if "error" not in answer:
                with open(path + ".part", "w", encoding="utf-8") as cached:
                    json.dump(answer, cached)
                os.replace(path + ".part", path)
                time.sleep(PAUSE_SECONDS[url])
                return answer
            reason = answer["error"].get("code")
        except urllib.error.HTTPError as error:
            reason = error.code
            retry_after = error.headers.get("Retry-After", "")
            if retry_after.isdigit():
                delay = max(delay, int(retry_after))
        except (OSError, ValueError, http.client.HTTPException) as error:
            reason = error
        print(f"  nouvel essai dans {delay} s : {reason}", flush=True)
        time.sleep(delay)
    raise ServiceFailure(f"service muet : {url}")


def commons(cache_dir, **parameters):
    return request_json(COMMONS, dict(action="query", format="json", formatversion=2, **parameters), cache_dir)


def sparql(cache_dir, query):
    answer = request_json(SPARQL, dict(query=query, format="json"), cache_dir, attempts=4)
    return [{name: cell["value"] for name, cell in row.items()} for row in answer["results"]["bindings"]]


def geosearch(cache_dir, west, south, east, north, found):
    """
    Les photos de la case qui servent a un article ou portent un label : les autres n'auraient pas la note
    pour paraitre. Une case qui atteint le plafond de l'API se coupe en quatre.
    """
    box = "|".join(f"{value:.5f}" for value in (north, west, south, east))
    pages, continuation = {}, {}
    while True:
        answer = commons(cache_dir, generator="geosearch", ggsbbox=box, ggsnamespace=6, ggslimit=GEOSEARCH_LIMIT,
                         prop="coordinates|globalusage|categories|imageinfo", colimit=500, guprop="namespace",
                         gulimit=500, cllimit=500, clcategories="|".join(LABEL_CATEGORIES), iiprop="size|mime",
                         **continuation)
        for page in answer.get("query", {}).get("pages", []):
            entry = pages.setdefault(page["title"], {"usage": 0})
            if page.get("coordinates"):
                entry["position"] = (page["coordinates"][0]["lat"], page["coordinates"][0]["lon"])
            if page.get("imageinfo"):
                entry["info"] = page["imageinfo"][0]
            if page.get("categories"):
                entry["labelled"] = True
            entry["usage"] += article_count(page)
        continuation = answer.get("continue")
        if not continuation:
            break
    for title, entry in pages.items():
        info = entry.get("info", {})
        if (entry["usage"] or entry.get("labelled")) and "position" in entry and is_usable(
                title.removeprefix("File:"), info.get("mime"), info.get("width", 0), info.get("height", 0), []):
            found[title] = entry["position"]
    if len(pages) >= GEOSEARCH_LIMIT and north - south > MIN_CELL_LAT:
        for quarter in quarters(west, south, east, north):
            geosearch(cache_dir, *quarter, found)


def article_count(page):
    return sum(1 for use in page.get("globalusage", []) if str(use.get("ns")) == "0")


def quarters(west, south, east, north):
    middle_lon, middle_lat = (west + east) / 2, (south + north) / 2
    return ((west, south, middle_lon, middle_lat), (middle_lon, south, east, middle_lat),
            (west, middle_lat, middle_lon, north), (middle_lon, middle_lat, east, north))


def cells_in(zone, height, width):
    return [(west, south, east, north)
            for south, north in steps(zone.south, zone.north, height)
            for west, east in steps(zone.west, zone.east, width)
            if zone.touches(west, south, east, north)]


def steps(start, end, size):
    count = int((end - start) / size + 0.999999)
    return [(start + index * size, min(end, start + (index + 1) * size)) for index in range(count)]


def file_details(cache_dir, titles):
    """Taille, categories, labels, credit et nombre d'articles qui emploient chaque fichier."""
    details = {}
    for start in range(0, len(titles), 50):
        batch = "|".join(titles[start:start + 50])
        continuation = {}
        while True:
            answer = commons(cache_dir, titles=batch, prop="imageinfo|globalusage",
                             iiprop="size|mime|extmetadata",
                             iiextmetadatafilter="Categories|Assessments|Artist|Attribution|LicenseShortName",
                             guprop="namespace", gulimit=500, **continuation)
            for page in answer.get("query", {}).get("pages", []):
                entry = details.setdefault(page["title"], {"usage": 0})
                if page.get("imageinfo"):
                    entry["info"] = page["imageinfo"][0]
                entry["usage"] += article_count(page)
            continuation = answer.get("continue")
            if not continuation:
                break
        if start % 2500 == 0:
            print(f"  details {start}/{len(titles)}", flush=True)
    return details


def place_rows(cache_dir, west, south, east, north):
    """Les lieux illustres de la case ; une case trop lourde pour le service se coupe en quatre."""
    try:
        return sparql(cache_dir, f"""
            SELECT ?item ?name ?image ?links ?location ?class WHERE {{
              SERVICE wikibase:box {{ ?item wdt:P625 ?location .
                bd:serviceParam wikibase:cornerSouthWest "Point({west:.4f} {south:.4f})"^^geo:wktLiteral ;
                  wikibase:cornerNorthEast "Point({east:.4f} {north:.4f})"^^geo:wktLiteral . }}
              ?item wdt:P18 ?image ; wikibase:sitelinks ?links ; wdt:P31 ?class .
              OPTIONAL {{ ?item rdfs:label ?name FILTER(LANG(?name) = "fr") }} }}""")
    except ServiceFailure:
        if north - south < PLACE_CELL_LAT / 10:
            raise
        return [row for quarter in quarters(west, south, east, north) for row in place_rows(cache_dir, *quarter)]


def wikidata_places(cache_dir, zone):
    items = {}
    cells = cells_in(zone, PLACE_CELL_LAT, PLACE_CELL_LON)
    for index, cell in enumerate(cells):
        for row in place_rows(cache_dir, *cell):
            lon, lat = map(float, re.findall(r"-?[\d.]+(?:[eE]-?\d+)?", row["location"])[:2])
            # Une image inconnue arrive comme un noeud anonyme, sans adresse de fichier.
            if "/Special:FilePath/" not in row["image"]:
                continue
            entry = items.setdefault(row["item"], dict(
                name=row.get("name", ""), lat=lat, lon=lon, links=int(row["links"]), classes=set(),
                title="File:" + urllib.parse.unquote(row["image"].rsplit("/", 1)[1]).replace("_", " ")))
            entry["classes"].add(row["class"].rsplit("/", 1)[1])
        if index % 50 == 0:
            print(f"Wikidata : case {index + 1}/{len(cells)}, {len(items)} lieux", flush=True)
    classes = sorted({name for item in items.values() for name in item["classes"]})
    roots = {}
    for start in range(0, len(classes), 150):
        for row in sparql(cache_dir, f"""
            SELECT DISTINCT ?class ?root WHERE {{
              VALUES ?class {{ {" ".join("wd:" + name for name in classes[start:start + 150])} }}
              VALUES ?root {{ {" ".join("wd:" + name for name in ROOT_CLASSES)} }}
              ?class wdt:P279* ?root }}"""):
            roots.setdefault(row["class"].rsplit("/", 1)[1], set()).add(row["root"].rsplit("/", 1)[1])
    places = []
    for address, item in items.items():
        item_roots = set().union(*(roots.get(name, set()) for name in item["classes"]))
        if is_wanted(address.rsplit("/", 1)[1], item["classes"], item_roots, item["links"]) \
                and zone.contains(item["lat"], item["lon"]):
            item["natural"] = is_natural(item_roots)
            places.append(item)
    print(f"Wikidata : {len(items)} lieux avec photo, {len(places)} retenus", flush=True)
    return places


def natural_cells(zone, places):
    """Les cases ou Wikidata connait assez de lieux naturels pour y chercher d'autres photos."""
    natural = {}
    for place in places:
        if place["natural"]:
            cell = int((place["lat"] - zone.south) / CELL_LAT), int((place["lon"] - zone.west) / CELL_LON)
            natural[cell] = natural.get(cell, 0) + 1
    return [(zone.west + column * CELL_LON, zone.south + row * CELL_LAT,
             zone.west + (column + 1) * CELL_LON, zone.south + (row + 1) * CELL_LAT)
            for (row, column), count in sorted(natural.items()) if count >= MIN_NATURAL_PLACES]


def main():
    zone = load_zone(sys.argv[1], ZONE_MARGIN_KM)
    output = sys.argv[2]
    cache_dir = os.path.join(output, "cache")
    os.makedirs(cache_dir, exist_ok=True)

    places = wikidata_places(cache_dir, zone)
    cells = natural_cells(zone, places)
    print(f"{sum(place['natural'] for place in places)} lieux naturels, {len(cells)} cases a chercher dans Commons",
          flush=True)
    if "--places-only" in sys.argv:
        return
    found = {}
    for index, cell in enumerate(cells):
        geosearch(cache_dir, *cell, found)
        if index % 20 == 0:
            print(f"Commons : case {index + 1}/{len(cells)}, {len(found)} photos", flush=True)
    found = {title: position for title, position in found.items() if zone.contains(*position)}

    # Une photo qui illustre plusieurs lieux se pose sur le plus connu.
    place_by_title = {}
    for place in sorted(places, key=lambda candidate: candidate["links"]):
        place_by_title[place["title"]] = place
    details = file_details(cache_dir, sorted(set(found) | set(place_by_title)))
    photos, credits, without_credit = [], {}, 0
    for title, entry in details.items():
        info = entry.get("info")
        if not info:
            continue
        metadata = info.get("extmetadata") or {}
        # L'API rend une liste vide, et non un objet vide, quand rien ne correspond au filtre.
        if not isinstance(metadata, dict):
            metadata = {}
        categories = metadata.get("Categories", {}).get("value", "").split("|")
        name = title.removeprefix("File:")
        if not is_usable(name, info.get("mime"), info.get("width", 0), info.get("height", 0), categories):
            continue
        # Ecartee avant le tri, une photo sans credit laisse sa place a une voisine.
        credits[name] = credit_of(metadata)
        if not has_required_credit(*credits[name]):
            without_credit += 1
            continue
        place = place_by_title.get(title)
        position = (place["lat"], place["lon"]) if place else found.get(title)
        if not position:
            continue
        photos.append(Photo(name, *position, place["name"] if place else "", place["links"] if place else 0,
                            bool(place and place["natural"]), entry["usage"],
                            metadata.get("Assessments", {}).get("value", "")))
    shown = select(photos)
    print(f"{len(details)} fichiers, {without_credit} sans credit, {len(photos)} utilisables, {len(shown)} retenus")
    for zoom in range(MIN_ZOOM, MAX_ZOOM + 1):
        print(f"  zoom {zoom} : {sum(photo.min_zoom <= zoom for photo in shown)}")

    with open(os.path.join(output, "photos.json"), "w", encoding="utf-8") as target:
        json.dump([[photo.title, round(photo.lat, 5), round(photo.lon, 5), photo.min_zoom, photo.place,
                    round(photo.score, 1)] for photo in shown], target, ensure_ascii=False)
    with open(os.path.join(output, "photos.tsv"), "w", encoding="utf-8") as target:
        for photo in shown:
            target.write("\t".join([photo.title, f"{photo.lat:.5f}", f"{photo.lon:.5f}", str(photo.min_zoom),
                                    plain_text(photo.place), *credits[photo.title]]) + "\n")


if __name__ == "__main__":
    main()
