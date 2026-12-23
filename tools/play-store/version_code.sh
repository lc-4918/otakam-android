#!/usr/bin/env bash
# Le versionCode d'un tag vX.Y.Z, le meme calcul que app/build.gradle.kts : X*10000 + Y*100 + Z.
#     tools/play-store/version_code.sh v1.2.3
# Refuse ce que Google refuserait une fois l'App Bundle envoye : un numero qui ne monte pas. Y et Z s'arretent
# a 99, sinon v0.99.100 et v1.0.0 auraient le meme.
# Seuls les tags dont celui-ci descend comptent : relancer la CI d'une ancienne version reste possible.
set -euo pipefail
tag="${1:?usage : version_code.sh vX.Y.Z}"

code_of() {
    [[ "$1" =~ ^v([0-9]+)\.([0-9]+)\.([0-9]+)$ ]] || return 1
    local major=$((10#${BASH_REMATCH[1]})) minor=$((10#${BASH_REMATCH[2]})) patch=$((10#${BASH_REMATCH[3]}))
    [ "$minor" -le 99 ] && [ "$patch" -le 99 ] || return 1
    echo $((major * 10000 + minor * 100 + patch))
}

if ! version_code="$(code_of "$tag")"; then
    echo "Tag refuse : $tag. Attendu vX.Y.Z, Y et Z de 0 a 99." >&2
    exit 1
fi
previous_tags="$(git tag --merged "$tag")"
while read -r previous_tag; do
    [ "$previous_tag" != "$tag" ] || continue
    previous_code="$(code_of "$previous_tag")" || continue
    if [ "$previous_code" -ge "$version_code" ]; then
        echo "Le versionCode de $tag ($version_code) ne depasse pas celui de $previous_tag ($previous_code)." >&2
        exit 1
    fi
done <<< "$previous_tags"
echo "$version_code"
