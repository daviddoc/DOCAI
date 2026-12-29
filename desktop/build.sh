#!/bin/bash
set -eu
cd "$(dirname "$0")"
python3 ../scripts/version.py preparar
export OUT="$PWD/build/bin"
unset T
mkdir -p "$OUT"
cmake -S native -B build/core -G Ninja -DCMAKE_BUILD_TYPE=Release
cmake --build build/core --target mtmd docai_template -j "${JOBS:-3}"
bash worker.sh
bash gui.sh
cp -r assets build/
cp docai.svg docai.png build/
