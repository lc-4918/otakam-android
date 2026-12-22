# Ameliorations relevees pendant la redaction de l'aide

Releve commence le 2026-12-22, pendant les captures d'ecran et la redaction de l'aide (telephone SM-G970F, version de
developpement apres 0.56.2, carte autour d'Annecy avec une position simulee). Un point regle porte la
mention CORRIGE et sa date.

Chaque point dit comment il a ete vu. "Vu" : constate a l'ecran ou dans un journal. "Lu" : constate dans le code.

## Bugs

1. CORRIGE le 2026-12-22. **Plantage a la fermeture de l'ecran de carte.** Vu une fois. `IllegalStateException: Calling getLayer when a newer
   style is loading/has loaded` dans `MapController.setRouteHighlight` (`MapLibreView.kt`), appele par la fin de
   `MeasureMapEffect` (`TrackMeasureUi.kt`). Peut arriver quand Android ferme l'ecran pendant un changement de carte.
2. CORRIGE le 2026-12-22. **Mesure : les unites sont coupees.** Vu. Dans le panneau de resultat, Distance affiche "2,66" sans "km" et Duree
   "~32" sans "min". Le texte complet existe (lecteur d'ecran), il n'a pas la place. Ces deux cases sont aussi plus
   hautes que D+ et D-.
3. CORRIGE le 2026-12-22. **Statistiques : les altitudes du graphique sont rognees a gauche.** Vu. Le premier chiffre de "600", "500" et
   "400" est coupe. Le graphique laisse aussi un grand vide entre le titre et la courbe, et ses chiffres ne sont pas
   dans la police de l'application.
4. CORRIGE le 2026-12-22. **Recherche de lieu : le clavier cache le champ et tous les resultats.** Vu. Le champ s'ouvre sous la colonne de
   boutons de gauche. Quand recherche, points d'interet, mesure et retouche sont tous affiches, il tombe a
   mi-hauteur de l'ecran, juste derriere le clavier : on tape sans rien voir. `GeocodeSearchBar`, pose dans la colonne
   par `MapControls.kt`. Le poser en haut de l'ecran, a cote du menu, regle le cas.
5. CORRIGE le 2026-12-22. **Telecharger le long d'une trace, fond Otakam : l'apercu ne montre pas ce qui est telecharge.** Vu et lu. L'image
   montre un couloir autour de la trace, alors que ce fond telecharge tout le rectangle
   (`OfflineDownloadConfigScreen.kt`).
6. CORRIGE le 2026-12-22. **Le compteur accepte un saut de position impossible.** Vu en simulation : un saut de plusieurs kilometres entre deux
   positions s'ajoute a la distance parcourue (9,9 km affiches pour une minute de sortie). Un GPS qui se trompe un
   instant peut donc fausser la distance. Un plafond de vitesse regle le cas. L'enregistrement avait le meme defaut.
7. CORRIGE le 2026-12-22. **Points d'interet : rien ne s'affiche quand le serveur principal est en panne.** Vu le 2026-12-22 vers 16 h.
   `overpass.openstreetmap.fr` coupait la liaison, `overpass-api.de` rendait 502, `maps.mail.ru` 504, et ce dernier
   est de toute facon refuse par ce telephone sous Android 12 (certificat HARICA de 2021 inconnu). Seul
   `overpass.private.coffee` repondait, essaye en dernier (`Overpass.kt`). Pendant l'attente, plus de 20 secondes, la
   carte reste vide sans rien dire. A faire : remonter ce dernier dans l'ordre, retirer ou deplacer maps.mail.ru,
   montrer que la recherche est en cours. C'est une fonction Premium, une panne d'un tiers se verra.

## Incoherences

1. CORRIGE le 2026-12-22. **Un meme objet a plusieurs noms.** La trace s'appelle selon l'ecran couche ("Zoom sur la couche", "Couches : 3"),
   itineraire ("Importer des itineraires", "Supprimer l'itineraire ?"), parcours ou trace. De meme fond de plan, fond
   de carte et carte ("Gestionnaire de fonds de plan" dit par le lecteur d'ecran, "Acces aux cartes" dans les
   parametres).
2. CORRIGE le 2026-12-22. **Retouche, outil Joindre : deux boutons Annuler a l'ecran.** Vu. Celui du haut abandonne l'outil, celui de la barre
   defait la derniere retouche. "Defaire" pour le second leverait le doute.
3. CORRIGE le 2026-12-22. **A propos renvoie aux issues GitHub** pour signaler un probleme, alors que le formulaire Bug ou suggestion est dans
   le meme menu et ne demande pas de compte GitHub.
4. CORRIGE le 2026-12-22. **docs/SPEC.md est en retard sur l'application** : comptes, synchronisation, publication, alerte (son en boucle,
   vibration, reglage de la cloche), ouverture du suivi, valeurs par defaut.
5. CORRIGE le 2026-12-22. **Hors ligne : le bouton pour telecharger est un plus**, le meme signe qu'ajouter une carte en ligne ou hybride.
   Une fleche vers le bas serait plus lisible a cote de la fleche vers le haut de l'import.

6. CORRIGE le 2026-12-22. **Les disciplines different d'un ecran a l'autre.** Vu. Publier propose Randonnee, VTT, VTC. L'itineraire propose
   Route, VTC, Gravel, VTT, A pied. "A pied" et "Randonnee" designent la meme chose.
7. CORRIGE le 2026-12-22. **La presentation Premium de la retouche promet plus que l'outil.** Vu et lu. Elle annonce "deplacer un point ou
   redessiner un passage", alors que la barre n'offre que Inverser, Couper et Joindre. La
   retouche est gratuite et sa presentation Premium est retiree.
8. CORRIGE le 2026-12-22. **Telecharger une carte : le bouton reste gris sans explication** tant que le nom est vide. Vu. Un nom propose
   d'office (la commune au centre de la zone) eviterait la question.
9. CORRIGE le 2026-12-22. **Encadre du depart visible, fenetre Publier** : turquoise, seule couleur hors du theme Mousse de tout le parcours.
10. CORRIGE le 2026-12-22. **Message "zones telechargees" perime.** Lu (`dialog_no_route_data_text`). Il envoie vers "Parametres > Trajets",
    un onglet qui n'existe plus (c'est Carte, sous Calcul d'itineraire), et il tutoie alors que le francais de
    l'application vouvoie.
11. CORRIGE le 2026-12-22. **Altitude des waypoints avec un point decimal** en francais. Vu : "788.3 m", alors que les distances s'ecrivent
    "2,66 km".
12. CORRIGE le 2026-12-22. **Traductions qui ne disent pas la meme chose que le francais.** Lu.
    - Allemand : points d'interet = "Sehenswuerdigkeiten", c'est-a-dire des sites touristiques. Le mot ne convient pas
      a un point d'eau, un camping ou une gare. "Orte" ou "Nuetzliche Orte" serait juste.
    - Allemand : la trace est "Track", "Spur" ("Spuren bearbeiten") ou "Strecke" selon l'ecran.
    - Espagnol : "traza" et "track" sont melanges ("Medir sobre un track", "Track seguido", mais "Edicion de trazas").
    - Anglais : une etape d'itineraire est un "waypoint" ("Add a waypoint"), le meme mot que les waypoints d'une trace.
    - Anglais : "Color" (americain) et "Recentre" (britannique) dans la meme application.
    - Le tutoiement est utilise dans certaines phrases et le vouvoiement dans d'autres, en espagnol, en allemand et en
      italien ("Toque un track", "Tippen Sie", face a "Toca la lupa", "Tippe"). L'aide tutoie dans ces trois langues.
13. CORRIGE le 2026-12-22. **Catalogue des cartes : le meme geste ne fait pas la meme chose selon la vue.** Lu et vu. En mosaique, toucher
    l'image ajoute ou retire la carte et toucher le nom ouvre les details. En liste, c'est l'image qui ouvre les
    details. Rien n'annonce que le nom se touche.
14. CORRIGE le 2026-12-22. **Bulle d'un point d'interet sans nom.** Vu sur un point d'eau : le titre "Points d'eau" est ecrit en noir dans
    une pastille blanche, hors du theme, et l'etiquette du dessous repete les memes mots. Le titre d'un seul lieu est
    aussi au pluriel.
15. CORRIGE le 2026-12-22. **Notifications dans la langue du telephone.** Vu : application en anglais, telephone en francais, la notification
    dit "Ecart a la trace" et "Taire". La langue choisie est posee sur l'application et l'activite
    (`LocalePrefs.wrap`), pas sur les services.
16. CORRIGE le 2026-12-22. **Unites de taille dans la langue du telephone.** Vu : "1.4 Go" et "603.0 Mo" dans l'application en anglais.
17. CORRIGE le 2026-12-22. **La carte "Communauté" garde son nom francais** dans toutes les langues (`CommunityBasemap.NAME`), alors que les
    autres textes parlent de "Comunidad" ou de "Community".
    Renommee "Otakam traces" le 2026-12-22 (choix de Luc), "Otakam tracks", "Otakam trazas"... ailleurs.
18. CORRIGE le 2026-12-22. **VTC en anglais : deux noms.** "Hybrid bike" a l'import et au calcul d'itineraire, "Trekking bike" a la publication.
19. CORRIGE le 2026-12-22. **Import en espagnol : disciplines coupees au milieu des mots.** Vu : "Biciclet a de", trois fois, sans voir s'il
    s'agit de route, de VTC ou de VTT.
20. CORRIGE le 2026-12-22. **Onglets des cartes sans texte.** Vu en espagnol : trop longs, les noms des trois onglets disparaissent et il ne
    reste que les icones.
21. CORRIGE le 2026-12-22. **Recherche d'adresses en panne en italien.** Vu. Photon refuse desormais `lang=it` (erreur 400) : la
    recherche, l'adresse d'un appui long, les etapes du calcul et le nom propose a l'enregistrement ne marchaient
    plus. Langue retiree de la liste (`Photon.kt`), les adresses sont donc en anglais, comme en espagnol. Les
    versions deja publiees gardent ce defaut.
22. CORRIGE le 2026-12-22. **Fin d'enregistrement bloquee tant que le nom n'est pas trouve.** Vu. Le champ reste vide et "Enregistrer" grise
    pendant que l'application cherche les communes de depart et d'arrivee. Ce jour-la le service mettait 13 a 19 s
    par adresse, deux fois de suite. Taper un nom debloque le bouton, mais rien ne le dit
    (`RecordingSession.suggestedName`). Proposer d'abord "Parcours_AAAAMMJJ" suffirait.

## Ameliorations possibles

1. CORRIGE le 2026-12-22. **Boutons masques au depart** (recherche, mesure, retouche, points d'interet, tableau de bord). L'aide doit dire a
   chaque fonction comment allumer son bouton. Une invitation au premier lancement, hors visite guidee, aiderait.
2. CORRIGE le 2026-12-22. **Recherche d'un lieu : resultats en double.** Vu : "Annecy, Haute-Savoie, France" propose deux fois de suite dans
   l'itineraire, sans rien qui distingue les deux lignes. Les fusionner, ou dire commune et centre-ville.
3. CORRIGE le 2026-12-22. **Choix du format a l'export** : reserve au mode expert. Hors de ce mode, rien n'annonce que les photos et les champs
   des waypoints ne partent pas dans le GPX. Le GPX emporte desormais les liens et les champs libres, pour tous. Les
   photos n'y sont toujours pas, l'aide le dit.
4. CORRIGE le 2026-12-22. **Carte Communaute** : transparente, elle ne sert a rien seule. Il faut creer soi-meme une carte hybride pour voir
   les traces publiees. Une carte hybride "Otakam et Communaute" toute prete dans l'onglet Hybride suffirait.
