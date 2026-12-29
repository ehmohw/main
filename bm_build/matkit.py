"""4.4: MATERIALS for the little models (homelife_art, accessories_art, carry_art). The owner: "Brooms ... look pretty bad due to the flat textures. And the textures on the holiday decor are a bit rough". Those models
were painted from swatches: one flat color to a face. Here each color is a tile of what it's MADE of - fir needles, straw, wood, brass, knitting, leather, wicker, glass - and each face takes a piece of its tile as big
as it is itself (two texels to a model unit, the grain along its length), so nothing's stretched and no two faces are the same piece.
    A = Atlas({'g': ('#2f6b3a', 'fir'), ...});  A.image().save(...);  A.faces(from, to, 'g') -> the six faces of a box"""
import math, random, zlib
from PIL import Image

N = 32                                   # (a tile: 32 texels, for 16 units of model)
ALL = ('up', 'down', 'north', 'south', 'east', 'west')
GRAIN = ('straw', 'wood', 'fir', 'metal', 'gold', 'ribbon', 'feather', 'candy', 'pumpkin')      # (it runs one way: along a face's longer side)


def rgb(c): return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) if isinstance(c, str) else tuple(c[:3])


def _val(seed, step):
    """soft noise, seamless, -1..1"""
    r = random.Random(seed); n = N // step; g = [[r.uniform(-1, 1) for _ in range(n)] for _ in range(n)]
    def f(x, y):
        a, b = x / step, y / step; i, j = int(a), int(b); u, v = a - i, b - j; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v); q = lambda p, o: g[o % n][p % n]
        return (q(i, j) * (1 - u) + q(i + 1, j) * u) * (1 - v) + (q(i, j + 1) * (1 - u) + q(i + 1, j + 1) * u) * v
    return f


def tile(color, kind, seed):
    c = rgb(color); r = random.Random(seed); im = Image.new('RGBA', (N, N)); soft, fine = _val(seed + 1, 8), _val(seed + 2, 4)
    lum = (c[0] * .3 + c[1] * .59 + c[2] * .11) / 255
    def put(x, y, v, tint=None, a=255):
        """v: lighter or darker, in steps of light; the shadows go cool and the lights go warm, as a painter's would"""
        b = tint or c; w = v * .10
        im.putpixel((x % N, y % N), tuple(max(0, min(255, int(q + v + d))) for q, d in zip(b, (w, 0, -w))) + (a,))
    dots = [(r.randrange(N), r.randrange(N)) for _ in range(40)]
    if kind == 'fir':
        for y in range(N):
            for x in range(N): put(x, y, -20 + 8 * soft(x, y))
        for _ in range(150):                                    # (sprigs: a short twig of needles each, lit at the tip)
            x, y, s = r.randrange(N), r.randrange(N), r.choice((-1, 1)); t = r.uniform(-8, 12)
            for i in range(4): put(x + s * (i // 2), y + i, t + 9 * (3 - i) - 6)
            if r.random() < .4: put(x, y - 1, t + 40)
    elif kind == 'leaf':
        for y in range(N):
            for x in range(N): put(x, y, -14 + 10 * soft(x, y))
        for _ in range(46):
            x, y = r.randrange(N), r.randrange(N); t = r.uniform(-6, 16)
            for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1)): put(x + dx, y + dy, t + (8 if dy < 0 else -6 if dy > 0 else 0))
            put(x, y, t - 14)
    elif kind == 'straw':
        tone = [r.uniform(-24, 20) for _ in range(N)]
        for x in range(N):
            off = r.randrange(N); l = r.randrange(9, 20)
            for y in range(N): put(x, y, tone[x] + (-26 if (y + off) % l == 0 else 0) + (10 if (y + off) % l == 1 else 0) + 5 * fine(x, y) - (12 if x % 4 == 3 else 0))
    elif kind == 'wood':
        for y in range(N):
            for x in range(N):
                g = math.sin((x + 2.4 * soft(x, y * .5 % N) + .5) * 2 * math.pi / 5.3); put(x, y, 11 * g + 6 * fine(x, y * .5 % N) - (15 if g < -.86 else 0))
        x, y = r.randrange(6, 26), r.randrange(6, 26)
        for dx in range(-2, 3):
            for dy in range(-3, 4):
                d = math.hypot(dx, dy * .7)
                if d < 2.6: put(x + dx, y + dy, -30 + 11 * d)
    elif kind in ('metal', 'gold'):
        for y in range(N):
            for x in range(N):
                k = (x + y * .35) % N / N; hi = math.exp(-((k - .28) / .07) ** 2) * 62 + math.exp(-((k - .72) / .11) ** 2) * 26; put(x, y, hi - 16 + 16 * math.sin(k * 2 * math.pi) * .6 + 3 * fine(x, y))
        for x, y in dots[:7]: put(x, y, -22)
    elif kind == 'gem':
        for y in range(N):
            for x in range(N):
                u, v = (x + y) // 5, (x - y) // 5; t = random.Random(seed * 7 + u * 31 + v * 17).uniform(-26, 34); put(x, y, t + (44 if (x + y) % 5 == 0 else 20 if (x - y) % 5 == 0 else 0))
    elif kind == 'glass':
        for y in range(N):
            for x in range(N): put(x, y, 5 * soft(x, y) + (70 if (x + y) % 16 in (3, 4) else 34 if (x + y) % 16 in (5, 10) else 0))
    elif kind == 'gloss':                                       # (a bauble, a berry, a sweet: a round light and a dark rim to every eight)
        for y in range(N):
            for x in range(N): d = math.hypot(x % 8 - 2.6, y % 8 - 2.4); put(x, y, 58 * max(0, 1 - d / 2.4) + 10 - 4.6 * d)
    elif kind == 'knit':
        for y in range(N):
            for x in range(N): k = x % 4; s = (y + (k if k < 2 else 3 - k)) % 4; put(x, y, (12, 5, -5, -20)[s] - (9 if k in (0, 3) else 0) + 4 * soft(x, y))
    elif kind == 'cloth':
        for y in range(N):
            for x in range(N): put(x, y, (5 if (x + y) % 2 else -5) + 9 * soft(x, y) + (6 if y % 4 == 0 else 0))
    elif kind == 'ribbon':
        for y in range(N):
            for x in range(N): k = x % 16; put(x, y, 26 * math.exp(-((k - 5) / 2.6) ** 2) - 14 * math.exp(-((k - 12) / 3) ** 2) + (-24 if k in (0, 15) else 9 if k in (1, 14) else 0) + (3 if y % 2 else -2))
    elif kind == 'felt':
        for y in range(N):
            for x in range(N): put(x, y, r.uniform(-6, 6) + 9 * soft(x, y) + 5 * fine(x, y))
    elif kind == 'fur':
        for y in range(N):
            for x in range(N): put(x, y, -8 + 6 * soft(x, y))
        for _ in range(170):
            x, y, t = r.randrange(N), r.randrange(N), r.uniform(2, 20)
            for i in range(3): put(x, y + i, t - 9 * i)
    elif kind == 'leather':
        for y in range(N):
            for x in range(N): put(x, y, 10 * soft(x, y) + 7 * fine(x, y) + r.uniform(-3, 3))
        for x, y in dots[:22]: put(x, y, -16); put(x + 1, y + 1, 12)
        for k in range(0, N, 3): put(k, 2, 34); put(k + 1, 2, 28); put(k + 2, 2, -20)      # (its stitches)
    elif kind == 'wicker':
        for y in range(N):
            for x in range(N):
                over = (x // 4 + y // 4) % 2; a = (y if over else x) % 4; put(x, y, (4, 16, 8, -24)[a] + (-12 if ((x if over else y) % 4) in (0, 3) else 4) + 3 * fine(x, y))
    elif kind == 'paper':
        for y in range(N):
            for x in range(N): put(x, y, r.uniform(-3, 3) + 4 * soft(x, y) - (7 if (x * 3 + y) % 29 == 0 else 0))
    elif kind == 'pumpkin':
        for y in range(N):
            for x in range(N): put(x, y, 20 * math.cos((x % 8 - 3.5) / 8 * 2 * math.pi) - 4 - (18 if x % 8 == 7 else 0) + 5 * fine(x, y))
    elif kind == 'feather':
        for y in range(N):
            for x in range(N): k = x % 8; put(x, y, (-22 if k == 4 else 0) + (9 if (y + abs(k - 4)) % 3 == 0 else -5) + 5 * soft(x, y))
    elif kind == 'stone':
        for y in range(N):
            for x in range(N): put(x, y, 15 * soft(x, y) + 9 * fine(x, y) + r.uniform(-5, 5))
        for x, y in dots[:12]: put(x, y, -28); put(x + 1, y, -20); put(x + 1, y + 1, 16)
    elif kind == 'candy':
        for y in range(N):
            for x in range(N): put(x, y, 24 * math.exp(-((x % 8 - 2.5) / 1.4) ** 2) - 5)
    elif kind == 'glow':
        for y in range(N):
            for x in range(N): put(x, y, 16 * soft(x, y) + 16 * fine(x, y))
    else:
        for y in range(N):
            for x in range(N): put(x, y, 7 * soft(x, y) + 4 * fine(x, y))
    if lum > .8:                                                # (white has room only for shade)
        im = im.point(lambda v: v) if kind in ('paper', 'felt') else im
    return im


class Atlas:
    """colors: key -> (color, what it's made of)"""
    def __init__(self, colors, tex='#c'):
        self.c, self.keys, self.tex = dict(colors), list(colors), tex
        self.g = max(1, math.ceil(math.sqrt(len(self.keys)))); self.count = 0
        while self.g & (self.g - 1): self.g += 1                # (a power of two: it shrinks cleanly)
    def image(self):
        im = Image.new('RGBA', (self.g * N, self.g * N))
        for i, k in enumerate(self.keys): im.paste(tile(self.c[k][0], self.c[k][1], zlib.crc32(str(k).encode()) & 0xffff), (i % self.g * N, i // self.g * N))
        return im
    def face(self, k, w, h, seed):
        """a piece of k's tile, w by h units: where the seed says"""
        i = self.keys.index(k); t = 16 / self.g; r = random.Random(seed); turn = self.c[k][1] in GRAIN and w > h * 1.15
        if turn: w, h = h, w
        w, h = max(.5, min(16, w)), max(.5, min(16, h)); u = r.uniform(0, 16 - w); v = r.uniform(0, 16 - h); u, v = round(u * 2) / 2, round(v * 2) / 2
        e = .02; f = {'uv': [round((i % self.g + (u + e) / 16) * t, 4), round((i // self.g + (v + e) / 16) * t, 4), round((i % self.g + min(16, u + w - e) / 16) * t, 4), round((i // self.g + min(16, v + h - e) / 16) * t, 4)], 'texture': self.tex}
        if turn: f['rotation'] = 90
        return f
    def faces(self, a, b, k, only=ALL):
        x, y, z = (abs(b[i] - a[i]) for i in range(3)); s = zlib.crc32(repr((a, b, k)).encode())
        d = {'up': (x, z), 'down': (x, z), 'north': (x, y), 'south': (x, y), 'east': (z, y), 'west': (z, y)}
        return {f: self.face(k, *d[f], s + n) for n, f in enumerate(ALL) if f in only}
