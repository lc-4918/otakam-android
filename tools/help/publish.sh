#!/usr/bin/env bash
# Fabrique l'aide et la met en ligne : https://otakam.com/help/<langue>/
#     tools/help/publish.sh
# N'envoie que ce qui a change. Le dossier est servi par Caddy (depot otakam-web, deploy/Caddyfile, @help).
set -euo pipefail
cd "$(dirname "$0")/../.."
HOST="${OTAKAM_HOST:-ubuntu@164.132.97.188}"
REMOTE="${OTAKAM_REMOTE:-/opt/otakam}"
python3 -m unittest tools/help/test_build.py
tools/help/build.py build/help
rsync -rtz --checksum --delete --stats build/help/ "$HOST:$REMOTE/data/help/" | grep -E "transferred|sent"
for language in fr en es de it; do
  curl -fsS -o /dev/null -w "$language %{http_code}\n" "https://otakam.com/help/$language/"
done
