#!/usr/bin/env bash
# Ejecutar únicamente en la copia de importación inicial.
set -euo pipefail
cd "$(dirname "$0")/.."
repo=daviddoc/DOCAI
test "$(gh api user --jq .login)" = daviddoc || { echo "Inicia sesión con gh auth login como daviddoc";exit 1; }
if ! gh repo view "$repo" >/dev/null 2>&1;then gh repo create "$repo" --public --description "DOC.AI · asistentes web y locales para Android, Linux y Windows";fi
test "$(gh repo view "$repo" --json visibility --jq .visibility)" = PUBLIC
if [[ ! -d .git ]];then
 git init -b main
 git add .
 git -c user.name="DOC.AI" -c user.email="daviddoc@users.noreply.github.com" commit -qm "Integra DOC.AI y las actualizaciones por versión en las tres plataformas"
fi
test "$(git branch --show-current)" = main
test -z "$(git status --porcelain)"
if ! git remote get-url origin >/dev/null 2>&1;then git remote add origin "https://github.com/$repo.git";fi
test "$(git remote get-url origin)" = "https://github.com/$repo.git"
git -c credential.helper= -c 'credential.helper=!gh auth git-credential' push -u origin main
echo 'Código subido. Ninguna versión publicada.'
