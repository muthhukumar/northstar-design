#!/usr/bin/env bash
# Click through design/lab/index.html in headless Chrome and check that every control works
# and that nothing is wider than a 360 px phone. Prints each failure and exits 1 if there is one.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
test_page="$here/.check.html"; trap 'rm -rf "$tmp" "$test_page"' EXIT
python3 - "$here/index.html" "$test_page" <<'PY'
import sys
s=open(sys.argv[1]).read()
t=r'''<script>addEventListener('load',async()=>{const bad=[],ok=(c,m)=>{if(!c)bad.push(m)},$=(q,r=document)=>r.querySelector(q),$$=(q,r=document)=>[...r.querySelectorAll(q)],wait=ms=>new Promise(r=>setTimeout(r,ms))
await document.fonts.ready;ok(document.fonts.check('15px Geist'),'Geist did not load')
const keys=[...new Set($$('[data-pick]').map(b=>b.dataset.pick))];ok(keys.length===1&&keys[0]==='menu','only the menu is open, got '+keys)
const lum=c=>{const v=c.match(/[\d.]+/g).slice(0,3).map(x=>{x/=255;return x<=.03928?x/12.92:((x+.055)/1.055)**2.4});return .2126*v[0]+.7152*v[1]+.0722*v[2]},con=(a,b)=>{a=lum(a);b=lum(b);return(Math.max(a,b)+.05)/(Math.min(a,b)+.05)}
for(const l of[false,true]){if(l)$('[data-mode=light]').click();const p=document.createElement('i');p.style.color='var(--acc)';document.body.append(p);const r=con(getComputedStyle(p).color,getComputedStyle(document.body).backgroundColor);p.remove();ok(r>=4.5,'gold reads at only '+r.toFixed(2)+(l?' in light':''));if(l)$('[data-mode=light]').click()}
for(const k of keys)for(const{dataset:{v}}of $$(`[data-pick="${k}"]`)){$(`[data-pick="${k}"][data-v="${v}"]`).click();const on=$$(`[data-pick="${k}"][aria-checked=true]`);ok(on.length===1&&on[0].dataset.v===v,k+' pick '+v);ok($('.out').textContent.includes($('b',on[0]).textContent),k+' missing from the picks line');const w=$('.whole .ph');ok(w.scrollWidth<=w.clientWidth,'the whole screen is too narrow with '+k+' '+v)}
// nothing you tap is under 44 px high, and nothing sticks out of its phone
for(const b of $$('.stage button,.whole button')){const r=b.getBoundingClientRect();if(b.closest('.it:not(.on) .acs'))continue;ok(r.height>=43.5||b.matches('.d1 .act'),(b.textContent.trim()||b.getAttribute('aria-label'))+' is only '+r.height+' px high ('+b.className+')')}
for(const e of $$('.ph .m,.ph .v,.ph h4,.ph .btn,.ph .op,.ph .mi>span:not(.lr2),.ph [role=tab],.ph .act,.ph .blk')){if(e.closest('.sc'))continue;const p=e.closest('.ph').getBoundingClientRect(),r=e.getBoundingClientRect();ok(r.left>=p.left-1&&r.right<=p.right+1,'"'+e.textContent.trim()+'" sticks out ('+e.closest('.ph').className+')');ok(e.scrollWidth<=e.clientWidth+1||getComputedStyle(e).display==='inline','"'+e.textContent.trim()+'" is cut ('+e.closest('.ph').className+')')}
for(const l of $$('.stage [data-open]')){const p=l.parentElement.querySelector('.ph');l.click();ok(p.classList.contains('shut')&&l.textContent==='Open it','closes');l.click();ok(!p.classList.contains('shut'),'opens again')}
// Thread: press the dots, slide to an action, let go. Then the same by tapping, by keyboard, and by letting go outside.
const ptr=(e,n,x,y)=>e.dispatchEvent(new PointerEvent(n,{bubbles:true,cancelable:true,clientX:x,clientY:y}))
for(const p of $$('.stage .th')){const g=$('[data-grip]',p),m=$('.mn',p),it=$$('.mi',m),mid=e=>{const r=e.getBoundingClientRect();return[r.left+r.width/2,r.top+r.height/2]},c=p.className,cur=()=>it.findIndex(x=>x.classList.contains('cur')),isShut=()=>p.classList.contains('shut');for(const n of[p,m,...it])n.style.transition='none'
ptr(g,'pointerdown',...mid(g));ptr(g,'pointerup',...mid(g));ok(isShut(),c+' the dots close it')
ptr(g,'pointerdown',...mid(g));ok(!isShut(),c+' the dots open it');for(const k of[0,2,1]){ptr(g,'pointermove',...mid(it[k]));ok(cur()===k&&m.style.getPropertyValue('--at')===''+k,c+' the star is not on action '+k+' but '+cur())}
ptr(g,'pointerup',...mid(it[1]));await wait(700);ok(isShut()&&cur()===-1,c+' letting go chooses')
ptr(g,'pointerdown',...mid(g));ptr(g,'pointermove',...mid(it[2]));ptr(g,'pointermove',mid(g)[0],mid(it[3])[1]+90);ok(cur()===-1,c+' the star hangs again outside');ptr(g,'pointerup',mid(g)[0],mid(it[3])[1]+90);await wait(400);ok(!isShut(),c+' letting go outside chooses nothing')
ptr(it[3],'pointerdown',...mid(it[3]));ok(cur()===3,c+' a tap moves the star');ptr(it[3],'pointerup',...mid(it[3]));await wait(700);ok(isShut(),c+' a tap chooses');$('[data-tog]',p).click();ok(!isShut(),c+' the keyboard opens it');it[0].click();await wait(700);ok(isShut(),c+' the keyboard chooses');$('[data-tog]',p).click()}
{const i=$$('.stage .rw .it');$('.t',i[3]).click();ok(i[3].classList.contains('on')&&!i[1].classList.contains('on'),'another row opens in place')}
// floating glass must stay readable where there is no blur (Android 8 to 11): never thinner than 80%
for(const l of[false,true]){document.documentElement.classList.toggle('light',l);for(const n of $$('.flt')){const a=(getComputedStyle(n).backgroundImage.split('linear-gradient').pop().match(/rgba\([^)]*\)/g)||[]).map(x=>+x.split(',').pop().slice(0,-1));ok(a.length&&Math.min(...a)>=.8,n.className+' is too thin to read over a list: '+a)}for(const n of $$('.tools,.t2 .mn'))ok(n.classList.contains('flt'),n.className+' floats but is not floating glass')}document.documentElement.classList.remove('light')
for(const m of['light']){const b=$(`[data-mode=${m}]`);b.click();ok(b.getAttribute('aria-pressed')==='true'&&document.documentElement.classList.contains(m),m)}
$('[data-reset]').click();ok($('.out').textContent.includes('Star Old gold · Plain row Leader')&&$('.out').textContent.includes('Thread not picked yet'),'reset')
const de=document.documentElement;ok(de.scrollWidth<=de.clientWidth,'wider than the '+de.clientWidth+' px screen: '+$$('body *').filter(e=>e.getBoundingClientRect().right>de.clientWidth+1).slice(0,5).map(e=>e.className||e.tagName))
const r=document.createElement('pre');r.id='result';r.textContent=bad.length?'FAIL '+[...new Set(bad)].join(' | '):'PASS at '+de.clientWidth+' px';document.body.append(r);if(parent!==window)parent.postMessage(r.textContent,'*')})</script>'''
open(sys.argv[2],'w').write(s.replace('</body>',t+'</body>'))
PY
cat > "$tmp/host.html" <<H
<body><script>const f=document.createElement('iframe');f.style='width:360px;height:800px;border:0';addEventListener('message',e=>{const p=document.createElement('pre');p.textContent='RESULT '+e.data;document.body.append(p)});f.src='file://$test_page';document.body.append(f)</script></body>
H
run() { "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --disable-gpu --allow-file-access-from-files --user-data-dir="$tmp/chrome" --window-size=1440,1000 --virtual-time-budget=40000 --dump-dom "$1" 2>/dev/null; }
wide="$(run "file://$test_page" | grep -oE '(PASS|FAIL) [^<]*' | tail -1 || true)"
phone="$(run "file://$tmp/host.html" | grep -oE 'RESULT [^<]*' | tail -1 || true)"
echo "desktop: ${wide:-no result}"; echo "phone:   ${phone:-no result}"
[[ "$wide" == PASS* && "$phone" == "RESULT PASS"* ]]
