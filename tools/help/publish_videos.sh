#!/usr/bin/env bash
# Met en ligne les videos de l'aide : https://otakam.com/help/videos/android/<langue>/<chapitre>.mp4
#     tools/help/publish_videos.sh            # envoie, puis controle
#     tools/help/publish_videos.sh --check    # controle seulement
# A lancer AVANT publish.sh, qui refuse de publier des pages dont une video manque. N'envoie que ce qui a change. Une
# coupure ne perd rien : relancer reprend le fichier interrompu. Le dossier est hors de help/android/, que publish.sh vide
# de ce qu'il ne connait pas.
set -euo pipefail
cd "$(dirname "$0")/../.."
HOST="${OTAKAM_HOST:-ubuntu@164.132.97.188}"
REMOTE="${OTAKAM_REMOTE:-/opt/otakam}/data/help/videos/android"
ADDRESS="https://otakam.com/help/videos/android"

if [[ "${1:-}" != "--check" ]]; then
  STAGING="$(mktemp -d)"
  trap 'rm -rf "$STAGING"' EXIT
  tools/help/videos.py stage "$STAGING"
  ssh -o BatchMode=yes "$HOST" "mkdir -p $REMOTE"
  # Les liens du dossier prepare sont suivis (-L). Un fichier en cours d'envoi attend dans .partial, hors des adresses publiees.
  rsync -rtL --checksum --partial-dir=.partial --timeout=60 --info=progress2 --stats "$STAGING/" "$HOST:$REMOTE/"
fi

# Une demande partielle doit repondre 206, sinon l'avance dans la video ne marche pas.
missing=0
while read -r video; do
  answer="$(curl -sS -r 0-99 -o /dev/null -w '%{http_code} %{content_type}' "$ADDRESS/$video" || true)"
  if [[ "$answer" != "206 video/mp4" ]]; then
    echo "$video : $answer"
    missing=$((missing + 1))
  fi
done < <(python3 -c 'import sys; sys.path.insert(0, "tools/help"); import build
for language in build.VIDEO_LANGUAGES:
    for chapter in build.CHAPTERS: print(f"{language}/{chapter}.mp4")')
if (( missing )); then
  echo "$missing videos absentes ou mal servies" >&2
  exit 1
fi
echo "Toutes les videos sont en ligne"
