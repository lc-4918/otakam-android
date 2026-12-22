# Publication des traces a la communaute (conception, session E)

Etat : conception du 2026-12-21, sans code. Decisions de Luc marquees (Luc).

## 1. Ce qui existe

- Site : la Bibliotheque, environ 14 000 traces publiques dans `data/<discipline>/<pays>/<dossier>/`, un
  GeoJSON par trace, identifiant `uid` stable. L'administration les ajoute, modifie, deplace, supprime
  (`TraceAdminService`, table `trace_change`). La chaine `59_rebuild_and_publish.sh`, lancee par le bouton
  Publier de l'administration (`TracePublisher`), refait l'index, les tuiles PMTiles, les profils et les POI
  proches. Elle peut durer jusqu'a 2 heures. Une seule a la fois.
- Site : les parcours personnels (`tree_node`, `route_geometry`), synchronises avec l'application, reserves
  au premium (`entitlement` SYNC, 402 sinon). Chaque compte a un nom d'utilisateur (`username`).
- Application : la presentation premium porte deja la ligne "Publication des traces" marquee "Bientot"
  (`PremiumShowcaseItem.PUBLISH`).

## 2. Decisions

1. Ou (Luc) : dans la Bibliotheque du site, une branche **Communaute**. Une trace publiee devient une trace de
   la Bibliotheque comme les autres : profil, POI proches, couleur et visibilite reglables par chacun.
2. Moderation (Luc) : **directe**, sans validation prealable. Tout compte connecte peut **signaler** une
   trace. L'administration retire apres coup.
3. Qui publie (Luc) : **premium seulement**. Consulter reste gratuit pour tous.
4. Vie privee (Luc) : la trace est publiee **entiere**. La fenetre de publication **avertit** que le depart
   et l'arrivee seront visibles de tous.
5. Delai (Luc) : une couche **Nouveautes** servie en direct par le serveur montre tout de suite les traces
   publiees depuis la derniere integration. Une publication automatique chaque nuit, s'il y a du nouveau
   dans la Communaute, les fait entrer dans la Bibliotheque (profil, POI proches) et les retire des
   Nouveautes.
6. Licence (Luc) : **CC BY-SA 4.0**. L'auteur l'accepte a sa premiere publication, et garantit avoir le
   droit de partager la trace. La fiche de la trace affiche la licence et l'auteur.
7. Signalements (Luc) : **pas de masquage automatique**. Ils arrivent dans l'administration, la trace reste
   visible tant que Luc n'a rien decide.
8. Chaine sur le VPS (Luc, 2026-12-21) : en production la chaine tourne aujourd'hui sur le PC
   (`push-data.sh`, `publish-disabled.sh` sur le VPS). Luc choisit de l'installer sur le VPS pour que
   l'integration de nuit se fasse seule. C'est une session d'infrastructure a part (place disque, donnees
   des POI, image `otakam-ingest`, duree d'une chaine). D'ici la, l'integration de nuit est coupee
   (`otakam.publications.nightly-integration=false`) et les traces restent dans les Nouveautes jusqu'a la
   chaine suivante lancee depuis le PC.

## 3. Modele de donnees (proposition)

Une publication est une **copie figee** du parcours au moment de publier, pas un lien vivant : retoucher son
parcours ensuite ne change pas la trace publique. "Mettre a jour la publication" envoie une nouvelle copie
sous le meme identifiant public.

Table `publication` (nouvelle migration du site) :

| colonne | role |
|---|---|
| `id` UUID | identifiant public, sert aussi d'`uid` dans la Bibliotheque |
| `owner_id` | l'auteur |
| `source_node_id` UUID nullable | le parcours d'origine (`tree_node`) s'il est synchronise, pour retrouver la publication depuis le parcours |
| `name`, `description`, `discipline` | ce que l'auteur a saisi |
| `geometry` JSONB | segments et reperes nommes (lecture `RouteGeometry`), sans les photos |
| `length_m`, `ascent_m`, `descent_m` | statistiques calculees par le serveur |
| `country`, `folder_key` | rangement calcule par le serveur (point de depart) |
| `state` | `PUBLISHED`, `HIDDEN` (retiree par l'administration), `WITHDRAWN` (retiree par l'auteur) |
| `created_at`, `updated_at`, `published_at` | dates |

Table `publication_report` : `publication_id`, `reporter_id`, `reason` (`COPYRIGHT`, `PRIVACY`,
`WRONG`, `OTHER`), `comment`, `created_at`, `handled_at`, `handled_by`. Un compte ne signale qu'une fois
une meme trace.

Fichier : a la publication, le serveur ecrit
`data/<discipline>/<pays>/Communaute/<uid>.geojson` avec les proprietes habituelles plus `auteur`
(le `username`), et note un `trace_change` ADDED. Retrait ou masquage : fichier supprime, `trace_change`
DELETED. Ainsi la chaine existante n'a presque rien a apprendre.

## 4. Parcours de l'utilisateur

### Application

- Menu d'une couche (trace) : entree **Publier sur otakam.com**. Hors premium : la porte premium sur
  `PremiumFeature.PUBLISH` (sans essai, comme la synchro). Non connecte : connexion d'abord.
- Fenetre de publication : nom (prerempli), discipline (deduite du profil, modifiable), description,
  avertissement "Le depart et l'arrivee seront visibles de tous", case d'acceptation de la licence la
  premiere fois, bouton plein **Publier**.
- La couche retient l'identifiant de sa publication (colonne locale, migration de la base de l'app).
  Ensuite le menu propose **Mettre a jour la publication** et **Retirer la publication**, et la ligne de la
  couche montre une petite marque "publiee".
- L'envoi passe par une API dediee (`POST /api/v1/publications`, `PUT`, `DELETE`) avec le document de la
  trace, independante de la synchro : on peut publier sans avoir allume la synchro.

### Site

- Bibliotheque : branche Communaute dans chaque pays de chaque discipline. Fiche d'une trace : auteur,
  date, description, bouton **Signaler** (connecte).
- Compte : rubrique **Mes publications** (liste, retirer, mettre a jour depuis un parcours du compte).
- Administration : onglet **Publications** : signalements en attente en tete, masquer ou laisser,
  retirer a un auteur le droit de publier (abus).

## 5. Garde-fous (proposition)

- Limites : 20 publications par jour et par compte, trace de 500 m a 1 000 km, 20 000 points au plus
  (le serveur simplifie au-dela).
- Le serveur refuse une trace dont toute l'emprise sort des pays couverts (Espagne, France, Italie,
  Suisse) : elle n'aurait pas de branche ou se ranger.
- Les CGU du site recoivent un paragraphe sur la publication (licence CC BY-SA 4.0, garantie de l'auteur,
  retrait par l'administration).

## 6. Nouveautes en direct

`GET /api/v1/publications/recent` rend en GeoJSON les traces `PUBLISHED` dont `published_at` est posterieur
a la derniere integration reussie, simplifiees (une centaine de points par trace suffit a l'echelle de la
carte). Le front les dessine dans une couche Nouveautes de la Bibliotheque. Une trace retiree ou masquee
disparait des Nouveautes a l'instant, et de la Bibliotheque a l'integration suivante. Chaque trace a aussi
une page publique (`/traces/<id>`) a lien partageable, des la publication.

Integration de nuit : une tache planifiee lance la chaine si des `trace_change` de la Communaute attendent
et qu'aucune publication ne tourne. A la reussite, les traces integrees quittent les Nouveautes.

## 7. Points encore ouverts

1. Les propositions des sections 3 a 5 (copie figee, limites, rangement par pays du depart) valent tant que
   Luc ne dit pas autre chose.
2. Afficher les traces de la Communaute dans l'application (consultation, suivi) : fait le 2026-12-22, voir section 11.

## 8. Serveur realise (session 1, 2026-12-21)

Depot otakam-web, paquet `com.otakam.web.publication`, migration V17 (`publication`, `publication_report`,
`publication_ban`) :

| route | acces | role |
|---|---|---|
| `POST /api/v1/publications` (et `/api/publications`) | premium | publier : `name`, `description`, `discipline` (HIKING, MOUNTAIN_BIKE, TREKKING_BIKE), `document` (GeoJSON de la synchro), `sourceNodeId`, `licenseAccepted` |
| `PUT /api/v1/publications/{id}` | premium, auteur | mettre a jour (meme id, meme uid) |
| `DELETE /api/v1/publications/{id}` | auteur | retirer |
| `GET /api/v1/publications/mine` | connecte | Mes publications |
| `GET /api/v1/publications/recent` | public | couche Nouveautes (GeoJSON, 150 points par trace) |
| `GET /api/v1/publications/{id}` | public | page publique : la publication et son trace |
| `POST /api/v1/publications/{id}/reports` | connecte | signaler (COPYRIGHT, PRIVACY, WRONG, OTHER), une fois |
| `GET /api/admin/publications/reports` | admin | traces signalees |
| `POST /api/admin/publications/{id}/hide`, `/restore`, `/dismiss` | admin | masquer, remettre, laisser |
| `PUT` et `DELETE /api/admin/publications/authors/{ownerId}/ban` | admin | retirer ou rendre le droit de publier |

Codes d'erreur : 402 `subscription_required`, 403 `publication_forbidden`, 400 `license_required`,
`invalid_name`, `invalid_discipline`, `invalid_geometry`, `description_too_long`, 422 `too_short`, `too_long`,
`outside_coverage`, 429 `daily_limit`, 409 `already_reported`, `withdrawn`, 404 `publication_not_found`.

Detail : les temps de passage et les photos ne sont jamais publies. Le pays vient du depart (ou de
l'arrivee), sur des contours Natural Earth grossiers avec 30 km de tolerance (CountryLocator). La
discipline doit deja exister dans ce pays sous `data/` (pas de randonnee en Italie ni en Suisse pour
l'instant). Le fichier porte `"source": "community"`, `auteur`, `licence`, `url` (page publique).

## 9. Decoupage en sessions

1. Site, serveur : tables, API de publication, ecriture dans `data/`, signalements, Nouveautes en direct,
   integration de nuit.
2. Site, front : branche Communaute et couche Nouveautes, fiche avec auteur, licence et Signaler, page
   publique, Mes publications, onglet d'administration, CGU.
3. Application : entree du menu, fenetre de publication, colonne locale et migration, mise a jour et
   retrait, `PremiumFeature.PUBLISH`, la ligne "Bientot" de la presentation premium devient active.

## 10. Application et chaine sur le VPS (session 3, 2026-12-22)

Application (base 105) :

- Menu d'une trace (une couche avec une ligne) : **Publier sur otakam.com**, puis, une fois publiee,
  **Mettre a jour la publication** et **Retirer la publication**. La ligne de la couche porte une petite
  marque (icone de la communaute) tant qu'elle est publiee.
- `PremiumFeature.PUBLISH`, sans essai. Hors premium ou sans compte, la presentation premium s'ouvre, la
  ligne "Publication des traces" n'est plus marquee "Bientot".
- Fenetre : nom et description preremplis, discipline (randonnee, VTT, VTC, proposee d'apres
  l'enregistrement puis les reglages ; route et gravel vont en VTC), avertissement sur le depart et
  l'arrivee, case de la licence a cocher a chaque envoi (le serveur la demande a chaque fois), lien vers
  les conditions d'utilisation. Une fois publiee : "Voir sa page".
- Ce qui part : les lignes seules (coordonnees et altitudes), sans points, sans attributs : ni temps de
  passage, ni chemins de photos du telephone (`PublicationDocument`). `sourceNodeId` = uuid de la couche.
- Colonne locale `layers.publicationId`, hors synchronisation. Une publication que le site ne connait plus
  (404 `publication_not_found`, 409 `withdrawn`) est oubliee par la couche.

Chaine sur le VPS (otakam-web) : l'API demande la chaine a l'hote (`deploy/publish-on-host.sh`, service
systemd `otakam-publication`), qui la lance dans `/opt/otakam/pipeline/`. Le bouton Publier de
l'administration marche en production, et l'integration de nuit est allumee. Detail dans
`deploy/README.md` du site.

## 11. Les traces de la Communaute dans l'application (2026-12-22)

Choix de Luc : une carte vectorielle en ligne rangee dans Monde (et non un interrupteur dans l'en-tete, premiere
version de la v0.56.0), une copie locale a l'ajout, Signaler dans la fiche pour les comptes connectes.

- Serveur : `GET /api/v1/publications/community` (public, cache 5 min) rend toutes les traces `PUBLISHED`,
  integrees ou non, une ligne allegee chacune (meme forme que `/recent`). La fiche reprend `GET /{id}`, le
  signalement `POST /{id}/reports`.
- Application (base 108, `CommunityBasemap`) : la carte Communaute, transparente et decochee par defaut comme
  l'AF3V. Seule, elle montre les traces sans fond ; dans une carte composite, elle se superpose a une autre
  carte. MapLibre lit directement la liste du serveur (GeoJSON), en trait violet borde de blanc, sous les
  traces de la bibliotheque, l'itineraire, les points d'interet et les photos. En ligne seulement.
- Un appui sur une trace de cette carte (hors trace de la bibliotheque) ouvre sa fiche : nom, auteur, discipline,
  longueur, D+ et D-, description, licence, Voir sur otakam.com, Signaler (compte connecte), Ajouter a ma
  bibliotheque. L'ajout range une copie figee a la racine (discipline reprise, description de l'auteur suivie
  de l'attribution CC BY-SA, lien vers la page publique), cadree et ouverte au profil comme un parcours
  range depuis le planificateur. Elle ne suit plus les mises a jour de l'auteur.

