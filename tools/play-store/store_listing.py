#!/usr/bin/env python3
"""Fabrique les images de la fiche du Play Store et controle ses textes.

    tools/play-store/store_listing.py            controle les textes, puis ecrit toutes les images
    tools/play-store/store_listing.py --check    controle les textes et les images deja ecrites

Textes : docs/roadmap/play-store/fiche/textes/<langue>/. Images : docs/roadmap/play-store/fiche/images/.
Les ecrans viennent des captures de l'aide (tools/help/capture.sh), dans ~/.cache/otakam-help/captures ou dans
le dossier de HELP_CAPTURES. Pillow requis. Limites relues le 2026-12-23 :
https://support.google.com/googleplay/android-developer/answer/9866151 et 9859152.
"""
import argparse
import json
import os
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/app-icon"))
import generate_icon  # noqa: E402

LISTING = ROOT / "docs/roadmap/play-store/fiche"
FONTS = ROOT / "app/src/main/res/font"
CAPTURES = Path(os.environ.get("HELP_CAPTURES", Path.home() / ".cache/otakam-help/captures"))

TEXT_LIMITS = {"title.txt": 30, "short-description.txt": 80, "full-description.txt": 4000}
ALT_TEXT_LIMIT = 140
SCREENSHOT_COUNT = range(4, 9)

ICON_SIZE = (512, 512)
FEATURE_SIZE = (1024, 500)
SCREENSHOT_SIZE = (1080, 1920)
STATUS_BAR = 117  # l'heure, la batterie et les icones du telephone des captures
HEADER_HEIGHT = 300  # le titre reste sous 20 % de l'image, comme Google le recommande
FOOTER_HEIGHT = 60
SIDE_MARGIN = 60
TITLE_LINES = 2

GREEN = generate_icon.BACKGROUND
LIGHT_GREEN = generate_icon.FOREGROUND
CREAM = "#FAFAEE"
MAP_CREDITS = "© OpenMapTiles  © OpenStreetMap contributors  Terrain Tiles  Copernicus DEM (ESA)"


def font(weight, size):
    return ImageFont.truetype(str(FONTS / f"outfit_{weight}.ttf"), size)


def text_problems(locale_folder):
    """Ce que la Play Console refuserait dans les textes d'une langue."""
    problems = []
    for name, limit in TEXT_LIMITS.items():
        text = (locale_folder / name).read_text().strip()
        if not text:
            problems.append(f"{locale_folder.name}/{name} : vide")
        if len(text) > limit:
            problems.append(f"{locale_folder.name}/{name} : {len(text)} caracteres, {limit} au plus")
    screenshots = json.loads((locale_folder / "images.json").read_text())["screenshots"]
    if len(screenshots) not in SCREENSHOT_COUNT:
        problems.append(f"{locale_folder.name} : {len(screenshots)} captures, de 4 a 8 attendues")
    for screenshot in screenshots:
        if not 0 < len(screenshot["alt"]) <= ALT_TEXT_LIMIT:
            problems.append(f"{locale_folder.name}/{screenshot['capture']} : texte alternatif vide ou trop long")
    return problems


def wrap(text, chosen_font, width):
    """Coupe entre les mots, pour des lignes d'au plus [width] pixels et de longueurs voisines."""
    def lines_within(limit):
        lines = [""]
        for word in text.split():
            candidate = f"{lines[-1]} {word}".strip()
            if chosen_font.getlength(candidate) <= limit or not lines[-1]:
                lines[-1] = candidate
            else:
                lines.append(word)
        return lines

    fewest = len(lines_within(width))
    for limit in range(200, width, 10):
        lines = lines_within(limit)
        if len(lines) == fewest and max(map(chosen_font.getlength, lines)) <= width:
            return lines
    return lines_within(width)


def rounded(image, radius):
    mask = Image.new("L", (image.width * 4, image.height * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, mask.width - 1, mask.height - 1), radius * 4, fill=255)
    image = image.convert("RGBA")
    image.putalpha(mask.resize(image.size, Image.LANCZOS))
    return image


def screenshot_image(capture, title):
    canvas = Image.new("RGB", SCREENSHOT_SIZE, GREEN)
    draw = ImageDraw.Draw(canvas)
    title_font = font("semibold", 72)
    lines = wrap(title, title_font, SCREENSHOT_SIZE[0] - 2 * SIDE_MARGIN)
    if len(lines) > TITLE_LINES:
        raise ValueError(f"titre trop long : {title}")
    line_height = 88
    top = (HEADER_HEIGHT - line_height * len(lines)) / 2
    for index, line in enumerate(lines):
        draw.text((SCREENSHOT_SIZE[0] / 2, top + line_height * (index + 0.5)), line, CREAM, title_font, anchor="mm")
    screen = capture.convert("RGB").crop((0, STATUS_BAR, capture.width, capture.height))
    height = SCREENSHOT_SIZE[1] - HEADER_HEIGHT - FOOTER_HEIGHT
    screen = screen.resize((round(screen.width * height / screen.height), height), Image.LANCZOS)
    screen = rounded(screen, 36)
    canvas.paste(screen, ((SCREENSHOT_SIZE[0] - screen.width) // 2, HEADER_HEIGHT), screen)
    draw.text((SCREENSHOT_SIZE[0] / 2, SCREENSHOT_SIZE[1] - FOOTER_HEIGHT / 2), MAP_CREDITS, LIGHT_GREEN,
              font("regular", 22), anchor="mm")
    return canvas


def feature_graphic(slogan):
    width, height = FEATURE_SIZE
    canvas = Image.new("RGB", FEATURE_SIZE, GREEN)
    draw = ImageDraw.Draw(canvas)
    # Le logo seul, sur le meme vert : le carre de l'icone s'y fond.
    logo_size = 380
    logo = generate_icon.legacy_icon(logo_size, round_shape=False, corner=0, logo_fraction=0.8).convert("RGB")
    canvas.paste(logo, (width - logo_size - 30, (height - logo_size) // 2))
    draw.text((70, 265), "otakam", CREAM, font("semibold", 132), anchor="ls")
    slogan_size = 40
    while font("medium", slogan_size).getlength(slogan) > width - logo_size - 110:
        slogan_size -= 1
    draw.text((76, 335), slogan, LIGHT_GREEN, font("medium", slogan_size), anchor="ls")
    return canvas


def store_icon():
    """Carre plein : Google Play arrondit lui-meme les coins."""
    return generate_icon.legacy_icon(ICON_SIZE[0], round_shape=False, corner=0)


def image_problems(locales, images):
    """Images manquantes ou hors format, d'apres les textes."""
    expected = {images / "icon.png": ICON_SIZE}
    for locale_folder in locales:
        expected[images / locale_folder.name / "feature.png"] = FEATURE_SIZE
        count = len(json.loads((locale_folder / "images.json").read_text())["screenshots"])
        for number in range(1, count + 1):
            expected[images / locale_folder.name / f"screenshot-{number}.jpg"] = SCREENSHOT_SIZE
    problems = []
    for file, size in expected.items():
        if not file.exists():
            problems.append(f"{file.relative_to(images)} : absente")
            continue
        with Image.open(file) as image:
            if image.size != size:
                problems.append(f"{file.relative_to(images)} : {image.size}, {size} attendu")
    return problems


def write_images(locales, images):
    images.mkdir(parents=True, exist_ok=True)
    store_icon().save(images / "icon.png", optimize=True)
    for locale_folder in locales:
        target = images / locale_folder.name
        target.mkdir(exist_ok=True)
        content = json.loads((locale_folder / "images.json").read_text())
        feature_graphic(content["slogan"]).save(target / "feature.png", optimize=True)
        language = locale_folder.name.split("-")[0]
        for number, screenshot in enumerate(content["screenshots"], start=1):
            with Image.open(CAPTURES / language / f"{screenshot['capture']}.png") as capture:
                screenshot_image(capture, screenshot["title"]).save(
                    target / f"screenshot-{number}.jpg", quality=92, subsampling=0, optimize=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="controle sans rien ecrire")
    arguments = parser.parse_args()
    locales = sorted(folder for folder in (LISTING / "textes").iterdir() if folder.is_dir())
    problems = [problem for folder in locales for problem in text_problems(folder)]
    if not problems and not arguments.check:
        write_images(locales, LISTING / "images")
    problems += image_problems(locales, LISTING / "images")
    print("\n".join(problems) or f"fiche conforme, {len(locales)} langues")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
