# Editer une trace : suivi

A lire en premier a chaque session. Ce fichier dit ou on en est, les fiches disent quoi faire.

## But

Une action "Editer" dans le menu d'une trace. La trace remplit le panneau du calcul d'itineraire : statistiques, etapes,
discipline. La carte montre le parcours avec les marqueurs de depart et d'arrivee et les pastilles des etapes. On modifie
ensuite les etapes comme celles d'un itineraire, puis on enregistre.

Demande de Luc du 2026-12-29. Sous-projet a part, independant du Play Store et de la version en cours.

## Etat

| Session | Fiche | Attend | Etat |
|---|---|---|---|
| 0 | Creer le sous-projet | - | faite le 2026-12-29 |
| 1 | [Garder les etapes](session-1-garder-les-etapes.md) | - | faite le 2026-12-29, essayee par Luc sur telephone, v0.61.0 |
| 2 | [Calculer par troncon](session-2-calculer-par-troncon.md) | - | faite le 2026-12-29 |
| 3 | [Deduire les etapes](session-3-deduire-les-etapes.md) | - | faite le 2026-12-29 |
| 4 | [Ouvrir et enregistrer](session-4-ouvrir-et-enregistrer.md) | 1, 2, 3 | **la prochaine** |
| 5 | [Essais, textes et aide](session-5-essais-textes-et-aide.md) | 4 | a faire |

La session 1 est utile seule : plus tot elle est publiee, moins il y a de traces creees sans leurs etapes. Le site vient
apres la session 5, dans un decoupage a ecrire a ce moment-la.

## Decisions de Luc (2026-12-29)

- Les etapes des itineraires ranges dans la bibliotheque sont gardees. Celles des autres traces sont deduites.
- Ouvrir une trace ne recalcule rien. Deplacer, ajouter ou retirer une etape ne recalcule que les troncons voisins.
  Changer de discipline recalcule tout, apres confirmation.
- Enregistrer propose les deux : remplacer la trace, ou en creer une nouvelle. "Nouvelle trace" est le choix par defaut
  pour une sortie enregistree, car modifier le trace fait perdre les heures de passage.
- Une trace en plusieurs morceaux est exclue de la premiere version : on propose de les joindre d'abord.
- L'application d'abord, le site ensuite.
- Le calcul par troncon ne vaut que pour une trace en cours d'edition. L'itineraire ordinaire se calcule toujours d'un
  seul bloc.
- Etapes deduites : 10 intermediaires au plus, et l'adresse du lieu pour nom.

## Ce que dit le code (lu le 2026-12-29, a reverifier)

- `MainViewModel.savePlannedRoute` ne recoit que le GPX et la discipline : les etapes et leurs noms sont perdus.
- `StepSnapshot` et `PlannerSnapshot` (`ui/planner/PlannerStore.kt`) ecrivent deja les etapes de l'itineraire temporaire,
  et `RoutePlannerState.restore` les repose sans recalcul.
- `OtakamRepository.writeGeometry` reecrit le GeoJSON d'une couche depuis ses points et ses lignes, a la retouche comme a
  la reception d'une synchronisation (`writeReceivedGeometry`). Tout autre contenu du fichier y est perdu.
- Le serveur garde tel quel le GeoJSON d'une couche (otakam-web, `sync/AppDocument.java`). Des etapes dans ce fichier
  devraient donc se synchroniser sans changer ni le serveur ni la base. Pas encore essaye.
- L'application calcule le parcours d'un seul bloc (`PlannerEffects.kt`, `Router.route`). Le site travaille deja par
  troncon (otakam-web, `front/src/app/pages/map/routing/route-planner.ts`) : s'en inspirer.
- `RouteInputs` contient aussi l'adresse du moteur, les preferences et le lissage : aujourd'hui, changer un de ces reglages
  recalcule tout le parcours affiche. Une trace en cours d'edition ne doit pas etre recalculee ainsi.

## Ce que la session 1 a pose

- `RouteStep` (`domain/model`) : nom, coordonnees, montree sur la carte ou non, et `alongM`, la position en metres depuis le
  depart. Une position en metres, et non un rang de point.
- `RouteStepPlacement` (`domain/geo`) place les etapes sur le trace, dans l'ordre du parcours : boucles et allers-retours
  compris. La premiere est a 0, la derniere a la longueur du trace.
- `RouteStepsJson` (`data/repo`) : propriete `routeSteps` de la ligne, `{"version":1,"steps":[...]}`. Une version inconnue ou
  un contenu abime se lit comme "pas d'etapes", la trace se lit toujours.
- `ParsedLayerGeometry.steps` les rend. Seulement pour une trace d'un seul tenant.
- `RoutePlannerState.stepsToKeep()` les tire du panneau. Rien n'est garde pendant un recalcul : le parcours affiche est
  encore celui d'avant.
- Inverser les retourne. Couper et joindre les effacent, annuler les rend. Modifier les points de la trace les garde.
- L'export GeoJSON et le partage les retirent, comme la publication : leurs noms peuvent etre une adresse. La
  sauvegarde complete et l'export du compte sur le site les gardent.
- Les noms des etapes partent sur le compte avec la synchronisation : inventaire du Play Store complete. La page /privacy du
  site le dit dans les cinq langues depuis le 2026-12-29 (otakam-web fbb46be).
- Si une ancienne version de l'application, sur un autre appareil, modifie la trace, les etapes sont perdues.

## Ce que la session 2 a pose

Rien ne change encore dans l'application : aucun ecran n'appelle ce code avant la session 4.

- `RouteLegs` (`domain/geo`) : les etapes et leurs troncons. Un troncon est une portion (debut et fin en metres) d'une
  `LegSource`, la trace d'origine ou un calcul. Couper puis reunir rend donc les points d'avant, sans point ajoute.
- `RouteLegs.open` ouvre la trace avec ses etapes et leur `alongM`. `plan(etapes)` dit ce qui se garde et ce qui se
  calcule (`requests`). `planAll()` refait tout, pour un changement de discipline. `assemble()` rend les points, la duree
  et les voies. Le profil et les totaux viennent ensuite de `TrackMath.compute`, avec le lissage du moment.
- `LegRouting.complete` (`routing`) demande les troncons manquants a `Router.route`, l'un apres l'autre. Au premier echec il
  rend `NoRoute` ou `Unreachable`, sans nouveau parcours : garder celui d'avant et afficher le message existant.
- Une etape ajoutee ou deposee a moins de 15 m du trace (`ON_ROUTE_M`) est dessus : rien ne se calcule. Glisser une etape le
  long du trace ne le change donc pas. Exception : le depart et l'arrivee, qui recalculent toujours leur troncon.
- Un troncon calcule part du trace garde, pas de l'etape, qui peut etre a cote.
- Altitude (`LegElevation`) : les troncons calcules sont decales pour rejoindre la trace d'origine, qui ne change jamais. Si
  la trace d'origine n'a pas d'altitude, le parcours entier n'en a pas.
- Aucun reglage ne relance de calcul. Un changement d'adresse du moteur ou de preferences ne vaut que pour les troncons
  calcules ensuite, y compris pour ceux deja recalcules.
- Les heures de passage tombent des qu'un troncon est calcule.

A regler en session 4 :

- La duree d'un troncon d'origine : `LegSource.seconds` est a donner a l'ouverture. Sans elle, la duree totale est
  inconnue (nulle), alors que `RouteState.Done.seconds` ne l'accepte pas.
- Les voies d'origine arrivent apres l'ouverture, par `withOriginalWays`. Un calcul lance avant leur arrivee rend un parcours
  sans elles : les reposer a ce moment-la.
- Apres un echec, les etapes du panneau et celles du parcours affiche ne sont plus les memes : remettre les anciennes, ou
  proposer de reessayer.

## Ce que la session 3 a pose

Aucun ecran n'appelle encore ce code.

- `RouteStepDeduction.deduce` (`domain/geo`) rend le depart, 10 etapes au plus et l'arrivee, toutes posees sur le trace avec
  leur `alongM`. A n'appeler que pour une trace d'un seul tenant, hors du fil principal.
- Les points nommes a moins de 50 m du trace passent d'abord. Trop nombreux, les plus espaces restent. Un point a moins de 50 m
  d'un bout nomme le depart ou l'arrivee. Aller-retour : le premier passage compte.
- Des etapes a intervalle rond (100, 200, 500 m, 1, 2, 5 km et ainsi de suite) completent, les plus grands vides d'abord.
  Pas de longueur minimale (choix de Luc) : seule une trace d'une centaine de metres n'a que ses deux bouts.
- `RouteStepNaming.name` (`geocode`) nomme les etapes sans nom par leur adresse, une demande a la fois, et arrete au premier
  silence. Sans adresse : la distance, "km 12", dont le texte est a fournir par l'ecran.
- `PlaceSearch.trackAddressAt` donne l'adresse. Recherche de lieux eteinte, ce qui est le defaut, le trace ne part pas au
  geocodeur : seul l'index hors ligne repond, sinon c'est "km 12". Regle confirmee par Luc le 2026-12-29.
- La discipline : `layerDiscipline` (`ui/routes/MainDrawer.kt`) fait deja ce qu'il faut.

A regler en session 4 : sur une trace courte la distance doit montrer ses decimales ("km 0,3"). Ouvrir sans attendre les adresses, qui remplacent "km 12" en arrivant. Une etape renommee ou
deplacee entre-temps garde son nouveau nom.

## Deroulement d'une session

Au debut :

1. Lire ce fichier et la fiche de la session marquee "la prochaine".
2. Verifier `git status` et `git log`. Les fichiers personnels de Luc non suivis ne se touchent pas.
3. Poser a Luc les questions de la fiche avant de coder.

A la fin :

1. Un test pour chaque nouvelle logique, puis la suite complete et lint.
2. Mettre a jour ici : etat, session suivante, decisions.
3. Demander l'accord de Luc, puis commit et push sur main.
4. Enregistrer la session (`/save-session`).

Telephone, deploiement et tag : jamais sans l'accord de Luc.
