# Publication sur le Play Store : suivi

A lire en premier a chaque session. Ce fichier dit ou on en est, les fiches disent quoi faire.

## But

Tout preparer avant la creation de la micro-entreprise (debut janvier 2027), publier Otakam sur le Play Store, puis
rendre prive le depot GitHub. Une tache par session. Analyse de depart : 2026-12-23.

## Etat

| Session | Fiche | Attend | Etat |
|---|---|---|---|
| 0 | Creer le sous-projet | - | faite le 2026-12-23 |
| 1 | [L'attribution sur la carte](session-1-attribution-carte.md) | - | faite le 2026-12-23, essai de Luc sur appareil a faire |
| 2 | [AF3V, Pologne et courriels](session-2-af3v-pologne-courriels.md) | - | faite le 2026-12-23, courriels a envoyer par Luc |
| 3 | [Les droits des autres cartes](session-3-droits-des-autres-cartes.md) | - | faite le 2026-12-23, courriels a envoyer par Luc |
| 4 | [DATAtourisme : mentions et photos](session-4-datatourisme-mentions-photos.md) | - | faite le 2026-12-23, donnees du site a regenerer |
| 5 | [Le relais DATAtourisme sur le VPS](session-5-relais-datatourisme.md) | 4 | codee le 2026-12-23, cle a installer et relais a deployer |
| 6 | [Les serveurs Overpass](session-6-serveurs-overpass.md) | 2 | faite le 2026-12-23 |
| 6 bis | [Les points d'interet OSM sur le VPS](session-6-bis-poi-osm-vps.md) | 6 | faite le 2026-12-23, calcul de l'Europe verifie |
| 7 | [L'index des lieux sur le VPS](session-7-index-des-lieux-vps.md) | - | faite le 2026-12-23, essai de Luc sur appareil a faire |
| 8 | [Les photos sans READ_MEDIA_IMAGES](session-8-photos-sans-permission.md) | - | faite le 2026-12-23, essai de Luc sur appareil a faire |
| 9 | [La variante Play Store](session-9-variante-play.md) | 8 | faite le 2026-12-23 |
| 10 | [L'App Bundle signe dans la CI](session-10-ci-app-bundle.md) | 9 | faite le 2026-12-23, cle d'envoi creee, signature a verifier au prochain tag |
| 11 | [Confidentialite et securite des donnees](session-11-confidentialite-donnees.md) | 5, 6 bis, 8 | faite le 2026-12-23 |
| 12 | [Les declarations et leurs videos](session-12-declarations-et-videos.md) | 9 | faite le 2026-12-24, videos en ligne |
| 13 | [La fiche du Play Store](session-13-fiche-play-store.md) | 9 | faite le 2026-12-23, compte des examinateurs pret |
| 14 | [La repetition generale](session-14-repetition-generale.md) | 1 a 13 | faite le 2026-12-23, donnees a confirmer par Luc |
| 15 | [L'entreprise et le compte Play](session-15-entreprise-et-compte.md) | micro-entreprise creee | **la prochaine** |
| 16 | [Le test interne et la production](session-16-test-interne-et-production.md) | 14, 15 | a faire |
| 17 | [La bascule et la fermeture de GitHub](session-17-fermeture-de-github.md) | 16, application active sur le Play Store | a faire |

Les sessions 1 a 14 ne dependent pas de la micro-entreprise. Si elle est creee avant la fin, passer la session 15 devant :
le D-U-N-S peut prendre 30 jours.

## Deroulement d'une session

Au debut :

1. Lire ce fichier et la fiche de la session marquee "la prochaine".
2. Verifier `git status` et `git log`. Les fichiers personnels de Luc non suivis (`docs/test-*.html`, `marque.md`,
   `cahier_des_charges_monitoring.md`, `demande-refonte-tableau-de-bord.md`, `.claude/`) ne se touchent pas.
3. Poser a Luc les questions de la fiche avant de coder.
4. Relire a la source les regles de Google ou des fournisseurs citees : elles changent.

A la fin :

1. Un test pour chaque nouvelle logique, puis la suite complete et lint.
2. Corriger les textes de l'aide touches, dans les cinq langues.
3. Mettre a jour ici : etat, session suivante, decisions, reponses recues.
4. Demander l'accord de Luc, puis commit et push sur main.
5. Enregistrer la session (`/save-session`). Luc fait /clear, puis demande la session suivante.

Telephone, deploiement du site, tag et courriels : jamais sans l'accord de Luc.

## Reponses attendues

| A qui | Sujet | Envoye | Reponse |
|---|---|---|---|
| AF3V (info@af3v.org) | couche, hors ligne, traces du site | 2026-12-23 | - |
| OpenStreetMap France (formulaire de openstreetmap.fr/contact) | serveur Overpass | non envoye, serveur retire | - |
| Waymarked Trails (lonvia@denofr.de) | tuiles dans une application commerciale | 2026-12-23 | - |
| turistautak.hu (info@turistautak.hu) | affichage des tuiles | 2026-12-23 | - |
| Freemap Slovakia (freemap@freemap.sk) | affichage et hors ligne | 2026-12-23 | accord le 2026-12-24, avec limites |
| FFRandonnee | traces GR | 2026-12-15 | - |

## Decisions

- 2026-12-23 : le depot GitHub sera ferme ou prive quand la publication sur le Play Store sera active (Luc).
- 2026-12-23 : une tache par session, enregistrement a la fin de chacune (Luc).
- 2026-12-23 : attribution sous un bouton "i" a cote de l'echelle (Luc), depliee au lancement puis repliee seule, comme
  OpenStreetMap le demande.
- 2026-12-23 : mention depliee 5 secondes au lancement seulement, pas au changement de carte (Luc). OpenStreetMap
  n'accepte pas un repli automatique plus court. Un doigt pose sur la carte la replie aussitot.
- 2026-12-23 : migration 110 -> 111, les mentions vides des cartes livrees sont remplies chez tout le monde (Luc).
- 2026-12-23 : hors ligne et envoi a la montre refuses pour l'AF3V et le geoportail polonais, reconnus a leur adresse.
- 2026-12-23 : sans accord de l'AF3V a la sortie, sa carte et l'hybride Otakam + Af3v sont retires (Luc). Une ancienne liste
  de cartes restauree doit pouvoir reafficher la carte (Luc). A faire a la session 14.
- 2026-12-23 : les traces de l'AF3V restent en ligne sur le site en attendant sa reponse (Luc). Le courriel le dit.
- 2026-12-23 : carte belge retiree (CC BY-NC). Waymarked Trails et la Hongrie restent en affichage seul, retirees a la
  session 14 sans accord ecrit (Luc).
- 2026-12-23 : altitude hors de France lue dans les tuiles Terrain Tiles au lieu d'OpenTopography (Luc).
- 2026-12-23 : vignette de localisation sans CARTO, et pas de satellite, on ne s'y repere pas (Luc). OpenFreeMap Positron.
- 2026-12-23 : lieux de baignade d'Espagne gardes sans mention, licence non prouvee, risque assume (Luc).
- 2026-12-23 : hors ligne bloque aussi pour la Norvege, la Suisse, Freemap et OpenFreeMap Liberty, d'apres leurs conditions.
- 2026-12-23 : photos DATAtourisme non commerciales masquees. Celles sans credit restent, creditees au producteur (Luc).
- 2026-12-23 : photos des lieux OpenStreetMap gardees sans credit ni licence connus, risque assume (Luc).
- 2026-12-23 : site code maintenant, mentions publiees a la prochaine regeneration des donnees (Luc).
- 2026-12-23 : points d'interet OpenStreetMap servis par le VPS, serveurs publics autorises en secours (Luc). Session 6 bis.
- 2026-12-23 : overpass.openstreetmap.fr reste par defaut en attendant sa reponse (Luc). Sans accord ecrit, a trancher a la
  session 14.
- 2026-12-23 : serveur de VK garde en dernier secours (Luc). A revoir quand le VPS servira les points d'interet.
- 2026-12-23 : index de lieux copie et servi par le VPS, application poussee sans tag (Luc). Session 7.
- 2026-12-23 : le VPS sert les lieux OpenStreetMap de toute l'Europe, refaits une fois par mois (Luc). Canaries et outre-mer
  francais ajoutes, choix de Claude : ce sont des territoires des pays couverts.

- 2026-12-23 : photos citees par un GPX retrouvees dans un dossier choisi, pas une a une (Luc). READ_EXTERNAL_STORAGE retiree
  aussi (Luc).

- 2026-12-23 : dans la variante play, le groupe "Mises a jour" des reglages disparait, sans lien vers la fiche (Luc).

- 2026-12-23 : cle d'envoi separee, creee et gardee par Luc. La CI ne garde plus d'APK debug (Luc).
- 2026-12-23 : se placer au plus pres de la fin, Play Store seul et depot prive (Luc). D'ou un job a part pour l'App Bundle, en
  artefact simple garde 14 jours, qui restera seul apres la session 17. D'ici la, un compte GitHub suffit pour le telecharger.

- 2026-12-23 : position exacte declaree "partagee" a Google, a cause des envois automatiques a l'IGN et a Valhalla (Luc).
- 2026-12-23 : position envoyee a Photon arrondie a 10 km environ, http non chiffre refuse partout, sauvegardes de plus de 14 jours
  effacees aussi du PC (Luc).

- 2026-12-23 : une boite explique l'usage de la position avant la demande d'Android (Luc). Sans accord, elle ne revient que d'un geste.
- 2026-12-23 : l'envoi a la montre est absent de la variante play jusqu'a la publication de l'application de la montre (Luc).
- 2026-12-23 : videos des declarations sur YouTube, non repertoriees, envoyees par Luc. Telephone de Luc autorise pour le tournage.

- 2026-12-23 : fiche en cinq langues (celles de l'aide), diffusion en Europe, slogan "Cartes et traces GPS, hors ligne", captures sur fond
  vert avec un titre court (Luc).

- 2026-12-23 : AF3V, Waymarked Trails (VTT et Cycle), Hongrie et hybride Otakam + Af3v retires (Luc), base 114. Les courriels restent a
  envoyer : un accord ecrit permet de remettre une carte.
- 2026-12-23 : overpass.openstreetmap.fr retire (Luc). Restent private.coffee, puis VK, apres notre serveur.
- 2026-12-23 : un auteur se masque depuis la fiche d'une trace, sans compte, et se reaffiche dans les parametres (Luc).

- 2026-12-24 : photos de la trace EV1 prises par Luc. Public de 16 ans et plus accepte. Diffusion aussi en Russie et en Bielorussie
  si rien ne l'interdit, a reverifier a la session 16 (Luc).

- 2026-12-30 : accord de Freemap Slovakia applique, base 115. Mention CC BY-SA 4.0 avec la page des sources, zoom 18 au plus (19 et 20
  reserves a leurs abonnes), ancienne carte "Freemap" remplacee par Freemap Outdoor. Hors ligne ouvert, zoom 16 et 10 000 tuiles au
  plus, envoi a la montre compris (Luc). Garder l'identification Otakam des requetes : Freemap la demande.

## Restes de la session 14

- Essai sur telephone fait le 2026-12-23 (S10e, Android 12) : App Bundle signe de la cle actuelle installe par-dessus la 0.57.0 de
  GitHub, puis la version GitHub remise par-dessus. Compte garde, aucun plantage. Traces, cartes et reglages a confirmer par Luc.
- Cle de l'application retrouvee le 2026-12-23, empreinte controlee : la remise a Google est possible.
- Pas de tag : l'accord de Luc ne couvre que le commit et le push.
- Regles relues le 2026-12-23 : targetSdk 36 suffit (nouvelles applications et mises a jour depuis le 2026-08-31). Compte d'entreprise :
  D-U-N-S obligatoire. Les 12 testeurs pendant 14 jours ne concernent que les comptes personnels.
- Nouvelle declaration de la position precise, obligatoire le 2027-01-27 : texte pret dans fiche/declarations.md, partie 4.
- Un auteur masque est reconnu a un identifiant public tire au hasard, publie par le site depuis le 2026-12-23 (V18, authorId). Un
  changement de pseudonyme ne le fait plus reapparaitre.
- Un auteur signale arrive dans l'administration du site sous "autre raison", le commentaire commence par "[Auteur : pseudonyme]".
  Signaler demande un compte, masquer non.
- Aide : captures du gestionnaire de cartes refaites le 2026-12-24 (caab3de0), a republier avec le prochain tag.
- Site : la page de confidentialite cite encore OpenStreetMap France, vrai tant que des versions jusqu'a v0.57.2 circulent. L'aide de
  l'administration (admin-mobile.ts) propose encore son adresse, que l'application ignore maintenant.
- Traductions des nouveaux textes en basque, catalan et portugais a faire relire.

## Restes de la session 13

- Tout ce qui se colle dans la console : [fiche/console.md](fiche/console.md).
- Compte des examinateurs pret et textes francais relus par Luc le 2026-12-24. Faire relire si possible en, es, de et it.
- Contenu publie par les utilisateurs : Google demande de pouvoir signaler une trace ET bloquer un utilisateur, depuis
  l'application. "Signaler" existe sur la fiche d'une trace, bloquer un auteur n'existe pas. A trancher a la session 14, avant l'envoi.
- Les captures datent de la v0.57.0, avant le bouton "i" des mentions. Elles restent justes, a refaire si l'ecran change davantage.
- Pas de captures de tablette. Google en demande au moins quatre pour mettre une application en avant sur tablette.

## Restes de la session 12

- Textes a coller et plan de tournage : [fiche/declarations.md](fiche/declarations.md). Videos en ligne depuis le 2026-12-24.
- dataSync reste admis pour un telechargement demande par l'utilisateur. Google conseille plutot les taches de transfert (Android 14 et
  plus) : pas necessaire, et il faudrait garder le service pour les versions d'avant.
- Depuis Android 15, six heures par jour en arriere-plan : au-dela, l'application tombait. Le telechargement se met en pause et reprend
  au retour a l'ecran. Verifie par des tests, pas sur un appareil.
- Notifications au meme numero corrigees : l'alerte d'eloignement et un telechargement, le suivi et une mise a jour. Un test le garde.
- Visites guidees : le waypoint d'exemple n'avait pas d'altitude, l'import la demandait a l'IGN et la visite attendait sa reponse, jusqu'a
  30 s. Corrige. C'etait aussi la cause d'un echec au hasard de SceneToursUiTest.
- Plein ecran refuse : verifie dans le code, a voir sur un Android 14 ou plus (le S21, pas le S10e).
- La demande de position ne porte que sur la position precise. Android 12 recommande de demander aussi l'approximative : non change.
- Le jour ou l'envoi a la montre revient dans play : StoreFeatures, manifeste, checkPlayPermissions, et une declaration de plus.

## Restes de la session 11

- Inventaire et reponses au formulaire : [fiche/inventaire-des-donnees.md](fiche/inventaire-des-donnees.md) et
  [fiche/securite-des-donnees.md](fiche/securite-des-donnees.md). Un nouvel envoi de donnees change les deux et la page du site.
- Site a deployer avant le tag : le bouton "Politique de confidentialite" de l'application ouvre la page. L'aide a republier ensuite.
- L'editeur affiche encore une adresse et un telephone fictifs, a remplacer a la session 15.
- Session 17 : depot prive, les rapports de bug ne seront plus publics. Corriger la page, le formulaire et l'inventaire.
- Une carte ajoutee a la main en http ne marche plus, y compris sur les quatre serveurs autorises avant.
- Le journal technique du serveur (Docker) n'a pas de duree limite. Il ne garde qu'une partie d'empreinte, en cas de depassement.

## Restes de la session 10

- Cle d'envoi creee par Luc et secrets poses le 2026-12-23. La signature par la CI se verifiera au prochain tag.
- Cle actuelle de l'application retrouvee et sauvegardee le 2026-12-23, empreinte controlee.
- Repete sur le PC avec des cles jetables : signature par Gradle, controles, APK tires de l'App Bundle (26 a 27 Mo a telecharger),
  chiffrement par PEPK. Jamais vu tourner dans la CI : a regarder au prochain tag.
- Rien d'installe. L'essai sur telephone demande la cle de l'application, sinon Android refuse. Prevu a la session 14.
- Depot prive, conditions relues le 2026-12-23 : 500 Mo d'artefacts et 12 dollars de calcul par mois, soit environ 2 000 minutes.
  Une verification dure environ 3 minutes. Les APK debug deja gardes (193 Mo l'un, 90 jours) sont a effacer avant la session 17.
- Google propose d'office une cle qu'il cree : la refuser a la premiere version, voir docs/PLAY_STORE_KEYS.md, partie 3.

## Restes de la session 9

- Regles de Google relues le 2026-12-23 : une application du store ne se met a jour que par lui, et la mise a jour integree n'est pas
  un usage permis de REQUEST_INSTALL_PACKAGES.
- Ecrans premium relus, rien a changer : aucun prix, aucun lien vers un paiement, aucune promesse d'achat. Google accepte une
  application ou l'abonnement ne s'achete pas, et meme la phrase "allez sur notre site pour passer au Premium", sans lien cliquable.
  A relire avec TL-33.
- Controle : la tache Gradle checkPlayPermissions lit le manifeste fusionne de play en release. Elle passe a chaque push dans la CI et
  avant tout APK ou App Bundle de play.
- Les taches portent maintenant le nom de la variante : assembleGithubDebug, testGithubDebugUnitTest, bundlePlayRelease. Une tache
  sans variante (assembleDebug, lint) compile les deux a la fois et peut manquer de memoire.
- L'aide decrit encore la seule mise a jour de la version GitHub, a completer a la session 16.
- Rien d'installe sur le telephone. La variante play s'installe a la place de la version de dev, avec les memes donnees.

## Restes de la session 8

- Essai sur appareil a faire : un GPX d'OruxMaps, d'OsmAnd ou de Locus avec photos, dossier DCIM. A essayer aussi sur un Android 12
  ou plus ancien si possible.
- Android ne laisse pas choisir la racine du stockage ni le dossier Telechargements lui-meme. L'aide le dit.
- Les liens relatifs d'un GPX (dossier joint de Locus) restent ignores, comme avant. Le choix du dossier permettrait de les suivre.
- Donnees de calcul d'itineraire posees a la main dans un dossier partage, sur Android 9 et avant : elles n'etaient lisibles que
  grace a READ_EXTERNAL_STORAGE, demandee seulement a l'import. Elles ne le sont plus.
- Un test refuse le retour de toute permission READ_MEDIA ou EXTERNAL_STORAGE au manifeste. La session 9 le reprend pour play.

## Restes de la session 7

- Index de lieux en ligne le 2026-12-23 : https://otakam.com/geocode-index/, 102 carres et index.txt, 478 Mo, sommes de controle
  identiques a celles de la release GitHub.
- Regenerer l'index : tools/geocode-index/build_europe.sh, puis publish.sh. Tant que des versions jusqu'a v0.57.2 circulent, publier
  aussi dans la release (gh release upload geocode-index --clobber), qui reste en place.
- Restent sur le depot GitHub, a la session 17 : la mise a jour de l'application (UpdateManager.kt), et le lien "Voir sur GitHub"
  apres un bug ou une suggestion, qui ne s'ouvrira plus depot prive. Les textes disent aussi que le message y est public
  (application en huit langues, aide en cinq). Un test refuse toute autre lecture du depot.
- FlagStore.kt lit les drapeaux dans le depot public d'un tiers (lipis/flag-icons), sans rapport avec la fermeture.
- Le VPS voit maintenant l'adresse IP et le carre telecharge, a dire a la session 11.
- Defaut ancien, non traite : si l'application est tuee entre la fin du transfert d'un index et sa decompression, la reprise
  demande zero octet, le serveur repond 416 et l'index n'arrive plus tant que le carre n'est pas supprime.

## Restes de la session 6 bis

- Site deploye (61b0f44) et tache mensuelle installee le 2026-12-23.
- Calcul de l'Europe verifie le 2026-12-23 : code 0, 1 h 47, 363 Mo sur le disque, 55 extraits, 4 525 617 lieux, 197 021 cellules.
  Berlin (134_525) et Toulouse (14_436) rendent des lieux, 900_100 un 404. Plus rien ici ne retient un tag.
- Verifie le 2026-12-23 sur une cellule du Luxembourg : les memes 1 360 lieux que l'instance de VK, noeuds, chemins et relations.
- Une etiquette ajoutee a PoiCategory.kt doit l'etre aussi dans categories.json du site, et l'etape 46 relancee avant le tag. Un
  test de chaque depot le rappelle.
- Une instance Overpass choisie a la main n'est pas remplacee par le serveur Otakam.
- Les attributs des voies d'une trace passent toujours par les serveurs publics.
- Page de confidentialite completee dans les cinq langues, en ligne.
- Panne de Brevo le 2026-12-23 : smtp-relay.brevo.com sans adresse DNS. Le VPS envoie par smtp-relay.sendinblue.com, a remettre
  au nom officiel quand il repondra (sauvegarde .env.bak-20261223-brevo). Le courriel ne compte plus dans le controle de sante.

## Restes de la session 6

- Mesure du 2026-12-23 vers 11 h, 8 requetes par serveur sur Toulouse, Logrono, Berlin et la Lozere : OSM France 0 reponse,
  private.coffee 0 (base absente du serveur), VK 5 a 19 s et environ un echec sur trois, sous ses deux adresses.
- Une instance muette n'est plus attendue que 12 s au lieu de 20, pour laisser 18 s au dernier secours.
- Message a OSM France toujours a envoyer : c'est la seule condition inconnue parmi les serveurs interroges.
- VK et private.coffee recoivent l'adresse IP et la zone regardee : a dire a la session 11.
- User-Agent : l'adresse du site remplace celle du depot GitHub, qui fermera.
- Site, etape 41 de la chaine : overpass-api.de remplace par private.coffee puis VK (depot otakam-web).
- Attributs des voies (statistiques d'une trace) : ils passent aussi par Overpass, la session 6 bis ne les couvre pas.

## Restes de la session 5

- Ordre impose : la nouvelle cle dans /opt/otakam/.env (OTAKAM_DATATOURISME_APIKEY), puis le deploiement du site, puis seulement un
  tag de l'application. Sans relais en ligne, une version neuve n'a plus d'hebergements ni de loisirs en France.
- L'ancienne cle reste dans l'historique Git et dans les versions jusqu'a v0.57.1. La revoquer quand elles auront disparu : tant
  qu'elles tournent, elles n'ont rien d'autre.
- Defaut trouve : depuis le 2026-07-15 l'API rend 100 lieux par page au lieu de 250, sans erreur. Les versions publiees perdent donc
  des lieux dans les cellules denses. Le relais lit toutes les pages.
- Quota : 1 000 requetes par heure pour la cle, le relais s'arrete a 950. Une grande zone hors ligne jamais demandee en consomme
  400 ou plus a elle seule. Un quota plus grand peut se demander a DATAtourisme.
- Page de confidentialite completee dans les cinq langues, publiee avec le deploiement.

## Restes de la session 4

- Site : relancer la chaine des points d'interet (45 avec --update, puis 51, 52 et 60) et redeployer. Avant cela, aucune mention
  n'apparait dans l'infobulle du site.
- Migration 112 -> 113 : les photos des lieux deja gardes partent et leurs cellules se redemandent, emportees comprises.
- CGU diffuseur v2.0, articles 62 a 66 : usage commercial permis, producteur et date obligatoires. Article 22 : pas d'usage de
  l'interface a des fins publicitaires ou de vente de produits.
- L'interface diffuseurs ferme en octobre 2027, l'API la remplace.

## Restes de la session 3

Tableau complet et restes : [droits-des-donnees.md](droits-des-donnees.md).

## Restes de la session 2

- Une liste de cartes sauvegardee ne contient pas les hybrides : apres le retrait, l'hybride Otakam + Af3v se recompose a la main.
- Les zones deja telechargees de ces deux cartes restent sur les telephones.
- Conditions lues le 2026-12-23. Pologne : service gratuit, seule la collecte automatique d'images est exclue, publication
  permise en citant la source. AF3V : droits reserves, service "conditions unknown".
- overpass.openstreetmap.fr : page d'accueil muette en 40 s, aucune condition d'usage trouvee.

## Restes de la session 1

- Zones .mbtiles telechargees avant cette version : leur carte d'origine n'est pas enregistree, elles restent sans mention.
- Montre : les sources sont citees dans la fenetre d'envoi du telephone. L'ecran de la montre n'en montre aucune
  (depot otakam-watch).
- Pour la session 3, formulations a confirmer : Waymarked Trails (licence non trouvee), Hongrie, Croatie, Pologne (pas de
  phrase imposee trouvee), Slovenie (la date des donnees est demandee, elle manque), Espagne (reprise de leur WMS).
- Pour la session 3 aussi : la page de CartoWeb.be (Belgique) n'annonce la gratuite que pour un usage non commercial.

## Sources lues le 2026-12-23

- Fiche, images, categorie, acces (session 13) : liste en tete de [fiche/console.md](fiche/console.md)
- Compte : https://support.google.com/googleplay/android-developer/answer/13628312
- Testeurs : https://support.google.com/googleplay/android-developer/answer/14151465
- Photos (relue a la session 8) : https://support.google.com/googleplay/android-developer/answer/14115180
- Services et plein ecran (relue a la session 12) : https://support.google.com/googleplay/android-developer/answer/13392821
- API visee (session 14) : https://support.google.com/googleplay/android-developer/answer/11926878
- Contenu des utilisateurs (session 14) : https://support.google.com/googleplay/android-developer/answer/9876937
- Position precise (session 14) : https://support.google.com/googleplay/android-developer/answer/17033915
- Echeances (session 14) : https://support.google.com/googleplay/android-developer/table/12921780
- Paiements (relue a la session 9) : https://support.google.com/googleplay/android-developer/answer/10281818
- Mise a jour hors du store : https://support.google.com/googleplay/android-developer/answer/9888379
- REQUEST_INSTALL_PACKAGES : https://support.google.com/googleplay/android-developer/answer/12085295
- Signature : https://support.google.com/googleplay/android-developer/answer/9842756
- Securite des donnees (relue a la session 11) : https://support.google.com/googleplay/android-developer/answer/10787469
- Suppression de compte (relue a la session 11) : https://support.google.com/googleplay/android-developer/answer/13327111
- Attribution OSM : https://osmfoundation.org/wiki/Licence/Attribution_Guidelines
- Tuiles OSM : https://operations.osmfoundation.org/policies/tiles/
- Overpass : https://wiki.openstreetmap.org/wiki/Overpass_API et https://overpass.private.coffee/
- DATAtourisme : https://www.datatourisme.fr/conditions-de-reutilisation/, https://api.datatourisme.fr/ et
  https://www.datatourisme.fr/wp-content/uploads/2025/12/datatourisme-cgu-diffuseur-v2.0.pdf
- AF3V : https://www.af3v.org/mentions-legales/
- Pologne : https://www.geoportal.gov.pl/regulamin/ et le GetCapabilities de mapy.geoportal.gov.pl (TOPO)
