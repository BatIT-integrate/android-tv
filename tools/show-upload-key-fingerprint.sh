#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SIGNING_FILE="$ROOT_DIR/signing.properties"

[[ -f "$SIGNING_FILE" ]] || {
  echo "ERROR: signing.properties not found" >&2
  exit 1
}

STORE_FILE="$(grep '^storeFile=' "$SIGNING_FILE" | cut -d= -f2-)"
STORE_PASSWORD="$(grep '^storePassword=' "$SIGNING_FILE" | cut -d= -f2-)"
KEY_ALIAS="$(grep '^keyAlias=' "$SIGNING_FILE" | cut -d= -f2-)"

keytool -list -v \
  -keystore "$ROOT_DIR/$STORE_FILE" \
  -storepass "$STORE_PASSWORD" \
  -alias "$KEY_ALIAS" | sed -n '/SHA256:/p'
