#!/usr/bin/env bash
# Cria debug.keystore na raiz, se ainda não existir. O build de debug exige esse arquivo.
# Guarde uma cópia: um APK assinado com outra chave não atualiza o app já instalado.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -f debug.keystore ]; then
  echo "debug.keystore já existe, nada a fazer."
  exit 0
fi

keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
echo "debug.keystore criado."
