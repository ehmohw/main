"""
8.3i: Art Asset Generator for 4 New Legendary & Mythical Followers (#85..#88):
  - #85 Senor Weevil   (weevil    / wv_*) : Adorable golden-chestnut acorn weevil with long curved snoot, shiny boots & festive sombrero!
  - #86 The Bloop      (bloop     / bp_*) : Bioluminescent deep-sea octopus with big curious eyes, 8 waving tentacles & sonar ring!
  - #87 Kitsy          (kitsy     / kt_*) : Mythological 4-tailed Kitsune with 4 dynamic seasonal/biome palettes (Spring/Summer/Autumn/Winter) + Shiny!
  - #88 Aurelius-IX    (brasswork / bw_*) : Vivienne Vault's gleaming golden steampunk robot with furnace core, steam pipes & spinning back gears!

All models stay strictly within [-16, 32], use crisp 64x64 pixel-art atlases, flat 16x16 summon items,
and 32x32 portraits for Party HUD, Partner Wheel, and Follower Dex!
"""
from __future__ import annotations
import json, math, struct, zlib
from pathlib import Path

def _png_chunk(tag: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

def write_png(path: Path, w: int, h: int, rows):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r & 255, g & 255, b & 255, a & 255))
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + _png_chunk(b"IHDR", ihdr) + _png_chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + _png_chunk(b"IEND", b""))

def rgba(h: int, a: int = 255):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)

def shade(c, f: float):
    return (max(0, min(255, int(c[0]*f))), max(0, min(255, int(c[1]*f))), max(0, min(255, int(c[2]*f))), c[3])

def lerp(a, b, t: float):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(4))

UV = {
    "main":   [0, 0, 4, 4],
    "sub":    [4, 0, 8, 4],
    "accent": [8, 0, 12, 4],
    "trim":   [12, 0, 16, 4],
    "face":   [0, 4, 4, 8],
    "dark":   [4, 4, 8, 8],
    "glow":   [8, 4, 12, 8],
    "boot":   [12, 4, 16, 8],
}

def box(x0, y0, z0, x1, y1, z1, tex="main", faces=None, rot=None, emit=0):
    for v in (x0, y0, z0, x1, y1, z1):
        assert -16.0 <= v <= 32.0, f"Out of bounds: {(x0,y0,z0,x1,y1,z1)}"
    fd = {fn: {"uv": UV[(faces or {}).get(fn, tex)], "texture": "#0"} for fn in ("north","south","east","west","up","down")}
    el = {"from": [round(x0,3), round(y0,3), round(z0,3)], "to": [round(x1,3), round(y1,3), round(z1,3)], "faces": fd}
    if rot: el["rotation"] = rot
    if emit > 0: el["light_emission"] = emit
    return el

def rot(origin, axis, angle):
    return {"origin": [round(v,3) for v in origin], "axis": axis, "angle": angle}

def save_model(rp: Path, name: str, tex: str, elements: list):
    mp = rp / "assets/bm/models/item" / f"{name}.json"
    mp.parent.mkdir(parents=True, exist_ok=True)
    mp.write_text(json.dumps({"texture_size": [64,64], "textures": {"0": f"bm:item/{tex}"}, "elements": elements}, separators=(",",":")), encoding="utf-8")
    ip = rp / "assets/bm/items" / f"{name}.json"
    ip.parent.mkdir(parents=True, exist_ok=True)
    ip.write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"bm:item/{name}"}}, separators=(",",":")), encoding="utf-8")

def save_flat(rp: Path, name: str):
    mp = rp / "assets/bm/models/item" / f"{name}.json"
    mp.parent.mkdir(parents=True, exist_ok=True)
    mp.write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"bm:item/{name}"}}, separators=(",",":")), encoding="utf-8")
    ip = rp / "assets/bm/items" / f"{name}.json"
    ip.parent.mkdir(parents=True, exist_ok=True)
    ip.write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"bm:item/{name}"}}, separators=(",",":")), encoding="utf-8")

def make_atlas(pal: dict, eye_style="cute", is_shiny: bool = False):
    W, H = 64, 64
    img = [[rgba(pal["main"]) for _ in range(W)] for _ in range(H)]
    def fill(x0, y0, c, pattern=0):
        c_d, c_h = shade(c, 0.80), shade(c, 1.18)
        gold_sp = rgba(pal.get("trim", 0xFFE878))
        glow_sp = rgba(pal.get("glow", 0x8CF6FF))
        for y in range(16):
            for x in range(16):
                if pattern == 1: # woven/shell highlight + shiny crystal/starlight speckles!
                    px = c_h if (x + y) % 5 == 0 else (c_d if y > 12 or x in (0,15) else c)
                    if is_shiny and ((x * 7 + y * 13) % 29 == 0):
                        px = lerp(px, gold_sp, 0.72)
                    elif is_shiny and ((x * 11 + y * 5) % 37 == 0):
                        px = lerp(px, glow_sp, 0.65)
                elif pattern == 2: # glow radial
                    d = math.hypot(x - 7.5, y - 7.5) / 8.0
                    px = lerp(c_h, c_d, min(1.0, d))
                elif pattern == 3: # striped/filigree trim
                    px = c_h if y % 4 == 0 else (c_d if y % 4 == 3 else c)
                    if is_shiny and (x == 0 or x == 15 or y == 0 or y == 15):
                        px = gold_sp
                else:
                    px = c_d if (x + y) % 3 == 0 else (c_h if (x * 3 + y) % 7 == 0 else c)
                img[y0 + y][x0 + x] = px

    fill(0, 0, rgba(pal["main"]), 1)
    fill(16, 0, rgba(pal["sub"]), 1)
    fill(32, 0, rgba(pal["accent"]), 3)
    fill(48, 0, rgba(pal["trim"]), 3)
    fill(16, 16, rgba(pal["dark"]), 0)
    fill(32, 16, rgba(pal["glow"]), 2)
    fill(48, 16, rgba(pal["boot"]), 1)

    # [0..15, 16..31] Face tile!
    base_f = rgba(pal.get("face_bg", pal["main"]))
    fill(0, 16, base_f, 1)
    eye = rgba(pal["eye"])
    hi = (255, 255, 255, 255)
    blush = rgba(pal.get("blush", 0xF596A8))
    if eye_style == "visor":
        # Golden steampunk glowing monocle visor face!
        for y in range(21, 27):
            for x in range(2, 14):
                img[y][x] = rgba(pal["dark"])
        for y in range(22, 26):
            for x in range(3, 7): img[y][x] = eye
            for x in range(9, 13): img[y][x] = rgba(pal["glow"])
        img[22][4] = hi; img[22][10] = hi
        # Brass moustache/vent grille
        for x in range(4, 12): img[28][x] = rgba(pal["trim"])
    elif eye_style == "fox":
        # Expressive Kitsune eyes + fox cheek markings + tiny nose!
        for x0 in (2, 10):
            for dx in range(4):
                img[22][x0 + dx] = rgba(pal["dark"])
                img[23][x0 + dx] = eye
                img[24][x0 + dx] = eye
            img[23][x0 + 1] = hi
        img[25][2] = blush; img[25][3] = blush; img[25][12] = blush; img[25][13] = blush
        img[26][7] = rgba(pal["dark"]); img[26][8] = rgba(pal["dark"])
    else:
        # Big sparkling cute eyes (Weevil & Bloop!)
        for x0 in (3, 10):
            for dy in range(3):
                for dx in range(3):
                    img[22 + dy][x0 + dx] = eye
            img[22][x0] = hi; img[24][x0 + 2] = rgba(pal["glow"])
        img[25][2] = blush; img[25][13] = blush
    return img

def make_icon_16(bg_col: int, fg_col: int, hi_col: int, kind: str):
    T = (0,0,0,0)
    img = [[T]*16 for _ in range(16)]
    o = shade(rgba(bg_col), 0.42)
    b = rgba(bg_col)
    f = rgba(fg_col)
    h = rgba(hi_col)
    def p(x,y,c):
        if 0 <= x < 16 and 0 <= y < 16: img[y][x] = c
    if kind == "acorn":
        for y in range(4, 13):
            hw = 4 if y < 9 else max(1, 4 - (y - 8))
            for x in range(8 - hw, 8 + hw):
                p(x, y, o if (x in (8-hw, 7+hw) or y in (4,12)) else (f if y < 7 else b))
        p(8, 2, f); p(8, 3, f); p(6, 8, h); p(7, 8, h)
    elif kind == "shell":
        for y in range(3, 13):
            for x in range(3, 13):
                d = math.hypot(x - 7.5, y - 7.5)
                if 4.2 <= d <= 5.2: p(x, y, o)
                elif d < 4.2: p(x, y, h if d < 1.6 else (f if int(x + y) % 3 == 0 else b))
    elif kind == "bell":
        for y in range(3, 13):
            hw = 2 if y < 5 else (3 if y < 9 else 4)
            for x in range(8 - hw, 8 + hw):
                p(x, y, o if (x in (8-hw, 7+hw) or y in (3,12)) else (h if y == 11 else (f if y in (5,6) else b)))
        p(7, 13, h); p(8, 13, h); p(7, 2, f); p(8, 2, f)
    else: # winding key
        for y in range(3, 9):
            for x in range(4, 12):
                d = math.hypot(x - 7.5, y - 5.5)
                if 2.3 <= d <= 3.5: p(x, y, f)
                elif 1.2 <= d < 2.3: p(x, y, h)
        for y in range(8, 15): p(7, y, f); p(8, y, b)
        p(9, 12, h); p(10, 12, f); p(9, 14, h); p(10, 14, f)
    return img

def make_portrait_32(pal: dict, style: str):
    T = (0,0,0,0)
    img = [[T]*32 for _ in range(32)]
    out = shade(rgba(pal["dark"]), 0.6)
    m = rgba(pal["main"]); s = rgba(pal["sub"]); a = rgba(pal["accent"]); tr = rgba(pal["trim"])
    e = rgba(pal["eye"]); g = rgba(pal["glow"]); w = (255,255,255,255); bl = rgba(pal.get("blush", 0xF596A8))
    def p(x,y,c):
        if 0 <= x < 32 and 0 <= y < 32: img[y][x] = c
    def disc(cx, cy, rx, ry, col):
        for y in range(int(cy-ry-1), int(cy+ry+2)):
            for x in range(int(cx-rx-1), int(cx+rx+2)):
                v = ((x-cx)/rx)**2 + ((y-cy)/ry)**2
                if v <= 1.0: p(x, y, out if v > 0.78 else col)

    if style == "weevil":
        # Festive sombrero + cute round weevil head + curved snoot!
        disc(16, 18, 9.5, 8.5, m)
        for x in range(4, 28): p(x, 10, tr); p(x, 11, a); p(x, 12, tr)
        for y in range(5, 10):
            for x in range(10 + (9-y)//2, 22 - (9-y)//2): p(x, y, a if y % 2 == 0 else tr)
        # Long cute rostrum snoot!
        for y in range(19, 29):
            p(15, y, s); p(16, y, m); p(17, y, out)
        # Sparkling eyes + blush
        for x0 in (10, 20):
            for dy in range(3):
                for dx in range(3): p(x0+dx, 15+dy, e)
            p(x0, 15, w); p(x0+1, 19, bl)
    elif style == "bloop":
        # Plump glowing octopus head + wavy tentacles + big cute curious eyes!
        disc(16, 13, 10.5, 9.5, m)
        for x in (8, 12, 16, 20, 24):
            for dy in range(8):
                ox = int(math.sin(dy * 0.7 + x) * 1.2)
                p(x + ox, 21 + dy, s if dy % 2 == 0 else a)
                p(x + ox + 1, 21 + dy, m)
        for x0 in (10, 19):
            for dy in range(4):
                for dx in range(4): p(x0+dx, 13+dy, e)
            p(x0+1, 13, w); p(x0+2, 15, g)
        p(9, 18, bl); p(22, 18, bl)
    elif style == "kitsy":
        # Cute 4-tailed Kitsune fox portrait with tall pointed ears & spirit markings!
        for side in (-1, 1):
            for dy in range(10):
                hw = max(1, 3 - dy // 3)
                cx = 16 + side * (6 + dy // 4)
                for dx in range(-hw, hw + 1):
                    p(cx + dx, 12 - dy, s if abs(dx) < hw - 1 and dy < 6 else (tr if dy > 6 else m))
        disc(16, 19, 9.5, 8.0, m)
        disc(16, 22, 6.0, 4.5, s)
        for x0 in (10, 19):
            for dy in range(3):
                for dx in range(3): p(x0+dx, 17+dy, e)
            p(x0+1, 17, w); p(x0, 21, bl)
        p(15, 22, out); p(16, 22, out)
        # Golden shrine bell under chin
        p(15, 27, tr); p(16, 27, tr); p(15, 28, g); p(16, 28, g)
    else: # brasswork (Aurelius-IX golden steampunk robot!)
        for y in range(6, 26):
            for x in range(6, 26):
                p(x, y, out if (x in (6,25) or y in (6,25)) else (tr if (x in (7,24) or y in (7,24)) else m))
        # Steam-pipe crown & brass bolts
        for y in range(2, 7): p(10, y, a); p(11, y, tr); p(20, y, a); p(21, y, tr)
        # Visor slot + glowing monocle lens
        for y in range(12, 18):
            for x in range(9, 23): p(x, y, out)
        for y in range(13, 17):
            for x in range(10, 15): p(x, y, e)
            for x in range(17, 22): p(x, y, g)
        p(11, 13, w); p(18, 13, w)
        # Brass grille smile
        for x in range(11, 21, 2): p(x, 21, tr); p(x, 22, s)
    return img

# ============================================================================
# 1. SENOR WEEVIL (#85) — 5 parts: body, head, hat, boots, aura
# ============================================================================
WEEVIL_PALS = {
    "std": dict(main=0xB87A3A, sub=0xE4B264, accent=0xD83A3A, trim=0xFFD25A, dark=0x3E2414, glow=0xFFE878, boot=0xA82028, eye=0x160C08, blush=0xF58498),
    # El Dorado Jewel Scarab (Shiny!) — iridescent emerald-jade & 24k gold carapace, royal crimson-gold sombrero, ruby boots & golden eyes!
    "sh":  dict(main=0x1E9A74, sub=0xF6CF58, accent=0xB81C3E, trim=0xFFF094, dark=0x12342C, glow=0x78FFE6, boot=0xD62848, eye=0xFFE866, blush=0xFF8EC2),
}
def weevil_parts():
    body = [
        box(4.2, 4.0, 4.0, 11.8, 11.0, 13.0, "main"),   # plump golden-chestnut beetle abdomen
        box(4.6, 5.2, 3.6, 11.4, 10.6, 12.6, "sub"),    # glossy carapace ridge
        box(4.0, 4.2, 4.2, 12.0, 6.2, 12.4, "accent"),  # festive serape sash!
        box(4.1, 4.0, 4.3, 11.9, 4.6, 12.3, "trim"),    # gold fringe
    ]
    head = [
        box(5.0, 5.6, 3.6, 11.0, 10.8, 9.6, "main", faces={"north": "face"}),
        # Iconic long curved Weevil snoot (rostrum)!!
        box(7.1, 6.2, 0.2, 8.9, 8.0, 4.0, "sub", rot=rot([8, 7.6, 4.0], "x", 15)),
        box(7.3, 4.0, -2.0, 8.7, 6.6, 1.0, "sub", rot=rot([8, 6.2, 0.8], "x", 35)),
        # Cute elbowed weevil antennae jutting from the snoot!
        box(5.4, 6.6, 0.4, 7.2, 7.4, 1.4, "dark"),
        box(8.8, 6.6, 0.4, 10.6, 7.4, 1.4, "dark"),
        box(4.8, 7.2, -0.4, 5.8, 8.4, 0.8, "trim"),
        box(10.2, 7.2, -0.4, 11.2, 8.4, 0.8, "trim"),
    ]
    hat = [
        box(1.4, 6.6, 1.6, 14.6, 7.8, 14.4, "accent"),  # wide festive sombrero brim!
        box(1.6, 6.3, 1.8, 14.4, 6.9, 14.2, "trim"),    # gold brim trim
        box(4.8, 7.6, 4.8, 11.2, 11.8, 11.2, "accent"), # sombrero crown
        box(4.6, 7.8, 4.6, 11.4, 8.8, 11.4, "trim"),    # gold hatband
    ]
    boots = [
        # 6 adorable shiny little red-and-gold boots!!
        box(3.2, 0.0, 4.0, 5.4, 4.2, 6.4, "boot"),  box(10.6, 0.0, 4.0, 12.8, 4.2, 6.4, "boot"),
        box(2.8, 0.0, 7.2, 5.0, 4.2, 9.6, "boot"),  box(11.0, 0.0, 7.2, 13.2, 4.2, 9.6, "boot"),
        box(3.4, 0.0, 10.4, 5.6, 4.2, 12.8, "boot"), box(10.4, 0.0, 10.4, 12.6, 4.2, 12.8, "boot"),
    ]
    aura = [
        box(1.5, 7.2, 7.2, 3.1, 8.8, 8.8, "glow", emit=10),
        box(12.9, 7.2, 7.2, 14.5, 8.8, 8.8, "glow", emit=10),
        box(7.2, 7.2, 1.5, 8.8, 8.8, 3.1, "accent", emit=8),
        box(7.2, 7.2, 12.9, 8.8, 8.8, 14.5, "trim", emit=8),
    ]
    return {"body": body, "head": head, "hat": hat, "boots": boots, "aura": aura}

# ============================================================================
# 2. THE BLOOP (#86) — 5 parts: body, head, tents_f, tents_b, ring
# ============================================================================
BLOOP_PALS = {
    "std": dict(main=0x2692B8, sub=0x48CBE0, accent=0x1C5886, trim=0x8CF6FF, dark=0x0E2844, glow=0x68F8FF, boot=0x1B466C, eye=0xFFF07A, blush=0xFF88B4),
    # Cosmic Abyssal Biolume (Shiny!) — starry pitch-midnight indigo mantle with neon-magenta & 24k gold bioluminescence & starlight cyan eyes!
    "sh":  dict(main=0x1C1446, sub=0x46288E, accent=0xD83A9E, trim=0xFFE678, dark=0x0B0822, glow=0xFF6CE6, boot=0x2C1866, eye=0x74FCFF, blush=0xFF98D4),
}
def bloop_parts():
    body = [
        box(3.4, 5.4, 4.0, 12.6, 14.8, 13.6, "main"),   # big squishy bulbous octopus mantle!
        box(4.2, 13.8, 4.8, 11.8, 16.4, 12.8, "sub"),   # rounded dome crest
        box(2.8, 8.2, 5.6, 4.0, 12.4, 11.4, "glow", emit=8),   # bioluminescent left spot
        box(12.0, 8.2, 5.6, 13.2, 12.4, 11.4, "glow", emit=8), # bioluminescent right spot
    ]
    head = [
        box(4.0, 4.4, 3.0, 12.0, 10.6, 10.4, "sub", faces={"north": "face"}),
        box(6.4, 4.8, 1.8, 9.6, 6.8, 3.6, "accent"),    # cute musical sonar siphon ("BLOOP!")
        box(7.0, 5.2, 1.4, 9.0, 6.4, 2.2, "glow", emit=10),
    ]
    tents_f = [
        # 4 articulated front tentacles curling outward!
        box(2.2, 0.2, 2.4, 4.6, 6.2, 5.0, "main", rot=rot([4.4, 5.8, 4.6], "z", 15)),
        box(11.4, 0.2, 2.4, 13.8, 6.2, 5.0, "main", rot=rot([11.6, 5.8, 4.6], "z", -15)),
        box(4.6, 0.0, 1.6, 7.0, 5.8, 4.2, "sub", rot=rot([5.8, 5.6, 4.0], "x", -15)),
        box(9.0, 0.0, 1.6, 11.4, 5.8, 4.2, "sub", rot=rot([10.2, 5.6, 4.0], "x", -15)),
    ]
    tents_b = [
        # 4 trailing rear tentacles with glowing suction tips!
        box(2.4, 0.4, 9.6, 4.8, 6.0, 12.2, "accent", rot=rot([4.4, 5.8, 10.0], "x", 20)),
        box(11.2, 0.4, 9.6, 13.6, 6.0, 12.2, "accent", rot=rot([11.6, 5.8, 10.0], "x", 20)),
        box(5.0, 0.2, 10.6, 7.4, 5.8, 13.4, "main", rot=rot([6.2, 5.6, 11.0], "x", 22.5)),
        box(8.6, 0.2, 10.6, 11.0, 5.8, 13.4, "main", rot=rot([9.8, 5.6, 11.0], "x", 22.5)),
    ]
    ring = [
        box(1.0, 7.4, 1.0, 15.0, 8.6, 2.4, "glow", emit=12),
        box(1.0, 7.4, 13.6, 15.0, 8.6, 15.0, "glow", emit=12),
        box(1.0, 7.4, 2.4, 2.4, 8.6, 13.6, "trim", emit=10),
        box(13.6, 7.4, 2.4, 15.0, 8.6, 13.6, "trim", emit=10),
    ]
    return {"body": body, "head": head, "tents_f": tents_f, "tents_b": tents_b, "ring": ring}

# ============================================================================
# 3. KITSY (#87) — 4-Tailed Seasonal Kitsune! (spr/sum/aut/win + sh)
# ============================================================================
KITSY_PALS = {
    "spr": dict(main=0xFFF0F6, sub=0xFFB6D4, accent=0xF26CA2, trim=0xFFE078, dark=0x6A2246, glow=0xFFD2EA, boot=0xE882AE, eye=0x48E8B8, blush=0xFF8AB0),
    "sum": dict(main=0xF4682E, sub=0xFFE09E, accent=0xC82818, trim=0xFFF066, dark=0x4E160A, glow=0xFFAE38, boot=0xA42014, eye=0xFFF468, blush=0xFF8266),
    "aut": dict(main=0xD86C28, sub=0xF8E2B8, accent=0x9E301E, trim=0xF4B63A, dark=0x421E10, glow=0xFFC258, boot=0x5E2814, eye=0x66E89A, blush=0xF49078),
    "win": dict(main=0xE8F6FF, sub=0x9CD8FF, accent=0x4A8CE8, trim=0xFFFFFF, dark=0x1E3868, glow=0x8CF6FF, boot=0x3E74C8, eye=0xFFE66A, blush=0xB8C6FF),
    # Celestial Nine-Star Spirit (Shiny!) — pure moonlit pearl-white fur, starry twilight-violet & champagne-gold tips, glowing opal-gold eyes!
    "sh":  dict(main=0xFBF6FF, sub=0xD8C6FF, accent=0x6A3CE0, trim=0xFFE874, dark=0x241452, glow=0x8CF8FF, boot=0x4E28B4, eye=0xFFE864, blush=0xFF96D0),
}
def kitsy_parts():
    body = [
        box(5.0, 4.4, 3.6, 11.0, 9.6, 13.4, "main"),   # sleek fox torso
        box(5.6, 4.8, 3.2, 10.4, 8.8, 6.4, "sub"),     # fluffy chest ruff!
        box(5.4, 8.0, 3.2, 10.6, 9.2, 5.2, "accent"),  # red/seasonal shrine ribbon collar
        box(7.2, 6.6, 2.4, 8.8, 8.2, 3.6, "trim", emit=6), # golden shrine bell!
        # 4 graceful fox paws
        box(5.0, 0.0, 4.2, 6.8, 4.8, 6.2, "boot"), box(9.2, 0.0, 4.2, 11.0, 4.8, 6.2, "boot"),
        box(5.0, 0.0, 10.8, 6.8, 4.8, 12.8, "boot"), box(9.2, 0.0, 10.8, 11.0, 4.8, 12.8, "boot"),
    ]
    head = [
        box(4.6, 4.8, 4.2, 11.4, 10.4, 10.8, "main", faces={"north": "face"}),
        box(6.2, 4.8, 1.8, 9.8, 7.2, 4.4, "sub"),      # cute fox snout!
        box(7.4, 6.4, 1.4, 8.6, 7.4, 2.2, "dark"),     # tiny fox nose
        # Tall pointed Kitsune ears with glowing tips!
        box(4.4, 10.2, 5.8, 6.8, 14.4, 8.0, "main", rot=rot([5.6, 10.2, 6.8], "z", 12)),
        box(9.2, 10.2, 5.8, 11.6, 14.4, 8.0, "main", rot=rot([10.4, 10.2, 6.8], "z", -12)),
        box(4.7, 13.4, 6.0, 6.5, 15.0, 7.8, "trim"),
        box(9.5, 13.4, 6.0, 11.3, 15.0, 7.8, "trim"),
    ]
    tails_l = [
        # 2 lush fanning left Kitsune tails with bright spirit tips!
        box(2.0, 5.4, 6.0, 5.6, 11.2, 14.6, "main", rot=rot([6.5, 7.0, 6.5], "y", -22.5)),
        box(1.4, 9.2, 12.2, 4.6, 12.6, 15.6, "sub", emit=6),
        box(3.4, 8.2, 6.2, 6.8, 13.8, 14.8, "main", rot=rot([7.0, 8.2, 6.5], "x", 22.5)),
        box(3.6, 12.4, 12.4, 6.6, 15.4, 15.6, "glow", emit=8),
    ]
    tails_r = [
        # 2 lush fanning right Kitsune tails with bright spirit tips!
        box(10.4, 5.4, 6.0, 14.0, 11.2, 14.6, "main", rot=rot([9.5, 7.0, 6.5], "y", 22.5)),
        box(11.4, 9.2, 12.2, 14.6, 12.6, 15.6, "sub", emit=6),
        box(9.2, 8.2, 6.2, 12.6, 13.8, 14.8, "main", rot=rot([9.0, 8.2, 6.5], "x", 22.5)),
        box(9.4, 12.4, 12.4, 12.4, 15.4, 15.6, "glow", emit=8),
    ]
    orbs = [
        box(1.2, 7.0, 7.0, 3.2, 9.0, 9.0, "glow", emit=13),
        box(12.8, 7.0, 7.0, 14.8, 9.0, 9.0, "glow", emit=13),
        box(7.0, 7.0, 1.2, 9.0, 9.0, 3.2, "glow", emit=13),
        box(7.0, 7.0, 12.8, 9.0, 9.0, 14.8, "glow", emit=13),
    ]
    return {"body": body, "head": head, "tails_l": tails_l, "tails_r": tails_r, "orbs": orbs}

# ============================================================================
# 4. AURELIUS-IX (#88, Vivienne Vault's Golden Steampunk Robot)
# ============================================================================
BRASS_PALS = {
    "std": dict(main=0xE8B43C, sub=0xC87A32, accent=0x8C4A22, trim=0xFFF098, dark=0x342416, glow=0x68F4FF, boot=0x6E3E1C, eye=0x68F4FF, blush=0xFFE078),
    # Obsidian & Astral-Gold Automaton (Shiny!) — blackened volcanic-obsidian plating, rose-gold filigree, blazing diamond-blue plasma furnace & turquoise visor!
    "sh":  dict(main=0x242034, sub=0xE6A468, accent=0x42385E, trim=0xFFE684, dark=0x100E1C, glow=0x64F8FF, boot=0x181426, eye=0x64F8FF, blush=0xFFE288),
}
def brass_parts():
    body = [
        # Heavy gilded brass steampunk legs + riveted chest furnace + twin shoulder exhaust pipes!
        box(4.4, 0.0, 5.8, 7.4, 6.4, 10.2, "boot"),
        box(8.6, 0.0, 5.8, 11.6, 6.4, 10.2, "boot"),
        box(3.6, 6.2, 4.4, 12.4, 16.4, 11.6, "main"),
        box(4.6, 8.0, 3.8, 11.4, 14.4, 4.8, "sub"),     # brass furnace plate
        box(6.2, 9.6, 3.4, 9.8, 13.0, 4.4, "glow", emit=13), # blazing blue-gold furnace core!
        # Twin brass steam exhaust pipes rising behind shoulders!
        box(3.2, 14.8, 9.4, 5.2, 21.4, 11.4, "sub"),
        box(10.8, 14.8, 9.4, 12.8, 21.4, 11.4, "sub"),
        box(2.9, 20.6, 9.1, 5.5, 22.0, 11.7, "trim"),
        box(10.5, 20.6, 9.1, 13.1, 22.0, 11.7, "trim"),
    ]
    head = [
        box(4.4, 4.2, 4.4, 11.6, 11.4, 11.6, "main", faces={"north": "face"}),
        box(4.0, 10.8, 4.0, 12.0, 12.2, 12.0, "trim"),  # gilded brow crest
        box(6.8, 12.0, 6.8, 9.2, 14.6, 9.2, "sub"),     # brass pressure gauge finial!
        box(7.4, 14.4, 7.4, 8.6, 15.6, 8.6, "glow", emit=10),
    ]
    armr = [
        box(5.6, 8.8, 5.6, 10.4, 14.2, 10.4, "main"),   # heavy brass pauldron
        box(6.2, 4.6, 6.2, 9.8, 9.2, 9.8, "sub"),       # copper piston forearm
        box(5.4, 1.4, 5.2, 10.6, 5.4, 10.8, "trim"),    # gilded piston-gauntlet!
        box(6.8, 2.2, 4.6, 9.2, 4.6, 5.6, "glow", emit=10),
    ]
    arml = [
        box(5.6, 8.8, 5.6, 10.4, 14.2, 10.4, "main"),
        box(6.2, 4.6, 6.2, 9.8, 9.2, 9.8, "sub"),
        box(5.4, 1.4, 5.2, 10.6, 5.4, 10.8, "trim"),
        box(4.2, 2.4, 4.2, 5.8, 9.8, 11.8, "accent"),   # riveted brass buckler shield on left arm!
    ]
    gears = [
        # Spinning interlocking golden clockwork cogwheel on back!
        box(3.0, 6.4, 7.2, 13.0, 9.6, 8.8, "trim"),
        box(6.4, 3.0, 7.2, 9.6, 13.0, 8.8, "trim"),
        box(4.4, 4.4, 7.0, 11.6, 11.6, 9.0, "main"),
        box(6.6, 6.6, 6.8, 9.4, 9.4, 9.2, "glow", emit=10),
    ]
    return {"body": body, "head": head, "armr": armr, "arml": arml, "gears": gears}

def build_all(rp_root: Path, heads_dirs: list[Path]):
    tex_dir = rp_root / "assets/bm/textures/item"
    tex_dir.mkdir(parents=True, exist_ok=True)

    specs = [
        ("weevil",    "wv", WEEVIL_PALS, weevil_parts(), "cute",  "weevil_acorn",  "acorn", 0xB87A3A, 0xFFD25A, 0xFFF4B8),
        ("bloop",     "bp", BLOOP_PALS,  bloop_parts(),  "cute",  "bloop_shell",   "shell", 0x2692B8, 0x68F8FF, 0xFFFFFF),
        ("kitsy",     "kt", KITSY_PALS,  kitsy_parts(),  "fox",   "kitsy_bell",    "bell",  0xFF98C4, 0xFFE078, 0xFFFFFF),
        ("brasswork", "bw", BRASS_PALS,  brass_parts(),  "visor", "brasswork_key", "key",   0xC87A32, 0xFFD25A, 0x68F4FF),
    ]
    for key, pre, pals, parts, eye_st, item_id, icon_kind, ic_bg, ic_fg, ic_hi in specs:
        for pk, pal in pals.items():
            tname = f"{pre}_tex_{pk}"
            write_png(tex_dir / f"{tname}.png", 64, 64, make_atlas(pal, eye_st, pk == "sh"))
            for role, els in parts.items():
                save_model(rp_root, f"{pre}_{role}_{pk}", tname, els)
        # Flat 16x16 summon item
        write_png(tex_dir / f"{item_id}.png", 16, 16, make_icon_16(ic_bg, ic_fg, ic_hi, icon_kind))
        save_flat(rp_root, item_id)
        # 32x32 Portrait icon!
        first_pal = next(iter(pals.values()))
        portrait = make_portrait_32(first_pal, key)
        for hd in heads_dirs:
            write_png(hd / f"{key}.png", 32, 32, portrait)
    print("mythic_pack_art: generated Weevil, Bloop, Kitsy (4 seasons + Shiny), and Aurelius-IX models, items & 32x32 portraits OK!")
