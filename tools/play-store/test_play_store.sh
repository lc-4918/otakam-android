#!/usr/bin/env bash
# Tests de version_code.sh, check_bundle.sh et create_upload_key.sh, sans reseau ni vraie cle.
#     tools/play-store/test_play_store.sh
# Avec BUNDLETOOL et BUNDLE (un App Bundle play non signe, ./gradlew :app:bundlePlayRelease), controle aussi
# check_bundle.sh sur un vrai fichier.
set -euo pipefail
directory="$(cd "$(dirname "$0")" && pwd)"
workspace="$(mktemp -d)"
trap 'rm -rf "$workspace"' EXIT
failures=0

check() {
    if [ "$2" != "$3" ]; then
        echo "ECHEC : $1"; echo "  attendu : $2"; echo "  obtenu  : $3"
        failures=$((failures + 1))
    fi
}
check_refused() {
    local description="$1" reason="$2" output; shift 2
    if output="$("$@" 2>&1)"; then
        echo "ECHEC : $description, aurait du etre refuse"; failures=$((failures + 1))
    elif ! grep -q "$reason" <<< "$output"; then
        echo "ECHEC : $description, refuse pour une autre raison : $output"; failures=$((failures + 1))
    fi
}

# --- version_code.sh, dans un depot jetable
git init -q "$workspace/repository"
cd "$workspace/repository"
tag_commit() {
    git -c user.name=test -c user.email=test@example.invalid -c commit.gpgsign=false commit -q --allow-empty -m "$1"
    git -c tag.gpgsign=false tag "$1"
}
version_code="$directory/version_code.sh"
tag_commit v0.9.8
tag_commit v0.57.2
check "calcul" "5702" "$("$version_code" v0.57.2)"
tag_commit v1.0.0
check "version majeure" "10000" "$("$version_code" v1.0.0)"
check "ancienne version relancee" "5702" "$("$version_code" v0.57.2)"
tag_commit v0.58.0
check_refused "version qui redescend" "ne depasse pas" "$version_code" v0.58.0
tag_commit v1.100.0
check_refused "mineure au-dela de 99" "Tag refuse" "$version_code" v1.100.0
tag_commit v1.1.0-rc1
check_refused "suffixe" "Tag refuse" "$version_code" v1.1.0-rc1
check_refused "tag absent" "" "$version_code" v9.9.9

# --- create_upload_key.sh, sans poser de secret
key_directory="$workspace/keys"
password="mot de passe d'essai"
printf '%s\n%s\nnon\n' "$password" "$password" | "$directory/create_upload_key.sh" "$key_directory" > /dev/null 2>&1
keystore="$key_directory/otakam-upload.jks"
check "cle lisible par son seul proprietaire" "600" "$(stat -c %a "$keystore")"
check "taille de la cle" "1" "$(openssl x509 -in "$key_directory/otakam-upload-certificate.pem" -noout -text | grep -c '4096 bit')"
check_refused "cle existante" "existe deja" "$directory/create_upload_key.sh" "$key_directory"
check_refused "dossier dans le depot" "dans le depot" "$directory/create_upload_key.sh" "$directory/keys"
check_refused "mot de passe court" "trop court" bash -c "echo court | '$directory/create_upload_key.sh' '$workspace/other'"

# --- check_bundle.sh, sur un vrai App Bundle
if [ -n "${BUNDLETOOL:-}" ] && [ -n "${BUNDLE:-}" ]; then
    code="$(java -jar "$BUNDLETOOL" dump manifest --bundle="$BUNDLE" --xpath=/manifest/@android:versionCode)"
    check_refused "sans signature" "pas de signature" "$directory/check_bundle.sh" "$BUNDLE" "$code"
    signed="$workspace/signed.aab"
    jarsigner -keystore "$keystore" -storepass "$password" -signedjar "$signed" "$BUNDLE" otakam-upload > /dev/null 2>&1
    check "App Bundle signe" "App Bundle correct" "$("$directory/check_bundle.sh" "$signed" "$code" | cut -d' ' -f1-3)"
    check_refused "autre versionCode" "au lieu de" "$directory/check_bundle.sh" "$signed" 1
    fingerprint="$(openssl x509 -in "$key_directory/otakam-upload-certificate.pem" -noout -fingerprint -sha256 \
        | cut -d= -f2 | tr -d : | tr '[:upper:]' '[:lower:]')"
    check_refused "cle de l'application" "au lieu de la cle d'envoi" \
        env APP_SIGNING_CERTIFICATE="$fingerprint" "$directory/check_bundle.sh" "$signed" "$code"
else
    echo "check_bundle.sh non essaye : BUNDLETOOL et BUNDLE absents"
fi

[ "$failures" -eq 0 ] || { echo "$failures echec(s)"; exit 1; }
echo "Tous les tests passent"
