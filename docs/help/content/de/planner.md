# Eine Route berechnen

Otakam zeichnet eine Route zwischen zwei Orten, passend zu deiner Disziplin.

## Eine Route berechnen {#compute}

1. Tippe unten rechts auf der Karte auf die Schaltfläche {{planner_title}}.
2. Gib den Start und dann das Ziel ein. Wähle einen Ort aus der Liste.
3. Die Route wird von selbst berechnet und erscheint auf der Karte.

In jedem Feld kannst du auch {{planner_current_position}} oder {{planner_pick_on_map}} wählen. Ist der Standort eingeschaltet, ist deine Position schon als Start eingetragen.

![Einen Ort eingeben](planner-suggestions)

## Das Fenster der Route {#panel}

1. Die Disziplin.
2. {{planner_add_step}}.
3. {{planner_action_save}}: legt die Route in die Bibliothek.
4. {{action_follow_track}}: Du gehst sofort los, ohne die Route zu speichern.
5. Die drei Punkte für die [weiteren Aktionen](#actions).

Ziehe am Griff, um das Fenster zu vergrößern oder zu verkleinern. Verkleinert gibt es die Karte frei und behält deine Route. Die Schaltfläche {{planner_title}} öffnet es wieder.

![Eine berechnete Route](planner-route)

## Von der Berechnung zum Folgen {#follow}

1. Berechne deine Route.
2. Tippe auf {{action_follow_track}}.

Das Fenster klappt ein, die Karte zentriert sich auf dich und das [Dashboard](outing#dashboard) öffnet sich mit der Route. Die Linie sieht aus wie ein verfolgter Track, ohne die Markierungen für Start, Ziel und Zwischenziele. Der Abweichungsalarm ist schon eingeschaltet.

![Die verfolgte Route](planner-follow)

Bist du noch weit von der Route entfernt, zeigt das Dashboard, wie weit es bis dorthin ist. Ab 30 Metern beginnt das Folgen von selbst.

![Die Route erreichen](planner-join)

In der Bibliothek kommt nichts dazu. Um die Route zu behalten, tippe auch auf {{planner_action_save}}. Zum Beenden schließt du das Dashboard mit seinem Kreuz.

## Die Disziplin wählen {#discipline}

| Disziplin | Bevorzugte Route |
| {{profile_road_bike}} | Asphaltierte Straßen. |
| {{profile_hybrid_bike}} | Kleine Straßen und gut befahrbare Wege. |
| {{profile_gravel}} | Wege und Pisten mit etwas Straße. |
| {{profile_mtb}} | Wege und Pfade. |
| {{profile_foot}} | Wege und Wanderpfade. |

Wechselst du die Disziplin, wird die Route neu berechnet. Damit immer dieselbe gilt, stelle unter {{settings_title}} im Tab {{settings_tab_map}} unter {{settings_sw_planner}} {{settings_section_default_discipline}} ein.

![Die Disziplinen](planner-discipline)

## Zwischenziele hinzufügen und verschieben {#steps}

- {{planner_add_step}} fügt vor dem Ziel ein Zwischenziel ein. Eine Route kann insgesamt 25 Punkte haben.
- Hältst du die Karte gedrückt, kannst du auch diesen Ort als Zwischenziel hinzufügen.
- Ziehe den Kreis eines Zwischenziels, um die Reihenfolge zu ändern.
- Der Papierkorb entfernt ein Zwischenziel.

Nach jeder Änderung wird die Route neu berechnet.

## Die Zwischenziele eines Tracks ändern {#track-steps}

Auch ein Track aus der Bibliothek lässt sich in diesem Fenster öffnen, egal ob er aus einer Route, einer importierten Datei oder einer Aufzeichnung stammt.

1. Öffne in der Bibliothek das Menü des Tracks und tippe auf {{action_edit_steps}}.
2. Füge Zwischenziele hinzu, verschiebe oder entferne sie. Zum Verschieben hältst du den Kreis auf der Karte gedrückt und ziehst ihn. Nur der Teil zwischen dem Punkt davor und dem Punkt danach wird neu berechnet.
3. Tippe auf die drei Punkte und dann auf {{planner_action_save}}.
4. Ersetze den Track oder wähle {{steps_edit_save_new}}, um auch das Original zu behalten.

![Die Zwischenziele eines Tracks](planner-track-steps)

Eine in Otakam gespeicherte Route behält ihre Zwischenziele. Für andere Tracks schlägt Otakam höchstens 10 zwischen Start und Ziel vor.

{{planner_add_step}} setzt das neue Zwischenziel direkt vor das Ziel. Soll der Track in der Mitte über einen Ort führen, ziehe zuerst den Kreis des Zwischenziels an die richtige Stelle der Liste und wähle dann den Ort.

Wechselst du die Disziplin, wird der ganze Track nach einer Rückfrage neu berechnet. Ein Track aus mehreren Teilen muss zuerst [verbunden](editing#join) werden.

> Enthält der Track Uhrzeiten, gehen sie verloren, sobald ein Teil neu berechnet wird. Bei einem Track, den du aufgezeichnet hast, ist deshalb {{steps_edit_save_new}} schon ausgewählt.

![Den Track ersetzen oder einen neuen erstellen](planner-track-save)

## Profil und Details {#details}

Unter den Werten zeigt {{planner_tab_profile}} die Anstiege und Abfahrten. {{planner_tab_details}} zeigt Oberflächen und Wegtypen.

![Die Oberflächen der Route](planner-details)

## Speichern, exportieren, löschen {#actions}

- {{planner_action_save}} legt die Route in die Bibliothek. Danach kannst du ihr folgen, sie bearbeiten oder verschicken.
- {{planner_action_export}} erstellt eine GPX-Datei.
- {{planner_alert_sound}} schaltet den Ton ein oder aus, wenn du dich von der Route entfernst.
- {{planner_reset}} löscht die Zwischenziele und die Route.

> Um gleich loszugehen, musst du nicht speichern: Tippe auf [{{action_follow_track}}](#follow).

![Die weiteren Aktionen](planner-menu)

## Ohne Netz berechnen {#offline}

Um eine Route ohne Internet zu berechnen, lade vor der Tour die Daten der Region herunter:

1. Öffne {{settings_title}}, Tab {{settings_tab_map}}.
2. Tippe auf den Pfeil neben {{settings_sw_planner}}.
3. Tippe unter {{settings_section_offline_routing}} auf {{routing_zones_add}}. Tippe auf ein Gebiet, um seine Größe zu sehen und es herunterzuladen.

Ein ganzes Land kann ein Gigabyte belegen. Benutze dafür WLAN. Die Suche nach einem Ortsnamen funktioniert in den heruntergeladenen Regionen auch ohne Netz, die nach einer Adresse mit Hausnummer nicht.

![Die Regionen zum Herunterladen](planner-offline)
