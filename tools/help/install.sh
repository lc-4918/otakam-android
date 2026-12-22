#!/usr/bin/env bash
# Construit et installe l'application des captures, a cote des autres et sans toucher a leurs donnees.
set -euo pipefail
PATH="$PATH:$HOME/Android/Sdk/platform-tools"
cd "$(dirname "$0")/../.."
./gradlew -q :app:assembleDebug :app:assembleDebugAndroidTest -PhelpCapture
grep -q '"applicationId": "com.otakam.app.help"' app/build/outputs/apk/debug/output-metadata.json || { echo "mauvais identifiant" >&2; exit 1; }
adb install -r -g "$(ls -t app/build/outputs/apk/debug/otakam-debug-*-arm64-v8a.apk | head -1)" >/dev/null
adb install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk >/dev/null
echo "application des captures installee"
