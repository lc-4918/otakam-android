# La bibliothèque

Toutes vos traces sont rangées ici : celles que vous importez, enregistrez ou calculez.

## Ouvrir la bibliothèque {#open}

Touchez {{action_menu}}, ou glissez le doigt depuis le bord gauche de l'écran.

1. Un dossier. Touchez-le pour l'ouvrir ou le fermer.
2. L'icône d'une trace. Touchez-la pour changer sa [couleur](#color).
3. L'interrupteur, pour afficher ou masquer la trace sur la carte.
4. Les trois points, pour ouvrir le [menu de la trace](#menu).
5. {{action_import}} : ajoute des traces.
6. {{label_new_folder}}.
7. {{account_button}} : ouvre votre [compte](account).
8. {{settings_title}}.
9. La loupe, pour [chercher une trace](#search).

![La bibliothèque](library)

## Importer une trace {#import}

Otakam lit les fichiers GPX, KML, KMZ et GeoJSON.

1. Dans la bibliothèque, touchez {{action_import}}.
2. Choisissez le dossier et la discipline.
3. Touchez {{action_select_files}} et choisissez un ou plusieurs fichiers.
4. Touchez {{action_import}}.

Vous avez reçu une trace par message ou par courriel ? Ouvrez le fichier ou partagez-le, puis choisissez Otakam.

Si le fichier ne contient pas les altitudes, Otakam les cherche sur Internet pour pouvoir dessiner le profil.

Certains fichiers GPX citent des photos restées sur le téléphone. Otakam indique alors leur nombre. Touchez {{action_photo_folder}} et choisissez le dossier qui les contient : Otakam y cherche ces photos, sous-dossiers compris, et ne copie qu'elles. Android ne permet pas de choisir le dossier Téléchargements lui-même. Déplacez alors les photos dans un autre dossier.

![La fenêtre d'import](library-import)

## Le menu d'une trace {#menu}

Touchez les trois points à droite de la trace.

| Action | Effet |
| {{action_zoom_to_layer}} | Montre toute la trace sur la carte. |
| {{action_follow_track}} | Ouvre le tableau de bord et [suit la trace](outing#follow). |
| {{action_edit_steps}} | Ouvre la trace dans le panneau de l'itinéraire pour [changer ses étapes](planner#track-steps). |
| {{action_folder_stats}} | Ouvre les [chiffres complets](tracks#stats). |
| {{action_download_map}} | [Télécharge la carte](maps#along) autour de la trace. |
| {{action_color_by_slope}} | [Colore les montées et les descentes](map#slope). |
| {{action_rename}} | Change le nom. |
| {{action_move}} | Range la trace dans un autre dossier. |
| {{action_export_layer}} | [Enregistre un fichier GPX](#export). |
| {{action_share}} | Envoie la trace à une autre application. |
| {{action_publish_layer}} | [Publie la trace](account#publish) sur le site. |
| {{action_delete}} | Supprime la trace, après confirmation. |

![Le menu d'une trace](library-track-menu)

## Ranger ses traces {#organize}

- {{label_new_folder}}, en bas de la bibliothèque, crée un dossier.
- {{action_move}}, dans le menu d'une trace, la change de dossier.
- Un appui long sur une ligne permet de la faire glisser à une autre place.
- Un dossier peut en contenir d'autres : {{action_new_subfolder}}, dans son menu.

![Choisir le dossier d'une trace](library-move)

## Le menu d'un dossier {#folders}

Touchez les trois points à droite du dossier. Les actions portent sur tout son contenu : {{action_show_all}}, {{action_hide_all}}, {{action_export_folder_layers}}, {{action_color_layers}}.

{{action_folder_stats}} additionne la distance et le dénivelé de toutes les traces du dossier.

> {{action_delete}} demande si le contenu du dossier doit être supprimé aussi. Lisez bien la question avant de répondre.

![Le menu d'un dossier](library-folder-menu)
![Les totaux d'un dossier](library-folder-stats)

## Chercher une trace {#search}

Touchez la loupe et tapez une partie du nom d'une trace ou d'un dossier. Les résultats gardent leur interrupteur et leur menu.

![Une recherche](library-search)

## Changer la couleur {#color}

Touchez l'icône à gauche du nom de la trace et choisissez une couleur. Pour un dossier entier, utilisez {{action_color_layers}} dans son menu.

![Le choix d'une couleur](library-color)

## Exporter et partager {#export}

{{action_export_layer}} enregistre un fichier GPX sur le téléphone. Les montres, les GPS et les autres applications savent le lire. Les liens et les champs ajoutés aux waypoints y sont gardés, mais pas les photos. L'export d'un dossier réunit toutes ses traces dans une archive ZIP.

En {{settings_sw_expert_mode}}, Otakam vous demande le format :

- **GPX** : le plus répandu. Garde les liens et les champs ajoutés aux waypoints.
- **GeoJSON** : garde tous les champs des waypoints, mais pas les fichiers des photos. Utile pour les logiciels de cartographie.

{{action_share}} envoie la trace par message, par courriel ou vers une autre application.

![Le choix du format](library-export)

## Les chiffres sous le nom {#numbers}

Chaque trace affiche sa distance et son dénivelé. Pour en voir d'autres, ouvrez {{settings_title}}, onglet {{settings_tab_general}}, puis {{settings_section_drawer_track_stats}} : durée, dénivelé négatif, altitudes.
