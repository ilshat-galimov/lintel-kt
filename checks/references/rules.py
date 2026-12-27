"""Second implementation of the rule semantics, over the edges. usage: rules.py RULES.yml EDGES.tsv MODULES.tsv -> baseline-style lines"""
import sys,re,yaml
def rx(p,sep):
    out=[]
    segs=p.strip(sep).split(sep)
    tail=segs[-1]=='**'
    if tail: segs=segs[:-1]
    b=re.escape(sep).join(re.escape(s).replace(r'\*','[^'+re.escape(sep)+']*') for s in segs)
    return re.compile(b+('('+re.escape(sep)+'.*)?' if tail else '')+r'\Z')
c=yaml.safe_load(open(sys.argv[1])); mods=[l.split('\t')[0] for l in open(sys.argv[3])]
kinds={'imports':('import','wildcard'),'qualified-names':('qualified',),'same-package':('same-package',)}
on={k for x in c.get('checks',['imports']) for k in kinds[x]}
R=[]
for n,r in c['rules'].items():
    g=lambda k,s:[rx(p,s) for p in r[k]] if k in r else None
    R.append((n,g('from',':'),g('allowModules',':'),g('denyModules',':'),g('allowPackages','.'),g('denyPackages','.'),g('except','.') or []))
    for k in('from','allowModules','denyModules'):
        for p in r.get(k,[]): assert any(rx(p,':').match(m[1:]) for m in mods),(n,p)
hit=lambda ps,s:any(p.match(s) for p in ps)
def hitn(ps,n):
    m=re.match(r'(?:(?!_*[A-Z])[^.]+\.)*_*[A-Z][^.]*',n)
    return hit(ps,n) or bool(m) and hit(ps,m[0])
out=set()
for l in open(sys.argv[2]):
    f,t,k,p,ln,n=l.rstrip('\n').split('\t')
    if k not in on: continue
    ext=t=='EXTERNAL'; ts=[] if t in('EXTERNAL','UNRESOLVED') else [x[1:] for x in t.split('|')]
    for id,fr,am,dm,ap,dp,ex in R:
        if not hit(fr,f[1:]) or hitn(ex,n): continue
        bad=False
        if ts and f[1:] not in ts:
            bad|= dm is not None and all(hit(dm,x) for x in ts)
            bad|= am is not None and not any(hit(am,x) for x in ts)
        bad|= ext and ap is not None and not hitn(ap,n)
        bad|= dp is not None and hitn(dp,n)
        if bad: out.add((id,p,n))
for o in sorted(out): print('\t'.join(o))
