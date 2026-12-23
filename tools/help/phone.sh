#!/usr/bin/env bash
# Prepare le telephone pour les captures de l'aide, puis le remet comme il etait.
#   tools/help/phone.sh prepare    note les reglages, puis les change
#   tools/help/phone.sh restore    remet les reglages notes et retire l'application des captures
# Les reglages d'origine sont notes une seule fois : un second "prepare" ne les ecrase pas.
set -euo pipefail
PATH="$PATH:$HOME/Android/Sdk/platform-tools"
STATE="${HELP_PHONE_STATE:-$HOME/.cache/otakam-help/phone-state.txt}"
KEYS=("global stay_on_while_plugged_in" "system screen_off_timeout" "global heads_up_notifications_enabled"
  "global sysui_demo_allowed" "system accelerometer_rotation" "global window_animation_scale")
PACKAGE=com.otakam.app.help
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }

case "${1:-}" in
  prepare)
    adb wait-for-usb-device
    mkdir -p "$(dirname "$STATE")"
    if [ ! -f "$STATE" ]; then
      for key in "${KEYS[@]}"; do echo "$key $(adb shell settings get $key | tr -d '\r')"; done > "$STATE.new"
      echo "location $(adb shell cmd location is-location-enabled | tr -d '\r')" >> "$STATE.new"
      echo "wifi $(adb shell settings get global wifi_on | tr -d '\r')" >> "$STATE.new"
      # Liaison coupee en route : une valeur vide ne permettrait pas de remettre le telephone comme il etait.
      if grep -qE '^(location|wifi|(global|system) [a-z_]+) *$' "$STATE.new"; then
        rm "$STATE.new"; echo "reglages illisibles, telephone mal relie : rien n'est change" >&2; exit 1
      fi
      mv "$STATE.new" "$STATE"
    fi
    adb shell settings put global stay_on_while_plugged_in 7
    adb shell settings put global heads_up_notifications_enabled 0
    adb shell settings put system accelerometer_rotation 0
    ;;
  restore)
    [ -f "$STATE" ] || { echo "aucun etat note : $STATE" >&2; exit 1; }
    demo exit
    for provider in gps network; do adb shell cmd location providers remove-test-provider $provider >/dev/null 2>&1 || true; done
    adb uninstall $PACKAGE >/dev/null 2>&1 || true
    adb uninstall $PACKAGE.test >/dev/null 2>&1 || true
    # Par le descripteur 3 : adb lit l'entree standard et avalerait la suite de la liste.
    while read -r first second third <&3; do
      case "$first" in
        location) adb shell cmd location set-location-enabled "$second" ;;
        wifi)
          if [ "$second" = 0 ] && [ "$(adb shell settings get global wifi_on | tr -d '\r')" != 0 ]; then adb shell svc wifi disable; fi ;;
        *)
          if [ "$third" = null ]; then adb shell settings delete "$first" "$second" >/dev/null
          else adb shell settings put "$first" "$second" "$third"; fi ;;
      esac
    done 3< "$STATE"
    # Relire : ce qui n'est pas revenu a sa valeur se voit, et l'etat note est garde.
    failed=0
    for key in "${KEYS[@]}"; do
      line="$key $(adb shell settings get $key | tr -d '\r')"
      grep -qxF "$line" "$STATE" || { echo "pas remis : $line" >&2; failed=1; }
    done
    [ "$failed" = 0 ] || exit 1
    mv "$STATE" "$STATE.restored"
    ;;
  *) echo "usage : $0 prepare|restore" >&2; exit 1 ;;
esac
