# Session 6 : les serveurs Overpass

Attend : session(s) 2.

`overpass-api.de` exclut presque tout usage commercial, `overpass.private.coffee` l'autorise explicitement. Rien trouve pour l'instance francaise, utilisee par defaut. Les POI sont une fonction premium.

## Questions a Luc

- Selon la reponse d'OSM France : la garder par defaut, ou servir les POI depuis le VPS ?

## Travail

1. Retirer `overpass-api.de` des secours (`Overpass.kt`), regarder les conditions de `maps.mail.ru`.
2. Remesurer les temps de reponse avant de choisir l'ordre.
3. Chiffrer un service de POI sur le VPS : les donnees OSM y sont deja traitees chaque mois. Place disque, memoire, effort.
4. Si Luc le choisit, ouvrir une session 6 bis pour le construire.

## Fini quand

Aucun serveur interroge contre ses conditions.
