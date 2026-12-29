"""4.4b: AN OUTFIT FOR EACH SEASON. (The owner: "Please add summer, spring, autumn, and winter outfits for Emma, as well as a casual at-home outfit ... Celi should get similar outfit (minus winter, as that is her default outfit.) Same for
Queen Pearl and Ava ... Ensure accessories mesh well with these new outfits".) Each is a body and a pair of sleeves cut to their own (and, for shorts, a pair of short legs worn over theirs), so whatever's on their feet is still on their feet:
    bm:fit_<season>_<part>    instead of the part         bm:fitl_<season>_<leg>    over the leg
sp su au wi, and ho for at home. (Celi's and Ava's at-home clothes are relax_ and casual_, from before.) Nothing's thicker than what it's instead of, so that packs, scarves and charms sit where they always did. life/Outfits puts them on.
apply(root) is run by gen_rp after pajama_art, whose boxes these are.
(And then: "Emma's default outfit is very detailed and pretty. Please make sure her new seasonal outfits are up to par". So each has cloth of its own, painted as hers is - twill, knit or cable, with folds in it; pleats and gathers; a front of its
own, with its buttons and its embroidery; a pattern worked along the hem - and a skirt that flares as hers does, over lace.)"""
import copy, glob, json, math, os, random, re, zlib
from PIL import Image
import matpaint as MP
import pajama_art as P

# who: their own body, and arms, to go by; the skin's; {torso x0 x1 z0 z1}, its top, the waist, the hem, and half as wide and deep as the hem is; what of theirs stays on whatever they wear; and fork: how high their legs come up into it
WHO = {
    'emma':   dict(pre='em', fork=9.0, base='em', arms=('arm',), skin='em2_skin', t=(4.95, 11.05, 5.95, 10.05), top=19.6, waist=13.0, hem=6.5, w=5.3, d=4.5, keep=r'em2_(skin|brooch|gem)', leg='em'),
    'celi':   dict(pre='ce', fork=8.6, base='relax_ce', arms=('arm', 'fore'), skin='ce_skin', t=(4.85, 11.15, 5.85, 10.15), top=18.7, waist=11.8, hem=5.0, w=5.0, d=3.8, keep=r'ce_(skin|moon)', leg='ce'),
    'ava':    dict(pre='av', fork=1.0, base='casual_av', arms=('arm', 'fore'), skin='av_skin', t=(4.7, 11.3, 5.65, 10.3), top=18.35, waist=8.7, hem=1.0, w=4.9, d=3.9, keep=r'av_(skin|violet|gold)', leg='av'),
    'leo':    dict(pre='le', fork=8.0, base='relax_le', arms=('arm',), skin='le_skin', t=(4.3, 11.7, 5.7, 10.3), top=19.0, waist=8.6, hem=4.4, w=4.5, d=3.3, keep=r'le_skin', leg='le'),
    'pearlq': dict(pre='pq', fork=8.9, base='pq', arms=('arm', 'fore'), skin='pq_skin', t=(4.75, 11.25, 5.65, 10.35), top=18.2, waist=9.1, hem=2.6, w=4.7, d=3.6, keep=r'pq_(skin|pearl)', leg='pq'),
}

rgb = MP.rgb
PIC = {k: v.split('|') for k, v in {
    'flame': '...#...|..##...|..##.#.|.##o##.|##ooo#.|#ooooo#|.#ooo#.', 'chorus': '..#.#..|.#o#o#.|..#o#..|#..#..#|.#.#.#.|..###..|...#...', 'eye': '.......|..###..|.#####.|##ooo##|.#####.|..###..|.......', 'crown': '#..#..#|#..#..#|##.#.##|#######|#o#o#o#|#######|.......',
    'crystal': '...#...|..##...|.#oo#..|.#oo#.#|##oo###|#ooo#o#|.#####.', 'pick': '.####..|#...##.|....###|...#..#|..#...#|.#.....|#......', 'lamp': '..###..|..#.#..|.#####.|.#ooo#.|.#ooo#.|.#####.|..###..',
    'soul': '..###..|.#####.|.#o#o#.|.#####.|..###..|..#.#..|.#...#.', 'coin': '..###..|.#ooo#.|#oo#oo#|#oo#oo#|#oo#oo#|.#ooo#.|..###..', 'key': '.###...|#...#..|#...###|.###..#|......#|.......|.......',   # (a thing worked in thread: # its color, o the second, . nothing)
    'blossom': '..#.#..|.##.##.|..#o#..|##ooo##|.#.o.#.|..#.#..|.......', 'daisy': '..#.#..|.#.#.#.|..###..|##.o.##|..###..|.#.#.#.|..#.#..', 'sunflower': '..#.#..|.#####.|##ooo##|.#ooo#.|##ooo##|.#####.|..#.#..',
    'leaf': '...#...|.#.#.#.|.#####.|#######|..###..|...o...|...o...', 'flake': '...#...|.#.#.#.|..###..|###.###|..###..|.#.#.#.|...#...', 'star': '...#...|...#...|#######|.##o##.|..###..|.##.##.|.#...#.',
    'moon': '..###..|.##....|##.....|##...o.|##.....|.##...#|..####.', 'wisteria': '.#####.|.#o#o#.|..###..|..#o#..|...#...|...o...|.......', 'sun': '#..#..#|.#.#.#.|..ooo..|##ooo##|..ooo..|.#.#.#.|#..#..#', 'anchor': '..###..|..#.#..|...#...|.#####.|#..#..#|##.#.##|..###..',
    'fish': '.......|.##...#|####.##|#o#####|####.##|.##...#|.......', 'shell': '..###..|.#o#o#.|#o#o#o#|#o#o#o#|.#o#o#.|..###..|..###..', 'heart': '.##.##.|#######|#######|.#####.|..###..|...#...|.......'}.items()}


class Cloth:
    """64 by 64, painted over and over, as light falls on it"""
    def __init__(s, base, seed, weave='twill', folds=3, n=64):
        s.n = n; s.b = rgb(base); s.r = random.Random(zlib.crc32(seed.encode())); s.px = [[None] * n for _ in range(n)]; soft = MP._val(s.r.randint(0, 999), 10)
        cut = [(s.r.uniform(4, n - 4), s.r.uniform(1.5, 4), s.r.uniform(0, 6.3), s.r.uniform(.5, 1)) for _ in range(folds)]
        for y in range(n):
            for x in range(n):
                v = 9 * soft(x, y) + 7 - 13 * y / n
                if weave == 'twill': v += (5, 1, -4, -1)[(x + y) % 4]
                elif weave == 'knit': v += (8, 1, -10, 2)[x % 4] + (5 if (y + (x % 4 in (1, 2))) % 3 == 0 else -3)
                elif weave == 'cable':
                    c = x % 16; v += (5, -5)[x % 2] * .6 + (3 if y % 2 else -3)
                    if 3 <= c <= 12: q = math.sin((y / 10) * math.pi + (0 if c < 8 else math.pi)); d = abs(c - 7.5 - 3 * q); e = abs(c - 7.5 + 3 * q); v += 16 - 7 * min(d, e) if min(d, e) < 3 else -14
                elif weave == 'satin': v += 9 * math.sin((x + y * .6) / 5) + (2 if (x + y) % 2 else -2)
                for fx, wd, ph, k in cut:                       # (a fold: a dark line, a light one by it)
                    q = x - fx - 1.4 * math.sin(y / 9 + ph); v += -20 * k if 0 <= q < 1 else 13 * k if -1 <= q < 0 else -8 * k if 1 <= q < wd else 0
                s.px[y][x] = s.lit(s.b, v)
    def lit(s, c, v):
        """(a shadow's a little bluer, a light a little warmer)"""
        return tuple(max(0, min(255, int(q + v * m))) for q, m in zip(c, (1.08, 1, .82) if v < 0 else (1, .97, .85)))
    def put(s, x, y, c, v=0, k=1.0):
        x, y = int(x) % s.n, int(y)
        if 0 <= y < s.n: o = s.px[y][x]; c = s.lit(rgb(c) if isinstance(c, str) else c, v); s.px[y][x] = tuple(int(a + (b - a) * k) for a, b in zip(o, c))
    def shade(s, x, y, v):
        x = int(x) % s.n; y = int(y)
        if 0 <= y < s.n: s.px[y][x] = s.lit(s.px[y][x], v)
    def pic(s, name, x, y, c, c2=None, big=1):
        for j, row in enumerate(PIC[name]):
            for i, q in enumerate(row):
                if q == '.': continue
                for u in range(big):
                    for w in range(big): s.put(x + i * big + u, y + j * big + w, c if q == '#' else c2 or c, 8 if (i + j) % 2 else -6)
                if j + 1 < len(PIC[name]) and PIC[name][j + 1][i] == '.': s.shade(x + i * big, y + (j + 1) * big, -14)
    def stripes(s, c, every, wide):
        for y in range(s.n):
            for x in range(s.n):
                if x % every < wide: s.put(x, y, c, 3 if (x + y) % 2 else -5, .85)
    def plaid(s, c1, c2, n=16):
        for y in range(s.n):
            for x in range(s.n):
                a, b = 2 <= x % n < 7, 2 <= y % n < 7
                if a: s.put(x, y, c1, 0, .5)
                if b: s.put(x, y, c1, 0, .5)
                if x % n == 11 or y % n == 11: s.put(x, y, c2, 0, .8)
    def gingham(s, c, n=8):
        for y in range(s.n):
            for x in range(s.n):
                k = (x % n < n // 2) + (y % n < n // 2)
                if k: s.put(x, y, c, 3 if (x + y) % 2 else -3, .42 * k)
    def pleats(s, n=8, deep=1.0):
        for y in range(s.n):
            for x in range(s.n): c = x % n; s.shade(x, y, deep * (-26 if c == 0 else 16 if c == 1 else 9 if c == 2 else -10 * (c - 4) / (n - 4) if c > 4 else 0))
    def gathers(s):
        """drawn in at the waist: many at the top, and they open out"""
        for g in range(13):
            x = g * 5 + s.r.uniform(-1, 1); l = s.r.uniform(18, 56)
            for y in range(int(l)): q = x + 1.2 * math.sin(y / 11 + g); k = 1 - y / l; s.shade(q, y, -24 * k); s.shade(q - 1, y, 15 * k); s.shade(q + 1, y, -9 * k)
    def band(s, y, h, c, thread=None, how='zig'):
        for j in range(h):
            for x in range(s.n): s.put(x, y + j, c, (9 if j == 0 else -14 if j == h - 1 else 0) + (3 if (x + j) % 2 else -3))
        if thread:
            for x in range(s.n):
                if how == 'zig': s.put(x, y + h // 2 + (abs(x % 6 - 3) - 1), thread)
                elif how == 'dot' and x % 4 < 2: s.put(x, y + h // 2, thread); s.put(x, y + h // 2 - 1, thread, 8)
                elif how == 'cross' and (x % 6) in (0, 1, 2): s.put(x, y + h // 2 - 1 + x % 6, thread); s.put(x, y + h // 2 + 1 - x % 6, thread)
                elif how == 'wave': s.put(x, y + h / 2 + 1.4 * math.sin(x / 32 * 2 * math.pi * 4), thread)
        for x in range(s.n): s.shade(x, y + h, -16)
    def vine(s, y, c, c2, pic, leaf='#6fae6a', gap=16):
        """a stem along it, that goes up and down, with something on every turn"""
        for x in range(s.n): s.put(x, y + 3 + 2.4 * math.sin(x / gap * 2 * math.pi), leaf, -6)
        for i in range(s.n // gap):
            s.pic(pic, i * gap + 1, y - 2, c, c2)
            for dx, dy in ((10, 5), (11, 4), (12, 5), (13, 1), (14, 0), (14, 2)): s.put(i * gap + dx, y + dy, leaf, 8)
    def down(s, c, start=.15, k=.9):
        """it turns into another color on the way down"""
        for y in range(s.n):
            q = max(0, (y / s.n - start) / (1 - start)) * k
            for x in range(s.n): o = s.px[y][x]; b = rgb(c); s.px[y][x] = tuple(int(a + (e - a) * q + s.r.randint(-2, 2)) for a, e in zip(o, b)); s.px[y][x] = tuple(max(0, min(255, v)) for v in s.px[y][x])
    def cracks(s, c, hot, many=9, up=44):
        """something hot inside it, coming up from the hem"""
        for i in range(many):
            x, y = i * s.n / many + s.r.uniform(0, 5), s.n - 1; l = s.r.uniform(up * .4, up)
            for j in range(int(l)):
                k = 1 - j / l; s.put(x, y - j, hot if k > .45 else c, 20 * k); s.shade(x - 1, y - j, 26 * k); s.shade(x + 1, y - j, -22)
                if k > .5 and s.r.random() < .4: s.put(x + 1, y - j, c)
                x += s.r.choice((-1, -1, 0, 0, 0, 1, 1))
                if s.r.random() < .08: [s.put(x + q * s.r.choice((1, 1.5)), y - j - q // 2, c, -10) for q in range(5)]
    def stars(s, many=60, cs=('#ffffff', '#cfe4ff', '#ffd9f4')):
        for _ in range(many): x, y, c = s.r.randrange(s.n), s.r.randrange(s.n), s.r.choice(cs); s.put(x, y, c); (s.r.random() < .16) and [s.put(x + a, y + b, c, -50) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
    def torn(s, c, y=52):
        for x in range(s.n): e = y + 5 * math.sin(x * .9) + s.r.uniform(-4, 4); [s.put(x, q, c, -14 + s.r.randint(-5, 5)) for q in range(int(e), s.n)]; s.shade(x, int(e) - 1, 18)
    def chains(s, y, c='#9aa0a8'):
        for x in range(s.n): j = x % 8; (j in (0, 1, 2, 3)) and [s.put(x, y + q, c, 16 if q == 0 else -20) for q in (0, 3)]; (j in (0, 3)) and [s.put(x, y + q, c) for q in (1, 2)]; (j in (4, 5, 6, 7)) and s.put(x, y + 1, c, -8); s.shade(x, y + 5, -12)
    def scallop(s, y, c, n=8):
        """lace: round edges with holes in it, over the hem"""
        for x in range(s.n):
            e = 3 + 3 * math.sin((x % n + .5) / n * math.pi)
            for j in range(int(e) + 1): s.put(x, y + j, c, -12 if j == int(e) else -26 if j == 2 and x % n in (3, 4) else 4)
            s.shade(x, y + int(e) + 1, -18)
    def img(s):
        im = Image.new('RGBA', (s.n, s.n)); [im.putpixel((x, y), s.px[y][x] + (255,)) for y in range(s.n) for x in range(s.n)]; return im


def lace(c, seed):
    k = Cloth(c, seed, 'twill', 0)
    for y in range(64):
        for x in range(64):
            if y % 16 in (4, 5) and x % 8 in (2, 3) or y % 16 in (11, 12) and x % 8 in (6, 7): k.shade(x, y, -44)
            elif (x % 8 - 3.5) ** 2 + (y % 16 - 8) ** 2 < 5: k.shade(x, y, 12)
            if y % 16 == 15: k.shade(x, y, -26 if x % 8 in (0, 7) else 8)
    return k
def fur(c, seed):
    k = Cloth(c, seed, 'none', 0)
    for _ in range(620): x, y, l, v = k.r.randrange(64), k.r.randrange(64), k.r.randint(2, 5), k.r.choice((-22, -14, 12, 16)); [k.shade(x + (j // 2), (y + j) % 64, v) for j in range(l)]
    return k


def front(k, trim, how, metal='#f0c04a', pic=None, c=None, c2=None):
    """what's down the front of it: b buttons, p a placket with frills, z a zip, l a lapel, n nothing"""
    if 'p' in how:
        for y in range(64):
            for x in range(26, 38): k.put(x, y, trim, (-16 if x in (26, 37) else 9 if x in (28, 35) else 0) + (5 if (x + y // 2) % 3 == 0 else -4))
            if y % 5 == 0: k.shade(26, y, -20); k.shade(37, y, -20)
    if 'z' in how:
        for y in range(64): [k.put(x, y, '#d8d8e4' if (y // 2) % 2 == (x == 32) else '#8a8a9c') for x in (31, 32)]; k.shade(30, y, -18); k.shade(33, y, -18)
    if 'l' in how:                                             # (one side lies over the other)
        for y in range(64): x = 40 if y > 18 else 40 - (18 - y); k.put(x, y, k.b, -30); k.put(x - 1, y, k.b, 18); k.shade(x + 1, y, -16)
    if 'b' in how or 'd' in how:
        for y in range(8, 64, 13):
            for bx in ((31,) if 'b' in how else (24, 37)):
                for j in range(4):
                    for i in range(4):
                        if (i in (0, 3)) and (j in (0, 3)): continue
                        k.put(bx - 1 + i, y + j, metal, 26 if (i, j) in ((1, 1), (1, 0)) else -26 if j == 3 or i == 3 else 0)
                k.shade(bx + 1, y + 4, -20)
    if pic: k.pic(pic, 40, 20, c, c2)
    return k


def paint(who, s):
    """{front, top (its sides, its back, its sleeves), skirt, lace or fur}: what each is"""
    T = lambda c, w='twill', f=3: Cloth(c, who + s + 't', w, f); FR = lambda c, w='twill', f=2: Cloth(c, who + s + 'f', w, f); K = lambda c, w='twill', f=0: Cloth(c, who + s + 's', w, f); id = who + s
    if id == 'emmasp':                                         # a blossom dress, and lace
        t = T('#ffdfea'); [t.pic('blossom', x, y, '#f58ab5', '#fff2a8') for x, y in ((6, 8), (40, 4), (22, 26), (50, 34), (4, 44), (34, 50))]
        f = FR('#ffdfea'); front(f, '#ffffff', 'p', '#f58ab5'); [f.pic('blossom', x, y, '#f58ab5', '#fff2a8') for x, y in ((8, 24), (47, 20), (12, 46), (46, 46))]; f.band(56, 5, '#ffffff', '#f58ab5', 'zig')
        k = K('#ffcfe0'); k.gathers(); [k.pic('blossom', x, y, '#f478aa', '#fff2a8') for x, y in ((8, 10), (36, 16), (54, 6), (22, 26), (48, 30))]; k.vine(42, '#ee5f98', '#ffe88a', 'blossom'); k.scallop(56, '#ffffff'); return f, t, k, lace('#ffffff', id)
    if id == 'emmasu':                                         # a gingham pinafore over a white blouse, sunflowers on it
        t = T('#fffaf0'); t.band(52, 6, '#ffd34d', '#ffffff', 'dot'); f = FR('#ffd95e'); f.gingham('#ffffff'); f.pic('sunflower', 25, 26, '#ff9d1e', '#7a4a22', 2); f.band(56, 6, '#ffffff', '#ffb52e', 'zig')
        k = K('#ffd95e'); k.gingham('#ffffff'); k.gathers(); k.band(37, 14, '#fffaf0'); k.vine(41, '#ffae22', '#7a4a22', 'sunflower', '#5f9e4e'); k.scallop(55, '#ffffff'); return f, t, k, lace('#ffffff', id)
    if id == 'emmaau':                                         # a cream jumper, leaves round the yoke; a plaid skirt
        t = T('#f4e7d0', 'knit', 1); t.band(6, 11, '#c65f34'); [t.pic('leaf', x, 8, '#ffd98a', '#7a3a20') for x in range(2, 64, 11)]; f = FR('#f4e7d0', 'cable', 0); f.band(6, 11, '#c65f34'); [f.pic('leaf', x, 8, '#ffd98a', '#7a3a20') for x in range(2, 64, 11)]
        k = K('#a8472a'); k.plaid('#5a2a22', '#ffd27a'); k.pleats(8, 1.1); k.band(52, 3, '#ffd27a'); k.band(57, 7, '#5a2a22', '#ffd27a', 'cross'); return f, t, k, Cloth('#7a4a2c', id, 'twill', 0)
    if id == 'emmawi':                                         # a coat, all snowflakes, and white fur
        t = T('#6fa8e2'); [t.pic('flake', x, y, '#eaf5ff') for x, y in ((8, 12), (42, 8), (24, 32), (50, 42), (6, 50))]; f = FR('#6fa8e2'); front(f, '#ffffff', 'ld', '#f4f8ff', 'flake', '#ffffff'); f.pic('flake', 8, 38, '#ffffff'); f.band(57, 5, '#3f6db8', '#eaf5ff', 'zig')
        k = K('#5c93d4'); k.pleats(16, .8); k.vine(34, '#ffffff', '#bfe0ff', 'flake', '#cfe6ff'); [k.pic('flake', x, y, '#dcefff') for x, y in ((4, 8), (24, 16), (46, 6))]; k.band(50, 3, '#ffffff'); return f, t, k, fur('#f8fbff', id)
    if id == 'emmaho':                                         # a big soft hoodie
        t = T('#c4adf0', 'knit', 2); f = FR('#c4adf0', 'knit', 1); f.pic('star', 25, 14, '#fff2b0', '#ffffff', 2)
        for y in range(40, 58):
            for x in (14 + max(0, 46 - y), 49 - max(0, 46 - y)): f.put(x, y, '#8f76c8'); f.shade(x + 1, y, 14)
        for x in range(20, 44): f.put(x, 40, '#8f76c8'); f.put(x, 57, '#8f76c8')
        for y in range(0, 16): f.put(25, y, '#ffffff', -4 * (y % 2)); f.put(39, y, '#ffffff', -4 * (y % 2))
        k = K('#8a83a6', 'knit'); k.band(56, 6, '#e9e2ff', '#8f76c8', 'dot'); return f, t, k, Cloth('#e9e2ff', id, 'knit', 0)
    if id == 'celisp':                                         # lilac, and the moon going round the hem
        t = T('#d3c0f4'); [t.pic('star', x, y, '#fff6c8', '#ffffff') for x, y in ((8, 10), (42, 18), (20, 42), (50, 48))]; f = FR('#d3c0f4'); f.band(8, 4, '#8a6fd0', '#fff6c8', 'dot'); f.pic('star', 10, 22, '#fff6c8', '#ffffff'); f.pic('star', 46, 34, '#fff6c8', '#ffffff')
        for y in range(12, 64): f.put(31, y, '#8a6fd0', 4); f.put(32, y, '#8a6fd0', -8); [f.put(31 + (y % 8) * q, y, '#fff6c8') for q in (-1, 1) if y % 8 < 4]
        k = K('#a88ce2'); k.gathers(); [k.pic('star', x, y, '#e6dafc', '#ffffff') for x, y in ((6, 8), (30, 14), (52, 6))]; k.band(34, 17, '#6a4fb4'); [k.pic('moon' if i % 2 else 'star', 2 + i * 11, 39, '#fff0b0', '#ffffff') for i in range(6)]; k.band(33, 2, '#fff0b0'); k.band(51, 2, '#fff0b0'); k.scallop(56, '#f4eeff'); return f, t, k, lace('#f4eeff', id)
    if id == 'celisu':
        t = T('#eef8ff'); t.band(48, 3, '#3f8fd0'); t.band(54, 5, '#3f8fd0'); f = FR('#eef8ff'); f.band(30, 4, '#8cc8f0'); f.band(36, 6, '#4f9bd9', '#ffffff', 'wave'); f.band(44, 9, '#2f6fae', '#bfe4ff', 'wave'); f.pic('sun', 40, 10, '#ffc93c', '#ffe58a')
        k = K('#2f5f9e'); [k.put(x, y, '#ffd98a') for x in (10, 53) for y in range(0, 64, 1) if y % 3]; k.band(54, 7, '#eef8ff', '#4f9bd9', 'zig'); return f, t, k, Cloth('#eef8ff', id, 'twill', 0)
    if id == 'celiau':                                         # a field jacket, brass, and leaves
        t = T('#76804a'); f = FR('#76804a'); front(f, '#5c6438', 'lb', '#e8b84a')
        for bx in (6, 44):
            for x in range(bx, bx + 14): f.put(x, 34, '#4c532e'); f.put(x, 38, '#4c532e'); f.put(x, 50, '#4c532e')
            for y in range(34, 51): f.put(bx, y, '#4c532e'); f.put(bx + 13, y, '#4c532e')
            f.put(bx + 6, 37, '#e8b84a', 20); f.put(bx + 7, 37, '#e8b84a')
        f.pic('leaf', 8, 16, '#e08a3a', '#8a4a20'); k = K('#c98a35'); k.pleats(8, .9); k.vine(38, '#8a3f1e', '#ffd98a', 'leaf', '#7a5a2a'); k.band(52, 3, '#ffd98a'); k.band(57, 6, '#7a4220', '#ffd98a', 'cross'); return f, t, k, Cloth('#6b4326', id, 'twill', 0)
    if id == 'avasp':                                          # a tea dress, wisteria
        t = T('#ddd0f7', 'satin', 2); [t.pic('wisteria', x, y, '#a278dc', '#7a4fc0') for x, y in ((8, 8), (40, 16), (20, 36), (50, 46))]; f = FR('#ddd0f7', 'satin', 1); front(f, '#ffffff', 'p', '#a278dc'); [f.pic('wisteria', x, y, '#a278dc', '#7a4fc0') for x, y in ((10, 14), (46, 14), (10, 36), (46, 36))]; f.band(56, 5, '#7a4fc0', '#ffffff', 'dot')
        k = K('#cdbbf2', 'satin'); k.gathers(); [k.pic('wisteria', x, y, '#a278dc', '#7a4fc0') for x, y in ((6, 6), (28, 12), (50, 4), (16, 24), (42, 26))]; k.vine(40, '#8f5fd0', '#ffffff', 'wisteria', '#7fae7a'); k.scallop(56, '#ffffff'); return f, t, k, lace('#ffffff', id)
    if id == 'avasu':                                          # white, and gold
        t = T('#fffcf0', 'satin', 3); f = FR('#fffcf0', 'satin', 4); f.band(2, 5, '#e8b93a', '#fff6d0', 'zig'); f.pic('sun', 25, 14, '#e8b93a', '#ffe07a', 2); f.band(56, 6, '#e8b93a', '#fff6d0', 'dot')
        k = K('#fffcf0', 'satin'); k.gathers(); k.band(34, 2, '#e8b93a'); [k.pic('sun', 1 + i * 11, 39, '#e8b93a', '#ffe07a') for i in range(6)]; k.band(49, 2, '#e8b93a'); k.band(56, 7, '#e8b93a', '#fff6d0', 'cross'); return f, t, k, Cloth('#eec24a', id, 'satin', 0)
    if id == 'avaau':                                          # a burgundy cardigan, a blouse in it, a plaid skirt
        t = T('#7f2f40', 'knit', 1); f = FR('#7f2f40', 'knit', 0)
        for y in range(34):
            for x in range(32 - (34 - y) // 2, 33 + (34 - y) // 2): f.put(x, y, '#fbf3e0', (-14 if abs(x - 32) >= (34 - y) // 2 - 1 else 6 if x % 4 == 0 else 0))
        [f.put(x, y, '#e8b84a', 14 if x == 31 else -10) for y in range(38, 62, 8) for x in (31, 32) for _ in (0,)]; [f.put(x, y + 1, '#e8b84a', -16) for y in range(38, 62, 8) for x in (31, 32)]; f.pic('leaf', 8, 34, '#e8b84a', '#c9762e'); f.band(58, 5, '#5e1f2e')
        k = K('#cfa56c'); k.plaid('#7f2f40', '#fff3d6'); k.pleats(8, 1.1); k.band(56, 7, '#7f2f40', '#e8b84a', 'zig'); return f, t, k, Cloth('#5e1f2e', id, 'knit', 0)
    if id == 'avawi':                                          # midnight, silver, fur
        t = T('#2c4678', 'satin', 2); [t.pic('flake', x, y, '#a9c8ee') for x, y in ((8, 10), (44, 26), (20, 44))]; f = FR('#2c4678', 'satin', 1); front(f, '#dfeaf8', 'ld', '#e6eefb', 'flake', '#e6f1ff'); f.pic('flake', 8, 24, '#e6f1ff'); f.band(56, 6, '#dfeaf8', '#2c4678', 'zig')
        k = K('#2c4678', 'satin'); k.pleats(16, .8); [k.pic('flake', x, y, '#8fb4e2') for x, y in ((4, 6), (26, 14), (48, 4))]; k.vine(34, '#eaf4ff', '#8fb4e2', 'flake', '#c2d6ee'); k.band(50, 3, '#dfeaf8'); return f, t, k, fur('#f1f7ff', id)
    if id == 'pearlqsp':                                       # coral over sea green, and shells
        t = T('#ff9f8c'); f = FR('#ff9f8c'); front(f, '#fff4e8', 'pb', '#fff4e8'); f.pic('shell', 9, 20, '#ffe3c8', '#ff7f6a'); f.band(56, 5, '#fff4e8', '#3fbfa0', 'wave')
        k = K('#86dfc6'); k.gathers()
        for y in range(0, 36):
            for x in range(64): q = ((x + 4 * (y // 6 % 2)) % 8 - 3.5) ** 2 + (y % 6) ** 2; k.shade(x, y, -16 if 14 < q < 21 else 0)
        k.vine(41, '#ff8f7c', '#fff4e8', 'shell', '#4fae98'); k.scallop(56, '#fff4e8'); return f, t, k, lace('#fff4e8', id)
    if id == 'pearlqsu':
        t = T('#effcff', f=1); t.stripes('#37b3cc', 12, 5); f = FR('#effcff', f=1); f.stripes('#37b3cc', 12, 5); f.band(0, 6, '#ff6a58', '#ffffff', 'dot'); f.band(56, 7, '#ff6a58'); k = K('#1f95ae'); [k.put(x, y, '#ffd98a') for x in (8, 55) for y in range(64) if y % 3]; k.band(54, 8, '#ffe9b8', '#1f95ae', 'wave'); return f, t, k, Cloth('#f0d48a', id, 'cable', 0)
    if id == 'pearlqau':                                       # a fisherman's jumper
        t = T('#1f7d86', 'cable', 0); f = FR('#1f7d86', 'cable', 0); f.band(6, 11, '#ffdf9a'); [f.pic('anchor', x, 8, '#1f5f70') for x in range(2, 64, 11)]; k = K('#c55c2c'); k.pleats(8, .8); k.vine(36, '#ffdf9a', '#ffffff', 'shell', '#ffb45e'); k.band(51, 4, '#ffdf9a', '#a0441e', 'wave'); k.band(58, 6, '#1f7d86'); return f, t, k, Cloth('#175f68', id, 'knit', 0)
    if id == 'pearlqwi':                                       # a pea coat, brass anchors
        t = T('#fff3de'); f = FR('#fff3de'); front(f, '#8fd8c4', 'ld', '#e8b43a', 'anchor', '#3fa58c'); f.band(57, 5, '#8fd8c4', '#ffffff', 'zig'); k = K('#fbead0'); k.pleats(16, .8); k.vine(34, '#3fa58c', '#ff8f7c', 'shell', '#8fd8c4'); k.band(50, 4, '#8fd8c4', '#ffffff', 'wave'); return f, t, k, fur('#e4fbf4', id)
    t = T('#ffb560', 'knit', 1); f = FR('#ffb560', 'knit', 0); f.pic('fish', 18, 22, '#fff6e6', '#2f8f9e', 4); k = K('#2a8a9a', 'knit'); k.band(54, 7, '#fff6e6', '#ff8a4a', 'wave'); return f, t, k, Cloth('#fff6e6', id, 'knit', 0)      # (her own at home)


# the places you only get to by going there: bm.. the Nether, the End, the Hollow Throne, a heist. {above, how it's woven, below, how, its picture and that's colors, trim, what's in the trim, how it ends, the front}
def themed(who, s):
    id = who + s; T = lambda c, w='twill', f=3: Cloth(c, id + 't', w, f); FR = lambda c, w='twill', f=2: Cloth(c, id + 'f', w, f); K = lambda c, w='twill', f=0: Cloth(c, id + 's', w, f); O = lambda c, w='twill', f=1, n='x': Cloth(c, id + n, w, f); r = {}
    if s == 'ne':
        c0, c1, hot, trim, pic, lace_ = {'emma': ('#43303a', '#ff7a1f', '#ffe27a', '#e8542a', 'flame', '#d8402a'), 'celi': ('#2b313d', '#25b7cc', '#c8fbff', '#58dbe6', 'soul', '#8feaf0'), 'ava': ('#2b2630', '#d99a2a', '#ffe9a0', '#e8b93a', 'crown', '#e8b93a'), 'pearlq': ('#8f2036', '#ff9a3c', '#ffe08a', '#ffb45e', 'flame', '#ffb866'), 'leo': ('#352f36', '#ff6a1f', '#ffd76a', '#b8322a', 'flame', '#8a2a24')}[who]
        t = T(c0, 'satin' if who == 'ava' else 'twill'); t.cracks(c1, hot, 5, 26); f = FR(c0, 'satin' if who == 'ava' else 'twill'); f.band(7, 5, trim, hot, 'zig'); f.pic(pic, 25, 18, c1, hot, 2); [f.pic(pic, x, 40, c1, hot) for x in (8, 48)]; f.band(57, 5, trim, c0, 'cross')
        k = K(c0, 'satin' if who == 'ava' else 'twill'); k.gathers(); k.down({'emma': '#a8281a', 'celi': '#12586a', 'ava': '#4a3420', 'pearlq': '#4a0f22', 'leo': '#6a1f1a'}[who], .3, .8); k.cracks(c1, hot, 10, 40); [k.pic(pic, 3 + i * 16, 30, trim, hot) for i in range(4)]; k.band(57, 6, trim, hot, 'zig')
        r = dict(f=f, t=t, s=k, l=Cloth(lace_, id, 'satin', 0) if who in ('ava', 'leo') else lace(lace_, id))
    elif s == 'en':
        c0, low, c1, c2, pic, tr = {'emma': ('#2c1a58', '#7a3cc0', '#ffe9ff', '#ff9df0', 'star', '#ead6ff'), 'celi': ('#7d5488', '#3f2c62', '#ece6ae', '#fffbd8', 'eye', '#ece6ae'), 'ava': ('#f1ebc0', '#d9c0ee', '#9a55c8', '#e4b8ff', 'chorus', '#a868d4'), 'pearlq': ('#12393e', '#0c1c2c', '#35d8b4', '#d0fff0', 'eye', '#5ae8c8'), 'leo': ('#3a3454', '#241e3a', '#e8dcff', '#c98aff', 'eye', '#b9b2cc')}[who]
        t = T(c0, 'satin' if who in ('emma', 'ava') else 'twill'); f = FR(c0, 'satin' if who in ('emma', 'ava') else 'twill')
        if who in ('emma', 'pearlq', 'leo'): t.stars(34, (c1, c2)); f.stars(30, (c1, c2))
        else: [t.pic(pic, x, y, c1, c2) for x, y in ((8, 10), (42, 26), (22, 44))]
        f.band(6, 6, c1 if who == 'celi' else low, c2, 'dot'); f.pic(pic, 25, 18, c1, c2, 2); f.band(56, 6, low, c1, 'wave')
        k = K(c0, 'satin' if who in ('emma', 'ava') else 'twill'); k.gathers(); k.down(low, .1, .95); who != 'ava' and k.stars(70, (c1, c2, '#ffffff')); k.vine(38, c1, c2, 'chorus' if who in ('emma', 'ava') else pic, '#c9a8e8' if who != 'pearlq' else '#2a9a88'); k.scallop(56, tr); r = dict(f=f, t=t, s=k, l=lace(tr, id))
    elif s == 'hl':
        c0, c1, c2, met, tr = {'emma': ('#343a42', '#3fd0c8', '#d8fffb', '#d8b04a', '#9fb4b6'), 'celi': ('#22313d', '#2ff0e0', '#dffffb', '#b8c4cc', '#6fa6b0'), 'ava': ('#23262b', '#c8a24a', '#fff0b8', '#c8a24a', '#a4aaa6'), 'pearlq': ('#1c3c40', '#46d8c0', '#f4fff8', '#d8b04a', '#8fc4bc'), 'leo': ('#30343c', '#38c8c0', '#d8fffb', '#c8a24a', '#7a828a')}[who]
        t = T(c0); t.stars(26, (c1, '#1a6a70')); f = FR(c0); f.pic('crown', 25, 12, met, c1, 2); f.chains(34, '#8a9098'); f.chains(44, '#8a9098'); [f.put(x, y, c1, 10) for x in (12, 51) for y in range(4, 60) if (y // 3) % 2]
        k = K(c0); k.pleats(16, .8); k.stars(70, (c1, '#1f7a80', c2)); [k.pic('soul' if i % 2 else 'crown', 4 + i * 16, 32, c1 if i % 2 else met, c2) for i in range(4)]; k.chains(24, '#8a9098'); k.band(43, 3, met); k.torn('#14181d', 54); r = dict(f=f, t=t, s=k, l=lace(tr, id) if who != 'leo' else Cloth(met, id, 'satin', 0))
    elif s == 'cv':                                            # (4.4f: down a cave. "What about caving outfits for low y-levels? For Emma, Celi, Pearl, Ava?": tough cloth, patched at the elbow, and what each likes best of what's down there)
        c0, below, c1, c2, pic, tr, low = {'emma': ('#efe0c4', '#6b4a3a', '#a56ae0', '#f0d8ff', 'crystal', '#8a5ac8', '#4a3a6a'), 'celi': ('#3d5160', '#2f3a44', '#58c8e8', '#e2fbff', 'pick', '#ffb347', '#232c34'), 'ava': ('#23414a', '#2c3338', '#38d8c8', '#dafff8', 'lamp', '#d8b04a', '#141c22'), 'pearlq': ('#8fd2c4', '#7a4636', '#f08a4a', '#ffe2b0', 'lamp', '#c8563e', '#4a2a24')}[who]
        t = T(c0, 'twill', 3); f = FR(c0, 'twill', 2)
        if who == 'emma': [q.plaid('#d0b088', '#a56ae0') for q in (t, f)]
        if who == 'ava': t.stars(30, (c1, c2, '#2a8a88')); f.stars(26, (c1, c2, '#2a8a88'))
        for y in range(26, 42):                                # (an elbow patch, sewn round)
            for x in range(20, 40): t.put(x, y, below, 0); (y in (27, 40) or x in (21, 38)) and (x + y) % 3 and t.put(x, y, tr, 12)
        front(f, tr, 'b', tr); f.pic(pic, 8, 16, c1, c2, 2); [[f.put(x, y, below, -4) for x in range(42, 57)] for y in range(16, 30)]; [f.put(x, 19, tr, 8) for x in range(42, 57)]; [f.put(x, y, tr, 0, .8) for x in (42, 56) for y in range(16, 30) if y % 2]; f.pic('leaf' if who == 'pearlq' else 'star', 46, 21, c2, c1); f.band(56, 7, below, tr, 'dot')
        k = K(below, 'twill', 3); who in ('emma', 'ava') and k.gathers(); k.down(low, .4, .7)
        [k.pic(pic if i % 2 else 'crystal', 4 + i * 16, 28 + 5 * (i % 2), c1, c2) for i in range(4)]; k.stars(26, (c1, c2)); [k.put(x, y, tr, 0, .9) for y in (45, 48) for x in range(64) if x % 4 < 2]; k.band(55, 8, low, c1, 'zig'); r = dict(f=f, t=t, s=k, l=Cloth(tr, id, 'knit', 0) if who != 'emma' else lace('#e8d8ff', id))
    else:                                                      # a job: dark, quiet, and each its own kind of thief
        if who == 'emma': t = T('#2a2a34', 'knit', 1); f = FR('#2a2a34', 'knit', 0); t.band(20, 4, '#ff4fa0'); f.band(20, 4, '#ff4fa0'); f.pic('heart', 41, 32, '#ff4fa0', '#ffffff'); k = K('#2a2a34'); k.pleats(8, .9); k.band(44, 3, '#ff4fa0'); k.band(50, 2, '#ff4fa0'); k.band(57, 6, '#16161c', '#ffd24a', 'dot'); l = Cloth('#3c3c48', id, 'knit', 0)
        elif who == 'celi': t = T('#1f2c48'); f = FR('#1f2c48'); front(f, '#4a78b8', 'z'); [f.band(y, 3, '#0f1626') for y in (18, 34)]; [[f.put(x + i, y + j, '#33456a', 10 if j == 0 else -8) for i in range(11) for j in range(9)] for x, y in ((8, 40), (45, 40))]; f.pic('moon', 44, 6, '#ffe58a', '#ffffff'); k = K('#272d3c'); [k.put(x, y, '#5a6a8a') for x in (10, 53) for y in range(64) if y % 3]; k.band(54, 6, '#0f1626', '#4a78b8', 'dot'); l = Cloth('#4a4238', id, 'twill', 0)
        elif who == 'ava': t = T('#1a181f', 'satin', 3); t.stars(40, ('#ffd76a', '#fff2c0')); f = FR('#1a181f', 'satin', 3); f.stars(60, ('#ffd76a', '#fff2c0')); f.band(0, 5, '#e8b93a', '#fff6d0', 'zig'); k = K('#1a181f', 'satin'); k.gathers(); k.stars(120, ('#ffd76a', '#fff2c0', '#e8b93a')); k.down('#4a3a18', .5, .7); k.vine(38, '#e8b93a', '#fff2c0', 'coin', '#b8902a'); k.band(57, 7, '#e8b93a', '#1a181f', 'cross'); l = Cloth('#e8b93a', id, 'satin', 0)
        elif who == 'pearlq':
            t = T('#f4f2ec', f=1); f = FR('#f4f2ec', f=1)
            for q in (t, f):
                for y in range(64):
                    if y % 14 < 7: [q.put(x, y, '#22222a', 3 if (x + y) % 2 else -4) for x in range(64)]
            f.pic('key', 42, 10, '#ffd24a', '#fff2c0'); k = K('#26262e'); k.band(55, 7, '#d63a3a', '#ffffff', 'dot'); [k.put(x, y, '#ffd24a') for x in (8, 55) for y in range(64) if y % 4 == 0]; l = Cloth('#d63a3a', id, 'knit', 0)
        else:
            t = T('#24242c'); f = FR('#24242c', f=0)
            for y in range(46):
                h = (46 - y) // 3
                for x in range(32 - h, 33 + h): f.put(x, y, '#f6f4ee', -16 if abs(x - 32) >= h - 1 else 3)
                [f.put(x, y, '#3a3a46', 10) for x in (31 - h, 30 - h, 33 + h, 34 + h)]
                w = 1 + (y > 4) + (y > 24) - (y < 3); [f.put(x, y, '#b8242e', 10 if x == 31 else -10 if x > 32 else 0) for x in range(32 - w, 32 + w)]
            [f.put(31 + i, y + j, '#e8b93a', 20 if i + j == 0 else -10) for y in (48, 56) for i in range(3) for j in range(3)]; [f.put(x, 26 + j, '#f6f4ee', -4 * j) for x in range(44, 53) for j in range(3)]; k = K('#24242c'); k.band(58, 6, '#1a1a20'); l = Cloth('#f6f4ee', id, 'twill', 0)
        r = dict(f=f, t=t, s=k, l=l)
    if who == 'leo':
        p, b, c = {'ne': ('#2a2329', '#3a2a26', '#8a1f1c'), 'en': ('#2a2440', '#4a4460', '#6f6a88'), 'hl': ('#23272e', '#3a3f46', '#123238'), 'he': ('#24242c', '#17171c', '#24242c')}[s]; r['p'] = O(p, 'twill', 2, 'p'); r['b'] = O(b, 'twill', 1, 'b'); r['b'].band(34, 3, {'ne': '#d99a2a', 'en': '#c9b8f0', 'hl': '#c8a24a', 'he': '#2c2c34'}[s]); k = O(c, 'twill', 4, 'c'); s == 'ne' and (k.cracks('#ff7a1f', '#ffe27a', 9, 36), k.pic('flame', 21, 14, '#ffb03a', '#ffe9a0', 3)); s == 'en' and (k.stars(90, ('#e8dcff', '#c98aff')), k.pic('eye', 21, 14, '#c98aff', '#f4e8ff', 3)); s == 'hl' and (k.pic('crown', 21, 14, '#c8a24a', '#38e0d8', 3), k.stars(50, ('#38c8c0', '#1f7a80')), k.torn('#0c1a1e', 50)); r['c'] = k
    return r


# sleeves (none, puff, short, long), below (skirt, shorts), the neck (round, collar, roll, open, hood), and the rest: sash (and its bow), belt, coat, bib, straps, petti (lace under the hem), cuffs
FITS = {('emma', 'sp'): ('puff', 'skirt', 'collar', ('sash', 'petti')), ('emma', 'su'): ('puff', 'skirt', 'collar', ('bib', 'sash', 'petti')), ('emma', 'au'): ('long', 'skirt', 'roll', ('belt',)), ('emma', 'wi'): ('long', 'skirt', 'fur', ('coat', 'belt')), ('emma', 'ho'): ('long', 'shorts', 'hood', ()),
    ('celi', 'sp'): ('puff', 'skirt', 'open', ('petti',)), ('celi', 'su'): ('short', 'shorts', 'round', ()), ('celi', 'au'): ('long', 'skirt', 'collar', ('belt',)),
    ('ava', 'sp'): ('puff', 'skirt', 'collar', ('sash', 'petti')), ('ava', 'su'): ('none', 'skirt', 'open', ('straps', 'belt')), ('ava', 'au'): ('long', 'skirt', 'open', ()), ('ava', 'wi'): ('long', 'skirt', 'fur', ('coat', 'belt')),
    ('pearlq', 'sp'): ('puff', 'skirt', 'collar', ('sash', 'petti')), ('pearlq', 'su'): ('none', 'shorts', 'open', ('straps', 'belt')), ('pearlq', 'au'): ('long', 'skirt', 'roll', ()), ('pearlq', 'wi'): ('long', 'skirt', 'fur', ('coat', 'belt')), ('pearlq', 'ho'): ('short', 'shorts', 'round', ()),
    ('emma', 'ne'): ('puff', 'skirt', 'collar', ('sash', 'petti')), ('celi', 'ne'): ('long', 'skirt', 'open', ('belt', 'petti')), ('ava', 'ne'): ('long', 'skirt', 'open', ('belt',)), ('pearlq', 'ne'): ('puff', 'skirt', 'open', ('sash', 'petti')), ('leo', 'ne'): ('long', 'tunic', 'roll', ('belt', 'cape')),
    ('emma', 'cv'): ('long', 'skirt', 'collar', ('belt', 'bib', 'petti')), ('celi', 'cv'): ('long', 'shorts', 'roll', ('belt', 'straps')), ('ava', 'cv'): ('long', 'skirt', 'collar', ('belt',)), ('pearlq', 'cv'): ('long', 'skirt', 'collar', ('belt', 'bib', 'petti')),
    ('emma', 'en'): ('puff', 'skirt', 'open', ('sash', 'petti')), ('celi', 'en'): ('long', 'skirt', 'collar', ('belt',)), ('ava', 'en'): ('long', 'skirt', 'collar', ('sash', 'petti')), ('pearlq', 'en'): ('puff', 'skirt', 'open', ('belt', 'petti')), ('leo', 'en'): ('long', 'tunic', 'roll', ('belt', 'cape')),
    ('emma', 'hl'): ('long', 'skirt', 'collar', ('belt', 'petti')), ('celi', 'hl'): ('long', 'skirt', 'roll', ('belt',)), ('ava', 'hl'): ('long', 'skirt', 'collar', ('petti',)), ('pearlq', 'hl'): ('long', 'skirt', 'open', ('belt', 'petti')), ('leo', 'hl'): ('long', 'tunic', 'roll', ('belt', 'cape')),
    ('emma', 'he'): ('long', 'skirt', 'roll', ('belt',)), ('celi', 'he'): ('long', 'shorts', 'roll', ('belt',)), ('ava', 'he'): ('none', 'skirt', 'open', ('straps',)), ('pearlq', 'he'): ('long', 'shorts', 'roll', ('belt',)), ('leo', 'he'): ('long', 'suit', 'collar0', ())}


def box(a, b, cloth='t', rot=None, v=None, u=None):
    """cloth: f the front, t the top, s the skirt, l the lace, sk skin. v: from which height of the cloth to which (0-16): a hem's at the bottom of it"""
    a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]; d = [q - p for p, q in zip(a, b)]; sd = zlib.crc32(repr(a).encode())
    def uv(w, h):
        if cloth == 'l': w, h = min(16, w * 2.0), min(4, max(1, h * 1.6)); o = sd % 3 * 4; return [0, o, w, o + h]
        if v: return [0, v[0], 16, v[1]] if w > 1 else [0, v[0], max(1, w * 2), v[1]]
        return [0, 0, 16, 16] if cloth in ('f', 't') and h > 3 else [sd % 5, sd % 7, min(16, sd % 5 + max(1, w * 2)), min(16, sd % 7 + max(1, h * 2))]
    D = {'up': (d[0], d[2]), 'down': (d[0], d[2]), 'north': (d[0], d[1]), 'south': (d[0], d[1]), 'east': (d[2], d[1]), 'west': (d[2], d[1])}; e = {'from': a, 'to': b, 'faces': {}}
    for f, q in D.items(): e['faces'][f] = {'uv': [round(x, 3) for x in ([2, 1, 14, 3] if f in ('up', 'down') and cloth != 'l' else uv(*q))], 'texture': '#' + ('t' if cloth == 'f' and f != 'north' else cloth)}
    if rot: e['rotation'] = {'origin': [round(q, 3) for q in rot[2]], 'axis': rot[0], 'angle': rot[1]}
    return e


def tuck(els, n=.011):
    """(two that end at the same height flicker: each a hair further out than the one before it)"""
    for i, e in enumerate(els):
        for k in range(3): e['from'][k] = round(e['from'][k] - n * (i % 6), 3); e['to'][k] = round(e['to'][k] + n * (i % 6), 3)
    return els


def flare(y1, y0, rx, rz, cloth, v, out=0.0):
    """four panels hung round it, each tipped out at the bottom, as Emma's own skirt has"""
    h = y1 - y0; g = .42 if h > 2 else -.1; rx += out; rz += out; th = .7; W, Dp = rx + g, rz + g
    return [box((8 - W, y0, 8 - rz), (8 + W, y1 + .15, 8 - rz + th), cloth, ('x', 22.5, (8, y1, 8 - rz)), v), box((8 - W, y0, 8 + rz - th), (8 + W, y1 + .15, 8 + rz), cloth, ('x', -22.5, (8, y1, 8 + rz)), v),
            box((8 + rx - th, y0, 8 - Dp), (8 + rx, y1 + .15, 8 + Dp), cloth, ('z', 22.5, (8 + rx, y1, 8)), v), box((8 - rx, y0, 8 - Dp), (8 - rx + th, y1 + .15, 8 + Dp), cloth, ('z', -22.5, (8 - rx, y1, 8)), v)]


def body(w, fit):
    sleeve, low, neck, more = fit; x0, x1, z0, z1 = w['t']; top, waist, hem = w['top'], w['waist'], w['hem']; o = []; mid = 8; hx, hz = (x1 - x0) / 2, (z1 - z0) / 2; chest = top - 1.5 if 'straps' in more else top
    if 'bib' in more:                                          # (a pinafore's: the blouse, and the bib and its straps over it)
        o += [box((x0, waist - .1, z0), (x1, chest, z1), 't'), box((mid - 2.1, waist, z0 - .16), (mid + 2.1, chest - 1.5, z0 + .05), 'f')] + [box((mid + sg * 2.0 - .45, chest - 1.6, z0 - .14), (mid + sg * 2.0 + .45, top + .14, z1 + .14), 's', v=(1, 3)) for sg in (-1, 1)]
        o += [box((mid + sg * 2.45 + (0 if sg > 0 else -.55), chest - 2.4, z0 - .3), (mid + sg * 2.45 + (.55 if sg > 0 else 0), top + .3, z1 + .25), 'l') for sg in (-1, 1)]
    else: o.append(box((x0, waist - .1, z0), (x1, chest, z1), 'f'))
    if 'straps' in more: o += [box((mid + sg * 2.1 - .5, chest - .2, z0 - .05), (mid + sg * 2.1 + .5, top + .12, z1 + .05), 'l') for sg in (-1, 1)]
    if neck == 'collar':
        for sg in (-1, 1): a, b = sorted((mid + sg * .12, mid + sg * 2.35)); o.append(box((a, top - 1.15, z0 - .26), (b, top + .22, z0 + .3), 'l', ('z', 12 * sg, (mid + sg, top, z0)))); o.append(box((mid + sg * 1.5, top - .25, z0 + .1), (mid + sg * 2.5, top + .3, z1 + .1), 'l'))
        o += [box((mid - 2.4, top - .7, z1 - .1), (mid + 2.4, top + .3, z1 + .26), 'l'), box((mid - .85, top - 1.0, z0 - .42), (mid - .1, top - .35, z0 - .2), 's', ('z', 12, (mid, top - .7, z0)), (1, 3)), box((mid + .1, top - 1.0, z0 - .42), (mid + .85, top - .35, z0 - .2), 's', ('z', -12, (mid, top - .7, z0)), (1, 3)), box((mid - .22, top - .95, z0 - .48), (mid + .22, top - .42, z0 - .2), 's', None, (3, 4))]
    elif neck == 'roll': o += [box((mid - 1.5, top - .2, mid - 1.5), (mid + 1.5, top + .55, mid + 1.5), 'l'), box((mid - 1.62, top + .3, mid - 1.62), (mid + 1.62, top + 1.05, mid + 1.62), 't')]
    elif neck == 'round': o.append(box((mid - 1.75, top - .1, mid - 1.7), (mid + 1.75, top + .28, mid + 1.7), 'l'))
    elif neck == 'fur': o += [box((mid - 2.6, top - .6, z0 - .32), (mid + 2.6, top + .55, z0 + .6), 'l'), box((mid - 2.7, top - .5, z0 + .2), (mid - 1.4, top + .6, z1 + .2), 'l'), box((mid + 1.4, top - .5, z0 + .2), (mid + 2.7, top + .6, z1 + .2), 'l'), box((mid - 2.6, top - .8, z1 - .5), (mid + 2.6, top + .7, z1 + .42), 'l')]
    elif neck == 'hood': o += [box((mid - 2.2, top - .3, z0 + .2), (mid - 1.3, top + .55, z1), 't'), box((mid + 1.3, top - .3, z0 + .2), (mid + 2.2, top + .55, z1), 't'), box((mid - 2.4, top - 1.6, z1 - .3), (mid + 2.4, top + .7, z1 + .5), 't'), box((mid - 1.7, top - .9, z1 + .3), (mid + 1.7, top + .3, z1 + .72), 'l')]
    elif 'straps' not in more: o += [box((mid - 1.5, top - 1.2, z0 - .06), (mid + 1.5, top + .06, z0 + .1), 'sk'), box((mid - 1.8, top - 1.45, z0 - .14), (mid + 1.8, top - 1.05, z0 + .08), 'l'), box((mid - 1.85, top - 1.2, z0 - .12), (mid - 1.45, top + .16, z0 + .3), 'l'), box((mid + 1.45, top - 1.2, z0 - .12), (mid + 1.85, top + .16, z0 + .3), 'l')]
    if low == 'skirt':
        L = waist - hem; a, b = waist + .1, waist - L * .24; c = waist - L * .46; rx1, rz1 = hx + .28, hz + .3; rx2, rz2 = hx + (w['w'] - hx) * .55, hz + (w['d'] - hz) * .55
        o += [box((8 - rx1, b, 8 - rz1), (8 + rx1, a, 8 + rz1), 's', None, (0, 4)), box((8 - rx2, c, 8 - rz2), (8 + rx2, b + .1, 8 + rz2), 's', None, (3.6, 7.4))] + flare(c + .1, hem, rx2 + .1, rz2 + .1, 's', (7.4, 16))
        q = hem + 1.5; w1, d1 = rx2 + (c - q) * .41 - .35, rz2 + (c - q) * .41 - .35; o.append(box((8 - w1, q, 8 - d1), (8 + w1, q + .3, 8 + d1), 'l'))      # (4.5: lined: lying down with a book it was hollow from behind)
        if 'petti' in more: o += flare(c - .2, hem - .75, rx2 - .25, rz2 - .25, 'l', None)
        if 'coat' in more: o += [q for q in flare(hem + 1.15, hem - .15, rx2 + (c - hem - 1.1) * .41 + .12, rz2 + (c - hem - 1.1) * .41 + .12, 'l', None)] + [box((8 - .55, hem + .9, 8 - rz2 - (c - hem) * .41 - .1), (8 + .55, c + .2, 8 - rz2 - (c - hem) * .41 + .5), 'l', ('x', 22.5, (8, c, 8 - rz2 - .1)))][:0]
    elif low in ('tunic', 'suit'):                             # (Leo: a tunic to the thigh, or the skirts of a jacket; and the seat of his trousers)
        o.append(box((x0 + .25, 6.3, z0 + .25), (x1 - .25, waist + .1, z1 - .25), 'p'))
        if low == 'tunic': o += [box((x0 - .1, waist - 2.0, z0 - .1), (x1 + .1, waist + .1, z1 + .1), 's', None, (2, 7)), box((x0 - .5, hem - .2, z0 - .5), (x1 + .5, waist - 1.9, z1 + .5), 's', None, (7, 16)), box((x0 - .58, hem - .4, z0 - .58), (x1 + .58, hem + .1, z1 + .58), 'l')]
        else: o += [box((x0 - .06, waist - 1.7, z0 - .06), (x1 + .06, waist + .1, z1 + .06), 's', None, (2, 16)), box((mid + .8, top - 1.0, z0 - .16), (mid + 1.9, top + .3, z0 + .5), 'l'), box((mid - 1.9, top - 1.0, z0 - .16), (mid - .8, top + .3, z0 + .5), 'l'), box((mid - 2.0, top - .4, z1 - .4), (mid + 2.0, top + .35, z1 + .1), 'l')]
    else: o += [box((x0 + .04, waist - 2.4, z0 + .04), (x1 - .04, waist + .15, z1 - .04), 's', None, (0, 5)), box((8 - 3.02, w['fork'] - 1.3, 8 - 1.5), (8 + 3.02, waist - 2.0, 8 + 1.5), 's', None, (4, 8)), box((x0 - .06, waist - .25, z0 - .06), (x1 + .06, waist + .3, z1 + .06), 'l')]
    if 'belt' in more: o += [box((x0 - .34, waist - .3, z0 - .36), (x1 + .34, waist + .62, z1 + .36), 'l' if 'coat' not in more else 't'), box((mid - .75, waist - .42, z0 - .56), (mid + .75, waist + .74, z0 - .3), 'g'), box((mid - .38, waist - .1, z0 - .62), (mid + .38, waist + .42, z0 - .5), 'l' if 'coat' not in more else 't')]
    if 'sash' in more:
        o.append(box((x0 - .3, waist - .25, z0 - .32), (x1 + .3, waist + .65, z1 + .32), 's', None, (1, 3)))
        for sg in (-1, 1): a, b = sorted((mid + sg * .2, mid + sg * 2.2)); o += [box((a, waist - .35, z1 + .25), (b, waist + 1.0, z1 + .75), 's', ('z', 16 * sg, (mid, waist + .3, z1)), (1, 4)), box((mid + sg * .9 - .5, waist - 3.0, z1 + .3), (mid + sg * .9 + .5, waist + .1, z1 + .55), 's', ('z', 11 * sg, (mid, waist, z1)), (1, 6))]
        o.append(box((mid - .4, waist - .1, z1 + .3), (mid + .4, waist + .75, z1 + .9), 'l'))
    return tuck(o)


def shoulder(part, y0, y1, r=1.0, cloth='t'):
    """4.4f, the owner: "Emma's arms/shoulder disconnect from her upper body in some outfits": hers hang well out from her, and a sleeve as wide as her arm left air between. In as far as her bodice, whichever way the arm goes"""
    return box((6.0, y0, 8 - r), (8.6, y1, 8 + r), cloth) if part[-1] == 'r' else box((7.4, y0, 8 - r), (10.0, y1, 8 + r), cloth)


BALL = {'ce': (2.55, 1.0), 'av': (1.75, .95), 'pq': (1.75, .95)}
def ball(pre, part):
    """(and the others': what turns in the shoulder, with the arm out to the side)"""
    d, r = BALL[pre]; return box((8 - d, 8 - r, 8 - r), (8.6, 8 + r * .75, 8 + r), 't') if part[-1] == 'r' else box((7.4, 8 - r, 8 - r), (8 + d, 8 + r * .75, 8 + r), 't')


def arm(w, part, els, fit):
    """what's theirs, bare; and the sleeve over as much of it as there is: a puff (full, and drawn in to a band), a short one, or down to a cuff"""
    sleeve, _, _, more = fit; furry = 'coat' in more
    if w['pre'] == 'le':                                       # (box for box what his own shirt has, with the sleeve let down to the wrist, and gloves for some)
        o = []
        for e in els:
            n = next(iter(P.tex(w['m'], e)), ''); hand = 'skin' in n and max(e['to'][i] - e['from'][i] for i in range(3)) < 3; q = copy.deepcopy(e); d = .16 if n in ('relax_wave', 'relax_loafer') else .05 if hand else .1
            q['from'] = [v - d for v in q['from']]; q['to'] = [v + d for v in q['to']]; q['faces'] = box(q['from'], q['to'], ('sk' if w['bare'] else 'b') if hand else 'l' if n == 'relax_loafer' or n == 'relax_wave' and not w['bare'] else 't')['faces']; o.append(q)
        return o
    if w['pre'] == 'em':
        o = [box((7.05, -1.4, 7.05), (8.95, 8.3, 8.95), 'sk')]
        if sleeve in ('puff', 'short'): o += [box((6.7, 5.5, 6.7), (9.3, 8.35, 9.3)), box((6.95, 5.1, 6.95), (9.05, 8.7, 9.05)), box((6.8, 4.75, 6.8), (9.2, 5.45, 9.2), 'l'), shoulder(part, 5.6, 8.42, 1.12)]
        elif sleeve == 'long': o += [box((6.9, .4, 6.9), (9.1, 8.5, 9.1)), box((6.72, -.1, 6.72), (9.28, 1.1 if furry else .7, 9.28), 'l'), shoulder(part, 5.3, 8.36, 1.02)]
        return tuck(o)
    big = max(els, key=lambda e: (e['to'][0] - e['from'][0]) * (e['to'][1] - e['from'][1]) * (e['to'][2] - e['from'][2])); lo, hi = big['from'], big['to']; o = []; turn = {k: copy.deepcopy(big[k]) for k in ('rotation',) if k in big}
    for e in els:                                              # (skin, whatever it's made of)
        q = copy.deepcopy(e); [f.update(texture='#sk') for f in q['faces'].values()]
        if e is big or 'skin' in next(iter(P.tex(w['m'], e)), ''): o.append(q)
    upper = part[:3] == 'arm'
    if not (sleeve == 'long' or sleeve != 'none' and upper): return o
    ax = max(range(3), key=lambda i: hi[i] - lo[i]); g = .16
    if upper: o.append(ball(w['pre'], part))
    def add(p, q, c='t'): e = box(p, q, c); e.update(copy.deepcopy(turn)); o.append(e)
    a, b = [v - g for v in lo], [v + g for v in hi]
    add(a, b)
    if sleeve == 'puff': m0 = [v - .5 for v in lo]; m1 = [v + .5 for v in hi]; m0[ax] = lo[ax] + .9; m1[ax] = hi[ax] - .35; add(m0, m1)
    if sleeve != 'long' or not upper: c0, c1 = [v - g - .16 for v in lo], [v + g + .16 for v in hi]; c1[ax] = c0[ax] + (1.25 if furry else .85); add(c0, c1, 'l')      # (at the end nearer the hand: that's the low one)
    return o


def apply(root):
    A = root + '/assets/bm/'; n = 0; rd = lambda q: json.load(open(A + f'models/item/{q}.json')); have = lambda q: os.path.exists(A + f'models/item/{q}.json')
    for f in glob.glob(A + 'textures/block/fit_*.png'): os.remove(f)
    for f in glob.glob(A + 'items/fit*.json') + glob.glob(A + 'models/item/fit*.json'):
        if re.match(r'fitl?_(sp|su|au|wi|ho|ne|en|hl|he|cv)_', os.path.basename(f)): os.remove(f)
    def save(name, m, els, tx):
        nonlocal n
        used = {f['texture'][1:] for e in els for f in e['faces'].values()}; t = {k: v for k, v in {**m['textures'], **tx}.items() if k in used}; t['particle'] = tx['t']
        json.dump({**{k: v for k, v in m.items() if k not in ('elements', 'textures')}, 'textures': t, 'elements': els}, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, open(A + f'items/{name}.json', 'w'), separators=(',', ':')); n += 1
    for (who, s), fit in FITS.items():
        w = dict(WHO[who]); tx = {'sk': f"bm:block/{w['skin']}"}
        for k, c in (themed(who, s) if s in ('ne', 'en', 'hl', 'he', 'cv') else dict(zip('ftsl', paint(who, s)))).items(): c.img().save(A + f'textures/block/fit_{who}_{s}_{k}.png'); tx[k] = f'bm:block/fit_{who}_{s}_{k}'
        tx['g'] = 'bm:block/av_gold'; pre = w['pre']; m = rd(w['base'] + '_body'); keep = [copy.deepcopy(e) for e in m['elements'] if all(re.match(w['keep'], t) for t in P.tex(m, e))]
        if 'straps' not in fit[3]: keep = [e for e in keep if not (w['skin'] in P.tex(m, e) and e['to'][1] <= w['top'] + .4)]      # (a neckline's skin, that this one covers)
        save(f'fit_{s}_{pre}_body', m, ([box((w['t'][0] + .1, w['top'] - 1.8, w['t'][2] + .1), (w['t'][1] - .1, w['top'], w['t'][3] - .1), 'sk')] if 'straps' in fit[3] else []) + body(w, fit) + keep, tx)
        if who == 'leo':
            w['bare'] = s == 'he'
            if 'cape' in fit[3]:
                j = json.load(open(A + f'models/item/fit_{s}_le_body.json')); src = rd('le_body'); j['textures']['c'] = tx['c']
                for e in src['elements']:
                    nm = next(iter(P.tex(src, e)), ''); z = e['from'][2]
                    if nm == 'le_cape' or nm == 'le_rim' and z > 10 and 'rotation' in e: q = copy.deepcopy(e); q['faces'] = box(e['from'], e['to'], 'c' if nm == 'le_cape' else 'l')['faces']; j['elements'].append(q)
                json.dump(j, open(A + f'models/item/fit_{s}_le_body.json', 'w'), separators=(',', ':'))
            m = rd('relax_le_arml_salute'); w['m'] = m; save(f'fit_{s}_le_arml_salute', m, arm(w, 'arml', m['elements'], fit), tx)
            if s != 'he':                                      # (the owner: "update his helmet texture for the other outfits": the same helmet, of what the rest of it's made of. At a heist it's off)
                plate, edge = {'ne': ('#3b3338', '#e8762a'), 'en': ('#8d84ac', '#f0e6ff'), 'hl': ('#3a424b', '#c8a24a')}[s]; done = {}
                for f in sorted(glob.glob(A + 'models/item/le_head*.json')):
                    j = json.load(open(f)); nm = os.path.basename(f)[:-5]
                    for k, v in list(j['textures'].items()):
                        q = v.split('/')[-1]
                        if not re.match(r'le_(steel|steel_dk|rim|mail)(_|$)', q): continue
                        if q not in done:
                            im = Image.open(A + f"textures/{v.split(':')[-1]}.png").convert('RGBA'); c = rgb(edge if 'rim' in q else plate); px = [im.getpixel((x, y)) for y in range(im.height) for x in range(im.width)]; mean = sum(sum(p[:3]) / 3 for p in px) / len(px); d = .72 if '_dk' in q else 1; r = random.Random(len(done))
                            for i, p in enumerate(px):
                                x, y = i % im.width, i // im.width; v0 = (sum(p[:3]) / 3 - mean) * .62; o = tuple(max(0, min(255, int(a * d + v0 + r.randint(-3, 3)))) for a in c)
                                im.putpixel((x, y), o + (p[3],))
                            if 'rim' not in q:                 # (a hot crack or two, stars, or the teal the Throne's lit with)
                                w0 = im.width
                                for _ in range(max(2, w0 // 12)):
                                    x, y = r.randrange(w0), r.randrange(im.height)
                                    for st in range({'ne': w0 // 4, 'en': 1, 'hl': 3}[s]): im.putpixel((int(x) % w0, int(y) % im.height), rgb({'ne': '#ff8a2a', 'en': '#f7f0ff', 'hl': '#38c8c0'}[s]) + (255,)); x += r.choice((-1, 0, 1)); y += 1
                            im.save(A + f'textures/block/fit_leo_{s}_{q}.png'); done[q] = f'bm:block/fit_leo_{s}_{q}'
                        j['textures'][k] = done[q]
                    json.dump(j, open(A + f'models/item/fit_{s}_{nm}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/fit_{s}_{nm}'}}, open(A + f'items/fit_{s}_{nm}.json', 'w'), separators=(',', ':')); n += 1
            for sd in 'rl':                                    # (his legs are plate, and a shoe's part of them: these are his whole leg, boots and all)
                m = rd('relax_le_leg' + sd); q = max(m['elements'], key=lambda e: e['to'][1] - e['from'][1]); (a0, _, c0), (a1, b1, c1) = q['from'], q['to']; o = [box((a0, -4.0, c0), (a1, b1, c1), 'p')]
                if s != 'he': o += [box((a0 - .15, -4.6, c0 - .15), (a1 + .15, -.4, c1 + .15), 'b'), box((a0 - .27, -1.0, c0 - .27), (a1 + .27, -.1, c1 + .27), 'l')]
                o += [box((a0 - .15, -6.0, 4.9), (a1 + .15, -4.2, c1 + .2), 'b'), box((a0 + .15, -6.0, 3.7), (a1 - .15, -4.8, 5.0), 'b'), box((a0 - .22, -6.06, 3.6), (a1 + .22, -5.7, c1 + .27), 'b')]; save(f'fit_{s}_le_leg{sd}', m, tuck(o), tx)
        for part in w['arms']:
            for sd in 'rl':
                q = part + sd; m = rd(f"{w['base']}_{q}"); w['m'] = m; save(f'fit_{s}_{pre}_{q}', m, arm(w, q, m['elements'], fit), tx)
        for q in ('skirt', 'cape', 'pool'):                    # (what hangs from their own dress is hung up with it; sat down, there's a little of this one spread round them)
            if not have(f'{pre}_{q}'): continue
            m = rd(f'{pre}_{q}'); els = []
            if q == 'pool': c = P.span(m['elements']); y = c[1]; els = [box((3.2 - .8 * i, y + .5 * (1 - i), 3.6 - .8 * i), (12.8 + .8 * i, y + .5 * (2 - i), 12.6 + .8 * i), 's', None, (6, 9)) for i in (0, 1)] if fit[1] == 'skirt' else []
            save(f'fit_{s}_{pre}_{q}', m, els, tx)
        if fit[1] == 'shorts':
            for sd in 'rl':
                m = rd(f"{w['leg']}_leg{sd}"); th = max((e for e in m['elements'] if e['to'][1] - e['from'][1] > 2), key=lambda e: e['to'][1]); c = th['from'] + th['to']; g = .3; y1 = c[4]; y0 = y1 - (3.6 if pre != 'av' else 2.4)      # (the thigh itself, not the widest thing on the leg)
                save(f'fitl_{s}_{pre}_leg{sd}', m, [box((c[0] - g, y0, c[2] - g), (c[3] + g, y1 + .5, c[5] + g), 's', None, (6, 14)), box((c[0] - g - .1, y0 - .1, c[2] - g - .1), (c[3] + g + .1, y0 + .6, c[5] + g + .1), 'l')], tx)
    # (4.4f: the same for Celi's shirt for home; and Ava's and Pearl's pajama shirts come up to their sleeves)
    for f in glob.glob(A + 'models/item/relax_ce_arm[rl].json') + glob.glob(A + 'models/item/pj_av_body*.json') + glob.glob(A + 'models/item/pj_pq_body*.json'):
        m = json.load(open(f)); nm = os.path.basename(f)[:-5]
        if m.get('credit') == '4.4f': continue
        big = max(m['elements'], key=lambda e: math.prod(e['to'][i] - e['from'][i] for i in range(3))); (x0, y0, z0), (x1, y1, z1) = big['from'], big['to']
        q = ball('ce', nm) if 'relax' in nm else box((x0 + .12, y1 - .6, z0 + .12), (x1 - .12, y1 + (1.75 if '_av_' in nm else .95), z1 - .12), 't')
        for k, v in q['faces'].items(): v['texture'] = big['faces'].get(k, next(iter(big['faces'].values())))['texture']
        if 'pj_' in nm:                                        # (and what's at the neck of it goes up as well)
            up = 1.75 if '_av_' in nm else .95
            for e in m['elements']:
                if e is not big and e['from'][1] > y1 - 3.2 and 'skin' not in next(iter(P.tex(m, e)), ''):
                    e['from'][1] += up; e['to'][1] += up
                    if 'origin' in e.get('rotation', {}): e['rotation']['origin'][1] += up
        m['elements'].append(q); m['credit'] = '4.4f'; json.dump(m, open(f, 'w'), separators=(',', ':')); n += 1
    print(f'fits_art: {len(FITS)} outfits, {n} parts')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
