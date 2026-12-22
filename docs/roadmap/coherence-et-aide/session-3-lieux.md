# Session 3 : les lieux

Points : bugs 4 et 7, incoherence 14, amelioration 2.

## Travail

1. Recherche : champ en haut de l'ecran, a cote du menu, jamais sous le clavier (`ui/geocode/GeocodeSearchBar.kt`,
   pose par `ui/routes/MapControls.kt`).
2. Points d'interet (`poi/Overpass.kt`) : verifier d'abord l'etat des serveurs le jour meme, puis remonter
   overpass.private.coffee, retirer ou deplacer maps.mail.ru, et montrer que la recherche est en cours. Un echec se
   dit a l'ecran.
3. Bulle d'un lieu sans nom : couleurs du theme, titre au singulier, pas de repetition (`ui/poi/PoiBubble.kt`).
4. Adresses en double : fusionner deux lignes identiques (`geocode/Photon.kt`).

## Questions a Luc

- L'aspect du champ de recherche en haut de l'ecran, sur une maquette ou une capture de test.

## Aide et captures probables

Chapitre `places.md`, et `support.md` pour les pannes. Scenes `search`, `poi`, `planner` (propositions).
