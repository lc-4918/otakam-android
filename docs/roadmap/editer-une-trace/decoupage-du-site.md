# Le site : decoupage propose

Ecrit le 2026-12-29, a valider par Luc avant de commencer. Rien n'est code.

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
| S4 | "Modifier les etapes" dans Mes parcours et sur la carte, remplacer ou nouvelle trace, questions avant de perdre un travail | S2, S3 |
| S5 | Essais entre le site et l'application, aide du site, page /privacy | S4 |

## Questions a Luc

- Gratuit sur le site aussi, comme dans l'application ?
- Sur la carte du site, ou seulement dans Mes parcours ?
