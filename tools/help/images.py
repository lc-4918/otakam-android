#!/usr/bin/env python3
"""Prepare les captures (tools/help/capture.sh) pour les pages de l'aide : sans barre de statut, en WebP.

    tools/help/images.py [langue...]
"""
import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
CAPTURES = Path.home() / ".cache/otakam-help/captures"
STATUS_BAR = 117  # Samsung ignore le mode demonstration : l'heure et la batterie sont coupees.
WIDTH = 540


def prepare(language):
    source, target = CAPTURES / language, ROOT / "docs/help/images" / language
    target.mkdir(parents=True, exist_ok=True)
    marks = {}
    for file in sorted(source.glob("marks-*.json")):
        for name, boxes in json.loads(file.read_text()).items():
            image = Image.open(source / f"{name}.png").convert("RGB")
            width, height = image.size
            cropped = image.crop((0, STATUS_BAR, width, height))
            resized = cropped.resize((WIDTH, round(cropped.height * WIDTH / width)), Image.LANCZOS)
            resized.save(target / f"{name}.webp", quality=78, method=6)
            if boxes:
                # Le numero se pose au coin haut gauche de l'element, dans l'image coupee.
                marks[name] = [[round(left, 4), round((top * height - STATUS_BAR) / (height - STATUS_BAR), 4)] for left, top, _, _ in boxes]
    (target / "marks.json").write_text(json.dumps(marks, indent=1))
    print(language, sum(1 for _ in target.glob("*.webp")), "images")


for chosen in sys.argv[1:] or ["fr", "en", "es", "de", "it"]:
    prepare(chosen)
