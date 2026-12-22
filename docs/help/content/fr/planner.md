# Calculer un itinéraire

Otakam trace un itinéraire entre deux lieux, adapté à votre discipline.

## Calculer un itinéraire {#compute}

1. Touchez le bouton {{planner_title}}, en bas à droite de la carte.
2. Tapez le départ puis l'arrivée. Choisissez un lieu dans la liste proposée.
3. L'itinéraire se calcule tout seul et s'affiche sur la carte.

Pour chaque champ, vous pouvez aussi choisir {{planner_current_position}} ou {{planner_pick_on_map}}. Si la localisation est allumée, le départ est déjà votre position.

![Taper un lieu](planner-suggestions)

## Le panneau de l'itinéraire {#panel}

1. La discipline.
2. {{planner_add_step}}.
3. {{planner_action_save}} : range l'itinéraire dans la bibliothèque.
4. {{action_follow_track}} : part tout de suite sur l'itinéraire, sans l'enregistrer.
5. Les trois points, pour les [autres actions](#actions).

Tirez la poignée pour agrandir ou réduire le panneau. Réduit, il laisse la carte libre et garde votre itinéraire. Le bouton {{planner_title}} le rouvre.

![Un itinéraire calculé](planner-route)

## Du calcul au suivi {#follow}

1. Calculez votre itinéraire.
2. Touchez {{action_follow_track}}.

Le panneau se range, la carte se centre sur vous et le [tableau de bord](outing#dashboard) s'ouvre sur l'itinéraire. Le trait prend l'aspect d'une trace suivie, sans les pastilles de départ, d'arrivée et d'étapes. L'alerte d'éloignement est déjà allumée.

![L'itinéraire suivi](planner-follow)

Si vous êtes encore loin de l'itinéraire, le tableau de bord donne la distance à faire pour le rejoindre. Le suivi commence tout seul à moins de 30 mètres.

![Rejoindre l'itinéraire](planner-join)

Rien n'est ajouté à la bibliothèque. Pour garder l'itinéraire, touchez aussi {{planner_action_save}}. Pour arrêter, fermez le tableau de bord avec sa croix.

## Choisir la discipline {#discipline}

| Discipline | Itinéraire recherché |
| {{profile_road_bike}} | Des routes goudronnées. |
| {{profile_hybrid_bike}} | Des petites routes et des voies roulantes. |
| {{profile_gravel}} | Des chemins et des pistes, avec un peu de route. |
| {{profile_mtb}} | Des chemins et des sentiers. |
| {{profile_foot}} | Des chemins et des sentiers de randonnée. |

Changer de discipline recalcule l'itinéraire. Pour garder toujours la même, réglez {{settings_section_default_discipline}} dans {{settings_title}}, onglet {{settings_tab_map}}, sous {{settings_sw_planner}}.

![Les disciplines](planner-discipline)

## Ajouter et déplacer des étapes {#steps}

- {{planner_add_step}} insère une étape avant l'arrivée. Un itinéraire peut compter 25 points au total.
- Un appui long sur la carte propose aussi d'ajouter l'endroit comme étape.
- Glissez la pastille d'une étape pour changer l'ordre.
- La corbeille retire une étape.

L'itinéraire est recalculé après chaque changement.

## Profil et détails {#details}

Sous les chiffres, {{planner_tab_profile}} montre les montées et les descentes. {{planner_tab_details}} montre les surfaces et les types de voies.

![Les surfaces de l'itinéraire](planner-details)

## Enregistrer, exporter, effacer {#actions}

- {{planner_action_save}} range l'itinéraire dans la bibliothèque. Vous pouvez alors le suivre, le retoucher ou l'envoyer.
- {{planner_action_export}} crée un fichier GPX.
- {{planner_alert_sound}} allume ou éteint le son quand vous vous éloignez de l'itinéraire.
- {{planner_reset}} efface les étapes et l'itinéraire.

> Pour partir tout de suite, l'enregistrement n'est pas nécessaire : touchez [{{action_follow_track}}](#follow).

![Les autres actions](planner-menu)

## Calculer sans réseau {#offline}

Pour calculer un itinéraire sans Internet, téléchargez les données de la région avant de partir :

1. Ouvrez {{settings_title}}, onglet {{settings_tab_map}}.
2. Touchez la flèche à côté de {{settings_sw_planner}}.
3. Sous {{settings_section_offline_routing}}, touchez {{routing_zones_add}}. Touchez une zone pour voir sa taille et la télécharger.

Un pays entier peut occuper un gigaoctet. Faites-le en Wi-Fi. La recherche d'un lieu par son nom marche aussi sans réseau dans les régions téléchargées, mais pas celle d'une adresse avec son numéro.

![Les régions à télécharger](planner-offline)
