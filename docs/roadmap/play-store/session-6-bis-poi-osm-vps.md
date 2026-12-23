# Session 6 bis : les points d'interet OSM sur le VPS

Attend : session(s) 6.

Les serveurs Overpass publics sont lents ou en panne, et les POI sont une fonction premium. Le VPS sert les lieux
OpenStreetMap lui-meme, choix de Luc du 2026-12-23. Les serveurs publics autorises restent en secours et hors de la zone couverte.

## Mesures du 2026-12-23

Extrait France de Geofabrik (4,8 Go), etiquettes de `PoiCategory.kt`, osmium sur le PC de Luc avec 4 coeurs :

- 2 min 16 de calcul, 2,4 Go de memoire au plus, extrait des lieux de 45 Mo.
- 745 090 lieux, environ 64 Mo une fois reduits aux champs utiles, 6 833 cellules de 0,1 degre.
- Une cellule : 4 Ko en mediane, 84 Ko au 99e centile, 2,6 Mo au plus, avant compression.
- VPS : 38 Go de disque libres, 9 Go de memoire disponibles, 6 coeurs. L'extrait France y est deja, date de sa derniere mise a jour.

L'Europe entiere n'a pas ete mesuree. Ses extraits se traitent pays par pays, chacun efface apres usage : le disque suffit.

## Questions a Luc

- Zone couverte : la France et ses voisins d'abord, ou toute l'Europe ?
- Frequence : chaque mois avec la chaine actuelle, ou plus souvent ?

## Travail

1. Script de la chaine : un fichier compresse par cellule de 0,1 degre, au format que lit `Overpass.parse`, et la liste des
   zones couvertes. Tenir compte des lieux a cheval sur une frontiere et des relations, que l'etape 40 ne prend pas.
2. Une seule liste d'etiquettes pour l'application et le script, avec un test qui les compare.
3. Servir les fichiers, avec une limite par adresse IP comme le relais DATAtourisme.
4. Application : le VPS d'abord, les serveurs publics si la cellule n'est pas couverte ou si le VPS ne repond pas. Une cellule
   couverte et vide n'est pas une panne.
5. Deployer apres accord de Luc, puis seulement un tag de l'application.

## Fini quand

Les POI de la zone choisie viennent du VPS, sans aucun appel a un serveur public.
