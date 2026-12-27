import subprocess,os,collections,xml.etree.ElementTree as E,sys
W=os.path.abspath(sys.argv[1]); os.chdir(W)
def r(p):
    c=collections.Counter()
    if not os.path.exists(p): return None
    for f in E.parse(p).getroot():
        n=f.get('name').replace(W+'/','')
        for e in f: c[(e.get('source'),n,e.get('line'),e.get('column'),e.get('message'))]+=1
    return c
import glob
mods=sorted({x.split('/reports/')[0] for x in glob.glob('**/reports/detekt/detekt.xml',recursive=True)+glob.glob('**/reports/bloodLint/bloodLint.xml',recursive=True)})
ok=t=0
for m in mods:
    a,b=r(m+'/reports/detekt/detekt.xml'),r(m+'/reports/bloodLint/bloodLint.xml')
    if a==b: ok+=1; t+=sum(a.values())
    else: print('DIFF',m,a and sum(a.values()),b and sum(b.values()), list((a or b)-(b if a and b else collections.Counter()))[:3])
print('modules',len(mods),'identical',ok,'findings',t)
sys.exit(ok!=len(mods) or not mods)
