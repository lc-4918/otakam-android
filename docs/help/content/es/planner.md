# Calcular una ruta

Otakam traza una ruta entre dos lugares, adaptada a tu disciplina.

## Calcular una ruta {#compute}

1. Toca el botón {{planner_title}}, abajo a la derecha del mapa.
2. Escribe la salida y después la llegada. Elige un lugar de la lista.
3. La ruta se calcula sola y aparece en el mapa.

En cada campo también puedes elegir {{planner_current_position}} o {{planner_pick_on_map}}. Si la ubicación está activada, la salida ya es tu posición.

![Escribir un lugar](planner-suggestions)

## El panel de la ruta {#panel}

1. La disciplina.
2. {{planner_add_step}}.
3. {{planner_action_save}}: guarda la ruta en la biblioteca.
4. {{action_follow_track}}: sales enseguida por la ruta, sin guardarla.
5. Los tres puntos, para las [demás acciones](#actions).

Tira del asa para ampliar o reducir el panel. Reducido, deja libre el mapa y conserva tu ruta. El botón {{planner_title}} lo vuelve a abrir.

![Una ruta calculada](planner-route)

## Del cálculo al seguimiento {#follow}

1. Calcula tu ruta.
2. Toca {{action_follow_track}}.

El panel se recoge, el mapa se centra en ti y el [panel de datos](outing#dashboard) se abre con la ruta. La línea toma el aspecto de una traza seguida, sin las marcas de salida, llegada y etapas. La alerta de alejamiento ya está activada.

![La ruta seguida](planner-follow)

Si todavía estás lejos de la ruta, el panel de datos indica la distancia que falta para llegar a ella. El seguimiento empieza solo a menos de 30 metros.

![Llegar a la ruta](planner-join)

No se añade nada a la biblioteca. Para conservar la ruta, toca también {{planner_action_save}}. Para terminar, cierra el panel de datos con su cruz.

## Elegir la disciplina {#discipline}

| Disciplina | Ruta que busca |
| {{profile_road_bike}} | Carreteras asfaltadas. |
| {{profile_hybrid_bike}} | Carreteras pequeñas y vías cómodas. |
| {{profile_gravel}} | Caminos y pistas, con algo de carretera. |
| {{profile_mtb}} | Caminos y senderos. |
| {{profile_foot}} | Caminos y senderos de montaña. |

Al cambiar de disciplina, la ruta se vuelve a calcular. Para empezar siempre con la misma, ajusta {{settings_section_default_discipline}} en {{settings_title}}, pestaña {{settings_tab_map}}, debajo de {{settings_sw_planner}}.

![Las disciplinas](planner-discipline)

## Añadir y mover etapas {#steps}

- {{planner_add_step}} añade una etapa antes de la llegada. Una ruta puede tener 25 puntos en total.
- Mantener pulsado el mapa también permite añadir ese lugar como etapa.
- Arrastra el círculo de una etapa para cambiar el orden.
- La papelera quita una etapa.

La ruta se vuelve a calcular después de cada cambio.

## Modificar las etapas de una traza {#track-steps}

Una traza de la biblioteca también se abre en este panel, tanto si viene de una ruta como de un archivo importado o de una grabación.

1. En la biblioteca, abre el menú de la traza y toca {{action_edit_steps}}.
2. Añade, mueve o quita etapas. Para mover una, mantén pulsado su círculo en el mapa y arrástralo. Solo se vuelve a calcular la parte entre la etapa anterior y la siguiente.
3. Toca los tres puntos y después {{planner_action_save}}.
4. Elige reemplazar la traza, o {{steps_edit_save_new}} para conservar también la original.

![Las etapas de una traza](planner-track-steps)

Una ruta guardada en Otakam conserva sus etapas. Para las demás trazas, Otakam propone 10 como máximo entre la salida y la llegada.

{{planner_add_step}} pone la nueva etapa justo antes de la llegada. Para pasar por un lugar en medio de la traza, arrastra primero su círculo hasta la posición adecuada de la lista y después elige el lugar.

Cambiar de disciplina vuelve a calcular toda la traza, después de confirmarlo. Una traza en varias partes se tiene que [unir](editing#join) primero.

> Si la traza contiene horas de paso, se pierden en cuanto se vuelve a calcular una parte. Por eso, para una traza que has grabado, {{steps_edit_save_new}} ya está elegido.

![Reemplazar la traza o crear una nueva](planner-track-save)

## Perfil y detalles {#details}

Debajo de los datos, {{planner_tab_profile}} muestra las subidas y las bajadas. {{planner_tab_details}} muestra las superficies y los tipos de vías.

![Las superficies de la ruta](planner-details)

## Guardar, exportar, borrar {#actions}

- {{planner_action_save}} guarda la ruta en la biblioteca. Después puedes seguirla, editarla o enviarla.
- {{planner_action_export}} crea un archivo GPX.
- {{planner_alert_sound}} activa o desactiva el sonido cuando te alejas de la ruta.
- {{planner_reset}} borra las etapas y la ruta.

> Para salir enseguida no hace falta guardar: toca [{{action_follow_track}}](#follow).

![Las demás acciones](planner-menu)

## Calcular sin red {#offline}

Para calcular una ruta sin Internet, descarga los datos de la región antes de salir:

1. Abre {{settings_title}}, pestaña {{settings_tab_map}}.
2. Toca la flecha junto a {{settings_sw_planner}}.
3. En {{settings_section_offline_routing}}, toca {{routing_zones_add}}. Toca una zona para ver su tamaño y descargarla.

Un país entero puede ocupar un gigabyte. Hazlo con Wi-Fi. Buscar un lugar por su nombre también funciona sin red en las regiones descargadas, pero no buscar una dirección con su número.

![Las regiones para descargar](planner-offline)
