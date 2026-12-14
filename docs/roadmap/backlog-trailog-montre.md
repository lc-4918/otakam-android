# Backlog Trailog Montre

Statut : brouillon valide par Luc le 2026-11-10, hors estimations.
Echeance globale du projet : fin fevrier 2027. L'echeance de ce backlog sera calculee par le Gantt, une fois les quatre backlogs finis.
Les dependances sont provisoires. Etat de l'existant (app Connect IQ, depot `trailog-garmin`) : deux vues (fiche d'accueil, carte), aucun menu, aucun enregistrement, une seule trace stockee, 38 appareils cibles, rien publie.

## Epic 1 : Enregistrement de la trace

### MW-1 Enregistrer la trace GPS
- Demarrer, arreter, mettre en pause, reprendre ; la trace est sauvegardee sur la montre.
- A etudier : API d'activite Garmin (ActivityRecording, FIT), permissions, memoire par appareil.
- Depend de : rien.

### MW-2 Le trace parcouru est la trace enregistree
- Le tracé rouge (partie parcourue) devient la trace reellement enregistree, et non plus le parcours prevu jusqu'au dernier virage.
- Il s'arrete a l'arriere de la fleche de position.
- Depend de : MW-1.

## Epic 2 : Menu, traces recues et statistiques

### MW-3 Recevoir des traces, avec ou sans fond de carte
- Trailog envoie une trace avec ou sans fond de plan. Sans fond, la trace est un format standard utilisable ailleurs que dans Trailog Garmin.
- L'application lit les deux formats, et sauvegarde les traces recues (parcours et fond de plan ensemble).
- Elle n'a pas besoin de lire la collection de Trailog.
- Cote Trailog : TL-17. Depend de : MW-5.

### MW-4 Menu de l'application
- Entrees : Parcours, Compte, Enregistrer, Statistiques (statistiques de l'enregistrement).
- "Compte" = le compte payant de l'application : etat de l'achat ou de la licence, et ce qu'il debloque (voir MW-18).
- L'attribution OpenStreetMap peut etre placee dans un ecran "A propos" (TM-7).
- Depend de : MW-1, MW-6, MW-18.

### MW-5 Stocker plusieurs traces
- Nombre de traces limite par la memoire de chaque appareil (pas de nombre fixe).
- Remplace le stockage actuel d'un seul itineraire (`TrackStore`).
- Depend de : rien.

### MW-6 Liste des traces (menu Parcours)
- Lister, selectionner, supprimer, apercu et taille.
- Depend de : MW-5.

### MW-7 Statistiques de l'enregistrement
- Duree, distance, denivele, vitesse, temps en pause ; consultables depuis le menu.
- Depend de : MW-1, MW-4.

## Epic 3 : Design et publication Garmin

### MW-8 Design et identite du projet global
- Depend de : TM-3.

### MW-9 Nom de l'application de la montre
- Fait le 14/11/2026 : l'application s'appelle Tunturo, comme l'application Android (fiche du Store : "Tunturo pour Garmin"). Nom affiche, textes, fiche du Store et classe TunturoApp renommes dans le depot de la montre ; identifiant Connect IQ inchange.
- Depend de : TL-10.

### MW-10 Qualite avant publication
- Simulateur pour les appareils compiles mais jamais lances ; test instable `WatchExportSessionTest`.
- Retrait du niveau 15,5 cote montre, nettoyage du code d'essai (`StorageProbe`, `MemoryReport` ; `PaletteExperiment` supprime le 08/12/2026).
- Langue anglaise (la fiche du Store existe deja en anglais).
- Depend de : MW-1 a MW-7.

### MW-11 Licences et attribution
- Licence PLAN.IGN a verifier ; attribution du fond Trailmap (voir TM-7).
- Modele payant (maquette du 08/12/2026) : les fonds Scan 25 et Google ne sont plus proposes a l'envoi vers la montre. Plan IGN les remplace (montre poussee le 08/12/2026, Android prevu en v0.49.0). Limite connue : un fichier MBTiles Scan 25 deja telecharge reste envoyable.

### MW-12 Fond Trailmap pour la montre
- Courbes de niveau et POI ; essai au simulateur (Toulouse, La Force, Morgiou) ; memoire et watchdog des niveaux 16,5 et 17,0.
- Cote Trailog : TL-17. Depend de : TM-8.

### MW-18 Modele payant et compte de l'application
- L'application Tunturo Montre est payante, en achat unique. Verifier ce que permet le Connect IQ Store (achat, essai), la fiscalite et le compte vendeur.
- Decision de Luc (14/12/2026) : vente par Garmin Pay, sans essai. Garmin Pay n'a que le remboursement sous 48 heures (forum Garmin, fil 436796). Fiche de boutique soignee (captures, description) pour remplacer l'essai.
- Definir ce que le compte debloque, comment la montre verifie l'achat, et ce qui se passe hors ligne.
- Afficher l'etat du compte dans le menu (MW-4).
- Modele payant (maquette du 08/12/2026) : decision de Luc, l'app montre est en achat unique, pas en abonnement. L'envoi du fond Tunturo est inclus.
- Modele payant (maquette du 08/12/2026) : hypotheses de calcul, a valider : prix 4,99 EUR (2,71 EUR nets), commission Garmin 15 % non confirmee. Compte marchand Garmin environ 100 EUR par an.
- Depend de : MW-9.

### MW-13 Preparer le Connect IQ Store
- Captures, visuels, liste finale des appareils.
- Modele payant (maquette du 08/12/2026) : textes des fiches du Store mis a jour avec Plan IGN le 08/12/2026. Compte marchand Garmin : 100 dollars par an.
- Depend de : MW-8, MW-9.

### MW-14 Beta privee puis publication
- Depend de : MW-10, MW-11, MW-13, MW-18.

## Epic 4 : Suunto et Polar (export GPX uniquement)

Decision de Luc (2026-11-10) apres l'etude de faisabilite : pas d'application ni de carte sur Suunto et Polar, seulement un export de la trace en GPX.
Resume de l'etude (recherche web, a confirmer) : SuuntoPlus n'offre pas d'API de carte ni de transfert de fichiers du telephone vers la montre, et l'enregistrement GPS reste gere par la montre ; Polar n'a pas de plateforme d'applications embarquees (AccessLink est une API cloud en lecture, le BLE SDK sert aux capteurs).

### MW-15 Verifier les imports GPX de Suunto et de Polar
- Verifier avec de vraies montres ou la documentation : import de routes dans la Suunto App et dans Polar Flow, formats acceptes (GPX, points de passage, limites de taille), synchronisation vers la montre.
- Critere : un rapport ecrit par marque (marche, ne marche pas, limites) avec les etapes d'import.
- Depend de : rien.

### MW-16 Exporter la trace de Trailog en GPX pour Suunto et Polar
- Export adapte aux limites trouvees par MW-15 (simplification, nombre de points, nom, points de passage, virages).
- Cote Trailog : story de meme nom a ajouter au backlog Trailog si l'export actuel ne suffit pas.
- Depend de : MW-15.

### MW-17 Documentation utilisateur et fiches
- Mode d'emploi "envoyer une trace vers Suunto ou Polar", mention dans la fiche Play Store et sur le site.
- Depend de : MW-16, TL-12.

### Hors perimetre, a reevaluer plus tard
- Application SuuntoPlus (Race, Vertical, 9 Peak Pro) : etude plus poussee via le Suunto Partner Program.
- Polar : aucune piste d'application embarquee.
