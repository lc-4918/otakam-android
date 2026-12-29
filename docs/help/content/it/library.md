# La libreria

Qui si trovano tutte le tue tracce: quelle importate, registrate o calcolate.

## Aprire la libreria {#open}

Tocca {{action_menu}} o scorri dal bordo sinistro dello schermo.

1. Una cartella. Toccala per aprirla o chiuderla.
2. L'icona di una traccia. Toccala per cambiarne il [colore](#color).
3. L'interruttore, per mostrare o nascondere la traccia sulla mappa.
4. I tre puntini, per aprire il [menu della traccia](#menu).
5. {{action_import}}: aggiunge tracce.
6. {{label_new_folder}}.
7. {{account_button}}: apre il tuo [account](account).
8. {{settings_title}}.
9. La lente, per [cercare una traccia](#search).

![La libreria](library)

## Importare una traccia {#import}

Otakam legge i file GPX, KML, KMZ e GeoJSON.

1. Nella libreria, tocca {{action_import}}.
2. Scegli la cartella e la disciplina.
3. Tocca {{action_select_files}} e scegli uno o più file.
4. Tocca {{action_import}}.

Hai ricevuto una traccia per messaggio o per e-mail? Apri il file o condividilo e scegli Otakam.

Se il file non contiene le quote, Otakam le cerca su Internet per poter disegnare il profilo.

Alcuni file GPX citano foto rimaste sul telefono. Otakam indica allora quante sono. Tocca {{action_photo_folder}} e scegli la cartella che le contiene: Otakam vi cerca queste foto, anche nelle sottocartelle, e copia solo quelle. Android non permette di scegliere la cartella Download stessa. In quel caso, sposta le foto in un'altra cartella.

![La finestra di importazione](library-import)

## Il menu di una traccia {#menu}

Tocca i tre puntini a destra della traccia.

| Azione | Effetto |
| {{action_zoom_to_layer}} | Mostra tutta la traccia sulla mappa. |
| {{action_follow_track}} | Apre il cruscotto e [segue la traccia](outing#follow). |
| {{action_edit_steps}} | Apre la traccia nel pannello dell'itinerario per [cambiare le sue tappe](planner#track-steps). |
| {{action_folder_stats}} | Apre i [dati completi](tracks#stats). |
| {{action_download_map}} | [Scarica la mappa](maps#along) intorno alla traccia. |
| {{action_color_by_slope}} | [Colora le salite e le discese](map#slope). |
| {{action_rename}} | Cambia il nome. |
| {{action_move}} | Mette la traccia in un'altra cartella. |
| {{action_export_layer}} | [Salva un file GPX](#export). |
| {{action_share}} | Invia la traccia a un'altra app. |
| {{action_publish_layer}} | [Pubblica la traccia](account#publish) sul sito. |
| {{action_delete}} | Elimina la traccia, dopo una conferma. |

![Il menu di una traccia](library-track-menu)

## Ordinare le tracce {#organize}

- {{label_new_folder}}, in fondo alla libreria, crea una cartella.
- {{action_move}}, nel menu di una traccia, la cambia di cartella.
- Tieni premuta una riga per trascinarla in un altro punto.
- Una cartella può contenerne altre: {{action_new_subfolder}}, nel suo menu.

![Scegliere la cartella di una traccia](library-move)

## Il menu di una cartella {#folders}

Tocca i tre puntini a destra della cartella. Le azioni valgono per tutto il suo contenuto: {{action_show_all}}, {{action_hide_all}}, {{action_export_folder_layers}}, {{action_color_layers}}.

{{action_folder_stats}} somma la distanza e il dislivello di tutte le tracce della cartella.

> {{action_delete}} chiede se eliminare anche il contenuto della cartella. Leggi bene la domanda prima di rispondere.

![Il menu di una cartella](library-folder-menu)
![I totali di una cartella](library-folder-stats)

## Cercare una traccia {#search}

Tocca la lente e scrivi una parte del nome di una traccia o di una cartella. I risultati conservano il loro interruttore e il loro menu.

![Una ricerca](library-search)

## Cambiare il colore {#color}

Tocca l'icona a sinistra del nome della traccia e scegli un colore. Per una cartella intera, usa {{action_color_layers}} nel suo menu.

![Scegliere un colore](library-color)

## Esportare e condividere {#export}

{{action_export_layer}} salva un file GPX sul telefono. Gli orologi, i GPS e le altre app sanno leggerlo. Conserva i link e i campi aggiunti ai waypoint, ma non le foto. L'esportazione di una cartella riunisce tutte le sue tracce in un archivio ZIP.

In {{settings_sw_expert_mode}}, Otakam ti chiede il formato:

- **GPX**: il più diffuso. Conserva i link e i campi aggiunti ai waypoint.
- **GeoJSON**: conserva tutti i campi dei waypoint, ma non i file delle foto. Utile per i programmi di cartografia.

{{action_share}} invia la traccia per messaggio, per e-mail o a un'altra app.

![Scegliere il formato](library-export)

## I dati sotto il nome {#numbers}

Ogni traccia mostra la distanza e il dislivello. Per vederne altri, apri {{settings_title}}, scheda {{settings_tab_general}}, e poi {{settings_section_drawer_track_stats}}: durata, dislivello negativo, quote.
