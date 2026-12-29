#!/usr/bin/env bash
set +x
set -euo pipefail
umask 077
repo=daviddoc/DOCAI
expected=7320bc0dd4d9a93741ebbfd31534e6728ce18cf7f935ad83cf6396884156e87f
verificar() {
  local digest
  digest=$(keytool -exportcert -alias docia -keystore "$key" -storepass:env KEY_PASS | sha256sum | cut -d' ' -f1)
  [[ "$digest" == "$expected" ]] || { echo "El certificado no coincide con DOC.AI"; exit 1; }
}
if [[ ${1:-} == --proteger ]]; then
  key=$(realpath "${2:?Indica el archivo original .p12}")
  test -f "$key"
  export KEY_PASS=android
  verificar
  dir="$HOME/.local/share/DOCAI-firma"
  mkdir -p "$dir"
  out="$dir/DOC.AI.p12"
  [[ ! -e "$out" && ! -L "$out" ]] || { echo "Ya existe $out. Ejecuta el script sin --proteger para usarlo.";exit 1; }
  read -rs -p 'Nueva contraseña de la copia (mínimo 16 caracteres ASCII) ' NEW_PASS
  echo
  read -rs -p 'Repite la nueva contraseña ' confirm
  echo
  [[ "$NEW_PASS" == "$confirm" && ${#NEW_PASS} -ge 16 ]] || { echo "Contraseña corta o distinta";exit 1; }
  unset confirm
  export NEW_PASS
  tmp=$(mktemp -d "$dir/tmp.XXXXXXXX")
  trap 'rm -rf "$tmp"' EXIT
  keytool -importkeystore -srckeystore "$key" -srcstorepass:env KEY_PASS -srcalias docia -destkeystore "$tmp/clave.p12" -deststoretype PKCS12 -deststorepass:env NEW_PASS -destkeypass:env NEW_PASS -noprompt
  KEY_PASS=$NEW_PASS
  unset NEW_PASS
  key="$tmp/clave.p12"
  verificar
  ln "$key" "$out"
  key=$out
  echo "Copia protegida y verificada en $key. Conserva una copia segura y la contraseña."
else
  read -r -p "Ruta local de la clave de firma " key
  test -f "$key"
  read -rs -p "Contraseña de la clave " KEY_PASS
  echo
  export KEY_PASS
  verificar
fi
read -r -p "¿Configurar ambos secretos de Actions en $repo? [s/N] " answer
[[ "$answer" == [sS] ]] || exit 0
unset GH_HOST
test "$(env -u KEY_PASS gh api user --jq .login)" = daviddoc
test "$(env -u KEY_PASS gh repo view "$repo" --json visibility --jq .visibility)" = PUBLIC
base64 -w0 "$key" |env -u KEY_PASS gh secret set DOC_AI_KEYSTORE --repo "$repo"
printf %s "$KEY_PASS" |env -u KEY_PASS gh secret set DOC_AI_KEY_PASS --repo "$repo"
unset KEY_PASS
echo "Firma configurada. Puedes ejecutar Compilar Android desde Actions."
