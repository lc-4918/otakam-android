# Roadmap Trailog, Trailmap, Trailog Montre et Trailog iOS

Statut : premiere version, calculee a partir des estimations de `estimations.md` et des dependances de `dependances.md`. A valider par Luc.
Elle se met a jour quand les estimations ou les dependances changent. Les ids (TM-x, TL-x, MW-x, TI-x) renvoient aux backlogs.

## 1. Hypotheses du calendrier
- Un seul intervenant : Luc, 10 h par semaine (2 h par jour ouvre), avec Claude qui ecrit le code. Les taches s'enchainent donc l'une apres l'autre, sauf les attentes calendaires.
- Depart le 11 novembre 2026, aucun conge ni jour ferie pris en compte (Noel et fin d'annee compris).
- Echeance : fin fevrier 2027 (perimetre : Trailog 1.0.0 sur le Play Store et Trailmap en ligne). La Montre et iOS viennent apres.
- Attentes calendaires, **hypotheses a verifier** : validation du compte Google Play 7 jours ; test ferme avant production sur le Play Store 14 jours.
- Les durees sont les estimations de `estimations.md` (ordres de grandeur). Le Gantt montre l'ordre et les delais, pas une promesse.
- Ordre de priorite retenu : (1) la chaine du Play Store, la plus longue (nom, design, nouveau paquet, fiche, test ferme) ; (2) le style libre, le VPS et le fond de plan ; (3) le reste.
- L'etude BRouter sur iOS (TI-9) est faite tot, comme demande, en janvier ; elle consomme 8 h de la marge de fevrier.

## 2. Resume
| Jalon | Date prevue |
|---|---|
| Nom de Trailog choisi (TL-10) | 13/11/2026 |
| Design commun pret (TM-3) | 27/11/2026 |
| Debut du test ferme Play Store (TL-13w) | 08/12/2026 |
| Publication sur le Play Store (TL-13) | 28/12/2026 |
| Trailmap sur le VPS (TM-6) | 01/01/2027 |
| Fond de plan disponible pour Trailog (TM-9) | 14/01/2027 |
| Trailog 1.0.0 (TL-14) | 17/02/2027 |
| Fin du perimetre de fevrier (hors TM-7) | 18/02/2027 |
| TM-7 (se passer d'OpenFreeMap), optionnelle | 01/03/2027 |
| Montre publiee (MW-14) | 12/05/2027 |
| iOS publie (TI-25) | 05/10/2027 |
| Index de lieux servi par le VPS (TL-22) | 08/10/2027 |

Lecture : le perimetre de fevrier tient, avec environ 6 jours ouvres de marge avant le 28 fevrier (TM-14 et TL-16 passees apres fevrier le 08/12/2026), a condition que les attentes hypothetiques (7 et 14 jours) et les estimations se verifient. TM-7, la moins prioritaire, deborde au 1er mars ; elle peut etre repoussee sans bloquer Trailog 1.0.0. La Montre est prevue en mai, iOS en octobre 2027.

## 3. Roadmap ecrite
**Phase 1 : nom, comptes, identite (novembre a debut decembre 2026)**
- Choisir le nom de Trailog (TL-10), ouvrir le compte Google Play (TL-19), reserver le domaine (TM-4), definir le design commun (TM-3), appliquer le nouveau nom et le nouveau paquet (TL-11), appliquer le design a Trailog (TL-4).
- C'est le chemin critique : tout le reste en depend (domaine, Play Store, design, fiches).

**Phase 2 : Play Store, style libre, VPS (decembre 2026 a debut janvier 2027)**
- Fiche Play Store (TL-12), test ferme (TL-13w, 14 jours d'attente pendant lesquels le travail continue), publication (TL-13).
- Petites fonctionnalites : TL-1, TL-2, TL-3.
- Enregistrement de la trace parcourue (TL-24, **fait le 17/11/2026**, hors plan, a la demande de Luc ; refait le 18/11/2026 en v0.37.0 : bulle Pause / Terminer, Reprendre / Terminer en pause, boite de fin avec nom Depart-Arrivee_AAAAMMJJ, discipline, lissage et dossier ; reprise dans le meme segment par defaut ; a verifier sur appareil). Le numero TL-23 reste reserve a la micro-entreprise et au D-U-N-S.
- Reorganisation des reglages (TL-25, **fait le 18/11/2026**, hors plan : onglets Carte, Parcours en mode expert, Systeme ; Tuiles supprime, cartes en ligne et hors ligne dans l'onglet Carte ; reglages en accordeon ; v0.36.0, v0.38.0, v0.38.1 ; a verifier sur appareil).
- Refonte du menu Reglages (TL-26, **fait le 18/11/2026**, hors plan : un seul niveau de titre, lignes a interrupteur et chevron, alerte d'eloignement en carte a part, bulle par fond de plan, onglet Systeme regroupe ; v0.39.0 ; a verifier sur appareil).
- Style libre qui remplace Mapbox (TM-11a), VPS (TM-5), Trailmap sur le VPS (TM-6).

**Phase 3 : fond de plan et finitions (janvier 2027)**
- Fond de plan termine (TM-8), disponible pour Trailog (TM-9, TL-15), etude BRouter iOS (TI-9).
- Planificateur : TM-1a, TM-2, TM-1b ; style aux couleurs de l'identite (TM-11b).
- Verifications sur appareil (TL-6) et migrations (TL-7).

**Phase 4 : migration, 1.0.0, finitions (fevrier 2027)**
- Migration des utilisateurs vers le nouveau paquet (TL-18, abandonnee le 14/11/2026), fin de la mise a jour hors store (TL-20), Trailog 1.0.0 (TL-14, avec l'accord explicite de Luc).
- Mentions legales (TM-13), menage (TM-12), index de lieux Europe (TL-8), cles (TL-9), documentation API (TM-10), TM-7 en dernier. Le hors ligne (TM-14, TL-16) passe apres fevrier.

**Phase 5 : Trailog Montre (mars a mai 2027)**
- Nom, enregistrement avec pause, plusieurs traces, reception de traces, menu, liste, statistiques, modele payant, design, fond Trailmap, qualite, Store, beta puis publication. Export GPX pour Suunto et Polar (MW-15 a MW-17).

**Phase 6 : Trailog iOS (mai a octobre 2027)**
- Macs et compte Apple, modules KMP, logique partagee, routage iOS, interface SwiftUI, TestFlight, App Store.
- Ce planning suppose que l'etude TI-9 ne revele pas de blocage majeur sur BRouter.

**Phase 7 : index de lieux sur le VPS (octobre 2027)**
- Heberger l'index de lieux hors ligne sur le VPS (TM-16), puis le lire depuis Trailog (TL-22) ; la release GitHub `geocode-index` reste publiee tant que des versions qui la lisent circulent.
- Apres fevrier (decision de Luc, 2026-11-13) : la release GitHub suffit a la 1.0.0. Placees en dernier (proposition, a valider) : plus tot, elles decaleraient la Montre et iOS d'environ deux jours.

**Phase 9 : abonnement dans l'app (apres fevrier 2027, a planifier)**
- Fond de plan hors ligne (TM-14, TL-16), controle du droit et acces au fond de plan cote serveur (TM-22), abonnement annuel dans l'app Android (TL-33), puis iOS (TI-20). Aucune fonctionnalite payante sur le site. Chiffres : `modele-payant.md`.

## 4. Schema des dependances
Version detaillee dans `dependances.md`. Resume des chaines principales :

```mermaid
flowchart LR
  TL10[TL-10 nom] --> TM4[TM-4 domaine]
  TL10 --> TM3[TM-3 design]
  TM4 --> TM3
  TM3 --> TL4[TL-4 design Trailog]
  TL10 --> TL11[TL-11 nouveau paquet]
  TL4 --> TL12[TL-12 fiche Play Store]
  TL19[TL-19 compte Google] --> TL13w[test ferme]
  TL11 --> TL13w
  TL12 --> TL13w
  TL13w --> TL13[TL-13 Play Store]
  TL13 --> TL20[TL-20 fin MAJ hors store]
  TL11 --> TL18[TL-18 migration]
  TL18 --> TL14[TL-14 1.0.0]
  TL20 --> TL14
  TM11a[TM-11a style libre] --> TM8[TM-8 fond]
  TM4 --> TM5[TM-5 VPS] --> TM6[TM-6 Trailmap en ligne]
  TM6 --> TM9[TM-9 fond disponible]
  TM8 --> TM9
  TM9 --> TL15[TL-15 fournisseur VECTOR]
  TM3 --> TM11b[TM-11b style identite]
  TM11a --> TM11b
  TL15 --> TI12[TI-12 carte iOS]
  TM8 --> MW12[MW-12 fond montre]
  MW3[MW-3 reception montre] --> TI19[TI-19 envoi iOS]
```

## 5. Gantt : perimetre de fevrier
Le perimetre de fevrier (Trailog et Trailmap), avec l'etude BRouter iOS anticipee. Les taches en rouge forment le chemin critique ; en bleu, les attentes calendaires hypothetiques.

```mermaid
gantt
  title Perimetre de fevrier 2027
  dateFormat YYYY-MM-DD
  axisFormat %d/%m
  todayMarker off
  section Trailog
  TL-10 Choisir le nom :crit, tl10, 2026-11-11, 2026-11-13
  TL-19 Compte Google Play :tl19, 2026-11-16, 2026-11-17
  TL-19w Validation compte Google (hypothese 7 j) :active, tl19w, 2026-11-18, 2026-11-25
  TL-4 Design et identite :crit, tl4, 2026-11-30, 2026-12-02
  TL-11 Nouveau nom et paquet :tl11, 2026-11-19, 2026-11-23
  TL-12 Fiche Play Store :crit, tl12, 2026-12-03, 2026-12-07
  TL-13w Test ferme Play Store (hypothese 14 j) :crit, tl13w, 2026-12-08, 2026-12-22
  TL-13 Publication Play Store :crit, tl13, 2026-12-24, 2026-12-28
  TL-1 Supprimer bouton GPS :tl1, 2026-12-02, 2026-12-02
  TL-2 Numeros des etapes :tl2, 2026-12-08, 2026-12-08
  TL-3 Rouvrir le panneau :tl3, 2026-12-09, 2026-12-09
  TL-15 Fournisseur VECTOR :tl15, 2027-01-15, 2027-01-18
  TL-6 Verifications sur appareil :tl6, 2027-01-27, 2027-02-01
  TL-7 Migrations :tl7, 2027-02-01, 2027-02-02
  TL-18 Migration des utilisateurs :crit, tl18, 2027-02-03, 2027-02-08
  TL-20 Fin MAJ hors store :crit, tl20, 2027-02-09, 2027-02-09
  TL-14 Publication 1.0.0 :crit, tl14, 2027-02-17, 2027-02-17
  TL-8 Index de lieux Europe :tl8, 2027-02-12, 2027-02-16
  TL-9 Cles d API :tl9, 2027-02-16, 2027-02-16
  section Trailmap
  TM-4 Nom de domaine :crit, tm4, 2026-11-18, 2026-11-19
  TM-3 Design commun :crit, tm3, 2026-11-24, 2026-11-27
  TM-11a Style libre (remplace Mapbox) :tm11a, 2026-12-10, 2026-12-22
  TM-5 Achat et config du VPS :tm5, 2026-12-22, 2026-12-23
  TM-6 Trailmap sur le VPS :tm6, 2026-12-28, 2027-01-01
  TM-8 Terminer le fond de plan :tm8, 2027-01-01, 2027-01-07
  TM-9 Fond disponible pour Trailog :tm9, 2027-01-13, 2027-01-14
  TM-1a Panneau planificateur :tm1a, 2027-01-18, 2027-01-19
  TM-2 Apercu pointille :tm2, 2027-01-20, 2027-01-20
  TM-1b Identite du panneau :tm1b, 2027-01-20, 2027-01-21
  TM-11b Style aux couleurs de l identite :tm11b, 2027-01-21, 2027-01-27
  TM-13 Mentions legales, RGPD :tm13, 2027-02-09, 2027-02-11
  TM-12 Menage du depot :tm12, 2027-02-11, 2027-02-11
  TM-10 Documentation API :tm10, 2027-02-18, 2027-02-18
  TM-7 Se passer d OpenFreeMap :tm7, 2027-02-25, 2027-03-01
  section iOS etude anticipee
  TI-9 Etude BRouter sur iOS :ti9, 2027-01-07, 2027-01-13
  section Echeance
  Fin fevrier 2027 :milestone, ech, 2027-02-28, 1d
```

## 6. Gantt : apres fevrier
La Montre puis iOS, taches enchainees a 10 h par semaine. Sans date : TM-14 (3 h) et TL-16 (5 h), a faire avant TL-33 et TI-17.

```mermaid
gantt
  title Apres fevrier 2027
  dateFormat YYYY-MM-DD
  axisFormat %d/%m
  todayMarker off
  section Montre
  MW-9 Nom de l app Montre :mw9, 2027-03-01, 2027-03-02
  MW-1 Enregistrement GPS, pause :mw1, 2027-03-02, 2027-03-08
  MW-2 Trace parcourue = enregistree :mw2, 2027-03-11, 2027-03-12
  MW-5 Plusieurs traces :mw5, 2027-03-08, 2027-03-10
  MW-3 Reception de traces :mw3, 2027-03-12, 2027-03-18
  MW-4 Menu :mw4, 2027-03-30, 2027-04-01
  MW-6 Liste des traces :mw6, 2027-03-18, 2027-03-22
  MW-7 Statistiques :mw7, 2027-04-07, 2027-04-08
  MW-18 Modele payant, compte :mw18, 2027-03-22, 2027-03-26
  MW-8 Design :mw8, 2027-03-26, 2027-03-29
  MW-12 Fond Trailmap pour la montre :mw12, 2027-04-01, 2027-04-07
  TL-17 Envoi du fond a la montre :tl17, 2027-04-09, 2027-04-12
  MW-15 Verifier imports Suunto, Polar :mw15, 2027-04-13, 2027-04-16
  MW-16 Export GPX :mw16, 2027-04-19, 2027-04-20
  MW-17 Documentation Suunto, Polar :mw17, 2027-04-26, 2027-04-27
  MW-10 Qualite avant publication :mw10, 2027-04-20, 2027-04-26
  MW-11 Licences, attribution :mw11, 2027-04-28, 2027-04-29
  MW-13 Preparer le Connect IQ Store :mw13, 2027-04-29, 2027-05-04
  MW-14 Beta privee puis publication :mw14, 2027-05-07, 2027-05-12
  section iOS
  TI-1 Environnement macOS :ti1, 2027-05-04, 2027-05-07
  TI-2 Compte Apple Developer :ti2, 2027-05-12, 2027-05-17
  TI-4 Modules KMP :ti4, 2027-05-17, 2027-05-25
  TI-3 Integration continue iOS :ti3, 2027-06-08, 2027-06-10
  TI-5 Logique partagee (domain...) :ti5, 2027-06-10, 2027-06-16
  TI-6 Persistance partagee :ti6, 2027-06-17, 2027-06-23
  TI-7 Routage partage :ti7, 2027-06-23, 2027-06-28
  TI-8 Protocole montre partage :ti8, 2027-06-28, 2027-06-30
  TI-10 Moteur de routage iOS (provisoire) :ti10, 2027-05-25, 2027-06-08
  TI-11 Socle SwiftUI :ti11, 2027-07-01, 2027-07-06
  TI-12 Carte :ti12, 2027-07-07, 2027-07-15
  TI-13 Traces, dossiers, import/export :ti13, 2027-07-16, 2027-07-26
  TI-14 Planificateur :ti14, 2027-07-27, 2027-08-04
  TI-15 Reglages :ti15, 2027-08-05, 2027-08-10
  TI-16 Recherche de lieux, POI :ti16, 2027-08-10, 2027-08-16
  TI-17 Zones et hors ligne :ti17, 2027-08-16, 2027-08-23
  TI-18 GPS arriere-plan et alertes :ti18, 2027-08-23, 2027-08-30
  TI-19 Envoi a la montre Garmin :ti19, 2027-08-30, 2027-09-06
  TI-20 Achat et modele payant :ti20, 2027-09-06, 2027-09-10
  TI-21 Langues :ti21, 2027-09-10, 2027-09-14
  TI-22 Tests :ti22, 2027-09-14, 2027-09-21
  TI-23 TestFlight :ti23, 2027-09-21, 2027-09-24
  TI-24 Fiche App Store et conformite :ti24, 2027-09-27, 2027-10-01
  TI-25 Publication iOS :ti25, 2027-10-04, 2027-10-05
  section Index de lieux sur le VPS
  TM-16 Index de lieux sur le VPS :tm16, 2027-10-06, 2027-10-07
  TL-22 Lecture de l index sur le VPS :tl22, 2027-10-08, 2027-10-08
```

## 7. Chemin critique et marges
- **Chemin critique de fevrier :** TL-10 -> TM-4 -> TM-3 -> TL-4 -> TL-12 -> test ferme (14 j) -> TL-13 -> TL-20 -> TL-14 (TL-18 abandonnee le 14/11/2026). Tout retard sur l'une de ces taches decale la 1.0.0 d'autant. Le test ferme est une attente : pendant ce temps, le travail Trailmap continue.
- **Marge :** environ 6 jours ouvres avant le 28 fevrier, hors TM-7 (TM-14 et TL-16 passees apres fevrier). Elle disparait si un risque se realise (voir ci-dessous).
- **Ordre de coupe si ca derape :** TM-7, TM-10, TL-8, TL-9 (voir `estimations.md`). TM-13 doit rester avant l'ouverture publique du site.
- Hypothese a lever tot : si Google n'impose pas de test ferme, ou si sa duree differe, la date du Play Store et de la 1.0.0 change directement.

## 8. Risques et decisions ouvertes
- **Nom (TL-10)** : bloque presque tout, a trancher en premier. Verifier .com, .fr, marque, stores avant de le figer.
- **Style libre (TM-11a)** : 17 h estimees ; un redessin complet peut deriver.
- **Migration des utilisateurs (TL-18)** : abandonnee le 14/11/2026, risque leve.
- **Fond de plan Europe (TM-8)** : jamais mesure a cette echelle ; calcul long (machine en marche plusieurs jours).
- **BRouter sur iOS (TI-9)** : le planning iOS suppose que l'etude est favorable ; sinon, iOS peut glisser ou changer de perimetre.
- **Comptes** (Google, Apple, vendeur Garmin) : delais de validation incertains.
- **Estimations** : ordres de grandeur, a recalibrer apres les premieres taches terminees (un point toutes les 2 semaines est propose).
- **TM-11b** : si la 1.0.0 sort avant, le fond sera en palette neutre, pas aux couleurs de l'identite.
- **Modele payant (TM-22, TL-33, MW-18, TI-20)** : taille du fond de plan a mesurer avant l'achat du VPS, licence du Scan 25, conditions Google et Mapbox, serveurs publics avec beaucoup d'utilisateurs, controle de l'abonnement cote serveur.
- Hypothese de calendrier : pas de conge. Chaque semaine d'absence decale tout.

## 9. Suite
1. Luc valide ou corrige cette roadmap (priorites, dates, hypotheses).
2. Creation des tableaux Trello : un par backlog plus "Roadmap globale", une carte par story, dates de debut et d'echeance, etiquettes, liens de dependance (voir `dependances.md`). Il faut `TRELLO_KEY` et `TRELLO_TOKEN` dans l'environnement.
3. Gantt interactif dans Trello via un Power-Up, a activer par Luc.
4. Premier point de recalibrage apres deux semaines de travail.
