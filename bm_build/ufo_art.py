"""5.0: THE SHIPS. The owner: "improve the hostile UFO models to match the Vorn, and also introduce variety in their designs, with scouts, warships, and a rare mothership on invasion nights. A couple color variants for each ... passive Donadian UFOs ... with some
color variants."  (body/Ufos flies them.)
The Vorn grow their ships as they grow themselves: gunmetal plate over grey-violet hide, ribs, mandibles, a visor for eyes, and the hive's light underneath. Three broods: hive (green), void (violet), ember (red).
The Donadians' are round and friendly: pale plate, a glass bubble, a ring of lamps, their mark on the back. Three: tide (teal), sun (gold), rose (pink).
bm:ufo_<vs|vw|vm|vb|vo>_<brood> scout, warship, mothership, the Abductor, the Overseer; bm:ufo_vm_ring_<brood> what turns about a mothership; bm:ufo_<ds|dc>_<color> skimmer, cruiser, and bm:ufo_dc_ring_<color>; bm:ufo_scrap<1-3>_<v|d>.
Front is north; everything's about the middle (8, 8, 8). apply(root) is run by gen_rp; on its own, over the pack already built."""
import colorsys, json, math, os
from PIL import Image

GLOW = {'glow', 'core', 'visor', 'lamp', 'beam'}


def tint(im, hue=None, sat=1.0, val=1.0, mix=None, k=0.0):
    im = im.convert('RGBA'); o = Image.new('RGBA', im.size)
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y)); h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if hue is not None: h = hue
            c = [q * 255 for q in colorsys.hsv_to_rgb(h, min(1, s * sat), min(1, v * val))]
            if mix: c = [p + (q - p) * k for p, q in zip(c, mix)]
            o.putpixel((x, y), tuple(int(max(0, min(255, q))) for q in c) + (a,))
    return o


def textures(A):
    B = lambda n: Image.open(A + f'textures/block/{n}.png').convert('RGBA')
    one = lambda im: im.crop((0, 0, im.width, min(im.width, im.height)))
    out = {}
    V = {'hive': (None, None, 0), 'void': (.78, (74, 48, 112), .30), 'ember': (.015, (104, 30, 26), .34)}
    for v, (h, m, k) in V.items():
        g = lambda n, s=1.0, q=1.0: tint(one(B(n)), h, s, q)
        p = lambda n, q=1.0, kk=k: tint(one(B(n)), None, 1, q, m, kk)
        out.update({f'{v}_plate': p('vx_hull'), f'{v}_plate_l': p('vx_hull_l'), f'{v}_plate_d': p('vx_hull_d'), f'{v}_vent': p('vx_vent', 1, k * .5), f'{v}_skin': p('vorn_skin', .82, k * .8), f'{v}_dark': p('vorn_dark', 1, k * .5), f'{v}_wrap': p('am_wrap', 1, k * .5),
                    f'{v}_chit': g('am_chitin', 1.1), f'{v}_glow': g('vx_glow_l'), f'{v}_core': g('vx_reactor'), f'{v}_visor': g('vx_visor'), f'{v}_node': g('vx_node')})
    D = {'tide': ((214, 226, 230), (60, 216, 200), .47), 'sun': ((244, 226, 186), (255, 196, 72), .12), 'rose': ((244, 214, 226), (255, 134, 180), .93)}
    for d, (pale, lit, h) in D.items():
        q = one(B('skiff_green_hull')); out[f'{d}_plate'] = tint(q, None, .6, 1.04, pale, .55); out[f'{d}_deck'] = tint(one(B('skiff_green_deck')), None, .6, .92, pale, .35); out[f'{d}_trim'] = tint(one(B('skiff_gold_hull')), h if d != 'sun' else None, .75, 1.0)
        out[f'{d}_dome'] = one(B('skiff_green_dome')); out[f'{d}_belly'] = tint(one(B('skiff_belly')), None, 1, 1.25, pale, .2); out[f'{d}_lamp'] = tint(one(B('vx_glow_l')), h, .8, 1.1); out[f'{d}_core'] = tint(one(B('vx_reactor')), h, .85, 1.05); out[f'{d}_mark'] = tint(one(B('vx_patch')), h, .9, 1)
    import regrid
    for k in out: out[k] = regrid.down(out[k], max(8, out[k].width // 2)) if out[k].width >= 32 else out[k]                      # (7.1: as coarse as the pack's other Vorn)
    for k, im in out.items(): im.save(A + f'textures/block/ufo_{k}.png')
    return out


class Ship:
    junk = False
    def __init__(s, brood): s.b, s.e, s.n = brood, [], 0
    def box(s, a, b, t, rot=None, k=1.0):
        if rot and not s.junk:                                 # (7.1b: nothing's at a slant but wreckage. Ribs that ran corner to corner go; the rest stand straight)
            if t == 'chit' and rot[0] == 'y': return s
            rot = None
        a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]; s.n += 1; j = (s.n % 7) * .006; a[1] -= j; b[1] += j          # (never two faces in one plane)
        w, h, d = (b[i] - a[i] for i in range(3)); f = {}
        for n, (u, v) in {'up': (w, d), 'down': (w, d), 'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h)}.items():
            whole = t in ('core', 'node', 'mark', 'dome'); f[n] = {'uv': [0, 0, 16, 16] if whole else [0, 0, round(min(16, max(1, u * k)), 2), round(min(16, max(1, v * k)), 2)], 'texture': '#' + t}
        e = {'from': [round(q, 3) for q in a], 'to': [round(q, 3) for q in b], 'faces': f}
        if rot: e['rotation'] = {'origin': rot[2], 'axis': rot[0], 'angle': rot[1]}
        if t in GLOW: e['light_emission'] = 15; e['shade'] = False
        s.e.append(e); return s
    def disc(s, r, y0, y1, t, c=(8, 8), rz=None, k=1.0):
        """a square with its corners stepped (7.1, the owner: "I'd go ahead and rework all the UFO variants to look less curvy"; it was sixteen-sided, near enough). A small one's a block"""
        rz = rz or r; B = lambda x, z: s.box((c[0] - x, y0, c[1] - z), (c[0] + x, y1, c[1] + z), t, None, k); r, rz = r * .97, rz * .97
        if r < 5: return B(r * .86, rz * .86)
        B(r, rz * .64); B(r * .64, rz)
        if r > 7: B(r * .84, rz * .84)
        return s
    def ring(s, r, w, y0, y1, t, n=8, turn=0, k=1.0, gap=0):
        """hollow: four sides, the corners stepped in"""
        q = r * .97; a, c = q * .62 * (1 - gap), q * .82
        for sg in (-1, 1):
            f = lambda v: 8 + sg * v
            s.box((8 - a, y0, f(q - w)), (8 + a, y1, f(q)), t, None, k); s.box((f(q - w), y0, 8 - a), (f(q), y1, 8 + a), t, None, k)
            if not gap:
                for sx in (-1, 1): s.box((8 + sx * (c - w), y0, f(c - w)), (8 + sx * (c + .4), y1, f(q - w * .4)), t, None, k); s.box((8 + sx * (a - .2), y0, f(c - w * .2)), (8 + sx * (c + .2), y1, f(q - w * .1)), t, None, k); s.box((8 + sx * (c - w * .2), y0, f(a - .2)), (8 + sx * (q - w * .1), y1, f(c + .2)), t, None, k)
        return s
    def both(s, a, b, t, rot=None, k=1.0):
        """and the same on the other side"""
        s.box(a, b, t, rot, k); a2, b2 = (16 - a[0], a[1], a[2]), (16 - b[0], b[1], b[2]); r2 = rot and (rot[0], rot[1] if rot[0] == 'x' else -rot[1], [16 - rot[2][0], rot[2][1], rot[2][2]]); return s.box(a2, b2, t, r2, k)


# ---- the Vorn's
def scout(b):
    """a stinger: a flat shell, two mandibles, antennae, and a tail"""
    s = Ship(b); s.disc(9.2, 7.0, 8.7, 'plate').disc(9.7, 7.55, 8.05, 'glow', k=2).disc(7.2, 8.6, 9.7, 'plate_l').disc(6.6, 6.0, 7.1, 'plate_d').disc(4.4, 5.2, 6.1, 'vent').disc(2.7, 4.7, 5.3, 'core')
    s.disc(4.3, 9.6, 11.1, 'skin').disc(3.2, 11.0, 12.2, 'plate_d').box((4.5, 9.9, 3.5), (11.5, 11.0, 5.2), 'visor')                                          # (the head of it, and its eyes)
    for a in (30, 60, -30, -60): s.box((7.5, 9.5, -.6), (8.5, 10.2, 5.6), 'chit', ('y', max(-45, min(45, a)), [8, 9.8, 8]))
    s.both((10.4, 6.9, -7.6), (12.5, 8.3, 1.2), 'plate_l', ('y', 22.5, [11.4, 7.6, .8])).both((10.7, 7.2, -9.2), (12.1, 8.0, -7.4), 'glow', ('y', 22.5, [11.4, 7.6, .8]))      # (mandibles)
    s.both((12.2, 8.4, 11), (13.2, 13.2, 14.6), 'plate_d', ('z', -22.5, [12.7, 8.4, 12.8])).both((12.0, 13.0, 11.6), (13.4, 13.7, 14.8), 'glow', ('z', -22.5, [12.7, 8.4, 12.8]))      # (fins)
    s.both((9.6, 11.9, 6.6), (10.1, 15.2, 7.1), 'dark', ('z', -22.5, [9.8, 12, 6.8])).both((9.3, 15.0, 6.3), (10.4, 16.0, 7.4), 'glow', ('z', -22.5, [9.8, 12, 6.8]))      # (antennae: their own)
    s.box((6.6, 7.1, 16.4), (9.4, 8.5, 20.4), 'skin').box((7.1, 7.3, 20.2), (8.9, 8.3, 23.6), 'plate_d').box((7.4, 7.5, 23.4), (8.6, 8.2, 25.2), 'glow').both((9.6, 7.2, 16.2), (11.4, 8.4, 18.4), 'vent')
    for x, z in ((1.6, 1.6), (14.4, 1.6), (1.6, 14.4), (14.4, 14.4)): s.box((x - .7, 5.4, z - .7), (x + .7, 7.2, z + .7), 'node')
    return s.e
def warship(b):
    """a reaver: a long armored body, two horns swept forward with a gun in each, and engines"""
    s = Ship(b); s.box((3, 5.6, -7), (13, 10, 22), 'plate').box((4.2, 9.9, -4), (11.8, 11.6, 19), 'plate_l').box((5, 4.4, -4), (11, 5.7, 19), 'vent').box((4.4, 6.4, -11.4), (11.6, 9.2, -6.8), 'plate_d').box((5.4, 7.1, -13.6), (10.6, 8.6, -11.2), 'skin').box((4.9, 8.0, -12.0), (11.1, 8.9, -10.6), 'visor')
    s.box((5.2, 11.4, 1), (10.8, 13.6, 10), 'skin').box((5.9, 13.4, 2.4), (10.1, 15.0, 8.8), 'plate_d').box((4.9, 12.0, .2), (11.1, 13.2, 1.8), 'visor')                                  # (the bridge)
    s.both((13, 6.6, 1), (18.6, 9.0, 17), 'plate_d').both((18.4, 6.9, -2), (23.6, 8.7, 13), 'plate', ('y', 22.5, [18.6, 7.8, 6])).both((22.4, 6.6, -12), (25.8, 9.2, 4), 'plate_l', ('y', 22.5, [22.4, 7.8, 3]))      # (the horns)
    s.both((23.2, 7.2, -15.4), (25.0, 8.6, -11.6), 'wrap', ('y', 22.5, [22.4, 7.8, 3])).both((23.6, 7.5, -15.95), (24.6, 8.3, -15.2), 'glow', ('y', 22.5, [22.4, 7.8, 3]))
    s.both((13.4, 9.0, 3), (17.8, 9.6, 14), 'chit').both((13.2, 7.5, .6), (18.7, 8.1, 17.3), 'glow', k=2)
    for z in (0, 5, 10, 15): s.both((12.6, 9.8, z), (13.8, 12.6, z + 1.6), 'skin', ('z', -22.5, [13, 9.8, z + .8]))                                                     # (ribs, up out of its back)
    s.both((4.2, 5.8, 21.6), (7.4, 9.4, 25), 'vent').both((4.7, 6.3, 24.8), (6.9, 8.9, 25.8), 'core').both((13.6, 6.8, 16.6), (17.4, 8.8, 19.6), 'vent').both((14.2, 7.1, 19.4), (16.8, 8.5, 20.2), 'core')
    s.disc(3.2, 3.4, 4.6, 'plate_d', (8, 1)).disc(2.3, 2.6, 3.5, 'core', (8, 1)).box((7.3, 2.9, 12), (8.7, 4.6, 17), 'chit').both((9.6, 3.2, 9), (10.6, 4.6, 15), 'wrap')
    return s.e
def mothership(b):
    """a hive: tiers of it, towers grown up through, and the queen's own light below"""
    s = Ship(b); s.disc(18.5, 7.2, 9.6, 'plate').disc(19.0, 8.1, 8.7, 'glow', k=2).disc(15, 9.5, 11.4, 'plate_l').disc(11, 11.3, 13.4, 'plate_d').disc(11.4, 12.0, 12.5, 'glow', k=2).disc(7.4, 13.3, 16.2, 'skin').disc(5.2, 16.0, 18.6, 'plate_d')
    s.disc(15.6, 5.4, 7.3, 'plate_d').disc(11.4, 3.6, 5.5, 'vent').disc(7.6, 1.6, 3.7, 'plate').disc(5.2, .4, 1.8, 'core').box((7, -4.6, 7), (9, .6, 9), 'chit').box((7.4, -7.4, 7.4), (8.6, -4.5, 8.6), 'glow')
    s.box((3.4, 14.0, .1), (12.6, 15.4, 2.6), 'visor').box((6.6, 18.4, 6.6), (9.4, 22.4, 9.4), 'plate').box((7.2, 22.2, 7.2), (8.8, 24.4, 8.8), 'glow')
    for i, (x, z) in enumerate(((-2.6, 3), (-2.6, 13), (18.6, 3), (18.6, 13), (3, 18.6), (13, 18.6))): h = 15.5 + (i * 7) % 5; s.box((x - 1.3, 11, z - 1.3), (x + 1.3, h, z + 1.3), 'skin').box((x - .8, h - .1, z - .8), (x + .8, h + 1.2, z + .8), 'glow')
    for a in (0, 45, -45): s.box((7.1, 11.2, -7), (8.9, 12.1, 23), 'chit', ('y', a, [8, 11.6, 8]))
    s.both((12, 6.2, -14.5), (16, 9.2, -5), 'plate_l', ('y', 22.5, [14, 7.7, -5])).both((12.8, 6.9, -16), (15.2, 8.5, -14.2), 'glow', ('y', 22.5, [14, 7.7, -5])).box((5.4, 5.8, -13.4), (10.6, 8.8, -9), 'plate_d').box((6, 6.6, -14.2), (10, 8.0, -13.2), 'visor')
    for x, z in ((-3, -3), (19, -3), (-3, 19), (19, 19)): s.disc(2.3, 4.2, 5.5, 'node', (x, z))
    return s.e
def breaker(b):
    """7.2: the Siegebreaker, made for Axiom: a fist. Slabs of armor, a lance as long as it is, a lens that looks for him, and four claws to hold what it's shot"""
    s = Ship(b); s.box((-1, 6, -4), (17, 13, 20), 'plate').box((1, 12.9, -1), (15, 16, 17), 'plate_l').box((3, 15.9, 3), (13, 18.4, 14), 'plate_d').box((5, 18.2, 6), (11, 20, 12), 'skin')
    s.box((1, 3.6, -1), (15, 6.1, 18), 'plate_d').box((4, 1.6, 2), (12, 3.7, 14), 'vent').box((5.5, .6, 4), (10.5, 1.7, 9), 'core')
    s.box((6, 7.6, -15), (10, 11.4, -3.9), 'wrap').box((5.2, 6.8, -8), (10.8, 12.2, -5), 'plate_d').box((5.2, 6.8, -13), (10.8, 12.2, -11), 'plate_d').box((7, 8.6, -15.9), (9, 10.4, -14.9), 'glow')      # (the lance)
    s.box((3.4, 13.2, -1.8), (12.6, 15.2, -.9), 'visor').box((6.4, 16.2, 1.8), (9.6, 17.9, 3.1), 'node')
    s.both((17, 6.6, -2), (22, 13.4, 8), 'plate_l').both((21.9, 7.6, -.6), (24, 12.4, 6.4), 'plate_d').both((17.2, 7.4, 8), (21, 12.4, 18), 'plate').both((18, 8.4, -8), (21, 11.6, -1.9), 'wrap').both((18.7, 9.1, -9.4), (20.3, 10.9, -7.9), 'glow')      # (shoulders, a gun in each)
    s.both((16.9, 9.6, 1), (17.4, 10.4, 17), 'glow', k=2).both((13.2, 15.6, 13), (15, 20.4, 16.6), 'plate_d').both((13.5, 20.2, 13.4), (14.7, 21.2, 16.2), 'glow')
    for z0, z1 in ((-3, 1), (13, 17)):                                                                                                # (claws: down, and in)
        s.both((14.4, -1, z0), (17.4, 4, z1), 'plate_l').both((13.6, -5.6, z0 + .5), (16, -.8, z1 - .5), 'plate_d').both((12, -8, z0 + 1), (14.6, -5.2, z1 - 1), 'skin').both((11.2, -9.6, z0 + 1.4), (13, -7.6, z1 - 1.4), 'glow')
    s.both((3, 6.8, 19.8), (7, 12, 23), 'vent').both((3.6, 7.4, 22.8), (6.4, 11.4, 23.8), 'core'); return s.e
def harvester(b):
    """7.2: the Elite Vorn's own ship. It comes for your followers: a crown of plates, a cage hung under it, and four long arms with a light at the end of each"""
    s = Ship(b); s.disc(12, 8, 10.6, 'plate').disc(13, 8.7, 9.6, 'plate_d').disc(9, 10.5, 12.6, 'plate_l').disc(6, 12.5, 15, 'plate_d').disc(3.4, 14.9, 17, 'skin').box((5.4, 12.9, 1.7), (10.6, 14.6, 2.3), 'visor').box((6.6, 15.2, 4.2), (9.4, 16.8, 4.9), 'node')
    for x, z in ((-4.4, 6.6), (17.6, 6.6), (6.6, -4.4), (6.6, 17.6)): s.box((x, 9.4, z), (x + 2.8, 17.4, z + 2.8), 'plate_l').box((x + .6, 17.2, z + .6), (x + 2.2, 19.2, z + 2.2), 'glow')          # (the crown)
    s.disc(6.4, 6.6, 8.2, 'vent').box((4.4, 5.6, 4.4), (11.6, 6.8, 11.6), 'core')
    for x in (3.2, 12): [s.box((x, .6, z), (x + .8, 6.8, z + .8), 'plate_d') for z in (3.2, 12)]                                                       # (the cage)
    s.box((2.8, -.4, 2.8), (13.2, .8, 4.2), 'plate_d').box((2.8, -.4, 11.8), (13.2, .8, 13.2), 'plate_d').both((11.8, -.4, 4), (13.2, .8, 12), 'plate_d')
    for x0, x1 in ((-3.4, -.8), (16.8, 19.4)):
        for z0 in (-3.4, 16.8):
            i, j = (1 if x0 < 8 else -1), (1 if z0 < 8 else -1); s.box((x0, 4, z0), (x1, 9, z0 + 2.6), 'plate').box((x0 + .4 - i * .8, -2, z0 + .4 - j * .8), (x1 - .4 - i * .8, 4.2, z0 + 2.2 - j * .8), 'skin').box((x0 + .3 + i * -.2, -6.4, z0 + .3 + j * -.2), (x1 - .3 + i * -.2, -1.8, z0 + 2.3 + j * -.2), 'plate_d').box((x0 + .8 + i * .4, -8, z0 + .8 + j * .4), (x1 - .8 + i * .4, -6.2, z0 + 1.8 + j * .4), 'glow')
    return s.e
def mring(b):
    s = Ship(b); s.ring(23.6, 2.4, 7.4, 9.2, 'plate_d').ring(23.9, .5, 8.0, 8.6, 'glow', gap=.35, k=2)
    for a in (0, 90): s.box((7, 6.6, -16), (9, 10.2, -13), 'skin', ('y', a, [8, 8, 8]) if a else None)
    s.box((7, 6.6, 29), (9, 10.2, 32), 'skin').box((-16, 6.6, 7), (-13, 10.2, 9), 'skin').box((29, 6.6, 7), (32, 10.2, 9), 'skin')
    for p, q in (((7.4, 5.2, -15.4), (8.6, 6.8, -13.6)), ((7.4, 5.2, 29.6), (8.6, 6.8, 31.4)), ((-15.4, 5.2, 7.4), (-13.6, 6.8, 8.6)), ((29.6, 5.2, 7.4), (31.4, 6.8, 8.6))): s.box(p, q, 'glow')
    return s.e
def abductor(b):
    """a wide shell with four legs that shut round what's under it, and the eye that lifts"""
    s = Ship(b); s.disc(15, 8, 10.4, 'plate').disc(15.5, 8.8, 9.4, 'glow', k=2).disc(12, 10.3, 12, 'plate_l').disc(7.5, 11.9, 14.4, 'skin').disc(5.6, 14.3, 16.4, 'plate_d').box((2.6, 12.4, .2), (13.4, 14, 2.6), 'visor')
    s.disc(12.4, 6.6, 8.1, 'plate_d').disc(8.6, 5.2, 6.7, 'vent').disc(6, 4.4, 5.3, 'core')
    for x, z in ((-2.2, -2.2), (18.2, -2.2), (-2.2, 18.2), (18.2, 18.2)):
        sx, sz = (1 if x < 8 else -1), (1 if z < 8 else -1); s.box((x - 1.6, 1.8, z - 1.6), (x + 1.6, 9.2, z + 1.6), 'skin').box((x - sx * .5 - 1.3, -2.6, z - sz * .5 - 1.3), (x - sx * .5 + 1.3, 2.2, z - sz * .5 + 1.3), 'plate_l').box((x - .9, -5.4, z - .9), (x + .9, -2.4, z + .9), 'glow').box((x - 1.9, 4.6, z - 1.9), (x + 1.9, 5.6, z + 1.9), 'plate_d')
    for a in (0, 45, -45): s.box((7.2, 11.8, -4.4), (8.8, 12.7, 20.4), 'chit', ('y', a, [8, 12.2, 8]))
    s.both((9.8, 16.2, 6.4), (10.6, 20.6, 7.2), 'dark', ('z', -22.5, [10, 16.3, 6.8])).both((9.4, 20.4, 6.0), (11.0, 21.8, 7.6), 'glow', ('z', -22.5, [10, 16.3, 6.8]))
    return s.e


# ---- the Donadians'
def skimmer(d):
    s = Ship(d); s.disc(8.6, 7.2, 8.6, 'plate').disc(9.1, 7.6, 8.15, 'trim', k=1).disc(6.8, 8.5, 9.6, 'deck').disc(6.2, 6.2, 7.3, 'belly').disc(3.4, 5.6, 6.3, 'core')
    s.disc(4.2, 9.5, 11.8, 'dome').disc(3.2, 11.7, 13.0, 'dome').disc(1.0, 12.9, 13.7, 'lamp').disc(2.4, 9.55, 10.3, 'trim')
    for i in range(8): a = math.radians(i * 45 + 22.5); x, z = 8 + 8.0 * math.cos(a), 8 + 8.0 * math.sin(a); s.box((x - .75, 8.4, z - .75), (x + .75, 9.3, z + .75), 'lamp')
    s.box((5.9, 8.9, 12.6), (10.1, 9.75, 14.6), 'mark').box((7.3, 9.4, 13.8), (8.7, 12.4, 15.4), 'plate').box((7.3, 12.3, 13.9), (8.7, 13.1, 15.3), 'lamp')
    for x, z in ((3.6, 3.6), (12.4, 3.6), (8, 13.6)): s.box((x - .8, 5.0, z - .8), (x + .8, 6.6, z + .8), 'trim').box((x - .5, 4.5, z - .5), (x + .5, 5.1, z + .5), 'lamp')
    return s.e
def cruiser(d):
    s = Ship(d); s.disc(11.5, 7, 9, 'plate').disc(12, 7.7, 8.3, 'trim').disc(9, 8.9, 10.6, 'deck').disc(8.4, 5.6, 7.1, 'belly').disc(5, 4.6, 5.7, 'core').disc(5.8, 10.5, 13.4, 'dome').disc(4.4, 13.3, 15.2, 'dome').disc(1.4, 15.1, 16.4, 'lamp').disc(3.4, 10.6, 11.6, 'trim')
    s.both((19.6, 6.6, 4), (23.4, 9.8, 19), 'plate').both((20.1, 7.1, 3), (22.9, 9.3, 4.2), 'lamp').both((20.1, 7.1, 18.8), (22.9, 9.3, 20), 'core').both((19.4, 7.9, 7), (23.6, 8.5, 16), 'trim').both((17, 7.4, 9), (20, 8.8, 14), 'deck')      # (one to each side of it)
    s.box((5.2, 10.4, 14.6), (10.8, 11.2, 18.2), 'mark').box((7, 10.6, 17.2), (9, 15, 19.4), 'plate').box((6.8, 14.8, 17.0), (9.2, 15.8, 19.6), 'lamp')
    for i in range(8): a = math.radians(i * 45 + 22.5); x, z = 8 + 10.8 * math.cos(a), 8 + 10.8 * math.sin(a); s.box((x - .9, 8.8, z - .9), (x + .9, 9.8, z + .9), 'lamp')
    return s.e
def gunship(d):
    """7.2: what comes when Zib calls. A deck, flat, for whoever wants to stand on it (its top's the model's middle: body/Fleet), a pilot out in front, an engine to each side and a gun under each"""
    s = Ship(d); s.box((0, 5.6, 0), (16, 8, 16), 'deck').box((-.6, 6, -.6), (16.6, 7.5, 16.6), 'trim').box((1.4, 3.8, 1.4), (14.6, 5.7, 14.6), 'belly').box((5, 2.8, 5), (11, 4, 11), 'core')
    for x, z in ((-.5, -.5), (15.3, -.5), (-.5, 15.3), (15.3, 15.3)): s.box((x, 7.4, z), (x + 1.2, 9.3, z + 1.2), 'plate').box((x + .2, 9.2, z + .2), (x + 1, 9.8, z + 1), 'lamp')
    s.box((3.2, 4.6, -5.6), (12.8, 7.6, -.5), 'plate').box((4.4, 7.5, -4.8), (11.6, 10.2, -.9), 'dome').box((5.4, 10.1, -4), (10.6, 11.2, -1.7), 'dome').box((4.8, 5, -7.4), (11.2, 6.9, -5.5), 'trim').both((9.4, 5.4, -8), (10.6, 6.5, -7.3), 'lamp')
    s.both((17, 4.4, 2.4), (21, 7.7, 14.6), 'plate').both((17.6, 5, 1.2), (20.4, 7.1, 2.5), 'lamp').both((17.6, 5, 14.5), (20.4, 7.1, 16), 'core').both((16.5, 5.3, 5), (17.2, 6.9, 12), 'deck').both((16.9, 5.7, 5), (21.2, 6.4, 12), 'trim')
    s.both((18, 2.6, -2.4), (20, 4.5, 8), 'belly').both((18.4, 3, -3.4), (19.6, 4.1, -2.3), 'lamp').box((4.6, 5.2, 16.5), (11.4, 7.4, 19), 'plate').box((5.6, 5.6, 18.9), (10.4, 7, 19.8), 'core'); return s.e
def cring(d):
    s = Ship(d); s.ring(17.6, 1.7, 7.5, 8.7, 'trim').ring(17.9, .5, 7.8, 8.3, 'lamp', gap=.55)
    for p, q in (((7.2, 7, -10.4), (8.8, 9.3, -7.6)), ((7.2, 7, 23.6), (8.8, 9.3, 26.4)), ((-10.4, 7, 7.2), (-7.6, 9.3, 8.8)), ((23.6, 7, 7.2), (26.4, 9.3, 8.8))): s.box(p, q, 'plate')
    return s.e
def scrap(i, v):
    s = Ship(v); s.junk = True; a, b, c = ('plate', 'plate_l', 'skin') if v in ('hive',) else ('plate', 'deck', 'trim')
    if i == 1: s.box((3, 7, 4), (13, 8.4, 12), a, ('z', 22.5, [8, 8, 8])).box((9, 7.4, 2), (14, 8.2, 8), b).box((4, 8, 9), (7, 10, 12), c)
    elif i == 2: s.box((6.6, 2, 6.6), (9.4, 14, 9.4), c, ('x', 22.5, [8, 8, 8])).box((5.6, 11, 5.6), (10.4, 13, 10.4), a).box((7.2, 1, 7.2), (8.8, 3, 8.8), b)
    else: s.disc(5, 7.3, 8.6, b).box((8, 6.4, 1), (12, 9, 6), a, ('y', 45, [8, 8, 8]))
    return s.e


def apply(root):
    A = root + '/assets/bm/'; tx = textures(A); n = 0; todo = {}
    for b in ('hive', 'void', 'ember'): todo.update({f'ufo_vs_{b}': (b, scout(b)), f'ufo_vw_{b}': (b, warship(b)), f'ufo_va_{b}': (b, breaker(b)), f'ufo_ve_{b}': (b, harvester(b)), f'ufo_vm_{b}': (b, mothership(b)), f'ufo_vm_ring_{b}': (b, mring(b))})
    todo.update(ufo_vb_hive=('hive', abductor('hive')), ufo_vo_ember=('ember', mothership('ember')))
    for d in ('tide', 'sun', 'rose'): todo.update({f'ufo_ds_{d}': (d, skimmer(d)), f'ufo_dg_{d}': (d, gunship(d)), f'ufo_dc_{d}': (d, cruiser(d)), f'ufo_dc_ring_{d}': (d, cring(d))})
    for i in (1, 2, 3): todo[f'ufo_scrap{i}_v'] = ('hive', scrap(i, 'hive')); todo[f'ufo_scrap{i}_d'] = ('tide', scrap(i, 'tide'))
    for name, (b, els) in todo.items():
        for e in els: assert all(-16 <= q <= 32 for q in e['from'] + e['to']), (name, e['from'], e['to'])
        use = {f['texture'][1:] for e in els for f in e['faces'].values()}; miss = [k for k in use if f'{b}_{k}' not in tx]; assert not miss, (name, miss)
        t = {k: f'bm:block/ufo_{b}_{k}' for k in use}; t['particle'] = f'bm:block/ufo_{b}_plate'
        json.dump({'textures': t, 'elements': els, 'display': {'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}}}, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, open(A + f'items/{name}.json', 'w'), separators=(',', ':')); n += 1
    print('ufo_art:', n, 'models,', len(tx), 'textures')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
