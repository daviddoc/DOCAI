#!/usr/bin/env bash
set -euo pipefail
repo=daviddoc/DOCAI
sha=$(gh api repos/$repo/commits/main --jq .sha)
for platform in linux windows android;do
 gh workflow run "$platform.yml" -R "$repo" --ref main
done
echo "Consulta las tres ejecuciones para $sha en https://github.com/$repo/actions"
