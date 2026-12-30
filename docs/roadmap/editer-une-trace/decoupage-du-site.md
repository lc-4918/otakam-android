# Le site : decoupage propose

Ecrit le 2026-12-29, decisions de Luc ajoutees le meme jour. S1 en ligne le 2026-12-29. S2 et S3 codees et
testees le meme jour, S4 dans la nuit du 29 au 30. S5 faite et tout en ligne le 2026-12-30 (otakam-web cf5621f).
Reste l'aide du site, un sous-projet a part.

## Ce que dit le code d'otakam-web

- `front/src/app/pages/map/routing/route-planner.ts` calcule deja par troncon, avec annuler et retablir, et trois calculs a
  la fois au plus.
- Le serveur garde le document de la couche tel que l'application l'envoie (`sync/AppDocument.java`), donc la propriete
  `routeSteps` avec. Le front ne la lit pas encore.
- Le site ne sait ni ouvrir une trace dans le planificateur, ni garder un troncon d'origine a cote d'un troncon calcule.

## Sessions

| Session | Travail | Attend |
|---|---|---|
| S1 | Lire et ecrire `routeSteps`, dans le meme format que l'application. Un itineraire enregistre sur le site garde ses etapes | - |
| S2 | Troncon d'origine dans `RoutePlanner` : ouvrir une trace sans calcul, ne recalculer qu'entre l'etape d'avant et celle d'apres | S1 |
| S3 | Etapes deduites, memes regles que `RouteStepDeduction`, avec les memes cas de test | S2 |
| S4 | "Modifier les etapes" dans Mes parcours et au clic droit sur la carte, remplacer ou nouvelle trace, questions avant de perdre un travail | S2, S3 |
| S5 | Essais entre le site et l'application, aide du site, page /privacy | S4 |

## Decisions de Luc (2026-12-29)

- Gratuit sur le site aussi.
- Un bouton sur chaque trace de Mes parcours.
- Sur la carte, une entree dans le menu du clic droit sur une trace de l'arbre, juste sous "Zoom sur la trace".
- "Modifier les etapes" aux deux endroits. Le bouton "Modifier" de Mes parcours garde son role.
- Seulement les traces de son propre compte. Celles de la Bibliotheque (rando, VTC, VTT) ne se modifient pas, meme en copie.

## Ou cela se place

- Mes parcours : `parcours/components/route-card/route-card.html`, rangee `actions`. Elle a deja un bouton "Modifier", qui
  change le titre, la description, la discipline et le dossier. La carte s'ouvre deja sur une trace par `/?parcours=<id>`.
- Clic droit : `map/components/layer-tree/layer-tree.ts` (`onMenu`) et le menu de `layer-tree.html`. Le menu sert aussi aux
  dossiers et aux selections de plusieurs traces : l'entree n'y apparait que pour une seule trace.

## Session S1 : ce que la lecture du code a montre

Serveur (`back/src/main/java/com/otakam/web`) :

- Le site ne lit pas le document de l'application mais `route_geometry.geometry`, la version relue par `RouteGeometry`, ou
  `routeSteps` est perdu. `RouteGeometry.Segment` doit donc porter les etapes, et `fromGeoJson`, `fromStored`, `toGeoJson` et
  `AppDocument.addSegment` les lire et les ecrire. Des etapes illisibles sont ignorees, jamais refusees.
- L'application recoit `coalesce(document, geometry)` : une trace creee sur le site lui arrivera avec ses etapes sans autre
  changement dans la synchronisation.
- Migration V23 (derniere en place : V22) : recopier `routeSteps` de `document` vers `geometry` pour les traces deja synchronisees.
- Publication : `PublicationService` recree les segments, les etapes doivent y rester absentes. A tester.

Front (`front/src/app/pages/map`) :

- `saveRoute`, `openSaveRoute`, `savePlanning`, `RouteToSave` (`pending-route-save.ts`) et `lineGeometry` (`saved-route.ts`) doivent
  porter les etapes, y compris pendant le detour par la connexion.
- `alongM` : les etapes sont aux jonctions de `planner.segments`, leur rang dans le trace suffit. Pas besoin de porter
  `RouteStepPlacement` pour S1. Prendre etapes et troncons avant l'attente des altitudes.
- `StepLabels` ne dit pas d'ou vient un nom : il le faut pour `mapPicked` (point clique ou glisse, pas un lieu cherche).
- "Ma position" ne doit pas etre enregistre comme nom : l'application ecrit les coordonnees ("%.5f, %.5f", lat puis lon), comme
  pour une etape sans nom.

/privacy : la ligne "vos parcours et vos dossiers" doit citer les etapes, dans les cinq langues, en meme temps que S1 : elles seront
gardees aussi sans Premium. La phrase actuelle ne parle que des traces synchronisees.

## Ce que la session S1 a pose (2026-12-29)

- Serveur : `RouteStep` lit et ecrit `routeSteps`, porte par `RouteGeometry.Segment`. Illisibles, les etapes sont ignorees toutes
  ensemble. Migration `V23__route_steps.sql`. Une publication ne les emporte pas.
- L'export du compte donne les etapes d'un itineraire du site dans `routes.json` : il n'a pas de document GeoJSON.
- Front : `parcours/models/route-steps.ts` (format, lecture prete pour S2) et `map/routing/kept-steps.ts` (`stepsToKeep`,
  `placeStepsOnRoute`). `StepLabels.originOf` dit d'ou vient un nom.
- `alongM` est mesure avec le rayon de la Terre de l'application (6 371 000 m), different de celui du site (6 371 008,8 m).
- Au-dela de 25 etapes, l'application ne reprend pas celles du site : elle en deduit d'autres (`TrackOpening.prepare`).
- Reste a essayer : un itineraire enregistre sur le vrai site, puis ouvert dans l'application par "Modifier les etapes".

## Ce que la session S2 a pose (2026-12-29)

Rien ne change encore sur le site : aucun ecran n'ouvre une trace avant S4.

- `RoutePlanner.openTrace(coordinates, steps)` ouvre une trace d'un seul tenant sans calcul. Nouvelle source de troncon,
  `original` : une portion du trace ouvert (`map/routing/original-line.ts`), que l'on coupe et recolle sans ajouter de point.
- Memes regles que `RouteLegs` : 15 m pour etre sur le trace, depart et arrivee deplaces toujours recalcules, un troncon calcule
  part du trace garde et non de l'etape.
- `step-placement.ts` porte `RouteStepPlacement`, avec les memes cas de test. `route-joining.ts` met les troncons bout a bout et
  donne la place des etapes. `alignElevations` (`route-elevation.ts`) raccorde les altitudes, comme `LegElevation`.
- L'itineraire ordinaire garde son comportement d'avant.

Differences avec l'application, a connaitre pour S4 :

- Un echec de calcul ne remet pas les etapes d'avant. L'etape reste, le troncon manquant est en tirets rouges, avec Reessayer et
  Annuler, comme pour un itineraire ordinaire du site.
- Une etape ajoutee puis retiree sur un troncon deja calcule le fait recalculer. Seule la trace d'origine se recolle.
- Changer de discipline remplace aussi la trace d'origine dans l'historique : Annuler ne la rend pas. La confirmation est a
  poser en S4.
- Les heures de passage (`coordTimes`) ne passent pas par le planificateur : si rien n'a change, S4 doit garder la geometrie
  d'origine, heures comprises.
- Choisir en S4 le mode de calcul a l'ouverture (chemins et routes, traces, automatique).

## Ce que la session S3 a pose (2026-12-29)

Aucun ecran n'appelle encore ce code. Dossier `front/src/app/pages/map/routing`.

- `step-deduction.ts` porte `RouteStepDeduction` : `deduceSteps(trace, points nommes)`, et `namedPointsOf(geometry)` pour tirer les
  points nommes d'un parcours. Memes regles, memes cas de test.
- `step-naming.ts` porte `RouteStepNaming` : `nameSteps(etapes, texte de la distance, adresse)`. Une erreur du service vaut un silence.
- Compare a l'application sur ses quatre vraies traces de test, avec et sans 14 points nommes ajoutes : memes etapes, memes noms, moins
  de 2 cm d'ecart. Le test de comparaison etait temporaire, il n'est pas garde.

A savoir pour S4 :

- N'appeler `deduceSteps` que pour une trace d'un seul tenant sans etapes gardees (`readRouteSteps` vide).
- `nameSteps` rend les noms tous ensemble, a la fin. Ouvrir sans attendre, sous "km 12" (avec decimales sur une trace courte), puis poser
  les adresses. Une etape renommee ou deplacee entre-temps garde son nouveau nom.
- `StepLabels` demande seul l'adresse de tout point sans nom. Lui donner le nom provisoire des l'ouverture, sinon les adresses
  seraient demandees deux fois. "km 12" n'a pas encore d'origine a lui dans `LabelOrigin`.
- `placeAt` rend null quand il n'y a rien a cet endroit et leve une erreur en cas de panne. Pour `nameSteps`, le premier cas doit devenir
  une liste vide, sinon un lieu sans adresse arreterait les demandes.
- Difference avec l'application : le serveur choisit le nom d'un repere (`AppDocument.waypoint`). Un repere sans nom peut y porter
  son altitude ou son symbole, que l'application ecarte. Une etape s'appellerait alors "812".

## Ce que la session S4 a pose (2026-12-30)

"Modifier les etapes" fonctionne sur le site, depuis la fiche de Mes parcours (`/?edit=<id>`) et le clic droit sur une trace de l'arbre.

Serveur, ce que le decoupage n'avait pas prevu : rien ne savait remplacer le trace d'un parcours.

- `PUT /api/tree/routes/{id}/line` (`sync/EditedLineController`, `EditedLineService`) remplace la ligne et ses etapes dans le document de
  l'application. Points, photos, couleur, nom et dossier restent. La version du trace avance, le telephone le recoit par la synchronisation.
- Points identiques : les heures de passage restent. Sinon elles partent.
- 409 `route_changed` si le trace a change depuis l'ouverture. Refuse aussi une trace en plusieurs morceaux.

Front (`front/src/app/pages/map`) :

- `routing/edited-trace.ts` prepare l'ouverture et nomme les etapes, `components/save-steps-dialog` est la fenetre, le reste est dans
  `map-page.ts` (`editSteps`, `openSaveSteps`, `saveSteps`).
- Mode "Chemins et routes" a l'ouverture. La trace ouverte quitte la carte et le reseau des traces le temps de la modifier.
- Une etape sans nom s'affiche "km 12" puis prend son adresse. "km 12" n'est jamais enregistre : le nom reste vide, l'application le relit.
- Trace disparue ou changee ailleurs : la fenetre ne propose plus que la nouvelle trace. Trace publiee : elle dit que la version publiee
  ne change pas.
- Pas de "Tout effacer" sur une trace ouverte. Quitter une trace intacte ne pose pas de question.

Essaye dans un navigateur avec une base jetable et le vrai BRouter, adresses simulees : ouverture sans calcul, enregistrement a l'identique
(points, heures, repere), etape retiree, annulee, glissee, refus de la discipline, conflit, nouvelle trace, format telephone.

Points pour S5 :

- Essais avec un vrai compte entre le site et l'application, dans les deux sens. Remplacer sur le site, puis verifier sur le telephone que
  les photos et la couleur sont la.
- Aide du site et /privacy (les etapes sont gardees, les adresses sont demandees a Photon a l'ouverture).
- Le serveur et le front se deploient ensemble : le front appelle la nouvelle adresse.
- La construction avertit que le premier chargement depasse 1,80 Mo (1,86 Mo). Part de S4 non mesuree.

## Ce que la session S5 a montre (2026-12-30)

Site deploye en cf5621f (S2, S3, S4 et /privacy). Essais avec le compte de Luc, entre otakam.com et l'application 0.62.0 sur le S10e, sur
deux traces creees pour cela puis supprimees. Ses 30 autres traces n'ont pas bouge.

- Trace importee sur le telephone (562 points, heures, deux points nommes, une photo), une etape deplacee sur le site, puis remplacee : seuls les
  deux troncons voisins sont recalcules. Le telephone la recoit avec sa couleur, ses points, sa photo et ses 11 etapes nommees. Les heures
  sont parties, comme la fenetre l'annonce.
- Itineraire cree sur le site, ouvert dans l'application par "Modifier les etapes" : memes etapes, memes noms, aucun calcul. C'etait
  l'essai qui restait de S1.
- Etape deplacee sur le telephone, trace remplacee puis synchronisee : le site la recoit avec ses etapes.
- Trace changee sur le telephone pendant qu'elle est ouverte sur le site : le site ne propose plus que "Nouvelle trace".
- A savoir : "Seulement en Wi-Fi" coche, le telephone en 4G ne recoit rien tant qu'on ne touche pas Synchroniser.

/privacy, cinq langues : Photon recoit les coordonnees des etapes sans nom d'une trace modifiee sur le site, et ces etapes sont gardees
avec la trace.

Aide du site : elle n'existe pas (/help/web/ rend 404). Decision de Luc du 2026-12-30 : une aide web complete, plus tard, dans un sous-projet a
part. Rien n'est ecrit.

Pas essaye : le conflit inverse (trace ouverte sur le telephone pendant qu'elle change sur le site), et un appareil avec une version
de l'application d'avant les etapes.
