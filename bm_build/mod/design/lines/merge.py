import re,os,sys
S='/tmp/claude-0/s/548808040143/scratchpad/lines/'; D='/home/user/main/bm_build/mod/src/main/resources/data/bmcompanion/'
who=sys.argv[1:] ; N=0
def keys(sec): return [l.split(':')[0] for l in sec.split('\n') if ':' in l and not l.startswith('#')]
def sect(t,w):
    m=re.search(r'^@'+w+r'[ \t]*\n(.*?)(?=^@|\Z)',t,re.S|re.M); return m
ref='omega'; miss={}
for w in who:
    cur=None; secs={}
    for l in open(S+w+'.txt'):
        l=l.rstrip('\n')
        if re.fullmatch(r'\[\w+\]',l): cur=l[1:-1]; secs[cur]=[]
        elif l.strip(): secs[cur].append(l)
    for f,ls in secs.items():
        if f=='rows':
            for l in ls:
                k,v=l.split(': ',1); p=D+k+'.txt'; t=open(p).read(); t=re.sub(r'^'+w+r' \|.*\n','',t,flags=re.M).rstrip('\n')+f'\n{w} | {v}\n'; open(p,'w').write(t)
            continue
        fn='hearts_2' if f=='hearts' else f; p=D+fn+'.txt'; t=open(p).read(); body='\n'.join(ls)+'\n'; m=sect(t,w)
        if m: t=t[:m.start()]+t[m.end():]
        t=t.rstrip('\n')+f'\n\n@{w}\n'+body if f=='hearts' else t.rstrip('\n')+f'\n@{w}\n'+body
        open(p,'w').write(t); N+=len(ls)
        om=sect(t,ref)
        if om and f not in('hearts','belongings','furnish_own','furnish_own2'):
            d=set(keys(om.group(1)))-set(keys(body)); 
            if d: miss.setdefault(w,[]).append((f,sorted(d)))
    allf={os.path.basename(x)[:-4] for x in os.listdir(D)}
print(N); [print(w,v) for w,v in miss.items()]
