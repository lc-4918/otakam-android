# The library

All your tracks are kept here: the ones you import, record or plan.

## Opening the library {#open}

Tap {{action_menu}}, or swipe from the left edge of the screen.

1. A folder. Tap it to open or close it.
2. The icon of a track. Tap it to change its [color](#color).
3. The switch, to show or hide the track on the map.
4. The three dots, to open the [track menu](#menu).
5. {{action_import}}: adds tracks.
6. {{label_new_folder}}.
7. {{account_button}}: opens your [account](account).
8. {{settings_title}}.
9. The magnifying glass, to [search for a track](#search).

![The library](library)

## Importing a track {#import}

Otakam reads GPX, KML, KMZ and GeoJSON files.

1. In the library, tap {{action_import}}.
2. Choose the folder and the activity.
3. Tap {{action_select_files}} and choose one or more files.
4. Tap {{action_import}}.

Did you receive a track by message or email? Open the file or share it, then choose Otakam.

If the file has no elevations, Otakam looks them up on the Internet so that it can draw the profile.

Some GPX files mention photos that stayed on the phone. Otakam then shows how many. Tap {{action_photo_folder}} and choose the folder that holds them: Otakam looks for these photos there, subfolders included, and copies only those. Android does not let you choose the Download folder itself. In that case, move the photos to another folder.

![The import window](library-import)

## The track menu {#menu}

Tap the three dots to the right of the track.

| Action | What it does |
| {{action_zoom_to_layer}} | Shows the whole track on the map. |
| {{action_follow_track}} | Opens the dashboard and [follows the track](outing#follow). |
| {{action_edit_steps}} | Opens the track in the route panel to [change its stops](planner#track-steps). |
| {{action_folder_stats}} | Opens the [full figures](tracks#stats). |
| {{action_download_map}} | [Downloads the map](maps#along) around the track. |
| {{action_color_by_slope}} | [Colors the climbs and the descents](map#slope). |
| {{action_rename}} | Changes the name. |
| {{action_move}} | Puts the track in another folder. |
| {{action_export_layer}} | [Saves a GPX file](#export). |
| {{action_share}} | Sends the track to another app. |
| {{action_publish_layer}} | [Publishes the track](account#publish) on the site. |
| {{action_delete}} | Deletes the track, after you confirm. |

![The menu of a track](library-track-menu)

## Organizing your tracks {#organize}

- {{label_new_folder}}, at the bottom of the library, creates a folder.
- {{action_move}}, in the menu of a track, puts it in another folder.
- Press and hold a line to drag it to another place.
- A folder can contain others: {{action_new_subfolder}}, in its menu.

![Choosing the folder of a track](library-move)

## The folder menu {#folders}

Tap the three dots to the right of the folder. The actions apply to everything in it: {{action_show_all}}, {{action_hide_all}}, {{action_export_folder_layers}}, {{action_color_layers}}.

{{action_folder_stats}} adds up the distance and the climb of all the tracks in the folder.

> {{action_delete}} asks whether the contents of the folder should be deleted too. Read the question carefully before you answer.

![The menu of a folder](library-folder-menu)
![The totals of a folder](library-folder-stats)

## Searching for a track {#search}

Tap the magnifying glass and type part of the name of a track or a folder. The results keep their switch and their menu.

![A search](library-search)

## Changing the color {#color}

Tap the icon to the left of the track name and choose a color. For a whole folder, use {{action_color_layers}} in its menu.

![Choosing a color](library-color)

## Exporting and sharing {#export}

{{action_export_layer}} saves a GPX file on the phone. Watches, GPS devices and other apps can read it. The links and fields added to waypoints are kept, but not the photos. Exporting a folder puts all its tracks in one ZIP archive.

In {{settings_sw_expert_mode}}, Otakam asks you for the format:

- **GPX**: the most common one. Keeps the links and fields added to waypoints.
- **GeoJSON**: keeps every field of the waypoints, but not the photo files. Useful for mapping software.

{{action_share}} sends the track by message, by email or to another app.

![Choosing the format](library-export)

## The figures under the name {#numbers}

Each track shows its distance and its climb. To see others, open {{settings_title}}, {{settings_tab_general}} tab, then {{settings_section_drawer_track_stats}}: duration, descent, elevations.
