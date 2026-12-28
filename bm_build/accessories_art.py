"""3.8i: WEARABLE ACCESSORIES (life/Accessories) — 8 categories (47 3D voxel models) for followers, kept on at home and when summoned:
  hat    Hats (8)                 neck   Necklaces (6)            back   Backpacks (6)            scarf  Scarves & Cloaks (6)
  hair   Hair Accents (6)         wrist  Wristwear (5)            buddy  Shoulder Buddies (5)     waist  Waist / Belt Charms (5)

Convention (matches eyewear_art.py + ClientBodies.fitted):
  - Model space is [0..16] centered at [8, 8, 8]; north (-Z) faces FORWARD, south (+Z) faces BACKWARD, +Y is UP.
  - All 47 models share one clean 64x64 RGBA palette (assets/bm/textures/block/accessories.png); each swatch is a 4x4 tile (16x16 grid = 256 swatches)
    with bright/mid/dark tones so top/front/side faces have natural voxel shading and zero UV bleed.
apply(root): called by gen_rp.py right after eyewear_art; standalone run tests/applies directly to out_p2/BlackMarket_RP (or a given dir)."""
import json, os, struct, sys, zlib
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

    def box(self, x1, y1, z1, x2, y2, z2, mat, rot=None, shade=True):
        t, m, d = MAT_IDX[mat]
        faces = {
            'up': {'uv': _uv(t), 'texture': '#p'},
            'down': {'uv': _uv(d), 'texture': '#p'},
            'north': {'uv': _uv(m), 'texture': '#p'},
            'south': {'uv': _uv(d), 'texture': '#p'},
            'east': {'uv': _uv(d), 'texture': '#p'},
            'west': {'uv': _uv(m), 'texture': '#p'},
        }
        el = {
            'from': [round(min(x1, x2), 3), round(min(y1, y2), 3), round(min(z1, z2), 3)],
            'to': [round(max(x1, x2), 3), round(max(y1, y2), 3), round(max(z1, z2), 3)],
            'faces': faces,
        }
        if not shade:
            el['shade'] = False
        if rot:
            el['rotation'] = rot
        self.els.append(el)
        return self


def rot(axis, angle, origin):
    return {'axis': axis, 'angle': angle, 'origin': origin}


# ------------------------------------------------------------------------------------------------ 1. HATS (bottom hugs y=8.0)
def build_beanie(main_mat, pom_mat):
    b = Builder()
    b.box(2.0, 7.6, 2.0, 14.0, 9.8, 14.0, main_mat)       # ribbed folded cuff
    b.box(2.6, 9.8, 2.6, 13.4, 12.6, 13.4, main_mat)      # mid dome
    b.box(3.8, 12.6, 3.8, 12.2, 14.0, 12.2, main_mat)     # crown
    b.box(6.4, 14.0, 6.4, 9.6, 16.0, 9.6, pom_mat)        # pom-pom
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
    b.box(2.4, 7.8, 2.4, 13.6, 12.0, 13.6, 'cobalt')      # dome
    b.box(3.4, 12.0, 3.4, 12.6, 13.0, 12.6, 'cobalt')     # top crown
    b.box(5.0, 8.2, 2.2, 11.0, 11.4, 2.6, 'white')        # front white panel
    b.box(2.6, 7.8, -2.6, 13.4, 8.6, 2.6, 'navy')         # front visor bill (-Z = front)
    b.box(7.2, 13.0, 7.2, 8.8, 13.7, 8.8, 'white')        # top button
    return b.els


def build_wizard():
    b = Builder()
    b.box(-0.5, 7.8, -0.5, 16.5, 8.6, 16.5, 'indigo')     # wide brim
    b.box(2.8, 8.6, 2.8, 13.2, 10.0, 13.2, 'gold')        # gold hatband
    b.box(3.4, 10.0, 3.4, 12.6, 13.0, 12.6, 'indigo')     # lower cone
    b.box(4.6, 13.0, 4.8, 11.4, 16.2, 11.6, 'indigo', rot('x', -10, [8, 13, 8]))  # mid cone
    b.box(6.0, 15.8, 6.6, 10.0, 19.0, 10.6, 'indigo', rot('x', -22, [8, 16, 8]))  # crooked tip
    b.box(7.0, 10.6, 3.1, 9.0, 12.4, 3.6, 'gold_hi', shade=False)  # glowing front star
    return b.els


def build_cowboy():
    b = Builder()
    b.box(1.5, 7.8, 0.2, 14.5, 8.6, 15.8, 'leather')      # flat front/back brim
    b.box(-0.6, 8.2, 1.2, 2.2, 9.4, 14.8, 'leather', rot('z', 22, [2, 8.4, 8]))   # curled right brim
    b.box(13.8, 8.2, 1.2, 16.6, 9.4, 14.8, 'leather', rot('z', -22, [14, 8.4, 8]))  # curled left brim
    b.box(2.8, 8.6, 2.8, 13.2, 9.8, 13.2, 'leather_dk')   # band
    b.box(6.8, 8.7, 2.5, 9.2, 9.7, 3.0, 'gold')           # front brass buckle
    b.box(3.2, 9.8, 3.2, 12.8, 13.8, 12.8, 'leather')     # tall crown
    b.box(4.2, 13.8, 3.6, 6.8, 14.6, 12.4, 'leather')     # pinched side ridge R
    b.box(9.2, 13.8, 3.6, 11.8, 14.6, 12.4, 'leather')    # pinched side ridge L
    return b.els


def build_tophat():
    b = Builder()
    b.box(0.5, 7.8, 0.5, 15.5, 8.6, 15.5, 'black')        # sleek brim
    b.box(2.8, 8.6, 2.8, 13.2, 10.2, 13.2, 'crimson')     # satin ribbon
    b.box(3.0, 10.2, 3.0, 13.0, 16.5, 13.0, 'black')      # tall cylinder
    b.box(2.8, 16.5, 2.8, 13.2, 17.2, 13.2, 'charcoal')   # flared crown top
    return b.els


# ------------------------------------------------------------------------------------------------ 2. NECKLACES (front at -Z, compact chest drape)
def build_chain(chain_mat, charm_fn=None):
    b = Builder()
    # Sleek U-shaped chain draping down upper chest
    b.box(3.8, 9.2, 7.6, 4.9, 10.4, 8.6, chain_mat)
    b.box(11.1, 9.2, 7.6, 12.2, 10.4, 8.6, chain_mat)
    b.box(4.4, 7.8, 7.3, 5.5, 9.4, 8.3, chain_mat)
    b.box(10.5, 7.8, 7.3, 11.6, 9.4, 8.3, chain_mat)
    b.box(5.2, 6.8, 7.1, 6.5, 8.0, 8.1, chain_mat)
    b.box(9.5, 6.8, 7.1, 10.8, 8.0, 8.1, chain_mat)
    b.box(6.4, 6.2, 7.0, 9.6, 7.2, 8.0, chain_mat)
    if charm_fn:
        charm_fn(b)
    return b.els


def build_pearls():
    b = Builder()
    pts = [(4.0, 9.8, 7.9), (4.8, 8.6, 7.5), (5.8, 7.5, 7.2), (7.1, 6.8, 7.0),
           (8.9, 6.8, 7.0), (10.2, 7.5, 7.2), (11.2, 8.6, 7.5), (12.0, 9.8, 7.9)]
    for x, y, z in pts:
        b.box(x - 0.65, y - 0.65, z - 0.65, x + 0.65, y + 0.65, z + 0.65, 'cream')
    return b.els


def build_heart_locket():
    def charm(b):
        b.box(6.2, 4.6, 6.3, 8.0, 6.6, 7.7, 'rose')
        b.box(8.0, 4.6, 6.3, 9.8, 6.6, 7.7, 'rose')
        b.box(6.9, 3.6, 6.4, 9.1, 4.8, 7.6, 'rose')
        b.box(7.4, 3.0, 6.5, 8.6, 3.8, 7.5, 'rose')
        b.box(7.3, 5.2, 6.1, 8.7, 6.4, 6.5, 'gold_hi')
    return build_chain('gold', charm)


def build_amethyst_pendant():
    def charm(b):
        b.box(7.1, 5.6, 6.3, 8.9, 6.8, 7.7, 'silver')
        b.box(6.8, 3.4, 6.1, 9.2, 5.8, 7.9, 'amethyst', shade=False)
        b.box(7.3, 2.4, 6.4, 8.7, 3.6, 7.6, 'amethyst_hi', shade=False)
    return build_chain('silver', charm)


def build_emerald_amulet():
    def charm(b):
        b.box(6.2, 3.4, 6.4, 9.8, 6.8, 7.8, 'gold')
        b.box(6.9, 4.0, 6.0, 9.1, 6.2, 6.7, 'emerald', shade=False)
    return build_chain('gold', charm)


def build_star_charm():
    def charm(b):
        b.box(7.2, 3.0, 6.3, 8.8, 6.8, 7.5, 'gold_hi', shade=False)
        b.box(5.8, 4.3, 6.3, 10.2, 5.7, 7.5, 'gold_hi', shade=False)
        b.box(6.6, 3.7, 6.1, 9.4, 6.1, 7.7, 'gold', shade=False)
    return build_chain('sky', charm)


# ------------------------------------------------------------------------------------------------ 3. BACKPACKS (back at +Z)
def build_backpack_base(b, body_mat, trim_mat):
    # shoulder straps wrapping slightly forward to z=6.2
    b.box(3.2, 5.0, 7.4, 4.8, 12.2, 8.8, trim_mat)
    b.box(11.2, 5.0, 7.4, 12.8, 12.2, 8.8, trim_mat)
    b.box(3.0, 3.6, 8.0, 13.0, 12.4, 13.4, body_mat)      # main pack body
    b.box(3.4, 11.4, 8.2, 12.6, 12.8, 13.8, trim_mat)     # top flap


def build_adventurer_pack():
    b = Builder()
    build_backpack_base(b, 'leather', 'leather_dk')
    b.box(4.4, 4.6, 13.4, 11.6, 9.2, 15.0, 'leather_dk')  # outer pocket
    b.box(7.0, 7.8, 14.8, 9.0, 9.4, 15.5, 'gold')         # brass clasp
    b.box(2.2, 12.8, 9.4, 13.8, 15.2, 12.2, 'tan')        # rolled bedroll on top
    b.box(4.2, 12.6, 9.2, 5.2, 15.4, 12.4, 'leather_dk')  # bedroll strap R
    b.box(10.8, 12.6, 9.2, 11.8, 15.4, 12.4, 'leather_dk')  # bedroll strap L
    return b.els


def build_pastel_pack():
    b = Builder()
    build_backpack_base(b, 'pink', 'pink_hi')
    b.box(4.6, 4.4, 13.4, 11.4, 8.6, 14.8, 'cream')       # cream front pocket
    b.box(6.2, 8.0, 14.7, 9.8, 8.7, 15.2, 'gold')         # gold zipper
    b.box(6.6, 12.8, 10.0, 9.4, 14.2, 11.2, 'pink_hi')    # cute top handle loop
    return b.els


def build_picnic_pack():
    b = Builder()
    b.box(3.2, 5.0, 7.4, 4.6, 12.0, 8.6, 'leather')
    b.box(11.4, 5.0, 7.4, 12.8, 12.0, 8.6, 'leather')
    b.box(2.6, 3.8, 8.0, 13.4, 11.6, 13.6, 'wicker')      # wicker basket
    b.box(2.4, 11.4, 7.8, 13.6, 12.8, 13.8, 'straw_dk')   # basket rim
    # red & white checkered cloth peeking out
    b.box(3.4, 10.6, 13.5, 6.2, 12.6, 14.2, 'red')
    b.box(6.2, 10.6, 13.5, 9.0, 12.6, 14.2, 'white')
    b.box(9.0, 10.6, 13.5, 11.8, 12.6, 14.2, 'red')
    b.box(6.4, 12.8, 9.8, 9.6, 14.2, 11.8, 'straw')       # basket handle
    return b.els


def build_explorer_pack():
    b = Builder()
    build_backpack_base(b, 'forest', 'leather')
    b.box(4.6, 4.8, 13.4, 11.4, 9.4, 14.8, 'green')
    b.box(13.0, 5.0, 9.4, 15.0, 9.4, 12.0, 'silver')      # side canteen
    b.box(1.0, 5.0, 9.8, 3.0, 8.4, 11.8, 'amber', shade=False)  # lashed lantern glow
    b.box(0.8, 8.4, 9.6, 3.2, 9.2, 12.0, 'charcoal')      # lantern cap
    b.box(2.6, 12.8, 9.4, 13.4, 15.0, 12.0, 'tan')        # bedroll
    return b.els


def build_satchel():
    b = Builder()
    b.box(3.0, 4.4, 8.0, 13.0, 11.4, 12.0, 'leather_dk', rot('z', -10, [8, 8, 10]))
    b.box(3.2, 8.6, 11.6, 12.8, 11.6, 12.6, 'leather', rot('z', -10, [8, 8, 10]))
    b.box(4.6, 7.6, 12.2, 6.0, 9.4, 12.9, 'gold', rot('z', -10, [8, 8, 10]))
    b.box(10.0, 7.6, 12.2, 11.4, 9.4, 12.9, 'gold', rot('z', -10, [8, 8, 10]))
    return b.els


def build_rat_plush():
    b = Builder()
    b.box(3.4, 5.0, 7.4, 4.6, 11.8, 8.6, 'rat_lt')
    b.box(11.4, 5.0, 7.4, 12.6, 11.8, 8.6, 'rat_lt')
    b.box(3.4, 3.6, 8.0, 12.6, 12.2, 13.6, 'rat_purp')    # plump rat plush body
    b.box(4.8, 4.8, 13.4, 11.2, 9.2, 14.2, 'rat_lt')      # soft belly/face patch
    # big round rat ears
    b.box(1.4, 11.2, 9.4, 5.2, 15.0, 11.8, 'rat_purp')
    b.box(2.2, 12.0, 11.6, 4.4, 14.2, 12.2, 'pink')
    b.box(10.8, 11.2, 9.4, 14.6, 15.0, 11.8, 'rat_purp')
    b.box(11.6, 12.0, 11.6, 13.8, 14.2, 12.2, 'pink')
    # eyes & cute pink nose on the back of the pack
    b.box(5.4, 9.6, 13.6, 6.6, 10.8, 14.3, 'black')
    b.box(9.4, 9.6, 13.6, 10.6, 10.8, 14.3, 'black')
    b.box(7.1, 7.8, 13.8, 8.9, 9.0, 15.0, 'pink')
    return b.els


# ------------------------------------------------------------------------------------------------ 4. SCARVES & CLOAKS (inner opening 8.8 x 6.0 = 0.55 x 0.375, matches humanoid torso!)
def build_knit_scarf(main_mat, stripe_mat):
    b = Builder()
    # cozy wrap hugging collar (hollow 3.6..12.4 x 5.0..11.0)
    b.box(2.4, 7.2, 3.8, 13.6, 9.4, 5.2, main_mat)        # front wrap
    b.box(2.4, 7.2, 10.8, 13.6, 9.4, 12.2, main_mat)      # back wrap
    b.box(2.4, 7.2, 5.2, 3.8, 9.4, 10.8, main_mat)        # right wrap
    b.box(12.2, 7.2, 5.2, 13.6, 9.4, 10.8, main_mat)      # left wrap
    b.box(2.5, 7.9, 3.6, 13.5, 8.7, 4.1, stripe_mat)      # accent stripe
    # dangling front scarf tail with fringe
    b.box(4.0, 2.8, 3.7, 6.6, 7.4, 5.0, main_mat)
    b.box(4.0, 4.0, 3.6, 6.6, 4.8, 5.1, stripe_mat)
    b.box(4.2, 1.8, 3.9, 5.0, 2.8, 4.8, 'cream')
    b.box(5.6, 1.8, 3.9, 6.4, 2.8, 4.8, 'cream')
    return b.els


def build_bandana():
    b = Builder()
    b.box(2.6, 7.4, 4.0, 13.4, 9.2, 5.2, 'emerald')
    b.box(2.6, 7.4, 10.8, 13.4, 9.2, 12.0, 'emerald')
    b.box(2.6, 7.4, 5.2, 3.8, 9.2, 10.8, 'emerald')
    b.box(12.2, 7.4, 5.2, 13.4, 9.2, 10.8, 'emerald')
    # classic triangular V-front
    b.box(4.4, 5.6, 3.9, 11.6, 7.5, 5.0, 'emerald')
    b.box(5.8, 4.2, 3.8, 10.2, 5.8, 4.9, 'emerald')
    b.box(7.1, 3.2, 3.7, 8.9, 4.4, 4.8, 'gold')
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
    b = Builder()
    # perched on top-right of head
    b.box(1.2, 8.2, 4.8, 4.6, 11.8, 7.8, 'pink', rot('z', 18, [4.6, 9.6, 6.2]))
    b.box(5.4, 8.2, 4.8, 8.8, 11.8, 7.8, 'pink', rot('z', -18, [5.4, 9.6, 6.2]))
    b.box(4.2, 8.8, 4.4, 5.8, 10.8, 7.6, 'rose')          # center knot
    b.box(3.4, 6.4, 5.2, 4.8, 8.8, 6.8, 'pink_hi', rot('z', 14, [4.2, 8.6, 6.0]))
    b.box(5.2, 6.4, 5.2, 6.6, 8.8, 6.8, 'pink_hi', rot('z', -14, [5.8, 8.6, 6.0]))
    return b.els


def build_star_clips():
    b = Builder()
    # two cute star hairpins on the right temple/bangs
    b.box(1.2, 8.2, 3.2, 4.4, 9.8, 4.6, 'gold_hi', shade=False)
    b.box(2.0, 7.4, 3.2, 3.6, 10.6, 4.6, 'gold_hi', shade=False)
    b.box(4.6, 8.6, 2.8, 7.4, 10.0, 4.2, 'cyan', shade=False)
    b.box(5.3, 7.9, 2.8, 6.7, 10.7, 4.2, 'cyan', shade=False)
    return b.els


def build_blossom():
    b = Builder()
    # layered cherry blossom on top-right
    b.box(1.8, 8.8, 3.8, 5.6, 11.8, 5.6, 'pink_hi')
    b.box(0.8, 8.2, 4.2, 3.2, 10.8, 6.0, 'pink')
    b.box(4.2, 8.2, 4.2, 6.6, 10.8, 6.0, 'pink')
    b.box(2.2, 7.4, 4.0, 5.2, 9.6, 5.8, 'pink')
    b.box(2.9, 9.0, 3.4, 4.5, 10.6, 4.4, 'gold_hi', shade=False)  # stamen
    b.box(5.2, 7.6, 5.2, 7.6, 9.0, 7.2, 'leaf')           # little leaf
    return b.els


def build_flower_crown():
    b = Builder()
    # woven leafy ring
    b.box(1.6, 7.6, 1.6, 14.4, 9.2, 3.4, 'leaf')
    b.box(1.6, 7.6, 12.6, 14.4, 9.2, 14.4, 'leaf')
    b.box(1.6, 7.6, 3.4, 3.4, 9.2, 12.6, 'leaf')
    b.box(12.6, 7.6, 3.4, 14.4, 9.2, 12.6, 'leaf')
    # colorful blossoms all around
    flowers = [(3.4, 1.4, 'pink_hi'), (7.2, 1.2, 'yellow'), (11.2, 1.4, 'sky'),
               (1.2, 7.2, 'lav_hi'), (13.4, 7.2, 'pink_hi'), (7.2, 13.4, 'coral')]
    for x, z, m in flowers:
        b.box(x, 8.0, z, x + 2.0, 10.0, z + 2.0, m)
        b.box(x + 0.5, 8.5, z - 0.2, x + 1.5, 9.5, z + 2.2, 'gold_hi')
    return b.els


def build_mini_halo():
    b = Builder()
    # floating luminous golden halo hovering cleanly above head
    b.box(3.2, 11.4, 3.2, 12.8, 12.6, 4.8, 'gold_hi', shade=False)
    b.box(3.2, 11.4, 11.2, 12.8, 12.6, 12.8, 'gold_hi', shade=False)
    b.box(3.2, 11.4, 4.8, 4.8, 12.6, 11.2, 'gold_hi', shade=False)
    b.box(11.2, 11.4, 4.8, 12.8, 12.6, 11.2, 'gold_hi', shade=False)
    return b.els


def build_devil_horns():
    b = Builder()
    for sx, ang in ((3.2, 22), (10.6, -22)):
        b.box(sx, 7.6, 5.4, sx + 2.2, 10.4, 7.6, 'crimson')
        b.box(sx + (0.2 if ang > 0 else 0.4), 10.0, 5.6, sx + (1.8 if ang > 0 else 2.0), 12.6, 7.2, 'red', rot('z', ang, [sx + 1.1, 10.2, 6.4]))
    return b.els


# ------------------------------------------------------------------------------------------------ 6. WRISTWEAR (wraps wrist at y=8.0)
def build_cuff(mat1, mat2=None, gem=None):
    b = Builder()
    b.box(3.2, 6.6, 3.2, 12.8, 9.4, 5.0, mat1)
    b.box(3.2, 6.6, 11.0, 12.8, 9.4, 12.8, mat1)
    b.box(3.2, 6.6, 5.0, 5.0, 9.4, 11.0, mat1)
    b.box(11.0, 6.6, 5.0, 12.8, 9.4, 11.0, mat1)
    if mat2:
        b.box(3.0, 7.4, 3.0, 13.0, 8.6, 5.2, mat2)
        b.box(3.0, 7.4, 10.8, 13.0, 8.6, 13.0, mat2)
        b.box(3.0, 7.4, 5.2, 5.2, 8.6, 10.8, mat2)
        b.box(10.8, 7.4, 5.2, 13.0, 8.6, 10.8, mat2)
    if gem:
        b.box(6.8, 7.0, 2.4, 9.2, 9.0, 3.6, gem, shade=False)
    return b.els


def build_watch():
    b = Builder()
    b.box(3.6, 7.0, 3.6, 12.4, 9.0, 5.2, 'tan')
    b.box(3.6, 7.0, 10.8, 12.4, 9.0, 12.4, 'tan')
    b.box(3.6, 7.0, 5.2, 5.2, 9.0, 10.8, 'tan')
    b.box(10.8, 7.0, 5.2, 12.4, 9.0, 10.8, 'tan')
    # watch bezel & white dial on outside of wrist (-Z)
    b.box(5.4, 6.0, 2.2, 10.6, 10.0, 4.0, 'gold')
    b.box(6.2, 6.6, 1.9, 9.8, 9.4, 2.5, 'white', shade=False)
    b.box(7.7, 7.8, 1.7, 8.3, 9.0, 2.1, 'black')          # clock hand
    b.box(7.8, 7.8, 1.7, 9.2, 8.3, 2.1, 'black')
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
    b.box(2.6, 7.2, 4.0, 13.4, 8.8, 5.0, belt_mat)
    b.box(2.6, 7.2, 11.0, 13.4, 8.8, 12.0, belt_mat)
    b.box(2.6, 7.2, 5.0, 3.6, 8.8, 11.0, belt_mat)
    b.box(12.4, 7.2, 5.0, 13.4, 8.8, 11.0, belt_mat)
    b.box(6.8, 7.0, 3.7, 9.2, 9.0, 4.3, buckle_mat)


def build_waist_pouch():
    b = Builder()
    build_belt(b, 'leather_dk', 'gold')
    b.box(0.8, 4.2, 5.8, 2.8, 8.0, 10.2, 'leather')       # snug right-hip satchel
    b.box(0.6, 6.4, 5.6, 2.7, 8.2, 10.4, 'leather_dk')    # flap
    b.box(0.4, 5.8, 7.4, 0.9, 6.8, 8.6, 'gold')           # clasp
    return b.els


def build_hip_lantern():
    b = Builder()
    build_belt(b, 'leather', 'bronze')
    b.box(1.2, 6.8, 7.3, 2.7, 8.4, 8.7, 'charcoal')       # hook
    b.box(0.6, 3.8, 6.7, 2.6, 6.8, 9.3, 'amber', shade=False)  # glowing mini lantern
    b.box(0.4, 6.6, 6.5, 2.7, 7.3, 9.5, 'charcoal')       # lantern top
    b.box(0.4, 3.3, 6.5, 2.7, 4.0, 9.5, 'charcoal')       # lantern base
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
    b = Builder()
    build_belt(b, 'leather_dk', 'gold')
    b.box(0.6, 4.4, 6.4, 2.8, 7.2, 9.6, 'crimson')        # plump velvet pouch
    b.box(1.2, 7.2, 7.0, 2.6, 8.2, 9.0, 'gold')           # gold drawstring neck
    b.box(0.4, 5.2, 7.2, 0.9, 6.6, 8.8, 'gold_hi', shade=False)  # coin emblem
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
    # write shared 64x64 palette
    png_path = os.path.join(A, 'textures', 'block', 'accessories.png')
    assert len(PALETTE_LIST) <= 256, f'palette overflow: {len(PALETTE_LIST)}'
    if Image is not None:
        im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
        for idx, rgba in enumerate(PALETTE_LIST):
            gx, gy = (idx % 16) * 4, (idx // 16) * 4
            for dx in range(4):
                for dy in range(4):
                    im.putpixel((gx + dx, gy + dy), rgba)
        im.save(png_path)
    else:
        grid = bytearray(64 * 64 * 4)
        for idx, rgba in enumerate(PALETTE_LIST):
            gx, gy = (idx % 16) * 4, (idx // 16) * 4
            for dx in range(4):
                for dy in range(4):
                    o = ((gy + dy) * 64 + (gx + dx)) * 4
                    grid[o:o + 4] = bytes(rgba)
        def _chunk(tag, data):
            return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)
        raw = b''.join(b'\x00' + bytes(grid[y * 256:(y + 1) * 256]) for y in range(64))
        with open(png_path, 'wb') as f:
            f.write(b'\x89PNG\r\n\x1a\n' + _chunk(b'IHDR', struct.pack('>IIBBBBB', 64, 64, 8, 6, 0, 0, 0)) + _chunk(b'IDAT', zlib.compress(raw, 9)) + _chunk(b'IEND', b''))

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
            'elements': fn(),
            'display': display_for(key),
        }
        with open(os.path.join(A, 'models', 'item', f'acc_{key}.json'), 'w', encoding='utf-8') as f:
            json.dump(mdl, f, separators=(',', ':'))
        with open(os.path.join(A, 'items', f'acc_{key}.json'), 'w', encoding='utf-8') as f:
            json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/acc_{key}'}}, f, separators=(',', ':'))

    print(f'accessories_art: {len(ITEMS)} wearable accessories across 8 categories ({len(PALETTE_LIST)} palette tiles)')


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'out_p2', 'BlackMarket_RP')
    apply(root)
    done = root + '.done'
    if os.path.exists(done):
        open(done, 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
