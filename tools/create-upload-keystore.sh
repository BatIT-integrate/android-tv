#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KEYSTORE_DIR="$ROOT_DIR/keystore"
KEYSTORE_FILE="$KEYSTORE_DIR/release-upload-key.jks"
SIGNING_FILE="$ROOT_DIR/signing.properties"
ALIAS="universal-media-upload"

if [[ -f "$KEYSTORE_FILE" || -f "$SIGNING_FILE" ]]; then
  echo "upload_keystore_exists"
  echo "Keystore/signing.properties already exist. Move them aside manually if you intentionally want a new upload key."
  exit 0
fi

mkdir -p "$KEYSTORE_DIR"
STORE_PASSWORD="$(openssl rand -base64 36 | tr -d '\n')"

cat > "$SIGNING_FILE" <<EOF
storeFile=keystore/release-upload-key.jks
storePassword=$STORE_PASSWORD
keyAlias=$ALIAS
keyPassword=$STORE_PASSWORD
EOF

keytool -genkeypair \
  -keystore "$KEYSTORE_FILE" \
  -storepass "$STORE_PASSWORD" \
  -keypass "$STORE_PASSWORD" \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -dname "CN=Universal Media Portal Android TV, OU=Release, O=BatIT Integrate, L=Kyiv, ST=Kyiv, C=UA" >/dev/null

chmod 600 "$SIGNING_FILE" "$KEYSTORE_FILE"
echo "upload_keystore_created"
echo "Back up signing.properties and keystore/release-upload-key.jks. They are intentionally ignored by git."
