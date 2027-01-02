# Arquitectura

- shared contiene catálogo y extracción de conversaciones. scripts/version.py genera recursos y metadatos desde version.json.
- android/src/Main.java gestiona pestañas. Local.java gestiona chats GGUF. Updates.java usa DownloadManager, MarkdownFile y FinishedDownloads. Ink y sus diálogos forman la interfaz.
- desktop/main.cpp y los archivos inc contienen Linux Qt6. updates.inc llama a updates.py como proceso aislado. desktop/windows.py utiliza PySide6 y updates_ui.py. launcher.cpp inicia Python e intercambia bin al reiniciar.
- desktop/portable.inc resuelve las rutas desde APPIMAGE o DOC_NATIVE. desktop/portable.py migra perfiles bajo instance.lock y adapta Windows a las tablas SQLite de Linux. Los ajustes de hardware de Windows quedan en windowsPrefs. El prefijo @docai/ identifica rutas internas.
- Los dos escritorios utilizan engine.cpp. Las fuentes de llama.cpp se mantienen por plataforma para preservar las revisiones y opciones de compilación originales. Los datos se guardan fuera del árbol de binarios reemplazado.
- .github/workflows compila a mano o desde un borrador. scripts/publicar.py gestiona sus manifiestos.
