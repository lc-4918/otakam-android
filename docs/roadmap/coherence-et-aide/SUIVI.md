# Coherence de l'application et aide finale : suivi

A lire en premier a chaque session. Ce fichier dit ou on en est, les fiches disent quoi faire.

## But

Corriger les defauts releves pendant la redaction de l'aide (`docs/ameliorations-relevees.md`), puis refaire les
captures une seule fois et mettre l'aide en ligne sur https://otakam.com/help/. Sur 31 points ouverts, 25 changent un
texte ou une capture de l'aide. L'aide se publie donc a la fin.

## Etat

| Session | Fiche | Etat |
|---|---|---|
| 0 | Creer le sous-projet | faite le 2026-12-22 |
| 1 | [Les mots](session-1-mots.md) | faite le 2026-12-22 |
| 2 | [Les cartes](session-2-cartes.md) | faite le 2026-12-22 |
| 3 | [Les lieux](session-3-lieux.md) | faite le 2026-12-22 |
| 4 | [Les traces](session-4-traces.md) | faite le 2026-12-22 |
| 5 | [La sortie](session-5-sortie.md) | faite le 2026-12-22 |
| 6 | [Les fenetres et le depart](session-6-fenetres-et-depart.md) | faite le 2026-12-22 |
| 6 bis | [La relecture de Luc](session-6bis-relecture-de-luc.md) | faite le 2026-12-22 |
| 6 ter | [Les photos](session-6ter-photos.md) | faite le 2026-12-22 |
| 7 | [L'aide finale](session-7-aide-finale.md) | faite le 2026-12-23 : captures en cinq langues, aide en ligne sur https://otakam.com/help/android/, version v0.57.0 |

Point de depart : commits d09fb21, 619a3b6 et 52afd96 (application), 338045d (site), pousses le 2026-12-22, sans tag.
Le site et l'aide sont deployes depuis le 2026-12-23. Pour modifier l'aide ensuite : `tools/help/publish.sh`.

## Deroulement d'une session

Au debut :

1. Lire ce fichier, la fiche de la session, et les points cites dans `docs/ameliorations-relevees.md`.
2. Verifier `git status` et `git log` : les fichiers personnels de Luc non suivis (`docs/test-*.html`, `marque.md`,
   `cahier_des_charges_monitoring.md`, `demande-refonte-tableau-de-bord.md`, `.claude/`) ne se touchent pas.
3. Poser a Luc les questions de la fiche avant de coder.

A la fin :

1. Un test pour chaque nouvelle logique, puis la suite complete et lint.
2. Corriger les textes de l'aide touches, dans les cinq langues, puis `python3 -m unittest tools/help/test_build.py`.
3. Marquer les points regles dans `docs/ameliorations-relevees.md`.
4. Mettre a jour ici : l'etat, les decisions, les captures a refaire.
5. Demander l'accord de Luc, puis commit et push sur main. Enregistrer la session. Luc fait /clear.

Le telephone ne sert qu'en session 7, sauf essai demande par Luc.

## Decisions

- 2026-12-22 : l'aide reste hors ligne jusqu'a la session 7.
- 2026-12-22 : l'entree Aide de l'application ouvre deja otakam.com/help, qui n'existe pas encore. **Ne pas taguer de
  version avant la mise en ligne**, sauf a prevenir Luc.
- 2026-12-22 : l'aide s'appelle "Aide" partout, du mot de l'entree du menu (`help_title`).
- 2026-12-22 : dans l'aide, texte en encre neutre, vert pour les liens. Compte d'exemple : "Utilisateur", traduit. Pas de point-virgule,
  pas de tournures d'IA.
- 2026-12-22 : la retouche des traces est gratuite, ne pas la remettre en Premium.

- 2026-12-22, session 1 : un seul mot par objet, valide par Luc et garde par `VocabularyTest.kt`.

| Objet | fr | en | de | es | it | ca | pt | eu |
|---|---|---|---|---|---|---|---|---|
| Trace | trace | track | Track | traza | traccia | traça | trilho | arrasto |
| Resultat du calcul | itineraire | route | Route | ruta | itinerario | itinerari | itinerário | ibilbide |
| Carte affichee | carte | map | Karte | mapa | mappa | mapa | mapa | mapa |
| Etape d'itineraire | étape | stop | Zwischenziel | etapa | tappa | etapa | etapa | etapa |
| Point d'une trace | waypoint | waypoint | Wegpunkt | waypoint | waypoint | waypoint | waypoint | bidepuntu |
| Points d'interet | points d'intérêt | points of interest | nützliche Orte | puntos de interés | punti di interesse | punts d'interès | pontos de interesse | interesgune |
| Marche | Randonnée | Hiking | Wandern | Senderismo | Escursionismo | Senderisme | Caminhada | Mendi-ibilaldia |
| VTC | VTC | Hybrid bike | Trekkingrad | Bicicleta híbrida | Bici ibrida | Bicicleta híbrida | Bicicleta híbrida | Bizikleta hibridoa |
| Adresse | vous | sans objet | du | tú | tu | tu | formel | zu |

- 2026-12-22 : "parcours" a disparu de l'application. "Couche" ne designe plus que les deux etages d'une carte hybride,
  "fond" la carte du dessous. Anglais americain partout, aide comprise.
- 2026-12-22 : la carte Communaute se traduit a l'affichage (`BasemapDisplayName.kt`), son nom en base ne change pas.
- 2026-12-22, session 2 : dans le catalogue des cartes, en mosaique comme en liste, l'image ajoute ou retire la carte et
  le nom, marque d'un petit "i", ouvre les details (choix de Luc).
- 2026-12-22, session 2 : carte hybride "Otakam + Communaute" livree a tous, decochee (choix de Luc). Migration 109 vers
  110, rien pour qui a deja la meme. Otakam seul reste la carte par defaut.
- 2026-12-22, session 2 : une zone a telecharger prend le nom de sa commune, ou "Carte AAAA-MM-JJ" en attendant ou sans
  reseau. Un champ vide reprend ce nom, le bouton ne depend plus du nom.
- 2026-12-22, session 2 : toute taille passe par `TileMath.formatSize` : Ko, Mo, Go en francais, kB, MB, GB ailleurs.
- 2026-12-22, session 3 : le champ de recherche de lieu va du menu au bord droit, en haut de l'ecran, opaque. Les
  boutons du haut a droite s'effacent pendant la recherche (choix de Luc sur maquette).
- 2026-12-22, session 3 : serveurs Overpass dans l'ordre openstreetmap.fr, private.coffee, overpass-api.de, mail.ru.
  Un serveur en echec passe apres les autres pendant 5 minutes, et n'est attendu que 20 s s'il en reste un derriere.
  Mesure le soir meme : le premier ouvre la liaison puis se tait, le deuxieme n'a plus sa base, le troisieme est
  sature, mail.ru repond une fois sur deux en 10 s. L'ordre n'y change donc rien ce soir-la, le message le dit.
- 2026-12-22, session 3 : un lieu porte le nom de sa categorie au singulier (`poi_one_*`), les filtres gardent le
  pluriel (`poi_cat_*`). Deux adresses de meme libelle a moins de 20 km ne font qu'une ligne.
- 2026-12-22, session 4 : le GPX exporte emporte les liens et les champs libres des waypoints, mode expert ou pas (choix
  de Luc). Un lien s'ecrit en `<link>`, lisible partout, et tout champ sans balise standard en `<extensions>`, dans
  l'espace de noms `https://otakam.com/gpx/1`, que l'import de l'application relit. Les photos ne partent pas, l'aide et
  la fenetre du format le disent. Le choix du format reste au mode expert.
- 2026-12-22, session 4 : les chiffres de la mesure passent a deux par ligne, nom a gauche et valeur a droite.
- 2026-12-22, session 4 : `MapController.style` rend null tant que le style charge ou apres la fermeture de la carte.
  Aucun appel n'a donc a s'en proteger lui-meme.
- 2026-12-22, session 5 : le nom provisoire d'un enregistrement est "Trace_AAAAMMJJ", traduit (`recording_default_name`),
  comme l'a fixe la session 1. Le nom des communes le remplace tant que le champ n'a pas ete touche. Un champ vide
  reprend le nom propose, comme en session 2.
- 2026-12-22, session 5 : une position a plus de 120 km/h de la derniere sure est ecartee du compteur et de la trace
  (`PositionJump.kt`). La vitesse du capteur releve ce plafond en voiture ou en train. Un nouvel endroit confirme
  pendant 10 s est repris sans compter le saut.
- 2026-12-22, session 5 : les trois services parlent la langue de l'application, noms des canaux compris.
- 2026-12-22, session 6 : l'accueil gagne une page "Vos boutons sur la carte" entre le compte et les visites, avec un
  interrupteur pour chacun des cinq boutons masques. Rien ne s'ecrit avant "Continuer". Les valeurs par defaut ne changent
  pas (choix de Luc).
- 2026-12-22, session 6 : a l'import et a la fin d'un enregistrement, les disciplines passent sur deux rangees ou plus des
  qu'un mot ne tient pas dans sa case (`disciplineColumns`). C'est aussi le cas en francais sur le telephone de Luc.
- 2026-12-22, session 6 : A propos ouvre le formulaire Bug ou suggestion, l'adresse GitHub en est retiree.
- 2026-12-22, session 6 : la carte Communaute s'affiche "Otakam traces" (en Otakam tracks, de Otakam Tracks, es Otakam
  trazas, it Otakam tracce, ca Otakam traces, pt Otakam trilhos, eu Otakam arrastoak), choix de Luc. L'hybride livree
  s'affiche "Otakam + Otakam traces". Les noms en base ne changent pas.
- 2026-12-22, session 6 : l'encadre du depart visible, dans Publier, prend le vert de Mousse (primaryContainer).
- 2026-12-22, session 7 : la recherche d'un lieu par son nom marche sans reseau dans les regions telechargees pour
  l'itineraire. L'aide disait le contraire, corrige dans les cinq langues. Elle dit aussi qu'une zone de la carte Otakam
  se lit un mois sans reseau.
- 2026-12-22, session 6 bis : pour joindre deux traces, la discipline remplace "Par les chemins" (choix de Luc). C'est
  celle de la premiere trace, sinon celle des reglages. Un appui la retient, un appui de plus ouvre le menu.
- 2026-12-22, session 6 bis : les puces Monde / Pays sont partout `LayerChip`.
- 2026-12-22, session 6 ter : la vallee pour les visites guidees, fenetre et accueil ensemble, le lac turquoise pour la
  tete de l'onglet Profil, voile a 44 (choix de Luc sur maquette).
- 2026-12-23, session 7 : ce qui se personnalise se dit dans l'aide, demande de Luc. La demarche, pour chaque cas :
  1. Trouver dans le code ou se fait le choix, et s'il demande le mode expert.
  2. Dans le chapitre de la fonction, dire en une phrase que c'est personnalisable, avec un lien vers Parametres.
  3. Dans `settings.md`, une partie a part : l'explication, le tableau, une capture, un lien de retour.
  4. Une scene `settings-*` dans `HelpCaptureTest.kt`, son cadrage dans `focus.json`, les cinq langues.
  Fait pour le profil (`#profile-settings`, mode expert) et le tableau de bord (`#dashboard-fields`, tous les modes).
  "Lire le profil" devient "Voir le profil", en francais seulement (choix de Luc), aide et visite guidee.
- 2026-12-23, session 7 : quatre aides a venir (Android, site, montre, iOS). Adresses `/help/<application>/<langue>/`, avec
  `android`, `web`, `watch` et `ios` (noms valides par Luc), un dossier du VPS chacune (cf. `docs/DEVELOPER.md`).

## Captures a refaire en session 7

Fait le 2026-12-23 : 74 images dans chacune des cinq langues, regardees une par une ou sur planche. La prise d'image
refuse desormais l'ecran d'une autre application (un SMS recu pendant la serie s'etait retrouve sur une capture, effacee
avant tout commit), et attend la reponse des services en ligne. Le tableau garde la trace des raisons.

Noms des scenes de `HelpCaptureTest.kt`. Chaque session ajoute ici les scenes qu'elle change vraiment.

| Scene | Pourquoi | Session |
|---|---|---|
| library, library-track-menu, library-folder-menu, library-import, library-search, library-export, library-track-stats, library-folder-stats | Menu et fenetres : "Voir sur la carte", "Importer des traces", "Exporter les traces" | 1 |
| planner-suggestions, planner-route, planner-discipline, planner-details, planner-menu, planner-follow, planner-join | Randonnee au lieu de A pied, etape et itineraire dans les autres langues | 1 |
| recording-bubble, recording-finish | "Enregistrer une trace", "Nom de la trace" | 1 |
| edit-tools, edit-cut, edit-join | "Defaire" dans la barre | 1 |
| layers, layers-online, layers-details, layers-new-hybrid | Titre "Cartes", nom traduit de Communaute | 1 |
| layers-online, layers-country, layers-offline, layers-hybrid | Petit "i" des noms, onglets lisibles, fleche de telechargement, hybride Otakam + Communaute | 2 |
| offline-config, offline-track | Nom propose, rectangle du fond Otakam, unites de taille | 2 |
| offline-area, offline-config, offline-track, planner-offline | Carte au lieu de fond, le long de la trace | 1 |
| poi-filter, poi-map, poi-bubble, places-longpress | Points d'interet en allemand, etape en anglais | 1 |
| settings-map, settings-expert-map, settings-system, settings-expert-system, backup-content | Gestionnaire de cartes, traces | 1 |
| onboarding-account, account-profile, account-profile-free, account-publish, premium-offer, help-feedback, tours-list, tours-step | Vos traces, tutoiement en allemand et espagnol | 1 |
| measure-start, measure-result, outing-dashboard, outing-follow, outing-alert | Traza et Track au lieu de track, Spur et Strecke | 1 |
| places-search | Champ en haut de l'ecran, opaque | 3 |
| poi-bubble, poi-map | Titre au singulier, couleurs du theme, plus de repetition | 3 |
| planner-suggestions | Adresses en double fusionnees | 3 |
| measure-result | Chiffres a deux par ligne, unites visibles | 4 |
| library-track-stats | Graphique ajuste a sa hauteur, altitudes entieres, police Outfit | 4 |
| library-export | Texte du GPX | 4 |
| waypoint-bubble, waypoint-editor | Altitude avec la virgule | 4 |
| recording-finish | Nom propose des l'ouverture | 5 |
| layers, layers-online, layers-hybrid | Nom "Otakam traces" | 6 |
| library-import | Disciplines sur deux rangees | 6 |
| recording-finish | Disciplines sur deux rangees, si les details sont ouverts | 6 |
| account-publish | Encadre du depart aux couleurs du theme | 6 |
| layers | Pastilles 3 et 4 : le pilote est corrige, verifier qu'elles tombent sur l'en-tete | 6 bis |
| edit-join | Discipline au lieu de "Par les chemins" | 6 bis |
| layers-new-online | Puces Monde / Pays | 6 bis |
| onboarding-tours, tours-list | Photo de la vallee | 6 ter |
| account-profile, account-profile-free | Photo du lac turquoise | 6 ter |
| settings-profile, settings-dashboard | **Nouvelles** : le choix des statistiques du profil et du tableau de bord | 7 |
| onboarding-buttons | **Nouvelle** : la page des boutons. La scene existe, l'image reste a ajouter dans `start.md` (cinq langues) et `focus.json` | 6 |
| Toutes celles qui montrent un profil ou la legende des pentes | Police et marge des axes | 4 |

## Restes trouves en route

Un defaut decouvert pendant une session et hors de sa fiche se note ici, sans etre corrige.

- Session 1 : le site garde sa page "Mes parcours" alors que l'application dit "traces".
- Session 1 : les traductions basques, catalanes et portugaises n'ont pas ete relues par un locuteur.
- Apres la session 1 : points 7 et 21 du releve remis en forme, avec cette ligne.
- Session 3 : un echec des points d'interet ne se redemande qu'au deplacement suivant de la carte, une minute plus tard
  au moins. Une nouvelle tentative d'elle-meme serait plus commode.
- Session 3 : la scene `poi-map` des captures vise overpass.private.coffee, en panne ce soir-la. Il repond de nouveau
  en session 7.
- Session 4 : les durees de plus d'un jour s'ecrivent "2 j 3 h" dans toutes les langues (`Format.duration`).
- Session 4 : l'altitude d'un waypoint reste en metres quand l'application est reglee en miles et pieds.
- Session 4 : les `<link>` d'un GPX venu d'une autre application sont ignores a l'import, sauf vers une image.
- Session 5 : le repere sur la carte et l'alerte d'eloignement suivent encore un saut de position impossible. Seuls le
  compteur et la trace enregistree l'ecartent.
- Session 6 : le turquoise du theme (tertiaryContainer) reste sur le bandeau "Trace sans altimetrie" et sur les puces
  retenues des reglages.
