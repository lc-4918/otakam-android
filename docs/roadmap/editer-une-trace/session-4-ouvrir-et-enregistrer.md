# Session 4 : ouvrir et enregistrer

L'action "Editer" dans le menu d'une trace, le panneau rempli, et l'enregistrement.

## Questions a Luc

- Un itineraire est deja dans le panneau : demander avant de le remplacer ? Proposition : oui.
- La place et le mot de l'action, a cote de la retouche existante (couper, joindre, inverser). Relire le vocabulaire de
  l'application avant de choisir.
- Gratuit ou premium ? La retouche des traces est gratuite depuis le 2026-12-22.
- Maquette du choix "remplacer" ou "nouvelle trace" a montrer avant de coder.

## Travail

1. Ouvrir : etapes gardees (session 1) ou deduites (session 3), statistiques et discipline, sans aucun calcul. S'appuyer sur
   `RoutePlannerState.restore`.
2. Carte : le parcours avec depart, arrivee et pastilles. La trace d'origine ne se dessine pas en double dessous.
3. Trace en plusieurs morceaux : proposer de les joindre d'abord.
4. Changer de discipline : confirmation, puis recalcul complet.
5. Enregistrer. Remplacer garde le nom, la couleur, le dossier, les points et les photos de la trace, et passe par
   `rewriteLayer`. "Nouvelle trace" est le choix par defaut pour une sortie enregistree. Prevenir que les heures de passage
   seront perdues quand la trace en a.
6. Quitter avec des modifications non enregistrees : demander confirmation. Sans modification, fermer simplement.
7. Trace suivie pendant l'edition, trace publiee (la publication est une copie figee), trace supprimee par la synchronisation
   pendant l'edition : verifier chaque cas.
8. L'edition en cours survit a la mort de l'application, comme l'itineraire temporaire (`PlannerStore`).

## Fini quand

Ouvrir puis enregistrer sans rien toucher rend la meme trace, au point pres.
