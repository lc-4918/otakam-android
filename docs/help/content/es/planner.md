# Calcular un itinerario

Otakam traza un recorrido entre dos lugares, adaptado a tu disciplina.

## Calcular un recorrido {#compute}

1. Toca el botón {{planner_title}}, abajo a la derecha del mapa.
2. Escribe la salida y después la llegada. Elige un lugar de la lista.
3. El recorrido se calcula solo y aparece en el mapa.

En cada campo también puedes elegir {{planner_current_position}} o {{planner_pick_on_map}}. Si la ubicación está activada, la salida ya es tu posición.

![Escribir un lugar](planner-suggestions)

## El panel del itinerario {#panel}

1. La disciplina.
2. {{planner_add_step}}.
3. {{planner_action_save}}: guarda el recorrido en la biblioteca.
4. {{action_follow_track}}: sales enseguida por el recorrido, sin guardarlo.
5. Los tres puntos, para las [demás acciones](#actions).

Tira del asa para ampliar o reducir el panel. Reducido, deja libre el mapa y conserva tu recorrido. El botón {{planner_title}} lo vuelve a abrir.

![Un recorrido calculado](planner-route)

## Del cálculo al seguimiento {#follow}

1. Calcula tu recorrido.
2. Toca {{action_follow_track}}.

El panel se recoge, el mapa se centra en ti y el [panel de datos](outing#dashboard) se abre con el recorrido. La línea toma el aspecto de una traza seguida, sin las marcas de salida, llegada y etapas. La alerta de alejamiento ya está activada.

![El itinerario seguido](planner-follow)

Si todavía estás lejos del recorrido, el panel de datos indica la distancia que falta para llegar a él. El seguimiento empieza solo a menos de 30 metros.

![Llegar al itinerario](planner-join)

No se añade nada a la biblioteca. Para conservar el recorrido, toca también {{planner_action_save}}. Para terminar, cierra el panel de datos con su cruz.

## Elegir la disciplina {#discipline}

| Disciplina | Recorrido que busca |
| {{profile_road_bike}} | Carreteras asfaltadas. |
| {{profile_hybrid_bike}} | Carreteras pequeñas y vías cómodas. |
| {{profile_gravel}} | Caminos y pistas, con algo de carretera. |
| {{profile_mtb}} | Caminos y senderos. |
| {{profile_foot}} | Caminos y senderos de montaña. |

Al cambiar de disciplina, el recorrido se vuelve a calcular. Para empezar siempre con la misma, ajusta {{settings_section_default_discipline}} en {{settings_title}}, pestaña {{settings_tab_map}}, debajo de {{settings_sw_planner}}.

![Las disciplinas](planner-discipline)

## Añadir y mover etapas {#steps}

- {{planner_add_step}} añade una etapa antes de la llegada. Un recorrido puede tener 25 puntos en total.
- Mantener pulsado el mapa también permite añadir ese lugar como etapa.
- Arrastra el círculo de una etapa para cambiar el orden.
- La papelera quita una etapa.

El recorrido se vuelve a calcular después de cada cambio.

## Perfil y detalles {#details}

Debajo de los datos, {{planner_tab_profile}} muestra las subidas y las bajadas. {{planner_tab_details}} muestra las superficies y los tipos de vías.

![Las superficies del recorrido](planner-details)

## Guardar, exportar, borrar {#actions}

- {{planner_action_save}} guarda el recorrido en la biblioteca. Después puedes seguirlo, editarlo o enviarlo.
- {{planner_action_export}} crea un archivo GPX.
- {{planner_alert_sound}} activa o desactiva el sonido cuando te alejas del recorrido.
- {{planner_reset}} borra las etapas y el recorrido.

> Para salir enseguida no hace falta guardar: toca [{{action_follow_track}}](#follow).

![Las demás acciones](planner-menu)

## Calcular sin red {#offline}

Para calcular un itinerario sin Internet, descarga los datos de la región antes de salir:

1. Abre {{settings_title}}, pestaña {{settings_tab_map}}.
2. Toca la flecha junto a {{settings_sw_planner}}.
3. En {{settings_section_offline_routing}}, toca {{routing_zones_add}}. Toca una zona para ver su tamaño y descargarla.

Un país entero puede ocupar un gigabyte. Hazlo con Wi-Fi. Buscar un lugar por su nombre siempre necesita Internet: sin red, elige los puntos en el mapa.

![Las regiones para descargar](planner-offline)
