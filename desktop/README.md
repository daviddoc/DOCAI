# DOC.AI Desktop 0.22.0 para Linux x86-64

## Selector de archivos de Linux

DOC.AI utiliza XDG Desktop Portal para abrir, subir y guardar archivos. Si has activado «Otros programas» en los ajustes de DOCFiles, se utilizará el selector que hayas configurado en el portal de escritorio. Hace falta xdg-desktop-portal 1.20.1 o posterior para DOCFiles. Si no hay portal disponible, Qt utiliza su selector normal. La AppImage incluye el complemento de Qt para el portal; la edición nativa necesita el complemento de la distribución. En Kubuntu 26.04, si no está instalado, ejecuta `sudo apt install qt6-xdgdesktopportal-platformtheme` y reinicia DOC.AI. La aplicación no cambia el gestor de archivos predeterminado ni las preferencias de otros programas.

DOC.AI se minimiza en la barra de tareas y no utiliza la bandeja del sistema.

## Vista dividida y diseño en 0.22.0

En Repositorios encontrarás GitHub · daviddoc. La barra superior reúne Vista, la consulta, Prompts, Enviar y Descargas. El envío pide confirmación y excluye GitHub y los paneles ocultos. El tema inicial utiliza la paleta de KDE Breeze Dark y los iconos SVG de Breeze incluidos en assets. Las preferencias de color se mantienen.

Abre una web, pulsa Vista → Dividir vista (Ctrl+Mayús+S) y elige otra IA. En Linux marca las IA que quieras ver y pulsa Abrir paneles. En Windows se añade una a la vista actual. Para trabajar con un modelo local, abre primero su chat y añade una IA web. La consulta compartida está disponible entre webs. El borrador local permanece separado.

- Arrastra la barra entre dos paneles. Vista permite colocarlos lado a lado o arriba y abajo, invertir el orden de dos webs y guardar combinaciones. Usa el botón de ampliar de una web y Restaurar para volver. Se admiten hasta cuatro webs o un agente con una web.
- Arrastra una pestaña abierta del lateral hacia un lado del área de trabajo para emparejarla con la primera web. Ctrl+B pliega el lateral. Ctrl+F busca en el panel activo.
- Al salir con una vista dividida se guardan los servicios visibles si está activa la restauración. Se recupera el servicio web, sin garantizar la misma URL, el desplazamiento o el borrador. Una conversación local se reabre si sigue disponible y está activada su restauración.
- El tema inicial es Breeze Dark. Se respetan los colores ya guardados. Ajustes → General → Apariencia permite elegir el tema y el acento. Las webs gestionan su propio diseño. Herramientas agrupa las acciones generales y Agente las del chat actual.
- Ctrl+J abre Descargas. Las descargas de Qt WebEngine se reciben en una carpeta temporal antes de elegir el destino. Se revisan el tamaño conocido y el formato, con detección del título de documentos HTML y posibilidad de reintentar la escritura. El historial local guarda hasta 30 anotaciones con el origen y el resultado. Puedes borrarlo.
- Ctrl+Mayús+E abre Archivos y código de la web activa. Se muestran hasta 200 bloques y enlaces reconocibles cargados en el documento. La vista estática de HTML usa el visor de texto enriquecido de Qt, con CSS limitado, sin scripts ni recursos externos. Se conserva el código original del bloque al guardar.
- Ctrl+S exporta el chat a Markdown. La extracción web recorre los mensajes accesibles y puede ser parcial si el servicio oculta el historial. En Linux las opciones del panel están en el menú de tres puntos. En Windows pulsa el nombre de la IA.

Las notas de versiones anteriores que siguen describen la evolución del programa. Los controles y rutas de 0.22.0 tienen prioridad.

## Descargas en 0.7.1

Se recuperan nombres desde la URL y el tipo de archivo. Si aceptas la propuesta automática y es genérica, DOC.AI revisa el contenido al terminar para reconocer WAV y APK. Si el nombre real se desconoce se usa Audio.wav o Aplicación.apk y se evitan colisiones al corregir la extensión. Ante un formato que no coincide con un APK o WAV se muestra un aviso y se intenta marcar el archivo como .part. La comprobación de formato no verifica la seguridad del archivo.

## Cambios de la versión 0.7.0

- En el chat local elige un GGUF y pulsa Optimizar → Medir. La aplicación libera el modelo residente, hace un calentamiento y prueba varias combinaciones de hilos y lote en CPU. Cada medición usa una sesión distinta, un texto de prueba y hasta 12 tokens de salida. Se estima el tiempo hasta el primer token más 16 tokens a la velocidad observada. La prueba se puede cancelar. Confirma para aplicar la recomendación a ese archivo. Optimizar → Quitar perfil recupera los ajustes generales. El perfil se omite con MTP o Vulkan. La carga del equipo influye en el resultado.
- En Ajustes puedes desactivar el adelanto de instrucciones o limitarlo entre 256 y 4096 bytes. El adelanto del historial es opcional y viene apagado. Solo prepara intercambios completos que quepan al principio del contexto. Mantén activada la precarga para usarlo. La preparación consume CPU y puede hacer esperar a la primera consulta. El motor comprueba los tokens coincidentes antes de reutilizarlos. Se mantiene la versión de llama.cpp de escritorio y el proceso local independiente.
- La doble flecha recorre las pestañas abiertas. Ctrl+Tab avanza y Ctrl+Mayús+Tab retrocede. En vista dividida se enfoca el destino visible o se sustituye el panel de origen. En Ajustes, activa Barra de navegación web abajo para cambiar la posición de los controles de cada web. El cuadro de consulta compartida está en la barra superior.
- Copilot abre https://copilot.cloud.microsoft/home?auth=2&home=1. GitHub Copilot conserva su dirección. Si Copilot admite el borrador compartido, revisa el contenido y envíalo manualmente.
- Nuevo icono blanco sobre negro. Se comprueba el formato de tablas desde la cabecera hasta la fila 27 y la copia del original Markdown.

## Apariencia en la versión 0.6.0

Abre Ajustes → Apariencia o pulsa Ctrl+Mayús+T desde la ventana principal. Linux también ofrece Herramientas → Apariencia y Windows incluye un acceso al pie del panel. Se aplica una vista previa en directo. Guardar conserva la elección y Cancelar o Esc recupera la anterior.

Se incluyen seis paletas propias para Qt. Breeze Dark es la inicial. También puedes elegir Breeze Light, Nord, Dracula, Grafito o Medianoche. Los nombres indican su inspiración visual. No necesitas instalar KDE ni cambiar el tema del sistema.

Elige una muestra, abre el selector de color o escribe un valor como #3DAEE9 y pulsa Intro. El acento personalizado se mantiene al cambiar de tema. Pulsa «Usar el del tema» para volver a los colores predeterminados de cada paleta. El texto y los bordes de foco se ajustan para mejorar el contraste. La apariencia de los sitios web y las ventanas nativas del sistema se gestiona por separado.

## Funciones de la versión 0.5.0

- Abre Ajustes → Importar agentes y selecciona un ZIP de confianza de ChatterUI (versión 1, hasta 256 MiB y 100 fichas incluido el perfil). Revisa las instrucciones antes de importar. Elige los agentes, el perfil opcional y, si quieres, un modelo GGUF común. Se crean copias con nombres distintos si hay coincidencias. Las conversaciones de ChatterUI y los modelos quedan fuera.
- En Ajustes → Exportar fichas, elige un agente para compartirlo con DOC.AI Android mediante Importar ficha. La colección completa sirve para el importador de agentes de escritorio. Los JSON incluyen instrucciones, memoria y fotos en claro. No los compartas sin revisar el contenido.
- El chat sigue la respuesta mientras estás al final. Sube para leer y usa la flecha para retomar el seguimiento. Puedes desactivar la reapertura del chat local al iniciar.
- Tras guardar una descarga puedes abrirla o mostrarla en su carpeta. Comprueba el origen de los ejecutables antes de abrirlos.
- La precarga y la preparación anticipada de instrucciones se controlan por separado. Mientras escribes, el motor puede procesar el inicio de las instrucciones y descartar una muestra. Solo se reutilizan los tokens idénticos al inicio de tu consulta real. Requiere precarga, temporizador de permanencia, contexto de al menos 1024 y compatibilidad del modo elegido. Se evita con MTP o caché KV en disco. Si necesitas ahorrar RAM, desactiva la precarga y acorta el tiempo de permanencia.
- El tiempo hasta el primer token depende del modelo y del contexto. Separa las pruebas con el modelo recién abierto de las que reutilizan el modelo. El historial que cabe en cada consulta depende del contexto y la reserva de salida.

Para compilar la interfaz Linux instala también libminizip-dev y zlib1g-dev.

## Panel lateral

El buscador encabeza el panel. Pestañas abiertas y Favoritas aparecen desplegadas por defecto. Agentes y Otras IA empiezan plegadas. Pulsa cualquier cabecera para cambiar su estado. Los agentes favoritos también aparecen en Favoritas. La búsqueda incluye los grupos cerrados y recupera la vista anterior al borrar el texto. El menú Herramientas se encuentra al pie del panel.

Pulsa el icono del panel en la esquina superior izquierda del contenido o Ctrl+B para ocultar o recuperar la barra lateral. En la vista dividida se usa el botón del primer panel. Se conserva la preferencia al cerrar y abrir DOC.AI. La acción mantiene las páginas cargadas y el borrador local.

La ventana rápida oculta el panel temporalmente. Al volver se recupera el estado de la ventana normal. La prueba --test-sidebar comprueba el panel en las vistas principales. Ejecútala con un HOME temporal.

## Rendimiento en 0.4.0

- Al reiniciar se recupera la lista ordenada de servicios abiertos. Cada web se crea al seleccionarla y empieza en su página de inicio. El perfil conserva sus cookies según las reglas del sitio. No se guardan las direcciones de conversaciones ni los borradores web.
- La suspensión pausa las pestañas ocultas tras cinco minutos. La hibernación permite recuperar RAM y exige recargar la web al regresar. Solo se solicita cuando Chromium lo recomienda y viene desactivada. El botón derecho sobre una pestaña ofrece Mantener activa. El detector intenta excluir editores con texto, cargas, audio, vídeo y respuestas en curso. Una web puede cambiar su diseño o usar marcos internos que impidan detectarlos. Mantén activas las pestañas críticas.
- Cada 15 segundos se revisa la memoria disponible. Por debajo de 1024 MiB se libera el modelo inactivo, se adelanta la suspensión a 30 segundos y la hibernación a un minuto si están habilitadas. Es un umbral orientativo. Usa cero para desactivar cada función individualmente. El temporizador del modelo a cero libera los pesos después de cada consulta.
- La precarga espera 450 ms al entrar en un chat y considera el tamaño del GGUF y la reserva disponible. Se puede desactivar. El motor conserva el modelo entre consultas durante cinco minutos por defecto.
- Los chats muestran los últimos 20 pares de pregunta y respuesta. Usa Ver anteriores para ampliar el intervalo. La exportación conserva todo el historial y Copiar recupera el Markdown original. El modelo puede recibir hasta 80 turnos recientes según el contexto disponible.
- La caché KV en disco es opcional, viene desactivada y contiene información de la conversación sin cifrar. Se conserva una instantánea en kv04, a partir de 64 tokens, con un límite de 256 MiB para el estado y al menos 512 MiB de espacio libre. Se comprueba el prefijo común antes de reutilizarlo. Es para texto en CPU con modelos compatibles, sin MTP activo. Desactívala para retirar la copia. Evita compartir la carpeta de datos. La caché reduce el trabajo sobre el texto repetido, pero al reiniciar el motor hay que volver a cargar el GGUF.

En Linux abre Ajustes → Rendimiento. La precarga viene activada en Inferencia. Con un HOME temporal, ejecuta la AppImage con --test-perf para medir el dibujo de 20 y 500 turnos sintéticos. El modo de prueba modifica datos de prueba.

## Markdown en el chat local de escritorio 0.3.0

Cada mensaje conserva su texto de origen. Pulsa Copiar junto al nombre para obtener el Markdown original. Copiar código devuelve únicamente el bloque, sin las marcas de apertura y cierre. La selección manual del sistema copia el fragmento visual. La exportación del chat conserva el Markdown de cada intervención y añade los nombres como encabezados. Se aplican estilos a los mensajes guardados y a los nuevos, incluso durante la generación. Los fragmentos incompletos pueden mostrar marcas hasta que se cierra la sintaxis. Las páginas de servicios externos conservan sus propios controles.

Se utiliza Marked 4.3.0 en un motor JavaScript local sin DOM. El contenido de los mensajes se pasa como argumento de texto. El HTML de los mensajes se escapa y las imágenes externas se sustituyen por su descripción. Los enlaces HTTPS piden confirmación. Licencia de Marked en assets/marked-LICENSE.md.

En Linux se necesitan también las cabeceras de desarrollo de Qt QML. Para comprobar el Markdown, ejecuta la AppImage con --test-md y la ruta absoluta de pruebas/markdown.md en un HOME temporal. La prueba escribe en el portapapeles. Para comprobar la interfaz Python con PySide6 ejecuta pruebas/test_windows.py desde el directorio de las fuentes con PYTHONPATH=. y QT_QPA_PLATFORM=offscreen.

## Linux 0.2.0

- Abre **Modelos GGUF** y pulsa **Buscar**. El repositorio inicial es unsloth/gemma-4-E2B-it-GGUF. También puedes pegar la URL de otro repositorio público o escribir autor/repositorio. Elige un GGUF individual compatible con llama.cpp. Q4_K_M aparece destacado si está disponible. Se comprueba el SHA-256 de la revisión consultada antes de guardar. La descarga necesita conexión y espacio libre. Cerrar el diálogo cancela la transferencia. No hay reanudación ni acceso a repositorios con autenticación. La lista local solo enumera los archivos de la carpeta de modelos. Los GGUF de otras carpetas se pueden seguir eligiendo desde el agente.
- Selecciona un archivo local en el gestor y pulsa **Asignar a agente**. La asignación conserva el historial y limpia la ruta del proyector de visión. Guarda una copia de seguridad antes de compartir o trasladar datos. Los pesos nunca forman parte de la copia.
- En **Ajustes → Contexto** puedes activar los resúmenes locales. Al terminar una respuesta en el chat abierto, si hay al menos ocho turnos pendientes se resumen los cuatro más antiguos junto con las notas anteriores. Un turno es una pregunta y una respuesta. El proceso utiliza el mismo GGUF y ocupa el motor hasta terminar. Puedes detenerlo. Se toman hasta 500 caracteres por pregunta y 650 por respuesta y se permiten 256 tokens de salida. Revisa las notas mediante **Memoria**. Pueden contener errores u omisiones. Se conserva el historial completo al margen del contexto. Desactivar los resúmenes devuelve la selección normal de turnos recientes. No hay sincronización entre equipos.
- **Adjuntar** permite extraer texto de PDF mediante /usr/bin/pdftotext del paquete poppler-utils. DOCX y ODT utilizan /usr/bin/unzip. El límite de archivo es 50 MB y el de salida del extractor es 12 MB. Revisa el texto, selecciona un fragmento o edítalo antes de insertarlo. La vista previa muestra hasta 120.000 caracteres. Los escaneos requieren OCR externo. No se conservan formato, imágenes ni estructura compleja de tablas.
- **General** permite cambiar la suspensión de páginas ocultas. Valor inicial de cinco minutos con revisión cada quince segundos. Cero la desactiva. No se suspenden las pestañas visibles, con audio reciente o en carga. La suspensión conserva la página en memoria y pausa su ejecución, lo que puede interrumpir respuestas web en segundo plano.
- **Chat y GPU** incluye burbujas, letra de 12 a 26 píxeles y la opción experimental Vulkan. Por defecto se usa CPU. Con Vulkan se solicitan ocho capas inicialmente y se desactiva MTP en ese proceso. Se necesita el cargador libvulkan.so.1 y un controlador funcional. Si falta el cargador o no hay dispositivo adecuado se utiliza CPU. Si el controlador falla o se agota la memoria, desactiva Vulkan. Comprueba qué motor se utilizó en las métricas de la respuesta. Esta versión no tiene mediciones sobre una GPU física.
- Para reproducir la compilación del motor opcional ejecuta bash vulkan.sh tras bash build.sh con Vulkan SDK, glslc y SPIRV-Headers disponibles. En el empaquetado copia también build/bin/docai-vulkan a la carpeta bin de la AppImage. Las pruebas utilizan HOME temporal y Qt offscreen. --test-memory seguido de la ruta del modelo ejecuta el ciclo de resumen. --test-hf consulta el repositorio inicial y --test-hf --download-sample solicita un fichero pequeño de prueba en ggml-org/models. --test-files espera lectura.pdf, lectura.docx y lectura.odt en /tmp con el texto Toledo 2026.

Primera versión de escritorio. Aplicación Qt 6 Widgets con Qt WebEngine, SQLite y un proceso auxiliar de llama.cpp para CPU. Incluye la interfaz en español y no distribuye pesos ni credenciales. Para el motor local se requiere una CPU x86-64 con AVX2, FMA, F16C, BMI2 y SSE4.2. La distribución se orienta a Linux moderno, incluido Kubuntu 26.04.

## Abrir en KDE

En Dolphin abre las propiedades de la AppImage, entra en Permisos y habilita su ejecución como programa. Haz doble clic. También puedes ejecutarla desde la carpeta de descarga con estas órdenes.

```bash
chmod +x DOC.AI-Desktop-0.22.0-x86_64.AppImage
./DOC.AI-Desktop-0.22.0-x86_64.AppImage
```

Si no tienes FUSE, puedes usar la siguiente variante. La extracción temporal requiere espacio adicional.

```bash
./DOC.AI-Desktop-0.22.0-x86_64.AppImage --appimage-extract-and-run
```

Si hay un problema de representación en Wayland y dispones de XWayland, prueba el backend X11.

```bash
QT_QPA_PLATFORM=xcb ./DOC.AI-Desktop-0.22.0-x86_64.AppImage
```

No ejecutes DOC.AI como administrador. No desactives la protección de Chromium para iniciar una web. La AppImage incluye Qt, el motor web y la inferencia. Necesita los componentes de sistema habituales de un escritorio Linux moderno, incluidos glibc, bibliotecas de gráficos y sonido y NSS.

## Primer chat local

1. Pulsa el lápiz de AIgor en Favoritas. Elige un GGUF de chat o instrucciones en Modelo. La aplicación guarda la ruta. Si mueves el archivo tendrás que volver a elegirlo.
2. Cambia la personalidad y la memoria si lo deseas. El proyector de visión es opcional y debe ser compatible con el GGUF. Guarda y pulsa + Conversación.
3. Escribe y pulsa Ctrl+Intro. El motor trabaja en otro proceso. El contador de RAM indica la memoria residente de ese proceso. Los tokens por segundo incluyen el tiempo de entrada. El contador de tokens reutilizados depende de la compatibilidad con caché de cada arquitectura.
4. Puedes cambiar el GGUF desde la cabecera sin borrar el chat. Al cambiarlo se borra la asociación del proyector para evitar mezclar versiones.
5. Desde Ajustes cambia la precarga, la inactividad, el contexto, los hilos, el razonamiento o los presupuestos. De partida hay un número de hilos automático, contexto de 4096 tokens, salida máxima de 1024 y 5 minutos de permanencia. Jinja está activado y MTP está apagado. Utiliza modelos de confianza.
6. MTP requiere Qwen 3.5 denso con una cabeza integrada. No acelera todos los equipos. No se usa en visión. La compatibilidad con Gemma 4 aplica atención estándar y caché F16. El botón Detener finaliza el proceso auxiliar y devuelve el mensaje al borrador.
7. Adjuntar y arrastrar admiten texto UTF-8 de hasta 120 KB en TXT, MD, JSON y CSV. Las imágenes PNG, JPEG y WebP requieren mmproj y tienen límite de 16 MB. La imagen se envía en el turno actual. En el historial se conserva el texto. Se procesan hasta 80 turnos recientes, con omisión de pares completos según el contexto disponible.

## Servicios web

La estrella cambia las favoritas. El catálogo incluye 90 accesos. Las pestañas comparten una sesión por servicio, con un perfil persistente distinto para cada servicio. Pulsa con el botón derecho en el nombre de una pestaña para moverla o añadirla a la vista dividida. El menú de cada panel permite cambiar el tema, volver al inicio y exportar una selección o la última respuesta identificada. Los controles de escala son independientes. Haz clic sobre el porcentaje para restablecerlo.

Comparar IA abre hasta cuatro paneles. La barra superior pide confirmación antes de enviar. Incluye adaptadores para ChatGPT, Claude, Gemini, DeepSeek, Mistral, Z.ai Chat, Kimi y Duck.ai. Dependen de la página y de su estado. Si no se encuentra el editor o ya hay un borrador, revisa el contenido y pega manualmente desde la barra. Comprueba los paneles antes de repetir un envío. El historial registra los clics de envío detectados, sin asegurar que el proveedor haya aceptado el mensaje. No se extrae de forma automática el historial completo de las cuentas. Los proveedores pueden bloquear el acceso integrado. Abrir en navegador externo utiliza la sesión del navegador del sistema.

## Datos y copias

Ajustes → Abrir carpeta de datos. La versión nativa y la AppImage usan Datos junto al ejecutable. En el primer inicio puedes copiar el perfil anterior de ~/.local/share/DOC.AI. Para combinarlo con un perfil anterior de Windows, conserva Datos/docai.json y abre primero Linux. La base desktop.sqlite y las copias contienen texto en claro. Protege especialmente el material con información personal. Las copias .docai incluyen preferencias, agentes, conversaciones, historial y prompts. Excluyen los perfiles web y los archivos de fotos y modelos, cuyas rutas deben existir en el equipo de destino. La restauración agrega copias con identificadores nuevos, por lo que repetirla duplica entradas.

Ajustes → Importar DOC.AI o configuración Android acepta la exportación JSON DOCIA-3 de Android. Se importan agentes, sus instrucciones y memoria, fotos de agentes, favoritos de agentes y prompts. Reasigna cada modelo. El JSON de Android no contiene las conversaciones. Esta versión no sincroniza datos ni exporta al formato de Android.

## Atajos cuando la aplicación tiene el foco

| Combinación | Acción |
|---|---|
| Ctrl+K | Mostrar el panel y buscar |
| Ctrl+Shift+K | Buscar en el catálogo |
| Ctrl+B | Mostrar u ocultar el panel lateral |
| Ctrl+N | Crear conversación |
| Ctrl+Intro | Enviar al agente local |
| Ctrl+Mayús+P | Abrir los prompts |
| Ctrl+Mayús+Espacio | Alternar ventana flotante |
| Ctrl+W | Cerrar la última pestaña visible |
| F11 | Pantalla completa |

## Compilar

Con GCC, CMake 3.22 o superior, Ninja, pkg-config y Qt 6.8 o superior con Widgets, Network, Sql, el controlador SQLite, SVG y WebEngineWidgets, ejecuta las siguientes órdenes desde esta carpeta. No se necesita un SDK de Android.

```bash
bash build.sh
./build/bin/docai
```

La carpeta native contiene las bibliotecas y código C++ de llama.cpp y Jinja. engine.cpp comunica el proceso auxiliar con la interfaz mediante JSON por entrada y salida estándar. main.cpp gestiona las vistas, perfiles web, datos y diálogos. Las dependencias de interfaz se enlazan dinámicamente. Para el desarrollo normal se recomienda usar los paquetes de Qt de la distribución.

El directorio packaging contiene las recetas del entorno de empaquetado. Para la AppImage se usaron las cabeceras 6.8.2 de Debian, bibliotecas de los paquetes PyQt6-Qt6 6.12.1 y PyQt6-WebEngine-Qt6 6.140.1, squashfs-tools 4.6.1 y el runtime de AppImage tipo 2 fedfad5. Las bibliotecas se pueden sustituir en una copia extraída con --appimage-extract. Las recetas requieren preparar la estructura de herramientas descrita en packaging/README.md.

## Pruebas

Se abrió la AppImage en Linux x86-64 con --appimage-extract-and-run y Qt offscreen. --test-ui recorre las vistas y captura el inicio. --test-web carga HTML sintético en dos perfiles del mismo origen y comprueba valores de localStorage distintos. --test-engine seguido de la ruta de un Qwen 3.5 de 0,8 B con MTP comprueba que la pregunta sobre la capital de España recibe Madrid desde la interfaz, pasando por el proceso local. Utiliza siempre un HOME temporal para las pruebas. No se han validado el montaje mediante FUSE, Wayland físico, los inicios de sesión, la aceleración gráfica del navegador, el envío a cuentas reales ni todos los formatos de modelo.

## Cambios de Linux 0.1.1

La interfaz actualiza el texto de la respuesta en curso sin procesar todo el historial en cada fragmento. Al finalizar vuelve a aplicar el formato Markdown. El indicador distingue una nueva carga de la reutilización del modelo y muestra el tiempo al primer fragmento, los tokens de prefijo reutilizados y los turnos omitidos si se recorta la entrada. El contador de inactividad se ve en la barra lateral. Cero minutos libera el modelo al terminar. Para ahorrar la mayor cantidad de memoria, desactiva también la precarga. Windows permanece en la versión anterior.

Para ejecutar la prueba de tres turnos con la AppImage utiliza un directorio HOME temporal vacío. La prueba modifica los ajustes del perfil de prueba y usa una espera real de un minuto.

```bash
HOME="$(mktemp -d)" QT_QPA_PLATFORM=offscreen ./DOC.AI-Desktop-0.22.0-x86_64.AppImage --appimage-extract-and-run --test-cycle /ruta/modelo.gguf
```

El ensayo con Gemma 4 E2B IT Q4_K_M de Unsloth usa el GGUF con SHA-256 740185b21d22ceb83a11c3aa62ad5842ef32c70f6096d756bbee85a1e4ec34b8. Los pesos no están incluidos. La prueba comprueba la respuesta FARO y el estado de carga de los turnos. Los modelos pequeños pueden fallar la instrucción aunque el estado sea correcto. Con Qwen3 0.6B falló el primer mensaje con la personalidad de AIgor. Con un mensaje de sistema corto Qwen3 recordó FARO. Con Gemma 3 1B la segunda respuesta falló con y sin caché.

## Exportación web · Prueba 1

Usa la opción de conversación completa y deja la pestaña en primer plano mientras se recorre el historial. La aplicación intenta recuperar los mensajes de la rama abierta y restablecer la posición. La cifra indica mensajes recuperados, no un total certificado por el servicio. Las listas virtualizadas pueden provocar avisos incluso cuando se han obtenido todos los mensajes. Comprueba el principio, la mitad y el final. Se conserva el formato de tablas, código y fórmulas con anotaciones TeX. Los adjuntos no se descargan. La exportación local sigue siendo independiente.

El extractor se ejecuta en el dispositivo. Para comprobar los casos simulados usa Python con Playwright y Chromium (variable CHROMIUM opcional) y ejecuta timeline.py en el directorio de pruebas.

## Prueba 2 · Historial lento

El extractor espera a que se monten los mensajes antes de buscar la zona de desplazamiento. Cuando llega al inicio exige unos 8,5 segundos de estabilidad en chats largos y reinicia esa espera ante cambios de longitud, primer mensaje o señales de carga. Una cuenta atrás que vuelve a empezar indica que el historial sigue cambiando. El recorrido tiene un límite de cuatro minutos y se puede cancelar. Sigue siendo posible que falten mensajes si la web nunca los muestra o tarda más de lo esperado. El contador de inicio se refiere a los mensajes presentes en pantalla y en el documento en ese momento. La prueba delayed.py simula diferentes demoras y páginas de historial.
