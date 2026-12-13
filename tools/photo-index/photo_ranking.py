"""
Le tri des photos geolocalisees : lesquelles garder, et a partir de quel zoom les montrer.

Aucun acces reseau ici : tout ce qui decide de ce que la carte montre se teste hors ligne.
"""
import math
import re
from dataclasses import dataclass

MIN_ZOOM = 8
# Au-dela, il ne reste que des rues, des mairies et des photos sans interet.
MAX_ZOOM = 14
# Ecart minimal entre deux marqueurs, en dp. Au zoom 13, a 45 degres nord, 72 dp font environ 500 m.
SPACING_DP = 72
# MapLibre : le monde fait 512 dp de large au zoom 0.
WORLD_DP = 512
# Note minimale pour paraitre a un zoom donne. Au-dela du dernier seuil, tout ce qui a la place parait.
MIN_SCORE_BY_ZOOM = {8: 13.0, 9: 12.0, 10: 10.0, 11: 9.0, 12: 7.5, 13: 5.0, 14: 1.0}
MIN_PIXELS = 1_000_000
SERIES_RADIUS_M = 300

EXCLUDED_TITLE = re.compile(
    r"\bISS\d{3}|btv1b|view of earth|\b(map|carte|plan|logo|blason|panneau|plaque|coat of arms|autoroute|tram(way)?s?|sncf|gare|mapillary"
    r"|monuments? aux morts?|boîte à livres|rond-point|immeuble|parking|flowers?|fleurs?|leaf|sculpture"
    # Les lieux de culte (choix de Luc) ; le tiret garde les villages, comme La Chapelle-en-Vercors.
    r"|[ée]glises?|church|clocher|cath[ée]drale|basilique|mosqu[ée]e|temple|oratoire|chapelles?(?!-))\b|^(a|d|n|rd|rn) ?\d+ ", re.I)
EXCLUDED_CATEGORY = re.compile(
    r"inaturalist|taken from iss|iss expedition|satellite|\bmaps?\b|logos|coats? of arms|herbari|botanical"
    r"|plaques|information boards|signs in|interiors? of|paintings|engravings|lithographs|postcards|drawings"
    r"|documents|portraits|specimens|\bflora of|\bfauna of|insects|fungi"
    r"|autoroute|motorway|roads? in|road signs|\btrams?\b|tramway|locomotive|rolling stock|\bsncf\b|railway stations"
    r"|church|chapels|chapelles? d|[ée]glises? d|cathedrals|basilicas|mosques|bell towers|war memorials|monuments aux morts|\bcats\b|automobiles|electronics|street art|graffiti|flowers|plants", re.I)

# Les batiments du quotidien et les objets sans interet en randonnee (choix de Luc). Les orgues seules restent,
# pour les orgues basaltiques ; les croix ne partent que dans un cimetiere, pour garder les cols et les sommets.
UNWANTED_SUBJECT = re.compile(
    r"(?<![a-zà-ÿ])(mairies?|h[ôo]tel de ville|town hall|lyc[ée]es?|[ée]coles?|schools?|groupe scolaire|immeubles?"
    r"|casernes?|barracks|piscines?|swimming pools?|tombes?|s[ée]pultures?|graves? of|'s graves?|tombstones?"
    r"|grand-orgue|buffet d'orgue|organ|pipe organ)(?![a-zà-ÿ])"
    r"|(croix|calvaire|cross)\b.*\bcimeti[èe]re|cimeti[èe]re\b.*\b(croix|calvaire)", re.I)
# Les aeroports, meme celui de Roissy (choix de Luc) : leur notoriete ne les sauve pas.
AIRPORT = re.compile(
    r"(?<![a-zà-ÿ])(a[ée]roports?|airports?|a[ée]rodromes?|airfields?|airstrips?|altiports?|h[ée]liports?"
    r"|a[ée]rogares?|bases? a[ée]riennes?|air bases?)(?![a-zà-ÿ])"
    # Les noms colles, comme AltiPortMeribel ou EuroAirport.
    r"|altiport|euroairport", re.I)
# Un hotel de ville ou un lycee connu dans de nombreuses langues reste : c'est un monument.
FAMOUS_SUBJECT_SITELINKS = 10


@dataclass
class Photo:
    title: str
    lat: float
    lon: float
    # Nom du lieu Wikidata que la photo illustre, vide pour une photo de Commons seule.
    place: str = ""
    sitelinks: int = 0
    # Relief, lac, cascade, grotte : ce qu'on cherche en randonnee, avant une eglise de village.
    is_natural: bool = False
    usage: int = 0
    assessments: str = ""
    score: float = 0.0
    min_zoom: int = 0


def is_usable(title, mime, width, height, categories):
    """Une vraie photo, assez grande, qui montre un endroit plutot qu'une plante, un plan ou un panneau."""
    if mime != "image/jpeg" or width * height < MIN_PIXELS:
        return False
    if EXCLUDED_TITLE.search(title.replace("_", " ")):
        return False
    return not any(EXCLUDED_CATEGORY.search(category) for category in categories)


def is_unwanted_subject(photo):
    """
    Une mairie, une ecole, un immeuble, une tombe... d'apres le debut du nom du lieu que la photo illustre, ou
    d'apres son titre quand elle n'illustre aucun lieu : un beffroi photographie avec sa mairie reste un beffroi.

    Un lieu naturel et un monument tres connu restent, jamais un aeroport.
    """
    title = photo.title.rsplit(".", 1)[0].replace("_", " ")
    if AIRPORT.match(photo.place) or AIRPORT.search(title):
        return True
    if photo.is_natural or photo.sitelinks >= FAMOUS_SUBJECT_SITELINKS:
        return False
    if photo.place:
        return bool(UNWANTED_SUBJECT.match(photo.place))
    return bool(UNWANTED_SUBJECT.search(title))


def score(photo):
    """Notoriete du lieu, emploi de la photo dans les articles, labels de Commons."""
    total = 0.0
    if photo.place:
        total += (5 if photo.is_natural else 1) + 2 * math.log2(1 + photo.sitelinks)
    total += min(4.0, math.log2(1 + photo.usage))
    if "featured" in photo.assessments:
        total += 4
    elif "quality" in photo.assessments or "valued" in photo.assessments:
        total += 2
    return total


def distance_m(first, second):
    mean_lat = math.radians((first.lat + second.lat) / 2)
    return math.hypot((first.lat - second.lat) * 111_320,
                      (first.lon - second.lon) * 111_320 * math.cos(mean_lat))


def series_key(title):
    """Le titre sans numeros ni extension : les vues d'une meme serie partagent cette cle."""
    stem = title.rsplit(".", 1)[0]
    return re.sub(r"[\W\d_]+", " ", stem).strip().lower()


def by_importance(photos):
    """Ordre stable d'une generation a l'autre : a note egale, le titre departage."""
    return sorted(photos, key=lambda photo: (-photo.score, photo.title))


def drop_series(photos):
    """Une seule photo, la mieux notee, par serie de meme titre prise au meme endroit."""
    kept, by_key = [], {}
    for photo in by_importance(photos):
        siblings = by_key.setdefault(series_key(photo.title), [])
        if any(distance_m(photo, sibling) < SERIES_RADIUS_M for sibling in siblings):
            continue
        siblings.append(photo)
        kept.append(photo)
    return kept


def project(photo):
    """Position dans le carre Web Mercator, de 0 a 1."""
    lat = math.radians(photo.lat)
    return (photo.lon + 180) / 360, (1 - math.asinh(math.tan(lat)) / math.pi) / 2


def assign_min_zoom(photos):
    """
    Donne a chaque photo le zoom a partir duquel elle parait, et rend celles qui paraissent.

    Les photos retenues a un zoom le restent aux suivants : zoomer ajoute des photos, n'en retire jamais.
    """
    remaining = by_importance(photos)
    shown = []
    for zoom in range(MIN_ZOOM, MAX_ZOOM + 1):
        spacing = SPACING_DP / (WORLD_DP * 2 ** zoom)
        threshold = MIN_SCORE_BY_ZOOM.get(zoom, 0.0)
        grid = {}

        def cell_of(x, y):
            return int(x / spacing), int(y / spacing)

        for photo in shown:
            x, y = project(photo)
            grid.setdefault(cell_of(x, y), []).append((x, y))
        waiting = []
        for photo in remaining:
            x, y = project(photo)
            column, row = cell_of(x, y)
            crowded = any(
                math.hypot(x - other_x, y - other_y) < spacing
                for near_column in range(column - 1, column + 2)
                for near_row in range(row - 1, row + 2)
                for other_x, other_y in grid.get((near_column, near_row), ()))
            if photo.score < threshold or crowded:
                waiting.append(photo)
                continue
            photo.min_zoom = zoom
            shown.append(photo)
            grid.setdefault((column, row), []).append((x, y))
        remaining = waiting
    return shown


def select(photos):
    # Ecartees avant le tri, ces photos laissent leur place a une voisine.
    photos = [photo for photo in photos if not is_unwanted_subject(photo)]
    for photo in photos:
        photo.score = score(photo)
    return assign_min_zoom(drop_series(photos))
