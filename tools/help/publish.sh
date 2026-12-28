#!/usr/bin/env bash
# Fabrique l'aide et la met en ligne : https://otakam.com/help/android/<langue>/
#     tools/help/publish.sh
# Les videos partent a part, avant : tools/help/publish_videos.sh.
# N'envoie que ce qui a change, et ne touche qu'au dossier android : le site, la montre et iOS ont chacun le leur.
# Le dossier est servi par Caddy (depot otakam-web, deploy/Caddyfile, @help).
set -euo pipefail
cd "$(dirname "$0")/../.."
HOST="${OTAKAM_HOST:-ubuntu@164.132.97.188}"
REMOTE="${OTAKAM_REMOTE:-/opt/otakam}"
tools/help/publish_videos.sh --check
python3 -m unittest tools/help/test_build.py
tools/help/build.py build/help
ssh -o BatchMode=yes "$HOST" "mkdir -p $REMOTE/data/help/android"
rsync -rtz --checksum --delete --stats build/help/ "$HOST:$REMOTE/data/help/android/" | grep -E "transferred|sent"
for language in fr en es de it; do
  curl -fsS -o /dev/null -w "$language %{http_code}\n" "https://otakam.com/help/android/$language/"
done
