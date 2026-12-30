"""6.9b: GALAX-WEE - a baby galaxy. The Gem of Creativity drew it out of a bit of Vorn DNA, and the Lightbringer said it might stay. It's just that: a bright soft middle, with a face on it, two arms of stars going round, and three planets that it's very proud of (and throws). When it's really cross it falls in on itself, and it's a black hole for a bit. It's four hundred million years old, which is very small. Prefix gw_.
(The owner, of the first one, which had mitts and boots: "eyes are not minecraftian enough and its design is a bit noisy ... It should look more like a galaxy that can launch the celestial bodies or morph into a black hole for a charged attack. No arms or legs for the lil guy")"""
import math
import random
from PIL import Image
from fol5_kit import Rig, hexc, mix, T, cells, put

PIVOT = {'body': (0, 9.0, 0), 'disc': (0, 6.6, 0), 'm1': (0, 7.6, 0), 'm2': (0, 7.6, 0), 'm3': (0, 7.6, 0), 'hole': (0, 9.0, 0), 'pulsar': (0, 9.0, 0), 'comet': (0, 9.0, -14.0), 'planet': (0, 9.0, -14.0), 'nova': (0, 9.0, 0)}
PARENT = {'body': None, 'disc': 'body', 'm1': 'body', 'm2': 'body', 'm3': 'body', 'hole': None, 'pulsar': None, 'comet': None, 'planet': None, 'nova': None}
FACES = ('happy', 'blink', 'wow', 'hurt', 'sleepy', 'grin')
R = Rig('gw_', 1.0, PIVOT, PARENT, FACES, face_part='body', opt=('hole', 'pulsar', 'comet', 'planet', 'nova')); B = R.box
C = dict(mid=('#fffdf2', '#fff0d0', '#ffc4dc', '#e08af0'), arm=('#ff9ad4', '#d070f0', '#8a5cf4', '#4a62f0', '#38a8f0'), star='#ffffff', ink='#241a4a', cheek='#ff8a9a', hole=('#fff6d0', '#ffc84a', '#ff8a2a', '#d84a1a', '#8a2430'), p1=('#c87a3a', '#f0b060', '#ffe0a8'), p2=('#2a6ad8', '#4ab0f0', '#5ac87a'), p3=('#b03a3a', '#e86050', '#ff9a7a'), beam=('#ffffff', '#c8f0ff', '#7ac8ff'))
LOOK = {'_ember': dict(mid=('#fffbe0', '#ffe48a', '#ffb84a', '#ff7a3a'), arm=('#ffc04a', '#ff8a3a', '#f0503a', '#b82c48', '#6a1c4a'), ink='#4a1410', cheek='#ff6a3a'), '_aurora': dict(mid=('#f8fff0', '#d0ffd8', '#8af0c0', '#4ad0b8'), arm=('#a8f8b0', '#4ae0b0', '#2ab0c8', '#3a70d8', '#5a48b8'), ink='#0c3a40', cheek='#ff9ac0')}
SHINY = dict(mid=('#ffffff', '#fff8e0', '#ffe9a0', '#ffd45a'), arm=('#ffffff', '#f8ecff', '#ffe08a', '#ffc83a', '#e8a020'), star='#ff9ad0', ink='#5a3a08', cheek='#ffb0d0')


def flat(col, edge=.10):
    """a clean face of it: one color, a shade lighter along the top and darker along the bottom, as a block has"""
    im = Image.new('RGBA', (16, 16), hexc(col)); [im.putpixel((x, y), hexc(mix(col, '#ffffff', edge * 1.6) if y < 2 else mix(col, '#000000', edge) if y > 13 else col)) for x in range(16) for y in range(16)]; return im


def dust(col, hi, seed, spark=True):
    """a band of an arm: its own color, a paler cloud drifting over it, and a star or two"""
    r = random.Random(seed); im = flat(col, .12); n = lambda x, y, c: [im.putpixel(((x + i) % 16, (y + j) % 16), hexc(c)) for i in (0, 1) for j in (0, 1)]
    for k in range(3):
        x, y = r.randrange(0, 16, 2), r.randrange(2, 14, 2); [n(x + i * 2, y + (i // 2) * 2, mix(col, hi, .42)) for i in range(4)]
    if spark: x, y = r.randrange(2, 13), r.randrange(4, 12); im.putpixel((x, y), (255, 255, 255, 255)); im.putpixel((r.randrange(1, 15), r.randrange(3, 13)), hexc(mix(hi, '#ffffff', .5)))
    return im


def veil(col, seed):
    im = cells(lambda x, y, q: col, seed, 2, 16); im.putalpha(96); return im


def face(kind, c):
    """sixteen pixels across: dark eyes, tall ones, lighter toward the bottom as the sky is, with a light in each; pink cheeks; a mouth"""
    im = Image.new('RGBA', (16, 16)); m = c['mid']; n = lambda x, y, col: im.putpixel((x, y), hexc(col))
    for y in range(16):
        for x in range(16): d = math.hypot((x - 7.5) * .95, y - 8); n(x, y, m[0] if d < 5 else m[1] if d < 7.4 else mix(m[1], m[2], .55) if d < 9 else m[2])
    k = c['ink']; k2 = mix(k, c['arm'][2], .55); k3 = mix(c['arm'][2], c['arm'][4], .5); w = '#ffffff'
    for x0, s in ((2, 1), (11, -1)):
        if kind in ('blink', 'sleepy'): [n(x0 + i, 9 if kind == 'blink' or i != 1 else 10, k) for i in range(3)]
        elif kind == 'happy': [n(x0 + i, y, k) for i, y in ((0, 8), (1, 7), (2, 8), (0, 9), (2, 9))]
        elif kind == 'hurt': [n(x0 + (i if s > 0 else 2 - i), y, k) for i, y in ((0, 6), (1, 7), (2, 8), (1, 9), (0, 10))]
        else:
            top = 5 if kind == 'wow' else 6
            for y in range(top, 11): [n(x0 + i, y, k if y < 8 else k2 if y < 10 else k3) for i in range(3)]
            n(x0 + (0 if s > 0 else 0), top, w); n(x0, top + 1, w); n(x0 + 2, 9, w)
            if kind == 'grin': [n(x0 + i, 5, mix(k, m[1], .2)) for i in range(3)]; n(x0 + (0 if s > 0 else 2), 4, mix(k, m[1], .2))
    for x in (0, 1, 14, 15): n(x, 11, c['cheek']); n(x, 12, mix(c['cheek'], m[1], .4))
    if kind in ('happy', 'grin'): [n(x, 11, k) for x in (6, 7, 8, 9)]; [n(x, 12, c['cheek']) for x in (7, 8)]; n(6, 12, k); n(9, 12, k); n(7, 13, k); n(8, 13, k)
    elif kind in ('wow', 'hurt'): [n(x, y, k) for x in (7, 8) for y in (11, 12)]
    elif kind == 'sleepy': n(7, 12, k); n(8, 12, k)
    else: n(6, 11, k); n(9, 11, k); n(7, 12, k); n(8, 12, k)
    return im


def world(p, kind):
    def f(x, y, q):
        if kind == 'bands': return p[(1, 1, 0, 2, 1, 0, 1, 1)[y // 2 % 8]]
        if kind == 'seas': return p[2] if (x // 2, y // 2) in {(1, 1), (2, 1), (1, 2), (2, 2), (5, 4), (6, 4), (5, 5), (3, 6)} else p[1] if (x // 2 + y // 2) % 5 else p[0]
        return p[0] if (x // 2, y // 2) in {(2, 2), (5, 1), (4, 5)} else p[1]
    return cells(f, 1, 2, 16)


def texs(c):
    t = {f'c{i}': flat(h) for i, h in enumerate(c['mid'])}; t.update({f'a{i}': dust(h, c['arm'][max(0, i - 1)] if i else c['mid'][1], 20 + i) for i, h in enumerate(c['arm'])}); t.update({f'v{i}': veil(c['arm'][j], i) for i, j in enumerate((0, 1, 2, 3, 4))}); t.update({f'f{i}': flat(h) for i, h in enumerate(c['hole'])}); t.update({f'b{i}': flat(h, 0) for i, h in enumerate(c['beam'])})
    t.update(gold=flat('#ffd84a', .2), star=flat(c['star'], 0), void=flat('#05020c', 0), p1=world(c['p1'], 'bands'), p2=world(c['p2'], 'seas'), p3=world(c['p3'], 'pits'), face=face('', c))
    for f in FACES: t[f'face_{f}'] = face(f, c)
    return t


BASE = texs(C)
for k, v in BASE.items(): R.tex(k, v)
for sfx, ch in list(LOOK.items()) + [('_sh', SHINY)]:
    for k, v in texs(dict(C, **ch)).items(): R.tex(k + sfx, v)
    R.skin(sfx, {k: k + sfx for k in BASE})
F = dict(full=True)
# ---- the middle of it: as round as blocks go
for (x, y0, y1, z), t in (((3.4, 6.4, 11.6, 3.4), 'c1'), ((2.5, 5.2, 12.8, 2.5), 'c2'), ((4.2, 7.2, 10.6, 2.5), 'c2'), ((2.5, 7.2, 10.6, 4.2), 'c2')): B('body', (-x, y0, -z), (x, y1, z), t, light=13, **F)
B('body', (-3.4, 5.9, -4.35), (3.4, 11.9, -4.1), 'FACE', faces=('north',), light=14, **F); B('body', (-3.4, 5.9, -4.12), (3.4, 11.9, -3.3), 'c2', faces=('east', 'west', 'up', 'down'), light=13, **F)


def spiral(part, y, cols, n0=4.4, r1=17.4, turn=3.9, thick=1.3, light=12, wide=1.12):
    """two arms, laid out in blocks a unit and a half across, as somebody'd build it: a band of each color, and nothing in between"""
    S = 1.5; grid = {}
    for i in range(-16, 17):
        for j in range(-16, 17):
            x, z = i * S, j * S; r = math.hypot(x, z)
            if not n0 - 1.4 < r < r1: continue
            a = math.atan2(x, z); q = (r - n0) / (r1 - n0); d = min(abs((a - math.pi * m - turn * max(0, q) + math.pi) % math.tau - math.pi) for m in (0, 1)) * r; w = (3.7 - 2.3 * q) * wide
            if r < n0 + .9 or d < w: grid[i, j] = min(4, max(0, int(q * 5.2)))
    for j in range(-16, 17):
        i = -16
        while i <= 16:
            if (i, j) not in grid: i += 1; continue
            k = grid[i, j]; e = i
            while (e + 1, j) in grid and grid[e + 1, j] == k: e += 1
            h = thick * (1.25 - k * .13); B(part, (i * S - S / 2, y - h / 2, j * S - S / 2), (e * S + S / 2, y + h / 2, j * S + S / 2), f'{cols}{k}', light=light, **F); i = e + 1


spiral('disc', 6.6, 'a'); spiral('disc', 5.9, 'v', thick=.5, wide=1.75, light=9)             # (and a veil of it under that, that you can see through)
for r, a, s in ((9.0, 1.9, .5), (9.9, 2.1, .3), (13.6, 4.3, .55), (14.6, 4.55, .3), (14.9, 1.2, .45), (11.0, 5.2, .35), (12.4, 3.0, .3), (16.8, 2.6, .35), (17.0, 5.7, .35)): x, z = r * math.sin(a), r * math.cos(a); y = 7.2 + (r % 1.3); B('disc', (x - s, y, z - s), (x + s, y + 2 * s, z + s), ('star', 'c1', 'c2')[int(r * 10) % 3], light=15, rot=('y', 45, (x, y, z)), **F)
# (a bit of itself, wound up on top, and the first star it ever lit)
B('body', (-1.7, 12.7, -1.5), (1.5, 13.9, 1.7), 'c3', light=13, rot=('y', 22.5, (0, 13, 0)), **F); B('body', (-.9, 13.8, -.7), (1.3, 14.8, 1.3), 'a1', light=13, **F); B('body', (.3, 14.7, -.2), (1.7, 15.5, 1.0), 'a2', light=13, rot=('z', -22.5, (1, 15, .4)), **F)
for rz in (0, 45): B('body', (1.5, 15.4, -.1), (3.1, 17.0, .9), 'gold', rot=('z', rz, (2.3, 16.2, .4)), light=15, **F)


def globe(part, x, y, z, r, t, ring=False, light=9):
    for a, b, c in ((1, .66, .66), (.66, 1, .66), (.66, .66, 1), (.86, .86, .6), (.6, .86, .86), (.86, .6, .86)): B(part, (x - r * a, y - r * b, z - r * c), (x + r * a, y + r * b, z + r * c), t, light=light, **F)
    if ring: q = r * 1.75; w = r * .28; [B(part, (x + u0, y - r * .07, z + v0), (x + u1, y + r * .07, z + v1), 'c1', light=11, **F) for u0, u1, v0, v1 in ((-q, q, -q, -q + 2 * w), (-q, q, q - 2 * w, q), (-q, -q + 2 * w, -q + 2 * w, q - 2 * w), (q - 2 * w, q, -q + 2 * w, q - 2 * w))]


# ---- three planets, each on a turn of its own: the one with a ring (it's the favorite), the wet one, the little red one
globe('m1', 12.4, 9.8, -2.0, 1.9, 'p1', True); globe('m2', -11.0, 10.4, 4.4, 1.6, 'p2'); globe('m3', 2.4, 10.0, 12.4, 1.2, 'p3')
# ---- the black hole that it is when it's cross: nothing, in the middle, and everything going round it on fire
# (The owner: "make the black hole a bit more imposing": twice the size, a solid sheet of fire round it, the light from behind it bent up over the top, and two jets)
globe('hole', 0, 9, 0, 7.4, 'void', light=0); spiral('hole', 9.0, 'f', n0=9.4, r1=22.6, turn=4.4, thick=1.0, light=15, wide=2.3)
for r, w, d, t, n in ((8.3, 1.0, 1.8, 'f0', 16), (9.6, 1.5, 1.2, 'f1', 16), (11.1, 1.3, .8, 'f2', 18)):
    for i in range(n):
        a, b = math.tau * i / n, math.tau * (i + 1) / n
        if r > 11 and math.cos((a + b) / 2) < -.2: continue
        R.seg('hole', (r * math.sin(a), 9 + r * math.cos(a), 0), (r * math.sin(b), 9 + r * math.cos(b), 0), d, w, t, up=(math.sin((a + b) / 2), math.cos((a + b) / 2), 0), ext=.2, light=15)
for sg in (1, -1): [B('hole', (-w, min(9 + sg * a, 9 + sg * b), -w), (w, max(9 + sg * a, 9 + sg * b), w), t, light=15, **F) for w, a, b, t in ((1.5, 7.0, 12.0, 'b0'), (1.0, 12.0, 18.0, 'b1'), (.55, 18.0, 23.5, 'b2'))]
for r, a, y, z in ((14, .7, 3.4, 1.2), (17, 2.4, -2.6, 1.0), (19, 4.0, 2.0, .8), (13, 5.2, -3.2, .9), (20, 5.8, 3.0, .7)): x, q = r * math.sin(a), r * math.cos(a); B('hole', (x - z, 9 + y - z, q - z), (x + z, 9 + y + z, q + z), ('p1', 'p2', 'p3', 'a2', 'a4')[int(r) % 5], light=9, rot=('z', 45, (x, 9 + y, q)), **F)      # (and what it's already got hold of)
# ---- a pulsar: a small hard star, and two beams going round
globe('pulsar', 0, 9, 0, 3.0, 'b0', light=15)
for sg in (1, -1): [B('pulsar', (-w, min(9 + sg * a, 9 + sg * b), -w), (w, max(9 + sg * a, 9 + sg * b), w), t, light=15, **F) for w, a, b, t in ((.8, 2.6, 9.0, 'b0'), (1.3, 9.0, 15.0, 'b1'), (1.9, 15.0, 21.0, 'b2'))]
# ---- a shooting star
globe('comet', 0, 9, -15.0, 2.2, 'star', light=15); [B('comet', (x - w, y - w, -13.0), (x + w, y + w, -13.0 + L), t, light=14, **F) for x, y, w, L, t in ((0, 9, .9, 11, 'c0'), (1.4, 9.8, .5, 7, 'a0'), (-1.4, 9.8, .5, 8, 'a1'), (0, 7.4, .5, 6, 'a2'))]
# ---- and the favorite, full size
globe('planet', 0, 9, -14, 4.4, 'p1', True)
rr = random.Random(6)
for i in range(18): a, e, d = math.tau * i / 18 * 5, rr.uniform(-.7, 1.0), rr.uniform(8, 14); x, y, z = d * math.cos(a) * math.cos(e), 9 + d * math.sin(e), d * math.sin(a) * math.cos(e); s = (.5, .8, 1.1)[i % 3]; B('nova', (x - s, y - s, z - s), (x + s, y + s, z + s), ('star', 'c1', 'a1', 'a2', 'a3')[i % 5], light=15, **F)

UP = 4.0                                                              # (it's never touched the ground on purpose)


def P(lift=UP, turn=0.0, tilt=11.0, **kw):
    """turn: how far round it is (the Companion turns it, all the time: life/Breath; this is for when nobody's there to). Each planet keeps its own time"""
    kw.setdefault('disc', qmul(T(tilt, 0, 5), T(0, turn, 0))); [kw.setdefault(m, T(0, turn * v, 0)) for m, v in (('m1', .55), ('m2', .8), ('m3', 1.2))]
    q = R.ground(kw, 0.0); q['_off'] = (0.0, round(lift - 4.6, 3), 0.0); return q


def qmul(a, b):
    from rigkit import qmul as m
    return m(a, b)


Q = R.POSES; ME = ('body', 'disc', 'm1', 'm2', 'm3')
Q.update({'idle_a': P(), 'idle_b': P(5.4, 50, 14, _face='happy', body=T(0, 0, 5)), 'idle_c': P(4.6, 100, 8, _face='wow', body=T(-10, 16, 0))})
for i in range(4): a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; Q[f'walk_{i}'] = P(4.2 + .8 * (i % 2), 45 * i, 13, body=T(7, 0, a * 4)); Q[f'run_{i}'] = P(4.6 + 1.2 * (i % 2), 90 * i, 18, _face='grin', body=T(16, 0, a * 6))
Q.update({'jump': P(7.5, 60, 4, _face='happy'), 'sit_a': P(1.6, 0, 3, _face='happy'), 'sit_a2': P(1.6, 40, 3, _face='wow', body=T(-9, 12, 0)), 'sit_b': P(1.2, 20, 2, _face='sleepy', body=T(4, 0, 6)), 'sit_b2': P(1.0, 40, 2, _face='sleepy', body=T(7, 0, 9)),
          'happy': P(7.0, 120, 14, _face='happy', body=T(-6, 0, 0)), 'alert': P(4.6, 40, 20, _face='grin', body=T(8)), 'hurt': P(3.4, -40, 26, _face='hurt', body=T(-14, 0, 14)), 'tired': P(.6, 0, 0, _face='sleepy', body=T(0, 0, 16)),
          'pulsar_up': P(5, 90, 0, _face='blink'), 'pulsar': dict(P(6, 0, _show=('pulsar',), pulsar=T(20, 0, 34)), _hide=ME), 'pulsar2': dict(P(6, 90, _show=('pulsar',), pulsar=T(-20, 160, -34)), _hide=ME),
          'hole_up': P(5, 170, 2, _face='wow'), 'hole': dict(P(10, 0, _show=('hole',), hole=T(20, 0, 8)), _hide=ME), 'hole2': dict(P(10, 0, _show=('hole',), hole=T(20, 170, 8)), _hide=ME), 'star_up': P(5.5, 60, 14, _face='grin', body=T(-16)), 'star': P(4.5, 120, 14, _face='happy', _show=('comet',), body=T(14)),
          'planet_up': P(5, 70, 20, _face='grin', body=T(-10, -30, 0), m1=T(0, -40, 0)), 'planet': dict(P(5, 160, 14, _face='wow', _show=('planet',), body=T(12, 14, 0)), _hide=('m1',)), 'nova_up': P(3.6, 0, 0, _face='blink', body=T(8)), 'nova': P(7, 180, 14, _face='happy', _show=('nova',))})
R.DRAFT = ['idle_a', 'idle_b', 'idle_c', 'walk_1', 'run_1', 'sit_a', 'sit_b', 'hurt', 'pulsar', 'hole', 'star', 'planet', 'nova', 'tired']
DOLL_GROUPS = {'body': 'head', 'disc': 'head', 'm1': 'head', 'm2': 'head', 'm3': 'head'}
