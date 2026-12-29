# Pruebas

Ejecuta python3 -m unittest discover -s tests. El GitHub simulado ensaya publicación completa en borrador y rechaza modificar una publicación cerrada. La prueba Java se ejecuta en scripts/android.sh. Los escenarios del extractor son sintéticos. Valida en un equipo de prueba la ruta completa entre dos versiones reales, la firma y los permisos Android, la conservación de Datos, el reinicio, Vulkan y el comportamiento sin red. No uses conversaciones personales en pruebas automatizadas.

Se excluyen las capturas históricas de escritorio y la imagen externa test-1-positive.png. Solo la prueba opcional de DeepSeek OCR de llama.cpp requiere restaurar esa imagen desde el proyecto original.

La prueba de Linux --test-export recorre el extractor, la vista previa y la generación del Markdown. En el escritorio Python ejecuta pruebas/test_review.py desde desktop con PYTHONPATH=. y Qt en modo offscreen. Tras preparar recursos, python3 android/tests/export_review.py comprueba selección, ZIP, HTML, adjuntos por fragmentos, mensajes Unicode, detección de conflictos y actualización incremental. Usa Playwright con Chromium y datos simulados sin cuentas.
