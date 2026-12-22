# Los mapas

Cambiar de mapa, añadir otros, superponerlos y llevarlos sin conexión.

## Cambiar de mapa {#change}

Toca el botón de los mapas, arriba a la derecha, o desliza el dedo desde el borde derecho de la pantalla. Toca un mapa para mostrarlo.

1. {{content_desc_relief_toggle}}.
2. {{layer_manager_maps_available}}: añade mapas a tu lista.
3. Vista en mosaico o en lista.
4. Cerrar.

Mantén pulsado un mapa para moverlo en la lista.

**Otakam** es el mapa inicial. Está hecho para el senderismo y la bicicleta, con los caminos, las curvas de nivel y el relieve.

![Tu lista de mapas](layers)

## Añadir mapas a tu lista {#choose}

1. Toca el botón de los mapas y después el signo más.
2. La pestaña {{layer_tab_online}} propone mapas por {{layer_scope_world}} y por {{layer_scope_country}}.
3. Toca la imagen de un mapa para ponerlo en tu lista o quitarlo.

Toca el nombre de un mapa, marcado con una pequeña i, para ver sus detalles.

![Los mapas del mundo](layers-online)
![Los mapas por país](layers-country)
![Los detalles de un mapa](layers-details)

## Añadir tu propio mapa en línea {#add}

1. En la pestaña {{layer_tab_online}}, toca el signo más.
2. Escribe un nombre y la dirección del servicio. Otakam acepta las direcciones de teselas con {z}, {x} y {y}, y los estilos MapLibre.
3. Añade tu clave si el servicio la pide.
4. Toca {{action_check}} para probar y después {{action_save}}.

![Un nuevo mapa en línea](layers-new-online)

## Superponer dos mapas {#hybrid}

Un mapa híbrido coloca un mapa encima de otro. Por ejemplo, rutas señalizadas sobre una foto aérea.

La pestaña {{layer_tab_composite}} ofrece dos ya preparados: el mapa Otakam con las vías ciclistas de Af3v y el mapa Otakam con el mapa {{community_map_name}}. El primero ya está en tu lista. Toca la imagen del segundo para añadirlo.

Para crear el tuyo:

1. Abre la pestaña {{layer_tab_composite}} y toca el signo más.
2. Elige {{label_foreground_layer}} y su opacidad.
3. Elige {{label_background_layer}}.
4. Escribe un nombre y toca {{action_save}}.

![La pestaña de mapas híbridos](layers-hybrid)
![Un nuevo mapa híbrido](layers-new-hybrid)

## Mostrar el relieve {#relief}

Toca el icono de montaña en la parte superior de la lista de mapas. Las sombras resaltan las crestas y los valles. Tócalo de nuevo para quitarlas.

![El mapa con el sombreado](map-relief)

## Descargar una zona {#offline}

El mapa descargado se ve sin red.

1. Muestra el mapa que quieres llevar.
2. Toca el botón de los mapas, el signo más y después la pestaña {{layer_tab_offline}}.
3. Toca la flecha hacia abajo.
4. Coloca el marco sobre la zona y toca {{action_next}}.
5. El mapa lleva el nombre del municipio, que puedes cambiar. Comprueba el tamaño y toca {{offline_action_download}}.

{{offline_action_minimize}} deja que la descarga continúe mientras usas el mapa.

> Algunos mapas prohíben la descarga. Otakam te lo dice y puedes elegir otro.

![Elegir la zona](offline-area)
![Antes de descargar](offline-config)

## Descargar a lo largo de una traza {#along}

1. En la biblioteca, abre el menú de la traza.
2. Toca {{action_download_map}}.
3. Elige la parte de la traza si no la necesitas entera.
4. Comprueba el tamaño y toca {{offline_action_download}}.

Con el mapa Otakam se descarga todo el rectángulo alrededor de la traza. Con los demás mapas eliges también la anchura a cada lado.

![Descargar a lo largo de una traza](offline-track)

## Espacio disponible {#quota}

- Sin Premium, puedes guardar 4 GB de mapas descargados en total. Con Premium no hay límite en el total.
- Una zona del mapa Otakam puede ocupar 2 GB como máximo. Haz varias si lo necesitas.
- Una zona del mapa Otakam se puede leer durante un mes sin red. Después se vuelve a abrir en cuanto el teléfono se conecta.
- Los archivos MBTiles que importas no cuentan.

Para liberar espacio, elimina un mapa en la pestaña {{layer_tab_offline}}.

![Los mapas sin conexión](layers-offline)

## Importar un archivo MBTiles {#mbtiles}

En la pestaña {{layer_tab_offline}}, toca la flecha hacia arriba y elige el archivo. El mapa pasa a tu lista.
