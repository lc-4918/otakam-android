# Ajustes

Todos los ajustes, pestaña por pestaña. Abre la biblioteca y toca la rueda, abajo a la derecha.

## Encontrar un ajuste {#find}

- **{{settings_tab_map}}**: los botones, tu posición, la alerta y los puntos de interés.
- **{{settings_tab_general}}**: el idioma, el tema, el almacenamiento, la copia de seguridad y las actualizaciones.
- **{{settings_tab_profile}}**: la [cuenta](account), con la sesión iniciada.

La **i** junto a un ajuste lo explica. La flecha abre los ajustes que dependen de él. Todo se aplica enseguida.

![La pestaña Mapa](settings-map)
![La pestaña Sistema](settings-system)

## El modo experto {#expert}

Añade ajustes en las pestañas. Activa {{settings_sw_expert_mode}} en la parte superior de la pestaña {{settings_tab_general}}. Es gratuito. Al desactivarlo, esos ajustes se ocultan y conservan sus valores.

## Pestaña Mapa {#map-tab}

| Ajuste | Efecto |
| {{settings_sw_planner}} | Muestra el botón. La flecha abre la disciplina por defecto, las [regiones sin conexión](planner#offline) y el color según la pendiente. |
| {{settings_sw_recording}} | Muestra el botón de [grabación](outing#record). |
| {{settings_sw_track_follow}} | Muestra el botón. La flecha abre la [elección de las estadísticas](settings#dashboard-fields). |
| {{settings_sw_geocoding}} | Muestra la lupa. |
| {{settings_sw_measure}} | Muestra el botón de medida. |
| {{settings_sw_auto_center_button}} | Muestra el botón que mantiene tu posición en el centro. Oculto, el mapa ya no se centra solo. |
| {{settings_label_gps_marker_style}} | La forma, el color y el tamaño de tu posición. |
| {{settings_section_off_track}} | La [alerta](outing#alert), su distancia, su sonido y su vibración. |
| {{settings_sw_poi}} | Muestra el botón. La flecha ajusta la distancia a las trazas. |
| {{settings_sw_track_edit}} | Muestra el botón de [edición](editing). |

## Pestaña Mapa, panel de datos {#dashboard-fields}

Elige las estadísticas del [panel de datos](outing#dashboard). Toca la flecha junto a {{settings_sw_track_follow}}. El interruptor muestra u oculta una estadística, y el número de al lado ajusta el tamaño de sus cifras.

| Ajuste | Efecto |
| {{dash_set_speed}}, {{dash_set_distance}}, {{dash_set_duration}}, {{dash_set_ascent}}, {{dash_set_descent}} | Estadísticas de la salida, desde la última puesta a cero. |
| {{follow_remaining}}, {{dash_set_eta}}, {{follow_ascent_remaining}}, {{follow_descent_remaining}} | Aparecen cuando sigues una traza. |
| {{dash_set_trip_profile}} | El perfil de la salida, debajo de los contadores. |
| {{dash_set_track_profile}} | El perfil de la traza, con tu lugar en él. |

![Elegir las estadísticas del panel de datos](settings-dashboard)

## Pestaña Mapa, continuación {#map-tab-expert expert}

| Ajuste | Efecto |
| {{settings_sw_scale}} | Muestra la escala en la parte inferior del mapa. |
| {{settings_sw_rotation}} | Permite girar el mapa con dos dedos. |
| {{settings_track_line_width}} | El grosor de las trazas en el mapa. |
| {{settings_track_direction}} | Unas marcas muestran el sentido de las trazas. |
| {{settings_simplify_render}} | Dibuja menos puntos, para las trazas muy largas. |
| {{settings_sw_gps_recenter}} | Lleva el mapa hasta ti en cuanto se activa la ubicación. |
| {{settings_sw_planner_step_numbers}} | Muestra A, 1, 2, B delante de las etapas. |
| {{settings_sw_poi_osm}} | Añade en Francia los lugares de OpenStreetMap. |
| {{settings_section_bubbles}} | El tamaño del texto, la posición y la opacidad de los globos. |

![Los ajustes adicionales](settings-expert-map)

## Pestaña Mapa, perfil altimétrico {#profile-settings expert}

Elige las estadísticas que aparecen al [ver el perfil](tracks#profile) de una traza. Estos ajustes están al final de la pestaña {{settings_tab_map}}. Toca una línea para abrirla y activa o desactiva cada dato.

| Ajuste | Efecto |
| {{settings_section_title_line_info}} | Los datos de toda la traza, encima del perfil: distancia, subida, bajada, duración, altitudes mínima y máxima. |
| {{settings_label_current_point}} | Los datos del punto bajo el dedo: distancia, altitud, pendiente, tiempo. |
| {{settings_section_font_sizes}} | El tamaño de los textos del perfil. |
| {{settings_label_smoothing}} | Suaviza las pequeñas variaciones de altitud. |
| {{settings_label_vertical_scale}} | Una altura automática o la misma escala para todas las trazas. |

![Elegir las estadísticas del perfil](settings-profile)

## Pestaña Sistema {#system-tab}

| Ajuste | Efecto |
| {{settings_sw_keep_screen_on}} | La pantalla sigue encendida mientras se sigue tu posición. |
| {{settings_status_bar_transparent}} | El mapa pasa por debajo de la hora y la batería. |
| {{settings_label_theme}} | Claro, oscuro o como el teléfono. |
| {{settings_label_language}} | Cambia el idioma de la aplicación. |
| {{settings_label_side_menu_access}} | Botón, deslizamiento desde el borde o los dos. |
| {{settings_label_basemap_access}} | Lo mismo para los mapas, desde el borde derecho. |
| {{settings_selection_vibration}} | Una vibración corta cuando eliges una traza o un lugar. |
| {{settings_section_drawer_track_stats}} | Los datos debajo del nombre de las trazas en la biblioteca. |
| {{settings_section_cache}} | [Vacía los datos que guarda](support#space) la aplicación. |
| {{settings_section_backup}} | [Copia de seguridad y restauración](support#backup). |
| {{settings_label_updates}} | [Automáticas o manuales](support#updates). |
| {{action_reset_all_settings}} | Devuelve todos los ajustes a su valor inicial. Tus trazas se quedan. |

## Pestaña Sistema, continuación {#system-tab-expert expert}

| Ajuste | Efecto |
| {{settings_label_units}} | Metros y kilómetros, o pies y millas. |
| {{settings_section_map_buttons}} | El tamaño, la opacidad y el aspecto de los botones. |
| {{settings_section_tap_tolerance}} | La precisión que se pide al dedo para tocar una traza o un waypoint. |
| {{recording_resume_same_segment}} | Después de una pausa, une o no las dos partes de la traza. |
| {{settings_section_folders}} | Dónde se guardan las importaciones, los mapas y los datos de ruta. |

![Los ajustes adicionales](settings-expert-system)
