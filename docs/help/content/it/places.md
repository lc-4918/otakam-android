# Trovare un luogo

Cercare un indirizzo, interrogare un punto della mappa e vedere che cosa c'è intorno alla traccia.

## Cercare un luogo o un indirizzo {#search}

1. Tocca la lente. Se non è sulla mappa, attiva {{settings_sw_geocoding}} in {{settings_title}}, scheda {{settings_tab_map}}.
2. Scrivi un nome o un indirizzo nel campo in alto sullo schermo e scegli un risultato.

La mappa si sposta sul luogo e si apre un fumetto. Senza Internet, la ricerca trova i luoghi delle [regioni scaricate](planner#offline) per gli itinerari.

![I risultati](places-search)
![Il luogo trovato](places-result)

## Che cosa fare con un luogo {#actions}

Il fumetto propone:

- {{poi_set_start}}, {{poi_set_end}} o {{poi_add_step}}: mette il luogo nell'[itinerario](planner).
- {{geocode_distance_from_position}}: la distanza lungo le strade da dove sei.
- {{geocode_distance_from_point}}: lo stesso da un punto che tocchi sulla mappa.

Le due distanze sono proposte dopo una [pressione lunga](#longpress) e per un [punto di interesse](#poi), non per un risultato di ricerca.

## Interrogare un punto della mappa {#longpress}

Tieni premuto un punto qualsiasi. Compare un segnaposto e il fumetto dà l'indirizzo più vicino, con le stesse azioni. Così puoi andare in un luogo che non ha un nome.

![Una pressione lunga](places-longpress)

## I punti di interesse {#poi premium}

Mostrano i luoghi utili: campeggi, alloggi, ristoranti, negozi, acqua potabile, bagni, zone balneabili, stazioni, officine per biciclette e altri.

1. Tocca il pulsante {{poi_layer_title}}. Se non è sulla mappa, attivalo in {{settings_title}}, scheda {{settings_tab_map}}.
2. Scegli che cosa vuoi vedere, per gruppo o uno per uno.
3. Avvicinati abbastanza: da troppo lontano, la mappa propone di ingrandire.
4. Tocca un luogo per aprirne la scheda.

In Francia, una parte dei luoghi viene da DATAtourisme. La loro scheda indica l'ente che li ha descritti, la data di aggiornamento e il credito della foto.

L'occhio nasconde i luoghi senza perdere le tue scelte. Il cestino le toglie tutte.

> Questa funzione è riservata a Premium. Puoi [provarla per 7 giorni](account#trial).

![Scegliere i luoghi](poi-filter)
![I luoghi sulla mappa](poi-map)
![La scheda di un luogo](poi-bubble)

## Solo vicino alle mie tracce {#corridor premium}

Quando sulla mappa ci sono delle tracce o un itinerario, Otakam cerca solo i luoghi vicini. La distanza è di 5 chilometri all'inizio. Cambiala in {{settings_title}}, scheda {{settings_tab_map}}, sotto {{settings_sw_poi}}. In fondo a destra non c'è limite.

## Foto sulla mappa {#photos premium}

Nell'elenco dei punti di interesse, {{poi_photos}} mostra foto scattate nella Francia metropolitana. Vengono da Wikimedia Commons. L'autore e la licenza sono scritti sotto ogni foto.

## I luoghi senza rete {#poi-offline premium}

- I luoghi già visti restano disponibili per una settimana.
- Quando [scarichi una mappa](maps#offline), {{offline_config_pois_label}} conserva quelli della zona per tutto il tempo della mappa.
