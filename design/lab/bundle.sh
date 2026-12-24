#!/usr/bin/env bash
# Put the picks page in one file, with its styles and fonts inside, so it opens on a phone: design/lab/bundle.sh OUT.html [page.html]
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
python3 - "$here" "${1:?usage: bundle.sh OUT.html [page.html]}" "${2:-index.html}" <<'PY'
import base64,os,re,sys
here,out,page=sys.argv[1:]
css=open(os.path.join(here,'base.css')).read()
def font(m):
    f=os.path.normpath(os.path.join(here,m[1])); return 'url("data:font/ttf;base64,'+base64.b64encode(open(f,'rb').read()).decode()+'")'
css=re.sub(r'url\("([^"]+\.ttf)"\)',font,css)
html=open(os.path.join(here,page)).read(); link='<link rel="stylesheet" href="base.css">'
if html.count(link)!=1: sys.exit(page+' does not link base.css')
open(out,'w').write(html.replace(link,'<style>'+css+'</style>'))
PY
echo "$1 ($(( $(wc -c < "$1") / 1024 )) KB)"
