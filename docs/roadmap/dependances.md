# Dependances entre backlogs

Statut : brouillon, a valider par Luc. Sert de base au Gantt (apres les estimations).
Echeance globale du projet : fin fevrier 2027.
Backlogs : `backlog-trailmap.md` (TM), `backlog-trailog.md` (TL), `backlog-trailog-montre.md` (MW), `backlog-trailog-ios.md` (TI).
Lecture : "A -> B" signifie que B ne peut pas finir (ou commencer, selon la note) avant que A soit fait.

## 1. Dependances qui traversent les backlogs

| Prerequis | Debloque | Nature |
|---|---|---|
| TL-10 nom de Trailog | TM-4 domaine | le domaine suit le nom |
| TL-10 | TM-3 design commun | logo et identite dependent du nom |
| TL-10 | TL-11 nouveau nom et paquet, TL-12 fiche Play Store | |
| TL-10 | MW-9 nom de l'app Montre, TI-20 achat iOS, TI-24 fiche App Store | |
| TM-3 design commun | TM-1b, TL-4, MW-8, TI-11 | l'identite s'applique partout |
| TM-4 domaine | TM-5 VPS, TM-13 mentions legales | |
| TM-6 Trailmap sur le VPS | TM-7, TM-9, TL-17 | le fond est servi par le VPS |
| TM-6 Trailmap sur le VPS | TM-16 index de lieux sur le VPS | l'index est servi par le VPS |
| TM-16 | TL-22 lecture de l'index sur le VPS | cote serveur, puis cote application |
| TL-8 index Europe | TL-22 | l'index a deplacer est celui de l'Europe |
| TM-11a style libre | TM-8 (style), TM-9, TM-11b | une diffusion publique exige un style libre ; il ne depend pas de l'identite |
| TM-3 design commun | TM-11b repeindre le style | seule la mise aux couleurs de l'identite attend TM-3 |
| TM-8 fond de plan termine | TM-9, TM-7, TM-14, TL-16, MW-12 | |
| TM-9 fond disponible | TL-15 fournisseur VECTOR | |
| TL-15 | TI-12 carte iOS | meme fournisseur de fond |
| TM-14 hors ligne | TL-16, puis TI-17 | |
| TL-17 envoi du fond a la montre | MW-3 (reception cote montre) | meme protocole |
| TI-8 protocole partage | MW-3, TI-19 | un seul protocole pour Android, iOS et montre |
| MW-3 reception cote montre | TI-19 envoi iOS | |
| TL-19 compte Google Play, TL-12 | TL-13 publication Play Store | |
| TL-13 publication validee | TL-20 suppression de la mise a jour hors store | decision de Luc |
| TL-11 nouveau paquet | TL-18 migration des utilisateurs | |
| TL-7 migrations testees | TI-6 persistance partagee | le schema est commun a Android et iOS |
| TL-12 fiche Play Store | MW-17 documentation Suunto et Polar | |
| MW-15 verification des imports | MW-16 export GPX, MW-17 | |
| MW-9 nom de l'app Montre | MW-18 modele payant, MW-13 fiche du Store | |

## 2. Graphe des dependances principales

```mermaid
flowchart LR
  TL10[TL-10 nom] --> TM4[TM-4 domaine]
  TL10 --> TM3[TM-3 design commun]
  TL10 --> TL11[TL-11 nouveau paquet]
  TL10 --> MW9[MW-9 nom montre]
  TL10 --> TI24[TI-24 fiche App Store]
  TM4 --> TM5[TM-5 VPS]
  TM5 --> TM6[TM-6 Trailmap en ligne]
  TM11a[TM-11a style libre] --> TM8[TM-8 fond de plan]
  TM11a --> TM9[TM-9 fond disponible]
  TM11a --> TM11b[TM-11b style aux couleurs de l'identite]
  TM3 --> TM11b
  TM8 --> TM9
  TM6 --> TM9
  TM9 --> TL15[TL-15 fournisseur VECTOR]
  TL15 --> TI12[TI-12 carte iOS]
  TM8 --> TM14[TM-14 hors ligne]
  TM14 --> TL16[TL-16 hors ligne Android]
  TL16 --> TI17[TI-17 hors ligne iOS]
  TM6 --> TL17[TL-17 envoi fond a la montre]
  TM8 --> TL17
  TL17 --> MW3[MW-3 reception montre]
  TI8[TI-8 protocole partage] --> MW3
  MW3 --> TI19[TI-19 envoi iOS]
  TM3 --> TL4[TL-4 design Trailog]
  TM3 --> MW8[MW-8 design montre]
  TM3 --> TI11[TI-11 socle iOS]
  TL19[TL-19 compte Google] --> TL13[TL-13 Play Store]
  TL11 --> TL13
  TL12[TL-12 fiche] --> TL13
  TL13 --> TL20[TL-20 fin MAJ hors store]
  TL11 --> TL18[TL-18 migration utilisateurs]
  MW9 --> MW18[MW-18 modele payant]
  MW18 --> MW14[MW-14 publication Garmin]
  TI23[TI-23 TestFlight] --> TI24
  TI24 --> TI25[TI-25 publication iOS]
```

## 3. Ce qui peut demarrer tout de suite (sans prerequis)
- **Decisions et comptes :** TL-10 (nom, le plus bloquant), TL-19 (compte Google Play), TI-1 (macOS), TI-2 (compte Apple), TM-11a (style libre).
- **Trailmap :** TM-1a, TM-2, TM-10, TM-12.
- **Trailog :** TL-1, TL-2, TL-3, TL-5, TL-6, TL-7, TL-8.
- **Montre :** MW-1, MW-5, MW-15.
- **iOS :** TI-4 (modules KMP), TI-9 (etude BRouter, voulue tot).

## 4. Chemins longs (candidats au chemin critique)
1. **Nom -> publication Play Store :** TL-10 -> TL-11 -> TL-18 / TL-12 -> TL-13 -> TL-20 (avec TL-19 en parallele). Delai de test Google a verifier.
2. **Nom -> Trailmap en ligne -> fond partage :** TL-10 -> TM-4 -> TM-5 -> TM-6 -> TM-9 -> TL-15 -> TI-12.
3. **iOS :** TI-4 -> TI-5 a TI-8 -> TI-10 (apres TI-9) -> TI-14 -> TI-23 -> TI-24 -> TI-25, avec TI-1 et TI-2 avant toute compilation.
4. **Montre :** MW-1 -> MW-2 -> MW-10 -> MW-14, avec MW-9 et MW-18 en parallele.

Premiere lecture : la chaine iOS parait la plus longue (nombreuses stories de reecriture, BRouter inconnu, acces Mac a obtenir). Elle sera confirmee ou non par les estimations. Une echeance fin fevrier 2027 laisse environ 16 semaines depuis le 10 novembre 2026.

## 5. Points de vigilance
- **TL-10 (nom)** debloque presque tout : le trancher en premier. Un nom non verifie (domaine .com et .fr, marque, Play Store, App Store, Connect IQ Store) peut obliger a refaire une partie du travail.
- **TM-11a (style libre)** : long a redessiner, mais independant de l'identite ; il bloque TM-9 et donc la diffusion du fond. Il peut demarrer tout de suite. TM-11b (identite) vient apres TM-3 et ne bloque pas TM-9.
- **TI-9 (BRouter sur iOS)** peut rendre TI-10 tres lourde ou la remplacer par un calcul en ligne seulement au debut.
- **TL-7 (migrations)** touche des utilisateurs existants. TL-18 (changement de paquet) est abandonnee le 14/11/2026.
- **Comptes** (Google, Apple, vendeur Garmin) : leur delai de validation est incertain et se compte en jours ou semaines.

## 6. Tracabilite dans Trello (prevue)
- Un tableau par backlog plus un tableau "Roadmap globale".
- Chaque carte reprend l'id de la story (TM-x, TL-x, MW-x, TI-x) en debut de titre.
- Une dependance entre backlogs = piece jointe sur la carte dependante pointant vers la carte prerequise, plus une etiquette "Bloque par" ; les dependances qui traversent les tableaux sont aussi des cartes-jalons dans la "Roadmap globale".
- Le Gantt interactif utilise les dates des cartes et un Power-Up, active par Luc.
