# DOC.AI Android 0.16.0 · Inferencia local

## Para empezar con 8 GB

En Agentes locales → Carga y memoria conserva Compatibilidad Gemma 4, la precarga y el adelanto de instrucciones. Empieza con 4096 tokens de contexto y hasta 1024 de respuesta si tu modelo lo admite. El sistema y las demás aplicaciones también necesitan RAM. Para comparar, mantén idénticos el modelo, la temperatura, la plantilla, el razonamiento y la consulta.

En Motores y modelos, pulsa «Optimizar» junto al GGUF. Se usa una consulta sintética, sin mensajes personales ni conexión. Se descarta el contexto de inferencia en memoria. Sigue disponible el historial guardado. La prueba calienta el modelo y compara cuatro configuraciones de CPU, con dos generaciones breves por configuración, contexto de 1024 y hasta 12 tokens de salida. Interrúmpela si el teléfono se calienta. El programa comprueba la presión de memoria y el estado térmico entre pruebas. Salir de la pantalla cancela la medición. La clasificación estima el tiempo hasta el primer token más el de 16 tokens a la tasa medida. No evalúa la exactitud de las respuestas.

Pulsa «Aplicar a este modelo» únicamente si quieres guardar el perfil. En CPU sin MTP prevalece sobre los hilos y el lote del agente. Repite el proceso para otros modelos. Para deshacerlo, vuelve a Optimizar → Quitar perfil. No se exportan los perfiles locales. La prueba no cambia el contexto del agente ni selecciona una GPU. Si cambias de backend, afinidad, atención o cuantización, vuelve a medir.

## Qué se anticipa

El motor procesa el principio del prompt en bloques de hasta 64 tokens, sin muestrear una respuesta. Por defecto anticipa hasta 768 tokens y reserva la salida del agente más 64 de margen. Si envías antes de que termine, deja de preparar en el siguiente límite de bloque. La preparación consume CPU mientras escribes. Puedes apagarla o reducir su límite. Antes del envío se verifica el prefijo exacto de tokens. Se vuelve a evaluar el final necesario para obtener los logits. La caché se limita a una conversación activa y se descarta ante errores de decodificación. En una parada limpia entre tokens se puede conservar el último estado válido. Una interrupción dentro del cálculo invalida el estado.

El adelanto queda fuera con MTP, KV persistente, memoria semántica, presupuestos activos o modelos recurrentes o híbridos. Los adjuntos visuales tienen su propia ruta. Un modelo residente puede reutilizar cero tokens por cambios de plantilla, conversación o memoria.

## Opciones adicionales en Carga y memoria

- Anticipar historial incorpora turnos recientes. Puede gastar CPU sin beneficio si el mensaje desplaza gran parte del contexto.
- Retirar turnos por bloques puede omitir hasta dos intercambios antiguos adicionales cuando ya hay que recortar. Conserva los originales en el chat. La aplicación sigue ofreciendo resumen manual y automático según el agente.
- Recordar recuentos evita volver a contar fragmentos idénticos de los presupuestos. Guarda como máximo 64 textos de hasta 4 KiB en memoria hasta liberar el modelo o desactivar el ajuste.
- Reorganizar pesos permite al backend aprovechar formatos internos compatibles. Puede aumentar el tiempo de carga y el uso de RAM.
- ARM DOTPROD habilita funciones especializadas para Q4_K, Q5_K, Q6_K, Q4_0 y Q8_0 únicamente si la CPU anuncia ASIMDDP. Los demás cálculos conservan su implementación habitual.
- Las cinco opciones anteriores vienen apagadas. Gemma 4 en modo seguro mantiene la CPU, KV F16, atención estándar y microlote máximo de 64. No activa el reempaquetado ni las rutas DOTPROD opcionales.
- Mostrar tiempos por fase añade cifras al pie de las nuevas respuestas. «Cola» incluye la espera del trabajador, «Carga» la apertura nativa de pesos si procede, «Plantilla y tokens» el formato y tokenización, «Contexto» la preparación de la caché, «Entrada» la evaluación de tokens pendientes y «Muestreo» la obtención inicial del token. No suman necesariamente el tiempo observado. También intervienen Android, los archivos, la memoria semántica y posibles reintentos. Un reintento muestra las fases del último intento.

## Comparación reproducible

Utiliza una conversación nueva con el mismo agente. Prueba tres veces con el modelo ya en memoria pero sin prefijo y otras tres dejando que se prepare al abrir el chat. Compara la mediana del primer token y los tokens reutilizados. Mide aparte las consultas en frío y las sucesivas del mismo chat. Si hay pausas térmicas, deja enfriar antes de comparar. La precarga desplaza trabajo a un momento anterior al envío.

Las pruebas de esta entrega se realizaron en Linux x86-64 sobre el código del motor JNI. Se compiló la variante Android ARM64 con Vulkan y se verificó la firma. Falta validar en hardware Android la velocidad, la autonomía y las extensiones ARM. No se probó el GGUF Gemma 4 E2B del usuario. No se incluyen modelos ni claves en el código fuente.
