#!/usr/bin/env bash
# Screenshot the component page: design/lab/shoot.sh OUT_DIR
# Writes dark, light, scrolled and narrow PNGs. HEIGHT raises the window height when the page grows.
set -euo pipefail
out="${1:?usage: shoot.sh OUT_DIR}"; mkdir -p "$out"; here="$(cd "$(dirname "$0")" && pwd)"
chrome=("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --disable-gpu --allow-file-access-from-files --user-data-dir="$out/.chrome" --hide-scrollbars --virtual-time-budget=2500)
if ! "${chrome[@]}" --dump-dom "file://$here/index.html" 2>/dev/null | grep -q 'class="mi'; then
  echo "The page drew no components: its script failed" >&2; exit 1
fi
shot() { "${chrome[@]}" --window-size="$2" --screenshot="$out/$1.png" "file://$here/index.html?$3" >/dev/null 2>&1; echo "$out/$1.png"; }
shot dark "1440,${HEIGHT:-2600}" ""
shot light "1440,${HEIGHT:-2600}" "light=1"
shot scrolled "1440,${HEIGHT:-2600}" "scroll=70"
shot narrow "500,4200" ""
