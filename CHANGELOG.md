# Cambios de DOC.AI

## [Sin publicar]

### Nuevas funcionalidades

- Revisa y selecciona los mensajes recuperados antes de exportar un chat web en Android, Linux o Windows.
- Guarda Markdown con propiedades de Obsidian, actualiza un archivo anterior compatible o crea una página HTML autónoma.
- Incluye los recursos accesibles de los mensajes seleccionados en el HTML o en un ZIP junto al Markdown.

- En Ajustes → Actualizaciones puedes consultar las novedades y decidir cuándo instalar cada versión.
- Linux incorpora una edición nativa con Qt del sistema y motores CPU y Vulkan, además de la AppImage.

### Mejoras

- Linux usa el selector de archivos de XDG Desktop Portal, compatible con DOCFiles cuando está configurado como selector del escritorio, también en AppImage.
- Nuevos iconos Android y escritorio, con degradado violeta en Linux y Windows.
- DOC.AI no utiliza la bandeja del sistema; al minimizar permanece en la barra de tareas.

- En Linux y Windows, las ventanas emergentes de GitHub Actions permiten abrir la misma página en el navegador para descargar los artefactos con tu sesión habitual.

- Android, Windows y Linux comparten numeración, catálogo y extractor Markdown.
- En Linux puedes escoger el motor de inferencia en Ajustes → Chat y GPU.

### Correcciones de errores

- La compilación de Android utiliza el SDK preinstalado de GitHub Actions sin solicitar el paquete obsoleto tools.

- Linux incluye Qt SVG y su complemento de lectura en el entorno de pruebas para mostrar los iconos Breeze.

- Windows puede compilar el motor local con versiones de MinGW que carecen del control de consumo por hilo.

### Problemas conocidos

- Algunas webs pueden ocultar mensajes antiguos durante la exportación de chats.
- La primera instalación con actualizador es manual.
