#!/usr/bin/env bash
# La contraseña solo se lee en memoria. Nunca uses set -x ni guardes la clave aquí.
set -euo pipefail
test "$(gh api user --jq .login)" = daviddoc
repo=daviddoc/DOCAI
test "$(gh repo view "$repo" --json visibility --jq .visibility)" = PUBLIC
read -r -p "Ruta local de la clave de firma: " key
test -f "$key"
read -r -s -p "Contraseña de la clave: " KEY_PASS
echo
export KEY_PASS
digest=$(keytool -exportcert -alias docia -keystore "$key" -storepass:env KEY_PASS |sha256sum|cut -d' ' -f1)
test "$digest" = 7320bc0dd4d9a93741ebbfd31534e6728ce18cf7f935ad83cf6396884156e87f || { echo 'El certificado no coincide';exit 1; }
base64 -w0 "$key" |gh secret set DOC_AI_KEYSTORE --repo "$repo"
printf %s "$KEY_PASS" |gh secret set DOC_AI_KEY_PASS --repo "$repo"
unset KEY_PASS
