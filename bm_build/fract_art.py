"""6.9b: FRACTURED LIGHT - what became of a Shadow Essence that the Gem of Chaos took apart: the first light there was, broken, with the dark still in it. The owner: "no humanoid appearance ... It's conceptual and mythological"; not like the Gem of Chaos; not round, and not noisy; and, with two pictures, a rose window and a pane with a hole through it: "Broken, iridescent glass shards with wings of beaming light... and some darkness mixed in (its imperfect, yet beautiful). An eye centerpiece is still fine."
So: a rose window at the moment that it broke. An eye, where the stone went through; eight long petals of glass burst out from round it, and slipped, so that the two halves don't meet; black lead between them; and at either side a wing, that's only light coming through what's left. Three of its pieces are black. Prefix fl_."""
import math
import random
from fol5_kit import Rig, hexc, mix, T, put, canvas, glow

PIVOT = {'body': (0, 18.0, 0), 'head': (0, 18.0, 0), 'lith': (0, 18.0, 0), 'umbra': (0, 18.0, 0), 'wingr': (5.0, 19.0, 1.6), 'wingl': (-5.0, 19.0, 1.6), 'tail': (0, 11.0, .8), 'lance': (0, 18.0, -3.0), 'rose': (0, 18.0, 5.0), 'burst': (0, 17.0, 0)}
PARENT = {'body': None, 'head': 'body', 'lith': 'body', 'umbra': 'body', 'wingr': 'body', 'wingl': 'body', 'tail': 'body', 'lance': 'body', 'rose': None, 'burst': None}
FACES = ('happy', 'blink', 'wide', 'hurt', 'soft', 'stern')
R = Rig('fl_', 0.95, PIVOT, PARENT, FACES, face_part='head', opt=('lance', 'rose', 'burst')); B = R.box
# ir: what each piece of glass goes through, from its root to its tip
C = dict(ir=(('#f4fbff', '#8ae0ff', '#4a9cf8', '#8a7af4'), ('#fff4ff', '#f4b4f8', '#b08af8', '#6ab8ff'), ('#fffbe8', '#ffc88a', '#f88ab0', '#a87af0'), ('#f0fff8', '#8af0e0', '#4ac0e8', '#5a78f0')), dk=('#4a3a78', '#1c1430', '#0a0614', '#2a4a8a'), lead='#1a1428', core='#ffffff', halo='#cfeeff', ink='#140c24', eye='#ffffff')
LOOK = {'_dawn': dict(ir=(('#fffaf0', '#ffe0a8', '#ffb07a', '#f87a8a'), ('#fff4f0', '#ffc8c0', '#f890a8', '#c87ad8'), ('#fffde8', '#ffe88a', '#ffc04a', '#f88a5a'), ('#fff0f8', '#f8b8e0', '#e08ad0', '#a88af0')), dk=('#7a3048', '#34101e', '#14060c', '#a84a5a'), lead='#2c1018', halo='#ffe8d0', ink='#2a0c18'),
        '_deep': dict(ir=(('#f0fffa', '#8af8d8', '#2ac8b8', '#2a7ac8'), ('#f0faff', '#8ad8f8', '#3a98e8', '#4a5ad8'), ('#f8fff0', '#c0f8a0', '#5ad898', '#2a9ab8'), ('#f4f4ff', '#b0b8ff', '#6a80f0', '#5a4ac8')), dk=('#1c5a6a', '#08202c', '#030c14', '#2a8a8a'), lead='#081c26', halo='#c8fff0', ink='#04161e')}
SHINY = dict(ir=(('#ffffff', '#fff4d0', '#ffdc7a', '#f8b83a'), ('#ffffff', '#fff8e8', '#ffe9b0', '#ffd05a'), ('#fffbe8', '#ffe48a', '#f8c03a', '#d8902a'), ('#ffffff', '#f8f0ff', '#f0d8ff', '#ffe08a')), dk=('#ffffff', '#f4f0fa', '#e0d8f0', '#ffe9b0'), lead='#8a6420', core='#fffbe0', halo='#ffe9a0', ink='#5a3a08', eye='#ffd84a')


def shard(p, seed, al=232, lead='#1a1428'):
    """one piece of glass, root at the bottom: it goes from one color to the next up its length, on the slant, as oil does on water; a bright edge, a thin dark one, and one long reflection"""
    r = random.Random(seed); sl = r.choice((-.35, .35, .2)); x0 = r.randrange(16, 40); im = canvas(64)[0]; q = 4
    for y in range(0, 64, q):
        for x in range(0, 64, q):
            t = min(.999, max(0, (63 - y) / 64 + (x - 32) / 64 * sl)) * 3; i = int(t); c = mix(p[i], p[i + 1], round((t - i) * 4) / 4); e = x - x0 - (y - 32) * sl * .6
            if 0 <= e < 7: c = mix(c, '#ffffff', .6)
            elif 7 <= e < 11: c = mix(c, '#ffffff', .25)
            if x < 4: c = mix(c, '#ffffff', .75)
            if x >= 60: c = mix(c, lead, .7)
            if y < 4: c = mix(c, '#ffffff', .5)
            for a in range(q):
                for b in range(q): im.putpixel((x + a, y + b), hexc(c)[:3] + (al,))
    return im


def face(kind, c):
    """not a face: the light where it broke, and what's in the light. A slit that opens and shuts, with a star for its middle"""
    im = canvas(64)[0]; W, H = {'': (11, 25), 'happy': (15, 17), 'blink': (22, 3), 'wide': (20, 29), 'hurt': (7, 29), 'soft': (17, 9), 'stern': (8, 26)}[kind]; rim = [p[i] for p in c['ir'] for i in (1, 2)]
    for y in range(0, 64, 2):
        for x in range(0, 64, 2):
            u, v = (x - 31), (y - 31); d = abs(u) / 31.5 + abs(v) / 31.5; e = (abs(u) / W) ** 1.15 + (abs(v) / H) ** 1.15
            if d > 1: continue
            col = mix(c['ir'][0][1], c['core'], min(1, max(0, 1.75 - 1.5 * d)))
            if e < 1.6: col = rim[int((math.atan2(v, u) + math.pi) / math.tau * 7.99)]
            if e < 1.12: col = c['ink']
            if kind != 'blink' and abs(u) * abs(v) < 9 and abs(u) < W * .62 and abs(v) < H * .5: col = c['eye']
            [put(im, x + i, y + j, col) for i in (0, 1) for j in (0, 1)]
    return im


def texs(c):
    t = {f'g{i}': shard(p, 3 + i, lead=c['lead']) for i, p in enumerate(c['ir'])}; t.update({f'w{i}': shard((p[0], p[0], p[1], p[2]), 9 + i, 205, c['lead']) for i, p in enumerate(c['ir'])}); t['dk'] = shard(c['dk'], 8, 246, c['lead'])
    t.update(lead=canvas(16, c['lead'])[0], core=glow([c['core'], c['core'], c['halo']], 32), face=face('', c))
    for f in FACES: t[f'face_{f}'] = face(f, c)
    return t


BASE = texs(C)
for k, v in BASE.items(): R.tex(k, v)
for sfx, ch in list(LOOK.items()) + [('_sh', SHINY)]:
    for k, v in texs(dict(C, **ch)).items(): R.tex(k + sfx, v)
    R.skin(sfx, {k: k + sfx for k in BASE})


def piece(part, A, E, w, tex, d=.55, light=11, cuts=((0, .30, .62), (.26, .74, 1.0), (.70, 1.0, .50))):
    """a shard: narrow where it starts, broad across the middle, and down to a point; one sheet of glass, for all it's three boxes"""
    at = lambda t: tuple(A[k] + (E[k] - A[k]) * t for k in range(3))
    for i, (t0, t1, k) in enumerate(cuts):
        e = R.seg(part, at(t0), at(t1), w * k, d - i * .04, tex, up=(0, 0, 1), light=light)
        for n, f in e['faces'].items(): f['uv'] = [8 - 8 * k, 16 - 16 * t1, 8 + 8 * k, 16 - 16 * t0]


ray = lambda a, r, z=0.0, c=(0.0, 18.0): (c[0] + r * math.sin(a), c[1] + r * math.cos(a), z)
# ---- the window: eight petals, two of them black; the right half of it has slipped up, and the left one down
for i, (g, L) in enumerate((('g0', 11.6), ('g1', 9.4), ('dk', 10.6), ('g3', 9.0), ('g2', 11.8), ('g0', 9.2), ('g1', 10.4), ('g3', 9.6))):
    a = math.radians(11 + i * 45); p = 'lith' if i < 4 else 'umbra'; dy = .9 if i < 4 else -.9; dx = .5 if i < 4 else -.5; c = (dx, 18 + dy); piece(p, ray(a, 4.0, (i % 3 - 1) * .35, c), ray(a, L, (i % 3 - 1) * .35, c), 4.6, g)
    b = a + math.radians(22.5); R.seg(p, ray(b, 4.2, .3, c), ray(b, L * (.92 if i % 2 else .74), .3, c), .55, .6, 'lead', up=(0, 0, 1), light=5)      # (the lead)
    if i % 2 == 0: piece(p, ray(b, 9.4, -.4, c), ray(b, 12.6, -.4, c), 1.9, ('g2', 'g3', 'g1', 'dk')[i // 2], .45)                                      # (a splinter of it, on its way out)
# ---- what looks out of the hole in it
B('head', (-3.9, 13.0, -1.05), (3.9, 23.0, -1.0), 'FACE', faces=('north',), full=True, light=15); B('head', (-3.9, 13.0, 1.0), (3.9, 23.0, 1.05), 'FACE', faces=('south',), full=True, light=15); B('head', (-1.4, 14.0, -.95), (1.4, 22.0, .95), 'core', light=15, full=True); B('head', (-2.7, 16.0, -.9), (2.7, 20.0, .9), 'core', light=15, full=True)
# ---- its wings: light, and the glass that it's coming through. Six to a side, longest at the top; the fifth on the left's snapped, and one of each side's black
for s, p in ((1, 'wingr'), (-1, 'wingl')):
    for i, (deg, L, w) in enumerate(((28, 19.5, 3.3), (47, 19.0, 3.5), (66, 16.5, 3.3), (86, 13.6, 3.0), (107, 11.0, 2.6), (130, 8.6, 2.2))):
        a = math.radians(deg) * s; z = 1.6 + i * .38; c = (s * 5.0, 19.0); dark = (i == 3) if s > 0 else (i == 1); broke = s < 0 and i == 3; t = 'dk' if dark else f'w{(i + (s < 0)) % 4}'
        if broke: piece(p, ray(a, 2.6, z, c), ray(a, L * .52, z, c), w, t, light=14, cuts=((0, .35, .62), (.3, 1.0, 1.0))); piece(p, ray(a + .10, L * .66, z, c), ray(a + .10, L * 1.02, z, c), w * .8, t, light=14, cuts=((0, .6, 1.0), (.5, 1.0, .5)))
        else: piece(p, ray(a, 2.6, z, c), ray(a, L, z, c), w, t, light=8 if dark else 14)
        if not dark: R.seg(p, ray(a - s * .03, 1.4, z - .32, c), ray(a - s * .03, L * (.5 if broke else .86), z - .32, c), .42, .3, 'core', up=(0, 0, 1), light=15)      # (the beam in it)
# ---- three long pieces under it, coming to a point
for x, L, w, t in ((0, 11.0, 2.6, 'g0'), (2.6, 7.0, 2.0, 'g1'), (-2.6, 7.8, 2.0, 'dk')): piece('tail', (x * .8, 10.4, .8), (x * 1.5, 10.4 - L, .8), w, t, light=11)
# ---- a lance: it all goes one way for a moment
R.seg('lance', (0, 18, -5.6), (0, 18, -25.0), 1.7, 1.7, 'core', light=15)
for i in range(6): a = math.tau * i / 6; piece('lance', ray(a, 3.2, -5.6), ray(a, 1.0, -22.0 + i * .5), 1.5, f'w{i % 4}', light=14)
# ---- the whole window, as it was before: it opens up behind it, as big as it is
for q, (n, r0, r1, w, ts) in enumerate(((8, 6.0, 12.6, 5.0, 'g'), (8, 9.6, 16.4, 3.6, 'w'), (16, 14.6, 21.6, 3.8, 'g'))):
    for i in range(n): a = math.tau * (i + (q == 1) * .5 + (q == 2) * .25) / n; piece('rose', ray(a, r0, 5 + q * .5), ray(a, r1, 5 + q * .5), w, 'dk' if (i, q) in ((3, 0), (11, 2)) else f'{ts}{(i + q) % 4}', light=14, cuts=((0, .4, .6), (.35, 1.0, 1.0)) if q < 2 else ((0, .3, .6), (.26, .74, 1.0), (.70, 1.0, .5)))
rr = random.Random(9)
for i in range(22): a, e, d = math.tau * i / 22 * 3, rr.uniform(-.9, 1.1), rr.uniform(7, 13); u = (math.cos(a) * math.cos(e), math.sin(e), math.sin(a) * math.cos(e)); L = rr.uniform(3.0, 6.0); piece('burst', tuple(v + u[k] * d for k, v in enumerate((0, 17, 0))), tuple(v + u[k] * (d + L) for k, v in enumerate((0, 17, 0))), rr.uniform(1.6, 2.8), ('g0', 'g1', 'dk', 'g2', 'g3')[i % 5], light=13)

UP = 3.0                                                              # (it hangs in the air, this far off the ground)


def P(lift=UP, wing=0.0, fold=0.0, slip=0.0, **kw):
    """wing: up (or down) with them. fold: back. slip: how far the two halves of it have turned from each other"""
    for s, p in ((1, 'wingr'), (-1, 'wingl')): kw.setdefault(p, T(0, -fold * s, wing * s))
    kw.setdefault('lith', T(0, 0, slip)); kw.setdefault('umbra', T(0, 0, slip)); return R.ground(kw, lift)


Q = R.POSES
Q.update({'idle_a': P(fold=14), 'idle_b': P(4.2, 9, 22, 4, _face='soft', tail=T(5)), 'idle_c': P(3.5, -5, 8, -4, _face='wide', body=T(4, 14, 0))})
for i in range(4): a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; Q[f'walk_{i}'] = P(3.2 + .8 * (i % 2), 12 * a, 26, 2 * a, body=T(9, 0, a * 2), tail=T(22)); Q[f'run_{i}'] = P(3.8 + 1.0 * (i % 2), 22 * a, 44, 4 * a, _face='stern', body=T(24, 0, a * 3), tail=T(40))
Q.update({'jump': P(6, -24, 10, _face='wide', tail=T(-8)), 'alert': P(3.6, 10, -14, 6, _face='stern', body=T(8)), 'sit_a': P(.4, -30, 46, tail=T(76), body=T(-2)), 'sit_a2': P(.4, -24, 40, tail=T(76), body=T(-2, 14, 0), _face='wide'), 'sit_b': P(.3, -40, 62, _face='soft', tail=T(80), body=T(6, 0, 5)), 'sit_b2': P(.3, -44, 66, _face='blink', tail=T(80), body=T(9, 0, 7)),
          'happy': P(5.6, 26, -6, 10, _face='happy', body=T(-6)), 'hurt': P(2.2, -34, 20, -16, _face='hurt', body=T(-14, 0, 14)), 'tired': P(.2, -50, 70, -10, _face='blink', tail=T(80), body=T(14, 0, 20)),
          'lance_up': P(4, 30, -20, -20, _face='blink', body=T(-10)), 'lance': P(4, -10, 60, 24, _face='wide', _show=('lance',), body=T(4)), 'break_up': P(4, -20, -60, -10, _face='blink'), 'break': dict(P(4.4, _face='wide', _show=('burst',)), _hide=('lith', 'umbra', 'tail')),
          'ray_up': P(4.6, 34, 0, 0, _face='soft', body=T(0, -30, 0)), 'ray': P(4, -26, -30, 14, _face='stern', body=T(8, 26, 0)), 'rose_up': P(4.6, -20, 60, -14, _face='blink', _show=('rose',), rose=T(0, 0, -24)), 'rose': P(7, 24, -10, 20, _face='wide', _show=('rose',), rose=T(0, 0, 18)),
          'mend_up': P(3.6, 10, -50, 0, _face='soft', body=T(10)), 'mend': P(5, 24, -10, 0, _face='happy', body=T(-4))})
R.DRAFT = ['idle_a', 'idle_b', 'idle_c', 'walk_1', 'run_1', 'sit_a', 'sit_b', 'hurt', 'lance', 'break', 'ray', 'rose', 'happy', 'tired']
DOLL_GROUPS = {'head': 'head', 'lith': 'head', 'umbra': 'head', 'body': 'head', 'wingr': 'body', 'wingl': 'body', 'tail': 'leg'}
