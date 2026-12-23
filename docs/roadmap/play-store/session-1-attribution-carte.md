# Session 1 : l'attribution sur la carte

Obligation : OpenStreetMap et OpenMapTiles demandent une mention visible dans un coin de la carte.
Aujourd'hui `MapLibreView.kt` desactive l'attribution et le logo de MapLibre, et `OpenStreetMap` a `attribution = ""` dans `Providers.kt`.

## Forme choisie par Luc (2026-12-23)

Un bouton "i" a cote de l'echelle (`ScaleBar`, `ui/routes/MapChrome.kt`), qui se deplie a l'appui.

Regle d'OpenStreetMap, lue le 2026-12-23 (https://osmfoundation.org/wiki/Licence/Attribution_Guidelines) : le "i" suffit
une fois la mention repliee, mais elle doit d'abord avoir ete montree. Elle peut se replier apres 5 secondes, ou des que
l'on touche la carte. Donc :

- a l'ouverture de l'application, la mention est depliee, puis se replie seule en "i"
- un appui sur le "i" la deplie, un autre appui ou un geste sur la carte la replie
- a confirmer par Luc : la deplier aussi un instant quand on change de carte

## Questions a Luc

- Migration des fonds deja installes : les attributions vides se remplissent chez tout le monde, d'accord ?

## Travail

1. Donner une attribution exacte a chaque fond livre (`data/seed/Providers.kt`), avec migration Room testee sur une base existante.
2. Afficher celle des couches visibles : fond, couche transparente, relief, hybride, Communaute, zones hors ligne et MBTiles.
3. Lien vers https://osm.org/copyright.
4. Verifier aussi les images produites a partir de la carte et l'envoi a la montre.

## Fini quand

Aucun fond livre sans attribution (test), la mention suit le fond affiche, elle est depliee au lancement et le "i" la rouvre (tests).
