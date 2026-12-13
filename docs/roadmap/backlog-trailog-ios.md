# Backlog Trailog iOS

Statut : brouillon, hors estimations, a valider par Luc.
Echeance globale du projet : fin fevrier 2027. L'echeance de ce backlog sera calculee par le Gantt, une fois les quatre backlogs finis.
Les dependances sont provisoires.

Decisions de Luc (2026-11-10) : Kotlin Multiplatform pour la logique (systeme), SwiftUI pour l'interface ; meme perimetre que la version Android ; application payante sur l'App Store (remplace le 08/12/2026 : gratuite au telechargement, abonnement dans l'app). Luc n'a ni Mac ni compte developpeur Apple.

Analyse du code Trailog (app/src/main/java/fr/lc4918/trailog) : environ 43 000 lignes hors interface, plus 30 500 lignes d'interface Compose (116 fichiers) a reecrire en SwiftUI. Une base KMP commune realiste couvre domain, elevation, poi, la plupart de geocode, routing (hors BRouter), le parsing de data et le protocole de watch, soit environ 8 000 a 10 000 lignes. Risques principaux : BRouter (jar Java, pas de JVM sur iOS), transport vers la montre Garmin (serveur local sur 127.0.0.1 impossible en arriere-plan sur iOS), suivi GPS en arriere-plan.

## Epic 1 : Prerequis

### TI-1 Se procurer un environnement macOS
- Xcode est necessaire pour compiler et publier. Options : Mac mini, Mac d'occasion, Mac en location a distance. Choix argumente (cout, delai, usage a long terme).
- Modele payant (maquette du 08/12/2026) : Mac mini M6 16/256 Go a 1 049 EUR retenu dans le calcul, etale sur 4 ans (262,25 EUR par an, soit 49 abonnes).
- Depend de : rien.

### TI-2 Compte Apple Developer
- Inscription, contrats pour les achats integres, informations fiscales et bancaires, statut de vendeur.
- Modele payant (maquette du 08/12/2026) : compte Apple environ 99 EUR par an (19 abonnes). L'app est gratuite au telechargement, le contrat sert a l'abonnement vendu dans l'app.
- Depend de : rien.

### TI-3 Integration continue iOS
- Compilation et tests iOS automatiques (runner macOS), sans lancer de publication.
- Depend de : TI-1, TI-4.

## Epic 2 : Logique partagee (Kotlin Multiplatform)

### TI-4 Passer le projet en modules KMP sans casser Android
- Creer un module partage (commonMain, androidMain, iosMain), brancher l'application Android dessus, tests Android verts a chaque etape.
- Depend de : rien (peut demarrer sans Mac pour la partie Android et commonMain).

### TI-5 Migrer domain, elevation, poi, geocode et net vers commonMain
- Kotlin pur : maths de trace, profil, statistiques, modeles, clients HTTP (a remplacer par Ktor).
- Depend de : TI-4.

### TI-6 Persistance partagee
- Base de donnees multiplateforme (Room 2.7 ou equivalent, a etudier), import GPX et couches (parsing portable).
- Depend de : TI-4. Attention : toute migration touche les utilisateurs Android existants (TL-7).

### TI-7 Routage partage hors BRouter
- GpxWriter, polylignes, profil d'altitude, client Valhalla (en ligne), appariement de trace.
- Depend de : TI-5.

### TI-8 Protocole montre partage
- Protocole, virages, trace, tuiles, routes de la montre.
- Depend de : TI-5. Rejoint le backlog Montre (MW-3).

## Epic 3 : BRouter sur iOS

### TI-9 Etude : moteur de routage hors ligne sur iOS
- BRouter est un jar Java : options a comparer (portage en Kotlin, compilation native, serveur, autre moteur, calcul en ligne seulement au debut).
- Resultat : decision ecrite avec cout, performances et conformite avec les regles de l'App Store.
- A faire tot (decision de Luc, 2026-11-10) pour reduire l'incertitude du Gantt. N'a pas besoin de Mac pour la partie recherche.
- Depend de : rien.

### TI-10 Realiser le moteur de routage iOS
- Story provisoire, a detailler apres TI-9.
- Depend de : TI-9.

## Epic 4 : Application iOS (SwiftUI)

### TI-11 Socle de l'application
- Navigation, theme, composants communs, identite graphique du projet global.
- Depend de : TI-4, TM-3.

### TI-12 Carte
- MapLibre Native iOS, couches, fonds de plan (dont le fond Trailmap), styles partages, surlignage des voies, trace au premier plan.
- Depend de : TI-11, TL-15.

### TI-13 Traces, dossiers, import et export
- Liste, dossiers, import et export GPX, profil et statistiques de la trace.
- Depend de : TI-6, TI-11.

### TI-14 Planificateur d'itineraire
- Etapes reordonnables par glisser-deposer, pastilles numerotees sur la carte et dans la liste (parite avec TL-2), reouverture du panneau en touchant le parcours (parite avec TL-3).
- Depend de : TI-7, TI-9, TI-12.

### TI-15 Reglages
- Reglages de l'Android, hors ceux sans equivalent iOS (mise a jour hors store, boutons de la carte propres a Android).
- Depend de : TI-11.

### TI-16 Recherche de lieux et POI
- Photon, index de lieux hors ligne, POI.
- Depend de : TI-5, TI-12.

### TI-17 Zones et telechargements hors ligne
- Telechargements en arriere-plan (URLSession), zones de routage, fonds de plan hors ligne.
- Depend de : TI-9, TL-16.

### TI-18 Suivi GPS en arriere-plan et alertes
- Core Location en arriere-plan, suivi de trace, alertes sonores, vibrations et notifications locales.
- Depend de : TI-12.

### TI-19 Envoi a la montre Garmin
- Transport via le SDK Connect IQ pour iOS, protocole partage.
- Depend de : TI-8, MW-3.

### TI-20 Achat et modele payant
- Abonnement annuel en achat integre : prix, restauration des achats, regles de l'App Store.
- Modele payant (maquette du 08/12/2026) : decision de Luc, iOS est gratuite au telechargement, avec le meme abonnement annuel qu'Android vendu dans l'app. Remplace l'application payante.
- Modele payant (maquette du 08/12/2026) : le droit est controle par le serveur (TM-22).
- Depend de : TI-2, TL-10, TM-22.

### TI-21 Langues
- Les 8 langues de l'application Android.
- Depend de : TI-11.

### TI-22 Tests
- Tests partages (commonTest) et tests iOS pour toute nouvelle logique.
- Depend de : TI-4. Continu.

## Epic 5 : Publication

### TI-23 TestFlight
- Beta interne puis externe.
- Depend de : TI-2, TI-12 a TI-21.

### TI-24 Fiche App Store et conformite
- Textes, captures, confidentialite (declarations et manifeste), revue Apple.
- Depend de : TL-10, TI-23.

### TI-25 Publication
- Depend de : TI-24.

## Estimations
A faire apres validation des quatre backlogs, avec les heures disponibles par semaine.
