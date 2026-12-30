"""5.6: THE GAMEBOY - the Gem of Creativity and the Glitch shared a room, and a game system got up and walked. A chunky gray handheld with a green screen for a face (four shades, big square pixels), a red-violet pair of buttons, a cross pad, a speaker grille, little white gloves and
boots, and its cartridge sticking out of the back like a backpack. Knee-high to a king. During some of its attacks it blinks out and is, for a moment, something out of an old game: a stack of falling blocks, an alien off a marching row, a ball and paddle, a round yellow muncher, a tiny ship, a mushroom (the
owner: "The Gameboy follower can briefly appear as retro gaming icons during some of its attacks"). Every one of those is drawn here, ours. Prefix gy_."""
import math
from PIL import Image
from fol5_kit import Rig, hexc, mix, limb, T, soft, lit, metal, put, slab, ball

PIVOT = {'body': (0, 4.4, 0), 'cart': (0, 13.6, 2.4), 'armr': (5.0, 10.6, 0), 'arml': (-5.0, 10.6, 0), 'legr': (2.4, 4.6, 0), 'legl': (-2.4, 4.6, 0),
         'icblk': (0, 0, 0), 'icinv': (0, 0, 0), 'icpad': (0, 0, 0), 'icmun': (0, 7.0, 0), 'icship': (0, 0, 0), 'icshr': (0, 0, 0), 'pix': (0, 0, 0), 'shot': (0, 8.0, -16.0)}
PARENT = {'body': None, 'cart': 'body', 'armr': 'body', 'arml': 'body', 'legr': None, 'legl': None, 'icblk': None, 'icinv': None, 'icpad': None, 'icmun': None, 'icship': None, 'icshr': None, 'pix': None, 'shot': None}
FACES = ('happy', 'blink', 'wow', 'hurt', 'sleepy', 'fierce', 'load')
ICONS = ('icblk', 'icinv', 'icpad', 'icmun', 'icship', 'icshr')
R = Rig('gy_', 0.92, PIVOT, PARENT, FACES, face_part='body', opt=ICONS + ('pix', 'shot')); B = R.box
C = dict(case='#c9c5bb', case2='#a7a39a', edge='#8d8a84', bez='#5c5a6c', g=('#1c3a1c', '#3c6a34', '#8aa82a', '#b8cc4a'), btn='#a8285c', pad='#2a2a32', glove='#f6f4ee', boot='#7a3a5a', cart='#6a6a74', label='#f0c040', a1='#e8483c', a2='#3c8ae8', a3='#f4d03c', a4='#4cc05a', a5='#b45ae0')
LOOK = {'_clear': dict(case='#a86ae0', case2='#7a44b8', edge='#5a2e96', bez='#3a2458', btn='#4ae0c8', boot='#4a2a80', cart='#3ad0b8', label='#ffffff'),
        '_teal': dict(case='#2ab8b0', case2='#1a8a88', edge='#126466', bez='#183a44', btn='#ffd23a', boot='#e8603c', cart='#e8603c', label='#fff4c0')}
SHINY = dict(case='#f2cc50', case2='#cf9c2a', edge='#a0741a', bez='#3a2a10', g=('#3a1a04', '#8a4a10', '#e8a030', '#ffe890'), btn='#ffffff', pad='#6a4a10', glove='#fffbe8', boot='#ffffff', cart='#ffffff', label='#f2cc50')

EYES = {None: ['##..##', '##..##', '##..##'], 'happy': ['.#..#.', '#.##.#', '......'], 'blink': ['......', '##..##', '......'], 'wow': ['##..##', '##..##', '##..##', '##..##'], 'hurt': ['#....#', '.#..#.', '#....#'], 'sleepy': ['......', '......', '##..##'], 'fierce': ['#....#', '##..##', '##..##'], 'load': []}
MOUTH = {None: ['#..#', '.##.'], 'happy': ['####', '#oo#', '.##.'], 'blink': ['.##.'], 'wow': ['.##.', '#oo#', '.##.'], 'hurt': ['.##.', '#..#'], 'sleepy': ['.##.'], 'fierce': ['####', '#.#.'], 'load': []}


def screen(kind, c):
    """the bezel and the glass: 8 x 6.8 units, 4 texels a unit; the picture's in 2-texel pixels"""
    im = Image.new('RGBA', (64, 64), hexc(c['bez'])); d, m, l, h = c['g']
    for y in range(3, 24):
        for x in range(3, 29): put(im, x, y, l if (x // 2 + y // 2) % 9 else mix(l, h, .5))
    for x in range(3, 29): put(im, x, 3, m)
    for y in range(3, 24): put(im, 3, y, m)
    P = lambda x, y, col: [put(im, 4 + x * 2 + i, 4 + y * 2 + j, col) for i in (0, 1) for j in (0, 1)]
    if kind == 'load':
        for i in range(8): P(2 + i, 5, d if i < 5 else m)
        for i, x in enumerate((3, 5, 7)): P(x, 3, d)
    e = EYES[kind]; ox = 3
    for y, row in enumerate(e):
        for x, ch in enumerate(row):
            if ch == '#': P(ox + x, 2 + y - (len(e) > 3), d)
    for y, row in enumerate(MOUTH[kind]):
        for x, ch in enumerate(row):
            if ch != '.': P(4 + x, 6 + y, d if ch == '#' else m)
    if kind in ('happy',): P(1, 5, m); P(10, 5, m)
    put(im, 1, 10, '#ff4a4a'); put(im, 1, 11, '#ff4a4a')
    for x in range(4, 28, 1): put(im, x, 1, mix(c['bez'], '#ffffff', .25) if x % 6 < 4 else c['btn'])
    return im


def texs(c):
    t = {'case': lit(soft(c['case'], mix(c['case'], '#ffffff', .12), c['case2'], 1, .05), 1.05, .92, 14), 'case2': soft(c['case2'], c['case'], c['edge'], 2, .06), 'edge': soft(c['edge'], c['case2'], mix(c['edge'], '#000000', .2), 3, .08), 'face': screen(None, c), 'btn': lit(soft(c['btn'], mix(c['btn'], '#ffffff', .3), mix(c['btn'], '#000000', .2), 4, .1), 1.2, .85, 8),
         'pad': lit(soft(c['pad'], mix(c['pad'], '#ffffff', .2), '#101014', 5, .1), 1.2, .9, 6), 'glove': lit(soft(c['glove'], '#ffffff', mix(c['glove'], '#000000', .12), 6, .1), 1.03, .9, 10), 'boot': lit(soft(c['boot'], mix(c['boot'], '#ffffff', .2), mix(c['boot'], '#000000', .2), 7, .1), 1.1, .88, 10), 'cart': soft(c['cart'], mix(c['cart'], '#ffffff', .15), mix(c['cart'], '#000000', .2), 8, .08), 'line': soft(c['pad'], c['pad'], c['pad'], 9)}
    lb = Image.new('RGBA', (64, 64), hexc(c['label']))
    for y in range(64):
        for x in range(64):
            if x < 4 or y < 4 or x > 59 or y > 59: put(lb, x, y, c['cart'])
            elif y > 40: put(lb, x, y, c['btn'] if (x // 8 + y // 8) % 2 else c['pad'])
    for j, row in enumerate(['..##..', '.####.', '##.##.', '######', '#.##.#']):
        for i, ch in enumerate(row):
            if ch == '#': [put(lb, 14 + i * 6 + a, 9 + j * 6 + b, c['pad']) for a in range(6) for b in range(6)]
    t['label'] = lb
    for i, k in enumerate(('a1', 'a2', 'a3', 'a4', 'a5')):
        col = c[k]; im = Image.new('RGBA', (16, 16), hexc(col))
        for z in range(16): put(im, z, 0, mix(col, '#ffffff', .5)); put(im, 0, z, mix(col, '#ffffff', .5)); put(im, z, 15, mix(col, '#000000', .4)); put(im, 15, z, mix(col, '#000000', .4))
        t[k] = im
    t['w'] = soft('#fbfaf4', '#ffffff', '#e8e4d8', 12, .1); t['k'] = soft('#1c1a22', '#2c2a34', '#0c0a10', 13, .1)
    for i, g in enumerate(c['g']): t[f'g{i}'] = soft(g, g, g, 20 + i)
    for f in FACES: t[f'face_{f}'] = screen(f, c)
    return t


BASE = texs(C)
for k, v in BASE.items(): R.tex(k, v)
for sfx, ch in list(LOOK.items()) + [('_sh', SHINY)]:
    for k, v in texs(dict(C, **ch)).items(): R.tex(k + sfx, v)
    R.skin(sfx, {k: k + sfx for k in BASE})

# ---- the case: a slab with a bezel, a cross pad, two buttons, two little slanted ones, a grille; seams down its sides
B('body', (-5, 4.4, -1.9), (5, 18.6, 2.2), 'case', shift=False); B('body', (-4.7, 4.0, -1.6), (4.7, 4.5, 1.9), 'case2'); B('body', (-4.7, 18.5, -1.6), (4.7, 19.0, 1.9), 'case2'); B('body', (-5.12, 4.6, -.15), (5.12, 18.4, .25), 'edge'); B('body', (3.2, 4.9, -1.96), (5.04, 5.6, 2.2), 'case2')
B('body', (-4.2, 10.9, -2.2), (4.2, 18.1, -1.8), 'edge'); B('body', (-4.0, 11.1, -2.32), (4.0, 17.9, -2.2), 'FACE', faces=('north',), uv={'north': [0, 0, 8, 6.8]})
B('body', (2.0, 7.7, -2.55), (3.0, 10.3, -1.8), 'pad'); B('body', (1.2, 8.5, -2.55), (3.8, 9.5, -1.8), 'pad'); B('body', (2.2, 8.7, -2.65), (2.8, 9.3, -2.5), 'edge')
for x, y in ((-3.6, 9.6), (-1.7, 8.7)): B('body', (x - .75, y - .75, -2.6), (x + .75, y + .75, -1.8), 'btn'); B('body', (x - .5, y - .5, -2.72), (x + .5, y + .5, -2.58), 'btn')
for x in (1.0, -.8): B('body', (x - .75, 6.0, -2.2), (x + .75, 6.5, -1.8), 'edge', rot=('z', 24, (x, 6.2, -2)))
for i in range(4): B('body', (-4.4 + i * .62, 4.9, -2.05), (-4.1 + i * .62, 6.7, -1.85), 'line', rot=('z', 24, (-4.2 + i * .62, 5.8, -2)))
B('body', (-1.5, 18.9, -.6), (1.5, 19.3, .6), 'pad'); B('body', (-5.35, 14.4, -.7), (-4.95, 16.2, .7), 'pad')
B('body', (-3.6, 5.6, 2.1), (3.6, 9.8, 2.5), 'case2')
# the cartridge, on its back
B('cart', (-3.7, 11.0, 2.0), (3.7, 19.6, 3.6), 'cart'); B('cart', (-3.0, 12.6, 3.5), (3.0, 18.4, 3.75), 'label', full=True); [B('cart', (-3.75, 18.6 - i * .5, 1.9), (3.75, 18.8 - i * .5, 3.7), 'edge') for i in range(2)]
for p, s in (('armr', 1), ('arml', -1)):
    x = 5.0 * s; a, b = sorted((x, x + 1.5 * s)); B(p, (a, 6.9, -.6), (b, 11.0, .6), 'line'); ball(R, p, (x + .75 * s, 5.8, 0), 1.6, 'glove', 3, ry=1.4); B(p, (x + .75 * s - 1.25, 6.7, -1.25), (x + .75 * s + 1.25, 7.4, 1.25), 'glove'); B(p, (x + .75 * s - (.4), 5.2, -2.0), (x + .75 * s + .4, 6.4, -1.2), 'glove')
for p, s in (('legr', 1), ('legl', -1)): x = 2.4 * s; B(p, (x - .7, 1.6, -.7), (x + .7, 4.8, .7), 'line'); B(p, (x - 1.6, 0, -2.6), (x + 1.6, 1.4, 1.5), 'boot'); B(p, (x - 1.4, 1.2, -1.9), (x + 1.4, 2.2, 1.3), 'boot')


def sprite(part, rows, cols, k, y0, depth=1.6, z=0.0):
    """a picture stood up in the air, a cube to a pixel (runs of one color are one box)"""
    w = len(rows[0]); h = len(rows)
    for j, row in enumerate(rows):
        i = 0
        while i < w:
            n = 1
            while i + n < w and row[i + n] == row[i]: n += 1
            if row[i] != '.': B(part, ((w / 2 - i - n) * k, y0 + (h - j - 1) * k, z - depth / 2), ((w / 2 - i) * k, y0 + (h - j) * k, z + depth / 2), cols[row[i]], light=8)
            i += n


sprite('icinv', ['..#.....#..', '...#...#...', '..#######..', '.##o###o##.', '###########', '#.#######.#', '#.#.....#.#', '...##.##...'], {'#': 'a4', 'o': 'k'}, 1.4, 2.5, 2.4)
sprite('icship', ['.....#.....', '....###....', '....#o#....', '...##o##...', '.#.#####.#.', '.#.##r##.#.', '#########' + '##', '##.##.##.##', '...r...r...'], {'#': 'w', 'o': 'a2', 'r': 'a1'}, 1.3, 3, 2.2)
sprite('icshr', ['...rrrr...', '.rrwwrrrr.', 'rrrwwrrwwr', 'rwwrrrrwwr', 'rwwrrwwrrr', '.rrrrwwrr.', '...kwwk...', '...wwww...', '....ww....'], {'r': 'a5', 'w': 'w', 'k': 'k'}, 1.4, .4, 5.0)
# falling blocks: three pieces, landing one on another
for (cells_, t) in (([(-2, 0), (-1, 0), (0, 0), (-1, 1)], 'a5'), ([(1, 0), (1, 1), (1, 2), (2, 0)], 'a2'), ([(-2, 1), (-2, 2), (-2, 3), (-1, 2)], 'a3'), ([(0, 4), (1, 4), (0, 5), (-1, 5)], 'a1')):
    for x, y in cells_: B('icblk', (x * 2.6 - 1.3, y * 2.6 + .1, -1.3), (x * 2.6 + 1.25, y * 2.6 + 2.65, 1.3), t, full=True, light=6)
# a paddle, a ball, and the other fellow's paddle
B('icpad', (5.6, 2, -.8), (7.2, 10, .8), 'w', light=10); B('icpad', (-7.2, 5, -.8), (-5.6, 13, .8), 'w', light=10); B('icpad', (-.8, 8.2, -.8), (.8, 9.8, .8), 'w', light=14); [B('icpad', (-.25, 1 + i * 3, -.25), (.25, 2.6 + i * 3, .25), 'g3', light=6) for i in range(5)]
# the round one: a mouth as wide as it is
for j in range(13):
    y = j - 6; h = math.sqrt(max(0, 6.6 ** 2 - y * y))
    for z0 in range(-6, 7, 2):
        w = math.sqrt(max(0, h * h - (z0 * .9) ** 2))
        if w < .8: continue
        # (its mouth's toward -z)
        if z0 < 0 and abs(y) < -z0 * .72 + .4: continue
        B('icmun', (-w, 7 + y - .5, z0 - 1), (w, 7 + y + .5, z0 + 1), 'a3', light=5)
for s in (-1, 1): B('icmun', (s * 3.2 - .8, 10.6, -4.2), (s * 3.2 + .8, 12.2, -2.6), 'k')
for i in range(4): B('icmun', (-.8, 6.2, -9.5 - i * 1.0 * 2), (.8, 7.8, -8.0 - i * 2.0), 'w', light=12)
for i in range(22): a = math.tau * i / 22; d = 7 + 4 * (i % 3) / 2; x, y, z = d * math.sin(a), 1 + (i * 5 % 11), d * math.cos(a); B('pix', (x - .7, y - .7, z - .7), (x + .7, y + .7, z + .7), ('a1', 'a2', 'a3', 'a4', 'a5', 'g3')[i % 6], light=12)
sprite('shot', ['.##.', '####', '#oo#', '####', '.##.'], {'#': 'g3', 'o': 'w'}, 1.2, 5, 2.0, -16.0); [B('shot', (-.5, 7.5, -12.4 + i * 2.2), (.5, 8.5, -11.4 + i * 2.2), 'g2', light=8) for i in range(3)]


def P(lift=0.0, **kw): return R.ground(kw, lift)
arms = dict(armr=limb(1, 6, 12), arml=limb(-1, 6, 12)); ME = ('body', 'cart', 'armr', 'arml', 'legr', 'legl')
ic = lambda n, lift=0.0, **k: dict(P(lift, _show=(n,), **k), _hide=ME)
Q = R.POSES
Q.update({'idle_a': P(**arms), 'idle_b': P(lift=.9, _face='happy', armr=limb(1, 0, 34), arml=limb(-1, 0, 34), body=T(0, 0, 3)), 'idle_c': P(body=T(0, 16, -4), armr=limb(1, 118, -10), arml=limb(-1, 6, 12), _face='wow')})
for i in range(4):
    a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35
    Q[f'walk_{i}'] = P(lift=.5 * (i % 2), body=T(3, a * 6, a * 3), legr=limb(1, 32 * a), legl=limb(-1, -32 * a), armr=limb(1, -30 * a, 14), arml=limb(-1, 30 * a, 14)); Q[f'run_{i}'] = P(lift=1.3 * (i % 2), _face='happy', body=T(15, a * 8, 0), legr=limb(1, 54 * a), legl=limb(-1, -54 * a), armr=limb(1, -60 * a, 20), arml=limb(-1, 60 * a, 20))
Q.update({'jump': P(lift=2.0, _face='happy', armr=limb(1, 160, 20), arml=limb(-1, 10, 30), legr=limb(1, 40), legl=limb(-1, -20)), 'sit_a': P(_face='happy', body=T(-6), legr=limb(1, 82, 8), legl=limb(-1, 82, 8), armr=limb(1, 24, 14), arml=limb(-1, 24, 14)), 'sit_a2': P(body=T(-6, 0, 5), legr=limb(1, 82, 8), legl=limb(-1, 62, 8), armr=limb(1, 24, 14), arml=limb(-1, 60, -20)),
          'sit_b': P(_face='sleepy', body=T(-10, 0, 8), legr=limb(1, 80, 14), legl=limb(-1, 80, 14), armr=limb(1, -4, 16), arml=limb(-1, -4, 16)), 'sit_b2': P(_face='load', body=T(-10, 0, 8), legr=limb(1, 80, 14), legl=limb(-1, 80, 14), armr=limb(1, -4, 16), arml=limb(-1, -4, 16)),
          'happy': P(lift=1.8, _face='happy', armr=limb(1, 160, 20), arml=limb(-1, 160, 20), legr=limb(1, 20), legl=limb(-1, 20)), 'alert': P(_face='fierce', body=T(8), armr=limb(1, 60, 10), arml=limb(-1, 60, 10), legr=limb(1, 20, 6), legl=limb(-1, -18, 6)), 'hurt': P(_face='hurt', body=T(-16, 0, 10), armr=limb(1, 30, 60), arml=limb(-1, 30, 60)), 'tired': P(_face='sleepy', body=T(-84), legr=limb(1, 10, 20), legl=limb(-1, 10, 20), armr=limb(1, 10, 60), arml=limb(-1, 10, 60)),
          'press': P(_face='fierce', armr=limb(1, 60, -40), arml=limb(-1, 60, -40), body=T(6)), 'spark': P(_face='wow', lift=1, _show=('pix',), armr=limb(1, 0, 90), arml=limb(-1, 0, 90)),
          'munch': ic('icmun'), 'munch2': dict(ic('icmun'), icmun=T(-18, 0, 0)), 'blocks_up': ic('icblk', 11), 'blocks': ic('icblk'), 'invade': ic('icinv', 4), 'invade2': dict(ic('icinv', 4), icinv=T(0, 0, 8)), 'ship': ic('icship', 5), 'ship2': dict(P(5, _show=('icship', 'shot')), _hide=ME), 'pong': ic('icpad', 1), 'pong2': dict(ic('icpad', 1), icpad=T(0, 180, 0)), 'shroom': ic('icshr'), 'shroom2': ic('icshr', 5)})
# (6.2, the owner: it "should launch the classic characters out of screen with cool effects and particles, not just morph into them": the blows keep their names and their timing, and it's itself all through them. What comes out is life/Pocket's, off shells_art)
for _k in ('munch', 'munch2', 'blocks', 'invade2', 'ship2', 'shroom2'): Q[_k] = dict(Q['press'])
for _k in ('blocks_up', 'invade', 'ship', 'shroom'): Q[_k] = P(_face='wow', lift=.6, armr=limb(1, 20, 60), arml=limb(-1, 20, 60), body=T(-9))
R.DRAFT = ['idle_a', 'idle_b', 'idle_c', 'walk_1', 'run_1', 'sit_a', 'sit_b2', 'hurt', 'press', 'spark', 'munch', 'blocks', 'invade', 'ship2', 'pong', 'shroom']
DOLL_GROUPS = {'body': 'head', 'cart': 'head', 'armr': 'body', 'arml': 'body'}
