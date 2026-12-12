#!/usr/bin/env bash
# Fetch the tun2socks core (C) used by the VPN service.
set -euo pipefail

VERSION="${HEV_VERSION:-2.21.0}"
DEST="app/src/main/cpp/hev-socks5-tunnel"

if [ -f "$DEST/Android.mk" ]; then
  echo "hev-socks5-tunnel sudah ada di $DEST"
  exit 0
fi

rm -rf "$DEST"
git clone --depth 1 --branch "$VERSION" \
  --recurse-submodules --shallow-submodules \
  https://github.com/heiher/hev-socks5-tunnel "$DEST"

echo "hev-socks5-tunnel $VERSION siap"
