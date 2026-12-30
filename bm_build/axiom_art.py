"""5.6: AXIOM - the Autumn Kingdom's old guardian: a psychic machine on four great legs, with the Steel shard of the Ethereal Gem set where its heart is. The owner: "a steel elemental follower that is robotic/psychic guard robot from the Autumn Kingdom ... 4 large legs, a menacing face, some x motifs. Blue and
silver with a white and gold shiny"; "Its eyes change colors to match the attack it's about to use or to convey its mood". Our own machine: a low six-sided turret of a body, plated; a visor cut in the shape of an X with an eye at each of its four ends; legs like buttresses, a knee-guard on each and a
three-clawed foot; a crest of the kingdom's maple leaf worn half away. Prefix qm_. A quadruped, feet at y=0, facing -z.
Eyes: a face for each mood, and one for each ore (iron copper gold redstone lapis emerald diamond amethyst quartz coal): life/Axiom puts them on."""
import math
from PIL import Image
from fol5_kit import Rig, hexc, mix, T, cells, soft, lit, metal, glow, put, slab, stack

PIVOT = {'body': (0, 15.0, 0), 'head': (0, 15.5, -8.0), 'core': (0, 20.4, 1.0), 'legfr': (7.4, 16.0, -6.0), 'legfl': (-7.4, 16.0, -6.0), 'legbr': (7.4, 16.0, 6.6), 'legbl': (-7.4, 16.0, 6.6),
         'shinfr': (13.2, 15.4, -10.4), 'shinfl': (-13.2, 15.4, -10.4), 'shinbr': (13.2, 15.4, 11.0), 'shinbl': (-13.2, 15.4, 11.0), 'beam': (0, 15.0, -12.0), 'pulse': (0, 0, 0), 'orbs': (0, 18.0, 0),
         'gunr': (7.6, 23.4, 1.0), 'gunl': (-7.6, 23.4, 1.0), 'barr': (9.6, 25.6, -4.0), 'barl': (-9.6, 25.6, -4.0), 'flar': (9.6, 25.6, -17.4), 'flal': (-9.6, 25.6, -17.4)}      # (the owner: "Axiom's charged attack should use rapid-fire fantasy guns. It should be awesome")
PARENT = {'body': None, 'head': 'body', 'core': 'body', 'legfr': 'body', 'legfl': 'body', 'legbr': 'body', 'legbl': 'body', 'shinfr': 'legfr', 'shinfl': 'legfl', 'shinbr': 'legbr', 'shinbl': 'legbl', 'beam': 'head', 'pulse': None, 'orbs': 'body', 'gunr': 'body', 'gunl': 'body', 'barr': 'gunr', 'barl': 'gunl', 'flar': 'gunr', 'flal': 'gunl'}
ORES = {'iron': ('#e8eef4', '#aab4c0'), 'copper': ('#ff9a5a', '#c8602a'), 'gold': ('#ffe05a', '#d89a1a'), 'redstone': ('#ff4a3a', '#a81414'), 'lapis': ('#5a8aff', '#1c3ac0'), 'emerald': ('#5aff8a', '#12a04a'), 'diamond': ('#9afff4', '#2ac4c8'), 'amethyst': ('#d09aff', '#7a3ad0'), 'quartz': ('#fff4ea', '#e0c8b8'), 'coal': ('#ff8a2a', '#5a2a10')}
FACES = ('happy', 'surprised', 'hurt', 'sleepy', 'blink', 'serious') + tuple(ORES)
R = Rig('qm_', 0.78, PIVOT, PARENT, FACES, face_part='head', opt=('beam', 'pulse', 'orbs', 'gunr', 'gunl', 'barr', 'barl', 'flar', 'flal')); B = R.box
C = dict(steel=('#5a6a80', '#8b9bb2', '#bcc9da', '#eef4fb'), blue=('#143a78', '#2260b4', '#4a92e0', '#a4d4ff'), dark='#1c2434', trim='#dfe8f2', eye=('#ff5a4a', '#8a1010'), core=('#e8fbff', '#8ad4f8', '#3a7ac8'))
LOOK = {'_cu': dict(blue=('#7a3014', '#c06434', '#e8945c', '#ffd0a4'), steel=('#5a4034', '#96705c', '#c8a48c', '#f4e0d0'), core=('#fff0dc', '#ffb070', '#c8602a')), '_em': dict(blue=('#0c5a30', '#1c9a54', '#54d88a', '#c0ffd8'), steel=('#46584e', '#7c9486', '#b2c8ba', '#ecf8f0'), core=('#e8ffe8', '#7affa8', '#14a050')),
        '_am': dict(blue=('#48207c', '#7a42c4', '#ac7aec', '#e4ccff'), steel=('#504a64', '#8a82a4', '#bcb4d4', '#f2ecff'), core=('#fbf0ff', '#d0a0ff', '#8a4ad8'))}
SHINY = dict(steel=('#b8b4c0', '#dedce6', '#f6f5fa', '#ffffff'), blue=('#a8781a', '#dca830', '#f8d465', '#fff4bc'), dark='#4a3a20', trim='#ffe9a0', eye=('#ffd23a', '#a86a00'), core=('#ffffff', '#fff2b0', '#e8b030'))


def plate(p, seed, x=False):
    im = metal(p, seed); d, l = mix(p[0], '#000000', .3), p[3]
    for i in range(64):
        put(im, i, 0, l); put(im, i, 1, l); put(im, 0, i, l); put(im, i, 62, d); put(im, i, 63, d); put(im, 63, i, d)
    for X, Y in ((5, 5), (57, 5), (5, 57), (57, 57)): [put(im, X + a, Y + b, l if a + b < 1 else d) for a in (0, 1) for b in (0, 1)]
    return im


def visor(kind, c):
    """the X, cut deep into the plate; an eye at the end of each arm. 12 x 9.6 units"""
    im = metal(c['steel'], 31).copy(); W, H = 48, 38; hi, lo = {'happy': ('#8affc8', '#1a9a6a'), 'surprised': ('#fff6a0', '#c89a20'), 'hurt': ('#ff4a6a', '#6a0a1a'), 'sleepy': ('#5a7ac0', '#223a70'), 'blink': ('#3a4458', '#2a3244'), 'serious': ('#ff3a2a', '#8a0a0a')}.get(kind) or ORES.get(kind) or c['eye']
    for y in range(H):
        for x in range(W):
            u, v = (x - 23.5) / 24, (y - 18.5) / 19; a = min(abs(u - v), abs(u + v)); w = .27 + .12 * abs(u)
            if a < w: put(im, x, y, c['dark'] if a < w - .06 else mix(c['dark'], '#000000', .4))
            elif a < w + .07: put(im, x, y, c['steel'][3] if v < 0 else c['steel'][0])
            if a < .035 and abs(u) < .8: put(im, x, y, mix(c['dark'], hi, .5))
    sq = {'happy': (6, 3), 'sleepy': (7, 2), 'blink': (7, 1), 'surprised': (6, 6), 'serious': (8, 3)}.get(kind, (8, 5))
    for i, (cx, cy) in enumerate(((9, 7), (38, 7), (12, 30), (35, 30))):
        up = i < 2; rw, rh = (sq if up else (max(3, sq[0] - 3), max(1, sq[1] - 1))); sl = (1 if cx < 24 else -1) * (.45 if kind in (None, 'serious') or kind in ORES else -.25 if kind in ('hurt', 'sleepy') else 0)
        for dx in range(-rw, rw + 1):
            for dy in range(-rh, rh + 1):
                yy = cy + dy + round(dx * sl)
                if (dx / (rw + .5)) ** 2 + (dy / (rh + .5)) ** 2 <= 1: put(im, cx + dx, yy, '#ffffff' if abs(dx) < rw * .3 and abs(dy) < max(1, rh * .4) else hi if (dx / rw) ** 2 + (dy / max(1, rh)) ** 2 < .7 else lo)
    return im


def texs(c):
    leaf = plate(c['blue'], 7); pts = ['....#....', '..#.#.#..', '.#######.', '#########', '.#######.', '..#####..', '...###...', '....#....']
    for j, row in enumerate(pts):
        for i, ch in enumerate(row):
            if ch == '#' and (i * 7 + j * 3) % 11: [put(leaf, 14 + i * 4 + a, 14 + j * 4 + b, c['trim']) for a in range(4) for b in range(4)]
    X = plate(c['steel'], 8)
    for y in range(64):
        for x in range(64):
            a = min(abs(x - y), abs(63 - x - y))
            if a < 7: put(X, x, y, c['blue'][1] if a < 5 else c['blue'][0])
            elif a < 9: put(X, x, y, c['steel'][3])
    t = {'st': plate(c['steel'], 1), 'st2': metal(c['steel'], 2), 'bl': plate(c['blue'], 3), 'bl2': metal(c['blue'], 4), 'dk': soft(c['dark'], mix(c['dark'], '#ffffff', .12), mix(c['dark'], '#000000', .3), 5, .1), 'tr': lit(soft(c['trim'], '#ffffff', mix(c['trim'], '#000000', .15), 6, .1), 1.05, .9, 8), 'leaf': leaf, 'x': X, 'core': glow(c['core'], 32), 'glow': soft(c['core'][1], c['core'][0], c['core'][2], 9, .3), 'face': visor(None, c)}
    for f in FACES: t[f'face_{f}'] = visor(f, c)
    return t


BASE = texs(C)
for k, v in BASE.items(): R.tex(k, v)
for sfx, ch in list(LOOK.items()) + [('_sh', SHINY)]:
    for k, v in texs(dict(C, **ch)).items(): R.tex(k + sfx, v)
    R.skin(sfx, {k: k + sfx for k in BASE})
F6 = {f: [0, 0, 16, 16] for f in ('north', 'south', 'east', 'west', 'up', 'down')}
# ---- the turret: a keel, a belt of plates, a sloped roof; slits in the sides; the leaf on its back, worn
slab(R, 'body', 10.6, 12.4, 6.0, 'dk', hd=7.0); slab(R, 'body', 12.2, 17.4, 8.2, 'bl', hd=9.0, k=.66); slab(R, 'body', 17.2, 18.4, 8.6, 'st2', hd=9.4, k=.66); slab(R, 'body', 18.2, 21.2, 7.0, 'bl', hd=7.8, k=.66); slab(R, 'body', 21.0, 22.2, 5.4, 'st', hd=6.2, k=.7); B('body', (-3.4, 22.1, .4), (3.4, 22.5, 6.6), 'leaf', faces=('up', 'north', 'south', 'east', 'west'), uv=F6)
for s in (-1, 1):
    for z in (-3.2, 0, 3.2): a, b = sorted((s * 8.15, s * 8.5)); B('body', (a, 13.2, z - .9), (b, 16.4, z + .9), 'dk'); a, b = sorted((s * 8.3, s * 8.55)); B('body', (a, 14.4, z - .6), (b, 15.2, z + .6), 'glow', light=10)
    a, b = sorted((s * 5.0, s * 6.6)); B('body', (a, 21.4, -5.4), (b, 25.6, 5.8), 'st', rot=('z', -16 * s, (s * 5.8, 21.4, 0))); B('body', (a + .1, 25.2, -5.0), (b - .1, 26.2, 1.2), 'tr', rot=('z', -16 * s, (s * 5.8, 21.4, 0)))             # (two low fins)
B('body', (-3.0, 13.4, 8.8), (3.0, 20.0, 9.8), 'x', uv=F6)
# ---- the shard: steel, and lit; it hangs in a cradle of its own, in an X of struts
for a in (45, -45): B('body', (-5.0, 22.0, .6), (5.0, 22.8, 1.4), 'tr', rot=('y', a, (0, 22.4, 1.0)))
B('core', (-1.5, 22.6, -.5), (1.5, 26.4, 2.5), 'core', rot=('y', 45, (0, 24, 1)), light=13, full=True); B('core', (-1.05, 26.2, -.05), (1.05, 28.6, 2.05), 'core', rot=('y', 45, (0, 24, 1)), light=14, full=True); B('core', (-.55, 28.4, .45), (.55, 30.0, 1.55), 'glow', rot=('y', 45, (0, 24, 1)), light=15); B('core', (-1.05, 21.2, -.05), (1.05, 22.8, 2.05), 'glow', rot=('y', 45, (0, 24, 1)), light=12)
# ---- the face: a wedge of plate, the X across it; a brow over it, a jaw under
B('head', (-6.0, 11.0, -12.4), (6.0, 20.6, -7.0), 'st', shift=False); B('head', (-6.0, 11.0, -12.5), (6.0, 20.6, -12.4), 'FACE', faces=('north',), uv={'north': [0, 0, 12, 9.6]}, light=6)
B('head', (-6.8, 19.6, -13.4), (6.8, 21.4, -7.4), 'bl', rot=('x', -8, (0, 20, -9))); B('head', (-2.2, 20.4, -13.9), (2.2, 22.6, -9), 'tr'); B('head', (-5.0, 9.6, -13.0), (5.0, 11.4, -7.6), 'bl2')
for s in (-1, 1): a, b = sorted((s * 5.8, s * 7.2)); B('head', (a, 11.8, -12.9), (b, 20.0, -7.6), 'bl'); a, b = sorted((s * 2.4, s * 3.6)); B('head', (a, 8.2, -13.1), (b, 10.6, -11.6), 'tr')
# ---- the legs: up and out from the turret, then straight down: a strut, a knee-guard with an X on it, a shin like a pier, three claws
for p, q, sx, sz in (('legfr', 'shinfr', 1, -1), ('legfl', 'shinfl', -1, -1), ('legbr', 'shinbr', 1, 1), ('legbl', 'shinbl', -1, 1)):
    x0, y0, z0 = PIVOT[p]; x1, y1, z1 = PIVOT[q]
    R.seg(p, (x0, y0, z0), (x1, y1 + 2.6, z1), 4.2, 4.6, 'st2', ext=.4); R.seg(p, (x0, y0 + 1.6, z0), (x1, y1 + 4.4, z1), 3.0, 1.4, 'bl2'); B(p, (x0 - 2.4, y0 - 2.4, z0 - 2.4), (x0 + 2.4, y0 + 2.4, z0 + 2.4), 'dk')
    B(q, (x1 - 3.1, y1 - .6, z1 - 3.1), (x1 + 3.1, y1 + 5.8, z1 + 3.1), 'bl', shift=False); B(q, (x1 - 2.2, y1 + 5.6, z1 - 2.2), (x1 + 2.2, y1 + 6.9, z1 + 2.2), 'tr'); a, b = sorted((x1 + sx * 3.0, x1 + sx * 3.7)); B(q, (a, y1, z1 - 2.5), (b, y1 + 5.2, z1 + 2.5), 'x', uv=F6); a, b = sorted((z1 + sz * 3.0, z1 + sz * 3.7)); B(q, (x1 - 2.5, y1, a), (x1 + 2.5, y1 + 5.2, b), 'x', uv=F6)
    B(q, (x1 - 1.8, 7.6, z1 - 1.8), (x1 + 1.8, y1, z1 + 1.8), 'dk'); B(q, (x1 - 3.0, 1.8, z1 - 3.0), (x1 + 3.0, 9.0, z1 + 3.0), 'st', shift=False); B(q, (x1 - 3.4, 7.6, z1 - 3.4), (x1 + 3.4, 9.0, z1 + 3.4), 'bl2'); B(q, (x1 - 3.4, 1.4, z1 - 3.4), (x1 + 3.4, 2.8, z1 + 3.4), 'bl2')
    for i in (-1, 0, 1): B(q, (x1 + i * 2.3 - .95, 0, z1 - 5.6), (x1 + i * 2.3 + .95, 1.7, z1 + (3.2 if i else 3.6)), 'tr', rot=('y', -i * 14, (x1, 0, z1)))
# ---- what it does: a beam from the X, a ring in the ground, plates in the air
B('beam', (-1.0, 14.0, -32 + 8), (1.0, 16.0, -12.6), 'glow', light=15); [B('beam', (-2.2 + i * .2, 12.8 + i * .2, -16.0 - i * 3), (2.2 - i * .2, 17.2 - i * .2, -15.4 - i * 3), 'core', light=14, full=True) for i in range(3)]
for i in range(16): a = math.tau * i / 16; x, z = 14 * math.sin(a), 14 * math.cos(a); B('pulse', (x - 2.4, 0, z - .5), (x + 2.4, 1.0 + 2.2 * (i % 2), z + .5), 'glow', rot=('y', math.degrees(a), (x, 0, z)) if abs(math.degrees(a)) < 180 else ('y', math.degrees(a) - 360, (x, 0, z)), light=13)
for i in range(6): a = math.tau * i / 6; x, z = 12.5 * math.sin(a), 12.5 * math.cos(a); d = math.degrees(a); B('orbs', (x - 2.6, 20, z - .35), (x + 2.6, 25.2, z + .35), 'x', rot=('y', d if d < 180 else d - 360, (x, 22, z)), uv=F6, light=6)


# ---- the guns: a shard-driven rotary cannon to each shoulder. A bracket up off the fin, a housing with an X on its side, a shard for a magazine under lit ribs, six barrels in gold bands that spin, and a flash
for s, g, b, f in ((1, 'gunr', 'barr', 'flar'), (-1, 'gunl', 'barl', 'flal')):
    cx, cy = 9.6 * s, 25.6; bx = lambda p, x0, y0, z0, x1, y1, z1, t, **k: B(p, (min(cx + x0 * s, cx + x1 * s), y0, z0), (max(cx + x0 * s, cx + x1 * s), y1, z1), t, **k)
    bx(g, -2.8, 21.6, -.8, -.6, 25.4, 2.8, 'dk'); bx(g, -2.4, 22.4, -1.4, 1.6, 23.8, 3.4, 'tr'); bx(g, -2.6, cy - 2.6, -3.6, 2.6, cy + 2.6, 5.6, 'bl', shift=False); bx(g, -2.9, cy - 2.9, -4.2, 2.9, cy + 2.9, -2.6, 'st'); bx(g, -2.9, cy - 2.2, 4.4, 2.9, cy + 2.2, 6.6, 'bl2')
    bx(g, 2.55, cy - 2.2, -1.9, 2.95, cy + 2.2, 3.3, 'x', uv=F6); bx(g, -1.9, cy + 2.5, -2.4, 1.9, cy + 3.3, 4.6, 'st2'); [bx(g, -2.2, cy + 2.6, z, 2.2, cy + 5.0, z + .7, 'tr') for z in (-1.8, .8, 3.4)]; B(g, (cx - 1.0, cy + 3.0, -1.4), (cx + 1.0, cy + 4.6, 3.6), 'core', light=15, full=True)
    bx(g, -.5, cy + 4.8, -3.6, .5, cy + 6.6, -2.8, 'tr'); bx(g, -1.5, cy - 1.5, 6.4, 1.5, cy + 1.5, 7.6, 'core', light=12, full=True); [B(g, (cx - .35, cy - 5.6 - i * 1.7, .3 + i * .5), (cx + .35, cy - 2.4 - i * 1.7, 1.5 + i * .5), 'tr' if i % 2 else 'st') for i in range(2)]
    B(b, (cx - .7, cy - .7, -16.4), (cx + .7, cy + .7, -3.4), 'glow', light=13)
    for i in range(6):
        a = math.tau * i / 6; x, y = cx + 1.75 * math.sin(a), cy + 1.75 * math.cos(a); B(b, (x - .62, y - .62, -16.8), (x + .62, y + .62, -3.6), 'st2' if i % 2 else 'st'); B(b, (x - .4, y - .4, -17.1), (x + .4, y + .4, -16.7), 'dk')
    for z, t in ((-7.4, 'tr'), (-12.4, 'tr'), (-15.6, 'bl')): B(b, (cx - 2.55, cy - 2.55, z), (cx + 2.55, cy + 2.55, z + .9), t, rot=('z', 45, (cx, cy, z))); B(b, (cx - 2.5, cy - 2.5, z + .1), (cx + 2.5, cy + 2.5, z + .8), t)
    for q, (w, l) in enumerate(((4.4, .3), (3.2, .3))):
        for r in (0, 45): B(f, (cx - w, cy - .6 + q * .1, -18.4 - q * 1.6), (cx + w, cy + .6 - q * .1, -18.0 - q * 1.6), 'glow', rot=('z', r, (cx, cy, -18)), light=15, full=True); B(f, (cx - .6 + q * .1, cy - w, -18.45 - q * 1.6), (cx + .6 - q * .1, cy + w, -18.05 - q * 1.6), 'glow', rot=('z', r, (cx, cy, -18)), light=15, full=True)
    B(f, (cx - 1.3, cy - 1.3, -23.5), (cx + 1.3, cy + 1.3, -17.2), 'core', light=15, full=True); B(f, (cx - .6, cy - .6, -27.5), (cx + .6, cy + .6, -23.0), 'glow', light=15, full=True)


def P(lift=0.0, **kw): return R.ground(kw, lift)
def legs(a=0, b=0, c=0, d=0, up=(0, 0, 0, 0), out=0):
    """each leg: how far it's swung, and lifted. fr fl br bl"""
    o = {}
    for p, q, sx, sw, u in (('legfr', 'shinfr', 1, a, up[0]), ('legfl', 'shinfl', -1, b, up[1]), ('legbr', 'shinbr', 1, c, up[2]), ('legbl', 'shinbl', -1, d, up[3])): o[p] = T(0, sw * sx, (u + out) * sx); o[q] = T(-sw * .5, 0, -(u + out) * sx)
    return o
Q = R.POSES
Q.update({'idle_a': P(**legs()), 'idle_b': P(body=T(0, 0, 0), _off=(0, -.4, 0), core=T(0, 24, 0), head=T(0, 9, 0), **legs(out=2)), 'idle_c': P(head=T(-6, -16, 0), core=T(0, 45, 0), **legs())})
for i in range(4):
    s, k = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35, i % 4; w = 15 * s; lf = lambda on: 12 if on else 0
    Q[f'walk_{i}'] = P(lift=.4 * (i % 2), body=T(1.5 * (i % 2), 0, 1.6 * s), **legs(w, -w, -w, w, (lf(k in (0, 1)), lf(k in (2, 3)), lf(k in (2, 3)), lf(k in (0, 1))))); Q[f'run_{i}'] = P(lift=1.2 * (i % 2), body=T(5, 0, 2 * s), **legs(w * 1.8, -w * 1.8, -w * 1.8, w * 1.8, (lf(k in (0, 1)) * 1.4, lf(k in (2, 3)) * 1.4, lf(k in (2, 3)) * 1.4, lf(k in (0, 1)) * 1.4)))
fold = legs(out=34)
Q.update({'jump': P(lift=4, body=T(-8), **legs(10, -10, -10, 10, (16, 16, 16, 16))), 'sit_a': P(_face='happy', **fold, core=T(0, 20, 0)), 'sit_a2': P(**fold, head=T(0, 14, 0), core=T(0, 50, 0)), 'sit_b': P(_face='sleepy', **legs(out=40), head=T(14)), 'sit_b2': P(_face='blink', **legs(out=40), head=T(16)),
          'happy': P(_face='happy', lift=2.0, body=T(-10), **legs(12, -12, 0, 0, (30, 30, 0, 0)), core=T(0, 90, 0)), 'alert': P(_face='serious', body=T(4), _off=(0, -1, 0), **legs(8, -8, -8, 8, out=8)), 'hurt': P(_face='hurt', body=T(-10, 0, 8), head=T(10, -12, 0), **legs(-6, 6, 6, -6, (10, 0, 0, 0))), 'tired': P(_face='blink', body=T(8, 0, 10), head=T(20), **legs(out=52)),
          'stomp_up': P(_face='serious', lift=1, body=T(-20), **legs(0, 0, 6, -6, (44, 44, 0, 0))), 'stomp': P(_face='serious', _show=('pulse',), body=T(12), **legs(12, -12, -6, 6, out=4)), 'claw_up': P(_face='serious', body=T(-8, -14, 0), **legs(-20, 0, 0, 0, (48, 0, 0, 0))), 'claw': P(_face='serious', body=T(8, 20, 0), **legs(34, -6, -6, 6, (18, 0, 0, 0))),
          'beam_up': P(_face='serious', body=T(-4), head=T(-6), core=T(0, 45, 0), **legs(out=6)), 'beam': P(_face='serious', _show=('beam',), body=T(3), head=T(2), core=T(0, 135, 0), **legs(-6, 6, 6, -6, out=8)), 'ward': P(_face='serious', _show=('orbs',), lift=1.4, core=T(0, 90, 0), **legs(out=-6)), 'ward2': P(_face='serious', _show=('orbs', 'pulse'), lift=1.8, orbs=T(0, 60, 0), core=T(0, 180, 0), **legs(out=-6))})
GUNS = ('gunr', 'gunl', 'barr', 'barl')
def gun(u, l=0, spin=0, back=(0, 0), show=(), **kw): return P(_face='serious', _show=GUNS + tuple(show), gunr=T(u[0]), gunl=T(u[1]), barr=T(0, 0, spin), barl=T(0, 0, -spin), core=T(0, spin * 2, 0), **dict(dict(body=T(4), head=T(4)), **kw), **legs(8, 8, -8, -8, out=10))
R.POSES.update({'guns_out': gun((96, 96), body=T(-6), head=T(-4)), 'guns_up': gun((-26, -26), spin=60, body=T(-2)), 'guns_a': gun((-7, 1), spin=20, show=('flar',), body=T(1, 1.5, 0)), 'guns_b': gun((1, -7), spin=50, show=('flal',), body=T(1, -1.5, 0)),
                'guns_all': gun((-12, -12), spin=80, show=('flar', 'flal'), body=T(-7)), 'guns_hot': gun((34, 34), spin=100, body=T(8), head=T(10))})
R.DRAFT = ['idle_a', 'idle_c', 'walk_0', 'walk_1', 'run_1', 'sit_a', 'sit_b', 'happy', 'stomp_up', 'stomp', 'claw', 'beam', 'ward2', 'hurt', 'tired']
DOLL_GROUPS = {**{q: 'body' for q in GUNS + ('flar', 'flal')}, 'body': 'body', 'core': 'body', 'head': 'head', **{q: 'leg' for q in PIVOT if q.startswith(('leg', 'shin'))}}
