"""7.1: BLOCKY FIGURES, one pixel to a unit, as the game's own mobs are made: every box a whole number of pixels, every face painted for itself (so an edge is lit where there IS an edge). DRAFTS so far.
    F = Fig('goose', px=34); F.box((x0, y0, z0), (x1, y1, z1), skin, rot=(x, y, z), at=origin); F.write(folder, name) -> a model and its sheet. Front is -z, y 0 is the ground, and px how many pixels make a block."""
import json, math, os, random
from PIL import Image
def h(c): c = c.lstrip('#'); return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
def ramp(*c): return [h(x) for x in c]
class Skin:
    """how a face is painted: a ramp (dark to light), a pattern, how strongly its edges show, and what's drawn on it by hand {face: (x, y, rows, palette)}"""
    def __init__(s, cols, pat='grain', edge=1, art=None, light=0, a=255): s.c = ramp(*cols); s.pat = pat; s.edge = edge; s.art = art or {}; s.light = light; s.a = a
    def on(s, **art): t = Skin([], s.pat, s.edge, None, s.light, s.a); t.c = s.c; t.art = {**s.art, **art}; return t
    def face(s, f, w, hh, r):
        n = len(s.c); mid = (n - 1) / 2; L = [[mid + {'up': .7, 'down': -1}.get(f, 0)] * w for _ in range(hh)]; p = s.pat; ph = r.randrange(4)
        def add(x, y, d):
            if 0 <= x < w and 0 <= y < hh: L[y][x] += d
        if p in ('grain', 'fur', 'stone', 'leaf', 'cloth', 'cap'):
            for _ in range(max(1, w * hh // {'grain': 14, 'fur': 7, 'stone': 9, 'leaf': 5, 'cloth': 22, 'cap': 26}[p])):
                x, y, d = r.randrange(w), r.randrange(hh), r.choice((-1, 1, -1) if p != 'leaf' else (-1.3, 1, -1, 1.4)); a, b = {'grain': (2, 1), 'fur': (1, 3), 'stone': (3, 2), 'leaf': (2, 2), 'cloth': (1, 2), 'cap': (3, 1)}[p]
                for j in range(r.randint(1, b)):
                    for i in range(r.randint(1, a)): L[(y + j) % hh][(x + i) % w] = mid + d + {'up': .7, 'down': -1}.get(f, 0)
        if p == 'feather':
            for y in range(hh):
                for x in range(w):
                    k = (y + ph) // 4; q = (x + (k % 2) * 2) % 4; v = (y + ph) % 4; L[y][x] += (-1.2 if v == 3 and q in (1, 2) else -1.2 if v == 2 and q in (0, 3) else .7 if v == 0 and q in (1, 2) else 0)
        if p == 'scale':
            for y in range(hh):
                for x in range(w):
                    k = (y + ph) // 3; q = (x + (k % 2) * 2) % 4; v = (y + ph) % 3; L[y][x] += (-1.3 if q == 3 or v == 2 and q != 1 else 1 if v == 0 and q == 1 else 0)
        if p == 'quill':
            for x in range(w): [add(x, y, (-1.1 if x % 3 == 2 else .5 if x % 3 == 0 else 0)) for y in range(hh)]
        if p == 'plate':
            for y in range(hh):
                for x in range(w):
                    if x % 12 == 11 or y % 10 == 9: L[y][x] -= 1
        if p == 'moss':                                    # (hanging in ragged layers)
            for x in range(w):
                y = -r.randrange(4)
                while y < hh:
                    n = r.choice((4, 5, 6, 7)); [add(x, y + i, (1.1 if i == 0 else .4 if i < 2 else 0 if i < n - 2 else -.6 if i < n - 1 else -1.4)) for i in range(n)]; y += n
        if p == 'crystal':
            for y in range(hh):
                for x in range(w): L[y][x] += 1.4 if x == w // 3 else -.9 if x > w * .6 else .3 if (x + y) % 5 == 0 else 0
        if p == 'gloss':
            for y in range(hh):
                for x in range(w): L[y][x] += 1.6 if y in (1, 2) and w * .15 < x < w * .5 and f != 'down' else -.5 if y > hh * .7 else 0
        if p == 'dread':                                   # (dread_chitin's own weave: plates of five, black between)
            for y in range(hh):
                for x in range(w): L[y][x] = 0 if x % 6 == 5 or y % 5 == 4 else mid + (1 if y % 5 == 0 else 0)
        if p == 'flat': pass
        if s.edge and f != 'down':
            for x in range(w): add(x, 0, .8 * s.edge); add(x, hh - 1, -.9 * s.edge)
            if w > 3: [add(w - 1, y, -.6 * s.edge) for y in range(hh)]; [add(0, y, .35 * s.edge) for y in range(hh)]
        im = Image.new('RGBA', (w, hh)); q = im.load()
        for y in range(hh):
            for x in range(w): q[x, y] = s.c[max(0, min(n - 1, int(round(L[y][x]))))] + (s.a,)
        if p == 'plate' and w > 6 and hh > 6:
            for x, y in ((1, 1), (w - 2, 1), (1, hh - 2), (w - 2, hh - 2)): q[x, y] = s.c[-1] + (s.a,)
        if p == 'leaf':                                   # (the holes vanilla's leaves have)
            for _ in range(w * hh // 22): q[r.randrange(w), r.randrange(hh)] = tuple(int(v * .55) for v in s.c[0]) + (255,)
        for a in ([s.art[f]] if f in s.art and isinstance(s.art[f], tuple) else s.art.get(f, [])):
            x0, y0, rows, pal = a
            for j, row in enumerate(rows):
                for i, c in enumerate(row):
                    if c in pal and 0 <= x0 + i < w and 0 <= y0 + j < hh: q[x0 + i, y0 + j] = h(pal[c]) + (255,)
        return im
class Fig:
    def __init__(s, name, px): s.n, s.px, s.b, s.r = name, px, [], random.Random(name)
    def box(s, a, b, skin, rot=None, at=None, both=False):
        a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]; s.b.append((a, b, skin, rot, at or [(p + q) / 2 for p, q in zip(a, b)]))
        if both:
            m = Skin([], skin.pat, skin.edge, None, skin.light, skin.a); m.c = skin.c; m.art = {{'east': 'west', 'west': 'east'}.get(k, k): v for k, v in skin.art.items()}
            r2 = rot and (rot[0], -rot[1], -rot[2]); o = s.b[-1][4]; s.b.append(([-b[0], a[1], a[2]], [-a[0], b[1], b[2]], m, r2, [-o[0], o[1], o[2]]))
    def write(s, folder, name=None):
        name = name or s.n; tiles = []
        for i, (a, b, sk, rot, o) in enumerate(s.b):
            d = [max(1, int(round(q - p))) for p, q in zip(a, b)]
            for f, (w, hh) in dict(north=(d[0], d[1]), south=(d[0], d[1]), east=(d[2], d[1]), west=(d[2], d[1]), up=(d[0], d[2]), down=(d[0], d[2])).items(): tiles.append((hh, w, i, f, sk.face(f, w, hh, s.r)))
        W = 64
        while True:
            x = y = row = 0; pos = {}; ok = True
            for hh, w, i, f, im in sorted(tiles, key=lambda t: (-t[0], -t[1], t[2], t[3])):
                if x + w > W: x, y, row = 0, y + row, 0
                if w > W or y + hh > W: ok = False; break
                pos[i, f] = (x, y, w, hh, im); x += w; row = max(row, hh)
            if ok: break
            W *= 2
        A = Image.new('RGBA', (W, W)); k = 16 / W; E = []
        for (x, y, w, hh, im) in pos.values(): A.paste(im, (x, y))
        for i, (a, b, sk, rot, o) in enumerate(s.b):
            e = {'from': [v + 8 for v in a], 'to': [v + 8 for v in b], 'faces': {f: {'uv': [round(v * k, 5) for v in (pos[i, f][0], pos[i, f][1], pos[i, f][0] + pos[i, f][2], pos[i, f][1] + pos[i, f][3])], 'texture': '#t'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if rot: e['rotation'] = {'origin': [v + 8 for v in o], 'x': rot[0], 'y': rot[1], 'z': rot[2]}
            if sk.light: e['light_emission'] = sk.light; e['shade'] = False
            E.append(e)
        for d in ('models/item', 'textures/block'): os.makedirs(f'{folder}/bm/{d}', exist_ok=True)
        A.save(f'{folder}/bm/textures/block/{name}.png'); json.dump({'textures': {'t': f'bm:block/{name}', 'particle': f'bm:block/{name}'}, 'elements': E}, open(f'{folder}/bm/models/item/{name}.json', 'w')); return dict(m='bm:' + name, t=[0, 0, 0], l=[0, 0, 0, 1], r=[0, 0, 0, 1], s=[16 / s.px] * 3)
