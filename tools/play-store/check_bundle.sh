#!/usr/bin/env bash
# Controle un App Bundle avant de le garder pour le Play Store : application, versionCode, signature.
#     tools/play-store/check_bundle.sh fichier.aab versionCode
# BUNDLETOOL : chemin de bundletool-all.jar.
set -euo pipefail
bundle="${1:?usage : check_bundle.sh fichier.aab versionCode}"
expected_code="${2:?usage : check_bundle.sh fichier.aab versionCode}"
: "${BUNDLETOOL:?BUNDLETOOL doit donner le chemin de bundletool-all.jar}"

# Empreinte SHA-256 du certificat de l'application, lisible dans chaque APK publie. L'App Bundle doit porter
# celui de la cle d'envoi : cette cle-ci n'est remise a Google qu'une fois, et ne sert plus ensuite.
APP_SIGNING_CERTIFICATE="${APP_SIGNING_CERTIFICATE:-65996db33cbd3bcdf7f63e5a17c8e2995338d10281ea11f5a7f524686b4b1cab}"

fail() { echo "App Bundle refuse : $1" >&2; exit 1; }
attribute() { java -jar "$BUNDLETOOL" dump manifest --bundle="$bundle" --xpath="/manifest/@$1"; }

package_name="$(attribute package)"
[ "$package_name" = "com.otakam.app" ] || fail "application $package_name"
version_code="$(attribute android:versionCode)"
[ "$version_code" = "$expected_code" ] || fail "versionCode $version_code au lieu de $expected_code"

# jarsigner rend 0 meme sans signature : seule la phrase "jar verified" fait foi.
verification="$(LC_ALL=C jarsigner -J-Duser.language=en -verify "$bundle" 2>&1)" || fail "signature invalide"
grep -q "jar verified" <<< "$verification" || fail "pas de signature"
certificate="$(LC_ALL=C keytool -J-Duser.language=en -printcert -jarfile "$bundle" \
    | awk '/SHA256:/ { gsub(":", "", $2); print tolower($2); exit }')"
[ -n "$certificate" ] || fail "certificat illisible"
[ "$certificate" != "$APP_SIGNING_CERTIFICATE" ] || fail "signe avec la cle de l'application au lieu de la cle d'envoi"
echo "App Bundle correct : versionCode $version_code, cle d'envoi $certificate"
