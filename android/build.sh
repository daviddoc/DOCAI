#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/35.0.0:$PATH"
J="$ANDROID_HOME/platforms/android-36/android.jar"
mkdir -p out/classes
if [ -n "${DOC_AI_NATIVE:-}" ]; then
  mkdir -p out/lib/arm64-v8a
  cp "$DOC_AI_NATIVE" out/lib/arm64-v8a/libdocia.so
else
  bash vulkan.sh
fi
mkdir -p out/generated
python3 ../scripts/version.py preparar
VERSION=$(python3 ../scripts/version.py actual)
manifest=out/AndroidManifest.xml
if [ "${LEGACY:-0}" = 1 ]; then
  test -n "${KEY:-}" && test -f "$KEY" || { echo "Falta la clave de la versión 0.6.0"; exit 1; }
  sed 's/package="es.doca.ia.mobile"/package="es.doca.ia.plus"/;s/es.doca.ia.mobile.markdown/es.doca.ia.plus.markdown/' out/AndroidManifest.xml >out/Legacy.xml
  manifest=out/Legacy.xml
fi
aapt2 compile --dir res -o out/res.zip
aapt2 link --java out/generated --extra-packages es.doca.ia.mobile:io.noties.markwon:io.noties.markwon.ext.tables -I "$J" --manifest "$manifest" -A assets -o out/base.apk out/res.zip
javac --release 8 -encoding UTF-8 -cp "$J:deps/webkit.jar:deps/md/*" -d out/classes src/*.java $(find out/generated -name "*.java")
d8 --min-api 29 --lib "$J" --output out $(find out/classes -name "*.class") deps/webkit.jar deps/md/*.jar
(cd out && zip -q base.apk classes.dex && zip -q -0 base.apk lib/arm64-v8a/libdocia.so)
zipalign -P 16 -f 4 out/base.apk out/aligned.apk
KEY="${KEY:-out/debug.jks}"
export KEY_PASS="${KEY_PASS:-android}"
if [ ! -f "$KEY" ]; then keytool -genkeypair -keystore "$KEY" -alias docia -keyalg RSA -keysize 3072 -validity 10000 -dname CN=DOC.AI -storepass:env KEY_PASS; fi
apksigner sign --ks "$KEY" --ks-pass env:KEY_PASS --out out/DOC.AI-${VERSION}-arm64.apk out/aligned.apk
apksigner verify --verbose out/DOC.AI-${VERSION}-arm64.apk
