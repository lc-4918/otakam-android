# Les droits des cartes et des donnees

Lu le 2026-12-23, sauf mention contraire. Otakam est gratuit mais vend un premium, et son depot sera ferme : il est donc traite ici
comme une application commerciale a code ferme. "Hors ligne" veut dire telechargement par zone, le long d'une trace, ou envoi a
la montre. Ce tableau est une lecture des conditions publiees, pas un avis juridique.

## Cartes

| Carte | Licence | Usage commercial | Hors ligne | Mention dans l'application | Source |
|---|---|---|---|---|---|
| Otakam | donnees OSM (ODbL), schema OpenMapTiles, Copernicus DEM | oui | zones chiffrees de notre serveur | OpenMapTiles, OpenStreetMap, Terrain Tiles, Copernicus | session 1 |
| OpenStreetMap | ODbL, politique des tuiles | oui, usage leger | bloque, interdit | OpenStreetMap contributors | operations.osmfoundation.org/policies/tiles |
| Satellite (EOX 2016) | CC BY 4.0 | oui, page FAQ | bloque, licence payante | EOxCloudless, Copernicus, CC BY 4.0 | cloudless.eox.at/documentation/faq |
| OpenFreeMap Liberty | service libre, donnees ODbL | oui | bloque : 3 000 tuiles et 50 Mo au plus par telechargement, et style vectoriel non pris en charge | OpenFreeMap, OpenMapTiles, OpenStreetMap | openfreemap.org/tos |
| Freemap Outdoor | CC BY-SA 4.0, donnees ODbL | oui, accord ecrit du 2026-12-24, gratuit | permis pour une zone choisie par l'utilisateur, zoom 16 et environ 10 000 tuiles au plus. L'envoi a la montre suit les memes limites (choix de Luc, la reponse n'en parle pas) | OpenStreetMap, Freemap Slovakia, CC BY-SA 4.0, page des sources | courriel de Freemap Slovakia, freemap.sk/tiles |
| Freemap (Slovaquie, tiles.freemap.sk/T), **retiree** | CC BY-SA 2.0 | deconseillee par Freemap : ancienne, plus mise a jour | bloque | Freemap Slovakia, CC BY-SA 2.0, OpenStreetMap | courriel du 2026-12-24 |
| Waymarked Trails VTT et Cycle, **retirees** | CC BY-SA 3.0 DE pour le dessin, politique d'usage a part pour les tuiles | **non** : application non commerciale et a code ouvert seulement | bloque, deconseille | Waymarked Trails, CC BY-SA 3.0 DE, OpenStreetMap | hiking.waymarkedtrails.org/#help-legal (texte anglais ; d'autres langues ont une version plus ancienne, sans cette limite) |
| AF3V, **retiree** | aucune licence publiee | inconnu, courriel | bloque | AF3V | session 2 |
| Relief (Terrain Tiles, AWS) | donnees ouvertes de plusieurs organismes | oui | non propose | Terrain Tiles et liste des sources | registry.opendata.aws/terrain-tiles |
| Plan IGN et photos aeriennes IGN | Licence Ouverte Etalab | oui | permis | IGN, Licence Ouverte | cartes.gouv.fr/cgu |
| Espagne (MTN) | CC BY 4.0 | oui | permis | IGN, CC BY 4.0, ign.es | GetCapabilities, licence PDF de ign.es |
| Hongrie (Turistautak), **retiree** | base de donnees ODbL, **tout le reste a usage prive sans accord ecrit** | **non** sans accord | bloque | turistautak.hu, ODbL | turistautak.hu, pied de page |
| Autriche (basemap.at) | CC BY 4.0 | oui, ecrit | permis, ecrit | Datenquelle: basemap.at, CC BY 4.0 | basemap.at, Nutzungsbedingungen |
| Norvege (Toporaster) | CC BY 4.0 | oui, ecrit | bloque : niveaux 12 et plus, accord particulier pour copier | Kartverket, CC BY 4.0 | kartverket.no/en/api-and-data/terms-of-use |
| Belgique (CartoWeb.be) | CC BY-NC | **non** sans redevance annuelle | interdit aux robots | carte retiree | ngi.be/fr/conditions-dutilisation-pour-le-service-cartoweb-be |
| Croatie (TK25) | Otvorena dozvola (licence ouverte) pour les services publics de consultation | oui | permis | Drzavna geodetska uprava, Otvorena dozvola | geoportal.dgu.hr/cms/en/terms-of-use, NN 67/2017 |
| Suisse (Pixelkarte) | donnees libres (OGD) | oui, ecrit | bloque : l'aspiration est a eviter, le hors ligne passe par leur service de fichiers | Office federal de topographie swisstopo | swisstopo.admin.ch (terms-of-use-free-geodata), geo.admin.ch (general terms FSDI) |
| Allemagne (basemap.de) | CC BY 4.0 | oui | permis | GeoBasis-DE / BKG (annee) CC BY 4.0 | WMTSCapabilities, gdz.bkg.bund.de |
| Slovenie (DTK 50) | CC BY 4.0 | oui, ecrit | permis | autorite, DTK 50, annee de consultation, CC BY 4.0 | e-prostor.gov.si, General_terms.pdf |
| Tchequie (ZTM) | CC BY 4.0 (donnees ouvertes depuis le 2023-07-01) | oui | permis, sans surcharger le service | CUZK, CC BY 4.0 | geoportal.cuzk.gov.cz, Podminky_EN.pdf et Podminky_sluzby_CUZK.pdf |
| Pologne (TOPO) | service gratuit, collecte automatique exclue | rien ne l'interdit | bloque | GUGiK | session 2 |

## Autres donnees et services

| Source | Licence ou conditions | Usage commercial | Hors ligne | Mention | Etat dans l'application |
|---|---|---|---|---|---|
| Photon (recherche) | "please be fair", usage intensif freine | rien ne l'interdit | sans objet | OpenStreetMap sur la carte | conforme, sans garantie de service |
| Valhalla (FOSSGIS) | conditions FOSSGIS, 1 requete par seconde | **non** si le service est une part importante de l'offre | interdit en masse | OpenStreetMap | **pas utilise** : le moteur regle est BRouter. Ne pas le choisir dans l'administration du site sans un serveur a nous |
| BRouter, moteur et profils | MIT | oui | oui | texte de licence joint | conforme, A propos, Licences |
| brouter.de, calcul et fichiers rd5 | aucune condition publiee, serveur prive de l'auteur, limite possible (message de 2022) | inconnu | fichiers proposes au telechargement | OpenStreetMap | garde. Prevoir le BRouter du VPS |
| Altitudes en France (IGN) | Licence Ouverte | oui | sans objet | IGN | conforme |
| Altitudes ailleurs : OpenTopography | cle interdite dans une application, usage commercial avec cle Entreprise seulement | **non** | sans objet | - | **remplace** par Terrain Tiles |
| Vignette de localisation : CARTO | cle obligatoire depuis septembre 2026 | 1 million de tuiles par mois | cache de 30 jours au plus | - | **remplace** par OpenFreeMap Positron, mention dessinee sur l'image |
| Photos Wikimedia Commons | une licence par photo, aucune licence non commerciale dans l'index | oui | photos non embarquees | auteur et licence sous chaque photo, lien vers la page | conforme |
| Drapeaux (flag-icons) | MIT | oui | embarques | texte de licence joint | conforme, A propos, Licences |
| Police Outfit | OFL | oui | embarquee | licence jointe | conforme |
| Lieux de baignade d'Espagne | carte Google My Maps, **aucune licence trouvee** | non prouve | embarques | aucune, choix de Luc | gardes en l'etat, risque assume par Luc le 2026-12-23 |
| Trace de demonstration EV1 | trace de Luc sur Wikiloc | oui | embarquee | auteur dans le fichier | conforme, photos aussi de Luc (confirme le 2026-12-24) |
| DATAtourisme, fiches | Licence Ouverte Etalab 2.0 | oui, ecrit (CGU diffuseur v2.0, article 64) | permis | producteur et date de mise a jour (article 65) | conforme dans l'application. Site code, en attente de regeneration |
| DATAtourisme, photos | Licence Ouverte sans licence propre, sinon celle de `isCoveredBy` : By-NC-ND 4.0 pour 473 photos sur 898 | **non** pour les NC | photos non embarquees | credit sous la photo | NC et droits echus masques. Sans credit : credit au producteur, choix de Luc |
| Photos des lieux OpenStreetMap (etiquette `image`) | inconnue, lien quelconque du web | non prouve | photos non embarquees | aucune | gardees en l'etat, risque assume par Luc le 2026-12-23 |
| overpass-api.de (FOSSGIS) | wiki OpenStreetMap : contraire a leurs conditions "in pretty much all cases" pour une application commerciale | **non** | non | OpenStreetMap | **retire**, jamais interroge meme si un reglage le nomme |
| overpass.openstreetmap.fr | aucune condition publiee trouvee | inconnu, message a envoyer par Luc | inconnu | OpenStreetMap | **retire** a la session 14, jamais interroge meme si un reglage le nomme |
| overpass.private.coffee | conditions du 2026-04-10 : usage commercial permis, sans limite, prevenir au-dela de 10 requetes par seconde, don suggere | oui, ecrit | rien ne l'interdit | OpenStreetMap | premiere instance publique. En panne le 2026-12-23 |
| maps.vk.com (ex maps.mail.ru) | wiki OpenStreetMap : "in any project", sans limite | oui | rien ne l'interdit | OpenStreetMap | dernier secours, choix de Luc. Serveur en Russie, a dire a la session 11 |

## Restes

- Waymarked Trails (2 cartes), la Hongrie et l'AF3V retirees a la session 14, faute d'accord ecrit.
- Revoquer la cle OpenTopography, lisible dans l'historique public du depot (Luc).
- Ecran des licences ajoute a la session 14 (A propos, Licences). Une bibliotheque ajoutee doit l'etre aussi dans
  assets/licenses/third-party.txt.
- L'administration du site garde un champ "cle" pour l'altitude mondiale, qui ne sert plus. Le champ d'adresse attend maintenant un
  gabarit de tuiles avec {z}, {x} et {y}, toute autre adresse est ignoree.
- Envoi a la montre d'une carte OpenFreeMap : la limite de 50 Mo par telechargement n'est pas verifiee par l'application.
- Le site otakam.com n'a pas ete controle dans cette session.
