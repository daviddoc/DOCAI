# DOC.AI 0.10.0 · Comparación del motor local

Revisión de la copia ChatterUI-master.zip facilitada por el usuario. No se distribuye esa copia ni se incorpora código fuente del proyecto. La aplicación conserva su interfaz Android y su biblioteca JNI. El ZIP de ChatterUI declara AGPL-3.0 e incluye una dependencia externa de cui-llama.rn ^1.14.0. El contenido de la dependencia compilada de su APK no se ha comparado.

| Área | Código revisado en ChatterUI | Decisión en DOC.AI |
| --- | --- | --- |
| Vida del modelo | lib/engine/Local/runtime.ts conserva la sesión por identificador y prepara el contexto en initLlama. | Preparar pesos y contexto al abrir el chat. Reutilizar la asignación cuando coinciden modelo, ejecución y dimensiones. |
| Carga | lib/engine/generation/localResource.ts serializa operaciones y expone el progreso. | Conservar una cola nativa, consultar el progreso mediante un entero atómico sin bloquear la generación y distinguir carga de evaluación de entrada. |
| Inactividad | lib/state/AppMode.ts ofrece descargar al cambiar de modo. La revisión de runtime.ts no identificó un tiempo automático fijo. | Mantener el temporizador configurable de DOC.AI. Cambiar a Ollama permite conservar el modelo local hasta la descarga. |
| Memoria | runtime.ts solicita mmap y mlock. | Usar el modo automático de llama.cpp, que seleccionó mmap en el ensayo. Se evita forzar la residencia de los 3 GB con mlock en el perfil de 8 GB. |
| Parámetros | lib/engine/Local/preferences.ts define 4096 tokens, 4 hilos, 512 de lote y desplazamiento. | Mantener la configuración previa de cada agente y el microlote máximo de 64 en compatibilidad Gemma 4. |
| Contexto | lib/engine/API/ContextBuilder.ts calcula presupuestos de texto y fuentes. | Contar la entrada ya formateada y retirar parejas completas de mensajes antiguos cuando se permite. Conservar instrucciones y reservar espacio de salida. |
| Plantillas | lib/engine/Local/payload.ts usa Jinja con la plantilla del modelo y opciones de razonamiento. | Se han cotejado las marcas de sistema, razonamiento, usuario y modelo con el GGUF de Gemma 4 E2B. DOC.AI mantiene su formato especializado para este modelo. No se ha añadido un intérprete Jinja universal. |
| Muestreo | payload.ts expone filtros de candidatos y penalización de repetición. | Tres perfiles propios de aplicación global en GGUF. Se conservan la temperatura individual y el modo determinista a temperatura cero. |

## Validación reproducible

Desde la raíz, ejecuta `bash tests/host.sh` en Linux con JAVA_HOME configurado. Después usa `java -Djava.library.path=out/host -cp out/host es.doca.ia.Capitales /ruta/modelo.gguf` para Gemma 4 E2B y sustituye Capitales por Warm para probar la descarga con un plazo reducido. Reuse prueba la separación de sesiones en un modelo de texto compatible. Los modelos no están incluidos.

En CPU de escritorio, el perfil conservador produjo una tabla legible e incompleta, con errores como la inclusión de Amberes. La pregunta posterior sobre España devolvió Madrid y aprovechó 261 de 285 tokens de entrada. En una primera prueba el perfil equilibrado omitió España y falló la comprobación que exigía Madrid en la primera tabla. Se separó la validación del formato de la primera respuesta de la pregunta factual posterior. Ningún perfil verifica la exactitud de la información. Los valores varían por muestreo.

En otra prueba de contexto, la segunda pregunta del mismo chat reutilizó 353 de 369 tokens. Al repetir la entrada en otro chat se reutilizó la asignación de memoria con cero tokens previos y se obtuvo el mismo resultado a temperatura cero. Los tiempos de CPU de escritorio no son una medida del rendimiento del teléfono.

## Comprobación en Android

1. Activa la precarga y la compatibilidad con Gemma 4. Selecciona un minuto de espera para esta prueba.
2. Abre el chat y espera a En memoria. Envía dos consultas relacionadas. Comprueba Modelo reutilizado y Contexto preparado. La primera puede tener cero tokens de prefijo.
3. Abre un chat nuevo con el mismo agente. La primera respuesta debe tener cero tokens reutilizados salvo que se restaure una sesión guardada de ese chat.
4. Deja el chat inactivo hasta que desaparezca el contador. El siguiente envío debe cargar el modelo. Vuelve a elegir cinco minutos si lo prefieres.
