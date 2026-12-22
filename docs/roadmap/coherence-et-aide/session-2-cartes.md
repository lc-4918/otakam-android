# Session 2 : les cartes

Points : bug 5, incoherences 5, 8, 13, 16, 20, amelioration 4.

## Questions a Luc

- Mosaique et liste : que fait un appui sur l'image, ajouter ou ouvrir les details ? Meme reponse pour les deux vues.
- Carte hybride "Otakam et Communaute" toute prete : pour les nouveaux seulement, ou aussi pour les installations
  existantes ? Le second cas demande une migration de la base. Otakam reste seul par defaut dans les deux cas.

## Travail

1. Telecharger le long d'une trace, fond Otakam : l'apercu montre le rectangle vraiment telecharge
   (`ui/offline/OfflineDownloadConfigScreen.kt`).
2. Fleche vers le bas pour telecharger, a la place du plus.
3. Nom propose d'office au telechargement : commune au centre de la zone, avec un nom de repli sans reseau.
4. Unites de taille dans la langue de l'application (`MapDetailsDialog.kt`, `LayerCollections.kt`, et les autres
   endroits qui affichent une taille).
5. Onglets des cartes : les noms restent lisibles en espagnol et en allemand (`LayerManagerPanel.kt`).

## Aide et captures probables

Chapitre `maps.md`. Scenes `layers`, `relief` si le gestionnaire y parait.
