# Consultare una traccia

Il profilo, le superfici, i waypoint e la misura di una distanza.

## Leggere il profilo {#profile}

Tocca una traccia sulla mappa. Il suo pannello si apre in basso con la distanza, il dislivello e il profilo.

- Scorri il dito sul profilo: un segno si sposta sulla mappa, con la distanza, la quota e la pendenza in quel punto.
- Tira la maniglia del pannello verso l'alto o verso il basso per vedere di più o di meno.
- Tocca un'altra traccia per cambiare profilo.

I dati del pannello e quelli del punto sotto il dito si scelgono uno per uno: distanza, dislivello, durata, quota, pendenza. In [modalità esperto](settings#expert), apri {{settings_title}}, scheda {{settings_tab_map}}, sezione [{{settings_group_elevation_profile}}](settings#profile-settings).

![Il pannello di una traccia](track-profile)
![Un punto del profilo](track-cursor)

## Ingrandire una parte del profilo {#zoom}

Allontana due dita sul profilo. La distanza e il dislivello mostrati sono allora quelli della parte visibile. Il pulsante {{content_desc_profile_zoom_expand}} torna alla traccia intera.

![Una parte del profilo](track-zoom)

## Superfici e tipi di strade {#details}

Nel pannello della traccia, apri l'elenco accanto al nome della vista per sostituire il profilo con {{planner_details_surfaces}} o {{planner_details_ways}}. Così sai quale parte della traccia è asfaltata e se segue strade, sterrate o sentieri.

Questi dati vengono da OpenStreetMap. La prima ricerca richiede Internet.

![Le superfici di una traccia](track-details)

## Le statistiche complete {#stats}

Nella libreria, apri il menu della traccia e tocca {{action_folder_stats}}. Una sola finestra riunisce la distanza, il dislivello, la data, il profilo, le superfici e i tipi di strade.

![Le statistiche di una traccia](library-track-stats)

## I waypoint {#waypoints}

Un waypoint segna un luogo della traccia: una sorgente, un rifugio, un incrocio. Viene dal file importato.

1. Tocca il waypoint sulla mappa. Il suo fumetto mostra che cosa contiene.
2. Tocca la matita per modificarlo.
3. {{action_add_field}} aggiunge un testo, un link o un'immagine.
4. Tocca {{action_save}}.

{{action_pin_image}} mette una foto in cima al fumetto. Il cestino elimina il waypoint dopo una conferma.

![Un waypoint](waypoint-bubble)
![La scheda di un waypoint](waypoint-editor)

## Misurare una distanza {#measure}

La misura si fa tra due punti della stessa traccia.

1. Tocca il pulsante {{measure_title}}. Se non è sulla mappa, attiva {{settings_sw_measure}} in {{settings_title}}, scheda {{settings_tab_map}}.
2. Tocca la partenza sulla traccia e poi l'arrivo.
3. Compaiono la distanza, il dislivello e il profilo tra i due punti.

Trascina A o B lungo la traccia per regolare. {{measure_swap}} dà i dati nell'altro senso. {{measure_new}} ricomincia.

![Scegliere la partenza](measure-start)
![Il risultato](measure-result)
