#!/bin/bash
set -eu
A=$T/DOC.AI-Desktop-0.21.1-x86_64.AppImage
export LD_LIBRARY_PATH=$T/sys/usr/lib/x86_64-linux-gnu:$T/sys/lib/x86_64-linux-gnu
"$T/sys/usr/bin/mksquashfs" "$T/app" "$A" -offset "$(stat -c%s "$T/runtime")" -noappend -comp zstd -Xcompression-level 14 -b 1M -all-root -no-xattrs -processors 3 -no-progress
dd if="$T/runtime" of="$A" conv=notrunc status=none
chmod +x "$A"
