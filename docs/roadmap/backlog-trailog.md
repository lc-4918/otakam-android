# Backlog Trailog

Statut : brouillon valide par Luc le 2026-11-10, hors estimations.
Echeance globale du projet : fin fevrier 2027. L'echeance de ce backlog sera calculee par le Gantt, une fois les quatre backlogs finis.
Les dependances sont provisoires. Les stories TM-x sont dans `backlog-trailmap.md`.
Rappel : l'idee d'un calcul d'itineraire graphique est abandonnee (decision de Luc, 2026-11-10). Toute nouvelle logique s'accompagne de tests.

## Epic 1 : Fonctionnalites et modifications pour la 1.0.0

### TL-1 Supprimer le bouton "Localisation GPS" de la carte
- Le bouton disparait de la carte, ainsi que son reglage (Reglages > Carte > Boutons et gestes > Position > Localisation GPS).
- Le suivi de position lui-meme reste intact.
- Aucune reference restante (`MapControls.kt`, `MapChrome.kt`, `RoutePlannerBand.kt` a verifier), libelles retires dans toutes les langues.
- Depend de : rien.

### TL-2 Numeros dans la liste des etapes du calcul d'itineraire
- Chaque etape de la liste porte le meme numero que sa pastille sur la carte, et la numerotation suit le reordonnancement des etapes.
- Actif par defaut ; desactivable dans Reglages > Trajet > parametres avances.
- Criteres : test du reglage, libelles dans les 8 langues.
- Depend de : rien.

### TL-3 Rouvrir le panneau de calcul en touchant le parcours
- Quand un itineraire est en cours de calcul, un appui sur son trace rouvre le panneau du calcul d'itineraire.
- Critere : test sur le routage des appuis (`MapTapRouting`).
- Depend de : rien.

### TL-4 Appliquer le design et l'identite du projet global
- Depend de : TM-3, TL-10.

### TL-24 Enregistrer la trace parcourue
- Un seul bouton a deux etats sur la carte : il enregistre, ou non.
- Depuis la v0.37.0 : l'appui ouvre une bulle, "Pause / Terminer" en enregistrement, "Reprendre / Terminer" en pause. La pause ne range plus rien.
- "Terminer" ouvre une boite : nom propose `Depart-Arrivee_AAAAMMJJ` (communes du geocodeur ou de l'index hors ligne), et en Details la discipline (gardee sur la couche), le lissage des altitudes sur le modele numerique de terrain, le dossier ("Mes parcours" par defaut, cree au premier enregistrement).
- Reprise : interrupteur Systeme > Enregistrement, meme segment par defaut, sinon nouveau segment (migration 80 -> 81).
- Survit a l'ecran eteint, a l'application balayee et a la mort du processus.
- Fait en v0.35.0 (3ad32c1), v0.35.1 (81a6fc9), refait en v0.37.0 (9b10774). A verifier sur appareil.
- Depend de : rien. (Numero TL-23 reserve a la micro-entreprise et au D-U-N-S.)

### TL-25 Reorganiser les reglages
- Trois onglets : Carte, Parcours (mode expert seulement), Systeme ; l'onglet Tuiles est supprime.
- Onglet Carte : cartes en ligne et hors ligne en tete, en accordeon a en-tete collant ; un bouton de la carte par carte, ses reglages en accordeon (en retrait) ; repere GPS en une ligne ; en mode expert, rubriques GPS, Trace, Points d'interet, Profil altimetrique, gestionnaire de couches en bas.
- Retires : fond par defaut, "Afficher la derniere position mesuree" ; notification du suivi sur un seul canal.
- Fait en v0.36.0 (472d1b7), v0.38.0 (7a00a02), v0.38.1 (4f5fc03). A verifier sur appareil.
- Depend de : rien.

### TL-26 Refondre le menu Reglages
- Un seul niveau de titre ; lignes a interrupteur et chevron (calcul d'itineraire, alerte d'eloignement, points d'interet, tableau de bord en mode expert).
- Carte : Affichage des boutons ; Presentation (gestionnaire de couches, Traces) ; alerte d'eloignement en carte a part avec son interrupteur ; bulle par fond de plan (miniature, description, Editer / Supprimer / Activer), composites et cartes telechargees compris.
- Systeme : Affichage en une carte, selects, accordeons, Enregistrement en mode expert, Mises a jour en select ; titre du menu lateral supprime. Parcours : mode expert du compte administrateur, Preferences du calcul en accordeon.
- Fait en v0.39.0 (57e9f70), avec f9ba389 (test d'export vers la montre stabilise). A verifier sur appareil.
- Depend de : TL-25.

## Epic 2 : Fiabilite avant la 1.0.0

### TL-5 Mise a jour fiable
- Verifier la relance apres blocage de Play Protect (jamais vue en situation reelle) et l'etat "installation en cours".
- Story temporaire : elle n'a plus d'objet une fois TL-20 faite, puisque la mise a jour passera par le Play Store.
- Depend de : rien.

### TL-6 Verifications sur appareil
- Surlignage des voies et trace au premier plan (v0.30.1, v0.30.2), popup de telechargement refaite, notification "mise a jour telechargee", export de dossier.
- Jamais sur le telephone sans accord de Luc.
- Fait en v0.32.1 : l'etat d'ouverture des dossiers de la bibliotheque survit au relancement (carte TL-21).
- Depend de : rien.

### TL-7 Migrations de base et de seeds
- Des utilisateurs existent : tout changement de schema ou de seed est une migration testee sur une base existante.
- Depend de : rien (a refaire a chaque changement de schema).

### TL-8 Index de lieux hors ligne
- Etendre l'index (aujourd'hui extrait France seulement) a l'Europe, regenerer, republier (release `geocode-index`), retelecharger sur les appareils.
- Genere le 14/11/2026 (extrait Geofabrik du 12/11) : 102 carres, 478 Mo compresses (`tools/geocode-index/build_europe.sh`). Publie le 14/11/2026 dans la release `geocode-index`. Zones retelechargees et verifiees sur le telephone le 14/11/2026. Fait.
- Depend de : rien.

### TL-9 Cles d'API
- Les cles perso sont en dur dans `Providers.kt` (decision assumee, depot public compris). Story a revoir si la diffusion large change la donne.
- Modele payant (maquette du 08/12/2026) : avant de vendre, verifier les conditions d'usage des fonds Scan 25, Google et Mapbox, servis avec des cles personnelles. Verifier aussi que les serveurs publics Photon, Valhalla et Overpass acceptent des milliers d'utilisateurs.
- Depend de : TL-13.

## Epic 3 : Nouveau nom et publication

### TL-10 Choisir le nouveau nom de Trailog
- Bloque : TM-4 (domaine), TM-3 (design), TL-11, nom de l'application Trailog Montre.
- Fait le 13/11/2026 : **Tunturo** (cf. `marque.md`). Avant tout depot, verifier le risque de confusion avec la marque TUNTURI.

### TL-11 Appliquer le nouveau nom, dont l'identifiant du paquet
- Application, textes, depot, et identifiant du paquet (`fr.lc4918.trailog` change).
- Consequence : les utilisateurs actuels ne recevront plus les mises a jour dans l'ancien paquet. Voir TL-18.
- Fait le 14/11/2026 (commit 04cb7fa, sans release) : nom affiche Tunturo, paquet `com.tunturo.app`, code source renomme, depot GitHub renomme `lc-4918/tunturo` (l'ancienne adresse redirige). Les sauvegardes de Trailog se restaurent dans Tunturo (chemin pour TL-18). Pas de release avant TL-18. Restent hors TL-11 : l'image du README apres TM-3, le nom de l'app de la montre.
- Depend de : TL-10.

### TL-18 Migrer les utilisateurs existants vers le nouveau paquet
- **Abandonnee le 14/11/2026** (decision de Luc) : pas de migration des utilisateurs de l'ancien paquet Trailog vers Tunturo. Le code ecrit ce jour-la a ete retire sans commit.
- Les traces et reglages de l'ancien paquet ne passent pas seuls au nouveau. Il faut un export/import (ou une autre voie) et une mise a jour de l'ancien paquet qui renvoie vers le nouveau.
- Critere : un utilisateur de l'ancien paquet retrouve ses traces, dossiers et reglages dans le nouveau.
- Depend de : TL-11.

### TL-12 Preparer la fiche Play Store
- Textes, captures, politique de confidentialite, classification du contenu.
- Controle du `targetSdk` : verifier aupres de Google le niveau d'API cible minimal exige aujourd'hui pour publier une application (le projet est a `targetSdk = 35`, `compileSdk = 35`, AGP 8.7.3, Gradle 8.11.1, Kotlin 2.1.0). Si la valeur exigee est plus elevee, monter `targetSdk` (et AGP si necessaire), verifier que l'application se compile et passe ses tests, et traiter les changements de comportement de la nouvelle API. A faire avant de preparer le test ferme (TL-13).
- Critere : le `targetSdk` du projet est au moins egal a l'exigence de Google a la date de la publication, et l'application compile et passe ses tests.
- Controle du `targetSdk` fait le 14/11/2026 : Google exige l'API 36 (Android 16) pour les nouvelles apps et les mises a jour depuis le 31/08/2026. Projet monte a `compileSdk = 36`, `targetSdk = 36`, AGP 8.9.3 (Gradle 8.11.1 inchange) ; build debug et release OK, 1834 tests verts ; aucun code touche par les changements d'Android 16 (pas de onBackPressed, pas d'orientation verrouillee, bord a bord deja actif). Reste du TL-12 (fiche, captures, confidentialite) a faire.
- Depend de : TL-10, TL-4.

### TL-19 Creer le compte developpeur Google Play
- Luc n'en a pas encore. Inscription, verification d'identite, informations de vendeur ; delais et exigences de test avant production a verifier aupres de Google.
- Relever des l'ouverture du compte, dans la documentation Google Play Console, le `targetSdk` minimal exige aujourd'hui, la duree et les conditions du test ferme (nombre de testeurs, jours) et le delai de validation du compte. Noter les valeurs dans `docs/roadmap/` : elles remplacent les hypotheses de 7 jours (validation) et de 14 jours (test ferme) du Gantt, et alimentent le controle du `targetSdk` de TL-12.
- Critere : les trois valeurs sont relevees avec leur source, et le Gantt est mis a jour si elles different des hypotheses.
- Modele payant (maquette du 08/12/2026) : inscription Google Play 25 dollars, une seule fois. Compte marchand necessaire pour vendre l'abonnement (TL-33).
- Depend de : rien.

### TL-13 Publier sur le Play Store
- Bete fermee d'abord, puis production.
- Depend de : TL-11, TL-12, TL-19.

### TL-20 Supprimer la mise a jour hors store
- Decision de Luc (2026-11-10) : plus de mise a jour hors store des que la publication sur le Play Store est validee.
- Retirer `UpdateManager`, `UpdateInstaller`, la notification "mise a jour telechargee", la permission `REQUEST_INSTALL_PACKAGES` et le reglage associe, ainsi que les textes dans toutes les langues.
- Garder l'hebergement de la release `geocode-index` (index de lieux), qui n'a rien a voir avec la mise a jour de l'application, jusqu'a son demenagement sur le VPS (TL-22). Verifier qu'aucun code ne lit `releases/latest/download/latest-release.json`.
- Les utilisateurs de l'ancien paquet : voir TL-18.
- Depend de : TL-13 (publication validee).

### TL-14 Publier la 1.0.0
- Uniquement avec l'accord explicite de Luc.
- Depend de : TL-1 a TL-8, TL-13, TL-20 (TL-18 abandonnee le 14/11/2026).

## Epic 4 : Fond de plan Trailmap

### TL-15 Fournisseur `VECTOR` Trailmap
- Ajout dans `Providers.kt` (cote Trailog de TM-9), option `--no-relief`.
- Modele payant (maquette du 08/12/2026) : le fond Tunturo et ses courbes de niveau dans l'app sont compris dans l'abonnement (TL-33).
- Decision de Luc (08/12/2026) : le fond Tunturo dans l'app est reserve aux abonnes des le depart. Il peut etre developpe et teste avant, mais n'est pas ouvert aux utilisateurs avant TL-33.
- Depend de : TM-9, TM-11a.

### TL-16 Fond hors ligne avec MapLibre Native
- Cote Trailog de TM-14.
- Decision de Luc (08/12/2026) : passe apres fevrier, le fond etant reserve aux abonnes. A faire avant TL-33, et avant TI-17 (16/08/2027). 8 h liberees en fevrier avec TM-14.
- Modele payant (maquette du 08/12/2026) : la version hors ligne du fond Tunturo et des courbes est comprise dans l'abonnement (TL-33).
- Depend de : TM-8.
- 2026-12-14, code (serveur non deploye) : zones chiffrees sur le telephone. Decisions de Luc : fond en ligne sur des adresses {z}/{x}/{y} (/fond/xyz/, Caddy pmtiles_proxy), zone de 2 Go au plus avec le poids exact donne par le serveur avant le telechargement, niveaux jusqu'a 14 et agrandis au-dela, a la fin du droit les zones restent verrouillees sur le telephone ("Reserve aux abonnes"), effacables, avec la place occupee. Tuiles chiffrees en AES-GCM, cle de zone derivee par le serveur et gardee par le Keystore Android jusqu'a la fin du droit. A verifier sur appareil apres le deploiement du serveur.

### TL-17 Envoi du fond Trailmap a la montre
- Cote Trailog de TM-7 et TM-9 ; story aussi dans le backlog Trailog Montre.
- Modele payant (maquette du 08/12/2026) : l'envoi du fond Tunturo a la montre est inclus dans l'achat de l'app montre, sans abonnement.
- Depend de : TM-6, TM-8.

### TL-22 Lire l'index de lieux hors ligne sur le VPS
- Cote Trailog de TM-16 : `DEFAULT_GEOCODE_URL` (`BrouterSegments.kt`) pointe sur le VPS au lieu de la release GitHub `geocode-index`.
- Les versions deja installees lisent l'adresse GitHub, ecrite en dur : la release reste publiee et a jour tant qu'elles circulent, au moins jusqu'a la migration des utilisateurs vers le nouveau paquet (TL-18). Une regeneration de l'index se publie donc aux deux endroits pendant cette periode.
- Verifier sur appareil un telechargement de zone, une reprise apres coupure et la detection d'un carre regenere.
- Depend de : TM-16, TL-8.

## Epic 5 : Compte Tunturo (apres fevrier 2027)
Source : cahier des charges de Luc et proposition validee le 18/11/2026 (https://claude.ai/artifact/BFpPN7RGvUr6m7zeKKgTFQ). Apres fevrier 2027, a planifier.

### TL-27 Compte : fin du dossier "Mes parcours", enregistrements a la racine
- Defaut RecordingFolder.Root ; migration du contenu de "Mes parcours" a la racine sans perte, dossier et preference retires.
- Depend de : rien.

### TL-28 Compte : base locale prete pour la synchronisation
- Migration Room : uuid, updatedAt, deletedAt, syncState sur folders et layers ; tombstones ; bundled hors synchro.
- Depend de : TL-27.

### TL-29 Compte : ecrans de connexion et onglet Profil
- Client HTTP, jeton chiffre (Keystore + DataStore), bouton buste, popup connexion / inscription, App Links, onglet Profil ; admin = onglet Parcours, jamais avec Profil.
- Depend de : TM-18.

### TL-30 Compte : synchronisation cote mobile
- WorkManager, premiere connexion (union), deconnexion (garder ou effacer), 401 apres suppression ailleurs.
- Modele payant (maquette du 08/12/2026) : la synchronisation est comprise dans l'abonnement (TL-33). Sans abonnement, l'app reste entierement utilisable en local.
- Depend de : TM-20, TL-28, TL-29.

### TL-31 Compte : connexion Google dans l'app
- Credential Manager, bouton "Se connecter avec Google".
- Depend de : TM-21, TL-29.

### TL-32 Compte : livrer le compte aux utilisateurs
- Serveur sur le VPS avec ses prerequis, politique de confidentialite, fiche Securite des donnees Google Play, essais sur appareil.
- Decision de Luc (08/12/2026) : la synchronisation est reservee aux abonnes des le depart. Elle n'est pas ouverte aux utilisateurs avant TL-33.
- Depend de : TL-30, TM-6, TM-13.

### TL-33 Abonnement dans l'app
- Decision de Luc : Android gratuite pour l'essentiel, aucune fonctionnalite payante sur le site.
- Formules (14/12/2026, cf. docs/roadmap/modele-payant.md) : abonnement a l'annee (9,99 EUR) ou au mois. Option Scan 25 hors ligne a part, sans essai.
- Compris dans l'abonnement : synchronisation du compte entre l'app et le site (sans essai), fond de plan Otakam, courbes de niveau, leur version hors ligne. Sauvegarde en ligne plus tard.
- Essai du fond : 7 jours une fois par appareil, lance par la personne. Avant, une page d'apercu du fond Otakam (captures et bouton "Essayer 7 jours"). Apres, sans abonnement, retour aux fonds libres.
- Restent gratuits : import, suivi, alerte, enregistrement, calcul d'itineraire, fonds libres, Scan 25 en ligne sans cache, index de lieux et de photos.
- Ecran d'abonnement (Google Play Billing), restauration de l'achat, etat de l'abonnement, textes dans les 8 langues, tests.
- Hypotheses de calcul, a valider : mensuel a 1,49 EUR, option Scan 25 a 14,99 EUR, 3,2 % des utilisateurs abonnes (40 % lancent l'essai, 8 % des essais convertis). En moyenne 5,12 EUR nets par abonne et par an. Equilibre a 140 abonnes, 1 000 EUR de benefice par an a 335.
- Avant de vendre : statut d'entreprise (TL-23, numero reserve), cotisations et CFE a confirmer par un comptable, licence du Scan 25 hors ligne (7,20 EUR TTC par utilisateur et par an selon le bareme IGN de 2021, a confirmer pour 2026).
- Maquette : https://claude.ai/artifact/Y5VvkeDBepbv7ytaiDSz3V
- Depend de : TL-13, TL-19, TM-22.

## A trancher
- Debut janvier 2027 : "Actualiser" du calcul d'itineraire, retire du menu le 08/12/2026, code garde (`RefreshMenuShown` dans `RoutePlannerBand.kt`). Le restaurer si les testeurs le redemandent, sinon supprimer son code.

## Estimations
A faire apres validation des quatre backlogs, avec les heures disponibles par semaine.
