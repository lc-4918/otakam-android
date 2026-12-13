"""Genere l'image d'apercu Otakam (1280 x 640) : celle des liens partages vers le site (otakam.com, et
otacam.com/.fr qui y redirigent) et celle du depot GitHub (Settings > Social preview, a televerser a la main).

Meme dessin et memes couleurs que l'icone d'application (generate_icon.py) : palette Mousse, logo B1 en
esquisse, nom en Outfit 600 bas de casse. Seule change la pastille du bas : l'adresse du site ou du depot.

Usage (depuis la racine du depot, Pillow requis) :
    python3 tools/app-icon/social_preview.py --address otakam.com --output CHEMIN.png
    python3 tools/app-icon/social_preview.py --address github.com/lc-4918/otakam-android --output docs/images/social-preview.png
"""
import argparse
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_icon import CONTOURS, LOGO_CENTER, STROKE, SUMMIT, cubic_points  # noqa: E402

FONTS = Path(__file__).resolve().parents[2] / "app/src/main/res/font"

WIDTH, HEIGHT = 1280, 640
SUPERSAMPLING = 3

# Palette Mousse (docs/guide-de-style.md).
PRIMARY = (0x53, 0x65, 0x25)
ON_PRIMARY_CONTAINER = (0x3C, 0x4D, 0x0F)
PRIMARY_CONTAINER = (0xD5, 0xEC, 0x9C)
SURFACE = (0xFA, 0xFA, 0xEE)

NAME = "otakam"
TAGLINE = "Cartes et traces GPS, hors ligne"


def contour_polyline(contour):
    polyline = [contour[0]]
    for index in range(1, len(contour), 3):
        polyline += cubic_points(polyline[-1], *contour[index:index + 3], steps=96)
    return polyline


def draw_logo(draw, center, scale, color, stroke, summit=True, contours=CONTOURS):
    """Le logo B1 : [scale] pixels par unite du carre de 64, [stroke] epaisseur du trait en pixels."""

    def place(point):
        return (center[0] + (point[0] - LOGO_CENTER[0]) * scale, center[1] + (point[1] - LOGO_CENTER[1]) * scale)

    radius = stroke / 2
    for contour in contours:
        placed = [place(point) for point in contour_polyline(contour)]
        draw.line(placed, fill=color, width=round(stroke), joint="curve")
        for x, y in placed[::4]:
            draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=color)
    if summit:
        summit_x, summit_y = place(SUMMIT[:2])
        summit_radius = SUMMIT[2] * scale * 1.25
        draw.ellipse((summit_x - summit_radius, summit_y - summit_radius,
                      summit_x + summit_radius, summit_y + summit_radius), fill=color)


def background(size):
    """Fond primary, un peu plus sombre vers le bas a gauche : du relief sans changer de couleur."""
    width, height = size
    gradient = Image.new("RGB", (2, 2))
    gradient.putpixel((0, 0), PRIMARY)
    gradient.putpixel((1, 0), tuple(min(255, channel + 10) for channel in PRIMARY))
    gradient.putpixel((0, 1), tuple(round(channel * 0.82 + target * 0.18)
                                    for channel, target in zip(PRIMARY, ON_PRIMARY_CONTAINER)))
    gradient.putpixel((1, 1), PRIMARY)
    return gradient.resize((width, height), Image.BICUBIC)


def blend(color, base, opacity):
    return tuple(round(base_channel + (channel - base_channel) * opacity) for channel, base_channel in zip(color, base))


def render(address):
    factor = SUPERSAMPLING
    image = background((WIDTH * factor, HEIGHT * factor))
    draw = ImageDraw.Draw(image)

    # Les deux grandes courbes du logo en tres grand, a peine visibles, autour du logo : le relief en
    # filigrane. La petite tomberait sur le logo.
    draw_logo(draw, (1010 * factor, 330 * factor), 15.5 * factor, blend(PRIMARY_CONTAINER, PRIMARY, 0.10),
              2.2 * factor, summit=False, contours=CONTOURS[:2])
    # Le logo, a droite, pose directement sur le fond.
    logo_center = (1000 * factor, 320 * factor)
    draw_logo(draw, logo_center, 6.4 * factor, PRIMARY_CONTAINER, STROKE * 6.4 * factor)

    left = 88 * factor
    name_font = ImageFont.truetype(str(FONTS / "outfit_semibold.ttf"), 150 * factor)
    tagline_font = ImageFont.truetype(str(FONTS / "outfit_regular.ttf"), 38 * factor)
    address_font = ImageFont.truetype(str(FONTS / "outfit_medium.ttf"), 32 * factor)

    # Le nom : sa ligne de base a 330 px.
    draw.text((left, 330 * factor), NAME, font=name_font, fill=SURFACE, anchor="ls")
    draw.text((left + 6 * factor, 392 * factor), TAGLINE, font=tagline_font, fill=PRIMARY_CONTAINER, anchor="ls")

    # L'adresse dans une pastille claire, texte vert sombre.
    padding_x, pill_height = 28 * factor, 62 * factor
    text_width = draw.textlength(address, font=address_font)
    pill_top = 438 * factor
    draw.rounded_rectangle((left, pill_top, left + text_width + 2 * padding_x, pill_top + pill_height),
                           radius=pill_height / 2, fill=PRIMARY_CONTAINER)
    draw.text((left + padding_x, pill_top + pill_height / 2), address, font=address_font,
              fill=ON_PRIMARY_CONTAINER, anchor="lm")

    return image.resize((WIDTH, HEIGHT), Image.LANCZOS)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--address", required=True, help="adresse ecrite dans la pastille")
    parser.add_argument("--output", type=Path, required=True, help="fichier PNG a ecrire")
    arguments = parser.parse_args()
    render(arguments.address).save(arguments.output, optimize=True)


if __name__ == "__main__":
    main()
