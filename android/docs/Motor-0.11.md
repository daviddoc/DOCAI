# DOC.AI 0.11.0

## Ajustes para un móvil de 8 GB

En Agentes locales → Carga y memoria hay tres interruptores independientes, inicialmente apagados. En Gemma 4 E2B prueba primero solo Jinja manteniendo la compatibilidad activada. La prueba con Qwen corresponde a otro archivo. No cambies de modelo únicamente para activar MTP.

### Plantilla Jinja

Se compila la plantilla del GGUF en el intérprete Jinja C++ de llama.cpp incluido en native/template. Se le pasan roles, mensajes, BOS, EOS, la opción de razonamiento cuando se elige explícitamente y la petición de respuesta. Se reutiliza el programa dentro del ajuste de contexto de cada consulta. Para imágenes, plantillas ausentes o errores de interpretación se conserva el formato de compatibilidad. En cada respuesta figura el modo que se utilizó. Solo se admite el dialecto Jinja de llama.cpp. No se ejecutan Python, herramientas externas ni funciones de la web. Usa archivos de confianza.

### MTP

Implementación de un token anticipado sobre CPU con una cabeza NextN integrada en Qwen 3.5 denso. El modelo principal evalúa la propuesta junto al token anterior. Si la acepta se aprovecha el cálculo de ambos tokens. Si la rechaza se revierte la posición extra y se conserva la elección del modelo principal. No se muestran propuestas sin verificar. La estadística indica aceptaciones e intentos. El porcentaje de aceptación no equivale a una mejora de velocidad.

El motor examina los tensores antes de cargar la cabeza. No se admiten cabezas en archivos separados, MTP con Vulkan, imágenes, Ollama ni otros tipos de predicción especulativa. Se necesita un segundo contexto y memoria para recuperar el estado tras un rechazo. El interruptor libera el modelo para aplicar el cambio. Ante errores de verificación recuperables se reintenta sin MTP. Si Android cierra el proceso por falta de memoria, apaga MTP antes de volver a abrir el chat.

### Presupuestos

Cada límite se configura por separado para todos los chats GGUF. Los valores iniciales son 512 tokens de personalidad e instrucciones, 512 de memoria y resumen, 1024 de documentos marcados en la consulta y 768 de mensajes anteriores. Se cuentan los textos con el tokenizador del modelo. Los documentos de turnos anteriores pasan a formar parte del historial. Las imágenes se contabilizan en el contexto global.

El motor mantiene la pregunta y la reserva de salida configurada en Editar agente. Los límites de sección son máximos, no asignaciones de RAM. Los separadores de plantilla y la pregunta consumen espacio adicional. Si el total no cabe se omiten turnos antiguos completos cuando el agente lo permite. Los excesos de instrucciones, notas o documentos detienen el envío y restauran el borrador. Desactivar los presupuestos conserva el límite de contexto del modelo.

## Conversaciones

La estrella de un agente está disponible en Todas, en los resultados de búsqueda, en su lista de conversaciones y en el encabezado del chat. Favoritas muestra los agentes marcados junto con las webs. La migración de SQLite a versión 7 conserva los agentes existentes.

En un chat, usa el menú de tres puntos → Borrar conversación. También puedes pulsar la cruz en la lista. Tras confirmar se eliminan el borrador, el resumen, los mensajes, las estadísticas y la caché de esa conversación. Las ramas independientes y la memoria del agente se conservan. Las conversaciones de los proveedores web se gestionan en el propio servicio.

Copiar conserva el texto, incluido el Markdown. Al borrador lo añade al final del mensaje en preparación sin enviarlo. Pegar usa la selección o el cursor. También se puede copiar desde el historial unificado y la biblioteca de prompts. El bloc admite copiar y pegar.

## Pruebas

En Linux con el entorno descrito en README, ejecuta bash tests/host.sh y python3 tests/agents.py. Después utiliza java -Djava.library.path=out/host -cp out/host es.doca.ia.Advanced RUTA_GGUF 2 para Qwen o sustituye el 2 por 1 para Gemma. Para probar presupuestos o lotes, cambia Advanced por Budgets o MultiBatch y omite el número final.

- unsloth/Qwen3.5-0.8B-MTP-GGUF, Qwen3.5-0.8B-Q4_K_M.gguf. Se obtuvieron 48 tokens idénticos con y sin MTP a temperatura cero, con 20 de 26 propuestas aceptadas. MultiBatch probó entradas de 375 tokens, lote de 256 y caché compacta con MTP activado dos veces y desactivado después.
- unsloth/gemma-4-E2B-it-GGUF, gemma-4-E2B-it-Q4_K_M.gguf. Jinja activo. La petición de MTP mantuvo la ruta ordinaria con idéntica respuesta.
- Budgets cubre los cuatro excesos, la omisión de turnos y la desactivación. agents.py comprueba la migración y el borrado en cascada.

Las pruebas de inferencia se hicieron sobre CPU de escritorio con el código JNI del proyecto. No se midieron velocidad, temperatura ni memoria en un móvil físico.
