# Unterwegs

Den eigenen Standort sehen, einem Track folgen, bei Abweichung gewarnt werden und den Track aufzeichnen.

## Deine Position sehen {#position}

Schalte den Standort des Telefons ein. Deine Position erscheint auf der Karte. Der Pfeil zeigt die Richtung.

Die Schaltfläche zum Zentrieren hält deine Position in der Mitte des Bildschirms:

- Eingeschaltet folgt dir die Karte. Verschiebst du sie, kehrt sie nach einigen Sekunden zu dir zurück. Ein Tippen holt sie sofort zurück.
- Ist die Karte schon zentriert, schaltet ein Tippen das Zentrieren aus. Dann kannst du dich umsehen, ohne dass die Karte sich bewegt.

Symbol, Farbe und Größe änderst du unter {{settings_title}} im Tab {{settings_tab_map}}.

![Die Position auf der Karte](outing-position)

## Das Dashboard {#dashboard}

Tippe auf die Schaltfläche {{content_desc_dashboard}}. Ist sie nicht auf der Karte, schalte sie unter {{settings_title}} im Tab {{settings_tab_map}} ein.

Es zeigt Geschwindigkeit, Entfernung, Dauer und Höhenmeter der Tour. Ziehe es nach oben oder unten, um mehr oder weniger zu sehen. {{dash_reset}} setzt die Zähler auf null.

Die angezeigten Werte kannst du anpassen: Wähle aus, welche du sehen willst und wie groß jeder ist. Öffne {{settings_title}}, Tab {{settings_tab_map}}, und tippe auf den Pfeil neben [{{settings_sw_track_follow}}](settings#dashboard-fields).

![Das Dashboard](outing-dashboard)

## Einem Track folgen {#follow}

Tippe auf {{action_follow_track}}: In der Bibliothek steht es im Menü eines Tracks. Nach einer Berechnung steht es im [Fenster der Route](planner#follow). Das Dashboard öffnet sich mit dem Track, und das Folgen beginnt, sobald du weniger als 30 Meter entfernt bist.

![Ein verfolgter Track](outing-follow)

Du kannst das Dashboard auch selbst öffnen. Es erkennt den angezeigten Track, auf dem du dich befindest, und der Alarm bleibt aus, bis du auf die Glocke tippst.

Sobald du dem Track folgst, zeigt das Dashboard seinen Namen, die verbleibende Strecke, die verbleibenden Höhenmeter, die verbleibende Zeit und deinen Platz auf dem Profil. Die verbleibende Zeit wird mit deiner Durchschnittsgeschwindigkeit berechnet. Otakam erkennt auch, in welche Richtung du gehst.

> Otakam gibt keine Sprachanweisungen. Der Track, deine Position und der Alarm führen dich.

## Der Abweichungsalarm {#alert}

Er warnt dich, wenn du dich von dem Track entfernst, auch bei ausgeschaltetem Bildschirm.

- Die Glocke im Dashboard schaltet ihn ein oder aus.
- Eine rote Meldung zeigt, wie weit du vom Track entfernt bist. Der Alarm endet, wenn du zurückkommst.
- Der Alarm beginnt bei 50 Metern. Du kannst 20 bis 500 Meter einstellen.
- Ton und Vibration sind am Anfang aus. Schalte sie ein, wenn dein Telefon in der Tasche bleibt.

Diese Einstellungen findest du unter {{settings_title}} im Tab {{settings_tab_map}} unter {{settings_section_off_track}}. Damit der Alarm auch den Bildschirm einschaltet, verlangt Android eine Berechtigung. Otakam bietet an, sie zu öffnen, wenn du den Ton einschaltest.

![Der Abweichungsalarm](outing-alert)

## Einen Track aufzeichnen {#record}

1. Tippe beim Start auf den roten Kreis.
2. Der Track wird rot gezeichnet. Die Aufzeichnung läuft bei ausgeschaltetem Bildschirm weiter und eine Benachrichtigung erinnert daran.
3. Tippe für eine Pause auf dieselbe Schaltfläche und dann auf {{recording_action_pause_short}}. Mit {{recording_action_resume_short}} geht es weiter.
4. Tippe am Ziel auf {{recording_action_finish}}.
5. Behalte den vorgeschlagenen Namen oder gib einen eigenen ein. Unter {{recording_finish_details}} wählst du Disziplin und Ordner.
6. Tippe auf {{action_save}}. Der Track kommt in die Bibliothek.

{{action_continue}} kehrt zur Karte zurück, ohne die Tour zu beenden. Der Papierkorb löscht den Track endgültig.

![Pause oder Ende](recording-bubble)
![Einen Namen eingeben](recording-finish)

## Akku sparen {#battery}

- Schalte den Bildschirm aus: Aufzeichnung, Verfolgung und Alarm laufen weiter.
- Schalte {{settings_sw_keep_screen_on}} nur ein, wenn du oft auf die Karte schaust.
- [Lade die Karte](maps#offline) vor der Tour herunter und benutze den Flugmodus. Der Standort funktioniert ohne Netz.

> Endet die Aufzeichnung bei ausgeschaltetem Bildschirm, öffne die Akku-Einstellungen von Android und erlaube Otakam, ohne Einschränkungen zu laufen.
