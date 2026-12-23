# Modele payant et rentabilite

Maquette (privee) : https://claude.ai/artifact/Y5VvkeDBepbv7ytaiDSz3V, copie dans docs/depenses-rentabilite-otakam.html

**Decisions de Luc (08/12/2026, toujours valables)**
- Android et iOS gratuites pour l'essentiel, avec un abonnement vendu dans l'app. Remplace "iOS payante au telechargement".
- Aucune fonctionnalite payante sur le site.
- Pas d'etalement (Luc, 23/12/2026) : chaque depense compte en entier l'annee ou elle est payee, le Mac mini la 1re.
- Fond de plan sur une zone reduite pour commencer : France metropolitaine avec une bande frontaliere (Alpes suisses et italiennes, Pyrenees espagnoles). Publie le 14/12/2026 (TM-23) : 4,6 Go, plus les courbes de niveau de l'Europe (16 Go).

**Decisions de Luc (14/12/2026, nuit), qui remplacent l'essai de 7 jours et l'option Scan 25**
- Le fond Otakam est gratuit dans l'app, sans essai ni compte, et c'est le fond par defaut (hybride livre : Otakam + Af3v).
- Sans abonnement, les cartes telechargees sont limitees a 4 Go au total : zones du fond Otakam et cartes telechargees d'un fond en ligne. Les MBTiles importes ne comptent pas. Ce qui est deja telecharge reste, seul un nouveau telechargement est refuse.
- Abonnement a l'annee a 9,99 EUR, ou au mois. Il leve la limite de 4 Go et ouvre la synchronisation. Quand le droit prend fin, la synchro s'arrete, rien n'est efface, et la limite de 4 Go revient pour les nouveaux telechargements.
- Plus d'essai, plus de Play Integrity : rien a proteger cote fond, le serveur donne un jeton de tuiles a tout appareil (TM-22, serveur b65d25b, app aff713e).
- Fonds retires de l'app : Mapbox Outdoors, les trois Google, le Scan 25, Maastokartta (Finlande) et OS Outdoor (Grande-Bretagne), car ils demandent une cle liee a un compte personnel ou un service prive. L'option Scan 25 hors ligne n'a donc plus d'objet.
- Fonds ajoutes : Satellite (Sentinel-2 cloudless d'EOX, couche 2016, CC BY 4.0), en affichage seul car EOX ne permet le hors ligne qu'avec sa licence payante, range sous OpenStreetMap. Photos aeriennes IGN (Licence Ouverte), telechargeables.
- App montre en achat unique chez Garmin (Garmin Pay), envoi du fond Otakam compris, sans essai. Garmin Pay ne propose pas d'essai, seulement un remboursement sous 48 heures (forum Garmin, fil 436796, sans reponse officielle).
- Le controle du droit premium reste sur le serveur (TM-22), car le code de l'app est public.

**Decisions de Luc (15/12/2026) : fonctions premium dans l'app**
- Passent en premium : l'itineraire hors ligne et le telechargement des zones regionales, la retouche des traces, les points d'interet, l'alerte d'eloignement, la recherche de lieu et d'adresse (le bouton de la carte, les champs d'etape du planificateur restent gratuits) et le tableau de bord.
- Le mode expert devient les parametres avances du premium. Il n'existe plus hors premium, et les 7 appuis sur le titre des parametres sont retires.
- Essai gratuit de 7 jours pour l'alerte d'eloignement, le tableau de bord, la recherche de lieux, les points d'interet, la retouche des traces et les parametres avances. Pas d'essai pour l'itineraire hors ligne (zones). Les cartes telechargees n'ont pas d'essai : la limite de 4 Go reste.
- Un seul essai par compte, controle par le serveur (droit FEATURE_TRIAL, source TRIAL). Il demarre au premier appui sur une de ces fonctions, depuis la popup ("Essayer 7 jours"), apres la connexion s'il le faut. Il n'ouvre ni la synchronisation, ni les cartes au-dela de 4 Go.
- Hors premium, les boutons et les interrupteurs restent visibles. Chaque appui ouvre une popup : l'essai tant qu'il n'a pas eu lieu, sinon "Otakam Premium" dont le bouton mene au compte (connexion, ou onglet Profil). L'achat lui-meme viendra avec TL-33.
- Dans les reglages, les fonctions premium sont reunies dans une zone a contour arc-en-ciel anime, avec une puce "Premium". L'itineraire hors ligne garde sa place dans l'accordeon du calcul d'itineraire, avec un contour fin.
- "Envoyer a la montre" n'apparait que pour un compte qui a l'application de la montre : droit WATCH_APP du serveur, accorde a la main dans l'administration du site en attendant la verification des achats Garmin.
- La sauvegarde et la restauration sortent du mode expert : elles sont pour tous.

**Decisions de Luc (21/12/2026)**
- Redeviennent gratuits : le tableau de bord, l'alerte d'eloignement et la recherche de lieu (des le 15/12 au soir), les parametres avances (mode expert, par un interrupteur de l'onglet Systeme), et l'itineraire hors ligne avec le telechargement des zones regionales.
- La synchronisation des parcours entre l'app et le site est premium, sans essai.
- La fenetre premium presente chaque fonction dans un accordeon. La publication des traces y figure avec la mention "Bientot".

**Ce que couvre chaque formule**
- Abonnement (annee ou mois) : cartes hors ligne au-dela de 4 Go, synchronisation des parcours entre l'app et le site, retouche des traces, points d'interet, puis publication des traces. Sauvegarde en ligne plus tard.
- Essai de 7 jours, une fois par compte : points d'interet et retouche des traces.
- App montre : achat unique, qui ouvre aussi l'envoi a la montre depuis l'app Android.
- Gratuit : fond Otakam et courbes de niveau en ligne, hors ligne jusqu'a 4 Go au total, satellite, import, suivi de la position, enregistrement, calcul d'itineraire en ligne et hors ligne (zones regionales), tableau de bord, alerte d'eloignement, recherche de lieu, parametres avances, mesure sur trace, sauvegarde et restauration, fonds libres, index de lieux et de photos, tout le site.

**Hypotheses de calcul, a regler dans la maquette**
- Prix mensuel 1,49 EUR. 30 % des abonnes paient au mois, 5 mois par an (la saison de rando).
- App montre a 4,99 EUR.
- Part d'utilisateurs qui s'abonnent : 2 %, hypothese prudente a mesurer apres la sortie. Sans essai, l'ancien calcul de 3,2 % (40 % lancaient l'essai, 8 % s'abonnaient ensuite) ne tient plus. Ce qui pousse a s'abonner est desormais la synchro et le hors ligne au-dela de 4 Go.
- Il reste par abonne et par an : 5,43 EUR a l'annee, 4,05 EUR au mois, 5,02 EUR en moyenne.

**Echeancier des depenses (abonnes pour rembourser chacune, a 5,02 EUR nets)**

Chaque annee :
- VPS-3 OVH : 149,76 EUR (30)
- Compte Apple : 99 EUR (20)
- Compte marchand Garmin : 100 EUR (20)
- Micro-entreprise et domiciliation : 60 EUR (12)

La 1re annee seulement :
- Google Play, 25 dollars : 25 EUR (5)
- Mac mini M6 : 1 049 EUR (209)

Les domaines, selon la facture OVH du 12/12/2026 (73,37 EUR TTC, reductions deduites) :
- otacam.com et otakam.com : 27,34 EUR chacun pour 2 ans, puis 17,15 EUR par an des la 3e annee.
- otacam.fr : 18,69 EUR pour 3 ans (la 1re offerte), puis 9,35 EUR par an des la 4e annee.
- Renouvellement suppose au prix normal de la facture. Trois boites mail offertes jusqu'au 11/12/2027, 12,96 EUR par an ensuite si l'offre s'arrete, non comptees.

| | 1re annee | 2e annee | 3e annee | 4e et 5e annees |
|---|---|---|---|---|
| A payer | 1 556,13 EUR (310) | 408,76 EUR (82) | 443,06 EUR (89) | 452,41 EUR (91) |
| Sans le Mac ni Apple | 408,13 EUR (82) | 309,76 EUR (62) | 344,06 EUR (69) | 353,41 EUR (71) |

**Seuils, sans vente de montre**
- 1re annee : equilibre a 310 abonnes, 1 000 EUR de benefice a 510, environ 25 500 utilisateurs a 2 %.
- Annees suivantes : equilibre entre 82 et 91 abonnes, 1 000 EUR de benefice entre 281 et 290, au plus 14 500 utilisateurs a 2 %.

**Bareme IGN (decision 2021-295, validite en 2026 a confirmer), garde pour memoire**
- Sans objet depuis le 14/12/2026 : le Scan 25 est retire de l'app.
- Scan 25 en ligne, sans cache ni telechargement : gratuit sous 10 millions de transactions par an, puis 5 000 EUR HT par tranche entamee.
- Scan 25 avec cache et telechargement : 6 EUR HT (7,20 EUR TTC) par utilisateur et par an.

**A regler avant de vendre**
- Controle des droits cote serveur fait (TM-22, 14/12/2026). Achat dans l'app (TL-33).
- Serveurs publics Photon, Valhalla, Overpass avec des milliers d'utilisateurs, et trafic "raisonnable" demande par EOX pour le satellite (TL-9).
- Commission Garmin de 15 % non confirmee (MW-18).
- Cotisations BIC ou BNC et CFE a confirmer par un comptable.
