#!/bin/bash
set -eu
ulimit -c 0
export HOME=$T/release_test QT_QPA_PLATFORM=offscreen QT_QUICK_BACKEND=software QTWEBENGINE_CHROMIUM_FLAGS=--disable-gpu TMPDIR=$T/tmp
mkdir -p "$HOME" "$TMPDIR"
A=$T/DOC.AI-Desktop-0.22.0-x86_64.AppImage
timeout 60s "$A" --appimage-extract-and-run --test-ui
timeout 60s "$A" --appimage-extract-and-run --test-web
timeout 90s "$A" --appimage-extract-and-run --test-engine /tmp/docia-test-mtp.gguf
