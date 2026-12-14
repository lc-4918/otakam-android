# Modele payant et rentabilite

Maquette (privee) : https://claude.ai/artifact/Y5VvkeDBepbv7ytaiDSz3V

**Decisions de Luc (08/12/2026, toujours valables)**
- Android et iOS gratuites pour l'essentiel, avec un abonnement vendu dans l'app. Remplace "iOS payante au telechargement".
- Aucune fonctionnalite payante sur le site.
- Mac mini etale sur 4 ans.
- Fond de plan sur une zone reduite pour commencer : France metropolitaine avec une bande frontaliere (Alpes suisses et italiennes, Pyrenees espagnoles). Publie le 14/12/2026 (TM-23) : 4,6 Go, plus les courbes de niveau de l'Europe (16 Go).

**Decisions de Luc (14/12/2026), qui remplacent "fond reserve aux abonnes sans essai"**
- Abonnement a l'annee a 9,99 EUR, ou au mois.
- Option Scan 25 hors ligne vendue a part : elle paie la licence de l'IGN. Sans elle, le Scan 25 reste en ligne seulement, sans cache ni telechargement (cela revient sur le refus du 08/12/2026 de bloquer son hors ligne).
- App montre en achat unique chez Garmin (Garmin Pay), envoi du fond Otakam compris, sans essai.
- Synchronisation : abonnement, sans essai. Quand le droit prend fin, la synchro s'arrete et rien n'est efface.

**Les essais (14/12/2026)**
- Fond Otakam, courbes de niveau et leur version hors ligne : 7 jours, une fois par appareil. C'est la personne qui lance l'essai, par un bouton "Essayer 7 jours".
- Avant l'essai, l'app montre une page d'apercu du fond Otakam (captures et bouton "Essayer 7 jours"), pas le fond lui-meme.
- Apres l'essai, sans abonnement, il ne reste rien du fond Otakam dans l'app : retour aux fonds libres, les zones hors ligne ne se lisent plus.
- App montre : pas d'essai. Garmin Pay n'en propose pas, seulement un remboursement sous 48 heures (forum Garmin, fil 436796, sans reponse officielle). Luc a choisi le 14/12/2026 de vendre par Garmin Pay sans essai, avec une fiche de boutique soignee (captures, description), plutot qu'un essai gere par notre serveur ou KiezelPay.
- Sans essai : l'app montre (voir plus haut), la synchronisation (le serveur garde les donnees apres la fin du droit) et l'option Scan 25 (la licence IGN se paie pour chaque utilisateur de l'annee, meme d'un essai). Le Scan 25 en ligne, gratuit, en donne deja l'apercu.
- Le verrou doit tenir face a une app modifiee : tout se decide sur le serveur (TM-22).

**Ce que couvre chaque formule**
- Abonnement (annee ou mois) : fond de plan Otakam dans l'app, courbes de niveau, leur version hors ligne, synchronisation du compte entre l'app et le site. Sauvegarde en ligne plus tard.
- Option Scan 25 : Scan 25 en cache et hors ligne.
- App montre : achat unique.
- Gratuit : import, suivi, alerte, enregistrement, calcul d'itineraire, fonds libres, Scan 25 en ligne sans cache, index de lieux et de photos, tout le site.

**Hypotheses de calcul, a regler dans la maquette**
- Prix mensuel 1,49 EUR. 30 % des abonnes paient au mois, 5 mois par an (la saison de rando).
- Option Scan 25 a 14,99 EUR par an, prise par 10 % des abonnes. En dessous de 13,24 EUR, elle perd de l'argent.
- App montre a 4,99 EUR.
- 40 % des utilisateurs lancent l'essai, 8 % des essais deviennent abonnes, soit 3,2 % des utilisateurs.
- Il reste par abonne et par an : 5,43 EUR a l'annee, 4,05 EUR au mois, 0,95 EUR de plus par option Scan 25. En moyenne 5,12 EUR.

**Depenses par an (abonnes pour rembourser chacune, a 5,12 EUR nets)**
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

**Bareme IGN (decision 2021-295, validite en 2026 a confirmer)**
- Scan 25 en ligne, sans cache ni telechargement : gratuit sous 10 millions de transactions par an, puis 5 000 EUR HT par tranche entamee.
- Scan 25 avec cache et telechargement : 6 EUR HT (7,20 EUR TTC) par utilisateur et par an. D'ou l'option a part, sans essai.

**A regler avant de vendre**
- Controle des droits et acces au fond cote serveur, essai compris (TM-22). Achat dans l'app (TL-33).
- Licences Scan 25, Google et Mapbox, et serveurs publics Photon, Valhalla, Overpass avec des milliers d'utilisateurs (TL-9, MW-11).
- Commission Garmin de 15 % non confirmee (MW-18).
- Cotisations BIC ou BNC et CFE a confirmer par un comptable.
