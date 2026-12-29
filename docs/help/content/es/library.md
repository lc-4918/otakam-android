# La biblioteca

Aquí están todas tus trazas: las que importas, grabas o calculas.

## Abrir la biblioteca {#open}

Toca {{action_menu}} o desliza el dedo desde el borde izquierdo de la pantalla.

1. Una carpeta. Tócala para abrirla o cerrarla.
2. El icono de una traza. Tócalo para cambiar su [color](#color).
3. El interruptor, para mostrar u ocultar la traza en el mapa.
4. Los tres puntos, para abrir el [menú de la traza](#menu).
5. {{action_import}}: añade trazas.
6. {{label_new_folder}}.
7. {{account_button}}: abre tu [cuenta](account).
8. {{settings_title}}.
9. La lupa, para [buscar una traza](#search).

![La biblioteca](library)

## Importar una traza {#import}

Otakam lee los archivos GPX, KML, KMZ y GeoJSON.

1. En la biblioteca, toca {{action_import}}.
2. Elige la carpeta y la disciplina.
3. Toca {{action_select_files}} y elige uno o varios archivos.
4. Toca {{action_import}}.

¿Has recibido una traza por mensaje o por correo? Abre el archivo o compártelo y elige Otakam.

Si el archivo no contiene las altitudes, Otakam las busca en Internet para poder dibujar el perfil.

Algunos archivos GPX citan fotos que se quedaron en el teléfono. Otakam indica entonces cuántas son. Toca {{action_photo_folder}} y elige la carpeta que las contiene: Otakam busca allí esas fotos, también en las subcarpetas, y solo copia esas. Android no permite elegir la propia carpeta Descargas. En ese caso, mueve las fotos a otra carpeta.

![La ventana de importación](library-import)

## El menú de una traza {#menu}

Toca los tres puntos a la derecha de la traza.

| Acción | Efecto |
| {{action_zoom_to_layer}} | Muestra toda la traza en el mapa. |
| {{action_follow_track}} | Abre el panel de datos y [sigue la traza](outing#follow). |
| {{action_edit_steps}} | Abre la traza en el panel de la ruta para [cambiar sus etapas](planner#track-steps). |
| {{action_folder_stats}} | Abre los [datos completos](tracks#stats). |
| {{action_download_map}} | [Descarga el mapa](maps#along) alrededor de la traza. |
| {{action_color_by_slope}} | [Colorea las subidas y las bajadas](map#slope). |
| {{action_rename}} | Cambia el nombre. |
| {{action_move}} | Pasa la traza a otra carpeta. |
| {{action_export_layer}} | [Guarda un archivo GPX](#export). |
| {{action_share}} | Envía la traza a otra aplicación. |
| {{action_publish_layer}} | [Publica la traza](account#publish) en el sitio. |
| {{action_delete}} | Elimina la traza, después de confirmar. |

![El menú de una traza](library-track-menu)

## Ordenar las trazas {#organize}

- {{label_new_folder}}, en la parte inferior de la biblioteca, crea una carpeta.
- {{action_move}}, en el menú de una traza, la cambia de carpeta.
- Mantén pulsada una línea para arrastrarla a otro lugar.
- Una carpeta puede contener otras: {{action_new_subfolder}}, en su menú.

![Elegir la carpeta de una traza](library-move)

## El menú de una carpeta {#folders}

Toca los tres puntos a la derecha de la carpeta. Las acciones se aplican a todo su contenido: {{action_show_all}}, {{action_hide_all}}, {{action_export_folder_layers}}, {{action_color_layers}}.

{{action_folder_stats}} suma la distancia y el desnivel de todas las trazas de la carpeta.

> {{action_delete}} pregunta si también hay que eliminar el contenido de la carpeta. Lee bien la pregunta antes de responder.

![El menú de una carpeta](library-folder-menu)
![Los totales de una carpeta](library-folder-stats)

## Buscar una traza {#search}

Toca la lupa y escribe una parte del nombre de una traza o de una carpeta. Los resultados conservan su interruptor y su menú.

![Una búsqueda](library-search)

## Cambiar el color {#color}

Toca el icono a la izquierda del nombre de la traza y elige un color. Para una carpeta entera, usa {{action_color_layers}} en su menú.

![Elegir un color](library-color)

## Exportar y compartir {#export}

{{action_export_layer}} guarda un archivo GPX en el teléfono. Los relojes, los GPS y las demás aplicaciones saben leerlo. Conserva los enlaces y los campos añadidos a los waypoints, pero no las fotos. La exportación de una carpeta reúne todas sus trazas en un archivo ZIP.

En {{settings_sw_expert_mode}}, Otakam te pregunta el formato:

- **GPX**: el más extendido. Conserva los enlaces y los campos añadidos a los waypoints.
- **GeoJSON**: conserva todos los campos de los waypoints, pero no los archivos de las fotos. Útil para los programas de cartografía.

{{action_share}} envía la traza por mensaje, por correo o a otra aplicación.

![Elegir el formato](library-export)

## Los datos debajo del nombre {#numbers}

Cada traza muestra su distancia y su desnivel. Para ver otros, abre {{settings_title}}, pestaña {{settings_tab_general}}, y después {{settings_section_drawer_track_stats}}: duración, desnivel negativo, altitudes.
