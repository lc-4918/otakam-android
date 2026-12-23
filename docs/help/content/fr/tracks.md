# Consulter une trace

Le profil, les surfaces, les waypoints et la mesure d'une distance.

## Voir le profil {#profile}

Touchez une trace sur la carte. Son panneau s'ouvre en bas de l'écran avec la distance, le dénivelé et le profil.

- Glissez le doigt sur le profil : un repère se déplace sur la carte, avec la distance, l'altitude et la pente à cet endroit.
- Tirez la poignée du panneau vers le haut ou vers le bas pour en voir plus ou moins.
- Touchez une autre trace pour changer de profil.

Les statistiques de la trace et celles du point sous le doigt sont personnalisables : choisissez celles à afficher parmi la distance, le dénivelé, la durée, l'altitude ou la pente. En [mode expert](settings#expert), ouvrez {{settings_title}}, onglet {{settings_tab_map}}, partie [{{settings_group_elevation_profile}}](settings#profile-settings).

![Le panneau d'une trace](track-profile)
![Un point du profil](track-cursor)

## Agrandir une partie du profil {#zoom}

Écartez deux doigts sur le profil. La distance et le dénivelé affichés sont alors ceux de la partie visible. Le bouton {{content_desc_profile_zoom_expand}} revient à la trace entière.

![Une partie du profil](track-zoom)

## Surfaces et types de voies {#details}

Dans le panneau de la trace, ouvrez la liste à côté du nom de la vue pour remplacer le profil par les {{planner_details_surfaces}} ou les {{planner_details_ways}}. Vous savez ainsi quelle part de la trace est goudronnée, et si elle suit des routes, des pistes ou des sentiers.

Ces informations viennent d'OpenStreetMap. La première recherche demande Internet.

![Les surfaces d'une trace](track-details)

## Les statistiques complètes {#stats}

Dans la bibliothèque, ouvrez le menu de la trace et touchez {{action_folder_stats}}. Une seule fenêtre réunit la distance, le dénivelé, la date, le profil, les surfaces et les types de voies.

![Les statistiques d'une trace](library-track-stats)

## Les waypoints {#waypoints}

Un waypoint marque un lieu de la trace : une source, un refuge, un carrefour. Il vient du fichier importé.

1. Touchez le waypoint sur la carte. Son infobulle montre ce qu'il contient.
2. Touchez le crayon pour le modifier.
3. {{action_add_field}} ajoute un texte, un lien ou une image.
4. Touchez {{action_save}}.

{{action_pin_image}} place une photo en haut de l'infobulle. La corbeille supprime le waypoint après confirmation.

![Un waypoint](waypoint-bubble)
![La fiche d'un waypoint](waypoint-editor)

## Mesurer une distance {#measure}

Cette fonction mesure entre deux points d'une même trace.

1. Touchez le bouton {{measure_title}}. S'il n'est pas sur la carte, allumez {{settings_sw_measure}} dans {{settings_title}}, onglet {{settings_tab_map}}.
2. Touchez le départ sur la trace, puis l'arrivée.
3. La distance, le dénivelé et le profil entre les deux points s'affichent.

Faites glisser A ou B le long de la trace pour ajuster. {{measure_swap}} donne les chiffres dans l'autre sens. {{measure_new}} recommence.

![Le choix du départ](measure-start)
![Le résultat](measure-result)
