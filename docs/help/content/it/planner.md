# Calcolare un itinerario

Otakam disegna un itinerario tra due luoghi, adatto alla tua disciplina.

## Calcolare un itinerario {#compute}

1. Tocca il pulsante {{planner_title}}, in basso a destra sulla mappa.
2. Scrivi la partenza e poi l'arrivo. Scegli un luogo nell'elenco.
3. L'itinerario si calcola da solo e compare sulla mappa.

In ogni campo puoi anche scegliere {{planner_current_position}} o {{planner_pick_on_map}}. Se la posizione è attiva, la partenza è già la tua posizione.

![Scrivere un luogo](planner-suggestions)

## Il pannello dell'itinerario {#panel}

1. La disciplina.
2. {{planner_add_step}}.
3. {{planner_action_save}}: mette l'itinerario nella libreria.
4. {{action_follow_track}}: parti subito sull'itinerario, senza salvarlo.
5. I tre puntini, per le [altre azioni](#actions).

Tira la maniglia per ingrandire o ridurre il pannello. Ridotto, lascia libera la mappa e conserva l'itinerario. Il pulsante {{planner_title}} lo riapre.

![Un itinerario calcolato](planner-route)

## Dal calcolo alla partenza {#follow}

1. Calcola il tuo itinerario.
2. Tocca {{action_follow_track}}.

Il pannello si chiude, la mappa si centra su di te e il [cruscotto](outing#dashboard) si apre sull'itinerario. La linea prende l'aspetto di una traccia seguita, senza i segni di partenza, arrivo e tappe. L'allarme di allontanamento è già attivo.

![L'itinerario seguito](planner-follow)

Se sei ancora lontano dall'itinerario, il cruscotto indica la distanza che manca per raggiungerlo. A meno di 30 metri Otakam inizia a seguirlo da solo.

![Raggiungere l'itinerario](planner-join)

Non viene aggiunto nulla alla libreria. Per conservare l'itinerario, tocca anche {{planner_action_save}}. Per finire, chiudi il cruscotto con la sua croce.

## Scegliere la disciplina {#discipline}

| Disciplina | Itinerario cercato |
| {{profile_road_bike}} | Strade asfaltate. |
| {{profile_hybrid_bike}} | Stradine e vie scorrevoli. |
| {{profile_gravel}} | Sterrate e piste, con un po' di strada. |
| {{profile_mtb}} | Sterrate e sentieri. |
| {{profile_foot}} | Sterrate e sentieri escursionistici. |

Cambiando disciplina, l'itinerario viene ricalcolato. Per partire sempre con la stessa, imposta {{settings_section_default_discipline}} in {{settings_title}}, scheda {{settings_tab_map}}, sotto {{settings_sw_planner}}.

![Le discipline](planner-discipline)

## Aggiungere e spostare tappe {#steps}

- {{planner_add_step}} aggiunge una tappa prima dell'arrivo. Un itinerario può avere 25 punti in tutto.
- Tenendo premuta la mappa puoi aggiungere anche quel luogo come tappa.
- Trascina il cerchio di una tappa per cambiare l'ordine.
- Il cestino toglie una tappa.

L'itinerario viene ricalcolato dopo ogni modifica.

## Modificare le tappe di una traccia {#track-steps}

Anche una traccia della libreria si apre in questo pannello, che venga da un itinerario, da un file importato o da una registrazione.

1. Nella libreria, apri il menu della traccia e tocca {{action_edit_steps}}.
2. Aggiungi, sposta o togli delle tappe. Per spostarne una, tieni premuto il suo cerchio sulla mappa e trascinalo. Viene ricalcolata solo la parte tra la tappa precedente e quella successiva.
3. Tocca i tre puntini, poi {{planner_action_save}}.
4. Scegli di sostituire la traccia, oppure {{steps_edit_save_new}} per conservare anche l'originale.

![Le tappe di una traccia](planner-track-steps)

Un itinerario salvato in Otakam conserva le sue tappe. Per le altre tracce, Otakam ne propone al massimo 10 tra la partenza e l'arrivo.

{{planner_add_step}} mette la nuova tappa subito prima dell'arrivo. Per passare da un luogo a metà della traccia, trascina prima il suo cerchio al posto giusto nell'elenco, poi scegli il luogo.

Cambiare disciplina ricalcola tutta la traccia, dopo la conferma. Una traccia in più parti va prima [unita](editing#join).

> Se la traccia contiene orari di passaggio, vengono persi appena una parte viene ricalcolata. Per questo, per una traccia che hai registrato, {{steps_edit_save_new}} è già selezionato.

![Sostituire la traccia o crearne una nuova](planner-track-save)

## Profilo e dettagli {#details}

Sotto i dati, {{planner_tab_profile}} mostra le salite e le discese. {{planner_tab_details}} mostra le superfici e i tipi di strade.

![Le superfici dell'itinerario](planner-details)

## Salvare, esportare, cancellare {#actions}

- {{planner_action_save}} mette l'itinerario nella libreria. Poi puoi seguirlo, modificarlo o inviarlo.
- {{planner_action_export}} crea un file GPX.
- {{planner_alert_sound}} attiva o disattiva il suono quando ti allontani dall'itinerario.
- {{planner_reset}} cancella le tappe e l'itinerario.

> Per partire subito non serve salvare: tocca [{{action_follow_track}}](#follow).

![Le altre azioni](planner-menu)

## Calcolare senza rete {#offline}

Per calcolare un itinerario senza Internet, scarica i dati della regione prima di partire:

1. Apri {{settings_title}}, scheda {{settings_tab_map}}.
2. Tocca la freccia accanto a {{settings_sw_planner}}.
3. Sotto {{settings_section_offline_routing}}, tocca {{routing_zones_add}}. Tocca una zona per vederne la dimensione e scaricarla.

Un paese intero può occupare un gigabyte. Usa il Wi-Fi. La ricerca di un luogo per nome funziona anche senza rete nelle regioni scaricate, ma non quella di un indirizzo con il numero civico.

![Le regioni da scaricare](planner-offline)
