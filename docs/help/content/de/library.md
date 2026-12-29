# Die Bibliothek

Hier liegen alle deine Tracks: importierte, aufgezeichnete und berechnete.

## Die Bibliothek öffnen {#open}

Tippe auf {{action_menu}} oder wische vom linken Rand des Bildschirms.

1. Ein Ordner. Tippe darauf, um ihn zu öffnen oder zu schließen.
2. Das Symbol eines Tracks. Tippe darauf, um seine [Farbe](#color) zu ändern.
3. Der Schalter, um den Track auf der Karte zu zeigen oder auszublenden.
4. Die drei Punkte, um das [Menü des Tracks](#menu) zu öffnen.
5. {{action_import}}: fügt Tracks hinzu.
6. {{label_new_folder}}.
7. {{account_button}}: öffnet dein [Konto](account).
8. {{settings_title}}.
9. Die Lupe, um [einen Track zu suchen](#search).

![Die Bibliothek](library)

## Einen Track importieren {#import}

Otakam liest GPX-, KML-, KMZ- und GeoJSON-Dateien.

1. Tippe in der Bibliothek auf {{action_import}}.
2. Wähle den Ordner und die Disziplin.
3. Tippe auf {{action_select_files}} und wähle eine oder mehrere Dateien.
4. Tippe auf {{action_import}}.

Du hast einen Track als Nachricht oder E-Mail bekommen? Öffne oder teile die Datei und wähle Otakam.

Enthält die Datei keine Höhen, sucht Otakam sie im Internet, um das Profil zeichnen zu können.

Manche GPX-Dateien erwähnen Fotos, die auf dem Telefon geblieben sind. Otakam zeigt dann ihre Anzahl. Tippe auf {{action_photo_folder}} und wähle den Ordner, der sie enthält: Otakam sucht dort nach diesen Fotos, auch in Unterordnern, und kopiert nur sie. Den Download-Ordner selbst lässt Android nicht auswählen. Verschiebe die Fotos dann in einen anderen Ordner.

![Das Importfenster](library-import)

## Das Menü eines Tracks {#menu}

Tippe auf die drei Punkte rechts neben dem Track.

| Aktion | Wirkung |
| {{action_zoom_to_layer}} | Zeigt den ganzen Track auf der Karte. |
| {{action_follow_track}} | Öffnet das Dashboard und [folgt dem Track](outing#follow). |
| {{action_edit_steps}} | Öffnet den Track im Fenster der Route, um [seine Zwischenziele zu ändern](planner#track-steps). |
| {{action_folder_stats}} | Öffnet die [vollständigen Werte](tracks#stats). |
| {{action_download_map}} | [Lädt die Karte](maps#along) rund um den Track herunter. |
| {{action_color_by_slope}} | [Färbt Anstiege und Abfahrten ein](map#slope). |
| {{action_rename}} | Ändert den Namen. |
| {{action_move}} | Legt den Track in einen anderen Ordner. |
| {{action_export_layer}} | [Speichert eine GPX-Datei](#export). |
| {{action_share}} | Schickt den Track an eine andere App. |
| {{action_publish_layer}} | [Veröffentlicht den Track](account#publish) auf der Website. |
| {{action_delete}} | Löscht den Track nach einer Rückfrage. |

![Das Menü eines Tracks](library-track-menu)

## Tracks ordnen {#organize}

- {{label_new_folder}} unten in der Bibliothek legt einen Ordner an.
- {{action_move}} im Menü eines Tracks legt ihn in einen anderen Ordner.
- Halte eine Zeile gedrückt, um sie an eine andere Stelle zu ziehen.
- Ein Ordner kann weitere enthalten: {{action_new_subfolder}} in seinem Menü.

![Den Ordner eines Tracks wählen](library-move)

## Das Menü eines Ordners {#folders}

Tippe auf die drei Punkte rechts neben dem Ordner. Die Aktionen gelten für den gesamten Inhalt: {{action_show_all}}, {{action_hide_all}}, {{action_export_folder_layers}}, {{action_color_layers}}.

{{action_folder_stats}} zählt Länge und Höhenmeter aller Tracks im Ordner zusammen.

> {{action_delete}} fragt, ob auch der Inhalt des Ordners gelöscht werden soll. Lies die Frage genau, bevor du antwortest.

![Das Menü eines Ordners](library-folder-menu)
![Die Summen eines Ordners](library-folder-stats)

## Einen Track suchen {#search}

Tippe auf die Lupe und gib einen Teil des Namens eines Tracks oder Ordners ein. Die Treffer behalten ihren Schalter und ihr Menü.

![Eine Suche](library-search)

## Die Farbe ändern {#color}

Tippe auf das Symbol links neben dem Namen des Tracks und wähle eine Farbe. Für einen ganzen Ordner benutze {{action_color_layers}} in seinem Menü.

![Eine Farbe wählen](library-color)

## Exportieren und teilen {#export}

{{action_export_layer}} speichert eine GPX-Datei auf dem Telefon. Uhren, GPS-Geräte und andere Apps können sie lesen. Links und hinzugefügte Felder der Wegpunkte bleiben erhalten, Fotos nicht. Beim Export eines Ordners kommen alle Tracks in ein ZIP-Archiv.

Mit {{settings_sw_expert_mode}} fragt Otakam nach dem Format:

- **GPX**: das verbreitetste Format. Behält die Links und hinzugefügten Felder der Wegpunkte.
- **GeoJSON**: behält alle Felder der Wegpunkte, aber nicht die Fotodateien. Nützlich für Kartenprogramme.

{{action_share}} schickt den Track als Nachricht, als E-Mail oder an eine andere App.

![Das Format wählen](library-export)

## Die Werte unter dem Namen {#numbers}

Jeder Track zeigt seine Länge und seine Höhenmeter. Weitere Werte findest du unter {{settings_title}} im Tab {{settings_tab_general}} unter {{settings_section_drawer_track_stats}}: Dauer, Abstieg, Höhen.
