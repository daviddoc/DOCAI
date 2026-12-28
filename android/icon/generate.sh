#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cc icon/render.c -o "$tmp/render" -l:librsvg-2.so.2 -l:libcairo.so.2
"$tmp/render" 0 "$tmp/square.png"
"$tmp/render" 1 "$tmp/round.png"
for d in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192;do
 dir=res/mipmap-${d%:*}; n=${d#*:}; mkdir -p "$dir"
 convert "$tmp/square.png" -filter Box -resize "${n}x$n" -strip "PNG24:$dir/ic_launcher.png"
 convert "$tmp/round.png" -filter Box -resize "${n}x$n" -strip "PNG32:$dir/ic_launcher_round.png"
done
