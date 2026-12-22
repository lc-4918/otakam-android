# Eine Route berechnen

Otakam zeichnet eine Strecke zwischen zwei Orten, passend zu deiner Disziplin.

## Eine Strecke berechnen {#compute}

1. Tippe unten rechts auf der Karte auf die Schaltfläche {{planner_title}}.
2. Gib den Start und dann das Ziel ein. Wähle einen Ort aus der Liste.
3. Die Strecke wird von selbst berechnet und erscheint auf der Karte.

In jedem Feld kannst du auch {{planner_current_position}} oder {{planner_pick_on_map}} wählen. Ist der Standort eingeschaltet, ist deine Position schon als Start eingetragen.

![Einen Ort eingeben](planner-suggestions)

## Das Fenster der Route {#panel}

1. Die Disziplin.
2. {{planner_add_step}}.
3. {{planner_action_save}}: legt die Strecke in die Bibliothek.
4. {{action_follow_track}}: Du gehst sofort los, ohne die Strecke zu speichern.
5. Die drei Punkte für die [weiteren Aktionen](#actions).

Ziehe am Griff, um das Fenster zu vergrößern oder zu verkleinern. Verkleinert gibt es die Karte frei und behält deine Strecke. Die Schaltfläche {{planner_title}} öffnet es wieder.

![Eine berechnete Strecke](planner-route)

## Von der Berechnung zum Folgen {#follow}

1. Berechne deine Strecke.
2. Tippe auf {{action_follow_track}}.

Das Fenster klappt ein, die Karte zentriert sich auf dich und das [Dashboard](outing#dashboard) öffnet sich mit der Strecke. Die Linie sieht aus wie ein verfolgter Track, ohne die Markierungen für Start, Ziel und Etappen. Der Abweichungsalarm ist schon eingeschaltet.

![Die verfolgte Route](planner-follow)

Bist du noch weit von der Strecke entfernt, zeigt das Dashboard, wie weit es bis dorthin ist. Ab 30 Metern beginnt das Folgen von selbst.

![Die Route erreichen](planner-join)

In der Bibliothek kommt nichts dazu. Um die Strecke zu behalten, tippe auch auf {{planner_action_save}}. Zum Beenden schließt du das Dashboard mit seinem Kreuz.

## Die Disziplin wählen {#discipline}

| Disziplin | Bevorzugte Strecke |
| {{profile_road_bike}} | Asphaltierte Straßen. |
| {{profile_hybrid_bike}} | Kleine Straßen und gut befahrbare Wege. |
| {{profile_gravel}} | Wege und Pisten mit etwas Straße. |
| {{profile_mtb}} | Wege und Pfade. |
| {{profile_foot}} | Wege und Wanderpfade. |

Wechselst du die Disziplin, wird die Strecke neu berechnet. Damit immer dieselbe gilt, stelle unter {{settings_title}} im Tab {{settings_tab_map}} unter {{settings_sw_planner}} {{settings_section_default_discipline}} ein.

![Die Disziplinen](planner-discipline)

## Etappen hinzufügen und verschieben {#steps}

- {{planner_add_step}} fügt vor dem Ziel eine Etappe ein. Eine Strecke kann insgesamt 25 Punkte haben.
- Hältst du die Karte gedrückt, kannst du auch diesen Ort als Etappe hinzufügen.
- Ziehe den Kreis einer Etappe, um die Reihenfolge zu ändern.
- Der Papierkorb entfernt eine Etappe.

Nach jeder Änderung wird die Strecke neu berechnet.

## Profil und Details {#details}

Unter den Werten zeigt {{planner_tab_profile}} die Anstiege und Abfahrten. {{planner_tab_details}} zeigt Oberflächen und Wegtypen.

![Die Oberflächen der Strecke](planner-details)

## Speichern, exportieren, löschen {#actions}

- {{planner_action_save}} legt die Strecke in die Bibliothek. Danach kannst du ihr folgen, sie bearbeiten oder verschicken.
- {{planner_action_export}} erstellt eine GPX-Datei.
- {{planner_alert_sound}} schaltet den Ton ein oder aus, wenn du dich von der Strecke entfernst.
- {{planner_reset}} löscht die Etappen und die Strecke.

> Um gleich loszugehen, musst du nicht speichern: Tippe auf [{{action_follow_track}}](#follow).

![Die weiteren Aktionen](planner-menu)

## Ohne Netz berechnen {#offline}

Um eine Route ohne Internet zu berechnen, lade vor der Tour die Daten der Region herunter:

1. Öffne {{settings_title}}, Tab {{settings_tab_map}}.
2. Tippe auf den Pfeil neben {{settings_sw_planner}}.
3. Tippe unter {{settings_section_offline_routing}} auf {{routing_zones_add}}. Tippe auf ein Gebiet, um seine Größe zu sehen und es herunterzuladen.

Ein ganzes Land kann ein Gigabyte belegen. Benutze dafür WLAN. Die Suche nach einem Ortsnamen braucht immer Internet: Wähle die Punkte ohne Netz auf der Karte.

![Die Regionen zum Herunterladen](planner-offline)
