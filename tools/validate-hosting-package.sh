#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ALLOW_PLACEHOLDER_ASSETLINKS=0
if [[ "${1:-}" == "--allow-placeholder-assetlinks" ]]; then
  ALLOW_PLACEHOLDER_ASSETLINKS=1
  shift
fi
PACKAGE_DIR="${1:-$ROOT_DIR/build/manifest-hosting-package}"
PUBLIC_DIR="$PACKAGE_DIR/public"
STABLE_DIR="$PUBLIC_DIR/universal-media/android-tv/stable"
MANIFEST_FILE="$STABLE_DIR/manifest.json"
CHECKSUMS_FILE="$STABLE_DIR/checksums.json"
ASSETLINKS_FILE="$PUBLIC_DIR/.well-known/assetlinks.json"
HEADERS_FILE="$PUBLIC_DIR/_headers"

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

require_file() {
  local path="$1"
  [[ -f "$path" ]] || fail "Missing $path"
}

require_json() {
  local path="$1"
  require_file "$path"
  jq . "$path" >/dev/null || fail "Invalid JSON: $path"
}

require_json "$MANIFEST_FILE"
require_json "$CHECKSUMS_FILE"
require_json "$ASSETLINKS_FILE"
require_file "$HEADERS_FILE"

if grep -R "REPLACE_WITH_" "$STABLE_DIR" "$HEADERS_FILE" >/dev/null; then
  fail "Hosting package still contains REPLACE_WITH placeholders"
fi

if [[ "$ALLOW_PLACEHOLDER_ASSETLINKS" == "0" ]] && grep -q "REPLACE_WITH_" "$ASSETLINKS_FILE"; then
  fail "assetlinks.json still contains REPLACE_WITH placeholders"
fi

jq -e '
  (.schemaVersion | type == "string") and
  (.app.id | type == "string" and length > 0) and
  (.app.title | type == "string" and length > 0) and
  (.app.version | type == "string" and length > 0) and
  (.navigation | type == "object") and
  (.screens | type == "array" and length > 0) and
  (.content | type == "array" and length > 0)
' "$MANIFEST_FILE" >/dev/null || fail "stable/manifest.json is not a complete Universal App Manifest"

EXPECTED_SHA="$(jq -r '."manifest.json".sha256' "$CHECKSUMS_FILE")"
ACTUAL_SHA="$(sha256sum "$MANIFEST_FILE" | awk '{print $1}')"
[[ "$EXPECTED_SHA" == "$ACTUAL_SHA" ]] || fail "stable manifest checksum mismatch"

jq -e '."manifest.json".publishVersion | type == "string" and length > 0' "$CHECKSUMS_FILE" >/dev/null \
  || fail "checksums.json missing publishVersion"

echo "hosting_package_ok"
