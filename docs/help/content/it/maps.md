# Le mappe

Cambiare mappa, aggiungerne altre, sovrapporle e portarle offline.

## Cambiare mappa {#change}

Tocca il pulsante delle mappe, in alto a destra, o scorri dal bordo destro dello schermo. Tocca una mappa per mostrarla.

1. {{content_desc_relief_toggle}}.
2. {{layer_manager_maps_available}}: aggiunge mappe al tuo elenco.
3. Vista a riquadri o a elenco.
4. Chiudi.

Tieni premuta una mappa per spostarla nell'elenco.

**Otakam** è la mappa di partenza. È fatta per le escursioni e la bicicletta, con i sentieri, le curve di livello e il rilievo.

![Il tuo elenco di mappe](layers)

## Aggiungere mappe all'elenco {#choose}

1. Tocca il pulsante delle mappe e poi il più.
2. La scheda {{layer_tab_online}} propone le mappe per {{layer_scope_world}} e per {{layer_scope_country}}.
3. Tocca l'immagine di una mappa per metterla nel tuo elenco o toglierla.

Tocca il nome di una mappa, segnato da una piccola i, per vederne i dettagli.

![Le mappe del mondo](layers-online)
![Le mappe per paese](layers-country)
![I dettagli di una mappa](layers-details)

## Aggiungere una tua mappa online {#add}

1. Nella scheda {{layer_tab_online}}, tocca il più.
2. Scrivi un nome e l'indirizzo del servizio. Otakam accetta gli indirizzi di tasselli con {z}, {x} e {y}, e gli stili MapLibre.
3. Aggiungi la tua chiave se il servizio la richiede.
4. Tocca {{action_check}} per provare e poi {{action_save}}.

![Una nuova mappa online](layers-new-online)

## Sovrapporre due mappe {#hybrid}

Una mappa ibrida mette una mappa sopra un'altra. Per esempio, dei sentieri segnalati sopra una foto aerea.

La scheda {{layer_tab_composite}} ne propone due già pronte: la mappa Otakam con le piste ciclabili di Af3v e la mappa Otakam con la mappa {{community_map_name}}. La prima è già nel tuo elenco. Tocca l'immagine della seconda per aggiungerla.

Per creare la tua:

1. Apri la scheda {{layer_tab_composite}} e tocca il più.
2. Scegli {{label_foreground_layer}} e la sua opacità.
3. Scegli {{label_background_layer}}.
4. Scrivi un nome e tocca {{action_save}}.

![La scheda delle mappe ibride](layers-hybrid)
![Una nuova mappa ibrida](layers-new-hybrid)

## Mostrare il rilievo {#relief}

Tocca l'icona della montagna in cima all'elenco delle mappe. Le ombre fanno risaltare le creste e le valli. Toccala di nuovo per toglierle.

![La mappa con l'ombreggiatura](map-relief)

## Scaricare una zona {#offline}

La mappa scaricata si vede senza rete.

1. Mostra la mappa che vuoi portare con te.
2. Tocca il pulsante delle mappe, il più e poi la scheda {{layer_tab_offline}}.
3. Tocca la freccia verso il basso.
4. Metti la cornice sulla zona e tocca {{action_next}}.
5. La mappa prende il nome del comune, che puoi cambiare. Controlla la dimensione e tocca {{offline_action_download}}.

{{offline_action_minimize}} lascia continuare il download mentre usi la mappa.

> Alcune mappe vietano il download. Otakam te lo dice e puoi sceglierne un'altra.

![Scegliere la zona](offline-area)
![Prima di scaricare](offline-config)

## Scaricare lungo una traccia {#along}

1. Nella libreria, apri il menu della traccia.
2. Tocca {{action_download_map}}.
3. Scegli la parte della traccia se non ti serve tutta.
4. Controlla la dimensione e tocca {{offline_action_download}}.

Con la mappa Otakam viene scaricato tutto il rettangolo intorno alla traccia. Con le altre mappe scegli anche la larghezza su ogni lato.

![Scaricare lungo una traccia](offline-track)

## Spazio disponibile {#quota}

- Senza Premium, puoi tenere 4 GB di mappe scaricate in tutto. Con Premium non c'è limite sul totale.
- Una zona della mappa Otakam può occupare al massimo 2 GB. Se serve, scaricane diverse.
- Una zona della mappa Otakam si legge per un mese senza rete. Poi si riapre appena il telefono torna online.
- I file MBTiles che importi non contano.

Per liberare spazio, elimina una mappa nella scheda {{layer_tab_offline}}.

![Le mappe offline](layers-offline)

## Importare un file MBTiles {#mbtiles}

Nella scheda {{layer_tab_offline}}, tocca la freccia verso l'alto e scegli il file. La mappa entra nel tuo elenco.
