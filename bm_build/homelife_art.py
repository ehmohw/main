"""LIFE AT HOME (3.7p): a Christmas tree, a wreath for a frame, a present, a broom, and what they go as at Halloween (a witch's hat, a sheet with eyes, a Santa hat for the other one). Little models, all of a palette, no textures of anybody else's.
apply(root) is run by gen_rp; on its own (python3 homelife_art.py) it puts them in the pack already built, and says so in its stamp."""
import json, math, os
from PIL import Image

PAL = {'g': '#2f6b3a', 'h': '#3d8549', 'i': '#24552d', 't': '#6b4a2b', 'y': '#ffd84a', 'r': '#c8343a', 'b': '#3f7fd0', 'w': '#f4f1ea', 'o': '#e58a2e', 'n': '#8a6236', 's': '#d9b45a', 'q': '#c29a3f', 'k': '#2a2333', 'p': '#5b3a86', 'e': '#e8e6f0', 'd': '#17141d', 'P': '#ff9ad0', 'L': '#8fd0ff', 'Y': '#ffe96b', 'C': '#6d4226', 'S': '#8b8f96', 'D': '#6b6f77', 'M': '#7fae5a', 'V': '#a24bff', 'R': '#8e2f2a', 'O': '#c9601f', 'G': '#7a4fa0'}
KEYS = list(PAL)
ALL = ('up', 'down', 'north', 'south', 'east', 'west')
# (4.4: what each color's made of; a model whose own differ says so in MADE)
OF = {'g': 'fir', 'h': 'fir', 'i': 'fir', 't': 'wood', 'y': 'gold', 'r': 'ribbon', 'b': 'ribbon', 'w': 'felt', 'o': 'gloss', 'n': 'wood', 's': 'straw', 'q': 'straw', 'k': 'felt', 'p': 'felt', 'e': 'cloth', 'd': 'felt', 'P': 'ribbon', 'L': 'glass', 'Y': 'ribbon',
      'C': 'leather', 'S': 'metal', 'D': 'stone', 'M': 'leaf', 'V': 'ribbon', 'R': 'cloth', 'O': 'leaf', 'G': 'gloss'}
MADE = {'home_santa': dict(w='fur', r='felt'), 'home_stockings': dict(w='fur', r='knit', b='knit', g='knit', h='knit', P='knit'), 'home_canes': dict(r='candy', w='candy'), 'home_candle': dict(w='felt', q='gold', o='glow', y='glow'),
        'home_harvest': dict(o='pumpkin', O='pumpkin', y='straw', r='cloth'), 'home_cornucopia': dict(o='pumpkin', n='wicker', t='wicker', C='wicker', s='wicker', q='wicker'), 'home_basket': dict(n='wicker', t='wicker', s='wicker', q='wicker', C='wicker', w='cloth'),
        'home_turkey': dict(o='feather', r='feather', y='feather', O='feather', R='feather', C='felt', t='felt', n='felt'), 'home_grave': dict(S='stone', D='stone', e='stone'), 'home_eggs': dict(P='gloss', L='gloss', Y='gloss', V='gloss', w='gloss', M='gloss'),
        'home_bunny': dict(w='fur', e='fur', P='felt', n='fur', C='fur'), 'home_boo': dict(w='cloth', e='cloth'), 'home_ghost': dict(e='cloth'), 'home_witch': dict(y='gold', p='ribbon'), 'home_balloons': {k: 'gloss' for k in 'rbyPLYVogw'}, 'home_streamers': {k: 'ribbon' for k in 'rbyPLYVogw'},
        'home_bunting': {k: 'cloth' for k in 'rbyPLYVogw'}, 'home_planner': dict(C='leather', w='paper', y='ribbon'), 'home_nyclock': dict(w='paper', q='gold'), 'home_present_2': dict(g='ribbon', h='ribbon', i='ribbon'), 'home_gifts': dict(g='ribbon', h='ribbon'), 'home_pillow': dict(w='cloth', e='cloth'), 'home_champagne': dict(g='glass', L='glass', y='gold'), 'home_choco': dict(r='cloth', w='paper', C='gloss', t='gloss'),
        'home_roses': dict(r='leaf', P='leaf', w='leaf', g='leaf'), 'home_star': dict(y='gold'), 'home_facemask': dict(M='cloth', w='felt'), 'home_partyhat': {k: 'paper' for k in 'rbyPLYVogw'}, 'home_mistletoe': dict(g='leaf', h='leaf', i='leaf', w='gloss'), 'home_leaves': dict(o='leaf', r='leaf', y='leaf', O='leaf', R='leaf'),
        'home_wreath_t': dict(o='leaf', r='gloss', y='leaf', q='leaf', O='leaf', R='leaf'), 'home_wreath': dict(), 'home_nyball': dict(e='gem', S='gem', w='gem', L='gem', y='gem')}


import outside_art; MADE.update(outside_art.MADE)      # (5.3: what they take outside)
def _atlas():
    import matpaint
    k = {(c, OF[c]): (PAL[c], OF[c]) for c in KEYS}
    for m in MADE.values(): k.update({(c, o): (PAL[c], o) for c, o in m.items()})
    return matpaint.Atlas(k)
ATLAS = None
def painted(name, e):
    """a box, in what it's made of (its color's letter is kept in it until now)"""
    global ATLAS
    ATLAS = ATLAS or _atlas(); e = dict(e); c = e.pop('k'); o = MADE.get(name, {}).get(c, OF[c]); return dict(e, faces=ATLAS.faces(e['from'], e['to'], (c, o)))


def box(a, b, k, rot=None):
    e = {'from': [round(x, 3) for x in a], 'to': [round(x, 3) for x in b], 'k': k}
    if rot: e['rotation'] = {'origin': rot[0], 'axis': rot[1], 'angle': rot[2]}
    return e


def mid(w, y0, y1, k, d=None): d = d or w; return box((8 - w / 2, y0, 8 - d / 2), (8 + w / 2, y1, 8 + d / 2), k)


def tree():
    e = [mid(2.4, 0, 3, 't'), mid(4.4, 0, 1, 'r')]
    tiers = [(11, 3, 5.2, 'g'), (9.2, 5.2, 6.6, 'h'), (8.6, 7, 9, 'g'), (6.8, 9, 10.2, 'h'), (6, 10.6, 12.4, 'g'), (4, 12.4, 13.6, 'h'), (2.4, 13.6, 14.8, 'g')]
    for w, a, b, k in tiers: e.append(mid(w, a, b, k))
    for w, a, b in ((9.6, 6.6, 7), (7.2, 10.2, 10.6)): e.append(mid(w, a, b, 'i'))
    n = 0
    for w, a, b, _ in (tiers[0], tiers[2], tiers[4]):                       # (baubles, on every side, no two alike side by side)
        r = w / 2
        for s, t in ((-.55, 0), (.45, 1), (.1, 2), (-.35, 3), (.6, 2)):
            x, y, k, c = s * r, a + .2 + (n % 3) * .3, 'rybwo'[(n * 2 + n // 5) % 5], .46; n += 1
            px, pz = [(x, -r - .1), (x, r + .1), (-r - .1, x), (r + .1, x)][t]
            e.append(box((8 + px - c, y, 8 + pz - c), (8 + px + c, y + 2 * c, 8 + pz + c), k))
    e += [box((7.4, 14.6, 7.4), (8.6, 16, 8.6), 'y'), box((6.8, 15, 7.6), (9.2, 15.6, 8.4), 'y'), box((7.6, 15, 6.8), (8.4, 15.6, 9.2), 'y')]
    return e


def wreath():
    e = []
    for i in range(12):                                                      # (flat, for a frame: twelve sprigs in a ring)
        a = i * math.pi / 6; x, y = 8 + 5 * math.cos(a), 8 + 5 * math.sin(a); c = 1.7 if i % 2 else 1.45
        e.append(box((x - c, y - c, 7.2 + .1 * (i % 2)), (x + c, y + c, 8.8 - .1 * (i % 2)), 'gh'[i % 2]))
        if i % 3 == 1: e.append(box((x - .5, y - .5, 6.8), (x + .5, y + .5, 9.2), 'r'))
    e += [box((5.2, 1.6, 6.7), (7.4, 4, 9.3), 'r'), box((8.6, 1.6, 6.7), (10.8, 4, 9.3), 'r'), box((7.2, 2, 6.5), (8.8, 3.6, 9.5), 'y')]
    return e


def present(a, b):
    return [mid(10, 0, 7.4, a), mid(10.8, 7, 9, a), box((7, -.05, 2.9), (9, 9.1, 13.1), b), box((2.9, -.05, 7), (13.1, 9.1, 9), b), box((2.5, 6.9, 7), (13.5, 9.1, 9), b), box((7, 6.9, 2.5), (9, 9.1, 13.5), b),
            box((4.6, 9, 7.2), (7.4, 11, 8.8), b, ([8, 9, 8], 'z', -22.5)), box((8.6, 9, 7.2), (11.4, 11, 8.8), b, ([8, 9, 8], 'z', 22.5)), mid(1.8, 9, 10.4, b)]


def broom():
    """a besom: a turned handle with a hanging loop, a shoulder of straw bound twice, and a skirt of it that spreads, uneven at the ends"""
    e = [mid(1, 5.4, 22.6, 'n'), box((7.35, 5.4, 7.35), (8.65, 22.4, 8.65), 'n', ([8, 14, 8], 'y', 45)), mid(1.35, 22.4, 23.2, 't'), mid(1.0, 23.2, 24, 't'), mid(1.4, 13.2, 13.6, 't'),
         mid(2.6, 4.9, 6.2, 's', 2.0), mid(3.5, 3.6, 4.9, 's', 2.4), mid(3.0, 5.5, 5.9, 'r', 2.3), mid(4.0, 4.2, 4.7, 'r', 2.8), mid(4.5, 2.2, 3.6, 's', 2.7), mid(5.2, .8, 2.2, 'q', 2.9)]
    for i in range(7):                                       # (the skirt: seven bunches, each leaning its own way)
        x = (i - 3) * .92; lean = (22.5, 22.5, 0, 0, 0, -22.5, -22.5)[i]; y1 = -2.7 - (.0, .35, .1, .4, .05, .3, .15)[i]
        e.append(box((8 + x - .62, y1, 6.7 - .15 * (i % 2)), (8 + x + .62, 2.6, 9.3 + .15 * ((i + 1) % 2)), 'sq'[i % 2], ([8 + x * .8, 2.4, 8], 'z', lean) if lean else None))
    for i in range(5): e.append(box((8 + (i - 2) * 1.0 - .3, -3.1 + .3 * (i % 2), 6.2), (8 + (i - 2) * 1.0 + .3, 1.8, 6.7), 'qs'[i % 2])); e.append(box((8 + (i - 2) * 1.0 - .3, -2.9 + .3 * (i % 2), 9.3), (8 + (i - 2) * 1.0 + .3, 1.8, 9.8), 'sq'[i % 2]))
    return e


def witch(): return [mid(17, 0, 1, 'k'), mid(10.4, 1, 3, 'p'), mid(10, 3, 5.4, 'k'), mid(7.4, 5.4, 8.6, 'k'), mid(4.8, 8.6, 11.4, 'k'), box((7.4, 11.4, 7.2), (10, 13.6, 9.4), 'k'), box((9, 13.2, 7.6), (11, 14.6, 9.2), 'k'), box((6.6, .9, 2.5), (9.4, 3.1, 3), 'y'), box((7.3, 1.5, 2.4), (8.7, 2.5, 2.9), 'k')]


def santa(): return [mid(12, 0, 2.6, 'w'), mid(10.4, 2.6, 5.4, 'r'), mid(8, 5.4, 8, 'r'), box((6, 8, 5.4), (11.4, 10.2, 10.6), 'r'), box((9.4, 7.2, 6.2), (13, 9.8, 9.8), 'r'), box((11.6, 4.6, 6.4), (14.8, 7.8, 9.6), 'w')]


def ghost():
    e = [mid(16, 1, 16, 'e'), mid(13.4, 16, 17, 'e')]
    for i in range(4):
        for s in (0, 1):                                                     # (the hem, in points, all the way round)
            a = i * 4.2 + .4; d = (0, 1.6)[(i + s) % 2]; z = (0, 15.4)[s]
            e.append(box((a, -2 - d, z), (a + 3, 1, z + .6), 'e')); e.append(box((z, -2 - d, a), (z + .6, 1, a + 3), 'e'))
    for x in (3.6, 9.4): e.append(box((x, 7, -.15), (x + 3, 11.6, 0.4), 'd'))
    e.append(box((6.6, 3, -.15), (9.4, 5.2, .4), 'd'))
    return e


# ---- colored lights, strung along the tops of the walls (life/Holidays.string): one block of wall or three in a row, against the wall behind. The owner: "Red, blue, green, & yellow for Christmas / Black, Orange & Purple for halloween / yellow, blue, & pink for Easter"
LIGHTS = {'xmas': ('#ff3b3b', '#3f8bff', '#3fe05a', '#ffe14a'), 'halloween': ('#2b2238', '#ff8a1e', '#a24bff'), 'easter': ('#ffe96b', '#6cc4ff', '#ff9ad0'), 'birthday': ('#ff5a6e', '#ffd84a', '#4fc3ff', '#b36bff'), 'thanks': ('#ff8a2e', '#ffc93c', '#d9482b', '#a8622a'), 'valentine': ('#ff4d7d', '#ff99b8', '#ffffff', '#e0284f'), 'newyear': ('#ffd84a', '#e8eef5', '#4fc3ff', '#c29a3f')}
def shade(h, k): c = [int(h[i:i + 2], 16) for i in (1, 3, 5)]; return tuple(max(0, min(255, int(v * k + (255 * (k - 1) * .35 if k > 1 else 0)))) for v in c) + (255,)
def lightsheet():
    """two frames: every other bulb bright, and then the others (it fades from one to the next)"""
    im = Image.new('RGBA', (16, 32), (0, 0, 0, 0))
    for f in (0, 1):
        n = 0
        for cs in LIGHTS.values():
            for c in cs:
                for ph in (0, 1):
                    x, y = n % 8 * 2, n // 8 * 2; n += 1
                    for i in range(2):
                        for j in range(2): im.putpixel((x + i, f * 16 + y + j), shade(c, (1.25 if ph == f else .72) * (1.06 if j == 0 else .94)))
        for i in range(2):
            for j in range(2): im.putpixel((14 + i, f * 16 + 14 + j), (31, 46, 34, 255))
    return im
def lights(season, long):
    cs = LIGHTS[season]; base = 2 * sum(len(LIGHTS[k]) for k in list(LIGHTS)[:list(LIGHTS).index(season)]); n = len(cs); e = []
    def part(a, b, u): u, v = u % 8 * 2, u // 8 * 2; e.append({'from': [round(x, 3) for x in a], 'to': [round(x, 3) for x in b], 'faces': {f: {'uv': [u, v, u + 2, v + 2], 'texture': '#l'} for f in ALL}})
    sag = lambda x: 14.4 - 2 * math.sin(math.pi * ((x % 16) / 16))
    for k in range(long):
        o = 16 * k - (16 if long == 3 else 0)
        for i in range(8): y = sag(2 * i + 1); part((o + 2 * i, y - .22, 15.2), (o + 2 * i + 2, y + .22, 15.65), 63)
        for i in range(n):
            x = (i + .5) * 16 / n; y = sag(x); c = base + 2 * i + (k * n + i) % 2
            part((o + x - .4, y - .9, 15.0), (o + x + .4, y, 15.8), 63); part((o + x - .75, y - 2.9, 14.6), (o + x + .75, y - .9, 15.95), c)
    return e
def basket(): return [box((3, 0, 3), (13, 1, 13), 'n'), box((3, 1, 3), (13, 5, 4), 's'), box((3, 1, 12), (13, 5, 13), 's'), box((3, 1, 4), (4, 5, 12), 's'), box((12, 1, 4), (13, 5, 12), 's'), box((4, 1, 4), (12, 3.6, 12), 'h'), box((7.4, 4, 2.7), (8.6, 12, 3.7), 'n'), box((7.4, 4, 12.3), (8.6, 12, 13.3), 'n'), box((7.4, 11.4, 3), (8.6, 12.5, 13), 'n'), box((6.6, 11, 7), (9.4, 13.4, 9), 'r')] + [b for x, z, k in ((5.6, 6, 'y'), (9.6, 5.8, 'b'), (6.4, 10, 'r'), (10.4, 9.8, 'w')) for b in (box((x - 1.1, 3.4, z - 1.1), (x + 1.1, 6, z + 1.1), k), box((x - .7, 6, z - .7), (x + .7, 6.6, z + .7), k))]


# ---- 3.7s: for the door, the ceiling, a wall and the floor, one each for every holiday (life/Trimmings)
def ring(a, b, dots, bow, knot):
    e = []
    for i in range(12):
        t = i * math.pi / 6; x, y = 8 + 5 * math.cos(t), 8 + 5 * math.sin(t); c = 1.7 if i % 2 else 1.45
        e.append(box((x - c, y - c, 7.2 + .1 * (i % 2)), (x + c, y + c, 8.8 - .1 * (i % 2)), (a, b)[i % 2]))
        if i % 3 == 1 or len(dots) > 1: k = dots[i % len(dots)]; e.append(box((x - .6, y - .6, 6.7), (x + .6, y + .6, 9.3), k))
    return e + [box((5.2, 1.6, 6.7), (7.4, 4, 9.3), bow), box((8.6, 1.6, 6.7), (10.8, 4, 9.3), bow), box((7.2, 2, 6.5), (8.8, 3.6, 9.5), knot)]
def star(): return [box((7, 2, 7.2), (9, 14, 8.8), 'y'), box((2, 7, 7.2), (14, 9, 8.8), 'y'), box((5, 5, 7), (11, 11, 9), 's'), box((6.4, 3.6, 7.1), (9.6, 12.4, 8.9), 'y'), box((3.6, 6.4, 7.1), (12.4, 9.6, 8.9), 'y')]
def mistletoe():
    e = [box((7.7, 11, 7.7), (8.3, 16, 8.3), 'r'), box((5.6, 10.4, 7), (7.6, 12.4, 9), 'r'), box((8.4, 10.4, 7), (10.4, 12.4, 9), 'r')]
    for x, z, y, k in ((8, 5, 4, 'M'), (8, 11, 4.6, 'M'), (5, 8, 4.4, 'h'), (11, 8, 4.2, 'h'), (8, 8, 2.6, 'M')): e += [box((x - .9, y, z - .9), (x + .9, 10.6, z + .9), k), box((x - 1.7, y + 1, z - .5), (x + 1.7, y + 4, z + .5), k)]
    return e + [box((x - .6, y, z - .6), (x + .6, y + 1.2, z + .6), 'w') for x, y, z in ((6.4, 5, 5.6), (9.6, 4.4, 6), (6, 4, 9.8), (10, 5.4, 10), (8, 1.8, 8))]
def stockings():
    e = [box((.6, 13.6, 7.6), (15.4, 14.2, 8.4), 't')]
    for x, k, c in ((1.4, 'r', 'w'), (6.2, 'g', 'w'), (11, 'r', 'y')): e += [box((x, 5, 7), (x + 3, 11.4, 9), k), box((x - .3, 11.2, 6.8), (x + 3.3, 13.4, 9.2), c), box((x, 3, 7), (x + 4, 5.4, 9), k), box((x + 3, 3.2, 6.9), (x + 4.2, 5, 9.1), c), box((x - .1, 3, 6.9), (x + 1.2, 4.6, 9.1), c)]
    return e
def cane(cx, cz, h, s):
    e = [box((cx - .7, y, cz - .7), (cx + .7, y + 1.5, cz + .7), 'wr'[int(y / 1.5) % 2]) for y in [i * 1.5 for i in range(int(h / 1.5))]]; t = int(h / 1.5) * 1.5
    return e + [box((cx - .7, t, cz - .7), (cx + s * 1 + .7 if s > 0 else cx + .7, t + 1.4, cz + .7), 'w') if s > 0 else box((cx - 1.7, t, cz - .7), (cx + .7, t + 1.4, cz + .7), 'w'), box((min(cx + s * 1.4, cx + s * 3), t + .3, cz - .7), (max(cx + s * 1.4, cx + s * 3), t + 1.7, cz + .7), 'r'), box((min(cx + s * 2.4, cx + s * 3.8), t - 1.8, cz - .7), (max(cx + s * 2.4, cx + s * 3.8), t + .5, cz + .7), 'w')]
def canes(): return cane(6.6, 8, 12, -1) + cane(9.4, 8.6, 10.5, 1) + [box((5.4, 5, 6.8), (10.6, 6.6, 9.8), 'g'), box((7, 4.4, 6.2), (9, 7.2, 7.2), 'g'), mid(8, 0, 1, 'w')]
def bat(x, y, z, k): return [box((x - 1.2, y, z - .8), (x + 1.2, y + 2.6, z + .8), k), box((x - 1.2, y + 2.6, z - .5), (x - .5, y + 3.5, z + .5), k), box((x + .5, y + 2.6, z - .5), (x + 1.2, y + 3.5, z + .5), k), box((x - 4.6, y + .9, z - .2), (x - 1.2, y + 2.6, z + .2), k), box((x + 1.2, y + .9, z - .2), (x + 4.6, y + 2.6, z + .2), k), box((x - 4.6, y + .1, z - .2), (x - 3.7, y + 1, z + .2), k), box((x + 3.7, y + .1, z - .2), (x + 4.6, y + 1, z + .2), k), box((x - .8, y + 1.4, z - .95), (x - .25, y + 1.95, z - .7), 'o'), box((x + .25, y + 1.4, z - .95), (x + .8, y + 1.95, z - .7), 'o')]
def bats(): return bat(5, 8, 6, 'k') + bat(11, 4.4, 10, 'd') + bat(8.6, 1, 5.4, 'k') + [box((4.9, 11, 5.9), (5.1, 16, 6.1), 'S'), box((10.9, 7.4, 9.9), (11.1, 16, 10.1), 'S'), box((8.5, 4, 5.3), (8.7, 16, 5.5), 'S')]
def boo():
    def O(x, k): return [box((x, 4, 7.2), (x + 4.4, 5.4, 8.8), k), box((x, 10.6, 7.2), (x + 4.4, 12, 8.8), k), box((x, 5.4, 7.2), (x + 1.4, 10.6, 8.8), k), box((x + 3, 5.4, 7.2), (x + 4.4, 10.6, 8.8), k), box((x + 1.6, 7.2, 7), (x + 2.8, 8.8, 8.6), 'w')]
    # (it's seen from its north side: the letters go from east to west)
    return [box((.2, 12.6, 7.8), (15.8, 13.1, 8.2), 'k')] + O(.4, 'V') + O(5.8, 'o') + [box((14.2, 4, 7.2), (15.6, 12, 8.8), 'o'), box((11.6, 4, 7.2), (14.2, 5.3, 8.8), 'o'), box((11.6, 7.4, 7.2), (14.2, 8.7, 8.8), 'o'), box((11.6, 10.7, 7.2), (14.2, 12, 8.8), 'o'), box((11.1, 5.3, 7.2), (12.4, 7.4, 8.8), 'o'), box((11.1, 8.7, 7.2), (12.4, 10.7, 8.8), 'o')]
def grave(): return [mid(14, 0, 1.2, 'C', 9), box((3, 1, 7), (13, 11, 10), 'S'), box((4, 11, 7), (12, 12.6, 10), 'S'), box((5.6, 12.6, 7), (10.4, 13.6, 10), 'S'), box((4.6, 8.2, 6.8), (6, 10.6, 7), 'D'), box((7.2, 8.2, 6.8), (8.6, 10.6, 7), 'D'), box((9.8, 8.2, 6.8), (11.2, 10.6, 7), 'D'), box((5, 5.6, 6.8), (11, 6.4, 7), 'D'), box((6, 3.8, 6.8), (10, 4.6, 7), 'D'), box((11, 1, 4.4), (12.6, 3.6, 6), 'o'), box((11.5, 3.6, 4.9), (12.1, 4.4, 5.5), 'g'), box((3, 1, 5), (4.6, 2.2, 6.6), 'M')]
def eggs():
    e = [box((2, 14.6, 7.6), (14, 15.4, 8.4), 'n'), box((7.6, 14.6, 2), (8.4, 15.4, 14), 'n'), box((7.7, 15.4, 7.7), (8.3, 16, 8.3), 'n')]
    for x, z, y, k, b in ((2.8, 8, 8, 'P', 'w'), (13.2, 8, 6, 'L', 'Y'), (8, 2.8, 5, 'Y', 'P'), (8, 13.2, 9, 'V', 'w'), (8, 8, 2.4, 'M', 'Y')): e += [box((x - .1, y + 3.6, z - .1), (x + .1, 14.8, z + .1), 'w'), box((x - 1.3, y, z - 1.3), (x + 1.3, y + 2.8, z + 1.3), k), box((x - 1.4, y + 1, z - 1.4), (x + 1.4, y + 1.7, z + 1.4), b), box((x - .9, y + 2.8, z - .9), (x + .9, y + 3.6, z + .9), k)]
    return e
def hop(): return [box((3.6, 2, 7), (12.4, 9.4, 9), 'w'), box((4.4, 9, 7), (7, 15.4, 9), 'w'), box((9, 9, 7), (11.6, 15.4, 9), 'w'), box((5, 9.6, 6.8), (6.4, 14.4, 7.1), 'P'), box((9.6, 9.6, 6.8), (11, 14.4, 7.1), 'P'), box((5.2, 6, 6.8), (6.4, 7.6, 7.1), 'd'), box((9.6, 6, 6.8), (10.8, 7.6, 7.1), 'd'), box((7.3, 4.8, 6.6), (8.7, 5.8, 7.1), 'P'), box((7.2, 2.4, 6.8), (8.8, 3.8, 7.1), 'e'), box((4, 4.2, 6.8), (5.4, 5.2, 7.1), 'P'), box((10.6, 4.2, 6.8), (12, 5.2, 7.1), 'P'), box((4.4, .4, 6.8), (7.4, 2.6, 9.2), 'L'), box((8.6, .4, 6.8), (11.6, 2.6, 9.2), 'L'), box((7.2, .8, 6.6), (8.8, 2.2, 9.4), 'Y')]
def bunny(): return [mid(9, 0, 1, 'M'), box((5, 1, 5.6), (11, 7, 11), 'C'), box((5.6, 6.6, 4.4), (10.4, 11, 9), 'C'), box((5.8, 10.8, 6), (7.4, 15.6, 7.4), 'C'), box((8.6, 10.8, 6), (10.2, 15.6, 7.4), 'C'), box((5, 1, 3.8), (7.2, 2.6, 6), 'C'), box((8.8, 1, 3.8), (11, 2.6, 6), 'C'), box((6.8, 3, 11), (9.2, 5.4, 12.4), 'C'), box((6.4, 8.6, 4.2), (7.2, 9.6, 4.5), 'd'), box((8.8, 8.6, 4.2), (9.6, 9.6, 4.5), 'd'), box((7.6, 7.6, 4.1), (8.4, 8.3, 4.5), 'P'), box((5.4, 6, 4.8), (10.6, 7, 9.6), 'P'), box((8, 5, 4.4), (10, 7, 5.4), 'P')]
def facemask():
    """for spa night: a clay mask, the eyes and the mouth left clear, and a slice of cucumber over each eye. It's worn as a costume is, round the head"""
    m = lambda a, z, k: box(a, z, k); f = .5
    e = [m((1.8, 11, f), (14.2, 13.4, 1.2), 'M'), m((1.8, 6.2, f), (3.6, 11, 1.2), 'M'), m((12.4, 6.2, f), (14.2, 11, 1.2), 'M'), m((6.9, 6.2, f), (9.1, 11, 1.2), 'M'), m((1.8, 4.8, f), (14.2, 7.4, 1.2), 'M'), m((2.8, 2.6, f), (5.6, 4.9, 1.2), 'M'), m((10.4, 2.6, f), (13.2, 4.9, 1.2), 'M'), m((5.4, 2.4, f), (10.6, 3.2, 1.2), 'M')]
    for x in (5.2, 10.8): e += [m((x - 1.5, 7.7, f - .3), (x + 1.5, 10.7, f + .4), 'g'), m((x - 1.2, 8, f - .4), (x + 1.2, 10.4, f - .2), 'w'), m((x - .4, 8.8, f - .45), (x + .4, 9.6, f - .3), 'M')]
    return e
def planner():
    """a week to a page: a leather back, a ribbon, seven colored tabs and a pencil"""
    e = [box((2, 1, 7), (14, 15, 9), 'C'), box((2.6, 1.6, 6.6), (13.4, 14.4, 7), 'w'), box((2.6, 12.8, 6.4), (13.4, 14.4, 6.7), 'r'), box((14, 3, 7.4), (15, 13, 8.6), 't'), box((14.9, 2.6, 7.6), (15.5, 3.4, 8.4), 'd')]
    for i, k in enumerate('PoYMLVh'): y = 11.3 - i * 1.4; e += [box((3.2, y, 6.45), (4.4, y + .9, 6.65), k), box((5, y + .3, 6.5), (12.4 - (i * 7 % 4), y + .55, 6.62), 'D')]
    return e + [box((6, .2, 6.7), (7, 1.7, 7.1), 'r')]
def pillow(): return [box((1, 3.4, 5.6), (15, 12.6, 10.4), 'w'), box((2, 2.6, 6.2), (14, 13.4, 9.8), 'w'), box((2.4, 4.6, 4.9), (13.6, 11.4, 11.1), 'w'), box((0.4, 2.8, 7.2), (2, 4.4, 8.8), 'e'), box((14, 2.8, 7.2), (15.6, 4.4, 8.8), 'e'), box((0.4, 11.6, 7.2), (2, 13.2, 8.8), 'e'), box((14, 11.6, 7.2), (15.6, 13.2, 8.8), 'e')]
def candle(): return [mid(9, 2.8, 3.6, 'q'), mid(6, 2.6, 3, 'q'), mid(3.6, 3.6, 10, 'w'), box((9.6, 6, 7), (10.4, 9.2, 8.2), 'w'), mid(.6, 10, 11.2, 'd'), mid(1.5, 11, 13, 'o'), mid(.8, 12.6, 14.2, 'y')]


def balloon(x, y, z, r, k, tx=8, tz=8):
    e = [box((x - r, y - r * 1.05, z - r), (x + r, y + r * 1.05, z + r), k), box((x - r * .7, y - r * 1.3, z - r * .7), (x + r * .7, y + r * 1.25, z + r * .7), k), box((x - r * 1.15, y - r * .65, z - r * .65), (x + r * 1.15, y + r * .65, z + r * .65), k), box((x - r * .65, y - r * .65, z - r * 1.15), (x + r * .65, y + r * .65, z + r * 1.15), k),
         box((x - .35, y - r * 1.55, z - .35), (x + .35, y - r * 1.3, z + .35), k), box((x - r * .5, y + r * .3, z - r * 1.2), (x - r * .1, y + r * .75, z - r * 1.1), 'w')]
    n = 5; top = y - r * 1.55                                                 # (the string: a few short lengths, down to the weight)
    for i in range(n): a, b = i / n, (i + 1) / n; cx, cz = x + (tx - x) * (a + b) / 2, z + (tz - z) * (a + b) / 2; e.append(box((cx - .1, top + (1.4 - top) * b, cz - .1), (cx + .1, top + (1.4 - top) * a, cz + .1), 'e'))
    return e
def balloons(): return [mid(4, 0, 1.4, 'y'), mid(2.6, 1.4, 1.9, 'r')] + balloon(4.7, 10.6, 7.4, 2, 'r') + balloon(11.2, 10, 7, 2, 'b') + balloon(8, 13, 9.2, 2.1, 'y') + balloon(6.4, 8.6, 11, 1.7, 'P') + balloon(10.2, 12.8, 11, 1.6, 'V')
def streamers():
    e = [mid(2.4, 15, 16, 'y')]
    for i, (dx, dz, k) in enumerate(((1, 0, 'r'), (0, 1, 'L'), (-1, 0, 'P'), (0, -1, 'Y'), (.7, .7, 'V'), (-.7, -.7, 'M'))):
        for j in range(6): r = 1 + j * 1.05; y = 15.2 - 1.9 * j - .5 * (j % 2); s = .9 * math.sin(j * 1.9 + i); e.append(box((8 + dx * r - dz * s - .55, y - 1.9, 8 + dz * r + dx * s - .55), (8 + dx * r - dz * s + .55, y, 8 + dz * r + dx * s + .55), k))
    return e
def bunting():
    e = []
    for i in range(7):
        x = 1.6 + i * 2.13; y = 12 - 2.4 * math.sin(math.pi * (i + .5) / 7); k = 'rYLPMoV'[i]
        e += [box((x - 1.07, y, 7.8), (x + 1.07, y + .4, 8.2), 'w'), box((x - .95, y - 1.4, 7.7), (x + .95, y, 8.3), k), box((x - .6, y - 2.6, 7.75), (x + .6, y - 1.4, 8.25), k), box((x - .25, y - 3.4, 7.8), (x + .25, y - 2.6, 8.2), k)]
    return e
def pack(x, y, z, w, h, a, b): return [box((x - w, y, z - w), (x + w, y + h, z + w), a), box((x - w - .1, y - .02, z - .6), (x + w + .1, y + h + .1, z + .6), b), box((x - .6, y - .02, z - w - .1), (x + .6, y + h + .1, z + w + .1), b), box((x - 1.3, y + h, z - .5), (x - .1, y + h + 1, z + .5), b), box((x + .1, y + h, z - .5), (x + 1.3, y + h + 1, z + .5), b)]
def gifts(): return pack(5, 0, 6, 3.2, 5.6, 'P', 'w') + pack(11.6, 0, 7.6, 2.7, 4.4, 'b', 'y') + pack(7.4, 0, 12, 2.4, 3.4, 'Y', 'r') + pack(5.4, 5.7, 6.2, 2.2, 3.4, 'V', 'y')
# ---- 3.8f: Thanksgiving. The owner: "please add Thanksgiving decor"
def pumpkin(x, y, z, w, k='o'):
    h = w * 1.35; return [box((x - w, y, z - w * .62), (x + w, y + h, z + w * .62), k), box((x - w * .62, y, z - w), (x + w * .62, y + h, z + w), k), box((x - w * .84, y + .12, z - w * .84), (x + w * .84, y + h - .12, z + w * .84), 'O'), box((x - .35, y + h, z - .35), (x + .35, y + h + .28 * w + .5, z + .35), 'g')]
def corn(x, y, z, a): return [box((x - .7, y, z - 2.6), (x + .7, y + 1.4, z + 1.6), 'y', ([x, y + .7, z], 'y', a)), box((x - .95, y - .05, z + .6), (x + .95, y + 1.5, z + 3), 'M', ([x, y + .7, z], 'y', a))]
def cornucopia():
    # (a horn of wicker lying on its side, its mouth to the front, and the harvest falling out of it)
    e = [mid(14, 0, .5, 'R', 12)]
    for i, (z, w, y, dx) in enumerate(((5.4, 4.5, 0, 0), (7, 4.1, .2, 0), (8.6, 3.5, .6, .2), (10.2, 2.8, 1.4, .5), (11.6, 2.1, 2.6, .9), (12.8, 1.5, 4.2, 1.4), (13.6, 1, 5.8, 2))): c = 'sq'[i % 2] if i else 'n'; e += [box((8 + dx - w, .5 + y + w * .45, z), (8 + dx + w, .5 + y + w * 1.55, z + 1.75), c), box((8 + dx - w * .55, .5 + y, z + .03), (8 + dx + w * .55, .5 + y + 2 * w, z + 1.72), c), box((8 + dx - w * .8, .5 + y + w * .2, z + .015), (8 + dx + w * .8, .5 + y + w * 1.8, z + 1.735), c)]
    e += [box((4.4, 3.2, 5.2), (11.6, 6.8, 5.6), 't'), box((6, 1.4, 5.22), (10, 8.6, 5.6), 't')]
    e += pumpkin(5.4, .5, 3.4, 2) + pumpkin(10.9, .5, 4.4, 1.4) + corn(8.4, .5, 2.6, 22.5) + corn(9.6, 2, 4.2, -22.5)
    for x, y, z, k in ((7.6, 3.2, 4.6, 'r'), (8.9, 4.4, 4.9, 'R'), (7, 4.8, 5, 'M'), (12.6, .5, 2.4, 'r')): e += [box((x - .85, y, z - .85), (x + .85, y + 1.6, z + .85), k), box((x - .15, y + 1.6, z - .15), (x + .15, y + 2.1, z + .15), 't')]
    for i in range(8): x, y, z = 10.6 + (i * 7 % 3) * .75, .5 + (i // 4) * .75, 1.4 + (i % 3) * .75; e.append(box((x - .42, y, z - .42), (x + .42, y + .84, z + .42), 'G'))
    return e
def leaf(x, y, z, k, v, flat=0):
    # (a maple leaf: a middle, three points, a stem)
    d = .16; return [box((x - 1, y, z - d), (x + 1, y + 2, z + d), k), box((x - .45, y + 2, z - d), (x + .45, y + 3.1, z + d), k), box((x - 2, y + .7, z - d), (x - 1, y + 1.6, z + d), k), box((x + 1, y + .7, z - d), (x + 2, y + 1.6, z + d), k), box((x - .13, y - 1.1, z - d - .05), (x + .13, y + 2.2, z + d + .05), v)]
def leaves():
    e = [box((2, 14.8, 7.6), (14, 15.6, 8.4), 't'), box((7.6, 14.8, 2), (8.4, 15.6, 14), 't'), box((7.7, 15.6, 7.7), (8.3, 16, 8.3), 't')]
    for x, z, y, k, v in ((2.8, 8, 8.6, 'o', 'O'), (13.2, 8, 5.6, 'r', 'R'), (8, 2.8, 4, 'y', 'q'), (8, 13.2, 9.4, 'R', 't'), (5.4, 5.4, 1.6, 'O', 'R'), (10.6, 10.6, 2.6, 'q', 'n')): e += [box((x - .08, y + 2.8, z - .08), (x + .08, 14.9, z + .08), 'n')] + leaf(x, y, z, k, v)
    return e
def turkey():
    # (paper, for a wall, looking out from its north side)
    e = []
    for i, k in enumerate('RroyoOR'):
        a = math.pi * (i + .5) / 7
        for j in range(3): c = 3.4 + j * 1.75; x, y = 8 + c * math.cos(a), 5.6 + c * math.sin(a); w = 1.05 + j * .22; e.append(box((x - w, y - w, 7.9 - .04 * i - .3 * (2 - j)), (x + w, y + w, 8.5 + .01 * i + .1 * j), k if j < 2 else 'sywywys'[i]))
    e += [box((4.9, 1.6, 7), (11.1, 7.6, 8.6), 'C'), box((5.6, .9, 7.1), (10.4, 8.4, 8.6), 'C'), box((6.4, 2.2, 6.8), (9.6, 5.4, 7.1), 'n'), box((6.5, 6.6, 6.6), (9.5, 10.6, 8.4), 'C'), box((6.8, 8.6, 6.4), (7.5, 9.5, 6.7), 'w'), box((8.5, 8.6, 6.4), (9.2, 9.5, 6.7), 'w'), box((7, 8.7, 6.3), (7.4, 9.2, 6.5), 'd'), box((8.6, 8.7, 6.3), (9, 9.2, 6.5), 'd'),
          box((7.4, 7.6, 5.9), (8.6, 8.4, 6.7), 'o'), box((7.05, 6, 6.2), (7.75, 7.7, 6.6), 'r'), box((6.2, 0, 7.4), (6.8, 1.2, 8), 'o'), box((9.2, 0, 7.4), (9.8, 1.2, 8), 'o'), box((6.2, 10.4, 6.5), (9.8, 11, 8.6), 'k'), box((6.9, 11, 6.7), (9.1, 12.8, 8.4), 'k'), box((6.9, 11, 6.6), (9.1, 11.5, 8.5), 'y')]
    return e
def harvest(): return [box((1.4, 0, 4), (12, 6, 12), 'y'), box((3.2, -.05, 3.9), (4.2, 6.1, 12.1), 'r'), box((9.2, -.05, 3.9), (10.2, 6.1, 12.1), 'r'), box((1.3, 2.2, 3.95), (12.1, 2.6, 12.05), 'q'), box((1.3, 4.2, 3.95), (12.1, 4.6, 12.05), 'q')] + pumpkin(6.4, 6, 8, 3.1) + pumpkin(12.6, 0, 4, 2.2) + pumpkin(10.4, 6, 9.6, 1.4, 'w')[:2] + [box((10.1, 7.8, 9.3), (10.7, 8.7, 9.9), 'g')] + leaf(3.2, .9, 3.6, 'r', 'R') + corn(13.4, 0, 9.4, 22.5)
def partyhat(): return [mid(9.4 - i * 1.35, i * 2, i * 2 + 2, 'PLYPLY'[i]) for i in range(6)] + [mid(2.6, 11.6, 14, 'w'), box((6.9, 12, 6.4), (9.1, 13.6, 9.6), 'y'), box((6.4, 12, 6.9), (9.6, 13.6, 9.1), 'y')]
# ---- Valentine's Day decor (mirrors Thanksgiving 3.8f)
def heart(cx, cy, cz, s=1.0, k='r', d=0.45):
    return [
        box((cx - 1.6 * s, cy + 0.5 * s, cz - d), (cx - 0.1 * s, cy + 1.9 * s, cz + d), k),
        box((cx + 0.1 * s, cy + 0.5 * s, cz - d), (cx + 1.6 * s, cy + 1.9 * s, cz + d), k),
        box((cx - 1.3 * s, cy - 0.4 * s, cz - d), (cx + 1.3 * s, cy + 0.9 * s, cz + d), k),
        box((cx - 0.7 * s, cy - 1.3 * s, cz - d), (cx + 0.7 * s, cy - 0.2 * s, cz + d), k),
    ]
def roses():
    e = [mid(5.2, 0, 1.4, 'w', 5.2), mid(4.4, 1.4, 6.2, 'P', 4.4), mid(4.8, 3.6, 4.4, 'r', 4.8)]
    for x, z, h, k in ((6.6, 6.8, 9.6, 'r'), (9.4, 6.8, 9.0, 'P'), (8.0, 9.4, 10.2, 'r'), (6.8, 9.0, 8.6, 'w'), (9.2, 8.8, 9.4, 'r')):
        e += [box((x - .3, 5.4, z - .3), (x + .3, h, z + .3), 'g'), box((x - 1.0, h, z - 1.0), (x + 1.0, h + 1.8, z + 1.0), k)]
    return e
def hearts():
    e = [box((2, 14.8, 7.6), (14, 15.6, 8.4), 'P'), box((7.6, 14.8, 2), (8.4, 15.6, 14), 'P'), box((7.7, 15.6, 7.7), (8.3, 16, 8.3), 'r')]
    for x, z, y, k, s in ((3.2, 8, 8.4, 'r', .75), (12.8, 8, 6.0, 'P', .7), (8, 3.2, 4.6, 'w', .65), (8, 12.8, 9.2, 'r', .75), (6.0, 6.0, 2.2, 'P', .8)):
        e += [box((x - .08, y + 1.3, z - .08), (x + .08, 14.9, z + .08), 'w')] + heart(x, y, z, s, k, .22)
    return e
def valbanner():
    return [box((.4, 13.0, 7.7), (15.6, 13.6, 8.3), 'w')] + heart(4.2, 8.2, 8.0, 1.05, 'r', .5) + heart(8.0, 7.4, 8.0, 1.25, 'P', .55) + heart(11.8, 8.2, 8.0, 1.05, 'r', .5)
def choco():
    e = [mid(10.8, 0, 2.6, 'r', 8.4), mid(11.4, 2.4, 3.1, 'P', 9.0), box((2.6, 1.1, 3.7), (13.4, 1.6, 12.3), 'w')]
    for i, x in enumerate((4.8, 8.0, 11.2)):
        for j, z in enumerate((6.2, 9.8)):
            e.append(box((x - 1.1, 2.8, z - 1.1), (x + 1.1, 4.1, z + 1.1), 'C' if (i + j) % 2 == 0 else 't'))
    return e + heart(8.0, 4.8, 8.0, 0.7, 'r', 0.3)
# ---- New Year's decor
def nyball():
    e = [mid(6.4, 0, 1.2, 'k', 6.4), mid(1.4, 1.2, 8.2, 'q', 1.4), mid(5.6, 8.0, 13.6, 'w', 5.6), mid(4.4, 7.4, 14.2, 'S', 4.4), mid(6.4, 9.0, 12.6, 'e', 6.4)]
    for x, y, z, k in ((5.1, 10.6, 5.1, 'y'), (10.9, 10.6, 5.1, 'L'), (5.1, 10.6, 10.9, 'L'), (10.9, 10.6, 10.9, 'y'), (8, 14.2, 8, 'y')):
        e.append(box((x - .65, y - .65, z - .65), (x + .65, y + .65, z + .65), k))
    return e
def confetti():
    e = [box((2, 14.8, 7.6), (14, 15.6, 8.4), 'y'), box((7.6, 14.8, 2), (8.4, 15.6, 14), 'y'), box((7.7, 15.6, 7.7), (8.3, 16, 8.3), 'w')]
    for x, z, y, k in ((3.2, 8, 8.0, 'y'), (12.8, 8, 5.8, 'w'), (8, 3.2, 4.4, 'L'), (8, 12.8, 9.0, 'q'), (5.8, 5.8, 2.6, 'y'), (10.2, 10.2, 3.8, 'w')):
        e += [box((x - .08, y + 1.2, z - .08), (x + .08, 14.9, z + .08), 'S'), box((x - .7, y, z - .2), (x + .7, y + 1.2, z + .2), k)]
    return e
def nyclock():
    e = [box((2.5, 2.5, 7.4), (13.5, 13.5, 8.6), 'q'), box((3.4, 3.4, 7.1), (12.6, 12.6, 7.8), 'w'), box((7.7, 8.0, 6.7), (8.3, 11.4, 7.2), 'k'), box((7.7, 7.7, 6.7), (10.2, 8.3, 7.2), 'k'), box((7.4, 7.4, 6.5), (8.6, 8.6, 7.1), 'y')]
    for cx, cy in ((8, 11.8), (8, 4.2), (4.2, 8), (11.8, 8)): e.append(box((cx - .4, cy - .4, 6.8), (cx + .4, cy + .4, 7.2), 'y'))
    return e
def champagne():
    return [mid(5.8, 0, 5.8, 'S', 5.8), mid(6.4, 5.4, 6.2, 'w', 6.4), box((6.6, 3.8, 6.6), (8.2, 11.2, 8.2), 'g'), box((6.8, 11.2, 6.8), (8.0, 13.0, 8.0), 'y'), box((8.6, 4.8, 8.6), (10.0, 8.8, 10.0), 'L'), box((8.4, 8.8, 8.4), (10.2, 9.5, 10.2), 'w')]
FLAT = ('home_star', 'home_wreath', 'home_wreath_h', 'home_wreath_e', 'home_wreath_b', 'home_stockings', 'home_boo', 'home_hop', 'home_bunting', 'home_wreath_t', 'home_turkey', 'home_wreath_v', 'home_valbanner', 'home_wreath_n', 'home_nyclock')
def held(n):
    """how it looks as a thing in your pocket and your hand (the world's own are drawn plain, and don't use these)"""
    gui = {'rotation': [0, 180, 0], 'scale': [.95] * 3} if n in FLAT else {'rotation': [24, 215, 0], 'scale': [.78] * 3}
    return {'gui': gui, 'ground': {'translation': [0, 3, 0], 'scale': [.45] * 3}, 'thirdperson_righthand': {'rotation': [0, 180, 0], 'translation': [0, 2, 1], 'scale': [.42] * 3}, 'thirdperson_lefthand': {'rotation': [0, 180, 0], 'translation': [0, 2, 1], 'scale': [.42] * 3},
            'firstperson_righthand': {'rotation': [0, 200, 0], 'translation': [1, 2.5, 0], 'scale': [.42] * 3}, 'firstperson_lefthand': {'rotation': [0, 160, 0], 'translation': [1, 2.5, 0], 'scale': [.42] * 3}}


# 4.5: OUT TO PLAY (life/Outside)
def ball():
    e = [mid(8, 6, 10, 'r'), mid(6, 4.6, 11.4, 'r')]; e += [box((4, 7.3, 4), (12, 8.7, 12), 'w')]; e = [box((4.6, 5, 4.6), (11.4, 11, 11.4), 'r'), box((4, 6, 5), (12, 10, 11), 'b'), box((5, 6, 4), (11, 10, 12), 'y'), box((5, 4, 5), (11, 12, 11), 'w'), box((6.4, 3.8, 6.4), (9.6, 12.2, 9.6), 'r')]
    return e
def frisbee(): return [box((3, 7.4, 1.6), (13, 8.1, 14.4), 'r'), box((1.6, 7.41, 3), (14.4, 8.09, 13), 'r'), box((2.2, 7.42, 2.2), (13.8, 8.08, 13.8), 'r'), box((3.4, 6.6, 1.5), (12.6, 7.5, 2.3), 'o'), box((3.4, 6.6, 13.7), (12.6, 7.5, 14.5), 'o'), box((1.5, 6.6, 3.4), (2.3, 7.5, 12.6), 'o'), box((13.7, 6.6, 3.4), (14.5, 7.5, 12.6), 'o'), box((5, 8.05, 5), (11, 8.35, 11), 'w'), box((6.5, 8.3, 6.5), (9.5, 8.55, 9.5), 'y')]
def rope():
    """a loop, hanging from two hands: turned about them by the server"""
    e = []; n = 17
    for i in range(n):
        a = math.pi * i / (n - 1); x, y = 8 - 6.6 * math.cos(a) * (1 if math.sin(a) < .5 else 1.0), 8 - 13 * math.sin(a) ** .72; e.append((x, y))
    o = [box((min(p[0], q[0]) - .28, min(p[1], q[1]) - .28, 7.72), (max(p[0], q[0]) + .28 if abs(p[0] - q[0]) > abs(p[1] - q[1]) else min(p[0], q[0]) + .28, max(p[1], q[1]) + .28 if abs(p[0] - q[0]) <= abs(p[1] - q[1]) else min(p[1], q[1]) + .28, 8.28), 'w' if i % 2 else 'P') for i, (p, q) in enumerate(zip(e, e[1:]))]
    return o + [box((x - .5, 7.2, 6.9), (x + .5, 8.3, 9.1), 'r') for x in (1.4, 14.6)]


def stains(A):
    """5.4, the owner: "They can get paint stains on their clothes and wash off by a cauldron. Also allow them to get flour stains on them whilst baking": dabs that stand a hair out from the front of a body, or on a cheek (life/Smudge wears them on the part, as it is, whatever outfit's over it)"""
    import glob, random, re
    for p in sorted(glob.glob(A + 'models/item/*_*.json')):
        n = os.path.basename(p)[:-5]
        if not re.fullmatch(r'(em|av|pq|ce|le|cec2|cec|kb|cf|ge|nb|ni|om|as|dw|ps|fy|kt|dm|emkw|kw|sk|pd|gq|lb|tu|dd|bn)_(body|head)', n): continue
        els = [e for e in json.load(open(p)).get('elements', []) if 'rotation' not in e]
        if not els: continue
        head = n.endswith('head'); big = max(els, key=lambda e: math.prod(e['to'][i] - e['from'][i] for i in range(3))); a, b = big['from'], big['to']; w, h = b[0] - a[0], b[1] - a[1]
        def front(x, y): z = [e['from'][2] for e in els if e['from'][0] <= x <= e['to'][0] and e['from'][1] <= y <= e['to'][1]]; return min(z) if z else a[2]
        for kind, ks in (('paint', 'rybPoh'), ('flour', 'wwe')):
            r = random.Random(n + kind); o = []
            spots = [(.15, .12, .9), (.84, .15, .7)] if head else [(.2, .78, 1.2), (.7, .62, 1.5), (.35, .42, 1.0), (.82, .32, .9), (.55, .2, 1.3), (.12, .5, .8)]
            for i, (u, v, q) in enumerate(spots):
                q *= w / (10.4 if head else 6.4); x, y = a[0] + w * u, a[1] + h * v; z = front(x, y); k = ks[(i + (kind == 'paint' and head)) % len(ks)]; d = .1 if head else .5
                o += [box((x - q / 2, y - q / 2, z - d), (x + q / 2, y + q / 2, z + .1), k), box((x - q * .8, y - q * .2, z - d * .9), (x - q * .4, y + q * .25, z + .1), k), box((x + q * .1, y - q * (1.0 if kind == 'paint' else .75), z - d * .85), (x + q * .4, y - q * .4, z + .1), k)]
                if kind == 'flour': o += [box((x + q * (.6 + .5 * r.random()), y + q * (.7 * r.random()), z - d * .8), (x + q * 1.25, y + q * .95, z + .1), 'w')]
            json.dump({'textures': {'c': 'bm:block/homelife', 'particle': 'bm:block/homelife'}, 'elements': [painted('stain', e) for e in o]}, open(A + f'models/item/stain_{kind}_{n}.json', 'w'), separators=(',', ':'))
            json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/stain_{kind}_{n}'}}, open(A + f'items/stain_{kind}_{n}.json', 'w'), separators=(',', ':'))


def models(): return {**outside_art.models(box), 'home_ball': ball(), 'home_frisbee': frisbee(), 'home_rope': rope(), 'home_wreath_n': ring('y', 'w', 'LyS', 'y', 'w'), 'home_nyball': nyball(), 'home_confetti': confetti(), 'home_nyclock': nyclock(), 'home_champagne': champagne(), 'home_wreath_v': ring('r', 'P', 'wPr', 'r', 'w'), 'home_roses': roses(), 'home_hearts': hearts(), 'home_valbanner': valbanner(), 'home_choco': choco(), 'home_cornucopia': cornucopia(), 'home_wreath_t': ring('o', 'R', 'yrqO', 'R', 'y'), 'home_leaves': leaves(), 'home_turkey': turkey(), 'home_harvest': harvest(), 'home_balloons': balloons(), 'home_streamers': streamers(), 'home_bunting': bunting(), 'home_gifts': gifts(), 'home_partyhat': partyhat(), 'home_wreath_b': ring('r', 'b', 'YPLV', 'y', 'r'), 'home_facemask': facemask(), 'home_planner': planner(), 'home_star': star(), 'home_mistletoe': mistletoe(), 'home_stockings': stockings(), 'home_canes': canes(), 'home_wreath_h': ring('k', 'd', 'oV', 'o', 'V'), 'home_bats': bats(), 'home_boo': boo(), 'home_grave': grave(), 'home_wreath_e': ring('M', 'h', 'PYLwV', 'P', 'Y'), 'home_eggs': eggs(), 'home_hop': hop(), 'home_bunny': bunny(), 'home_pillow': pillow(), 'home_candle': candle(), 'home_basket': basket(), 'home_tree': tree(), 'home_wreath': wreath(), 'home_present_0': present('r', 'y'), 'home_present_1': present('b', 'w'), 'home_present_2': present('h', 'r'), 'home_broom': broom(), 'home_witch': witch(), 'home_santa': santa(), 'home_ghost': ghost()}


def apply(root):
    A = root + '/assets/bm/'; os.makedirs(A + 'textures/block', exist_ok=True); painted('', box((0, 0, 0), (1, 1, 1), 'g')); ATLAS.image().save(A + 'textures/block/homelife.png')
    for n, e in models().items():
        for b in e: assert all(-16 <= v <= 32 for v in b['from'] + b['to']), n
        e = [painted(n, b) if 'k' in b else b for b in e]
        json.dump({'textures': {'c': 'bm:block/homelife', 'particle': 'bm:block/homelife'}, 'display': held(n), 'elements': e}, open(A + f'models/item/{n}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{n}'}}, open(A + f'items/{n}.json', 'w'), separators=(',', ':'))
    stains(A)
    lightsheet().save(A + 'textures/block/homelights.png'); json.dump({'animation': {'interpolate': True, 'frametime': 24}}, open(A + 'textures/block/homelights.png.mcmeta', 'w'))
    for s in LIGHTS:
        for long in (1, 3):
            n = f'home_lights_{s}_{long}'
            json.dump({'textures': {'l': 'bm:block/homelights', 'particle': 'bm:block/homelights'}, 'elements': lights(s, long)}, open(A + f'models/item/{n}.json', 'w'), separators=(',', ':'))
            json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{n}'}}, open(A + f'items/{n}.json', 'w'), separators=(',', ':'))
    print('homelife_art:', len(models()), 'models')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
