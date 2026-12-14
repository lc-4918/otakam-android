"""Genere l'image du bandeau des courriels du site (logo et nom sur fond primary).

Meme dessin que l'icone et l'apercu (social_preview.py) : logo B1 sans disque, nom en Outfit 600 bas de
casse. Le fond est uni, de la couleur de la cellule du bandeau dans le courriel : l'image s'y fond, et si
le lecteur de courriel la bloque, le bandeau reste vert avec le texte de remplacement.

L'image est en double resolution (BANNER_WIDTH x BANNER_HEIGHT) pour les ecrans denses : le courriel
l'affiche a la moitie.

Usage (depuis la racine du depot, Pillow requis) :
    python3 tools/app-icon/mail_banner.py --output ../otakam-web/back/src/main/resources/mail/banner.png
"""
import argparse
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_icon import STROKE  # noqa: E402
from social_preview import FONTS, NAME, PRIMARY, PRIMARY_CONTAINER, SURFACE, SUPERSAMPLING, draw_logo  # noqa: E402

BANNER_WIDTH, BANNER_HEIGHT = 360, 112


def render():
    factor = SUPERSAMPLING
    image = Image.new("RGB", (BANNER_WIDTH * factor, BANNER_HEIGHT * factor), PRIMARY)
    draw = ImageDraw.Draw(image)

    # Le logo a gauche, centre en hauteur : environ 70 px de large pour 112 de haut.
    logo_scale = 1.25
    draw_logo(draw, (52 * factor, 58 * factor), logo_scale * factor, PRIMARY_CONTAINER,
              STROKE * logo_scale * factor)

    # Le nom a droite du logo, sa ligne de base un peu sous le milieu.
    name_font = ImageFont.truetype(str(FONTS / "outfit_semibold.ttf"), 64 * factor)
    draw.text((104 * factor, 78 * factor), NAME, font=name_font, fill=SURFACE, anchor="ls")

    return image.resize((BANNER_WIDTH, BANNER_HEIGHT), Image.LANCZOS)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--output", type=Path, required=True, help="fichier PNG a ecrire")
    arguments = parser.parse_args()
    render().save(arguments.output, optimize=True)


if __name__ == "__main__":
    main()
