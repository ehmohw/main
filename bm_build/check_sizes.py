"""(3.5u) A follower with a size toggle must play EVERY pose at the size chosen: any function of its rig that sets a scale has to start by
handing over to its twin (compsize). Run on the built pack: python3 check_sizes.py -> 0 errors."""
import glob, os, re, sys
F = os.path.join(os.environ.get('BM_OUT', 'out_p2'), 'BlackMarket_DP/data/bm/function/')
SW = {}
for f in glob.glob(F + '*/csz/on.mcfunction'):
    m = re.match(r'tag @s add (bm\.\w+)', open(f).read()); SW[f[len(F):].split('/')[0]] = m[1]
bad = n = 0
def look(q, tag):
    global bad, n
    if os.path.isdir(q): return
    t = open(q).read(); n += 1
    if 'transformation:' in t and f'tag={tag}] run return run function bm:cs/' not in t.split('\n')[0]: bad += 1; print('ERROR no twin:', q[len(F):])
for p, tag in SW.items():
    for q in glob.glob(f'{F}{p}/pose/*') + glob.glob(f'{F}{p}/fid/p*'): look(q, tag)
for d in glob.glob(F + 'cs/life/*'):
    for q in glob.glob(f'{F}life/{os.path.basename(d)}/*/t[0-9]*'): look(q, 'bm.lfz')
print(f'sizes: {len(SW)} followers, {n} poses checked, {bad} errors'); sys.exit(bad > 0)
