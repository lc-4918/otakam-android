# Paramètres

Tous les réglages, onglet par onglet. Ouvrez la bibliothèque, puis touchez la roue en bas à droite.

## Trouver un réglage {#find}

- **{{settings_tab_map}}** : les boutons, votre position, l'alerte et les points d'intérêt.
- **{{settings_tab_general}}** : la langue, le thème, le stockage, la sauvegarde et les mises à jour.
- **{{settings_tab_profile}}** : le [compte](account), une fois connecté.

Le **i** à côté d'un réglage l'explique. La flèche ouvre les réglages qui en dépendent. Tout est pris en compte immédiatement.

![L'onglet Carte](settings-map)
![L'onglet Système](settings-system)

## Le mode expert {#expert}

Il ajoute des réglages dans les onglets. Allumez {{settings_sw_expert_mode}} en haut de l'onglet {{settings_tab_general}}. Il est gratuit. L'éteindre cache ces réglages et garde leurs valeurs.

## Onglet Carte {#map-tab}

| Réglage | Effet |
| {{settings_sw_planner}} | Affiche le bouton. La flèche ouvre la discipline par défaut, les [régions hors ligne](planner#offline) et la coloration selon la pente. |
| {{settings_sw_recording}} | Affiche le bouton d'[enregistrement](outing#record). |
| {{settings_sw_track_follow}} | Affiche le bouton. La flèche ouvre le [choix des statistiques](settings#dashboard-fields). |
| {{settings_sw_geocoding}} | Affiche la loupe. |
| {{settings_sw_measure}} | Affiche le bouton de mesure. |
| {{settings_sw_auto_center_button}} | Affiche le bouton qui garde votre position au centre. Masqué, la carte ne se centre plus seule. |
| {{settings_label_gps_marker_style}} | La forme, la couleur et la taille de votre position. |
| {{settings_section_off_track}} | L'[alerte](outing#alert), sa distance, son son et sa vibration. |
| {{settings_sw_poi}} | Affiche le bouton. La flèche règle la distance aux traces. |
| {{settings_sw_track_edit}} | Affiche le bouton de [retouche](editing). |

## Onglet Carte, tableau de bord {#dashboard-fields}

Choisissez les statistiques du [tableau de bord](outing#dashboard). Touchez la flèche à côté de {{settings_sw_track_follow}}. L'interrupteur affiche ou masque une statistique, et le nombre à côté règle la taille de ses chiffres.

| Réglage | Effet |
| {{dash_set_speed}}, {{dash_set_distance}}, {{dash_set_duration}}, {{dash_set_ascent}}, {{dash_set_descent}} | Statistiques de la sortie, depuis la dernière remise à zéro. |
| {{follow_remaining}}, {{dash_set_eta}}, {{follow_ascent_remaining}}, {{follow_descent_remaining}} | Affichés quand vous suivez une trace. |
| {{dash_set_trip_profile}} | Le profil de la sortie, sous les compteurs. |
| {{dash_set_track_profile}} | Le profil de la trace, avec votre place dessus. |

![Le choix des statistiques du tableau de bord](settings-dashboard)

## Onglet Carte, suite {#map-tab-expert expert}

| Réglage | Effet |
| {{settings_sw_scale}} | Affiche l'échelle en bas de la carte. |
| {{settings_sw_rotation}} | Permet de tourner la carte avec deux doigts. |
| {{settings_track_line_width}} | L'épaisseur des traces sur la carte. |
| {{settings_track_direction}} | Des chevrons montrent le sens des traces. |
| {{settings_simplify_render}} | Dessine moins de points, pour les très longues traces. |
| {{settings_sw_gps_recenter}} | Place la carte sur vous dès que la localisation s'allume. |
| {{settings_sw_planner_step_numbers}} | Affiche A, 1, 2, B devant les étapes. |
| {{settings_sw_poi_osm}} | Ajoute en France les lieux d'OpenStreetMap. |
| {{settings_section_bubbles}} | La taille du texte, la position et l'opacité des infobulles. |

![Les réglages en plus](settings-expert-map)

## Onglet Carte, profil altimétrique {#profile-settings expert}

Choisissez les statistiques à afficher quand vous [regardez le profil](tracks#profile) d'une trace. Ces réglages sont en bas de l'onglet {{settings_tab_map}}. Touchez une ligne pour l'ouvrir, puis allumez ou éteignez chaque statistique.

| Réglage | Effet |
| {{settings_section_title_line_info}} | Celles de la trace entière, au-dessus du profil : distance, montée, descente, durée, altitudes minimale et maximale. |
| {{settings_label_current_point}} | Celles du point sous le doigt : distance, altitude, pente, temps. |
| {{settings_section_font_sizes}} | La taille des textes du profil. |
| {{settings_label_smoothing}} | Adoucit les petites variations d'altitude. |
| {{settings_label_vertical_scale}} | Une hauteur automatique, ou la même échelle pour toutes les traces. |

![Le choix des statistiques du profil](settings-profile)

## Onglet Système {#system-tab}

| Réglage | Effet |
| {{settings_sw_keep_screen_on}} | L'écran reste allumé pendant que votre position est suivie. |
| {{settings_status_bar_transparent}} | La carte passe sous l'heure et la batterie. |
| {{settings_label_theme}} | Clair, sombre, ou comme le téléphone. |
| {{settings_label_language}} | Change la langue de l'application. |
| {{settings_label_side_menu_access}} | Bouton, glissement depuis le bord, ou les deux. |
| {{settings_label_basemap_access}} | Pareil pour les cartes, depuis le bord droit. |
| {{settings_selection_vibration}} | Une courte vibration quand vous choisissez une trace ou un lieu. |
| {{settings_section_drawer_track_stats}} | Les chiffres sous le nom des traces dans la bibliothèque. |
| {{settings_section_cache}} | [Vide les données gardées](support#space) par l'application. |
| {{settings_section_backup}} | [Sauvegarde et restauration](support#backup). |
| {{settings_label_updates}} | [Automatiques ou manuelles](support#updates). |
| {{action_reset_all_settings}} | Remet tous les réglages comme au départ. Vos traces restent. |

## Onglet Système, suite {#system-tab-expert expert}

| Réglage | Effet |
| {{settings_label_units}} | Mètres et kilomètres, ou pieds et miles. |
| {{settings_section_map_buttons}} | La taille, l'opacité et l'aspect des boutons. |
| {{settings_section_tap_tolerance}} | La précision demandée au doigt pour toucher une trace ou un waypoint. |
| {{recording_resume_same_segment}} | Après une pause, relie ou non les deux parties de la trace. |
| {{settings_section_folders}} | Où sont rangés les imports, les cartes et les données d'itinéraire. |

![Les réglages en plus](settings-expert-system)
