#!/usr/bin/env python3
"""Les videos de l'aide : leurs images d'attente, et le dossier a envoyer sur le VPS.

    tools/help/videos.py posters            # refait docs/help/videos/<langue>/<chapitre>.webp
    tools/help/videos.py stage <dossier>    # y range les videos sous leur adresse en ligne, sans les copier

Les videos ne sont dans aucun depot git. Elles sont livrees dans le depot du site (docs/film-promotionnel/livraison),
ou dans le dossier donne par OTAKAM_HELP_VIDEOS, avec un videos.json qui dit la langue et le chapitre de chacune.
"""
import json
import os
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import build  # noqa: E402

DELIVERY = Path(os.environ.get("OTAKAM_HELP_VIDEOS", build.ROOT.parent / "otakam-web/docs/film-promotionnel/livraison/aide-android"))
POSTER_WIDTH = 960
# La seconde montree avant la lecture : un texte pose et un ecran parlant, pas le titre du debut.
POSTER_SECONDS = {
    "start": 20, "map": 8, "library": 12, "tracks": 8, "editing": 28, "planner": 14,
    "outing": 40, "maps": 6.6, "places": 16, "account": 20, "settings": 35, "support": 12,
}


def read_delivery(delivery=DELIVERY):
    """Le fichier de chaque video, par langue et chapitre. Il les faut toutes, et rien d'autre."""
    entries = json.loads((delivery / "videos.json").read_text())
    files = {(entry["language"], entry["chapter"]): delivery / entry["file"] for entry in entries}
    expected = {(language, chapter) for language in build.VIDEO_LANGUAGES for chapter in build.CHAPTERS}
    absent = [str(file) for file in files.values() if not file.is_file()]
    if set(files) != expected or absent:
        raise build.SourceError(f"videos livrees : en trop ou manquantes {sorted(set(files) ^ expected)}, fichiers absents {absent}")
    return files


def make_posters(files, target=build.SOURCE / "videos"):
    def make_poster(item):
        (language, chapter), file = item
        poster = target / language / f"{chapter}.webp"
        poster.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", str(POSTER_SECONDS[chapter]), "-i", str(file), "-frames:v", "1",
                        "-vf", f"scale={POSTER_WIDTH}:-2:flags=lanczos", "-c:v", "libwebp", "-quality", "78", str(poster)], check=True)
        return poster.stat().st_size

    with ThreadPoolExecutor(4) as pool:
        sizes = list(pool.map(make_poster, files.items()))
    print(f"{len(sizes)} images, {sum(sizes) / 1e6:.1f} Mo")


def stage(files, folder):
    for (language, chapter), file in files.items():
        link = folder / language / f"{chapter}.mp4"
        link.parent.mkdir(parents=True, exist_ok=True)
        link.symlink_to(file.resolve())


if __name__ == "__main__":
    try:
        if sys.argv[1:] == ["posters"]:
            make_posters(read_delivery())
        elif len(sys.argv) == 3 and sys.argv[1] == "stage":
            stage(read_delivery(), Path(sys.argv[2]))
        else:
            sys.exit(__doc__)
    except build.SourceError as error:
        sys.exit(str(error))
