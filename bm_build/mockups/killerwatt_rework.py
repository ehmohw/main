"""KillerWatt rework drafts, sculpted from ref/owner/kw.png. His front is +z, his right hand on the viewer's left (-x)."""
import sys, os, math, random
sys.path.insert(0, '.'); sys.path.insert(0, 'tools')
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import phase79_art as K, render as R
from phase57_art import hexc
S = os.path.dirname(os.path.abspath(__file__)); RP = S + '/rp'
os.makedirs(RP + '/assets/kd/textures/block', exist_ok=True)

def save(n, im): im.convert('RGBA').save(f'{RP}/assets/kd/textures/block/{n}.png')
def tones(base, lo, hi, seed, blot=22):
    """soft painted blotches of a lighter and darker tone, as in the painting"""
    im = Image.new('RGB', (64, 64), base); d = ImageDraw.Draw(im); r = random.Random(seed)
    for _ in range(blot):
        x, y, q = r.randint(0, 63), r.randint(0, 63), r.randint(4, 10); d.ellipse((x - q, y - q, x + q, y + q), fill=r.choice((lo, hi, base)))
    from PIL import ImageFilter
    return im.filter(ImageFilter.GaussianBlur(3))
G, GL, GD, TEAL, LIME = '#35a83f', '#5cc94f', '#1f8a43', '#14663f', '#7fd81c'
save('hide', tones(G, GD, GL, 1)); save('dark', tones(TEAL, '#0f5234', '#1f7d4b', 2)); save('lime', tones(LIME, '#6cc414', '#96e63a', 3))
save('boot', tones('#17734a', '#115a3a', '#228a5a', 4)); save('ink', Image.new('RGB', (16, 16), '#0d2f24')); save('shine', Image.new('RGB', (16, 16), '#b9f5a0'))
save('gold', tones('#ffe23a', '#f4cc1c', '#fff070', 5)); save('goldl', Image.new('RGB', (16, 16), '#fffbc8')); save('goldd', Image.new('RGB', (16, 16), '#dcae14'))
save('volt', Image.new('RGB', (16, 16), '#eaff6a'))
# the face: a smooth helm, a violet grin all jags; the slits of his eyes in the brow's shadow
f = tones(G, GD, GL, 9).resize((64, 64)); d = ImageDraw.Draw(f)
d.polygon([(4, 20), (32, 12), (60, 20), (56, 26), (32, 19), (8, 26)], fill='#1f8a43')
top = [(6, 26), (14, 34), (20, 28), (27, 37), (32, 31), (38, 37), (44, 28), (51, 34), (58, 26)]
bot = [(56, 42), (49, 50), (45, 43), (39, 57), (33, 46), (27, 58), (20, 44), (15, 51), (8, 42)]
d.polygon(top + bot, fill='#2a0f42'); d.polygon([(x, y + 3) for x, y in top[1:-1]] + [(x, y - 4) for x, y in bot[1:-1]], fill='#4a2470')
d.line(top + bot + [top[0]], fill='#0d2f24', width=2)
save('face', f)
c = tones(LIME, '#6cc414', '#96e63a', 3).resize((64, 64)); d = ImageDraw.Draw(c)          # the badge: a dark disc, a gold crescent, the swirl
d.ellipse((8, 10, 56, 54), fill='#2a7a2a'); d.pieslice((13, 14, 51, 50), 20, 200, fill='#f0dc3a'); d.ellipse((18, 8, 52, 40), fill='#2a7a2a'); d.arc((24, 16, 44, 34), 180, 520, fill='#f8f0a0', width=4)
save('badge', c)

def rot(ax, a):
    return {'x': R.rx, 'y': R.ry, 'z': R.rz}[ax](math.radians(a))
class Fig:
    def __init__(self, sc, at=(0, 0, 0), u=1 / 16): self.s, self.at, self.u = sc, np.array(at, float), u; self.M = np.eye(3); self.o = np.zeros(3)
    def joint(self, o, M): g = Fig(self.s, self.at, self.u); g.M = self.M @ M; g.o = self.o + self.M @ np.array(o, float); return g
    def box(self, a, b, tex, r=None, faces=None):
        (x1, y1, z1), (x2, y2, z2) = a, b
        q = {'north': [(x2, y2, z1), (x1, y2, z1), (x1, y1, z1), (x2, y1, z1)], 'south': [(x1, y2, z2), (x2, y2, z2), (x2, y1, z2), (x1, y1, z2)],
             'east': [(x2, y2, z2), (x2, y2, z1), (x2, y1, z1), (x2, y1, z2)], 'west': [(x1, y2, z1), (x1, y2, z2), (x1, y1, z2), (x1, y1, z1)],
             'up': [(x1, y2, z1), (x2, y2, z1), (x2, y2, z2), (x1, y2, z2)], 'down': [(x1, y1, z2), (x2, y1, z2), (x2, y1, z1), (x1, y1, z1)]}
        for n, ps in q.items():
            t = (faces or {}).get(n, tex)
            w = abs(x2 - x1) if n not in ('east', 'west') else abs(z2 - z1); h = abs(y2 - y1) if n not in ('up', 'down') else abs(z2 - z1)
            uv = (0, 0, 16, 16) if t in ('face', 'badge') else (0, 0, min(16, max(.5, w)), min(16, max(.5, h)))
            pts = []
            for p in ps:
                p = np.array(p, float)
                for (ax, an, org) in (r if isinstance(r, list) else [r] if r else []): p = rot(ax, an) @ (p - np.array(org)) + np.array(org)
                pts.append(self.at + (self.o + self.M @ p) * self.u)
            self.s.faces.append((pts, [(uv[0], uv[1]), (uv[2], uv[1]), (uv[2], uv[3]), (uv[0], uv[3])], f'kd:block/{t}', True, None))
def bez(P, n):
    """a smooth line through P (Catmull-Rom)"""
    P = [np.array(p, float) for p in P]; Q = [2 * P[0] - P[1]] + P + [2 * P[-1] - P[-2]]; out = []
    for i in range(1, len(Q) - 2):
        for k in range(n):
            t = k / n; a, b, c, d = Q[i - 1:i + 3]
            out.append(0.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return out + [P[-1]]
def blade(g, P, W, z, n=6, th=1.5, edge=1):
    """one of his scythes: a broad curved blade, tapering to a point, its outer edge ground bright, its back in shadow"""
    L = bez(P, n); w = np.interp(np.linspace(0, 1, len(L)), np.linspace(0, 1, len(W)), W)
    for i in range(len(L) - 1):
        a, b = L[i], L[i + 1]; m = (a + b) / 2; l = np.linalg.norm(b - a) + w[i] * .22; an = math.degrees(math.atan2(b[1] - a[1], b[0] - a[0])); k = (w[i] + w[i + 1]) / 2; e = .04 * (i % 2)
        o = (m[0], m[1], z)
        g.box((m[0] - l / 2, m[1] - k / 2, z - th / 2 - e), (m[0] + l / 2, m[1] + k / 2, z + th / 2 + e), 'gold', ('z', an, o))
        s = edge * k / 2; lo, hi = sorted((s, s * .62))
        g.box((m[0] - l / 2, m[1] + lo, z - th / 2 - .12 - e), (m[0] + l / 2, m[1] + hi, z + th / 2 + .12 + e), 'goldl', ('z', an, o))
        lo, hi = sorted((-s, -s * .78)); g.box((m[0] - l / 2, m[1] + lo, z - th / 2 - .1 - e), (m[0] + l / 2, m[1] + hi, z + th / 2 + .1 + e), 'goldd', ('z', an, o))

def kw(sc, at, u, wide=1.0, bulk=1.0, bl=1.0, leg=1.0, bolts=False):
    F = Fig(sc, at, u); hip = 20 * leg; H = hip - 20
    # ---- the scythes, behind him
    B = F.joint((0, H, 0), np.eye(3)); z = -4.2; q = lambda P: [(x * bl, 28 + (y - 28) * (bl if y > 28 else 1)) for x, y in P]
    blade(B, q([(-2, 31), (-8, 39), (-15, 45), (-25, 42), (-31, 33), (-34, 20)]), [3.6, 5.0, 8.4, 9.0, 6.0, .3], z - .3, edge=-1)
    blade(B, q([(2, 31), (11, 31), (20, 34), (25, 40), (29, 50), (34, 64)]), [3.6, 4.6, 7.0, 7.4, 5.4, .3], z - .3, edge=1)
    gy = -H
    blade(B, q([(-2, 26), (-11, 27), (-20, 31), (-26, 29), (-28, 20), (-27, 10), (-22, gy + .5)]), [3.0, 4.2, 6.2, 8.4, 7.2, 5.2, .3], z + .6, edge=-1)
    blade(B, q([(2, 26), (11, 23.5), (20, 25.5), (26, 29.5), (28, 20), (27, 10), (21, gy + .3)]), [3.0, 4.2, 6.0, 8.0, 7.0, 5.0, .3], z + .6, edge=1)
    B.box((-3, 24, -4.8), (3, 33, -2.6), 'goldd')
    # ---- legs: long, the thigh full, torn into the boot at the shin; gold curled toes
    for s in (-1, 1):
        t = 2.9 * wide; T = F.joint((s * t, hip, 0), rot('z', -s * -7) @ rot('x', -3 if s < 0 else 4)); w = 2.7 * wide * bulk; kn = 10 * leg
        T.box((-w, -5 * leg, -w), (w, .8, w), 'hide'); T.box((-w * .86, -kn, -w * .85), (w * .86, -5 * leg, w * .85), 'hide')
        T.box((s * w - .25, -7 * leg, -w * .5), (s * w + .25, -1, w * .3), 'dark'); T.box((-w * .5, -5.5 * leg, w * .86), (-w * .1, -1.5, w + .12), 'shine')
        N = T.joint((0, -kn, 0), rot('x', 8) @ rot('z', s * -4)); c = w * .8
        N.box((-c, -3.2, -c), (c, .6, c * 1.02), 'hide')
        for i, (x, l) in enumerate(((-c, 3.4), (-c * .45, 1.9), (0, 3.0), (c * .45, 1.6), (c, 3.2))):       # (the torn edge)
            N.box((x - .75, -3.0 - l, -c - .12), (x + .75, -2.6, c + .14), 'hide', ('z', 0, (x, -3, 0)))
            N.box((x - .3, -3.6 - l, c + .1), (x + .3, -2.8 - l * .3, c + .3), 'ink')
        N.box((-c * .92, -9.4 * leg, -c * .92), (c * .92, -3.0, c * .92), 'boot'); N.box((-c * .7, -7.5 * leg, -c * 1.25), (c * .7, -3.6, -c * .8), 'boot')
        A = N.joint((0, -9.4 * leg, 0), rot('x', -6)); A.box((-c * .95, -1.4, -c), (c * .95, .4, c * 1.9), 'boot'); A.box((-c * .8, -1.4, c * 1.9), (c * .8, .2, c * 2.7), 'gold')
        A.box((-c * .55, -1.1, c * 2.6), (c * .55, .9, c * 3.2), 'gold', ('x', -32, (0, -.5, c * 2.6))); A.box((-c * .3, .4, c * 2.9), (c * .3, 2.6, c * 3.35), 'gold', ('x', -14, (0, .4, c * 2.9)))
    # ---- torso: a hard V - hips, the dark cut belly, lats flaring under the lime yoke with its four points
    b = F.joint((0, hip, 0), rot('z', 2)); W = wide
    b.box((-4.4 * W, -.6, -2.5 * bulk), (4.4 * W, 2.6, 2.5 * bulk), 'hide'); b.box((-3.7 * W, 2.4, -2.2 * bulk), (3.7 * W, 6.4, 2.2 * bulk), 'hide')
    b.box((-3.0 * W, 1.8, 2.1 * bulk), (3.0 * W, 9.0, 2.45 * bulk), 'dark'); b.box((-.3, 0, 2.5 * bulk), (.3, 9.4, 2.62 * bulk), 'ink', ('z', 3, (0, 4, 0)))
    for s in (-1, 1):
        b.box((s * 2.2 - .25, 3, 2.4 * bulk), (s * 2.2 + .25, 8, 2.6 * bulk), 'ink', ('z', s * -16, (s * 2.2, 5, 0))); b.box((s * 3.6 - .4, 6.6, 2.0 * bulk), (s * 3.6 + .4, 8.8, 2.6 * bulk), 'shine', ('z', s * 30, (s * 3.6, 7.6, 0)))
        b.box((min(s * 3.0, s * 6.0) * W, 6.2, -2.3 * bulk), (max(s * 3.0, s * 6.0) * W, 11, 2.2 * bulk), 'dark', ('z', s * -9, (s * 4.4 * W, 6.2, 0)))
    b.box((-5.6 * W, 9.4, -2.8 * bulk), (5.6 * W, 14.6, 2.9 * bulk), 'lime', None, None); b.box((-1.9, 10.4, 2.9 * bulk), (1.9, 13.6, 3.1 * bulk), 'lime', None, {'south': 'badge'})
    b.box((-5.2 * W, 9.0, 2.6 * bulk), (5.2 * W, 9.6, 3.05 * bulk), 'dark')
    for s in (-1, 1):
        b.box((s * 5.9 * W - 1.1, 13.0, -2.4 * bulk), (s * 5.9 * W + 1.1, 15.6, 2.6 * bulk), 'lime', ('z', s * -24, (s * 5.9 * W, 14, 0))); b.box((s * 7.2 * W - .5, 14.4, -1), (s * 7.2 * W + .5, 17.0, 1), 'lime', ('z', s * -34, (s * 7.0 * W, 14.6, 0)))
        b.box((s * 5.2 * W - .5, 8.0, 2.0 * bulk), (s * 5.2 * W + .5, 10, 2.95 * bulk), 'lime', ('z', s * 34, (s * 5.2 * W, 9.6, 0)))
    b.box((-1.8, 14.4, -1.6), (1.8, 17.4, 1.6), 'dark')
    # ---- head: a smooth narrow helm, the grin, spines at the jaw, and the crest curling over from the crown
    h = b.joint((0, 16.6, .3), rot('y', -8) @ rot('z', 4)); k = 1.06
    h.box((-3.1 * k, .6, -3.1), (3.1 * k, 8.2, 3.1), 'hide', None, {'south': 'face'}); h.box((-2.5, 8.0, -2.5), (2.5, 9.4, 2.4), 'hide'); h.box((-1.6, -.6, 1.0), (1.6, .9, 3.0), 'hide')
    for s in (-1, 1):
        h.box((s * 3.6 - .9, 2.6, -.6), (s * 3.6 + 1.0, 3.8, .6), 'dark', ('z', s * -32, (s * 3.2, 3.2, 0))); h.box((s * 3.4 - .7, 5.4, -.5), (s * 3.4 + .8, 6.3, .5), 'hide', ('z', s * 38, (s * 3.2, 5.8, 0)))
        h.box((s * 1.5 - .4, 6.9, 3.05), (s * 1.5 + .4, 7.5, 3.2), 'shine')
    for a, z0, yy, wd in ((0, -.6, 9.2, 1.2), (-26, -.4, 10.6, 1.0), (-62, .2, 12.0, .85), (-104, 1.4, 12.7, .65), (-146, 2.6, 12.2, .45)):
        h.box((-wd * .7, yy, z0 - wd), (wd * .7, yy + 2.0, z0 + wd), 'hide' if a > -100 else 'gold', ('x', -a, (0, yy, z0)))
    # ---- arms: his right up, claws spread; his left flexed, the fist by his head
    for s in (-1, 1):
        sh = b.joint((s * 7.2 * W, 12.4, 0), rot('z', s * (72 if s < 0 else 66)) @ rot('x', -10)); a = 2.35 * bulk
        sh.box((-a * 1.14, -2.6, -a * 1.14), (a * 1.14, 2.2, a * 1.14), 'hide'); sh.box((-a, -8.0, -a), (a, -2.2, a), 'hide'); sh.box((-a * .5, -6.6, a), (a * .5, -3.0, a + .5), 'hide'); sh.box((-a * .3, -5.8, a + .45), (0, -3.8, a + .6), 'shine')
        el = sh.joint((0, -7.6, 0), rot('z', s * (94 if s < 0 else 104)) @ rot('x', -16)); v = a * .86
        el.box((-v, -7.6, -v), (v, .8, v), 'hide')
        for y, l in ((-1.4, 2.8), (-3.4, 2.2), (-5.2, 1.6)): el.box((s * v - .3, y - .5, -.4), (s * v + l * s * 1 if s > 0 else s * v + .3, y + .4, .4) if s > 0 else (s * v + .3, y + .4, .4), 'ink', ('z', s * 28, (s * v, y, 0))); 
        for y, l in ((-1.4, 2.8), (-3.4, 2.2), (-5.2, 1.6)): el.box((min(s * v, s * (v + l)), y - .45, -.45), (max(s * v, s * (v + l)), y + .45, .45), 'dark', ('z', s * 30, (s * v, y, 0)))
        el.box((-v * .9, -10.4, -v * .8), (v * .9, -7.4, v * .9), 'hide')
        if s < 0:
            for i, an in enumerate((-24, -8, 8, 24)):
                x = -1.5 + i; el.box((x - .5, -13.0, -.5), (x + .5, -10.2, .6), 'hide', ('z', an, (x, -10.2, 0))); el.box((x - .3, -15.2, .1), (x + .3, -12.6, .7), 'dark', [('x', -22, (x, -12.8, .4)), ('z', an, (x, -10.2, 0))])
            el.box((1.2, -11.4, -.5), (2.2, -8.4, .6), 'hide', ('z', 52, (1.6, -8.6, 0)))
        else:
            el.box((-v * .95, -12.2, -v * .6), (v * .95, -10.0, v * 1.1), 'hide')
            for i in range(4): el.box((-1.8 + i * .95, -12.5, v * .7), (-1.0 + i * .95, -10.4, v * 1.35), 'dark')
    if bolts:                       # (charge crawling over him)
        r = random.Random(4)
        for _ in range(7):
            x, y = r.uniform(-7, 7), r.uniform(6, 40)
            for _k in range(4):
                nx, ny = x + r.uniform(-2.4, 2.4), y + r.uniform(1, 3); L_ = math.hypot(nx - x, ny - y); F.box(((x + nx) / 2 - L_ / 2, (y + ny) / 2 - .16, 4.4), ((x + nx) / 2 + L_ / 2, (y + ny) / 2 + .16, 4.7), 'volt', ('z', math.degrees(math.atan2(ny - y, nx - x)), ((x + nx) / 2, (y + ny) / 2, 4.5))); x, y = nx, ny

def old(sc, U):
    P = K.POSES['idle_a']
    for p in K.PARTS:
        q, o, dy = K.part_xf(P, p); x, y, zz = K.PIVOT[p]; s = U * 16 * (K.TEND_K if p in K.TEND_PARTS else 1)
        sc.display(f'bm:item/kw_{p}', translation=((-x + o[0]) * U, (y + o[1] + dy) * U, (-zz + o[2]) * U), left=q, scale=s, ctx='none' if False else 'fixed')

V = {'A': dict(u=1 / 16, wide=1.03, bulk=1.04, bl=1.0, leg=1.06), 'B': dict(u=1 / 16, wide=1.3, bulk=1.4, bl=1.1, leg=.9), 'C': dict(u=1 / 16, wide=.96, bulk=.98, bl=1.3, leg=1.1, bolts=True)}
views = (('front', (0, 4)), ('three-quarter', (32, 12)), ('back', (200, 12)))
which = sys.argv[1]
class Sc(R.Scene):
    def _path(self, ns, kind, ext):
        if ns.startswith('kd:'): return f'{RP}/assets/kd/{kind}/{ns[3:]}{ext}'
        return super()._path(ns, kind, ext)
sc = Sc('out_p2/BlackMarket_RP')
if which == 'old': old(sc, 1.05 / 16)
else: v = dict(V[which]); kw(sc, (0, 0, 0), v.pop('u'), **v)
sc.player_box((2.35, 0, .6))
ims = [sc.render(v, size=560, span=5.8, center=(0, 1.95, 0)) for _n, v in views]
ims = [im if isinstance(im, Image.Image) else Image.fromarray((np.clip(im, 0, 1) * 255).astype('uint8')) for im in ims]
o = Image.new('RGB', (560 * len(ims), 560))
for i, im in enumerate(ims): o.paste(im.convert('RGB'), (560 * i, 0))
o.save(f'{S}/{which}.png')
