#!/usr/bin/env bash
# Met en ligne l'index de lieux hors ligne : https://otakam.com/geocode-index/
#     tools/geocode-index/publish.sh [dossier]      # par defaut ~/geocode-data/out/europe-tiles
# Le dossier est celui qu'ecrit build_europe.sh : index.txt et un <carre>.gc.sqlite.gz par carre.
# N'envoie que ce qui a change. Les carres d'abord, relus sur le serveur par leurs sommes de controle, et index.txt en
# dernier : il annonce les tailles et les dates, l'application ne doit pas y lire un carre pas encore arrive.
# Servi par Caddy (depot otakam-web, deploy/Caddyfile, @data).
# Les versions de l'application jusqu'a v0.57.2 lisent encore la release GitHub geocode-index, que ce script ne touche pas.
set -euo pipefail
cd "$(dirname "$0")"
HOST="${OTAKAM_HOST:-ubuntu@164.132.97.188}"
REMOTE="${OTAKAM_REMOTE:-/opt/otakam}/data/geocode-index"
PUBLIC_URL="${OTAKAM_GEOCODE_URL:-https://otakam.com/geocode-index}"
source_dir="${1:-$HOME/geocode-data/out/europe-tiles}"

python3 -m unittest test_check_index
checksums=$(mktemp)
trap 'rm -f "$checksums"' EXIT
python3 check_index.py "$source_dir" >"$checksums"

ssh -o BatchMode=yes "$HOST" "mkdir -p $REMOTE"
# Pas de -z : les carres sont deja compresses.
rsync -rt --chmod=F644 --checksum --partial-dir=.partial --delay-updates --stats --include='*.gc.sqlite.gz' --exclude='*' \
  "$source_dir/" "$HOST:$REMOTE/" | grep -E "transferred|sent"
grep -v ' index.txt$' "$checksums" | ssh -o BatchMode=yes "$HOST" "cd $REMOTE && sha256sum --check --quiet -"
rsync -t --chmod=F644 --checksum "$source_dir/index.txt" "$HOST:$REMOTE/index.txt"

curl -fsS "$PUBLIC_URL/index.txt" | cmp - "$source_dir/index.txt"
echo "en ligne : $(wc -l <"$source_dir/index.txt") carres, $PUBLIC_URL/"
