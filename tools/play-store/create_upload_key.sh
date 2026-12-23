#!/usr/bin/env bash
# Cree la cle d'envoi du Play Store, hors du depot, puis pose sur accord les secrets de la CI.
#     tools/play-store/create_upload_key.sh [dossier]          (par defaut ~/otakam-cles)
# A lancer par le proprietaire de la cle, dans un vrai terminal : le mot de passe se tape et ne s'affiche pas.
# Marche a suivre complete : docs/PLAY_STORE_KEYS.md
set -euo pipefail
directory="${1:-$HOME/otakam-cles}"
keystore="$directory/otakam-upload.jks"
certificate="$directory/otakam-upload-certificate.pem"
key_alias="otakam-upload"
repository="${OTAKAM_REPOSITORY:-lc-4918/otakam-android}"

project="$(cd "$(dirname "$0")/../.." && pwd)"
case "$(realpath -m "$directory")/" in
    "$project"/*) echo "Refuse : $directory est dans le depot." >&2; exit 1 ;;
esac
if [ -e "$keystore" ]; then
    echo "Refuse : $keystore existe deja. Rien n'a ete change." >&2
    exit 1
fi

read -rsp "Mot de passe de la cle d'envoi (12 caracteres au moins) : " UPLOAD_PASSWORD; echo
[ "${#UPLOAD_PASSWORD}" -ge 12 ] || { echo "Mot de passe trop court." >&2; exit 1; }
read -rsp "Encore une fois : " confirmation; echo
[ "$UPLOAD_PASSWORD" = "$confirmation" ] || { echo "Les deux mots de passe different." >&2; exit 1; }
export UPLOAD_PASSWORD

umask 077
mkdir -p "$directory"
# RSA 4096 : Google demande 2048 au moins. 10 000 jours : il conseille 25 ans ou plus.
keytool -genkeypair -keystore "$keystore" -storetype PKCS12 -alias "$key_alias" \
    -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Otakam upload" -storepass:env UPLOAD_PASSWORD
keytool -exportcert -rfc -keystore "$keystore" -alias "$key_alias" -file "$certificate" -storepass:env UPLOAD_PASSWORD
echo "Cle : $keystore"
echo "Certificat public, a donner a Google : $certificate"

read -rp "Poser les secrets PLAY_UPLOAD_KEYSTORE et PLAY_UPLOAD_PASSWORD sur $repository ? (oui/non) " answer
if [ "$answer" = "oui" ]; then
    base64 -w0 "$keystore" | gh secret set PLAY_UPLOAD_KEYSTORE --repo "$repository"
    printf '%s' "$UPLOAD_PASSWORD" | gh secret set PLAY_UPLOAD_PASSWORD --repo "$repository"
fi
echo "A faire maintenant : copier $directory sur un autre support, et le mot de passe dans un gestionnaire."
