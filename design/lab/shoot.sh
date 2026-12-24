#!/usr/bin/env bash
# Screenshot the component page, one PNG per section: design/lab/shoot.sh OUT_DIR [section ...]
# With no section it shoots all of them. LIGHT=1 for light, WIDTH=500 for a narrow window, HEIGHT to raise the window.
set -euo pipefail
out="${1:?usage: shoot.sh OUT_DIR [section ...]}"; shift; mkdir -p "$out"; here="$(cd "$(dirname "$0")" && pwd)"
chrome=("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --disable-gpu --allow-file-access-from-files --user-data-dir="$out/.chrome" --hide-scrollbars --virtual-time-budget=2500)
all="$("${chrome[@]}" --dump-dom "file://$here/index.html" 2>/dev/null | grep -oE '<section id="[a-z]+"' | cut -d'"' -f2 | sort -u || true)"
[[ -n "$all" ]] || { echo "The page drew no components: its script failed" >&2; exit 1; }
for s in "$@"; do grep -qx -- "$s" <<<"$all" || { echo "No section \"$s\". There are: "$all >&2; exit 1; }; done
for s in ${@:-$all}; do
  f="$out/$s${LIGHT:+-light}${WIDTH:+-$WIDTH}.png"
  "${chrome[@]}" --window-size="${WIDTH:-1440},${HEIGHT:-900}" --screenshot="$f" "file://$here/index.html?only=$s${LIGHT:+&light=1}" >/dev/null 2>&1; echo "$f"
done
