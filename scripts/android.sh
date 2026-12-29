#!/bin/bash
set -euo pipefail
mkdir -p dist
cd android
export KEY="$RUNNER_TEMP/docai.p12"
trap 'rm -f "$KEY"' EXIT
test -n "$KEY_BASE64" && test -n "$KEY_PASS" || { echo "Configura DOC_AI_KEYSTORE y DOC_AI_KEY_PASS en Actions";exit 1; }
umask 077
printf '%s' "$KEY_BASE64"|base64 -d > "$KEY"
unset KEY_BASE64
test -s "$KEY"
javac -d out src/SemVer.java ../tests/TestSemVer.java
java -cp out es.doca.ia.TestSemVer
bash build.sh
apk=out/DOC.AI-$(python3 ../scripts/version.py actual)-arm64.apk
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs "$apk" |grep -F 'certificate SHA-256 digest: 7320bc0dd4d9a93741ebbfd31534e6728ce18cf7f935ad83cf6396884156e87f'
python3 tests/check.py
python3 tests/icon.py
python3 tests/drawer.py
python3 tests/conversation.py
python3 tests/export_review.py
python3 tests/timeline.py
python3 tests/delayed.py
cp "$apk" ../dist/android.apk
