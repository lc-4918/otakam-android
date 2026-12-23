# Consultar una traza

El perfil, las superficies, los waypoints y la medida de una distancia.

## Leer el perfil {#profile}

Toca una traza en el mapa. Su panel se abre en la parte inferior de la pantalla con la distancia, el desnivel y el perfil.

- Desliza el dedo por el perfil: una marca se mueve por el mapa, con la distancia, la altitud y la pendiente en ese punto.
- Tira del asa del panel hacia arriba o hacia abajo para ver más o menos.
- Toca otra traza para cambiar de perfil.

Los datos del panel y los del punto bajo el dedo se eligen uno a uno: distancia, desnivel, duración, altitud, pendiente. En [modo experto](settings#expert), abre {{settings_title}}, pestaña {{settings_tab_map}}, apartado [{{settings_group_elevation_profile}}](settings#profile-settings).

![El panel de una traza](track-profile)
![Un punto del perfil](track-cursor)

## Ampliar una parte del perfil {#zoom}

Separa dos dedos sobre el perfil. La distancia y el desnivel que se muestran son entonces los de la parte visible. El botón {{content_desc_profile_zoom_expand}} vuelve a la traza entera.

![Una parte del perfil](track-zoom)

## Superficies y tipos de vías {#details}

En el panel de la traza, abre la lista junto al nombre de la vista para sustituir el perfil por {{planner_details_surfaces}} o {{planner_details_ways}}. Así sabes qué parte de la traza está asfaltada y si sigue carreteras, pistas o senderos.

Estos datos vienen de OpenStreetMap. La primera búsqueda necesita Internet.

![Las superficies de una traza](track-details)

## Las estadísticas completas {#stats}

En la biblioteca, abre el menú de la traza y toca {{action_folder_stats}}. Una sola ventana reúne la distancia, el desnivel, la fecha, el perfil, las superficies y los tipos de vías.

![Las estadísticas de una traza](library-track-stats)

## Los waypoints {#waypoints}

Un waypoint marca un lugar de la traza: una fuente, un refugio, un cruce. Viene del archivo importado.

1. Toca el waypoint en el mapa. Su globo muestra lo que contiene.
2. Toca el lápiz para modificarlo.
3. {{action_add_field}} añade un texto, un enlace o una imagen.
4. Toca {{action_save}}.

{{action_pin_image}} pone una foto en la parte superior del globo. La papelera elimina el waypoint después de confirmar.

![Un waypoint](waypoint-bubble)
![La ficha de un waypoint](waypoint-editor)

## Medir una distancia {#measure}

Esta función mide entre dos puntos de una misma traza.

1. Toca el botón {{measure_title}}. Si no está en el mapa, activa {{settings_sw_measure}} en {{settings_title}}, pestaña {{settings_tab_map}}.
2. Toca la salida en la traza y después la llegada.
3. Aparecen la distancia, el desnivel y el perfil entre los dos puntos.

Arrastra A o B a lo largo de la traza para ajustar. {{measure_swap}} da los datos en el otro sentido. {{measure_new}} vuelve a empezar.

![Elegir la salida](measure-start)
![El resultado](measure-result)
