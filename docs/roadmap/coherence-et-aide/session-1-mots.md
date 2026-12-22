# Session 1 : les mots

Points : incoherences 1, 2, 6, 10, 12, 17, 18. En premier, car tous les ecrans et toutes les captures en dependent.

## A valider par Luc avant de coder

Une liste courte, dans les huit langues de l'application, avec un seul mot par objet :

- la trace (couche, itineraire, parcours, trace), en gardant "itineraire" pour le resultat du calcul
- la carte (fond de plan, fond de carte, carte)
- l'etape d'un itineraire et le waypoint d'une trace, confondus en anglais
- les disciplines : A pied ou Randonnee, VTC en anglais (Hybrid ou Trekking)
- les points d'interet en allemand
- tutoiement ou vouvoiement par langue. L'aide vouvoie en francais, tutoie en espagnol, allemand et italien

## Travail

1. Appliquer la liste aux `strings.xml` des huit langues, descriptions pour lecteur d'ecran comprises.
2. Retouche, outil Joindre : "Defaire" pour le bouton de la barre, "Annuler" reste pour abandonner l'outil
   (`ui/routes/TrackEditUi.kt`).
3. `dialog_no_route_data_text` : bon chemin (Carte, sous Calcul d'itineraire) et vouvoiement.
4. Carte Communaute : nom traduit a l'affichage (`map/CommunityBasemap.kt`). Attention, `NAME` peut servir de cle en
   base : ne pas changer la valeur enregistree sans migration.
5. Anglais : choisir entre "Color" et "Recentre", une seule orthographe.
6. Aide : les noms de boutons suivent seuls (`{{identifiant}}`), les mots ecrits dans les phrases sont a reprendre.

## Tests

Un test qui parcourt les `strings.xml` et refuse les mots ecartes. Les tests d'ecran qui citent un texte sont a suivre.
