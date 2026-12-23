# Trouver un lieu

Chercher une adresse, interroger un point de la carte et voir ce qu'il y a autour de votre trace.

## Chercher un lieu ou une adresse {#search}

1. Touchez la loupe. Si elle n'est pas sur la carte, allumez {{settings_sw_geocoding}} dans {{settings_title}}, onglet {{settings_tab_map}}.
2. Tapez un nom ou une adresse dans le champ en haut de l'écran, puis choisissez un résultat.

La carte se place sur le lieu et une infobulle s'ouvre. Sans Internet, la recherche trouve les lieux des [régions téléchargées](planner#offline) pour l'itinéraire.

![Les résultats](places-search)
![Le lieu trouvé](places-result)

## Que faire d'un lieu {#actions}

L'infobulle propose :

- {{poi_set_start}}, {{poi_set_end}} ou {{poi_add_step}} : place le lieu dans l'[itinéraire](planner).
- {{geocode_distance_from_position}} : la distance par les chemins depuis l'endroit où vous êtes.
- {{geocode_distance_from_point}} : la même chose depuis un point que vous touchez sur la carte.

Les deux distances sont proposées après un [appui long](#longpress) et pour un [point d'intérêt](#poi), pas pour un résultat de recherche.

## Interroger un point de la carte {#longpress}

Appuyez longuement n'importe où. Une épingle se pose et l'infobulle donne l'adresse la plus proche, avec les mêmes actions. Vous pouvez ainsi aller vers un endroit qui n'a pas de nom.

![Un appui long](places-longpress)

## Les points d'intérêt {#poi premium}

Ils montrent les lieux utiles : campings, gîtes, restaurants, commerces, points d'eau, toilettes, lieux de baignade, gares, réparateurs de vélos et d'autres.

1. Touchez le bouton {{poi_layer_title}}. S'il n'est pas sur la carte, allumez-le dans {{settings_title}}, onglet {{settings_tab_map}}.
2. Choisissez ce que vous voulez voir, par groupe ou lieu par lieu.
3. Rapprochez-vous assez : de trop loin, la carte vous propose de zoomer.
4. Touchez un lieu pour ouvrir sa fiche.

En France, une partie des lieux vient de DATAtourisme. Leur fiche indique l'organisme qui les a décrits, la date de mise à jour et le crédit de la photo.

L'oeil masque les lieux sans perdre vos choix. La corbeille les décoche tous.

> Cette fonction est réservée au premium. Vous pouvez l'[essayer pendant 7 jours](account#trial).

![Le choix des lieux](poi-filter)
![Les lieux sur la carte](poi-map)
![La fiche d'un lieu](poi-bubble)

## Seulement près de mes traces {#corridor premium}

Quand des traces ou un itinéraire sont affichés, Otakam ne cherche que les lieux proches. La distance est de 5 kilomètres au départ. Changez-la dans {{settings_title}}, onglet {{settings_tab_map}}, sous {{settings_sw_poi}}. Tout à droite, il n'y a plus de limite.

## Des photos sur la carte {#photos premium}

Dans la liste des points d'intérêt, {{poi_photos}} affiche des photos prises en France métropolitaine. Elles viennent de Wikimedia Commons. L'auteur et la licence sont écrits sous chaque photo.

## Les lieux sans réseau {#poi-offline premium}

- Les lieux déjà vus restent disponibles une semaine.
- Au moment de [télécharger une carte](maps#offline), {{offline_config_pois_label}} garde ceux de la zone aussi longtemps que la carte.
