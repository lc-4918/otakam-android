# Session 3 : deduire les etapes

Pour une trace importee, enregistree, ou creee avant la session 1. Le trace d'origine est conserve : les etapes sont des
poignees, elles n'ont pas a redonner le trace exact.

## Questions a Luc

- Combien d'etapes intermediaires au plus ? A regler sur des traces reelles, 25 en tout est la limite du panneau
  (`MaxPlannerSteps`), et il faut en laisser a ajouter.
- Une etape deduite porte-t-elle une adresse, ou un repere simple comme "km 12" ? Proposition : "km 12", sans reseau et sans
  interroger le service d'adresses pour chaque etape.

## Travail

1. Depart et arrivee aux deux bouts du trace.
2. Les points nommes de la trace places a proximite du trace deviennent des etapes, avec leur nom.
3. Des etapes espacees regulierement completent les grands vides.
4. Cas a couvrir : boucle (depart et arrivee au meme endroit), aller-retour (deux passages au meme endroit, donc la position le
   long du trace compte autant que les coordonnees), trace tres courte, trace de plusieurs centaines de kilometres, points
   nommes trop nombreux.
5. La discipline est celle de la trace si elle est connue, sinon celle des reglages.

## Fini quand

Les tests couvrent ces cas, et Luc a vu les etapes proposees sur quelques vraies traces.
