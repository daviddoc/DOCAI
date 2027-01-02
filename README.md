# DOC.AI

Aplicación de asistentes web con perfiles separados, pantalla dividida y agentes locales GGUF. Android arm64, Linux x86-64 y Windows x64. La implementación gráfica es diferente en cada plataforma. Consulta [Android](android/README.md), [Linux](desktop/README.md), [Windows](desktop/Windows.md) y el [registro de cambios](CHANGELOG.md). Las notas históricas de esos documentos describen versiones anteriores. Esta guía rige las compilaciones nuevas.

## Exportar conversaciones web

En Linux y Windows usa Ctrl+S en el panel o el menú **Exportar conversación · Markdown o HTML**. En Android usa **Compartir conversación · MD o HTML**. Deja el chat abierto hasta que aparezca la vista previa. Comprueba el inicio, el final y los avisos. El contador indica cuántos mensajes se recuperaron de la rama abierta. Usa los filtros o marca mensajes individuales. La exportación de chats de agentes locales conserva su funcionamiento anterior.

- **Markdown · Obsidian** incluye título, fecha de exportación, fecha de actualización, IA, URL sin parámetros ni fragmento, número de mensajes y posibles avisos en las propiedades YAML. Los mensajes conservan Markdown.
- **Actualizar un .md…** lee en la vista local una exportación completa de esta versión sin recursos, hasta 24 MiB. Compara servicio, URL y el texto previo en orden. Si coinciden, inserta los mensajes nuevos antes de las notas finales. Si faltan mensajes o cambió el contenido, guarda otra copia. Los archivos antiguos sin metadatos requieren una primera exportación nueva. Elige dónde guardar. Android puede añadir un sufijo al nombre en lugar de reemplazar el archivo.
- **HTML autónomo** genera una página estática sin scripts, con tablas, código y recursos integrados si se solicitan. Los enlaces a otras páginas requieren conexión. Las fórmulas se mantienen en texto TeX.
- **Incluir imágenes y adjuntos** solicita solo los recursos identificados en los mensajes elegidos. Admite imágenes PNG, JPEG, GIF o WebP y enlaces de descarga compatibles como PDF, ZIP, JSON, TXT, CSV, Markdown, MP3 y WAV. Puede incluir la imagen presentada en la web en lugar del original de mayor resolución. El acceso depende de la sesión, la vigencia del enlace y las restricciones del servicio. Se intenta recuperar hasta 32 recursos, 5 MiB por recurso y 16 MiB en total. En Markdown, si se obtiene algún archivo, extrae el ZIP completo en tu bóveda y conserva la carpeta recursos al lado de la nota.

## Una carpeta para Linux y Windows

1. Extrae el ZIP de Windows en una carpeta con permisos de escritura. Mantén juntos `DOC.AI.exe` y `bin/`. Coloca al lado el ejecutable nativo de Linux con permiso de ejecución. Usa versiones compatibles de los dos clientes.
2. Si ya usabas Windows, conserva la carpeta `Datos/` junto a los ejecutables. **Si también tienes un perfil anterior de Linux, abre primero Linux** y acepta la copia del perfil local. La pregunta solo aparece mientras no exista una base compartida. Los dos perfiles aportan sus chats, prompts y agentes. Si coinciden preferencias, prevalecen las de Windows. Los agentes de igual nombre se conservan por separado.
3. En los siguientes inicios abre el lanzador de tu sistema. Cierra la aplicación antes de mover la carpeta o de cambiar de sistema. El bloqueo impide abrir dos instancias sobre los mismos datos locales. Evita sincronizar la carpeta mientras esté abierta.
4. Guarda los GGUF en `Modelos/` y selecciónalos desde cada agente. Las rutas de esta carpeta y las fotos internas se adaptan al moverla. Los modelos anteriores o externos conservan su ubicación original. Para llevarlos contigo, copia esos archivos a `Modelos/` y vuelve a asignarlos. DOC.AI evita duplicar automáticamente varios GB.

`Datos/desktop.sqlite` guarda agentes, memoria, chats locales, borradores, consultas registradas, prompts, favoritos, servicios abiertos, diseño, zoom, tema y preferencias comunes. La migración conserva los originales y crea copias en `Datos/backups/`. El JSON antiguo deja de actualizarse. No alternes con versiones antiguas que todavía escriben el JSON.

Cada sistema conserva su configuración de hardware y caché de inferencia. Las pestañas restauran servicios y paneles, no la URL privada de cada conversación. Las sesiones web son independientes. Linux conserva los perfiles web en el equipo y Windows mantiene sus perfiles dentro de Datos. Puede ser necesario volver a iniciar sesión. Protege la unidad porque los chats y copias están en claro y la carpeta de Windows contiene datos de navegación. Si el directorio de Linux no admite escritura y no hay perfil portátil, se ofrece usar el perfil del equipo.

## Actualizaciones

La primera instalación se hace manualmente. El único canal es estable. Ajustes → Actualizaciones muestra versión, compilación y commit, permite buscar, consultar las novedades y abrir las versiones en GitHub. Las compilaciones locales no consultan la red. Android comprueba al volver, como máximo cada cinco minutos. Linux y Windows comprueban tras el arranque, al recuperar el foco y durante sesiones largas, como máximo cada seis horas por sistema. Puedes desactivar la búsqueda automática en Ajustes → Actualizaciones y seguir buscando manualmente. Los fallos de red automáticos se silencian. Solo se instala tras una acción explícita. No se modifican perfiles, modelos ni ajustes.

Se consulta https://api.github.com/repos/daviddoc/DOCAI/releases/latest por HTTPS. Se valida versión estable superior, plataforma, arquitectura, nombre, URL, tamaño y SHA-256. Android también valida el código de versión y el paquete antes de invocar el instalador del sistema. La integridad depende de GitHub y del control del repositorio. La firma de Android debe coincidir con la original.

| Destino | Descarga para la versión X.Y.Z | Manifiesto |
|---|---|---|
| Android | DOCAI-X.Y.Z-android-arm64.apk | DOCAI-android-arm64.json |
| Linux nativo | DOCAI-X.Y.Z-linux-x86_64 | DOCAI-linux-x86_64.json |
| Linux portátil | DOCAI-X.Y.Z-linux-appimage-x86_64.AppImage | DOCAI-linux-appimage-x86_64.json |
| Actualización Windows | DOCAI-X.Y.Z-windows-x64.exe | DOCAI-windows-x64.json |
| Primera instalación Windows | DOCAI-X.Y.Z-windows-x64.zip | Sin manifiesto |

Android descarga en la carpeta privada externa, copia el APK comprobado a caché interna y usa el proveedor de archivos de DOC.AI y el permiso para instalar aplicaciones. Windows requiere extraer todo el ZIP. El actualizador reemplaza el lanzador y la carpeta bin tras esperar al proceso anterior. Mantén Datos junto al ejecutable. Cada sistema actualiza únicamente su propio programa. Se conserva la versión previa en bin.old y DOC.AI.exe.old en Windows o con el sufijo .previous en Linux. Para restaurarla, cierra la aplicación y recupera el ejecutable y, en Windows, su carpeta bin correspondiente. Linux sustituye el ELF o el archivo APPIMAGE original de forma atómica y conserva el nombre. Dale permiso de ejecución. La edición nativa necesita Qt 6.8 o superior, Qt WebEngine, Qt SVG (libqt6svg6 y qt6-svg-plugins en Debian), SQLite para Qt, minizip, Bash, tar y Python 3. La AppImage lleva Qt. Ambas usan Python 3 del sistema para comprobar actualizaciones. Para Vulkan instala un controlador adecuado. Automático respeta MTP, que requiere CPU.

## Primera configuración del repositorio

En una copia limpia, con Git y GitHub CLI autenticada como daviddoc y permiso para workflows, usa bash scripts/iniciar-github.sh solo si aún no has subido el proyecto. El script comprueba la visibilidad y usa un push normal a main. Nunca copies claves a la carpeta. Configura los dos secretos de Actions con bash scripts/firma.sh desde Kubuntu con JDK y la clave original guardada fuera del proyecto. No facilites contraseñas en el chat. Para la clave original de la versión 0.7 usa bash scripts/firma.sh --proteger seguido de la ruta del archivo .p12. Crea una copia con contraseña nueva en el directorio privado del usuario y pide confirmación antes de configurar GitHub. La clave se verifica frente al certificado Android anterior. El código de versión es mayor × 1000000 + menor × 10000 + parche × 100. El histórico llega a 45. La siguiente menor será 0.22.0 con código 220000. No hay release ultima que migrar.

## Publicar una versión

1. Revisa CHANGELOG.md en Sin publicar. Trabaja únicamente en main. No hay ejecución por push.
2. En Actions ejecuta manualmente Linux, Windows y Android sobre el mismo commit de main, o usa bash scripts/probar.sh. Espera al éxito de las tres. Las pruebas manuales producen artefactos internos. Solo las versiones de la etiqueta se distribuyen.
3. Solo con autorización expresa, abre Actions → Publicar versión y elige parche, menor o mayor. El flujo prepara el cambio, crea una etiqueta vX.Y.Z y un borrador, compila desde esa etiqueta, comprueba los nueve archivos y publica. Se verifica latest y se vuelven a descargar los archivos. Los ejecutables de Linux descargados como artefactos de pruebas requieren chmod +x.
4. Si hay un error pasajero, reintenta solo los trabajos fallidos. Si hay un error de código conserva la etiqueta, corrige main, incorpora las notas fallidas en Sin publicar y prepara un nuevo parche. El propietario decide si elimina el borrador. Nunca muevas una etiqueta ni alteres una versión publicada. Si falla solo la revisión posterior a publicar, comprueba el estado antes de cualquier reintento.
5. Tras publicar ejecuta git pull --ff-only desde main.

Consulta [compilación](docs/BUILD.md), [pruebas](docs/TESTING.md), [arquitectura](ARCHITECTURE.md), [decisiones](docs/DECISIONS.md) y [limitaciones](docs/KNOWN-ISSUES.md).
