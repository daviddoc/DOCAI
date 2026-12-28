# Compilación

Desde la raíz, ejecuta python3 scripts/version.py preparar. Versiones y dependencias concretas en .github/workflows y scripts. Android usa Java 21, API 36, build-tools 35, NDK 26.3 y CMake. En android, bash build.sh genera una clave de prueba local solo si no hay una configurada. No intentes instalar una firma de prueba sobre la aplicación habitual.

Linux se construye en Debian trixie con scripts/linux.sh. El ELF nativo incluye los motores CPU y Vulkan y despliega sus archivos en la caché del usuario identificada por hash. Para Windows se compila desde Linux mediante MinGW y se empaqueta Python embebido con PySide. Ejecuta bash scripts/windows.sh. Ambos scripts esperan dist vacío. El runtime de AppImage x86-64 incluido procede de type2-runtime fedfad5, con hash comprobado en el script. Revisa las licencias y avisos en cada plataforma.
