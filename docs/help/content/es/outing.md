# Durante la salida

Situarse, seguir una traza, recibir una alerta al salirse de ella y grabar tu traza.

## Ver tu posición {#position}

Activa la ubicación del teléfono. Tu posición aparece en el mapa. La flecha indica la dirección.

El botón de centrado mantiene tu posición en el centro de la pantalla:

- Activado, el mapa te sigue. Si lo mueves, vuelve a ti al cabo de unos segundos. Un toque lo devuelve enseguida.
- Cuando el mapa ya está centrado, un toque desactiva el centrado. Entonces puedes mirar otra zona sin que el mapa se mueva.

Puedes cambiar el símbolo, su color y su tamaño en {{settings_title}}, pestaña {{settings_tab_map}}.

![La posición en el mapa](outing-position)

## El panel de datos {#dashboard}

Toca el botón {{content_desc_dashboard}}. Si no está en el mapa, actívalo en {{settings_title}}, pestaña {{settings_tab_map}}.

Muestra la velocidad, la distancia, la duración y el desnivel de la salida. Deslízalo hacia arriba o hacia abajo para ver más o menos. {{dash_reset}} pone los contadores a cero.

Las estadísticas que aparecen se pueden personalizar: elige las que quieres ver y el tamaño de cada una. Abre {{settings_title}}, pestaña {{settings_tab_map}}, y toca la flecha junto a [{{settings_sw_track_follow}}](settings#dashboard-fields).

![El panel de datos](outing-dashboard)

## Seguir una traza {#follow}

Toca {{action_follow_track}}: en la biblioteca, está en el menú de una traza. Después de un cálculo, está en el [panel de la ruta](planner#follow). El panel de datos se abre con la traza, y el seguimiento empieza cuando estás a menos de 30 metros.

![Una traza seguida](outing-follow)

También puedes abrir el panel de datos por tu cuenta. Reconoce la traza visible en la que te encuentras, y la alerta sigue desactivada hasta que tocas la campana.

Cuando la traza se sigue, el panel añade su nombre, la distancia, el desnivel y el tiempo restantes, y tu lugar en el perfil. El tiempo restante se calcula con tu velocidad media. Otakam también reconoce el sentido en el que avanzas.

> Otakam no da instrucciones de voz. La traza, tu posición y la alerta te guían.

## La alerta de alejamiento {#alert}

Te avisa cuando te alejas de la traza que sigues, incluso con la pantalla apagada.

- La campana del panel de datos la activa o la desactiva.
- Un mensaje rojo indica la distancia que te separa de la traza. La alerta termina cuando vuelves.
- La alerta salta a 50 metros. Puedes elegir entre 20 y 500 metros.
- El sonido y la vibración están desactivados al principio. Actívalos si el teléfono va en el bolsillo.

Estos ajustes están en {{settings_title}}, pestaña {{settings_tab_map}}, debajo de {{settings_section_off_track}}. Para que la alerta encienda también la pantalla, Android pide un permiso. Otakam te propone abrirlo cuando activas el sonido.

![La alerta de alejamiento](outing-alert)

## Grabar una traza {#record}

1. Al salir, toca el círculo rojo.
2. La traza se dibuja en rojo. La grabación sigue con la pantalla apagada y una notificación lo recuerda.
3. Para una parada, toca el mismo botón y después {{recording_action_pause_short}}. Toca {{recording_action_resume_short}} para seguir.
4. Al llegar, toca {{recording_action_finish}}.
5. Deja el nombre propuesto o escribe el tuyo. {{recording_finish_details}} permite elegir la disciplina y la carpeta.
6. Toca {{action_save}}. La traza pasa a la biblioteca.

{{action_continue}} vuelve al mapa sin detener la salida. La papelera elimina la traza para siempre.

![Pausa o fin](recording-bubble)
![Poner un nombre](recording-finish)

## Ahorrar batería {#battery}

- Apaga la pantalla: la grabación, el seguimiento y la alerta continúan.
- Activa {{settings_sw_keep_screen_on}} solo si miras el mapa a menudo.
- [Descarga el mapa](maps#offline) antes de salir y usa el modo avión. La ubicación funciona sin red.

> Si la grabación se detiene con la pantalla apagada, abre los ajustes de batería de Android y permite que Otakam funcione sin restricciones.
