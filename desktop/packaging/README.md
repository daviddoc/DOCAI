# Empaquetado de referencia

Las recetas se ejecutan desde la raíz de las fuentes. Tras compilar los dos ejecutables, configura T como ruta absoluta del directorio de trabajo, sin espacios. Sitúa los binarios en $T/app/bin. Extrae allí las dependencias externas usando la estructura siguiente.

- $T/PyQt6/Qt6 con lib, plugins, libexec, resources y translations/qtwebengine_locales de las ruedas binarias de Qt indicadas en el README. Incluye al menos en-US.pak y es.pak. Conserva los archivos .whl en $T para copiar sus licencias.
- $T/sys con squashfs-tools y los avisos de qt6-webengine-dev extraídos de los paquetes Debian. El empaquetador busca mksquashfs en sys/usr/bin y liblzo2 en sys/lib/x86_64-linux-gnu.
- $T/runtime con el ejecutable type2-runtime para x86-64. Para reproducir las pruebas usa un modelo compatible en /tmp/docia-test-mtp.gguf o modifica check.sh.
- Ejecuta bash packaging/package.sh, copia credits.txt a $T/app/licenses/ y ejecuta bash packaging/bundle.sh. Comprueba el resultado con bash packaging/check.sh en un espacio de pruebas vacío. Las herramientas de empaquetado y los modelos no se distribuyen en las fuentes.
