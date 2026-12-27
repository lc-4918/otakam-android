# Otakam - Spécification fonctionnelle

> Ce document décrit l'application **telle qu'elle est**. Il a d'abord décrit le périmètre v1 tel que
> défini au démarrage du projet ; ces intentions d'origine restent dans l'historique git, où elles sont
> plus utiles qu'en tête d'un document qu'on lit pour savoir ce que fait l'application aujourd'hui.

| Pour | Lire |
|---|---|
| se servir de l'application | [`README.fr.md`](README.fr.md) |
| la compiler, s'y repérer | [`DEVELOPER.md`](DEVELOPER.md) |
| comprendre **pourquoi** c'est ainsi | [`CONTEXT.md`](CONTEXT.md) |
| les fonds de carte en détail | [`BASEMAPS.md`](BASEMAPS.md) |
| ce que les tests verrouillent | [`TESTS.md`](TESTS.md) |
| la CI et les mises à jour | [`WORKFLOW.md`](WORKFLOW.md) |

## 1. Périmètre

Otakam garde des traces et des waypoints **sur le téléphone**, les affiche sur une carte avec un profil
altimétrique synchronisé, et sait travailler sans réseau.

Ce qu'elle fait :

- consulter des traces importées (carte + profil), rangées en dossiers ;
- importer GPX, GeoJSON, KML/KMZ ; exporter en GPX ou en GeoJSON ;
- afficher un large choix de cartes, y compris hors ligne, dont la carte Otakam, celle du départ ;
- télécharger une zone, ou les abords d'une trace, pour les emporter sans réseau ;
- décrire un point : adresse, distances, mesures le long d'une trace ;
- préparer un itinéraire par étapes, avec ou sans réseau, et le suivre sans l'enregistrer ;
- suivre une trace, avec un tableau de bord et une alerte d'éloignement ;
- enregistrer la trace parcourue, avec des pauses, et la ranger à sa fin dans la bibliothèque ;
- afficher les points d'intérêt autour des traces (hébergement, restauration, loisirs, services) ;
- avec un compte otakam.com, **facultatif**, retrouver ses traces sur le site et les publier (section 19).

Ce qu'elle n'est pas : un éditeur de tracé à la main. Sans compte, tout marche sauf ce que la section 19
réserve au compte ou au premium, et rien de la bibliothèque ne quitte le téléphone. Aucune télémétrie.

## 2. Pile technique

Kotlin, **Jetpack Compose** (Material 3), une seule `Activity`, pas de `NavHost`. Carte **MapLibre
Native**. Catalogue en **Room**, géométrie en fichiers. Profil altimétrique dessiné au `Canvas`.
Architecture dépôt -> ViewModel (`StateFlow`) -> écrans Compose. Détail dans
[`DEVELOPER.md`](DEVELOPER.md#7-architecture).

## 3. Modèle de données

```
FolderEntity(id, uuid, name, parentId?, sortKey, ...)   // arborescence, racine = parentId null
LayerEntity(id, uuid, name, folderId, link?, description?,
      source, geometryFile,                        // source : import | bundled | record (enregistrement)
      distance, ascent, descent, minEle, maxEle, movingTime?,
      hasZ, hasTime, hasLine, hasPoints,           // ce que la couche porte réellement
      visible, color, slopeColored, sortKey, west, south, east, north,
      routingProfile?, publicationId?)             // la discipline, et la copie publiée sur otakam.com
ProviderEntity(...)                                // cf. BASEMAPS.md
CompositeEntity(id, name, backgroundProviderId, foregroundProviderId, foregroundOpacity, ...)
SettingsEntity(...)                                // tous les réglages, une seule ligne
```

Les dossiers et les couches portent aussi ce que la synchronisation demande (section 19) : un identifiant
commun au téléphone et au site, une date de modification par champ, la révision du serveur, et la marque de ce
qui reste à envoyer ou à supprimer.

Une couche importée peut porter des traces **et** des points dans un même fichier (`hasLine` /
`hasPoints`) : c'est le fichier qui décide, pas l'application.

Chaque couche s'écrit en **trois fichiers** : la géométrie complète (référence pour l'export et
l'édition), un GeoJSON allégé pour le rendu, un profil précalculé pour le graphique. Le pourquoi est dans
[`CONTEXT.md`](CONTEXT.md#trois-fichiers-par-couche).

## 4. Fonds de carte

Registre éditable : adresse, clé, activation, cartes hybrides, sources locales. Voir
[`BASEMAPS.md`](BASEMAPS.md).

**La carte Otakam est celle du départ**, seule. Elle est gratuite, sans compte, dessinée pour la randonnée et
le vélo. Ensuite, l'application rouvre la dernière carte consultée.

**Le gestionnaire de cartes** s'ouvre par son bouton, en haut à droite, ou en glissant depuis le bord droit
(réglage). Sa page principale est la liste de l'utilisateur, en mosaïque ou en liste, dans l'ordre où les
cartes ont été ajoutées, qu'un appui long permet de changer. Le plus mène au catalogue et à ses trois onglets,
**En ligne** (Monde et Pays), **Hors ligne** et **Hybride**. Dans les deux présentations, toucher l'image ajoute
ou retire la carte, toucher le nom, marqué d'un petit « i », ouvre ses détails.

- **Hybride** : une carte posée sur une autre, avec son opacité. Une est livrée, décochée :
  Otakam avec les traces publiées.
- **Otakam traces** : une carte transparente du Monde, qui porte les traces publiées (section 19). Son nom se
  traduit, celui enregistré en base reste « Communauté ».

Le **relief** est un DEM converti en ombrage. Il s'allume et s'éteint d'un appui sur l'icône de montagne, en
tête du gestionnaire. La force de l'ombrage se règle dans sa fiche. Voir
[`CONTEXT.md`](CONTEXT.md#le-relief-nest-pas-un-fond).

## 5. Cartes hors ligne

- **Cache ambiant** MapLibre : les tuiles déjà consultées restent disponibles (taille réglable).
- **Zone téléchargée** : deux façons de dire ce qu'on emporte. Une **emprise rectangulaire** cadrée sur la
  carte, depuis l'onglet Hors ligne du gestionnaire. Ou **le long d'une trace**, depuis le menu de la trace, en
  entier ou sur une partie : seules les tuiles qui bordent la trace sont prises, sur une largeur réglable de
  chaque côté, et une trace qui revient sur elle-même ne fait pas retélécharger les mêmes. L'écran de
  configuration annonce la taille avant de lancer, et l'aperçu montre ce qui sera pris.
- **Nom proposé** : la commune du centre de la zone, ou `Carte AAAA-MM-JJ` en attendant et sans réseau. Un
  champ vide reprend ce nom.
- **Une carte en ligne** se télécharge dans un **MBTiles** produit par l'application, qui devient une carte
  locale. Certains services l'interdisent, l'application le dit et ne lance rien (`BulkDownloadPolicy`).
- **La carte Otakam** a son propre circuit : le serveur découpe la zone, toujours en rectangle même le long
  d'une trace, et l'envoie chiffrée. Une zone pèse **2 Go au plus**, premium ou non. Elle se lit **un mois**
  sans réseau, puis se rouvre dès que le téléphone repasse en ligne.
- **Limite au total** : 4 Go de cartes téléchargées hors premium, aucune avec. Les MBTiles importés ne comptent
  pas. Ce qui est déjà là reste, seul un nouveau téléchargement est refusé.
- **Importer un MBTiles** se fait dans le même onglet.
- Les traces, elles, sont toujours disponibles : elles vivent en base et en fichiers.

## 6. Import et rangement

- Bouton *Importer* : une fenêtre demande le dossier (existant ou nouveau) et la discipline, puis ouvre le
  sélecteur de fichiers. GPX, GeoJSON, KML et KMZ sont lus, plusieurs à la fois si l'on veut.
- **Ouvrir un fichier depuis ailleurs** : Otakam figure dans le "Ouvrir avec" et le "Partager vers" du
  téléphone pour un GPX, un KML, un KMZ ou un GeoJSON. Un fichier reçu par courriel, posé dans un
  gestionnaire de fichiers ou téléchargé par le navigateur s'importe donc sans passer par le bouton, et
  plusieurs d'un coup si l'on en partage plusieurs. Le chemin est ensuite le même que celui du bouton :
  l'application demande le dossier d'accueil, puis ouvre le menu sur l'import en cours - la couche arrive
  dans un dossier que rien à l'écran ne montrerait autrement. Renoncer au dossier renonce à l'import.
- Les **photos des waypoints GPX** (OruxMaps, OsmAnd, Locus, Garmin) sont citées par leur chemin. La fenêtre
  d'import en donne le nombre et propose de choisir leur dossier : elles y sont retrouvées par leur nom,
  sous-dossiers compris, et copiées dans le stockage de l'application. Aucune permission n'est demandée, et la
  trace s'importe aussi sans elles.
- **Altimétrie manquante** (activée par défaut, sans réglage dans l'application) : un fichier sans altitude en reçoit une, tirée
  d'un modèle de terrain - l'**IGN** sur la France (RGE ALTI, au mètre), **Terrain Tiles** ailleurs
  (tuiles d'altitude publiques, à 30 m environ). Aucune frontière n'est
  codée : on demande d'abord à l'IGN, qui répond lui-même là où il ne sait pas. Une trace est complétée
  **entièrement ou pas du tout** - un profil auquel il manque des points plongerait au niveau de la mer et
  fausserait le D+ ; les waypoints, eux, se complètent chacun pour son compte. Un échec (service muet,
  réseau absent) laisse la couche s'importer telle quelle, sans altitude. Pendant cette attente - la seule
  de l'import qui dépende du réseau - la ligne du dossier annonce **"Calcul de l'altimétrie"** au lieu de
  l'import : un import qui semble bloqué n'est alors qu'un import qui attend une réponse.
- Renommer, déplacer, supprimer dossiers et couches. Une action de dossier - l'oeil, la couleur commune,
  le cadrage - porte sur **tout** ce qu'il contient, sous-dossiers compris.
- **Exporter une couche**, l'enregistrer où l'on veut ou l'**envoyer** à une autre application (montre,
  messagerie). Le **GPX** est le format d'office, lu partout. Il emporte les liens des waypoints en `<link>` et
  leurs champs libres en `<extensions>` (espace de noms `https://otakam.com/gpx/1`), que l'import sait relire,
  mais pas les photos. Le mode expert propose aussi le **GeoJSON**, format de stockage de l'application, qui
  garde tous les champs mais pas les fichiers des photos. Un dossier s'exporte en une archive ZIP.
  **Un export qui échoue le dit** - fichier non écrit, aucune application capable de recevoir ce qu'on
  partage. Il ne laissait rien auparavant : ni fichier, ni message, un tap qui n'avait servi à rien. La
  pire des deux issues n'est pas de croire l'application cassée, c'est de croire le fichier écrit et de
  s'en apercevoir sur le terrain. La même règle vaut pour le téléchargement d'un parcours calculé et pour
  l'ouverture du site d'un point d'intérêt.
- **Retoucher une trace** : voir la section 6 bis. Ce ne sont pas des outils de dessin - ce sont les
  gestes qu'on fait sur un fichier reçu.

## 6 bis. Retoucher une trace

Les retouches vivent dans une **feuille en bas de l'écran**, ouverte par un bouton de la colonne de gauche,
**absent par défaut** : ses outils modifient des traces importées, et son mode détourne les appuis de la carte
(réglage, onglet Carte). Elles sont gratuites. On touche **d'abord la trace, puis l'outil**. Une retouche porte
sur un segment, parfois deux, et un segment se désigne du doigt : un menu d'arborescence n'a aucun moyen de dire
« celui-là, pas l'autre ». La trace choisie montre son sens, son départ et son arrivée. L'outil et la trace
restent choisis après une retouche, et **Terminer** ferme le mode.

- **Inverser** : le départ devient l'arrivée. Les heures de passage tombent, un temps qui recule n'étant pas une
  trace valide, et le message de fin le dit.
- **Couper** : des ciseaux glissent le long de la trace, **n'importe où** et pas seulement sur un sommet. Les deux
  morceaux se voient en deux couleurs, avec leur longueur, avant de toucher **Couper ici**. Le premier morceau
  reste dans la couche, le second devient sa voisine.
- **Joindre** : la trace la plus proche est proposée, une autre se choisit du doigt. La liaison se fait **en ligne
  droite** ou par un chemin de la **discipline** affichée (celle de la première trace, sinon celle des réglages, un
  nouvel appui ouvrant le menu des cinq), avec un aperçu en pointillés avant de confirmer. **Regrouper sans relier**, dans les trois points, réunit les deux segments
  dans la même couche. Les extrémités les plus proches sont raccordées, celui qui a été enregistré à l'envers
  étant retourné pour l'occasion.
- **Défaire** : la **dernière** retouche, y compris une couche créée ou supprimée, qui retrouve son identité. Un
  seul niveau : une retouche fautive se voit tout de suite, sur la carte.

## 7. Menu latéral

Le menu d'un dossier donne ses **statistiques** : nombre de couches et de traces, distance, D+, D- et durée,
**sous-dossiers compris** - comme l'oeil, la couleur et le cadrage, qui portent déjà sur tout ce qu'il
contient. La durée n'apparaît que si toutes ses traces sont horodatées : un total partiel serait plus petit
que le temps réellement passé.

L'arborescence des dossiers et des traces, pleine largeur, avec un interrupteur d'affichage par ligne. Ouverture
par bouton, par balayage, ou les deux (réglage, les deux par défaut). La loupe est en haut, la barre du bas porte
Importer, Nouveau dossier, le compte et les paramètres. Toucher une trace cadre la carte sur elle, toucher son
icône change sa couleur, un appui long déplace la ligne.

Le menu d'une trace, aux trois points : la voir sur la carte, la **suivre** (section 14 bis), ses statistiques,
télécharger la carte autour d'elle, la colorer selon la pente, la renommer, la déplacer, l'exporter, la partager,
la publier (section 19), la supprimer après confirmation. Sous son nom, les chiffres choisis dans les réglages,
distance et D+ par défaut.

La bande de geste du **balayage** occupe les 24 dp du bord gauche, mais **s'arrête au-dessus de la bande du
planificateur** : sur toute la hauteur, elle recouvrait le centre du bouton que l'en-tête posait alors
contre le bord gauche, et prenait le tap. Le doigt tombant rarement pile au milieu, le bouton répondait une
fois sur deux - le genre de défaut qu'on met sur le compte de sa propre maladresse. L'en-tête a depuis
rassemblé ses boutons à droite, mais l'exclusion reste : la bande porte des champs de saisie jusqu'au bord.

Un **champ de recherche** filtre les couches par leur nom, sans tenir compte de la casse ni des accents, et
sur un fragment quelconque du nom. Il remplace l'arbre par la liste à plat de ce qu'il trouve, plutôt que de
déplier les dossiers autour des résultats : une couche cherchée est une couche qu'on veut voir maintenant,
son rangement est justement ce qu'on ne voulait pas parcourir.

## 8. Carte et gestes

- **Tap** : sélectionne un marqueur, sinon une trace, sinon rien. L'interrogation se fait sur une boîte
  centrée sur le doigt, dont le rayon est réglable **séparément** pour les points et pour les traces : on
  ne vise pas une épingle comme on vise une ligne.
- Un marqueur est sélectionné **dès le lever du doigt**, sans attendre la confirmation du double-tap :
  c'est 300 ms de moins avant son infobulle. Les traces et le vide restent sur le chemin confirmé, pour
  qu'un double-tap de zoom n'ouvre pas un profil.
- **Appui long** sur un endroit quelconque : voir la section 12.
- Rotation activable, barre de statut transparente en option.
- Les boutons posés sur la carte ont un aspect (relief par défaut, ou aplat), une opacité et une **taille qui se
  règlent** en mode expert, du carré qui ne fait que la taille de l'icône au bouton Material plein, par défaut. Seul le carré dessiné change : la zone
  tactile reste aux 48 dp que Material impose, quel que soit le réglage.
- **Un bouton allumé se lit à la couleur de son dessin**, jamais à un aplat qui le distinguerait de ses
  voisins, et cette couleur est le bleu du repère de position - la même pour le GPS, la retouche et ses
  outils. L'accent du thème, un vert sombre, allumait un trait de 2 dp sans qu'on le remarque au-dessus
  d'une carte, là où ce bleu ne se confond avec aucun fond topographique.
- Le **repère de position** se choisit : une flèche de navigation pleine (par défaut), la même au trait, une puce
  à contour blanc, ou une croix traversante à cercle central. Chacun a sa couleur et sa taille d'origine,
  réglables. Les deux flèches visent le nord vrai, déclinaison magnétique corrigée, et tournent donc avec la
  carte. Le halo de l'imprécision reste dans tous les cas, à la couleur du symbole.
- Le bouton de **centrage automatique** n'apparaît que la localisation allumée. Carte décentrée, un appui la
  ramène sur la position. Carte centrée, un appui éteint ou rallume le centrage. Masqué dans les réglages, il n'y
  a plus de centrage automatique du tout : on ne pourrait plus l'éteindre depuis la carte.
- **Le repère ne vire plus au gris.** Il passait au gris au-delà de trente secondes sans mesure : l'idée
  était qu'un repère figé est visuellement identique à un repère juste. Mais un cycliste s'arrête - un col,
  un pique-nique, une réparation - et la couleur annonçait alors un doute qui n'existait pas, sur ce qui est
  le plus regardé de la carte. Le suivi arrêté, le repère s'efface (le réglage qui gardait en gris la
  dernière position mesurée a été retiré le 2026-11-18).
- **La flèche montre la direction du DÉPLACEMENT**, non l'orientation du téléphone. Elle tirait son cap de
  la boussole, si bien qu'elle tournait sur elle-même dès qu'on prenait l'appareil en main, et s'affichait
  de biais sur la trace suivie - un téléphone sur un guidon pointe où son support le tient. Le cap du GPS
  commande dès qu'on avance ; la boussole ne reprend qu'à l'arrêt, lissée, où elle est seule à dire quelque
  chose.
- **L'allumage de la localisation ne change jamais le zoom.** Il sautait à la position au zoom 15 : on
  regardait une vallée pour préparer la suite, on touchait le bouton pour se situer, et l'on se retrouvait
  au coin d'une rue. Le recentrage lui-même est un réglage, éteint par défaut - « où suis-je » et
  « emmène-moi » sont deux questions distinctes.
- **Le centrage automatique**, allumé par défaut, recentre la carte à chaque mesure, et se
  tait cinq secondes après chaque geste : regarder plus loin sur l'itinéraire est un besoin aussi réel que
  le suivi, et une carte qui revient sous les doigts est inutilisable. Trois choses le **suspendent**, parce
  qu'elles se servent de la carte ailleurs qu'à l'endroit où l'on se tient : la bande du planificateur
  **déployée**, le profil d'une trace ouvert, une infobulle ouverte. Aucune ne l'éteint - le suivi reprend
  en les fermant. La bande **réduite**, elle, ne suspend rien : c'est l'état dans lequel on roule en suivant
  un parcours calculé, et la carte doit alors suivre comme partout ailleurs.
- **Une rotation ne défait pas le suivi.** Le système recrée l'écran à chaque quart de tour, et la carte
  s'y replaçait comme à l'ouverture : sur le dernier cadrage enregistré, ou - faute de cadrage - sur
  l'emprise de toutes les couches, ce qui la faisait dézoomer. On décentrait la carte, on tournait l'écran,
  et elle sautait ailleurs. Le suivi allumé et le capteur en marche, elle se replace désormais **sur la
  position**, au zoom qu'on avait : la rotation n'est pas une demande de changer d'endroit ni d'échelle.
- **Les commandes se répartissent en coins.** En haut à gauche : le menu, la recherche de lieu, les points
  d'intérêt, la mesure et la retouche. En haut à droite : les cartes. En bas à droite, à portée du pouce : le
  centrage, le tableau de bord, l'enregistrement et le calcul d'itinéraire, ce dernier au plus près du coin. En
  bas à gauche : l'échelle graphique. Il n'y a plus de bouton de localisation : celle du téléphone en tient lieu.
- **L'échelle se décale, les boutons non.** L'échelle se range au-dessus de la consigne de saisie qui
  occupe le bas, et s'efface quand le profil ou la bande du planificateur y sont : c'est une lecture, elle
  doit rester lisible. Les boutons du coin bas-droit gardent leur place, à la barre de navigation près, et
  attendent sous le panneau qui les couvre : c'est une cible, elle doit rester où la main l'a laissée.

## 9. Profil altimétrique

- Synchronisé avec la carte dans les deux sens : un tap sur l'un place le curseur sur l'autre.
- **Zoom** sur une portion, aux doigts (écartement ou double-tap). Les totaux sont alors ceux de la portion.
- Le panneau d'une trace se tire par **crans** : le titre, les chiffres et le profil, ou tout. Une autre trace
  s'ouvre au même cran. Le profil cède la place aux **surfaces** ou aux **types de voies** (OpenStreetMap).
- **Lissage** réglable (1 à 100 m, 5 par défaut) avant calcul, pour les traces GPS à points espacés.
- **Échelle verticale** : 1 cm pour 300 m par défaut, une autre valeur, ou automatique (le profil remplit la
  hauteur, sans dresser une pente douce en muraille).
- Aire colorée par classe de pente quand la trace l'est sur la carte, avec sa légende, et infos du point courant configurables.
- Une trace sans altitude s'affiche quand même, et le dit.

## 10. Infobulles

- **Marqueur** : ses propriétés, éditables (titre, champs texte, lien, image, ajout de champs, suppression
  du point). Alias des clés GPX usuelles (`ele` avec son unité, `desc`, `cmt`) ; `sym` et `type` sont
  masqués mais conservés à l'enregistrement. Image de garde épinglable, affichée au-dessus du titre.
- **Placement** : automatique par défaut, du côté où la bulle tient sans couvrir le marqueur et en bougeant la
  carte le moins possible, ou l'une des 9 positions fixes autour du marqueur (mode expert). Quand une position
  fixe ne tient pas à l'écran, c'est la **carte** qui se décale : le marqueur ne bouge pas, et
  l'infobulle est bien là où elle a été réglée. La **pastille** d'un point d'intérêt, centrée sur le lieu, est
  dégagée elle aussi : la bulle s'écarte de son rayon. Seule la position fixe au centre la recouvre.
- Ce réglage vaut pour les marqueurs d'une couche, **non pour les infobulles du géocodage** (lieu cherché,
  point désigné par un appui long). Celles-ci se posent dans celui des quatre coins du point qui **déplace
  le moins la carte**, donc sans la déplacer du tout dès qu'un coin tient. Un marqueur est posé par
  l'utilisateur, qui sait ce qui l'entoure et veut retrouver sa bulle au même endroit ; un point désigné du
  doigt tombe n'importe où, souvent près d'un bord, et une position imposée y demanderait un recadrage à
  chaque fois. Le geste compte alors plus que l'habitude : la carte reste où elle est.
- Ce qui doit tenir à l'écran, c'est **l'épingle et la bulle** : l'épingle est posée par sa pointe sur le
  point et monte de sa hauteur au-dessus de lui, un appui long contre un bord la laisserait coupée. Deux
  cas n'ont pas de plus petit décalage qui vaille et sont donc **centrés** : le point hors de la carte (un
  lieu trouvé loin de la vue courante finirait collé à un bord) et l'ensemble trop grand pour l'écran.
- Ces deux infobulles restent **collées à leur épingle** pendant qu'on déplace la carte : leur position est
  recalculée à chaque image du geste, et non à la seule immobilisation - sinon la bulle restait sur place
  pendant que son épingle glissait, puis la rejoignait d'un saut. Seul son coin peut changer en route.
- Toutes les infobulles passent **au-dessus de l'échelle graphique** : une infobulle répond à ce qu'on
  vient de demander, l'échelle est là en permanence.
- L'adresse s'affiche d'un seul tenant tant qu'elle tient sur une ligne, sinon **un morceau par ligne** :
  l'intitulé, la voie, la commune. Les coupures sont choisies et non subies - laissées au retour à la
  ligne, elles sépareraient aussi bien un code postal de sa ville qu'un nom de voie en deux. Le géocodeur
  rend donc l'adresse en morceaux. Coller l'intitulé et la voie sur une même ligne économiserait une
  ligne, mais couperait la voie dès que le couple déborde - or c'est justement le cas où l'on replie.
  Tronquée quand même, l'adresse se relit en entier d'un appui long.
- La croix de fermeture est dans l'angle haut-droit, **par-dessus** le contenu et sans lui prendre de
  place : l'adresse dispose de toute la largeur. Une première ligne assez longue pour l'atteindre descend
  d'une bande et lui laisse le haut ; la croix ne recouvre donc jamais de texte, et la bulle ne grandit que
  dans ce cas.
- Taille de police, opacité et couleur de fond réglables, pour toutes.

## 11. Recherche de lieu / adresse

La recherche interroge un service en ligne, elle est donc **désactivée par défaut** et s'active dans
*Paramètres / Carte*. **Sans réseau**, ou si le service se tait, elle passe à l'index des lieux téléchargé avec
les zones de l'itinéraire hors ligne (section 14) : villes, hameaux, sommets, rues, sans numéros ni commerces. Le
service est **Photon**, choisi parmi les géocodeurs OSM
parce qu'il est conçu pour l'autocomplétion au clavier (Nominatim l'interdit dans sa politique d'usage) et
qu'il est **auto-hébergeable**. Son adresse est fixée par l'administration du site (section 15).

Le champ s'ouvre en haut de l'écran, du menu au bord droit, au-dessus du clavier, et les boutons du haut à
droite s'effacent pendant la recherche. Deux adresses de même libellé à moins de 20 km ne font qu'une ligne.

Les propositions mêlent **importance du lieu et proximité**. L'importance seule laissait passer devant un
homonyme d'un autre continent - l'orthographe collait, la notoriété faisait le reste - pendant que le lieu
cherché à vingt kilomètres attendait plus bas. Le biais de proximité de Photon, lui, fait l'inverse : il
remonte un hameau voisin devant la ville du même nom.

Le classement est donc **calculé dans l'application**, à partir de l'ordre rendu par le service : le rang
dit la notoriété, la distance s'y ajoute sur une **échelle logarithmique**. Cinq kilomètres contre quatre-
vingts ne change presque rien ; deux cents kilomètres contre neuf mille change tout. Une commune qui en
devance une autre d'un rang garde son avantage jusqu'à deux ou trois cents kilomètres ; l'homonyme
lointain, lui, perd cinq places et sort de l'écran. La référence est la **position GPS** quand elle est
connue, le **centre de la carte affichée** à défaut : on cherche un lieu autour de là où l'on est, et à
défaut autour de ce qu'on regarde - préparer une sortie depuis chez soi commence par amener la carte sur la
région.

La requête, elle, porte bien le centre : ce n'est pas lui qui classe, mais lui qui fait **entrer** les
lieux proches dans la liste des candidats - un hameau à dix kilomètres n'y figurerait jamais par sa seule
notoriété, et aucun classement ne rattrape ce qui n'a pas été renvoyé. Trois fois plus de candidats sont
demandés qu'il n'en sera affiché, le temps de les réordonner. Le classement final tient dans une fonction
pure, vérifiable sans réseau - comme la construction de l'URL et la lecture de la réponse.

Le lieu choisi se marque d'une épingle noire, avec un zoom minimal garanti (12) pour qu'il reste situable
depuis une vue à l'échelle d'un pays ; son infobulle en donne l'adresse, et rien de plus. Il entre aussi
dans l'**historique du planificateur** (section 14) : l'avoir cherché est déjà dire qu'il nous intéresse.

L'infobulle porte les **trois actions d'itinéraire** - départ, arrivée, étape de plus - les mêmes que celle
d'un point d'intérêt et celle d'un appui long. Chercher un lieu pour aller quelque part est le geste le plus
courant qui soit ; l'infobulle qui le trouvait ne savait pourtant rien en faire, et il fallait rouvrir le
planificateur pour y retaper ce qu'on avait sous les yeux.

## 12. Point quelconque de la carte (appui long)

Un appui long hors d'un marqueur pose une épingle et ouvre une infobulle qui répond à trois
questions : quelle adresse est là, à quelle distance elle est de la position GPS, et à quelle distance
elle est d'un second point désigné d'un tap.

**Une trace ne l'arrête pas.** Elle l'écartait, comme un marqueur, alors que rien n'attendait ce geste de
son côté : l'appui long sur un tracé ne produisait donc rien du tout, et il fallait viser à côté pour
obtenir l'adresse d'un col ou d'un croisement - c'est-à-dire précisément là où passe un sentier. Le tap,
lui, ouvre toujours le profil de la trace : les deux gestes ne se disputent rien. Un marqueur, en revanche,
reste écarté avec la même tolérance que le tap - son infobulle répond déjà de cet endroit-là.

L'adresse vient du **géocodage inverse** de Photon, servi par un chemin frère de la recherche (`/reverse`
là où celle-ci est `/api`) : même instance, même URL réglée. Ce géocodage-ci ne dépend pas de
l'interrupteur de la recherche - il n'y a pas de bouton à cacher, et rien ne part tant que le doigt ne
s'attarde pas.

L'adresse trouvée entre dans l'**historique du planificateur** (section 14), aux coordonnées **désignées**
et non à celles que rend le géocodeur : l'épingle est restée sur le point qu'on a montré, l'adresse n'en
est que le nom. Un point sans adresse - plein champ, forêt, lac - n'y entre pas : « 44.56, 6.08 » ne dirait
rien à personne trois jours plus tard.

L'infobulle se lit en deux temps, séparés d'un trait : **au-dessus** l'adresse, seule chose que le
géocodage sait dire de ce point ; **au-dessous** ce qu'on peut en faire - les deux mesures, puis les trois
actions d'itinéraire, cinq lignes d'un même gabarit, pictogramme et libellé. Les mesures ont longtemps été
deux boutons à bordure posés dans l'en-tête, du temps où elles y étaient seules ; elles s'y donnaient l'air
d'appartenir à la description du point, alors qu'elles demandent un calcul comme les autres. Le résultat
d'une mesure s'inscrit sous son libellé - à droite, il ne tiendrait pas, et la durée se coupait au milieu.

Les **trois actions d'itinéraire** sont offertes **même sans adresse** : le point
a des coordonnées, c'est tout ce qu'il faut pour y aller, et l'étape porte alors les coordonnées pour nom.
Un point au milieu d'un bois est une étape parfaitement légitime - c'est peut-être le départ du sentier -,
et n'accepter que les endroits qui ont une adresse reviendrait à ne planifier qu'en ville.

Les deux mesures donnent la **distance et la durée d'un itinéraire** suivant la voirie, non un vol
d'oiseau, pour l'une des cinq disciplines réglables : vélo de route, VTC, gravel, VTT, à pied. Le moteur
est fixé par l'administration du site, entre **Valhalla** et **BRouter**. Chacun garde **sa** propre URL de service, comme le
géocodeur a la sienne : basculer pour comparer ne fait donc pas perdre l'adresse de l'autre, et n'envoie
jamais la requête d'un moteur au serveur du voisin - une faute qui échouerait en silence.

Valhalla est le moteur d'origine : ses cinq disciplines sortent d'une seule instance via `bicycle_type`
(OSRM en exigerait cinq, GraphHopper n'a pas d'instance publique sans clé). Son modèle de coût est figé
dans son code, dont il n'expose qu'une poignée de curseurs - et c'est ce qui plafonne le résultat.
BRouter, lui, lit un **profil** envoyé avec la requête, un texte qui décrit le coût tag par tag :
l'application dépose celui de la discipline, réglé sur les trois préférences, et calcule sous
l'identifiant rendu. Il sait pour cette raison ce que l'autre ne peut pas dire - privilégier un sentier
de randonnée au marcheur - et rend l'altitude avec la géométrie, sans second appel.

**BRouter est le moteur par défaut**, non par préférence mais par mesure : à pied, Moulin-Neuf - Mirepoix
passe de 15 à 87 % de voies douces, la voie verte étant enfin empruntée. Valhalla reste offert d'un tap -
il calcule plus vite sur les longues distances, son graphe étant hiérarchique. Le réglage existe pour les
**comparer sur le terrain** : on demande la même chose aux deux, dans le même vocabulaire de disciplines
et de préférences, et l'on bascule sur le même trajet. L'itinéraire calculé est tracé sur la carte, sous les épingles et teinté par classe de
pente : sa géométrie arrive dans la même réponse que le total, encodée en polyligne.

Chaque discipline arrive avec ce qu'elle demande, réglable en trois questions - quelles voies, quel
relief, quel revêtement - mais déjà juste sans y toucher : le **vélo de route** reste sur la route et
c'est la seule à exiger le revêtu ; le **VTC** accepte les chemins et privilégie les voies vertes, sans
chercher le dénivelé ; le **gravel** accepte les chemins et le dénivelé et privilégie les chemins ; le
**VTT** privilégie les chemins plus fort que tous, et accepte le dénivelé ; la **marche** accepte les
chemins, y compris les sentiers de montagne, et le dénivelé - qui la raccourcit au lieu de l'allonger,
le détour évitant la côte coûtant plus cher que la côte.

Accepter les chemins n'est pas un détail de confort : c'est ce qui donne au vélo, dans le vocabulaire du
moteur, la monture capable d'emprunter les voies vertes françaises. Tracées pour la plupart sur d'anciennes
voies ferrées et déclarées gravillonnées dans OpenStreetMap, elles sont sinon fuies au profit de la
départementale qui les longe - le moteur y prêtant au cycliste une vitesse dérisoire.

La mesure depuis la position n'est proposée que le capteur allumé, et son origine est **figée** à la
première position reçue : la suivre lancerait une requête toutes les deux secondes.

## 13. Mesure d'une distance sur une trace

Un bouton de la carte, commandé par un réglage **désactivé par défaut**, ouvre une bande de consigne qui
demande deux points sur une trace affichée et rend la distance qui les sépare.

Cette mesure-ci ne demande **rien au réseau** : la distance suit le parcours de la trace déjà importée.
Elle se lit sur le **kilométrage cumulé des profils précalculés**, calculé sur la géométrie complète avant
décimation, et non sur la ligne allégée du rendu : la valeur est celle du parcours réel.

Chaque tap est rabattu sur son **projeté orthogonal** : il n'est pas nécessaire de viser la ligne au
pixel, et un tap au-delà d'un bout de trace se pose sur ce bout. Le second point est contraint au segment
du premier - mesurer suppose un parcours commun, et deux traces distinctes n'en offrent aucun.

Seules les traces **effectivement dessinées sous le doigt** sont lues, désignées par l'index de rendu de
la carte : lire le profil de toutes les couches visibles rendait l'attente proportionnelle à leur nombre,
alors que la réponse ne pouvait venir que d'une trace visible sous le tap.

**Le résultat est une feuille en bas de l'écran** : distance, durée, D+ et D-, à deux par ligne, et le profil de la
portion. La durée est celle des heures de passage quand la trace en porte, sinon une estimation marquée d'un `~`.
La portion se surligne sur la carte, les autres traces pâlissent. **A et B se glissent** le long de la trace,
*Inverser A et B* donne les chiffres dans l'autre sens, *Nouvelle mesure* recommence. La carte ne se décale que si
B ou la portion passaient sous la feuille, et ne zoome jamais d'elle-même vers l'avant.

Fermer retire tout. La mesure disparaît aussi si sa trace est masquée, ou si son réglage est coupé.

## 14. Planificateur d'itinéraire

Commandé par un réglage **allumé par défaut**, il ouvre une bande qui tient la liste des étapes -
au moins deux, jusqu'à 25, au-delà desquelles le moteur refuse la requête. Chaque étape est un lieu
cherché par son nom, ou **la position du porteur**, résolue au moment du calcul et non au moment du choix :
on pose ses étapes, puis on part de là où l'on est. Le parcours qui en part **ne se refait jamais tout
seul quand on avance ou qu'on s'en écarte** : il reste celui qu'on a choisi de suivre, et sa pastille reste au
point de départ du calcul. Rouvrir la bande, toucher le tracé ou relancer l'application ne le refont pas non
plus. Modifier les étapes, la
discipline ou les réglages de calcul le refait. Sans parcours affiché, rouvrir la bande retente le calcul.
En cas de panne - ni réseau, ni zone hors ligne -, un bouton rond **Actualiser** paraît dans l'en-tête et relance
le calcul.

Un **historique des lieux** est proposé au focus d'un champ d'étape vide, au même moment et au même
endroit que la position du porteur : jusqu'à **huit** endroits, le plus récent en tête. Il s'efface dès la
première frappe - ce qu'on tape prime toujours sur ce qu'on a fait hier, et deux listes superposées
au-dessus d'un clavier ne se lisent pas. Un lieu déjà posé ailleurs dans le trajet n'y figure pas : le
choisir donnerait deux étapes au même endroit, donc un tronçon de longueur nulle.

**Quatre gestes le remplissent**, et non la seule saisie d'étape : une étape retenue ici, un lieu trouvé
par la recherche (section 11), un point d'intérêt dont on a ouvert l'infobulle (section 14 ter), l'adresse
d'un appui long sur la carte (section 12). Tous disent la même chose - voilà un endroit qui intéresse celui
qui tient le téléphone - et un trajet se compose rarement dans la foulée : on regarde la carte, on
consulte, et c'est plus tard qu'on veut y aller. Réduire l'historique aux champs du planificateur, c'était
ne se souvenir que des trajets déjà faits, jamais de celui qu'on prépare.

Ce sont des **lieux**, jamais du texte frappé : ce qui entre là porte des coordonnées, et se repose donc
dans une étape sans redemander quoi que ce soit au géocodeur. Une saisie abandonnée en cours de frappe n'y
a rien à faire. L'historique survit à la fermeture de l'application (colonne `settings.plannerHistory`, une
ligne par lieu, séparateurs tabulés - une adresse porte toujours des virgules, jamais de tabulation).

**L'historique s'efface**, et c'est la contrepartie de son remplissage automatique : ce qui s'inscrit sans
qu'on le demande doit pouvoir se retirer. Une croix sur chaque proposition en retire le lieu ; *Paramètres /
Système / Cache* porte le compte des lieux retenus et le bouton qui vide tout. Une croix visible plutôt qu'un
appui long : un geste que rien n'annonce n'existe pas pour qui ne le connaît pas déjà. Sans confirmation -
huit lieux se reconstituent en une promenade, la demander serait du cérémonial.

Le plafond de huit est un compromis d'écran : la liste s'affiche sous un champ, au-dessus du clavier, et
au-delà elle chasserait de l'écran les propositions du géocodeur. Il était de cinq quand seules les saisies
d'étape le remplissaient ; les quatre sources l'épuisent bien plus vite - parcourir la carte avec la couche
des points d'intérêt allumée chassait cinq entrées en autant de taps.

Les étapes se réordonnent et se suppriment ; le parcours se recalcule à chaque changement, pour la
discipline réglée. Le résultat se dessine sur la carte et porte son propre profil altimétrique, avec le
même zoom et le même curseur que celui d'une trace.

**L'étape ajoutée depuis la carte se pose dans son segment.** Les trois infobulles (lieu trouvé, point
d'intérêt, appui long) portent un bouton « Ajouter l'étape » : la ligne ne s'ajoute pas au bout de la liste
mais entre les deux étapes consécutives dont la somme des distances au point est la plus courte. Le bouton
`+` de la bande, lui, insère toujours juste avant l'arrivée - on ajoute une étape pour passer quelque part
en chemin, pas pour changer de destination.

Une étape posée sur **la position du porteur** compte comme les autres : sa place vient de la dernière
position connue du système - celle qu'il tient déjà, de nos requêtes comme de celles des autres
applications -, lue **sans rien demander au capteur**, un geste sous le doigt ne pouvant pas attendre les
dix secondes d'un point neuf. Un point d'il y a un quart d'heure y suffit : on n'a pas traversé la France
entre-temps. Cette lecture-là est le pendant instantané de celle du calcul, qui elle peut attendre.

Et quand aucune position n'est connue du tout - autorisation refusée, localisation éteinte -, l'étape
**garde tout de même son rang** dans la chaîne : le segment qu'elle borne se juge sur son autre bout. La
retirer soudait ses deux voisines en un seul segment et rendait le premier segment du trajet
inatteignable : un point à trois kilomètres du départ se posait à l'autre bout du trajet.

**Trois échecs, trois messages.** Le moteur qui répond qu'il ne sait pas relier ces étapes-là dans cette
discipline dit « Aucun itinéraire » ; la position du porteur qu'aucun capteur ne rend dit qu'elle est
introuvable, et propose d'activer la localisation ou de choisir un point de départ ; le moteur qu'on n'a
pas pu joindre du tout - réseau absent, liaison coupée, délai dépassé - dit **« Problème de connexion
réseau »**, suivi d'un **« Réessayer »** qui redemande le même trajet tel quel. Les trois partageaient
naguère le premier message, qui envoie chercher la faute du côté du trajet : on change de discipline, on
déplace une étape, alors que dans deux cas sur trois la requête n'est jamais partie. Deux causes qui
appellent des gestes opposés ne peuvent pas partager un mot.

La bande **se réduit** pour rendre la carte entière - c'est le geste attendu quand on veut regarder le tracé
qu'on vient de calculer -, et se referme sur une feuille vierge : rouvrir le planificateur ne doit pas
ressortir le trajet précédent.

Réduite, elle ne pose **aucun bouton à elle** : c'est le bouton habituel du calcul d'itinéraire, au coin
bas-droit, qui reparaît et redéploie le trajet en cours. Elle posait auparavant son propre bouton au coin
bas-gauche pendant que l'autre s'effaçait, si bien qu'un itinéraire en cours en affichait un à chaque bout
de l'écran, sans que rien ne dise lequel faisait quoi. Le bouton passe au bleu tant qu'un trajet est en
cours, comme le suivi de position et la couche des points d'intérêt : il ne dit plus seulement « calculer
un itinéraire », il dit aussi « il y en a un rangé là-dessous ».

**Un trajet en cours ne se perd pas par accident.** L'en-tête portait deux boutons voisins et presque
identiques : un « Réduire » qui gardait tout, une croix qui fermait - donc effaçait - et qu'il fallait
protéger d'une question. Ils n'en font plus qu'un : la **croix range** la bande, comme le faisait le
chevron, et le seul geste qui efface est le bouton **« Réinitialiser »**, à sa gauche, qui rend une feuille
vierge sans fermer la bande. Il est dans le menu 3 points, et demande confirmation.

**Suivre**, à côté d'*Enregistrer*, part tout de suite sur l'itinéraire sans rien ajouter à la bibliothèque : la
bande se range, la carte se centre et le tableau de bord s'ouvre dessus (section 14 bis). Le menu 3 points porte
aussi l'export en GPX et le son de l'alerte.

**Sans réseau**, le calcul se fait sur le téléphone avec BRouter, à condition d'avoir téléchargé les zones de la
région (onglet Carte, sous le calcul d'itinéraire). C'est gratuit.

**Le retour Android** suit la même règle : bande déployée, il la range, et il s'arrête là. C'est le même
geste que celui qui quitte l'application, donc celui qu'on fait sans y penser. Croix comme retour ferment
quand même une bande **vide** : il n'y a rien à retrouver en la rangeant, et le bouton de la carte
s'allumerait pour une feuille que personne n'a écrite.

**Une rotation ne le perd pas non plus.** Le travail en cours de la carte - le trajet composé étape par
étape, la mesure dont le premier point vient d'être posé, l'emprise hors-ligne à moitié tracée, le mode
retouche - survit à un quart de tour du poignet. Il partait jusqu'ici avec l'activité, que le système
recrée à chaque changement d'orientation, et le contraste était devenu gênant : le retour Android
protégeait un itinéraire, pendant qu'un mouvement du poignet l'emportait sans un mot.

## 14 bis. Pendant la sortie

**Le suivi ne s'arrête pas avec l'écran.** Tant que la position est allumée, elle continue d'être reçue
l'écran éteint, l'application en arrière-plan, le téléphone en poche - c'est là que le suivi sert, et il
s'arrêtait jusqu'ici à la première mise en veille. Une **notification permanente** l'annonce, dit l'écart à
la trace suivie quand il y en a une, et porte un bouton d'arrêt. Android impose cette notification dès que le suivi tourne, application à l'écran comprise (sans
l'autorisation de localisation "toujours", qu'Otakam ne demande pas, et qui ne dispenserait pas de la
notification écran éteint). Elle est d'**importance basse** : un canal d'importance minimale, essayé en
v0.36 tant que l'application était à l'écran, est refusé par Android pour un service au premier plan, qui
le remonte en importance basse. Qui la veut plus discrète la minimise dans les réglages d'Android : un choix
de l'utilisateur est respecté. Une alerte de suivi interrompu passe sur son propre canal, qui sonne. Le suivi s'arrête aussi de lui-même si la localisation est éteinte dans le téléphone, ou si
l'application est balayée des tâches récentes : c'est une fonction de l'application, pas un agent qui lui
survit. **Sauf pendant un enregistrement de trace** : balayée, l'application laisse le suivi tourner, et la
notification dit "Enregistrement en cours".

**La veille survit à la mort du processus.** Android reprend sa mémoire quand il en manque, et tue
l'application même pendant une sortie - il relance ensuite le service, qui est fait pour cela. Le capteur
repartait donc, et la notification aussi ; mais la trace suivie, elle, vivait en mémoire et revenait à
rien : l'**alerte d'éloignement se retrouvait désarmée sans un mot**, téléphone en poche et notification
affichée. Elle est désormais gardée sur le disque et reprise au redémarrage, parcours du planificateur
compris. Elle n'y reste que le temps du suivi : l'arrêter l'efface, sans quoi un suivi arrêté à midi
reprendrait tout seul le soir.

**Garder l'écran allumé** est un réglage à part (onglet Système, éteint par défaut), et il ne sert plus à ce
qu'on croit : le suivi n'en a plus besoin pour vivre. Il sert à garder la carte **lisible** - téléphone sur
un guidon, consulté d'un coup d'oeil sans y toucher toutes les minutes. Le drapeau n'est posé que **pendant
le suivi** : allumer indéfiniment l'écran de qui consulte ses traces chez lui n'aurait aucun sens, et
l'écran se rendort dès que la position s'arrête.

Le point courant du profil se déplace **de façon continue** le long du parcours : il se pose entre deux
sommets, à l'endroit exact visé, et non d'échantillon en échantillon comme avant.

Une trace **sans horodatage** reçoit un temps de marche estimé, marqué d'un `~`, calculé d'après la pente
(fonction de Tobler) : cinq kilomètres de plat et cinq kilomètres de raide ne se marchent pas dans le même
temps, et c'est la question qu'on se pose devant une trace inconnue.

### Enregistrement de trace

**Un seul bouton, deux états**, dans la colonne du pouce, juste au-dessus du calcul d'itinéraire et sous le tableau de bord : il enregistre (rond
rouge plein, fond allumé), ou il n'enregistre pas (même rond, fond éteint).

- **En enregistrement**, un appui ouvre une **bulle** à deux boutons côte à côte, icône et libellé :
  **Pause** et **Terminer**. C'est la bulle des points d'intérêt en deux fois plus petite : elle sort du
  bouton, sa pointe le vise.
  - **Pause** referme la bulle et éteint le bouton. Rien n'est rangé : le parcours attend sur le disque, et
    reste dessiné sur la carte.
  - **Terminer** referme la bulle et ouvre la **boîte de fin** : le nom du parcours, pré-rempli, puis
    **Détails**, un accordéon qui déplie la discipline, le lissage des altitudes et le dossier de la
    bibliothèque (la racine par défaut, ou un dossier existant). "Enregistrer" range le
    parcours et termine l'enregistrement ; "Annuler" le laisse en pause.
- **En pause**, un appui ouvre la même bulle avec **Reprendre** et **Terminer**. Reprendre suit
  l'interrupteur *Système > Enregistrement > Continuer le même segment* : allumé (par défaut), un trait
  droit relie la pause à la reprise, et sa longueur compte ; éteint, la reprise ouvre un nouveau segment du
  même parcours, sans trait. Un nouveau parcours se commence en terminant celui-ci.
- **Sans enregistrement**, un appui démarre.
- **Nom proposé** : `Départ-Arrivée_AAAAMMJJ` (par exemple `Paris-Brest_20261117`), d'après la commune du
  premier et du dernier point et le jour du départ. Une boucle ne nomme sa commune qu'une fois ; sans
  commune, le nom est `Trace_AAAAMMJJ`, le mot suivant la langue de l'application. Un nom déjà pris dans le dossier reçoit `_2`, `_3`. La commune
  vient du géocodeur si la recherche de lieux est activée (il passe de lui-même à l'index hors ligne sans
  réseau), sinon du seul index hors ligne. `Trace_AAAAMMJJ` est là dès l'ouverture de la boîte, et le nom des
  communes le remplace quand il arrive, sauf si l'on a déjà touché au champ. Un champ vide reprend le nom proposé.
- **Discipline** : celle choisie dans la boîte (la discipline par défaut au départ), gardée sur la couche.
- **Points gardés** : précision de 30 m au plus, cinq mètres (ou la précision) depuis le point précédent du
  segment, temps croissant. Une position **mesurée** avant le démarrage ou la reprise est écartée - c'est la
  dernière position connue rendue à l'abonnement. Ce n'est pas l'âge à la réception qui compte : une salve
  livrée au réveil, quand l'économie d'énergie a coupé le GPS écran éteint, est du parcours.
- **Sauts impossibles**, pour la trace comme pour le compteur de la sortie : une position qu'on n'aurait pu
  atteindre qu'à plus de 120 km/h depuis la dernière position sûre (ou une fois et demie la vitesse mesurée par
  le capteur, en voiture ou en train) est écartée. Le temps écoulé compte, une reprise après une perte du
  signal est donc gardée. Des positions écartées qui s'accordent pendant 10 secondes sont reconnues : le
  compteur repart de là sans compter le saut, et la trace ouvre un nouveau segment.
- **Altitude** : celle du GPS. L'interrupteur *Lisser les altitudes sur le modèle numérique de terrain*, dans
  la boîte de fin, la remplace par celle de l'IGN en France, des Terrain Tiles ailleurs ; là où le service ne
  répond pas, l'altitude du GPS reste. Le choix fait devient celui proposé la fois suivante.
- **Sur la carte**, le parcours se dessine en direct, en rouge bordé de blanc, en enregistrement comme en
  pause. Une fois terminé, la couche rangée prend le relais.
- **Robustesse** : l'enregistrement s'écrit sur le disque au fil de l'eau (un point par ligne, en ajout
  seul). Repris après la mort du processus, il continue dans un nouveau segment : un trait droit
  remplacerait par sa corde ce qui a été parcouru entre-temps. "Arrêter" dans la notification met en pause,
  sans rien ranger. Un échec du rangement laisse le parcours en pause : "Terminer" se refait. Un parcours en
  pause rangé par la v0.36 (qui rangeait à chaque pause) se termine dans sa couche, réécrite en place.

### Tableau de bord et suivi

Le **tableau de bord** s'ouvre par son bouton, masqué par défaut (onglet Carte), ou par **Suivre**. Il ne demande
que la localisation du téléphone. Coupée, il mène au réglage d'Android.

- **Le compteur** de la sortie : vitesse, distance, durée en mouvement, D+, D- et son profil. *Réinitialiser*
  le remet à zéro.
- **La trace suivie**, dès qu'il y en a une : son nom, la distance, le dénivelé et le temps restants, et la place
  sur le profil. Le temps restant part de la vitesse **moyenne**, l'instantanée tombant à zéro à chaque arrêt.
- Le panneau se tire par crans, jusqu'à 70 % de l'écran. Les champs et leur taille se choisissent dans les réglages.

**Deux façons de suivre.** *Suivre*, dans le menu d'une trace ou le panneau de l'itinéraire, désigne la trace : le
tableau de bord s'ouvre dessus et donne la distance à faire pour la rejoindre tant qu'on en est loin. Ouvert par
son bouton, il **reconnaît seul** la trace affichée sur laquelle on se tient. Dans les deux cas, trois positions
de suite à moins de **30 m** suffisent, sans avoir à avancer. La plus proche l'emporte. Le sens de parcours se
déduit du déplacement et peut être inversé à la main. Une trace masquée n'est pas reconnue.

**L'itinéraire suivi se montre comme une trace suivie** : premier plan et reflet animé, dans sa couleur, sans les
marqueurs A, B ni les pastilles d'étapes. Revenir au panneau de calcul lui rend son aspect d'itinéraire, sans
arrêter le suivi.

### Alerte d'éloignement

Elle prévient quand on s'écarte de la trace suivie, écran éteint compris. Son interrupteur (onglet Carte,
**allumé par défaut**) commande la **cloche** du tableau de bord : éteint, la cloche disparaît et rien ne sonne.

- **Une trace reconnue toute seule** part cloche éteinte, et c'est un appui sur la cloche qui l'arme. Cloche
  éteinte, s'éloigner fait simplement lâcher la trace.
- **L'itinéraire calculé arme son alerte seul**, tableau de bord ouvert ou non. Au départ, aussitôt. Rejoint en
  plein milieu, après 100 m le long du trajet, pour ne pas sonner quand on ne fait que le croiser. Il passe avant
  les traces de la bibliothèque. Arrivé au bout, on le quitte sans alerte. Éteindre la cloche, ou « Arrêter »
  dans la notification, refuse l'alerte pour cet itinéraire-là.

Au-delà de l'**écart réglé** (50 m par défaut, de 20 à 500 m par pas de 10), une bannière rouge donne la distance
et le nom de la trace, par-dessus tout ce qui occupe le bas, et une notification fait de même écran éteint. Le
**son** et la **vibration**, éteints par défaut et indépendants, tournent **en boucle** tant qu'on n'a pas
répondu : une notification d'une seconde passe sous un vent de face. Le son est une sonnerie du téléphone, choisie
par le sélecteur du système, et suit le volume de la sonnerie. Il se règle aussi dans le menu 3 points de
l'itinéraire.

**Répondre**, c'est toucher la bannière, la notification ou *Taire*. Revenir sur la trace coupe aussi l'alerte.
Elle se lâche à 80 % de l'écart réglé : sans cette marge, une position qui oscille autour du seuil la
rallumerait toutes les deux secondes. Pour **allumer l'écran** et s'afficher par-dessus le verrouillage, elle a
besoin depuis Android 14 d'une autorisation que l'application propose d'ouvrir quand on allume le son. Le réveil de
l'écran n'est pas une réponse : la sonnerie continue.

## 14 ter. Points d'intérêt

Une couche de **points d'intérêt**, fonction **premium** ouverte par l'essai de 7 jours (section 19), se pose sur la
carte, tirée de **deux sources** : **DATAtourisme**, la
base publique française du tourisme (Licence Ouverte Etalab 2.0), et **OpenStreetMap** (licence ODbL), toutes
deux mentionnées sous l'interrupteur des points d'intérêt (onglet Carte).

**Qui répond, et où.** Hors de France, DATAtourisme n'a rien à dire : OpenStreetMap répond seul, pour toutes
les catégories cochées. En France, DATAtourisme garde **l'hébergement et les loisirs** - qu'il décrit mieux et
illustre de photos - et OpenStreetMap complète le groupe *pratique*, celui des services, **et la
restauration**. Le partage n'a rien d'arbitraire : sur un écran de carte autour de Grenoble, DATAtourisme rend
49 hôtels contre 38 à OSM, mais **zéro** point d'eau, zéro toilettes publiques, zéro aire de pique-nique et
zéro borne de recharge, là où OSM en porte plusieurs centaines. Sur le centre d'Albi, il rend **6 restaurants
contre 150**, et les six sont des hôtels : un restaurant de quartier n'est pas un objet touristique, il
n'entre dans cette base que s'il est adossé à un hébergement. Un même lieu connu des deux ne paraît qu'une
fois.

**Le complément se coupe.** Une requête OpenStreetMap est longue, et un réglage - *Compléter avec
OpenStreetMap* - rend la France à la base touristique seule, pour qui préfère une carte immédiate à une carte
complète. Il ne touche que le complément : hors de France, OpenStreetMap répond quoi qu'il arrive, faute de
quoi la couche serait vide sans que rien ne l'explique.

**Un lieu est ce qu'il est, pas ce qu'on a coché.** Un hôtel-restaurant est un hôtel, et ne s'affiche pas
sous le seul filtre "Restaurants" ; des toilettes publiques que la base classe aussi en camping-car restent
des toilettes, et disparaissent si l'on masque les toilettes. Les filtres décident de ce qu'on **voit**,
jamais de ce qu'un lieu **est** - faute de quoi la carte promet des restaurants et montre des hôtels.

Un lieu d'OpenStreetMap n'a **pas toujours de nom** - une fontaine ou des toilettes n'en portent presque
jamais - et son infobulle prend alors le nom de sa catégorie, au singulier. Son bouton n'apparaît sur
la carte que si un réglage l'y met - comme la recherche de lieu ou la mesure : c'est une commande qui
s'ajoute volontairement, et elle interroge un service tiers à chaque déplacement de carte.

**Des catégories en quatre groupes** - hébergement, restauration, loisirs, pratique - reprises du planificateur de
France Vélo Tourisme. Elles se cochent dans la **bulle du bouton**, sur la carte, par groupe ou une à une. Aucune
ne l'est au départ. L'oeil de la bulle masque les lieux sans perdre les choix, la corbeille les décoche tous. La
bulle allume aussi les **photos** de Wikimedia Commons, en France métropolitaine, avec auteur et licence.
Les lieux de baignade d'Espagne sont livrés avec l'application.

Chaque lieu est une **pastille ronde**, ou un marqueur en forme de goutte au choix (mode expert), à la couleur de son groupe et portant le pictogramme de
sa catégorie - une tente pour un camping, un panier pour un marché, une goutte pour un point d'eau. Un tap
ouvre son infobulle : sa **photo en image de garde** quand il en publie une dont la licence permet l'usage commercial (un lieu sur six environ), son
nom par-dessus sur fond blanc, cliquable vers son site s'il en a un, et le badge de sa catégorie. Un lieu de DATAtourisme cite
ensuite le crédit de sa photo, le producteur de sa fiche et la date de mise à jour. À l'autre
bout de cette ligne-là, le **"G" de Google Maps** mène à la fiche du lieu : ce que les deux bases ne disent
pas - les horaires du jour, le téléphone, les avis, la photo prise la semaine dernière - s'y trouve déjà, et
l'infobulle ne cherche pas à le reproduire. La recherche vise le **nom et la commune** plutôt que les seules
coordonnées, qui n'ouvriraient qu'une épingle posée au milieu de rien ; un lieu sans nom - une fontaine, des
toilettes - retombe faute de mieux sur ses coordonnées. La commune manque à la plupart des lieux d'OpenStreetMap :
elle est alors demandée au géocodeur au toucher du lien, 2,5 s au plus, même quand la recherche de lieux est
éteinte : seules partent les coordonnées de ce lieu public, jamais la position de l'utilisateur. Sans réponse, le lien ouvre les coordonnées
plutôt qu'un homonyme à l'autre bout du pays. La place à droite du badge était perdue, et le
bouton n'y coûte aucune hauteur à une bulle qui en manque. Puis les
**trois actions d'itinéraire** - définir comme point de départ, comme point d'arrivée, ajouter l'étape - qui
remplissent le planificateur et l'ouvrent. **Ouvrir l'infobulle suffit** à inscrire le lieu dans
l'historique du planificateur (section 14), sans attendre l'une des trois : on regarde d'abord, on compose
ensuite, parfois bien plus tard.

**Les sources sont interrogées en parallèle, et chacune s'affiche dès qu'elle répond.** DATAtourisme rend en
une seconde ; OpenStreetMap est découpé **par groupe** - hébergement, restauration, loisirs, pratique - et
chaque groupe part de son côté. Mesuré sur une ville dense : trois secondes pour les hôtels et les
restaurants, seize pour les loisirs, vingt-trois pour les services, là où une requête unique mettait trente
secondes sans rien montrer avant la fin. Le bouton de la couche porte l'attente : son pictogramme cède la
place à un rond qui tourne tant qu'une source travaille.

Le chargement suit la carte : les lieux de la **zone visible**, un demi-instant après le dernier geste, et
rien de redemandé tant que la vue reste dans ce qui a déjà été chargé. En deçà d'un certain zoom, rien n'est
demandé du tout - l'écran porterait des milliers de lieux dont le service ne rendrait qu'une poignée, prise
au hasard - et la carte le dit. **Au-dessus de ce zoom, si une source connaît plus de lieux qu'elle n'en
rend, la carte le dit aussi** : le taire donnait un affichage qui avait l'air juste et dont les marqueurs
changeaient d'un déplacement au suivant. Une emprise ainsi tronquée n'est **pas** retenue comme chargée :
tout geste la redemande, zoom compris - et c'est justement le zoom qui rend la réponse complète, puisqu'il
resserre le cadre. **Une emprise n'est d'ailleurs retenue que si le chargement va à son terme**, toutes
sources arrivées : les sources publient chacune à son arrivée, et retenir l'emprise sur la première laissait
la carte figée sur elle dès qu'un geste annulait le reste - à Albi, un dézoom suivi d'un zoom faisait
disparaître les restaurants sans retour. Une source qui **n'a pas répondu** met en revanche la zone au repos
une minute avant qu'on la redemande : sans ce frein, chaque geste relançait la requête que le service venait
de refuser, et il la refusait d'autant plus fort. **Ce message-là se tape**, et amène la carte au zoom minimum qui
charge, autour du centre courant : une consigne qu'on peut exécuter soi-même est une consigne de trop. Il
disparaît **dès que le zoom est suffisant**, sans attendre les points : le laisser pendant le chargement
faisait zoomer encore et encore, croyant n'être jamais assez près.
Il porte pour cette raison la couleur des commandes, là où les deux autres messages du même bandeau - pas
de réseau, points du cache - restent en texte ordinaire : ce sont des constats, que rien ni personne ne
lève d'un doigt. Ce qui a été vu une fois est **gardé une semaine** : sans réseau, la
couche montre les derniers points connus et l'annonce ; si elle ne connaît rien de cette zone, elle réclame
une connexion plutôt que de laisser croire à une région sans un seul café.

**Les lieux d'OpenStreetMap viennent d'abord du serveur Otakam**, préparés chaque mois pour toute l'Europe, les
Canaries et l'outre-mer français (`OsmPoiServer`). Les instances publiques ne servent que hors de cette zone, ou si le
serveur ne répond pas. Une cellule couverte et vide n'est pas une panne. Les attributs des voies d'une trace
viennent du même serveur, par les seuls numéros des voies (`WayTagsServer`) ; hors de cette zone, ceux de Valhalla les
remplacent, et la fenêtre les dit approximatifs. Overpass n'est plus interrogé pour elles.

**Quand l'instance publique d'OpenStreetMap refuse, une autre prend le relais.** Overpass rend des 504 en
rafale aux heures chargées, parfois plusieurs minutes durant, et il lui arrive de refuser la liaison tout
court : insister sur le même serveur ne mène alors nulle part. Le groupe *Manger* - que la base touristique
ne connaît qu'à travers les hôtels qui servent à manger, et qui vient donc d'OpenStreetMap - disparaissait
de la carte sans explication, pendant que l'hébergement, servi par l'autre source, restait là. Les instances
publiques sont donc essayées dans l'ordre private.coffee, maps.vk.com. overpass-api.de et openstreetmap.fr ne sont
jamais interrogées : la première exclut l'usage commercial, la seconde ne publie aucune condition. Une instance en échec passe après les autres
pendant 5 minutes, et n'est attendue que 12 secondes s'il en reste une derrière. Pendant la recherche, seul le rond du bouton
tourne, une minute au plus par vue : une cellule n'a que 30 secondes pour faire le tour des instances, et deux
échecs d'affilée arrêtent la recherche. La carte dit quand aucune n'a répondu.

**Le couloir des traces, et l'itinéraire avec elles.** Un réglage - *Distance maximale à une trace*, 5 km par
défaut, sans limite tout à droite - écarte
les lieux éloignés de tout ce que la carte montre comme parcours : on cherche où dormir et où manger **le
long du trajet**, pas au hasard d'une ville traversée. Le réglage gouverne la **requête** et pas seulement
l'affichage : à plusieurs centaines de kilomètres de toute trace, on interrogeait les deux services pour
tout jeter ensuite - la carte restait vide, ce qui est l'effet voulu, mais on avait payé le chargement.
L'écran dit alors pourquoi il ne montre rien, faute de quoi le réglage se lirait comme une panne.

**Le parcours du planificateur compte comme une trace**, et c'est même le cas principal : on prépare un
trajet, on veut voir ce qu'il longe, et ce trajet-là n'est pas encore une couche - il ne le devient qu'en
l'enregistrant. Sans lui, la carte restait vide au-dessus de l'itinéraire qu'on venait de calculer, à moins
d'avoir par chance une trace importée dans les parages. Ses sommets sont décimés pour ce seul usage : le
couloir se mesure en kilomètres, un sommet tous les cent mètres y répond aussi bien qu'un sommet tous les
cinq, et le filtre compare chaque lieu à chaque sommet.

**Ce que le couloir a écarté se redemande dès qu'il change.** L'emprise écartée est retenue comme chargée -
il n'y a rien à redemander tant que rien ne bouge - mais afficher une trace qui passe par là, ou élargir la
distance, lève cette marque. Sans cela, le geste qui devait ramener les points restait sans effet : le
chargement se croyait fait, et il fallait relancer l'application.

**Une zone téléchargée hors ligne peut emporter ses lieux** avec ses tuiles, par une case de l'écran de
configuration - présente seulement si la couche est allumée, cochée d'office si elle l'est. C'est ce qui
manquait pour tenir la promesse du hors-ligne : le cache ordinaire ne retient que ce qu'on a survolé
**connecté**, si bien que la couche était vide précisément là où l'on n'était jamais allé avec du signal -
l'endroit où elle sert le plus. Chercher un point d'eau à 18 h dans une vallée sans réseau est exactement le
cas d'usage.

**Le cache se vide à la demande**, dans *Paramètres / Système / Cache* : il porte le compte des
lieux retenus et la corbeille qui les efface. C'est ce qui manquait quand une source rend une fiche fausse -
rien ne permettait alors de la forcer à redemander, et il fallait attendre la semaine de péremption. Les
lieux **emportés** avec une zone hors ligne, eux, ne sont pas touchés, et l'écran le dit : un cache se refait
tout seul à la première zone survolée avec du réseau, une provision non.

Ces lieux-là sont **marqués** et échappent au ménage hebdomadaire : une zone emportée pour un séjour de
quinze jours se viderait sinon au huitième, sans réseau pour la refaire. Le semis a lieu après les tuiles et
seulement si elles ont abouti ; s'il échoue, la carte reste acquise et l'écran de fin le dit en une ligne,
sans se transformer en erreur.

## 15. Réglages

Les paramètres ont deux onglets, **Carte** et **Système**, et un troisième, **Profil**, une fois connecté (section
19). Le **logo Otakam**, en haut à droite, ouvre un menu : Visites guidées, Aide, Bug ou suggestion, À propos.

- L'**aide** est en ligne, sur `https://otakam.com/help/android/`, en cinq langues.
- **Bug ou suggestion** envoie un titre, une description et jusqu'à 4 captures, sans compte. Le message devient une
  issue publique du dépôt GitHub. Un bug joint les réglages, moins ceux qui sont personnels.

Le **mode expert**, gratuit et éteint par défaut, s'allume en tête de l'onglet Système. Il ajoute les réglages
marqués ci-dessous « expert ». L'éteindre les cache et garde leurs valeurs.

Une ligne d'accordéon porte un chevron, un appui l'ouvre ou la ferme. Le calcul d'itinéraire, le tableau de bord,
l'alerte et les points d'intérêt portent en plus un interrupteur : éteinte, la ligne s'allume et s'ouvre d'un appui.
Le contenu d'un accordéon est en retrait sous la ligne qui l'ouvre. Un « i » explique un réglage.

- **Carte** :
  - Un interrupteur par bouton de la carte : calcul d'itinéraire (sous lui, la discipline par défaut,
    l'itinéraire hors ligne, la coloration selon la pente et, expert, les numéros des étapes), enregistrement,
    tableau de bord (ses champs et leur taille), recherche de lieu, mesure, retouche.
  - Le bouton de centrage automatique, le symbole de position (dessin, couleur, taille) et l'alerte d'éloignement.
  - Les points d'intérêt (la distance aux traces et, expert, le complément OpenStreetMap). Hors premium, ils sont
    dans une **zone à contour doré**, avec la présentation du premium.
  - Expert : échelle, rotation, dessin des traces (largeur, chevrons du sens, simplification), recentrage à
    l'allumage de la localisation, symbole des points d'intérêt, style des infobulles, profil altimétrique.
- **Système** : mode expert, écran allumé, barre de statut, thème, langue, accès au menu latéral et aux cartes,
  vibration à la sélection, chiffres sous les traces de la bibliothèque, cache, sauvegarde et restauration, mises
  à jour, remise à zéro. Expert : unités, boutons de la carte, tolérance de tap, reprise d'un enregistrement dans
  le même segment, dossiers.

**Valeurs par défaut** d'une installation neuve :

| Réglage | Au départ |
|---|---|
| Boutons affichés | menu, cartes, calcul d'itinéraire, enregistrement, centrage automatique |
| Boutons masqués | recherche de lieu, tableau de bord, points d'intérêt, mesure, retouche |
| Carte | Otakam, sans ombrage du relief |
| Thème | clair |
| Accès au menu et aux cartes | bouton et glissement |
| Discipline | VTC |
| Alerte d'éloignement | allumée, 50 m, sans son ni vibration |
| Points d'intérêt | aucune catégorie cochée, à 5 km des traces au plus |
| Écran allumé, rotation, coloration de l'itinéraire selon la pente | éteints |
| Vibration à la sélection, échelle graphique | allumées |
| Mises à jour | automatiques |

La page « Vos boutons sur la carte » du premier lancement propose d'allumer les cinq boutons masqués.

**Certains réglages ne sont plus dans l'application** : les préférences du calcul par discipline, le moteur
d'itinéraire, les adresses des services, les largeurs et l'opacité du gestionnaire de cartes. L'administration du
site les fixe dans `app/src/main/assets/mobile-settings.json`, livré avec chaque version.

Tout tient dans une seule ligne de base, écrite à chaque changement.

## 16. Mises à jour

L'application lit un manifeste publié par sa propre CI, compare les versions, puis télécharge et lance
l'installation. Réglable en automatique ou manuel. Détail dans
[`WORKFLOW.md`](WORKFLOW.md#6-mises-à-jour-automatiques).

## 17. Langues

Interface en français, anglais, allemand, espagnol, catalan, basque, italien et portugais. La langue se
choisit dans les réglages, indépendamment de celle du système.

## 18. Premier lancement et visites guidées

Une installation neuve s'ouvre sur un accueil en trois pages. Il revient une fois à chaque nouvelle version installée,
pour tout le monde, connecté et premium compris, avec deux pages seulement : le compte et les visites guidées.

1. **Le compte**, sur une photo en plein écran : *Continuer avec Google*, *Créer un compte* (sur le site),
   *J'ai déjà un compte*, *Continuer sans compte*. Le voile sombre suit la hauteur du texte. Connecté, une carte
   remplace le formulaire : l'en-tête de l'onglet Profil (photo, initiale, pseudonyme, puce Premium), puis *Continuer*.
2. **Vos boutons sur la carte** : un interrupteur pour chacun des cinq boutons masqués. Rien ne s'écrit avant
   *Continuer*. Installation neuve seulement.
3. **Par où commencer ?** : les visites guidées de l'essentiel, *Voir les 11 visites*, *Aller à la carte*. Une phrase y dit
   ce qu'est une visite guidée et à quoi elle sert.

À l'installation neuve seulement, *Aller à la carte* enchaîne sur une mini-visite de trois étapes, qui montre où retrouver les autres : le menu, le
bouton des paramètres, puis le logo Otakam. Elle n'est pas dans la liste et n'a pas de fenêtre de fin.

La carte ne s'ouvre qu'ensuite, et avec elle la demande de localisation. Si une visite est choisie, cette demande
attend sa fin. Un fichier ouvert depuis une autre application passe d'abord : l'accueil est alors reporté au
lancement suivant. Quitté en route, il revient aussi au lancement suivant.

Dans les réglages, *Visites guidées*, au menu du logo, ouvre la même page « Par où commencer ? » en fenêtre.

L'essentiel, dans l'ordre : personnalisation de l'application, changer de carte, bibliothèque, calculer un itinéraire,
enregistrement, suivre une trace. La visite de l'enregistrement n'en démarre aucun : bouton, parcours en rouge, bulle et
fenêtre de fin sont ceux d'un exemple. Celle de la personnalisation montre tous les boutons de la carte, même masqués,
puis demande s'il faut personnaliser ou revenir à la carte, ce qui termine la visite. La suite ouvre les vrais
paramètres (boutons, accès au menu latéral et aux cartes, écran allumé, barre de statut, statistiques des traces) : c'est la seule dont
les changements sont conservés.

## 19. Compte, premium et publication

### Compte

Facultatif et gratuit, c'est celui du site otakam.com. Il s'ouvre depuis l'accueil ou la barre du bas de la
bibliothèque, avec Google ou une adresse e-mail. L'inscription par e-mail se fait sur le site et demande d'ouvrir
un lien. L'onglet **Profil** change le pseudonyme, l'adresse et le mot de passe, télécharge les données du compte
en archive ZIP, déconnecte et supprime le compte. La suppression efface ce que garde le serveur, pas les traces du
téléphone.

### Premium

| Fonction | Sans premium | Avec premium |
|---|---|---|
| Points d'intérêt | essai de 7 jours | oui |
| Traces synchronisées avec otakam.com | non | oui |
| Publication d'une trace | non | oui |
| Cartes téléchargées | 4 Go au total | sans limite au total |

Tout le reste est gratuit : calcul d'itinéraire avec ou sans réseau, suivi, alerte, enregistrement, recherche,
mesure, retouche, mode expert.

Un appui sur une fonction premium présente l'offre. **L'essai** se lance de là, une seule fois par compte, et c'est
le serveur qui le tient. À sa fin, la fonction se referme et rien n'est effacé.

### Synchronisation des traces

Les dossiers et les traces, avec leurs waypoints et leurs photos, sont les mêmes sur le téléphone et sur le site.

- Un passage a lieu à la connexion et au démarrage, 10 secondes après une modification, et toutes les 6 heures.
  WorkManager attend le réseau, ou le Wi-Fi seul si on le demande. Le bouton *Synchroniser*, au bout de la ligne *Dernière synchronisation*, passe outre ce choix.
- Le téléphone envoie d'abord, puis lit. En cas de conflit, le serveur tranche **champ par champ**, le plus récent
  gagne, et une suppression l'emporte sur une modification.
- Les photos partent réduites à 2048 pixels.
- À la déconnexion, on garde les traces sur le téléphone ou on les efface. À la fin du premium, les échanges
  s'arrêtent et rien n'est effacé.

### Publication

*Publier sur otakam.com*, au menu d'une trace, demande un nom, une description, une discipline et l'accord sur la
licence **CC BY-SA 4.0**. Seule la ligne part : ni heures de passage, ni waypoints, ni photos. La trace est
publiée **entière**, et la fenêtre avertit que le départ et l'arrivée seront visibles de tous. Le menu permet
ensuite de mettre à jour la publication ou de la retirer.

Les traces publiées se voient sur la carte **Otakam traces**, gratuite. Toucher l'une d'elles ouvre sa fiche :
l'ajouter à sa bibliothèque, ouvrir sa page du site, ou la signaler, ce qui demande un compte. Le signalement peut
viser l'auteur. **Masquer cet auteur**, sans compte, retire toutes ses traces de la carte (Google l'exige pour du contenu
publié par d'autres). L'auteur est reconnu à un identifiant fixe tiré au
hasard (`authorId`), pas à son pseudonyme, qu'il peut changer. Le choix reste sur le téléphone, et l'onglet Système des
paramètres liste les auteurs masqués pour les réafficher. La réinitialisation des réglages ne les réaffiche pas.
