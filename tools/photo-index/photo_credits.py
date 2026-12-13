"""
L'auteur et la licence d'une photo de Commons, que les licences Creative Commons imposent d'afficher.
"""
import html
import re

MAX_AUTHOR_LENGTH = 80


def plain_text(value):
    """Commons rend du HTML : seul le texte compte, sans tabulation ni saut de ligne."""
    without_hidden = re.sub(r"<style.*?</style>|<[^>]*display: ?none[^>]*>.*?</\w+>", " ", value, flags=re.S)
    return " ".join(html.unescape(re.sub(r"<[^>]+>", " ", without_hidden)).split())


def clean_author(value):
    author = plain_text(value)
    # "No machine-readable author provided. Gemini1980 assumed (based on copyright claims)."
    # "The original uploader was Balade38 at French Wikipedia ."
    # "Please credit this with : © Peter Potrowl", "Gemini1980 23:25, 15 April 2007 (UTC)"
    for pattern in (r"author provided\.\s*(.+?)\s+assumed", r"original uploader was (.+?) at ",
                    r"credit this with ?: ?(.+?)(?: in the immediate vicinity.*)?$", r"credit to the photographer: ?(.+)", r"^(.+?) \d\d:\d\d, .*\(UTC\)"):
        wrapped = re.search(pattern, author, re.IGNORECASE)
        if wrapped:
            author = wrapped.group(1)
    # "Unknown author Unknown author" : le modele de Commons ecrit l'inconnu deux fois.
    author = re.sub(r"^(.+?) \1$", r"\1", author)
    if author.lower() in ("unknown author", "unknown"):
        return ""
    return author if len(author) <= MAX_AUTHOR_LENGTH else author[:MAX_AUTHOR_LENGTH - 3].rstrip() + "..."


def credit_of(metadata):
    """Auteur et licence tires des metadonnees de Commons."""
    # L'auteur peut imposer sa propre mention : elle passe avant son nom.
    # Une mention trop longue est un mode d'emploi, pas un nom.
    imposed, artist = (clean_author(metadata.get(field, {}).get("value", "")) for field in ("Attribution", "Artist"))
    author = artist if artist and (not imposed or imposed.endswith("...")) else imposed
    return author, plain_text(metadata.get("LicenseShortName", {}).get("value", ""))


def has_required_credit(author, license_name):
    """Domaine public et CC0 se passent d'auteur, les autres licences non."""
    return bool(license_name) and (bool(author) or license_name.lower().startswith(("public domain", "cc0", "pd")))
