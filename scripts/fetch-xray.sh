#!/usr/bin/env bash
# Fetch the Xray core binary and ship it as libxray.so for the app.
set -euo pipefail

VERSION="${XRAY_VERSION:-v26.11.9}"
ABI="arm64-v8a"
DEST="app/src/main/jniLibs/$ABI"

mkdir -p "$DEST"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

URL="https://github.com/XTLS/Xray-core/releases/download/$VERSION/Xray-android-$ABI.zip"
echo "Mengunduh $URL"
curl -sSL -o "$TMP/xray.zip" "$URL"
unzip -o -q "$TMP/xray.zip" -d "$TMP"

if [ ! -f "$TMP/xray" ]; then
  echo "Binary xray tidak ditemukan di zip" >&2
  exit 1
fi

cp "$TMP/xray" "$DEST/libxray.so"
chmod 755 "$DEST/libxray.so"
echo "Xray $VERSION siap di $DEST/libxray.so"
