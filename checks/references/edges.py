"""Truth for `ktlint boundaries --edges`, built from Facts.java output (javac + Kotlin PSI).
usage: edges.py ROOT ORACLE_DIR            -> ORACLE_DIR/edges.tsv, plus the check against Gradle's compile classpath"""
import sys,re,collections
root,o=sys.argv[1].rstrip('/')+'/',sys.argv[2]
mods=sorted(((d,m) for m,d in (l.split('\t') for l in open(o+'/modules.tsv').read().split('\n') if l)),key=lambda x:-len(x[0]))
def module(p):
    for d,m in mods:
        if p.startswith(d+'/'): return m if p[len(d)+1:].startswith('src/main/') else None
F={}
for l in open(o+'/facts.tsv',encoding='utf8'):
    k,p,*r=l.rstrip('\n').split('\t'); 
    if k=='F':
        p2=p[len(root):]; m=module(p2); cur=None
        if m: cur=F[p2]=dict(m=m,p=r[0],D=set(),L=set(),N=set(),I=[],U={},S={},Q={})
        continue
    if not cur: continue
    if k in'DLN': cur[k].add(r[0])
    elif k=='I': cur['I'].append((int(r[0]),r[1],r[2]=='1',r[3]=='1',r[4]))
    elif k in'US': cur[k].setdefault(r[1],int(r[0]))
    elif re.fullmatch(r'(?!_*[A-Z])[\w$]+(\.(?!_*[A-Z])[\w$]+)+\._*[A-Z][\w$]*',r[1]): cur['Q'].setdefault((int(r[0]),r[1]),1)
idx=collections.defaultdict(set); pk=set()
for f in F.values():
    pk.add(f['p'])
    for n in f['D']: idx[(f['p']+'.' if f['p'] else '')+n].add(f['m'])
cap=lambda x:bool(re.match('_*[A-Z]',x))
def res(n):
    q=n.split('.')
    for k in range(len(q),0,-1):
        t=idx.get('.'.join(q[:k]))
        if t: return '|'.join(sorted(t))
def known(n):
    q=n.split('.'); return any('.'.join(q[:k]) in pk for k in range(1,len(q)))
def target(n): return res(n) or ('UNRESOLVED' if known(n) else 'EXTERNAL')
ROOTS=set('java javax jakarta kotlin kotlinx com org io net'.split())
E=set(); opt=set()
for p,f in F.items():
    expl={(a or n.split('.')[-1]) for _,n,s,_,a in f['I'] if not s}; own=f['p']+'.' if f['p'] else ''
    def add(t,k,l,n): E.add((f['m'],t,k,p,str(l),n))
    for l,n,s,st,a in f['I']:
        if not s: add(target(n),'import',l,n)
        elif res(n): add(res(n),'wildcard',l,n)
        elif n in pk:
            for src in 'US':
                for x in f[src]:
                    if p.endswith('.java') and not cap(x): continue # Java cannot import Kotlin functions
                    if n+'.'+x in idx and x not in expl and x not in f['L'] and own+x not in idx:
                        e=(f['m'],res(n+'.'+x),'wildcard',p,str(l),n+'.'+x); (E if src=='U' else opt).add(e)
        else: add('EXTERNAL','wildcard',l,n+'.*')
    for l,n in f['Q']:
        t=target(n)
        if t!='EXTERNAL' and t!='UNRESOLVED' or n.split('.')[0] in ROOTS: add(t,'qualified',l,n)
    for x,l in f['U'].items():
        if cap(x) and x not in expl and x not in f['L'] and x not in f['N'] and own+x in idx and f['m'] not in idx[own+x]: add('|'.join(sorted(idx[own+x])),'same-package',l,own+x)
w=lambda n,s:open(o+'/'+n,'w').write(''.join('\t'.join(e)+'\n' for e in sorted(s)))
w('edges.tsv',E); w('edges-optional.tsv',opt-E)
print('files',len(F),'keys',len(idx),'ambiguous',sum(len(v)>1 for v in idx.values()),'edges',len(E),collections.Counter(e[2] for e in E),collections.Counter(e[1] for e in E if e[1].isupper()))
# The code compiles, so each resolved edge must be on the compile classpath.
cl={m:{m} for _,m in mods}
for l in open(o+'/closure.tsv'):
    a,b,_=l.split('\t'); cl[a].add(b)
bad=[e for e in sorted(E) if not e[1].isupper() and not set(e[1].split('|'))&cl[e[0]]]
print('outside the classpath',len(bad),collections.Counter((e[0],e[1],e[2]) for e in bad).most_common(20)); [print(' ',*e[2:]) for e in bad[:15]]
