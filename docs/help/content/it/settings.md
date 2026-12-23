# Impostazioni

Tutte le impostazioni, scheda per scheda. Apri la libreria e tocca l'ingranaggio, in basso a destra.

## Trovare un'impostazione {#find}

- **{{settings_tab_map}}**: i pulsanti, la tua posizione, l'allarme e i punti di interesse.
- **{{settings_tab_general}}**: la lingua, il tema, lo spazio, il backup e gli aggiornamenti.
- **{{settings_tab_profile}}**: l'[account](account), dopo l'accesso.

La **i** accanto a un'impostazione la spiega. La freccia apre le impostazioni che ne dipendono. Tutto vale subito.

![La scheda Mappa](settings-map)
![La scheda Sistema](settings-system)

## La modalità esperto {#expert}

Aggiunge impostazioni nelle schede. Attiva {{settings_sw_expert_mode}} in cima alla scheda {{settings_tab_general}}. È gratuita. Disattivandola, queste impostazioni si nascondono e conservano i loro valori.

## Scheda Mappa {#map-tab}

| Impostazione | Effetto |
| {{settings_sw_planner}} | Mostra il pulsante. La freccia apre la disciplina predefinita, le [regioni offline](planner#offline) e il colore secondo la pendenza. |
| {{settings_sw_recording}} | Mostra il pulsante di [registrazione](outing#record). |
| {{settings_sw_track_follow}} | Mostra il pulsante. La freccia apre la [scelta delle statistiche](settings#dashboard-fields). |
| {{settings_sw_geocoding}} | Mostra la lente. |
| {{settings_sw_measure}} | Mostra il pulsante di misura. |
| {{settings_sw_auto_center_button}} | Mostra il pulsante che tiene la tua posizione al centro. Se è nascosto, la mappa non si centra più da sola. |
| {{settings_label_gps_marker_style}} | La forma, il colore e la dimensione della tua posizione. |
| {{settings_section_off_track}} | L'[allarme](outing#alert), la sua distanza, il suono e la vibrazione. |
| {{settings_sw_poi}} | Mostra il pulsante. La freccia regola la distanza dalle tracce. |
| {{settings_sw_track_edit}} | Mostra il pulsante di [modifica](editing). |

## Scheda Mappa, cruscotto {#dashboard-fields}

Scegli le statistiche del [cruscotto](outing#dashboard). Tocca la freccia accanto a {{settings_sw_track_follow}}. L'interruttore mostra o nasconde una statistica, e il numero accanto regola la dimensione delle sue cifre.

| Impostazione | Effetto |
| {{dash_set_speed}}, {{dash_set_distance}}, {{dash_set_duration}}, {{dash_set_ascent}}, {{dash_set_descent}} | Statistiche dell'uscita, dall'ultimo azzeramento. |
| {{follow_remaining}}, {{dash_set_eta}}, {{follow_ascent_remaining}}, {{follow_descent_remaining}} | Appaiono quando segui una traccia. |
| {{dash_set_trip_profile}} | Il profilo dell'uscita, sotto i contatori. |
| {{dash_set_track_profile}} | Il profilo della traccia, con il tuo punto sopra. |

![Scegliere le statistiche del cruscotto](settings-dashboard)

## Scheda Mappa, seguito {#map-tab-expert expert}

| Impostazione | Effetto |
| {{settings_sw_scale}} | Mostra la scala in fondo alla mappa. |
| {{settings_sw_rotation}} | Permette di ruotare la mappa con due dita. |
| {{settings_track_line_width}} | Lo spessore delle tracce sulla mappa. |
| {{settings_track_direction}} | Dei segni mostrano il senso delle tracce. |
| {{settings_simplify_render}} | Disegna meno punti, per le tracce molto lunghe. |
| {{settings_sw_gps_recenter}} | Porta la mappa su di te appena la posizione è attiva. |
| {{settings_sw_planner_step_numbers}} | Mostra A, 1, 2, B davanti alle tappe. |
| {{settings_sw_poi_osm}} | Aggiunge in Francia i luoghi di OpenStreetMap. |
| {{settings_section_bubbles}} | La dimensione del testo, la posizione e l'opacità dei fumetti. |

![Le impostazioni aggiuntive](settings-expert-map)

## Scheda Mappa, profilo altimetrico {#profile-settings expert}

Scegli le statistiche da mostrare quando [guardi il profilo](tracks#profile) di una traccia. Queste impostazioni sono in fondo alla scheda {{settings_tab_map}}. Tocca una riga per aprirla, poi attiva o disattiva ogni dato.

| Impostazione | Effetto |
| {{settings_section_title_line_info}} | I dati dell'intera traccia, sopra il profilo: distanza, salita, discesa, durata, quote minima e massima. |
| {{settings_label_current_point}} | I dati del punto sotto il dito: distanza, quota, pendenza, tempo. |
| {{settings_section_font_sizes}} | La dimensione dei testi del profilo. |
| {{settings_label_smoothing}} | Attenua le piccole variazioni di quota. |
| {{settings_label_vertical_scale}} | Un'altezza automatica o la stessa scala per tutte le tracce. |

![Scegliere le statistiche del profilo](settings-profile)

## Scheda Sistema {#system-tab}

| Impostazione | Effetto |
| {{settings_sw_keep_screen_on}} | Lo schermo resta acceso mentre la tua posizione è seguita. |
| {{settings_status_bar_transparent}} | La mappa passa sotto l'ora e la batteria. |
| {{settings_label_theme}} | Chiaro, scuro o come il telefono. |
| {{settings_label_language}} | Cambia la lingua dell'app. |
| {{settings_label_side_menu_access}} | Pulsante, scorrimento dal bordo o entrambi. |
| {{settings_label_basemap_access}} | Lo stesso per le mappe, dal bordo destro. |
| {{settings_selection_vibration}} | Una breve vibrazione quando scegli una traccia o un luogo. |
| {{settings_section_drawer_track_stats}} | I dati sotto il nome delle tracce nella libreria. |
| {{settings_section_cache}} | [Svuota i dati conservati](support#space) dall'app. |
| {{settings_section_backup}} | [Backup e ripristino](support#backup). |
| {{settings_label_updates}} | [Automatici o manuali](support#updates). |
| {{action_reset_all_settings}} | Riporta tutte le impostazioni al valore di partenza. Le tracce restano. |

## Scheda Sistema, seguito {#system-tab-expert expert}

| Impostazione | Effetto |
| {{settings_label_units}} | Metri e chilometri, o piedi e miglia. |
| {{settings_section_map_buttons}} | La dimensione, l'opacità e l'aspetto dei pulsanti. |
| {{settings_section_tap_tolerance}} | La precisione richiesta al dito per toccare una traccia o un waypoint. |
| {{recording_resume_same_segment}} | Dopo una pausa, unisce o no le due parti della traccia. |
| {{settings_section_folders}} | Dove sono conservate le importazioni, le mappe e i dati di itinerario. |

![Le impostazioni aggiuntive](settings-expert-system)
