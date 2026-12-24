"""CUPS (the owner: "followers dont hold their tea cups correctly"): a tea cup on its saucer and a mug of coffee, little models that sit in a hand (life/Care, "cup"), and a flask for whoever's at the brewing stand (life/Brew).
apply(root) is run by gen_rp; on its own (python3 cups_art.py) it puts them in the pack already built, and says so in its stamp."""
import json, os
from PIL import Image

PAL = {'w': '#f6f1e6', 'v': '#ddd3bf', 'p': '#e58fae', 'g': '#d8b14a', 't': '#a4622a', 'c': '#3b2314', 'k': '#4a342a', 'r': '#7a4a36', 'f': '#c9e6ee', 'q': '#7f5bd0', 'o': '#8a5a33'}
KEYS = list(PAL)


def sheet():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for n, k in enumerate(KEYS):
        c = tuple(int(PAL[k][i:i + 2], 16) for i in (1, 3, 5)); x, y = n % 8 * 2, n // 8 * 2
        for i in range(2):
            for j in range(2): d = (-6, 0, 3, -3)[i + 2 * j]; im.putpixel((x + i, y + j), tuple(max(0, min(255, v + d)) for v in c) + (255,))
    return im


def box(a, b, k, only=None):
    n = KEYS.index(k); u, v = n % 8 * 2, n // 8 * 2
    return {'from': list(a), 'to': list(b), 'faces': {f: {'uv': [u, v, u + 2, v + 2], 'texture': '#c'} for f in (only or ('up', 'down', 'north', 'south', 'east', 'west'))}}


def cup(body, trim, drink, x0, x1, y0, y1, saucer):
    w = 0.9; e = [box((x0, y0, x0), (x1, y0 + w, x1), body), box((x0, y0, x0), (x1, y1, x0 + w), body), box((x0, y0, x1 - w), (x1, y1, x1), body), box((x0, y0, x0 + w), (x0 + w, y1, x1 - w), body), box((x1 - w, y0, x0 + w), (x1, y1, x1 - w), body),
             box((x0 + w, y0 + w, x0 + w), (x1 - w, y1 - 1.1, x1 - w), drink, ('up',))]
    for a, b in (((x0 - .06, y1 - .9, x0 - .06), (x1 + .06, y1 - .3, x0 + .04)), ((x0 - .06, y1 - .9, x1 - .04), (x1 + .06, y1 - .3, x1 + .06)), ((x0 - .06, y1 - .9, x0), (x0 + .04, y1 - .3, x1)), ((x1 - .04, y1 - .9, x0), (x1 + .06, y1 - .3, x1))): e.append(box(a, b, trim))
    h = (y1 - y0) / 2 + y0
    e += [box((x1, h + 1.2, 7.4), (x1 + 2.2, h + 2.0, 8.6), body), box((x1, h - 1.8, 7.4), (x1 + 2.2, h - 1.0, 8.6), body), box((x1 + 1.5, h - 1.0, 7.4), (x1 + 2.2, h + 1.2, 8.6), body)]
    if saucer: e += [box((x0 - 2.2, y0 - .9, x0 - 1.2), (x1 + 2.2, y0 - .2, x1 + 1.2), 'v'), box((x0 - 1.2, y0 - .9, x0 - 2.2), (x1 + 1.2, y0 - .2, x1 + 2.2), 'v')]
    return e


def models():
    flask = [box((4.5, 2, 4.5), (11.5, 8, 11.5), 'f'), box((5.2, 2.6, 5.2), (10.8, 6.4, 10.8), 'q'), box((6, 8, 6), (10, 9.4, 10), 'f'), box((6.8, 9.4, 6.8), (9.2, 12.4, 9.2), 'f'), box((6.4, 12.4, 6.4), (9.6, 13.2, 9.6), 'v'), box((7, 13.2, 7), (9, 14.6, 9), 'o')]
    return {'tea_cup': cup('w', 'p', 't', 4, 12, 3.2, 10, True), 'coffee_mug': cup('r', 'g', 'c', 4, 12, 2, 11, False), 'brew_flask': flask}


def apply(root):
    A = root + '/assets/bm/'; os.makedirs(A + 'textures/block', exist_ok=True); sheet().save(A + 'textures/block/cups.png')
    for n, e in models().items():
        json.dump({'textures': {'c': 'bm:block/cups', 'particle': 'bm:block/cups'}, 'elements': e}, open(A + f'models/item/{n}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{n}'}}, open(A + f'items/{n}.json', 'w'), separators=(',', ':'))
    print('cups_art: a cup, a mug and a flask')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
