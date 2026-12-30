"""How many pixels to a block each model's textures come out at, as it stands in the world (7.1: the owner's ruler is Emma: "her entire base model is a great example of pixel consistency").
    python3 tools/pixels.py [follower ...]      each follower's: the middle, the finest and the coarsest, by area; every texture that's off by more than half, with how many times finer than its own model it is"""
import json, os, sys, collections
import numpy as np
from PIL import Image
R = 'out_p2/BlackMarket_RP/assets/bm/'; _T = {}; _M = {}
def tex(t):
    t = t.split(':')[-1]
    if t not in _T:
        f = R + 'textures/' + t + '.png'
        if not os.path.exists(f): _T[t] = None
        else:
            w, h = Image.open(f).size; a = f + '.mcmeta'
            if os.path.exists(a) and h > w and h % w == 0: h = w
            _T[t] = (w, h)
    return _T[t]
def model(m):
    m = m.split(':')[-1].replace('item/', '')
    if m not in _M: _M[m] = json.load(open(f'{R}models/item/{m}.json')) if os.path.exists(f'{R}models/item/{m}.json') else {}
    return _M[m]
def faces(m, k=1.0):
    """(texture, pixels to a block, area in blocks) for each face; k: the display's own size"""
    j = model(m); T = j.get('textures', {}); ts = j.get('texture_size'); f = (j.get('display', {}).get('fixed', {}).get('scale') or [1])[0]
    for e in j.get('elements', []):
        d = [abs(b - a) for a, b in zip(e['from'], e['to'])]
        for n, q in e.get('faces', {}).items():
            t = q.get('texture', '')
            while t.startswith('#'): t = T.get(t[1:], '')
            w = tex(t) if t.startswith('bm') else None
            if not w: continue
            a, b = {'n': (0, 1), 's': (0, 1), 'e': (2, 1), 'w': (2, 1), 'u': (0, 2), 'd': (0, 2)}[n[0]]; a, b = d[a], d[b]
            if q.get('rotation', 0) % 180: a, b = b, a
            u = q.get('uv') or [0, 0, a, b]; pu, pv = abs(u[2] - u[0]) * w[0] / 16, abs(u[3] - u[1]) * w[1] / 16
            if a > .05 and b > .05: yield t.split('/')[-1], pu / (a / 16 * f * k), pv / (b / 16 * f * k), a * b * (f * k / 16) ** 2, a * f * k / 16, b * f * k / 16
def mid(l):
    l = sorted(l); s = sum(w for _, w in l); c = 0
    for v, w in l:
        c += w
        if c >= s / 2: return v
    return 0
def main():
    dex = json.load(open('mod/gen/assets/bmcompanion/dex.json')); want = sys.argv[1:]
    for x in dex:
        if want and x['k'] not in want: continue
        by = collections.defaultdict(list); al = []
        for p in x['p']:
            k = abs(p['s'][0])
            for t, u, v, ar, *_ in faces(p['m'], k):
                if u > .6 and v > .6: by[t].append(((u * v) ** .5, ar)); al.append(((u * v) ** .5, ar))
        if not al: continue
        m = mid(al); al.sort(); s = sum(w for _, w in al); off = sum(w for v, w in al if not m / 1.5 < v < m * 1.5) / s
        print(f"{x['k']:13s} mid {m:5.1f}  off {off * 100:3.0f}%  ", ' '.join(f'{t}:{mid(l):.0f}' for t, l in sorted(by.items(), key=lambda q: -mid(q[1])) if not m / 1.5 < mid(l) < m * 1.5)[:230 if not want else 1500])
if __name__ == '__main__': main()
