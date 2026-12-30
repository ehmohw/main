"""6.3: AXIOM, MORE OF IT. The owner: "Give Axiom a rusted "Autumn" skin that is unlocked by default. The blue is actually the paint job he receives from Emma and her people when he visits", "Axiom is missing a netherite attack", "Pls give him a cool drill when he's mining".
  `..._rust`: every one of its parts again, in iron that's stood in leaves for a hundred years: orange paint gone to rust in runs, moss in the seams, brass where it was white. (life/Axiom puts it on: the pack never knows.)
  `qm_head_xnetherite..`: netherite's own eyes. `qj_drill_<down|side|up>`: the drill (one model; its name says where it goes: client Stomp draws it there, and turns it).
Run after jet_art (gen_rp), or on its own: python3 axiom2_art.py <pack>"""
import math, glob, json, os, random, sys
from PIL import Image
from fol5_kit import Rig, hexc, mix, put
import axiom_art as A

RUST = dict(steel=('#4a3a30', '#7a6250', '#a48a70', '#d0b898'), blue=('#6a2a10', '#a84a1a', '#d2702a', '#f0a850'), dark='#241a14', trim='#d8b46a', eye=('#ffb03a', '#a04a0a'), core=('#fff2d0', '#ffb84a', '#c8641a'))
EYES = ('#d08aff', '#5a2a78')
SKINS = [''] + [f'_c{i}' for i in range(1, 8)]


def weather(im, k):
    """rust in runs from the top edge and the rivets, bitten corners, moss low down in the seams"""
    if k.startswith('face') or k in ('glow', 'core'): return im
    r = random.Random('rust' + k); im = im.copy(); W, H = im.size; px = im.load()
    def tint(x, y, c, a):
        if 0 <= x < W and 0 <= y < H and px[x, y][3]: o = px[x, y]; h = hexc(c); px[x, y] = tuple(round(o[i] * (1 - a) + h[i] * a) for i in range(3)) + (o[3],)
    for _ in range(9):
        x = r.randrange(W); y = r.choice((0, 2, 5, r.randrange(H))); n = r.randrange(8, 34); w = r.choice((1, 1, 2, 3))
        for j in range(n):
            for i in range(w): tint(x + i, y + j, r.choice(('#8a3a10', '#6a2408', '#b8581c')), .62 * (1 - j / n))
            if r.random() < .16: x += r.choice((-1, 1))
    for _ in range(14):
        cx, cy, rr = r.randrange(W), r.randrange(H), r.uniform(1.5, 5)
        for x in range(int(cx - rr), int(cx + rr) + 1):
            for y in range(int(cy - rr), int(cy + rr) + 1):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** .5 / rr
                if d < 1 and r.random() < .85: tint(x, y, '#4a1c0a' if d < .45 else '#9a4414', .6 if d < .7 else .35)
    for _ in range(5):
        cx, cy = r.randrange(W), r.choice((H - 2, H - 4, 1, r.randrange(H)))
        for _ in range(26): tint(cx + round(r.gauss(0, 3)), cy + round(r.gauss(0, 1.6)), r.choice(('#5a7a2a', '#7a9a3a', '#46601e')), .7)
    return im


def motor(sub):
    """6.5, the owner: "pls. pls. give. axiom... a boat form... like a yamaha engine on that boi.. for blasting thru the water.... and a submarine form": an outboard of his own make. It stands where the drill does (its top at y 24, its screw behind it, +z); under water it's folded up into a shroud"""
    R = Rig('qm_', .78, {'drill': (0, 24, 0)}, {'drill': None}); B = R.box
    if not sub:
        for r, w in ((0, 4.4), (45, 3.9)): B('drill', (-w, 23.0, -w), (w, 30.0, w), 'bl', rot=('y', r, (0, 26, 0)))                                        # (the cowl: two shades of him, a stripe, a lit badge)
        B('drill', (-4.0, 29.6, -4.6), (4.0, 31.6, 3.4), 'bl2'); B('drill', (-2.6, 31.2, -3.4), (2.6, 32.4, 2.0), 'st'); B('drill', (-4.7, 25.2, -4.7), (4.7, 26.4, 4.7), 'tr'); B('drill', (-4.75, 27.0, -2.0), (4.75, 28.6, 2.0), 'glow', light=12); B('drill', (-4.9, 22.0, -4.9), (4.9, 23.2, 4.9), 'dk')
        B('drill', (-1.8, 9.0, -2.4), (1.8, 22.4, 2.8), 'st2'); B('drill', (-1.2, 10.0, 2.4), (1.2, 21.0, 3.6), 'dk'); B('drill', (-3.8, 12.6, -3.2), (3.8, 13.3, 5.4), 'tr'); B('drill', (-2.4, 18.0, -7.6), (2.4, 21.6, -2.2), 'dk')
        for r in (0, 45): B('drill', (-1.9, 6.4, -4.2), (1.9, 10.2, 4.6), 'st', rot=('z', r, (0, 8.3, 0)))
        B('drill', (-.45, 2.2, -1.4), (.45, 6.8, 3.2), 'bl2', rot=('x', -14, (0, 6, 0))); z, y = 5.6, 8.3
    else:
        for i in range(12): a = math.tau * i / 12; x, yy = 5.6 * math.cos(a), 5.6 * math.sin(a); B('drill', (x - 1.55, 22 + yy - .55, 1.0), (x + 1.55, 22 + yy + .55, 7.6), 'bl' if i % 3 else 'tr', rot=('z', math.degrees(a) + 90 if math.degrees(a) <= 90 else math.degrees(a) - 90 if math.degrees(a) < 270 else math.degrees(a) - 270, (x, 22 + yy, 4)))
        for r in (0, 45): B('drill', (-2.0, 20.0, -5.0), (2.0, 24.0, 4.4), 'st', rot=('z', r, (0, 22, 0)))
        B('drill', (-5.4, 21.6, 1.6), (5.4, 22.4, 3.0), 'dk'); B('drill', (-.4, 16.6, 1.6), (.4, 27.4, 3.0), 'dk'); z, y = 4.8, 22
    for r in (0, 45, 90, -45): B('drill', (-4.2, y - .85, z), (4.2, y + .85, z + .7), 'tr', rot=('z', r, (0, y, z)))
    for r in (0, 45): B('drill', (-1.1, y - 1.1, z - .6), (1.1, y + 1.1, z + 1.9), 'core', rot=('z', r, (0, y, z)), light=11)
    return R


def drill():
    R = Rig('qm_', .78, {'drill': (0, 24, 0)}, {'drill': None}); B = R.box
    for r in (0, 45): B('drill', (-4.6, 21.5, -4.6), (4.6, 24.5, 4.6), 'bl', rot=('y', r, (0, 23, 0))); B('drill', (-5.1, 20.6, -5.1), (5.1, 21.7, 5.1), 'tr', rot=('y', r, (0, 21, 0)))
    for i in range(4): a, b = ((4.4, -1), (-1, 4.4), (-6.0, -1), (-1, -6.0))[i]; B('drill', (a, 21.9, b), (a + (1.6 if i % 2 == 0 else 2), 24.1, b + (1.6 if i % 2 else 2)), 'dk')
    n = 9                                                                     # (the cone, each step turned on the one before, so that its corners make a thread; a cutting edge on two sides of each)
    for i in range(n):
        w = 4.6 * (1 - i / n) ** .9 + .35; y1 = 20.7 - i * 1.75; y0 = y1 - 1.85; r = (i * 20) % 90 - 45
        r = min((-45, -22.5, 0, 22.5, 45), key=lambda q: abs(q - r))
        B('drill', (-w, y0, -w), (w, y1, w), 'st' if i % 2 else 'st2', rot=('y', r, (0, y0, 0)))
        B('drill', (w - .3, y0 + .5, -w * .8), (w + .9 * (1 - i / n) + .25, y0 + 1.3, w * .8), 'tr', rot=('y', r, (0, y0, 0))); B('drill', (-w - .9 * (1 - i / n) - .25, y0 + .5, -w * .8), (-w + .3, y0 + 1.3, w * .8), 'tr', rot=('y', r, (0, y0, 0)))
    B('drill', (-.45, 3.4, -.45), (.45, 5.4, .45), 'core', light=12, full=True)
    return R


def apply(rp):
    T = os.path.join(rp, 'assets/bm/textures/block'); M = os.path.join(rp, 'assets/bm/models/item'); I = os.path.join(rp, 'assets/bm/items'); n = 0
    jd = lambda o, f: json.dump(o, open(f, 'w'), separators=(',', ':'))
    # ---- netherite's eyes: gold's, in its own colors
    hi, lo = (hexc(c) for c in A.ORES['gold']); to = tuple(hexc(c) for c in EYES)
    for s in SKINS:
        im = Image.open(f'{T}/qm_face_gold{s}.png').convert('RGBA'); px = im.load()
        for x in range(im.width):
            for y in range(im.height):
                p = px[x, y]
                for a, b in ((hi, to[0]), (lo, to[1])):
                    if sum(abs(p[i] - a[i]) for i in range(3)) < 24: px[x, y] = tuple(b[:3]) + (p[3],)
        im.save(f'{T}/qm_face_netherite{s}.png'); m = json.load(open(f'{M}/qm_head_xgold{s}.json')); m['textures'] = {k: v.replace('face_gold', 'face_netherite') for k, v in m['textures'].items()}
        jd(m, f'{M}/qm_head_xnetherite{s}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/qm_head_xnetherite{s}'}}, f'{I}/qm_head_xnetherite{s}.json'); n += 1
    # ---- the drill
    R = drill(); els = json.loads(json.dumps(R._els['drill']))
    for e in els:
        for f in e['faces'].values(): f['texture'] = '#qm_' + f['texture'].lstrip('#').removeprefix('qm_')
    use = {f['texture'][1:] for e in els for f in e['faces'].values()}
    for s in SKINS:
        tx = {}
        for p in ('head', 'body', 'core'): tx.update(json.load(open(f'{M}/qm_{p}{s}.json'))['textures'])
        d = json.load(open(f'{M}/qm_body{s}.json'))['display']; jd({'textures': {**{k: tx[k] for k in sorted(use)}, 'particle': tx['particle']}, 'display': d, 'elements': els}, f'{M}/qj_drill{s}.json')
        for w in ('down', 'side', 'up'): jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/qj_drill{s}'}}, f'{I}/qj_drill_{w}{s}.json'); n += 1
    for name, sub in (('boat', False), ('sub', True)):
        els = json.loads(json.dumps(motor(sub)._els['drill']))
        for e in els:
            for f in e['faces'].values(): f['texture'] = '#qm_' + f['texture'].lstrip('#').removeprefix('qm_')
        use = {f['texture'][1:] for e in els for f in e['faces'].values()}
        for s in SKINS:
            tx = {}
            for p in ('head', 'body', 'core'): tx.update(json.load(open(f'{M}/qm_{p}{s}.json'))['textures'])
            d = json.load(open(f'{M}/qm_body{s}.json'))['display']; jd({'textures': {**{k: tx[k] for k in sorted(use)}, 'particle': tx['particle']}, 'display': d, 'elements': els}, f'{M}/qj_drill_{name}{s}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/qj_drill_{name}{s}'}}, f'{I}/qj_drill_{name}{s}.json'); n += 1
    # ---- and all of it, rusted
    for k, im in A.texs(dict(A.C, **RUST)).items(): weather(im, k).save(f'{T}/qm_{k}_rust.png')
    im = Image.open(f'{T}/qm_face_gold.png'); g = A.visor('gold', dict(A.C, **RUST)).convert('RGBA'); px = g.load()
    for x in range(g.width):
        for y in range(g.height):
            for a, b in ((hi, to[0]), (lo, to[1])):
                if sum(abs(px[x, y][i] - a[i]) for i in range(3)) < 24: px[x, y] = tuple(b[:3]) + (px[x, y][3],)
    g.save(f'{T}/qm_face_netherite_rust.png')
    names = {os.path.basename(f)[:-5] for q in ('qm_', 'qj_') for f in glob.glob(f'{M}/{q}*.json')}; names = {q for q in names if not q.endswith('_rust') and not any(q.endswith(s) for s in SKINS[1:])}
    for q in sorted(names):
        m = json.load(open(f'{M}/{q}.json'))
        for k, v in m['textures'].items():
            t = v.split('/')[-1]
            if t.startswith('qm_') and os.path.exists(f'{T}/{t}_rust.png'): m['textures'][k] = v + '_rust'
        jd(m, f'{M}/{q}_rust.json')
    for f in glob.glob(f'{I}/qm_*.json') + glob.glob(f'{I}/qj_*.json'):
        q = os.path.basename(f)[:-5]
        if q.endswith('_rust') or any(q.endswith(s) for s in SKINS[1:]): continue
        t = open(f).read()
        for w in sorted(names, key=len, reverse=True): t = t.replace(f'"bm:item/{w}"', f'"bm:item/{w}_rust"')
        open(f'{I}/{q}_rust.json', 'w').write(t); n += 1
    # ---- his medal (the owner: "Can u move Axiom's champion medal to where my cursor is aimed?"): hung from his jaw, in the middle, not off an ear
    f = f'{M}/champ_axiom_medal.json'
    if os.path.exists(f):
        m = json.load(open(f)); xs = [e['from'][0] for e in m['elements']] + [e['to'][0] for e in m['elements']]
        if (min(xs) + max(xs)) / 2 < 6:
            for e in m['elements']:
                for k in ('from', 'to'): e[k] = [round(e[k][0] + 5.73, 3), round(e[k][1] - 14.9, 3), round(e[k][2] - 7.7, 3)]
            jd(m, f)
    print('axiom2_art:', n, 'items')


if __name__ == '__main__': apply(sys.argv[1] if len(sys.argv) > 1 else 'out_p2/BlackMarket_RP')
