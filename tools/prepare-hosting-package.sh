#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT_DIR="$ROOT_DIR/build/manifest-hosting-package"
PUBLIC_DIR="$OUT_DIR/public"
VERSION="${1:-$(date -u +%Y-%m-%d.%H%M%S)}"

rm -rf "$OUT_DIR"
mkdir -p "$PUBLIC_DIR/universal-media/android-tv/stable"
mkdir -p "$PUBLIC_DIR/universal-media/android-tv/releases/$VERSION"
mkdir -p "$PUBLIC_DIR/.well-known"

cp "$ROOT_DIR/app/src/main/assets/universal-showcase.manifest.json" \
  "$PUBLIC_DIR/universal-media/android-tv/releases/$VERSION/manifest.json"
cp "$PUBLIC_DIR/universal-media/android-tv/releases/$VERSION/manifest.json" \
  "$PUBLIC_DIR/universal-media/android-tv/stable/manifest.json"
cp "$ROOT_DIR/google-play-publication/templates/public/.well-known/assetlinks.json" \
  "$PUBLIC_DIR/.well-known/assetlinks.json"
cp "$ROOT_DIR/google-play-publication/templates/public/_headers" "$PUBLIC_DIR/_headers"
cp "$ROOT_DIR/google-play-publication/templates/firebase.json" "$OUT_DIR/firebase.json"

SHA256="$(sha256sum "$PUBLIC_DIR/universal-media/android-tv/stable/manifest.json" | awk '{print $1}')"
cat > "$PUBLIC_DIR/universal-media/android-tv/stable/checksums.json" <<JSON
{
  "manifest.json": {
    "sha256": "$SHA256",
    "publishVersion": "$VERSION",
    "publishedAt": "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  }
}
JSON
cp "$PUBLIC_DIR/universal-media/android-tv/stable/checksums.json" \
  "$PUBLIC_DIR/universal-media/android-tv/releases/$VERSION/checksums.json"

jq . "$PUBLIC_DIR/universal-media/android-tv/stable/manifest.json" >/dev/null
jq . "$PUBLIC_DIR/universal-media/android-tv/stable/checksums.json" >/dev/null
jq . "$PUBLIC_DIR/.well-known/assetlinks.json" >/dev/null
"$ROOT_DIR/tools/validate-hosting-package.sh" --allow-placeholder-assetlinks "$OUT_DIR" >/dev/null

echo "$OUT_DIR"
