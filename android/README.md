# DOC.AI 0.22.0

En Todas → Repositorios se incluye GitHub · daviddoc. Este acceso queda fuera de las consultas compartidas.
## Guardar código y archivos en Android

Pulsa la flecha de descarga del bloque o abre ⋮ → Archivos y código de esta conversación. Elige «Guardar código como archivo» en la fila correspondiente. Se enumeran hasta 200 bloques PRE y vínculos reconocibles cargados en el documento principal. La lista se libera al elegir o tras cinco minutos. Desplázate hasta el mensaje si el sitio descarga del documento los mensajes antiguos. El botón propio solo sustituye al del sitio cuando se identifica un control de descarga asociado a un único bloque de código. La lista sigue disponible por separado.

La exportación de código guarda el texto del bloque en UTF-8. Conserva espacios y saltos presentes en el documento. Puede diferir de un fichero original que la web haya truncado o transformado. El título del HTML puede proponer el nombre. Si falta información, revisa la extensión en el campo editable.

Las transferencias internas se preparan en la caché privada antes de la confirmación. Se verifican el tamaño conocido y las firmas reconocidas. Un documento HTML o JSON puede ser una descarga válida. Se filtran errores HTTP y algunas respuestas típicas de autenticación. La detección es heurística.

Guardar escribe en Descargas. Guardar como… permite elegir el proveedor Android. Si la escritura falla, el diálogo permite reintentar mientras se conserve la copia temporal. Cancelar descarta la copia. Compartir concede acceso de lectura al archivo seleccionado. Los archivos compartidos caducan a las 24 horas y se limpian al iniciar la app o preparar otra copia. Se necesita espacio tanto para la copia temporal como para el archivo final. Las transferencias por el puente web admiten hasta 256 MiB.

Pruebas adicionales en tests/FormatTest.java y tests/code_files.py. Los casos de navegador se ejecutan sin acceder a cuentas reales mediante Playwright y Chromium.

## Panel lateral en Android

Con una pestaña abierta, desliza el dedo hacia la izquierda desde la cabecera, el buscador, los botones o la lista para cerrar el panel. Un desplazamiento vertical sigue recorriendo la lista. En la fila de categorías, arrastra un poco para desplazarte entre los filtros o prolonga el gesto para cerrar el panel. Si abres la aplicación en el selector y hay pestañas guardadas, el gesto recupera la última. Sin pestañas disponibles, el selector permanece abierto.

Abiertas, Favoritas y Todas comparten la misma cabecera, buscador y lista. Al cambiar de sección se limpia la búsqueda y se recupera la posición de cada lista mientras el panel siga abierto. La animación de entrada se ejecuta al abrir el panel lateral.

Las pruebas DrawerGestureTest.java y drawer.py cubren la lógica de los gestos y la estructura del selector. La fluidez y el tacto requieren validación en un dispositivo.

## Archivos de versiones de GitHub

DOC.AI reconoce enlaces directos de GitHub Releases al tocar un enlace o abrirlo en una pestaña emergente. Conserva la dirección original para que la descarga se inicie desde GitHub y siga la redirección al archivo. Si el enlace sin parámetros termina en .apkapk, propone probar .apk con confirmación. Se mantiene la opción de abrir el enlace original en el navegador. Los vínculos con parámetros de firma no se modifican.

Para descargar dentro de DOC.AI deja desactivada «Abrir APK y descargas de GitHub en el navegador» en Configuración → Descargas.

## Descarga de imágenes de Gemini

Pulsa Descargar en la propia respuesta de Gemini. El guardado predeterminado vuelve a Descargas. Si ya activaste expresamente el selector, puedes desactivar «Priorizar «Guardar como…»» en ⋮ → Descargas · progreso e historial → Configurar descargas.

Esta versión conserva temporalmente la referencia del Blob si procede de un marco del mismo origen que desaparece. En una pestaña de Gemini se admiten también imágenes procedentes de marcos HTTPS externos o con origen aislado (blob:null). Cada marco puede comunicar una referencia temporal. Solo se piden datos al marco cuando coinciden la pestaña, la URL exacta del archivo y el aviso de descarga, antes de mostrar el nombre y confirmar el guardado. Los datos se envían a Android por bloques binarios y no pasan por el documento principal. Se comprueba el orden, la longitud y la firma de formato de imagen. El límite de esta vía son 32 MiB. El marco debe seguir activo hasta el final de la transferencia.

Si falla el intento, el diagnóstico distingue entre un marco no localizado, una interrupción de la transferencia y un archivo incompleto. Para registrar también el tipo de marco y el dominio del enlace (si lo tiene), activa el registro detallado antes de pulsar Descargar.

Las pruebas tests/frame_image.py y tests/isolated.py reproducen en Chromium la eliminación del marco creador y la descarga de JPEG desde marcos externos y aislados. Simulan la mensajería con Android. No sustituyen la comprobación en un teléfono con una sesión real de Gemini.

## Probar la fase 1 en Android

En ⋮ → Descargas · progreso e historial → Configurar descargas elige Automático, ArrayBuffer o Base64. Automático usa bloques binarios de hasta 192 KiB en las páginas compatibles y conserva la lectura anterior si la función falta o el canal deja de responder. El modo ArrayBuffer exige el canal binario para las transferencias web. La descarga HTTPS nativa usa su propio flujo de datos. No hay conversión de imágenes al descargar el original.

Deja Automático para empezar. Para comparar, cambia solo el modo a Base64 y solicita una descarga nueva. Si falla después de elegir carpeta, prueba con el selector desactivado. En Descargas → Diagnóstico de descargas puedes copiar el último fallo interno durante diez minutos sin activar el registro detallado.

En la web de ChatGPT, ⋮ → Biblioteca de archivos de ChatGPT abre la biblioteca en el perfil activo. La disponibilidad de cada archivo depende del servicio.

La prueba tests/binary.py usa Chromium y simula la recepción de mensajes binarios, el cambio de método y la comparación de contenido del APK. No ejecuta el selector del sistema ni una sesión real de Android.

## Archivos de chats en Android

Pulsa el enlace del archivo y confirma el guardado. Para enlaces Blob del mismo origen se admite una segunda señal de la página cuando WebView no avisa. Los avisos repetidos del mismo enlace se agrupan durante dos segundos. El archivo temporal no se envía al navegador. Las respuestas HTTP 206 solo se aceptan si el rango abarca todo el archivo y coincide con la longitud declarada.

La opción de enviar los APK y las descargas de GitHub al navegador se activa en Configuración → Descargas. De forma predeterminada se usa DOC.AI. Se respeta una preferencia guardada anteriormente. Los enlaces externos pueden mostrar «Usar navegador». Se envía la URL del archivo con sus parámetros y sin copiar las cookies de DOC.AI. La sesión del navegador y sus preferencias determinan si se muestra un diálogo de guardado y si se necesita iniciar sesión. Los enlaces blob: y data: se procesan en DOC.AI.

En ⋮ → Descargas · progreso e historial → Diagnóstico de descargas puedes activar el registro durante diez minutos. La prueba tests/chat_apk.py recibe como argumento un APK y compara sus bytes tras simular una descarga sin aviso del navegador.

## Descarga del original en Android

Usa el botón de descarga del servicio. La ruta de descarga original nunca recurre al lienzo de la vista previa. Se comprueba la longitud cuando es conocida y fiable. Para los formatos de imagen habituales se comprueba la firma del contenido. Una web puede limitar la calidad que entrega.

Si no aparece el diálogo o falla la descarga, abre ⋮ → Recuperar archivo original en la misma página antes de 60 segundos. Se conservan referencias a un máximo de dos archivos de hasta 32 MiB cada uno cuando la página solicita un Blob de respuesta HTTP 200 marcado como adjunto mediante Response.blob o XMLHttpRequest, o pulsa un enlace de descarga con un Blob conocido. No se repiten las peticiones POST ni se clonan las respuestas. No se elige un archivo por similitud con una miniatura. Los enlaces HTTP directos no se guardan en esta lista. Los marcos de terceros, las peticiones efectuadas fuera del documento y los enlaces de un solo uso pueden impedir la recuperación.

La ruta HTTPS nativa comprueba cada salto y solo consulta las cookies del perfil de la pestaña para el destino concreto si es del mismo origen o está contemplado en DownloadOrigin.session. Las reglas específicas para Gemini, AI Studio, NotebookLM, Flow, ChatGPT, Claude, Copilot y Mistral no garantizan la compatibilidad con todos sus proveedores de archivos.

En Configuración → Diagnóstico de descargas, activa el registro durante 10 minutos, repite el intento y vuelve al mismo menú para copiarlo. Guarda en memoria hasta 24 eventos de transferencias internas. No incluye el nombre del archivo, rutas, parámetros de enlaces, cookies ni contenido. No recibe eventos si la web no llega a iniciar una transferencia interna. Los dominios sí son visibles en el informe. Desactivar borra el registro.

La prueba tests/originals.py usa dos peticiones POST simuladas, una por mecanismo, con un PNG de 2048 × 2048 y una vista previa de 128 × 128. Verifica los bytes completos sin repetir ninguna petición.

## Descargas de las IA web

En cualquier pestaña integrada, pulsa ⋮ → Descargas · progreso e historial. También está en Herramientas. Pulsa una descarga activa para ver el progreso y cancelarla. Ocultar deja continuar la transferencia. Si el servidor no indica el tamaño total se muestran los bytes recibidos. Los archivos públicos delegados a Android se supervisan durante la sesión. Las descargas de modelos tienen su propio gestor.

Se conservan los últimos 30 resultados en el dispositivo con fecha, nombre, servicio y estado. Borrar historial no elimina archivos. Reintentar solo se ofrece durante la sesión para enlaces recuperables y requiere que la pestaña de origen siga abierta en la misma página. Si el enlace caducó o la web eliminó el archivo, solicita uno nuevo. No se guardan las URL en este historial.

Mantén pulsada una imagen o abre ⋮ → Guardar imagen visible. Elige la imagen por tamaño y posición. La descarga original de cada servicio suele ofrecer mejor resolución. Una vista previa puede tener menor calidad. La copia PNG de los píxeles exige que la página permita leerlos y no supere 12 megapíxeles.

Las URL temporales se asocian a su propia pestaña. Los marcos del mismo origen pueden entregar el archivo al documento principal. Las referencias de recuperación tras una revocación se limitan a dos objetos de hasta 32 MiB durante 15 segundos. El archivo seleccionado queda reservado durante un máximo de dos minutos. El paso de datos web a Android usa bloques de hasta 192 KiB y un máximo de 256 MiB por archivo generado. Puede haber restricciones adicionales del servicio o del sistema.

Las pruebas de tests/transfers.py simulan los dominios del catálogo en Chromium sin conectarse a cuentas reales. tests/gemini.py cubre imágenes, revocaciones y marcos del mismo origen.

## Compartir una conversación en Markdown

Abre el menú de tres puntos del chat local o de la pestaña web y elige «Compartir conversación (.md)». Revisa el número de mensajes y pulsa Compartir para elegir una aplicación o Guardar para conservar una copia. El archivo temporal se comparte con permiso de lectura y deja de estar disponible mediante el proveedor al cabo de 24 horas. Puede desaparecer antes si Android elimina la caché. Los archivos antiguos se limpian al preparar otra exportación.

En local se incluye el saludo y el texto guardado de todos los turnos de la rama abierta, aunque queden fuera del contexto del modelo. Los documentos integrados como texto en las preguntas forman parte de la exportación. Se excluyen los borradores, el razonamiento almacenado por separado, las métricas y los archivos adjuntos.

En las webs se recorre el chat abierto y se convierte a Markdown el texto accesible, sin pulsar botones ni crear enlaces públicos. Espera al final de la respuesta y mantén la pestaña abierta. El resultado depende del diseño del servicio y de los mensajes que permita cargar. Revisa el archivo antes de enviarlo, especialmente cuando se advierta de una exportación parcial. No se incluyen los archivos binarios. La opción anterior para extraer una sola respuesta sigue disponible.

Las pruebas de conversación se ejecutan con Python, Playwright y Chromium mediante tests/conversation.py.

## Descargas

Se comparan el nombre del enlace, las cabeceras y la URL. Si el nombre es genérico, se identifican el contenedor WAV y los APK con manifiesto binario. Cuando se desconoce el título se usa Audio.wav, el identificador de paquete con la versión o Aplicación.apk. El nombre definitivo aparece al terminar. Mantén la pestaña abierta durante la descarga. El análisis del formato no verifica el origen ni la seguridad de una aplicación.

## Tablas del chat local

Las tablas usan el ancho disponible desde que se reconoce su cabecera, también al abrir el historial. El Markdown original se conserva al copiar.

## Copilot

La entrada de Copilot utiliza https://copilot.cloud.microsoft/home?auth=2&home=1. Al restaurar la página de inicio se reconstruyen los parámetros fijos. GitHub Copilot conserva su entrada independiente.

## Barra de navegación web

En Herramientas → Pestañas y configuración → Inicio y navegación → Posición de la barra elige Arriba o Abajo. La posición se aplica a todas las pestañas, la búsqueda en la página, los adjuntos pendientes y el indicador de carga. El ajuste inicial es Arriba. Se incluye en la exportación de configuración.

Guía de optimización y mediciones en [Rendimiento local](docs/Rendimiento-0.16.md).

## Icono de Android

El vector de 108 dp usa escala 1,46 y desplazamiento 18,96 en ambos ejes. La variante redonda añade un margen del 16 % por lado. Para regenerar los diez PNG desde icon/docai.svg ejecuta bash icon/generate.sh con librsvg, Cairo, cc e ImageMagick. El 82 % y el 66 % corresponden al lienzo completo del SVG.

## Recorrer pestañas

Toca las dos flechas para avanzar en el orden de Abiertas. Mantén pulsadas las flechas para retroceder. Se vuelve al principio o al final al completar la vuelta. Con una sola pestaña se abren las favoritas. Mantén pulsado el título de la web para volver a la última pestaña usada. En vista dividida, si la siguiente ya se ve, pasa a ser la activa. Si no, sustituye a la activa conservando la otra web.

## Panel de navegación

Prompts abre la biblioteca e Historial abre las consultas. El lápiz permite escribir un borrador y elegir varias IA. Abiertas, Favoritas y Todas cambian la lista y la pestaña seleccionada se subraya. Los iconos de los dos accesos se ocultan juntos si falta anchura para las etiquetas.

## Abrir archivos descargados

Al terminar una descarga web, pulsa Abrir para verla con una aplicación compatible o Cerrar para dejarla en Descargas. Las descargas finalizadas mientras usabas otra aplicación se ofrecen al regresar a la pantalla web de DOC.AI. Si hay varias, se presentan de una en una. Los modelos GGUF de Hugging Face mantienen su propio proceso de importación.

Los archivos APK muestran Instalar. Si Android lo solicita, autoriza las instalaciones desde DOC.AI y vuelve a la aplicación. Android mostrará el instalador del sistema y podrás confirmar o cancelar. Instala únicamente APK de procedencia conocida. Puedes retirar el permiso después desde Ajustes de Android. Si no se puede abrir el archivo, DOC.AI intenta mostrar la carpeta de descargas.


## Importar agentes desde ChatterUI

En Agentes locales, pulsa Importar de ChatterUI y selecciona la copia ZIP v1 sin descomprimirla. Revisa las fichas mediante el icono del ojo. Elige un modelo común o deja la asignación para más adelante. Los agentes con nombres repetidos aparecen desmarcados. Al seleccionarlos, se añaden con un número al final del nombre y se conservan las fichas anteriores.

Cada ficha incluye nombre, foto, descripción, personalidad, escenario, ejemplos, saludo e instrucciones. El perfil de usuario se importa por separado si lo marcas y sustituye el nombre y la foto actuales. El proceso es local, lee la base de datos en modo de solo lectura y guarda la selección en una transacción. No importa conversaciones, claves, ajustes ni modelos. Se admite un ZIP de hasta 256 MiB con una base de datos de hasta 128 MiB, 100 fichas y 12 MiB de fotos en total. Usa solo copias de confianza.

Para probar la lectura desde el código fuente, ejecuta python tests/chatter.py con la ruta del ZIP como argumento. Requiere JDK, Python y Pillow. La copia de usuario no se distribuye con el proyecto.


## Chat y navegación

DOC.AI utiliza temas de Android con tinta y papel en blanco y negro según el modo del sistema. El fondo de la ventana se aplica antes de dibujar el contenido. Las webs oscuras esperan al primer contenido visible, con un límite de 2,5 s para revelar la vista si falla la notificación de carga. Las páginas externas conservan sus propios estilos.

El chat local comparte tarea con el catálogo y mantiene el motor en su proceso separado. Al volver desde Recientes se conserva la pantalla activa. Al reconstruir la actividad, se intenta recuperar la conversación y la posición guardadas por Android. Una ejecución interrumpida por la terminación del proceso no se reanuda automáticamente. El inicio configurado se aplica al arrancar de nuevo.

El chat sigue la última línea tras los cambios de tamaño del mensaje y del teclado. Desplázate hacia arriba para pausar el seguimiento y vuelve al final para recuperarlo. Un envío nuevo lo reactiva.

## Tiempo hasta el primer token

En Agentes locales → Carga y memoria, «Adelantar instrucciones» viene activado y requiere la precarga del modelo. La preparación nativa admite hasta 768 tokens por defecto y no genera una muestra. El envío real siempre incluye las instrucciones completas y llama.cpp valida la coincidencia del prefijo en la misma conversación. Esta operación anticipa trabajo y puede usar CPU aunque no envíes una pregunta. Se omite con presupuestos, memoria semántica, MTP o KV persistente, y se respeta la protección por RAM. El campo «reutilizados» permite comprobar el resultado.

Resultados y límites de la prueba de escritorio en tests/resultados-0.15.0.txt.


## Descargas web
 
El diálogo de archivos generados permite editar el nombre antes de guardar. Se usa el atributo download, el nombre del objeto File o el nombre indicado en Content-Disposition. Si faltan los tres, escribe el nombre completo con su extensión. Para APK se indica el tipo application/vnd.android.package-archive.

Cuando una página HTTPS crea un archivo Blob y retira su enlace al pulsarlo, DOC.AI conserva temporalmente la referencia para poder confirmar la descarga. Mantén abierta la pestaña y pulsa Guardar antes de dos minutos. Se conservan hasta dos clics pendientes por página, con un límite de 256 MiB por archivo. El acceso temporal se libera al confirmar, cancelar con el botón o agotar el plazo. Los enlaces caducados en el servidor y los archivos creados en marcos de otro origen pueden requerir una nueva descarga desde el sitio.

Pruebas con Node y Playwright para Python en tests/blob.cjs y tests/revoke.py. La variable CHROMIUM permite indicar el ejecutable del navegador.

## Rendimiento y RAM

Abre Herramientas → Rendimiento y RAM. También está en Configuración y en Agentes locales → Carga y memoria. El perfil Equilibrado usa tres pestañas residentes, tres minutos de inactividad del GGUF y un margen de 1024 MiB. Ahorro usa una pestaña, un minuto y 1536 MiB. Alto rendimiento usa cinco pestañas, diez minutos y 768 MiB. Si ya guardaste valores personalizados se respetan al actualizar. Tocar un perfil sustituye esos tres valores. El límite se aplica a webs residentes, la lista de abiertas se conserva.

La app lee la memoria disponible y el umbral de presión de Android. Al preparar un modelo se tienen en cuenta los bytes del archivo, con una espera de coordinación de hasta 550 ms en el hilo del motor. El modo de prioridad con ajuste automático reduce el objetivo a una web durante la carga. Las dos vistas de una comparación siguen protegidas. La protección de precarga puede posponerla si hay poca RAM, pero permite enviar una consulta manual. El tamaño de un GGUF solo aproxima la memoria necesaria.

El monitor consulta la memoria proporcional de los dos procesos de DOC.AI cada cinco segundos mientras se muestra. Android puede devolver muestras anteriores. La cifra del proceso local incluye el chat, el motor y sus pesos residentes. No suma procesos de renderizado aislados ni es comparable directamente con el RSS mostrado dentro del chat.

Con el seguimiento web habilitado, el detector de la página envía una señal de cambio sin contenido a DOC.AI en WebViews compatibles. La aplicación verifica el origen y consulta el estado de la respuesta. Como respaldo, la revisión ordinaria pasa a 30 segundos en reposo y 8 durante una generación. Si no se admite el canal, se utiliza la revisión periódica. Las webs, Android y el fabricante pueden retrasar la detección en segundo plano.

Si activas Liberar webs ocultas al recibir la respuesta, se conserva el aviso en Actividad y se intenta liberar la WebView tras la respuesta. Se evita destruir páginas visibles, en carga o generando, adjuntos pendientes, descargas gestionadas en la página, editores con borradores detectables y reproducción multimedia activa. Un editor personalizado puede ocultar cambios al detector. Guarda textos importantes antes de cambiar de pestaña. Una web liberada puede necesitar recarga y reconstrucción del chat por el proveedor.

Pruebas incluidas en tests/RamPolicyTest.java y tests/events_qt.py. La segunda utiliza PySide6 y documentos simulados sin conexión. El archivo tests/resultados-0.14.0.txt recoge pruebas de la compilación, sin medición de consumo físico en el teléfono.

## Actividad y notificaciones

En el menú lateral, pulsa la campana junto al buscador. También puedes abrir Herramientas → Notificaciones. En el chat local la campana abre el mismo centro. Activa Avisarme al terminar y concede el permiso en Android. Usa Enviar aviso de prueba. Puedes elegir sonido, vibración, previsualización, avisar solo fuera del chat y los servicios o agentes que te interesan. Las preferencias de los canales de Android tienen prioridad. La vista previa se limita a 160 caracteres y está apagada por defecto.

En local, el resultado se registra al terminar el motor. Mantener el GGUF activo mientras responde es opcional, viene apagado y añade un servicio en primer plano con aviso persistente durante la generación en el dispositivo. Puede mantener la CPU despierta hasta 30 minutos por solicitud y aumentar el gasto de batería. No reanuda trabajos después de forzar el cierre. Los motores remotos de los agentes no activan este servicio. Para volver a una generación en curso toca su aviso. Si hay una tarea local activa, termina o detén esa tarea antes de entrar en otro chat local.

En web activa también Detectar respuestas en las webs compatibles. El detector busca señales de generación y una respuesta estable después de desaparecer el control de parada. Se ejecuta dentro del perfil del sitio y no necesita activar el guardado de consultas. En Abiertas, el círculo animado indica generación, el punto indica una respuesta pendiente y la exclamación una interrupción. Las pestañas activas pueden superar temporalmente el límite de memoria. Puedes desactivar esta opción. La detección es experimental. No sustituye a los avisos push de los proveedores y puede fallar con cambios del sitio, tareas asíncronas, pestañas suspendidas o cierres del proceso. Solo funciona con vistas integradas abiertas.

El centro agrupa las tareas en curso, las pendientes de lectura y las recientes. Se guardan metadatos de actividad, incluido el destino de la conversación, en la base de datos privada sin copiar las respuestas en el registro. Las rutas web excluyen parámetros y fragmentos, por lo que algunas webs podrían abrir la portada. Limpiar tareas terminadas conserva el historial de conversaciones.

Se ha comprobado el detector con DOM simulados de diez servicios en Qt WebEngine, sin usar cuentas reales. Ejecuta PYTHONPATH con PySide6 instalado y QT_QPA_PLATFORM=offscreen python tests/activity_qt.py desde la raíz, o node tests/activity.cjs con Playwright y Chromium. Queda pendiente probar en un teléfono Android los avisos, la navegación desde ellos y el funcionamiento con la pantalla bloqueada.

## Descargas y navegación

Las descargas del mismo origen se intentan en la propia sesión web. Si no se puede empezar a leer, la segunda vía usa HTTPS con cookies del perfil solo para el origen inicial. No se envían esas cookies a otros dominios. Al guardar desde la página se transfieren bloques de 192 KiB y el límite es de 256 MiB. La web puede invalidar enlaces temporales o requerir permisos propios. Mantén la pestaña abierta hasta recibir el aviso de guardado. Para comprobar los bloques con archivos reales ejecuta `node tests/blob.cjs out/DOC*.apk`. Las pruebas son simulaciones y no sustituyen una descarga en Android.

La barra de navegación web y la búsqueda en la página se sitúan arriba, debajo del área de estado de Android. La línea de carga aparece bajo la barra.

## Markdown en Android 0.12.0

Los mensajes del chat y el detalle del historial usan Markwon 4.6.2 y CommonMark 0.14.0 con tablas y tachado. El botón Copiar, Al borrador y la exportación usan el texto original. La selección manual de Android conserva la presentación de la selección. Copiar código permite elegir un bloque sin sus delimitadores. Los chats anteriores usan el nuevo formato sin migrar la base de datos. El navegador integrado respeta los controles de cada proveedor.

En deps/md se incluyen los JAR de Maven Central y los classes.jar de los AAR de Markwon core, ext-tables y ext-strikethrough. Sus recursos de identificadores se integran en res/values. La compilación de esta entrega reutiliza libdocia.so de la versión 0.11.1 sin cambios mediante DOC_AI_NATIVE. Sin esa variable, build.sh ejecuta la compilación nativa. El paquete de fuentes no contiene la clave privada. El test tests/MarkdownTest.java comprueba la estructura del documento y el código extraído con tests/markdown.md.

Aplicación Android 10 o superior con ARM64. La interfaz se ha implementado con vistas Android y el sistema visual Ink del ZIP adjunto. Utiliza Public Sans y un subconjunto de Material Symbols Outlined. Los textos de licencia acompañan a los recursos. El contenido de cada web mantiene su propio diseño.

## Instalación y datos anteriores

Instala 0.11.1 sobre 0.11.0, 0.10.0, 0.9.0, 0.8.0 o 0.7.0 sin desinstalar. Se mantienen el paquete es.doca.ia.mobile y la firma. La instalación 0.6.0 sigue siendo independiente.

## Diálogos en 0.11.1

InkDialog reúne las listas, confirmaciones, selección múltiple y avisos propios de DOC.AI. La selección de modelo muestra el modelo activo, el origen y, cuando se conocen, el tamaño y el estado en memoria. Desde cinco modelos se puede filtrar la lista. Android sigue gestionando los permisos, la selección de archivos y las ventanas de otras aplicaciones.

Ejecuta python3 tests/dialogs.py para la comprobación estática. En Android conviene probar el cambio de modelo con una lista filtrada, el cierre con Atrás, adjuntar varios documentos y la lectura del resultado de la comprobación GGUF en ambos temas y en horizontal.

## Novedades 0.11.0

Consulta [Motor local, favoritos y conversaciones](docs/Motor-0.11.md) para configurar Jinja, MTP y los presupuestos independientes de contexto.

## Inferencia local en 0.10.0

La precarga incluye la reserva del contexto. Las estadísticas distinguen el modelo, la memoria de cálculo preparada y el prefijo reutilizado. En Carga y memoria puedes elegir el perfil de muestreo Equilibrado, Conservador o Creativo. Consulta [la comparación y las pruebas](docs/ChatterUI.md).

En Agentes locales → Carga y memoria puedes activar la precarga, cambiar el tiempo de inactividad entre 1 y 30 minutos y ajustar la compatibilidad con Gemma 4. La app conserva los pesos tres minutos por defecto si no has guardado un intervalo. El uso del chat renueva la espera. Cambiar de modelo, liberar RAM manualmente, un aviso crítico de memoria o el cierre del proceso por Android pueden acortarla. Con el dispositivo suspendido el temporizador puede ejecutarse más tarde.

El texto Modelo reutilizado indica que el motor conservó los pesos. Los tokens reutilizados solo miden el prefijo de contexto aprovechado. Puede haber cero en la primera pregunta o en otro chat con el mismo modelo. Precargar no implica que Android mantenga todas las páginas físicas del archivo en RAM.

Si la última respuesta contiene una repetición como la de la incidencia, pulsa Reintentar la última pregunta en una rama limpia. Se conserva la conversación original. El motor detecta ciertos bucles y valores inválidos y reintenta una vez. No valida la exactitud de los datos generados. En Motores y modelos puedes comprobar localmente el SHA-256 de gemma-4-E2B-it-Q4_K_M.gguf frente a la copia de Unsloth probada. Un resultado diferente también puede corresponder a otra edición.

Para reproducir la prueba en Linux con JDK 21, CMake, Ninja y g++, ejecuta bash tests/host.sh desde la raíz y después java -Djava.library.path=out/host -cp out/host es.doca.ia.Capitales /ruta/al/modelo.gguf. Se comprueban precarga, dos preguntas, caché y liberación. En la prueba de escritorio del perfil conservador respondió Madrid en el segundo turno y reutilizó 261 de 285 tokens. La tabla inicial contenía errores. Falta validar en Android físico.

## Compartir desde Android

- Elige Compartir → DOC.AI o selecciona texto y pulsa Consultar en DOC.AI en aplicaciones que admitan el menú de procesamiento de texto. El original permanece sin editar. Puedes resumir, explicar, corregir o traducir, escribir tu propia instrucción o usar el bloc para varias IA.
- Revisa los archivos, hasta ocho por consulta, y el texto. Elige un agente o una IA integrada. Los proveedores externos configurados para abrir en otro navegador no aparecen. Usa la búsqueda para acceder a las webs fuera de las primeras 16.
- Con una web, DOC.AI crea una pestaña independiente. Usa Adjuntar o Añadir fuente en esa web. El selector ofrece los archivos pendientes compatibles y pide confirmación. Al aceptar, la página puede leerlos y empezar a subirlos. El dominio mostrado es el de la página principal. Si hay una sola selección, repite el paso para cada archivo. El proveedor puede exigir otro procedimiento, rechazar un tipo o no ofrecer un selector. La cruz del panel descarta los pendientes, sin retirar archivos ya entregados.
- Insertar texto intenta completar el editor sin pulsar Enviar. Si el campo ya contiene un borrador o no es compatible, puedes copiar el texto. La barra de pendientes no se guarda al cerrar la aplicación.
- Con un agente se prepara un nuevo borrador. El motor local admite documentos de texto, PDF con texto desde Android 15, DOCX y ODT sencillos y una imagen con un modelo visual y su proyector. El total de texto debe caber en 50 000 caracteres y en el contexto. Al enviar a un servidor Ollama se solicita confirmación adicional.

## Adaptaciones visuales reversibles

En Herramientas → Adaptaciones visuales hay ocho interruptores independientes, inicialmente desactivados, y un botón para desactivarlos todos. Desde ⋮ en la web también puedes probar el diseño móvil o volver al original. No es necesario recargar. Las preferencias de adaptación se guardan en el dispositivo y se excluyen del archivo de configuración. Son independientes del zoom, escritorio y tema.

Las reglas de estilo se limitan a selectores por dominio para lectura, código, cajas de texto y controles. No ocultan elementos ni automatizan acciones. Si el sitio cambia, pueden perder efecto o producir desajustes. Las páginas de autenticación identificadas quedan fuera. Desactivar las reglas retira la hoja de estilo inyectada.

Se probaron las ocho adaptaciones en páginas simuladas con Chromium y Playwright, incluyendo retirada, borrador y acceso. Para repetir, ejecuta CHROMIUM=/ruta/a/chromium node tests/mobile.cjs. Las pruebas no cubren sitios autenticados ni un Android físico. Los filtros y orígenes están en tests/ShareTest.java.

## Pantalla de inicio y rendimiento

- Herramientas → Pestañas y configuración → Al abrir DOC.AI permite elegir Favoritas (inicial), Abiertas, Todas las IA, Última IA abierta, Una IA concreta, Agentes locales, Biblioteca de prompts o Historial. También puedes mantener pulsado un servicio integrado y elegir Abrir esta IA al iniciar. Si la IA falta o se ha configurado para un navegador externo se abre Favoritas. Se aplica al arrancar y al recibir una apertura desde el icono. Al reanudar la misma tarea se conserva la pantalla en uso. Compartir texto abre el panel de revisión.
- Menú lateral establece por separado Abiertas (inicial), Favoritas o Todas las IA. Se exportan ambas preferencias.
- Preparar el motor web adelanta la inicialización de AndroidX WebKit sin navegar. La precarga opcional contacta con una única IA integrada y utiliza su sesión, solo al arrancar en el selector, con memoria suficiente y una red validada que Android marque como no medida. Está desactivada por defecto y tras importar preferencias. Los favicons son independientes.
- Las filas del catálogo se crean según se necesitan y se reutilizan. Se precalcula el índice de búsqueda. Las dos últimas vistas pueden seguir montadas si el límite lo permite. El progreso se actualiza sin modificar el tamaño del contenedor. Los perfiles conservan su separación y la escritura de cookies se hace fuera del hilo de interfaz.
- Se han probado 816 combinaciones de la lógica de inicio y precarga con tests/LaunchTest.java. También se comprobaron recursos, catálogo, adaptadores simulados, esquema SQLite, firma y alineación. No se midieron tiempos de carga ni se ejecutó la interfaz en Android físico.
- build.sh recompila el motor nativo desde los fuentes. La biblioteca de 0.8.0 carece de las nuevas funciones JNI.

## Novedades y uso de DOC.AI 0.6.0

- Agentes locales → Importar agente admite fichas JSON y PNG con metadatos de texto chara o ccv3. Revisa los campos y asigna un modelo antes de guardar. Desde el lápiz del agente exporta una ficha v2 JSON o PNG. Guarda nombre, descripción, personalidad, escenario, ejemplos, instrucciones y saludo. La foto y opcionalmente la memoria se guardan en extensiones de DOC.AI. La memoria va desmarcada al principio. La exportación es legible por el destinatario. No incluye chats, modelos, ajustes de ejecución ni campos avanzados como libros de personaje. El recuento de la descripción es aproximado hasta que está cargado el modelo elegido.
- Pulsa + junto al borrador. Los documentos se convierten en texto editable que se guarda en la conversación al enviar. Se admite texto UTF-8, Markdown, CSV, JSON, DOCX y ODT sencillos y PDF con texto desde Android 15 (hasta 100 páginas). No hay OCR. El límite de extracción es de 49 000 caracteres y la entrada debe caber en el contexto. Al continuar en Ollama, los textos pueden reenviarse como parte del historial tras la confirmación.
- Para visión, descarga el GGUF de chat y su proyector del mismo repositorio. Prueba unsloth/gemma-4-E2B-it-GGUF, gemma-4-E2B-it-Q4_K_M.gguf y mmproj-F16.gguf. En Motores y modelos → Visión elige el mmproj. Adjunta una imagen por turno. Se convierte a JPEG de hasta 1024 píxeles por lado. Solo se utiliza para ese envío local, queda una indicación en el chat y hay que adjuntarla de nuevo para repetir el análisis. No se envían imágenes a Ollama. Evita proyectores de otras familias o versiones.
- En la conversación, pulsa la línea RAM para consultar tokens acumulados de entrada y salida de los turnos guardados. Se suma el contexto reenviado. Las ramas heredan los conteos de las respuestas copiadas. El medidor de memoria muestra RSS del proceso local y memoria disponible del sistema. Los tokens por segundo miden la generación entre la primera y última entrega a la interfaz. JNI agrupa fragmentos rápidos, con primer envío inmediato y umbrales de 55 ms o 256 bytes. El tiempo total puede incluir la carga y el guardado de caché.
- Pulsa Regenerar o crear rama al pie de una respuesta. Se crea una conversación independiente con una copia de los mensajes hasta el punto elegido. Al regenerar se repite la pregunta con el modelo actual. La rama usa la memoria del agente y empieza sin resumen.
- Las siguientes opciones son individuales y voluntarias. El resumen automático se activa al alcanzar el 80 % del contexto o cuando el motor recorta turnos. Conserva al menos dos intercambios recientes, resume hasta doce antiguos por generación y mantiene los originales. Se puede consultar, editar o vaciar desde Memoria y resumen. Un resumen puede perder detalles. Si un turno aislado es demasiado grande, redacta una nota manual.
- La caché KV en disco se limita al último chat persistente de texto compatible. Se guarda en el directorio privado de caché y Android puede eliminarla. Exige más de 512 MiB de espacio libre para intentar guardar. El modelo, la configuración y el prefijo de tokens deben ser compatibles. Se excluyen modelos recurrentes e híbridos. Bórrala desde el menú del chat. No es una copia de seguridad.
- Memoria semántica usa opcionalmente un GGUF tipo BERT de hasta 512 MiB. Escribe una nota por línea en Memoria. Para más de tres notas, se comparan embeddings de la pregunta y las notas y se recuperan las tres más cercanas. No se indexa todo el historial. Con un codificador incompatible se intenta utilizar la memoria completa. Se recomienda uno multilingüe para español. La primera consulta requiere calcular los vectores.
- Empieza por CPU con cuatro hilos y lote 128. Preferir núcleos rápidos depende de las frecuencias y permisos que permita leer Android. Vulkan es experimental y permite solicitar 4, 8 o todas las capas. El rendimiento, RAM, estabilidad y temperatura dependen del controlador. Si falla, edita el agente y vuelve a CPU antes de enviar. Para imágenes con 8 GB libera otras aplicaciones y prueba contexto 4096 con salida 1024.
- Se han probado en CPU de escritorio la lectura de imagen con Gemma 4 E2B y mmproj F16, la caché tras liberar y recargar el modelo, la producción de embeddings de 384 dimensiones con MiniLM Q8, el intercambio JSON y PNG, migración y ramificación. Pendiente de validar en un Android físico la interfaz, el acceso a documentos, los controladores y las cifras de rendimiento.

## Cambiar de modelo y conservar la personalidad

En Agentes locales, abre la conversación y pulsa las dos flechas o el nombre del modelo. El cambio afecta al agente seleccionado y sus chats. Las instrucciones, el nombre, las fotos, la memoria y las conversaciones permanecen vinculadas al agente. Se guarda el nombre del motor en las respuestas nuevas. Un cambio de modelo invalida la caché de cálculo. La interpretación de las instrucciones depende de cada modelo.

En la biblioteca de motores puedes importar, vincular, buscar en Hugging Face o conectar Ollama. Los GGUF se ejecutan sin conexión. Ollama requiere un servidor ya configurado. Admite HTTP en 127.0.0.1 y HTTPS en otros equipos sin credenciales ni redirecciones. No expongas un servidor privado a Internet. Antes de cada consulta, revisa el destino. El servidor recibe el nombre del usuario, las instrucciones, la memoria, el resumen, el historial reciente y la consulta. El servidor gestiona su propia ventana, el recorte y la caché. Los ajustes locales de lote, hilos y caché solo corresponden a GGUF. Las webs del catálogo conservan sus propios chats y no reciben automáticamente el contenido de los agentes.

## Controles de razonamiento

En Editar agente se puede seleccionar el valor predeterminado del modelo, activar o desactivar el razonamiento en Gemma 4 y Qwen3 con plantilla conmutable. La activación permite razonar y el modelo puede responder directamente. En Ollama se utiliza el control booleano think si se especifica. Si el servidor pide un nivel en vez de un booleano, elige Predeterminado. Otras arquitecturas GGUF usan el comportamiento de su plantilla.

El texto marcado por el modelo se muestra oculto, plegado o desplegado. La opción de conservación está desactivada inicialmente. Si se activa, el bloque queda en la base privada del teléfono. Desactivarla no borra lo guardado antes. El historial que se reenvía, el resumen y el Markdown usan la respuesta final sin esos bloques. Solo se reconocen bloques etiquetados con think, reasoning y el canal de pensamiento de Gemma 4. Ocultar el bloque no ahorra sus tokens. Si una respuesta agota el presupuesto durante el razonamiento, desactívalo o aumenta el máximo de salida y revisa el contexto.

## Memoria y chats largos

Abre ⋮ → Memoria y resumen. La memoria editable viaja con el agente a todos sus chats. El resumen pertenece a una conversación. Resumir el siguiente bloque prepara una propuesta con el GGUF activo, el resumen previo y hasta doce turnos pendientes. Se reduce el bloque si no cabe. Puedes repetirlo, revisar la propuesta y confirmar con Guardar. No se elimina el texto original. Vaciar el resumen y guardar vuelve a habilitar los turnos originales. Si un turno aislado no cabe, aumenta el contexto o prepara una nota manual. Los resúmenes pueden omitir detalles.

La pantalla muestra 24 turnos por página. Se recupera un conjunto reciente acotado en caracteres para proteger la RAM y el motor busca por tokens el mayor sufijo de turnos completos que cabe con las instrucciones, memoria, resumen, nueva pregunta y reserva de salida. Se puede desactivar el recorte automático. La selección usa búsqueda binaria y conserva siempre la consulta actual.

## Perfil de partida para 8 GB

Para Gemma 4 E2B IT Q4_K_M empieza con contexto 4096, respuesta 1024, lote 256 y cuatro hilos. Mantén activada la compatibilidad para utilizar CPU, atención estándar y caché KV F16. Los pesos siguen cuantizados en Q4_K_M.

## Descargas y favicons

Agentes locales → Motores y modelos → Descargar de Hugging Face permite buscar texto o autor/repositorio. Elige un GGUF público en una pieza. No se admiten repositorios privados, acceso restringido ni descargas divididas. Se admiten proyectores mmproj. Android gestiona una descarga cada vez y DOC.AI comprueba tamaño, cabecera y SHA-256 cuando Hugging Face publica el hash. Vuelve a Agentes locales para que termine la verificación. Un GGUF válido puede pertenecer a una arquitectura no compatible.

En Herramientas → Pestañas y configuración activa Favicons en blanco y negro. Esto consulta el icono directamente en el dominio de los servicios del catálogo, sin usar un agregador. También se aprovecha el icono que entrega WebView al navegar. Las webs personalizadas solo usan este último método. Los iconos se convierten a escala de grises y se guardan en caché. Las iniciales permanecen si no hay imagen.

## Perfiles y presentación

- Euria y Lumo aparecen en Asistentes y Favoritas. Son accesos web. El envío múltiple hacia ellos es manual.
- Cada servicio se identifica por su URL inicial. Antes de navegar, la vista recibe un perfil persistente verificado mediante AndroidX WebKit 1.14.0. Las pestañas y ventanas emergentes del mismo servicio comparten sus cookies y su almacenamiento. Otros servicios reciben perfiles distintos. Es una separación de datos de navegación dentro de la app. El sistema Android, los permisos de la app, el portapapeles, las descargas y el historial de DOC.AI siguen siendo comunes. No se crean máquinas virtuales ni procesos Android independientes para cada IA.
- En Herramientas → Pestañas y configuración → Comprobar aislamiento de perfiles se pueden comprobar cookies y almacenamiento local con marcadores sintéticos y dos perfiles de diagnóstico. Si falta MULTI_PROFILE, la vista integrada no abre la web en el perfil común. Actualiza Android System WebView o elige un navegador externo.
- Google puede rechazar el inicio de sesión dentro de WebView. Mantén pulsada una IA en el catálogo, selecciona Elegir navegador y después Usar siempre. Emplea navegadores distintos para cuentas independientes. No se transfieren las sesiones a las vistas integradas. La selección de paquetes externos se guarda en el teléfono y se excluye del JSON.
- Las páginas integradas solicitan el esquema oscuro por defecto. Cuando la página y el motor lo permiten, se aplica oscurecimiento automático. El menú ⋮ permite cambiar entre claro y oscuro para cada IA. Guarda los borradores antes de cambiar de tema. Las webs que fuerzan su propia apariencia pueden requerir ajustar también su menú interno.

## Motor local

El máximo de respuesta sube a 16 384 tokens, con contexto seleccionable hasta 32 768. Los agentes nuevos parten de 4096 y 1024. Los existentes conservan sus ajustes. El límite de respuesta es un máximo, el modelo puede finalizar antes. El contexto ha de ser superior a la salida, estar admitido por el modelo y caber en memoria.

La caché KV en RAM reutiliza el prefijo coincidente del último chat si coinciden modelo, conversación, ventana, hilos y lote. La caché se invalida al cambiar de contexto, si falla el recorte seguro o si se interrumpe un bloque de decodificación incompleto. Se excluyen arquitecturas recurrentes e híbridas de esta optimización. Se guardan en la base de datos los tiempos y tokens reutilizados de las respuestas nuevas. El tiempo al primer token incluye la preparación. La tasa de generación se calcula entre el primero y el último y solo se muestra si hay varios tokens. La caché no se exporta. La persistencia en disco es opcional.

## Novedades y recorridos

- En Agentes locales → Mi perfil y chat puedes guardar tu nombre y foto, y alternar entre el diseño clásico y el de bocadillos tipo WhatsApp. Edita cada agente con el lápiz para elegir su imagen. Las fotos se recortan en el centro y se almacenan a 256 × 256. Si falta una se usa la inicial. Los mensajes muestran el perfil actual.
- El editor del agente permite ajustar contexto (1024 a 32 768), respuesta máxima (128 a 16 384), temperatura (0 a 1,2), hilos (1 a 8) y lote de entrada (32 a 512). El modelo debe admitir el contexto solicitado. La memoria disponible puede limitarlo. El tamaño de lote controla el procesamiento de la entrada, no la longitud de salida.
- El contador muestra la última ejecución. Tócalo para consultar las cifras. La entrada cuenta la plantilla del modelo, personalidad, instrucciones, historial y consulta. La respuesta se reserva antes de comenzar y al finalizar se muestran los tokens realmente generados. Con 4096 y una reserva de 512, caben hasta 3584 tokens de entrada. La entrada se ajusta al presupuesto de tokens sin un máximo fijo de 32 turnos. Si eliges omitir, se quitan de la entrada los más antiguos hasta que quepa, sin modificar SQLite. Si eliges avisar, la operación se detiene. Si la consulta actual y las instrucciones solas exceden el presupuesto, acorta el texto o cambia los límites. El tiempo de respuesta incluye preparación y ejecución. El historial persiste y la caché es temporal.
- En una web integrada abre ⋮ → Dividir pantalla. Puedes elegir otra pestaña o una web nueva. Toca el título para abrir los controles de ese panel. El icono de ampliar vuelve a una sola vista. La orientación determina la disposición.
- En el menú lateral, pulsa Prompts para crear y organizar consultas por categoría. Toca el título de una plantilla para editarla antes de enviarla. El botón de flechas abre la consulta múltiple. Confirma los destinos antes del envío. Los agentes locales se ejecutan en serie y cada uno inicia un chat. Cada consulta admite hasta dos webs integradas. Las vistas externas del navegador no son automatizables.
- El envío automático se intenta en ChatGPT, Claude, Gemini, DeepSeek, Le Chat, Z.ai Chat, Kimi y Duck.ai. Una web puede cambiar su formulario o pedir acceso. «Envío pulsado» indica que se ha pulsado el control web. El proveedor puede rechazarlo. Si queda pendiente, comprueba el estado y usa el bloc → Copiar y elegir IA para pegar manualmente. El resto de destinos web requiere envío manual.
- Historial agrupa conversaciones locales, envíos desde DOC.AI y extracciones guardadas. Se filtra por nombre, pregunta o respuesta. En Herramientas → Pestañas y configuración se puede activar el guardado adicional de la última pregunta y respuesta visibles en ChatGPT, Claude y Gemini. Puede recoger un chat anterior al abrirlo, guardar una respuesta parcial o no detectar un cambio. Esta opción viene apagada. Los textos se guardan en la base privada del dispositivo sin contraseña adicional.
- En un chat local, la flecha de descarga junto al nombre exporta esa respuesta y la de la cabecera exporta la conversación. En una web usa ⋮ → Extraer respuesta a Markdown. Revisa la vista previa y edita el texto si hace falta. Se intenta usar la selección o el último mensaje reconocible. Si no se detecta, pega el texto manualmente.
- Herramientas → Pestañas y configuración permite entre una y ocho pestañas residentes. La vista dividida usa al menos dos. Android puede recuperar memoria y las demás pestañas se restauran al abrirlas.
- Exportar configuración crea un JSON privado (hasta 16 MiB) con preferencias web, sitios añadidos, perfiles, fotos, memoria e instrucciones de agentes y prompts. La importación sustituye los ajustes web y combina agentes por nombre y prompts por categoría y título. Comprueba los nombres duplicados. El vínculo al modelo se recupera si existe uno del mismo nombre. Las credenciales, cookies, modelos, historial, pestañas abiertas y borradores se excluyen. La captura opcional del historial no se activa al importar.

## Agentes locales

1. Abre el menú lateral y elige **Agentes locales · GGUF**. El botón también aparece en Favoritas y en el menú de controles de una web.
2. En **Añadir modelo o motor** elige importar una copia privada o vincular el original. Si falla el vínculo, usa la copia. Conserva el original en su sitio al vincular y usa archivos de confianza. El APK no contiene pesos de modelos.
3. El primer modelo se asigna a los agentes que no tienen uno. Para empezar puedes probar Gemma 3 1B IT Q4 con 4096 tokens de contexto, 1024 para la respuesta y cuatro hilos. La memoria necesaria depende del modelo y de la configuración. La primera carga se realiza al enviar el mensaje.
4. Abre AIgor o Asesor docente y pulsa **Nueva conversación**. Cada agente admite varios chats. En el lápiz puedes elegir otro modelo y definir personalidad, instrucciones, saludo, temperatura, contexto, máximo de respuesta e hilos. El saludo se muestra en pantalla. El modelo recibe personalidad, instrucciones y turnos recientes. Se recortan por pares los turnos antiguos para dejar espacio a la respuesta. El historial completo se conserva en SQLite.
5. Durante la generación pulsa la cruz para detener. Una respuesta parcial se guarda si hay texto. El tiempo indicado incluye la carga y el procesamiento de la consulta. En Modelos puedes liberar la memoria o quitar modelos sin borrar los chats.
6. Las fichas y los adjuntos se describen al principio de esta guía.

El motor llama.cpp con libmtmd se ejecuta mediante JNI en un proceso Android separado. Los GGUF funcionan sin conexión. El modo local no ejecuta herramientas externas. Desinstalar la aplicación borra copias privadas, agentes y conversaciones.

La interfaz es propia. [ChatterUI](https://github.com/Vali-98/ChatterUI) es la referencia funcional. Se incluye [llama.cpp](https://github.com/ggml-org/llama.cpp) con su licencia y fuentes. La integración usa el código de llama.cpp disponible en el entorno de compilación. No se distribuye código de ChatterUI.

## Uso web

- La estrella invertida indica favorita. El menú lateral se abre con el primer botón superior. El buscador filtra por nombre, categoría o dominio. El signo + añade una web HTTPS.
- Una pulsación abre o recupera el servicio. Mantén pulsada una fila para abrir otra pestaña o preferir el navegador. El botón de dos flechas alterna entre las dos últimas pestañas integradas.
- Pulsa el nombre de la IA o los tres puntos para ver la dirección y los controles. El tamaño del texto (50 a 250 %) y la vista de escritorio se guardan por servicio. El aumento de página es temporal y depende de los límites de la web. Cambiar de vista recarga las pestañas de ese servicio.
- En el bloc puedes guardar un borrador local o copiarlo y elegir una IA. También admite Compartir texto desde Android. Debes pegar y enviar el texto tú mismo.
- Los adjuntos se eligen con el selector de documentos de Android. Las descargas HTTPS y los archivos blob o data compatibles se guardan en Descargas. Para archivos locales de la página hay un máximo de 256 MiB. Mantén la pestaña abierta durante la operación. Las exportaciones especiales pueden necesitar el navegador.
- La vista integrada conserva cookies persistentes. Cada servicio utiliza su propio perfil WebView. Las cookies de terceros están desactivadas inicialmente. Si falla un proveedor de identidad, abre el servicio desde el navegador y sigue allí. La sesión externa y los controles del navegador son independientes. No se transfieren credenciales. Comprueba el dominio antes de iniciar sesión.
- Por defecto se mantienen hasta tres vistas recientes, con reducción a una bajo presión de memoria. Las demás pueden recargarse. Se guardan localmente las rutas de pestañas del dominio original sin consulta ni fragmento, con excepciones para rutas de acceso. La recuperación de conversación, desplazamiento y texto sin enviar depende de la web. Cerrar una pestaña conserva las cookies.
- Para eliminar todas las sesiones, preferencias y el borrador, usa el borrado de datos de la aplicación en Android. Los archivos ya descargados y las sesiones externas se conservan.

## Compilación y pruebas

Define JAVA_HOME para JDK 21 y ANDROID_HOME para el SDK con plataforma 36 y Build Tools 35.0.0, NDK 26.3.11579264 y CMake 3.22.1. Ejecuta `bash build.sh` en Linux con zip, curl, dpkg-deb y sha256sum instalados. vulkan.sh descarga y verifica las cabeceras Vulkan y SPIR-V de Debian si no se proporciona VKROOT con las cabeceras y los archivos de CMake. Se genera out/DOC.AI-0.22.0-arm64.apk. El script crea una clave local de pruebas si falta. Para tu propia firma define KEY y KEY_PASS. Conserva tu clave para futuras actualizaciones. La clave del APK entregado queda excluida del ZIP. Una firma distinta obliga a desinstalar la versión previa y elimina los datos locales de la app.

Ejecuta `node tests/web.cjs` para comprobar los adaptadores simulados, `python3 tests/check.py` para comprobar los recursos del APK y el catálogo, y `node tests/blob.cjs` con Node 24 para probar la lectura por bloques con FileReader simulado. Falta validar en Android los tiempos de cambio, teclado, flujos reales de acceso, adjuntos, descargas y recuperación tras suspensión. Las direcciones son accesos web sujetos a cambios, disponibilidad geográfica y condiciones de cada proveedor.

## Pruebas del motor

Se incluye el AAR oficial de AndroidX WebKit 1.14.0 de Google Maven, su classes.jar en deps/webkit.jar y la licencia en assets. tests/Reuse.java compara el primer token con la misma entrada, sin y con reutilización, comprueba cambio de chat y prueba una reserva de salida de 4096. Las pruebas de escritorio requieren una biblioteca JNI compilada para el sistema de pruebas. tests/Context.java verifica el recorte, el conteo y el rechazo al desactivar el recorte. Los ficheros tests/Smoke.java y tests/Persona.java toman rutas a modelos GGUF locales. Smoke comprueba generación, cancelación previa y rechazo por contexto. Persona comprueba dos nombres y la detención en curso con Gemma 3 1B IT. Ejecuta python3 tests/agents.py para probar las tablas de conversaciones y el borrado en cascada. El APK se compiló para ARM64 y se verificó la firma. Falta la validación en un teléfono Android.

### Validación adicional de 0.5.0

- tests/LongChat.java comprueba una conversación de cien turnos sintéticos. Con Gemma 3 270M IT se conservaron 95 turnos a 2048 tokens de contexto y 16 reservados, y 22 turnos a 1024 tokens con 512 reservados.
- tests/Gemma4.java y tests/Modes.java comprueban marcadores y respuesta final. Se probó en CPU de escritorio Gemma 4 E2B IT Q4_K_M de unsloth, archivo de 3 106 738 272 bytes, y Qwen3 0.6B. Se verificó el hash del primero contra el manifiesto público. No se incluyen los modelos.
- tests/Reuse.java, en una ejecución de escritorio con Gemma 4, reutilizó 356 de 372 tokens. Tiempo al primer token de 465 ms frente a 3566 ms para la misma entrada sin reutilización. No es una medición en Android.
- tests/PartsTest.java comprueba la separación de marcadores y tests/ServerTest.java usa un servidor simulado en el propio equipo. Este último requiere un JDK con jdk.httpserver y org.json en la ruta de clases. Android aporta su propia biblioteca JSON.
- Pendiente de prueba en el dispositivo: descarga de varios GB con DownloadManager, perfiles web, favicons, interacción de la interfaz y velocidad y memoria reales en ARM64.

## Catálogo · 89 accesos

### Asistentes

- [ChatGPT](https://chatgpt.com)
- [Gemini](https://gemini.google.com/app)
- [Claude](https://claude.ai)
- [Mistral Le Chat](https://chat.mistral.ai)
- [Kimi](https://www.kimi.com)
- [DeepSeek](https://chat.deepseek.com)
- [Copilot](https://copilot.microsoft.com)
- [Duck.ai](https://duck.ai)
- [Grok](https://grok.com)
- [Qwen](https://chat.qwen.ai)
- [Meta AI](https://www.meta.ai)
- [Poe](https://poe.com)
- [HuggingChat](https://huggingface.co/chat)
- [GLM · Z.ai Chat](https://chat.z.ai)
- [MiniMax Agent](https://agent.minimax.io)
- [Manus](https://manus.im)
- [Google AI Studio](https://aistudio.google.com)
- [OpenRouter](https://openrouter.ai/chat)
- [LMArena](https://lmarena.ai)
- [Character.AI](https://character.ai)
- [Pi](https://pi.ai)
- [Z.ai](https://z.ai)
- [Euria](https://euria.infomaniak.com)
- [Lumo](https://lumo.proton.me)

### Investigación

- [NotebookLM](https://notebooklm.google.com)
- [Perplexity](https://www.perplexity.ai)
- [Consensus](https://consensus.app)
- [Elicit](https://elicit.com)
- [SciSpace](https://scispace.com)
- [Semantic Scholar](https://www.semanticscholar.org)
- [Scite](https://scite.ai)
- [ResearchRabbit](https://www.researchrabbit.ai)
- [Connected Papers](https://www.connectedpapers.com)
- [Google Académico](https://scholar.google.com)
- [Explainpaper](https://www.explainpaper.com)
- [ChatPDF](https://www.chatpdf.com)
- [Humata](https://www.humata.ai)

### Buscadores

- [DuckDuckGo](https://duckduckgo.com)
- [Brave Search](https://search.brave.com)
- [You.com](https://you.com)
- [Phind](https://www.phind.com)
- [Google AI Mode](https://www.google.com/search?udm=50)
- [Felo](https://felo.ai)
- [Exa](https://exa.ai)

### Docencia

- [MagicSchool](https://www.magicschool.ai)
- [Eduaide](https://www.eduaide.ai)
- [Diffit](https://web.diffit.me)
- [Brisk Teaching](https://www.briskteaching.com)
- [Wayground](https://wayground.com)
- [Kahoot!](https://create.kahoot.it)
- [Curipod](https://curipod.com)
- [Khanmigo](https://www.khanmigo.ai)
- [Twee](https://twee.com)
- [Quizlet](https://quizlet.com)

### Escritura

- [DeepL](https://www.deepl.com/translator)
- [DeepL Write](https://www.deepl.com/write)
- [QuillBot](https://quillbot.com)
- [LanguageTool](https://languagetool.org)
- [Grammarly](https://www.grammarly.com)
- [Notion AI](https://www.notion.com/product/ai)
- [Gamma](https://gamma.app)
- [Napkin](https://www.napkin.ai)
- [Canva](https://www.canva.com)

### Imagen

- [Adobe Firefly](https://firefly.adobe.com)
- [Midjourney](https://www.midjourney.com)
- [Ideogram](https://ideogram.ai)
- [Leonardo](https://app.leonardo.ai)
- [Recraft](https://www.recraft.ai)
- [Krea](https://www.krea.ai)
- [Playground](https://playground.com)
- [Freepik](https://www.freepik.com/ai)
- [Photoroom](https://www.photoroom.com)

### Audio y vídeo

- [Google Flow](https://flow.google.com)
- [ElevenLabs](https://elevenlabs.io)
- [Suno](https://suno.com)
- [Udio](https://www.udio.com)
- [Runway](https://app.runwayml.com)
- [Pika](https://pika.art)
- [Kling AI](https://klingai.com)
- [Luma Dream Machine](https://dream-machine.lumalabs.ai)
- [HeyGen](https://www.heygen.com)
- [Descript](https://www.descript.com)

### Código

- [GitHub Copilot](https://github.com/copilot)
- [v0](https://v0.app)
- [Bolt](https://bolt.new)
- [Lovable](https://lovable.dev)
- [Replit](https://replit.com)
- [Google Colab](https://colab.research.google.com)
- [Hugging Face Spaces](https://huggingface.co/spaces)

## Exportación web · Prueba 1

Usa la opción de conversación completa y deja la pestaña en primer plano mientras se recorre el historial. La aplicación intenta recuperar los mensajes de la rama abierta y restablecer la posición. La cifra indica mensajes recuperados, no un total certificado por el servicio. Las listas virtualizadas pueden provocar avisos incluso cuando se han obtenido todos los mensajes. Comprueba el principio, la mitad y el final. Se conserva el formato de tablas, código y fórmulas con anotaciones TeX. Los adjuntos no se descargan. La exportación local sigue siendo independiente.

El extractor se ejecuta en el dispositivo. Para comprobar los casos simulados usa Python con Playwright y Chromium (variable CHROMIUM opcional) y ejecuta timeline.py en el directorio de pruebas.
En Android el menú ⋮ ofrece también AI Exporter · Abrir en navegador. Elige Vivaldi y abre el chat con la misma cuenta. La extensión se instala y activa en el navegador. DOC.AI solo abre la URL tras tu confirmación.

## Prueba 2 · Historial lento

El extractor espera a que se monten los mensajes antes de buscar la zona de desplazamiento. Cuando llega al inicio exige unos 8,5 segundos de estabilidad en chats largos y reinicia esa espera ante cambios de longitud, primer mensaje o señales de carga. Una cuenta atrás que vuelve a empezar indica que el historial sigue cambiando. El recorrido tiene un límite de cuatro minutos y se puede cancelar. Sigue siendo posible que falten mensajes si la web nunca los muestra o tarda más de lo esperado. El contador de inicio se refiere a los mensajes presentes en pantalla y en el documento en ese momento. La prueba delayed.py simula diferentes demoras y páginas de historial.
