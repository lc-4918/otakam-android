# Session 4 : les traces

Points : bugs 1, 2, 3, incoherence 11, amelioration 3.

## Travail

1. Plantage a la fermeture : `MapController.setRouteHighlight` (`ui/components/MapLibreView.kt`), appele par la fin de
   `MeasureMapEffect` (`ui/routes/TrackMeasureUi.kt`). Ne rien demander a un style en cours de chargement. Chercher les
   autres appels qui ont le meme defaut.
2. Mesure : "km" et "min" visibles, quatre cases de meme hauteur, dans toutes les langues.
3. Statistiques : altitudes entieres a gauche, pas de grand vide sous le titre, police de l'application.
4. Altitude des waypoints avec le separateur decimal de la langue.
5. Export hors mode expert : dire que les photos et les champs des waypoints ne partent pas dans le GPX, ou proposer
   le choix du format a tous.

## Questions a Luc

- Point 5 : le dire, ou ouvrir le choix du format a tous.

## Aide et captures probables

Chapitres `tracks.md` et `library.md`. Scenes `measure`, `waypoint`, `library` (statistiques, export).
