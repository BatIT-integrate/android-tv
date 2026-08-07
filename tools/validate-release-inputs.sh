#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

require_file() {
  local path="$1"
  [[ -f "$ROOT_DIR/$path" ]] || fail "Missing $path"
}

require_json() {
  local path="$1"
  require_file "$path"
  jq . "$ROOT_DIR/$path" >/dev/null || fail "Invalid JSON: $path"
}

require_file "README.md"
require_file "app/build.gradle.kts"
require_file "app/src/main/AndroidManifest.xml"
require_file "google-play-publication/release-readiness-checklist.md"
require_file "google-play-publication/data-safety-and-privacy.md"
require_file "google-play-publication/manifest-hosting-plan.md"
require_file "google-play-publication/app-links-plan.md"

require_json "app/src/main/assets/universal-showcase.manifest.json"
require_json "app/src/main/assets/river-city-public-media.manifest.json"
require_json "google-play-publication/templates/public/.well-known/assetlinks.json"
require_json "google-play-publication/templates/public/universal-media/android-tv/stable/manifest.json"
require_json "google-play-publication/templates/public/universal-media/android-tv/stable/checksums.json"
require_json "google-play-publication/templates/firebase.json"

if grep -R "REPLACE_WITH_LOCAL_SECRET" "$ROOT_DIR" \
  --exclude-dir=.git \
  --exclude=validate-release-inputs.sh \
  --exclude=signing.properties.example >/dev/null; then
  fail "Secret placeholder found outside signing.properties.example"
fi

if [[ -f "$ROOT_DIR/signing.properties" ]]; then
  grep -q "^storeFile=" "$ROOT_DIR/signing.properties" || fail "signing.properties missing storeFile"
  grep -q "^storePassword=" "$ROOT_DIR/signing.properties" || fail "signing.properties missing storePassword"
  grep -q "^keyAlias=" "$ROOT_DIR/signing.properties" || fail "signing.properties missing keyAlias"
  grep -q "^keyPassword=" "$ROOT_DIR/signing.properties" || fail "signing.properties missing keyPassword"
fi

echo "release_inputs_ok"
