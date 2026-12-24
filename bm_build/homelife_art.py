"""LIFE AT HOME (3.7p): a Christmas tree, a wreath for a frame, a present, a broom, and what they go as at Halloween (a witch's hat, a sheet with eyes, a Santa hat for the other one). Little models, all of a palette, no textures of anybody else's.
apply(root) is run by gen_rp; on its own (python3 homelife_art.py) it puts them in the pack already built, and says so in its stamp."""
import json, math, os
from PIL import Image

PAL = {'g': '#2f6b3a', 'h': '#3d8549', 'i': '#24552d', 't': '#6b4a2b', 'y': '#ffd84a', 'r': '#c8343a', 'b': '#3f7fd0', 'w': '#f4f1ea', 'o': '#e58a2e', 'n': '#8a6236', 's': '#d9b45a', 'q': '#c29a3f', 'k': '#2a2333', 'p': '#5b3a86', 'e': '#e8e6f0', 'd': '#17141d'}
KEYS = list(PAL)
ALL = ('up', 'down', 'north', 'south', 'east', 'west')


def sheet():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for n, k in enumerate(KEYS):
        c = tuple(int(PAL[k][i:i + 2], 16) for i in (1, 3, 5)); x, y = n % 8 * 2, n // 8 * 2
        for i in range(2):
            for j in range(2): d = (-7, 0, 4, -3)[i + 2 * j]; im.putpixel((x + i, y + j), tuple(max(0, min(255, v + d)) for v in c) + (255,))
    return im


def box(a, b, k, rot=None):
    n = KEYS.index(k); u, v = n % 8 * 2, n // 8 * 2
    e = {'from': [round(x, 3) for x in a], 'to': [round(x, 3) for x in b], 'faces': {f: {'uv': [u, v, u + 2, v + 2], 'texture': '#c'} for f in ALL}}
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
    e = [mid(1, 5, 24, 'n'), mid(3.2, 4, 6, 'r', 2.2), mid(4.4, 2, 4, 's', 2.4), mid(5.8, -1, 2, 's', 2.8)]
    for i, x in enumerate((-2.6, -1.3, 0, 1.3, 2.6)): e.append(box((8 + x - .5, -2.4 - .3 * (i % 2), 6.9), (8 + x + .5, -1, 9.1), 'q'))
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


def models(): return {'home_tree': tree(), 'home_wreath': wreath(), 'home_present_0': present('r', 'y'), 'home_present_1': present('b', 'w'), 'home_present_2': present('h', 'r'), 'home_broom': broom(), 'home_witch': witch(), 'home_santa': santa(), 'home_ghost': ghost()}


def apply(root):
    A = root + '/assets/bm/'; os.makedirs(A + 'textures/block', exist_ok=True); sheet().save(A + 'textures/block/homelife.png')
    for n, e in models().items():
        for b in e: assert all(-16 <= v <= 32 for v in b['from'] + b['to']), n
        json.dump({'textures': {'c': 'bm:block/homelife', 'particle': 'bm:block/homelife'}, 'elements': e}, open(A + f'models/item/{n}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{n}'}}, open(A + f'items/{n}.json', 'w'), separators=(',', ':'))
    print('homelife_art:', len(models()), 'models')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
