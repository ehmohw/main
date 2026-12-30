"""6.8: THE ELITE VORN (life/Elites). The owner: "incorporate some elite vorn with new, taller designs... Menacing". Three of them, a good three and a half blocks each, one brood each: SUITS, with one of the ordinary little Vorn at the controls, behind glass (the owner: "mech suits for small vorn, since we need design consistency"):
  fl  THE FLAYER   (hive, green)     a duelist: long bones, legs that bend the wrong way, a crest swept back, four eyes, a glaive as tall as you are, and strips of somebody's banner for a cape
  vo  THE VOICE    (void, violet)    it hasn't walked in years: a robe with nothing under it but feelers, four arms, a brain it's proud of, and a crown that turns by itself
  sp  THE SPLICER  (ember, orange)   a slab, with a tank of something alive on its back; one arm's a drill with needles in, the other's a claw it uses as a shield; one lens for a face
Each bone's a model (vel_<who>_<bone>), its joint at (8, 8, 8), its front to -z; how they hang together is written to data/bmcompanion/elites.json: [bone, parent, how far off its parent's joint (sixteenths), model]. And what they fight with (vel_*), and burn with. apply(rp, mod's resources)."""
import json, math, os, random
from PIL import Image
from alien_art import hide, chitin, eye, N
from fits_art import Cloth, rgb
from fol5_kit import mix, hexc

BROOD = {'fl': ('#3d4a3a', '#20281f', '#5cff70', '#d8ffcc'), 'vo': ('#4c3f63', '#241a36', '#c27dff', '#f2dcff'), 'sp': ('#5a4038', '#2c1a18', '#ff7a3a', '#ffe0b8')}
def _lit(a, b, seed):
    im = Image.new('RGBA', (16, 16)); r = random.Random(seed); [im.putpixel((x, y), tuple(hexc(mix(b, a, min(1, abs(x - 7.5) / 7.5 * .8 + (.18 if (x * 3 + y * 5) % 7 == 0 else 0))))[:3]) + (255,)) for x in range(16) for y in range(16)]; return im
def _rag(base, seed, trim):
    c = Cloth(base, seed, 'weave', 5)
    for y in range(N):
        for x in range(N): c.shade(x, y, 9 * math.sin(x / 5.2) - 6); y > 50 and (x * 7 + y * 3) % 11 < 3 and c.shade(x, y, -22); (y in (8, 9, 52, 53)) and c.put(x, y, trim, -6 if y % 2 else 10, .8); (28 < x < 36 and 16 < y < 46 and abs(x - 31.5) + abs(y - 31) / 2.4 < 5) and c.put(x, y, trim, 6, .75)
    return c.img()
def _metal(base, seed):
    c = Cloth(base, seed, 'none', 0)
    for y in range(N):
        for x in range(N): c.shade(x, y, 10 * math.sin(y / 3.1) + (7 if (x * 5 + y * 3) % 13 == 0 else 0)); (x % 16 in (0, 15)) and c.shade(x, y, -20); (x % 16 == 1) and c.shade(x, y, 20); (x % 16 in (3, 12) and y % 16 in (3, 12)) and c.shade(x, y, 34)
    return c.img()
def tex():
    from shadow_art import blaze
    T = {}
    for k, (skin, dark, glow, pale) in BROOD.items():
        T[f'vel_{k}_s'] = hide(skin, 'ves' + k, mix(skin, '#000000', .45), 1.1, glow, 10); T[f'vel_{k}_p'] = chitin(dark, 'vep' + k, glow); T[f'vel_{k}_g'] = _lit(glow, pale, 3); T[f'vel_{k}_c'] = _rag(mix(dark, glow, .16), 'vec' + k, glow); T[f'vel_{k}_f'] = blaze((pale, glow, mix(glow, dark, .35), mix(glow, dark, .7), dark, '#08060a'), 9 + len(k))
        T[f'vel_{k}_w'] = Image.new('RGBA', (16, 16), tuple(hexc(glow)[:3]) + (58,))                       # (a pane of light)
    T['vel_m'] = _metal('#4a5260', 'vem'); T['vel_b'] = _metal('#b08a4a', 'veb'); T['vel_e'] = eye('#fff4c8', '#ffb020', '#ffffff', 5)
    return T

F6 = ('north', 'south', 'east', 'west', 'up', 'down')
class M:
    """a model being put together; each box's textures laid on as big as the box is"""
    def __init__(s, who): s.who = who; s.e = []; s.r = random.Random(who + str(len(who)))
    def box(s, a, b, t, rot=None, light=0):
        a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]; d = [q - p for p, q in zip(a, b)]; u, v = s.r.uniform(0, 8), s.r.uniform(0, 8); f = {}
        for k in F6:
            w, h = (d[0], d[1]) if k in ('north', 'south') else (d[2], d[1]) if k in ('east', 'west') else (d[0], d[2]); w, h = min(16, max(.5, w)), min(16, max(.5, h)); x, y = min(u, 16 - w), min(v, 16 - h); f[k] = {'texture': '#' + t, 'uv': [round(q, 2) for q in (x, y, x + w, y + h)]}
        e = {'from': [round(max(-16, min(32, q)), 3) for q in a], 'to': [round(max(-16, min(32, q)), 3) for q in b], 'faces': f}
        if rot: e['rotation'] = {'axis': rot[0], 'angle': max(-45, min(45, rot[1])), 'origin': [round(q, 3) for q in rot[2]]}
        if light: e['light_emission'] = light; e['shade'] = False
        s.e.append(e); return s
    def two(s, a, b, t, rot=None, light=0):                                                                 # (and the same on the other side)
        s.box(a, b, t, rot, light); fl = lambda p: (16 - p[0], p[1], p[2]); return s.box(fl(a), fl(b), t, rot and (rot[0], rot[1] if rot[0] == 'x' else -rot[1], fl(rot[2])), light)
    def limb(s, top, bot, w0, w1, t, n=4, dz=1.0):                                                           # (tapered, down y)
        for i in range(n): y0 = top + (bot - top) * i / n; y1 = top + (bot - top) * (i + 1) / n; w = w0 + (w1 - w0) * i / max(1, n - 1); s.box((8 - w, y1 - .15, 8 - w * dz), (8 + w, y0 + .15, 8 + w * dz), t)
        return s

def _cab(m, x0, x1, z0, y0, y1, z1):
    """the owner: "the implication be these are mech suits for small vorn, since we need design consistency": a canopy, with somebody in it"""
    m.box((x0, y0, z0), (x1, y1, z1), 'w', None, 4).two((x1 - .5, y0 - .3, z0 - .3), (x1 + .5, y1 + .3, z0 + .7), 'b').box((x0 - .5, y1 - .3, z0 - .3), (x1 + .5, y1 + .7, z1), 'b').box((x0 - .5, y0 - .9, z0 - .3), (x1 + .5, y0 + .3, z1), 'b').box((x0 + 1, y0 + .2, z0 + .3), (x1 - 1, y0 + 2, z0 + 1.6), 'p').box((x0 + 1.6, y0 + 1.7, z0 + .2), (x1 - 1.6, y0 + 2.1, z0 + 1.4), 'g', None, 13)
PILOT = {}
def _pilot(who, k):
    """one of the pack's own Vorn (vorn3d), made small, and turned to look out: its middle at the joint"""
    m = M(who); src = json.load(open(PILOT['rp'] + '/assets/bm/models/item/vorn3d.json')); es = src['elements']; lo = [min(e['from'][i] for e in es) for i in range(3)]; hi = [max(e['to'][i] for e in es) for i in range(3)]; c = [(lo[0] + hi[0]) / 2, lo[1], (lo[2] + hi[2]) / 2]; k = k * 32 / (hi[1] - lo[1]); f = lambda p: [round(8 + (p[0] - c[0]) * k, 3), round(8 + (p[1] - c[1]) * k, 3), round(8 + (p[2] - c[2]) * k, 3)]; m.tx = src['textures']
    for e in es:
        q = {a: b for a, b in e.items() if a not in ('from', 'to', 'rotation')}; q['from'], q['to'] = f(e['from']), f(e['to'])
        if e.get('rotation'): q['rotation'] = dict(e['rotation'], origin=f(e['rotation']['origin']))
        m.e.append(q)
    return m

def flayer():
    B = {}; m = lambda: M('fl')
    B['hip'] = m().box((4.6, 5.4, 5.6), (11.4, 9.6, 10.4), 'p').box((5.4, 4.2, 5.2), (10.6, 6.2, 5.8), 'g', None, 10).two((10.6, -1.5, 6.4), (12.4, 8.6, 9.8), 'p', ('z', 14, (11, 8, 8))).box((6.4, -3.4, 4.9), (9.6, 5.8, 5.7), 'c', ('x', -8, (8, 5.6, 5.4))).box((6.2, -4.6, 10.2), (9.8, 5.8, 11), 'c', ('x', 10, (8, 5.6, 10.6)))
    c = m().box((5.8, 7.4, 6.2), (10.2, 13, 9.8), 'm').two((9.2, 8.4, 5.9), (10.8, 12.4, 6.7), 'g', None, 9)
    for i, (y, w) in enumerate(((12.4, 4.2), (14.6, 4.9), (16.8, 5.6), (19, 5.9))): c.box((8 - w, y, 5.2 - i * .14), (8 + w, y + 1.9, 10.4 + i * .1), 'p')
    c.box((3.4, 20.4, 5.2), (12.6, 22.6, 10.8), 'p').two((11.4, 19.6, 4.6), (15.6, 24.6, 11.4), 'p', ('z', -18, (12, 21, 8))).two((14, 22.6, 6.4), (16.4, 29, 8.6), 'p', ('z', -30, (14.6, 23, 7.5))).two((13.2, 23.4, 9), (14.8, 27.6, 10.6), 'p', ('z', -22, (14, 23, 10))).two((12.6, 21.6, 4.1), (14.6, 22.4, 4.7), 'g', None, 12)
    for i in range(4): c.box((7.4, 13 + i * 2.5, 10.2), (8.6, 14.6 + i * 2.5, 13 - i * .3), 'p', ('x', -22, (8, 13.6 + i * 2.5, 10.4)))
    _cab(c, 3.7, 12.3, 1.6, 12.3, 20.9, 6.2); B['chest'] = c; B['pilot'] = _pilot('fl', .245)
    h = m().box((6.4, 6.6, 6.4), (9.6, 10, 9.6), 'm').box((5, 9.4, 3.4), (11, 15.4, 10.4), 'm').box((5.6, 7.6, 2.6), (10.4, 9.8, 7.6), 'p').two((9.8, 6.4, 1.6), (11, 10, 4.4), 'p', ('y', 12, (10.4, 8, 4))).two((9.3, 5.6, 1.2), (10, 7.4, 2.2), 'e')
    h.box((5.6, 14.6, 4.2), (10.4, 17, 12.4), 'p').box((6.2, 15.6, 9.6), (9.8, 18, 18), 'p', ('x', -16, (8, 16, 11))).box((6.9, 16.6, 15), (9.1, 18.6, 25), 'p', ('x', -20, (8, 17, 17))).two((10.2, 14, 7), (12, 16, 17), 'p', ('x', -26, (11, 15, 9))).two((9.9, 13.2, 13), (11, 14.6, 23), 'p', ('x', -34, (10.4, 14, 14))).box((7.5, 17, 4.6), (8.5, 17.7, 13), 'g', None, 11)
    h.two((8.6, 11.6, 2.9), (10.8, 12.9, 3.6), 'g', ('z', 16, (9.7, 12.2, 3.2)), 15).two((9.6, 13.4, 3), (10.9, 14.2, 3.6), 'g', ('z', 22, (10.2, 13.8, 3.3)), 15); B['head'] = h
    for sd, k in ((1, 'r'), (-1, 'l')):
        a = m().limb(8.6, -3.6, 1.7, 1.4, 'm', 3).box((8 + sd * 2.2 - .5, -2.6, 9), (8 + sd * 2.2 + .5, 6, 10), 'b').box((5.4, 2, 5.2), (10.6, 8.8, 10.8), 'p'); a.box((7.4, 2.6, 4.9), (8.6, 7.6, 5.4), 'g', None, 10); B['uarm' + k] = a
        f = m().limb(8.6, -3.4, 1.9, 1.5, 'p', 3).box((8 + sd * 1.4 - .5, -2, 7), (8 + sd * 1.4 + .5, 8, 13.4), 'p', ('x', 12, (8, 6, 9))).box((8 + sd * 1.4 - .55, -1, 13), (8 + sd * 1.4 + .55, 6, 13.8), 'g', ('x', 12, (8, 6, 9)), 10).box((6, -6, 6.2), (10, -3, 9.8), 'm')
        for x in (6.3, 7.6, 8.9): f.box((x, -9.4, 5.4), (x + 1, -5.6, 6.6), 'm').box((x + .15, -11.4, 5), (x + .85, -9, 5.9), 'e')
        B['farm' + k] = f
        B['thigh' + k] = m().limb(9, -4.4, 2.9, 2.2, 'm', 3).box((5, 0, 4.4), (11, 8.6, 6.2), 'p').box((8 + sd * 2.4 - .7, -2, 5.4), (8 + sd * 2.4 + .7, 8.4, 10.6), 'p')
        B['shin' + k] = m().limb(8.8, -4.6, 2.2, 1.5, 'p', 3).box((7.2, 5.6, 4.4), (8.8, 12, 6), 'p', ('x', 14, (8, 8, 6))).box((7.5, -3, 5.8), (8.5, 5, 6.4), 'g', None, 8)
        ft = m().box((6.4, 3.4, 6.2), (9.6, 9, 9.4), 'p').box((5.6, 3, .4), (7.4, 5, 7.6), 'm').box((8.6, 3, .4), (10.4, 5, 7.6), 'm').box((7.3, 3, 9), (8.7, 5.4, 12.6), 'm'); [ft.box((x, 2.8, -1.6), (x + 1, 4, .8), 'e') for x in (6, 9)]; B['foot' + k] = ft
    w = m().box((7.2, 7.2, -14), (8.8, 8.8, 30), 'm').box((6.8, 6.8, 2), (9.2, 9.2, 14), 'c')
    w.box((7.5, 5.4, -16), (8.5, 14.6, -9), 'p')
    for i in range(7): z = -16 + i * 2.6; w.box((7.62, 13 + 3.4 * math.sin(i / 6 * 2.6), z), (8.38, 17.4 + 3.6 * math.sin(i / 6 * 2.6), z + 2.9), 'm').box((7.55, 16.6 + 3.6 * math.sin(i / 6 * 2.6), z), (8.45, 17.8 + 3.6 * math.sin(i / 6 * 2.6), z + 2.9), 'g', None, 15)
    w.box((7.5, 2, 24), (8.5, 14, 30), 'p').box((7.4, 3, 29), (8.6, 7, 32), 'g', None, 13).box((6.6, 6.6, -9.6), (9.4, 9.4, -7.6), 'b').box((6.6, 6.6, 18), (9.4, 9.4, 20), 'b'); B['weapon'] = w
    for i, (k, x, l) in enumerate((('cape0', -3.4, 20), ('cape1', 0, 23), ('cape2', 3.4, 19))): B[k] = m().box((5.8, 8 - l * .5, 7.6), (10.2, 9, 8.4), 'c').box((6.1, 8 - l * .82, 7.7), (9.9, 8 - l * .5, 8.3), 'c').box((6.6 + (i % 2), 8 - l, 7.75), (8.6 + (i % 2), 8 - l * .82, 8.25), 'c')
    J = [['hip', '', [0, 27, 0]], ['chest', 'hip', [0, 1, 0]], ['head', 'chest', [0, 15.6, -.6]], ['pilot', 'chest', [0, 5.0, -4.3]], ['uarmr', 'chest', [7.2, 13, 0]], ['farmr', 'uarmr', [0, -11.6, 0]], ['weapon', 'farmr', [0, -13, -1.6]], ['uarml', 'chest', [-7.2, 13, 0]], ['farml', 'uarml', [0, -11.6, 0]]]
    J += [[p + k, q + k if q != 'hip' else q, o] for k, sx in (('r', 1), ('l', -1)) for p, q, o in (('thigh', 'hip', [3.4 * sx, -1.2, 0]), ('shin', 'thigh', [0, -12, 0]), ('foot', 'shin', [0, -12.2, 0]))] + [['cape0', 'chest', [-3.6, 13.4, 3.6]], ['cape1', 'chest', [0, 13.8, 3.9]], ['cape2', 'chest', [3.6, 13.4, 3.6]]]
    return B, J, 1.12

def voice():
    B = {}; m = lambda: M('vo')
    k = m().box((4.4, 5, 5), (11.6, 9.4, 11), 'c')
    for i, (y, w) in enumerate(((1, 4.4), (-3.4, 5.4), (-8, 6.4), (-12.6, 7.2))): k.box((8 - w, y, 8 - w * .82), (8 + w, y + 4.8, 8 + w * .82), 'c'); k.box((7.2, y + .4, 8 - w * .82 - .4), (8.8, y + 4.4, 8 - w * .82 + .2), 'g', None, 9)
    r = random.Random(3)
    for i in range(9): a = i * math.tau / 9; w = 6.2; x, z = 8 + w * math.cos(a), 8 + w * .82 * math.sin(a); l = r.uniform(2.6, 5); k.box((x - 1.6, -12.8 - l * .6, z - .5), (x + 1.6, -12, z + .5), 'c')
    B['hip'] = k.box((6.6, 4.6, 4.6), (9.4, 8.2, 5.2), 'b')
    B['feel0'], B['feel1'], B['feel2'] = (m().limb(8, -4, 1.3, .9, 's', 3).limb(-4, -12, .8, .3, 's', 3).box((7.7, -13.4, 7.7), (8.3, -11.6, 8.3), 'g', None, 14) for _ in range(3))
    c = m().box((5.4, 7.4, 6), (10.6, 14, 10), 'c').box((4.4, 13, 5.4), (11.6, 20.6, 10.6), 'c').box((7, 12.4, 4.9), (9, 20.8, 5.6), 'g', None, 12).box((3.6, 19.6, 5), (12.4, 21.8, 11), 'p').two((11.6, 18.6, 5.4), (15.2, 21.6, 10.6), 'p', ('z', -12, (12, 20, 8))).box((4.6, 20.8, 10), (11.4, 30, 12), 'p', ('x', -14, (8, 21, 11))).two((10.8, 20.6, 7), (12.8, 28, 12), 'p', ('z', -14, (11.4, 21, 9)))
    c.box((6.4, 14.6, 4.4), (9.6, 17.8, 5.2), 'b').box((7.1, 15.3, 4.1), (8.9, 17.1, 4.7), 'e'); B['chest'] = c
    h = m().box((6.4, 5.6, 6.4), (9.6, 9.6, 9.6), 'm').box((4.6, 8.4, 3.8), (11.4, 13.4, 12), 'p').box((5.6, 6.6, 3.2), (10.4, 9.6, 6.4), 'm').two((8.7, 10.2, 3.3), (10.9, 11.8, 4), 'g', ('z', -14, (9.7, 11, 3.6)), 15).box((3, 12.8, 2.8), (13, 14.4, 14), 'b')
    h.box((3.3, 14.2, 3), (12.7, 24.4, 13.8), 'w', None, 4).two((12.3, 14, 2.6), (13.2, 24.6, 3.6), 'b').two((12.3, 14, 13), (13.2, 24.6, 14), 'b').box((3, 24, 2.8), (13, 25.6, 14), 'b').box((5.4, 25.4, 5.4), (10.6, 27, 11.6), 'p').box((7.4, 26.6, 7.4), (8.6, 30, 8.6), 'm').box((7.1, 29.6, 7.1), (8.9, 31.2, 8.9), 'g', None, 15); [h.box((x, 3 + (i % 2), 4.2), (x + 1, 7.4, 5.2), 'm') for i, x in enumerate((6, 7.5, 9))]; B['head'] = h; B['pilot'] = _pilot('vo', .29)
    a = M('vo'); q = 12
    for i in range(q): t = i * math.tau / q; x, y = 8 + 13 * math.cos(t), 8 + 13 * math.sin(t); an = (math.degrees(t) + 90 + 90) % 180 - 90; an = max(-45, min(45, an)) if abs(an) <= 45 else None; a.box((x - (3.6 if an is not None else .8), y - (.8 if an is not None else 3.6), 7.4), (x + (3.6 if an is not None else .8), y + (.8 if an is not None else 3.6), 8.6), 'b', ('z', round(an if an is not None else ((math.degrees(t) + 180) % 180 + 90) % 180 - 90, 1), (x, y, 8)))
    for i in range(6): t = i * math.tau / 6 + .26; x, y = 8 + 15.5 * math.cos(t), 8 + 15.5 * math.sin(t); a.box((x - 1.1, y - 1.1, 7.2), (x + 1.1, y + 1.1, 8.8), 'g', ('z', 45, (x, y, 8)), 15)
    B['halo'] = a
    for sd, kk in ((1, 'r'), (-1, 'l')):
        B['uarm' + kk] = m().limb(9, -3, 2.6, 2.0, 'c', 3).box((5.6, 7, 5.6), (10.4, 10, 10.4), 'p')
        f = m().limb(8.6, 0, 2.2, 3.4, 'c', 3).limb(0, -4, 1.1, .9, 'm', 2).box((5.8, .2, 5.8), (10.2, 1, 10.2), 'g', None, 9)
        for i, x in enumerate((6, 7.2, 8.4, 9.6)): f.box((x - .4, -11.6 + abs(i - 1.5) * 1.6, 7.2), (x + .4, -3.6, 8.2), 'm').box((x - .28, -14 + abs(i - 1.5) * 1.6, 7), (x + .28, -11 + abs(i - 1.5) * 1.6, 7.8), 'g', None, 12)
        B['farm' + kk] = f
        B['warm' + kk] = m().limb(8.6, -2, 1.3, 1.0, 'm', 3); g = m().limb(8.4, -3, 1.1, .8, 'm', 3); [g.box((x - .3, -7.6, 7.4), (x + .3, -2.8, 8.1), 'm') for x in (6.9, 8, 9.1)]; B['warmf' + kk] = g
    J = [['hip', '', [0, 32, 0]], ['chest', 'hip', [0, 1, 0]], ['head', 'chest', [0, 14.4, -.6]], ['halo', 'chest', [0, 20, 6]], ['pilot', 'head', [0, 6.6, .4]]] + [[p + k, q + k if q != 'chest' else q, o] for k, sx in (('r', 1), ('l', -1)) for p, q, o in (('uarm', 'chest', [6.8, 11.6, 0]), ('farm', 'uarm', [0, -11, 0]), ('warm', 'chest', [4.6, 6, .4]), ('warmf', 'warm', [0, -10, 0])) for o in [[o[0] * sx, o[1], o[2]]]]
    J += [['feel0', 'hip', [-3, -14, 1]], ['feel1', 'hip', [0, -15, -2]], ['feel2', 'hip', [3, -14, 1.6]]]
    return B, J, 1.10

def splicer():
    B = {}; m = lambda: M('sp')
    B['hip'] = m().box((2.6, 4.4, 3.6), (13.4, 10.4, 12.4), 'p').box((3.4, 9, 3), (12.6, 11, 13), 'm').box((5, -2, 2.6), (11, 5.4, 3.8), 'c').box((6.6, 8.4, 2.4), (9.4, 11.2, 3.6), 'b').two((12.6, 3, 5), (14.6, 9.6, 11), 'p')
    c = m().box((1.6, 7, 2.8), (14.4, 14.4, 13), 'm').box((-.6, 13.6, 1.8), (16.6, 23, 13.8), 'p').box((1, 22, 3.4), (15, 26, 14.6), 'p')
    _cab(c, 3.2, 12.8, -.8, 12, 21.4, 4.2); c.two((12.4, 9.6, .4), (13.8, 21.4, 2.2), 'b')
    c.two((15.4, 18, 2), (21.6, 27, 13), 'p', ('z', -8, (16, 22, 8))).two((16.4, 26, 4), (18.6, 31, 6.4), 'm').two((16.4, 26, 8.6), (18.6, 30, 11), 'm').two((17, 30.6, 4.6), (18, 31.6, 5.8), 'g', None, 14)
    B['chest'] = c; B['pilot'] = _pilot('sp', .275)
    t = m().box((1, 0, 6), (15, 3, 18), 'm').box((1, 19, 6), (15, 22, 18), 'm').box((2.4, 3, 7.4), (13.6, 19, 16.6), 'w', None, 8).box((4.6, 5, 9.4), (11.4, 13, 14.6), 's').box((6, 12, 10.4), (10, 16.4, 13.6), 's').box((7, 13.6, 9.9), (9, 14.8, 10.5), 'g', None, 15).two((14, 0, 11), (16.4, 22, 13), 'b').two((12.6, 21, 9), (14.6, 27, 11), 'm').two((12.8, 26.4, 5), (14.4, 28, 11), 'm').box((6.4, 21.6, 10), (9.6, 25, 14), 'b'); B['tank'] = t
    h = m().box((4.4, 5.8, 3.6), (11.6, 13.8, 10.6), 'm').box((3.8, 11.6, 3), (12.2, 15.2, 11.2), 'm').box((5, 5, 1.6), (11, 9.4, 4.4), 'm').box((6.2, 5.6, .2), (9.8, 8.6, 2), 'b').two((10.4, 3, 1.4), (12, 7.4, 3.4), 'm', ('z', 24, (11, 6, 2.4))).box((5.6, 9.2, 1.8), (10.4, 13.6, 3.8), 'b').box((6.4, 10, 1.2), (9.6, 12.9, 2.4), 'g', None, 15).box((7.4, 11, .8), (8.6, 12, 1.6), 'e').box((7.2, 15, 5), (8.8, 17.6, 12), 'p').two((11.4, 7, 6), (12.8, 11, 9), 'b'); B['head'] = h
    a = m().limb(10, -3, 3.8, 3.2, 'm', 3).box((3.4, 1.6, 3.4), (12.6, 11, 12.6), 'p').box((7, 2.4, 3), (9, 9.6, 3.8), 'g', None, 9); B['uarmr'] = a; b = m().limb(10, -3, 3.8, 3.2, 'm', 3).box((3.4, 1.6, 3.4), (12.6, 11, 12.6), 'p').box((7, 2.4, 3), (9, 9.6, 3.8), 'g', None, 9); B['uarml'] = b
    d = m().box((3.4, -4, 3.4), (12.6, 9.4, 12.6), 'm').box((2.8, 2, 2.8), (13.2, 5, 13.2), 'b').box((4.2, -7, 4.2), (11.8, -3.6, 11.8), 'm').two((12.4, -6, 6), (14.8, 6, 10), 'w', None, 10).box((6.9, -3, 2.8), (9.1, 8, 3.6), 'g', None, 12)
    for i, (w, y) in enumerate(((3.2, -7), (2.6, -9.4), (2, -11.8), (1.3, -14.2))): d.box((8 - w, y - 2.4, 8 - w), (8 + w, y, 8 + w), 'm', ('y', i * 22.5 - 22.5, (8, y, 8))).box((8 - w - .5, y - 1.4, 7.4), (8 + w + .5, y - .7, 8.6), 'g', ('y', i * 22.5 - 22.5, (8, y, 8)), 11)
    B['farmr'] = d
    e = m().limb(9.6, -2, 3.4, 3.6, 'm', 3).box((2.2, -9, 1.6), (13.8, 8, 4.4), 'p').box((3.2, -12.6, 2), (12.8, -8.6, 4.4), 'p').box((4.4, 8, 2), (11.6, 12, 4.4), 'p').box((7, -10, 1), (9, 9, 1.8), 'g', None, 10).two((11.4, -8, 1.2), (12.6, 6.4, 1.9), 'b')
    for x in (4.8, 8, 11.2): e.box((x - 1.1, -12, 6), (x + 1.1, -2, 9), 'm', ('x', 10, (8, -2, 8))).box((x - .8, -16, 5), (x + .8, -11.4, 7.4), 'e', ('x', 10, (8, -2, 8)))
    B['farml'] = e
    for k in 'rl':
        B['thigh' + k] = m().limb(9.6, -3.4, 4.2, 3.6, 'm', 3).box((3.6, -.6, 3), (12.4, 8.6, 5.4), 'p'); B['shin' + k] = m().limb(9, -4, 3.4, 3.8, 'p', 3).box((4, 5, 2.8), (12, 11, 5.6), 'm').box((7, -2.6, 3.4), (9, 4.4, 4.4), 'g', None, 8); f = m().box((3.4, 2.6, 2), (12.6, 8.6, 12.4), 'p').box((3, 2.4, -.6), (13, 5, 5), 'm'); [f.box((x - .9, 2.4, -3), (x + .9, 4.4, .4), 'e') for x in (4.6, 8, 11.4)]; B['foot' + k] = f
    J = [['hip', '', [0, 22, 0]], ['chest', 'hip', [0, 2, 0]], ['pilot', 'chest', [0, 4.8, -6.5]], ['tank', 'chest', [0, 5, 3.6]], ['head', 'chest', [0, 15.4, -7.4]], ['uarmr', 'chest', [12.6, 14, 0]], ['farmr', 'uarmr', [0, -11, 0]], ['uarml', 'chest', [-12.6, 14, 0]], ['farml', 'uarml', [0, -11, 0]]] + [[p + k, q + k if q != 'hip' else q, o] for k, sx in (('r', 1), ('l', -1)) for p, q, o in (('thigh', 'hip', [4.8 * sx, -2, 0]), ('shin', 'thigh', [0, -9.6, 0]), ('foot', 'shin', [0, -7.6, 0]))]
    return B, J, 1.16

WHO = {'fl': flayer, 'vo': voice, 'sp': splicer}
def things(k):
    """what any of them fights with, in its own color"""
    from shadow_art import flames
    out = {'blaze': flames('f')}
    m = M(k); [m.box((8 - a, 8 - b, 8 - c), (8 + a, 8 + b, 8 + c), t, ('y', q, (8, 8, 8)), l) for a, b, c, t, l in ((3.4, 3.4, 3.4, 'g', 15), (4.8, 3, 3, 'g', 15), (3, 4.8, 3, 'g', 15), (6, 6, 6, 'w', 12)) for q in (0, 45)]; [m.box((8 + 8.4 * math.cos(t) - .9, 8 + 8.4 * math.sin(t) - .9, 7.4), (8 + 8.4 * math.cos(t) + .9, 8 + 8.4 * math.sin(t) + .9, 8.6), 'g', ('z', 45, (8 + 8.4 * math.cos(t), 8 + 8.4 * math.sin(t), 8)), 15) for t in (i * math.tau / 8 for i in range(8))]; out['orb'] = m.e
    m = M(k); m.box((7.3, 7.3, -8), (8.7, 8.7, 22), 'g', None, 15).box((6.4, 6.4, 2), (9.6, 9.6, 16), 'w', None, 12); out['bolt'] = m.e
    m = M(k)
    for i in range(15): a = math.radians(-105 + 210 * i / 14); w = 2.6 * math.cos((i - 7) / 8.4 * math.pi / 2) + .3; x, z = 8 + 11 * math.sin(a), 12 - 11 * math.cos(a); an = (-math.degrees(a) + 90) % 180 - 90; m.box((x - 1.9, 7.6, z - w), (x + 1.9, 8.4, z + w), 'w', ('y', round(max(-45, min(45, an)), 2), (x, 8, z)), 12).box((8 + (11 + w * .8) * math.sin(a) - 2, 7.7, 12 - (11 + w * .8) * math.cos(a) - .4), (8 + (11 + w * .8) * math.sin(a) + 2, 8.3, 12 - (11 + w * .8) * math.cos(a) + .4), 'g', ('y', round(max(-45, min(45, an)), 2), (8 + (11 + w * .8) * math.sin(a), 8, 12 - (11 + w * .8) * math.cos(a))), 15)
    out['arc'] = m.e
    m = M(k)
    for i in range(6): a = math.radians(i * 60); x, z = 8 + 13.8 * math.cos(a), 8 + 13.8 * math.sin(a); an = (90 - i * 60 + 90) % 180 - 90; (m.box((x - 7.9, 7.85, z - .5), (x + 7.9, 8.15, z + .5), 'g', ('y', an, (x, 8, z)), 15) if abs(an) <= 45 else m.box((x - .5, 7.85, z - 7.9), (x + .5, 8.15, z + 7.9), 'g', ('y', (an + 90 + 90) % 180 - 90, (x, 8, z)), 15))
    m.box((7.4, 7.9, -4), (8.6, 8.1, 20), 'w', None, 10).box((-4, 7.9, 7.4), (20, 8.1, 8.6), 'w', None, 10); out['hex'] = m.e                                                      # (a mark on the ground)
    m = M(k); r = random.Random(5); y = 0; w = 3.6; x = z = 8
    while y < 18: h = r.uniform(2.4, 4.2); m.box((x - w, y - .4, z - w), (x + w, y + h, z + w), 's', ('y', r.choice((0, 22.5, 45)), (x, 8, z))); y += h; w *= .8; x += r.uniform(-.8, .8); z += r.uniform(-.8, .8)
    m.box((4.6, 3, 7.5), (11.4, 3.8, 8.5), 'g', ('y', 45, (8, 8, 8)), 13).box((5, 7, 7.5), (11, 7.8, 8.5), 'g', ('y', -22.5, (8, 8, 8)), 13); out['ooze'] = m.e
    m = M(k); [m.box((5.8, 5.8, 0), (10.2, 10.2, 16), 's', ('z', q, (8, 8, 8))) for q in (0, 45)]; m.box((5.3, 5.3, 5.5), (10.7, 10.7, 9.5), 'p').box((7.5, 5, 1), (8.5, 5.7, 5), 'g', None, 13).box((7.5, 5, 10.5), (8.5, 5.7, 14.5), 'g', None, 13); out['limb'] = m.e
    m = M(k); [m.box((8 - w, 8 - w, a), (8 + w, 8 + w, b), t, ('z', q, (8, 8, 8)), l) for w, a, b, t, l in ((2.2, 8, 16, 's', 0), (1.5, 1, 9, 'p', 0), (.8, -8, 2, 'g', 15)) for q in (0, 45)]; out['limbtip'] = m.e
    m = M(k); [m.box((8 - w, 0, 8 - w), (8 + w, 16, 8 + w), t, ('y', q, (8, 8, 8)), 15) for w, t in ((1.2, 'g'), (5.6, 'w')) for q in (0, 45)]; out['beam'] = m.e
    m = M(k); [m.box((8 - a, 8 - b, 8 - c), (8 + a, 8 + b, 8 + c), 'p') for a, b, c in ((4.4, 6.4, 4.4), (5.6, 4.4, 4), (4, 4.4, 5.6))]; m.box((7.2, 2.4, 2.2), (8.8, 13.6, 13.8), 'g', None, 13).box((2.2, 2.4, 7.2), (13.8, 13.6, 8.8), 'g', None, 13); out['pod'] = m.e
    return out


def sounds():
    """theirs: a hull, a hive, and something laughing in both"""
    import numpy as np
    from shadow_art import SR, env, noise, low, band, tone, choir, hall, rev, mixd, at, snd
    A = {}; t = lambda n: np.arange(int(SR * n)) / SR; ring = lambda x, f: x * np.sin(2 * np.pi * f * np.arange(len(x)) / SR); pad = lambda x, n: np.pad(x, (0, max(0, int(SR * n) - len(x))))[:int(SR * n)]
    A['drop'] = hall(mixd(env(tone(3.4, 1400, 60, .02, 9) * .6, .6, 1.4), env(low(noise(3.4, 1), 220) * 4, 1.6, .9), ring(choir(3.4, (73.4, 77.8, 116.5), 2), 61) * np.linspace(0, 1, int(SR * 3.4)) ** 2 * .8), 1.6, .35)
    A['roar'] = hall(mixd(env(np.tanh((tone(2.2, 150, 58, .10, 31) + ring(tone(2.2, 300, 110, .06, 19), 47)) * 3), .03, .7), env(ring(band(noise(2.2, 3), 300, 2600), 83) * 2, .02, .5), env(tone(2.2, 900, 300, .12, 24) * .3, .05, .5)), 1.4, .3)
    A['laugh'] = hall(sum(pad(at(env(np.tanh(ring(tone(.17, 330 - i * 22, 190 - i * 14, .05, 30), 71) * 3), .01, .05), i * .15), 1.5) for i in range(7)), 1.0, .4)
    A['chitter'] = hall(sum(pad(at(env(band(noise(.03, 10 + i), 1600 + 400 * (i % 4), 6000), .001, .006), .05 * i + .02 * (i % 3)), 1.4) for i in range(24)), .7, .35)
    A['cut'] = hall(mixd(env(band(noise(.5, 4), 900, 6500) * np.linspace(.3, 1, int(SR * .5)), .05, .08), env(ring(tone(.5, 880, 220), 133) * .6, .01, .12)), .6, .25)
    A['bolt'] = hall(env(np.sin(2 * np.pi * np.cumsum(2400 * np.exp(-t(.5) / .07) + 180) / SR) + .4 * ring(tone(.5, 420, 120), 97), .002, .11), .5, .25)
    A['charge'] = hall(mixd(tone(2.6, 55, 440, .01, 13) * np.linspace(.1, 1, int(SR * 2.6)) ** 1.5 * .7, ring(tone(2.6, 110, 660), 37) * np.linspace(0, .6, int(SR * 2.6)), band(noise(2.6, 5), 2500, 9000) * np.linspace(0, .3, int(SR * 2.6)) ** 2), .8, .25)
    A['blast'] = hall(mixd(env(low(noise(1.8, 6), 460) * 4, .003, .35), env(tone(1.8, 140, 28, shape=.4) * 1.4, .003, .55), env(ring(tone(1.8, 1200, 90), 211) * .5, .003, .3)), 1.6, .35)
    A['grab'] = hall(mixd(env(tone(1.0, 90, 520, .05, 21) * .8, .3, .3), env(ring(noise(1.0, 7) * .5, 440), .2, .2)), .8, .3)
    A['step'] = hall(mixd(env(tone(.5, 120, 40), .002, .1) * 1.2, env(low(noise(.5, 8), 900) * 2, .002, .05), at(env(band(noise(.2, 9), 1800, 6000), .002, .02) * .5, .04)), .5, .2)
    A['turn'] = hall(mixd(rev(env(band(noise(2.4, 10), 700, 8000), .002, .8)) * .7, ring(choir(2.4, (146.8, 155.6, 207.7), 11), 58) * np.linspace(.2, 1, int(SR * 2.4)), tone(2.4, 70, 280, .04, 17) * np.linspace(0, .8, int(SR * 2.4))), 1.2, .3)
    A['fall'] = hall(mixd(env(ring(choir(3.6, (220, 207.7, 146.8, 73.4), 12) * np.linspace(1, .2, int(SR * 3.6)), 44), .02, 1.3), env(tone(3.6, 700, 24, .05, 7), .01, 1.3) * .7, sum(pad(at(env(band(noise(.05, 30 + i), 1500, 9000), .001, .012), .1 + i * .13 + .05 * (i % 3)), 3.6) for i in range(18)) * .7), 1.8, .35)
    n = 8.0; q = low(noise(n, 13), 200) * 2.4 * (.6 + .4 * np.sin(2 * np.pi * t(n) / 4)) + ring(choir(n, (55, 58.3, 82.4), 14, .05), 29) * .6 + tone(n, 110, 110, .02, .5) * .15; A['hum'] = hall(q * np.minimum(1, np.minimum(t(n) / 1.2, (n - t(n)) / 1.2)), 1.4, .35)
    return A


ICON = {'k': '#10141a', 'd': '#2a3440', 'm': '#5a6878', 'l': '#a8b8c8', 'w': '#f0fff0', 'g': '#5cff70', 'h': '#2aa850', 'n': '#14502c', 'v': '#c27dff', 'u': '#7a3ac0', 'o': '#ff7a3a', 'y': '#ffd070', 'b': '#8a6a34'}
DNA = ['................', '.....kkkkkk.....', '....kllmmmmk....', '.....kddddk.....', '....kmnnnnmk....', '....kmgnnvmk....', '....kmngvnmk....', '....kmnvgnmk....', '....kmvnngmk....', '....kmvnngmk....', '....kmnvgnmk....', '....kmngvnmk....', '....kmgwnvmk....', '.....kddddk.....', '....kmmmmllk....', '.....kkkkkk.....']
KEY = ['................', '......kkkk......', '.....kllmmk.....', '....klddddmk....', '....kmdggdmk....', '....kmdgwdmk....', '....kmddddmk....', '.....kmmmmk.....', '..kkkkbyybkkkk..', '.kmmmkbyybkmmmk.', '.kdvdkbbbbkdodk.', '.kduddddddddbdk.', '.kdddmmddmmdddk.', '..kkkddddddkkk..', '.....kkkkkk.....', '................']
def _voices(res):
    import numpy as np, subprocess, wave
    from shadow_art import SR
    A = f'{res}/assets/bmcompanion'; S = None; f = f'{A}/sounds.json'; j = json.load(open(f)) if os.path.exists(f) else {}; os.makedirs(f'{A}/sounds/vorn', exist_ok=True)
    for k in ('drop', 'roar', 'laugh', 'chitter', 'cut', 'bolt', 'charge', 'blast', 'grab', 'step', 'turn', 'fall', 'hum'):
        j[f'vorn.{k}'] = {'sounds': [f'bmcompanion:vorn/{k}']}
        if os.path.exists(f'{A}/sounds/vorn/{k}.ogg'): continue
        S = S or sounds(); x = S[k]; x = np.tanh(x / (np.abs(x).max() + 1e-9) * 1.5) * .86; q = int(SR * .03); x[-q:] *= np.linspace(1, 0, q); w = f'{A}/sounds/vorn/{k}.wav'
        with wave.open(w, 'wb') as z: z.setnchannels(1); z.setsampwidth(2); z.setframerate(SR); z.writeframes((x * 32000).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '3', w[:-4] + '.ogg'], check=True, stdin=subprocess.DEVNULL); os.remove(w)
    json.dump(j, open(f, 'w'), indent=1)


def apply(rp, res):
    T = f'{rp}/assets/bm/textures/block'; I = f'{rp}/assets/bm/items'; D = f'{rp}/assets/bm/models/item'; jd = lambda o, f: json.dump(o, open(f, 'w'), separators=(',', ':')); n = 0
    PILOT['rp'] = rp
    for k, im in tex().items():
        im.save(f'{T}/{k}.png')
        if im.height > im.width: jd({'animation': {'frametime': 2}}, f'{T}/{k}.png.mcmeta')
    J = {}
    def put(name, who, els, own=None):
        if own: jd({'textures': own, 'elements': els}, f'{D}/{name}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, f'{I}/{name}.json'); return
        use = {f['texture'][1:] for e in els for f in e['faces'].values()}; tx = {q: 'bm:block/vel_' + (q if q in 'mbe' else f'{who}_{q}') for q in use}; jd({'textures': {**tx, 'particle': f'bm:block/vel_{who}_p'}, 'elements': els}, f'{D}/{name}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, f'{I}/{name}.json')
    for k, how in WHO.items():
        B, bones, scale = how(); J[k] = {'scale': scale, 'bones': [b + [f'vel_{k}_{b[0]}'] for b in bones]}
        for b, m in B.items(): put(f'vel_{k}_{b}', k, m.e, getattr(m, 'tx', None)); n += 1
        for b, els in things(k).items(): put(f'vel_{k}_{b}', k, els); n += 1
    from fol5_kit import put as dot
    for name, rows in (('vorn_dna', DNA), ('vorn_key', KEY)):
        im = Image.new('RGBA', (16, 16)); [dot(im, x, y, ICON[c]) for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.']; os.makedirs(f'{rp}/assets/bm/textures/item', exist_ok=True); im.save(f'{rp}/assets/bm/textures/item/{name}.png'); jd({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'bm:item/{name}'}}, f'{D}/{name}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, f'{I}/{name}.json'); n += 1
    jd(J, f'{res}/data/bmcompanion/elites.json'); _voices(res)
    print('elite_art:', n, 'models')
if __name__ == '__main__': import sys; apply(sys.argv[1], sys.argv[2])
