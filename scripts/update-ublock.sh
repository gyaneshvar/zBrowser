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

staged="$tmp/ublock"
mkdir -p "$staged"
unzip -q "$tmp"/*.xpi -d "$staged"

python3 - "$staged/assets/assets.json" <<'PY'
import json, sys

path = sys.argv[1]
keep = {
    "ublock-filters", "ublock-badware", "ublock-privacy", "ublock-unbreak",
    "ublock-quick-fixes", "easylist", "easyprivacy",
}
with open(path) as f:
    assets = json.load(f)
for key, asset in assets.items():
    if asset.get("content") == "filters" and "off" not in asset and key not in keep:
        asset["off"] = True
with open(path, "w") as f:
    json.dump(assets, f, indent="\t", ensure_ascii=False)
    f.write("\n")
PY

sed -i.bak -e 's/^    autoUpdate: true,$/    autoUpdate: false,/' -e 's/^    selfieDelayInSeconds: 53,$/    selfieDelayInSeconds: 86400,/' "$staged/js/background.js"
rm "$staged/js/background.js.bak"
grep -q '^    autoUpdate: false,$' "$staged/js/background.js"
grep -q '^    selfieDelayInSeconds: 86400,$' "$staged/js/background.js"

grep -q '"uBlock0@raymondhill.net"' "$staged/manifest.json"
rm -rf "$dest"
mv "$staged" "$dest"
echo "uBlock Origin $version installed into $dest"
