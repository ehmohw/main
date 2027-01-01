"""8.1n: WORLD'S END ("The End" / "Mr. End") — Sculptural Angled Mythological 3D Art Generator.

Rebuilt to match the artistic standard of Fractured Light, Apophiss, and Lightbringer:
  - Uses Minecraft 26.4 multi-axis Euler element rotations ("x", "y", "z") and per-element
    "light_emission" (11..15) so wings, astrolabe halo, curved crescent scythe, tapered robes,
    and astral hourglass flow with sleek diagonal geometry — ZERO boxy crates!
  - Smooth 32x32 pixel-art material shaders (brushed platinum/gold, iridescent diamond shards,
    velvet void obsidian, glowing emerald Vorn glass) with NO dark crate borders on sub-boxes.
  - 3 genuinely distinct 3D silhouettes:
      * Divine (div)    — serene platinum-gold seraphic astrolabe, 6 sweeping feathered diamond wings,
                          curved crescent chrono-scythe, intact golden clockwork ring.
      * Twilight (twi)  — dramatic half-divine / half-dreadful split across body, halo, and wings.
      * Dreadful (drd)  — jagged crimson-obsidian armor, shattered backward-ticking clock ring,
                          swept obsidian-crimson blade wings, jagged blood-crystal scythe.
      * Plus Cosmic Shiny (sh) & 4 Heist Cosmetics (c1..c4).
  - Crisp 32x32 pixel-art GUI/HUD head portrait (worldsend.png) matching Apophiss & Fractured Light,
    plus crisp 16x16 flat 2D Chronometer & Holy Essence sprites, Chibi/Golden Dolls, and Forge Orb.
"""
from __future__ import annotations
import json
import math
import pathlib
import struct
import zlib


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


def mix(a: tuple[int, int, int], b: tuple[int, int, int], t: float, al: int = 255) -> tuple[int, int, int, int]:
    t = max(0.0, min(1.0, t))
    return (int(a[0] + (b[0] - a[0]) * t), int(a[1] + (b[1] - a[1]) * t), int(a[2] + (b[2] - a[2]) * t), al)


# ================================================================ SMOOTH 32x32 MATERIAL SHADERS (NO BOX BORDERS!)
def tex_brushed(top: tuple[int, int, int], mid: tuple[int, int, int], bot: tuple[int, int, int],
                sheen: tuple[int, int, int], al: int = 255) -> bytes:
    """32x32 silky brushed metal / cloth shader in 2px pixel-art cells with soft top lighting & sheen."""
    px = mk_px(32, 32)
    for cy in range(16):
        t = cy / 15.0
        row_c = mix(top, mid, t * 2.0)[:3] if t < 0.5 else mix(mid, bot, (t - 0.5) * 2.0)[:3]
        for cx in range(16):
            # Subtle brushed horizontal/diagonal variation — zero crate border!
            diag = abs((cx - cy * 0.7) - 4.0)
            c = row_c
            if diag < 1.6:
                c = mix(c, sheen, 0.38)[:3]
            elif ((cx * 7 + cy * 13) % 11) == 0:
                c = mix(c, top, 0.14)[:3]
            elif ((cx * 11 + cy * 5) % 13) == 0:
                c = mix(c, bot, 0.14)[:3]
            rgba = (c[0], c[1], c[2], al)
            for dy in (0, 1):
                for dx in (0, 1):
                    put(px, 32, 32, cx * 2 + dx, cy * 2 + dy, rgba)
    return write_png(32, 32, px)


def tex_crystal(c0: tuple[int, int, int], c1: tuple[int, int, int], c2: tuple[int, int, int],
                gleam: tuple[int, int, int], al: int = 238) -> bytes:
    """32x32 iridescent faceted crystal shard texture (inspired by fract_art.py's shard())."""
    px = mk_px(32, 32)
    for cy in range(16):
        for cx in range(16):
            t = max(0.0, min(1.0, (15 - cy) / 15.0 * 0.78 + cx / 15.0 * 0.22))
            base = mix(c0, c1, t * 2.0)[:3] if t < 0.5 else mix(c1, c2, (t - 0.5) * 2.0)[:3]
            streak = (cx - 6) - (cy - 8) * 0.45
            if 0.0 <= streak < 2.1:
                base = mix(base, gleam, 0.62)[:3]
            elif 2.1 <= streak < 3.4:
                base = mix(base, gleam, 0.24)[:3]
            if cx == 0 or cy == 0:
                base = mix(base, gleam, 0.45)[:3]
            rgba = (base[0], base[1], base[2], al)
            for dy in (0, 1):
                for dx in (0, 1):
                    put(px, 32, 32, cx * 2 + dx, cy * 2 + dy, rgba)
    return write_png(32, 32, px)


def tex_visor(bg: tuple[int, int, int], eye_l: tuple[int, int, int], eye_r: tuple[int, int, int],
              trim: tuple[int, int, int], dread: bool = False) -> bytes:
    """32x32 sculptural celestial face visor with glowing angled eyes & brow diamond."""
    px = mk_px(32, 32)
    for y in range(32):
        for x in range(32):
            v = abs(x - 15.5) / 15.5
            c = mix(bg, (max(0, bg[0] - 10), max(0, bg[1] - 10), max(0, bg[2] - 10)), v * 0.5, 255)
            if y < 2 or y >= 30:
                c = mix(trim, bg, 0.35, 255)
            put(px, 32, 32, x, y, c)
    # Brow jewel (centered diamond)
    for dy in range(-2, 3):
        for dx in range(-2, 3):
            if abs(dx) + abs(dy) <= 2:
                put(px, 32, 32, 16 + dx, 6 + dy, mix(trim, (255, 255, 255), 0.45 if abs(dx) + abs(dy) == 0 else 0.1, 255))
    # Glowing sculptural eyes (serene arched almond in Divine, sharp furious slant in Dreadful)
    for side, col in ((-1, eye_l), (1, eye_r)):
        cx = 16 + side * 6
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                sx = dx * side
                slant = int(sx * (0.55 if dread else -0.25))
                if abs(sx) <= 3 and abs(dy - slant) <= (1 if abs(sx) >= 2 else 2):
                    core = abs(sx) <= 1 and abs(dy - slant) <= 1
                    c = mix(col, (255, 255, 255), 0.65 if core else 0.0, 255)
                    put(px, 32, 32, cx + dx, 16 + dy, c)
    # Hairline nose/clock vertical mark
    for y in range(21, 27):
        put(px, 32, 32, 15, y, mix(trim, bg, 0.4, 255))
        put(px, 32, 32, 16, y, mix(trim, bg, 0.4, 255))
    return write_png(32, 32, px)


def tex_clock_core(ring: tuple[int, int, int], core: tuple[int, int, int], bg: tuple[int, int, int]) -> bytes:
    """32x32 circular glowing astrolabe chest dial."""
    px = mk_px(32, 32)
    for y in range(32):
        for x in range(32):
            r = math.hypot(x - 15.5, y - 15.5)
            if r > 15.2:
                continue
            if r > 12.2:
                c = mix(ring, (255, 255, 240), 0.25 if (x + y) % 5 == 0 else 0.0, 255)
            elif r > 4.8:
                c = mix(bg, core, 0.22 * (1.0 - (r - 4.8) / 7.4), 255)
                # 12 dial ticks
                ang = math.atan2(y - 15.5, x - 15.5)
                tick = abs(((ang / (math.pi / 6.0)) + 12.5) % 1.0 - 0.5)
                if tick < 0.11 and r > 8.2:
                    c = (ring[0], ring[1], ring[2], 255)
            else:
                c = mix((255, 255, 255), core, r / 4.8, 255)
            put(px, 32, 32, x, y, c)
    return write_png(32, 32, px)


# ================================================================ 2D SPRITES & 32x32 PORTRAIT
def build_head_icon_32() -> bytes:
    """Crisp 32x32 pixel-art portrait of World's End (matching apo.png & fract.png HUD quality!)."""
    W = H = 32
    px = mk_px(W, H)
    O   = (16, 12, 24, 255)       # crisp dark silhouette outline
    GLD = (242, 206, 98, 255)     # antique gold
    GLH = (255, 240, 170, 255)    # bright gold gleam
    GLD_D = (176, 134, 48, 255)   # shaded gold
    PLT = (228, 234, 248, 255)    # brushed platinum
    PLH = (248, 252, 255, 255)    # white platinum highlight
    PLD = (164, 174, 200, 255)    # shaded platinum
    VSR = (16, 18, 36, 255)       # cosmic void visor
    VSR2 = (28, 32, 58, 255)      # subtle visor mid
    EYE = (118, 244, 255, 255)    # luminous diamond eye
    EYW = (242, 254, 255, 255)    # white-hot eye center
    VRN = (78, 242, 168, 255)     # emerald Vorn brow gem
    DRM = (224, 52, 92, 255)      # subtle dread-crimson accent

    # 1. Radiant golden astronomical halo arc behind the hood
    for y in range(2, 24):
        for x in range(2, 30):
            r = math.hypot(x - 15.5, y - 14.5)
            if 11.4 <= r <= 13.6:
                ang = math.atan2(y - 14.5, x - 15.5)
                is_tick = abs(((ang / (math.pi / 4.0)) + 8.5) % 1.0 - 0.5) < 0.14
                c = GLH if is_tick or r < 12.2 else GLD
                put(px, W, H, x, y, c)
            elif 10.6 <= r < 11.4 or 13.6 < r <= 14.4:
                put(px, W, H, x, y, O)

    # 2. Swept-back golden-platinum crescent crown horns
    for side in (-1, 1):
        for step in range(6):
            hx = int(round(15.5 + side * (5.0 + step * 0.9)))
            hy = 7 - step
            put(px, W, H, hx, hy, GLH if step >= 3 else GLD)
            put(px, W, H, hx - side, hy, GLD_D)
            put(px, W, H, hx, hy - 1, O)
            put(px, W, H, hx + side, hy, O)

    # 3. Pointed miter hood silhouette (tapered crown -> sculpted cheeks -> chin)
    for y in range(4, 28):
        if y < 9:
            hw = 2.0 + (y - 4) * 1.45
        elif y < 21:
            hw = 9.0 - (y - 9) * 0.08
        else:
            hw = max(3.5, 8.0 - (y - 21) * 0.72)
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0 - 1, x1 + 2):
            if x == x0 - 1 or x == x1 + 1 or y == 4 or y == 27:
                put(px, W, H, x, y, O)
            else:
                edge = min(x - x0, x1 - x)
                if edge <= 1 or y <= 6:
                    c = GLH if y < 10 else (GLD if edge == 1 else GLD_D)
                else:
                    c = PLH if x < 14 and y < 14 else (PLT if x < 18 else PLD)
                put(px, W, H, x, y, c)

    # 4. Sleek dark recessed celestial visor
    for y in range(11, 24):
        hw = 5.6 if y < 19 else max(2.2, 5.6 - (y - 19) * 0.75)
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0, x1 + 1):
            put(px, W, H, x, y, VSR2 if (y == 12 or abs(x - 15.5) < 1.2) else VSR)
        put(px, W, H, x0 - 1, y, GLD)
        put(px, W, H, x1 + 1, y, GLD)

    # 5. Twin luminous diamond eyes (left cyan-diamond, right subtle gold-diamond glint)
    for cx, ec in ((12, EYE), (19, EYE)):
        for dy in (-1, 0, 1):
            for dx in (-2, -1, 0, 1, 2):
                if abs(dx) + abs(dy) <= 2:
                    put(px, W, H, cx + dx, 16 + dy, EYW if (dx == 0 and dy == 0) else ec)

    # 6. Emerald Vorn brow diamond + floating zenith star
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            if abs(dx) + abs(dy) <= 1:
                put(px, W, H, 15 + dx, 9 + dy, EYW if (dx == 0 and dy == 0) else VRN)
                put(px, W, H, 16 + dx, 9 + dy, EYW if (dx == 0 and dy == 0) else VRN)
    put(px, W, H, 15, 2, EYE)
    put(px, W, H, 16, 2, EYW)
    put(px, W, H, 15, 1, O)
    put(px, W, H, 16, 1, O)

    # 7. Subtle crimson-obsidian collar gem at the base (hint of Dread balance!)
    for x in range(11, 21):
        put(px, W, H, x, 28, GLD_D if x in (11, 20) else PLT)
        put(px, W, H, x, 29, O)
    put(px, W, H, 15, 27, DRM)
    put(px, W, H, 16, 27, DRM)
    put(px, W, H, 15, 28, GLH)
    put(px, W, H, 16, 28, GLH)
    return write_png(W, H, px)


def build_chronometer_sprite() -> bytes:
    """Crisp 16x16 flat 2D Chronometer of World's End item sprite."""
    px = mk_px(16, 16)
    O   = (24, 18, 34, 255)
    GLD = (242, 202, 84, 255)
    GLH = (255, 238, 156, 255)
    GLS = (174, 128, 38, 255)
    PLT = (224, 232, 248, 255)
    DIA = (118, 244, 255, 255)
    DRM = (218, 42, 86, 255)
    VRN = (78, 242, 164, 255)
    FAC = (24, 22, 42, 255)
    WHT = (255, 252, 244, 255)
    rows = [
        "......OOOO......",
        ".....OggggO.....",
        "....OgGGGGgO....",
        "....OOgPPgOO....",
        "...OggPPPPggO...",
        "..OgPFFFFFFPgO..",
        ".OgPFdFFWFFrPgO.",
        ".OgPFddFWWFrPgO.",
        ".OgPFdFFWFrrPgO.",
        ".OgPFFvFFFvFPgO.",
        "..OgPFFFFFFPgO..",
        "...OggPPPPggO...",
        "....OggGGggO....",
        ".....OOggOO.....",
        "......OvvO......",
        ".......OO.......",
    ]
    lut = {'.': (0, 0, 0, 0), 'O': O, 'g': GLD, 'G': GLH, 's': GLS, 'P': PLT, 'F': FAC, 'd': DIA, 'r': DRM, 'v': VRN, 'W': WHT}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                put(px, 16, 16, x, y, lut[ch])
    return write_png(16, 16, px)


def build_holy_essence_sprite() -> bytes:
    """Crisp 16x16 flat 2D Holy Essence radiant orb sprite."""
    px = mk_px(16, 16)
    O   = (124, 86, 24, 255)
    GLD = (250, 208, 72, 255)
    GLH = (255, 238, 148, 255)
    WHT = (255, 254, 244, 255)
    SKY = (196, 242, 255, 255)
    rows = [
        ".......G........",
        "......GhG.......",
        ".......G........",
        ".....OOGOO......",
        "....OghhhgO.....",
        "...OghWWWhgO....",
        "..OghWSSSWggO...",
        ".GhghWSWWSghgG..",
        "..OghWSSSWggO...",
        "...OghWWWhgO....",
        "....OghhhgO.....",
        ".....OOGOO......",
        ".......G........",
        "......GhG.......",
        ".......G........",
        "................",
    ]
    lut = {'.': (0, 0, 0, 0), 'O': O, 'g': GLD, 'G': GLH, 'h': GLH, 'W': WHT, 'S': SKY}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                put(px, 16, 16, x, y, lut[ch])
    return write_png(16, 16, px)


# ================================================================ MC 26.4 ANGLED ELEMENT BUILDER
def el(fr: tuple[float, float, float], to: tuple[float, float, float], tex: str,
       rot: tuple[tuple[float, float, float], float, float, float] | None = None,
       light: int = 0, uv: list[float] | None = None, faces_only: tuple[str, ...] | None = None) -> dict:
    """Create a clean MC 26.4 element with optional 3-axis Euler rotation and light_emission."""
    u = uv if uv is not None else [0, 0, 16, 16]
    flist = faces_only or ('north', 'south', 'east', 'west', 'up', 'down')
    d: dict = {
        'from': [round(v, 3) for v in fr],
        'to': [round(v, 3) for v in to],
        'faces': {f: {'uv': u, 'texture': f'#{tex}'} for f in flist},
    }
    if rot is not None:
        orig, rx, ry, rz = rot
        d['rotation'] = {'origin': [round(v, 3) for v in orig], 'x': round(rx, 2), 'y': round(ry, 2), 'z': round(rz, 2)}
    if light > 0:
        d['light_emission'] = light
    return d


def tapered_blade(cx: float, cy: float, cz: float, length: float, width: float, depth: float,
                  rx: float, ry: float, rz: float, tex: str, light: int = 0) -> list[dict]:
    """3-segment tapered crystal/feather shard centered at origin (cx, cy, cz) extending along +Y, then rotated!"""
    segs = ((0.00, 0.30, 0.65), (0.28, 0.72, 1.00), (0.70, 1.00, 0.48))
    out = []
    for i, (t0, t1, k) in enumerate(segs):
        hw = width * k * 0.5
        hd = max(0.18, (depth - i * 0.06) * 0.5)
        y0 = cy + length * t0
        y1 = cy + length * t1
        uv = [round(8 - 8 * k, 2), round(16 - 16 * t1, 2), round(8 + 8 * k, 2), round(16 - 16 * t0, 2)]
        out.append(el((cx - hw, y0, cz - hd), (cx + hw, y1, cz + hd), tex,
                      rot=((cx, cy, cz), rx, ry, rz), light=light, uv=uv))
    return out


# ================================================================ PALETTES
PALETTES = {
    'div': dict(
        plat=((248, 250, 255), (218, 226, 244), (168, 180, 208), (255, 255, 255)),
        gold=((255, 236, 154), (234, 192, 76), (174, 128, 36), (255, 248, 208)),
        diam=((220, 252, 255), (104, 232, 255), (56, 152, 236), (255, 255, 255)),
        dread=((42, 46, 78), (24, 28, 52), (14, 16, 34), (92, 108, 164)),
        crim=((255, 228, 158), (236, 178, 72), (178, 114, 34), (255, 250, 220)),
        vorn=((182, 255, 220), (68, 232, 162), (28, 152, 118), (244, 255, 248)),
        robe=((244, 242, 252), (206, 212, 234), (148, 158, 194), (255, 255, 255)),
        visor_bg=(16, 20, 42), eye_l=(120, 246, 255), eye_r=(120, 246, 255), trim=(242, 204, 92), dread_face=False,
        variant='div',
    ),
    'twi': dict(
        plat=((242, 244, 254), (204, 212, 236), (144, 154, 188), (255, 255, 255)),
        gold=((246, 218, 124), (208, 164, 62), (142, 102, 32), (255, 242, 186)),
        diam=((214, 248, 255), (104, 224, 252), (58, 134, 226), (255, 255, 255)),
        dread=((44, 28, 58), (24, 14, 34), (12, 6, 18), (112, 64, 148)),
        crim=((255, 138, 172), (222, 46, 94), (138, 18, 48), (255, 208, 224)),
        vorn=((162, 252, 216), (56, 222, 154), (24, 136, 104), (234, 255, 244)),
        robe=((152, 142, 186), (92, 80, 128), (44, 34, 68), (210, 204, 238)),
        visor_bg=(14, 12, 26), eye_l=(118, 244, 255), eye_r=(242, 58, 102), trim=(226, 186, 84), dread_face=False,
        variant='twi',
    ),
    'drd': dict(
        plat=((54, 34, 64), (30, 18, 38), (16, 8, 22), (124, 72, 146)),
        gold=((214, 166, 78), (164, 114, 42), (96, 62, 20), (246, 208, 124)),
        diam=((255, 136, 164), (228, 42, 84), (136, 14, 42), (255, 214, 228)),
        dread=((28, 14, 32), (16, 8, 20), (8, 4, 12), (82, 34, 68)),
        crim=((255, 118, 142), (236, 36, 74), (144, 12, 34), (255, 208, 216)),
        vorn=((144, 252, 184), (48, 214, 116), (18, 122, 68), (222, 255, 232)),
        robe=((38, 18, 44), (22, 10, 28), (10, 4, 14), (104, 42, 78)),
        visor_bg=(10, 4, 14), eye_l=(252, 48, 86), eye_r=(252, 48, 86), trim=(216, 146, 68), dread_face=True,
        variant='drd',
    ),
    'sh': dict(
        plat=((248, 244, 255), (206, 194, 250), (138, 122, 216), (255, 255, 255)),
        gold=((255, 246, 192), (246, 214, 118), (188, 148, 62), (255, 255, 238)),
        diam=((236, 252, 255), (148, 236, 255), (124, 152, 255), (255, 255, 255)),
        dread=((38, 26, 74), (20, 14, 46), (10, 8, 28), (118, 92, 214)),
        crim=((255, 196, 244), (218, 122, 252), (136, 64, 214), (255, 242, 255)),
        vorn=((212, 255, 248), (108, 248, 232), (54, 184, 208), (255, 255, 255)),
        robe=((228, 224, 252), (168, 158, 232), (96, 86, 178), (255, 252, 255)),
        visor_bg=(14, 10, 34), eye_l=(168, 248, 255), eye_r=(242, 178, 255), trim=(255, 236, 164), dread_face=False,
        variant='div',
    ),
    'c1': dict(  # Gilded Eternity
        plat=((255, 244, 188), (238, 198, 78), (176, 132, 34), (255, 252, 224)),
        gold=((255, 248, 206), (248, 210, 92), (192, 142, 38), (255, 255, 238)),
        diam=((255, 252, 216), (255, 222, 118), (222, 162, 48), (255, 255, 244)),
        dread=((78, 52, 20), (46, 28, 10), (26, 16, 6), (168, 118, 48)),
        crim=((255, 232, 162), (244, 176, 62), (186, 108, 24), (255, 252, 220)),
        vorn=((210, 255, 206), (112, 236, 144), (48, 168, 92), (248, 255, 242)),
        robe=((252, 238, 186), (224, 184, 84), (156, 114, 38), (255, 252, 224)),
        visor_bg=(28, 18, 10), eye_l=(255, 238, 128), eye_r=(255, 238, 128), trim=(255, 244, 178), dread_face=False,
        variant='div',
    ),
    'c2': dict(  # Platinum Sovereign
        plat=((252, 254, 255), (220, 234, 252), (158, 182, 218), (255, 255, 255)),
        gold=((236, 246, 255), (178, 212, 246), (118, 152, 198), (255, 255, 255)),
        diam=((234, 254, 255), (112, 234, 255), (56, 164, 242), (255, 255, 255)),
        dread=((30, 44, 72), (18, 26, 46), (10, 14, 28), (88, 126, 186)),
        crim=((214, 246, 255), (118, 214, 252), (62, 148, 226), (255, 255, 255)),
        vorn=((194, 255, 244), (82, 240, 216), (34, 168, 162), (248, 255, 255)),
        robe=((238, 246, 255), (188, 212, 242), (124, 152, 196), (255, 255, 255)),
        visor_bg=(14, 22, 42), eye_l=(144, 248, 255), eye_r=(144, 248, 255), trim=(226, 240, 255), dread_face=False,
        variant='div',
    ),
    'c3': dict(  # Eclipse Obsidian
        plat=((44, 26, 52), (24, 14, 30), (12, 6, 16), (104, 58, 122)),
        gold=((255, 162, 92), (222, 92, 52), (144, 42, 24), (255, 214, 168)),
        diam=((255, 152, 124), (238, 56, 68), (154, 18, 36), (255, 224, 214)),
        dread=((24, 12, 28), (14, 6, 16), (8, 3, 10), (76, 32, 62)),
        crim=((255, 148, 112), (242, 62, 52), (162, 24, 24), (255, 224, 206)),
        vorn=((162, 252, 178), (64, 214, 112), (24, 128, 64), (232, 255, 236)),
        robe=((34, 16, 40), (18, 8, 24), (10, 4, 12), (96, 44, 72)),
        visor_bg=(10, 4, 12), eye_l=(255, 92, 64), eye_r=(255, 92, 64), trim=(242, 124, 68), dread_face=True,
        variant='drd',
    ),
    'c4': dict(  # Chronos Copper
        plat=((242, 184, 134), (204, 126, 76), (144, 76, 42), (255, 224, 194)),
        gold=((178, 248, 224), (82, 214, 178), (38, 144, 118), (234, 255, 248)),
        diam=((186, 255, 234), (72, 232, 192), (32, 152, 132), (244, 255, 252)),
        dread=((58, 34, 24), (34, 18, 12), (18, 10, 6), (124, 78, 52)),
        crim=((255, 202, 144), (226, 132, 68), (154, 76, 32), (255, 236, 208)),
        vorn=((188, 255, 216), (76, 238, 158), (34, 156, 98), (244, 255, 248)),
        robe=((206, 142, 98), (154, 92, 58), (94, 52, 32), (246, 204, 168)),
        visor_bg=(18, 26, 28), eye_l=(92, 252, 206), eye_r=(92, 252, 206), trim=(112, 234, 196), dread_face=False,
        variant='twi',
    ),
}


# ================================================================ SCULPTED 7-PART RIG BUILDERS
# Local coordinates per part: pivot at (8, 8, 8), front is -Z (or +Z facing), clean proportions!

def build_body(variant: str) -> list[dict]:
    """Slender hourglass mythological cuirass + glowing astrolabe chest core + flowing angled cloak tails."""
    els: list[dict] = []
    tL = 'plat' if variant != 'drd' else 'dread'
    tR = 'plat' if variant == 'div' else 'dread'
    trim = 'gold' if variant != 'drd' else 'crim'
    gem = 'diam' if variant == 'div' else ('crim' if variant == 'drd' else 'vorn')

    # Upper sculpted cuirass (slender chest tapering cleanly down to waist)
    els.append(el((5.1, 7.6, 6.2), (8.0, 12.2, 9.8), tL))
    els.append(el((8.0, 7.6, 6.2), (10.9, 12.2, 9.8), tR))
    # Tapered waist corset
    els.append(el((5.9, 4.4, 6.6), (8.0, 7.8, 9.4), 'robe' if variant == 'div' else tL))
    els.append(el((8.0, 4.4, 6.6), (10.1, 7.8, 9.4), 'robe' if variant == 'div' else tR))
    # Angled diagonal chest filigree chevrons (sculpted armor ribs!)
    els.append(el((5.0, 9.6, 5.85), (8.1, 10.6, 6.45), trim, rot=((8.0, 9.8, 6.1), 0, 0, -24), light=6))
    els.append(el((7.9, 9.6, 5.85), (11.0, 10.6, 6.45), trim, rot=((8.0, 9.8, 6.1), 0, 0, 24), light=6))
    els.append(el((5.5, 7.7, 5.95), (8.1, 8.5, 6.45), trim, rot=((8.0, 7.9, 6.1), 0, 0, -20)))
    els.append(el((7.9, 7.7, 5.95), (10.5, 8.5, 6.45), trim, rot=((8.0, 7.9, 6.1), 0, 0, 20)))
    # Glowing circular astrolabe dial embedded in chest!
    els.append(el((6.4, 8.2, 5.75), (9.6, 11.4, 6.25), 'clock', light=14, faces_only=('north', 'south', 'east', 'west', 'up', 'down')))
    # 4 diamond bezel prongs angled at 45 deg around the chest dial
    els.append(el((6.9, 8.7, 5.65), (9.1, 10.9, 6.05), trim, rot=((8.0, 9.8, 5.85), 0, 0, 45), light=8))
    # Swept sculpted pauldrons flaring outward cleanly at +/-26 deg
    els.append(el((2.8, 10.6, 6.0), (5.6, 12.6, 10.0), tL, rot=((5.2, 11.8, 8.0), 0, 0, -26)))
    els.append(el((2.6, 12.2, 6.3), (5.4, 13.0, 9.7), trim, rot=((5.2, 11.8, 8.0), 0, 0, -26), light=8))
    els.append(el((10.4, 10.6, 6.0), (13.2, 12.6, 10.0), tR, rot=((10.8, 11.8, 8.0), 0, 0, 26)))
    els.append(el((10.6, 12.2, 6.3), (13.4, 13.0, 9.7), 'crim' if variant != 'div' else trim, rot=((10.8, 11.8, 8.0), 0, 0, 26), light=8))

    # Slender glowing Vorn belt clasp + hanging pendulum gem
    els.append(el((5.6, 4.2, 6.3), (10.4, 5.1, 9.7), trim, light=6))
    els.append(el((7.3, 3.6, 5.95), (8.7, 5.0, 6.55), gem, rot=((8.0, 4.3, 6.2), 0, 0, 45), light=15))

    # 3 flowing tapered cloak ribbons sweeping smoothly down & slightly backward to razor points!
    # Center main robe train
    els.extend(tapered_blade(8.0, 4.4, 8.1, -9.2, 3.6, 0.7, rx=14, ry=0, rz=0, tex='robe', light=2))
    els.extend(tapered_blade(8.0, 4.3, 7.6, -7.8, 1.0, 0.45, rx=12, ry=0, rz=0, tex=trim, light=10))
    # Left & Right splayed side coattails
    els.extend(tapered_blade(6.2, 4.6, 8.2, -8.4, 2.5, 0.65, rx=16, ry=0, rz=-16, tex=tL, light=2))
    els.extend(tapered_blade(9.8, 4.6, 8.2, -8.4, 2.5, 0.65, rx=16, ry=0, rz=16, tex=tR, light=2))

    # Dreadful/Twilight extra jagged floating obsidian splinters around waist
    if variant in ('drd', 'twi'):
        els.extend(tapered_blade(11.4, 5.8, 8.5, -5.2, 1.2, 0.45, rx=18, ry=0, rz=30, tex='crim', light=13))
        if variant == 'drd':
            els.extend(tapered_blade(4.6, 5.8, 8.5, -5.2, 1.2, 0.45, rx=18, ry=0, rz=-30, tex='crim', light=13))
    return els


def build_head(variant: str) -> list[dict]:
    """Sculpted pointed mythological hood/helm + sleek dark visor + swept crescent horns + floating zenith gem."""
    els: list[dict] = []
    hood_l = 'plat' if variant != 'drd' else 'dread'
    hood_r = 'plat' if variant == 'div' else 'dread'
    trim = 'gold' if variant != 'drd' else 'crim'
    gem = 'vorn' if variant == 'div' else ('crim' if variant == 'drd' else 'diam')

    # Core sleek celestial head & glowing front visor
    els.append(el((5.6, 5.4, 5.6), (10.4, 10.6, 10.4), 'dread'))
    els.append(el((5.7, 5.6, 5.45), (10.3, 10.4, 5.75), 'visor', light=15, faces_only=('north', 'south', 'east', 'west', 'up', 'down')))

    # Sculpted angled hood cheek-plates framing the visor cleanly (no boxy cube!)
    els.append(el((4.8, 5.2, 5.2), (6.0, 10.8, 10.6), hood_l, rot=((5.4, 8.0, 7.9), 0, 10, -8)))
    els.append(el((10.0, 5.2, 5.2), (11.2, 10.8, 10.6), hood_r, rot=((10.6, 8.0, 7.9), 0, -10, 8)))
    # Angled pointed miter hood crest sloping gracefully upward & backward!
    els.append(el((5.4, 10.0, 5.4), (8.0, 12.2, 10.8), hood_l, rot=((8.0, 10.4, 8.0), -18, 0, -14)))
    els.append(el((8.0, 10.0, 5.4), (10.6, 12.2, 10.8), hood_r, rot=((8.0, 10.4, 8.0), -18, 0, 14)))
    els.append(el((6.4, 11.4, 6.2), (9.6, 13.4, 10.6), trim, rot=((8.0, 11.8, 8.4), -24, 0, 0), light=6))
    # Back cowl drape sloping down cleanly behind neck
    els.append(el((5.6, 4.8, 9.8), (10.4, 10.8, 11.2), 'robe', rot=((8.0, 8.0, 10.4), 16, 0, 0)))

    # Swept-back mythological crescent horns (2 angled segments per side -> graceful curve!)
    for s, tx in ((-1, trim), (1, 'crim' if variant != 'div' else trim)):
        # Lower horn segment sweeping out & up
        els.append(el((8.0 + s * 2.6 - 0.55, 9.8, 6.6), (8.0 + s * 2.6 + 0.55, 13.2, 7.8), tx,
                      rot=((8.0 + s * 2.6, 9.8, 7.2), -22, 0, s * 34), light=8))
        # Upper horn tip curving steeper & sharper
        els.append(el((8.0 + s * 4.2 - 0.4, 12.2, 7.6), (8.0 + s * 4.2 + 0.4, 15.6, 8.5), 'diam' if variant == 'div' else tx,
                      rot=((8.0 + s * 4.2, 12.2, 8.0), -30, 0, s * 18), light=13))

    # Floating glowing zenith diamond crystal hovering cleanly above the hood peak!
    els.append(el((7.1, 14.4, 6.9), (8.9, 16.2, 8.7), gem, rot=((8.0, 15.3, 7.8), 45, 0, 45), light=15))
    return els


def build_halo(variant: str) -> list[dict]:
    """True circular 12-segment astronomical clockwork astrolabe wheel (shattered in Dreadful!)."""
    els: list[dict] = []
    # 12 slender tangent ring arcs forming a real smooth circle of radius 8.2!
    R_OUT = 8.2
    R_IN = 5.4
    for i in range(12):
        deg = i * 30.0
        rad = math.radians(deg)
        # In Dreadful, 3 arcs are fractured & displaced outward like Fractured Light!
        shatter = (variant == 'drd' and i in (2, 7, 10))
        r = R_OUT + (1.6 if shatter else 0.0)
        cx = 8.0 + math.cos(rad) * r
        cy = 8.0 + math.sin(rad) * r
        if variant == 'twi':
            t_arc = 'gold' if cx <= 8.0 else 'crim'
        elif variant == 'drd':
            t_arc = 'crim' if i % 2 == 0 else 'dread'
        else:
            t_arc = 'gold'
        # Outer astrolabe ring arc tangent to circle
        els.append(el((cx - 0.55, cy - 2.35, 7.55), (cx + 0.55, cy + 2.35, 8.45), t_arc,
                      rot=((cx, cy, 8.0), 0, 0, deg + (14 if shatter else 0)), light=10 if t_arc != 'dread' else 2))
        # Cardinal & hour glowing runes/ticks pointing inward
        if i % 3 == 0:
            # 4 major Vorn / Diamond celestial cardinal diamonds outside the ring!
            ox = 8.0 + math.cos(rad) * (R_OUT + 2.1)
            oy = 8.0 + math.sin(rad) * (R_OUT + 2.1)
            ctex = 'vorn' if (i % 6 == 0) else ('diam' if variant != 'drd' else 'crim')
            els.append(el((ox - 0.8, oy - 0.8, 7.55), (ox + 0.8, oy + 0.8, 8.45), ctex,
                          rot=((ox, oy, 8.0), 0, 0, deg + 45), light=15))
        else:
            # Delicate inner clock tick mark
            ix = 8.0 + math.cos(rad) * (R_OUT - 1.3)
            iy = 8.0 + math.sin(rad) * (R_OUT - 1.3)
            els.append(el((ix - 0.25, iy - 0.85, 7.7), (ix + 0.25, iy + 0.85, 8.3), 'diam' if variant == 'div' else t_arc,
                          rot=((ix, iy, 8.0), 0, 0, deg + 90), light=12))

    # Inner slender filigree ring (6 hex-segments)
    for i in range(6):
        deg = i * 60.0 + 30.0
        rad = math.radians(deg)
        cx = 8.0 + math.cos(rad) * R_IN
        cy = 8.0 + math.sin(rad) * R_IN
        t_in = 'plat' if variant == 'div' else ('crim' if variant == 'drd' else ('plat' if cx <= 8.0 else 'dread'))
        els.append(el((cx - 0.35, cy - 2.9, 7.72), (cx + 0.35, cy + 2.9, 8.28), t_in,
                      rot=((cx, cy, 8.0), 0, 0, deg), light=8 if t_in != 'dread' else 2))

    # Ornate angled clock hands (minute & hour) pivoting cleanly from center (8, 8, 8)
    hand_tex = 'diam' if variant == 'div' else 'crim'
    els.extend(tapered_blade(8.0, 8.0, 7.7, 7.4, 0.9, 0.45, rx=0, ry=0, rz=-32, tex='gold', light=14))
    els.extend(tapered_blade(8.0, 8.0, 8.2, 5.2, 1.1, 0.45, rx=0, ry=0, rz=68, tex=hand_tex, light=15))
    return els


def build_wing(side: int, variant: str) -> list[dict]:
    """Sweeping Fractured-Light-inspired winged pinions: 6 slender angled tapered feathers/blades fanning outward!
    side = -1 for right wing (extends -X), +1 for left wing (extends +X). Pivot at (8, 8, 8).
    """
    els: list[dict] = []
    # In Twilight, right wing (-1) is Divine Platinum-Diamond, left wing (+1) is Dreadful Obsidian-Crimson!
    is_dread = (variant == 'drd') or (variant == 'twi' and side > 0)

    # 6 long, slender, sweeping feathers fanning cleanly outward & back (ZERO body clipping!)
    specs = (
        (24, 15.5, 2.35, 0.50),
        (42, 16.5, 2.55, 0.52),
        (60, 14.8, 2.40, 0.50),
        (79, 12.6, 2.15, 0.48),
        (99, 10.2, 1.90, 0.46),
        (120, 8.0, 1.65, 0.44),
    )
    for i, (deg, length, width, depth) in enumerate(specs):
        # Angle from vertical +Y outward toward `side` (+X or -X)
        rz = -side * deg
        ry = -side * (16.0 + i * 3.0)
        z_off = 8.0 + i * 0.25
        # Choose sleek feather material
        if is_dread:
            tex = 'crim' if i in (0, 2, 4) else 'dread'
            core_tex = 'crim'
            lt = 13 if tex == 'crim' else 3
        else:
            tex = 'diam' if i in (0, 2, 5) else 'plat'
            core_tex = 'vorn' if i == 1 else 'gold'
            lt = 14 if tex == 'diam' else 6

        # Detached crystalline splinter tip on feather #1 & #3 for ethereal Fractured-Light beauty!
        if i in (1, 3):
            els.extend(tapered_blade(8.0, 8.0, z_off, length * 0.68, width, depth, rx=0, ry=ry, rz=rz, tex=tex, light=lt))
            # Floating outer tip slightly detached along same ray!
            rad = math.radians(deg)
            fx = 8.0 + side * math.sin(rad) * (length * 0.78)
            fy = 8.0 + math.cos(rad) * (length * 0.78)
            els.extend(tapered_blade(fx, fy, z_off, length * 0.36, width * 0.78, depth * 0.85,
                                     rx=0, ry=ry, rz=rz, tex='diam' if not is_dread else 'crim', light=15))
        else:
            els.extend(tapered_blade(8.0, 8.0, z_off, length, width, depth, rx=0, ry=ry, rz=rz, tex=tex, light=lt))

        # Slender glowing energy spine running along each pinion
        els.extend(tapered_blade(8.0, 8.0, z_off - 0.28, length * 0.78, 0.42, 0.32,
                                 rx=0, ry=ry, rz=rz, tex=core_tex, light=15))

    # Sculpted golden/obsidian wing joint clasp at shoulder root
    els.append(el((6.8, 6.8, 7.2), (9.2, 9.2, 8.8), 'gold' if not is_dread else 'crim',
                  rot=((8.0, 8.0, 8.0), 0, 0, 45), light=10))
    return els


def build_arm_scythe(variant: str) -> list[dict]:
    """8.2d: Right floating gauntlet + sleek diagonal Pendulum Chrono-Scythe with curved 4-segment crescent blade.
    In FIXED display space for armr, +X points OUTWARD away from World's End's right side (away from his face/body).
    Shaft & curved crescent blade sweep cleanly OUTWARD (+X) and forward (-Z) so it frames him dramatically
    without EVER blocking his face or clipping into his torso in idle or combat!
    """
    els: list[dict] = []
    t_arm = 'plat' if variant != 'drd' else 'dread'
    trim = 'gold' if variant != 'drd' else 'crim'
    blade_t = 'diam' if variant != 'drd' else 'crim'

    # Slender floating armored gauntlet (pivoted at 8, 8, 8), angled gently outward (+X)
    els.append(el((7.0, 5.2, 6.8), (9.4, 9.6, 9.2), t_arm, rot=((8.2, 7.4, 8.0), 10, 0, 12)))
    els.append(el((6.8, 4.8, 6.6), (9.6, 5.8, 9.4), trim, rot=((8.2, 7.4, 8.0), 10, 0, 12), light=8))

    # Sleek slender scythe shaft held clearly OUT to the right (+X) and angled slightly outward (+10 deg Z)
    # Runs from lower pommel (y=-5.5) up to scythe crown (y=18.2), offset cleanly outside the shoulder at x=9.8
    els.append(el((9.3, -5.5, 6.8), (10.3, 18.0, 7.8), 'dread' if variant != 'div' else trim,
                  rot=((9.8, 6.5, 7.3), 8, 0, 10), light=4))
    # Glowing pendulum finial at the bottom heel (follows outward shaft tilt)
    els.append(el((8.0, -7.2, 6.6), (9.6, -5.6, 8.2), 'vorn' if variant != 'drd' else 'crim',
                  rot=((8.8, -6.4, 7.4), 0, 0, 45), light=15))

    # Ornate scythe collar jewel at top crown of shaft (sits cleanly outside right shoulder at x~11.6)
    els.append(el((10.6, 16.4, 7.6), (12.6, 18.4, 9.6), trim, rot=((11.6, 17.4, 8.6), 0, 0, 45), light=12))

    # Sweeping 4-segment CURVED crescent scythe blade arching OUTWARD (+X) and forward (-Z) — NEVER across his face!
    blade_segs = (
        # (cx, cy, cz, len, w, rx, ry, rz)
        (12.2, 17.8, 7.4, 5.4, 2.4, -72, -18, 16),
        (13.5, 18.0, 3.0, 5.6, 2.1, -98, -22, 12),
        (14.7, 16.4, -1.4, 5.2, 1.6, -126, -24, 8),
        (15.5, 13.4, -4.6, 4.2, 1.0, -152, -24, 4),
    )
    for cx, cy, cz, ln, wd, rx, ry, rz in blade_segs:
        els.extend(tapered_blade(cx, cy, cz, ln, wd, 0.55, rx=rx, ry=ry, rz=rz, tex=blade_t, light=15))
        # Metallic spine rib along upper edge of the crescent
        els.extend(tapered_blade(cx, cy + 0.35, cz + 0.15, ln * 0.92, wd * 0.35, 0.65, rx=rx, ry=ry, rz=rz, tex=trim, light=8))
    return els


def build_arm_hourglass(variant: str) -> list[dict]:
    """Left floating gauntlet + tilted levitating Astral Hourglass with orbiting time-ring!"""
    els: list[dict] = []
    t_arm = 'plat' if variant == 'div' else 'dread'
    trim = 'gold' if variant != 'drd' else 'crim'
    sand = 'vorn' if variant != 'drd' else 'crim'
    glass = 'diam' if variant != 'drd' else 'crim'

    # Slender floating forearm
    els.append(el((7.0, 5.2, 6.8), (9.4, 9.6, 9.2), t_arm, rot=((8.2, 7.4, 8.0), -18, 0, 12)))
    els.append(el((6.8, 4.8, 6.6), (9.6, 5.8, 9.4), trim, rot=((8.2, 7.4, 8.0), -18, 0, 12), light=8))

    # Levitating Astral Hourglass floating cleanly in front of the palm (centered at x=9.2, y=6.2, z=3.4)
    hx, hy, hz = 9.2, 6.2, 3.4
    # Top & bottom octagonal gold caps
    els.append(el((hx - 2.3, hy + 2.8, hz - 2.3), (hx + 2.3, hy + 3.6, hz + 2.3), trim, rot=((hx, hy, hz), 10, 0, -14), light=10))
    els.append(el((hx - 2.3, hy - 3.6, hz - 2.3), (hx + 2.3, hy - 2.8, hz + 2.3), trim, rot=((hx, hy, hz), 10, 0, -14), light=10))
    # 4 slender brass/gold corner pillars
    for sx in (-1.8, 1.8):
        for sz in (-1.8, 1.8):
            els.append(el((hx + sx - 0.28, hy - 2.9, hz + sz - 0.28), (hx + sx + 0.28, hy + 2.9, hz + sz + 0.28),
                          trim, rot=((hx, hy, hz), 10, 0, -14), light=6))
    # Twin tapered crystal glass bulbs + glowing pouring sand core!
    els.extend(tapered_blade(hx, hy, hz, 3.0, 3.2, 3.2, rx=10, ry=0, rz=-14, tex=glass, light=13))
    els.extend(tapered_blade(hx, hy, hz, -3.0, 3.2, 3.2, rx=10, ry=0, rz=-14, tex=glass, light=13))
    els.append(el((hx - 0.45, hy - 2.3, hz - 0.45), (hx + 0.45, hy + 2.3, hz + 0.45), sand,
                  rot=((hx, hy, hz), 10, 0, -14), light=15))
    # Tilted delicate floating celestial ring orbiting the hourglass waist!
    for i in range(8):
        deg = i * 45.0
        rad = math.radians(deg)
        rx0 = hx + math.cos(rad) * 3.5
        rz0 = hz + math.sin(rad) * 3.5
        els.append(el((rx0 - 0.25, hy - 0.25, rz0 - 1.15), (rx0 + 0.25, hy + 0.25, rz0 + 1.15),
                      'diam' if variant != 'drd' else 'crim',
                      rot=((rx0, hy, rz0), 22, -deg, 18), light=15))
    return els


def build_doll(gold_only: bool = False) -> list[dict]:
    """Cute sculpted angled chibi World's End keepsake doll."""
    t_body = 'gold' if gold_only else 'plat'
    t_trim = 'gold'
    t_gem  = 'gold' if gold_only else 'diam'
    t_vis  = 'gold' if gold_only else 'visor'
    els = [
        el((5.6, 0.5, 6.2), (10.4, 5.4, 9.8), t_body),
        el((5.0, 5.2, 5.4), (11.0, 10.6, 10.6), t_body),
        el((5.3, 5.6, 5.25), (10.7, 10.2, 5.55), t_vis, light=14),
        # Cute angled crown horns
        el((4.6, 10.0, 6.8), (5.8, 13.0, 8.2), t_trim, rot=((5.2, 10.0, 7.5), -15, 0, -28), light=10),
        el((10.2, 10.0, 6.8), (11.4, 13.0, 8.2), t_trim, rot=((10.8, 10.0, 7.5), -15, 0, 28), light=10),
        # Mini angled wings
        *tapered_blade(5.0, 4.6, 9.0, 6.0, 2.0, 0.5, rx=0, ry=18, rz=55, tex=t_gem, light=13),
        *tapered_blade(11.0, 4.6, 9.0, 6.0, 2.0, 0.5, rx=0, ry=-18, rz=-55, tex=t_gem, light=13),
        # Mini halo arc
        el((4.8, 9.4, 10.8), (11.2, 10.2, 11.4), t_trim, rot=((8.0, 9.8, 11.1), 0, 0, 0), light=12),
    ]
    return els


def build_forge_orb() -> list[dict]:
    """Luminous faceted convergence orb for Phase 1 of the Ground Forge ritual."""
    return [
        el((4.6, 4.6, 4.6), (11.4, 11.4, 11.4), 'diam', light=15),
        el((3.4, 3.4, 3.4), (12.6, 12.6, 12.6), 'gold', rot=((8.0, 8.0, 8.0), 45, 45, 0), light=14),
        el((3.8, 3.8, 3.8), (12.2, 12.2, 12.2), 'vorn', rot=((8.0, 8.0, 8.0), 0, 45, 45), light=15),
    ]


# ================================================================ EXPORT ALL ASSETS
def generate_all(rp_root: pathlib.Path, mod_assets_root: pathlib.Path) -> dict[str, int]:
    bm = rp_root / 'assets' / 'bm'
    tex_we = bm / 'textures' / 'item' / 'we'
    tex_item = bm / 'textures' / 'item'
    mdl_dir = bm / 'models' / 'item'
    itm_dir = bm / 'items'
    head_dir = mod_assets_root / 'assets' / 'bmcompanion' / 'textures' / 'gui' / 'heads'
    for d in (tex_we, tex_item, mdl_dir, itm_dir, head_dir):
        d.mkdir(parents=True, exist_ok=True)

    n_tex = n_mdl = 0

    def save_model(name: str, tex_map: dict[str, str], elements: list[dict]) -> None:
        nonlocal n_mdl
        m = {'textures': tex_map, 'elements': elements}
        (mdl_dir / f'{name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        it = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}
        (itm_dir / f'{name}.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
        n_mdl += 1

    # 1. Generate smooth 32x32 material textures + all 7 sculptural parts for all 8 palettes
    for pkey, pal in PALETTES.items():
        var = pal['variant']
        t_names = {}
        for slot in ('plat', 'gold', 'dread', 'robe'):
            tn = f'we_{slot}_{pkey}'
            (tex_we / f'{tn}.png').write_bytes(tex_brushed(*pal[slot]))
            t_names[slot] = f'bm:item/we/{tn}'
            n_tex += 1
        for slot in ('diam', 'crim', 'vorn'):
            tn = f'we_{slot}_{pkey}'
            (tex_we / f'{tn}.png').write_bytes(tex_crystal(*pal[slot]))
            t_names[slot] = f'bm:item/we/{tn}'
            n_tex += 1
        # Visor & chest clock dial
        vn = f'we_visor_{pkey}'
        (tex_we / f'{vn}.png').write_bytes(tex_visor(pal['visor_bg'], pal['eye_l'], pal['eye_r'], pal['trim'], pal['dread_face']))
        t_names['visor'] = f'bm:item/we/{vn}'
        cn = f'we_clock_{pkey}'
        (tex_we / f'{cn}.png').write_bytes(tex_clock_core(pal['gold'][1], pal['diam'][1], pal['visor_bg']))
        t_names['clock'] = f'bm:item/we/{cn}'
        t_names['particle'] = t_names['plat']
        n_tex += 2

        save_model(f'we_body_{pkey}',  t_names, build_body(var))
        save_model(f'we_head_{pkey}',  t_names, build_head(var))
        save_model(f'we_halo_{pkey}',  t_names, build_halo(var))
        save_model(f'we_wingr_{pkey}', t_names, build_wing(-1, var))
        save_model(f'we_wingl_{pkey}', t_names, build_wing(+1, var))
        save_model(f'we_armr_{pkey}',  t_names, build_arm_scythe(var))
        save_model(f'we_arml_{pkey}',  t_names, build_arm_hourglass(var))

    # 2. Dolls & Forge Orb (referencing div textures)
    div_t = {k: f'bm:item/we/we_{k}_div' for k in ('plat', 'gold', 'diam', 'dread', 'crim', 'vorn', 'robe', 'visor', 'clock')}
    div_t['particle'] = div_t['gold']
    save_model('worlds_end_doll',  div_t, build_doll(gold_only=False))
    save_model('worlds_end_gdoll', div_t, build_doll(gold_only=True))
    save_model('we_forge_orb',     div_t, build_forge_orb())

    # 3. Crisp 16x16 flat 2D item sprites (Chronometer & Holy Essence)
    (tex_item / 'worlds_end_clock.png').write_bytes(build_chronometer_sprite())
    (tex_item / 'holy_essence.png').write_bytes(build_holy_essence_sprite())
    n_tex += 2
    for flat_name in ('worlds_end_clock', 'holy_essence'):
        m = {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'bm:item/{flat_name}'}}
        (mdl_dir / f'{flat_name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        it = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{flat_name}'}}
        (itm_dir / f'{flat_name}.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
        n_mdl += 1

    # 4. Crisp 32x32 pixel-art GUI/HUD head portrait (matches apo.png & fract.png!)
    (head_dir / 'worldsend.png').write_bytes(build_head_icon_32())
    n_tex += 1

    return {'textures': n_tex, 'models': n_mdl}


if __name__ == '__main__':
    import sys
    out = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).resolve().parent / '_we_out'
    print('Generated World\'s End sculptural art:', generate_all(out / 'rp', out / 'mod'))
