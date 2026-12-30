"""6.4: MEGA AXIOM. The owner: "Tier 3 Axiom can unlock a "Mega Axiom" form that is large enough to carry even big followers like Apophiss. It isn't just a size increase. It's a new form. This bad boi requires an ethereal gem to run and gets access to rocket launchers and some devastating jaws".
Another body on the same joints (axiom_art.PIVOT), so that all he knows how to do he can do in this one: `qx_<part>`. A ram-horned head, cut with the X, over a jaw that works (the "beam" part's place); a hull like a ship's, finned down the spine; the gem in a cage on his back, in all nine colors; turbines in his flanks; legs like piers, with a spike at the
knee and four hooked claws; and nine rockets on each shoulder (the guns' place). Same textures, so every plating of his has its own: blue, rust, and the shiny's white and gold. (life/Axiom puts it on; client Stomp draws it as big as it is.)
Run after axiom2_art (gen_rp), or on its own: python3 mega_art.py <pack>"""
import glob, json, math, os, sys
from PIL import Image
from fol5_kit import Rig, slab, hexc, mix, put
import axiom_art as A

SKINS = [''] + [f'_c{i}' for i in range(1, 8)] + ['_rust']
F6 = A.F6


def rig():
    R = Rig('qm_', .78, A.PIVOT, A.PARENT); B = R.box
    pair = lambda s, a, b: sorted((s * a, s * b))
    # ================ the hull: keel, a waist of dark, three belts of plate, a deck; stepped so that no side of it's flat
    slab(R, 'body', 8.8, 11.2, 6.4, 'dk', hd=8.2); slab(R, 'body', 11.0, 13.2, 8.2, 'st2', hd=9.6, k=.7); slab(R, 'body', 13.0, 17.6, 9.2, 'bl', hd=10.6, k=.7); slab(R, 'body', 17.4, 18.6, 9.7, 'tr', hd=11.0, k=.7); slab(R, 'body', 18.4, 21.6, 8.4, 'bl', hd=9.6, k=.68); slab(R, 'body', 21.4, 22.6, 7.2, 'st', hd=8.6, k=.7)
    for s in (-1, 1):
        # turbines, one in each flank: a ring, blades, and a lit throat; ribs before and behind
        for r in (0, 45): B('body', (s * 9.4 - .9, 12.4, -2.8), (s * 9.4 + .9, 18.0, 2.8), 'st2', rot=('x', r, (s * 9.4, 15.2, 0)))
        for r in (0, 45): a, b = pair(s, 9.9, 10.6); B('body', (a, 13.3, -1.9), (b, 17.1, 1.9), 'glow', rot=('x', r, (s * 10, 15.2, 0)), light=13)
        for i in range(4): a, b = pair(s, 10.3, 10.9); B('body', (a, 14.9, -2.5), (b, 15.5, 2.5), 'dk', rot=('x', (-45, -22.5, 22.5, 45)[i], (s * 10, 15.2, 0)))
        for z in (-7.0, -4.9, 4.9, 7.0): a, b = pair(s, 8.8, 9.7); B('body', (a, 13.4, z - .7), (b, 17.2, z + .7), 'dk'); a, b = pair(s, 9.3, 9.8); B('body', (a, 14.6, z - .45), (b, 15.8, z + .45), 'glow', light=11)
        # shoulder decks for the launchers, the armor that hangs over his hips, and exhausts
        a, b = pair(s, 5.4, 9.8); B('body', (a, 21.2, -2.6), (b, 22.8, 4.8), 'st'); a, b = pair(s, 5.8, 9.4); B('body', (a, 22.6, -2.0), (b, 23.3, 4.2), 'tr')
        for z in (-8.2, 8.4): a, b = pair(s, 6.4, 10.4); B('body', (a, 17.6, z - 2.4), (b, 19.0, z + 2.4), 'bl2', rot=('z', -s * 22.5, (s * 6.4, 18.6, z))); a, b = pair(s, 9.0, 10.8); B('body', (a, 16.6, z - 2.0), (b, 17.7, z + 2.0), 'tr', rot=('z', -s * 22.5, (s * 6.4, 18.6, z)))
        for r in (0, 45): B('body', (s * 4.4 - 1.5, 15.0, 9.6), (s * 4.4 + 1.5, 18.0, 13.2), 'st2', rot=('z', r, (s * 4.4, 16.5, 11)))
        for r in (0, 45): B('body', (s * 4.4 - 1.0, 15.5, 12.9), (s * 4.4 + 1.0, 17.5, 13.5), 'core', rot=('z', r, (s * 4.4, 16.5, 13)), light=14, full=True)
    B('body', (-3.4, 11.6, 10.0), (3.4, 14.4, 11.2), 'x', uv=F6)
    for i, (z, h) in enumerate(((7.4, 3.4), (9.6, 2.4))): B('body', (-.55, 22.2, z - 1.0), (.55, 22.4 + h, z + 1.0), 'tr' if i % 2 else 'st', rot=('x', -22.5, (0, 22.4, z)))      # (fins, down the spine)
    # ================ the cage on his back: four bent ribs, and the gem in it (the "core" part: it turns)
    for a in range(4):
        t = math.radians(45 + 90 * a); x, z = 3.9 * math.cos(t), 2.0 + 3.9 * math.sin(t); B('body', (x - .55, 22.2, z - .55), (x + .55, 28.6, z + .55), 'tr'); B('body', (x - .8, 21.8, z - .8), (x + .8, 23.2, z + .8), 'dk'); B('body', (x * .72 - .5, 28.2, 2 + (z - 2) * .72 - .5), (x * .72 + .5, 30.0, 2 + (z - 2) * .72 + .5), 'tr')
    for r in (0, 45): B('body', (-2.4, 29.6, -.4), (2.4, 30.5, 4.4), 'bl2', rot=('y', r, (0, 30, 2)))
    for r in (0, 45): B('body', (-4.6, 21.9, -2.6), (4.6, 22.9, 6.6), 'dk', rot=('y', r, (0, 22, 2)))
    for i in range(9):                                                         # (nine shards in one: a ring of eight round the last)
        t = math.tau * i / 8; k = 0 if i == 8 else 1; x, z = 1.25 * k * math.cos(t), 1.0 + 1.25 * k * math.sin(t); h = 3.1 if k else 4.6; u = i * 16 / 9; uv = {f: [u + .2, 1, u + 1.5, 15] for f in F6}
        B('core', (x - .72, 25.6 - h * .5, z - .72), (x + .72, 25.6 + h * .5, z + .72), 'nine', rot=('y', 45, (x, 25, z)), light=15, full=True, uv=uv); B('core', (x - .4, 25.6 + h * .5 - .05, z - .4), (x + .4, 25.6 + h * .5 + .8, z + .4), 'nine', rot=('y', 45, (x, 25, z)), light=15, full=True, uv=uv)
    # ================ the head: a ram's. The X across a plate that juts; horns that go back, round and forward; a brow; and teeth all along the top
    B('head', (-7.0, 13.0, -14.0), (7.0, 23.0, -8.0), 'st', shift=False); B('head', (-7.0, 13.0, -14.1), (7.0, 23.0, -14.0), 'FACE', faces=('north',), uv={'north': [0, 0, 12, 9.6]}, light=7)
    B('head', (-7.8, 22.2, -15.2), (7.8, 24.4, -8.6), 'bl', rot=('x', -8, (0, 23, -10))); B('head', (-2.4, 23.6, -15.9), (2.4, 26.0, -9.6), 'tr'); B('head', (-1.2, 25.6, -15.4), (1.2, 28.4, -13.0), 'tr', rot=('x', -22.5, (0, 25.6, -14)))
    B('head', (-6.4, 11.4, -15.4), (6.4, 13.6, -8.4), 'bl2'); B('head', (-7.2, 12.4, -14.6), (7.2, 13.3, -8.2), 'tr')
    for s in (-1, 1):
        a, b = pair(s, 6.8, 8.4); B('head', (a, 13.4, -14.4), (b, 22.6, -8.4), 'bl')
        # the horn, five pieces of it, each a little thinner and turned on from the last
        for (x, y, z), (w, h, d), ax, an in (((8.0, 23.8, -9.4), (1.9, 2.2, 1.9), 'x', -22.5), ((8.9, 27.0, -7.9), (1.75, 2.3, 1.75), 'x', -22.5), ((9.4, 30.0, -8.4), (1.55, 1.9, 1.9), 'x', 22.5), ((9.3, 31.2, -11.2), (1.3, 1.3, 2.2), 'x', 0), ((8.8, 30.6, -14.2), (1.0, 1.0, 2.0), 'x', 22.5), ((8.3, 29.4, -16.8), (.65, .65, 1.6), 'x', 22.5)):
            B('head', (s * x - w, y - h, z - d), (s * x + w, y + h, z + d), 'tr' if w < 1.5 else 'st', **(dict(rot=(ax, an, (s * x, y, z))) if an else {}))
        for i in range(4): x = s * (1.1 + i * 1.6); h = (2.6, 1.7, 2.1, 3.2)[i]; B('head', (x - .55, 11.6 - h, -15.3 + (i == 3) * .6), (x + .55, 11.8, -14.2 + (i == 3) * .6), 'tooth'); B('head', (x - .3, 11.0 - h, -15.0 + (i == 3) * .6), (x + .3, 11.8 - h, -14.5 + (i == 3) * .6), 'tooth')
        for i in range(3): z = -12.6 + i * 1.7; h = (1.9, 1.5, 1.2)[i]; a, b = pair(s, 5.5, 6.3); B('head', (a, 11.6 - h, z - .5), (b, 11.8, z + .5), 'tooth')
    # ================ the jaw (hinged under his ears): a scoop, its own row of teeth, a furnace down its throat
    B('beam', (-6.2, 6.6, -14.6), (6.2, 9.0, -6.6), 'bl2'); B('beam', (-5.2, 5.6, -13.4), (5.2, 6.8, -7.4), 'st'); B('beam', (-6.7, 8.2, -15.0), (6.7, 9.2, -6.4), 'tr'); B('beam', (-4.6, 9.1, -13.2), (4.6, 9.35, -7.4), 'core', light=15, full=True)
    B('beam', (-1.6, 5.4, -15.8), (1.6, 9.4, -14.2), 'tr', rot=('x', 22.5, (0, 7, -15)))
    for s in (-1, 1):
        a, b = pair(s, 6.0, 7.6); B('beam', (a, 6.8, -9.6), (b, 12.0, -6.2), 'bl'); a, b = pair(s, 7.2, 8.0); B('beam', (a, 9.4, -8.8), (b, 11.4, -6.8), 'dk')
        for i in range(4): x = s * (.56 + i * 1.6); h = (1.5, 2.3, 1.6, 2.6)[i]; B('beam', (x - .5, 9.0, -14.6 + (i == 3) * .6), (x + .5, 9.0 + h, -13.6 + (i == 3) * .6), 'tooth')
        for i in range(3): z = -11.9 + i * 1.7; a, b = pair(s, 5.3, 6.1); B('beam', (a, 9.0, z - .5), (b, 10.4 + (i == 0) * .5, z + .5), 'tooth')
    # ================ the legs: two struts and a ram between them; then piers
    for p, q, sx, sz in (('legfr', 'shinfr', 1, -1), ('legfl', 'shinfl', -1, -1), ('legbr', 'shinbr', 1, 1), ('legbl', 'shinbl', -1, 1)):
        x0, y0, z0 = A.PIVOT[p]; x1, y1, z1 = A.PIVOT[q]
        R.seg(p, (x0, y0 + .6, z0), (x1, y1 + 3.2, z1), 5.4, 5.6, 'st2', ext=.5); R.seg(p, (x0, y0 + 3.2, z0), (x1, y1 + 6.0, z1), 4.0, 2.0, 'bl', ext=.3); R.seg(p, (x0, y0 + 4.4, z0), (x1, y1 + 7.0, z1), 1.6, 1.2, 'tr'); R.seg(p, (x0, y0 - 2.6, z0), (x1, y1 - .4, z1), 2.0, 2.0, 'dk')
        for r in (0, 45): B(p, (x0 - 3.0, y0 - 3.2, z0 - 3.0), (x0 + 3.0, y0 + 3.4, z0 + 3.0), 'dk', rot=('y', r, (x0, y0, z0)))
        # the knee: a block of plate with the X on it, a cap, and a spike going up and out
        B(q, (x1 - 4.2, y1 - 1.0, z1 - 4.2), (x1 + 4.2, y1 + 7.0, z1 + 4.2), 'bl', shift=False); B(q, (x1 - 4.7, y1 + 5.6, z1 - 4.7), (x1 + 4.7, y1 + 6.8, z1 + 4.7), 'tr'); B(q, (x1 - 3.2, y1 + 6.7, z1 - 3.2), (x1 + 3.2, y1 + 8.6, z1 + 3.2), 'st'); B(q, (x1 - 4.7, y1 - 1.2, z1 - 4.7), (x1 + 4.7, y1 - .2, z1 + 4.7), 'tr')
        a, b = pair(sx, 0, 0); a, b = sorted((x1 + sx * 4.1, x1 + sx * 4.8)); B(q, (a, y1 + .2, z1 - 2.9), (b, y1 + 5.4, z1 + 2.9), 'x', uv=F6); a, b = sorted((z1 + sz * 4.1, z1 + sz * 4.8)); B(q, (x1 - 2.9, y1 + .2, a), (x1 + 2.9, y1 + 5.4, b), 'x', uv=F6)
        for i, (w, h) in enumerate(((1.5, 2.6), (1.05, 2.4), (.55, 2.2))): y = y1 + 8.2 + i * 2.1; B(q, (x1 - w, y, z1 - w), (x1 + w, y + h, z1 + w), 'tr' if i else 'st2', rot=('y', 45, (x1, y, z1)))
        # the pier: a piston, a collar that's lit, a great boot of plate, and claws
        for r in (0, 45): B(q, (x1 - 2.2, 8.0, z1 - 2.2), (x1 + 2.2, y1, z1 + 2.2), 'dk', rot=('y', r, (x1, 10, z1)))
        for r in (0, 45): B(q, (x1 - 2.75, 10.6, z1 - 2.75), (x1 + 2.75, 11.6, z1 + 2.75), 'glow', rot=('y', r, (x1, 10, z1)), light=12)
        B(q, (x1 - 4.0, 2.0, z1 - 4.0), (x1 + 4.0, 9.4, z1 + 4.0), 'st', shift=False); B(q, (x1 - 4.6, 7.8, z1 - 4.6), (x1 + 4.6, 9.6, z1 + 4.6), 'bl2'); B(q, (x1 - 4.6, 1.4, z1 - 4.6), (x1 + 4.6, 3.0, z1 + 4.6), 'bl'); a, b = sorted((x1 + sx * 3.9, x1 + sx * 4.6)); B(q, (a, 3.2, z1 - 1.4), (b, 7.6, z1 + 1.4), 'tr')
        for i, r in enumerate((22.5, 0, -22.5)): d = (i - 1) * 2.9; B(q, (x1 + d - 1.15, .5, z1 - 6.6), (x1 + d + 1.15, 2.6, z1 - 3.4), 'tr', rot=('y', r, (x1 + d, 1, z1 - 4))); B(q, (x1 + d - .8, 0, z1 - 8.6), (x1 + d + .8, 1.5, z1 - 6.3), 'tooth', rot=('y', r, (x1 + d, 1, z1 - 4)))
        B(q, (x1 - 1.3, .3, z1 + 3.8), (x1 + 1.3, 2.2, z1 + 6.4), 'tr'); B(q, (x1 - .8, 0, z1 + 6.2), (x1 + .8, 1.3, z1 + 7.8), 'tooth')
    # ================ the launchers: a box of nine tubes, a rocket's nose in every one; a fin, a sight
    for g, s in (('gunr', 1), ('gunl', -1)):
        x, y, z = A.PIVOT[g]; B(g, (x - 1.2, y - 1.4, z - 1.4), (x + 1.2, y + 1.6, z + 1.4), 'dk'); B(g, (x - 3.6, y + 1.2, z - 5.6), (x + 3.6, y + 8.2, z + 4.8), 'bl', shift=False); B(g, (x - 4.0, y + 1.0, z - 6.2), (x + 4.0, y + 1.9, z - 4.6), 'tr'); B(g, (x - 4.0, y + 7.5, z - 6.2), (x + 4.0, y + 8.5, z - 4.6), 'tr')
        for m in (-1, 1): B(g, (x + m * 3.65 - .4, y + 1.0, z - 6.2), (x + m * 3.65 + .4, y + 8.5, z - 4.6), 'tr'); B(g, (x + m * 3.65 - .25, y + 2.4, z - 3.8), (x + m * 3.65 + .25, y + 7.0, z + 3.4), 'x', uv=F6)
        for i in range(3):
            for j in range(3): cx, cy = x + (i - 1) * 2.25, y + 4.7 + (j - 1) * 2.05; B(g, (cx - .95, cy - .9, z - 6.0), (cx + .95, cy + .9, z - 5.5), 'dk'); B(g, (cx - .62, cy - .6, z - 6.7), (cx + .62, cy + .6, z - 5.8), 'war'); B(g, (cx - .3, cy - .3, z - 7.3), (cx + .3, cy + .3, z - 6.6), 'tooth')
        B(g, (x - 2.8, y + 2.4, z + 4.6), (x + 2.8, y + 7.2, z + 5.6), 'dk'); [B(g, (x + (i - 1) * 1.8 - .6, y + 4.0, z + 5.4), (x + (i - 1) * 1.8 + .6, y + 5.4, z + 5.9), 'glow', light=13) for i in range(3)]; B(g, (x - .5, y + 8.2, z - 2.0), (x + .5, y + 10.4, z + 3.6), 'st', rot=('x', 22.5, (x, y + 8.2, z + 1)))
        B('fla' + g[-1], (A.PIVOT['fla' + g[-1]][0] - 3, A.PIVOT['fla' + g[-1]][1] - 3, A.PIVOT['fla' + g[-1]][2] - 1), (A.PIVOT['fla' + g[-1]][0] + 3, A.PIVOT['fla' + g[-1]][1] + 3, A.PIVOT['fla' + g[-1]][2] + 1), 'core', light=15, full=True)
    return R


def apply(rp):
    T = os.path.join(rp, 'assets/bm/textures/block'); M = os.path.join(rp, 'assets/bm/models/item'); I = os.path.join(rp, 'assets/bm/items'); n = 0
    jd = lambda o, f: json.dump(o, open(f, 'w'), separators=(',', ':'))
    im = Image.new('RGBA', (64, 64)); cols = ('#ff5a6a', '#ff9a3a', '#ffe05a', '#7ae05a', '#3ad8c8', '#4a9aff', '#9a6aff', '#ff7ad8', '#ffffff')
    for x in range(64):
        for y in range(64): c = cols[min(8, x * 9 // 64)]; put(im, x, y, mix(c, '#ffffff', .55 if (x * 9 // 64 * 7 - x + y // 5) % 5 == 0 else .12) if y % 9 else mix(c, '#ffffff', .7))
    im.save(f'{T}/qx_nine.png')
    # (6.4b, the owner: "make his teeth in mega form look more like metal and less like bones": ground steel, blue-black at the root, bright down to the edge)
    im = Image.new('RGBA', (32, 32)); ramp = ('#2a303a', '#3e4654', '#5a6474', '#76828f', '#929eac', '#aab6c4', '#c6d2de', '#eef6ff')
    for x in range(32):
        for y in range(32): v = min(7, y * 8 // 32); put(im, x, y, mix(ramp[v], '#ffffff', .75) if x % 16 in (4, 5) else mix(ramp[v], '#0a0e14', .45) if x % 16 in (0, 15) else mix(ramp[v], '#ffffff', .12) if (x + y) % 7 == 0 else ramp[v])
    im.save(f'{T}/qx_tooth.png')
    for k, (a, b, c) in {'war': ('#e83a2a', '#ff8a6a', '#8a1410')}.items():
        im = Image.new('RGBA', (32, 32))
        for x in range(32):
            for y in range(32): put(im, x, y, b if (x + y * 3) % 11 == 0 else c if y > 27 or x % 16 == 0 else mix(a, c, (y / 31) * .35))
        im.save(f'{T}/qx_{k}.png')
    own = {'qm_nine': 'bm:block/qx_nine', 'qm_tooth': 'bm:block/qx_tooth', 'qm_war': 'bm:block/qx_war'}; R = rig()
    for s in SKINS:
        tx = {}
        for p in ('head', 'body', 'core', 'legfr', 'shinfr', 'beam', 'flar'): tx.update(json.load(open(f'{M}/qm_{p}{s}.json'))['textures'])
        tx.update(own); disp = json.load(open(f'{M}/qm_body{s}.json'))['display']
        for p, raw in R._els.items():
            if not raw: continue
            els = json.loads(json.dumps(raw))
            for e in els:
                for f in e['faces'].values(): f['texture'] = '#qm_' + f['texture'].lstrip('#').removeprefix('qm_')
            use = {f['texture'][1:] for e in els for f in e['faces'].values()}
            def write(name, face=None):
                t = {k: (tx[face] if k == 'qm_FACE' else tx[k]) for k in sorted(use)}; jd({'textures': {**t, 'particle': tx['particle']}, 'display': disp, 'elements': els}, f'{M}/{name}.json')
            if p != 'head': write(f'qx_{p}{s}'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/qx_{p}{s}'}}, f'{I}/qx_{p}{s}.json'); n += 1; continue
            for f in glob.glob(f'{M}/qm_head*.json'):                              # (every face he has, in this one)
                q = os.path.basename(f)[:-5]; k = q[len('qm_head'):]
                if s and not k.endswith(s) or not s and any(k.endswith(z) for z in SKINS[1:]): continue
                k = k[:len(k) - len(s)] if s else k; mt = json.load(open(f))['textures']; fk = next(x for x in mt if x.startswith('qm_face')); tx[fk] = mt[fk]; write(f'qx_head{k}{s}', fk)
            for f in glob.glob(f'{I}/qm_head*.json'):
                q = os.path.basename(f)[:-5]; k = q[len('qm_head'):]
                if s and not k.endswith(s) or not s and any(k.endswith(z) for z in SKINS[1:]): continue
                open(f'{I}/qx_head{k}.json', 'w').write(open(f).read().replace('bm:item/qm_head', 'bm:item/qx_head')); n += 1
    print('mega_art:', n, 'items')


if __name__ == '__main__': apply(sys.argv[1] if len(sys.argv) > 1 else 'out_p2/BlackMarket_RP')
