"""Fixes the imports of Kotlin files from an index of the imports and declarations in Weave 2 and Northstar.
usage: v2/tools/imports.py FILE...   Prefers Weave 2 over the old Weave. Names it can't decide on are printed."""
import re,sys,glob,os,collections
ROOT=os.path.abspath(os.path.join(os.path.dirname(__file__),'..','..')); W=ROOT+'/v2'; N=ROOT+'/../northstar/android'
files=glob.glob(W+'/**/src/**/*.kt',recursive=True)+glob.glob(N+'/**/src/**/*.kt',recursive=True)
idx=collections.defaultdict(collections.Counter); pk=collections.defaultdict(set); ext=set()
EXTRA='''androidx.compose.ui.draw.drawBehind androidx.compose.animation.ContentTransform androidx.compose.animation.slideInHorizontally
androidx.compose.animation.slideOutHorizontally androidx.compose.animation.core.CubicBezierEasing androidx.compose.ui.unit.IntOffset androidx.compose.ui.text.AnnotatedString
androidx.compose.ui.semantics.selected androidx.compose.ui.semantics.CustomAccessibilityAction androidx.compose.ui.semantics.customActions androidx.compose.ui.platform.LocalUriHandler
androidx.compose.foundation.layout.offset androidx.compose.foundation.lazy.items androidx.compose.ui.text.font.FontStyle androidx.compose.runtime.snapshotFlow androidx.compose.foundation.text.input.TextFieldState
androidx.compose.foundation.Canvas androidx.compose.runtime.mutableStateMapOf androidx.compose.ui.semantics.progressBarRangeInfo java.util.UUID
androidx.compose.ui.platform.LocalView androidx.compose.foundation.layout.safeDrawingPadding androidx.compose.ui.semantics.contentType'''.split()
def parse(p):
    s=open(p).read()
    m=re.match(r'(?s)((?:@file[^\n]*\n)*package ([\w.]+)[^\n]*\n)(.*?)(?=^(?!import |\s*$))',s,re.M)
    if not m: return None
    return s,m.group(1),m.group(2),[l[7:].strip() for l in m.group(3).splitlines() if l.startswith('import ')],s[m.end():]
for f in files:
    r=parse(f)
    if not r: continue
    s,h,pkg,imps,body=r
    for i in imps:
        if not i.endswith('*') and ' as ' not in i and 'junit' not in i: idx[i.split('.')[-1]][i]+=1
    for m in re.finditer(r'^(?:@\w+(?:\([^)]*\))? )*(?:public |internal |const |data |sealed |enum |value |abstract |open |suspend |inline |operator |expect |actual )*(?:fun(?: <[^>]*>)? (?:[\w<>.?*, ]+\.)?|class |object |interface |val (?:[\w<>]+\.)?|var (?:[\w<>]+\.)?|typealias )(`?\w+)',body,re.M):
        n=m.group(1); pk[pkg].add(n)
        if re.search(r'va[lr] [\w<>]+\.`?\w+$',m.group(0)): ext.add(n)
        if 'private' not in m.group(0): idx[n][pkg+'.'+n]+=1
for i in EXTRA: idx[i.split('.')[-1]][i]+=1
for i in ('getValue','setValue'): idx.pop(i,None)
DEMO='weave2.demo'
PROPS={'dp','sp','em','code','luminance','nativeCanvas','asExecutor'}
SEM={'contentDescription','stateDescription','liveRegion','role','paneTitle','customActions','selected','progressBarRangeInfo','contentType'}
SCOPE={'map','filter','coerceAtLeast','coerceAtMost','coerceIn','combine','weight','align','matchParentSize','item','stickyHeader','size','width','height','it','row','column','close','copy','text','text2','first','last','let'}
for p in sys.argv[1:]:
    r=parse(p)
    if not r: print(os.path.basename(p),'skipped: it does not start with its package'); continue
    s,h,pkg,imps,body=r
    # Strings and comments in one go: "*/*" is no comment, and a quote in a comment opens no string. Of a string only its ${...} stay.
    code=re.sub(r'"(?:\\.|[^"\\])*"|//[^\n]*|(?s:/\*.*?\*/)',lambda m:'' if m.group(0)[0]=='/' else ' '+' '.join(a or b for a,b in re.findall(r'\$\{([^}]*)\}|\$(\w+)',m.group(0))),body)
    doc=body
    keep={i for i in imps if i.endswith('*') or i.split('.')[-1] in('getValue','setValue','provideDelegate') or re.search(r'(?<!\w)'+re.escape(i.split(' as ')[-1] if ' as ' in i else i.split('.')[-1])+r'\b',doc)}
    if re.search(r'\bby (?!lazy)',code): keep|={'androidx.compose.runtime.getValue'}
    if re.search(r'\bvar \w+(?:: [^=\n]+)? by ',code): keep|={'androidx.compose.runtime.setValue'}
    have={(i.split(' as ')[-1] if ' as ' in i else i.split('.')[-1]) for i in keep}
    names=set(re.findall(r'(?<![\w.])([A-Z]\w+)',code))|set(re.findall(r'(?<![\w])([a-z]\w+)(?=\s*[({<])',code))|set(re.findall(r'\.([a-z]\w*)(?=\s*[({<])',code))|(set(re.findall(r'\.([a-z]\w*)\b',code))&PROPS)|(set(re.findall(r'(?<![\w.])([a-z]\w+)(?= \+?= )',code))&SEM)|(set(re.findall(r'\.([a-z]\w*)\b',code))&ext)|set(re.findall(r'WindowInsets\.([a-z]\w*)',code))
    called=set(re.findall(r'\b(?:val|var) (\w+) = \1\(',code)) # `val nav = nav()`: a local, and a function
    local=set(re.findall(r'\b(?:val|var|fun|class|object|interface)(?: <[^>]*>)?\s+(?:[\w<>?]+\.)?(\w+)',code))|set(re.findall(r'(\w+)\s*:\s',code))
    local-=called
    for n in sorted(names):
        if n in have or n in pk[pkg] or n not in idx: continue
        if n[0].islower() and (n in SCOPE and n not in('size','width','height','text') or n in local): continue
        if n in local and n[0].isupper(): continue
        c=[k for k in idx[n] if not k.startswith(pkg+'.'+n) and (DEMO not in k or DEMO in pkg)]
        if n[0].islower() and n not in PROPS|SEM and not (re.search(r'\.'+n+r'\b',code) or re.search(r'(?<![\w.])'+n+r'\s*[({<]',code)): continue
        new=[k for k in c if k.startswith('com.muthukumar.weave2')]
        old=[k for k in c if not k.startswith('com.muthukumar.weave.')]
        c=new or old or c
        c=[k for k in c if not k.startswith('android.')] or c # Compose's Canvas, not Android's
        if len(c)>1:
            t=sorted(c,key=lambda k:-idx[n][k]); 
            if idx[n][t[0]]>=4*idx[n][t[1]]: c=t[:1]
        if len(c)==1: keep.add(c[0])
        elif c: print(os.path.basename(p),'?',n,c)
    open(p,'w').write(h+'\n'+''.join('import '+i+'\n' for i in sorted(keep))+'\n'+body.lstrip('\n'))
