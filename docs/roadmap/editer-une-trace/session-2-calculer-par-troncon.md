# Session 2 : calculer par troncon

Une etape modifiee ne recalcule que les troncons qui la touchent. Le reste du trace ne bouge pas, au point pres.

## Question a Luc

- Le calcul par troncon vaut-il aussi pour un itineraire ordinaire, ou seulement pour une trace en cours d'edition ?
  Proposition : seulement pour l'edition au debut, pour ne pas changer le calcul que tout le monde utilise.

## Travail

1. Modele : un trace decoupe en troncons entre deux etapes, chacun d'origine ou recalcule. Logique pure, sans Android.
2. Deplacer une etape recalcule les deux troncons voisins, un seul au depart ou a l'arrivee. Ajouter une etape sur le
   trace coupe un troncon sans calcul. L'ajouter a cote recalcule les deux nouveaux. Retirer une etape sans modification
   autour reunit ses deux troncons sans calcul.
3. Reordonner les etapes : seuls les troncons dont les deux bouts ont change de voisin sont recalcules.
4. Assembler : distance, D+, D-, duree et profil sur l'ensemble. Verifier que l'altitude ne fait pas de marche a la jonction
   entre un troncon d'origine et un troncon recalcule.
5. Les surfaces et types de voies des troncons d'origine viennent du recalage (`TraceMatch`), pas du moteur.
6. Un changement de reglage (adresse du moteur, preferences, lissage) ne recalcule pas les troncons d'origine.
7. Echec d'un troncon (pas de chemin, pas de reseau) : le trace d'avant reste, et le message existant s'affiche.

## Fini quand

Les tests montrent que les points hors des troncons voisins sont identiques avant et apres chaque modification.
