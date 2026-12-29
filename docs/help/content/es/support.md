# Copia de seguridad y problemas

Proteger tus datos, actualizar la aplicación y resolver un problema.

## Guardar y restaurar {#backup}

La copia de seguridad contiene tus trazas, carpetas, waypoints, sus fotos y tus ajustes. Los mapas sin conexión no están incluidos. Tendrás que descargarlos de nuevo.

1. Abre {{settings_title}}, pestaña {{settings_tab_general}}, y después {{settings_section_backup}}.
2. Junto a {{settings_backup_create}}, toca {{action_save}}.
3. Elige dónde guardar el archivo, si puedes fuera del teléfono.

Para cambiar de teléfono, copia este archivo en el nuevo, instala Otakam y toca {{action_restore}}.

> Restaurar sustituye todo lo que contiene la aplicación. No salgas de Otakam hasta que termine.

![La copia de seguridad en los ajustes](backup-content)

## Actualizar Otakam {#updates}

Cuando hay una versión nueva, Otakam lo dice al abrirse. Toca {{update_action_install}} y confirma en la ventana de Android. La primera vez, Android pide permiso para que Otakam instale aplicaciones.

Tus trazas y tus ajustes se conservan. Para comprobarlo tú mismo, pon {{settings_label_updates}} en {{update_mode_manual}} en la pestaña {{settings_tab_general}}.

> Si se abre una ventana de Play Protect, responde sin esperar. Si no, Android deja la instalación en suspenso.

## Liberar espacio {#space}

- Elimina los [mapas sin conexión](maps#quota) y las [regiones de ruta](planner#offline) que ya no uses. Son lo que más ocupa.
- En {{settings_title}}, pestaña {{settings_tab_general}}, {{settings_section_cache}} vacía los mapas ya vistos, los puntos de interés guardados y el historial de lugares.

## Problemas frecuentes {#problems}

### El mapa se queda vacío

Comprueba la conexión. Sin red, solo se ven las zonas [descargadas](maps#offline) o ya vistas. Prueba también con [otro mapa](maps#change).

### No veo mi posición

Activa la ubicación del teléfono y permite que Otakam la use. La primera posición puede tardar un minuto. Ponte al aire libre, lejos de las paredes.

### La grabación se detiene con la pantalla apagada

Abre los ajustes de batería de Android y permite que Otakam funcione sin restricciones. Si no, algunos teléfonos cierran las aplicaciones para ahorrar energía.

### Mi traza ha desaparecido del mapa

Abre la biblioteca y comprueba el interruptor de la traza y el de su carpeta. {{action_zoom_to_layer}}, en el menú de la traza, te lleva hasta ella.

### El panel de datos no encuentra mi traza

La traza debe estar visible y tú a menos de 30 metros de ella, con la ubicación activada.

### El perfil está vacío

El archivo no contiene altitudes y Otakam no ha podido buscarlas. Impórtalo de nuevo con conexión a Internet.

### La ruta no se calcula

Sin Internet, hay que haber [descargado la región](planner#offline). Si no es eso, acerca la salida o la llegada a una carretera o a un camino.

### No aparecen los puntos de interés

Acerca más el mapa. Si hay una traza visible, solo se muestran los lugares [cercanos a ella](places#corridor).

Si un mensaje dice que el servicio no responde, el fallo no está en tu teléfono. Estos lugares vienen de servidores públicos, a veces saturados. Espera unos minutos y luego mueve un poco el mapa.

### No puedo iniciar sesión

Con una dirección de correo, abre primero el enlace que recibiste al registrarte. Mira en el correo no deseado.

## Avisar de un error o proponer una idea {#feedback}

1. En {{settings_title}}, toca el logotipo de Otakam y después {{feedback_title}}.
2. Elige {{feedback_kind_bug}} o {{feedback_kind_suggestion}}.
3. Escribe un título y una descripción. Puedes añadir hasta 4 capturas de pantalla.
4. Toca {{feedback_send}}.

> El mensaje y las capturas son públicos, en GitHub. Tu nombre y tu cuenta no aparecen. Comprueba que tus capturas no muestren tu dirección.

![El formulario](help-feedback)

## Tus datos {#privacy}

- Sin cuenta, tus trazas y tus ajustes se quedan en el teléfono.
- El historial de lugares buscados también se queda en el teléfono.
- Los mapas, la búsqueda, la ruta en línea y los puntos de interés usan servicios de Internet. Reciben la zona o el lugar solicitado.
- Cuando modificas las etapas de una traza, su posición se envía a la búsqueda de direcciones para darles un nombre, aunque la búsqueda de lugares esté apagada.
- Con una cuenta Premium, tus trazas se guardan también en el servidor de Otakam. Puedes [descargarlas o eliminarlas](account#profile).

Los detalles están en la [política de privacidad](https://otakam.com/es/privacy). Para eliminar tu cuenta, lee [esta página](https://otakam.com/es/account/delete).
