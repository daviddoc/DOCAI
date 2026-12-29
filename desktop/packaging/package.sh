#!/bin/bash
set -eu
P=$T/app
Q=$T/PyQt6/Qt6
mkdir -p $P/{lib,plugins/{platforms,sqldrivers},licenses}
cp -r assets "$P";cp AppRun docai.desktop docai.svg docai.png "$P";cp docai.png "$P/.DirIcon"
cp -r "$Q"/{libexec,resources,translations} "$P"
cp "$Q"/plugins/platforms/libq{wayland,xcb,offscreen}.so "$P/plugins/platforms/"
cp "$Q"/plugins/sqldrivers/libqsqlite.so "$P/plugins/sqldrivers/"
mkdir -p "$P/plugins/platformthemes"
cp "$Q/plugins/platformthemes/libqxdgdesktopportal.so" "$P/plugins/platformthemes/"
cp -r "$Q"/plugins/{wayland-*,tls,xcbglintegrations,imageformats,platforminputcontexts,iconengines} "$P/plugins/"
printf '[Paths]\nPrefix=..\n' > "$P/bin/qt.conf"
LD_LIBRARY_PATH=$Q/lib ldd "$P/bin/docai" "$P/libexec/QtWebEngineProcess" $(find "$P/plugins" -name '*.so') | awk -v path="$Q/lib/" 'index($3,path)==1 {print $3}'|sort -u | xargs -r cp -L -t "$P/lib"
cp /usr/share/common-licenses/{LGPL-3,GPL-3} $P/licenses/
for f in "$T"/*.whl;do unzip -p "$f" '*/LICENSE' > "$P/licenses/$(basename "$f").txt";done
cp "$T/sys/usr/share/doc/qt6-webengine-dev/copyright" "$P/licenses/qtwebengine.txt"
