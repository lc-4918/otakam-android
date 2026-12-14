# Modele payant et rentabilite

Maquette (privee) : https://claude.ai/artifact/Y5VvkeDBepbv7ytaiDSz3V

**Decisions de Luc (08/12/2026, toujours valables)**
- Android et iOS gratuites pour l'essentiel, avec un abonnement vendu dans l'app. Remplace "iOS payante au telechargement".
- Aucune fonctionnalite payante sur le site.
- Mac mini etale sur 4 ans.
- Fond de plan sur une zone reduite pour commencer : France metropolitaine avec une bande frontaliere (Alpes suisses et italiennes, Pyrenees espagnoles). Publie le 14/12/2026 (TM-23) : 4,6 Go, plus les courbes de niveau de l'Europe (16 Go).

**Decisions de Luc (14/12/2026, nuit), qui remplacent l'essai de 7 jours et l'option Scan 25**
- Le fond Otakam est gratuit dans l'app, sans essai ni compte, et c'est le fond par defaut (hybride livre : Otakam + Af3v).
- Sans abonnement, les cartes telechargees sont limitees a 1 Go au total : zones du fond Otakam et cartes telechargees d'un fond en ligne. Les MBTiles importes ne comptent pas. Ce qui est deja telecharge reste, seul un nouveau telechargement est refuse.
- Abonnement a l'annee a 9,99 EUR, ou au mois. Il leve la limite de 1 Go et ouvre la synchronisation. Quand le droit prend fin, la synchro s'arrete, rien n'est efface, et la limite de 1 Go revient pour les nouveaux telechargements.
- Plus d'essai, plus de Play Integrity : rien a proteger cote fond, le serveur donne un jeton de tuiles a tout appareil (TM-22, serveur b65d25b, app aff713e).
- Fonds retires de l'app : Mapbox Outdoors, les trois Google, le Scan 25, Maastokartta (Finlande) et OS Outdoor (Grande-Bretagne), car ils demandent une cle liee a un compte personnel ou un service prive. L'option Scan 25 hors ligne n'a donc plus d'objet.
- Fonds ajoutes : Satellite (Sentinel-2 cloudless d'EOX, couche 2016, CC BY 4.0), en affichage seul car EOX ne permet le hors ligne qu'avec sa licence payante, range sous OpenStreetMap. Photos aeriennes IGN (Licence Ouverte), telechargeables.
- App montre en achat unique chez Garmin (Garmin Pay), envoi du fond Otakam compris, sans essai. Garmin Pay ne propose pas d'essai, seulement un remboursement sous 48 heures (forum Garmin, fil 436796, sans reponse officielle).
- Le controle du droit premium reste sur le serveur (TM-22), car le code de l'app est public.

**Ce que couvre chaque formule**
- Abonnement (annee ou mois) : cartes hors ligne au-dela de 1 Go, synchronisation du compte entre l'app et le site. Sauvegarde en ligne plus tard.
- App montre : achat unique.
- Gratuit : fond Otakam et courbes de niveau en ligne, hors ligne jusqu'a 1 Go au total, satellite, import, suivi, alerte, enregistrement, calcul d'itineraire, fonds libres, index de lieux et de photos, tout le site.

**Hypotheses de calcul, a regler dans la maquette**
- Prix mensuel 1,49 EUR. 30 % des abonnes paient au mois, 5 mois par an (la saison de rando).
- App montre a 4,99 EUR.
- Part d'abonnes a revoir : sans essai, l'hypothese de 3,2 % des utilisateurs (40 % lancaient l'essai, 8 % s'abonnaient ensuite) ne tient plus. Ce qui pousse a s'abonner est desormais la synchro et le hors ligne au-dela de 1 Go.
- Il reste par abonne et par an : 5,43 EUR a l'annee, 4,05 EUR au mois. En moyenne 5,12 EUR avec l'option Scan 25, environ 5,02 EUR sans elle (a recalculer dans la maquette).

**Depenses par an (abonnes pour rembourser chacune, a 5,12 EUR nets, chiffres d'avant la suppression de l'option Scan 25)**
- VPS-3 OVH : 149,76 EUR (30)
- Domaines otacam.com, otakam.com et otacam.fr : 36,37 EUR (8)
- Google Play, 25 dollars une fois : 6,25 EUR (2)
- Compte Apple : 99 EUR (20)
- Compte marchand Garmin : 100 EUR (20)
- Micro-entreprise et domiciliation : 60 EUR (12)
- Mac mini M6, 1 049 EUR : 262,25 EUR (52)
- Total : 713,63 EUR (140). Sans le Mac ni Apple : 352,38 EUR.

**Seuils, sans vente de montre**
- Equilibre : 140 abonnes. 1 000 EUR de benefice par an : 335 abonnes, environ 10 469 utilisateurs.

**Bareme IGN (decision 2021-295, validite en 2026 a confirmer), garde pour memoire**
- Sans objet depuis le 14/12/2026 : le Scan 25 est retire de l'app.
- Scan 25 en ligne, sans cache ni telechargement : gratuit sous 10 millions de transactions par an, puis 5 000 EUR HT par tranche entamee.
- Scan 25 avec cache et telechargement : 6 EUR HT (7,20 EUR TTC) par utilisateur et par an.

**A regler avant de vendre**
- Controle des droits cote serveur fait (TM-22, 14/12/2026). Achat dans l'app (TL-33).
- Serveurs publics Photon, Valhalla, Overpass avec des milliers d'utilisateurs, et trafic "raisonnable" demande par EOX pour le satellite (TL-9).
- Commission Garmin de 15 % non confirmee (MW-18).
- Cotisations BIC ou BNC et CFE a confirmer par un comptable.
