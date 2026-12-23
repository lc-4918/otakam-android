# Encontrar un lugar

Buscar una dirección, consultar un punto del mapa y ver qué hay alrededor de tu traza.

## Buscar un lugar o una dirección {#search}

1. Toca la lupa. Si no está en el mapa, activa {{settings_sw_geocoding}} en {{settings_title}}, pestaña {{settings_tab_map}}.
2. Escribe un nombre o una dirección en el campo de la parte superior de la pantalla y elige un resultado.

El mapa se coloca en el lugar y se abre un globo. Sin Internet, la búsqueda encuentra los lugares de las [regiones descargadas](planner#offline) para las rutas.

![Los resultados](places-search)
![El lugar encontrado](places-result)

## Qué hacer con un lugar {#actions}

El globo propone:

- {{poi_set_start}}, {{poi_set_end}} o {{poi_add_step}}: pone el lugar en la [ruta](planner).
- {{geocode_distance_from_position}}: la distancia por los caminos desde donde estás.
- {{geocode_distance_from_point}}: lo mismo desde un punto que tocas en el mapa.

Las dos distancias se proponen después de una [pulsación larga](#longpress) y para un [punto de interés](#poi), no para un resultado de búsqueda.

## Consultar un punto del mapa {#longpress}

Mantén pulsado cualquier punto. Aparece un marcador y el globo da la dirección más cercana, con las mismas acciones. Así puedes ir a un lugar que no tiene nombre.

![Una pulsación larga](places-longpress)

## Los puntos de interés {#poi premium}

Muestran los lugares útiles: campings, casas rurales, restaurantes, comercios, agua potable, aseos, zonas de baño, estaciones, talleres de bicicletas y otros.

1. Toca el botón {{poi_layer_title}}. Si no está en el mapa, actívalo en {{settings_title}}, pestaña {{settings_tab_map}}.
2. Elige lo que quieres ver, por grupo o uno por uno.
3. Acércate lo suficiente: desde muy lejos, el mapa te propone acercarte.
4. Toca un lugar para abrir su ficha.

En Francia, una parte de los lugares viene de DATAtourisme. Su ficha indica el organismo que los describió, la fecha de actualización y el crédito de la foto.

El ojo oculta los lugares sin perder tu selección. La papelera los desmarca todos.

> Esta función está reservada a Premium. Puedes [probarla durante 7 días](account#trial).

![Elegir los lugares](poi-filter)
![Los lugares en el mapa](poi-map)
![La ficha de un lugar](poi-bubble)

## Solo cerca de mis trazas {#corridor premium}

Cuando hay trazas o una ruta en el mapa, Otakam solo busca los lugares cercanos. La distancia es de 5 kilómetros al principio. Cámbiala en {{settings_title}}, pestaña {{settings_tab_map}}, debajo de {{settings_sw_poi}}. Al final, a la derecha, no hay límite.

## Fotos en el mapa {#photos premium}

En la lista de puntos de interés, {{poi_photos}} muestra fotos tomadas en la Francia metropolitana. Vienen de Wikimedia Commons. El autor y la licencia figuran debajo de cada foto.

## Los lugares sin red {#poi-offline premium}

- Los lugares ya vistos siguen disponibles durante una semana.
- Al [descargar un mapa](maps#offline), {{offline_config_pois_label}} conserva los de la zona tanto tiempo como el mapa.
