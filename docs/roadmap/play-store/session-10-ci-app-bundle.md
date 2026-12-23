# Session 10 : l'App Bundle signe dans la CI

Attend : session(s) 9.

`bundleRelease` compile deja (36 Mo, non signe, bibliotheques 64 bits alignees sur 16 Ko, verifie le 2026-12-23). Depuis la
session 9, la tache est `bundlePlayRelease`.

## Questions a Luc

- Cle d'envoi separee, conseillee par Google : Luc la cree et la garde, avec une sauvegarde.

## Travail

1. Au tag : produire et signer l'AAB `play`, le garder comme artefact prive et non dans la release publique.
2. Verifier que le `versionCode` monte toujours et reste commun aux deux variantes.
3. Preparer la procedure de remise de la cle de signature actuelle a Google (PEPK), sans jamais la mettre dans le depot.
4. Prevoir les minutes de CI d'un depot prive : reduire les compilations inutiles a chaque push.

## Fini quand

Un AAB signe sort de la CI, installe localement avec bundletool sur accord de Luc.
