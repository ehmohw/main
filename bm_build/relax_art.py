"""CELI AND LEO, AT HOME. (The owner: "Celi should be able to take off her long, fluffy jacket at home for casualness. Leo can take off his armor and tunic for a more relaxed outfit with loafers. I've only ever sketched him without armor ... he
has dark, gruffy hair"; "Ensure Leo's casual wear still matches the underwater kingdom motif"; "Their armor can be placed on armor stand and their weapons on shelves".)
    bm:relax_<part>    the part as it is without: Celi in her navy top and a plain skirt, sleeves pushed up, mittens off; Leo in a sea-blue shirt with a wave round the hem and the kingdom's teardrop on it, sand-colored trousers, and loafers
    bm:relaxw_ relaxp_ relaxr_ relaxl_<body>   Celi's skirt, sitting down (seat_art)
    bm:suit_<part>     what came off, by itself: on an armor stand (life/HomeWear)
A form (Ethereal, Wraithfire) is as it was. apply(root) is run by gen_rp; on its own (python3 relax_art.py) it does the same to the pack already built."""
import copy, glob, json, math, os, random
from PIL import Image, ImageDraw
from rigkit import el
import phase66_art as C, phase96_art as L, seat_art


def _noise(c, seed, v=5, weave=0):
    rnd = random.Random(seed); r, g, b = (int(c[i:i + 2], 16) for i in (1, 3, 5)); im = Image.new('RGBA', (32, 32))
    for y in range(32):
        for x in range(32):
            k = rnd.randint(-v, v) - (weave if (x + y) % 2 else 0); im.putpixel((x, y), tuple(max(0, min(255, q + k)) for q in (r, g, b)) + (255,))
    return im
def _wave(c, line, seed):
    """a hem: two lines of waves along it"""
    im = _noise(c, seed, 4); px = [(x, int(round(y0 + 2.2 * math.sin(x / 32 * 2 * math.pi * 3)))) for y0 in (10, 21) for x in range(32)]; q = tuple(int(line[i:i + 2], 16) for i in (1, 3, 5)) + (255,)
    for x, y in px:
        for d in (0, 1, 2): im.putpixel((x, (y + d) % 32), q)
    return im
def _starry():
    im = _noise('#33457f', 81, 4, 5); d = ImageDraw.Draw(im); rnd = random.Random(82)
    for _ in range(7): x, y = rnd.randrange(2, 30), rnd.randrange(2, 30); d.line((x - 1, y, x + 1, y), fill=(214, 226, 250, 255)); d.line((x, y - 1, x, y + 1), fill=(214, 226, 250, 255))
    return im
def _drop():
    """the kingdom's teardrop, and its gem"""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im); p, g = (232, 251, 255, 255), (208, 40, 122, 255)
    d.polygon([(8, 0), (12, 7), (4, 7)], fill=p); d.ellipse((3, 5, 13, 15), fill=p); d.ellipse((5, 7, 11, 13), fill=(63, 143, 214, 255)); d.rectangle((7, 9, 9, 11), fill=g); d.point((7, 9), fill=(255, 154, 208, 255)); return im
def textures():
    return {'relax_star': _starry(), 'relax_shirt': _noise('#2f78b4', 83, 5, 6), 'relax_wave': _wave('#2a6aa4', '#8fe0e6', 84), 'relax_pants': _noise('#d9c8a4', 85, 5, 7), 'relax_loafer': _noise('#6a4128', 86, 5), 'relax_sole': _noise('#3a2417', 87, 4), 'relax_shell': _noise('#e8c33a', 88, 8),
            'relax_drop': _drop(), 'relax_hair': _noise('#241d19', 89, 9), 'relax_hair_lt': _noise('#3a3029', 90, 9)}


def celi():
    M = {}; pv = C.PIVOT['body']; sk = lambda a, z, i=0: el(a, z, 'ce_skirt', pv, shift=(0.2 * i, 0.3 * i)); S = 'relax_star'
    M['ce_body'] = [sk((-3.5, 14.6, -2.5), (3.5, 16.4, 2.5)), sk((-4.0, 12.9, -2.9), (4.0, 14.8, 2.9), 1), sk((-4.6, 11.2, -3.4), (4.6, 13.1, 3.4), 2), sk((-5.1, 9.6, -3.8), (5.1, 11.4, 3.8), 3),
        el((-5.25, 9.48, -3.95), (5.25, 10.1, 3.95), 'ce_stripe', pv), el((-3.4, 16.2, -2.4), (3.4, 17.3, 2.4), 'ce_belt', pv), el((-1.3, 15.8, -2.75), (1.3, 17.7, -2.38), 'ce_moon', pv, uv={'north': [0, 0, 4, 4]}, faces=('north', 'up', 'down', 'east', 'west')),
        el((-3.1, 17.2, -2.1), (3.1, 23.4, 2.1), S, pv), el((-3.3, 22.4, -2.0), (3.3, 23.9, 2.0), S, pv, shift=(0.4, 0.2)), el((-1.5, 22.6, -2.16), (1.5, 23.95, -1.9), 'ce_skin', pv), el((-1.7, 22.4, -2.2), (1.7, 22.7, -2.05), 'ce_stripe', pv),
        el((-1.0, 23.6, -1.0), (1.0, 25.4, 1.0), 'ce_skin', pv), el((0.8, 20.4, -2.22), (2.4, 22.0, -2.12), 'ce_star', pv, uv={'north': [0, 0, 4, 4]}, faces=('north',))]
    for sx, r in ((1, 'r'), (-1, 'l')):
        p = C.PIVOT['arm' + r]; cx = p[0] - 0.35 * sx; M['ce_arm' + r] = [el((cx - 1.35, 19.4, -1.35), (cx + 1.35, 23.9, 1.35), S, p), el((cx - 1.45, 19.2, -1.45), (cx + 1.45, 19.8, 1.45), 'ce_stripe', p), el((cx - 1.05, 18.3, -1.05), (cx + 1.05, 19.4, 1.05), 'ce_skin', p)]
        p = C.PIVOT['fore' + r]; cx = p[0] - 0.45 * sx; M['ce_fore' + r] = [el((cx - 1.0, 13.6, -1.0), (cx + 1.0, 19.2, 1.0), 'ce_skin', p), el((cx - 1.05, 11.9, -1.15), (cx + 1.05, 13.7, 1.05), 'ce_skin', p, shift=(0.3, 0.4)), el((cx - 1.08, 14.2, -1.08), (cx + 1.08, 14.8, 1.08), 'ce_band', p)]
    return M


def leo():
    M = {}; pv = L.PIVOT['body']; T, W = 'relax_shirt', 'relax_wave'; ends = lambda f: {k: f for k in ('north', 'south', 'east', 'west', 'up', 'down')}
    M['le_body'] = [el((-3.6, 14.2, -2.15), (3.6, 24.9, 2.15), T, pv), el((-3.7, 13.0, -2.25), (3.7, 14.6, 2.25), W, pv, uv=ends([0, 0, 14, 8])), el((-3.4, 12.4, -2.0), (3.4, 13.4, 2.0), 'relax_pants', pv),
        el((-0.9, 22.0, -2.24), (0.9, 25.0, -2.0), 'le_skin', pv), el((-1.25, 21.6, -2.3), (-0.85, 25.1, -1.9), W, pv), el((0.85, 21.6, -2.3), (1.25, 25.1, -1.9), W, pv), el((-0.3, 20.6, -2.24), (0.3, 21.0, -2.1), 'relax_shell', pv),
        el((-2.2, 24.6, 0.4), (2.2, 25.7, 2.0), T, pv), el((-2.3, 24.5, -2.2), (-1.0, 25.6, 1.6), T, pv, rot=('z', 14, (-1.6, 24.6, 0))), el((1.0, 24.5, -2.2), (2.3, 25.6, 1.6), T, pv, rot=('z', -14, (1.6, 24.6, 0))),
        el((-1.4, 24.6, -1.3), (1.4, 26.6, 1.3), 'le_skin', pv), el((1.2, 18.6, -2.26), (3.1, 21.0, -2.16), 'relax_drop', pv, uv={'north': [0, 0, 16, 16]}, faces=('north',))]
    def upper(sx):
        p = L.PIVOT['armr' if sx > 0 else 'arml']; cx = p[0] - 0.35 * sx; return p, cx, [el((cx - 1.5, 19.4, -1.55), (cx + 1.5, 25.0, 1.55), T, p), el((cx - 1.65, 18.7, -1.7), (cx + 1.65, 19.8, 1.7), W, p, uv=ends([0, 0, 7, 5]))]
    for sx, r in ((1, 'r'), (-1, 'l')):
        p, cx, up = upper(sx); M['le_arm' + r] = up + [el((cx - 1.25, 13.4, -1.25), (cx + 1.25, 19.0, 1.25), 'le_skin', p), el((cx - 1.2, 11.2, -1.35), (cx + 1.2, 13.5, 1.1), 'le_skin', p, shift=(0.4, 0.3)), el((cx - 1.32, 13.7, -1.32), (cx + 1.32, 14.4, 1.32), 'relax_loafer', p)]
        p = L.PIVOT['leg' + r]; cx = 2.0 * sx
        M['le_leg' + r] = [el((cx - 1.55, 2.6, -1.55), (cx + 1.55, 14.0, 1.55), 'relax_pants', p), el((cx - 1.65, 2.2, -1.65), (cx + 1.65, 3.2, 1.65), 'relax_pants', p, shift=(0.5, 0.2)), el((cx + sx * 1.56 - 0.06, 3.2, -0.35), (cx + sx * 1.56 + 0.06, 13.6, 0.35), W, p),
            el((cx - 1.0, 1.2, -1.0), (cx + 1.0, 2.6, 1.0), 'le_skin', p), el((cx - 1.35, 0.3, -2.9), (cx + 1.35, 1.35, 1.55), 'relax_loafer', p), el((cx - 1.15, 0.3, -3.6), (cx + 1.15, 1.1, -2.8), 'relax_loafer', p), el((cx - 1.3, 1.2, 0.5), (cx + 1.3, 1.9, 1.5), 'relax_loafer', p),
            el((cx - 1.4, 0.0, -3.0), (cx + 1.4, 0.35, 1.65), 'relax_sole', p), el((cx - 1.2, 0.0, -3.7), (cx + 1.2, 0.35, -2.9), 'relax_sole', p), el((cx - 1.1, 1.3, -1.9), (cx + 1.1, 1.65, -1.2), 'relax_loafer', p, shift=(0.5, 0.5)), el((cx - 0.5, 1.55, -1.8), (cx + 0.5, 1.85, -1.3), 'relax_shell', p)]
    p, cx, up = upper(-1); ey, FA = 18.6, -L.SALUTE_FOLD
    fold = lambda w, y0, y1, t, z=0.0: el((cx - w, 2 * ey - y1, -w + z), (cx + w, 2 * ey - y0, w + z), t, p, rot=('z', FA, (cx, ey, 0)))
    M['le_arml_salute'] = up + [fold(1.25, 13.4, 18.6, 'le_skin'), fold(1.1, 11.0, 13.6, 'le_skin')]
    return M


def _hair():
    """short, dark and rough: up off his brow, tufts every which way, and down in front of his ears"""
    p = L.PIVOT['head']; y = p[1]; H, K = 'relax_hair', 'relax_hair_lt'; h = lambda a, z, t=H, rot=None: el((a[0], y + a[1], a[2]), (z[0], y + z[1], z[2]), t, p, rot=(rot[0], rot[1], (rot[2][0], y + rot[2][1], rot[2][2])) if rot else None)
    e = [h((-3.05, 5.7, -3.4), (3.05, 7.3, 3.45)), h((-2.7, 7.1, -2.9), (2.7, 7.9, 3.0), K), h((-3.1, 2.6, 2.2), (3.1, 6.0, 3.6)), h((-2.6, 1.4, 2.7), (2.6, 2.8, 3.45), K),
         h((2.75, 3.6, -1.4), (3.15, 6.2, 3.2)), h((-3.15, 3.6, -1.4), (-2.75, 6.2, 3.2)), h((2.78, 1.9, -1.9), (3.08, 4.6, -1.0), K), h((-3.08, 1.9, -1.9), (-2.78, 4.6, -1.0), K)]
    for x, z, w, a, up in ((-2.2, -3.2, 1.3, 18, 1.0), (-0.7, -3.3, 1.5, -10, 1.2), (0.9, -3.2, 1.4, 14, 1.1), (2.2, -2.9, 1.2, -20, 0.9), (-1.7, -1.0, 1.6, 22, 1.2), (0.3, -0.8, 1.7, -14, 1.4), (2.0, -0.4, 1.4, -24, 1.1), (-1.9, 1.5, 1.5, 24, 1.0), (0.2, 1.7, 1.7, 10, 1.2), (2.0, 1.9, 1.3, -22, 1.0)):
        e.append(h((x - w / 2, 7.0, z - 0.7), (x + w / 2, 7.4 + up, z + 0.8), (H, K)[int(abs(x * 10)) % 2], ('z', a, (x, 7.2, z))))
    for x, a in ((-2.3, 8), (-1.1, -6), (0.2, 9), (1.4, -8), (2.4, 5)): e.append(h((x - 0.55, 4.95, -3.45), (x + 0.55, 6.2, -3.15), K if x < 0 else H, ('z', a, (x, 6, -3.3))))
    for s in (-1, 1): e.append(el((min(s * 2.8, s * 3.45), y + 2.3, -0.5), (max(s * 2.8, s * 3.45), y + 3.9, 0.7), 'le_skin', p))
    return e


STEEL = {'le_steel', 'le_steel_dk', 'le_rim', 'le_steel_lt'}
def apply(root):
    A = root + '/assets/bm/'; n = 0
    for k, im in textures().items(): im.save(A + f'textures/block/{k}.png')
    def raw(name): return json.load(open(A + f'models/item/{name}.json'))
    def key(e): return {x['texture'][1:] for x in e['faces'].values()}
    def save(name, els, j, var=''):
        used = {t for e in els for t in key(e)}; tx = {}
        for k in used:
            t = j['textures'].get(k) or f'bm:block/{k}{var}'; tx[k] = t if os.path.exists(f'{A}textures/{t[3:]}.png') else f'bm:block/{k}'
        tx['particle'] = next(iter(tx.values())); m = dict({k: v for k, v in j.items() if k in ('display', 'gui_light')}, textures=tx, elements=els); json.dump(m, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':')); return m
    def item(name, m): json.dump({'model': m}, open(A + f'items/{name}.json', 'w'), separators=(',', ':'))
    leaf = lambda m: {'type': 'minecraft:model', 'model': 'bm:item/' + m}
    def swap(x, to):
        if isinstance(x, dict):
            if isinstance(x.get('model'), str) and x['model'] in to: x['model'] = to[x['model']]
            for v in x.values(): swap(v, to)
        elif isinstance(x, list):
            for v in x: swap(v, to)
        return x
    for part, els in {**celi(), **leo()}.items():
        for it in sorted(glob.glob(A + f'items/{part}.json') + glob.glob(A + f'items/{part}_o[0-9].json')):
            name = os.path.basename(it)[:-5]; var = name[len(part):]; d = json.load(open(it)); j = raw(name); m = save('relax_' + name, copy.deepcopy(els), j, var); swap(d, {f'bm:item/{name}': f'bm:item/relax_{name}'}); json.dump(d, open(A + f'items/relax_{name}.json', 'w'), separators=(',', ':')); n += 1
            if part == 'ce_body':
                for pre, x in zip(('relaxw_', 'relaxp_', 'relaxr_', 'relaxl_'), seat_art._split('ce', dict(m, textures=dict(m['textures'], ce_fur='bm:block/ce_fur')))):
                    x['elements'] = [e for e in x['elements'] if 'ce_fur' not in key(e)]
                    json.dump(x, open(A + f'models/item/{pre}{name}.json', 'w'), separators=(',', ':')); item(pre + name, leaf(pre + name)); n += 1
    # his head, whatever face is on it: out of the helm
    made, hair = {}, _hair()
    for q in glob.glob(A + 'models/item/le_head*.json'):
        name = os.path.basename(q)[:-5]; j = raw(name); keep = [e for e in j['elements'] if not key(e) & STEEL and 'le_hair' not in key(e)]
        if len(keep) == len(j['elements']): continue
        save('relax_' + name, keep + copy.deepcopy(hair), j); made[f'bm:item/{name}'] = f'bm:item/relax_{name}'
    assert made, "Leo's heads have been renamed?"
    for it in glob.glob(A + 'items/le_head*.json'): name = os.path.basename(it)[:-5]; json.dump(swap(json.load(open(it)), made), open(A + f'items/relax_{name}.json', 'w'), separators=(',', ':')); n += 1
    # what came off
    for name, drop in (('le_body', set()), ('le_head', {'le_skin', 'le_face', 'le_hair'}), ('le_armr', set()), ('le_arml', set()), ('ce_body', {'ce_skin'}), ('ce_armr', set()), ('ce_arml', set())):
        j = raw(name); els = [copy.deepcopy(e) for e in j['elements'] if not key(e) & drop]
        if '_arm' in name: els = [e for e in els if e['to'][1] - 8 > (-5.2 if name[0] == 'l' else -9)]      # (an empty sleeve)
        save('suit_' + name, els, j); item('suit_' + name, leaf('suit_' + name)); n += 1
    item('hung_up', {'type': 'minecraft:empty'}); n += 1                                                     # (a weapon that's on the wall, and not in its hand: life/Arms)
    for name in ('le_trident', 'ce_spear'): item('relax_' + name, {'type': 'minecraft:empty'}); n += 1        # (put down: life/HomeWear)
    print('relax_art:', n, 'things for Celi and Leo at home')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
