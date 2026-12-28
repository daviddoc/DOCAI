#!/bin/bash
set -eu
mkdir -p "$OUT"
if [ -n "${T:-}" ];then
 H=$T/sys/usr/include
 Q=$H/x86_64-linux-gnu/qt6
 L=$T/PyQt6/Qt6/lib
 flags="-I$H -I$Q -L$L -Wl,-rpath-link,$L"
 for m in Widgets WebEngineWidgets WebEngineCore Sql PrintSupport Quick Qml OpenGL Gui Network Core;do flags="$flags -I$Q/Qt$m -l:libQt6$m.so.6";done
else
 flags=$(pkg-config --cflags --libs Qt6WebEngineWidgets Qt6Sql Qt6Widgets Qt6Network Qt6Qml)
fi
if [ -n "${T:-}" ];then flags="$flags $T/sys/usr/lib/x86_64-linux-gnu/libminizip.a -lz";else flags="$flags -lminizip -lz";fi
g++ -std=c++17 -fPIC -O2 -s -o "$OUT/docai" main.cpp $flags -Wl,-rpath,'$ORIGIN/../lib'
