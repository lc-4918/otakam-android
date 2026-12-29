# Sicherung und Problemlösung

Daten schützen, die App aktualisieren und Probleme lösen.

## Sichern und wiederherstellen {#backup}

Die Sicherung enthält deine Tracks, Ordner, Wegpunkte, deren Fotos und deine Einstellungen. Offline-Karten sind nicht dabei. Du lädst sie danach neu herunter.

1. Öffne {{settings_title}}, Tab {{settings_tab_general}}, und dann {{settings_section_backup}}.
2. Tippe neben {{settings_backup_create}} auf {{action_save}}.
3. Wähle, wo die Datei liegen soll, möglichst nicht auf dem Telefon.

Wechselst du das Telefon, kopiere diese Datei auf das neue, installiere Otakam und tippe auf {{action_restore}}.

> Das Wiederherstellen ersetzt den gesamten Inhalt der App. Bleib in Otakam, bis es fertig ist.

![Die Sicherung in den Einstellungen](backup-content)

## Otakam aktualisieren {#updates}

Gibt es eine neue Version, sagt Otakam es beim Öffnen. Tippe auf {{update_action_install}} und bestätige im Fenster von Android. Beim ersten Mal bittet Android darum, Otakam das Installieren von Apps zu erlauben.

Deine Tracks und Einstellungen bleiben erhalten. Um selbst zu prüfen, stelle {{settings_label_updates}} im Tab {{settings_tab_general}} auf {{update_mode_manual}}.

> Öffnet sich ein Fenster von Play Protect, antworte sofort. Sonst lässt Android die Installation hängen.

## Platz schaffen {#space}

- Lösche [Offline-Karten](maps#quota) und [Routenregionen](planner#offline), die du nicht mehr brauchst. Sie belegen am meisten.
- Unter {{settings_title}} im Tab {{settings_tab_general}} leert {{settings_section_cache}} bereits gesehene Karten, gespeicherte nützliche Orte und den Verlauf der Orte.

## Häufige Probleme {#problems}

### Die Karte bleibt leer

Prüfe die Verbindung. Ohne Netz erscheinen nur [heruntergeladene](maps#offline) oder bereits gesehene Gebiete. Versuche auch [eine andere Karte](maps#change).

### Ich sehe meine Position nicht

Schalte den Standort des Telefons ein und erlaube Otakam, ihn zu benutzen. Die erste Position kann eine Minute dauern. Stelle dich ins Freie, weg von Mauern.

### Die Aufzeichnung endet bei ausgeschaltetem Bildschirm

Öffne die Akku-Einstellungen von Android und erlaube Otakam, ohne Einschränkungen zu laufen. Manche Telefone schließen Apps sonst, um Strom zu sparen.

### Mein Track ist von der Karte verschwunden

Öffne die Bibliothek und prüfe den Schalter des Tracks und den seines Ordners. {{action_zoom_to_layer}} im Menü des Tracks bringt dich zu ihm zurück.

### Das Dashboard findet meinen Track nicht

Der Track muss angezeigt sein und du musst weniger als 30 Meter entfernt sein, mit eingeschaltetem Standort.

### Das Profil ist leer

Die Datei enthält keine Höhen und Otakam konnte sie nicht suchen. Importiere sie noch einmal mit Internetverbindung.

### Die Route wird nicht berechnet

Ohne Internet musst du [die Region heruntergeladen haben](planner#offline). Lege sonst den Start oder das Ziel näher an eine Straße oder einen Weg.

### Nützliche Orte erscheinen nicht

Zoome weiter heran. Ist ein Track zu sehen, werden nur Orte [in seiner Nähe](places#corridor) gezeigt.

Meldet die App, dass der Dienst nicht antwortet, liegt es nicht an deinem Telefon. Diese Orte kommen von öffentlichen Servern, die manchmal überlastet sind. Warte ein paar Minuten und verschiebe dann die Karte ein wenig.

### Ich kann mich nicht anmelden

Öffne bei einer E-Mail-Adresse zuerst den Link, den du bei der Registrierung erhalten hast. Sieh im Spam-Ordner nach.

## Einen Fehler melden oder eine Idee vorschlagen {#feedback}

1. Tippe unter {{settings_title}} auf das Otakam-Logo und dann auf {{feedback_title}}.
2. Wähle {{feedback_kind_bug}} oder {{feedback_kind_suggestion}}.
3. Schreibe einen Titel und eine Beschreibung. Du kannst bis zu 4 Screenshots hinzufügen.
4. Tippe auf {{feedback_send}}.

> Nachricht und Screenshots sind auf GitHub öffentlich. Dein Name und dein Konto stehen nicht dabei. Prüfe, dass deine Screenshots nicht deine Adresse zeigen.

![Das Formular](help-feedback)

## Deine Daten {#privacy}

- Ohne Konto bleiben deine Tracks und Einstellungen auf dem Telefon.
- Auch der Verlauf der gesuchten Orte bleibt auf dem Telefon.
- Karten, Suche, Online-Route und nützliche Orte benutzen Dienste im Internet. Diese erhalten das angefragte Gebiet oder den Ort.
- Wenn du die Zwischenziele eines Tracks änderst, wird ihre Position an die Adresssuche geschickt, um ihnen einen Namen zu geben, auch wenn die Ortssuche aus ist.
- Mit einem Premium-Konto werden deine Tracks auch auf dem Server von Otakam gespeichert. Du kannst sie [herunterladen oder löschen](account#profile).

Die Einzelheiten stehen in der [Datenschutzerklärung](https://otakam.com/de/privacy). Wie du dein Konto löschst, steht auf [dieser Seite](https://otakam.com/de/account/delete).
