"""8.2u: WORLD'S END ("The End" / "Mr. End") — Regal Mythological Redesign + Vorn Suit Head Portrait.

Crafted to match the artistic quality of Tullius, Fractured Light, Apophiss, and Mega Axiom:
  - Uses rigkit.py exact point-to-point seg(A, B) / chain(pts) 3D math so the curved Pendulum
    Chrono-Scythe, sweeping arched seraphic wings, 16-segment astrolabe halo, crescent horns,
    and draped multi-panel robes connect seamlessly with ZERO floating or disconnected geometry.
  - Rich 64x64 pixel-art procedural textures (draped woven cloth folds, hammered tarnished gold
    & bronze with dark seams, dark-framed faceted crystal, starry midnight void, and sculpted
    obsidian mask faces in 4 expressive states: calm, blink, happy, fierce).
  - Real Minecraft directional shading: light_emission = 0 on all armor, robes, cowl, metal
    frames, and wing vanes; light_emission = 13..15 strictly reserved for glowing eyes, brow
    rune, astrolabe dial core, scythe cutting edge, and pouring hourglass sand.
  - Correct FIXED display X-handedness so wingr (+X model -> right) and wingl (-X model -> left)
    sweep WIDE OUTSIDE the astrolabe halo instead of crossing behind the back.
  - Refined lantern-sized Astral Hourglass cradled delicately above the left palm.
  - Crisp 32x32 pixel-art GUI/HUD head portraits for BOTH World's End (worldsend.png) and
    The Vorn Suit (vornsuit.png), plus crisp 16x16 flat 2D Chronometer & Holy Essence sprites.
"""
from __future__ import annotations
import json
import math
import pathlib
import random
import struct
import sys
import zlib

# Allow importing rigkit from the same directory regardless of CWD
_HERE = pathlib.Path(__file__).resolve().parent
if str(_HERE) not in sys.path:
    sys.path.insert(0, str(_HERE))

from rigkit import el as rk_el, seg as rk_seg, chain as rk_chain  # noqa: E402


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


def get_px(px: bytearray, w: int, x: int, y: int) -> tuple[int, int, int, int]:
    i = (y * w + x) * 4
    return (px[i], px[i + 1], px[i + 2], px[i + 3])


def clamp8(v: float) -> int:
    return max(0, min(255, int(round(v))))


def mix3(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return (clamp8(a[0] + (b[0] - a[0]) * t), clamp8(a[1] + (b[1] - a[1]) * t), clamp8(a[2] + (b[2] - a[2]) * t))


def mix(a: tuple[int, int, int], b: tuple[int, int, int], t: float, al: int = 255) -> tuple[int, int, int, int]:
    c = mix3(a, b, t)
    return (c[0], c[1], c[2], al)


def draw_line(px: bytearray, w: int, h: int, x0: int, y0: int, x1: int, y1: int, rgba: tuple[int, int, int, int], width: int = 1) -> None:
    dx, dy = abs(x1 - x0), abs(y1 - y0)
    steps = max(1, dx, dy)
    for s in range(steps + 1):
        x = int(round(x0 + (x1 - x0) * s / steps))
        y = int(round(y0 + (y1 - y0) * s / steps))
        for oy in range(-(width // 2), (width + 1) // 2):
            for ox in range(-(width // 2), (width + 1) // 2):
                put(px, w, h, x + ox, y + oy, rgba)


# ================================================================ 64x64 PIXEL-ART MATERIAL SHADERS
def tex_cloth_folds(light: tuple[int, int, int], base: tuple[int, int, int], dark: tuple[int, int, int],
                    trim: tuple[int, int, int], seed: int, embroidered: bool = False, starry: bool = False) -> bytes:
    """64x64 woven mythological drapery with organic grain, vertical shadow folds, and subtle hem trim."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    # 1. Woven linen pixel grain
    for y in range(H):
        for x in range(W):
            weave = ((x & 1) ^ (y & 1)) * 4 - 2
            n = rnd.randint(-6, 6) + weave
            # Gentle vertical darkening toward the lower hem
            t_v = y / 63.0
            c = mix3(base, dark, 0.28 * t_v)
            put(px, W, H, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n), 255))
    # 2. Long draped cloth folds (dark trough + crisp lit ridge beside it, matching Tullius _folds!)
    fold_xs = [7, 19, 31, 45, 56]
    for fx in fold_xs:
        drift = rnd.randint(-4, 4)
        for y in range(H):
            x = fx + int(round(drift * (y / 63.0) + math.sin(y * 0.14 + fx) * 1.2))
            for ox, col, k in ((-2, dark, 0.42), (-1, dark, 0.78), (0, dark, 0.90), (1, light, 0.55), (2, light, 0.24)):
                xx = (x + ox) % W
                cur = get_px(px, W, xx, y)[:3]
                put(px, W, H, xx, y, mix(cur, col, k, 255))
    # 3. Subtle dark edge shadow & antique metallic hem filigree at bottom (y=56..63)
    if embroidered:
        for y in range(55, 64):
            for x in range(W):
                if y in (55, 63):
                    put(px, W, H, x, y, mix(dark, (10, 8, 16), 0.55, 255))
                elif y in (57, 61):
                    put(px, W, H, x, y, mix(trim, light, 0.25 if (x % 4 == 0) else 0.0, 255))
                elif y in (58, 59, 60):
                    pat = ((x + y) % 6 == 0) or ((x - y) % 6 == 0)
                    put(px, W, H, x, y, mix(trim, dark, 0.15 if pat else 0.72, 255))
    if starry:
        for _ in range(42):
            sx, sy = rnd.randint(2, W - 3), rnd.randint(2, H - 10)
            sc = (255, 248, 210) if rnd.random() < 0.6 else (150, 245, 255)
            put(px, W, H, sx, sy, (sc[0], sc[1], sc[2], 255))
            if rnd.random() < 0.35:
                for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    cur = get_px(px, W, sx + ox, sy + oy)[:3]
                    put(px, W, H, sx + ox, sy + oy, mix(cur, sc, 0.45, 255))
    return write_png(W, H, px)


def tex_metal(light: tuple[int, int, int], mid: tuple[int, int, int], dark: tuple[int, int, int],
              sheen: tuple[int, int, int], seed: int) -> bytes:
    """64x64 hammered antique gold / bronze / brushed platinum with patina & recessed panel seams."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    for y in range(H):
        for x in range(W):
            # Subtle hammered metallic dither + diagonal specular band
            band = math.sin((x * 0.18 - y * 0.11) + 0.6) * 0.5 + 0.5
            c = mix3(dark, mid, 0.45 + 0.55 * band)
            if band > 0.84:
                c = mix3(c, light, (band - 0.84) / 0.16 * 0.7)
            n = rnd.randint(-7, 7)
            c = (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n))
            # Subtle horizontal brushed scratch
            if (y % 7 == 0) and rnd.random() < 0.35:
                c = mix3(c, dark, 0.25)
            put(px, W, H, x, y, (c[0], c[1], c[2], 255))
    # Subtle engraved panel seams (gives crisp mechanical/clockwork readability!)
    for sy in (15, 47):
        for x in range(W):
            put(px, W, H, x, sy, mix(dark, (12, 10, 14), 0.55, 255))
            put(px, W, H, x, sy + 1, mix(light, sheen, 0.45, 255))
    # Rivet highlights along the seams
    for rx in range(6, 64, 12):
        for ry in (12, 51):
            put(px, W, H, rx, ry, (sheen[0], sheen[1], sheen[2], 255))
            put(px, W, H, rx + 1, ry + 1, (dark[0], dark[1], dark[2], 255))
    return write_png(W, H, px)


def tex_void_stars(bg: tuple[int, int, int], mid: tuple[int, int, int], star_a: tuple[int, int, int],
                   star_b: tuple[int, int, int], seed: int) -> bytes:
    """64x64 deep velvet midnight obsidian speckled with subtle nebula wisps and pinpoint constellations."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    for y in range(H):
        for x in range(W):
            wisp = (math.sin(x * 0.12 + y * 0.08) * math.cos(y * 0.15 - x * 0.06)) * 0.5 + 0.5
            c = mix3(bg, mid, wisp * 0.55)
            n = rnd.randint(-4, 4)
            put(px, W, H, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n), 255))
    # Tiny crisp stars
    for i in range(28):
        sx, sy = rnd.randint(2, 61), rnd.randint(2, 61)
        col = star_a if i % 3 else star_b
        put(px, W, H, sx, sy, (col[0], col[1], col[2], 255))
        if i % 5 == 0:
            for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                put(px, W, H, sx + ox, sy + oy, mix(bg, col, 0.45, 255))
    return write_png(W, H, px)


def tex_crystal_framed(c_hi: tuple[int, int, int], c_mid: tuple[int, int, int], c_lo: tuple[int, int, int],
                       gleam: tuple[int, int, int], frame: tuple[int, int, int], seed: int, al: int = 242) -> bytes:
    """64x64 dark-bevelled faceted stained-glass / crystal texture with crisp specular streaks."""
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(seed)
    for y in range(H):
        for x in range(W):
            # Dark bevel rim around outer 2px for clean separation against sky/blocks
            if x < 2 or x >= W - 2 or y < 2 or y >= H - 2:
                c = mix3(frame, c_lo, 0.25)
                put(px, W, H, x, y, (c[0], c[1], c[2], 255))
                continue
            t = max(0.0, min(1.0, (63 - y) / 63.0 * 0.72 + x / 63.0 * 0.28))
            base = mix3(c_lo, c_mid, t * 2.0) if t < 0.5 else mix3(c_mid, c_hi, (t - 0.5) * 2.0)
            # Internal faceted diagonal crystal bands
            f1 = abs(((x - y * 0.65) % 24) - 12)
            if f1 < 2.2:
                base = mix3(base, gleam, 0.58)
            elif f1 < 4.0:
                base = mix3(base, c_hi, 0.28)
            elif f1 > 10.5:
                base = mix3(base, c_lo, 0.25)
            n = rnd.randint(-5, 5)
            put(px, W, H, x, y, (clamp8(base[0] + n), clamp8(base[1] + n), clamp8(base[2] + n), al))
    return write_png(W, H, px)


def tex_mask_face(bg: tuple[int, int, int], eye_l: tuple[int, int, int], eye_r: tuple[int, int, int],
                  trim: tuple[int, int, int], rune: tuple[int, int, int], dread: bool = False,
                  expr: str = 'calm') -> bytes:
    """64x64 sculpted mythological obsidian mask with bronze inlays & 4 expressive eye states!
    expr: 'calm' | 'blink' | 'happy' | 'fierce'
    """
    W = H = 64
    px = mk_px(W, H)
    rnd = random.Random(707 if not dread else 808)
    edge_col = (max(0, bg[0] - 8), max(0, bg[1] - 8), max(0, bg[2] - 8))
    # 1. Sculpted recessed dark obsidian mask plate with fine grain + cheek contour shading
    for y in range(H):
        for x in range(W):
            dx = abs(x - 31.5) / 31.5
            dy = abs(y - 31.5) / 31.5
            c = mix3(bg, edge_col, min(1.0, dx * 0.65 + dy * 0.35))
            n = rnd.randint(-3, 3)
            c = (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n))
            # Delicate antique bronze rim along mask border
            if x in (1, 2, 61, 62) or y in (1, 2, 61, 62):
                c = mix3(trim, bg, 0.38)
            elif x == 0 or x == 63 or y == 0 or y == 63:
                c = (10, 8, 16)
            put(px, W, H, x, y, (c[0], c[1], c[2], 255))

    # 2. Delicate vertical bronze nose bridge & chin filigree
    for y in range(20, 52):
        k = 0.25 if y < 44 else 0.55
        put(px, W, H, 31, y, mix(trim, bg, k, 255))
        put(px, W, H, 32, y, mix(trim, bg, k + 0.15, 255))
    # Subtle cheekbone gold/bronze tracery lines
    for s in (-1, 1):
        draw_line(px, W, H, 32 + s * 6, 46, 32 + s * 22, 41, mix(trim, bg, 0.45, 255), 1)
        draw_line(px, W, H, 32 + s * 8, 52, 32 + s * 18, 49, mix(trim, bg, 0.55, 255), 1)

    # 3. Glowing inlaid diamond brow rune (Vorn emerald / crimson)
    brow_bright = 0.65 if expr == 'fierce' else 0.35
    for dy in range(-5, 6):
        for dx in range(-4, 5):
            dist = abs(dx) * 1.15 + abs(dy)
            if dist <= 5.0:
                if dist <= 1.5:
                    col = mix(rune, (255, 255, 255), brow_bright, 255)
                elif dist <= 3.6:
                    col = (rune[0], rune[1], rune[2], 255)
                else:
                    col = mix(trim, bg, 0.2, 255)
                put(px, W, H, 32 + dx, 12 + dy, col)

    # 4. Expressive Celestial Eyes
    for side, ecol in ((-1, eye_l), (1, eye_r)):
        cx = 32 + side * 13
        cy = 31
        if expr == 'blink':
            # Graceful closed downward-curved gilded eyelids
            for dx in range(-7, 8):
                yy = cy + int(round((dx * dx) / 22.0))
                put(px, W, H, cx + dx, yy, (trim[0], trim[1], trim[2], 255))
                put(px, W, H, cx + dx, yy + 1, mix(ecol, trim, 0.65, 255))
                put(px, W, H, cx + dx, yy - 1, (8, 6, 14, 255))
        elif expr == 'happy':
            # Warm upturned joyful crescent smile-eyes (^ ^)
            for dx in range(-7, 8):
                yy = cy + 2 - int(round(3.6 * math.cos(dx / 7.2 * (math.pi * 0.5))))
                for oy, k in ((-1, 0.4), (0, 0.85), (1, 0.45)):
                    c = mix(ecol, (255, 255, 255), 0.72 if oy == 0 and abs(dx) <= 4 else 0.15, 255)
                    put(px, W, H, cx + dx, yy + oy, mix(bg, c, k, 255))
        else:
            # Sculpted almond eyes ('calm') or sharp blazing battle slits ('fierce')
            fierce = (expr == 'fierce') or dread
            for dy in range(-6, 7):
                for dx in range(-8, 9):
                    sx = dx * side  # + toward temple, - toward nose bridge
                    slant = sx * (-0.36 if fierce else -0.10)
                    # Almond half-height tapers cleanly to sharp corners
                    h_lim = (1.0 - (abs(sx) / 8.5) ** 1.7) * (3.1 if fierce else 4.1)
                    d_eye = abs(dy - slant)
                    if d_eye <= h_lim + 1.1:
                        if d_eye > h_lim:
                            # Crisp dark gold-rimmed socket shadow
                            put(px, W, H, cx + dx, cy + dy, mix(trim, bg, 0.55, 255))
                        else:
                            # Luminous outer iris + white-hot vertical diamond pupil
                            core = abs(sx) <= (2.4 if fierce else 2.0) and d_eye <= (1.4 if fierce else 1.8)
                            glow = max(0.0, 1.0 - d_eye / max(0.5, h_lim))
                            c = mix(ecol, (255, 255, 255), 0.85 if core else 0.25 * glow, 255)
                            put(px, W, H, cx + dx, cy + dy, c)
    return write_png(W, H, px)


def tex_clock_dial(ring: tuple[int, int, int], core: tuple[int, int, int], bg: tuple[int, int, int],
                   rune: tuple[int, int, int]) -> bytes:
    """64x64 ornate astrolabe sternum dial with Roman-style ticks, concentric rings, & luminous heart."""
    W = H = 64
    px = mk_px(W, H)
    for y in range(H):
        for x in range(W):
            r = math.hypot(x - 31.5, y - 31.5)
            if r > 30.8:
                continue
            if r > 27.5:
                put(px, W, H, x, y, mix(ring, (20, 16, 12), 0.55, 255))
            elif r > 23.5:
                c = mix(ring, (255, 248, 214), 0.30 if ((x + y) % 7 == 0) else 0.0, 255)
                put(px, W, H, x, y, c)
            elif r > 21.8:
                put(px, W, H, x, y, (14, 12, 22, 255))
            elif r > 8.5:
                ang = math.atan2(y - 31.5, x - 31.5)
                c = mix(bg, core, 0.20 * (1.0 - (r - 8.5) / 13.5), 255)
                # 12 crisp radial clock ticks
                tick = abs(((ang / (math.pi / 6.0)) + 12.5) % 1.0 - 0.5)
                if tick < 0.085 and 14.5 < r < 21.2:
                    c = (ring[0], ring[1], ring[2], 255)
                elif 12.2 < r < 13.4:
                    c = mix(ring, bg, 0.45, 255)
                put(px, W, H, x, y, c)
            else:
                # Glowing celestial core
                k = r / 8.5
                c = mix((255, 255, 255), core if k < 0.65 else rune, k, 255)
                put(px, W, H, x, y, c)
    return write_png(W, H, px)


# ================================================================ 32x32 GUI / HUD HEAD PORTRAITS
def build_head_icon_32() -> bytes:
    """Crisp 32x32 pixel-art portrait matching the redesigned World's End (pointed cathedral cowl,
    dark sculpted obsidian mask, curved antique gold horns, halo arc, glowing diamond almond eyes).
    """
    W = H = 32
    px = mk_px(W, H)
    O     = (14, 12, 22, 255)      # crisp dark outline
    GLD   = (216, 174, 76, 255)    # antique tarnished gold
    GLH   = (252, 230, 146, 255)   # gold highlight
    GLD_D = (138, 102, 38, 255)    # shaded bronze-gold
    CL_L  = (232, 236, 246, 255)   # lit ivory-platinum cowl fold
    CL_M  = (186, 194, 214, 255)   # mid cowl cloth
    CL_D  = (124, 134, 162, 255)   # shaded cowl fold
    MSK   = (16, 18, 34, 255)      # deep obsidian mask
    MSK2  = (28, 32, 54, 255)      # mask sheen
    EYE   = (114, 242, 255, 255)   # diamond eye glow
    EYW   = (244, 254, 255, 255)   # eye center
    VRN   = (76, 238, 162, 255)    # emerald Vorn brow rune
    DRM   = (216, 48, 86, 255)     # subtle dread-balance collar gem

    # 1. Slender antique-gold astrolabe halo ring behind the cowl
    for y in range(2, 26):
        for x in range(2, 30):
            r = math.hypot(x - 15.5, y - 15.5)
            if 11.8 <= r <= 13.6:
                ang = math.atan2(y - 15.5, x - 15.5)
                tick = abs(((ang / (math.pi / 4.0)) + 8.5) % 1.0 - 0.5) < 0.13
                put(px, W, H, x, y, GLH if tick else (GLD if y < 16 else GLD_D))
            elif 11.0 <= r < 11.8 or 13.6 < r <= 14.4:
                put(px, W, H, x, y, O)

    # 2. Twin curved crescent crown horns sweeping outward & up
    for side in (-1, 1):
        pts = [(15.5 + side * 4.5, 8), (15.5 + side * 7.2, 6), (15.5 + side * 9.0, 3.5), (15.5 + side * 8.2, 1.5)]
        for i in range(len(pts) - 1):
            x0, y0 = int(round(pts[i][0])), int(round(pts[i][1]))
            x1, y1 = int(round(pts[i + 1][0])), int(round(pts[i + 1][1]))
            draw_line(px, W, H, x0, y0 - 1, x1, y1 - 1, O, 1)
            draw_line(px, W, H, x0, y0 + 1, x1, y1 + 1, O, 1)
            draw_line(px, W, H, x0, y0, x1, y1, GLH if i >= 2 else GLD, 1)

    # 3. Tall pointed cathedral cowl hood with sculpted drapery folds
    for y in range(3, 29):
        if y < 9:
            hw = 1.6 + (y - 3) * 1.35
        elif y < 22:
            hw = 9.4 - (y - 9) * 0.12
        else:
            hw = max(4.2, 7.8 - (y - 22) * 0.48)
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0 - 1, x1 + 2):
            if x == x0 - 1 or x == x1 + 1 or y == 3 or y == 28:
                put(px, W, H, x, y, O)
            else:
                edge = min(x - x0, x1 - x)
                if edge == 0:
                    c = GLD if y < 20 else GLD_D
                elif edge == 1 and y < 22:
                    c = GLH if y < 11 else GLD
                else:
                    # Draped fold shading left-lit -> right-shaded
                    fold = ((x + y // 3) % 4 == 0)
                    c = CL_L if (x < 13 and not fold) else (CL_M if x < 18 else CL_D)
                put(px, W, H, x, y, c)

    # 4. Deep shadowed inner cowl & recessed sculpted obsidian mask
    for y in range(10, 25):
        hw = 5.4 if y < 19 else max(1.8, 5.4 - (y - 19) * 0.68)
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0, x1 + 1):
            c = MSK2 if (abs(x - 15.5) < 1.2 and y > 13) else MSK
            put(px, W, H, x, y, c)
        put(px, W, H, x0 - 1, y, GLD_D if y > 18 else GLD)
        put(px, W, H, x1 + 1, y, GLD_D)

    # 5. Narrow vertical bronze nose bridge + glowing almond diamond eyes
    for y in range(15, 23):
        put(px, W, H, 15, y, GLD_D)
        put(px, W, H, 16, y, GLD_D)
    for cx in (12, 19):
        put(px, W, H, cx - 1, 16, EYE)
        put(px, W, H, cx, 16, EYW)
        put(px, W, H, cx + 1, 16, EYE)
        put(px, W, H, cx, 15, EYE)
        put(px, W, H, cx, 17, EYE)

    # 6. Emerald Vorn brow diamond + floating zenith star
    put(px, W, H, 15, 11, VRN); put(px, W, H, 16, 11, EYW)
    put(px, W, H, 15, 12, EYW); put(px, W, H, 16, 12, VRN)
    put(px, W, H, 15, 1, EYE); put(px, W, H, 16, 1, EYW)

    # 7. Mantle clasp with subtle dread-crimson gem at chin
    for x in range(10, 22):
        put(px, W, H, x, 29, GLD_D if x in (10, 21) else CL_D)
        put(px, W, H, x, 30, O)
    put(px, W, H, 15, 27, DRM); put(px, W, H, 16, 27, DRM)
    put(px, W, H, 15, 28, GLH); put(px, W, H, 16, 28, GLH)
    return write_png(W, H, px)


def build_vornsuit_head_icon_32() -> bytes:
    """Crisp 32x32 close-up Vorn Elite Helmet portrait for the Follower Dex & HUD!
    Matches the in-game Vorn Suit (vel_fl_head): dark olive-charcoal armored crest & mandibles,
    swept twin horns, glowing violet central optic, and bright neon-mint Vorn sensor slits.
    """
    W = H = 32
    px = mk_px(W, H)
    O     = (12, 16, 14, 255)      # crisp dark outline
    ARM_D = (24, 34, 26, 255)      # deep chitinous forest-charcoal
    ARM_M = (38, 54, 40, 255)      # mid Vorn armor plate
    ARM_L = (62, 86, 62, 255)      # lit Vorn plate highlight
    MTL_D = (36, 40, 46, 255)      # dark gunmetal frame
    MTL_L = (72, 80, 90, 255)      # gunmetal highlight
    GRN_D = (42, 156, 86, 255)     # shaded Vorn emerald
    GRN   = (102, 242, 144, 255)   # bright neon Vorn mint-emerald
    GRN_H = (206, 255, 218, 255)   # white-hot emerald glint
    PRP_D = (108, 44, 168, 255)    # deep Vorn violet
    PRP   = (176, 98, 246, 255)    # glowing central optic violet
    PRP_H = (238, 206, 255, 255)   # optic specular core

    # 1. Swept angular twin crest horns (top left & top right)
    for side in (-1, 1):
        for step in range(8):
            hx = int(round(15.5 + side * (5.5 + step * 0.78)))
            hy = 10 - step
            for dx in (-1, 0, 1):
                c = ARM_L if (dx * side < 0 or step >= 5) else ARM_M
                put(px, W, H, hx + dx, hy, c)
            put(px, W, H, hx - 2 * side, hy, O)
            put(px, W, H, hx + 2 * side, hy, O)
            if step in (2, 4, 6):
                put(px, W, H, hx, hy, GRN if step == 6 else GRN_D)
        # Horn tip outline
        tx = int(round(15.5 + side * 11.2))
        put(px, W, H, tx, 2, O); put(px, W, H, tx - side, 2, O)

    # 2. Main angular armored Vorn helmet dome & sculpted brow ridge (y=5..26)
    for y in range(5, 27):
        if y < 9:
            hw = 5.0 + (y - 5) * 1.4
        elif y < 19:
            hw = 10.6 - (y - 9) * 0.10
        else:
            hw = max(5.2, 9.6 - (y - 19) * 0.62)
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0 - 1, x1 + 2):
            if x == x0 - 1 or x == x1 + 1 or y == 5 or y == 26:
                put(px, W, H, x, y, O)
            else:
                # Angular faceted armor shading + central forehead crest ridge
                if abs(x - 15.5) <= 1.8 and y < 14:
                    c = ARM_L if y < 10 else MTL_L
                elif (x - x0) <= 2 and y < 17:
                    c = ARM_L
                elif (x1 - x) <= 2:
                    c = ARM_D
                else:
                    c = ARM_M if ((x + y) % 5 != 0) else ARM_D
                put(px, W, H, x, y, c)

    # 3. Recessed dark gunmetal faceplate & armored mandible cheek-guards
    for y in range(12, 24):
        hw = 7.4 if y < 18 else max(3.4, 7.4 - (y - 18) * 0.65)
        x0, x1 = int(round(15.5 - hw)), int(round(15.5 + hw))
        for x in range(x0, x1 + 1):
            put(px, W, H, x, y, MTL_D if (y > 14) else O)
        # Sculpted forward-jutting cheek mandibles on sides
        if 15 <= y <= 25:
            for side in (-1, 1):
                mx = int(round(15.5 + side * (hw + 1.2)))
                put(px, W, H, mx, y, ARM_L if side < 0 else ARM_M)
                put(px, W, H, mx + side, y, ARM_D)
                put(px, W, H, mx + 2 * side, y, O)

    # 4. Glowing horizontal Vorn neon-mint visor slits + central violet optic sensor!
    for side in (-1, 1):
        for dx in range(2, 7):
            vx = int(round(15.5 + side * dx))
            vy = 15 + (1 if dx >= 5 else 0)
            put(px, W, H, vx, vy, GRN_H if dx == 3 else GRN)
            put(px, W, H, vx, vy + 1, GRN_D)
        # Glowing emerald cheek vent pips
        put(px, W, H, int(round(15.5 + side * 6.5)), 20, GRN)
        put(px, W, H, int(round(15.5 + side * 5.5)), 22, GRN_D)

    # Central glowing violet Vorn cyclops-optic core (matches vel_fl_head's purple sensor!)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            c = PRP_H if (dx == 0 and dy == 0) else (PRP if abs(dx) + abs(dy) <= 1 else PRP_D)
            put(px, W, H, 15 + dx, 15 + dy, c)
            put(px, W, H, 16 + dx, 15 + dy, c)

    # Forehead neon-mint crown chevron
    put(px, W, H, 15, 8, GRN_H); put(px, W, H, 16, 8, GRN_H)
    put(px, W, H, 14, 9, GRN);   put(px, W, H, 17, 9, GRN)
    put(px, W, H, 15, 10, GRN_D); put(px, W, H, 16, 10, GRN_D)

    # 5. Armored chin respirator & neck collar
    for x in range(12, 20):
        put(px, W, H, x, 24, MTL_L if x % 2 == 0 else MTL_D)
        put(px, W, H, x, 25, ARM_D)
    for x in range(10, 22):
        put(px, W, H, x, 27, MTL_D if x in (10, 21) else ARM_M)
        put(px, W, H, x, 28, ARM_D)
        put(px, W, H, x, 29, O)
    put(px, W, H, 15, 27, GRN); put(px, W, H, 16, 27, GRN)
    return write_png(W, H, px)


def build_chronometer_sprite() -> bytes:
    """Crisp 16x16 flat 2D Chronometer of World's End item sprite."""
    px = mk_px(16, 16)
    O   = (20, 16, 30, 255)
    GLD = (224, 182, 76, 255)
    GLH = (255, 236, 154, 255)
    GLS = (154, 112, 34, 255)
    PLT = (224, 232, 248, 255)
    DIA = (118, 244, 255, 255)
    DRM = (218, 42, 86, 255)
    VRN = (78, 242, 164, 255)
    FAC = (18, 18, 36, 255)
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


# ================================================================ CONNECTED RIGKIT GEOMETRY HELPERS
# Local coordinates per part: pivot at (0, 0, 0) in design space -> (8, 8, 8) in MC model space!
# Because ItemDisplayContext.FIXED rotates the model 180 deg around Y:
#   -Z = FRONT (faces viewer)
#   +Z = BACK
#   +X = World's End's RIGHT side (scythe & wingr side, localL < 0)
#   -X = World's End's LEFT side  (hourglass & wingl side, localL > 0)
#   +Y = UP
PIV0 = (0.0, 0.0, 0.0)


def box(fr: tuple[float, float, float], to: tuple[float, float, float], tex: str,
        rot: tuple | None = None, light: int = 0, shift: tuple[float, float] | None = None,
        uv: dict | None = None) -> dict:
    """Design-unit box centered around part pivot (0,0,0) -> MC model (8,8,8)."""
    return rk_el(fr, to, tex, PIV0, rot=rot, uv=uv, light=light, shift=shift)


def seg(A: tuple[float, float, float], B: tuple[float, float, float], w: float, h: float, tex: str,
        up: tuple[float, float, float] = (0.0, 1.0, 0.0), ext: float = 0.0, light: int = 0,
        shift: tuple[float, float] | None = None) -> dict:
    """Exact point-to-point rotated box connecting A to B with zero gaps."""
    return rk_seg(A, B, w, h, tex, PIV0, up=up, ext=ext, light=light, shift=shift)


def chain(pts: list[tuple[float, float, float]], ws, h, tex: str,
          up: tuple[float, float, float] = (0.0, 1.0, 0.0), ext: float = 0.22,
          hs: list[float] | None = None, light: int = 0) -> list[dict]:
    """Exact point-to-point connected polyline of tapered boxes."""
    n = len(pts) - 1
    if isinstance(ws, (int, float)):
        ws = [float(ws)] * n
    elif isinstance(ws, tuple) and len(ws) == 2:
        ws = [ws[0] + (ws[1] - ws[0]) * i / max(1, n - 1) for i in range(n)]
    if hs is None:
        if isinstance(h, tuple) and len(h) == 2:
            hs = [h[0] + (h[1] - h[0]) * i / max(1, n - 1) for i in range(n)]
        else:
            hs = [float(h)] * n
    return [seg(pts[i], pts[i + 1], ws[i], hs[i], tex, up=up, ext=ext, light=light,
                shift=(0.31 * i, 0.53 * i)) for i in range(n)]


def tapered_feather(A: tuple[float, float, float], B: tuple[float, float, float], w_mid: float, thick: float,
                    tex: str, up: tuple[float, float, float] = (0.0, 0.0, -1.0), light: int = 0) -> list[dict]:
    """Connected 3-segment sculpted feather/pinion running seamlessly from root A to razor tip B."""
    def lerp3(t: float) -> tuple[float, float, float]:
        return (A[0] + (B[0] - A[0]) * t, A[1] + (B[1] - A[1]) * t, A[2] + (B[2] - A[2]) * t)
    p0, p1, p2, p3 = A, lerp3(0.32), lerp3(0.72), B
    return [
        seg(p0, p1, w_mid * 0.62, thick, tex, up=up, ext=0.14, light=light, shift=(0.1, 0.1)),
        seg(p1, p2, w_mid * 1.00, thick * 0.92, tex, up=up, ext=0.14, light=light, shift=(0.4, 0.3)),
        seg(p2, p3, w_mid * 0.42, thick * 0.72, tex, up=up, ext=0.10, light=light, shift=(0.7, 0.6)),
    ]


# ================================================================ RICH MYTHOLOGICAL PALETTES
# Note: Deep tonal contrast (bright highlight, rich midtone, deep shadowed low) so directional lighting
# & 64x64 folds give real presence instead of washed-out pastel plastic!
PALETTES = {
    'div': dict(
        cloth=((238, 240, 248), (192, 198, 218), (118, 126, 156)),       # woven celestial ivory-slate linen
        cloak=((198, 206, 228), (138, 148, 182), (76, 84, 118)),         # deeper twilight-slate inner mantle
        metal=((248, 220, 128), (196, 152, 56), (116, 82, 24), (255, 248, 210)),   # burnished antique gold
        plat=((236, 242, 252), (178, 190, 214), (104, 116, 146), (255, 255, 255)), # tarnished silver-platinum
        dread=((42, 46, 74), (24, 26, 46), (12, 14, 28), (94, 106, 154)),          # deep midnight indigo
        diam=((214, 250, 255), (96, 218, 248), (42, 116, 198), (255, 255, 255), (28, 54, 88)),
        crim=((248, 216, 138), (206, 148, 56), (126, 78, 22), (255, 246, 212), (72, 44, 16)),
        vorn=((182, 255, 218), (64, 224, 152), (24, 128, 92), (244, 255, 248), (16, 58, 44)),
        visor_bg=(16, 18, 36), eye_l=(112, 242, 255), eye_r=(112, 242, 255),
        trim=(214, 170, 72), rune=(74, 238, 160), dread_face=False, variant='div',
    ),
    'twi': dict(
        cloth=((232, 234, 246), (182, 188, 212), (106, 114, 148)),
        cloak=((62, 42, 76), (34, 22, 48), (18, 10, 28)),
        metal=((238, 206, 114), (182, 138, 50), (104, 72, 22), (255, 240, 192)),
        plat=((226, 232, 246), (166, 178, 206), (94, 104, 136), (255, 255, 255)),
        dread=((44, 26, 56), (22, 12, 32), (10, 5, 16), (108, 62, 138)),
        diam=((206, 246, 255), (92, 212, 244), (44, 108, 192), (255, 255, 255), (26, 48, 82)),
        crim=((252, 126, 158), (208, 38, 82), (114, 14, 38), (255, 206, 220), (54, 10, 24)),
        vorn=((164, 252, 212), (56, 216, 146), (22, 120, 86), (236, 255, 244), (14, 54, 40)),
        visor_bg=(14, 12, 26), eye_l=(112, 242, 255), eye_r=(242, 54, 96),
        trim=(204, 162, 68), rune=(70, 236, 156), dread_face=False, variant='twi',
    ),
    'drd': dict(
        cloth=((52, 30, 58), (28, 15, 36), (14, 7, 20)),
        cloak=((36, 18, 42), (18, 9, 24), (8, 4, 12)),
        metal=((208, 156, 74), (148, 98, 36), (82, 48, 16), (242, 204, 128)),       # darkened tarnished bronze
        plat=((56, 36, 66), (30, 18, 38), (14, 8, 20), (118, 72, 142)),
        dread=((28, 14, 32), (14, 6, 18), (6, 3, 10), (76, 32, 64)),
        diam=((255, 128, 154), (218, 36, 76), (116, 12, 34), (255, 210, 222), (54, 8, 20)),
        crim=((255, 114, 138), (226, 32, 68), (122, 10, 28), (255, 204, 214), (58, 8, 18)),
        vorn=((148, 252, 186), (48, 208, 112), (18, 112, 60), (226, 255, 234), (12, 46, 28)),
        visor_bg=(10, 5, 14), eye_l=(252, 46, 82), eye_r=(252, 46, 82),
        trim=(188, 122, 56), rune=(246, 56, 94), dread_face=True, variant='drd',
    ),
    'sh': dict(  # Astral Eclipse Seraph (Shiny) — starry obsidian-indigo velvet, molten rose-gold armor & iridescent opal prism wings!
        cloth=((56, 42, 96), (26, 18, 54), (10, 7, 26)),
        cloak=((38, 22, 68), (18, 10, 38), (7, 4, 18)),
        metal=((255, 228, 174), (232, 162, 96), (138, 76, 44), (255, 252, 236)),
        plat=((252, 236, 255), (206, 178, 244), (118, 92, 182), (255, 255, 255)),
        dread=((28, 16, 56), (14, 8, 34), (6, 3, 18), (148, 112, 248)),
        diam=((244, 252, 255), (124, 244, 255), (84, 116, 248), (255, 255, 255), (28, 36, 98)),
        crim=((255, 194, 244), (238, 96, 228), (134, 34, 174), (255, 242, 255), (56, 16, 86)),
        vorn=((218, 255, 248), (94, 252, 232), (42, 168, 196), (255, 255, 255), (18, 66, 86)),
        visor_bg=(8, 6, 24), eye_l=(124, 250, 255), eye_r=(255, 144, 246),
        trim=(255, 214, 134), rune=(255, 226, 128), dread_face=False, variant='div',
    ),
    'c1': dict(  # Gilded Eternity
        cloth=((244, 228, 174), (202, 164, 72), (128, 92, 30)),
        cloak=((116, 78, 26), (68, 42, 14), (36, 20, 6)),
        metal=((255, 244, 194), (234, 192, 74), (152, 108, 28), (255, 255, 232)),
        plat=((250, 234, 172), (214, 174, 66), (138, 98, 26), (255, 250, 218)),
        dread=((68, 44, 16), (38, 24, 8), (20, 12, 4), (154, 106, 40)),
        diam=((255, 250, 210), (248, 208, 102), (192, 134, 36), (255, 255, 242), (82, 54, 14)),
        crim=((252, 222, 148), (226, 154, 48), (152, 86, 18), (255, 250, 214), (72, 38, 10)),
        vorn=((206, 255, 200), (104, 228, 134), (42, 150, 80), (248, 255, 240), (18, 64, 36)),
        visor_bg=(24, 16, 8), eye_l=(255, 234, 118), eye_r=(255, 234, 118),
        trim=(246, 214, 114), rune=(120, 242, 152), dread_face=False, variant='div',
    ),
    'c2': dict(  # Platinum Sovereign
        cloth=((236, 244, 254), (176, 200, 232), (102, 128, 172)),
        cloak=((56, 78, 116), (32, 46, 76), (16, 24, 44)),
        metal=((226, 238, 252), (156, 190, 228), (92, 124, 172), (255, 255, 255)),
        plat=((246, 252, 255), (196, 218, 246), (122, 148, 192), (255, 255, 255)),
        dread=((28, 40, 68), (16, 24, 44), (8, 12, 26), (82, 118, 178)),
        diam=((228, 252, 255), (104, 224, 252), (48, 142, 224), (255, 255, 255), (24, 54, 96)),
        crim=((206, 242, 255), (108, 198, 244), (52, 128, 206), (255, 255, 255), (24, 52, 92)),
        vorn=((188, 255, 242), (76, 232, 206), (30, 148, 146), (248, 255, 255), (16, 60, 64)),
        visor_bg=(12, 20, 40), eye_l=(138, 246, 255), eye_r=(138, 246, 255),
        trim=(204, 224, 248), rune=(92, 244, 220), dread_face=False, variant='div',
    ),
    'c3': dict(  # Eclipse Obsidian
        cloth=((42, 24, 48), (22, 12, 28), (10, 5, 14)),
        cloak=((28, 14, 34), (14, 7, 20), (6, 3, 10)),
        metal=((248, 152, 86), (196, 80, 44), (114, 34, 18), (255, 208, 158)),
        plat=((44, 26, 52), (24, 14, 30), (12, 6, 16), (102, 56, 118)),
        dread=((22, 10, 26), (12, 5, 15), (6, 2, 8), (72, 28, 56)),
        diam=((255, 144, 116), (228, 50, 62), (132, 16, 32), (255, 218, 208), (58, 10, 18)),
        crim=((255, 140, 104), (232, 56, 46), (138, 20, 20), (255, 218, 198), (62, 12, 12)),
        vorn=((156, 252, 174), (58, 206, 106), (22, 116, 58), (230, 255, 234), (14, 48, 26)),
        visor_bg=(10, 4, 12), eye_l=(255, 88, 60), eye_r=(255, 88, 60),
        trim=(224, 112, 60), rune=(255, 102, 68), dread_face=True, variant='drd',
    ),
    'c4': dict(  # Chronos Copper & Verdigris
        cloth=((202, 138, 92), (142, 82, 48), (78, 42, 24)),
        cloak=((46, 98, 86), (26, 62, 56), (14, 34, 32)),
        metal=((168, 242, 218), (72, 196, 162), (32, 122, 98), (228, 255, 246)),
        plat=((236, 176, 124), (186, 112, 66), (118, 62, 34), (255, 220, 186)),
        dread=((54, 32, 22), (30, 16, 10), (16, 8, 5), (116, 72, 48)),
        diam=((178, 255, 230), (66, 222, 182), (28, 134, 116), (242, 255, 250), (16, 58, 54)),
        crim=((252, 196, 136), (212, 120, 58), (134, 64, 26), (255, 232, 202), (64, 30, 12)),
        vorn=((182, 255, 212), (70, 228, 150), (30, 140, 88), (242, 255, 246), (16, 56, 38)),
        visor_bg=(16, 24, 26), eye_l=(86, 248, 202), eye_r=(86, 248, 202),
        trim=(98, 216, 182), rune=(92, 248, 192), dread_face=False, variant='twi',
    ),
}


# ================================================================ SCULPTED 7-PART MYTHOLOGICAL RIG
# NOTE: All armor, robes, hood, metal rims, and wing vanes have light=0 so Minecraft's directional
# shading gives deep sculpted volume! Only eyes, brow rune, dial core, scythe edge, & sand glow!

def build_body(variant: str) -> list[dict]:
    """Tall regal robed silhouette: sculpted mantle shoulders, sunken starry astrolabe heart,
    narrow tapered waist, and 5 flowing multi-panel mythological robe drapes (pivot at torso center)."""
    els: list[dict] = []
    # Right side (+X) = Divine in Twilight; Left side (-X) = Dread in Twilight!
    tR = 'cloth' if variant != 'drd' else 'dread'
    tL = 'cloth' if variant == 'div' else 'dread'
    cR = 'cloak' if variant == 'div' else ('cloak' if variant == 'twi' else 'cloak')
    mR = 'metal' if variant != 'drd' else 'metal'
    mL = 'metal' if variant == 'div' else ('crim' if variant == 'twi' else 'metal')
    gem = 'vorn' if variant != 'drd' else 'crim'

    # 1. Slender sculpted upper torso & tapered waist (elongated humanoid proportions — NOT a wide crate!)
    els.append(box((0.0, 0.2, -1.55), (2.55, 4.6, 1.65), tR, shift=(0.1, 0.1)))
    els.append(box((-2.55, 0.2, -1.55), (0.0, 4.6, 1.65), tL, shift=(0.6, 0.1)))
    # Narrow sculpted waist corset tapering cleanly
    els.append(box((0.0, -3.2, -1.3), (2.05, 0.3, 1.35), cR, shift=(0.2, 0.3)))
    els.append(box((-2.05, -3.2, -1.3), (0.0, 0.3, 1.35), 'dread' if variant != 'div' else cR, shift=(0.7, 0.3)))
    # Tall regal neck column meeting the cowl seamlessly
    els.append(box((-1.35, 4.4, -1.15), (1.35, 6.2, 1.25), 'void', shift=(0.2, 0.2)))

    # 2. Sunken Starry Astrolabe Heart Dial (framed in antique bronze, ONLY core glows!)
    els.append(box((-1.55, 1.0, -1.88), (1.55, 4.1, -1.52), 'clock', light=13,
                   uv={'north': [0, 0, 16, 16], 'south': [0, 0, 16, 16]}))
    # Sculpted tarnished-gold V-frame cradling the chest dial (light=0 -> metallic shading!)
    els.append(seg((0.0, 0.4, -1.82), (2.55, 4.3, -1.72), 0.58, 0.42, mR, up=(0, 0, -1), ext=0.25))
    els.append(seg((0.0, 0.4, -1.82), (-2.55, 4.3, -1.72), 0.58, 0.42, mL, up=(0, 0, -1), ext=0.25))
    els.append(seg((2.55, 4.3, -1.72), (0.0, 4.9, -1.72), 0.50, 0.38, mR, up=(0, 0, -1), ext=0.18))
    els.append(seg((-2.55, 4.3, -1.72), (0.0, 4.9, -1.72), 0.50, 0.38, mL, up=(0, 0, -1), ext=0.18))

    # 3. Layered Mythological Mantle & Swept Shoulder Pauldrons (curved seamlessly across shoulders!)
    for s, tx, mt in ((1, tR, mR), (-1, tL, mL)):
        # Upper draped mantle capelet curving from neck out over shoulder
        els.extend(chain(
            [(s * 1.1, 5.1, -0.4), (s * 3.1, 4.4, -0.1), (s * 4.7, 3.2, 0.3)],
            ws=(1.6, 1.3), h=2.9, tex=tx, up=(0, 0, -1), ext=0.22
        ))
        # Engraved antique-gold pauldron ridge along outer edge
        els.extend(chain(
            [(s * 1.3, 5.35, -0.6), (s * 3.3, 4.75, -0.2), (s * 5.0, 3.45, 0.25)],
            ws=(0.55, 0.42), h=0.65, tex=mt, up=(0, 0, -1), ext=0.20
        ))
        # Dreadful/Twilight obsidian shoulder spike on dread side
        if variant == 'drd' or (variant == 'twi' and s < 0):
            els.append(seg((s * 4.2, 4.4, 0.0), (s * 6.0, 6.2, 0.7), 0.55, 0.55, 'crim', up=(0, 1, 0), ext=0.1, light=10))

    # 4. Ornate Belt Sash & Hanging Vorn Seal Clasp
    els.append(box((-2.25, -3.4, -1.52), (2.25, -2.55, 1.55), mR, shift=(0.1, 0.5)))
    els.append(box((-0.62, -3.6, -1.82), (0.62, -2.35, -1.35), gem, rot=('z', 45, (0.0, -2.98, -1.58)), light=14))

    # 5. Flowing 5-Panel Mythological Robe sweeping down to hover ~0.18 blocks above the ground (y=-11.8)!
    # Front central embroidered stole (long graceful taper)
    els.extend(chain(
        [(0.0, -3.0, -1.48), (0.0, -7.2, -1.85), (0.0, -11.4, -2.25)],
        ws=(1.65, 1.05), h=0.45, tex='hem', up=(0, 0, -1), ext=0.22
    ))
    # Subtle glowing Vorn seam line down the center stole in Twilight/Divine
    els.append(seg((0.0, -3.6, -1.68), (0.0, -9.8, -2.28), 0.22, 0.22, gem, up=(0, 0, -1), light=13))

    # Right & Left flared front robe panels (draped cloth sweeping outward & downward!)
    for s, tx, mt in ((1, tR, mR), (-1, tL, mL)):
        els.extend(chain(
            [(s * 1.35, -2.9, -1.1), (s * 2.25, -7.4, -1.15), (s * 3.05, -11.6, -0.95)],
            ws=(2.15, 2.75), h=0.72, tex=tx, up=(0, 0, -1), ext=0.25
        ))
        # Gold/bronze trim ribbon along outer robe edge
        els.extend(chain(
            [(s * 2.30, -3.0, -1.15), (s * 3.45, -7.4, -1.18), (s * 4.30, -11.5, -0.98)],
            ws=(0.35, 0.28), h=0.45, tex=mt, up=(0, 0, -1), ext=0.18
        ))

    # Deep sweeping back cloak (3 connected tiers angling gracefully backward!)
    els.extend(chain(
        [(0.0, 4.4, 1.55), (0.0, -1.8, 2.45), (0.0, -7.6, 3.45), (0.0, -12.4, 4.35)],
        ws=(4.8, 6.2), h=0.68, tex=cR if variant != 'drd' else 'dread', up=(0, 0, 1), ext=0.28
    ))
    # Starry midnight void inner robe core beneath the skirt (no blocky legs — weightless mythological deity!)
    els.extend(chain(
        [(0.0, -3.1, 0.1), (0.0, -7.5, 0.45), (0.0, -10.8, 0.85)],
        ws=(3.4, 1.6), h=(2.2, 0.9), tex='void', up=(0, 0, -1), ext=0.22
    ))

    # Dreadful/Twilight: floating obsidian-crimson splinters near lower robe hem
    if variant in ('drd', 'twi'):
        els.extend(tapered_feather((-3.9, -5.0, 0.8), (-5.2, -10.4, 1.9), 0.95, 0.35, 'crim', light=12))
        if variant == 'drd':
            els.extend(tapered_feather((3.9, -5.0, 0.8), (5.2, -10.4, 1.9), 0.95, 0.35, 'crim', light=12))
    return els


def build_head(variant: str) -> list[dict]:
    """Pointed mythological cathedral cowl + recessed sculpted obsidian mask + curved crescent horns + zenith crystal.
    light=0 on the entire cowl & horns so real lighting carves deep hood shadows; ONLY the mask face & zenith gem glow!
    """
    els: list[dict] = []
    hR = 'cloth' if variant != 'drd' else 'dread'
    hL = 'cloth' if variant == 'div' else 'dread'
    mR = 'metal'
    mL = 'metal' if variant == 'div' else ('crim' if variant == 'twi' else 'metal')
    gem = 'vorn' if variant != 'drd' else 'crim'

    # 1. Recessed inner cowl shadow skull + expressive sculpted obsidian mask face
    els.append(box((-2.25, -2.15, -2.05), (2.25, 2.65, 2.25), 'void', shift=(0.3, 0.3)))
    # Front mask plate (only face texture; subtle light=12 so eyes pop cleanly in dark caves & night!)
    els.append(box((-2.15, -1.95, -2.28), (2.15, 2.55, -1.98), 'visor', light=13,
                   uv={'north': [0, 0, 16, 16], 'south': [0, 0, 16, 16]}))

    # 2. Pointed Cathedral Cowl Hood — angled cheek cowls tapering cleanly up to a swept-back Gothic peak!
    for s, tx, mt in ((1, hR, mR), (-1, hL, mL)):
        # Sculpted forward cheek cowl wall framing the recessed mask
        els.extend(chain(
            [(s * 2.15, -2.6, -1.95), (s * 2.85, 0.3, -2.15), (s * 2.35, 3.0, -1.75), (s * 0.45, 5.2, -0.35)],
            ws=(0.82, 0.72), h=4.8, tex=tx, up=(0, 0, -1), ext=0.28
        ))
        # Delicate tarnished-gold piping along the front cowl opening!
        els.extend(chain(
            [(s * 2.08, -2.5, -2.42), (s * 2.75, 0.3, -2.58), (s * 2.22, 2.95, -2.28), (0.0, 5.05, -1.25)],
            ws=(0.34, 0.30), h=0.36, tex=mt, up=(0, 0, -1), ext=0.22
        ))
        # Draped neck scarf / cowl collar connecting smoothly down to mantle
        els.append(seg((s * 2.35, -2.4, -1.2), (s * 0.65, -3.3, -1.8), 1.05, 1.15, tx, up=(0, 0, -1), ext=0.25))

    # Back cathedral hood tail sweeping cleanly up to peak and down behind the neck
    els.extend(chain(
        [(0.0, 5.35, -0.25), (0.0, 4.45, 2.55), (0.0, 1.65, 3.65), (0.0, -2.35, 3.05)],
        ws=(1.6, 4.6), h=1.05, tex='cloak' if variant != 'drd' else 'dread', up=(0, 0, 1), ext=0.30
    ))
    # Sculpted antique-gold crest fin along the cowl ridge
    els.extend(chain(
        [(0.0, 5.25, -1.10), (0.0, 6.20, 0.45), (0.0, 5.10, 2.45)],
        ws=(0.42, 0.32), h=0.72, tex=mR, up=(0, 1, 0), ext=0.20
    ))

    # 3. Twin Swept-Back Mythological Crescent Horns (3 connected tapered segments per side!)
    for s, mt in ((1, mR), (-1, mL)):
        tip_tex = 'diam' if (variant == 'div' or (variant == 'twi' and s > 0)) else 'crim'
        els.extend(chain(
            [(s * 2.15, 2.65, -0.65), (s * 4.25, 4.25, 0.25), (s * 5.20, 6.45, 1.45)],
            ws=(0.95, 0.52), h=(0.95, 0.52), tex=mt, up=(0, 0, 1), ext=0.22
        ))
        # Luminous crystal horn finial tip
        els.append(seg((s * 5.20, 6.45, 1.45), (s * 4.75, 8.25, 2.25), 0.46, 0.46, tip_tex, up=(0, 0, 1), ext=0.14, light=13))

    # 4. Small hovering zenith diamond crystal gently above the hood peak
    els.append(box((-0.68, 7.25, -0.68), (0.68, 8.61, 0.68), gem,
                   rot=((45.0, 0.0, 45.0), (0.0, 7.93, 0.0)), light=15))
    return els


def build_halo(variant: str) -> list[dict]:
    """Slender 16-segment true circular astronomical astrolabe wheel (dark tarnished bronze with subtle
    glowing cardinal runes & delicate clock hands — shattered in Dreadful!)."""
    els: list[dict] = []
    R_OUT = 7.4
    R_IN = 4.9

    # 16 connected outer ring chords forming a crisp true circle!
    for i in range(16):
        a0 = math.radians(i * 22.5)
        a1 = math.radians((i + 1) * 22.5)
        shatter = (variant == 'drd' and i in (2, 6, 11, 14))
        dr = 1.45 if shatter else 0.0
        p0 = (math.cos(a0) * (R_OUT + dr), math.sin(a0) * (R_OUT + dr), 0.0)
        p1 = (math.cos(a1) * (R_OUT + dr), math.sin(a1) * (R_OUT + dr), 0.0)
        if variant == 'twi':
            tx = 'metal' if (p0[0] + p1[0]) >= 0 else 'dread'
        elif variant == 'drd':
            tx = 'dread' if i % 2 == 0 else 'metal'
        else:
            tx = 'metal'
        # Outer ring stays light=0 so directional lighting makes it look like real antique brass!
        els.append(seg(p0, p1, 0.62, 0.56, tx, up=(0, 0, -1), ext=0.14, shift=(0.2 * i, 0.1)))

        # 4 major cardinal finial spears + glowing rune diamond (N/S/E/W)
        if i % 4 == 0:
            cdir = (math.cos(a0), math.sin(a0))
            in_p = (cdir[0] * (R_IN + 0.2), cdir[1] * (R_IN + 0.2), 0.0)
            out_p = (cdir[0] * (R_OUT + 2.15), cdir[1] * (R_OUT + 2.15), 0.0)
            els.append(seg(in_p, out_p, 0.42, 0.42, 'metal', up=(0, 0, -1), ext=0.1))
            gx, gy = cdir[0] * (R_OUT + 1.55), cdir[1] * (R_OUT + 1.55)
            ctex = 'vorn' if (i % 8 == 0) else ('diam' if variant != 'drd' else 'crim')
            els.append(box((gx - 0.55, gy - 0.55, -0.35), (gx + 0.55, gy + 0.55, 0.35), ctex,
                           rot=('z', i * 22.5 + 45, (gx, gy, 0.0)), light=15))
        elif i % 2 == 0:
            # Fine antique-bronze compass spoke connecting inner & outer rings
            cdir = (math.cos(a0), math.sin(a0))
            els.append(seg((cdir[0] * R_IN, cdir[1] * R_IN, 0.0),
                           (cdir[0] * (R_OUT - 0.1), cdir[1] * (R_OUT - 0.1), 0.0),
                           0.24, 0.24, 'plat' if variant == 'div' else 'metal', up=(0, 0, -1)))

    # 12 connected inner compass ring chords
    for i in range(12):
        a0 = math.radians(i * 30.0)
        a1 = math.radians((i + 1) * 30.0)
        p0 = (math.cos(a0) * R_IN, math.sin(a0) * R_IN, 0.0)
        p1 = (math.cos(a1) * R_IN, math.sin(a1) * R_IN, 0.0)
        t_in = 'plat' if variant == 'div' else ('crim' if variant == 'drd' else ('plat' if (p0[0] + p1[0]) >= 0 else 'dread'))
        els.append(seg(p0, p1, 0.34, 0.34, t_in, up=(0, 0, -1), ext=0.10))

    # Slender astrolabe clock hands (dark metal shaft + luminous crystal tips!)
    hand_tip = 'diam' if variant == 'div' else 'crim'
    els.append(seg((0.0, 0.0, -0.25), (3.4, 5.2, -0.25), 0.38, 0.28, 'metal', up=(0, 0, -1)))
    els.append(seg((3.4, 5.2, -0.25), (4.6, 7.0, -0.25), 0.28, 0.26, 'vorn' if variant != 'drd' else 'crim', up=(0, 0, -1), light=14))
    els.append(seg((0.0, 0.0, 0.25), (-3.8, 1.8, 0.25), 0.44, 0.28, 'metal', up=(0, 0, -1)))
    els.append(seg((-3.8, 1.8, 0.25), (-5.2, 2.5, 0.25), 0.30, 0.26, hand_tip, up=(0, 0, -1), light=14))
    return els


def build_wing(side: int, variant: str) -> list[dict]:
    """Sweeping Arched Seraphic-Mythological Wing extending CLEARLY OUTSIDE the astrolabe halo!
    FIXED handedness:
      side = +1 -> wingr (extends toward model +X = World's End's RIGHT side, +Z = back)
      side = -1 -> wingl (extends toward model -X = World's End's LEFT side, +Z = back)
    Built from a connected arched metallic wing-bone spine + 7 layered sculpted primary/secondary
    pinion feathers (alternating dark-shaded sculpted vanes & luminous stained-glass ribs)!
    """
    els: list[dict] = []
    # Twilight: right wing (side=+1) is Divine, left wing (side=-1) is Dreadful!
    is_dread = (variant == 'drd') or (variant == 'twi' and side < 0)

    bone_tex = 'dread' if is_dread else 'metal'
    vane_tex = 'dread' if is_dread else 'plat'
    glow_tex = 'crim' if is_dread else 'diam'
    rib_tex  = 'crim' if is_dread else 'vorn'

    # 1. Connected sweeping upper wing-bone arch curving UP, OUTWARD (side * X), and gently BACK (+Z)!
    arch = [
        (0.0, 0.0, 0.0),
        (side * 4.2, 4.4, 1.6),
        (side * 9.8, 6.8, 3.6),
        (side * 15.6, 5.4, 5.4),
        (side * 19.4, 1.8, 6.8),
    ]
    els.extend(chain(arch, ws=(1.15, 0.45), h=(0.95, 0.42), tex=bone_tex, up=(0, 1, 0), ext=0.25))
    # Sculpted ornate shoulder clasp jewel at root (0,0,0)
    els.append(box((-0.9, -0.9, -0.55), (0.9, 0.9, 0.55), 'crim' if is_dread else 'metal',
                   rot=('z', 45, (0.0, 0.0, 0.0)), light=6 if is_dread else 0))

    # 2. 7 Primary & Secondary Layered Pinions fanning gracefully DOWNWARD & OUTWARD from the arch!
    # Every feather roots DIRECTLY on the curved arch -> ZERO floating chaos, huge clean silhouette!
    feathers = [
        # (arch_root, tip_offset_from_root, width, is_crystal_glow)
        ((side * 18.8, 2.2, 6.6), (side * 5.2, -5.8, 1.8), 1.55, True),    # Outer soaring tip pinion
        ((side * 16.0, 5.0, 5.5), (side * 5.6, -9.2, 2.0), 1.85, False),   # Long primary #1
        ((side * 13.0, 6.1, 4.5), (side * 4.8, -11.4, 1.8), 2.05, True),   # Long primary #2 (stained glass!)
        ((side * 10.0, 6.6, 3.6), (side * 3.8, -12.6, 1.6), 2.10, False),  # Primary #3
        ((side * 7.2, 5.8, 2.7),  (side * 2.8, -11.8, 1.3), 1.95, False),  # Secondary #1
        ((side * 4.6, 4.5, 1.8),  (side * 1.9, -10.2, 1.0), 1.75, True),   # Secondary #2
        ((side * 2.3, 2.4, 0.9),  (side * 1.2, -8.0, 0.7),  1.50, False),  # Inner covert
    ]
    for idx, (root, off, width, is_glow) in enumerate(feathers):
        tip = (root[0] + off[0], root[1] + off[1], root[2] + off[2])
        if is_glow:
            # Dark-framed stained-glass crystal pinion (glows softly!)
            els.extend(tapered_feather(root, tip, width, 0.36, glow_tex, up=(0, 0, -1), light=13))
        else:
            # Sculpted platinum/obsidian feather vane (light=0 -> rich directional shadows!)
            els.extend(tapered_feather(root, tip, width, 0.44, vane_tex, up=(0, 0, -1), light=0))
            # Delicate glowing filigree quill rib down the feather's center
            mid_tip = (root[0] + off[0] * 0.74, root[1] + off[1] * 0.74, root[2] + off[2] * 0.74 - 0.18)
            els.append(seg((root[0], root[1], root[2] - 0.18), mid_tip, 0.24, 0.22,
                           rib_tex if idx == 3 else 'metal', up=(0, 0, -1), light=13 if idx == 3 else 0))
    return els


def build_arm_scythe(variant: str) -> list[dict]:
    """Right draped bell-sleeve + gauntlet holding a 100% MATHEMATICALLY CONNECTED Curved Pendulum Chrono-Scythe!
    Every single segment (pendulum finial -> haft -> bolster crown -> 6-segment curved crescent blade)
    is chained point-to-point with rigkit.seg()/chain() so ZERO parts ever float or disconnect!
    Positioned cleanly outward (+X = World's End's right) away from his face and torso.
    """
    els: list[dict] = []
    t_slv = 'cloth' if variant != 'drd' else 'dread'
    t_arm = 'plat' if variant != 'drd' else 'dread'
    trim  = 'metal'
    blade_edge = 'diam' if variant != 'drd' else 'crim'
    gem = 'vorn' if variant != 'drd' else 'crim'

    # 1. Draped bell-sleeve flowing from shoulder (0, 0.8, 0) down to forearm & dark armored gauntlet grip
    P_SHOULDER = (0.0, 0.8, 0.2)
    P_ELBOW    = (1.6, -2.6, -0.4)
    P_GRIP     = (3.0, -5.2, -1.6)
    els.append(seg(P_SHOULDER, P_ELBOW, 2.35, 2.35, t_slv, up=(0, 0, -1), ext=0.35))
    els.append(seg(P_ELBOW, (2.4, -4.1, -1.1), 2.75, 2.45, 'hem', up=(0, 0, -1), ext=0.20))
    # Armored cuff & closed gauntlet fist clasping the scythe haft directly at P_GRIP!
    els.append(seg((2.2, -3.9, -1.0), P_GRIP, 1.55, 1.55, t_arm, up=(0, 0, -1), ext=0.22))
    els.append(box((P_GRIP[0] - 0.95, P_GRIP[1] - 0.95, P_GRIP[2] - 0.95),
                   (P_GRIP[0] + 0.95, P_GRIP[1] + 0.95, P_GRIP[2] + 0.95), trim, shift=(0.3, 0.3)))

    # 2. Long Slender Scythe Haft passing DIRECTLY through P_GRIP (3.0, -5.2, -1.6)
    # Direction vector along haft: upward (+Y), slightly outward (+X), gently forward (-Z)
    P_BOT = (1.6, -15.4, 0.2)
    P_TOP = (4.8, 8.2, -3.8)
    els.append(seg(P_BOT, P_TOP, 0.72, 0.72, 'dread' if variant != 'div' else trim, up=(0, 0, -1), ext=0.1))
    # Antique-gold grip rings flanking the hand
    els.append(seg((2.75, -7.0, -1.3), (3.25, -3.4, -1.9), 0.92, 0.92, trim, up=(0, 0, -1)))

    # 3. Connected Pendulum Finial attached DIRECTLY to P_BOT (ZERO detached gem on the ground!)
    P_FIN_MID = (1.42, -16.8, 0.42)
    P_FIN_TIP = (1.22, -18.2, 0.65)
    els.append(seg(P_BOT, P_FIN_MID, 1.15, 1.15, trim, up=(0, 0, -1), ext=0.18))
    els.append(seg(P_FIN_MID, P_FIN_TIP, 0.85, 0.85, gem, up=(0, 0, -1), ext=0.12, light=14))

    # 4. Connected Ornate Clockwork Bolster & Vorn Socket DIRECTLY at P_TOP
    P_NECK = (5.4, 9.6, -4.4)
    els.append(seg((4.55, 6.8, -3.5), P_NECK, 1.35, 1.35, trim, up=(0, 0, -1), ext=0.18))
    els.append(box((P_TOP[0] - 0.85, P_TOP[1] - 0.85, P_TOP[2] - 0.85),
                   (P_TOP[0] + 0.85, P_TOP[1] + 0.85, P_TOP[2] + 0.85), gem,
                   rot=((0.0, 0.0, 45.0), P_TOP), light=15))

    # 5. Seamless 6-Segment Curved Crescent Scythe Blade arching OUTWARD (+X) & FORWARD (-Z) from P_NECK!
    # Spine curve (tarnished antique bronze, light=0 -> sculpted dark metal back!)
    spine = [
        P_NECK,
        (7.4, 11.4, -6.2),
        (9.6, 11.8, -8.8),
        (11.4, 10.8, -11.6),
        (12.4, 8.6, -13.8),
        (12.2, 5.8, -15.2),
        (10.8, 3.2, -15.4),
    ]
    els.extend(chain(spine, ws=(0.78, 0.28), h=(0.95, 0.34), tex=trim, up=(0, 1, 0), ext=0.28, light=0))

    # Inner razor crystal cutting edge hugging the exact underside of the crescent spine (glowing edge!)
    edge = [
        (5.5, 8.4, -4.6),
        (7.2, 9.8, -6.5),
        (9.1, 10.1, -9.0),
        (10.7, 9.3, -11.4),
        (11.5, 7.6, -13.4),
        (11.5, 5.3, -14.7),
        (10.8, 3.2, -15.4),
    ]
    els.extend(chain(edge, ws=(0.36, 0.20), h=(1.75, 0.45), tex=blade_edge, up=(0, 1, 0), ext=0.30, light=14))

    # Small curved counter-quill spur behind the bolster (balances the scythe silhouette!)
    els.extend(chain(
        [P_NECK, (3.6, 10.8, -2.8), (2.2, 10.2, -1.6)],
        ws=(0.55, 0.26), h=(0.62, 0.26), tex=trim, up=(0, 1, 0), ext=0.18
    ))
    return els


def build_arm_hourglass(variant: str) -> list[dict]:
    """Left draped bell-sleeve + open-palm gauntlet cradling a REFINED, DELICATE LANTERN-SIZED Astral Hourglass!
    Roughly half the bulk of the old crate — intricate dark-gold filigree cage, translucent diamond glass
    cones, luminous pouring emerald/crimson sand, and a whisper-thin tilted astrolabe ring!
    """
    els: list[dict] = []
    t_slv = 'cloth' if variant == 'div' else 'dread'
    t_arm = 'plat' if variant == 'div' else 'dread'
    trim  = 'metal'
    sand  = 'vorn' if variant != 'drd' else 'crim'
    glass = 'diam' if variant != 'drd' else 'crim'

    # 1. Draped bell-sleeve flowing from shoulder (0, 0.8, 0.2) down & forward to open palm
    P_SHOULDER = (0.0, 0.8, 0.2)
    P_ELBOW    = (-1.5, -2.4, -0.5)
    P_PALM     = (-2.2, -3.6, -2.8)
    els.append(seg(P_SHOULDER, P_ELBOW, 2.35, 2.35, t_slv, up=(0, 0, -1), ext=0.35))
    els.append(seg(P_ELBOW, (-1.85, -3.1, -1.8), 2.65, 2.35, 'hem' if variant == 'div' else 'dread', up=(0, 0, -1), ext=0.22))
    els.append(seg((-1.75, -3.0, -1.6), P_PALM, 1.45, 1.35, t_arm, up=(0, 1, 0), ext=0.22))

    # 2. Refined Delicate Lantern-Sized Astral Hourglass hovering gracefully just above the palm!
    # Center: (-2.4, -0.4, -4.4) — total height ~4.6 units, width ~2.5 units (sleek & jewel-like!)
    hx, hy, hz = -2.4, -0.4, -4.4
    tilt = ((8.0, 0.0, 12.0), (hx, hy, hz))
    # Sculpted antique-gold top & bottom lantern caps (light=0 -> metallic shading!)
    els.append(box((hx - 1.45, hy + 1.95, hz - 1.45), (hx + 1.45, hy + 2.42, hz + 1.45), trim, rot=tilt))
    els.append(box((hx - 0.95, hy + 2.40, hz - 0.95), (hx + 0.95, hy + 2.85, hz + 0.95), trim, rot=tilt))
    els.append(box((hx - 1.45, hy - 2.42, hz - 1.45), (hx + 1.45, hy - 1.95, hz + 1.45), trim, rot=tilt))
    els.append(box((hx - 0.95, hy - 2.85, hz - 0.95), (hx + 0.95, hy - 2.40, hz + 0.95), trim, rot=tilt))
    # 4 ultra-slender bronze corner spindles (0.28 wide -> delicate filigree!)
    for sx in (-1.18, 1.18):
        for sz in (-1.18, 1.18):
            els.append(box((hx + sx - 0.14, hy - 2.02, hz + sz - 0.14),
                           (hx + sx + 0.14, hy + 2.02, hz + sz + 0.14), trim, rot=tilt))
    # Twin tapered crystal glass bulbs (upper & lower cones narrowing to waist!)
    els.append(box((hx - 1.05, hy + 0.72, hz - 1.05), (hx + 1.05, hy + 1.92, hz + 1.05), glass, rot=tilt, light=11))
    els.append(box((hx - 0.58, hy + 0.12, hz - 0.58), (hx + 0.58, hy + 0.76, hz + 0.58), glass, rot=tilt, light=12))
    els.append(box((hx - 0.58, hy - 0.76, hz - 0.58), (hx + 0.58, hy - 0.12, hz + 0.58), glass, rot=tilt, light=12))
    els.append(box((hx - 1.05, hy - 1.92, hz - 1.05), (hx + 1.05, hy - 0.72, hz + 1.05), glass, rot=tilt, light=11))
    # Luminous pouring time-sand filament + glowing lower sand mound
    els.append(box((hx - 0.18, hy - 1.75, hz - 0.18), (hx + 0.18, hy + 1.45, hz + 0.18), sand, rot=tilt, light=15))
    els.append(box((hx - 0.68, hy - 1.85, hz - 0.68), (hx + 0.68, hy - 1.25, hz + 0.68), sand, rot=tilt, light=15))

    # Ultra-slender 10-segment tilted celestial astrolabe ring orbiting the hourglass waist!
    R_RING = 2.35
    ring_pts = []
    for i in range(11):
        a = math.radians(i * 36.0)
        rx = math.cos(a) * R_RING
        rz = math.sin(a) * R_RING
        ry = math.sin(a) * 0.65 + math.cos(a) * 0.35
        ring_pts.append((hx + rx, hy + ry, hz + rz))
    els.extend(chain(ring_pts, ws=0.18, h=0.22, tex=glass, up=(0, 1, 0), ext=0.08, light=14))
    return els


def build_doll(gold_only: bool = False) -> list[dict]:
    """Cute sculpted chibi World's End keepsake doll matching the redesigned silhouette."""
    t_body = 'metal' if gold_only else 'cloth'
    t_trim = 'metal'
    t_gem  = 'metal' if gold_only else 'diam'
    t_vis  = 'metal' if gold_only else 'visor'
    els = [
        box((-2.2, -7.2, -1.6), (2.2, -1.8, 1.6), t_body),
        box((-2.6, -2.0, -2.2), (2.6, 3.2, 2.4), t_body),
        box((-2.1, -1.4, -2.42), (2.1, 2.5, -2.1), t_vis, light=13, uv={'north': [0, 0, 16, 16]}),
        # Cute angled horns
        *chain([(1.8, 2.8, -0.4), (3.6, 5.2, 0.8)], ws=(0.7, 0.4), h=0.6, tex=t_trim, up=(0, 0, 1), ext=0.12),
        *chain([(-1.8, 2.8, -0.4), (-3.6, 5.2, 0.8)], ws=(0.7, 0.4), h=0.6, tex=t_trim, up=(0, 0, 1), ext=0.12),
        # Mini arched wings
        *tapered_feather((2.0, -2.0, 1.6), (6.6, -0.6, 3.2), 1.6, 0.4, t_gem, light=12),
        *tapered_feather((-2.0, -2.0, 1.6), (-6.6, -0.6, 3.2), 1.6, 0.4, t_gem, light=12),
        # Mini halo arc
        *chain([(-4.0, 2.4, 3.2), (-2.4, 4.6, 3.2), (0.0, 5.4, 3.2), (2.4, 4.6, 3.2), (4.0, 2.4, 3.2)],
               ws=0.45, h=0.45, tex=t_trim, up=(0, 0, -1), ext=0.12),
    ]
    return els


def build_forge_orb() -> list[dict]:
    """Luminous faceted convergence orb for Phase 1 of the Ground Forge ritual."""
    return [
        box((-3.2, -3.2, -3.2), (3.2, 3.2, 3.2), 'diam', light=15),
        box((-4.2, -4.2, -4.2), (4.2, 4.2, 4.2), 'metal', rot=((45.0, 45.0, 0.0), (0.0, 0.0, 0.0)), light=13),
        box((-3.8, -3.8, -3.8), (3.8, 3.8, 3.8), 'vorn', rot=((0.0, 45.0, 45.0), (0.0, 0.0, 0.0)), light=15),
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

    # 1. Generate 64x64 pixel-art material textures + all 7 sculpted parts + 4 head expressions for all 8 palettes
    for idx, (pkey, pal) in enumerate(PALETTES.items()):
        var = pal['variant']
        seed_base = 1000 + idx * 97
        t_names: dict[str, str] = {}

        # Woven cloth folds (base cowl/robe, embroidered stole/cuff hem, deep inner cloak)
        is_sh = (pkey == 'sh')
        (tex_we / f'we_cloth_{pkey}.png').write_bytes(tex_cloth_folds(*pal['cloth'], pal['trim'], seed_base + 1, False, is_sh))
        t_names['cloth'] = f'bm:item/we/we_cloth_{pkey}'
        (tex_we / f'we_hem_{pkey}.png').write_bytes(tex_cloth_folds(*pal['cloth'], pal['trim'], seed_base + 2, True, is_sh))
        t_names['hem'] = f'bm:item/we/we_hem_{pkey}'
        (tex_we / f'we_cloak_{pkey}.png').write_bytes(tex_cloth_folds(*pal['cloak'], pal['trim'], seed_base + 3, False, is_sh))
        t_names['cloak'] = f'bm:item/we/we_cloak_{pkey}'
        n_tex += 3

        # Hammered antique metals & dark dread plate
        for s_off, slot in enumerate(('metal', 'plat', 'dread')):
            tn = f'we_{slot}_{pkey}'
            (tex_we / f'{tn}.png').write_bytes(tex_metal(*pal[slot], seed_base + 10 + s_off))
            t_names[slot] = f'bm:item/we/{tn}'
            n_tex += 1

        # Starry midnight void backing
        tn_v = f'we_void_{pkey}'
        (tex_we / f'{tn_v}.png').write_bytes(tex_void_stars(pal['visor_bg'], pal['dread'][0], pal['eye_l'], pal['trim'], seed_base + 20))
        t_names['void'] = f'bm:item/we/{tn_v}'
        n_tex += 1

        # Dark-framed faceted crystal shards (diamond, crimson, vorn)
        for s_off, slot in enumerate(('diam', 'crim', 'vorn')):
            tn = f'we_{slot}_{pkey}'
            (tex_we / f'{tn}.png').write_bytes(tex_crystal_framed(*pal[slot], seed_base + 30 + s_off))
            t_names[slot] = f'bm:item/we/{tn}'
            n_tex += 1

        # Ornate astrolabe chest dial
        tn_clk = f'we_clock_{pkey}'
        (tex_we / f'{tn_clk}.png').write_bytes(tex_clock_dial(pal['trim'], pal['eye_l'], pal['visor_bg'], pal['rune']))
        t_names['clock'] = f'bm:item/we/{tn_clk}'
        n_tex += 1

        # 4 expressive mask face textures (calm, blink, happy, fierce)
        visor_tex_by_expr: dict[str, str] = {}
        for expr in ('calm', 'blink', 'happy', 'fierce'):
            sfx = '' if expr == 'calm' else f'_{expr}'
            tn_vis = f'we_visor_{pkey}{sfx}'
            (tex_we / f'{tn_vis}.png').write_bytes(
                tex_mask_face(pal['visor_bg'], pal['eye_l'], pal['eye_r'], pal['trim'], pal['rune'], pal['dread_face'], expr)
            )
            visor_tex_by_expr[expr] = f'bm:item/we/{tn_vis}'
            n_tex += 1
        t_names['visor'] = visor_tex_by_expr['calm']

        # Export all 7 sculpted parts (NOTE: wingr uses side=+1 -> +X model = World's End's RIGHT; wingl uses side=-1 -> -X model = LEFT!)
        save_model(f'we_body_{pkey}',  t_names, build_body(var))
        save_model(f'we_halo_{pkey}',  t_names, build_halo(var))
        save_model(f'we_wingr_{pkey}', t_names, build_wing(+1, var))
        save_model(f'we_wingl_{pkey}', t_names, build_wing(-1, var))
        save_model(f'we_armr_{pkey}',  t_names, build_arm_scythe(var))
        save_model(f'we_arml_{pkey}',  t_names, build_arm_hourglass(var))

        # Head + 3 expression variants (blink, happy, fierce)
        head_els = build_head(var)
        for expr in ('calm', 'blink', 'happy', 'fierce'):
            sfx = '' if expr == 'calm' else f'_{expr}'
            hm = dict(t_names)
            hm['visor'] = visor_tex_by_expr[expr]
            save_model(f'we_head_{pkey}{sfx}', hm, head_els)

    # 2. Chibi Dolls & Forge Orb
    div_t = {
        'cloth': 'bm:item/we/we_cloth_div', 'hem': 'bm:item/we/we_hem_div', 'cloak': 'bm:item/we/we_cloak_div',
        'metal': 'bm:item/we/we_metal_div', 'plat': 'bm:item/we/we_plat_div', 'dread': 'bm:item/we/we_dread_div',
        'void':  'bm:item/we/we_void_div',  'diam': 'bm:item/we/we_diam_div', 'vorn': 'bm:item/we/we_vorn_div',
        'visor': 'bm:item/we/we_visor_div',
    }
    save_model('we_doll', div_t, build_doll(False))
    save_model('we_gold_doll', div_t, build_doll(True))
    save_model('we_forge_orb', div_t, build_forge_orb())

    # 3. Crisp flat 16x16 2D item sprites (Chronometer & Holy Essence)
    (tex_item / 'we_chronometer.png').write_bytes(build_chronometer_sprite())
    (tex_item / 'holy_essence.png').write_bytes(build_holy_essence_sprite())
    n_tex += 2
    for name in ('we_chronometer', 'holy_essence'):
        m = {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'bm:item/{name}'}}
        (mdl_dir / f'{name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        it = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}
        (itm_dir / f'{name}.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
        n_mdl += 1

    # 4. Crisp 32x32 GUI/HUD head portraits (World's End + The Vorn Suit!)
    (head_dir / 'worldsend.png').write_bytes(build_head_icon_32())
    (head_dir / 'vornsuit.png').write_bytes(build_vornsuit_head_icon_32())
    n_tex += 2

    return {'textures': n_tex, 'models': n_mdl}


if __name__ == '__main__':
    import sys as _sys
    rp = pathlib.Path(_sys.argv[1]) if len(_sys.argv) > 1 else pathlib.Path('rp_out')
    ma = pathlib.Path(_sys.argv[2]) if len(_sys.argv) > 2 else pathlib.Path('mod_assets')
    stats = generate_all(rp, ma)
    print(f"World's End 8.2u art generated: {stats}")
