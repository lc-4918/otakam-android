# Ce qui quitte le telephone

Releve dans le code de l'application et du serveur le 2026-12-23 (session 11). La page de confidentialite et le formulaire
de Google (securite-des-donnees.md) en decoulent : une ligne qui change ici change aussi la-bas.

## Vers le serveur Otakam

| Donnee | Quand | Garde |
|---|---|---|
| ANDROID_ID (propre a l'application et au telephone) | carte Otakam, avec ou sans compte | son empreinte, en memoire seulement, pour limiter les lectures. Une ligne du journal technique si la limite est depassee |
| Cellule regardee | points d'interet allumes (eteints par defaut) | non, seuls les lieux sont en cache |
| Numeros des voies OpenStreetMap suivies par une trace, jamais ses points | premiere ouverture des statistiques d'une trace | non |
| Rectangle de la zone | carte Otakam telechargee, index de lieux | non |
| Pseudonyme, adresse electronique, mot de passe | compte | tant que le compte existe, mot de passe en empreinte Argon2id |
| Identifiant Google ou Apple | connexion par eux | tant que le compte existe |
| Traces, dossiers, points, notes, heures, etapes des itineraires avec leur nom ou leur adresse, identifiant d'installation | synchronisation (Premium) | tant que le compte existe, corbeille 30 jours |
| Photos des points, reduites a 2048 px, sans donnees EXIF | synchronisation (Premium) | idem. Apres la suppression du compte, effacees la nuit suivante |
| Copie d'une trace, sans heures, points ni photos, avec le pseudonyme et un identifiant public tire au hasard | publication | publique, copie gardee 30 jours apres le retrait |
| Signalement d'une trace | geste de l'utilisateur | tant que le compte existe |
| Bug ou suggestion, captures, modele, version, langue, theme, parametres masques | geste de l'utilisateur, sans compte | PUBLIC sur GitHub, captures et parametres sur notre serveur, sans duree |
| Adresse IP | evenements de securite | 90 jours. Caddy n'a pas de journal des acces |

## Vers des tiers, directement depuis le telephone

Tous voient l'adresse IP, et la version de l'application quand la lecture ne passe pas par le moteur de carte.

| Service | Recoit | Quand |
|---|---|---|
| IGN, data.geopf.fr (France) | TOUS LES POINTS d'une trace | a l'import d'une trace sans altitude (reglage, allume par defaut), et a la fin d'un enregistrement si le lissage des altitudes est choisi (eteint par defaut) |
| Terrain Tiles, Amazon S3 (Etats-Unis) | les carres traverses | idem, la ou l'IGN ne repond pas |
| Photon, komoot (Allemagne) | le texte cherche avec la position ou le centre de la carte, a 10 km pres ; un point touche ou les deux bouts d'un enregistrement, exacts | recherche de lieux allumee (eteinte par defaut) |
| Photon, komoot (Allemagne) | le depart, l'arrivee et au plus 10 etapes d'une trace qui n'en avait pas, exacts | "Modifier les etapes" d'une trace, meme recherche de lieux eteinte |
| BRouter, brouter.de (Allemagne) | les points de l'itineraire, position comprise si on part d'elle | calcul en ligne, sans donnees telechargees |
| Valhalla, FOSSGIS (Allemagne) | les points de l'itineraire, ou TOUS LES POINTS d'une trace | s'il est choisi pour l'itineraire. Trace : premiere ouverture de ses statistiques, sans autre demande |
| Overpass : private.coffee (Autriche), VK (Russie) | la zone | points d'interet quand notre serveur ne repond pas |
| Fournisseurs de cartes (IGN, OSM, OpenFreeMap, swisstopo...) | la zone affichee | carte choisie par l'utilisateur |
| Wikimedia Commons, sites des lieux | la photo ouverte | photos et fiches de lieux |
| GitHub | rien de plus que la lecture | drapeaux, mise a jour (variante github) |
| Google (sauvegarde Android) | base de l'application, traces comprises, si elle est activee sur le telephone | allowBackup=true. Le jeton de session y est illisible ailleurs |

Rien d'autre : ni publicite, ni mesure d'audience, ni rapport de plantage. Garmin Connect lit la carte sur le telephone meme.

## Ecarts trouves et corriges le 2026-12-23

1. La page ne disait rien de l'ANDROID_ID, des photos synchronisees, des rapports publics ni des services tiers : ajoutes.
2. Sauvegardes rapatriees sur le PC gardees sans limite : backup-pull.sh efface celles de plus de 14 jours.
3. Position exacte envoyee a Photon pour favoriser les lieux proches : arrondie au dixieme de degre.
4. Aucun lien vers la page dans l'application : bouton dans "A propos".
5. Suppression du compte visible une fois connecte seulement : page https://otakam.com/fr/account/delete.
