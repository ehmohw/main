"""6.9: THE CAKE's costumes. The owner: "the Cake followers needs some alternate costumes for the field and at home: Classic MC cake, Wedding Cake, ... Christmas Tree Cake (ik u can't taste but I assure u these r the bomb...), Cosmic brownie, Cookie."
Each is the Cake's own rig (cake_pet_art: the same joints, so that it hops and pokes as ever) with another body on it: fit_<q1-q5>_ck_<part>, and life/CakeWear puts them on. Its face is its own, chocolate chips and all; nobody's brand is on anything.
Run by gen_rp, and by itself on a built pack."""
import json
import math
import os
import random
import cake_pet_art as CA
from fol5_kit import (Rig, mix, soft, lit, glaze, sponge, metal, stripes, put, blade, cells)


# (the owner: "Can you make the cake skins a bit more blocky?": nothing's rounded off. One box where the kit would lay an octagon or a ball)
def slab(R, part, y0, y1, hw, tex, hd=None, c=(0.0, 0.0), k=.72, light=0, **kw): R.box(part, (c[0] - hw, y0, c[1] - (hd or hw)), (c[0] + hw, y1, c[1] + (hd or hw)), tex, light=light)
def stack(R, part, rows, tex, c=(0.0, 0.0), k=.72, light=0, **kw):
    w = max(r[2] for r in rows); R.box(part, (c[0] - w, rows[0][0], c[1] - w), (c[0] + w, rows[-1][1], c[1] + w), tex, light=light, shift=kw.get('shift'))
def ball(R, part, c, r, tex, n=5, ry=None, d=1.0, light=0, **kw):
    ry = (ry or r) * .88; h = r * .88; R.box(part, (c[0] - h, c[1] - ry, c[2] - h * d), (c[0] + h, c[1] + ry, c[2] + h * d), tex, light=light, shift=kw.get('shift'))
def ring(R, part, c, r, n, w, h, tex, light=0, **kw):
    x, y, z = c; [R.box(part, a, b, tex, light=light) for a, b in (((x - r, y - h, z - r), (x + r, y + h, z - r + w)), ((x - r, y - h, z + r - w), (x + r, y + h, z + r)), ((x - r, y - h, z - r + w), (x - r + w, y + h, z + r - w)), ((x + r - w, y - h, z - r + w), (x + r, y + h, z + r - w)))]


FW, FH = CA.FW, CA.FH
NAMES = {'q1': 'Classic Cake', 'q2': 'Wedding Cake', 'q3': 'Christmas Tree Cake', 'q4': 'Cosmic Brownie', 'q5': 'Cookie'}


def rig(s, **col):
    c = dict(CA.COL, **col); R = Rig(f'fit_{s}_ck_', 0.8, CA.PIVOT, CA.PARENT, CA.FACES, face_part='base')
    R.tex('face', CA._face(None, c)); R.tex('eyes', CA._eyes(None, c))
    for f in CA.FACES: R.tex(f'face_{f}', CA._face(f, c)); R.tex(f'eyes_{f}', CA._eyes(f, c))
    R.tex('silver', metal(('#8a90a0', '#c8ccd8', '#e8ecf4', '#ffffff'), 11)); return R, c


def face(R, fz, y=2.7):
    for t, d in (('FACE', .02), ('EYES', .05)): R.box('base', (-FW / 2, y, fz - d), (FW / 2, y + FH, fz - d + .02), t, faces=('north',), uv={'north': [0, 0, FW, FH]})


def nubs(R, arm, foot, tip=None):
    for p in ('armr', 'arml'):
        x, y, z = CA.PIVOT[p]; ball(R, p, (x, y, z), 1.35, arm, 3, ry=1.25)
        if tip: R.box(p, (x - .4, y + 1.05, z - .4), (x + .4, y + 1.45, z + .4), tip)
    for p in ('legr', 'legl'):
        x, y, z = CA.PIVOT[p]; ball(R, p, (x, y, z - .2), 1.5, foot, 3, ry=1.3, d=1.15, shift=False)


def flame(R, fx, fy, fz, a='flame', b='flamec'):
    R.tex('flame', lit(soft('#ffc444', '#ffe890', '#ff9a30', 15, 0.2), 1.25, 0.8, 14)); R.tex('flamec', soft('#fff8d0', '#ffffff', '#ffe890', 16, 0.2))
    stack(R, 'flame', [(fy, fy + .5, .55), (fy + .5, fy + 1.3, .72), (fy + 1.3, fy + 1.9, .55), (fy + 1.9, fy + 2.4, .36)], a, c=(fx, fz), light=14); stack(R, 'flame', [(fy + .15, fy + .6, .36), (fy + .6, fy + 1.25, .44)], b, c=(fx, fz - .42), light=15)


def pix(rows, pal):
    """a 16 x 16 of our own, dot by dot (tiled up to 64 as the kit's textures are)"""
    from PIL import Image
    im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), tuple(int(pal[ch][i:i + 2], 16) for i in (1, 3, 5)) + (255,)) for y, r in enumerate(rows) for x, ch in enumerate(r)]
    return im


def classic():
    """the one that goes on a table: square, and proud of it"""
    R, c = rig('q1', sponge='#b8683a', sponge_l='#cc7c48', crumb='#9a5028', cheek='#ff8a8a'); r = random.Random(3)
    R.tex('side', lit(cells(lambda x, y, q: ('#b8683a', '#c87444', '#a85c30', '#b8683a')[q.randrange(4)], 3, 4), 1.06, .92, 8)); R.tex('ice', soft('#f6f2ec', '#ffffff', '#e2dcd2', 4, .14)); R.tex('icelo', soft('#e4ddd2', '#f0eae0', '#d2cabc', 5, .16)); R.tex('red', lit(soft('#d8262e', '#f04a4a', '#a8161e', 6, .18), 1.15, .85, 6)); R.tex('stripe', stripes(('#ffffff', '#ffffff', '#e8484e', '#e8484e'), 1, vertical=False)); R.tex('wick', soft('#3a2a20', '#5a4030', '#2a1a14', 12, .2))
    B = R.box; w = 6.9; B('base', (-w, 1.3, -w), (w, 8.6, w), 'side', shift=False); B('base', (-w - .06, 1.2, -w - .06), (w + .06, 1.9, w + .06), 'side'); face(R, -w)
    B('base', (-w - .22, 8.5, -w - .22), (w + .22, 10.4, w + .22), 'ice')                                         # (icing, squared off; and down the sides in blocks, never round)
    for side in range(4):
        x = -w - .1
        while x < w - .2:
            d = r.choice((0, .9, 1.8, .9, 2.7)) if side else r.choice((0, 0, .45)); a, b = x, min(w + .22, x + 1.75)
            if d: q = {0: ((a, 8.6 - d, -w - .22), (b, 8.6, -w + .3)), 1: ((a, 8.6 - d, w - .3), (b, 8.6, w + .22)), 2: ((-w - .22, 8.6 - d, a), (-w + .3, 8.6, b)), 3: ((w - .3, 8.6 - d, a), (w + .22, 8.6, b))}[side]; B('base', *q, 'ice')
            x += 1.75
    for x, z in ((-4.6, -4.2), (4.0, -4.8), (-5.0, 3.8), (4.6, 4.2), (.2, 5.2)): B('base', (x - 1, 10.35, z - 1), (x + 1, 10.75, z + 1), 'red')
    for x, z in ((-1.8, -5.2), (5.4, .2), (-5.6, -.4), (-1.6, 2.6)): B('base', (x - .5, 10.35, z - .5), (x + .5, 10.5, z + .5), 'icelo')
    B('hat', (-1.1, 10.4, -.6), (1.1, 15.6, 1.6), 'stripe', shift=False); B('hat', (-.18, 15.6, .32), (.18, 16.4, .68), 'wick'); flame(R, 0, 16.2, .5); B('cherry', (-3.6, 10.4, -.9), (-2.0, 11.9, .7), 'red', shift=False); nubs(R, 'ice', 'side'); return R


def wedding():
    """three tiers, a string of pearls, and two very small people who are extremely happy"""
    R, c = rig('q2', sponge='#fbf6f0', sponge_l='#ffffff', crumb='#e6dcd6', cheek='#ffb4c8'); r = random.Random(4)
    R.tex('ice', lit(soft('#fbf6f0', '#ffffff', '#ece2dc', 4, .10), 1.03, .95, 9)); R.tex('piped', soft('#ffffff', '#ffffff', '#efe6e2', 5, .2)); R.tex('pearl', soft('#fff4e4', '#ffffff', '#e4d2be', 6, .25)); R.tex('gold', metal(('#a87818', '#d8a832', '#f4d068', '#fff2b8'), 7)); R.tex('rose', lit(soft('#f49ab8', '#ffc4d8', '#d86a92', 8, .25), 1.12, .86, 6)); R.tex('rosec', soft('#d8507e', '#f07aa0', '#b03a62', 9, .2)); R.tex('leaf', blade(('#5a8a5a', '#7aae74', '#a4cc98'), 10, rim='sides')); R.tex('suit', soft('#23232e', '#34343f', '#15151c', 11, .2)); R.tex('skin', soft('#e8b890', '#f4caa6', '#d29e74', 12, .1)); R.tex('hair', soft('#5a3420', '#724a30', '#40220f', 13, .2))
    B = R.box; stack(R, 'base', [(1.2, 1.8, 6.2), (1.8, 8.8, 6.6), (8.8, 9.5, 6.3)], 'ice', shift=False); face(R, -6.6); slab(R, 'base', 1.2, 1.75, 6.95, 'gold'); slab(R, 'base', 8.7, 9.2, 6.8, 'piped')
    def swags(part, y, rad, n, cz=0, k=1.0, skip=None):
        for i in range(n):
            for j in range(5):
                a = (i + j / 5) * 2 * math.pi / n; d = math.sin(j / 5 * math.pi) * .95 * k
                if skip and math.cos(a) > skip: continue
                f = rad * (1 / max(abs(math.cos(a % (math.pi / 4) - (math.pi / 8 if False else 0))), .93)); x, z = f * math.sin(a), cz - f * math.cos(a); ball(R, part, (x, y - d, z), .30 * k, 'pearl', 1)
    def rose(part, x, y, z, s=1.0):
        ball(R, part, (x, y, z), .95 * s, 'rose', 3, ry=.7 * s); B(part, (x - .42 * s, y + .35 * s, z - .42 * s), (x + .42 * s, y + .85 * s, z + .42 * s), 'rosec'); B(part, (x + .5 * s, y - .5 * s, z - .3 * s), (x + 1.6 * s, y - .25 * s, z + .4 * s), 'leaf', rot=('y', 30, (x, y, z)))
    swags('base', 8.4, 6.75, 10, skip=.72)
    stack(R, 'hat', [(9.4, 13.0, 4.5), (13.0, 13.4, 4.2)], 'ice', c=(0, .3), shift=False); slab(R, 'hat', 9.4, 9.8, 4.72, 'gold', c=(0, .3)); slab(R, 'hat', 12.9, 13.25, 4.65, 'piped', c=(0, .3)); swags('hat', 12.6, 4.6, 8, .3, .9)
    stack(R, 'hat', [(13.3, 16.2, 2.7), (16.2, 16.5, 2.45)], 'ice', c=(0, .4), shift=False); slab(R, 'hat', 13.3, 13.65, 2.9, 'gold', c=(0, .4)); slab(R, 'hat', 16.1, 16.4, 2.84, 'piped', c=(0, .4)); swags('hat', 15.9, 2.8, 6, .4, .75)
    for x, y, z, s in ((-3.4, 10.1, -4.0, 1), (-2.1, 9.9, -4.7, .8), (-4.7, 9.9, -3.0, .75), (2.5, 13.8, -1.6, .8), (3.2, 13.7, -.4, .62), (4.6, 10.0, 3.0, .9)): rose('hat', x, y, z, s)
    for x, t in ((-.75, 'suit'), (.75, 'piped')):                                                                    # (the two of them)
        B('cherry', (x - .5, 16.5, .0), (x + .5, 17.9, .8), t); x2 = x; B('cherry', (x - .42, 17.9, .0), (x + .42, 18.7, .8), 'skin'); B('cherry', (x - .48, 18.45, .05), (x + .48, 18.95, .9), 'hair')
        if t == 'piped': B('cherry', (x - .85, 16.5, -.2), (x + .85, 17.1, 1.1), t); B('cherry', (x - .5, 16.7, .85), (x + .5, 18.9, 1.0), 'piped')
    for a in (-1, 1): B('flame', (a * .28 - .36, 19.6, .3), (a * .28 + .36, 20.3, .7), 'rosec', rot=('z', a * 0, (0, 19.6, .5)), light=8)
    B('flame', (-.4, 19.15, .3), (.4, 19.7, .7), 'rosec', light=8); B('flame', (-.18, 18.85, .3), (.18, 19.2, .7), 'rosec', light=8); nubs(R, 'piped', 'ice', 'pearl'); return R


def tree():
    """a snack that thinks it's a tree: flat, white, piped in green, and it only comes once a year"""
    R, c = rig('q3', sponge='#fbfaf6', sponge_l='#ffffff', crumb='#e6e2d8', cheek='#ff9a9a'); r = random.Random(5)
    R.tex('ice', lit(glaze(('#e2ded2', '#f8f6f0', '#ffffff', '#ffffff'), 4, 3), 1.03, .95, 9)); R.tex('icing', soft('#2f9a48', '#4cc066', '#1f7434', 5, .2)); R.tex('cake', sponge(('#d8b060', '#e8c476', '#f2d48c', '#fae6ae'), 6)); R.tex('cream', soft('#fffaf0', '#ffffff', '#efe6d4', 7, .1)); R.tex('red', soft('#e0303a', '#ff5a5a', '#b01c26', 8, .2)); R.tex('star', lit(soft('#ffd23a', '#fff09a', '#e8a51c', 9, .2), 1.15, .9, 8))
    B = R.box; D = 3.3
    def tier(part, y0, y1, w0, w1, n):
        for i in range(n):
            u = (i + .5) / n; w = w0 + (w1 - w0) * u; a, b = y0 + (y1 - y0) * i / n, y0 + (y1 - y0) * (i + 1) / n; B(part, (-w, a, -D), (w, b, D), 'ice', shift=False)
    B('base', (-1.9, .8, -2.4), (1.9, 2.0, 2.4), 'ice'); tier('base', 1.7, 9.2, 7.4, 5.2, 3); face(R, -D, 2.5); B('base', (-6.6, 3.9, D - .02), (6.6, 4.5, D + .03), 'cream')
    tier('hat', 9.0, 13.0, 5.4, 3.2, 2); tier('hat', 13.0, 17.2, 3.0, .6, 2)
    def zig(part, y, w, n, z):                                                                                      # (one long squeeze of icing, back and forth)
        for i in range(n):
            x0, x1 = -w + 2 * w * i / n, -w + 2 * w * (i + 1) / n; R.seg(part, (x0, y + (.55 if i % 2 else -.55), z), (x1, y + (-.55 if i % 2 else .55), z), .42, .42, 'icing', up=(0, 0, 1), ext=.12)
    for z in (-D - .12, D + .12): zig('hat', 10.4, 4.5, 6, z); zig('hat', 12.4, 2.9, 4, z); zig('hat', 14.6, 2.0, 3, z)
    zig('base', 7.4, 4.9, 6, D + .12); zig('base', 3.4, 6.4, 7, D + .12); zig('base', 8.75, 4.9, 7, -D - .12)
    for i in range(26):
        y = r.uniform(9.6, 16); w = 5.0 * (1 - (y - 9) / 9); x = r.uniform(-w, w); z = r.choice((-D - .16, D + .16)); B('hat', (x - .24, y - .24, z - .12), (x + .24, y + .24, z + .12), 'red')
    for s in range(5): a = s * 2 * math.pi / 5; R.seg('cherry', (0, 18.2, 0), (1.35 * math.sin(a), 18.2 + 1.35 * math.cos(a), 0), .7, .6, 'star', light=10)
    B('flame', (-.3, 17.9, -.42), (.3, 18.5, -.36), 'cream', light=15); nubs(R, 'ice', 'ice', 'icing'); return R


def brownie():
    """fudge, a lid of ganache, and candy from outer space"""
    R, c = rig('q4', sponge='#4a2816', sponge_l='#5e361f', crumb='#341a0c', cheek='#c86a6a', mouth='#1c0c06', chip=('#fff6e0', '#fffaf0', '#ffffff', '#ffffff'), chip_rim='#d8b088', chip_shine='#4a2816'); r = random.Random(6)
    R.tex('fudge', lit(soft('#4a2816', '#5e361f', '#341a0c', 4, .3), 1.08, .9, 10)); R.tex('gan', glaze(('#24100a', '#3a1c10', '#54301e', '#8a5a40'), 5, 3)); cols = ('#ff4a5a', '#ffa02e', '#ffe14a', '#4ade6a', '#4ab4ff', '#b06aff')
    for i, q in enumerate(cols): R.tex(f'can{i}', lit(soft(q, mix(q, '#ffffff', .45), mix(q, '#000000', .2), 20 + i, .2), 1.15, .88, 6))
    B = R.box; w = 6.9; B('base', (-w, 1.2, -w), (w, 8.4, w), 'fudge', shift=False); B('base', (-w + .5, .9, -w + .5), (w - .5, 1.3, w - .5), 'fudge'); face(R, -w); B('base', (-w - .15, 8.2, -w - .15), (w + .15, 9.5, w + .15), 'gan'); B('base', (-w + .5, 9.4, -w + .5), (w - .5, 9.8, w - .5), 'gan'); B('base', (-w - .18, 9.2, -.16), (w + .18, 9.86, .16), 'fudge')
    for i in range(30):
        x, z = r.uniform(-6, 6), r.uniform(-6, 6); s = r.uniform(.4, .62); B('base', (x - s, 9.78, z - s * .8), (x + s, 10.42, z + s * .8), f'can{i % 6}', rot=('y', r.uniform(0, 90), (x, 9.8, z)), light=5)
    for i in range(7): x = r.uniform(-6.4, 6.4); y = r.uniform(6.9, 8.0); z = r.choice((w + .06, -w - .06)); z = w + .06 if y < 8.3 and z < 0 and abs(x) < 5 else z; B('base', (x - .4, y - .35, z - .1), (x + .4, y + .35, z + .1), f'can{i % 6}', light=5)
    t = ('y', 24, (0, 10, .5)); B('hat', (-3.1, 9.9, -2.6), (3.1, 13.0, 3.6), 'fudge', rot=t, shift=False); B('hat', (-3.25, 12.8, -2.75), (3.25, 13.9, 3.75), 'gan', rot=t)               # (a bite of itself, worn at an angle)
    for i in range(9): x, z = r.uniform(-2.5, 2.5), r.uniform(-2, 3); B('hat', (x - .45, 13.85, z - .38), (x + .45, 14.2, z + .38), f'can{i % 6}', rot=('y', r.uniform(0, 90), (x, 14, z)), light=6)
    ball(R, 'cherry', (-.6, 15.6, .2), 1.25, 'can4', 4, ry=1.25, light=8); ring(R, 'cherry', (-.6, 15.6, .2), 2.1, 10, .5, .16, 'can2', light=9)                         # (a planet: it's a candy, really)
    fx, fy, fz = CA.PIVOT['flame']
    for i in range(5): R.seg('flame', (fx + .6 + i * .5, fy + .2 + i * .42, fz), (fx + 1.1 + i * .5, fy + .62 + i * .42, fz), .8 - i * .12, .8 - i * .12, f'can{(5 - i) % 6}', light=13)
    nubs(R, 'gan', 'fudge', 'can2'); return R


def cookie():
    """round, warm, and somebody's already had a bite"""
    R, c = rig('q5', sponge='#d99a52', sponge_l='#e8b06a', crumb='#bc7a38', cheek='#ff9a7a'); r = random.Random(7)
    R.tex('dough', lit(cells(lambda x, y, q: ('#d99a52', '#e2a660', '#cc8a44', '#d99a52', '#e8b06a')[q.randrange(5)], 4, 3), 1.08, .88, 14)); R.tex('edge', soft('#b8742f', '#c98540', '#9c5f22', 5, .2)); R.tex('chip', glaze(('#22110a', '#3a1f12', '#54301c', '#8a5a3c'), 6, 2)); R.tex('glass', soft('#d8ecf4', '#f2fbff', '#b8d8e6', 7, .1, 150)); R.tex('milk', soft('#fbfaf4', '#ffffff', '#eae8dc', 8, .08)); R.tex('straw', stripes(('#ffffff', '#ff5a6a'), 2, vertical=False))
    B = R.box; cy, rad = 8.0, 7.3; n = 6
    for i in range(n):
        a, b = cy - rad + 2 * rad * i / n, cy - rad + 2 * rad * (i + 1) / n; m = (a + b) / 2 - cy; w = {0: 6.9, 1: 6.4, 2: 3.9}[int(abs(m) / 2.44)]; x0, x1 = -w, w
        if (a + b) / 2 > 11: x1 = {0: 6.9, 1: 3.4, 2: 1.4}[int(abs(m) / 2.44)]                                              # (the bite)
        B('base', (x0, a, -2.3), (x1, b, 2.3), 'dough', shift=False); w2 = .82; B('base', (x0 * w2, a, -2.75), (x1 * w2, b, 2.75), 'dough')
        B('base', (x0 - .08, a, -1.5), (x1 + .08, b, 1.5), 'edge')
    face(R, -2.75, 3.6)
    for x, y, s in ((-4.2, 11.2, .9), (-1.2, 13.0, .8), (1.2, 10.9, .7), (-5.9, 8.2, .6), (5.7, 8.0, .6), (-3.4, 2.4, .75), (3.6, 2.2, .85), (.2, 2.0, .6)):
        B('base', (x - s, y - s * .8, -3.25), (x + s, y + s * .8, -2.4), 'chip', rot=('z', r.uniform(-30, 30), (x, y, -3)))
    for x, y, s in ((-3.6, 10.6, .9), (2.0, 8.8, 1), (-1.0, 6.0, .85), (3.8, 4.8, .8), (-4.4, 4.2, .8), (.4, 12.6, .7)): B('base', (x - s, y - s * .8, 2.4), (x + s, y + s * .8, 3.25), 'chip', rot=('z', r.uniform(-30, 30), (x, y, 3)))
    x, z = -1.6, 0; B('hat', (x - 1.7, 15.1, z - 1.7), (x + 1.7, 15.4, z + 1.7), 'glass'); B('hat', (x - 1.45, 15.4, z - 1.45), (x + 1.45, 18.0, z + 1.45), 'milk'); B('hat', (x - 1.7, 15.4, z - 1.7), (x + 1.7, 18.8, z + 1.7), 'glass'); R.seg('hat', (x + .5, 16.6, z), (x + 1.6, 20.6, z), .45, .45, 'straw')          # (a glass of milk, balanced)
    B('cherry', (2.6, 14.2, -.5), (3.3, 14.6, .2), 'dough'); B('flame', (x - .55, 17.95, z - .8), (x + .1, 18.15, z - .2), 'milk')
    for p in ('armr', 'arml', 'legr', 'legl'): pass
    nubs(R, 'dough', 'dough', 'chip'); return R


def apply(root):
    A = os.path.join(root, 'assets/bm/'); n = 0
    for mk in (classic, wedding, tree, brownie, cookie):
        R = mk()
        for k, im in R.textures().items(): im.save(A + f'textures/block/{k}.png')
        for k, (tx, els) in R.models().items(): json.dump({'textures': dict(tx, particle=next(iter(tx.values()))), 'elements': els}, open(A + f'models/item/{k}.json', 'w')); n += 1
        # (its item: the Cake's own, which knows every face it pulls)
        for p in ('base', 'hat', 'flame', 'cherry', 'armr', 'arml', 'legr', 'legl'):
            k = R.PREFIX + p; t = open(A + f'items/ck_{p}.json').read().replace('bm:item/ck_', f'bm:item/{R.PREFIX}'); o = json.loads(t)
            if not os.path.exists(A + f'models/item/{k}.json'): o = {'model': {'type': 'minecraft:empty'}}
            elif 'cases' in o['model']: o['model']['cases'] = [c for c in o['model']['cases'] if c['when'] != 'trance']
            json.dump(o, open(A + f'items/{k}.json', 'w'))
        for q in CA.FACES: json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{R.PREFIX}base_x{q}'}}, open(A + f'items/{R.PREFIX}base_x{q}.json', 'w'))
    print('cakes_art:', n, 'models')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
