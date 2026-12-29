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
| 2 | [Calculer par troncon](session-2-calculer-par-troncon.md) | - | **la prochaine** |
| 3 | [Deduire les etapes](session-3-deduire-les-etapes.md) | - | a faire |
| 4 | [Ouvrir et enregistrer](session-4-ouvrir-et-enregistrer.md) | 1, 2, 3 | a faire |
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
