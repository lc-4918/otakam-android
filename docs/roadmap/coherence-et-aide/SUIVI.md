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
| 3 | [Les lieux](session-3-lieux.md) | **a faire, la prochaine** |
| 4 | [Les traces](session-4-traces.md) | a faire |
| 5 | [La sortie](session-5-sortie.md) | a faire |
| 6 | [Les fenetres et le depart](session-6-fenetres-et-depart.md) | a faire |
| 7 | [L'aide finale](session-7-aide-finale.md) | a faire |

Point de depart : commits d09fb21, 619a3b6 et 52afd96 (application), 338045d (site), pousses le 2026-12-22, sans tag.
Rien n'est deploye.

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
- 2026-12-22 : dans l'aide, texte en encre neutre, vert pour les liens. Prenom d'exemple : Lucas. Pas de point-virgule,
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

## Captures a refaire en session 7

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

## Restes trouves en route

Un defaut decouvert pendant une session et hors de sa fiche se note ici, sans etre corrige.

- Session 1 : le site garde sa page "Mes parcours" alors que l'application dit "traces".
- Session 1 : les traductions basques, catalanes et portugaises n'ont pas ete relues par un locuteur.
- Apres la session 1 : points 7 et 21 du releve remis en forme, avec cette ligne.
