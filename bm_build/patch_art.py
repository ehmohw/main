"""5.6: PATCH - what the Gem of Chaos made out of things that broke, and kept. Knee-high and lopsided: half of it's cracked purple crystal and half's scraps in crayon colors, and there's gold poured into every crack; one big button for an eye and one small one that glows; no two limbs the same. Proud of all of it.
The shiny's white porcelain with rainbow seams. Prefix pt_."""
import math
import random
from PIL import Image
from fol5_kit import Rig, hexc, mix, limb, T, cells, soft, lit, metal, glow, planks, put, slab, ball

PIVOT = {'body': (0, 6.0, 0), 'head': (0, 11.4, 0), 'armr': (4.4, 10.2, 0), 'arml': (-4.2, 9.8, 0), 'legr': (1.9, 5.8, 0), 'legl': (-1.9, 5.8, 0), 'burst': (0, 7.0, 0), 'plates': (0, 8.0, 0), 'thrown': (0, 8.0, -15.0), 'odd': (-6.4, 4.4, -1.2)}
PARENT = {'body': None, 'head': 'body', 'armr': 'body', 'arml': 'body', 'legr': None, 'legl': None, 'burst': None, 'plates': 'body', 'thrown': None, 'odd': 'arml'}
FACES = ('happy', 'blink', 'wow', 'hurt', 'sleepy', 'grin')
R = Rig('pt_', 0.95, PIVOT, PARENT, FACES, face_part='head', opt=('burst', 'plates', 'thrown', 'odd')); B = R.box
C = dict(cr=('#2c1450', '#5a2c9c', '#9a5ce0', '#e0bcff'), red='#e8574a', blue='#4a92e8', yel='#f4c93c', grn='#5cc26a', gold=('#a86a10', '#e8b030', '#ffe27a', '#fffbe0'), paper='#f4ecd8', eye=('#fff6c0', '#ffc83a', '#e87a1a'), btn='#2e6a8a', wood='#a87a4a', thread='#fff4e0')
LOOK = {'_rose': dict(cr=('#5a1430', '#a82c5c', '#f06a9c', '#ffd0e0'), red='#ff9a7a', blue='#c88af0', yel='#ffd8a0', grn='#ffb0c8', btn='#8a2a5a'), '_frost': dict(cr=('#123a5a', '#2c7aa8', '#7ac8f0', '#e4faff'), red='#a8c4e8', blue='#5a8ad0', yel='#e8f4ff', grn='#8ae0e0', gold=('#7a8a9a', '#b8c8d8', '#e8f2fa', '#ffffff'), btn='#3a4a8a')}
SHINY = dict(cr=('#c8ccd8', '#e8eaf2', '#fafbff', '#ffffff'), red='#fbf6f0', blue='#eef4fa', yel='#fffaf0', grn='#f2f8f2', gold=('#ff5a8a', '#ffb03a', '#5ad0a0', '#6a9aff'), paper='#ffffff', eye=('#ffffff', '#ff9ad0', '#8a7aff'), btn='#c8a8f0', wood='#f4f0ea', thread='#ff9ad0')


def seams(im, c, seed, n=4):
    """gold, poured into the cracks"""
    r = random.Random(seed); g = c['gold']
    for k in range(n):
        x, y, a = r.randrange(64), r.randrange(64), r.uniform(0, 6.28)
        for i in range(34):
            q = g[(k + i // 9) % 4] if len(set(g)) > 3 and g[0] == '#ff5a8a' else g[2] if i % 7 < 5 else g[3]
            for dx, dy in ((0, 0), (1, 0), (0, 1)): put(im, int(x + dx) % 64, int(y + dy) % 64, q if (dx, dy) != (0, 1) else mix(q, '#000000', .25))
            a += r.uniform(-.55, .55); x += 1.5 * math.cos(a); y += 1.5 * math.sin(a)
            if r.random() < .06: a += r.choice((-1.1, 1.1))
    return im


def crystal(c, seed):
    p = c['cr']
    def f(x, y, r): v = ((x * 3 + y * 5) // 14 + (x // 11) * 2 + seed) % 5; return (p[1], p[2], p[1], mix(p[2], p[3], .5), p[0])[v]
    return lit(cells(f, seed, 2), 1.08, .9, 12)


def cloth(col, c, seed, kind):
    im = soft(col, mix(col, '#ffffff', .2), mix(col, '#000000', .14), seed, .2); d = mix(col, '#ffffff', .55); k = mix(col, '#000000', .3)
    for y in range(64):
        for x in range(64):
            if kind == 'dots' and (x % 16 - 8) ** 2 + (y % 16 - 8 + (x // 16 % 2) * 8) ** 2 < 9: put(im, x, y, d)
            if kind == 'stripe' and x % 12 < 4: put(im, x, y, d)
            if kind == 'plaid' and (x % 16 < 3 or y % 16 < 3): put(im, x, y, k if x % 16 < 3 and y % 16 < 3 else d)
            if kind == 'crayon' and (x * 2 + y + (y * 7 % 5)) % 9 < 2: put(im, x, y, k)
    for i in range(0, 64, 6): [put(im, i + j, y0, c['thread']) for j in range(3) for y0 in (2, 61)]; [put(im, x0, i + j, c['thread']) for j in range(3) for x0 in (2, 61)]
    return im


def face(kind, c):
    """10 x 8 units: the right of it (the viewer's) scraps, with a button sewn on; the left crystal, with a light in it; a stitched mouth"""
    im = Image.new('RGBA', (64, 64)); a, b = cloth(c['yel'], c, 5, 'crayon'), crystal(c, 6)
    for y in range(64):
        for x in range(64): e = 22 + round(2.4 * math.sin(y / 2.2) + (y % 7 > 3)); im.putpixel((x, y), (b if x < e - 4 else a).getpixel((x, y)))
    for y in range(33):
        e = 22 + round(2.4 * math.sin(y / 2.2) + (y % 7 > 3)); [put(im, e - 5 + i, y, c['gold'][(1, 2, 3)[i] if c['gold'][0] != '#ff5a8a' else (y // 6 + i) % 4]) for i in range(3)]
    cx, cy = 29, 13; k = c['btn']
    if kind in ('happy', 'blink', 'sleepy'):
        for x in range(-6, 7): y = round((abs(x) / 6) ** 2 * 3) * (1 if kind == 'happy' else -1); [put(im, cx + x, cy + y + j + (3 if kind == 'sleepy' else 0), '#2a1a2a') for j in (0, 1)]
    else:
        for y in range(-8, 9):
            for x in range(-8, 9):
                d = math.hypot(x, y)
                if d < 8.2: put(im, cx + x, cy + y, mix(k, '#000000', .45) if d > 7 else mix(k, '#ffffff', .3) if d > 5.4 and x + y < 0 else k if d > 5 else mix(k, '#000000', .15))
        for x, y in ((-2, -2), (1, -2), (-2, 1), (1, 1)): [put(im, cx + x + i, cy + y + j, '#181018') for i in (0, 1) for j in (0, 1)]
        for i in range(-2, 3): put(im, cx + i, cy + i, c['thread']); put(im, cx + i, cy - i - 1, c['thread'])
    ex, ey = 9, 14; hi, mid, lo = c['eye']; rr = {'wow': 4.6, 'hurt': 0, 'happy': 0, 'blink': 0, 'sleepy': 2}.get(kind, 3.4)
    if kind == 'happy': [put(im, ex + x, ey + round((abs(x) / 4) ** 2 * 3) + j, mid) for x in range(-4, 5) for j in (0, 1)]
    elif kind in ('blink',): [put(im, ex + x, ey + 1, mid) for x in range(-3, 4)]
    elif kind == 'hurt': [put(im, ex + i, ey + s * i, mid) for i in range(-3, 4) for s in (-1, 1)]
    else:
        for y in range(-6, 7):
            for x in range(-6, 7):
                d = math.hypot(x, y); d < rr + 1 and put(im, ex + x, ey + y, '#1a0c2c'); d < rr and put(im, ex + x, ey + y, hi if d < rr * .4 else mid if d < rr * .75 else lo)
    y0 = 25; ink = '#2a1428'
    if kind == 'wow': [put(im, 20 + x, y0 + y, ink) for x in range(-3, 4) for y in range(-2, 4) if (x / 3.4) ** 2 + ((y - .5) / 3) ** 2 < 1]
    else:
        w = 9 if kind in ('happy', 'grin') else 7
        for x in range(-w, w + 1):
            y = y0 + (round(3 - 3 * (x / w) ** 2) if kind != 'hurt' else round(3 * (x / w) ** 2)); put(im, 20 + x, y, ink); put(im, 20 + x, y + 1, ink)
            if x % 4 == 0: [put(im, 20 + x, y + j, c['thread']) for j in (-1, 0, 1, 2)]
            if kind in ('happy', 'grin') and abs(x) < w - 2 and x % 4: put(im, 20 + x, y + 2, '#ffffff')
    return im


def texs(c):
    t = {'cr': seams(crystal(c, 1), c, 1, 3), 'cr2': seams(crystal(c, 2), c, 2, 2), 'red': cloth(c['red'], c, 3, 'dots'), 'blue': cloth(c['blue'], c, 4, 'plaid'), 'yel': cloth(c['yel'], c, 5, 'crayon'), 'grn': cloth(c['grn'], c, 6, 'stripe'), 'gold': metal(c['gold'], 7), 'paper': soft(c['paper'], '#ffffff', mix(c['paper'], '#000000', .1), 8, .15), 'wood': planks((mix(c['wood'], '#000000', .4), mix(c['wood'], '#000000', .15), c['wood'], mix(c['wood'], '#ffffff', .3)), 9), 'btn': soft(c['btn'], mix(c['btn'], '#ffffff', .3), mix(c['btn'], '#000000', .3), 10, .15), 'spark': glow(c['eye'], 16), 'iron': metal(('#4a5260', '#8a94a4', '#c0c8d4', '#f0f4f8'), 11), 'face': face(None, c)}
    for f in FACES: t[f'face_{f}'] = face(f, c)
    return t


BASE = texs(C)
for k, v in BASE.items(): R.tex(k, v)
for sfx, ch in list(LOOK.items()) + [('_sh', SHINY)]:
    for k, v in texs(dict(C, **ch)).items(): R.tex(k + sfx, v)
    R.skin(sfx, {k: k + sfx for k in BASE})
# ---- a body in four pieces that don't quite meet, and gold where they don't
B('body', (-.4, 6.0, -2.9), (4.0, 11.4, 2.7), 'cr', shift=False); B('body', (-4.0, 7.8, -2.7), (0, 11.6, 2.9), 'red'); B('body', (-3.8, 5.4, -2.8), (-.2, 8.0, 2.6), 'blue'); B('body', (-.5, 5.5, -3.02), (.1, 11.5, 3.0), 'gold'); B('body', (-4.06, 7.7, -2.95), (-.2, 8.15, 2.95), 'gold'); B('body', (.8, 6.6, -3.15), (3.0, 8.8, -2.8), 'grn', rot=('z', 11, (2, 7.7, -3))); B('body', (-2.9, 8.8, 2.8), (-.9, 10.8, 3.1), 'yel', rot=('z', -14, (-2, 10, 3)))
B('body', (-2.6, 9.0, -3.3), (-1.2, 10.4, -2.6), 'btn')
# ---- the head: too big, a bit crooked; one ear a shard, the other a scrap; a tuft of whatever it is
B('head', (-.2, 11.6, -3.98), (5, 19.6, 4.02), 'cr2', faces=('east', 'south', 'up', 'down'), shift=False); B('head', (-5, 11.6, -3.98), (-.2, 19.6, 4.02), 'blue', faces=('south', 'up', 'down', 'west')); B('head', (-5, 11.6, -4.06), (5, 19.6, -4.0), 'FACE', faces=('north',), uv={'north': [0, 0, 10, 8]})
B('head', (-.5, 19.4, -4.15), (.2, 19.9, 4.2), 'gold'); B('head', (-.5, 11.6, 3.95), (.2, 19.7, 4.25), 'gold')
R.seg('head', (3.4, 19.2, .4), (4.8, 24.0, .8), 2.4, 2.4, 'cr'); R.seg('head', (2.2, 19.4, 1.2), (1.8, 22.0, 1.8), 1.6, 1.6, 'cr2'); R.seg('head', (4.4, 18.6, -1.0), (6.6, 21.0, -1.2), 1.4, 1.4, 'cr2')
B('head', (-4.6, 19.2, -.6), (-2.0, 23.2, .1), 'red', rot=('z', 16, (-3.3, 19.4, 0))); B('head', (-4.4, 22.0, -.7), (-2.2, 22.6, .2), 'gold', rot=('z', 16, (-3.3, 19.4, 0))); B('head', (-1.6, 19.4, -1.6), (.4, 20.6, .8), 'grn', rot=('y', 20, (-.6, 20, 0)))
# ---- its arms: one a great lump of crystal with a gold wrist; the other a stick with a mitten sewn on
B('armr', (4.0, 6.2, -1.5), (6.8, 11.0, 1.5), 'cr2', shift=False); B('armr', (3.9, 5.6, -1.65), (6.9, 6.4, 1.65), 'gold'); B('armr', (3.6, 2.4, -1.9), (7.4, 5.8, 1.9), 'cr'); R.seg('armr', (7.2, 5.0, 0), (8.6, 6.6, 0), 1.2, 1.2, 'cr2')
B('arml', (-5.0, 5.2, -.6), (-4.0, 10.6, .6), 'wood'); B('arml', (-5.6, 3.2, -1.2), (-3.4, 5.6, 1.2), 'grn'); B('arml', (-3.9, 4.2, -1.0), (-3.0, 5.6, .6), 'grn'); B('arml', (-5.7, 5.3, -1.3), (-3.3, 5.9, 1.3), 'paper')
# ---- and its legs: a spool, and a boot that was somebody's
B('legr', (.9, 1.4, -1.0), (2.9, 6.2, 1.0), 'blue'); B('legr', (.4, 0, -1.9), (3.4, 1.0, 1.9), 'wood'); B('legr', (.8, .9, -1.4), (3.0, 1.9, 1.4), 'red'); B('legr', (.5, 1.8, -1.7), (3.3, 2.4, 1.7), 'wood')
B('legl', (-2.9, 2.2, -1.0), (-.9, 6.2, 1.0), 'cr2'); B('legl', (-3.5, 0, -2.6), (-.5, 2.0, 1.5), 'iron'); B('legl', (-3.3, 1.8, -1.5), (-.7, 3.2, 1.4), 'iron'); B('legl', (-3.4, 2.9, -1.6), (-.6, 3.4, 1.5), 'gold')
rr = random.Random(4); K = ('cr', 'red', 'blue', 'yel', 'grn', 'gold', 'cr2')
for i in range(20): a, e, d = math.tau * i / 20, rr.uniform(-.5, .9), rr.uniform(7, 10.5); x, y, z = d * math.cos(a) * math.cos(e), 7 + d * .7 * math.sin(e), d * math.sin(a) * math.cos(e); s = rr.uniform(.8, 1.7); B('burst', (x - s, y - s, z - s * .5), (x + s, y + s, z + s * .5), K[i % 7], rot=('z', rr.uniform(-44, 44), (x, y, z)), light=5)
for i in range(6): a = math.tau * i / 6 + .3; x, z = 6.6 * math.sin(a), 6.6 * math.cos(a); d = math.degrees(a); B('plates', (x - 2.1, 6, z - .4), (x + 2.1, 11.6, z + .4), ('iron', 'cr', 'gold')[i % 3], rot=('y', d if d < 180 else d - 360, (x, 9, z)))
B('thrown', (-2, 6, -17), (2, 9.8, -13.2), 'cr'); B('thrown', (-1.5, 6.6, -13.4), (1.5, 9.4, -8.4), 'cr2'); B('thrown', (-1.65, 6.4, -13.6), (1.65, 9.6, -12.8), 'gold')
x, y, z = PIVOT['odd']; B('odd', (x - .3, y - 1, z - .3), (x + .3, y + 5.6, z + .3), 'wood'); B('odd', (x - 1.4, y + 5.2, z - .5), (x + 1.4, y + 8.6, z + .5), 'spark', light=13, full=True)


def P(lift=0.0, **kw): return R.ground(kw, lift)
arms = dict(armr=limb(1, 4, 9), arml=limb(-1, 8, 14)); Q = R.POSES
Q.update({'idle_a': P(**arms, head=T(0, 4, 6)), 'idle_b': P(lift=.6, _face='happy', armr=limb(1, 10, 20), arml=limb(-1, 146, 16), head=T(-4, 0, -9), body=T(0, 0, 4)), 'idle_c': P(_face='wow', **arms, head=T(4, 26, 12))})
for i in range(4): a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; Q[f'walk_{i}'] = P(lift=.5 * (i % 2), body=T(3, a * 5, a * 7), head=T(0, 0, -a * 9), legr=limb(1, 34 * a), legl=limb(-1, -26 * a), armr=limb(1, -18 * a, 14), arml=limb(-1, 40 * a, 20)); Q[f'run_{i}'] = P(lift=1.3 * (i % 2), _face='grin', body=T(14, a * 8, a * 6), head=T(-8, 0, -a * 8), legr=limb(1, 52 * a), legl=limb(-1, -52 * a), armr=limb(1, -40, 40), arml=limb(-1, -50, 40))
Q.update({'jump': P(lift=2, _face='happy', armr=limb(1, 40, 60), arml=limb(-1, 150, 30), legr=limb(1, 40), legl=limb(-1, -20)), 'sit_a': P(_face='happy', legr=limb(1, 84, 8), legl=limb(-1, 84, 8), armr=limb(1, 20, 14), arml=limb(-1, 26, 10), head=T(0, 0, 8)), 'sit_a2': P(legr=limb(1, 84, 8), legl=limb(-1, 60, 8), armr=limb(1, 20, 14), arml=limb(-1, 96, -20), head=T(10, -14, -6)), 'sit_b': P(_face='sleepy', body=T(-10), legr=limb(1, 80, 14), legl=limb(-1, 80, 14), armr=limb(1, 0, 20), arml=limb(-1, 0, 20), head=T(14, 0, 16)), 'sit_b2': P(_face='blink', body=T(-12), legr=limb(1, 80, 14), legl=limb(-1, 80, 14), armr=limb(1, 0, 20), arml=limb(-1, 0, 20), head=T(18, 0, 18)),
          'happy': P(lift=2.2, _face='happy', armr=limb(1, 130, 30), arml=limb(-1, 160, 20), legr=limb(1, 26), legl=limb(-1, -26), head=T(-8, 0, 10)), 'alert': P(_face='grin', body=T(8), armr=limb(1, 70, 6), arml=limb(-1, 40, 20), legr=limb(1, 20, 6), legl=limb(-1, -20, 6)), 'hurt': P(_face='hurt', body=T(-16, 0, 14), head=T(0, 0, -24), armr=limb(1, 30, 60), arml=limb(-1, 60, 50)), 'tired': P(_face='blink', body=T(82), head=T(0, 0, 20), legr=limb(1, 70, 20), legl=limb(-1, 90, 10), armr=limb(1, 20, 70), arml=limb(-1, 20, 70)),
          'punch_up': P(_face='grin', body=T(-8, -30), head=T(0, 24), armr=limb(1, -50, 20), arml=limb(-1, 70, 10), legl=limb(-1, 20), legr=limb(1, -16)), 'punch': P(_face='grin', body=T(14, 34), head=T(-6, -26), armr=limb(1, 100, -10), arml=limb(-1, -30, 30), legr=limb(1, 30), legl=limb(-1, -24)),
          'wobble': P(_face='wow', lift=.6, body=T(0, 0, 14), head=T(0, 0, -30), armr=limb(1, 0, 80), arml=limb(-1, 0, 80), legr=limb(1, 0, 20)), 'apart': dict(P(1.0, _show=('burst',)), _hide=('body', 'head', 'armr', 'arml', 'legr', 'legl')), 'together': P(_face='happy', armr=limb(1, 0, 110), arml=limb(-1, 0, 110), head=T(-10)),
          'throw_up': P(_face='grin', body=T(-10, -20), armr=limb(1, 160, 20), arml=limb(-1, 60, 10), head=T(-4, 14)), 'throw': P(_face='wow', _show=('thrown',), _hide=('armr',), body=T(14, 24), head=T(-6, -18), arml=limb(-1, -20, 40), legr=limb(1, 26), legl=limb(-1, -20)), 'odd': P(_face='happy', _show=('odd',), arml=limb(-1, 110, 6), armr=limb(1, 10, 20), odd=T(-100), head=T(-4, 0, 10)), 'mend': P(_face='grin', _show=('plates',), lift=.8, armr=limb(1, 0, 120), arml=limb(-1, 0, 120)), 'mend2': P(_face='grin', _show=('plates',), lift=1.2, plates=T(0, 60, 0), armr=limb(1, 0, 130), arml=limb(-1, 0, 130))})
R.DRAFT = ['idle_a', 'idle_b', 'walk_1', 'run_1', 'sit_a', 'sit_b', 'hurt', 'punch', 'apart', 'throw', 'odd', 'mend', 'happy', 'wobble', 'tired']
