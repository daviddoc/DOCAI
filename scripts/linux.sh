#!/bin/bash
set -euo pipefail
export T="$PWD/dist"
mkdir -p "$T"/{app/bin,app/licenses}
cd desktop
bash build.sh
bash vulkan.sh
mkdir -p build/licenses
cp credits.txt /usr/share/doc/qt6-webengine-dev/copyright build/licenses/
cp updates.py portable.py build/bin/
bash packaging/native.sh "$T/native"
cp build/bin/* "$T/app/bin/"
# Las bibliotecas de Qt autocontenidas se emplean únicamente en la AppImage.
python3 -m pip download --only-binary=:all: --no-deps -d "$T" PyQt6-Qt6==6.12.1 PyQt6-WebEngine-Qt6==6.140.1
for f in "$T"/*.whl;do unzip -qo "$f" -d "$T";done
ln -s / "$T/sys"
export OUT="$T/app/bin"
bash gui.sh
bash packaging/package.sh
chmod +x "$T/app/AppRun"
cp credits.txt "$T/app/licenses/"
cp /usr/share/doc/libminizip-dev/copyright "$T/app/licenses/minizip.txt"
cp packaging/runtime-x86_64 "$T/runtime"
echo "617aa77314d57c8b8e4fae9c3f0b35af7b30d5529cb69e98f64f92510ed98a46  $T/runtime" | sha256sum -c
bash packaging/bundle.sh
mv "$T"/DOC.AI-Desktop-*.AppImage "$T/docai.AppImage"
export QT_QPA_PLATFORM=offscreen QTWEBENGINE_CHROMIUM_FLAGS=--disable-gpu QTWEBENGINE_DISABLE_SANDBOX=1 HOME=$(mktemp -d)
for test in workspace export sidebar;do
 echo "Prueba de $test en Linux nativo"
 HOME=$(mktemp -d) timeout 90 "$T/native" --test-"$test"
 echo "Prueba de $test en AppImage"
 HOME=$(mktemp -d) timeout 90 "$T/docai.AppImage" --appimage-extract-and-run --test-"$test"
done

# Solicitudes de abrir, guardar, cancelar y adjuntar a una web por el portal.
bash pruebas/test_portal.sh "$T/native"
bash pruebas/test_portal.sh "$T/docai.AppImage" --appimage-extract-and-run
