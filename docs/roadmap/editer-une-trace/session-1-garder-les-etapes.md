# Session 1 : garder les etapes

Un itineraire range dans la bibliotheque garde ses etapes. Rien ne change a l'ecran.

## Travail

1. Ecrire les etapes dans le GeoJSON de la couche, par exemple dans les proprietes de la ligne, avec un numero de version :
   coordonnees, nom, et la position de chaque etape le long du trace, dont l'edition par troncon a besoin.
   Repartir de `StepSnapshot`. Une etape "Position actuelle" s'ecrit comme un lieu fixe.
2. Transmettre les etapes a `savePlannedRoute`, qui passe aujourd'hui par un GPX.
3. Les lire dans `LayerGeoJson.parse` et les reecrire dans `writeGeometry`, y compris a la reception d'une synchronisation.
4. Regle des retouches : inverser retourne les etapes. Couper et joindre les effacent, elles seront deduites a l'edition.
5. Verifier qu'elles ne sortent pas comme des points de la trace : carte, liste des points, export GPX, statistiques.
6. Verifier les autres sorties du fichier : export GeoJSON, sauvegarde et restauration, publication. Une trace publiee ne doit
   pas montrer les noms des etapes, qui peuvent contenir une adresse personnelle.

## A verifier

- Une version plus ancienne de l'application, ou le site, lit la trace sans erreur et sans les etapes.
- Un aller-retour par le serveur rend les memes etapes.
- Les etapes comptent dans la taille du fichier synchronise, sans approcher de sa limite.

## Fini quand

Un itineraire enregistre, synchronise puis recu sur un autre appareil a toujours ses etapes. Tests a l'appui, dont un avec
un fichier ecrit avant cette session.
