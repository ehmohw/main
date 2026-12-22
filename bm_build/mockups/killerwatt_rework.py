"""KillerWatt, second drafts: a Minecraft mob - whole blocks, one texture pixel to one model pixel, symmetrical lightning tendrils."""
import sys, os, math, random
sys.path.insert(0, '.'); sys.path.insert(0, 'tools')
import numpy as np
from PIL import Image
import render as R
S = os.path.dirname(os.path.abspath(__file__)); OUT = S + '/rp/assets/kd/textures/block'
H = lambda c: tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))
PAL = {'g': ['#1d6b34', '#2a8a40', '#37a84a', '#4cc457', '#7be36f'], 'd': ['#0c3a2a', '#114c36', '#176044', '#1f7753', '#2f9468'], 'l': ['#55a30e', '#6cc016', '#84d820', '#9dec3a', '#c4fa72'],
       'y': ['#b98a08', '#dcae10', '#f6d322', '#ffe95a', '#fffbc0']}
N = [0]
def tex(w, h, pal, art=None, seed=None, flat=False):
    """one face, w x h pixels: patches of the palette's middle tones, a lit top edge, a dark foot, then its own art over it"""
    N[0] += 1; r = random.Random(seed if seed is not None else N[0]); w, h = max(1, round(w)), max(1, round(h)); P = [H(c) for c in PAL[pal]]
    im = Image.new('RGB', (w, h), P[2])
    if not flat:
        for _ in range(w * h // 9 + 1):
            x, y, a, b = r.randrange(w), r.randrange(h), r.choice((1, 2, 3)), r.choice((1, 2)); c = P[r.choice((1, 1, 2, 3))]
            for i in range(a):
                for j in range(b):
                    if x + i < w and y + j < h: im.putpixel((x + i, y + j), c)
    if h > 3 and w > 2:
        for x in range(w): im.putpixel((x, 0), P[3]); im.putpixel((x, h - 1), P[1])
    for (x, y, c) in art or []:
        if 0 <= x < w and 0 <= y < h: im.putpixel((x, y), H(c) if c[0] == '#' else P[int(c)])
    n = f't{N[0]}'; im.convert('RGBA').save(f'{OUT}/{n}.png'); return f'kd:block/{n}'
def rot(ax, a): return {'x': R.rx, 'y': R.ry, 'z': R.rz}[ax](math.radians(a))
class J:
    def __init__(s, sc, o=(0, 0, 0), M=np.eye(3)): s.sc, s.o, s.M = sc, np.array(o, float), M
    def at(s, o, *rs):
        M = s.M
        for r in rs: M = M @ rot(*r)
        return J(s.sc, s.o + s.M @ np.array(o, float), M)
    def box(s, a, b, pal, art=None, r=None, flat=False):
        (x1, y1, z1), (x2, y2, z2) = a, b; w, h, d = x2 - x1, y2 - y1, z2 - z1; art = art or {}
        q = {'south': ([(x1, y2, z2), (x2, y2, z2), (x2, y1, z2), (x1, y1, z2)], w, h), 'north': ([(x2, y2, z1), (x1, y2, z1), (x1, y1, z1), (x2, y1, z1)], w, h),
             'east': ([(x2, y2, z2), (x2, y2, z1), (x2, y1, z1), (x2, y1, z2)], d, h), 'west': ([(x1, y2, z1), (x1, y2, z2), (x1, y1, z2), (x1, y1, z1)], d, h),
             'up': ([(x1, y2, z1), (x2, y2, z1), (x2, y2, z2), (x1, y2, z2)], w, d), 'down': ([(x1, y1, z2), (x2, y1, z2), (x2, y1, z1), (x1, y1, z1)], w, d)}
        for n, (ps, a_, b_) in q.items():
            pts = []
            for p in ps:
                p = np.array(p, float)
                if r: o = np.array(r[2], float); p = rot(r[0], r[1]) @ (p - o) + o
                pts.append((s.o + s.M @ p) / 16)
            s.sc.faces.append((pts, [(0, 0), (16, 0), (16, 16), (0, 16)], tex(a_, b_, pal, art.get(n), flat=flat), True, None))
def grid(rows, key, ox=0, oy=0): return [(x + ox, y + oy, key[c]) for y, l in enumerate(rows) for x, c in enumerate(l) if c in key]
V = {'v': '#2a0f42', 'V': '#5a2a86', 'k': '#0a2a1e', 'D': '#1d6b34', 'L': '#7be36f', 'w': '#c8ffb0'}
FACE = grid(['..........', 'D........D', 'DD......DD', '.kDD..DDk.', '..kkDDkk..', 'v........v', 'vv.vv.vv.v', 'vVvVVvVVvv', 'vVVVVVVVVv', '.vVvVVvVv.', '..v.vv.v..'], V)
BADGE = grid(['..dddd..', '.dyyyyd.', 'dyy..dyd', 'dy.yy.dd', 'dyy...yd', '.dyyyyd.', '..dddd..'], {'d': '#2a7a2a', 'y': '#fff07a', '.': '#3f9a2a'})
def bolt(g, P, W, z, th):
    """a bolt of lightning: long strokes and short jags, each a straight bar, thinner to its tip, its middle white-hot"""
    for i in range(len(P) - 1):
        (x1, y1), (x2, y2) = P[i], P[i + 1]; L = math.hypot(x2 - x1, y2 - y1); a = math.degrees(math.atan2(y2 - y1, x2 - x1)); w = W[i]; mx, my = (x1 + x2) / 2, (y1 + y2) / 2; e = .06 * (i % 2)
        n = round(L + w * .7); m = max(1, round(w)); core = [(x, m // 2, '4' if x % 5 else '3') for x in range(n)] + [(x, 0, '3') for x in range(n)] + [(x, m - 1, '1') for x in range(n)] if m > 2 else [(x, 0, '4') for x in range(0, n, 2)]
        for q in (1,): g.box((mx - n / 2, my - m / 2, z - th / 2 - e), (mx + n / 2, my + m / 2, z + th / 2 + e), 'y', {'south': core, 'north': core}, ('z', a, (mx, my, z)), flat=True)
def kw(sc, big):
    F = J(sc); a = 1 if big else 0
    leg, hw = (17, 3.5) if big else (18, 3); t = hw + .0
    for s in (-1, 1):
        g = F.at((s * (t + .4), leg, 0), ('z', s * 2), ('x', -4 * s))
        fr = [(x, y, '#7be36f') for x, y in ((1, 2), (1, 3), (1, 4))]; w = 2 * hw
        g.box((-hw, -10, -hw), (hw, 0, hw), 'g', {'south': fr})
        torn = grid(['.#.#.##', '##.#.#.', '.#...#.'], {'#': '#37a84a'})
        g.box((-hw + .0, -leg + 3, -hw), (hw, -10, hw), 'd', {k: torn for k in ('south', 'north', 'east', 'west')})
        for y in (-9, -6): g.box((s * hw - (1 if s < 0 else 0) * 2, y, -.5), (s * hw + (1 if s > 0 else 0) * 2, y + 1, .5), 'd', None, ('z', s * 45, (s * hw, y, 0)))
        g.box((-hw, -leg, -hw), (hw, -leg + 3, hw + 2), 'd'); g.box((-hw + 1, -leg, hw + 2), (hw - 1, -leg + 2, hw + 4), 'y'); g.box((-1, -leg + 1, hw + 4), (1, -leg + 4, hw + 5), 'y')
    T = F.at((0, leg, 0)); W = 8 + 2 * a
    T.box((-5 - a, 0, -3), (5 + a, 3, 3), 'g'); crack = [(5 + a - 1, y, '#0a2a1e') for y in range(8)] + [(5 + a, y, '#0a2a1e') for y in (1, 4, 5)] + [(x, y, '#0a2a1e') for x, y in ((2, 2), (2, 3), (3, 4), (7 + 2 * a, 2), (7 + 2 * a, 3), (6 + 2 * a, 4))]
    T.box((-5 - a, 3, -3), (5 + a, 10, 3), 'd', {'south': crack}); T.box((-W + 1, 8, -3.5), (W - 1, 11, 3.5), 'd')
    b = [(x + W - 4, y, c) for x, y, c in BADGE] if False else [(x + W - 4, y + 1, c) for x, y, c in BADGE]
    T.box((-W, 11, -4), (W, 20, 4), 'l', {'south': b})
    for s in (-1, 1): T.box((s * W - 1.5, 19, -2), (s * W + 1.5, 23, 2), 'l', None, ('z', s * -22.5, (s * W, 19, 0)))
    T.box((-2, 20, -2), (2, 22, 2), 'd')
    h = T.at((0, 21.5, 0)); h.box((-5, 0, -5), (5, 11, 5), 'g', {'south': FACE})
    for s in (-1, 1):
        h.box((min(s * 5, s * 8), 4, -1), (max(s * 5, s * 8), 6, 1), 'd', None, ('z', s * 22.5, (s * 5, 5, 0))); h.box((min(s * 5, s * 7), 8, -1), (max(s * 5, s * 7), 9, 1), 'd', None, ('z', s * 45, (s * 5, 8, 0)))
    h.box((-1, 11, -3), (1, 14, 0), 'g'); h.box((-1, 13, -1), (1, 16, 2), 'g'); h.box((-1, 15, 1), (1, 17, 4), 'y')
    aw = 3 + a
    for s in (-1, 1):
        g = T.at((s * (W + aw - .0), 17.5, 0), ('z', s * (9 if big else 6)), ('x', -6 * s)); g.box((-aw - .5, -4, -aw - .5), (aw + .5, 3, aw + .5), 'g'); g.box((-aw, -11, -aw), (aw, -4, aw), 'g')
        e = g.at((0, -11, 0), ('x', -14)); e.box((-aw, -8, -aw), (aw, 0, aw), 'g', {'south': [(1, y, '#7be36f') for y in (2, 3)]})
        for y in (-2, -5): e.box((min(s * aw, s * (aw + 3)), y, -.5), (max(s * aw, s * (aw + 3)), y + 1, .5), 'd', None, ('z', s * 45, (s * aw, y, 0)))
        e.box((-aw, -11, -aw), (aw, -8, aw), 'd')
        for i in range(3): x = -aw + i * (aw * 2 - 1.5) / 2; e.box((x, -14, aw - 2), (x + 1.5, -11, aw - .5), 'd')
    k = 1.18 if big else 1.0; th = 2.5 if big else 2
    up = [(3, 12), (14, 19), (11, 23), (21, 31), (17, 34), (26, 46)]; dn = [(3, 8), (15, 6), (12, 1), (22, -5), (18, -9), (25, -leg + .5)]
    for s in (-1, 1):
        bolt(T, [(s * x * k, 12 + (y - 12) * k) for x, y in up], [5, 4, 4.5, 3, 3] if not big else [6, 5, 5, 4, 3], -5.2, th); bolt(T, [(s * x * k, y) for x, y in dn], [4.5, 4, 4, 3, 2.6] if not big else [6, 5, 5, 4, 3], -6.4, th)
        bolt(T, [(s * 14 * k, 12 + 7 * k), (s * 20 * k, 12 + 5 * k)], [2.6], -5.3, th * .9); bolt(T, [(s * 15 * k, 6), (s * 21 * k, 9)], [2.4], -6.5, th * .9)
    T.box((-4, 6, -5.5), (4, 15, -3.5), 'y')
class Sc(R.Scene):
    def _path(self, ns, kind, ext): return f'{S}/rp/assets/kd/{kind}/{ns[3:]}{ext}' if ns.startswith('kd:') else super()._path(ns, kind, ext)
w = sys.argv[1]; N[0] = 1000 * (1 + (w == 'E')); sc = Sc('out_p2/BlackMarket_RP'); kw(sc, w == 'E'); sc.player_box((2.5, 0, .6))
o = Image.new('RGB', (1680, 600))
for i, v in enumerate(((0, 4), (32, 12), (200, 12))):
    im = sc.render(v, size=600, span=6.0, center=(0, 2.1, 0)); im = im if isinstance(im, Image.Image) else Image.fromarray((np.clip(im, 0, 1) * 255).astype('uint8')); o.paste(im.convert('RGB').crop((20, 0, 580, 600)), (560 * i, 0))
o.save(f'{S}/{w}.png')
