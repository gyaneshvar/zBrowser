#!/usr/bin/env bash
set -euo pipefail

if [ $# -ne 1 ]; then
    echo "usage: $0 <ublock-version>  (e.g. 1.77.4)" >&2
    exit 1
fi

version="$1"
root="$(cd "$(dirname "$0")/.." && pwd)"
dest="$root/app/src/main/assets/extensions/ublock"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

gh release download "$version" --repo gorhill/uBlock --pattern '*.firefox.signed.xpi' --dir "$tmp"

rm -rf "$dest"
mkdir -p "$dest"
unzip -q "$tmp"/*.xpi -d "$dest"

grep -q '"uBlock0@raymondhill.net"' "$dest/manifest.json"
echo "uBlock Origin $version installed into $dest"
