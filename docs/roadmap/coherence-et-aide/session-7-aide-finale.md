# Session 7 : l'aide finale

Points : incoherence 4, captures, mise en ligne, version.

## Travail

1. Relire les douze chapitres face a l'application, dans les cinq langues.
2. Demander le telephone a Luc (branche et deverrouille). `tools/help/phone.sh prepare`, `install.sh`, puis
   `capture.sh <langue> <scenes>` pour les scenes notees dans `SUIVI.md`, `images.py <langue>`, `phone.sh restore`.
   Verifier chaque image : bonne langue, aucune donnee personnelle, cadrage de `docs/help/images/focus.json`.
   Prevenir Luc quand le telephone peut etre debranche.
3. Mettre `docs/SPEC.md` a jour (comptes, synchronisation, publication, alerte, suivi, valeurs par defaut).
4. Controler l'aide : tests, tailles telephone, tablette et ordinateur, recherche, clavier.
5. Avec l'accord de Luc, dans cet ordre : commit et push, deploiement du site (`deploy/deploy.sh`, avec le node 24 de
   nvm en tete du PATH), `tools/help/publish.sh`, controle des adresses dans les cinq langues.
6. Avec l'accord de Luc, version de l'application : numero, tag, push. Verifier l'entree Aide sur un appareil.

## Pieges connus

- `deploy.sh` veut un depot du site propre. `.claude/settings.json` y est modifie par Luc : ne pas le commiter ni le
  retablir sans demander.
- Ne jamais ecrire dans les donnees de `com.otakam.app` ni de `com.otakam.app.debug`.
- `publish.sh` n'a encore jamais tourne.
