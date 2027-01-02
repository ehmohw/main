"""8.3k: Atomic Rex (Godzilla) & Mecha Rex Rework — Monsterverse, Minus One, GxK Evolved (Pink) & Armada MechaGodzilla.

Pure-stdlib generator (zero Pillow dependency) built on rigkit's exact 23-part skeleton, PIVOTs, and coordinate
system so every existing pose, animation, saddle seat, atomic breath, and Vorn Armada hangar rig works seamlessly.

Outputs into a resource pack root (or dict of {rel_path: bytes}):
  - Reworked Monsterverse Godzilla (`rx_atomic_<part>[_charged]`) + refreshed `_c2.._c7` costume geometry
  - New Godzilla Minus One (`rx_minus1_<part>[_charged]`, with outward-extending dorsal fins on charge!)
  - New GxK Evolved Pink (`rx_evolved_<part>[_charged]`, leaner build, swept crystal fins, elbow & tail spurs!)
  - Reworked MechaGodzilla (`rx_mecha_<part>[_charged]`) — automatically upgrades BOTH the costume AND the
    dormant Mecha Rex inside the Vorn Armada Flagship hangar!
  - All 64x64 procedural Kaiju-grade textures (`assets/bm/textures/item/b/rx_*.png`) matching Talus & Trivyrn.
  - All item definitions (`assets/bm/items/rx_*.json`) and model JSONs (`assets/bm/models/item/rx_*.json`).
"""
import json
import math
import os
import random
import struct
import sys
import zlib

_HERE = os.path.dirname(os.path.abspath(__file__))
if _HERE not in sys.path:
    sys.path.insert(0, _HERE)

import rigkit
from rigkit import el, seg, euler

PREFIX = 'rx_'
KINDS = ('atomic', 'minus1', 'evolved', 'mecha')
TAG = {'atomic': 'a', 'minus1': 'm1', 'evolved': 'ev', 'mecha': 'm'}

UP, FRONT, BACK = (0.0, 1.0, 0.0), (0.0, 0.0, -1.0), (0.0, 0.0, 1.0)

TAILPTS = [
    (0.0, 17.0, 8.0),
    (0.0, 13.6, 18.8),
    (0.0, 10.0, 28.6),
    (0.0, 6.6, 37.8),
    (0.0, 3.8, 47.6),
]

PIVOT = {
    'body': (0.0, 17.0, 2.0), 'chest': (0.0, 24.0, 2.0), 'neck': (0.0, 36.0, 0.0),
    'head': (0.0, 42.0, -3.0), 'jaw': (0.0, 41.6, -2.0),
    'armr': (8.6, 33.0, -1.5), 'forer': (10.4, 27.6, -3.2),
    'arml': (-8.6, 33.0, -1.5), 'forel': (-10.4, 27.6, -3.2),
    'thighr': (6.6, 17.5, 2.0), 'shinr': (7.6, 8.8, 3.0), 'footr': (7.6, 2.6, 1.6),
    'thighl': (-6.6, 17.5, 2.0), 'shinl': (-7.6, 8.8, 3.0), 'footl': (-7.6, 2.6, 1.6),
    'tail1': TAILPTS[0], 'tail2': TAILPTS[1], 'tail3': TAILPTS[2], 'tail4': TAILPTS[3],
    'plates': (0.0, 30.0, 8.0), 'saddle': (0.0, 38.5, 4.0),
    'podr': (10.0, 36.0, 2.0), 'podl': (-10.0, 36.0, 2.0),
}
PARTS = tuple(PIVOT)
PLATED = ('neck', 'plates', 'body', 'tail1', 'tail2', 'tail3', 'tail4')

DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, -3, 0], 'scale': [0.7, 0.7, 0.7]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, -4, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, -1, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -2, 0], 'scale': [0.4, 0.4, 0.4]},
}

# ==============================================================================
# Pure-stdlib 64x64 RGBA PNG synthesis (Talus & Trivyrn Kaiju texture bar)
# ==============================================================================
def _png_chunk(tag, data):
    return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF)


def encode_png(w, h, rgba_bytes):
    raw = bytearray()
    stride = w * 4
    for y in range(h):
        raw.append(0)
        raw.extend(rgba_bytes[y * stride:(y + 1) * stride])
    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    return b'\x89PNG\r\n\x1a\n' + _png_chunk(b'IHDR', ihdr) + _png_chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + _png_chunk(b'IEND', b'')


def _rgb(c):
    if isinstance(c, str):
        c = c.lstrip('#')
        return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16))
    return (int(c[0]), int(c[1]), int(c[2]))


def _mix(a, b, t):
    ra, ga, ba = _rgb(a)
    rb, gb, bb = _rgb(b)
    return (
        max(0, min(255, int(ra + (rb - ra) * t))),
        max(0, min(255, int(ga + (gb - ga) * t))),
        max(0, min(255, int(ba + (bb - ba) * t))),
    )


def _mul_rgb(c, k):
    r, g, b = _rgb(c)
    return (max(0, min(255, int(r * k))), max(0, min(255, int(g * k))), max(0, min(255, int(b * k))))


def _cells(fn, seed=0, cell=2, size=64):
    """Build a 64x64 RGBA byte buffer painted in cell x cell pixels, matching fol5_kit.cells."""
    n = size // cell
    r = random.Random(seed)
    buf = bytearray(size * size * 4)
    for cy in range(n):
        for cx in range(n):
            col = _rgb(fn(cx, cy, r))
            for dy in range(cell):
                py = cy * cell + dy
                row_off = py * size * 4
                for dx in range(cell):
                    px = cx * cell + dx
                    off = row_off + px * 4
                    buf[off] = col[0]
                    buf[off + 1] = col[1]
                    buf[off + 2] = col[2]
                    buf[off + 3] = 255
    return buf


def _lit_buf(buf, top=1.08, bot=0.90, size=64):
    out = bytearray(buf)
    for y in range(size):
        k = top + (bot - top) * (y / max(1, size - 1))
        for x in range(size):
            off = (y * size + x) * 4
            out[off] = max(0, min(255, int(out[off] * k)))
            out[off + 1] = max(0, min(255, int(out[off + 1] * k)))
            out[off + 2] = max(0, min(255, int(out[off + 2] * k)))
    return out


def _scales(dark, base, light, tip, seed=3):
    d, b, l, t = _rgb(dark), _rgb(base), _rgb(light), _rgb(tip)
    def c(x, y, r):
        col = x % 3
        k = (y + (x // 3) % 2 * 2) % 4
        if k == 3:
            return d if col != 1 else _mix(b, d, 0.52)
        if k == 0:
            return t if col == 1 else l
        if k == 1 and col == 1:
            return l
        return _mix(b, d, 0.12) if (x * 5 + y * 7) % 11 == 0 else b
    return _cells(c, seed, cell=4)


def _osteo(deep, base, lit_, seed, n=7, var=0.08):
    N = 16
    r = random.Random(seed)
    P = [(r.uniform(0, N), r.uniform(0, N), r.uniform(-var, var)) for _ in range(n)]
    def near(x, y):
        ds = sorted((
            (min(abs(x - px), N - abs(x - px)) ** 2 + min(abs(y - py), N - abs(y - py)) ** 2) ** 0.5, i
        ) for i, (px, py, _) in enumerate(P))
        return ds[0][1], ds[1][0] - ds[0][0]
    G = {(x, y): near(x + 0.5, y + 0.5) for y in range(N) for x in range(N)}
    b = _rgb(base); d = _rgb(deep); l = _rgb(lit_)
    def c(x, y, rr):
        i, gap = G[(x, y)]
        if gap < 0.72:
            return d
        up = G[(x, (y - 1) % N)]
        dn = G[(x, (y + 1) % N)]
        if up[0] != i or up[1] < 0.72:
            return l
        if dn[0] != i or dn[1] < 0.72:
            return _mix(b, d, 0.48)
        return _mul_rgb(b, 1.0 + P[i][2])
    return _cells(c, seed, cell=4)


def _scarred_osteo(deep, base, lit_, ember, seed=71):
    """Volcanic jagged scarred hide for Godzilla Minus One."""
    N = 16
    r = random.Random(seed)
    P = [(r.uniform(0, N), r.uniform(0, N), r.uniform(-0.12, 0.12)) for _ in range(9)]
    def near(x, y):
        ds = sorted((
            (min(abs(x - px), N - abs(x - px)) ** 2 + min(abs(y - py), N - abs(y - py)) ** 2) ** 0.5, i
        ) for i, (px, py, _) in enumerate(P))
        return ds[0][1], ds[1][0] - ds[0][0]
    G = {(x, y): near(x + 0.5, y + 0.5) for y in range(N) for x in range(N)}
    b = _rgb(base); d = _rgb(deep); l = _rgb(lit_); e = _rgb(ember)
    def c(x, y, rr):
        i, gap = G[(x, y)]
        if gap < 0.80:
            return e if (x + y * 3) % 13 == 0 else d
        up = G[(x, (y - 1) % N)]
        dn = G[(x, (y + 1) % N)]
        if up[0] != i or up[1] < 0.80:
            return l
        if dn[0] != i or dn[1] < 0.80:
            return _mix(b, d, 0.55)
        return _mul_rgb(b, 1.0 + P[i][2])
    return _cells(c, seed, cell=4)


def _belly(dark, base, light, lip, seed=4):
    d, b, l, lp = _rgb(dark), _rgb(base), _rgb(light), _rgb(lip)
    def c(x, y, r):
        k = y % 5
        sx = (x + (y // 5) % 2 * 6) % 12
        if k == 4 or sx == 0:
            return d
        if k == 0:
            return lp
        if sx == 1:
            return _mix(b, l, 0.5)
        return l if k == 1 else b
    return _lit_buf(_cells(c, seed, cell=2), 1.08, 0.88)


def _ivory(dark, base, light, seed=5):
    d, b, l = _rgb(dark), _rgb(base), _rgb(light)
    def c(x, y, r):
        if x % 8 == 0:
            return d
        if y < 6:
            return l
        return b if (x % 8) > 2 else _mix(b, l, 0.5)
    return _cells(c, seed, cell=2)


def _gglow(stops, seed=0, veins=False, rim=None, cell=2):
    n = len(stops)
    r = random.Random(seed)
    V = set()
    N = 64 // cell
    if veins:
        x = N // 2
        for y in range(N - 1, 0, -1):
            V.add((x, y))
            if r.random() < 0.28:
                x = max(2, min(N - 3, x + r.choice((-1, 1))))
    st = [_rgb(s) for s in stops]
    rm = _rgb(rim) if rim else None
    def c(x, y, rr):
        t = 1.0 - y / max(1, N - 1)
        if (x, y) in V:
            return st[-1]
        if rm and x in (0, N - 1):
            return rm
        i = min(n - 1, int(t * n * 0.999))
        return st[i]
    return _cells(c, seed, cell=cell)


def _eye(iris, pupil, glint, rim, seed=6):
    ir = [_rgb(c) for c in iris]
    pu, gl, rm = _rgb(pupil), _rgb(glint), _rgb(rim)
    def c(x, y, r):
        dx, dy = (x - 15.5) / 15.5, (y - 15.5) / 15.5
        if dx * dx + dy * dy > 1.0:
            return rm
        if abs(x - 15.5) < 1.7 and abs(dy) < 0.84:
            return pu
        if 6 <= x <= 9 and 6 <= y <= 9:
            return gl
        t = max(0.0, min(0.999, (y + 2) / 34.0))
        return ir[min(len(ir) - 1, int(t * len(ir)))]
    return _cells(c, seed, cell=2)


def _maw(deep, mid, lt, seed=7):
    d, m, l = _rgb(deep), _rgb(mid), _rgb(lt)
    def c(x, y, r):
        if y % 6 == 0:
            return l
        if y % 6 == 5:
            return d
        return m if abs(x - 15.5) > 6 else _mix(m, l, 0.5)
    return _cells(c, seed, cell=2)


def _leather(base, lit_, dark, st, seed=8):
    b, l, d, s = _rgb(base), _rgb(lit_), _rgb(dark), _rgb(st)
    def c(x, y, r):
        if y in (2, 29) and x % 3 == 0:
            return s
        if y < 2:
            return l
        if y > 29:
            return d
        return b if (x // 5 + y // 6) % 4 else _mix(b, d, 0.3)
    return _cells(c, seed, cell=2)


def _metal(stops, seed=25, rivets=False):
    st = [_rgb(s) for s in stops]
    def c(x, y, r):
        if y == 0 or x == 0:
            return st[3]
        if y == 31 or x == 31:
            return st[0]
        if rivets and x in (3, 28) and y in (3, 28):
            return st[3]
        if rivets and x in (4, 29) and y in (4, 29):
            return st[0]
        band = (y + x // 8) % 6
        if band == 0:
            return st[2]
        if band == 5:
            return _mix(st[1], st[0], 0.35)
        return st[1]
    return _cells(c, seed, cell=2)


def _panel(base, lit_, seam, rivet, seed=9):
    b, l, s, rv = _rgb(base), _rgb(lit_), _rgb(seam), _rgb(rivet)
    def c(x, y, r):
        row = y // 10
        k = y % 10
        bx = (x + (row % 2) * 8) % 16
        if k == 9 or bx == 15:
            return s
        if k == 0 or bx == 0:
            return l
        if bx == 2 and k == 2:
            return rv
        if k >= 7:
            return _mix(b, s, 0.22)
        return _mix(b, l, 0.08) if k == 3 else b
    return _cells(c, seed, cell=2)


def _grille(dark, light, lip, seed=10):
    d, l, lp = _rgb(dark), _rgb(light), _rgb(lip)
    def c(x, y, r):
        k = y % 4
        return lp if k == 0 else (l if k == 1 else d)
    return _cells(c, seed, cell=2)


def _piston(a, b, hi, seed=11):
    ca, cb, ch = _rgb(a), _rgb(b), _rgb(hi)
    def c(x, y, r):
        k = x % 8
        if k == 0:
            return ch
        if k < 3:
            return cb
        return ca if k < 7 else _mix(ca, (0, 0, 0), 0.32)
    return _cells(c, seed, cell=2)


def _quilt(base, lit_, dark, seed=12):
    b, l, d = _rgb(base), _rgb(lit_), _rgb(dark)
    def c(x, y, r):
        if x % 8 == 0 or y % 8 == 0:
            return d
        if x % 8 == 1 or y % 8 == 1:
            return l
        return b
    return _cells(c, seed, cell=2)


def _screen(bg, line, hot, seed=13):
    b, l, h = _rgb(bg), _rgb(line), _rgb(hot)
    def c(x, y, r):
        if y % 4 == 0:
            return l
        if (x + y * 3) % 17 == 0:
            return h
        return b
    return _cells(c, seed, cell=2)


def textures_of(kind):
    """Return {mat: png_bytes} for each kind (64x64 RGBA)."""
    def enc(buf):
        return encode_png(64, 64, buf)

    if kind == 'atomic':
        # Monsterverse Godzilla: deep basalt-slate scales, charred crags, rich Cherenkov nuclear blue
        B = dict(deep=(18, 60, 212), mid=(44, 128, 255), lt=(104, 206, 255), core=(198, 246, 255), white=(242, 253, 255))
        return {k: enc(v) for k, v in {
            'hide': _scales((42, 47, 56), (62, 68, 79), (78, 86, 99), (98, 108, 122), 11),
            'crag': _osteo((24, 27, 34), (50, 56, 66), (86, 95, 110), 51),
            'belly': _belly((70, 74, 82), (112, 116, 126), (132, 136, 146), (156, 160, 172), 12),
            'claw': _ivory((86, 82, 74), (154, 150, 138), (206, 202, 188), 13),
            'tooth': _ivory((146, 142, 132), (222, 220, 208), (248, 246, 236), 14),
            'dark': _cells(lambda x, y, r: (16, 18, 24) if y > 4 else (24, 28, 36), 0),
            'eye': _eye(((32, 114, 238), (82, 178, 255), (148, 226, 255), (218, 248, 255)), (6, 12, 34), (255, 255, 255), (14, 18, 30), 15),
            'maw': _maw(B['deep'], B['mid'], B['lt'], 16),
            'pedge': _gglow([(14, 46, 168), B['deep'], (30, 88, 228), B['mid'], (72, 154, 255), (108, 198, 255)], 21, veins=True, cell=2),
            'pcore': _gglow([(56, 132, 250), (88, 172, 255), B['lt'], (146, 220, 255), (180, 238, 255), B['core']], 22, veins=True, cell=2),
            'pedge_c': _gglow([B['mid'], (88, 172, 255), B['lt'], (164, 230, 255), B['core']], 23, veins=True, cell=2),
            'pcore_c': _gglow([B['core'], (224, 250, 255), B['white'], (255, 255, 255)], 24, cell=2),
            'leather': _leather((52, 54, 64), (74, 78, 90), (26, 28, 36), (118, 124, 138), 17),
            'strap': _leather((32, 34, 42), (50, 52, 62), (18, 20, 26), (68, 72, 84), 18),
            'steel': _metal(('#484e5a', '#747c8a', '#98a0ae', '#c8d0dc'), 25, rivets=True),
            'stud': _gglow([B['lt'], B['core'], B['white']], 26),
        }.items()}

    if kind == 'minus1':
        # Godzilla Minus One: volcanic obsidian-charcoal scarred hide, pale bone-ivory razor plates -> blinding ice-cyan Heat Ray!
        return {k: enc(v) for k, v in {
            'hide': _scales((24, 24, 28), (38, 39, 44), (54, 56, 62), (72, 74, 82), 61),
            'crag': _scarred_osteo((14, 14, 18), (32, 32, 37), (64, 66, 74), (48, 36, 34), 62),
            'belly': _belly((44, 44, 48), (76, 76, 82), (96, 96, 104), (118, 118, 126), 63),
            'claw': _ivory((72, 68, 62), (138, 132, 122), (192, 186, 174), 64),
            'tooth': _ivory((148, 142, 132), (228, 224, 212), (252, 250, 240), 65),
            'dark': _cells(lambda x, y, r: (10, 10, 14) if y > 4 else (18, 18, 24), 66),
            # Fierce pale golden-ice predatory eye
            'eye': _eye(((175, 195, 210), (218, 232, 240), (238, 246, 252), (255, 255, 255)), (8, 8, 14), (255, 255, 255), (12, 12, 16), 67),
            'maw': _maw((28, 92, 185), (68, 176, 245), (186, 242, 255), 68),
            # Uncharged Minus One plates: dark slate roots fading into jagged frosty ivory-bone tips!
            'pedge': _gglow([(40, 44, 54), (72, 78, 92), (122, 130, 142), (176, 182, 190), (212, 216, 222), (234, 238, 242)], 69, cell=2),
            'pcore': _gglow([(76, 92, 118), (118, 138, 166), (166, 188, 208), (206, 224, 236), (234, 244, 250), (246, 252, 255)], 70, veins=True, cell=2),
            # Charged Minus One: blinding glacial cyan-white Heat Ray core!
            'pedge_c': _gglow([(24, 128, 240), (74, 198, 255), (156, 236, 255), (222, 250, 255), (252, 255, 255)], 71, veins=True, cell=2),
            'pcore_c': _gglow([(178, 244, 255), (224, 252, 255), (246, 255, 255), (255, 255, 255)], 72, cell=2),
            'leather': _leather((40, 38, 44), (60, 58, 66), (20, 18, 24), (104, 102, 112), 73),
            'strap': _leather((24, 24, 30), (40, 40, 48), (14, 14, 18), (62, 62, 72), 74),
            'steel': _metal(('#3c404a', '#646a76', '#88909e', '#bcc4d2'), 75, rivets=True),
            'stud': _gglow([(110, 212, 255), (196, 244, 255), (250, 255, 255)], 76),
        }.items()}

    if kind == 'evolved':
        # GxK: The New Empire — Evolved Godzilla (Neon Magenta-Pink!)
        P = dict(deep=(158, 16, 104), mid=(236, 42, 158), lt=(255, 112, 206), core=(255, 192, 236), white=(255, 240, 250))
        return {k: enc(v) for k, v in {
            'hide': _scales((38, 36, 46), (56, 54, 68), (74, 70, 88), (94, 88, 108), 81),
            'crag': _osteo((22, 20, 30), (46, 44, 58), (82, 76, 98), 82),
            'belly': _belly((68, 64, 76), (108, 102, 118), (128, 122, 140), (154, 146, 168), 83),
            'claw': _ivory((86, 78, 86), (156, 146, 156), (212, 200, 212), 84),
            'tooth': _ivory((148, 140, 146), (226, 218, 224), (250, 246, 250), 85),
            'dark': _cells(lambda x, y, r: (18, 14, 22) if y > 4 else (28, 22, 34), 86),
            'eye': _eye((P['deep'], P['mid'], P['lt'], P['white']), (28, 6, 22), (255, 255, 255), (20, 12, 22), 87),
            'maw': _maw(P['deep'], P['mid'], P['lt'], 88),
            'pedge': _gglow([(118, 12, 82), P['deep'], (204, 28, 138), P['mid'], (255, 86, 192), P['lt']], 89, veins=True, cell=2),
            'pcore': _gglow([P['mid'], (255, 86, 192), P['lt'], (255, 156, 224), P['core'], P['white']], 90, veins=True, cell=2),
            'pedge_c': _gglow([P['mid'], P['lt'], (255, 162, 228), P['core'], P['white']], 91, veins=True, cell=2),
            'pcore_c': _gglow([P['core'], (255, 222, 246), P['white'], (255, 255, 255)], 92, cell=2),
            'leather': _leather((48, 42, 56), (72, 62, 82), (24, 20, 30), (132, 108, 142), 93),
            'strap': _leather((30, 26, 36), (48, 42, 56), (16, 14, 22), (76, 66, 86), 94),
            'steel': _metal(('#4a4456', '#766e88', '#9c92b0', '#cec6de'), 95, rivets=True),
            'stud': _gglow([P['lt'], P['core'], P['white']], 96),
        }.items()}

    # MechaGodzilla (Monsterverse titanium war machine + Vorn Armada accents)
    B = dict(deep=(22, 72, 214), mid=(52, 136, 255), lt=(114, 210, 255), core=(204, 246, 255), white=(244, 253, 255))
    return {k: enc(v) for k, v in {
        'armor': _panel((62, 68, 80), (104, 112, 128), (22, 25, 32), (156, 166, 184), 30),
        'steel': _metal(('#464c5a', '#747d8e', '#9aa4b6', '#cdd6e6'), 31, rivets=True),
        'dark': _cells(lambda x, y, r: (18, 20, 26) if (x // 4 + y // 4) % 2 else (26, 29, 36), 32),
        'vent': _grille((14, 16, 22), (48, 54, 66), (88, 96, 112), 33),
        'joint': _piston((72, 78, 92), (124, 132, 148), (186, 194, 210), 34),
        'light': _gglow([B['deep'], B['mid'], B['lt'], B['core']], 35, rim=B['deep']),
        'core': _gglow([(210, 28, 52), (255, 68, 72), (255, 168, 120), (255, 246, 224)], 36, veins=True),
        # Menacing crimson Monsterverse MechaGodzilla predator visor!
        'visor': _gglow([(184, 16, 32), (242, 38, 48), (255, 112, 92), (255, 220, 196)], 37),
        'green': _gglow([(26, 142, 46), (56, 212, 76), (132, 255, 118)], 38),
        'fin': _metal(('#343a46', '#626b7c', '#8c96a8', '#bac4d6'), 39),
        'fin_c': _gglow([(210, 24, 56), (255, 64, 84), (255, 154, 140), (255, 240, 232)], 40, rim=(170, 18, 40)),
        'light_c': _gglow([(255, 84, 96), (255, 182, 166), (255, 248, 242)], 41),
        'tooth': _metal(('#586070', '#aab2c2', '#ced6e4', '#f2f6fc'), 42),
        'seat': _quilt((42, 44, 54), (66, 70, 84), (20, 22, 28), 43),
        'screen': _screen((20, 86, 188), (82, 178, 255), (218, 246, 255), 44),
    }.items()}


LIGHT = {
    'atomic': {'eye': 15, 'maw': 15, 'pedge': 15, 'pcore': 15, 'pedge_c': 15, 'pcore_c': 15, 'stud': 15},
    # Minus One: dorsal plates are frosty ivory-bone uncharged (ambient shaded!) and BLAZE light_emission 15 when charged!
    'minus1': {'eye': 15, 'maw': 15, 'pedge_c': 15, 'pcore_c': 15, 'stud': 15},
    'evolved': {'eye': 15, 'maw': 15, 'pedge': 15, 'pcore': 15, 'pedge_c': 15, 'pcore_c': 15, 'stud': 15},
    'mecha': {'light': 15, 'core': 15, 'visor': 15, 'green': 15, 'fin_c': 15, 'light_c': 15, 'screen': 15},
}
CHARGE = {
    'atomic': {'pedge': 'pedge_c', 'pcore': 'pcore_c'},
    'minus1': {'pedge': 'pedge_c', 'pcore': 'pcore_c'},
    'evolved': {'pedge': 'pedge_c', 'pcore': 'pcore_c'},
    'mecha': {'fin': 'fin_c', 'light': 'light_c'},
}
FULLUV = {'eye', 'stud', 'visor', 'green'}


def tex_name(mat, kind):
    return f'{PREFIX}{TAG[kind]}_{mat}'


def model_id(part, kind, charged=False):
    if charged and part in PLATED:
        return f'{PREFIX}{kind}_{part}_charged'
    return f'{PREFIX}{kind}_{part}'


# ==============================================================================
# Geometry Builders
# ==============================================================================
class _R:
    def __init__(self): self.s = 1
    def seed(self, s): self.s = s * 2654435761 % 4294967296 or 1
    def random(self):
        self.s = (self.s * 1103515245 + 12345) % 2147483648
        return self.s / 2147483648


_rs = _R()
_PV = [None]
_KIND = ['atomic']
_CHARGED = [False]


def _clamp_box(fr, to):
    """Guarantee coordinates always stay cleanly inside MC's [-16, 32] model box."""
    return (
        [max(-15.9, min(31.9, v)) for v in fr],
        [max(-15.9, min(31.9, v)) for v in to],
    )


def E(fr, to, mat, rot=None, faces=None):
    fr, to = tuple(min(a, b) for a, b in zip(fr, to)), tuple(max(a, b) for a, b in zip(fr, to))
    uv = {f: [0, 0, 16, 16] for f in ('north', 'south', 'east', 'west', 'up', 'down')} if mat in FULLUV else None
    e = el(fr, to, mat, _PV[0], rot=rot, uv=uv, faces=faces, shift=None if uv else (_rs.random(), _rs.random()))
    e['from'], e['to'] = _clamp_box(e['from'], e['to'])
    return e


def BX(sx, x0, x1, y0, y1, z0, z1, mat, rot=None):
    a, b = sorted((sx * x0, sx * x1))
    if rot:
        ax, ang, o = rot
        rot = (ax, ang if ax == 'x' else -ang, (sx * o[0], o[1], o[2]))
    return E((a, y0, z0), (b, y1, z1), mat, rot=rot)


def SG(a, b, w, h, mat, up=FRONT, ext=0.0):
    if mat in FULLUV:
        e = seg(a, b, w, h, mat, _PV[0], up, ext)
        for fc in e['faces'].values():
            fc['uv'] = [0, 0, 16, 16]
    else:
        e = seg(a, b, w, h, mat, _PV[0], up, ext, shift=(_rs.random(), _rs.random()))
    e['from'], e['to'] = _clamp_box(e['from'], e['to'])
    return e


def OCTE(lo, hi, mat, k=0.74):
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    ix, iz = (x1 - x0) * (1 - k) / 2, (z1 - z0) * (1 - k) / 2
    def bx(a, b, za, zb):
        if b - a > 16.0:
            m = (a + b) / 2
            return [E((a, y0, za), (m, y1, zb), mat), E((m, y0, za), (b, y1, zb), mat)]
        return [E((a, y0, za), (b, y1, zb), mat)]
    return bx(x0, x1, z0 + iz, z1 - iz) + bx(x0 + ix, x1 - ix, z0, z0 + iz + 0.01) + bx(x0 + ix, x1 - ix, z1 - iz - 0.01, z1)


def SLABS(rows, cz, mat, k=0.72):
    out = []
    for y0, y1, hw, hd in rows:
        out += OCTE((-hw, y0, cz - hd), (hw, y1, cz + hd), mat, k)
    return out


def _norm(v):
    n = math.sqrt(sum(c * c for c in v))
    return tuple(c / n for c in v)


def _cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def _tilt(v, sx, deg, axis):
    a = math.radians(deg * sx)
    ax = _norm(axis)
    c, s = math.cos(a), math.sin(a)
    d = sum(v[i] * ax[i] for i in range(3))
    cr = _cross(ax, v)
    return tuple(v[i] * c + cr[i] * s + ax[i] * d * (1 - c) for i in range(3))


# Iconic silhouette masks for each Godzilla lineage!
MASKS = {
    # Monsterverse Godzilla: dramatic towering jagged maple-leaf coral crests!
    'mv_big': [
        '.....#.....',
        '....###....',
        '.#..###..#.',
        '.##.###.##.',
        '..#######..',
        '#..#####..#',
        '##.#####.##',
        '.#########.',
        '..#######..',
        '.#########.',
        '.#########.',
        '..#######..',
    ],
    'mv_mid': [
        '....#....',
        '...###...',
        '#..###..#',
        '##.###.##',
        '.#######.',
        '#.#####.#',
        '#########',
        '.#######.',
        '.#######.',
    ],
    'mv_small': [
        '...#...',
        '..###..',
        '#.###.#',
        '#######',
        '.#####.',
        '.#####.',
    ],
    # Godzilla Minus One: razor-sharp needle-spiked jagged coral ridges!
    'm1_big': [
        '....#....',
        '....#....',
        '...###...',
        '.#..#..#.',
        '.#.###.#.',
        '..#####..',
        '#.#####.#',
        '#########',
        '.#######.',
        '#.#####.#',
        '#########',
        '.#######.',
    ],
    'm1_mid': [
        '...#...',
        '...#...',
        '..###..',
        '#..#..#',
        '#######',
        '.#####.',
        '#######',
        '.#####.',
    ],
    'm1_small': [
        '..#..',
        '..#..',
        '.###.',
        '#####',
        '.###.',
        '#####',
    ],
    # GxK Evolved (Pink): sleek swept-back crystalline shark-blade spikes!
    'ev_big': [
        '##.........',
        '.###.......',
        '..####.....',
        '..#####..#.',
        '...######.#',
        '...########',
        '..#########',
        '.##########',
        '.#########.',
        '..#######..',
        '..#######..',
    ],
    'ev_mid': [
        '##.......',
        '.###.....',
        '..####.#.',
        '..#######',
        '.########',
        '#########',
        '.#######.',
        '..#####..',
    ],
    'ev_small': [
        '##....',
        '.###..',
        '.#####',
        '######',
        '.####.',
        '.####.',
    ],
    # MechaGodzilla: menacing swept cybernetic turbine-saw fins!
    'fbig': [
        '###........',
        '.###.......',
        '.####......',
        '..####..##.',
        '..#####.###',
        '..#########',
        '.##########',
        '###########',
        '.#########.',
        '.#########.',
    ],
    'fmid': [
        '##......',
        '.###....',
        '.####.#.',
        '..######',
        '.#######',
        '########',
        '.######.',
        '.######.',
    ],
    'fsmall': [
        '##...',
        '.###.',
        '.####',
        '#####',
        '.###.',
        '.###.',
    ],
}


def _rects(mask):
    H = len(mask)
    runs = []
    for r, row in enumerate(mask):
        c = 0
        while c < len(row):
            if row[c] == '#':
                c1 = c
                while c1 + 1 < len(row) and row[c1 + 1] == '#':
                    c1 += 1
                runs.append((c, r, c1))
                c = c1 + 1
            else:
                c += 1
    out = []
    open_ = {}
    for r in range(H):
        cur = {(c0, c1) for (c0, rr, c1) in runs if rr == r}
        for key in list(open_):
            if key not in cur:
                out.append(open_.pop(key))
        for key in cur:
            if key in open_:
                open_[key] = (key[0], open_[key][1], key[1], r)
            else:
                open_[key] = (key[0], r, key[1], r)
    out += open_.values()
    return out


def _erode(mask):
    H, W = len(mask), len(mask[0])
    g = lambda r, c: 0 <= r < H and 0 <= c < W and mask[r][c] == '#'
    return [''.join('#' if g(r, c) and g(r - 1, c) and g(r + 1, c) and g(r, c - 1) and g(r, c + 1) else '.' for c in range(W)) for r in range(H)]


def PLATE(base, spine, out, cell, mask, mats, t=1.2, sink=0.8):
    sp = _norm(spine)
    ou = _norm(out)
    ou = _norm(tuple(ou[i] - sum(ou[j] * sp[j] for j in range(3)) * sp[i] for i in range(3)))
    side = _cross(ou, sp)
    R = [[side[0], ou[0], sp[0]], [side[1], ou[1], sp[1]], [side[2], ou[2], sp[2]]]
    ang = euler(R)
    # Godzilla Minus One: dorsal fins POP OUTWARD when charging the Heat Ray!
    if _KIND[0] == 'minus1' and _CHARGED[0]:
        base = tuple(base[i] + ou[i] * 1.45 for i in range(3))
    rot = None if max(abs(v) for v in ang) < 1e-3 else (ang, tuple(base))
    m = MASKS[mask]
    H, W = len(m), len(m[0])
    out_ = []
    for layer, (mk, th) in enumerate(((m, t), (_erode(m), t + 0.36))):
        for (c0, r0, c1, r1) in _rects(mk):
            lo = (base[0] - th / 2, base[1] + (H - 1 - r1) * cell - sink, base[2] + (c0 - W / 2) * cell)
            hi = (base[0] + th / 2, base[1] + (H - r0) * cell - sink, base[2] + (c1 + 1 - W / 2) * cell)
            if layer:
                lo = (lo[0], lo[1] + 0.05, lo[2] + 0.05)
                hi = (hi[0], hi[1] - 0.05, hi[2] - 0.05)
            e = E(lo, hi, mats[layer], rot=rot)
            uv = [round(c0 / W * 16, 3), round(r0 / H * 16, 3), round((c1 + 1) / W * 16, 3), round((r1 + 1) / H * 16, 3)]
            for fc in e['faces'].values():
                fc['uv'] = list(uv)
            out_.append(e)
    return out_


def _mask_pre():
    return {'atomic': 'mv_', 'minus1': 'm1_', 'evolved': 'ev_', 'mecha': 'f'}[_KIND[0]]


def ROW3(base, spine, out, sizes, side_dx, splay=25.0, side_at=0.0, side_sizes=None, center=True, side=True):
    mecha = _KIND[0] == 'mecha'
    mats = ('fin', 'light') if mecha else ('pedge', 'pcore')
    pre = _mask_pre()
    els = []
    mask, cell = sizes
    # Slightly bolder taller center crest for Godzilla variants!
    boost = 1.06 if _KIND[0] == 'atomic' else (1.12 if _KIND[0] == 'minus1' else (1.08 if _KIND[0] == 'evolved' else 1.04))
    if center:
        els += PLATE(base, spine, out, cell * boost, pre + mask, mats, t=1.3 if not mecha else 1.05)
    if side:
        smask, scell = side_sizes or sizes
        for sx in (1, -1):
            b = tuple(base[i] + (side_dx * sx if i == 0 else 0) + _norm(spine)[i] * side_at for i in range(3))
            els += PLATE(b, spine, _tilt(out, sx, -splay, spine), scell * boost, pre + smask, mats, t=1.05 if not mecha else 0.9)
    return els


def _bio():
    return _KIND[0] != 'mecha'


def _M(bio_mat, mecha_mat):
    return bio_mat if _bio() else mecha_mat


# ==============================================================================
# Sculpted 23 Parts
# ==============================================================================
def _body():
    bio = _bio()
    ev = _KIND[0] == 'evolved'
    m1 = _KIND[0] == 'minus1'
    C = _M('crag', 'steel')
    # Evolved has a sleeker tucked-in waist; Monsterverse & Minus One have massive heavy hips!
    ws = 0.90 if ev else (1.05 if m1 else 1.0)
    L = SLABS([
        (12.8, 15.2, 7.6 * ws, 5.7),
        (15.2, 18.6, 9.2 * ws, 6.6),
        (18.6, 22.0, 9.4 * ws, 6.7),
        (22.0, 24.8, 8.6 * ws, 6.3),
    ], 1.5, _M('crag', 'armor')) + [
        E((-6.8 * ws, 14.0, -6.1), (6.8 * ws, 24.2, -5.0), _M('belly', 'steel')),
        E((-7.4 * ws, 13.5, 7.9), (7.4 * ws, 23.2, 10.1), C),
        E((-5.8 * ws, 12.0, -3.0), (5.8 * ws, 13.2, 6.0), _M('hide', 'dark')),
    ]
    for sx in (1, -1):
        L.append(BX(sx, 8.4 * ws, 10.2 * ws, 14.2, 22.2, -2.6, 6.6, C))
    if bio:
        # Layered heavy Monsterverse belly scutes
        for i, y in enumerate((14.2, 16.8, 19.4, 22.0)):
            w = (5.8 + i * 0.25) * ws
            L.append(E((-w, y, -6.45 - i * 0.05), (w, y + 2.25, -5.65), 'belly'))
        # Osteoderm hip ridges
        for sx in (1, -1):
            for (x0, y0, z0) in ((8.2 * ws, 22.2, -2.0), (8.0 * ws, 22.9, 1.8), (7.4 * ws, 23.4, 5.2)):
                L.append(BX(sx, x0, x0 + 1.8, y0, y0 + 1.5, z0, z0 + 2.4, 'crag'))
            if ev:
                # Evolved glowing bio-energy flank rib vents
                L.append(BX(sx, 8.8 * ws, 9.2 * ws, 19.2, 20.0, -2.2, 2.0, 'pcore'))
        L += ROW3((0.0, 19.4, 9.8), UP, BACK, ('mid', 0.80), 2.7, side_at=0.8, side_sizes=('mid', 0.68))
    else:
        # Upgraded MechaGodzilla armored pelvis & glowing plasma seams
        L += [
            E((-7.0, 15.8, -6.35), (7.0, 16.45, -5.9), 'light'),
            E((-7.0, 19.8, -6.35), (7.0, 20.45, -5.9), 'light'),
            E((-9.25, 20.2, -1.5), (9.25, 21.0, 5.2), 'light'),
            E((-2.2, 13.0, -6.5), (2.2, 17.5, -5.4), 'steel'),
        ]
        for y in (14.4, 17.8, 21.4):
            L.append(E((-6.6, y, -6.35), (6.6, y + 2.6, -5.8), 'armor'))
        for sx in (1, -1):
            L.append(BX(sx, 8.8, 10.4, 16.0, 21.8, -1.8, 5.0, 'armor'))
            L.append(BX(sx, 10.2, 10.55, 17.2, 20.6, -0.8, 3.8, 'vent'))
        L += ROW3((0.0, 19.5, 9.8), UP, BACK, ('mid', 0.82), 2.7, side_at=0.8, side_sizes=('mid', 0.70))
    return L


def _chest():
    bio = _bio()
    ev = _KIND[0] == 'evolved'
    S, C = _M('hide', 'armor'), _M('crag', 'steel')
    # Broad, powerful Monsterverse chest tapering up into thick shoulders
    L = SLABS([
        (23.0, 26.2, 8.0 if ev else 8.4, 6.0),
        (26.2, 30.0, 9.2, 6.6),
        (30.0, 33.8, 9.3, 6.6),
    ], 1.2, _M('crag', 'armor')) + SLABS([
        (33.2, 35.6, 8.5, 5.5),
        (35.6, 37.2, 7.6, 5.0),
    ], 1.65, C) + SLABS([
        (36.6, 38.8, 6.4, 4.0),
    ], 3.3, C) + [
        E((-6.6, 23.5, -6.1), (6.6, 33.2, -5.0), _M('belly', 'steel')),
    ]
    for sx in (1, -1):
        # Sculpted broad chest pectoral slabs
        L += [
            BX(sx, 1.1, 8.3, 28.8, 35.5, -6.1, -3.2, S),
            BX(sx, 8.5, 9.7, 24.6, 33.2, -3.2, 6.2, C),
            BX(sx, 1.0, 7.8, 24.5, 34.4, 7.2, 8.6, C),
        ]
    if bio:
        # Layered chest belly armor & muscular sternum ridge
        for i, y in enumerate((23.6, 26.0, 28.4)):
            w = 5.5 + i * 0.45
            L.append(E((-w, y, -6.55), (w, y + 2.2, -5.95), 'belly'))
        # Sternum ridge & collar osteoderms
        L.append(E((-1.1, 29.2, -6.45), (1.1, 35.4, -5.7), 'crag'))
        for sx in (1, -1):
            L.append(BX(sx, 1.3, 8.0, 34.8, 35.9, -6.35, -3.4, 'crag'))
            # Muscular rib scutes down the chest flanks
            for (x0, y0, z0) in ((7.2, 36.4, -2.8), (5.5, 37.6, 0.5), (8.6, 33.8, 1.2), (8.6, 29.4, -1.2)):
                L.append(BX(sx, x0, x0 + 2.1, y0, y0 + 1.6, z0, z0 + 2.6, 'crag'))
            if ev:
                # Evolved pink chest power veins
                L.append(BX(sx, 2.2, 7.2, 31.2, 32.0, -6.32, -6.05, 'pedge'))
                L.append(BX(sx, 8.9, 9.85, 27.0, 28.0, -2.4, 2.6, 'pcore'))
    else:
        # Upgraded MechaGodzilla angular layered pectoral armor & recessed Proton-Scream Reactor Core!
        for sx in (1, -1):
            for i, (y0, y1, x1) in enumerate(((31.0, 35.4, 8.7), (27.4, 31.4, 8.1), (24.0, 27.8, 7.4))):
                L += [
                    BX(sx, 2.9, x1, y0, y1, -6.65 + i * 0.15, -5.5, 'armor'),
                    BX(sx, 2.9, x1, y1 - 0.45, y1, -6.8 + i * 0.15, -5.5, 'steel'),
                    BX(sx, 2.9, x1, y0, y0 + 0.3, -6.75 + i * 0.15, -5.5, 'dark'),
                ]
            L += [
                BX(sx, 9.2, 10.3, 24.8, 33.4, -4.2, 6.6, 'armor'),
                BX(sx, 10.1, 10.4, 25.4, 32.8, -3.4, 5.8, 'dark'),
                BX(sx, 2.9, 7.8, 28.6, 29.2, -6.2, -5.7, 'light'),
                BX(sx, 2.9, 7.0, 32.2, 32.7, -6.75, -6.4, 'visor'),
                # Heavy twin back jet thrusters
                BX(sx, 1.8, 6.0, 24.2, 28.0, 8.4, 9.9, 'steel'),
                BX(sx, 2.4, 5.4, 24.8, 27.4, 9.8, 10.3, 'light'),
                BX(sx, 9.2, 9.9, 25.8, 31.6, -1.8, 4.8, 'vent'),
            ]
        # Central armored reactor housing + crimson-hot Proton Core
        L += [
            E((-2.8, 29.4, -6.8), (2.8, 34.6, -5.6), 'steel'),
            E((-2.3, 29.9, -7.05), (2.3, 34.1, -6.5), 'dark'),
            E((-1.8, 30.4, -7.25), (1.8, 33.6, -6.6), 'core'),
            E((-3.0, 31.65, -6.95), (3.0, 32.35, -6.45), 'light'),
            E((-0.35, 29.2, -6.95), (0.35, 34.8, -6.45), 'light'),
            E((-6.9, 25.8, -6.5), (6.9, 26.4, -5.95), 'light'),
        ]
    return L


def _plates():
    """The iconic towering dorsal fins between the shoulders!"""
    # Larger dramatic center crest + staggered secondary row + splayed flank fins
    L = ROW3((0.0, 33.4, 8.5), UP, BACK, ('big', 1.06), 3.1, side_at=-2.4, side_sizes=('mid', 1.02), splay=28)
    L += ROW3((0.0, 25.6, 8.5), UP, BACK, ('mid', 0.88), 3.1, side_at=-1.2, side_sizes=('mid', 0.78), splay=27)
    return L


def _neck():
    bio = _bio()
    ev = _KIND[0] == 'evolved'
    S = _M('hide', 'armor')
    # Thick, powerful columnar Monsterverse neck with sculpted gill slits!
    L = [
        E((-5.8, 34.2, -5.2), (5.8, 41.2, 4.2), S),
        E((-5.0, 40.0, -5.6), (5.0, 44.2, 2.8), S),
        E((-3.8, 34.8, -6.0), (3.8, 42.6, -5.1), _M('belly', 'joint')),
    ]
    if bio:
        for sx in (1, -1):
            # Muscular sternocleidomastoid ridges & 3 iconic Monsterverse GILL SLITS per side!
            L.append(BX(sx, 5.1, 6.2, 35.6, 40.8, -3.6, 2.8, 'crag'))
            for i, y in enumerate((36.2, 38.0, 39.8)):
                L.append(BX(sx, 5.75, 6.38, y, y + 0.65, -2.8 + i * 0.15, 1.4 + i * 0.15, 'dark', rot=('x', -14, (sx * 6.0, y, -0.5))))
                if ev:
                    L.append(BX(sx, 5.95, 6.45, y + 0.1, y + 0.5, -2.4 + i * 0.15, 1.0 + i * 0.15, 'pcore', rot=('x', -14, (sx * 6.0, y, -0.5))))
        # Throat armor folds
        for i, y in enumerate((35.4, 37.8, 40.2)):
            L.append(E((-4.1 + i * 0.25, y, -6.25), (4.1 - i * 0.25, y + 1.85, -5.5), 'belly'))
    else:
        # MechaGodzilla segmented armored neck rings & twin hydraulic pistons
        L += [
            E((-6.1, 36.6, -4.8), (6.1, 37.8, 4.4), 'steel'),
            E((-5.3, 40.6, -5.2), (5.3, 41.6, 3.0), 'steel'),
            E((-3.9, 38.2, -6.15), (3.9, 38.9, -5.6), 'light'),
        ]
        for sx in (1, -1):
            L.append(BX(sx, 4.8, 6.3, 35.4, 41.8, -2.2, 1.0, 'joint'))
            L.append(BX(sx, 5.8, 6.4, 36.2, 40.6, 1.2, 3.2, 'vent'))
    L += ROW3((0.0, 38.3, 4.0), UP, BACK, ('small', 0.80), 2.3, side_at=-1.0, side_sizes=('small', 0.64), splay=24)
    L += ROW3((0.0, 42.1, 2.5), UP, BACK, ('small', 0.66), 1.9, side_at=-0.8, side_sizes=('small', 0.52), splay=22)
    return L


def _head():
    bio = _bio()
    m1 = _KIND[0] == 'minus1'
    ev = _KIND[0] == 'evolved'
    if bio:
        # Fiercer sculpted Monsterverse / Minus One / Evolved crocodilian-predator skull!
        snout_w = 3.0 if m1 else (3.1 if ev else 3.3)
        L = [
            E((-4.1, 41.9, -8.2), (4.1, 47.0, 1.2), 'hide'),                       # main cranium
            E((-3.6, 46.2, -7.2), (3.6, 47.5, 0.8), 'crag'),                       # armored skull crown
            E((-snout_w, 41.9, -14.6), (snout_w, 45.2, -7.8), 'hide'),             # longer fiercer snout
            E((-snout_w + 0.45, 42.2, -15.3), (snout_w - 0.45, 44.7, -14.4), 'crag'),  # sculpted snout tip
            E((-3.4, 45.0, -12.6), (3.4, 46.0, -8.8), 'crag'),                     # nasal bridge crest
            E((-2.1, 45.2, -14.8), (2.1, 46.1, -12.0), 'crag'),                    # tapered nose ridge
            E((-3.9, 41.0, 1.0), (3.9, 46.3, 3.2), 'hide'),                        # rear skull crest
            E((-2.7, 41.55, -14.2), (2.7, 41.98, -2.5), 'maw'),                    # glowing atomic palate
            E((-2.3, 41.2, -3.6), (2.3, 42.05, -1.2), 'maw'),                      # glowing atomic throat
        ]
        for sx in (1, -1):
            # Menacing ANGRY angled heavy Monsterverse brow ridge!
            L += [
                BX(sx, 1.8, 4.9, 45.2, 46.9, -9.8, -5.8, 'crag', rot=('z', -10 if sx > 0 else 10, (sx * 3.5, 46.0, -7.8))),
                # Deep-set fierce eye socket + glowing reptilian slit eye
                BX(sx, 2.5, 4.45, 43.2, 45.4, -9.2, -6.4, 'dark'),
                BX(sx, 3.0, 4.55, 43.55, 45.15, -8.9, -6.7, 'eye'),
                # Heavy armored zygomatic cheekbone & lower lid ridge
                BX(sx, 3.4, 4.85, 42.8, 43.45, -9.3, -6.0, 'crag'),
                BX(sx, 3.6, 4.9, 41.7, 43.1, -12.8, -9.0, 'crag'),
                # Sculpted upper lip crease
                BX(sx, snout_w - 0.05, snout_w + 0.14, 41.85, 42.35, -14.4, -3.2, 'dark'),
                # Flared nostril ridge & dark nostrils
                BX(sx, 0.55, 2.2, 45.0, 45.75, -15.1, -13.2, 'crag'),
                BX(sx, 0.85, 1.8, 44.5, 45.15, -15.45, -14.6, 'dark'),
                # Powerful masseter jaw muscle bulges
                BX(sx, 3.6, 4.8, 40.5, 44.0, -7.2, -0.6, 'crag'),
                # Rear ear/horn crests (sharper on Minus One & Evolved!)
                BX(sx, 3.8, 5.1 if (m1 or ev) else 4.7, 45.8, 48.0 if (m1 or ev) else 47.4, -1.6, 1.8, 'crag'),
            ]
            if ev:
                # Evolved sweeping cheek & jaw crystalline spikes!
                L.append(BX(sx, 4.4, 5.6, 42.0, 43.2, -4.4, -0.8, 'pedge', rot=('y', 18, (sx * 4.6, 42.6, -2.5))))
                L.append(BX(sx, 4.2, 5.5, 46.8, 48.4, -0.8, 2.2, 'pedge'))
            if m1:
                # Minus One sharp jagged supraorbital horns
                L.append(BX(sx, 2.6, 4.4, 46.8, 48.2, -7.6, -3.4, 'crag', rot=('x', 16, (sx * 3.5, 47.2, -5.5))))
            # Jagged predatory upper fangs (larger front canines!)
            for i, z in enumerate((-14.2, -12.6, -11.0, -9.4, -7.8, -6.2)):
                h0 = 40.55 if i in (0, 1) else 40.85
                L.append(BX(sx, 1.7 if i else 0.4, snout_w - 0.1, h0, 42.0, z, z + 0.85, 'tooth'))
        L += [E((-0.65, 40.65, -14.6), (0.65, 42.0, -13.7), 'tooth')]
        L += ROW3((0.0, 44.3, 2.8), UP, BACK, ('small', 0.52), 1.6, side=False)
        return L

    # Reworked Monsterverse MechaGodzilla Predator Head!
    L = [
        E((-4.2, 42.0, -8.2), (4.2, 47.4, 1.2), 'armor'),
        E((-3.5, 41.9, -14.6), (3.5, 44.1, -7.8), 'armor'),
        E((-3.1, 42.1, -15.4), (3.1, 43.9, -14.4), 'steel'),                       # beveled steel nose cap
        E((-4.8, 45.2, -9.8), (4.8, 46.8, -6.2), 'steel'),                         # heavy armored predator brow
        E((-4.5, 43.5, -9.0), (4.5, 45.2, -7.2), 'dark'),                          # recessed visor bay
        E((-3.6, 43.9, -13.6), (3.6, 44.7, -8.6), 'steel'),                        # nasal ridge armor
        E((-4.0, 41.0, 1.0), (4.0, 46.6, 3.4), 'armor'),
        E((-1.1, 46.6, -6.8), (1.1, 49.0, 2.4), 'steel'),                          # armored head fin crest
        E((-0.45, 47.3, -4.6), (0.45, 48.0, 1.4), 'visor'),                        # crimson crest sensor strip
        E((-2.7, 41.55, -14.0), (2.7, 41.95, -2.5), 'dark'),
        E((-1.9, 41.2, -3.6), (1.9, 42.05, -1.2), 'core'),                         # Proton Scream throat emitter
    ]
    for sx in (1, -1):
        L += [
            BX(sx, 1.3, 4.45, 43.8, 44.85, -9.15, -7.4, 'visor'),                  # fierce crimson predator visor eyes!
            BX(sx, 3.6, 4.7, 40.5, 43.8, -7.2, -0.8, 'steel'),                     # armored cheek plates
            BX(sx, 4.2, 4.95, 41.5, 42.7, -5.8, -2.0, 'joint'),                    # jaw hydraulic cylinders
            BX(sx, 0.9, 1.7, 42.9, 43.5, -15.5, -15.3, 'visor'),                   # nose targeting lasers
            BX(sx, 3.8, 5.8, 45.6, 47.6, -1.6, 1.8, 'steel'),                      # ear sensor pods
            BX(sx, 4.7, 5.4, 47.0, 49.8, -0.8, 1.6, 'fin'),                        # swept comms antennae
            BX(sx, 4.8, 5.3, 46.2, 46.8, -1.8, -1.4, 'green'),                     # Vorn Armada optic beacon
        ]
        for i, z in enumerate((-14.0, -12.3, -10.6, -8.9, -7.2)):
            L.append(BX(sx, 1.9 if i else 0.35, 3.1, 40.65, 42.0, z, z + 1.05, 'tooth'))
    return L


def _jaw():
    bio = _bio()
    ev = _KIND[0] == 'evolved'
    L = [
        E((-3.0, 38.7, -14.2), (3.0, 41.5, -1.5), _M('hide', 'armor')),
        E((-2.4, 41.2, -13.2), (2.4, 41.65, -2.0), _M('maw', 'core')),
        E((-2.2, 38.3, -11.6), (2.2, 38.85, -2.5), _M('belly', 'steel')),
    ]
    for sx in (1, -1):
        for i, z in enumerate((-13.7, -12.0, -10.3, -8.6, -6.9)):
            L.append(BX(sx, 1.8 if i else 0.4, 2.8, 41.4, 42.35, z, z + 0.85, 'tooth'))
    if bio:
        L += [
            E((-2.5, 38.1, -14.5), (2.5, 39.4, -12.0), 'crag'),
            E((-2.2, 37.9, -9.2), (2.2, 38.45, -3.0), 'belly'),
        ]
        for sx in (1, -1):
            L.append(BX(sx, 3.0, 3.15, 40.6, 41.05, -14.0, -2.0, 'dark'))
        if ev:
            L.append(E((-1.8, 37.7, -14.8), (1.8, 38.6, -12.6), 'pedge'))
    else:
        L += [
            E((-3.25, 39.5, -13.6), (3.25, 40.3, -2.0), 'steel'),
            E((-2.6, 38.2, -14.4), (2.6, 39.4, -12.4), 'steel'),
        ]
    return L


def _arm(sx):
    bio = _bio()
    S = _M('hide', 'armor')
    sh = (sx * 9.6, 32.0, -1.6)
    el_ = (sx * 10.4, 27.6, -3.2)
    L = [SG(sh, el_, 4.3, 4.3, S, up=FRONT, ext=0.8)]
    if bio:
        L += [BX(sx, 7.6, 12.2, 30.2, 35.2, -4.6, 1.0, 'crag')]
    else:
        L += [
            BX(sx, 7.4, 13.0, 30.8, 35.8, -4.8, 1.4, 'steel'),
            BX(sx, 12.8, 13.2, 31.8, 34.6, -3.6, 0.2, 'visor'),
            BX(sx, 9.2, 11.6, 26.8, 29.2, -4.6, -1.8, 'joint'),
        ]
    return L


def _fore(sx):
    bio = _bio()
    ev = _KIND[0] == 'evolved'
    S = _M('hide', 'armor')
    el_ = (sx * 10.4, 27.6, -3.2)
    wr = (sx * 10.4, 25.6, -8.8)
    L = [
        SG(el_, wr, 3.6, 3.6, S, up=UP, ext=0.6),
        BX(sx, 8.8, 12.0, 23.7, 27.1, -11.0, -8.2, S),
    ]
    if bio:
        for i in range(3):
            t = 0.2 + i * 0.3
            c = tuple(el_[k] + (wr[k] - el_[k]) * t for k in range(3))
            L.append(E((c[0] - 1.1, c[1] + 1.4, c[2] - 1.0), (c[0] + 1.1, c[1] + 2.3, c[2] + 1.0), 'crag'))
        if ev:
            # Iconic GxK Evolved Godzilla elbow thagomizer spurs!
            L.append(SG((sx * 11.4, 27.8, -2.8), (sx * 13.2, 29.2, 0.8), 1.3, 1.4, 'pedge', up=UP, ext=0.2))
            L.append(SG((sx * 11.4, 27.8, -2.8), (sx * 12.8, 28.8, 0.2), 0.7, 1.7, 'pcore', up=UP, ext=0.1))
        for dx in (-1.15, 0.0, 1.15):
            L.append(SG((sx * (10.4 + dx), 24.8, -10.6), (sx * (10.4 + dx * 1.25), 23.2, -13.0), 0.85, 0.85, 'claw', up=UP, ext=0.2))
        L.append(SG((sx * 8.9, 25.4, -9.8), (sx * 8.2, 24.0, -11.8), 0.85, 0.85, 'claw', up=UP, ext=0.2))
    else:
        L += [
            BX(sx, 8.7, 12.1, 25.8, 26.6, -9.0, -7.8, 'light'),
            BX(sx, 8.9, 11.9, 23.5, 26.8, -11.9, -10.7, 'steel'),
            BX(sx, 11.6, 12.3, 24.2, 26.2, -9.8, -4.6, 'armor'),
        ]
        for dx in (-0.95, 0.0, 0.95):
            L.append(SG((sx * (10.4 + dx), 24.4, -11.6), (sx * (10.4 + dx), 23.2, -13.2), 0.85, 0.85, 'tooth', up=UP, ext=0.15))
    return L


def _thigh(sx):
    bio = _bio()
    m1 = _KIND[0] == 'minus1'
    S, C = _M('hide', 'armor'), _M('crag', 'steel')
    # Tree-trunk kaiju thighs (even heavier on Minus One!)
    extra = 0.7 if m1 else 0.0
    L = [
        BX(sx, 2.7, 12.2 + extra, 9.0, 20.2, -4.4, 7.2, S),
        BX(sx, 11.6, 13.0 + extra, 11.0, 18.4, -2.2, 5.2, C),
        BX(sx, 3.5, 11.4 + extra, 10.0, 18.8, -5.1, -4.0, C),
    ]
    if bio:
        L += [
            BX(sx, 11.5, 13.2 + extra, 11.8, 17.4, -1.6, 4.6, 'hide'),
            BX(sx, 4.2, 10.6, 16.0, 19.6, -5.5, -4.7, 'crag'),
        ]
    else:
        L += [
            BX(sx, 12.8, 13.2, 11.8, 17.2, 1.0, 1.8, 'light'),
            BX(sx, 3.5, 11.4, 9.3, 10.2, -4.7, 6.7, 'joint'),
            BX(sx, 12.4, 13.6, 12.8, 19.6, -3.8, 1.0, 'armor'),
            BX(sx, 12.4, 13.7, 19.2, 19.7, -4.0, 1.2, 'steel'),
            BX(sx, 4.0, 11.0, 15.6, 19.8, -5.6, -4.6, 'armor'),
            BX(sx, 4.0, 11.0, 19.3, 19.8, -5.75, -4.6, 'steel'),
        ]
    return L


def _shin(sx):
    bio = _bio()
    S, C = _M('hide', 'armor'), _M('crag', 'steel')
    L = [
        BX(sx, 3.7, 11.5, 2.2, 10.2, -1.7, 6.5, S),
        BX(sx, 4.5, 10.7, 6.0, 10.8, -2.6, -1.4, C),
        BX(sx, 4.4, 10.9, 2.6, 7.2, 6.2, 7.2, C),
    ]
    if not bio:
        L += [
            BX(sx, 6.8, 8.4, 2.8, 8.2, -1.95, -1.55, 'light'),
            BX(sx, 4.5, 6.6, 3.0, 9.4, -2.35, -1.6, 'armor'),
            BX(sx, 8.6, 10.7, 3.0, 9.4, -2.35, -1.6, 'armor'),
            BX(sx, 11.3, 12.0, 3.2, 9.2, -0.8, 5.6, 'armor'),
            BX(sx, 11.85, 12.1, 3.8, 8.6, -0.1, 4.9, 'dark'),
        ]
    return L


def _foot(sx):
    bio = _bio()
    S = _M('hide', 'armor')
    L = [
        BX(sx, 3.3, 11.9, 0.0, 3.5, -5.5, 5.7, S),
        BX(sx, 4.3, 10.9, 3.0, 4.5, -3.1, 5.1, S),
    ]
    for (x0, x1) in ((3.5, 6.0), (6.4, 8.8), (9.2, 11.7)):
        L.append(BX(sx, x0, x1, 0.0, 2.6, -8.0, -5.2, S))
        L.append(BX(sx, x0 + 0.35, x1 - 0.35, 0.0, 1.7, -9.6, -7.8, _M('claw', 'tooth')))
    if bio:
        L.append(BX(sx, 6.5, 8.7, 0.0, 1.5, 5.5, 7.4, 'claw'))
    else:
        L += [
            BX(sx, 5.3, 9.9, 0.4, 3.1, 5.6, 6.8, 'steel'),
            BX(sx, 5.9, 9.3, 0.9, 2.6, 6.7, 7.15, 'light'),
        ]
    return L


def _taildir(i):
    a, b = TAILPTS[i], TAILPTS[i + 1]
    return _norm(tuple(b[k] - a[k] for k in range(3)))


TAILW = [
    (13.2, 12.2, 11.6, 10.8),
    (11.0, 10.2, 9.0, 8.4),
    (8.6, 8.0, 6.4, 6.0),
    (6.0, 5.6, 2.5, 2.5),
]
TAILPL = [
    (('mid', 0.84), ('mid', 0.70), 2.5),
    (('mid', 0.72), ('small', 0.78), 2.1),
    (('small', 0.84), ('small', 0.68), 1.6),
    (('small', 0.64), ('small', 0.50), 1.1),
]


def _tail(i):
    bio = _bio()
    ev = _KIND[0] == 'evolved'
    S = _M('hide', 'armor')
    a, b = TAILPTS[i], TAILPTS[i + 1]
    w0, h0, w1, h1 = TAILW[i]
    m = tuple((a[k] + b[k]) / 2 for k in range(3))
    d = _taildir(i)
    up = _norm((0.0, d[2], -d[1]))
    L = []
    if i:
        pw, ph = TAILW[i - 1][2], TAILW[i - 1][3]
        L.append(SG(tuple(a[k] - d[k] * 1.6 for k in range(3)), tuple(a[k] + d[k] * 1.6 for k in range(3)), pw * 0.94, ph * 0.94, S, up=UP))
        L.append(SG(tuple(a[k] - d[k] * 1.2 for k in range(3)), tuple(a[k] + d[k] * 1.2 for k in range(3)), pw * 0.72, ph * 1.02, S, up=UP))
    L.append(SG(a, m, w0, h0, S, up=UP, ext=0.3))
    L.append(SG(m, b, (w0 + w1) / 2 * 0.98, (h0 + h1) / 2 * 0.98, S, up=UP, ext=0.3 if i < 3 else 0.0))
    if i == 3:
        L.append(SG(tuple(b[k] - d[k] * 1.5 for k in range(3)), tuple(b[k] + d[k] * 2.6 for k in range(3)), w1, h1, _M('crag', 'steel'), up=UP))
        if ev:
            # Iconic GxK Evolved Godzilla crystalline tail-tip thagomizer blades!
            for sx in (1, -1):
                base_pt = tuple(b[k] - d[k] * 1.4 + (sx * 1.4 if k == 0 else 0) for k in range(3))
                tip_pt = tuple(b[k] + d[k] * 3.2 + (sx * 3.6 if k == 0 else 0) for k in range(3))
                L.append(SG(base_pt, tip_pt, 0.9, 1.4, 'pedge', up=UP, ext=0.1))
                L.append(SG(base_pt, tip_pt, 0.5, 1.7, 'pcore', up=UP, ext=0.0))
        elif not bio:
            # MechaGodzilla plasma tail drill/blade tip!
            L.append(SG(tuple(b[k] + d[k] * 1.6 for k in range(3)), tuple(b[k] + d[k] * 4.4 for k in range(3)), 1.6, 1.6, 'fin', up=UP))
            L.append(SG(tuple(b[k] + d[k] * 1.9 for k in range(3)), tuple(b[k] + d[k] * 4.0 for k in range(3)), 0.7, 2.0, 'light', up=UP))
    belly = _M('belly', 'steel')
    L.append(SG(tuple(a[k] - up[k] * (h0 / 2 - 0.2) for k in range(3)), tuple(b[k] - up[k] * (h1 / 2 - 0.4) for k in range(3)), w0 * 0.62, 0.9, belly, up=UP))
    if bio:
        for t in (0.25, 0.6, 0.9):
            c = tuple(a[k] + (b[k] - a[k]) * t for k in range(3))
            w = w0 + (w1 - w0) * t
            for sx in (1, -1):
                L.append(SG(
                    tuple(c[k] - d[k] * 1.2 + (sx * (w / 2 + 0.05) if k == 0 else 0) for k in range(3)),
                    tuple(c[k] + d[k] * 1.2 + (sx * (w / 2 + 0.05) if k == 0 else 0) for k in range(3)),
                    0.65, 1.35, 'crag', up=UP,
                ))
    else:
        for t in (0.3, 0.75):
            c = tuple(a[k] + (b[k] - a[k]) * t for k in range(3))
            w = w0 + (w1 - w0) * t
            h = h0 + (h1 - h0) * t
            L.append(SG(tuple(c[k] - d[k] * 0.75 for k in range(3)), tuple(c[k] + d[k] * 0.75 for k in range(3)), w + 0.55, h + 0.55, 'steel', up=UP))
        c = tuple(a[k] + (b[k] - a[k]) * 0.52 for k in range(3))
        w = w0 + (w1 - w0) * 0.52
        for sx in (1, -1):
            L.append(SG(
                tuple(c[k] - d[k] * 2.5 + (sx * (w / 2 + 0.08) if k == 0 else 0) for k in range(3)),
                tuple(c[k] + d[k] * 2.5 + (sx * (w / 2 + 0.08) if k == 0 else 0) for k in range(3)),
                0.45, 0.85, 'light', up=UP,
            ))
    (cm, sm, dx) = TAILPL[i]
    pre = _mask_pre()
    for t, cmask in ((0.25, cm), (0.72, (cm[0], cm[1] * 0.92))):
        c = tuple(a[k] + (b[k] - a[k]) * t for k in range(3))
        h = h0 + (h1 - h0) * t
        base = tuple(c[k] + up[k] * (h / 2 - 0.1) for k in range(3))
        L += ROW3(base, tuple(-v for v in d), up, cmask, dx, side_at=-0.22 * (len(MASKS[pre + cmask[0]][0]) * cmask[1]), side_sizes=sm, splay=28)
    return L


def _saddle():
    bio = _bio()
    tilt = ('x', -16.0, (0.0, 38.5, 4.0))
    if bio:
        L = [
            E((-5.2, 38.2, -0.2), (5.2, 39.2, 8.6), 'leather', rot=tilt),
            E((-3.0, 39.0, 1.0), (3.0, 40.3, 7.4), 'leather', rot=tilt),
            E((-3.2, 39.8, 6.8), (3.2, 43.0, 8.2), 'leather', rot=tilt),
            E((-1.3, 39.8, 0.4), (1.3, 41.8, 1.6), 'steel', rot=tilt),
            E((-0.5, 41.8, 0.5), (0.5, 42.3, 1.5), 'stud', rot=tilt),
            E((-8.75, 34.6, 1.2), (8.75, 35.4, 2.6), 'strap'),
            E((-6.3, 37.6, 1.2), (6.3, 38.8, 2.6), 'strap'),
        ]
        for sx in (1, -1):
            L += [
                BX(sx, 5.0, 6.4, 34.0, 38.8, -0.2, 8.0, 'leather', rot=tilt),
                BX(sx, 5.8, 6.6, 31.0, 34.2, 3.4, 4.4, 'strap', rot=tilt),
                BX(sx, 5.6, 7.0, 30.4, 31.2, 2.8, 5.0, 'steel', rot=tilt),
                BX(sx, 2.0, 2.8, 40.6, 41.6, 7.6, 8.4, 'stud', rot=tilt),
                BX(sx, 8.6, 8.9, 34.4, 35.6, 1.4, 2.4, 'stud'),
            ]
        return L
    L = [
        E((-5.2, 38.2, -0.2), (5.2, 39.2, 8.6), 'armor', rot=tilt),
        E((-3.0, 39.0, 1.0), (3.0, 40.3, 7.4), 'seat', rot=tilt),
        E((-3.2, 39.8, 6.6), (3.2, 44.4, 8.2), 'seat', rot=tilt),
        E((-3.6, 43.6, 6.4), (3.6, 44.8, 8.6), 'steel', rot=tilt),
        E((-4.6, 38.8, -1.6), (4.6, 41.6, 0.6), 'armor', rot=tilt),
        E((-3.4, 41.6, -1.2), (3.4, 42.0, 0.3), 'steel', rot=tilt),
        E((-2.4, 40.0, 0.62), (2.4, 41.4, 0.82), 'screen', rot=tilt),
        E((2.8, 41.2, 0.62), (3.6, 42.0, 0.85), 'green', rot=tilt),
        E((-3.6, 41.2, 0.62), (-2.8, 42.0, 0.85), 'visor', rot=tilt),
    ]
    for sx in (1, -1):
        L += [
            BX(sx, 3.0, 4.4, 40.0, 41.6, 1.6, 7.0, 'steel', rot=tilt),
            BX(sx, 4.6, 6.2, 34.0, 39.2, -0.6, 8.4, 'armor', rot=tilt),
            BX(sx, 6.15, 6.4, 35.0, 35.6, 0.4, 7.4, 'light', rot=tilt),
        ]
    return L


def _pod(sx):
    if _bio():
        L = [
            BX(sx, 8.0, 11.6, 34.4, 37.0, -2.8, 3.4, 'crag'),
            BX(sx, 8.6, 10.8, 36.4, 38.0, -1.6, 2.4, 'crag'),
        ]
        if _KIND[0] == 'evolved':
            # Evolved armored shoulder crest spur
            L.append(BX(sx, 9.6, 11.8, 37.4, 39.0, -0.8, 2.2, 'pedge'))
        return L
    return [
        BX(sx, 9.0, 15.0, 36.0, 40.6, -3.6, 4.8, 'armor'),
        BX(sx, 9.4, 14.6, 40.4, 41.0, -3.2, 4.4, 'steel'),
        BX(sx, 9.4, 14.6, 36.4, 40.2, -4.0, -3.4, 'steel'),
        BX(sx, 11.9, 12.1, 36.4, 40.2, -4.15, -3.95, 'dark'),
        BX(sx, 9.4, 14.6, 38.2, 38.4, -4.15, -3.95, 'dark'),
        BX(sx, 13.5, 14.2, 39.3, 39.9, -4.15, -3.95, 'green' if sx < 0 else 'visor'),
        BX(sx, 8.4, 9.4, 35.0, 38.2, -1.0, 2.2, 'joint'),
        BX(sx, 15.0, 15.35, 37.0, 39.6, -2.2, 3.8, 'vent'),
    ]


def _build_part(kind, part, charged=False):
    _KIND[0] = kind
    _CHARGED[0] = charged
    _PV[0] = PIVOT[part]
    _rs.seed({'atomic': 5, 'minus1': 7, 'evolved': 9, 'mecha': 6}[kind] * 31 + PARTS.index(part))
    if part == 'body': return _body()
    if part == 'chest': return _chest()
    if part == 'neck': return _neck()
    if part == 'head': return _head()
    if part == 'jaw': return _jaw()
    if part == 'plates': return _plates()
    if part == 'saddle': return _saddle()
    if part.startswith('arm'): return _arm(1 if part.endswith('r') else -1)
    if part.startswith('fore'): return _fore(1 if part.endswith('r') else -1)
    if part.startswith('thigh'): return _thigh(1 if part.endswith('r') else -1)
    if part.startswith('shin'): return _shin(1 if part.endswith('r') else -1)
    if part.startswith('foot'): return _foot(1 if part.endswith('r') else -1)
    if part.startswith('pod'): return _pod(1 if part.endswith('r') else -1)
    if part.startswith('tail'): return _tail(int(part[-1]) - 1)
    raise ValueError(part)


def _finish_model(els, kind, charged=False, recolor_map=None):
    lt = LIGHT[kind]
    ch = CHARGE[kind] if charged else {}
    out = []
    used = set()
    for e in els:
        faces = {}
        first_mat = None
        for f, fc in e['faces'].items():
            m = fc['texture'][1:]
            m = ch.get(m, m)
            if first_mat is None:
                first_mat = m
            tkey = tex_name(m, kind)
            faces[f] = dict(fc, texture='#' + tkey)
            used.add((tkey, m))
        ne = dict(e, faces=faces)
        ne.pop('light_emission', None)
        L = lt.get(first_mat, 0)
        if L:
            ne['light_emission'] = L
        for v in ne['from'] + ne['to']:
            assert -16.0 <= v <= 32.0, (kind, first_mat, ne['from'], ne['to'])
        for fc in ne['faces'].values():
            assert all(0.0 <= t <= 16.0 for t in fc['uv']), (kind, first_mat, fc['uv'])
        out.append(ne)
    tex_dict = {}
    for tkey, m in sorted(used):
        if recolor_map and tkey in recolor_map:
            tex_dict[tkey] = recolor_map[tkey]
        else:
            tex_dict[tkey] = f'bm:item/b/{tkey}'
    first_tex = next(iter(tex_dict.values()))
    tex_dict['particle'] = first_tex
    return {'textures': tex_dict, 'display': DISPLAY, 'elements': out}


def generate_assets(existing_rp_textures=None):
    """Return {rp_rel_path: bytes} for all 4 reworked Godzilla/MechaGodzilla rigs + c2..c7 refreshed geometry.

    existing_rp_textures: optional set of existing `assets/bm/textures/item/b/<name>.png` basenames (without .png)
    so `_c2.._c7` recolor costumes only point to existing `_cN` textures (falling back cleanly to base `rx_a_*`).
    """
    existing = set(existing_rp_textures or ())
    files = {}

    # 1. Generate all 64x64 procedural textures for atomic, minus1, evolved, mecha
    for kind in KINDS:
        for mat, png_bytes in textures_of(kind).items():
            tkey = tex_name(mat, kind)
            files[f'assets/bm/textures/item/b/{tkey}.png'] = png_bytes

    # 2. Generate models & item defs for all 4 kinds (23 parts + 7 charged = 30 per kind = 120 models)
    for kind in KINDS:
        for part in PARTS:
            variants = (False, True) if part in PLATED else (False,)
            for ch in variants:
                raw = _build_part(kind, part, charged=ch)
                mid = model_id(part, kind, charged=ch)
                model_obj = _finish_model(raw, kind, charged=ch)
                files[f'assets/bm/models/item/{mid}.json'] = json.dumps(model_obj, separators=(',', ':')).encode('utf-8')
                files[f'assets/bm/items/{mid}.json'] = json.dumps(
                    {'model': {'type': 'minecraft:model', 'model': f'bm:item/{mid}'}},
                    separators=(',', ':'),
                ).encode('utf-8')

                # Refresh existing atomic recolor costumes (_c2.._c7) to use the new Monsterverse sculpt!
                if kind == 'atomic' and existing:
                    for cnum in range(2, 8):
                        suf = f'_c{cnum}'
                        rmap = {}
                        for mat in ('hide', 'crag', 'belly', 'claw', 'tooth', 'dark', 'eye', 'maw',
                                    'pedge', 'pcore', 'pedge_c', 'pcore_c', 'leather', 'strap', 'steel', 'stud'):
                            tkey = tex_name(mat, 'atomic')
                            cand = f'{tkey}{suf}'
                            if cand in existing:
                                rmap[tkey] = f'bm:item/b/{cand}'
                        c_model = _finish_model(raw, 'atomic', charged=ch, recolor_map=rmap)
                        cmid = f'{mid}{suf}'
                        files[f'assets/bm/models/item/{cmid}.json'] = json.dumps(c_model, separators=(',', ':')).encode('utf-8')
                        files[f'assets/bm/items/{cmid}.json'] = json.dumps(
                            {'model': {'type': 'minecraft:model', 'model': f'bm:item/{cmid}'}},
                            separators=(',', ':'),
                        ).encode('utf-8')

    return files


if __name__ == '__main__':
    out = generate_assets()
    pngs = sum(1 for k in out if k.endswith('.png'))
    mods = sum(1 for k in out if '/models/' in k)
    itms = sum(1 for k in out if '/items/' in k)
    print(f'rex_rework_art self-test OK: {pngs} textures, {mods} models, {itms} item defs')
