"""3.8i: WEARABLE ACCESSORIES (life/Accessories) — 8 categories (47 3D voxel models) for followers, kept on at home and when summoned:
  hat    Hats (8)                 neck   Necklaces (6)            back   Backpacks (6)            scarf  Scarves & Cloaks (6)
  hair   Hair Accents (6)         wrist  Wristwear (5)            buddy  Shoulder Buddies (5)     waist  Waist / Belt Charms (5)

Convention (matches eyewear_art.py + ClientBodies.fitted):
  - Model space is [0..16] centered at [8, 8, 8]; north (-Z) faces FORWARD, south (+Z) faces BACKWARD, +Y is UP.
  - All 47 models share one clean 64x64 RGBA palette (assets/bm/textures/block/accessories.png); each swatch is a 4x4 tile (16x16 grid = 256 swatches)
    with bright/mid/dark tones so top/front/side faces have natural voxel shading and zero UV bleed.
apply(root): called by gen_rp.py right after eyewear_art; standalone run tests/applies directly to out_p2/BlackMarket_RP (or a given dir)."""
import json, math, os, struct, sys, zlib
try:
    from PIL import Image
except ImportError:
    Image = None

HERE = os.path.dirname(os.path.abspath(__file__))

# ------------------------------------------------------------------------------------------------ palette (64x64 = 16x16 grid of 4x4 swatches)
PALETTE = {}
PALETTE_LIST = []


def col(name, rgb, alpha=255):
    if name not in PALETTE:
        idx = len(PALETTE_LIST)
        PALETTE[name] = idx
        PALETTE_LIST.append((rgb[0], rgb[1], rgb[2], alpha))
    return PALETTE[name]


def _uv(idx):
    gx, gy = idx % 16, idx // 16
    # UV in Minecraft model json is [0..16] normalized across the 64x64 texture -> 1 tile = 1.0 UV unit!
    return [round(gx + 0.15, 3), round(gy + 0.15, 3), round(gx + 0.85, 3), round(gy + 0.85, 3)]


def shade_rgb(rgb, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in rgb)


# Register named material pairs (base + darker side automatically)
MATS = {
    'red': (210, 52, 58), 'red_hi': (236, 86, 88), 'crimson': (156, 28, 42),
    'lav': (182, 146, 228), 'lav_hi': (212, 184, 246), 'purple': (122, 62, 178), 'indigo': (58, 44, 128),
    'straw': (232, 200, 124), 'straw_dk': (196, 158, 84), 'cream': (246, 240, 224), 'white': (246, 248, 252),
    'sky': (110, 188, 242), 'cobalt': (46, 98, 198), 'navy': (32, 48, 96), 'teal': (56, 178, 176),
    'gold': (244, 202, 74), 'gold_hi': (255, 232, 132), 'bronze': (176, 124, 62), 'silver': (212, 220, 232),
    'leather': (138, 84, 46), 'leather_dk': (92, 54, 28), 'tan': (198, 156, 104), 'wicker': (196, 146, 78),
    'black': (36, 36, 44), 'charcoal': (60, 60, 72),
    'pink': (244, 142, 186), 'pink_hi': (255, 184, 214), 'rose': (224, 70, 114),
    'green': (58, 134, 72), 'forest': (38, 96, 52), 'emerald': (46, 206, 118), 'leaf': (74, 168, 72),
    'amethyst': (176, 94, 244), 'amethyst_hi': (222, 164, 255),
    'cyan': (82, 228, 244), 'magenta': (236, 84, 204), 'amber': (255, 186, 62), 'yellow': (252, 226, 94),
    'orange': (236, 136, 52), 'coral': (242, 108, 96),
    'rat_purp': (134, 92, 178), 'rat_lt': (168, 128, 212),
    'bender': (214, 186, 146), 'bender_ear': (138, 94, 58), 'henry': (232, 144, 62), 'henry_st': (184, 94, 34),
    'nia': (118, 92, 156), 'nia_lt': (164, 138, 202), 'goose': (248, 212, 86),
    'glow': (255, 246, 184),
}

MAT_IDX = {}
for _k, _rgb in MATS.items():
    MAT_IDX[_k] = (col(_k + '_t', shade_rgb(_rgb, 1.07)), col(_k + '_m', _rgb), col(_k + '_d', shade_rgb(_rgb, 0.78)))


class Builder:
    def __init__(self):
        self.els = []

    def box(self, x1, y1, z1, x2, y2, z2, mat, rot=None, shade=True, light=0):
        """mat: a color (MATS), or (color, what it's made of): matpaint paints it"""
        el = {'from': [round(min(x1, x2), 3), round(min(y1, y2), 3), round(min(z1, z2), 3)], 'to': [round(max(x1, x2), 3), round(max(y1, y2), 3), round(max(z1, z2), 3)], 'k': mat}
        if not shade: el['shade'] = False; el['light_emission'] = 12
        if light: el['light_emission'] = light
        if rot: el['rotation'] = rot
        self.els.append(el)
        return self

    def round(self, y0, y1, r, mat, rz=None, c=(8, 8), cut=.3, rot=None):
        """a round of it: three boxes crossed, so its corners are cut (r: half as wide as it is; rz: half as deep)"""
        rz = rz or r; k = 1 - cut; m = 1 - cut * .42
        for i, (u, v) in enumerate(((r, rz * k), (r * k, rz), (r * m, rz * m))): e = .012 * i; self.box(c[0] - u, y0 + e, c[1] - v, c[0] + u, y1 - e, c[1] + v, mat, rot)
        return self

    def ring(self, y0, y1, r, t, mat, rz=None, c=(8, 8), cut=.26, shade=True):
        """a ring, its corners cut: r half its width outside, t thick"""
        rz = rz or r; x, z = c; g, h = r * cut, rz * cut
        for sz in (-1, 1): self.box(x - r + g, y0, z + sz * rz, x + r - g, y1, z + sz * (rz - t), mat, shade=shade)
        for sx in (-1, 1): self.box(x + sx * r, y0, z - rz + h, x + sx * (r - t), y1, z + rz - h, mat, shade=shade)
        for sx in (-1, 1):
            for sz in (-1, 1):
                q = (x + sx * (r - g / 2 - t * .28), z + sz * (rz - h / 2 - t * .28)); L = math.hypot(g, h) / 2 + t * .3
                self.box(q[0] - L, y0 + .01, q[1] - t / 2, q[0] + L, y1 - .01, q[1] + t / 2, mat, {'axis': 'y', 'angle': 45 if sx * sz < 0 else -45, 'origin': [q[0], (y0 + y1) / 2, q[1]]}, shade=shade)
        return self


# (4.4: what each color's made of, unless a piece says otherwise)
MADE = {'red': 'knit', 'lav': 'knit', 'cream': 'felt', 'white': 'felt', 'straw': 'straw', 'straw_dk': 'wicker', 'wicker': 'wicker', 'leather': 'leather', 'leather_dk': 'leather', 'tan': 'cloth', 'gold': 'gold', 'gold_hi': 'gold', 'bronze': 'metal', 'silver': 'metal',
        'charcoal': 'metal', 'black': 'felt', 'amethyst': 'gem', 'amethyst_hi': 'gem', 'emerald': 'gem', 'cyan': 'gem', 'magenta': 'gem', 'amber': 'glow', 'leaf': 'leaf', 'pink': 'ribbon', 'pink_hi': 'ribbon', 'rose': 'ribbon', 'lav_hi': 'ribbon', 'rat_purp': 'fur', 'rat_lt': 'fur',
        'forest': 'cloth', 'green': 'cloth', 'cobalt': 'cloth', 'navy': 'cloth', 'indigo': 'felt', 'crimson': 'ribbon', 'yellow': 'felt', 'coral': 'cloth', 'teal': 'cloth', 'sky': 'knit'}
ATLAS = None


def painted(els):
    """each box, in what it's made of"""
    global ATLAS
    import matpaint
    want = lambda k: k if isinstance(k, tuple) else (k, MADE.get(k, 'cloth'))
    if ATLAS is None:
        ks = sorted({want(e['k']) for f in ITEMS.values() for e in f() if 'k' in e}); ATLAS = matpaint.Atlas({k: (MATS[k[0]], k[1]) for k in ks}, tex='#p')
    out = []
    for e in els:
        if 'k' in e: e = dict(e); k = want(e.pop('k')); e['faces'] = ATLAS.faces(e['from'], e['to'], k)
        out.append(e)
    return out


def rot(axis, angle, origin):
    return {'axis': axis, 'angle': angle, 'origin': origin}


# ------------------------------------------------------------------------------------------------ 1. HATS (bottom hugs y=8.0)
def build_beanie(main_mat, pom_mat):
    b = Builder()
    b.round(7.5, 10.1, 6.35, main_mat, cut=.12)             # the cuff, turned up
    b.round(7.7, 8.0, 6.5, main_mat, cut=.12); b.round(9.6, 9.9, 6.5, main_mat, cut=.12)
    b.round(10.0, 12.2, 5.9, main_mat, cut=.2); b.round(12.2, 13.7, 5.0, main_mat, cut=.3); b.round(13.7, 14.6, 3.5, main_mat, cut=.34)
    b.round(14.3, 17.2, 1.75, (pom_mat, 'fur'), cut=.34); b.box(6.7, 14.0, 6.7, 9.3, 17.6, 9.3, (pom_mat, 'fur'))
    return b.els


def build_sun_hat():
    """4.1f: Rich woven straw sun hat with dedicated 64x64 braided straw & stitched ribbon texture (bm:block/acc_straw_hat)."""
    els = []

    def tbox(x1, y1, z1, x2, y2, z2, uv_top, uv_side, uv_bot=None, r=None):
        if uv_bot is None:
            uv_bot = uv_side
        faces = {
            'up': {'uv': uv_top, 'texture': '#p'},
            'down': {'uv': uv_bot, 'texture': '#p'},
            'north': {'uv': uv_side, 'texture': '#p'},
            'south': {'uv': uv_side, 'texture': '#p'},
            'east': {'uv': uv_side, 'texture': '#p'},
            'west': {'uv': uv_side, 'texture': '#p'},
        }
        el = {
            'from': [round(min(x1, x2), 3), round(min(y1, y2), 3), round(min(z1, z2), 3)],
            'to': [round(max(x1, x2), 3), round(max(y1, y2), 3), round(max(z1, z2), 3)],
            'faces': faces,
        }
        if r:
            el['rotation'] = r
        els.append(el)

    UV_BRIM = [0.1, 0.1, 7.9, 7.9]          # concentric braided straw brim top
    UV_SIDE = [8.1, 0.15, 15.9, 4.65]       # horizontal basketweave straw crown sides (matched pixel density)
    UV_SIDE_THIN = [8.1, 0.15, 15.9, 1.85]  # narrow straw weave strip (brim edges / upper tier)
    UV_TOP = [0.2, 8.2, 7.8, 15.8]          # coiled straw crown top
    UV_RIBBON = [8.1, 8.1, 15.9, 11.9]      # sky-blue grosgrain ribbon with cream stitch trim
    UV_RIBBON_SOLID = [9.0, 9.0, 15.0, 11.0]  # solid ribbon fabric for bow knot & tails
    UV_UNDER = [8.1, 12.1, 15.9, 15.9]      # shadowed woven straw underside

    # Subtle head-hugging lower crown cuff so the hat seats snugly onto the head with zero air gap
    tbox(1.7, 7.05, 1.7, 14.3, 7.75, 14.3, UV_UNDER, UV_UNDER, UV_UNDER)
    # Rounded wide sun-hat brim (clean stepped octagonal profile, zero corner gaps or z-fighting)
    tbox(-1.3, 7.82, -1.3, 17.3, 8.48, 17.3, UV_BRIM, UV_SIDE_THIN, UV_UNDER)
    tbox(-2.45, 7.60, 0.4, 18.45, 8.26, 15.6, UV_BRIM, UV_SIDE_THIN, UV_UNDER)
    tbox(0.4, 7.64, -2.45, 15.6, 8.30, 18.45, UV_BRIM, UV_SIDE_THIN, UV_UNDER)
    # Stitched grosgrain sky-blue ribbon band
    tbox(1.4, 8.48, 1.4, 14.6, 9.95, 14.6, UV_RIBBON_SOLID, UV_RIBBON, UV_RIBBON_SOLID)
    # Sculpted 3-tier rounded woven straw crown (wide enough to comfortably enclose hair without clipping)
    tbox(1.65, 9.95, 1.65, 14.35, 12.55, 14.35, UV_TOP, UV_SIDE, UV_UNDER)
    tbox(2.55, 12.55, 2.55, 13.45, 13.65, 13.45, UV_TOP, UV_SIDE_THIN, UV_UNDER)
    tbox(3.9, 13.65, 3.9, 12.1, 14.2, 12.1, UV_TOP, UV_SIDE_THIN, UV_UNDER)
    # Ribbon bow & twin fluttering tails on back-right (cleanly above brim)
    tbox(0.8, 8.75, 11.4, 2.0, 9.85, 12.7, UV_RIBBON_SOLID, UV_RIBBON_SOLID)
    tbox(0.55, 8.85, 9.7, 1.65, 10.05, 11.5, UV_RIBBON, UV_RIBBON, UV_RIBBON_SOLID, rot('x', 14, [1.1, 9.3, 11.5]))
    tbox(0.55, 8.85, 12.6, 1.65, 10.05, 14.4, UV_RIBBON, UV_RIBBON, UV_RIBBON_SOLID, rot('x', -14, [1.1, 9.3, 12.6]))
    tbox(0.85, 8.52, 12.9, 1.7, 9.3, 15.8, UV_RIBBON_SOLID, UV_RIBBON, UV_RIBBON_SOLID, rot('x', -12, [1.25, 9.0, 12.9]))
    tbox(1.55, 8.54, 13.4, 2.4, 9.25, 16.2, UV_RIBBON_SOLID, UV_RIBBON, UV_RIBBON_SOLID, rot('y', 18, [1.7, 8.9, 13.4]))
    return els


def write_png_rgba(path, w, h, buf):
    if Image is not None:
        im = Image.frombytes('RGBA', (w, h), bytes(buf))
        im.save(path)
        return
    def _chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)
    stride = w * 4
    raw = b''.join(b'\x00' + bytes(buf[y * stride:(y + 1) * stride]) for y in range(h))
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + _chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)) + _chunk(b'IDAT', zlib.compress(raw, 9)) + _chunk(b'IEND', b''))


def generate_straw_hat_texture(path):
    """Build a crisp 64x64 hand-woven golden straw + stitched sky-blue grosgrain ribbon texture."""
    import math, random
    w, h = 64, 64
    buf = bytearray(w * h * 4)
    rng = random.Random(4106)

    def put(x, y, rgb, a=255):
        o = (y * w + x) * 4
        buf[o] = max(0, min(255, int(rgb[0])))
        buf[o + 1] = max(0, min(255, int(rgb[1])))
        buf[o + 2] = max(0, min(255, int(rgb[2])))
        buf[o + 3] = a

    def mix(c1, c2, t):
        return (c1[0] + (c2[0] - c1[0]) * t, c1[1] + (c2[1] - c1[1]) * t, c1[2] + (c2[2] - c1[2]) * t)

    hi = (246, 222, 146)
    mid = (228, 194, 108)
    warm = (204, 166, 82)
    dk = (168, 128, 56)
    crease = (138, 100, 40)

    # 1. Top-Left (0..32, 0..32): Concentric woven brim top with braided rim & inner crown AO
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            r_sq = max(abs(dx), abs(dy))
            r_eu = math.hypot(dx, dy)
            r = r_sq * 0.65 + r_eu * 0.35
            ang = math.atan2(dy, dx)
            ring = int(r / 1.9)
            ring_pos = (r / 1.9) - ring
            # Tangential braid stitches along each concentric ring
            seg = int((ang + math.pi) / (2 * math.pi) * max(12, ring * 7)) + (ring % 2) * 2
            jitter = rng.uniform(-6, 6)
            if r_sq >= 14.4:
                # Braided outer brim binding
                c = dk if (x + y) % 2 == 0 else warm
            elif ring_pos < 0.24:
                # Groove between concentric straw braids
                c = crease if (seg % 3 == 0) else dk
            else:
                # Over/under woven straw strands
                c = hi if (seg % 3 == 0) else (mid if (seg % 3 == 1) else warm)
            # Soft ambient occlusion near the crown base & warm sunlit glow mid-brim
            if r < 7.8:
                c = mix(c, crease, 0.35 * (1.0 - r / 7.8))
            elif 9.5 <= r <= 13.5:
                c = mix(c, hi, 0.14)
            put(x, y, (c[0] + jitter, c[1] + jitter * 0.9, c[2] + jitter * 0.7))

    # 2. Top-Right (32..64, 0..32): Horizontal basketweave crown sides
    for y in range(32):
        row = y // 3
        ry = y % 3
        # Subtle vertical sun shading (brighter toward crown top, warmer near ribbon)
        v_lit = 1.07 - 0.14 * (y / 31.0)
        for lx in range(32):
            x = 32 + lx
            stagger = (lx + row * 2) % 6
            jitter = rng.uniform(-5, 5)
            if ry == 0:
                c = crease if stagger in (0, 3) else dk
            elif ry == 1:
                c = hi if stagger in (1, 2) else (mid if stagger in (4, 5) else warm)
            else:
                c = mid if stagger in (1, 2) else (hi if stagger in (4, 5) else dk)
            put(x, y, (c[0] * v_lit + jitter, c[1] * v_lit + jitter * 0.9, c[2] * v_lit + jitter * 0.7))

    # 3. Bottom-Left (0..32, 32..64): Coiled crown top weave with warm recessed center
    for ly in range(32):
        y = 32 + ly
        for x in range(32):
            dx, dy = x - 15.5, ly - 15.5
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            ring = int(r / 2.1)
            rp = (r / 2.1) - ring
            seg = int((ang + math.pi) / (2 * math.pi) * max(8, ring * 6)) + (ring % 2)
            jitter = rng.uniform(-5, 5)
            if r < 2.2:
                c = warm if rp > 0.3 else dk
            elif rp < 0.25:
                c = dk
            else:
                c = hi if (seg % 2 == 0) else mid
            # Slight center dome shading (brighter rim ridge, softly shaded crown center)
            if r < 6.0:
                c = mix(c, warm, 0.25 * (1.0 - r / 6.0))
            elif r > 12.5:
                c = mix(c, dk, 0.22 * min(1.0, (r - 12.5) / 5.0))
            put(x, y, (c[0] + jitter, c[1] + jitter * 0.9, c[2] + jitter * 0.7))

    # 4. Bottom-Right Upper (32..64, 32..48): Stitched sky-blue grosgrain ribbon
    rib_hi = (126, 198, 248)
    rib_mid = (84, 162, 228)
    rib_dk = (52, 122, 192)
    stitch = (248, 242, 224)
    for ly in range(16):
        y = 32 + ly
        for lx in range(32):
            x = 32 + lx
            jitter = rng.uniform(-3, 3)
            if ly in (0, 15):
                c = rib_dk
            elif ly in (2, 13):
                c = stitch if (lx % 3 != 2) else rib_dk
            else:
                # Fine grosgrain vertical rib weave + gentle sheen across middle
                rib = 1.0 if lx % 2 == 0 else 0.92
                sheen = 1.0 + 0.12 * math.sin((ly / 15.0) * math.pi)
                base = rib_hi if (ly in (5, 6, 7) and lx % 2 == 0) else rib_mid
                c = (base[0] * rib * sheen, base[1] * rib * sheen, base[2] * rib * sheen)
            put(x, y, (c[0] + jitter, c[1] + jitter, c[2] + jitter))

    # 5. Bottom-Right Lower (32..64, 48..64): Shadowed woven underside straw
    for ly in range(16):
        y = 48 + ly
        row = ly // 2
        for lx in range(32):
            x = 32 + lx
            stagger = (lx + row * 2) % 4
            jitter = rng.uniform(-5, 5)
            if ly % 2 == 0 and stagger == 0:
                c = (118, 84, 34)
            elif stagger in (1, 2):
                c = (182, 144, 70)
            else:
                c = (154, 118, 52)
            put(x, y, (c[0] + jitter, c[1] + jitter * 0.9, c[2] + jitter * 0.7))

    write_png_rgba(path, w, h, buf)


def _tbox(els, x1, y1, z1, x2, y2, z2, uv_top, uv_side, uv_bot=None, r=None, shade=True):
    if uv_bot is None:
        uv_bot = uv_side
    faces = {
        'up': {'uv': uv_top, 'texture': '#p'},
        'down': {'uv': uv_bot, 'texture': '#p'},
        'north': {'uv': uv_side, 'texture': '#p'},
        'south': {'uv': uv_side, 'texture': '#p'},
        'east': {'uv': uv_side, 'texture': '#p'},
        'west': {'uv': uv_side, 'texture': '#p'},
    }
    el = {
        'from': [round(min(x1, x2), 3), round(min(y1, y2), 3), round(min(z1, z2), 3)],
        'to': [round(max(x1, x2), 3), round(max(y1, y2), 3), round(max(z1, z2), 3)],
        'faces': faces,
    }
    if not shade:
        el['shade'] = False
    if r:
        el['rotation'] = r
    els.append(el)


def build_beret():
    """4.1j: Sculpted Parisian wool-felt beret using dedicated 64x64 brushed felt texture (bm:block/acc_beret)."""
    els = []
    UV_FELT = [0.2, 0.2, 7.8, 7.8]
    UV_SIDE = [8.2, 0.2, 15.8, 7.8]
    UV_BAND = [0.2, 8.2, 7.8, 15.8]
    UV_UNDER = [8.2, 8.2, 15.8, 15.8]
    # Snug fitted ribbed band
    _tbox(els, 2.35, 7.6, 2.35, 13.65, 8.85, 13.65, UV_UNDER, UV_BAND, UV_UNDER)
    # Multi-tier puffy angled beret dome (clean silhouette without boxy corners)
    _tbox(els, 1.55, 8.75, 1.85, 14.45, 10.35, 14.15, UV_FELT, UV_SIDE, UV_UNDER, rot('z', -7, [8, 9.0, 8]))
    _tbox(els, 1.05, 9.05, 2.65, 14.95, 10.25, 13.35, UV_FELT, UV_SIDE, UV_UNDER, rot('z', -7, [8, 9.0, 8]))
    _tbox(els, 2.65, 9.05, 1.35, 13.35, 10.25, 14.65, UV_FELT, UV_SIDE, UV_UNDER, rot('z', -7, [8, 9.0, 8]))
    _tbox(els, 2.25, 10.25, 2.55, 13.75, 11.45, 13.45, UV_FELT, UV_SIDE, UV_UNDER, rot('z', -7, [8, 9.0, 8]))
    _tbox(els, 3.65, 11.35, 3.85, 12.35, 12.05, 12.15, UV_FELT, UV_SIDE, UV_UNDER, rot('z', -7, [8, 9.0, 8]))
    # Classic little felt top stem
    _tbox(els, 7.35, 11.95, 7.35, 8.65, 13.15, 8.65, UV_BAND, UV_BAND, UV_BAND, rot('z', -7, [8, 9.0, 8]))
    return els


def build_cap():
    b = Builder()
    # (4.4f, the owner: "That hat looks *massive* on Emma's head": a cap's low, and closes over the top of the hair)
    b.round(7.6, 10.0, 6.0, 'cobalt', cut=.14); b.round(10.0, 11.1, 5.4, 'cobalt', cut=.22); b.round(11.1, 11.6, 4.1, 'cobalt', cut=.34)
    b.box(5.7, 8.1, 1.88, 10.3, 9.9, 2.5, 'white'); b.box(7.0, 8.5, 1.7, 9.0, 9.5, 2.0, ('gold', 'ribbon'))
    b.box(3.6, 7.55, -.2, 12.4, 8.05, 2.4, 'navy', rot('x', -8, [8, 7.8, 2.4])); b.box(4.7, 7.56, -1.1, 11.3, 8.0, -.1, 'navy', rot('x', -8, [8, 7.8, 2.4]))      # (the bill, its corners cut)
    b.box(2.6, 7.5, 13.2, 13.4, 8.3, 13.75, 'navy'); b.box(7.4, 11.5, 7.4, 8.6, 11.9, 8.6, 'white')
    return b.els


def build_wizard():
    b = Builder()
    b.round(7.55, 8.3, 8.4, 'indigo', cut=.24); b.round(7.9, 8.6, 7.4, 'purple', cut=.24)
    b.round(8.3, 9.9, 5.8, ('gold', 'ribbon'), cut=.16); b.box(6.7, 8.1, 1.7, 9.3, 10.1, 2.5, 'gold'); b.box(7.3, 8.6, 1.5, 8.7, 9.6, 1.9, ('indigo', 'felt'))
    b.round(9.7, 12.3, 5.2, 'indigo', cut=.24); t = lambda a, y: rot('x', a, [8, y, 8])
    b.round(12.1, 14.6, 4.0, 'indigo', cut=.28, rot=t(-8, 12)); b.round(14.2, 16.8, 2.8, 'indigo', cut=.3, rot=t(-16, 12.6)); b.round(16.2, 18.8, 1.7, 'indigo', cut=.3, rot=t(-26, 13.6)); b.box(7.3, 18.3, 7.3, 8.7, 20.2, 8.7, 'indigo', t(-34, 14.4))
    for x, y, z, k in ((5.0, 11.0, 2.7, .55), (10.4, 10.6, 2.7, .4), (8.8, 13.0, 3.6, .5), (2.7, 10.8, 7.0, .5), (13.0, 11.2, 9.0, .45)): b.box(x - k, y - k, z - k * .5, x + k, y + k, z + k * .5, 'gold_hi', shade=False)
    return b.els


def build_cowboy():
    b = Builder(); f = ('leather', 'felt'); d = ('leather_dk', 'leather')
    b.round(7.6, 8.35, 6.9, f, rz=8.6, cut=.2)
    for s_ in (-1, 1):
        x = 8 + s_ * 6.0; b.box(x, 7.65, 1.6, x + s_ * 2.6, 8.35, 14.4, f, rot('z', 24 * s_, [x, 8, 8])); q = 8 + s_ * 8.2; b.box(q, 8.75, 3.0, q + s_ * 1.6, 9.4, 13.0, f, rot('z', 42 * s_, [q, 9.0, 8]))
    b.round(8.3, 9.7, 5.55, d, cut=.16); b.round(9.6, 12.2, 5.3, f, cut=.18); b.round(12.2, 13.4, 5.0, f, rz=5.1, cut=.24)
    for s_ in (-1, 1): b.box(8 + s_ * 1.1, 13.2, 3.6, 8 + s_ * 4.3, 14.3, 12.2, f, rot('z', -9 * s_, [8 + s_ * 2.6, 13.4, 8]))      # (pinched down the middle)
    b.box(6.9, 8.4, 2.1, 9.1, 9.6, 2.6, 'gold'); b.box(7.5, 8.8, 1.9, 8.5, 9.2, 2.3, 'silver')
    for x in (4.2, 5.4, 10.6, 11.8): b.box(x - .35, 8.7, 2.2, x + .35, 9.3, 2.55, 'silver')
    return b.els


def build_tophat():
    b = Builder()
    b.round(7.6, 8.3, 7.5, 'black', cut=.24)
    for s_ in (-1, 1): b.box(8 + s_ * 6.6, 7.9, 3.4, 8 + s_ * 7.8, 9.0, 12.6, 'black', rot('z', 14 * s_, [8 + s_ * 7, 8.2, 8]))
    b.round(8.3, 10.3, 5.55, 'crimson', cut=.18); b.round(10.2, 13.4, 5.25, 'black', cut=.2); b.round(13.4, 16.4, 5.5, 'black', cut=.2); b.round(16.3, 17.0, 5.8, 'black', cut=.2)
    b.box(12.6, 8.7, 6.4, 13.9, 10.0, 9.6, 'crimson'); b.box(12.8, 8.4, 7.3, 14.1, 10.3, 8.7, 'gold')
    return b.els


# ------------------------------------------------------------------------------------------------ 2. NECKLACES (front at -Z, compact chest drape)
def build_chain(chain_mat, charm_fn=None):
    b = Builder(); m = (chain_mat, 'gold' if chain_mat == 'gold' else 'metal')
    for i in range(11):                                     # (links, each turned across the last)
        u = (i - 5) / 5; x, y, z = 8 + 4.2 * u, 6.7 + 3.6 * u * u, 7.5 + .5 * u * u; w, h = (.42, .28) if i % 2 else (.3, .44)
        b.box(x - w, y - h, z - .3, x + w, y + h, z + .3, m, rot('z', max(-45, min(45, 40 * u)), [x, y, z]))
    if charm_fn: charm_fn(b)
    return b.els


def build_pearls():
    b = Builder()
    for i in range(13):
        u = (i - 6) / 6; x, y, z = 8 + 4.3 * u, 6.6 + 3.8 * u * u, 7.4 + .5 * u * u; r = .62 - .18 * abs(u); m = ('cream', 'gloss')
        b.box(x - r, y - r * .7, z - r * .7, x + r, y + r * .7, z + r * .7, m); b.box(x - r * .7, y - r, z - r * .7, x + r * .7, y + r, z + r * .7, m); b.box(x - r * .7, y - r * .7, z - r, x + r * .7, y + r * .7, z + r, m)
    return b.els


def build_heart_locket():
    def charm(b):
        c = [8, 4.9, 7.2]; g = ('gold', 'gold')
        b.box(6.6, 3.5, 6.6, 9.4, 6.3, 7.8, g, rot('z', 45, c))
        for s_ in (-1, 1): b.box(8 + s_ * 1.0 - 1.1, 4.8, 6.6, 8 + s_ * 1.0 + 1.1, 6.9, 7.8, g)
        b.box(7.1, 4.1, 6.3, 8.9, 5.9, 6.9, ('rose', 'gem'), rot('z', 45, c)); b.box(7.6, 6.5, 6.9, 8.4, 7.2, 7.6, g)
    return build_chain('gold', charm)


def build_amethyst_pendant():
    def charm(b):
        b.round(5.6, 6.6, 1.0, 'silver', c=(8, 7.2)); b.round(3.2, 5.7, 1.25, 'amethyst', rz=.95, c=(8, 7.1)); b.round(2.2, 3.3, .75, 'amethyst_hi', c=(8, 7.1))
        for s_ in (-1, 1): b.box(8 + s_ * 1.1 - .2, 4.4, 6.6, 8 + s_ * 1.1 + .2, 6.0, 7.6, 'silver', rot('z', 12 * s_, [8 + s_, 6, 7]))
    return build_chain('silver', charm)


def build_emerald_amulet():
    def charm(b):
        c = [8, 4.9, 7.1]; b.box(6.5, 3.4, 6.7, 9.5, 6.4, 7.7, 'gold', rot('z', 45, c)); b.box(6.3, 3.2, 6.8, 9.7, 6.6, 7.6, 'gold')
        b.box(6.9, 3.7, 6.25, 9.1, 6.1, 7.0, 'emerald'); b.box(7.3, 4.2, 6.05, 8.7, 5.6, 6.4, 'emerald')
        for x, y in ((6.6, 3.5), (9.4, 3.5), (6.6, 6.3), (9.4, 6.3)): b.box(x - .3, y - .3, 6.4, x + .3, y + .3, 7.0, 'gold_hi')
    return build_chain('gold', charm)


def build_star_charm():
    def charm(b):
        c = [8, 4.8, 7.0]
        for a in (0, 45): b.box(5.9, 4.1, 6.5, 10.1, 5.5, 7.5, 'gold_hi', rot('z', a, c)); b.box(7.3, 2.7, 6.52, 8.7, 6.9, 7.48, 'gold_hi', rot('z', a, c))
        b.box(7.2, 4.0, 6.2, 8.8, 5.6, 7.8, ('cyan', 'gem'), rot('z', 45, c), shade=False)
    return build_chain('silver', charm)


# ------------------------------------------------------------------------------------------------ 3. BACKPACKS (back at +Z)
def build_backpack_base(b, body_mat, trim_mat):
    """straps that come over the shoulder, a body with its corners cut, a flap that comes down over the top of it"""
    for x in (3.4, 11.2): b.box(x, 4.4, 7.2, x + 1.4, 11.9, 8.3, trim_mat); b.box(x, 11.6, 7.2, x + 1.4, 12.5, 9.2, trim_mat)
    b.box(3.5, 3.4, 8.0, 12.5, 11.8, 12.9, body_mat); b.box(3.0, 3.9, 8.1, 13.0, 11.3, 12.4, body_mat); b.box(4.1, 3.0, 8.3, 11.9, 3.6, 12.4, body_mat)
    b.box(3.2, 11.0, 8.05, 12.8, 12.6, 13.2, trim_mat); b.box(3.6, 9.4, 12.7, 12.4, 11.4, 13.5, trim_mat); b.box(4.4, 8.6, 12.75, 11.6, 9.6, 13.4, trim_mat)


def build_adventurer_pack():
    b = Builder(); build_backpack_base(b, 'leather', 'leather_dk')
    b.box(4.6, 3.8, 12.8, 11.4, 7.8, 14.4, 'leather'); b.box(4.4, 7.0, 12.8, 11.6, 8.3, 14.7, 'leather_dk')
    for x in (5.4, 9.8): b.box(x, 7.2, 13.3, x + .8, 11.2, 13.75, ('tan', 'leather')); b.box(x - .15, 8.7, 13.5, x + .95, 9.6, 13.95, 'gold')
    b.box(7.3, 6.7, 14.5, 8.7, 7.7, 15.0, 'gold')
    b.box(2.0, 12.7, 8.7, 14.0, 15.1, 11.7, 'tan'); b.box(2.1, 13.1, 8.3, 13.9, 14.7, 12.1, 'tan')      # (the bedroll, its ends wound)
    for x in (1.7, 13.7): b.box(x, 13.3, 9.4, x + .6, 14.5, 11.0, ('cream', 'felt'))
    for x in (4.0, 10.9): b.box(x, 12.5, 8.1, x + 1.1, 15.3, 12.3, 'leather_dk')
    b.box(12.7, 4.4, 9.2, 14.4, 9.2, 11.6, ('sky', 'metal')); b.box(13.0, 9.2, 9.7, 14.0, 10.0, 11.1, 'charcoal')
    return b.els


def build_pastel_pack():
    b = Builder(); build_backpack_base(b, ('pink', 'cloth'), ('pink_hi', 'cloth'))
    b.box(4.7, 3.8, 12.8, 11.3, 7.9, 14.2, ('cream', 'cloth')); b.box(4.7, 7.6, 12.9, 11.3, 8.1, 14.5, 'gold')
    b.box(7.0, 5.2, 14.0, 9.0, 6.8, 14.5, ('rose', 'felt')); b.box(6.6, 5.8, 14.0, 9.4, 6.8, 14.45, ('rose', 'felt'))      # (a heart on the pocket)
    b.box(6.4, 12.5, 9.9, 7.0, 13.9, 10.9, ('pink_hi', 'cloth')); b.box(9.0, 12.5, 9.9, 9.6, 13.9, 10.9, ('pink_hi', 'cloth')); b.box(6.4, 13.6, 9.9, 9.6, 14.3, 10.9, ('pink_hi', 'cloth'))
    b.box(11.6, 6.2, 13.3, 12.4, 8.6, 13.9, 'gold'); b.box(11.3, 4.8, 13.2, 12.7, 6.3, 14.0, ('lav_hi', 'fur'))
    return b.els


def build_picnic_pack():
    b = Builder()
    for x in (3.4, 11.2): b.box(x, 4.4, 7.2, x + 1.4, 11.6, 8.3, 'leather')
    b.box(3.2, 3.6, 8.0, 12.8, 10.4, 12.9, 'wicker'); b.box(2.7, 4.2, 8.1, 13.3, 10.4, 13.4, 'wicker')
    b.box(2.4, 10.2, 7.9, 13.6, 11.0, 13.8, ('leather', 'wicker')); b.box(2.6, 10.9, 8.0, 13.4, 11.8, 13.6, ('straw', 'wicker'))
    for i in range(6):                                      # (a checked cloth, out over the back)
        b.box(3.6 + i * 1.5, 11.4 - (i % 2) * .1, 10.6, 5.1 + i * 1.5, 12.2, 14.3, (('red', 'white')[i % 2], 'cloth')); b.box(3.6 + i * 1.5, 8.4 + (i % 2) * .5, 13.7, 5.1 + i * 1.5, 11.5, 14.3, (('white', 'red')[i % 2], 'cloth'))
    for x in (4.6, 10.6): b.box(x, 11.5, 9.2, x + .8, 14.0, 10.0, ('leather', 'wicker'))
    b.box(4.6, 13.6, 9.2, 11.4, 14.4, 10.0, ('leather', 'wicker'))
    b.box(9.4, 11.6, 9.9, 11.2, 14.8, 11.0, ('tan', 'gloss')); b.box(5.0, 11.4, 10.4, 7.6, 13.2, 12.4, ('coral', 'gloss'))      # (a loaf, and an apple)
    return b.els


def build_explorer_pack():
    b = Builder(); build_backpack_base(b, 'forest', 'leather')
    b.box(4.6, 3.8, 12.8, 11.4, 7.6, 14.3, 'green'); b.box(4.4, 6.9, 12.8, 11.6, 8.2, 14.6, 'leather'); b.box(7.3, 6.6, 14.4, 8.7, 7.6, 14.9, 'gold')
    b.box(2.0, 12.7, 8.7, 14.0, 14.9, 11.6, ('coral', 'knit')); b.box(2.1, 13.0, 8.3, 13.9, 14.6, 12.0, ('coral', 'knit'))
    for x in (4.0, 10.9): b.box(x, 12.5, 8.1, x + 1.1, 15.1, 12.2, 'leather_dk')
    b.box(12.9, 4.4, 9.3, 14.8, 8.8, 11.7, 'silver'); b.box(13.3, 8.8, 9.9, 14.4, 9.8, 11.1, 'charcoal'); b.box(12.8, 6.2, 9.2, 14.95, 7.0, 11.8, 'leather')
    b.box(1.2, 4.6, 9.7, 3.0, 7.4, 11.5, 'amber', shade=False); b.box(.95, 7.3, 9.45, 3.1, 8.0, 11.75, 'charcoal'); b.box(.95, 4.0, 9.45, 3.1, 4.7, 11.75, 'charcoal'); b.box(1.8, 8.0, 10.3, 2.4, 9.0, 10.9, 'charcoal')
    for x, z in ((1.0, 9.5), (2.75, 9.5), (1.0, 11.4), (2.75, 11.4)): b.box(x, 4.6, z, x + .28, 7.4, z + .28, 'charcoal')
    return b.els


def build_satchel():
    b = Builder(); r = rot('z', -9, [8, 7, 10])
    b.box(3.4, 3.2, 8.0, 12.6, 9.6, 11.2, 'leather_dk', r); b.box(3.0, 3.7, 8.1, 13.0, 9.2, 10.9, 'leather_dk', r); b.box(3.1, 8.4, 7.95, 12.9, 10.2, 11.6, 'leather', r); b.box(3.4, 5.8, 10.9, 12.6, 8.8, 11.8, 'leather', r); b.box(4.6, 5.0, 10.95, 11.4, 6.0, 11.7, 'leather', r)
    for x in (5.0, 10.0): b.box(x, 4.4, 11.4, x + 1.0, 8.6, 12.05, ('tan', 'leather'), r); b.box(x - .15, 5.4, 11.6, x + 1.15, 6.4, 12.25, 'gold', r)
    b.box(11.2, 6.6, 7.4, 12.3, 13.6, 8.2, 'leather', rot('z', 24, [11.8, 10, 8])); b.box(4.0, 8.6, 7.4, 5.1, 12.4, 8.2, 'leather', rot('z', 14, [4.6, 10, 8]))      # (its strap, on up over one shoulder)
    b.box(6.6, 9.8, 8.6, 9.2, 11.4, 10.4, ('cream', 'paper'), r)
    return b.els


def build_rat_plush():
    b = Builder()
    for x in (3.4, 11.2): b.box(x, 4.4, 7.2, x + 1.4, 11.6, 8.3, 'rat_lt')
    b.box(3.6, 3.4, 8.0, 12.4, 12.0, 13.0, 'rat_purp'); b.box(3.1, 4.2, 8.1, 12.9, 11.2, 12.6, 'rat_purp'); b.box(4.3, 3.0, 8.3, 11.7, 12.5, 12.4, 'rat_purp'); b.box(4.8, 3.8, 12.8, 11.2, 8.4, 13.7, 'rat_lt')
    for s_ in (-1, 1):
        x = 8 + s_ * 4.7; r = rot('z', -12 * s_, [x, 12, 10]); b.box(x - 1.9, 11.4, 9.5, x + 1.9, 14.6, 11.3, 'rat_purp', r); b.box(x - 1.4, 11.0, 9.52, x + 1.4, 15.1, 11.28, 'rat_purp', r); b.box(x - 1.1, 11.8, 11.1, x + 1.1, 14.2, 11.7, ('pink', 'felt'), r)
        e = 8 + s_ * 2.2; b.box(e - .7, 9.0, 12.8, e + .7, 10.5, 13.6, ('black', 'gloss')); b.box(e - .5 , 9.8, 13.4, e, 10.3, 13.75, ('white', 'gloss'))
        for k in (0, 1): b.box(8 + s_ * 1.6, 7.4 + k * .7, 14.0, 8 + s_ * 4.0, 7.6 + k * .7, 14.15, 'charcoal', rot('z', (6 - 12 * k) * s_, [8 + s_ * 1.6, 7.6, 14]))
    b.box(6.4, 6.8, 13.2, 9.6, 8.9, 14.9, 'rat_lt'); b.box(7.2, 7.9, 14.6, 8.8, 9.1, 15.5, ('pink', 'gloss'))
    for k in range(5): b.box(7.4, 3.2 - k * .9 + .1 * k * k, 12.6 + k * .5, 8.6, 4.2 - k * .9 + .1 * k * k, 13.8 + k * .5, ('pink', 'candy'))      # (a tail)
    return b.els


# ------------------------------------------------------------------------------------------------ 4. SCARVES & CLOAKS (inner opening 8.8 x 6.0 = 0.55 x 0.375, matches humanoid torso!)
def build_knit_scarf(main_mat, stripe_mat):
    b = Builder(); m, st = (main_mat, 'knit'), (stripe_mat, 'knit')
    b.ring(6.9, 9.3, 5.75, 1.5, m, rz=4.35, cut=.22); b.ring(8.6, 9.9, 5.3, 1.3, m, rz=3.95, cut=.22); b.ring(7.5, 8.2, 5.86, 1.0, st, rz=4.46, cut=.22)
    b.box(4.6, 6.4, 2.9, 7.2, 9.2, 4.6, m)                  # (the knot, and an end hanging long and an end hanging short)
    for x, y, a in ((4.2, 1.6, 4), (6.4, 3.4, -7)):
        r = rot('z', a, [x + 1, 7, 4]); b.box(x, y, 3.2, x + 2.3, 7.2, 4.3, m, r)
        for k in (0, 1.6): b.box(x - .04, y + .5 + k, 3.12, x + 2.34, y + 1.2 + k, 4.38, st, r)
        for k in range(4): b.box(x + .1 + k * .58, y - .9, 3.5, x + .4 + k * .58, y, 4.0, st, r)
    return b.els


def build_bandana():
    b = Builder(); m = ('emerald', 'cloth'); w = ('cream', 'cloth')
    b.ring(7.0, 9.0, 5.55, 1.2, m, rz=4.2, cut=.22); b.ring(8.1, 9.4, 5.2, 1.0, m, rz=3.85, cut=.22)
    c = [8, 7.0, 3.6]; b.box(5.0, 4.0, 3.2, 11.0, 10.0, 4.0, m, rot('z', 45, c)) if False else None
    for i in range(5): h = 3.6 - i * .72; b.box(8 - h, 6.9 - i * .95, 3.3 + i * .06, 8 + h, 7.9 - i * .95, 4.2 + i * .06, m)      # (a point of it down the front, spotted)
    for x, y in ((6.2, 6.9), (8.0, 6.3), (9.8, 6.9), (7.1, 5.2), (8.9, 5.2), (8.0, 4.1)): b.box(x - .3, y - .3, 3.18, x + .3, y + .3, 3.6, w)
    b.box(6.9, 7.2, 11.6, 9.1, 9.0, 13.0, m)
    for a in (-24, 24): b.box(7.4, 4.8, 12.0, 8.6, 7.8, 12.7, m, rot('z', a, [8, 7.8, 12.4]))
    return b.els


def build_cloak(main_mat, trim_mat, clasp_mat):
    """4.1j: Draped curved shoulder mantle + 3-tier flowing pleated back cape using dedicated woven wool/velvet textures."""
    els = []
    UV_CLOTH = [0.2, 0.2, 7.8, 7.8]
    UV_PLEAT = [8.2, 0.2, 15.8, 7.8]
    UV_TRIM = [0.2, 8.2, 7.8, 15.8]
    UV_CLASP = [8.2, 8.2, 15.8, 15.8]
    # Soft curved shoulder mantle that hugs shoulders downward (no flat plank sticking out the chest!)
    _tbox(els, 2.3, 6.9, 10.6, 13.7, 8.6, 12.4, UV_CLOTH, UV_PLEAT, UV_CLOTH)     # back collar yoke
    _tbox(els, 1.9, 6.5, 4.4, 4.1, 8.4, 11.2, UV_CLOTH, UV_PLEAT, UV_CLOTH, rot('z', 14, [3.2, 8.1, 8]))   # draped right shoulder
    _tbox(els, 11.9, 6.5, 4.4, 14.1, 8.4, 11.2, UV_CLOTH, UV_PLEAT, UV_CLOTH, rot('z', -14, [12.8, 8.1, 8]))  # draped left shoulder
    # Tapered slim front lapels & clasp cord hugging collarbone cleanly
    _tbox(els, 3.2, 6.8, 4.1, 6.3, 8.1, 4.9, UV_CLOTH, UV_TRIM, UV_CLOTH, rot('x', 8, [4.8, 7.8, 4.5]))
    _tbox(els, 9.7, 6.8, 4.1, 12.8, 8.1, 4.9, UV_CLOTH, UV_TRIM, UV_CLOTH, rot('x', 8, [11.2, 7.8, 4.5]))
    _tbox(els, 6.1, 6.95, 4.05, 9.9, 7.65, 4.65, UV_TRIM, UV_TRIM, UV_TRIM)
    _tbox(els, 7.1, 6.75, 3.85, 8.9, 7.85, 4.4, UV_CLASP, UV_CLASP, UV_CLASP)
    # 3-tier flowing pleated back cape (+Z)
    _tbox(els, 2.6, 2.6, 11.2, 13.4, 7.2, 12.5, UV_CLOTH, UV_PLEAT, UV_CLOTH, rot('x', 5, [8, 7.2, 11.8]))
    _tbox(els, 2.1, -0.6, 11.6, 13.9, 3.0, 12.8, UV_CLOTH, UV_PLEAT, UV_CLOTH, rot('x', 8, [8, 7.2, 11.8]))
    _tbox(els, 1.9, -1.6, 11.55, 14.1, -0.5, 12.85, UV_TRIM, UV_TRIM, UV_TRIM, rot('x', 8, [8, 7.2, 11.8]))
    return els


def generate_fabric_texture(path, base_rgb, hi_rgb, dk_rgb, trim_rgb, clasp_rgb, seed, mode='felt'):
    """Generate crisp 64x64 procedural fabric textures (4 quadrants: main weave, pleated/side, trim/band, clasp/under)."""
    import random
    w, h = 64, 64
    buf = bytearray(w * h * 4)
    rng = random.Random(seed)

    def put(x, y, rgb):
        o = (y * w + x) * 4
        buf[o] = max(0, min(255, int(rgb[0])))
        buf[o + 1] = max(0, min(255, int(rgb[1])))
        buf[o + 2] = max(0, min(255, int(rgb[2])))
        buf[o + 3] = 255

    def mix(c1, c2, t):
        return (c1[0] + (c2[0] - c1[0]) * t, c1[1] + (c2[1] - c1[1]) * t, c1[2] + (c2[2] - c1[2]) * t)

    # Top-left (0..32, 0..32): main wool/felt/velvet weave
    for y in range(32):
        for x in range(32):
            j = rng.uniform(-9, 9)
            if mode == 'felt':
                d = ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5 / 22.0
                c = mix(hi_rgb, dk_rgb, min(1.0, d * 0.85))
                if (x + y * 3) % 5 == 0:
                    c = mix(c, hi_rgb, 0.14)
            elif mode == 'knit':
                rib = (x % 4) in (1, 2)
                stitch = (x + y) % 2 == 0
                c = mix(hi_rgb, base_rgb, 0.35) if rib else dk_rgb
                if stitch:
                    c = mix(c, base_rgb, 0.25)
            else:
                twill = (x + y) % 4
                c = hi_rgb if twill == 0 else (base_rgb if twill in (1, 2) else dk_rgb)
            put(x, y, (c[0] + j, c[1] + j, c[2] + j))

    # Top-right (32..64, 0..32): pleated / shadowed side weave
    for y in range(32):
        v = 1.04 - 0.16 * (y / 31.0)
        for lx in range(32):
            j = rng.uniform(-7, 7)
            fold = 0.18 if (lx % 8) in (2, 3) else (-0.18 if (lx % 8) in (6, 7) else 0.0)
            c = mix(base_rgb, hi_rgb, fold) if fold >= 0 else mix(base_rgb, dk_rgb, -fold)
            if (y % 4 == 0) and (lx % 2 == 0):
                c = mix(c, dk_rgb, 0.16)
            put(32 + lx, y, (c[0] * v + j, c[1] * v + j, c[2] * v + j))

    # Bottom-left (0..32, 32..64): stitched trim / headband / border
    for ly in range(32):
        for x in range(32):
            j = rng.uniform(-6, 6)
            c = trim_rgb
            if ly in (3, 4, 27, 28) and (x % 3 != 0):
                c = mix(trim_rgb, hi_rgb, 0.45)
            elif ly in (0, 1, 30, 31):
                c = mix(trim_rgb, dk_rgb, 0.4)
            elif (x + ly) % 6 == 0:
                c = mix(trim_rgb, (255, 255, 255), 0.10)
            put(x, 32 + ly, (c[0] + j, c[1] + j, c[2] + j))

    # Bottom-right (32..64, 32..64): embossed clasp / shadowed lining
    for ly in range(32):
        for lx in range(32):
            j = rng.uniform(-5, 5)
            dx, dy = abs(lx - 15.5), abs(ly - 15.5)
            if mode == 'felt':
                c = mix(dk_rgb, (24, 14, 18), 0.35) if (lx + ly) % 2 == 0 else dk_rgb
            else:
                border = max(dx, dy) > 10
                gem = dx + dy < 7
                c = mix(clasp_rgb, (255, 255, 240), 0.35) if gem else (mix(clasp_rgb, (40, 30, 20), 0.35) if border else clasp_rgb)
            put(32 + lx, 32 + ly, (c[0] + j, c[1] + j, c[2] + j))

    write_png_rgba(path, w, h, buf)


# ------------------------------------------------------------------------------------------------ 5. HAIR ACCENTS (base at y=8.0)
def build_pink_bow():
    b = Builder(); c = (5.0, 10.0, 6.2)
    for s_ in (-1, 1):
        o = [c[0] + s_ * .5, c[1], c[2]]; r = rot('z', -14 * s_, o); x = c[0] + s_ * .6
        b.box(x, 8.9, 5.2, x + s_ * 2.0, 11.1, 7.2, 'pink', r); b.box(x + s_ * 1.8, 8.2, 5.0, x + s_ * 3.5, 11.8, 7.4, 'pink', r); b.box(x + s_ * 2.3, 9.0, 4.9, x + s_ * 3.1, 11.0, 5.3, 'pink_hi', r)
        b.box(c[0] + s_ * .3, 6.0, 5.6, c[0] + s_ * 1.6, 9.4, 6.6, 'pink_hi', rot('z', 20 * s_, [c[0], 9.4, 6.1]))
    b.box(4.1, 9.1, 4.7, 5.9, 10.9, 7.6, 'rose')
    return b.els


def build_star_clips():
    b = Builder()
    for x, y, z, r, m in ((2.9, 9.2, 2.6, 1.7, ('gold_hi', 'gold')), (6.0, 9.8, 2.4, 1.25, ('cyan', 'gem'))):
        o = [x, y, z]
        for a in (0, 45): b.box(x - r, y - r * .34, z - .35, x + r, y + r * .34, z + .35, m, rot('z', a, o)); b.box(x - r * .34, y - r, z - .34, x + r * .34, y + r, z + .34, m, rot('z', a, o))
        b.box(x - r * .4, y - r * .4, z - .6, x + r * .4, y + r * .4, z + .5, ('white', 'gloss'))
    return b.els


def build_blossom():
    b = Builder(); c = [4.0, 10.0, 4.6]
    for i in range(4):
        b.box(3.1, 10.2, 4.0 - .06 * i, 4.9, 12.6, 4.8 + .06 * i, ('pink_hi', 'felt'), rot('z', -45 + 45 * i if i < 3 else 45, c)); 
    for dx, dy in ((0, 1.7), (1.65, .5), (1.0, -1.4), (-1.0, -1.4), (-1.65, .5)): b.box(c[0] + dx - 1.05, c[1] + dy - 1.05, 4.05, c[0] + dx + 1.05, c[1] + dy + 1.05, 4.9, (('pink_hi', 'pink')[dy < 0], 'felt')); b.box(c[0] + dx * 1.5 - .3, c[1] + dy * 1.5 - .3, 3.95, c[0] + dx * 1.5 + .3, c[1] + dy * 1.5 + .3, 4.6, ('white', 'felt'))
    b.box(3.2, 9.2, 3.6, 4.8, 10.8, 4.6, ('rose', 'felt'))
    for x, y in ((3.3, 10.9), (4.7, 10.9), (4.0, 8.9), (3.0, 9.7), (5.0, 9.7)): b.box(x - .16, y - .16, 3.2, x + .16, y + .16, 4.2, 'gold_hi')
    b.box(5.6, 7.6, 4.6, 8.2, 9.0, 5.4, 'leaf', rot('z', -20, [5.6, 8.6, 5])); b.box(.8, 7.4, 4.7, 2.8, 8.6, 5.4, 'leaf', rot('z', 25, [2.8, 8.4, 5]))
    return b.els


def build_flower_crown():
    b = Builder(); b.ring(7.7, 8.9, 6.5, 1.1, 'leaf', cut=.24); b.ring(8.2, 9.2, 6.2, .7, ('green', 'leaf'), cut=.24)
    for i, m in enumerate(('pink_hi', 'yellow', 'sky', 'lav_hi', 'coral', 'white', 'pink', 'yellow', 'lav_hi', 'pink_hi')):
        a = math.radians(-90 + 36 * i); x, z = 8 + 6.1 * math.cos(a), 8 + 6.1 * math.sin(a); r = 1.25 if i % 2 == 0 else .95; y = 8.7; o = [x, y, z]
        for q in (0, 45): b.box(x - r, y - r * .45, z - r * .45, x + r, y + r * .45, z + r * .45, (m, 'felt'), rot('y', q, o)); b.box(x - r * .45, y - r * .45, z - r, x + r * .45, y + r * .45, z + r, (m, 'felt'), rot('y', q, o))
        b.box(x - r * .4, y - r * .4, z - r * .4, x + r * .4, y + r * .8, z + r * .4, ('gold', 'felt'))
    return b.els


def build_mini_halo():
    b = Builder(); b.ring(11.6, 12.4, 5.0, .9, ('gold_hi', 'glow'), cut=.32, shade=False)
    return b.els


def build_devil_horns():
    b = Builder(); m = ('crimson', 'pumpkin')
    for s_ in (-1, 1):
        x = 8 + s_ * 4.0; b.round(7.4, 9.4, 1.15, m, c=(x, 6.6)); b.round(9.0, 11.0, .92, m, c=(x + s_ * .35, 6.5), rot=rot('z', -14 * s_, [x, 9.2, 6.6])); b.round(10.6, 12.4, .66, m, c=(x + s_ * .5, 6.4), rot=rot('z', 4 * s_, [x, 10.6, 6.6])); b.box(x + s_ * .5 - .35, 12.1, 6.05, x + s_ * .5 + .35, 13.6, 6.75, ('black', 'gloss'), rot('z', 18 * s_, [x, 12, 6.6]))
    return b.els


# ------------------------------------------------------------------------------------------------ 6. WRISTWEAR (wraps wrist at y=8.0)
def build_cuff(mat1, mat2=None, gem=None):
    b = Builder(); b.ring(6.4, 9.6, 5.0, 1.5, mat1, cut=.2)
    if mat2: b.ring(7.3, 8.7, 5.25, 1.6, mat2, cut=.2); b.ring(6.2, 6.7, 5.1, 1.5, mat2, cut=.2); b.ring(9.3, 9.8, 5.1, 1.5, mat2, cut=.2)
    if gem: b.box(6.9, 6.9, 2.2, 9.1, 9.1, 3.6, gem, rot('z', 45, [8, 8, 3]))
    return b.els


def build_watch():
    b = Builder(); b.ring(7.0, 9.0, 4.7, 1.3, 'leather', cut=.2); c = [8, 8, 3]
    b.box(5.6, 5.6, 2.3, 10.4, 10.4, 4.0, 'gold', rot('z', 45, c)); b.box(5.5, 5.5, 2.32, 10.5, 10.5, 3.98, 'gold'); b.box(6.3, 6.3, 2.0, 9.7, 9.7, 2.6, ('white', 'paper'))
    for x, y in ((8, 9.4), (9.4, 8), (8, 6.6), (6.6, 8)): b.box(x - .15, y - .15, 1.9, x + .15, y + .15, 2.2, 'black')
    b.box(7.85, 7.9, 1.8, 8.15, 9.2, 2.1, 'black'); b.box(7.9, 7.85, 1.8, 8.9, 8.15, 2.1, 'black'); b.box(10.4, 7.6, 2.8, 11.2, 8.4, 3.5, 'gold_hi')
    return b.els


# ------------------------------------------------------------------------------------------------ 7. SHOULDER BUDDIES (bottom at y=8.0, faces -Z)
def build_mini_quad(body_mat, ear_mat, eye_mat='black', nose_mat='black', stripes=None):
    b = Builder()
    b.box(4.8, 8.0, 5.8, 11.2, 11.6, 12.4, body_mat)      # seated plush body
    if stripes:
        b.box(4.7, 9.2, 7.4, 11.3, 10.2, 8.8, stripes)
        b.box(4.7, 9.2, 10.0, 11.3, 10.2, 11.2, stripes)
    b.box(5.0, 8.0, 4.4, 6.6, 9.4, 6.0, body_mat)         # front paw R
    b.box(9.4, 8.0, 4.4, 11.0, 9.4, 6.0, body_mat)        # front paw L
    b.box(4.4, 11.2, 3.8, 11.6, 16.0, 9.8, body_mat)      # cute oversized head
    # ears
    b.box(3.6, 14.6, 5.2, 5.8, 17.6, 7.6, ear_mat)
    b.box(10.2, 14.6, 5.2, 12.4, 17.6, 7.6, ear_mat)
    # eyes & nose facing -Z
    b.box(5.4, 13.4, 3.4, 6.8, 14.8, 4.1, eye_mat)
    b.box(9.2, 13.4, 3.4, 10.6, 14.8, 4.1, eye_mat)
    b.box(6.6, 11.6, 2.4, 9.4, 13.2, 4.0, body_mat)       # snout
    b.box(7.2, 12.4, 2.0, 8.8, 13.3, 2.8, nose_mat)       # nose
    # wagging/curled tail
    b.box(7.0, 10.4, 12.2, 9.0, 13.8, 14.0, ear_mat, rot('x', 24, [8, 10.6, 12.4]))
    return b.els


def build_mini_gdoodle():
    b = Builder()
    b.box(4.6, 8.0, 5.0, 11.4, 12.2, 12.2, 'goose')       # plump golden body
    b.box(3.6, 9.0, 6.4, 4.8, 11.6, 10.8, 'gold')         # wing R
    b.box(11.2, 9.0, 6.4, 12.4, 11.6, 10.8, 'gold')       # wing L
    b.box(5.6, 12.0, 4.2, 10.4, 16.4, 8.8, 'goose')       # head
    b.box(6.4, 13.0, 1.8, 9.6, 14.6, 4.4, 'orange')       # orange beak (-Z)
    b.box(5.4, 14.2, 4.6, 6.4, 15.4, 5.8, 'black')        # eye R
    b.box(9.6, 14.2, 4.6, 10.6, 15.4, 5.8, 'black')       # eye L
    b.box(7.0, 16.4, 5.8, 9.0, 17.6, 7.6, 'gold_hi')      # head tuft
    return b.els


def build_mini_gem():
    b = Builder()
    # hovering miniature Gem of Creativity crystal!
    b.box(5.4, 10.0, 5.4, 10.6, 15.6, 10.6, 'cyan', shade=False)
    b.box(6.4, 15.6, 6.4, 9.6, 17.4, 9.6, 'magenta', shade=False)
    b.box(6.4, 8.4, 6.4, 9.6, 10.0, 9.6, 'amethyst', shade=False)
    # tiny floating wings
    b.box(1.8, 12.4, 7.2, 5.0, 14.8, 8.8, 'sky', rot('z', 18, [5, 13, 8]), shade=False)
    b.box(11.0, 12.4, 7.2, 14.2, 14.8, 8.8, 'sky', rot('z', -18, [11, 13, 8]), shade=False)
    # happy little emoticon eyes on -Z face
    b.box(6.2, 12.6, 5.1, 7.2, 13.8, 5.5, 'white', shade=False)
    b.box(8.8, 12.6, 5.1, 9.8, 13.8, 5.5, 'white', shade=False)
    b.box(7.0, 11.4, 5.1, 9.0, 12.0, 5.5, 'white', shade=False)
    return b.els


# ------------------------------------------------------------------------------------------------ 8. WAIST / BELT CHARMS (inner opening 8.8 x 6.0 = 0.55 x 0.375, snug belt!)
def build_belt(b, belt_mat, buckle_mat):
    b.ring(7.1, 8.8, 5.5, 1.0, belt_mat, rz=4.1, cut=.2)
    b.box(6.6, 6.9, 3.5, 9.4, 9.0, 4.0, buckle_mat); b.box(7.2, 7.4, 3.4, 8.8, 8.5, 3.8, belt_mat); b.box(7.85, 7.3, 3.3, 8.15, 8.6, 3.7, buckle_mat)


def build_waist_pouch():
    b = Builder(); build_belt(b, 'leather_dk', 'gold')
    b.box(1.0, 3.8, 6.0, 2.9, 7.6, 10.0, 'leather'); b.box(.7, 4.2, 6.2, 3.0, 7.2, 9.8, 'leather'); b.box(.6, 6.3, 5.8, 3.0, 8.4, 10.2, 'leather_dk'); b.box(.45, 5.4, 7.3, 1.0, 6.8, 8.7, 'gold')
    b.box(13.0, 4.8, 6.6, 14.4, 8.4, 8.4, 'leather'); b.box(13.1, 8.0, 6.9, 14.2, 9.6, 7.5, ('silver', 'metal')); b.box(13.1, 8.0, 7.6, 14.2, 9.2, 8.1, ('tan', 'wood'))
    return b.els


def build_hip_lantern():
    b = Builder(); build_belt(b, 'leather', 'bronze'); c = (1.5, 8.0)
    b.box(1.1, 6.6, 7.6, 2.8, 8.6, 8.4, 'charcoal'); b.round(6.0, 6.7, 1.45, 'charcoal', c=c); b.round(6.6, 7.1, .8, 'charcoal', c=c); b.round(2.8, 3.4, 1.45, 'charcoal', c=c); b.round(3.3, 6.1, 1.05, 'amber', c=c)
    b.els[-1]['light_emission'] = b.els[-2]['light_emission'] = b.els[-3]['light_emission'] = 14
    for sx in (-1, 1):
        for sz in (-1, 1): b.box(c[0] + sx * 1.1 - .16, 3.2, c[1] + sz * 1.1 - .16, c[0] + sx * 1.1 + .16, 6.2, c[1] + sz * 1.1 + .16, 'charcoal')
    return b.els


def build_ribbon_sash():
    b = Builder()
    build_belt(b, 'lav', 'lav_hi')
    # side bow & trailing silk ribbons on right hip
    b.box(0.8, 6.8, 5.6, 2.8, 9.2, 7.6, 'pink_hi')
    b.box(0.8, 6.8, 8.4, 2.8, 9.2, 10.4, 'pink_hi')
    b.box(0.5, 7.3, 7.3, 2.6, 8.7, 8.7, 'lav_hi')
    b.box(1.2, 3.2, 6.4, 2.5, 7.2, 7.7, 'lav', rot('x', -8, [1.8, 7, 7]))
    b.box(1.2, 3.2, 8.3, 2.5, 7.2, 9.6, 'pink', rot('x', 8, [1.8, 7, 9]))
    return b.els


def build_coin_purse():
    b = Builder(); build_belt(b, 'leather_dk', 'gold'); c = (1.5, 8.0); m = ('crimson', 'felt')
    b.round(4.0, 6.6, 1.75, m, c=c); b.round(3.5, 4.2, 1.3, m, c=c); b.round(6.5, 7.2, 1.2, m, c=c); b.round(7.0, 7.4, 1.0, 'gold', c=c); b.round(7.3, 8.2, 1.35, m, c=c)
    b.box(-.45, 4.5, 7.2, .1, 6.1, 8.8, 'gold_hi', rot('x', 45, [0, 5.3, 8])); b.box(.2, 5.2, 9.5, .7, 7.2, 9.9, 'gold')
    return b.els


def build_keychain():
    b = Builder()
    build_belt(b, 'navy', 'silver')
    b.box(1.4, 6.0, 7.3, 2.7, 8.2, 8.7, 'silver')         # ring
    b.box(0.8, 3.6, 6.4, 2.2, 6.2, 7.4, 'gold')           # brass key
    b.box(0.8, 4.0, 5.6, 1.8, 4.8, 6.6, 'gold')           # key teeth
    b.box(0.8, 4.0, 8.2, 2.4, 5.8, 10.0, 'cyan', shade=False)  # lucky star charm
    return b.els


# ------------------------------------------------------------------------------------------------ catalog (slot -> id -> builder)
ITEMS = {
    # 1. Hats
    'hat_beanie_red': lambda: build_beanie('red', 'white'),
    'hat_beanie_lav': lambda: build_beanie('lav', 'cream'),
    'hat_sun_hat': build_sun_hat,
    'hat_beret': build_beret,
    'hat_cap': build_cap,
    'hat_wizard': build_wizard,
    'hat_cowboy': build_cowboy,
    'hat_tophat': build_tophat,
    # 2. Necklaces
    'neck_gold_chain': lambda: build_chain('gold'),
    'neck_pearls': build_pearls,
    'neck_heart_locket': build_heart_locket,
    'neck_amethyst': build_amethyst_pendant,
    'neck_emerald': build_emerald_amulet,
    'neck_star_charm': build_star_charm,
    # 3. Backpacks
    'back_adventurer': build_adventurer_pack,
    'back_pastel': build_pastel_pack,
    'back_picnic': build_picnic_pack,
    'back_explorer': build_explorer_pack,
    'back_satchel': build_satchel,
    'back_rat_plush': build_rat_plush,
    # 4. Scarves & Cloaks
    'scarf_knit_red': lambda: build_knit_scarf('red', 'cream'),
    'scarf_knit_sky': lambda: build_knit_scarf('sky', 'white'),
    'scarf_pastel_stripe': lambda: build_knit_scarf('pink', 'lav_hi'),
    'scarf_bandana': build_bandana,
    'scarf_royal_cloak': lambda: build_cloak('purple', 'gold', 'gold_hi'),
    'scarf_forest_cape': lambda: build_cloak('forest', 'leather', 'bronze'),
    # 5. Hair Accents
    'hair_pink_bow': build_pink_bow,
    'hair_star_clips': build_star_clips,
    'hair_blossom': build_blossom,
    'hair_flower_crown': build_flower_crown,
    'hair_mini_halo': build_mini_halo,
    'hair_devil_horns': build_devil_horns,
    # 6. Wristwear
    'wrist_friendship': lambda: build_cuff('coral', 'teal', 'gold_hi'),
    'wrist_gold_bangle': lambda: build_cuff('gold', 'gold_hi', 'amethyst_hi'),
    'wrist_leather_cuff': lambda: build_cuff('leather', 'leather_dk', 'gold'),
    'wrist_watch': build_watch,
    'wrist_sweatband': lambda: build_cuff('white', 'red'),
    # 7. Shoulder Buddies: now use existing follower doll models (bm:doll_* / bm:emma3d) directly!
    # 8. Waist / Belt Charms
    'waist_pouch': build_waist_pouch,
    'waist_lantern': build_hip_lantern,
    'waist_ribbon_sash': build_ribbon_sash,
    'waist_coin_purse': build_coin_purse,
    'waist_keychain': build_keychain,
}


def display_for(key):
    gui_rot = [18, 210, 0] if not key.startswith('back_') else [18, 35, 0]
    gui_tr = [0, -1.5, 0] if key.startswith(('hat_', 'buddy_', 'hair_')) else [0, 0, 0]
    if key.startswith(('scarf_royal', 'scarf_forest')):
        gui_tr = [0, 1.5, 0]
    scale = 0.82 if key.startswith(('hat_sun', 'hat_wizard', 'scarf_royal', 'scarf_forest')) else 0.95
    return {
        'gui': {'rotation': gui_rot, 'scale': [scale] * 3, 'translation': gui_tr},
        'ground': {'scale': [0.45] * 3, 'translation': [0, 3, 0]},
        'fixed': {'rotation': [0, 180, 0], 'scale': [0.85] * 3},
        'thirdperson_righthand': {'rotation': [15, 200, 0], 'translation': [0, 2.5, 1], 'scale': [0.45] * 3},
        'thirdperson_lefthand': {'rotation': [15, 200, 0], 'translation': [0, 2.5, 1], 'scale': [0.45] * 3},
        'firstperson_righthand': {'rotation': [12, 200, 0], 'translation': [0, 2.5, 1], 'scale': [0.45] * 3},
        'firstperson_lefthand': {'rotation': [12, 200, 0], 'translation': [0, 2.5, 1], 'scale': [0.45] * 3},
    }


def apply(root):
    A = os.path.join(root, 'assets', 'bm')
    for sub in ('models/item', 'items', 'textures/block'):
        os.makedirs(os.path.join(A, sub), exist_ok=True)
    painted([])
    ATLAS.image().save(os.path.join(A, 'textures', 'block', 'accessories.png'))

    # write dedicated textured assets
    generate_straw_hat_texture(os.path.join(A, 'textures', 'block', 'acc_straw_hat.png'))
    generate_fabric_texture(os.path.join(A, 'textures', 'block', 'acc_beret.png'), (192, 44, 54), (228, 78, 86), (132, 22, 34), (118, 20, 32), (82, 14, 24), 4110, mode='felt')
    generate_fabric_texture(os.path.join(A, 'textures', 'block', 'acc_forest_cape.png'), (48, 108, 60), (76, 144, 82), (28, 68, 38), (128, 82, 44), (206, 152, 74), 4111, mode='wool')
    generate_fabric_texture(os.path.join(A, 'textures', 'block', 'acc_royal_cloak.png'), (116, 56, 168), (156, 94, 212), (72, 32, 114), (228, 186, 68), (255, 228, 124), 4112, mode='wool')
    CUSTOM_TEX = {
        'hat_sun_hat': 'bm:block/acc_straw_hat',
        'hat_beret': 'bm:block/acc_beret',
        'scarf_forest_cape': 'bm:block/acc_forest_cape',
        'scarf_royal_cloak': 'bm:block/acc_royal_cloak',
    }

    for key, fn in ITEMS.items():
        tex = CUSTOM_TEX.get(key, 'bm:block/accessories')
        mdl = {
            'textures': {'p': tex, 'particle': tex},
            'elements': painted(fn()),
            'display': display_for(key),
        }
        with open(os.path.join(A, 'models', 'item', f'acc_{key}.json'), 'w', encoding='utf-8') as f:
            json.dump(mdl, f, separators=(',', ':'))
        with open(os.path.join(A, 'items', f'acc_{key}.json'), 'w', encoding='utf-8') as f:
            json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/acc_{key}'}}, f, separators=(',', ':'))

    print(f'accessories_art: {len(ITEMS)} wearable accessories across 8 categories ({len(ATLAS.keys)} materials)')


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'out_p2', 'BlackMarket_RP')
    apply(root)
    done = root + '.done'
    if os.path.exists(done):
        open(done, 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
