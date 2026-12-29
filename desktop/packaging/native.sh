#!/bin/bash
set -euo pipefail
out=$(realpath -m "$1")
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
tar -C build -czf "$tmp/data" bin assets docai.svg docai.png licenses
sum=$(sha256sum "$tmp/data" |cut -d' ' -f1)
g++ -std=c++17 -O2 -s -DPACKAGE_BYTES="$(stat -c%s "$tmp/data")" -DPACKAGE_SHA="\"$sum\"" packaging/native.cpp -o "$out"
cat "$tmp/data" >> "$out"
