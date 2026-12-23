# Backlog Trailmap

Statut : brouillon valide par Luc le 2026-11-10, hors estimations.
Echeance globale du projet : fin fevrier 2027. L'echeance de ce backlog sera calculee par le Gantt, une fois les quatre backlogs finis.
Les dependances ci-dessous sont provisoires. Les ids TM-x servent de references entre backlogs.

## Epic 1 : Planificateur d'itineraire

### TM-1a Refondre le panneau du planificateur (taille et contenu)
- Le panneau se redimensionne (largeur, hauteur), le contenu s'adapte, l'etat est memorise entre deux sessions.
- Sur mobile, presentation adaptee (tiroir).
- Il affiche la liste des etapes (les points du parcours, dans l'ordre). Les etapes se reordonnent par glisser-deposer, et se retirent.
- Les statistiques et les actions (Annuler, Effacer, GPX, Enregistrer) sont regroupees.
- Depend de : rien. A faire avec TM-2 (meme module `routing/`).

### TM-1b Appliquer l'identite graphique au panneau
- Le panneau reprend le guide de style defini par TM-3.
- Depend de : TM-1a, TM-3.

### TM-2 Apercu pointille uniquement sur une trace
- Le pointillé n'apparait que si le curseur est a portee d'une trace accrochable, et suit le chemin sur les traces jusqu'au point d'accroche.
- Jamais de segment droit vers le curseur ; loin des traces, ni pointille ni cercle.
- Meme comportement en modes Automatique et BRouter.
- Test d'acceptation : poser deux points, deplacer la souris loin de toute trace, constater qu'aucune ligne n'apparait.
- Piste : le segment droit vient probablement du dessin du candidat dans `drawPreview` (`front/src/app/pages/map/routing/planning-maplibre.ts`).
- Depend de : rien.

## Epic 2 : Identite et design

### TM-3 Design commun Trailmap, Trailog, Trailog Garmin
- Un guide de style est ecrit (couleurs, typographie, icones, logo), puis applique a Trailmap.
- Declenche des stories d'application dans les backlogs Trailog et Trailog Montre.
- Depend de : TM-4 (nom) et du nouveau nom de Trailog.

## Epic 3 : Domaine et hebergement

### TM-4 Choisir un nom de domaine disponible en .com et .fr
- Disponibilite verifiee, marque verifiee, coherence avec le nouveau nom de Trailog ; domaines reserves.
- Modele payant (maquette du 08/12/2026) : cout des domaines .com et .fr : 26,50 EUR TTC par an au renouvellement (17,15 + 9,35), et 17,15 EUR pour le second .com.
- Depend de : choix du nom de Trailog (backlog Trailog).

### TM-5 Acheter et configurer un VPS
- Offre choisie selon : ~20 Go de PMTiles, trafic, sauvegarde. Serveur securise, DNS pointe.
- Modele payant (maquette du 08/12/2026) : offre retenue pour le calcul, VPS-3 OVH a 149,76 EUR TTC par an, paye a l'annee.
- Decision de Luc (08/12/2026) : commencer par une zone reduite (TM-8), et pouvoir agrandir la zone des l'achat du VPS.
- A l'achat : verifier dans la commande qu'un disque additionnel est propose, avec son prix, et ne pas prendre une Local Zone (OVH n'y propose pas cette option). Un seul disque additionnel par VPS, sa taille peut etre augmentee ensuite.
- Autre voie : passer au modele superieur. Donnees gardees, environ 10 minutes de coupure, partition a etendre si besoin, retour en arriere impossible. Le stockage seul ne s'augmente pas. Effet d'un engagement de 12 mois a verifier a la commande.
- A l'installation : ranger le fond de plan dans un dossier a part, qui peut passer sur le disque additionnel sans changer les adresses.
- Taille a prevoir : courbes 15 Go et relief 4,4 Go pour toute l'Europe (mesures), tuiles vectorielles Europe 25 a 40 Go (estimation). Les 20 Go de PMTiles cites plus haut et les 200 Go annonces avant sont a revoir.
- Depend de : TM-4, TM-23.

### TM-6 Faire fonctionner Trailmap sur le VPS
- Front, API, PostgreSQL, BRouter (segments 1,3 Go) et Caddy en HTTPS.
- Procedure de deploiement et sauvegarde en place ; SMTP configure ; `language-in-links=true`.
- Depend de : TM-5.

## Epic 4 : Fond de plan et API

### TM-8 Terminer le fond de plan (generation, courbes de niveau)
- Tuiles OpenMapTiles sur toute l'Europe (jusqu'ici teste sur Monaco), courbes de niveau Europe (z12-z14 en 20 m, z15+ en 10 m), relief sans dependance a AWS.
- Decision de Luc (08/12/2026) : zone de depart = France metropolitaine avec une bande frontaliere (Alpes suisses et italiennes, Pyrenees espagnoles). Elle doit pouvoir etre agrandie des l'achat du VPS.
- Deja generes pour toute l'Europe : courbes de niveau (15 Go) et relief (4,4 Go). La zone reduite ne concerne donc que les tuiles vectorielles (etape 54), jamais mesurees au-dela de Monaco.
- Avant l'achat du VPS (22/12/2026) : generation et mesure de la zone de depart, voir TM-23.
- Agrandir la zone : scripts adaptes le 08/12/2026. Completer `data-pipeline/basemap-zones/france-border.txt`, relancer l'etape 54, puis `61_publish_basemap.sh` avec un nouveau numero de version. La place libre du VPS est verifiee avant l'envoi et les courbes ne sont pas renvoyees. Garder assez de disque pour l'ancienne et la nouvelle archive en meme temps.
- L'etape 54 sait maintenant reunir plusieurs extraits OSM, pour la bande frontaliere.
- Depend de : TM-11a (style libre) pour la partie style.

### TM-23 Generer et mesurer la zone de depart du fond de plan
- Generer les tuiles vectorielles de la zone `france-border` (France metropolitaine, Suisse, nord-ouest de l'Italie, Pays basque, Navarre, Aragon, Catalogne, Andorre, Monaco) et mesurer le resultat avant l'achat du VPS.
- Conditions : collecte des photos finie, bon wifi (jamais le forfait 4G), PC branche, Android Studio, IntelliJ et navigateur fermes. Deux essais sur la France ont ete interrompus en octobre, dont un tue (code 137, sans doute la memoire).
- A telecharger : environ 1,6 Go. L'extrait de la France (5 Go, 18/10/2026) est deja sur le disque. Garder environ 80 Go libres.
- Essai court d'abord, depuis le depot trailmap : `PLANETILER_HEAP=2g data-pipeline/scripts/54_build_openmaptiles.sh monaco`
- Puis la zone : `PLANETILER_HEAP=6g systemd-inhibit --what=sleep:idle data-pipeline/scripts/54_build_openmaptiles.sh france-border`
- Relever : taille de l'archive, duree, memoire maximale (`docker stats`). En deduire la taille de l'Europe et confirmer le VPS-3, ou un plus grand (TM-5).
- Verifier l'affichage : Chamonix, Aoste, Zermatt, Jaca, Andorre, la Corse, et les frontieres sans trou.
- Avant la vraie publication, relancer avec `REFRESH_EXTRACTS=1` pour des donnees a jour (environ 6,5 Go).
- Au plus tard le 21/12/2026. Estimation : 1 h de Luc, plus le calcul.
- Depend de : fin de la collecte des photos.

### TM-9 Rendre le fond de plan disponible a Trailog
- Servi par le VPS (CORS, requetes par plages d'octets) ; affiche dans Trailog et envoye a Trailog Garmin.
- Cote Trailog : fournisseur `VECTOR` dans `Providers.kt`, option `--no-relief`.
- Modele payant (maquette du 08/12/2026) : le fond est gratuit sur le site et compris dans l'abonnement dans l'app. Prevoir un acces distinct pour l'app (TM-22).
- Decision de Luc (08/12/2026) : le fond Tunturo dans l'app est reserve aux abonnes des le depart. Il peut etre developpe et teste avant, mais n'est pas ouvert aux utilisateurs avant TL-33.
- Depend de : TM-6, TM-8, TM-11a.

### TM-16 Heberger l'index de lieux hors ligne sur le VPS
- Les fichiers de l'index (`index.txt` et un `<carre>.gc.sqlite.gz` par carre de 5 degres, ~1 Go pour l'Europe, cf. TL-8) quittent la release GitHub `geocode-index` pour le VPS, sous le domaine du projet (par exemple `https://<domaine>/geocode/`).
- Servis par Caddy en HTTPS, avec les requetes par plages d'octets (reprise d'un telechargement interrompu) et la date `Last-Modified` du fichier (l'application la compare a l'index pour savoir si un carre a change).
- Une procedure de publication remplace `gh release upload` : copie des fichiers generes vers le VPS, `index.txt` en dernier pour qu'il n'annonce jamais un carre pas encore arrive.
- Procedure de regeneration documentee (outils `tools/geocode-index/`, extrait Europe de Geofabrik) ; a etudier : la faire tourner sur le VPS lui-meme, si sa memoire et son disque le permettent.
- Depend de : TM-6.

### TM-7 Se passer d'OpenFreeMap
- Le fond de la montre n'utilise plus de service tiers.
- L'attribution OpenStreetMap (ODbL) ne s'affiche plus sur la montre : elle est deplacee dans l'ecran A propos de l'application et sur la fiche du Store. Elle n'est pas supprimee.
- Depend de : TM-8, TM-6.

### TM-10 Documenter l'API de Trailmap
- Documentation generee depuis le code (OpenAPI) et publiee.
- Depend de : rien (publication apres TM-6).

## Epic 5 : Licence, conformite, qualite

### TM-11a Remplacer le style Mapbox Outdoors v10 par un style libre
- Decision de Luc (2026-11-10) : le style Mapbox Outdoors v10 ne doit absolument pas etre conserve (propriete de Mapbox, autorise seulement pour Trailmap en local). Le fond doit aussi cesser de reproduire son rendu : plus de comparaison pixel a pixel avec des captures Mapbox.
- Partie 1 : choisir une base libre pour les tuiles OpenMapTiles (OSM Liberty, OSM Bright, Protomaps, VersaTiles...), verifier sa licence et ses attributions.
- Partie 2 : produire une premiere version du style avec une palette neutre (couches, couleurs, epaisseurs, relief, courbes de niveau), reglee sur des criteres de lisibilite propres (randonnee, VTT, velo), sans valeurs issues de Mapbox.
- Partie 3 : supprimer les references Mapbox du depot (captures `ref/v10`, scripts `capture-mapbox*`, `style-outdoors-v10.json`, valeurs copiees, commentaires) ; noter la nouvelle licence dans `docs/fond-de-plan.md`.
- Fichiers suivis par git a retirer : `front/public/styles/mapbox-roads.json`, `front/tools/capture-mapbox-reference.mjs`, `front/tools/generate-mapbox-roads.py` ; plus les fichiers non suivis (`style-outdoors-v10.json`, captures `mapbox-reference/`, `ref/v10`).
- Historique : le depot Trailmap n'a aucun remote (rien n'a jamais ete pousse, 139 commits). Avant la premiere publication, purger ces fichiers de l'historique (reecriture avec `git filter-repo`, ou depot neuf), apres sauvegarde du depot. Operation destructive : uniquement sur demande explicite de Luc.
- Critere : aucune valeur ni fichier issu de Mapbox ne reste, ni dans l'arbre de travail ni dans l'historique ; le fond est lisible sur Pyrenees, Alpes et plaine.
- Bloque la diffusion publique, donc TM-9. Ne depend pas de l'identite.
- Depend de : rien.

### TM-11b Repeindre le style aux couleurs de l'identite commune
- Appliquer la palette et le style graphique de TM-3 au style libre de TM-11a (couleurs, typographie, pictogrammes).
- Critere : la carte respecte le guide de style sans perte de lisibilite.
- Depend de : TM-3, TM-11a. Ne bloque pas TM-9 : le fond peut etre servi avant la mise a jour des couleurs.

### TM-12 Menage du depot
- Supprimer les ~80 fichiers `front/new-*.png` et `europe.pmtiles.bak`.
- Depend de : rien.

### TM-13 Mentions legales et RGPD
- Comptes utilisateurs, cookies, journal de securite. Avant l'ouverture publique.
- Depend de : TM-4.

### TM-14 Mode hors ligne et MapLibre Native sur Android
- A verifier avec les tuiles de Trailmap. Cette story rejoint le backlog Trailog.
- Decision de Luc (08/12/2026) : passe apres fevrier, le fond etant reserve aux abonnes. A faire avant TL-33, et avant TI-17 (16/08/2027). 8 h liberees en fevrier avec TL-16.
- Depend de : TM-8.

## Epic 6 : Compte Tunturo (apres fevrier 2027)
Source : cahier des charges de Luc et proposition validee le 18/11/2026 (https://claude.ai/artifact/BFpPN7RGvUr6m7zeKKgTFQ). Apres fevrier 2027, a planifier.

### TM-17 Compte Tunturo : etat des lieux et proposition technique
- Fait le 18/11/2026 : etat des lieux des deux projets, proposition validee (decisions Q1 a Q9), faisabilite de la Bibliotheque sur le mobile (moderee, bloquee par les licences).

### TM-18 Compte : API v1 et authentification de l'app
- /api/v1 par en-tete X-Auth-Token (session Spring, 90 j max, 30 j d'inactivite), 426 sous la version minimale, limitation par compte, suppression et export du compte, page Profil du site.
- Plan : ~/.claude/plans/compte-tunturo-etape-2-api-v1.md. 3 a 4 j.
- Depend de : rien pour developper ; TM-6 pour livrer.

### TM-19 Compte : modele de noeuds cote web
- tree_node (UUID, sortKey, tombstones, revision), saved_route enrichi, fin de ~mine, Bibliotheque fermee, corbeille 30 j, import GPX/KML, 50 parcours par jour. 6 a 9 j.
- Depend de : TM-18.

### TM-20 Compte : synchronisation cote serveur
- GET/POST /sync, geometries versionnees, conflits champ par champ, copie en conflit, cycles, purge des tombstones a 90 j.
- 2026-12-14 : code, teste et pousse (otakam-web 7d0f081), non deploye. Photos des points synchronisees, synchro payante sans essai. Plan : ~/.claude/plans/compte-otakam-etape-6-synchro.md.
- Modele payant (maquette du 08/12/2026) : la synchronisation entre l'app et le site est comprise dans l'abonnement. Le serveur controle le droit de l'app (TM-22). Le compte et tout le site restent gratuits.
- Depend de : TM-19.

### TM-21 Compte : connexion Google depuis l'app, cote serveur
- POST /api/v1/auth/google (verification de l'ID token), projet Google Cloud.
- Depend de : TM-18.

### TM-22 Abonnement : controle du droit et acces au fond de plan, cote serveur
- Le serveur verifie l'abonnement aupres de Google Play, puis d'Apple avec TI-20. Le code de l'app est public (GPLv3), un verrou place dans l'app peut etre retire.
- Services concernes : synchronisation du compte, fond de plan Otakam dans l'app, courbes de niveau, leur version hors ligne, option Scan 25 hors ligne. Sauvegarde en ligne des parcours et photos plus tard.
- Acces au fond separe entre le site (gratuit pour tous) et l'app (abonnes, et envoi a la montre inclus dans son achat).
- A definir : lien entre l'achat et le compte Tunturo, duree de validite hors ligne, fin d'abonnement sans perte des donnees locales.
- Maquette : https://claude.ai/artifact/Y5VvkeDBepbv7ytaiDSz3V
- Depend de : TM-6, TM-9, TM-18.
- 2026-12-14 : TM-20 pose la table entitlement (droit SYNC accorde a la main par l'administration) ; TM-22 y branchera la verification des achats.
- Decisions de Luc (14/12/2026), qui remplacent "fond reserve aux abonnes sans essai" : le fond Otakam dans l'app (courbes et hors ligne compris) s'essaie 7 jours, une fois par appareil. L'essai est LANCE PAR LA PERSONNE (bouton "Essayer 7 jours"), pas au premier affichage. Avant, une page d'apercu (captures et bouton). Apres, sans abonnement, rien ne reste du fond Otakam dans l'app. Le verrou doit tenir face a une app modifiee (y compris par une IA) : rien ne se decide dans l'app seule.
- Formules (14/12/2026, cf. docs/roadmap/modele-payant.md) : abonnement a l'annee (9,99 EUR) ou au mois, sans essai pour la synchronisation. Option Scan 25 hors ligne a part, sans essai : sans elle, le serveur ne delivre pas le Scan 25 en cache ni en telechargement. App montre en achat unique par Garmin Pay, sans essai (remboursement sous 48 heures).
- Droits a gerer dans la table entitlement : BASEMAP (essai ou abonnement), SYNC (abonnement), SCAN25_OFFLINE (option).
- Plan valide par Luc le 14/12/2026 :
  - Essai par appareil, sans compte : ANDROID_ID (stable apres reinstallation, change a la reinitialisation du telephone) accepte seulement avec une attestation Play Integrity. Un compte se recree en 30 s, un appareil non. Droit BASEMAP dans la table entitlement, source TRIAL, 7 jours, une fois par appareil, cree quand la personne lance l'essai.
  - Fond en ligne dans l'app : jetons de tuiles de courte duree delivres par l'API au seul client atteste et dans son droit.
  - Hors ligne : zones telechargees par l'API apres controle, fichier chiffre, cle delivree par le serveur avec une date de fin et rangee dans le Keystore. Sans renouvellement apres la fin du droit, la zone ne se lit plus.
  - Site (gratuit, sans compte) : jetons de tuiles de courte duree lies a l'origine otakam.com, et limite de debit pour empecher l'aspiration.
- Limite de debit des tuiles (Caddy) :
  - Elle refuse au-dela d'un seuil, elle ne ralentit pas : un usage normal ne doit jamais l'atteindre. Ordres de grandeur : quelques dizaines de tuiles par deplacement ou zoom, quelques centaines de requetes par minute au plus pour un humain, des dizaines de milliers d'affilee pour aspirer une region au zoom 14. Piste de depart : environ 600 requetes par minute, avec une marge pour les pics.
  - Compter par jeton (celui delivre a chaque visiteur) plutot que par adresse IP seule : beaucoup d'utilisateurs partagent une adresse (reseaux mobiles, entreprises, campings). Une limite par adresse plus large en second filet.
  - Module a ajouter a l'image Caddy (par exemple caddy-ratelimit) : changement de l'image deployee.
  - MESURE A FAIRE AVANT DE FIXER LE SEUIL : relever dans les journaux de Caddy du VPS le nombre de requetes de tuiles (/tuiles/, fond de plan) par visiteur et par minute, sur des sessions reelles (pics compris : chargement de la page, zoom rapide, deplacement continu), sur le site et dans l'app. Fixer le seuil nettement au-dessus du plus haut pic observe, puis surveiller les refus (HTTP 429) les premieres semaines.
- 2026-12-14, code (non deploye) : les comptes avec abonnement s'appellent COMPTES PREMIUM (droit PREMIUM dans entitlement, qui remplace SYNC ; colonne "Premium" de l'administration). Serveur : essai de 7 jours par appareil (table basemap_trial, attestation Play Integrity exigee), jetons de tuiles de 6 h, verification par Caddy (forward_auth) des lectures de /fond/tiles/ qui portent un jeton. App : fond "Otakam" en tete du gestionnaire (migration 97), page d'apercu avec "Essayer 7 jours", etiquette d'etat, ligne "Fond Otakam" dans le Profil, retour sur un fond libre a la fin du droit, pas de telechargement hors ligne du fond. Restent : jetons du site et limite de debit (apres la mesure), hors ligne chiffre (TL-16), achat (TL-33), Play Console pour l'attestation.

### TM-24 Compte : export ZIP avec les photos des points
- L'export du compte (GET /api/me/export) doit contenir les photos des points envoyees par la synchronisation (/opt/otakam/photos, 2 Go par compte) : donnees personnelles, portabilite RGPD.
- Pourquoi elles n'y sont pas : l'export est construit en memoire (byte[]), 2 Go de photos satureraient l'API (-Xmx2g). A refaire en flux (StreamingResponseBody), photos/<sha256>.jpg, attributs des points et lien des parcours.
- Estimation : 1 j. Apres fevrier 2027.
- Depend de : TM-20.
- 2026-12-14, fait : export ecrit en flux dans la reponse (serveur) et dans le fichier choisi (application), photos/<sha256>.jpg sans recompression, GeoJSON de l'application a cote du GPX de chaque parcours (cle "document" de routes.json). Un export rate efface le fichier entame.

## Estimations
A faire apres validation des quatre backlogs, avec les heures disponibles par semaine.
