"""
8.3e: CHOMPING PIPSHARK — Mythical Follower #82 Art Asset Generator.

Wishiwashi-inspired good/adorable schooling counterpart to the Chomping Sawshark
(requires Sawtooth Token `tok_saw` in inventory or Rat Pack — NEVER consumed!):
  - SOLO FORM (cute tiny deep-sea baby shark + 2 orbiting luminous minnows):
      ps_body_<pal>, ps_head_<pal>[_blink|_happy], ps_tail_<pal>, ps_fins_<pal>,
      ps_flankl_<pal>, ps_flankr_<pal>
  - SCHOOL FORM (MASSIVE Abyssal School Leviathan assembled from dozens of glowing fish!):
      ps_sbody_<pal>, ps_shead_<pal>, ps_stail_<pal>, ps_sfins_<pal>,
      ps_sflankl_<pal>, ps_sflankr_<pal>

6 palettes:
  std = Reef Cerulean (deep sea cerulean, luminous aqua chevrons, pearl belly, golden-cyan eyes)
  sh  = Abyssal Opal (Shiny: pearlescent coral-rose, moonlight white, magenta-gold bioluminescence)
  c1  = Crimson Coral (reef crimson, warm sunset fin tips, cream belly)
  c2  = Midnight Biolume (abyssal indigo-navy, electric neon cyan-violet glow)
  c3  = Golden Koi (royal gold, calico pearl white, vermilion fins)
  c4  = Glacier Orca (obsidian-slate, snow white, glacial ice-blue glow)

Plus:
  - 32x32 portrait icon (pipshark.png) for Party HUD & Follower Dex
  - 16x16 flat pixel-art summon item (pipshark_tooth.png)
  - Chibi Doll (ps_doll) & Golden Doll (ps_gold_doll)
"""
from __future__ import annotations
import json, math, struct, zlib
from pathlib import Path


def _png_chunk(tag: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)


def write_png(path: Path, w: int, h: int, rgba_rows):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = bytearray()
    for row in rgba_rows:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r & 255, g & 255, b & 255, a & 255))
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    data = b"\x89PNG\r\n\x1a\n" + _png_chunk(b"IHDR", ihdr) + _png_chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + _png_chunk(b"IEND", b"")
    path.write_bytes(data)


def rgba(h: int, a: int = 255):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


def shade(col, f: float):
    return (max(0, min(255, int(col[0] * f))), max(0, min(255, int(col[1] * f))), max(0, min(255, int(col[2] * f))), col[3])


PALETTES = {
    "std": dict(
        top_dark=0x164E78, top_mid=0x2680B2, top_hi=0x4CB4DF,
        belly=0xEAF6FA, belly_sh=0xC2DCE8,
        fin_dark=0x185B86, fin_tip=0x5EE8F5,
        glow=0x5CF6FF, glow_hi=0xD8FFFF,
        eye_dark=0x0E2440, eye_glow=0x7CFFFF,
        tooth=0xF6FCFF, mouth=0x1E2842, blush=0xFF8AA8,
    ),
    "sh": dict(
        # Cosmic Nebula Koi (Shiny!) — starry velvet-obsidian & nebula-violet dorsal scales, blazing molten-gold & rose-crimson fins, stardust gold eyes!
        top_dark=0x160C30, top_mid=0x321A66, top_hi=0x6A3AB8,
        belly=0xFFF8EE, belly_sh=0xE2CEE6,
        fin_dark=0xB82856, fin_tip=0xFFE074,
        glow=0xFFE86C, glow_hi=0xFFFFFF,
        eye_dark=0x220C3A, eye_glow=0x76F8FF,
        tooth=0xFFFDF8, mouth=0x260E34, blush=0xFF7CA8,
    ),
    "c1": dict(
        top_dark=0x8C222C, top_mid=0xD64246, top_hi=0xFA7E5E,
        belly=0xFFF4EA, belly_sh=0xE2C8B6,
        fin_dark=0xA42E34, fin_tip=0xFFB668,
        glow=0xFFCA5C, glow_hi=0xFFF2BC,
        eye_dark=0x381018, eye_glow=0xFFE074,
        tooth=0xFFFDF6, mouth=0x441620, blush=0xFF8696,
    ),
    "c2": dict(
        top_dark=0x121A48, top_mid=0x263480, top_hi=0x4B62C2,
        belly=0xCBD8F8, belly_sh=0x9AB0DC,
        fin_dark=0x1E2A68, fin_tip=0xA268FF,
        glow=0x78E8FF, glow_hi=0xE6C8FF,
        eye_dark=0x0A1030, eye_glow=0x9EF4FF,
        tooth=0xEEF6FF, mouth=0x141838, blush=0xC678FF,
    ),
    "c3": dict(
        top_dark=0xA46214, top_mid=0xE49E28, top_hi=0xFFD060,
        belly=0xFFFBF0, belly_sh=0xE6D8B8,
        fin_dark=0xC84624, fin_tip=0xFF8A44,
        glow=0xFFF084, glow_hi=0xFFFFDE,
        eye_dark=0x3A2008, eye_glow=0xFFEE74,
        tooth=0xFFFFF8, mouth=0x522614, blush=0xFF8C74,
    ),
    "c4": dict(
        top_dark=0x182230, top_mid=0x2E3E52, top_hi=0x546E8A,
        belly=0xF2F8FC, belly_sh=0xC8D8E6,
        fin_dark=0x1E2C3E, fin_tip=0x82E4FF,
        glow=0x82EEFF, glow_hi=0xE8FCFF,
        eye_dark=0x0B1420, eye_glow=0x92F2FF,
        tooth=0xF8FDFF, mouth=0x1B2638, blush=0x90C8F8,
    ),
}


def make_atlas(pal: dict, expr: str = "calm"):
    """
    64x64 procedural pixel-art atlas:
      [ 0..15,  0..15] Cute Solo Face (front snout, wide ocean eyes, tiny smile/teeth)
      [16..31,  0..15] Shark Dorsal Scales (layered diamond fish scales + shading)
      [32..47,  0..15] Pearl Underbelly + soft gill ribbing
      [48..63,  0..15] Fin Membrane (dark base -> luminous fin tip streaks)
      [ 0..15, 16..31] Bioluminescent Glow Tile (glowing aqua stripes / fish cores)
      [16..31, 16..31] Schooling Fish Silhouette Cluster (overlapping spectral minnow scales!)
      [32..47, 16..31] Leviathan Jaw / Teeth / Mouth interior
      [48..63, 16..31] Glowing Leviathan Eye Plate
    """
    W, H = 64, 64
    img = [[rgba(pal["top_mid"]) for _ in range(W)] for _ in range(H)]

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(x, y, c)

    td = rgba(pal["top_dark"])
    tm = rgba(pal["top_mid"])
    th = rgba(pal["top_hi"])
    bel = rgba(pal["belly"])
    bsh = rgba(pal["belly_sh"])
    fd = rgba(pal["fin_dark"])
    ft = rgba(pal["fin_tip"])
    gl = rgba(pal["glow"])
    gh = rgba(pal["glow_hi"])
    ed = rgba(pal["eye_dark"])
    eg = rgba(pal["eye_glow"])
    tooth = rgba(pal["tooth"])
    mouth = rgba(pal["mouth"])
    blush = rgba(pal["blush"])

    # [0..15, 0..15] Solo Face Front
    for y in range(16):
        for x in range(16):
            if y < 9:
                c = td if y < 2 else (th if y in (3, 4) and 3 <= x <= 12 else tm)
            elif y == 9:
                c = th if (x % 2 == 0) else bel
            else:
                c = bsh if y >= 14 else bel
            put(x, y, c)
    # Cute cheeks
    rect(1, 9, 3, 11, blush)
    rect(13, 9, 15, 11, blush)
    # Expressive eyes
    if expr == "blink":
        rect(2, 7, 6, 8, ed)
        rect(10, 7, 14, 8, ed)
    elif expr == "happy":
        for bx in (2, 10):
            put(bx, 7, ed); put(bx + 1, 6, ed); put(bx + 2, 6, ed); put(bx + 3, 7, ed)
    else:
        for bx in (2, 10):
            rect(bx, 5, bx + 4, 9, ed)
            rect(bx + 1, 6, bx + 3, 8, eg)
            put(bx + 1, 5, gh)
            put(bx + 2, 8, gl)
    # Adorable tiny toothy grin!
    rect(4, 11, 12, 13, mouth)
    for tx in (5, 7, 9, 11):
        put(tx, 11, tooth)
    put(6, 12, tooth); put(10, 12, tooth)

    # [16..31, 0..15] Layered Shark Scales
    for y in range(16):
        for x in range(16):
            sc = ((x + (y // 2) * 2) % 4 == 0) or (y % 3 == 0 and (x + y) % 2 == 0)
            c = td if y < 3 else (th if sc and y > 5 else (shade(tm, 0.92) if (x + y) % 3 == 0 else tm))
            put(16 + x, y, c)
    # Subtle glowing lateral dots
    for gx in (19, 23, 27):
        put(gx, 9, gl); put(gx + 1, 9, gh)

    # [32..47, 0..15] Pearl Belly + Gill Slits
    for y in range(16):
        for x in range(16):
            c = bsh if (y < 2 or y > 13 or (x % 5 == 0 and 4 <= y <= 11)) else bel
            put(32 + x, y, c)
    for gx in (35, 38, 41):
        for gy in range(4, 10):
            put(gx, gy, shade(td, 0.85))

    # [48..63, 0..15] Fin Membrane (ribbed streaks fading to glowing tip)
    for y in range(16):
        for x in range(16):
            t = y / 15.0
            base = ft if y < 4 else (th if y < 9 else fd)
            if x % 3 == 0:
                base = shade(base, 0.85)
            put(48 + x, y, base)

    # [0..15, 16..31] Bioluminescent Glow Tile
    for y in range(16):
        for x in range(16):
            dist = abs(x - 7.5) + abs(y - 7.5)
            c = gh if dist < 4.5 else (gl if dist < 9.5 else th)
            put(x, 16 + y, c)

    # [16..31, 16..31] Schooling Fish Cluster Pattern (dense overlapping fish silhouettes!)
    for y in range(16):
        for x in range(16):
            # Alternating glowing mini-fish bodies across dark ocean currents
            fish_band = (y % 4)
            fx = (x + (y // 4) * 5) % 8
            if fish_band in (1, 2) and 1 <= fx <= 5:
                c = gh if fx == 2 and fish_band == 1 else (gl if fx <= 4 else th)
            elif fish_band == 1 and fx == 6:
                c = ft
            else:
                c = td if (x + y) % 2 == 0 else shade(tm, 0.82)
            put(16 + x, 16 + y, c)

    # [32..47, 16..31] Leviathan Saw-Teeth & Mouth Interior
    for y in range(16):
        for x in range(16):
            if y < 5:
                c = tooth if (x % 3 != 0) else mouth
            elif y >= 11:
                c = tooth if ((x + 1) % 3 != 0) else mouth
            else:
                c = shade(mouth, 0.82) if (x + y) % 2 == 0 else mouth
            put(32 + x, 16 + y, c)

    # [48..63, 16..31] Fierce Glowing Leviathan Eye Plate
    rect(48, 16, 64, 32, td)
    rect(50, 19, 62, 29, ed)
    rect(52, 21, 60, 27, gl)
    rect(54, 22, 58, 25, gh)
    put(53, 21, gh); put(59, 26, eg)

    return img


def uv_tile(tx, ty):
    """Atlas tile index (0..3, 0..3) -> 16-unit MC UV rectangle."""
    u0, v0 = tx * 4, ty * 4
    return [u0, v0, u0 + 4, v0 + 4]


def box(f, t, tile=(1, 0), rot=None, emit=0, front_tile=None):
    for v in f + t:
        if v < -16.0 or v > 32.0:
            raise ValueError(f"Element out of [-16, 32] bounds: from={f} to={t}")
    u = uv_tile(*tile)
    faces = {k: {"uv": u, "texture": "#0"} for k in ("north", "south", "east", "west", "up", "down")}
    if front_tile is not None:
        faces["north"] = {"uv": uv_tile(*front_tile), "texture": "#0"}
    el = {"from": [round(x, 3) for x in f], "to": [round(x, 3) for x in t], "faces": faces}
    if rot:
        el["rotation"] = rot
    if emit > 0:
        el["light_emission"] = emit
    return el


def model_json(tex_name: str, elements: list) -> dict:
    return {
        "textures": {"0": f"bm:item/{tex_name}", "particle": f"bm:item/{tex_name}"},
        "elements": elements,
    }


def item_ref(model_id: str) -> dict:
    return {"model": {"type": "minecraft:model", "model": f"bm:item/{model_id}"}}


# ----------------------------------------------------------------------------
# SOLO FORM PARTS (Adorable Tiny Baby Pipshark + 2 Minnows!)
# Facing -Z (north = front). Pivot around [8, 8, 8].
# ----------------------------------------------------------------------------
def solo_body():
    return [
        # Plump torpedo torso
        box([5.0, 5.5, 5.0], [11.0, 10.5, 13.0], tile=(1, 0)),
        # Soft pearl belly
        box([5.4, 4.6, 5.4], [10.6, 6.2, 12.6], tile=(2, 0)),
        # Cute little stubby dorsal fin
        box([7.3, 10.2, 7.2], [8.7, 13.6, 10.6], tile=(3, 0), rot={"origin": [8, 10.2, 9], "axis": "x", "angle": -22.5}),
        # Luminous aqua side chevrons (tiny emissive stripes!)
        box([4.7, 7.6, 7.2], [5.1, 8.6, 11.2], tile=(0, 1), emit=14),
        box([10.9, 7.6, 7.2], [11.3, 8.6, 11.2], tile=(0, 1), emit=14),
    ]


def solo_head():
    return [
        # Cute big round baby shark head!
        box([4.3, 5.0, 1.0], [11.7, 11.4, 8.6], tile=(1, 0), front_tile=(0, 0)),
        # Stubby rounded snout nose
        box([5.2, 6.4, -0.4], [10.8, 10.4, 1.6], tile=(1, 0), front_tile=(0, 0)),
        # Soft chin
        box([5.0, 4.4, 1.4], [11.0, 5.6, 8.0], tile=(2, 0)),
        # Tiny glowing forehead dot
        box([7.2, 10.8, 2.2], [8.8, 11.6, 3.8], tile=(0, 1), emit=14),
    ]


def solo_tail():
    return [
        # Tail stalk
        box([6.4, 6.5, 6.5], [9.6, 9.6, 11.2], tile=(1, 0)),
        # Upper crescent tail lobe
        box([7.3, 7.8, 10.2], [8.7, 13.2, 13.8], tile=(3, 0), rot={"origin": [8, 8.5, 10.5], "axis": "x", "angle": -22.5}),
        # Lower crescent tail lobe
        box([7.3, 3.8, 10.0], [8.7, 8.2, 13.0], tile=(3, 0), rot={"origin": [8, 7.5, 10.5], "axis": "x", "angle": 22.5}),
    ]


def solo_fins():
    return [
        # Left pectoral fin
        box([10.4, 5.4, 6.6], [15.4, 6.8, 10.6], tile=(3, 0), rot={"origin": [10.6, 6.2, 8.4], "axis": "z", "angle": -22.5}),
        # Right pectoral fin
        box([0.6, 5.4, 6.6], [5.6, 6.8, 10.6], tile=(3, 0), rot={"origin": [5.4, 6.2, 8.4], "axis": "z", "angle": 22.5}),
    ]


def solo_minnow(side: int):
    # Tiny glowing minnow buddy orbiting left (-1) or right (+1)
    cx = 8.0
    return [
        box([cx - 1.5, 6.8, 5.5], [cx + 1.5, 9.2, 10.5], tile=(1, 1)),
        box([cx - 1.7, 7.4, 6.2], [cx + 1.7, 8.6, 9.4], tile=(0, 1), emit=14),
        box([cx - 0.5, 7.0, 10.2], [cx + 0.5, 9.4, 12.6], tile=(3, 0)),
    ]


# ----------------------------------------------------------------------------
# SCHOOL FORM PARTS (MASSIVE ABYSSAL SCHOOL LEVIATHAN!)
# Larger heroic shark geometry built out of dense interlocking schooling fish!
# All coordinates strictly inside [-16, 32].
# ----------------------------------------------------------------------------
def school_body():
    return [
        # Massive armored schooling-fish mid-torso
        box([1.0, 3.0, 2.0], [15.0, 13.8, 17.5], tile=(1, 1)),
        # Tapered rear hull
        box([2.8, 4.4, 16.5], [13.2, 12.4, 24.5], tile=(1, 1)),
        # Broad luminous underbelly keel
        box([2.6, 1.2, 3.0], [13.4, 4.2, 18.0], tile=(2, 0)),
        # Layered shoulder school-armor plates
        box([0.0, 5.5, 3.5], [1.8, 11.8, 13.5], tile=(1, 0), rot={"origin": [1, 8, 8], "axis": "y", "angle": 12}),
        box([14.2, 5.5, 3.5], [16.0, 11.8, 13.5], tile=(1, 0), rot={"origin": [15, 8, 8], "axis": "y", "angle": -12}),
        # Glowing bioluminescent lateral school-veins (emissive!)
        box([0.4, 8.2, 4.5], [1.2, 9.6, 16.0], tile=(0, 1), emit=15),
        box([14.8, 8.2, 4.5], [15.6, 9.6, 16.0], tile=(0, 1), emit=15),
        # Glowing core heart-stripe along spine
        box([6.8, 13.4, 4.0], [9.2, 14.5, 16.5], tile=(0, 1), emit=14),
    ]


def school_head():
    return [
        # Towering armored Leviathan upper cranium & snout
        box([0.8, 7.0, -9.5], [15.2, 14.8, 5.5], tile=(1, 1)),
        # Pointed prow snout extension
        box([2.6, 8.4, -14.5], [13.4, 13.6, -8.5], tile=(1, 0)),
        # Glowing saw-edge tooth row (upper jaw)
        box([2.2, 5.6, -12.8], [13.8, 7.4, -1.0], tile=(2, 1)),
        # Heavy chomping lower jaw
        box([2.4, 2.2, -11.2], [13.6, 5.4, 4.8], tile=(2, 0)),
        # Glowing mouth-core & lower fangs
        box([3.2, 4.6, -10.4], [12.8, 6.2, -1.5], tile=(2, 1)),
        # Piercing glowing Leviathan side eyes (emissive!)
        box([0.2, 9.4, -7.8], [1.4, 12.2, -2.6], tile=(3, 1), emit=15),
        box([14.6, 9.4, -7.8], [15.8, 12.2, -2.6], tile=(3, 1), emit=15),
        # Crown bioluminescent crest
        box([6.4, 14.4, -8.0], [9.6, 15.8, 1.5], tile=(0, 1), emit=15),
    ]


def school_tail():
    return [
        # Thick muscular schooling tail peduncle
        box([4.2, 5.4, 4.0], [11.8, 11.4, 14.5], tile=(1, 1)),
        # Sweeping upper crescent shark tail
        box([6.6, 8.2, 12.5], [9.4, 23.5, 21.5], tile=(3, 0), rot={"origin": [8, 9.5, 13.5], "axis": "x", "angle": -22.5}),
        # Luminous fin-edge trailing ribbon (upper)
        box([7.2, 12.0, 18.5], [8.8, 22.8, 22.2], tile=(0, 1), emit=14, rot={"origin": [8, 9.5, 13.5], "axis": "x", "angle": -22.5}),
        # Sweeping lower tail fluke
        box([6.8, -1.5, 11.5], [9.2, 8.5, 19.0], tile=(3, 0), rot={"origin": [8, 7.5, 13.5], "axis": "x", "angle": 22.5}),
    ]


def school_fins():
    return [
        # Towering serrated Leviathan dorsal fin!
        box([6.8, 12.8, 4.5], [9.2, 26.0, 13.5], tile=(3, 0), rot={"origin": [8, 13.0, 8.5], "axis": "x", "angle": -22.5}),
        box([7.2, 16.5, 10.5], [8.8, 25.2, 13.8], tile=(0, 1), emit=15, rot={"origin": [8, 13.0, 8.5], "axis": "x", "angle": -22.5}),
        # Sweeping huge left pectoral wing-fin
        box([14.0, 4.2, 3.5], [27.5, 6.6, 13.2], tile=(3, 0), rot={"origin": [14.5, 5.5, 8.0], "axis": "z", "angle": -18}),
        box([18.5, 4.8, 9.5], [27.0, 6.2, 12.8], tile=(0, 1), emit=14, rot={"origin": [14.5, 5.5, 8.0], "axis": "z", "angle": -18}),
        # Sweeping huge right pectoral wing-fin
        box([-11.5, 4.2, 3.5], [2.0, 6.6, 13.2], tile=(3, 0), rot={"origin": [1.5, 5.5, 8.0], "axis": "z", "angle": 18}),
        box([-11.0, 4.8, 9.5], [-2.5, 6.2, 12.8], tile=(0, 1), emit=14, rot={"origin": [1.5, 5.5, 8.0], "axis": "z", "angle": 18}),
    ]


def school_flank_vortex(side: int):
    """Swirling cloud of 5 sculpted spectral schooling fish orbiting left/right of the Leviathan!"""
    els = []
    offsets = [
        (0.0,  2.5, -5.0, 3.8),
        (2.4 * side, -2.0,  0.5, 4.2),
        (-1.6 * side,  4.8,  5.5, 3.4),
        (1.8 * side, -4.5,  8.5, 3.6),
        (-0.8 * side,  0.5, 12.0, 3.2),
    ]
    for dx, dy, dz, ln in offsets:
        x = 8.0 + dx
        y = 8.0 + dy
        z = 8.0 + dz
        els.append(box([x - 1.3, y - 1.0, z - ln * 0.5], [x + 1.3, y + 1.0, z + ln * 0.5], tile=(1, 1)))
        els.append(box([x - 1.5, y - 0.5, z - ln * 0.3], [x + 1.5, y + 0.5, z + ln * 0.3], tile=(0, 1), emit=15))
        els.append(box([x - 0.4, y - 1.2, z + ln * 0.45], [x + 0.4, y + 1.2, z + ln * 0.95], tile=(3, 0)))
    return els


# ----------------------------------------------------------------------------
# 2D Portraits, Summon Item, and Chibi / Golden Dolls
# ----------------------------------------------------------------------------
def make_portrait_32(pal: dict):
    """Crisp 32x32 HUD/Dex portrait of adorable baby Chomping Pipshark."""
    W, H = 32, 32
    bg0 = rgba(0x0B243C)
    bg1 = rgba(0x143E62)
    img = [[bg0 if (x + y) % 2 == 0 else bg1 for x in range(W)] for y in range(H)]

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(x, y, c)

    td = rgba(pal["top_dark"]); tm = rgba(pal["top_mid"]); th = rgba(pal["top_hi"])
    bel = rgba(pal["belly"]); bsh = rgba(pal["belly_sh"])
    gl = rgba(pal["glow"]); gh = rgba(pal["glow_hi"])
    ed = rgba(pal["eye_dark"]); eg = rgba(pal["eye_glow"])
    tooth = rgba(pal["tooth"]); mouth = rgba(pal["mouth"]); blush = rgba(pal["blush"])

    # Cute dorsal fin peeking above head
    for y in range(3, 10):
        w = max(1, (y - 2) // 2 + 1)
        rect(16 - w, y, 16 + w, y + 1, th if y < 6 else tm)
    # Round baby shark head silhouette
    for y in range(9, 28):
        for x in range(5, 27):
            dx = (x - 15.5) / 11.0
            dy = (y - 18.0) / 9.5
            if dx * dx + dy * dy <= 1.0:
                if y < 19:
                    c = td if y < 11 else (th if y in (12, 13) and 9 <= x <= 22 else tm)
                else:
                    c = bsh if y > 25 else bel
                put(x, y, c)
    # Side fin nubs
    rect(2, 19, 6, 23, td); rect(3, 19, 5, 21, gl)
    rect(26, 19, 30, 23, td); rect(27, 19, 29, 21, gl)
    # Glowing forehead dot
    rect(15, 11, 17, 13, gh)
    # Big sparkling eyes
    for bx in (8, 19):
        rect(bx, 14, bx + 5, 19, ed)
        rect(bx + 1, 15, bx + 4, 18, eg)
        put(bx + 1, 15, gh); put(bx + 2, 15, gh)
    # Rosy cheeks
    rect(6, 19, 9, 21, blush)
    rect(23, 19, 26, 21, blush)
    # Adorable tiny shark tooth smile
    rect(11, 21, 21, 25, mouth)
    for tx in (12, 15, 18, 20):
        put(tx, 21, tooth); put(tx, 22, tooth)
    for tx in (13, 16, 19):
        put(tx, 24, tooth)
    # Tiny glowing minnow silhouette in corner
    rect(24, 5, 28, 7, gl); put(25, 5, gh); put(28, 5, th); put(28, 6, th)
    return img


def make_summon_item_16(pal: dict):
    """16x16 flat 2D sprite: Pipshark's Luminous Tooth pendant."""
    T = (0, 0, 0, 0)
    img = [[T for _ in range(16)] for _ in range(16)]

    def put(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            img[y][x] = c

    td = rgba(pal["top_dark"]); tm = rgba(pal["top_mid"])
    gl = rgba(pal["glow"]); gh = rgba(pal["glow_hi"])
    tooth = rgba(pal["tooth"]); bsh = rgba(pal["belly_sh"])
    gold = rgba(0xFFD868); gold_d = rgba(0xB88220)

    # Gold clasp ring at top
    for x in (6, 7, 8, 9):
        put(x, 2, gold)
    put(6, 3, gold_d); put(9, 3, gold_d)
    for x in range(5, 11):
        put(x, 4, gold if x in (6, 7, 8, 9) else gold_d)
    # Luminous pearl-teal shark tooth blade
    rows = [
        (5, 4, 11),
        (6, 4, 11),
        (7, 5, 11),
        (8, 5, 10),
        (9, 6, 10),
        (10, 6, 10),
        (11, 7, 9),
        (12, 7, 9),
        (13, 8, 8),
    ]
    for y, x0, x1 in rows:
        for x in range(x0, x1 + 1):
            if x == x0 or x == x1:
                put(x, y, td)
            elif x == x0 + 1:
                put(x, y, gl)
            elif y <= 7 and x == 7:
                put(x, y, gh)
            else:
                put(x, y, tooth if x <= 8 else bsh)
    # Sparkle dots around tooth
    put(3, 7, gh); put(12, 9, gl); put(4, 11, gl)
    return img


def make_doll_elements(gold: bool):
    t = (0, 1) if gold else (1, 0)
    ft = (0, 1) if gold else (0, 0)
    return [
        box([4.5, 1.5, 4.0], [11.5, 8.5, 12.0], tile=t, front_tile=ft),
        box([7.2, 8.2, 6.5], [8.8, 11.6, 10.2], tile=(3, 0), rot={"origin": [8, 8.5, 8], "axis": "x", "angle": -22.5}),
        box([11.0, 2.5, 6.0], [14.2, 4.0, 9.5], tile=(3, 0)),
        box([1.8, 2.5, 6.0], [5.0, 4.0, 9.5], tile=(3, 0)),
        box([7.2, 2.5, 11.8], [8.8, 7.8, 14.8], tile=(3, 0)),
    ]


def build_all(rp_root: Path, head_targets: list[Path]):
    tex_dir = rp_root / "assets" / "bm" / "textures" / "item"
    mod_dir = rp_root / "assets" / "bm" / "models" / "item"
    itm_dir = rp_root / "assets" / "bm" / "items"
    for d in (tex_dir, mod_dir, itm_dir):
        d.mkdir(parents=True, exist_ok=True)

    count = 0
    for pk, pal in PALETTES.items():
        # Base + blink + happy atlases
        write_png(tex_dir / f"ps_{pk}.png", 64, 64, make_atlas(pal, "calm"))
        write_png(tex_dir / f"ps_{pk}_blink.png", 64, 64, make_atlas(pal, "blink"))
        write_png(tex_dir / f"ps_{pk}_happy.png", 64, 64, make_atlas(pal, "happy"))

        parts = {
            f"ps_body_{pk}":       (f"ps_{pk}",       solo_body()),
            f"ps_head_{pk}":       (f"ps_{pk}",       solo_head()),
            f"ps_head_{pk}_blink": (f"ps_{pk}_blink", solo_head()),
            f"ps_head_{pk}_happy": (f"ps_{pk}_happy", solo_head()),
            f"ps_tail_{pk}":       (f"ps_{pk}",       solo_tail()),
            f"ps_fins_{pk}":       (f"ps_{pk}",       solo_fins()),
            f"ps_flankl_{pk}":     (f"ps_{pk}",       solo_minnow(-1)),
            f"ps_flankr_{pk}":     (f"ps_{pk}",       solo_minnow(+1)),
            # School Leviathan parts
            f"ps_sbody_{pk}":      (f"ps_{pk}",       school_body()),
            f"ps_shead_{pk}":      (f"ps_{pk}",       school_head()),
            f"ps_stail_{pk}":      (f"ps_{pk}",       school_tail()),
            f"ps_sfins_{pk}":      (f"ps_{pk}",       school_fins()),
            f"ps_sflankl_{pk}":    (f"ps_{pk}",       school_flank_vortex(-1)),
            f"ps_sflankr_{pk}":    (f"ps_{pk}",       school_flank_vortex(+1)),
        }
        for name, (tex, els) in parts.items():
            (mod_dir / f"{name}.json").write_text(json.dumps(model_json(tex, els), separators=(",", ":")))
            (itm_dir / f"{name}.json").write_text(json.dumps(item_ref(name), separators=(",", ":")))
            count += 1

    # 2D flat summon item (pipshark_tooth)
    write_png(tex_dir / "pipshark_tooth.png", 16, 16, make_summon_item_16(PALETTES["std"]))
    (mod_dir / "pipshark_tooth.json").write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "bm:item/pipshark_tooth"},
    }, separators=(",", ":")))
    (itm_dir / "pipshark_tooth.json").write_text(json.dumps(item_ref("pipshark_tooth"), separators=(",", ":")))

    # Chibi & Golden Dolls
    gold_pal = dict(PALETTES["c3"], top_dark=0xB88218, top_mid=0xFFD048, top_hi=0xFFF098, glow=0xFFE860, glow_hi=0xFFFFDF)
    write_png(tex_dir / "ps_gold.png", 64, 64, make_atlas(gold_pal, "happy"))
    for dname, tex, is_g in (("ps_doll", "ps_std", False), ("ps_gold_doll", "ps_gold", True)):
        (mod_dir / f"{dname}.json").write_text(json.dumps(model_json(tex, make_doll_elements(is_g)), separators=(",", ":")))
        (itm_dir / f"{dname}.json").write_text(json.dumps(item_ref(dname), separators=(",", ":")))

    # 32x32 Portrait
    port = make_portrait_32(PALETTES["std"])
    for ht in head_targets:
        write_png(ht, 32, 32, port)

    print(f"pipshark_art: built {count} rig models + 2D summon item + dolls + 32x32 portrait!")


if __name__ == "__main__":
    build_all(Path("_test_ps_rp"), [Path("_test_ps_rp/pipshark.png")])
