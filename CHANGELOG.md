# Cambios de DOC.AI

## [Sin publicar]

## [0.22.0] - 2027-01-02

### Nuevas funcionalidades

- Comparte ajustes, favoritos, pestañas, agentes, conversaciones y prompts entre Linux y Windows en una carpeta portátil. Incluye migración con copias, bloqueo de perfil y rutas relativas para retratos y modelos internos.
- Configura la búsqueda de actualizaciones en escritorio. Conserva la versión anterior, comprueba el SHA-256 adicional cuando GitHub lo proporciona y evita iniciar la instalación durante generaciones o descargas web.

- Revisa y selecciona los mensajes recuperados antes de exportar un chat web en Android, Linux o Windows.
- Guarda Markdown con propiedades de Obsidian, actualiza un archivo anterior compatible o crea una página HTML autónoma.
- Incluye los recursos accesibles de los mensajes seleccionados en el HTML o en un ZIP junto al Markdown.

- En Ajustes → Actualizaciones puedes consultar las novedades y decidir cuándo instalar cada versión.
- Linux incorpora una edición nativa con Qt del sistema y motores CPU y Vulkan, además de la AppImage.

### Mejoras

- En Linux y Windows puedes elegir un artefacto de GitHub Actions desde el menú de la pestaña o desde la ventana emergente. El guardado utiliza el perfil de esa página y comprueba la estructura del ZIP.
- Las ventanas emergentes muestran el progreso y el resultado de la descarga. El selector de destino se abre en la ventana de origen.
- El modo de compatibilidad de cada IA de escritorio usa el tema de la web y el zoom al 100 %, mantiene la sesión y evita la suspensión automática. Al desactivarlo recuperas el tema y el zoom anteriores.

- Android coordina las descargas por pestaña y documento. Se pueden recibir hasta cuatro archivos por pestaña y se confirma el guardado de uno en uno.
- El botón de descarga de los bloques de código vuelve a funcionar según la web. La exportación manual sigue en «Archivos y código de esta conversación».
- En Android se admiten archivos de hasta 32 MiB desde marcos incrustados compatibles con el puente binario, también fuera de Gemini.

- Linux usa el selector de archivos de XDG Desktop Portal, compatible con DOCFiles cuando está configurado como selector del escritorio, también en AppImage.
- Nuevos iconos Android y escritorio, con degradado violeta en Linux y Windows.
- DOC.AI no utiliza la bandeja del sistema; al minimizar permanece en la barra de tareas.

- En Linux y Windows, las ventanas emergentes de GitHub Actions permiten abrir la misma página en el navegador para descargar los artefactos con tu sesión habitual.

- Android, Windows y Linux comparten numeración, catálogo y extractor Markdown.
- En Linux puedes escoger el motor de inferencia en Ajustes → Chat y GPU.

### Correcciones de errores

- En Android, los gestos iniciados en las categorías de «Todas» desplazan la fila sin cerrar el panel.
- ChatGPT espera a que aparezca el chat antes de activar las adaptaciones. Desde ⋮ se puede reintentar en modo móvil sin adaptaciones y con el mismo perfil.
- GitHub Actions utiliza la sesión de la pestaña para descargar artefactos y comprueba el ZIP. Si el clic de la web falla, usa ⋮ → Descargar artefactos de GitHub.

- La compilación de Android utiliza el SDK preinstalado de GitHub Actions sin solicitar el paquete obsoleto tools.

- Linux incluye Qt SVG y su complemento de lectura en el entorno de pruebas para mostrar los iconos Breeze.

- Windows puede compilar el motor local con versiones de MinGW que carecen del control de consumo por hilo.

### Problemas conocidos

- Algunas webs pueden ocultar mensajes antiguos durante la exportación de chats.
- La primera instalación con actualizador es manual.
