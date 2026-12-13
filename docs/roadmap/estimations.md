# Estimations

Statut : premiere estimation de Claude, a corriger par Luc.
Unite : heures du temps de Luc (relecture, decisions, essais sur appareil, comptes), le code etant ecrit avec Claude. Capacite : 10 h par semaine, soit environ 164 h du 10 novembre 2026 a fin fevrier 2027 (16 semaines).
Les stories de calcul long (TM-8, TL-8) ont peu d'heures de Luc mais une duree calendaire (machine en marche, plusieurs jours) a placer dans le Gantt.
Les delais de comptes (Google, Apple, vendeur Garmin) et de validations sont des durees d'attente, pas des heures.

## Trailmap : 79,5 h
| Story | h | Story | h |
|---|---|---|---|
| TM-1a panneau planificateur | 3 | TM-8 fond de plan (+ calcul) | 8 |
| TM-1b identite graphique panneau | 1,5 | TM-9 fond disponible pour Trailog | 3 |
| TM-2 apercu pointille | 1,5 | TM-10 documentation API | 2 |
| TM-3 design commun | 8 | TM-11a style libre (remplace Mapbox) | 17 |
| TM-4 domaine | 3 | TM-11b repeindre aux couleurs de l'identite | 8 |
| TM-12 menage | 0,5 |
| TM-5 achat et config VPS | 3 | TM-13 mentions legales, RGPD | 4 |
| TM-6 Trailmap sur le VPS | 8 | TM-14 hors ligne, MapLibre Native | 3 |
| TM-7 se passer d'OpenFreeMap | 5 | TM-16 index de lieux sur le VPS (apres fevrier) | 2 |

## Trailog : 79 h
| Story | h | Story | h |
|---|---|---|---|
| TL-1 supprimer bouton GPS | 1 | TL-11 nouveau nom et paquet | 5 |
| TL-2 numeros des etapes | 2 | TL-12 fiche Play Store | 6 |
| TL-3 rouvrir le panneau | 2 | TL-13 publication Play Store | 5 |
| TL-4 design et identite | 5 | TL-14 publication 1.0.0 | 2 |
| TL-5 mise a jour fiable (temporaire) | 3 | TL-15 fournisseur VECTOR | 3 |
| TL-6 verifications sur appareil | 6 | TL-16 hors ligne MapLibre Native | 5 |
| TL-7 migrations | 3 | TL-17 envoi du fond a la montre | 4 |
| TL-8 index de lieux Europe | 5 (+ calcul) | TL-18 migration des utilisateurs | 8 |
| TL-9 cles d'API | 1 | TL-19 compte Google Play | 4 |
| TL-10 choix du nom | 6 | TL-20 fin de la MAJ hors store | 1,5 |
| | | TL-22 index de lieux lu sur le VPS (apres fevrier) | 1,5 |

## Trailog Montre : 94 h
| Story | h | Story | h |
|---|---|---|---|
| MW-1 enregistrement GPS, pause | 8 | MW-10 qualite avant publication | 8 |
| MW-2 trace parcourue = enregistree | 3 | MW-11 licences, attribution | 3 |
| MW-3 reception de traces | 8 | MW-12 fond Trailmap pour la montre | 8 |
| MW-4 menu | 5 | MW-13 preparer le Store | 6 |
| MW-5 plusieurs traces | 5 | MW-14 beta puis publication | 6 |
| MW-6 liste des traces | 4 | MW-15 verifier imports Suunto, Polar | 8 |
| MW-7 statistiques | 3 | MW-16 export GPX | 3 |
| MW-8 design | 3 | MW-17 documentation | 3 |
| MW-9 nom | 2 | MW-18 modele payant | 8 |

## Trailog iOS : 221 h (hors echeance de fevrier)
TI-1 6, TI-2 6, TI-3 4, TI-4 12, TI-5 9, TI-6 9, TI-7 6, TI-8 5, TI-9 8, TI-10 20 (provisoire, depend de TI-9), TI-11 8, TI-12 14, TI-13 14, TI-14 14, TI-15 7, TI-16 8, TI-17 10, TI-18 10, TI-19 10, TI-20 8, TI-21 4, TI-22 10, TI-23 6, TI-24 10, TI-25 3.

## Bilan
| Perimetre | Heures | Semaines a 10 h/sem. |
|---|---|---|
| Trailmap | 79,5 | 8,0 |
| Trailog | 79 | 7,9 |
| Trailog Montre | 94 | 9,4 |
| Trailog iOS | 221 | 22,1 |
| **Perimetre de fevrier (Trailog et Trailmap, hors TL-17, TM-16, TL-22)** | **151** | **15,1** |
| Apres fevrier : Trailog Montre (+ TL-17) | 98 | 9,8 |
| Apres fevrier : index de lieux sur le VPS (TM-16, TL-22) | 3,5 | 0,4 |
| Tout | 473,5 | 47,4 |
| Capacite jusqu'a fin fevrier 2027 | ~164 | 16,4 |

Decision de Luc (2026-11-10) : Trailog Montre est retire du perimetre de fevrier. Le perimetre de fevrier est donc Trailog 1.0.0 sur le Play Store et Trailmap en ligne (fond de plan fourni a Trailog) : environ 151 h pour 164 h de capacite, soit environ 13 h de marge (apres remplacement du style Mapbox : TM-11a 17 h et TM-11b 8 h, le style etant decouple de l'identite).
TL-17 (envoi du fond Trailmap a la montre) suit la Montre, car il depend de MW-3 : il est reporte avec elle. iOS reste hors fevrier.

## Marge et ordre de coupe
- 08/12/2026 : TM-14 (3 h) et TL-16 (5 h) passent apres fevrier, decision de Luc. 8 h de marge en plus.
- La marge de 13 h est faible. Risques : TM-11a/b (redessiner un style complet peut deriver), TL-18 (migration des utilisateurs) et TM-8 (fond Europe entiere jamais mesure).
- Si la marge fond, ordre de report propose (du moins grave au plus grave) : TM-10 (2), TM-14 (3), TL-5 (3, inutile apres TL-20), TL-8 (5), TL-16 (5), TM-7 (5), TM-13 (4, mais a faire avant l'ouverture publique du site).
- Les stories de design (TM-3, TM-1b, TL-4) restent dans fevrier. Le design de la Montre (MW-8) suit la Montre.
- Les dependances vers la Montre (TL-17, MW-3, MW-12) sortent du chemin critique de fevrier.
