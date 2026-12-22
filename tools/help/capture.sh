#!/usr/bin/env bash
# Joue les scenes de captures de l'aide sur le telephone et rapatrie les images.
#   tools/help/capture.sh <langue> [scene...]     sans scene : toutes, bibliotheque refaite dans la langue
# L'application des captures (com.otakam.app.help) s'installe avec tools/help/install.sh.
set -euo pipefail
PATH="$PATH:$HOME/Android/Sdk/platform-tools"
cd "$(dirname "$0")/../.."
LANGUAGE="$1"; shift
PACKAGE=com.otakam.app.help
REMOTE=/sdcard/Android/data/$PACKAGE/files/help
OUTPUT="${HELP_CAPTURES:-$HOME/.cache/otakam-help/captures}/$LANGUAGE"
mkdir -p "$OUTPUT"
adb shell pm path $PACKAGE >/dev/null || { echo "application des captures absente" >&2; exit 1; }
if [ $# -eq 0 ]; then
  adb shell pm clear $PACKAGE >/dev/null
  mapfile -t SCENES < <(sed -n 's/^        "\([a-z-]*\)" to {$/\1/p' app/src/helpCapture/java/com/otakam/app/help/HelpCaptureTest.kt)
else SCENES=("$@"); fi
for permission in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION; do adb shell pm grant $PACKAGE android.permission.$permission; done
adb shell appops set $PACKAGE android:mock_location allow
adb shell cmd location set-location-enabled true
adb shell am force-stop $PACKAGE
adb shell "run-as $PACKAGE sh -c 'mkdir -p shared_prefs; echo \"<map><string name=\\\"language\\\">$LANGUAGE</string></map>\" > shared_prefs/locale_prefs.xml'"
status=0
play() {
  local scene="$1"
  # L'itineraire, le suivi, le compteur et l'enregistrement survivent a l'application : chaque scene part sans eux.
  adb shell am force-stop $PACKAGE
  adb shell "run-as $PACKAGE sh -c 'cd files 2>/dev/null && rm -f planner-route.json trip.json followed-bell.txt followed-track.json recording.json recording-points.txt'" || true
  adb shell rm -f "$REMOTE/failed-$scene.txt" "$REMOTE/failed-$scene.png" "$REMOTE/done-$scene"
  timeout 170 adb shell am instrument -w -e scene "$scene" -e class $PACKAGE.HelpCaptureTest $PACKAGE.test/$PACKAGE.HelpCaptureRunner >/dev/null 2>&1 </dev/null || true
  adb shell ls "$REMOTE/done-$scene" >/dev/null 2>&1
}
# Les images d'une serie precedente, peut-etre dans une autre langue, ne doivent pas etre rapatriees avec celles-ci.
adb shell rm -rf "$REMOTE"
for scene in "${SCENES[@]}"; do
  # Un service en ligne lent ou un menu pas encore ouvert : une seconde chance.
  if play "$scene" || play "$scene"; then echo "$LANGUAGE $scene ok"; else echo "$LANGUAGE $scene ECHEC"; status=1; fi
done
adb pull "$REMOTE/." "$OUTPUT/" >/dev/null
exit $status
