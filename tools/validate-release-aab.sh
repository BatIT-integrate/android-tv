#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
AAB_FILE="${1:-$ROOT_DIR/app/build/outputs/bundle/release/app-release.aab}"

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

[[ -f "$AAB_FILE" ]] || fail "Missing AAB: $AAB_FILE"
command -v unzip >/dev/null || fail "unzip is required"
command -v readelf >/dev/null || fail "readelf is required"

TMP_DIR="$(mktemp -d /tmp/android-tv-aab.XXXXXX)"
unzip -q "$AAB_FILE" 'base/lib/*' -d "$TMP_DIR" || true

mapfile -t NATIVE_LIBS < <(find "$TMP_DIR" -type f -name '*.so' | sort)

if [[ "${#NATIVE_LIBS[@]}" -eq 0 ]]; then
  echo "release_aab_ok no_native_libs"
  exit 0
fi

for abi in arm64-v8a armeabi-v7a x86 x86_64; do
  find "$TMP_DIR/base/lib/$abi" -type f -name '*.so' -print -quit 2>/dev/null | grep -q . \
    || fail "Missing native library ABI: $abi"
done

for so in "${NATIVE_LIBS[@]}"; do
  bad_alignments="$(
    readelf -l --wide "$so" \
      | awk '$1 == "LOAD" && $NF != "0x4000" { print $NF }'
  )"
  [[ -z "$bad_alignments" ]] || fail "${so#$TMP_DIR/} has non-16KB LOAD alignment: $bad_alignments"
done

echo "release_aab_ok native_abis=${#NATIVE_LIBS[@]} elf_load_alignment=0x4000"
