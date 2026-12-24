"""Adds imports to a Kotlin file, sorted:  v2/tools/addimport.py FILE package.Name…   For the names imports.py can't decide on."""
import re,sys
p=sys.argv[1]; s=open(p).read()
m=re.search(r'(?m)^import (?:.*\n(?:import .*\n)*)',s)
have=set(m.group(0).splitlines())|{'import '+i for i in sys.argv[2:]}
open(p,'w').write(s[:m.start()]+'\n'.join(sorted(have))+'\n'+s[m.end():])
