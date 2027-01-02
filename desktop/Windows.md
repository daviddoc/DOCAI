DOC.AI Desktop 0.21.1   /   Windows x64   /   Vista previa

## Carpeta compartida

Conserva DOC.AI.exe y bin juntos. Puedes colocar junto a ellos el binario de Linux. Datos/desktop.sqlite es común a ambos. Si quieres incorporar también un perfil antiguo de Linux, abre primero Linux y confirma la copia. El antiguo Datos/docai.json permanece como respaldo. Guarda los GGUF en Modelos junto al lanzador y vuelve a seleccionarlos. Cierra DOC.AI antes de cambiar de sistema. Protege la carpeta porque contiene tus conversaciones y los perfiles web de Windows.

Ajustes → Actualizaciones permite desactivar la comprobación automática y buscar a mano. La instalación requiere confirmación. Se conserva el programa anterior en DOC.AI.exe.old y bin.old.

## Vista dividida y diseño en 0.21.1

En Repositorios encontrarás GitHub · daviddoc. La barra superior reúne Vista, la consulta, Prompts, Enviar y Descargas. El envío pide confirmación y excluye GitHub y los paneles ocultos. El tema inicial utiliza la paleta de KDE Breeze Dark y los iconos SVG de Breeze incluidos en assets. Las preferencias de color se mantienen.

Abre una web, pulsa Vista → Dividir vista (Ctrl+Mayús+S) y elige otra IA. En Linux marca las IA que quieras ver y pulsa Abrir paneles. En Windows se añade una a la vista actual. Para trabajar con un modelo local, abre primero su chat y añade una IA web. La consulta compartida está disponible entre webs. El borrador local permanece separado.

- Arrastra la barra entre dos paneles. Vista permite colocarlos lado a lado o arriba y abajo, invertir el orden de dos webs y guardar combinaciones. Usa el botón de ampliar de una web y Restaurar para volver. Se admiten hasta cuatro webs o un agente con una web.
- Arrastra una pestaña abierta del lateral hacia un lado del área de trabajo para emparejarla con la primera web. Ctrl+B pliega el lateral. Ctrl+F busca en el panel activo.
- Al salir con una vista dividida se guardan los servicios visibles si está activa la restauración. Se recupera el servicio web, sin garantizar la misma URL, el desplazamiento o el borrador. Una conversación local se reabre si sigue disponible y está activada su restauración.
- El tema inicial es Breeze Dark. Se respetan los colores ya guardados. Ajustes → General → Apariencia permite elegir el tema y el acento. Las webs gestionan su propio diseño. Herramientas agrupa las acciones generales y Agente las del chat actual.
- Ctrl+J abre Descargas. Las descargas de Qt WebEngine se reciben en una carpeta temporal antes de elegir el destino. Se revisan el tamaño conocido y el formato, con detección del título de documentos HTML y posibilidad de reintentar la escritura. El historial local guarda hasta 30 anotaciones con el origen y el resultado. Puedes borrarlo.
- Ctrl+Mayús+E abre Archivos y código de la web activa. Se muestran hasta 200 bloques y enlaces reconocibles cargados en el documento. La vista estática de HTML usa el visor de texto enriquecido de Qt, con CSS limitado, sin scripts ni recursos externos. Se conserva el código original del bloque al guardar.
- Ctrl+S exporta el chat a Markdown. La extracción web recorre los mensajes accesibles y puede ser parcial si el servicio oculta el historial. En Linux las opciones del panel están en el menú de tres puntos. En Windows pulsa el nombre de la IA.

Las notas de versiones anteriores que siguen describen la evolución del programa. Los controles y rutas de 0.21.1 tienen prioridad.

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

## Panel lateral

El buscador encabeza el panel. Pestañas abiertas y Favoritas aparecen desplegadas por defecto. Agentes y Otras IA empiezan plegadas. Pulsa cualquier cabecera para cambiar su estado. Los agentes favoritos también aparecen en Favoritas. La búsqueda incluye los grupos cerrados y recupera la vista anterior al borrar el texto. En Ajustes → Inicio puedes elegir que también se desplieguen Agentes u Otras IA.

Pulsa el icono del panel en la esquina superior izquierda del contenido o Ctrl+B para ocultar o recuperar la barra lateral. En la vista dividida se usa el botón del primer panel. Se conserva la preferencia al cerrar y abrir DOC.AI. La acción mantiene las páginas cargadas y el borrador local.

Ctrl+K abre la barra y lleva el foco al buscador. Las barras de herramientas se ajustan a la altura de los botones y las webs ocupan el espacio restante. Para actualizar, cierra DOC.AI, extrae el ZIP nuevo en una carpeta aparte y copia allí tu carpeta Datos anterior junto a DOC.AI.exe.

## Rendimiento en 0.4.0

- Al reiniciar se recupera la lista ordenada de servicios abiertos. Cada web se crea al seleccionarla y empieza en su página de inicio. El perfil conserva sus cookies según las reglas del sitio. No se guardan las direcciones de conversaciones ni los borradores web.
- La suspensión pausa las pestañas ocultas tras cinco minutos. La hibernación permite recuperar RAM y exige recargar la web al regresar. Solo se solicita cuando Chromium lo recomienda y viene desactivada. El botón derecho sobre una pestaña ofrece Mantener activa. El detector intenta excluir editores con texto, cargas, audio, vídeo y respuestas en curso. Una web puede cambiar su diseño o usar marcos internos que impidan detectarlos. Mantén activas las pestañas críticas.
- Cada 15 segundos se revisa la memoria disponible. Por debajo de 1024 MiB se libera el modelo inactivo, se adelanta la suspensión a 30 segundos y la hibernación a un minuto si están habilitadas. Es un umbral orientativo. Usa cero para desactivar cada función individualmente. El temporizador del modelo a cero libera los pesos después de cada consulta.
- La precarga espera 450 ms al entrar en un chat y considera el tamaño del GGUF y la reserva disponible. Se puede desactivar. El motor conserva el modelo entre consultas durante cinco minutos por defecto.
- Los chats muestran los últimos 20 pares de pregunta y respuesta. Usa Ver anteriores para ampliar el intervalo. La exportación conserva todo el historial y Copiar recupera el Markdown original. El modelo puede recibir hasta 80 turnos recientes según el contexto disponible.
- La caché KV en disco es opcional, viene desactivada y contiene información de la conversación sin cifrar. Se conserva una instantánea en kv04, a partir de 64 tokens, con un límite de 256 MiB para el estado y al menos 512 MiB de espacio libre. Se comprueba el prefijo común antes de reutilizarlo. Es para texto en CPU con modelos compatibles, sin MTP activo. Desactívala para retirar la copia. Evita compartir la carpeta de datos. La caché reduce el trabajo sobre el texto repetido, pero al reiniciar el motor hay que volver a cargar el GGUF.

En Windows abre Ajustes. La precarga es opcional y viene activada en instalaciones nuevas. Para actualizar, cierra la aplicación y conserva una copia de Datos. Extrae la nueva versión aparte y copia Datos junto al nuevo lanzador.

## Markdown en el chat local de escritorio 0.3.0

Cada mensaje conserva su texto de origen. Pulsa Copiar junto al nombre para obtener el Markdown original. Copiar código devuelve únicamente el bloque, sin las marcas de apertura y cierre. La selección manual del sistema copia el fragmento visual. La exportación del chat conserva el Markdown de cada intervención y añade los nombres como encabezados. Se aplican estilos a los mensajes guardados y a los nuevos, incluso durante la generación. Los fragmentos incompletos pueden mostrar marcas hasta que se cierra la sintaxis. Las páginas de servicios externos conservan sus propios controles.

Se utiliza Marked 4.3.0 en un motor JavaScript local sin DOM. El contenido de los mensajes se pasa como argumento de texto. El HTML de los mensajes se escapa y las imágenes externas se sustituyen por su descripción. Los enlaces HTTPS piden confirmación. Licencia de Marked en assets/marked-LICENSE.md.


Extrae todo el ZIP en una carpeta local con permisos de escritura y ejecuta DOC.AI.exe. No requiere instalar Python. Conserva bin junto al lanzador. La carpeta Datos contiene conversaciones, memoria, errores y perfiles web. No compartas esa carpeta. Las conversaciones se guardan en texto sin cifrar. Cierra la aplicación antes de moverla. Evita abrir dos instancias a la vez.

En AIgor pulsa Cambiar GGUF y elige un modelo local de confianza. Se necesita un equipo moderno con AVX2. Usa Ctrl+Intro para enviar y Detener para liberar el motor. Puedes mantener el modelo en memoria cinco minutos entre consultas o cambiar el intervalo en Ajustes. Usa 0 para liberarlo después de cada turno. En Ajustes puedes importar nombres, instrucciones, memoria y personalidad de agentes de un JSON Android de DOC.AI o una copia .docai de Linux. Vuelve a seleccionar los pesos en el PC.

Busca un servicio a la izquierda. Su menú permite añadirlo a favoritas, cambiar el tema y exportar texto. Pulsa ⊞ para comparar hasta cuatro sitios. Los envíos compartidos requieren confirmación y dependen del HTML de cada web. Si no funcionan, pega la consulta manualmente. El historial web recoge los envíos compartidos detectados. Cada proveedor puede limitar el acceso desde navegadores integrados.

Esta versión preliminar tiene una interfaz propia en PySide6 y comparte motor, catálogo, estilos y scripts con Linux. La versión Linux incluye más funciones, entre ellas edición de avatares, visión con mmproj, telemetría de RAM y copias completas. Se ha probado la interfaz de Windows bajo Linux con un motor Linux y se ha comprobado el empaquetado para Windows sin ejecutar el programa en Windows.

Componentes
Python 3.12.10 embebido y sus licencias en bin. Qt y PySide 6.12.1 con bibliotecas dinámicas reemplazables en bin/PySide6. Licencias en bin/*.dist-info/licenses y avisos adicionales en bin. Fuentes Qt en https://download.qt.io/official_releases/qt/ y https://code.qt.io/cgit/pyside/pyside-setup.git/. Motor llama.cpp y Jinja incluidos en las fuentes de DOC.AI.

Compilación cruzada desde las fuentes
Prepara llvm-mingw en PATH, Ninja, CMake y Python 3. Exporta T como ruta absoluta a un directorio de trabajo vacío. Coloca en $T/python.zip el paquete oficial python-3.12.10-embed-amd64.zip. Después ejecuta estas órdenes en el directorio de fuentes.

python -m pip download --only-binary=:all: --platform win_amd64 --python-version 312 --implementation cp --abi cp312 --abi abi3 -d "$T/wheels" PySide6==6.12.1
bash cross.sh
python bundle_windows.py
cd "$T/pkg"
zip -r ../DOC.AI-Windows.zip .

## Exportación web · Prueba 1

Usa la opción de conversación completa y deja la pestaña en primer plano mientras se recorre el historial. La aplicación intenta recuperar los mensajes de la rama abierta y restablecer la posición. La cifra indica mensajes recuperados, no un total certificado por el servicio. Las listas virtualizadas pueden provocar avisos incluso cuando se han obtenido todos los mensajes. Comprueba el principio, la mitad y el final. Se conserva el formato de tablas, código y fórmulas con anotaciones TeX. Los adjuntos no se descargan. La exportación local sigue siendo independiente.

El extractor se ejecuta en el dispositivo. Para comprobar los casos simulados usa Python con Playwright y Chromium (variable CHROMIUM opcional) y ejecuta timeline.py en el directorio de pruebas.

## Prueba 2 · Historial lento

El extractor espera a que se monten los mensajes antes de buscar la zona de desplazamiento. Cuando llega al inicio exige unos 8,5 segundos de estabilidad en chats largos y reinicia esa espera ante cambios de longitud, primer mensaje o señales de carga. Una cuenta atrás que vuelve a empezar indica que el historial sigue cambiando. El recorrido tiene un límite de cuatro minutos y se puede cancelar. Sigue siendo posible que falten mensajes si la web nunca los muestra o tarda más de lo esperado. El contador de inicio se refiere a los mensajes presentes en pantalla y en el documento en ese momento. La prueba delayed.py simula diferentes demoras y páginas de historial.
