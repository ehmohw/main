"""8.3a: THE CERULEAN MAW ("Tullius's Living Frozen Ghost Ship") — 3D Art, 64x64 Pixel Textures & Icons.

Legendary Follower #80 — built with rigkit.py exact point-to-point seg()/chain() geometry and rich
64x64 pixel-art procedural textures matching Tullius's icy-teal/frost-bone aesthetic:
  - 5 articulated parts (all strictly within [-16, 32] MC model bounds):
      * maw_hull_<pal>    — frost-rimed dark timber frigate hull, raised stern quarterdeck,
                            icicle keel, glowing stern cabin windows, and ghost helm wheel.
      * maw_jaw_<pal>     — articulated living jagged ice-fang lower jaw hinged at the prow
                            (opens wide & chomps shut in combat via CeruleanMawAnim!).
      * maw_sails_<pal>   — tall frost-encrusted mainmast, bowsprit, curved billowing tattered
                            spectral sails, glowing crow's nest beacon, and fluttering pennant.
      * maw_cannons_<pal> — port & starboard broadside spectral cannons + hanging frozen chains.
      * maw_wake_<pal>    — swirling frozen sea-spray & ice-floe wake hovering under the keel.
  - 6 palettes: std (Frozen Cerulean), sh (Abyssal Midnight Gold Shiny), c1..c4 (Heist Cosmetics).
  - Crisp 32x32 portrait (maw.png), 16x16 flat 2D summon sprite (maw_wheel.png), Chibi/Gold Dolls,
    and Spectral Cannonball VFX model (maw_cannonball).
"""
from __future__ import annotations
import json
import math
import pathlib
import random
import struct
import sys
import zlib

_HERE = pathlib.Path(__file__).resolve().parent
if str(_HERE) not in sys.path:
    sys.path.insert(0, str(_HERE))

from rigkit import el as rk_el, seg as rk_seg  # noqa: E402


# ================================================================ PURE-STDLIB PNG
def write_png(w: int, h: int, px: bytearray) -> bytes:
    def chunk(tag: bytes, body: bytes) -> bytes:
        return struct.pack('>I', len(body)) + tag + body + struct.pack('>I', zlib.crc32(tag + body) & 0xFFFFFFFF)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        raw += px[y * w * 4:(y + 1) * w * 4]
    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b'')


def mk_px(w: int, h: int) -> bytearray:
    return bytearray(w * h * 4)


def put(px: bytearray, w: int, h: int, x: int, y: int, rgba: tuple[int, int, int, int]) -> None:
    if 0 <= x < w and 0 <= y < h:
        i = (y * w + x) * 4
        px[i:i + 4] = bytes(rgba)


def clamp8(v: float) -> int:
    return max(0, min(255, int(round(v))))


def mix3(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return (clamp8(a[0] + (b[0] - a[0]) * t), clamp8(a[1] + (b[1] - a[1]) * t), clamp8(a[2] + (b[2] - a[2]) * t))


def mix(a: tuple[int, int, int], b: tuple[int, int, int], t: float, al: int = 255) -> tuple[int, int, int, int]:
    c = mix3(a, b, t)
    return (c[0], c[1], c[2], al)


# ================================================================ 64x64 PIXEL-ART SHIP TEXTURES
def tex_frosted_wood(hi: tuple[int, int, int], mid: tuple[int, int, int], lo: tuple[int, int, int],
                     frost: tuple[int, int, int], seed: int) -> bytes:
    """64x64 weathered sunken pirate hull timber with plank seams, iron rivets & rime frost veins."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    for y in range(H):
        plank = (y // 16)
        seam = (y % 16 == 0)
        hi_edge = (y % 16 == 1)
        for x in range(W):
            grain = math.sin(x * 0.22 + plank * 2.1 + math.sin(y * 0.4) * 0.7) * 0.5 + 0.5
            c = mix3(lo, mid, 0.35 + 0.65 * grain)
            if hi_edge:
                c = mix3(c, hi, 0.45)
            elif seam:
                c = mix3(lo, (6, 10, 14), 0.65)
            # Frost patches creeping along plank edges
            f_wave = math.sin(x * 0.14 + y * 0.09) * math.cos(x * 0.07 - y * 0.16)
            if f_wave > 0.56 or (y % 16 in (14, 15) and (x + plank * 7) % 5 < 2):
                c = mix3(c, frost, 0.42)
            n = rnd.randint(-6, 6)
            put(px, W, H, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n), 255))
    # Iron hull bolt nails
    for py in (4, 12, 20, 28, 36, 44, 52, 60):
        for px0 in (6, 22, 38, 54):
            put(px, W, H, px0, py, (16, 22, 28, 255))
            put(px, W, H, px0 + 1, py + 1, mix(hi, frost, 0.5, 255))
    return write_png(W, H, px)


def tex_ghost_sail(hi: tuple[int, int, int], mid: tuple[int, int, int], lo: tuple[int, int, int],
                   rim: tuple[int, int, int], seed: int) -> bytes:
    """64x64 tattered spectral sailcloth with stitched canvas seams, icy shimmer, and ragged bottom tears."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    for y in range(H):
        for x in range(W):
            # Ragged tattered lower hem (transparent notches at bottom!)
            tear_h = 54 + int(round(5.0 * math.sin(x * 0.34) + 3.0 * math.cos(x * 0.72)))
            if y > tear_h:
                continue
            # Occasional ghostly bullet/frost holes
            if (18 <= x <= 22 and 34 <= y <= 39) or (46 <= x <= 49 and 22 <= y <= 26):
                continue
            t_v = y / 63.0
            c = mix3(hi, mid, min(1.0, t_v * 1.4)) if t_v < 0.65 else mix3(mid, lo, (t_v - 0.65) / 0.35)
            # Stitched sail panel lines
            if x % 16 == 0 or y % 20 == 0:
                c = mix3(c, lo, 0.45)
            elif y >= tear_h - 2:
                c = mix3(c, rim, 0.72)
            # Subtle ghostly vertical weave
            n = rnd.randint(-5, 5) + (((x ^ y) & 1) * 4 - 2)
            al = 228 if y < tear_h - 3 else 196
            put(px, W, H, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n), al))
    return write_png(W, H, px)


def tex_glacial_ice(hi: tuple[int, int, int], mid: tuple[int, int, int], lo: tuple[int, int, int],
                    gleam: tuple[int, int, int], seed: int, al: int = 238) -> bytes:
    """64x64 razor glacial frost crystal with dark bevel edges and crisp diagonal fracture gleam."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    for y in range(H):
        for x in range(W):
            if x < 2 or x >= W - 2 or y < 2 or y >= H - 2:
                c = mix3(lo, (12, 22, 34), 0.55)
                put(px, W, H, x, y, (c[0], c[1], c[2], 255))
                continue
            t = max(0.0, min(1.0, (63 - y) / 63.0 * 0.7 + x / 63.0 * 0.3))
            c = mix3(lo, mid, t * 2.0) if t < 0.5 else mix3(mid, hi, (t - 0.5) * 2.0)
            band = abs(((x - y * 0.72) % 22) - 11)
            if band < 2.2:
                c = mix3(c, gleam, 0.65)
            elif band < 4.0:
                c = mix3(c, hi, 0.30)
            n = rnd.randint(-5, 5)
            put(px, W, H, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n), al))
    return write_png(W, H, px)


def tex_sea_metal(hi: tuple[int, int, int], mid: tuple[int, int, int], lo: tuple[int, int, int],
                  patina: tuple[int, int, int], seed: int) -> bytes:
    """64x64 weathered tarnished iron / sea-brass with verdigris frost patina."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    for y in range(H):
        for x in range(W):
            s = math.sin(x * 0.17 - y * 0.12) * 0.5 + 0.5
            c = mix3(lo, mid, s)
            if s > 0.82:
                c = mix3(c, hi, 0.6)
            if math.sin(x * 0.25 + y * 0.21) > 0.68:
                c = mix3(c, patina, 0.42)
            n = rnd.randint(-6, 6)
            put(px, W, H, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n), 255))
    return write_png(W, H, px)


def tex_glow_core(core: tuple[int, int, int], outer: tuple[int, int, int], dark: tuple[int, int, int]) -> bytes:
    """64x64 luminous spectral ghost-fire / cabin window / lantern core."""
    W = H = 64
    px = mk_px(W, H)
    for y in range(H):
        for x in range(W):
            r = math.hypot(x - 31.5, y - 31.5) / 31.5
            if x < 4 or x >= 60 or y < 4 or y >= 60 or (30 <= x <= 33) or (30 <= y <= 33):
                c = dark
            elif r < 0.45:
                c = mix3((255, 255, 255), core, r / 0.45)
            else:
                c = mix3(core, outer, min(1.0, (r - 0.45) / 0.55))
            put(px, W, H, x, y, (c[0], c[1], c[2], 255))
    return write_png(W, H, px)


# ================================================================ 32x32 PORTRAIT & 16x16 SUMMON SPRITE
def build_maw_head_icon_32() -> bytes:
    """Crisp 32x32 pixel-art portrait of The Cerulean Maw: frost-rimed prow skull-bow, glowing cyan
    ghost-ship eyes, jagged icy fang jaw, and tattered cerulean sail peak rising behind."""
    W = H = 32
    px = mk_px(W, H)
    O     = (10, 16, 24, 255)
    WD_D  = (24, 42, 54, 255)
    WD_M  = (42, 74, 88, 255)
    WD_L  = (72, 118, 132, 255)
    ICE_D = (68, 152, 186, 255)
    ICE_M = (128, 224, 248, 255)
    ICE_H = (224, 252, 255, 255)
    SL_D  = (44, 112, 146, 255)
    SL_L  = (112, 212, 238, 255)
    BRS   = (186, 158, 86, 255)
    EYE   = (104, 252, 255, 255)
    EYW   = (246, 255, 255, 255)

    # 1. Tattered cerulean ghost-sail crest behind the prow (y=2..13)
    for y in range(2, 14):
        hw = 2.0 + (y - 2) * 0.92
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0 - 1, x1 + 2):
            if x == x0 - 1 or x == x1 + 1 or y == 2:
                put(px, W, H, x, y, O)
            else:
                put(px, W, H, x, y, ICE_H if abs(x - 15.5) < 1.0 else (SL_L if x < 16 else SL_D))

    # 2. Frost-rimed ship prow brow & armored timber cheeks (y=9..21)
    for y in range(9, 22):
        hw = 7.2 + (y - 9) * 0.38 if y < 16 else 10.0 - (y - 16) * 0.52
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0 - 1, x1 + 2):
            if x == x0 - 1 or x == x1 + 1 or y == 9:
                put(px, W, H, x, y, O)
            else:
                edge = min(x - x0, x1 - x)
                if y <= 11 or edge == 0:
                    c = ICE_M if y == 10 else BRS
                else:
                    c = WD_L if x < 14 else (WD_M if x < 19 else WD_D)
                put(px, W, H, x, y, c)

    # 3. Recessed dark prow lantern sockets + blazing cyan ghost-ship eyes!
    for side in (-1, 1):
        cx = int(round(15.5 + side * 4.5))
        for dy in (-2, -1, 0, 1, 2):
            for dx in (-2, -1, 0, 1, 2):
                put(px, W, H, cx + dx, 15 + dy, O)
        put(px, W, H, cx - 1, 15, EYE); put(px, W, H, cx, 15, EYW); put(px, W, H, cx + 1, 15, EYE)
        put(px, W, H, cx, 14, EYE);     put(px, W, H, cx, 16, ICE_D)

    # 4. Open roaring cavernous maw + razor ice fangs (upper & lower jaw, y=19..29)!
    for y in range(19, 29):
        hw = max(3.5, 9.2 - (y - 19) * 0.55)
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0 - 1, x1 + 2):
            if x == x0 - 1 or x == x1 + 1 or y == 28:
                put(px, W, H, x, y, O)
            elif y >= 26:
                put(px, W, H, x, y, WD_M if x < 16 else WD_D)
            else:
                put(px, W, H, x, y, (8, 22, 34, 255))

    # Upper razor ice fangs pointing down
    for fx, flen in ((9, 4), (12, 3), (15, 4), (16, 4), (19, 3), (22, 4)):
        for dy in range(flen):
            put(px, W, H, fx, 19 + dy, ICE_H if dy == flen - 1 else ICE_M)
    # Lower razor ice fangs pointing up
    for fx, flen in ((10, 3), (14, 3), (17, 3), (21, 3)):
        for dy in range(flen):
            put(px, W, H, fx, 26 - dy, ICE_H if dy == flen - 1 else ICE_D)

    # Center glowing frost-gem on figurehead brow
    put(px, W, H, 15, 11, EYW); put(px, W, H, 16, 11, EYE)
    put(px, W, H, 15, 12, EYE); put(px, W, H, 16, 12, ICE_M)
    return write_png(W, H, px)


def build_maw_wheel_sprite() -> bytes:
    """Crisp 16x16 flat 2D sprite for 'The Cerulean Helm' (frosted spectral ship's wheel summon item)."""
    px = mk_px(16, 16)
    O   = (12, 20, 30, 255)
    WD  = (56, 98, 116, 255)
    WL  = (96, 152, 170, 255)
    BR  = (204, 172, 92, 255)
    IC  = (128, 236, 255, 255)
    WH  = (242, 255, 255, 255)
    rows = [
        ".......OO.......",
        "......OIIO......",
        "..OO..OWWO..OO..",
        "..OIOWWBBWWOIO..",
        "...OOWOOOOOWO...",
        "...OWO.WW.OWO...",
        ".OOWO.WIIW.OWOO.",
        "OIIBW.IWWIBW.IIO",
        "OIIBW.IWWIBW.IIO",
        ".OOWO.WIIW.OWOO.",
        "...OWO.WW.OWO...",
        "...OOWOOOOOWO...",
        "..OIOWWBBWWOIO..",
        "..OO..OWWO..OO..",
        "......OIIO......",
        ".......OO.......",
    ]
    lut = {'.': (0, 0, 0, 0), 'O': O, 'W': WD, 'L': WL, 'B': BR, 'I': IC, 'H': WH}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                put(px, 16, 16, x, y, lut[ch])
    return write_png(16, 16, px)


# ================================================================ CONNECTED RIGKIT GEOMETRY HELPERS
PIV0 = (0.0, 0.0, 0.0)


def box(fr, to, tex: str, rot=None, light: int = 0, shift=None, uv=None) -> dict:
    return rk_el(fr, to, tex, PIV0, rot=rot, uv=uv, light=light, shift=shift)


def seg(A, B, w: float, h: float, tex: str, up=(0.0, 1.0, 0.0), ext: float = 0.0, light: int = 0, shift=None) -> dict:
    return rk_seg(A, B, w, h, tex, PIV0, up=up, ext=ext, light=light, shift=shift)


def chain(pts, ws, h, tex: str, up=(0.0, 1.0, 0.0), ext: float = 0.20, light: int = 0) -> list[dict]:
    n = len(pts) - 1
    if isinstance(ws, (int, float)):
        ws = [float(ws)] * n
    elif isinstance(ws, tuple) and len(ws) == 2:
        ws = [ws[0] + (ws[1] - ws[0]) * i / max(1, n - 1) for i in range(n)]
    if isinstance(h, tuple) and len(h) == 2:
        hs = [h[0] + (h[1] - h[0]) * i / max(1, n - 1) for i in range(n)]
    else:
        hs = [float(h)] * n
    return [seg(pts[i], pts[i + 1], ws[i], hs[i], tex, up=up, ext=ext, light=light, shift=(0.29 * i, 0.47 * i)) for i in range(n)]


# ================================================================ PALETTES (6)
PALETTES = {
    'std': dict(  # Frozen Cerulean Ghost Ship (matches Tullius's icy teal/bone palette!)
        wood=((82, 134, 148), (44, 78, 92), (20, 38, 48), (164, 232, 248)),
        trim=((214, 184, 108), (156, 126, 62), (88, 68, 30), (96, 186, 174)),
        sail=((198, 246, 255), (108, 206, 234), (44, 114, 152), (232, 254, 255)),
        ice=((218, 252, 255), (108, 224, 252), (42, 116, 176), (255, 255, 255)),
        glow=((132, 252, 255), (44, 194, 226), (18, 32, 46)),
    ),
    'sh': dict(  # Sunken Sovereign Galleon (Shiny!) — ebony hull with 24k gilded veins, royal crimson-gold tattered phantom sails, blazing solar-amethyst fangs!
        wood=((54, 42, 64), (24, 18, 34), (10, 7, 16), (255, 214, 96)),
        trim=((255, 236, 138), (226, 174, 48), (134, 92, 18), (255, 250, 208)),
        sail=((255, 218, 178), (196, 46, 84), (92, 14, 38), (255, 236, 148)),
        ice=((255, 246, 202), (246, 186, 78), (154, 58, 186), (255, 255, 255)),
        glow=((255, 242, 146), (234, 88, 196), (24, 10, 32)),
    ),
    'c1': dict(  # Bloodmoon Crimson Corsair
        wood=((84, 34, 46), (48, 18, 28), (22, 8, 14), (224, 96, 118)),
        trim=((218, 164, 96), (154, 102, 50), (88, 52, 24), (196, 72, 88)),
        sail=((255, 188, 196), (216, 68, 92), (124, 22, 42), (255, 230, 234)),
        ice=((255, 196, 206), (232, 62, 92), (132, 18, 38), (255, 240, 244)),
        glow=((255, 118, 136), (218, 34, 68), (28, 10, 16)),
    ),
    'c2': dict(  # Glacial Diamond Ghost
        wood=((172, 214, 236), (112, 158, 192), (56, 88, 122), (242, 252, 255)),
        trim=((232, 244, 255), (172, 204, 234), (104, 136, 174), (255, 255, 255)),
        sail=((246, 254, 255), (188, 238, 255), (106, 186, 228), (255, 255, 255)),
        ice=((244, 254, 255), (154, 238, 255), (76, 164, 228), (255, 255, 255)),
        glow=((202, 252, 255), (108, 224, 255), (34, 54, 78)),
    ),
    'c3': dict(  # Kraken Deep-Violet
        wood=((68, 52, 94), (38, 28, 58), (18, 12, 32), (126, 224, 196)),
        trim=((142, 214, 186), (78, 148, 126), (38, 82, 72), (178, 248, 222)),
        sail=((172, 248, 226), (78, 198, 176), (34, 104, 98), (222, 255, 246)),
        ice=((186, 255, 232), (76, 226, 184), (32, 124, 102), (242, 255, 250)),
        glow=((112, 255, 206), (62, 196, 178), (18, 26, 36)),
    ),
    'c4': dict(  # Sunken Sun-Brass
        wood=((124, 88, 56), (78, 52, 32), (42, 26, 16), (168, 236, 216)),
        trim=((246, 206, 114), (192, 146, 56), (114, 82, 26), (124, 214, 186)),
        sail=((255, 238, 188), (214, 174, 96), (134, 96, 44), (255, 250, 224)),
        ice=((255, 244, 198), (236, 196, 98), (164, 112, 36), (255, 252, 234)),
        glow=((255, 232, 134), (224, 152, 52), (34, 24, 14)),
    ),
}


# ================================================================ 5-PART LIVING GHOST SHIP RIG
# Orientation in FIXED display space: -Z = BOW (front!), +Z = STERN (back!), +X = STARBOARD, -X = PORT, +Y = UP

def build_hull() -> list[dict]:
    """Frost-rimed sunken frigate hull tapering to a fierce upper-jaw prow + raised stern quarterdeck."""
    els: list[dict] = []

    # 1. Core curved lower hull & keel (tapering smoothly from wide midship to sharp bow & raised stern!)
    els.append(box((-4.4, -2.6, -5.0), (4.4, 2.2, 6.4), 'wood', shift=(0.1, 0.1)))
    # Slanted starboard & port hull gunwale bulwarks flaring outward like a real galleon!
    for s in (-1, 1):
        els.extend(chain(
            [(s * 4.5, 1.8, -6.2), (s * 5.2, 2.4, -1.0), (s * 5.0, 2.8, 4.6), (s * 4.2, 4.6, 8.8)],
            ws=1.15, h=2.6, tex='wood', up=(0, 1, 0), ext=0.35
        ))
        # Tarnished brass/iron rubbing strake rail along hull side
        els.extend(chain(
            [(s * 4.7, 2.9, -6.0), (s * 5.4, 3.4, -1.0), (s * 5.2, 3.8, 4.6), (s * 4.4, 5.5, 8.7)],
            ws=0.45, h=0.55, tex='trim', up=(0, 1, 0), ext=0.25
        ))
        # Exposed frost-bone ship ribs curving down toward the keel!
        for rz in (-4.0, -1.2, 1.6, 4.4):
            els.append(seg((s * 4.8, 2.0, rz), (s * 2.2, -3.4, rz + 0.4), 0.55, 0.65, 'ice', up=(0, 0, -1), ext=0.18))

    # 2. Tapered Bow Upper-Jaw Prow (the top half of the Cerulean Maw!)
    els.extend(chain(
        [(0.0, 0.6, -4.6), (0.0, 1.8, -8.8), (0.0, 2.8, -12.0)],
        ws=(6.2, 2.4), h=(2.8, 1.3), tex='wood', up=(0, 1, 0), ext=0.30
    ))
    # Sculpted icy brow crest & blazing ghost-ship eyes above the maw!
    for s in (-1, 1):
        els.append(seg((s * 3.6, 2.5, -5.8), (s * 2.1, 3.4, -10.4), 1.0, 1.1, 'ice', up=(0, 1, 0), ext=0.22))
        els.append(box((s * 2.55 - 0.65, 2.2, -9.6), (s * 2.55 + 0.65, 3.3, -8.3), 'glow', light=15))
        # Upper razor glacial fangs hanging down from the prow!
        for fx, fz, fl in ((s * 2.4, -7.8, 2.1), (s * 1.8, -9.8, 2.5), (s * 0.9, -11.4, 2.2)):
            els.append(seg((fx, 1.2, fz), (fx * 0.9, 1.2 - fl, fz - 0.35), 0.55, 0.55, 'ice', up=(0, 0, -1), ext=0.12, light=13))

    # 3. Raised Captain's Quarterdeck & Glowing Stern Cabin Windows (Tullius's cabin!)
    els.append(box((-4.0, 1.6, 5.2), (4.0, 6.2, 9.6), 'wood', shift=(0.4, 0.3)))
    els.append(box((-4.3, 5.9, 5.0), (4.3, 6.6, 9.8), 'trim', shift=(0.2, 0.5)))
    # 3 glowing stern cabin lantern windows (facing +Z back!)
    for wx in (-2.4, 0.0, 2.4):
        els.append(box((wx - 0.85, 2.8, 9.35), (wx + 0.85, 5.1, 9.85), 'glow', light=14,
                       uv={'north': [0, 0, 16, 16], 'south': [0, 0, 16, 16]}))
    # Twin glowing spectral stern lanterns overhanging the back rail
    for s in (-1, 1):
        els.append(seg((s * 3.4, 6.3, 9.4), (s * 3.9, 7.6, 10.6), 0.38, 0.38, 'trim', up=(0, 1, 0)))
        els.append(box((s * 3.9 - 0.55, 6.4, 10.05), (s * 3.9 + 0.55, 7.7, 11.15), 'glow', light=15))

    # Ghostly Captain's Ship Wheel mounted right on the quarterdeck!
    for i in range(8):
        a = math.radians(i * 45.0)
        els.append(seg((0.0, 7.6, 6.2), (math.cos(a) * 1.65, 7.6 + math.sin(a) * 1.65, 6.2), 0.24, 0.24, 'trim', up=(0, 0, -1)))
    els.append(box((-0.45, 7.15, 5.95), (0.45, 8.05, 6.45), 'glow', light=14))

    # 4. Hanging Icicle Keel Stalactites beneath the ship!
    for kz, kl in ((-4.8, 3.2), (-1.5, 4.4), (2.2, 3.8), (5.8, 2.8)):
        els.append(seg((0.0, -2.4, kz), (0.0, -2.4 - kl, kz + 0.6), 1.35, 1.35, 'ice', up=(0, 0, -1), ext=0.18, light=10))
    return els


def build_jaw() -> list[dict]:
    """Articulated Living Ice-Jaw Prow hinged at pivot (0,0,0) -> swings open & CHOMPS shut!"""
    els: list[dict] = []
    # Heavy frosted lower mandible frame extending forward (-Z)
    els.extend(chain(
        [(0.0, 0.0, 0.0), (0.0, -0.7, -3.6), (0.0, -0.2, -7.2)],
        ws=(4.8, 2.0), h=(1.4, 0.9), tex='wood', up=(0, 1, 0), ext=0.25
    ))
    # Sculpted icy lower jaw rim + chin icicle beard
    for s in (-1, 1):
        els.append(seg((s * 2.4, 0.1, -0.4), (s * 1.2, -0.1, -6.8), 0.72, 0.72, 'ice', up=(0, 1, 0), ext=0.18))
        # Upward-pointing razor glacial lower fangs!
        for fx, fz, fl in ((s * 2.0, -2.2, 1.9), (s * 1.5, -4.4, 2.3), (s * 0.7, -6.2, 2.1)):
            els.append(seg((fx, 0.0, fz), (fx * 0.92, fl, fz - 0.25), 0.50, 0.50, 'ice', up=(0, 0, -1), ext=0.12, light=14))
    # Glowing glacial throat ember inside the maw!
    els.append(box((-1.1, -0.4, -3.2), (1.1, 0.8, -1.2), 'glow', light=15))
    # Hanging frozen beard icicle under the chin
    els.append(seg((0.0, -0.6, -5.8), (0.0, -3.2, -5.0), 0.85, 0.85, 'ice', up=(0, 0, -1), ext=0.15, light=11))
    return els


def build_sails() -> list[dict]:
    """Tall frost-encrusted mainmast, angled bowsprit, curved billowing tattered cerulean sails,
    crow's nest beacon lantern, and fluttering ghostly captain's pennant!"""
    els: list[dict] = []

    # 1. Mainmast & Foremast poles
    els.append(seg((0.0, -1.0, 0.6), (0.0, 17.5, 0.6), 1.05, 1.05, 'wood', up=(0, 0, -1)))
    # Slanted frozen bowsprit spear jutting forward over the prow!
    els.append(seg((0.0, 0.8, -4.2), (0.0, 4.6, -13.2), 0.68, 0.68, 'ice', up=(0, 1, 0), light=10))

    # 2. Lower & Upper Yardarms (crossbeams holding the billowing ghost sails)
    els.append(seg((-8.2, 10.6, 0.2), (8.2, 10.6, 0.2), 0.65, 0.65, 'wood', up=(0, 1, 0)))
    els.append(seg((-5.6, 15.2, 0.2), (5.6, 15.2, 0.2), 0.52, 0.52, 'wood', up=(0, 1, 0)))

    # 3. Curved Billowing Main Sail (3 arched vertical strips bulging forward into ghostly wind!)
    for sx, sw in ((-5.0, 4.4), (0.0, 5.4), (5.0, 4.4)):
        bulge = -2.6 if sx == 0.0 else -1.8
        els.extend(chain(
            [(sx, 10.5, 0.0), (sx, 7.2, bulge), (sx, 3.6, bulge * 0.72), (sx, 0.8, -0.3)],
            ws=sw, h=0.38, tex='sail', up=(0, 0, -1), ext=0.22, light=10
        ))

    # 4. Curved Upper Topsail
    for sx, sw in ((-2.6, 3.6), (2.6, 3.6)):
        els.extend(chain(
            [(sx, 15.1, 0.0), (sx, 13.0, -1.5), (sx, 11.0, -0.4)],
            ws=sw, h=0.34, tex='sail', up=(0, 0, -1), ext=0.18, light=11
        ))

    # 5. Frosted Crow's Nest + Luminous Sea-Foam Masthead Beacon + Fluttering Pennant!
    els.append(box((-1.8, 15.6, -1.2), (1.8, 17.0, 2.4), 'trim', shift=(0.2, 0.2)))
    els.append(box((-0.65, 17.1, -0.05), (0.65, 18.4, 1.25), 'glow', light=15))
    # Tattered ghostly pennant streaming backward (+Z) from masthead
    els.extend(chain(
        [(0.0, 17.6, 1.0), (0.0, 17.9, 4.2), (0.0, 17.2, 7.6), (0.0, 17.6, 10.4)],
        ws=0.35, h=(1.4, 0.35), tex='sail', up=(0, 1, 0), ext=0.18, light=12
    ))
    return els


def build_cannons() -> list[dict]:
    """Port & starboard spectral broadside cannons + draped frozen iron anchor chains!"""
    els: list[dict] = []
    for s in (-1, 1):
        # 2 heavy frost-brass broadside cannons per flank
        for cz in (-2.4, 2.2):
            els.append(seg((s * 3.8, 1.2, cz), (s * 7.4, 1.4, cz), 1.15, 1.15, 'trim', up=(0, 1, 0), ext=0.15))
            els.append(box((s * 7.3 - 0.35, 0.85, cz - 0.55), (s * 7.3 + 0.35, 1.95, cz + 0.55), 'glow', light=14))
        # Trailing frozen anchor chain curving down & back from the bow hawsehole
        els.extend(chain(
            [(s * 4.2, 1.8, -5.8), (s * 5.6, -0.8, -3.4), (s * 5.8, -3.4, 0.6), (s * 4.6, -4.6, 5.2)],
            ws=0.52, h=0.52, tex='ice', up=(0, 1, 0), ext=0.20, light=8
        ))
    return els


def build_wake() -> list[dict]:
    """Swirling translucent glacial sea-spray & ice-floe ring hovering softly under the hull."""
    els: list[dict] = []
    R = 8.4
    for i in range(10):
        a0 = math.radians(i * 36.0)
        a1 = math.radians((i + 1) * 36.0)
        p0 = (math.cos(a0) * R * 0.72, math.sin(a0 * 2.0) * 0.35, math.sin(a0) * R * 1.12)
        p1 = (math.cos(a1) * R * 0.72, math.sin(a1 * 2.0) * 0.35, math.sin(a1) * R * 1.12)
        els.append(seg(p0, p1, 1.15 if i % 2 == 0 else 0.75, 0.36, 'ice' if i % 2 == 0 else 'sail',
                       up=(0, 1, 0), ext=0.15, light=12))
    return els


def build_doll(gold_only: bool = False) -> list[dict]:
    """Cute chibi miniature Cerulean Maw keepsake ship doll!"""
    w = 'trim' if gold_only else 'wood'
    s = 'trim' if gold_only else 'sail'
    i = 'trim' if gold_only else 'ice'
    g = 'trim' if gold_only else 'glow'
    return [
        box((-3.0, -3.4, -4.8), (3.0, 0.2, 4.4), w),
        box((-2.4, 0.0, 1.6), (2.4, 2.4, 4.6), w),
        box((-0.45, 0.0, -0.4), (0.45, 6.8, 0.5), w),
        box((-3.6, 1.6, -1.2), (3.6, 5.8, -0.4), s, light=10),
        box((-1.8, -1.6, -5.8), (1.8, 0.2, -4.4), i, light=12),
        box((-0.6, 6.4, -0.6), (0.6, 7.6, 0.6), g, light=15),
    ]


def build_cannonball() -> list[dict]:
    """Spinning spectral frost-fire cannonball for Broadside Volley VFX!"""
    return [
        box((-2.4, -2.4, -2.4), (2.4, 2.4, 2.4), 'glow', light=15),
        box((-3.0, -3.0, -3.0), (3.0, 3.0, 3.0), 'ice', rot=((45.0, 45.0, 0.0), (0.0, 0.0, 0.0)), light=14),
    ]


# ================================================================ EXPORT ALL ASSETS
def generate_all(rp_root: pathlib.Path, mod_assets_root: pathlib.Path) -> dict[str, int]:
    bm = rp_root / 'assets' / 'bm'
    tex_maw = bm / 'textures' / 'item' / 'maw'
    tex_item = bm / 'textures' / 'item'
    mdl_dir = bm / 'models' / 'item'
    itm_dir = bm / 'items'
    head_dir = mod_assets_root / 'assets' / 'bmcompanion' / 'textures' / 'gui' / 'heads'
    for d in (tex_maw, tex_item, mdl_dir, itm_dir, head_dir):
        d.mkdir(parents=True, exist_ok=True)

    n_tex = n_mdl = 0

    def save_model(name: str, tex_map: dict[str, str], elements: list[dict]) -> None:
        nonlocal n_mdl
        m = {'textures': tex_map, 'elements': elements}
        (mdl_dir / f'{name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        it = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}
        (itm_dir / f'{name}.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
        n_mdl += 1

    hull_els = build_hull()
    jaw_els = build_jaw()
    sails_els = build_sails()
    cannons_els = build_cannons()
    wake_els = build_wake()

    for idx, (pkey, pal) in enumerate(PALETTES.items()):
        sb = 2000 + idx * 83
        t_map = {
            'wood': f'bm:item/maw/maw_wood_{pkey}',
            'trim': f'bm:item/maw/maw_trim_{pkey}',
            'sail': f'bm:item/maw/maw_sail_{pkey}',
            'ice':  f'bm:item/maw/maw_ice_{pkey}',
            'glow': f'bm:item/maw/maw_glow_{pkey}',
        }
        (tex_maw / f'maw_wood_{pkey}.png').write_bytes(tex_frosted_wood(*pal['wood'], sb + 1))
        (tex_maw / f'maw_trim_{pkey}.png').write_bytes(tex_sea_metal(*pal['trim'], sb + 2))
        (tex_maw / f'maw_sail_{pkey}.png').write_bytes(tex_ghost_sail(*pal['sail'], sb + 3))
        (tex_maw / f'maw_ice_{pkey}.png').write_bytes(tex_glacial_ice(*pal['ice'], sb + 4))
        (tex_maw / f'maw_glow_{pkey}.png').write_bytes(tex_glow_core(*pal['glow']))
        n_tex += 5

        save_model(f'maw_hull_{pkey}',    t_map, hull_els)
        save_model(f'maw_jaw_{pkey}',     t_map, jaw_els)
        save_model(f'maw_sails_{pkey}',   t_map, sails_els)
        save_model(f'maw_cannons_{pkey}', t_map, cannons_els)
        save_model(f'maw_wake_{pkey}',    t_map, wake_els)

    std_t = {
        'wood': 'bm:item/maw/maw_wood_std', 'trim': 'bm:item/maw/maw_trim_std',
        'sail': 'bm:item/maw/maw_sail_std', 'ice': 'bm:item/maw/maw_ice_std', 'glow': 'bm:item/maw/maw_glow_std',
    }
    save_model('maw_doll', std_t, build_doll(False))
    save_model('maw_gold_doll', std_t, build_doll(True))
    save_model('maw_cannonball', std_t, build_cannonball())

    # 16x16 flat 2D summon item sprite (The Cerulean Helm)
    (tex_item / 'maw_wheel.png').write_bytes(build_maw_wheel_sprite())
    n_tex += 1
    m = {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'bm:item/maw_wheel'}}
    (mdl_dir / 'maw_wheel.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
    it = {'model': {'type': 'minecraft:model', 'model': 'bm:item/maw_wheel'}}
    (itm_dir / 'maw_wheel.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
    n_mdl += 1

    # 32x32 GUI/HUD head portrait (maw.png)
    (head_dir / 'maw.png').write_bytes(build_maw_head_icon_32())
    n_tex += 1

    return {'textures': n_tex, 'models': n_mdl}


if __name__ == '__main__':
    rp = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path('maw_rp')
    ma = pathlib.Path(sys.argv[2]) if len(sys.argv) > 2 else pathlib.Path('maw_mod')
    stats = generate_all(rp, ma)
    print(f'Cerulean Maw 8.3a art generated: {stats}')
