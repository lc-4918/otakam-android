# Einen Track ansehen

Das Profil, die Oberflächen, die Wegpunkte und das Messen einer Entfernung.

## Das Profil lesen {#profile}

Tippe auf der Karte auf einen Track. Unten öffnet sich ein Fenster mit Länge, Höhenmetern und Profil.

- Fahre mit dem Finger über das Profil: Eine Markierung bewegt sich auf der Karte, mit Entfernung, Höhe und Steigung an dieser Stelle.
- Ziehe den Griff des Fensters nach oben oder unten, um mehr oder weniger zu sehen.
- Tippe auf einen anderen Track, um das Profil zu wechseln.

Die Werte im Fenster und die des Punkts unter dem Finger wählst du einzeln aus: Entfernung, Höhenmeter, Dauer, Höhe, Steigung. Öffne im [Expertenmodus](settings#expert) {{settings_title}}, Tab {{settings_tab_map}}, Bereich [{{settings_group_elevation_profile}}](settings#profile-settings).

![Das Fenster eines Tracks](track-profile)
![Ein Punkt des Profils](track-cursor)

## Einen Teil des Profils vergrößern {#zoom}

Ziehe zwei Finger auf dem Profil auseinander. Länge und Höhenmeter gelten dann für den sichtbaren Teil. Die Schaltfläche {{content_desc_profile_zoom_expand}} zeigt wieder den ganzen Track.

![Ein Teil des Profils](track-zoom)

## Oberflächen und Wegtypen {#details}

Öffne im Fenster des Tracks die Liste neben dem Namen der Ansicht, um statt des Profils {{planner_details_surfaces}} oder {{planner_details_ways}} zu sehen. So weißt du, wie viel des Tracks asphaltiert ist und ob er über Straßen, Wege oder Pfade führt.

Diese Angaben stammen von OpenStreetMap. Die erste Suche braucht Internet.

![Die Oberflächen eines Tracks](track-details)

## Die vollständigen Statistiken {#stats}

Öffne in der Bibliothek das Menü des Tracks und tippe auf {{action_folder_stats}}. Ein einziges Fenster zeigt Länge, Höhenmeter, Datum, Profil, Oberflächen und Wegtypen.

![Die Statistiken eines Tracks](library-track-stats)

## Wegpunkte {#waypoints}

Ein Wegpunkt markiert einen Ort am Track: eine Quelle, eine Hütte, eine Kreuzung. Er stammt aus der importierten Datei.

1. Tippe auf der Karte auf den Wegpunkt. Eine Sprechblase zeigt seinen Inhalt.
2. Tippe auf den Stift, um ihn zu ändern.
3. {{action_add_field}} fügt einen Text, einen Link oder ein Bild hinzu.
4. Tippe auf {{action_save}}.

{{action_pin_image}} setzt ein Foto oben in die Sprechblase. Der Papierkorb löscht den Wegpunkt nach einer Rückfrage.

![Ein Wegpunkt](waypoint-bubble)
![Einen Wegpunkt bearbeiten](waypoint-editor)

## Eine Entfernung messen {#measure}

Gemessen wird zwischen zwei Punkten desselben Tracks.

1. Tippe auf die Schaltfläche {{measure_title}}. Ist sie nicht auf der Karte, schalte unter {{settings_title}} im Tab {{settings_tab_map}} {{settings_sw_measure}} ein.
2. Tippe auf den Anfang und dann auf das Ende.
3. Länge, Höhenmeter und Profil zwischen den beiden Punkten erscheinen.

Ziehe A oder B den Track entlang, um sie anzupassen. {{measure_swap}} zeigt die Werte in der anderen Richtung. {{measure_new}} beginnt von vorn.

![Den Anfang wählen](measure-start)
![Das Ergebnis](measure-result)
