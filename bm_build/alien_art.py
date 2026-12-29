"""5.0: WHAT THE VORN AND THE DONADIANS ARE MADE OF. (The owner: "The vorn/donadian themselves could also use a texture glow up, but their models are fine as is.") The same textures by name, four times as fine: the models lay them on by where a thing is
(a chest's front is 4.6-11.4 across, 4-11 down, of 16), so what's painted about the middle of the sheet is the middle of a chest. Vexis (vexis_art) has its own. apply(root) is run by gen_rp, after everything that writes those."""
import math, os, random, zlib
from PIL import Image
import matpaint as MP
from fits_art import Cloth, rgb

N = 64


def hide(base, seed, blot, k=1.0, vein=None, spots=0):
    """skin: a mottle, pores, a vein or two under it"""
    r = random.Random(zlib.crc32(seed.encode())); a, b = MP._val(r.randint(0, 999), 14), MP._val(r.randint(0, 999), 5); im = Image.new('RGBA', (N, N)); px = im.load(); c = rgb(base)
    for y in range(N):
        for x in range(N):
            v = (16 * a(x, y) + 9 * b(x, y)) * k + 7 - 13 * y / N + ((x * 7 + y * 13) % 5 == 0) * -5; m = max(0, min(1, (a(x + 31, y + 17) + .1) * 1.4)) * .35; q = [p + (t - p) * m + v for p, t in zip(c, rgb(blot))]; px[x, y] = tuple(int(max(0, min(255, p))) for p in q) + (255,)
    if vein:
        for _ in range(7):
            x, y, d = r.uniform(0, N), r.uniform(0, N), r.uniform(0, 6.3)
            for _i in range(r.randint(10, 26)):
                p = px[int(x) % N, int(y) % N]; px[int(x) % N, int(y) % N] = tuple(int(u + (w - u) * .42) for u, w in zip(p[:3], rgb(vein))) + (255,); d += r.uniform(-.5, .5); x += math.cos(d); y += math.sin(d)
    for _ in range(spots):                                     # (dapples, with a lit edge)
        x, y, w, h = r.randrange(N), r.randrange(N), r.randint(2, 6), r.randint(1, 3)
        for j in range(h + 1):
            for i in range(w):
                if (i in (0, w - 1)) and j in (0, h): continue
                p = px[(x + i) % N, (y + j) % N]; t = rgb(blot) if j < h else tuple(min(255, int(q * 1.16)) for q in p[:3]); px[(x + i) % N, (y + j) % N] = tuple(int(u + (g - u) * (.7 if j < h else .5)) for u, g in zip(p[:3], t)) + (255,)
    return im
def chitin(base, seed, lit):
    """overlapping plates, a shine along the edge of each"""
    c = Cloth(base, seed, 'none', 0)
    for y in range(N):
        for x in range(N):
            e = (y + 2.6 * math.sin((x % 16) / 16 * math.pi)) % 8; c.shade(x, y, 20 if e < 1 else 8 if e < 2 else -12 if e > 6.6 else 0); (x % 16 == 0) and c.shade(x, y, -10); (e < 1 and x % 16 in (6, 7, 8, 9)) and c.put(x, y, lit, 0, .35)
    return c.img()
def armor(base, seed, glow, edge):
    """black plate, jointed; breast, collar and belly cut to a chest; and the hive's stripe where it always was"""
    c = Cloth(base, seed, 'none', 0); r = c.r
    for y in range(N):
        for x in range(N): c.shade(x, y, 4 * math.sin((x + y) / 5) + (3 if (x + y) % 2 else -2))
    def line(pts, d=-26, u=16):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = int(max(abs(x1 - x0), abs(y1 - y0))) or 1
            for i in range(n + 1): x, y = x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n; c.shade(x, y, d); c.shade(x, y + 1, u)
    for sx in (0, 1):
        m = lambda x: 63 - x if sx else x
        line([(m(31), 15), (m(22), 17), (m(18), 22), (m(20), 26), (m(31), 27)]); line([(m(31), 34), (m(24), 35), (m(21), 40), (m(24), 44), (m(31), 45)]); line([(m(18), 14), (m(18), 46)], -18, 6); line([(m(4), 8), (m(14), 12), (m(14), 24), (m(4), 26)]); line([(m(4), 36), (m(14), 34), (m(14), 50), (m(4), 54)])
        for x, y in ((21, 19), (21, 24), (24, 42), (11, 14), (11, 22), (11, 38), (11, 48)): c.put(m(x), y, edge, 26); c.shade(m(x), y + 1, -26)
        for y in range(47, 60, 3): line([(m(20), y), (m(31), y + 1)], -16, 9)
        for i in range(5): c.put(m(26 - i), 20 + i // 2, edge, 8, .6)
    for y in range(8, 58): c.shade(31, y, -14); c.shade(32, y, 9)
    for y in range(26, 34):                                    # (the stripe: lit from inside, and what's by it lit a little too)
        for x in range(N):
            d = abs(y - 29.5)
            if d < 2: c.put(x, y, glow, 44 - d * 26 + (14 if (x // 3) % 3 == 0 else 0), 1)
            else: c.put(x, y, glow, 0, .30 if d < 3 else .14)
    for x in range(1, N, 8): [c.put(x, y, base, -14) for y in (28, 29, 30, 31)]
    return c.img()
def eye(c0, dark, lit, seed):
    """round and wet: a ring, a bright middle, facets"""
    im = Image.new('RGBA', (N, N)); px = im.load(); r = random.Random(seed)
    for y in range(N):
        for x in range(N):
            u, w = x % 16, y % 16; d = math.hypot(u - 7.5, w - 7.5) / 10.6; c = [a + (b - a) * min(1, d ** 2) for a, b in zip(rgb(c0), rgb(dark))]; v = 14 if (u // 4 + w // 4) % 2 else -8; g = max(0, 1 - math.hypot(u - 5, w - 4) / 3.4); px[x, y] = tuple(int(max(0, min(255, q + v + (l - q) * g))) for q, l in zip(c, rgb(lit))) + (255,)
    return im
def coat(base, seed, trim, metal, how):
    """a coat: seams, lapels, pockets, buttons; how: lab, coat, red or guard"""
    c = Cloth(base, seed, 'twill', 3)
    for y in range(8, 60): c.shade(31, y, -26); c.shade(32, y, 14)
    for sx in (0, 1):
        m = lambda x: 63 - x if sx else x
        if how != 'guard':
            for y in range(14, 28):
                x = 30 - (28 - y) * .55; [c.put(m(int(x) - i), y, trim, 8 if i == 0 else -4, .85) for i in range(4)]; c.shade(m(int(x) - 4), y, -26)
        for y in range(33, 41):                                # (a pocket, with a flap)
            for x in range(20, 28): (y in (33, 40) or x in (20, 27)) and c.shade(m(x), y, -24); y == 35 and c.shade(m(x), y, -20); y == 34 and c.shade(m(x), y, 14)
        for y in range(6, 60): y % 4 < 2 and c.put(m(17), y, trim, 0, .5)
        for x in range(2, 14): [c.put(m(x), y, trim, 10 if y == 47 else -8, .9) for y in (46, 47, 48)]
    if how == 'guard':
        for y in range(4, 52):
            for x in range(28, 36): c.put(x, y, trim, 16 if x in (28, 35) else (8 if (x + y) % 4 < 2 else -10))
            c.shade(27, y, -22); c.shade(36, y, -22)
        for y in (14, 28, 42):
            for sx in (-1, 1): [c.put(31.5 + sx * (5 + i), y + j - (i // 2), metal, 24 if j == 0 else -18) for i in range(7) for j in range(3)]
        for x in range(N): [c.put(x, y, '#141a30', -6 + (12 if y == 52 else 0)) for y in range(52, 60)]
        for x in range(27, 37): [c.put(x, y, metal, 22 if y in (52, 53) or x in (27, 28) else -16 if y == 59 else 4) for y in range(52, 60)]
        for x in range(30, 34): [c.put(x, y, '#141a30', 0) for y in range(54, 58)]
    else:
        for y in (30, 40, 50): [c.put(33 + i, y + j, metal, 28 if i + j == 0 else -10) for i in range(3) for j in range(3)]
    return c.img()


def apply(root):
    A = root + '/assets/bm/textures/block/'; T = {}
    T['vorn_skin'] = hide('#7c708f', 'vsk', '#564a6e', 1.0, '#93d49a', 16); T['vorn_dark'] = chitin('#2b2538', 'vdk', '#8a7ab0')
    T['vorn_armor'] = armor('#25272d', 'var', '#5cff70', '#6f7884'); T['vorn_armor_red'] = armor('#2c181b', 'vrd', '#ff4a3e', '#8a6460'); T['vorn_eye'] = eye('#a8ff9e', '#34d04a', '#ffffff', 7)
    T['adon_skin'] = hide('#35b4a8', 'dsk', '#1c7c80', .9, None, 34); T['adon_dark'] = hide('#17616a', 'ddk', '#0f4650', .9, None, 10); T['adon_muzzle'] = hide('#7edfce', 'dmz', '#b6f2e4', .7, None, 6); T['adon_tongue'] = hide('#e27a90', 'dtg', '#f2a0b0', .6)
    T['adon_eye'] = eye('#ff7a5c', '#d8281c', '#fff0e8', 9); T['adon_antenna'] = hide('#e6e6f0', 'dan', '#c4ccdc', .5); T['adon_disc'] = eye('#c4ff7a', '#4fae1c', '#fbfff0', 11)
    T['adon_coat'] = coat('#3b3444', 'dct', '#6a5f7c', '#d8b04a', 'coat'); T['adon_labcoat'] = coat('#e4e8ee', 'dlb', '#5ac8bc', '#8a94a4', 'lab'); T['adon_redcoat'] = coat('#7c1c28', 'drc', '#d8a84a', '#f0c860', 'red')
    for k, (b, t, m) in {'': ('#26325e', '#3cc8b8', '#ffd24a'), '_u1': ('#941c2c', '#3cc8b8', '#ffd24a'), '_u2': ('#295a2e', '#3cc8b8', '#ffd24a'), '_u3': ('#c8921e', '#fff0b0', '#fffbe0'), '_u4': ('#1c9ea6', '#dffcff', '#ffffff'), '_u5': ('#40343a', '#a89aa2', '#d8ccd2'), '_u6': ('#e04ab4', '#3cc8b8', '#ffd24a')}.items(): T['adon_trooper' + k] = coat(b, 'dtr' + k, t, m, 'guard')
    n = 0
    for k, im in T.items():
        if os.path.exists(A + k + '.png'): im.save(A + k + '.png'); n += 1
    print('alien_art:', n, 'textures')


if __name__ == '__main__': apply(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'))
