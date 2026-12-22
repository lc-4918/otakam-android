# Karten

Karte wechseln, weitere hinzufügen, übereinanderlegen und offline mitnehmen.

## Die Karte wechseln {#change}

Tippe oben rechts auf die Schaltfläche für die Karten oder wische vom rechten Rand des Bildschirms. Tippe auf eine Karte, um sie anzuzeigen.

1. {{content_desc_relief_toggle}}.
2. {{layer_manager_maps_available}}: fügt deiner Liste Karten hinzu.
3. Ansicht als Kacheln oder als Liste.
4. Schließen.

Halte eine Karte gedrückt, um sie in der Liste zu verschieben.

**Otakam** ist die Karte vom Anfang. Sie ist zum Wandern und Radfahren gemacht, mit Wegen, Höhenlinien und Relief.

![Deine Kartenliste](layers)

## Karten zur Liste hinzufügen {#choose}

1. Tippe auf die Schaltfläche für die Karten und dann auf das Plus.
2. Der Tab {{layer_tab_online}} bietet Karten nach {{layer_scope_world}} und {{layer_scope_country}}.
3. Tippe auf das Bild einer Karte, um sie in deine Liste aufzunehmen oder zu entfernen.

Tippe auf den Namen einer Karte, neben einem kleinen i, um ihre Details zu sehen.

![Karten der Welt](layers-online)
![Karten nach Land](layers-country)
![Die Details einer Karte](layers-details)

## Eine eigene Online-Karte hinzufügen {#add}

1. Tippe im Tab {{layer_tab_online}} auf das Plus.
2. Gib einen Namen und die Adresse des Dienstes ein. Otakam akzeptiert Kacheladressen mit {z}, {x} und {y} sowie MapLibre-Stile.
3. Gib deinen Schlüssel ein, falls der Dienst einen verlangt.
4. Tippe zum Ausprobieren auf {{action_check}} und dann auf {{action_save}}.

![Eine neue Online-Karte](layers-new-online)

## Zwei Karten übereinanderlegen {#hybrid}

Eine Hybridkarte legt eine Karte über eine andere. Zum Beispiel markierte Wege über ein Luftbild.

Der Tab {{layer_tab_composite}} enthält zwei fertige: die Otakam-Karte mit den Radwegen der Af3v und die Otakam-Karte mit der Karte {{community_map_name}}. Die erste ist schon in deiner Liste. Tippe auf das Bild der zweiten, um sie hinzuzufügen.

So erstellst du deine eigene:

1. Öffne den Tab {{layer_tab_composite}} und tippe auf das Plus.
2. Wähle {{label_foreground_layer}} und ihre Deckkraft.
3. Wähle {{label_background_layer}}.
4. Gib einen Namen ein und tippe auf {{action_save}}.

![Der Tab der Hybridkarten](layers-hybrid)
![Eine neue Hybridkarte](layers-new-hybrid)

## Das Relief anzeigen {#relief}

Tippe oben in der Kartenliste auf das Bergsymbol. Schatten heben Kämme und Täler hervor. Tippe noch einmal darauf, um sie zu entfernen.

![Die Karte mit Schattierung](map-relief)

## Ein Gebiet herunterladen {#offline}

Eine heruntergeladene Karte funktioniert ohne Netz.

1. Zeige die Karte an, die du mitnehmen möchtest.
2. Tippe auf die Schaltfläche für die Karten, auf das Plus und dann auf den Tab {{layer_tab_offline}}.
3. Tippe auf den Pfeil nach unten.
4. Lege den Rahmen über das Gebiet und tippe auf {{action_next}}.
5. Die Karte trägt den Namen der Gemeinde, den du ändern kannst. Prüfe die Größe und tippe auf {{offline_action_download}}.

{{offline_action_minimize}} lässt den Download weiterlaufen, während du die Karte benutzt.

> Manche Karten erlauben keinen Download. Otakam sagt es dir und du kannst eine andere wählen.

![Das Gebiet wählen](offline-area)
![Vor dem Download](offline-config)

## Entlang eines Tracks herunterladen {#along}

1. Öffne in der Bibliothek das Menü des Tracks.
2. Tippe auf {{action_download_map}}.
3. Wähle einen Abschnitt des Tracks, wenn du nicht alles brauchst.
4. Prüfe die Größe und tippe auf {{offline_action_download}}.

Bei der Otakam-Karte wird das ganze Rechteck um den Track heruntergeladen. Bei den anderen Karten wählst du auch die Breite auf jeder Seite.

![Entlang eines Tracks herunterladen](offline-track)

## Verfügbarer Platz {#quota}

- Ohne Premium kannst du insgesamt 4 GB heruntergeladene Karten behalten. Mit Premium gibt es insgesamt keine Grenze.
- Ein Gebiet der Otakam-Karte darf höchstens 2 GB groß sein. Lade bei Bedarf mehrere herunter.
- Ein Gebiet der Otakam-Karte ist einen Monat lang ohne Netz lesbar. Danach öffnet es sich wieder, sobald das Telefon online ist.
- MBTiles-Dateien, die du importierst, zählen nicht.

Um Platz zu schaffen, lösche eine Karte im Tab {{layer_tab_offline}}.

![Die Offline-Karten](layers-offline)

## Eine MBTiles-Datei importieren {#mbtiles}

Tippe im Tab {{layer_tab_offline}} auf den Pfeil nach oben und wähle die Datei. Die Karte kommt in deine Liste.
