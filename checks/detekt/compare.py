import collections,os,sys,xml.etree.ElementTree as E
ROOT=os.path.abspath('fixtures')+'/'
def read(p): return collections.Counter((e.get('source'),f.get('name'),e.get('line'),e.get('column'),e.get('severity'),e.get('message').replace(ROOT,'@ROOT@/')) for f in E.parse(p).getroot() for e in f)
a,b=read(sys.argv[1]),read(sys.argv[2]); missed,extra=a-b,b-a
print('detekt',sum(a.values()),'blood-lint',sum(b.values()),'missed',sum(missed.values()),'extra',sum(extra.values()))
for t,c in(('-',missed),('+',extra)):
    for k in sorted(c)[:20]: print(t,*k)
sys.exit(a!=b)
