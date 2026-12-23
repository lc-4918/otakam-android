# Session 7 : l'index des lieux sur le VPS

L'application telecharge l'index hors ligne depuis la release GitHub `geocode-index` (`BrouterSegments.kt`). Un depot prive casserait la fonction. 102 carres, environ 478 Mo. Correspond a TL-22.
A livrer tot : seules les versions qui contiennent ce changement garderont la fonction.

## Questions a Luc

- Accord pour le deploiement sur le VPS et pour le tag de la version qui l'utilise.

## Travail

1. Copier les fichiers sur le VPS, servis par Caddy, avec verification des tailles et sommes de controle.
2. Changer `DEFAULT_GEOCODE_URL`, adapter le script de publication de l'index.
3. Remplacer l'adresse GitHub par otakam.com dans les User-Agent (`TileHttp.kt`, `BrouterSegments.kt`).
4. Chercher tout autre appel a GitHub qui demande un depot public. Garder la release GitHub en place pour les anciennes versions.

## Fini quand

Telechargement d'une zone reel depuis le VPS, et plus aucun appel a ce depot hors mise a jour de l'application.
