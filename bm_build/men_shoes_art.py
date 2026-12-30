"""5.6: CLOSED SHOES AND SOCKS FOR THE NEW MEN. The owner: "Ensure all of these new human followers have shoe rack compatibility ... The men just have closed toed and the 3 sock colors." King Emerson (ek), King Axel (au), Aristocratus (hr): each leg, in every
color it comes in, with a loafer, a slipper, a rain boot, a snow boot, and each of the three socks; and every pair by itself, for the rack. Named as the other men's are (vendor/gemini43.zip), so the mod finds them the same way. apply(root) is run by gen_rp."""
import copy, glob, json, os, re
from PIL import Image

MEN = {'ek': dict(boot=('boot',), pants='pants', loafer='#5a3a20', slipper='#24466e'), 'au': dict(boot=('boot', 'leafg'), pants='pants', loafer='#7a3a18', slipper='#b8501e'), 'hr': dict(boot=('boot', 'coat2', 'trim', 'shirt'), pants='shirt', loafer='#241a30', slipper='#5a2a8e')}
SOCKS = {'black': '#26262c', 'white': '#f2f0ea', 'gray': '#8a8a92'}
rgb = lambda h: tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def cloth(path, col, seed, knit=False, sole=None):
    import random
    r = random.Random(seed); im = Image.new('RGBA', (16, 16)); c = rgb(col)
    for y in range(16):
        for x in range(16):
            k = 1 + (r.random() - .5) * .10 + (.10 if y == 0 else -.12 if y > 13 else 0) + ((.07 if (x + y) % 2 else -.05) if knit else 0) + (.12 if not knit and 3 < x < 7 and y < 6 else 0); q = rgb(sole) if sole and y > 13 else c
            im.putpixel((x, y), tuple(max(0, min(255, int(v * k))) for v in q) + (255,))
    im.save(path)


def box(a, b, t):
    w, h, d = (min(16, abs(b[i] - a[i])) for i in range(3)); uv = {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}
    return {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': {f: {'uv': [0, 0, round(u, 2), round(v, 2)], 'texture': '#' + t} for f, (u, v) in uv.items()}}


def apply(root):
    A = root + '/assets/bm/'; T = A + 'textures/block/'; n = 0
    for k, c in SOCKS.items():
        if not os.path.exists(T + f'msock_{k}.png'): cloth(T + f'msock_{k}.png', c, 3, True)
    for t, c in (('mshoe_rain', '#e8c23a'), ('mshoe_snow', '#6a4a34')):
        if not os.path.exists(T + t + '.png'): cloth(T + t + '.png', c, 5)
    for w, m in MEN.items():
        cloth(T + f'mshoe_loafer_{w}.png', m['loafer'], 11, sole='#1a1410'); cloth(T + f'mshoe_slipper_{w}.png', m['slipper'], 12, True)
        for f in sorted(glob.glob(A + f'models/item/{w}_leg[rl]*.json')):
            name = os.path.basename(f)[:-5]; d = json.load(open(f)); els = d['elements']; tex = lambda e: next(iter(e['faces'].values()))['texture'].lstrip('#'); kind = lambda e: re.sub(r'^' + w + '_', '', tex(e)); short = lambda e: next((b for b in ('coat2', 'coat', 'boot', 'leafg', 'pants', 'trim', 'shirt') if kind(e).startswith(b)), kind(e))
            own = [e for e in els if short(e) in m['boot'] and max(e['to'][1], e['from'][1]) <= (2.75 if short(e) == 'boot' else 4.2) or short(e) == 'trim' and w == 'au' and 2.2 < e['from'][1] < 3]
            keep = [e for e in els if e not in own]; b = next(e for e in els if short(e) == 'boot'); cx = (b['from'][0] + b['to'][0]) / 2; hw = 1.62 if w != 'hr' else 1.15
            pt = next((tex(e) for e in els if short(e) == 'pants')); low = [box((cx - hw + .06, -2.2, 8 - hw + .06), (cx + hw - .06, 2.75, 8 + hw - .06), pt)] if w != 'hr' else []
            foot = lambda t, h, g=0., ahead=3.0: [box((cx - hw - g + .1, -4.0, 8 - hw - g + .3), (cx + hw + g - .1, h, 8 + hw + g - .2), t), box((cx - hw - g + .16, -4.0, 8 - ahead - g), (cx + hw + g - .16, -2.7 + g, 8 - hw - g + .4), t)]
            tx = {**d.get('textures', {}), **{f'msock_{k}': f'bm:block/msock_{k}' for k in SOCKS}, 'mshoe_loafer': f'bm:block/mshoe_loafer_{w}', 'mshoe_slipper': f'bm:block/mshoe_slipper_{w}', 'mshoe_rain': 'bm:block/mshoe_rain', 'mshoe_snow': 'bm:block/mshoe_snow'}
            def out(nm, e, alone=False):
                j = {'textures': tx, 'elements': e, 'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [.9, .9, .9]}, 'ground': {'translation': [0, 0, 0], 'scale': [.5, .5, .5]}, 'fixed': {'scale': [1, 1, 1]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.2, 1.6], 'scale': [.45, .45, .45]}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [.5, 1.2, .5], 'scale': [.6, .6, .6]}}}
                if alone:                                                                   # (a pair's half by itself: on the shelf's top, half the size and more, as the other men's are)
                    e = copy.deepcopy(e); lo = min(min(q['from'][1], q['to'][1]) for q in e); s = .62 if not nm.startswith('shoeonly') else 1
                    for q in e:
                        for p in ('from', 'to'): q[p] = [round(8 + (q[p][0] - cx) * s, 3), round(8 + (q[p][1] - lo) * s, 3), round(8 + (q[p][2] - 8) * s, 3)]
                        q.pop('rotation', None)
                    j['elements'] = e
                json.dump(j, open(A + f'models/item/{nm}_{name}.json', 'w')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{nm}_{name}'}}, open(A + f'items/{nm}_{name}.json', 'w'))
            stock = lambda t: [box((cx - hw - .02, -1.9, 8 - hw - .02), (cx + hw + .02, 2.2, 8 + hw + .02), t)] if w == 'hr' else []
            for k in SOCKS: out(f'msock_{k}', keep + low + foot(f'msock_{k}', -1.8) + stock(f'msock_{k}'))
            base = keep + low + stock('msock_white' if w == 'hr' else 'msock_black')
            out('shoe', copy.deepcopy(els)); out('shoeonly', own, True); out('sock', keep + low + foot('msock_white', -1.8) + stock('msock_white'))
            for k, h, g in (('loafer', -2.1, .12), ('slipper', -2.3, .16), ('rain', 1.2, .2), ('snow', .9, .3)):
                s = foot('mshoe_' + k, h, g); s += [box((cx - hw - g - .05, h - .7, 8 - hw - g + .2), (cx + hw + g + .05, h + .25, 8 + hw + g - .1), 'msock_white')] if k == 'snow' else []
                out(k, base + s); out(k + 'off', s, True)
            n += 1
    print(f'5.6: shoes and socks for the new men - {n} legs'); return n


if __name__ == '__main__': apply(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2', 'BlackMarket_RP'))
