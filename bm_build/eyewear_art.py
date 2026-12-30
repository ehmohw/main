"""3.8a: GLASSES AND SUNGLASSES (life/Eyewear). The owner: "sunglasses, regular glasses ... these carry over to when they're active followers ... and make sure it scales for larger followers".
One pair of each, drawn once: its lenses' middles are 6 apart, about the middle of the model. data/bmcompanion/eyes.json says where every head's eyes are (x, y, z, how far apart, how far the face leans), read off the pack (trance_art knows, and deep_trance_art
for the four with faces of their own); the server sizes a pair by that, so they fit a fish and a dragon alike.
apply(root): run by gen_rp last; on its own it does the pack already built. python3 eyewear_art.py"""
import json, glob, math, os, re, sys
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
#   a lens: ten cells by eight, half a unit each. # the frame, o the glass
ROUND = '..######..|.##oooo##.|##oooooo##|#oooooooo#|#oooooooo#|##oooooo##|.##oooo##.|..######..'
SQUARE = '##########|#oooooooo#|#oooooooo#|#oooooooo#|#oooooooo#|#oooooooo#|##########|..........'
SLIM = '..........|..........|##########|#oooooooo#|#oooooooo#|#oooooooo#|##########|..........'
CAT = '########..|#oooooo###|#ooooooo##|#oooooooo#|##oooooo##|.########.|..........|..........'      # (its corner goes up at the outside: mirrored on the other)
HALF = '..........|..........|..........|##########|#oooooooo#|##oooooo##|.########.|..........'
BIG = '##########|##########|#oooooooo#|#oooooooo#|#oooooooo#|##oooooo##|.########.|..........'
DROP = '##########|#oooooooo#|#oooooooo#|#oooooooo#|##oooooo##|.##oooo##.|..######..|..........'
HEART = '.###..###.|#ooo##ooo#|#oooooooo#|#oooooooo#|##oooooo##|.##oooo##.|..##oo##..|...####...'
PIXEL = '##########|##########|##########|.########.|..######..|..........|..........|..........'
#    kind: (shape, frame, the frame's dark side, glass)
PAIRS = {'round_gold': (ROUND, (232, 190, 84), (176, 130, 44), (214, 238, 255, 60)), 'round_black': (ROUND, (44, 42, 50), (24, 22, 30), (214, 238, 255, 60)), 'square_black': (SQUARE, (44, 42, 50), (24, 22, 30), (214, 238, 255, 60)),
         'slim_black': (SLIM, (36, 34, 42), (20, 18, 26), (214, 238, 255, 60)), 'square_red': (SQUARE, (204, 58, 62), (146, 34, 44), (214, 238, 255, 60)), 'cat_purple': (CAT, (150, 92, 206), (104, 58, 156), (232, 222, 255, 60)), 'half_silver': (HALF, (206, 212, 222), (146, 152, 166), (214, 238, 255, 60)),
         'sun_black': (BIG, (36, 34, 42), (20, 18, 26), (24, 24, 34, 236)), 'sun_aviator': (DROP, (232, 190, 84), (176, 130, 44), (74, 56, 34, 228)), 'sun_white': (BIG, (244, 244, 248), (196, 198, 210), (52, 92, 170, 226)),
         'sun_heart': (HEART, (232, 62, 106), (170, 34, 74), (255, 128, 172, 200)), 'sun_pixel': (PIXEL, (18, 18, 22), (10, 10, 14), (18, 18, 22, 255))}


def model(i, shape):
    rows = shape.split('|'); u = lambda c: [c * 2 + .4, i + .3, c * 2 + 1.6, i + .7]                # (the palette: a row to a pair; frame, its dark, glass, glint)
    F, D, G, W = u(0), u(1), u(2), u(3); e = []
    def cube(a, b, front=F, side=D):
        e.append({'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': {d: {'uv': front if d in ('north', 'up') else side, 'texture': '#p'} for d in ('north', 'south', 'east', 'west', 'up', 'down')}})
    for s in (-1, 1):
        for r, row in enumerate(rows):
            y = 8 + 2 - r * .5; row = row if s > 0 else row[::-1]
            for m in re.finditer(r'#+|o+', row):
                a, b = 8 + s * 3 - 2.5 + m.start() * .5, 8 + s * 3 - 2.5 + m.end() * .5
                if m[0][0] == '#': cube((a, y - .5, 7.7), (b, y, 8.2))
                else: e.append({'from': [a, y - .5, 7.95], 'to': [b, y, 7.95], 'shade': False, 'faces': {'north': {'uv': G, 'texture': '#p'}, 'south': {'uv': G, 'texture': '#p'}}})
        if '.o' not in shape and shape is not PIXEL:                                                  # (a glint across each)
            for k in range(2): e.append({'from': [8 + s * 3 - 1 + k * .5, 8.5 + k * .5 - (1.5 if shape is HALF else 0), 7.93], 'to': [8 + s * 3 - .5 + k * .5, 9 + k * .5 - (1.5 if shape is HALF else 0), 7.93], 'shade': False, 'faces': {'north': {'uv': W, 'texture': '#p'}}})
        y = 7.75 if shape is HALF else 8.4 if shape is SLIM else 9 if shape is not HEART else 8.75
        cube((8 + s * 5.75 - .25, y, 7.75), (8 + s * 5.75 + .25, y + .55, 14.5), F, F)                 # (the arm, back over the ear)
    y = 7.75 if shape is HALF else 8.4 if shape is SLIM else 9
    cube((7.4, y, 7.7), (8.6, y + .5, 8.2))
    show = {'gui': {'rotation': [12, 205, 0], 'scale': [1.15] * 3, 'translation': [0, 0, 0]}, 'ground': {'scale': [.5] * 3, 'translation': [0, 3, 0]}, 'fixed': {'rotation': [0, 180, 0]}, 'head': {'translation': [0, 2.2, -6.6], 'scale': [.95] * 3},
            **{k: {'rotation': [10, 200, 0], 'translation': [0, 3, 1], 'scale': [.42] * 3} for k in ('thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand')}}
    return {'textures': {'p': 'bm:block/eyewear', 'particle': 'bm:block/eyewear'}, 'elements': e, 'display': show}


def turned(e):
    """the middle of an overlay's eye, leant as it is"""
    c = [(a + b) / 2 for a, b in zip(e['from'], e['to'])]; r = e.get('rotation')
    if not r: return c, 0
    a = [r.get(k, 0) for k in 'xyz'] if 'x' in r else [r['angle'] if r['axis'] == k else 0 for k in 'xyz']
    v = [p - o for p, o in zip(c, r['origin'])]
    for k, d in enumerate(a):
        t = math.radians(d); i, j = ((1, 2), (2, 0), (0, 1))[k]; v[i], v[j] = v[i] * math.cos(t) - v[j] * math.sin(t), v[i] * math.sin(t) + v[j] * math.cos(t)
    return [p + o for p, o in zip(v, r['origin'])], a[0]


def eyes(A):
    from deep_trance_art import FACES, HEADS
    out = {}
    for f in sorted(glob.glob(A + 'items/*.json')):
        n = os.path.basename(f)[:-5]; s = open(f).read()
        if '"trance"' not in s or n.startswith(('fm_', 'rat3d')): continue
        if HEADS.match(n):
            k = 'av' if 'av_' in n else 'ce' if 'ce_' in n else 'pq' if n.startswith('pq') else 'em'; a, b = FACES[k]['eyes']
            out[n] = [12.5 - (a[0] + b[0]) / 8, 16 - a[1] / 4, 4.0, (b[0] - a[0]) / 4, 0]; continue
        m = re.search(r'bm:item/(trance_\d+)', s)
        if not m: continue
        e = [turned(x) for x in json.load(open(A + f'models/item/{m[1]}.json'))['elements'] if 'north' in x['faces']]
        if len(e) != 2: continue
        (p, a), (q, b) = e; d = abs(p[0] - q[0])
        if d < .8 or abs(p[1] - q[1]) > d or abs(p[2] - q[2]) > d: continue
        out[n] = [round(v, 2) for v in ((p[0] + q[0]) / 2, (p[1] + q[1]) / 2, min(p[2], q[2]) + .12, d, (a + b) / 2 if abs(a + b) > 5 else 0)]
    out.update({'gq_head': [8, 10.9, 4.1, 3.7, 0], 'bn_head': [8, 12.4, -.2, 5.2, 0]})                    # (eyes at the sides: on the beak, and on top of the snout)
    # (one line for a head and all its colors, where they're the same)
    short = {}
    for n in sorted(out, key=len):
        k = next((n[:i] for i in range(len(n), 0, -1) if n[:i] in short), None)
        if k is None or short[k] != out[n]: short[n] = out[n]
    return short


def apply(root):
    A = root + '/assets/bm/'; im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for i, (k, (shape, f, d, g)) in enumerate(PAIRS.items()):
        for c, col in enumerate((f + (255,), d + (255,), g, (255, 255, 255, 150))):
            for x in (0, 1): im.putpixel((c * 2 + x, i), col)
        json.dump(model(i, shape), open(A + f'models/item/eyewear_{k}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/eyewear_{k}'}}, open(A + f'items/eyewear_{k}.json', 'w'))
    im.save(A + 'textures/block/eyewear.png'); t = eyes(A)
    t['zbr_head'] = [8.0, 12.45, 4.88, 4.4, 0]                       # (7.3: Zib)
    open(HERE + '/mod/src/main/resources/data/bmcompanion/eyes.json', 'w').write('{\n' + ',\n'.join(f'{json.dumps(k)}: {json.dumps(v)}' for k, v in sorted(t.items())) + '\n}\n')
    print('eyewear_art:', len(PAIRS), 'pairs;', len(t), 'faces to fit')


if __name__ == '__main__':
    root = HERE + '/out_p2/BlackMarket_RP'; apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
