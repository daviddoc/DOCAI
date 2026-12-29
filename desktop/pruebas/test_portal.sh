#!/bin/bash
set -euo pipefail
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export HOME="$tmp" QT_QPA_PLATFORM=offscreen QTWEBENGINE_DISABLE_SANDBOX=1 QTWEBENGINE_CHROMIUM_FLAGS=--disable-gpu
# La sesión privada impide afectar a un portal o a los archivos del usuario.
dbus-run-session -- bash -euc '
  /usr/bin/python3 pruebas/portal_fake.py > "$HOME/portal.log" 2>&1 &
  pid=$!
  trap "kill $pid 2>/dev/null || true; cat \"$HOME/portal.log\"" EXIT
  for i in {1..100}; do
    grep -q LISTO "$HOME/portal.log" && break
    kill -0 "$pid"
    sleep .05
  done
  grep -q LISTO "$HOME/portal.log"
  timeout 45 "$@" --test-filepicker
  test "$(grep -c "^Portal " "$HOME/portal.log")" = 4
' _ "$@"
