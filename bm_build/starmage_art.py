"""
8.3b: LYRA, THE STARLIGHT MAGE — Mythical Follower #81 Art Asset Generator.

Cute, expressive, non-evil hooded female mage counterpart to the Watchful Witch
(oversized starry pointed hood like Cecil, sparkling 64x64 pixel-art starry eyes
with calm/blink/happy/cast expressions, cute bangs & side braids, layered starry
scholar dress + scalloped capelet, Crescent Starlight Wand, floating open
Starlight Grimoire, and orbiting constellation halo).

6 articulated parts (all strictly within [-16, 32], connected rigkit geometry,
light_emission: 0 on cloth/hood/skin — emissive only on tiny star crystal & runes!):
  - sm_body_<pal>              (layered starry scholar dress, capelet, boots, ribbon)
  - sm_head_<pal>[_blink|_happy|_cast]  (expressive face, braids, oversized pointed starry hood)
  - sm_armr_<pal>              (right arm + Crescent Starlight Wand)
  - sm_arml_<pal>              (left arm gesturing gracefully)
  - sm_book_<pal>              (floating open Starlight Grimoire + hovering rune)
  - sm_halo_<pal>              (4 orbiting golden constellation stars)

6 palettes:
  std  = Starlight Lavender (midnight indigo, soft lavender, cream-gold trim)
  sh   = Celestial Dawn (Shiny: pearlescent rose-gold, cloud white, sakura hair)
  c1   = Moonlit Sapphire (royal cobalt, frost silver)
  c2   = Sakura Blossom (cherry blush, ivory cream)
  c3   = Emerald Astral (purified sage emerald, champagne gold)
  c4   = Solar Solstice (warm honey-amber, sunset coral, white)

Plus:
  - 32x32 portrait icon (starmage.png) for Party HUD & Follower Dex
  - 16x16 flat pixel-art summon item (starmage_grimoire.png)
  - Chibi Doll (sm_doll) & Golden Doll (sm_gold_doll)
  - Starlight Bolt projectile VFX (sm_starbolt)
"""
import json, math, os, struct, zlib
from pathlib import Path

# ----------------------------------------------------------------------------
# Pure-stdlib PNG writer (no PIL dependency)
# ----------------------------------------------------------------------------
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

def lerp(c1, c2, t: float):
    return (int(c1[0] + (c2[0] - c1[0]) * t), int(c1[1] + (c2[1] - c1[1]) * t), int(c1[2] + (c2[2] - c1[2]) * t), int(c1[3] + (c2[3] - c1[3]) * t))

# ----------------------------------------------------------------------------
# Palettes
# ----------------------------------------------------------------------------
PALETTES = {
    "std": dict(
        robe_dark=0x382868, robe_mid=0x5C46A4, robe_hi=0x8A72D2,
        cape=0x4A3688, trim=0xF5D978, trim_hi=0xFFF2B8,
        cream=0xF6F0FA, ribbon=0xE878C8, boot=0x3A2852,
        skin=0xFDE0CE, skin_sh=0xEBBCA4, blush=0xF898A8,
        hair=0xDCD0F8, hair_sh=0xB4A2DF, hair_hi=0xF5EEFF,
        eye_dark=0x3C1E78, eye_mid=0x8A58F0, eye_glow=0xFFE484,
        star=0xFFE578, star_hi=0xFFFCE0, book=0x52348E, page=0xFAF2DE,
    ),
    "sh": dict(
        # Celestial Eclipse Star-Witch (Shiny!) — starry pitch-midnight indigo velvet cloak with 24k gold constellations, snow-platinum ponytail & glowing aqua-gold eyes!
        robe_dark=0x160E34, robe_mid=0x2C1B62, robe_hi=0x6644B4,
        cape=0x1E1248, trim=0xFFE47A, trim_hi=0xFFFFDC,
        cream=0xF4F8FF, ribbon=0x6CF4FF, boot=0x1A1238,
        skin=0xFFE4D4, skin_sh=0xEEC2AC, blush=0xFF88BE,
        hair=0xF2FAFF, hair_sh=0xBDD8F8, hair_hi=0xFFFFFF,
        eye_dark=0x10587A, eye_mid=0x5CF6FF, eye_glow=0xFFF696,
        star=0x78F8FF, star_hi=0xFFFFFF, book=0x221452, page=0xFFFBE8,
    ),
    "c1": dict(
        robe_dark=0x1E3068, robe_mid=0x3658A8, robe_hi=0x6A92DC,
        cape=0x284488, trim=0xD4E8FF, trim_hi=0xF6FBFF,
        cream=0xEEF6FF, ribbon=0x7CD0FF, boot=0x1E2A4E,
        skin=0xFDE0CE, skin_sh=0xEBBCA4, blush=0xF898A8,
        hair=0xC8DCFA, hair_sh=0x96B4E2, hair_hi=0xEEF6FF,
        eye_dark=0x1A3478, eye_mid=0x4E94F8, eye_glow=0xDCF4FF,
        star=0x9EE2FF, star_hi=0xFFFFFF, book=0x2C468C, page=0xF6F8FF,
    ),
    "c2": dict(
        robe_dark=0x8C3C62, robe_mid=0xCE6C96, robe_hi=0xF2A6C4,
        cape=0xAE547C, trim=0xFFE29A, trim_hi=0xFFF8D6,
        cream=0xFFF4F8, ribbon=0xFF88B4, boot=0x6A304C,
        skin=0xFFE2D0, skin_sh=0xEEC0A8, blush=0xFF92A8,
        hair=0xFFD0E2, hair_sh=0xE49CB8, hair_hi=0xFFF2F7,
        eye_dark=0x74224A, eye_mid=0xE868A0, eye_glow=0xFFE8A4,
        star=0xFFE08C, star_hi=0xFFFCE8, book=0xA44872, page=0xFFF6EC,
    ),
    "c3": dict(
        robe_dark=0x1E5648, robe_mid=0x388C72, robe_hi=0x70C6A4,
        cape=0x2A705C, trim=0xF6DC84, trim_hi=0xFFF4C2,
        cream=0xF2FCF6, ribbon=0xA4F4B8, boot=0x1B4036,
        skin=0xFDE0CE, skin_sh=0xEBBCA4, blush=0xF898A8,
        hair=0xD4F8E2, hair_sh=0x9CD4B4, hair_hi=0xF2FFF6,
        eye_dark=0x18563E, eye_mid=0x4AD496, eye_glow=0xFFE88A,
        star=0xA6FFD4, star_hi=0xF4FFF8, book=0x286C56, page=0xF8F6E6,
    ),
    "c4": dict(
        robe_dark=0x8A4224, robe_mid=0xD6783A, robe_hi=0xF8B464,
        cape=0xB25A2E, trim=0xFFF0A6, trim_hi=0xFFFFE0,
        cream=0xFFF9EE, ribbon=0xFF7058, boot=0x6A321A,
        skin=0xFDE0CE, skin_sh=0xEBBCA4, blush=0xF898A8,
        hair=0xFFE8B4, hair_sh=0xE2BA74, hair_hi=0xFFF8E0,
        eye_dark=0x7A3214, eye_mid=0xF49438, eye_glow=0xFFF6A8,
        star=0xFFE866, star_hi=0xFFFFEC, book=0xA85026, page=0xFFF8E6,
    ),
}

# ----------------------------------------------------------------------------
# 64x64 Texture Atlas Generator
# Layout:
#   [ 0..15,  0..15] Face front (16x16 expressive cute starry anime-MC eyes!)
#   [16..31,  0..15] Skin & bangs / side hair
#   [32..47,  0..15] Starry hood / cape cloth (rich woven gradient + tiny stars)
#   [48..63,  0..15] Starry robe skirt (vertical pleats + gold hem + twinkling stars)
#   [ 0..15, 16..31] Hair braids & back hair (silky vertical strands)
#   [16..31, 16..31] Gold trim & clasp & wand shaft
#   [32..47, 16..31] Cream blouse / ribbon / lace
#   [48..63, 16..31] Boots & sleeve cuffs
#   [ 0..15, 32..47] Grimoire cover (constellation gold emblem)
#   [16..31, 32..47] Grimoire open parchment pages (tiny magic script lines)
#   [32..47, 32..47] Glowing star crystal / starbolt core
#   [48..63, 32..47] Ribbon accent solid / soft sheen
# ----------------------------------------------------------------------------
def make_atlas(pal: dict, expr: str = "calm"):
    W, H = 64, 64
    img = [[rgba(pal["robe_mid"]) for _ in range(W)] for _ in range(H)]

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(x, y, c)

    skin = rgba(pal["skin"])
    skin_sh = rgba(pal["skin_sh"])
    blush = rgba(pal["blush"])
    hair = rgba(pal["hair"])
    hair_sh = rgba(pal["hair_sh"])
    hair_hi = rgba(pal["hair_hi"])
    robe_d = rgba(pal["robe_dark"])
    robe_m = rgba(pal["robe_mid"])
    robe_h = rgba(pal["robe_hi"])
    cape = rgba(pal["cape"])
    trim = rgba(pal["trim"])
    trim_h = rgba(pal["trim_hi"])
    cream = rgba(pal["cream"])
    rib = rgba(pal["ribbon"])
    boot = rgba(pal["boot"])
    ed = rgba(pal["eye_dark"])
    em = rgba(pal["eye_mid"])
    eg = rgba(pal["eye_glow"])
    star = rgba(pal["star"])
    star_h = rgba(pal["star_hi"])
    book = rgba(pal["book"])
    page = rgba(pal["page"])
    white = (255, 255, 255, 255)

    # 1. [0..15, 0..15] 8.3i: CECIL-STYLE DARK HOOD FACE CAVITY!
    # Face concealed in velvety midnight shadow under her hood, with big cutesy bright
    # golden-yellow eyes + tiny white sparkles, rosy pink blush cheeks, and a cute little smile!
    void_bg   = (14, 10, 24, 255)
    void_edge = (24, 16, 40, 255)
    eye_yel   = (255, 224, 64, 255)
    eye_gold  = (244, 178, 28, 255)
    eye_hi    = (255, 248, 178, 255)
    blush_dk  = (216, 98, 134, 255)
    blush_lt  = (248, 136, 168, 255)
    smile_c   = (255, 212, 192, 255)

    rect(0, 0, 16, 16, void_bg)
    for x in range(16):
        put(x, 0, void_edge); put(x, 15, void_edge)
    for y in range(16):
        put(0, y, void_edge); put(15, y, void_edge)

    # Eyes (left x=3..6, right x=9..12, y=6..10) — glowing cute yellow eyes with tiny white sparkles!
    if expr == "blink":
        for x0 in (3, 9):
            put(x0, 8, eye_gold); put(x0 + 1, 9, eye_yel); put(x0 + 2, 9, eye_yel); put(x0 + 3, 8, eye_gold)
    elif expr == "happy":
        # Joyful curved ^_^ bright yellow giggle eyes!
        for x0 in (3, 9):
            put(x0, 9, eye_gold); put(x0 + 1, 7, eye_yel); put(x0 + 2, 7, eye_yel); put(x0 + 3, 9, eye_gold)
            put(x0 + 1, 8, eye_hi); put(x0 + 2, 8, eye_hi)
            put(x0 + 1, 6, white)  # tiny happy sparkle
    else:
        for x0 in (3, 9):
            # Rounded cute yellow glowing eyes
            put(x0 + 1, 6, eye_gold); put(x0 + 2, 6, eye_gold)
            for dx in range(4):
                put(x0 + dx, 7, eye_yel)
                put(x0 + dx, 8, eye_yel)
                put(x0 + dx, 9, eye_hi if dx in (1, 2) else eye_gold)
            put(x0 + 1, 10, eye_gold); put(x0 + 2, 10, eye_gold)
            # Crisp white starlight sparkles inside each yellow eye!
            put(x0 + 1, 7, white)
            put(x0 + 2, 9, white)
            if expr == "cast":
                put(x0 + 2, 7, white)

    # Soft rosy blush glowing gently in the hood shadow
    put(2, 10, blush_dk); put(3, 10, blush_lt); put(4, 10, blush_dk)
    put(11, 10, blush_dk); put(12, 10, blush_lt); put(13, 10, blush_dk)

    # Cute little smile peeking out in the shadow!
    if expr == "happy":
        # Open giggling 'D' / 'w' smile!
        put(6, 11, smile_c); put(7, 12, smile_c); put(8, 12, smile_c); put(9, 11, smile_c)
        put(7, 11, blush_lt); put(8, 11, blush_lt)
    elif expr == "cast":
        put(7, 11, smile_c); put(8, 11, smile_c)
        put(7, 12, blush_lt); put(8, 12, blush_lt)
    else:
        put(6, 11, blush_dk); put(7, 12, smile_c); put(8, 12, smile_c); put(9, 11, blush_dk)

    # 2. [16..31, 0..15] Skin + side hair texture
    rect(16, 0, 32, 16, skin)
    for y in range(16):
        for x in range(16, 32):
            if y < 6 or x < 18 or x > 29:
                put(x, y, hair_hi if (x + y) % 5 == 0 else (hair_sh if y % 4 == 3 else hair))

    # 3. [32..47, 0..15] Starry Hood / Cape Cloth (deep cosmos + tiny gold stars)
    for y in range(16):
        t = y / 15.0
        base = lerp(robe_h, robe_d, t)
        for x in range(32, 48):
            c = shade(base, 0.94 if (x + y) % 2 == 0 else 1.03)
            if y >= 14:
                c = trim_h if x % 2 == 0 else trim
            put(x, y, c)
    for sx, sy in ((35, 3), (42, 5), (38, 9), (45, 11), (34, 12)):
        put(sx, sy, star_h)
        put(sx + 1, sy, lerp(robe_m, star, 0.5))

    # 4. [48..63, 0..15] Starry Pleated Dress Skirt + Gold Hem
    for y in range(16):
        t = y / 15.0
        for x in range(48, 64):
            pleat = 0.88 if (x - 48) % 4 == 0 else (1.08 if (x - 48) % 4 == 2 else 1.0)
            base = lerp(robe_m, robe_d, t)
            c = shade(base, pleat)
            if y in (13, 14):
                c = trim_h if (x % 2 == 0) else trim
            elif y == 15:
                c = cream
            put(x, y, c)
    for sx, sy in ((51, 4), (58, 6), (54, 9), (61, 10), (50, 11)):
        put(sx, sy, star_h)

    # 5. [0..15, 16..31] Hair Braids & Back Hair
    for y in range(16, 32):
        for x in range(16):
            band = (x + (y // 2)) % 4
            c = hair_hi if band == 0 else (hair_sh if band == 3 else hair)
            put(x, y, c)

    # 6. [16..31, 16..31] Gold Trim & Wand Shaft
    for y in range(16, 32):
        for x in range(16, 32):
            c = trim_h if (x + y) % 4 == 0 else (shade(trim, 0.82) if (x + y) % 4 == 3 else trim)
            put(x, y, c)

    # 7. [32..47, 16..31] Cream Collar / Blouse + Ribbon Bow
    for y in range(16, 32):
        for x in range(32, 48):
            c = shade(cream, 0.96 if (x + y) % 2 == 0 else 1.0)
            if 22 <= y <= 26 and 37 <= x <= 42:
                c = rib
            if y == 24 and x in (39, 40):
                c = trim_h
            put(x, y, c)

    # 8. [48..63, 16..31] Cozy Boots & Cuffs
    for y in range(16, 32):
        for x in range(48, 64):
            c = trim if y in (16, 17) else (shade(boot, 1.12) if y < 22 else boot)
            put(x, y, c)

    # 9. [0..15, 32..47] Starlight Grimoire Cover
    for y in range(32, 48):
        for x in range(16):
            border = x in (0, 1, 14, 15) or y in (32, 33, 46, 47)
            c = trim if border else shade(book, 0.95 if (x + y) % 2 == 0 else 1.05)
            put(x, y, c)
    # Center gold 4-point star emblem on cover
    for dx, dy in ((0,0),(-1,0),(1,0),(0,-1),(0,1),(-2,0),(2,0),(0,-2),(0,2)):
        put(8 + dx, 40 + dy, star_h if abs(dx) + abs(dy) <= 1 else trim)

    # 10. [16..31, 32..47] Open Parchment Pages with Starry Runes
    for y in range(32, 48):
        for x in range(16, 32):
            c = shade(page, 0.92 if x in (16, 31) else 1.0)
            if y in (35, 38, 41, 44) and 18 <= x <= 29 and x != 24:
                c = lerp(page, robe_m, 0.55) if (x % 3 != 0) else c
            put(x, y, c)

    # 11. [32..47, 32..47] Glowing Star Crystal / Rune Core
    for y in range(32, 48):
        for x in range(32, 48):
            d = math.hypot(x - 39.5, y - 39.5) / 8.0
            c = lerp(star_h, star, min(1.0, d))
            put(x, y, c)

    # 12. [48..63, 32..47] Ribbon Solid Accent
    for y in range(32, 48):
        for x in range(48, 64):
            put(x, y, shade(rib, 1.08 if y < 38 else 0.92))

    return img

# ----------------------------------------------------------------------------
# Geometry Helper (strict [-16, 32] check!)
# ----------------------------------------------------------------------------
UV_REGIONS = {
    "face":   [0, 0, 4, 4],
    "skin":   [4, 0, 8, 4],
    "hood":   [8, 0, 12, 4],
    "skirt":  [12, 0, 16, 4],
    "hair":   [0, 4, 4, 8],
    "gold":   [4, 4, 8, 8],
    "cream":  [8, 4, 12, 8],
    "boot":   [12, 4, 16, 8],
    "book":   [0, 8, 4, 12],
    "page":   [4, 8, 8, 12],
    "star":   [8, 8, 12, 12],
    "ribbon": [12, 8, 16, 12],
}

def box(x0, y0, z0, x1, y1, z1, tex="hood", faces=None, rot=None, emit=0):
    for v in (x0, y0, z0, x1, y1, z1):
        assert -16.0 <= v <= 32.0, f"Out of [-16,32] bounds: {(x0,y0,z0,x1,y1,z1)}"
    fdict = {}
    for fn in ("north", "south", "east", "west", "up", "down"):
        tkey = (faces or {}).get(fn, tex)
        fdict[fn] = {"uv": UV_REGIONS[tkey], "texture": "#0"}
    el = {"from": [round(x0, 3), round(y0, 3), round(z0, 3)],
          "to":   [round(x1, 3), round(y1, 3), round(z1, 3)],
          "faces": fdict}
    if rot is not None:
        el["rotation"] = rot
    if emit > 0:
        el["light_emission"] = emit
    return el

def rot_spec(origin, axis, angle):
    return {"origin": [round(v, 3) for v in origin], "axis": axis, "angle": angle}

def save_model(rp_root: Path, name: str, tex_name: str, elements: list):
    mpath = rp_root / "assets" / "bm" / "models" / "item" / f"{name}.json"
    mpath.parent.mkdir(parents=True, exist_ok=True)
    mpath.write_text(json.dumps({
        "texture_size": [64, 64],
        "textures": {"0": f"bm:item/{tex_name}"},
        "elements": elements,
    }, separators=(",", ":")), encoding="utf-8")

    ipath = rp_root / "assets" / "bm" / "items" / f"{name}.json"
    ipath.parent.mkdir(parents=True, exist_ok=True)
    ipath.write_text(json.dumps({
        "model": {"type": "minecraft:model", "model": f"bm:item/{name}"}
    }, separators=(",", ":")), encoding="utf-8")

def save_flat_item(rp_root: Path, name: str):
    mpath = rp_root / "assets" / "bm" / "models" / "item" / f"{name}.json"
    mpath.parent.mkdir(parents=True, exist_ok=True)
    mpath.write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"bm:item/{name}"}
    }, separators=(",", ":")), encoding="utf-8")
    ipath = rp_root / "assets" / "bm" / "items" / f"{name}.json"
    ipath.parent.mkdir(parents=True, exist_ok=True)
    ipath.write_text(json.dumps({
        "model": {"type": "minecraft:model", "model": f"bm:item/{name}"}
    }, separators=(",", ":")), encoding="utf-8")

# ----------------------------------------------------------------------------
# Model Parts (centered around X=8, Z=8; Y=0 is feet on body)
# ----------------------------------------------------------------------------
def build_body_elements():
    els = []
    # Cozy boots peeking under bell skirt
    els.append(box(5.0, 0.0, 6.2, 7.6, 3.0, 9.8, "boot"))
    els.append(box(8.4, 0.0, 6.2, 11.0, 3.0, 9.8, "boot"))
    # Layered bell skirt (flared starry dress, 3 overlapping tiers for plush silhouette!)
    els.append(box(3.4, 2.2, 3.8, 12.6, 6.4, 12.2, "skirt"))
    els.append(box(4.2, 6.0, 4.5, 11.8, 9.8, 11.5, "skirt"))
    els.append(box(5.0, 9.4, 5.2, 11.0, 12.6, 10.8, "skirt"))
    # Gold waist belt & front bow accent
    els.append(box(4.8, 11.4, 5.0, 11.2, 12.6, 11.0, "gold"))
    els.append(box(6.8, 11.1, 4.5, 9.2, 12.7, 5.3, "ribbon"))
    # Fitted scholar bodice with cream front panel
    els.append(box(5.1, 12.4, 5.5, 10.9, 17.6, 10.5, "hood", faces={"north": "cream"}))
    # Scalloped starry shoulder capelet (front, back, left, right drapes)
    els.append(box(4.0, 14.6, 4.6, 12.0, 17.8, 11.4, "hood"))
    # Back flowing cape hem (gentle tilt back!)
    els.append(box(4.2, 7.2, 10.4, 11.8, 16.0, 12.0, "hood", rot=rot_spec([8, 16.0, 10.8], "x", 10)))
    # Cute collar & gold star brooch at throat
    els.append(box(5.8, 17.2, 5.4, 10.2, 18.4, 10.4, "cream"))
    els.append(box(7.2, 16.4, 4.3, 8.8, 18.0, 5.1, "gold"))
    els.append(box(7.5, 16.7, 4.1, 8.5, 17.7, 4.5, "star", emit=6))
    return els

def build_head_elements():
    # 8.3i: CECIL-STYLE DEEP HOOD + BOUNCY PONYTAIL STICKING OUT BACK!
    # Centered around [8, 8, 8], face recessed inside deep dark hood shadow (with glowing yellow sparkling eyes!)
    els = []
    # Recessed dark hood face interior (face on NORTH = -Z, slightly emissive so sparkling yellow eyes glow in the dark!)
    els.append(box(4.2, 3.4, 4.4, 11.8, 10.8, 11.6, "hood",
                   faces={"north": "face"}, emit=7))
    # Deep Cecil-style enclosing hood shell (projects forward to shadow her face!)
    els.append(box(3.0, 2.6, 3.0, 13.0, 4.2, 12.8, "hood"))   # cozy lower hood collar rim
    els.append(box(2.4, 3.6, 2.8, 4.4, 12.0, 13.0, "hood"))   # deep left hood cheek wall
    els.append(box(11.6, 3.6, 2.8, 13.6, 12.0, 13.0, "hood")) # deep right hood cheek wall
    els.append(box(3.0, 3.4, 11.4, 13.0, 12.2, 13.4, "hood")) # hood back
    els.append(box(2.6, 10.6, 2.2, 13.4, 13.0, 13.2, "hood")) # deep overhanging Cecil brow!
    els.append(box(3.4, 11.2, 1.8, 12.6, 12.6, 3.2, "hood", rot=rot_spec([8, 12.0, 3.2], "x", -15)))  # angled brow lip
    # Gold trimmed front hood arch
    els.append(box(2.7, 10.4, 2.0, 13.3, 11.3, 2.7, "gold"))
    els.append(box(2.3, 3.8, 2.5, 3.2, 11.2, 3.3, "gold"))
    els.append(box(12.8, 3.8, 2.5, 13.7, 11.2, 3.3, "gold"))
    # Jaunty pointed mage hood cone tilting playfully back (3 stepped tiers!)
    els.append(box(4.2, 12.4, 5.2, 11.8, 15.8, 13.2, "hood", rot=rot_spec([8, 12.4, 9.2], "x", 15)))
    els.append(box(5.4, 15.2, 7.4, 10.6, 18.6, 13.6, "hood", rot=rot_spec([8, 15.2, 10.6], "x", 22.5)))
    els.append(box(6.6, 17.8, 9.8, 9.4, 20.6, 13.8, "hood", rot=rot_spec([8, 17.8, 11.8], "x", 30)))
    # Dangling golden star charm at tip of pointed hood!
    els.append(box(7.3, 18.8, 13.0, 8.7, 20.4, 14.4, "gold"))
    els.append(box(7.6, 17.4, 13.2, 8.4, 18.8, 14.0, "star", emit=10))
    # CUTE BOUNCY PONYTAIL STICKING OUT FROM UNDER THE BACK OF THE HOOD!
    els.append(box(6.6, 6.2, 12.8, 9.4, 8.4, 14.6, "ribbon"))  # cute pink/gold star hair-tie scrunchy!
    els.append(box(7.4, 6.8, 14.4, 8.6, 8.0, 15.0, "star", emit=8))  # tiny star pin on hair-tie
    els.append(box(6.2, 4.4, 13.8, 9.8, 8.6, 17.2, "hair", rot=rot_spec([8, 7.2, 13.8], "x", -22.5)))  # puffy upper ponytail
    els.append(box(6.5, 1.0, 15.4, 9.5, 5.6, 18.4, "hair", rot=rot_spec([8, 5.2, 16.0], "x", -15)))    # cascading mid ponytail
    els.append(box(7.0, -1.2, 16.4, 9.0, 2.0, 18.6, "hair", rot=rot_spec([8, 1.8, 17.0], "x", -8)))    # bouncy tapered tail tip!
    return els

def build_armr_elements():
    # Right arm + Crescent Starlight Wand (pivot around [8, 12, 8])
    els = []
    # Flared starry mage sleeve + gold cuff + small hand
    els.append(box(6.4, 7.2, 6.4, 9.6, 13.4, 9.6, "hood"))
    els.append(box(6.2, 6.6, 6.2, 9.8, 7.6, 9.8, "gold"))
    els.append(box(6.8, 5.2, 6.8, 9.2, 6.8, 9.2, "skin"))
    # Crescent Starlight Wand held forward-up!
    els.append(box(7.4, 3.0, 2.0, 8.6, 16.5, 3.2, "gold", rot=rot_spec([8, 6.0, 6.8], "x", -22.5)))
    # Crescent moon cradle at wand tip
    els.append(box(6.2, 15.6, 0.2, 9.8, 16.8, 1.4, "gold"))
    els.append(box(5.6, 16.6, 0.2, 6.8, 19.4, 1.4, "gold"))
    els.append(box(9.2, 16.6, 0.2, 10.4, 19.4, 1.4, "gold"))
    # Glowing Starlight Crystal nested inside crescent!
    els.append(box(7.1, 17.0, 0.1, 8.9, 18.8, 1.6, "star", emit=12))
    els.append(box(7.6, 16.4, 0.3, 8.4, 19.4, 1.4, "star", emit=12))
    els.append(box(6.5, 17.5, 0.3, 9.5, 18.3, 1.4, "star", emit=12))
    return els

def build_arml_elements():
    # Left arm gesturing gracefully toward her orbiting Grimoire!
    els = []
    els.append(box(6.4, 7.4, 6.4, 9.6, 13.4, 9.6, "hood"))
    els.append(box(6.2, 6.8, 6.2, 9.8, 7.8, 9.8, "gold"))
    els.append(box(6.8, 5.4, 6.8, 9.2, 7.0, 9.2, "skin"))
    return els

def build_book_elements():
    # Floating open Starlight Grimoire (centered around [8, 8, 8])
    els = []
    # Spine
    els.append(box(7.2, 6.4, 5.2, 8.8, 7.6, 10.8, "book"))
    # Left & right open covers tilted up like open wings
    els.append(box(3.4, 6.8, 5.0, 7.6, 7.6, 11.0, "book", rot=rot_spec([7.5, 7.2, 8.0], "z", -22.5)))
    els.append(box(8.4, 6.8, 5.0, 12.6, 7.6, 11.0, "book", rot=rot_spec([8.5, 7.2, 8.0], "z", 22.5)))
    # Open parchment pages
    els.append(box(3.8, 7.5, 5.4, 7.6, 8.4, 10.6, "page", rot=rot_spec([7.5, 7.5, 8.0], "z", -22.5)))
    els.append(box(8.4, 7.5, 5.4, 12.2, 8.4, 10.6, "page", rot=rot_spec([8.5, 7.5, 8.0], "z", 22.5)))
    # Floating miniature constellation star hovering above the open pages!
    els.append(box(7.2, 10.2, 7.2, 8.8, 11.8, 8.8, "star", emit=12))
    els.append(box(6.5, 10.7, 7.6, 9.5, 11.3, 8.4, "star", emit=12))
    els.append(box(7.6, 9.5, 7.6, 8.4, 12.5, 8.4, "star", emit=12))
    return els

def build_halo_elements():
    # Delicate constellation ring of 4 orbiting golden stars (centered around [8, 8, 8])
    els = []
    # Thin golden constellation arcs
    els.append(box(3.0, 7.6, 7.6, 13.0, 8.4, 8.4, "gold"))
    els.append(box(7.6, 3.0, 7.6, 8.4, 13.0, 8.4, "gold"))
    # 4 glowing constellation stars at cardinal points
    for cx, cy in ((8.0, 14.2), (8.0, 1.8), (1.8, 8.0), (14.2, 8.0)):
        els.append(box(cx - 1.1, cy - 1.1, 7.2, cx + 1.1, cy + 1.1, 8.8, "star", emit=12))
        els.append(box(cx - 1.8, cy - 0.4, 7.6, cx + 1.8, cy + 0.4, 8.4, "gold", emit=8))
        els.append(box(cx - 0.4, cy - 1.8, 7.6, cx + 0.4, cy + 1.8, 8.4, "gold", emit=8))
    return els

def build_starbolt_elements():
    # Spinning 3D 6-pointed starlight bolt projectile!
    els = []
    els.append(box(6.2, 6.2, 6.2, 9.8, 9.8, 9.8, "star", emit=15))
    els.append(box(4.0, 7.2, 7.2, 12.0, 8.8, 8.8, "star", emit=14))
    els.append(box(7.2, 4.0, 7.2, 8.8, 12.0, 8.8, "star", emit=14))
    els.append(box(7.2, 7.2, 4.0, 8.8, 8.8, 12.0, "star", emit=14))
    return els

def build_doll_elements():
    # Cute compact chibi doll of Lyra (one piece!)
    els = []
    els.append(box(5.0, 0.0, 5.2, 11.0, 5.2, 10.8, "skirt"))
    els.append(box(5.6, 5.0, 5.8, 10.4, 8.6, 10.2, "hood", faces={"north": "cream"}))
    els.append(box(4.6, 8.4, 4.6, 11.4, 15.0, 11.4, "hair", faces={"north": "face"}))
    els.append(box(3.8, 13.8, 3.8, 12.2, 15.8, 12.2, "hood"))
    els.append(box(5.2, 15.6, 5.6, 10.8, 18.6, 11.6, "hood", rot=rot_spec([8, 15.6, 8.6], "x", 15)))
    els.append(box(6.6, 18.2, 7.8, 9.4, 20.4, 11.4, "gold"))
    els.append(box(11.4, 4.4, 5.4, 13.4, 11.4, 7.4, "gold"))
    els.append(box(11.6, 11.2, 5.6, 13.2, 12.8, 7.2, "star", emit=10))
    return els

# ----------------------------------------------------------------------------
# 16x16 Flat Pixel-Art Item Icon: Lyra's Starlight Grimoire
# ----------------------------------------------------------------------------
def make_grimoire_icon():
    W, H = 16, 16
    T = (0, 0, 0, 0)
    img = [[T for _ in range(W)] for _ in range(H)]
    outline = (36, 22, 74, 255)
    cov_d   = (66, 44, 128, 255)
    cov_m   = (104, 76, 184, 255)
    cov_h   = (146, 118, 224, 255)
    gold    = (248, 214, 108, 255)
    gold_h  = (255, 246, 188, 255)
    page    = (248, 240, 220, 255)
    star    = (255, 238, 138, 255)
    rib     = (236, 122, 204, 255)

    for y in range(2, 14):
        for x in range(3, 13):
            if y in (2, 13) or x in (3, 12):
                img[y][x] = outline
            elif x == 4:
                img[y][x] = cov_d
            elif y == 12 and 5 <= x <= 11:
                img[y][x] = page
            elif y == 3 or x == 11:
                img[y][x] = cov_h
            else:
                img[y][x] = cov_m
    # Gold corner clasps
    for cx, cy in ((4, 3), (11, 3), (4, 11), (11, 11)):
        img[cy][cx] = gold
    # Bookmark ribbon peeking bottom
    img[13][7] = rib; img[14][7] = rib; img[14][8] = rib
    # Shining 4-point star emblem on cover
    img[7][8] = gold_h
    for dx, dy in ((-1,0),(1,0),(0,-1),(0,1)):
        img[7 + dy][8 + dx] = star
    for dx, dy in ((-2,0),(2,0),(0,-2),(0,2)):
        img[7 + dy][8 + dx] = gold
    # Tiny twinkling sparkles outside the book
    img[2][14] = gold_h; img[4][1] = star; img[11][14] = star
    return img

# ----------------------------------------------------------------------------
# 32x32 Pixel-Art Portrait Icon: starmage.png (for Party HUD & Follower Dex!)
# ----------------------------------------------------------------------------
def make_portrait_32():
    W, H = 32, 32
    T = (0, 0, 0, 0)
    img = [[T for _ in range(W)] for _ in range(H)]

    out    = (32, 20, 62, 255)
    hood_d = (56, 40, 108, 255)
    hood_m = (94, 72, 168, 255)
    hood_h = (138, 116, 214, 255)
    gold   = (246, 216, 118, 255)
    gold_h = (255, 246, 192, 255)
    skin   = (253, 224, 206, 255)
    skin_s = (234, 190, 166, 255)
    blush  = (248, 152, 170, 255)
    hair   = (220, 208, 248, 255)
    hair_s = (176, 158, 222, 255)
    hair_h = (246, 240, 255, 255)
    eye_d  = (56, 28, 118, 255)
    eye_m  = (142, 92, 242, 255)
    eye_g  = (255, 228, 132, 255)
    white  = (255, 255, 255, 255)
    rib    = (232, 120, 200, 255)

    def p(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    # Pointed starry hood silhouette (y=2..29)
    for y in range(2, 30):
        if y < 9:
            hw = 2 + (y - 2) * 1.4
            cx = 16 + (8 - y) * 0.65
        elif y < 14:
            hw = 11 + (y - 9) * 0.6
            cx = 16
        else:
            hw = 13 - (y - 14) * 0.12
            cx = 16
        x0, x1 = int(cx - hw), int(cx + hw)
        for x in range(x0, x1 + 1):
            if x == x0 or x == x1 or y == 2 or y == 29:
                p(x, y, out)
            else:
                c = hood_h if (y < 12 and x < cx) else (hood_d if x > cx + 4 else hood_m)
                p(x, y, c)

    # Gold hood trim arch framing the face
    for y in range(11, 27):
        for x in range(7, 25):
            if y == 11 or x in (7, 24):
                p(x, y, gold)
    p(15, 11, gold_h); p(16, 11, gold_h)

    # 8.3i: Dark Cecil-style hooded face interior (x=8..23, y=12..26) with bright sparkling yellow eyes, rosy blush & cute smile!
    void_bg = (14, 10, 24, 255)
    void_e  = (26, 18, 44, 255)
    yel     = (255, 226, 68, 255)
    yel_d   = (240, 174, 26, 255)
    yel_h   = (255, 250, 184, 255)
    for y in range(12, 27):
        for x in range(8, 24):
            p(x, y, void_e if (y in (12, 26) or x in (8, 23)) else void_bg)

    # Cute bouncing ponytail peeking out the side-back of the hood!
    for y in range(17, 28):
        for x in range(25, 30):
            if (y == 17 and x > 27) or (y == 27 and x < 27):
                continue
            p(x, y, hair_h if (x == 26 and y % 3 == 0) else (hair_s if x == 29 else hair))
    p(25, 18, rib); p(26, 18, rib); p(26, 19, gold_h)

    # Big cutesy glowing yellow eyes with tiny white sparkles! (left x=10..13, right x=18..21, y=17..21)
    for x0 in (10, 18):
        p(x0 + 1, 17, yel_d); p(x0 + 2, 17, yel_d)
        for dx in range(4):
            p(x0 + dx, 18, yel)
            p(x0 + dx, 19, yel)
            p(x0 + dx, 20, yel_h if dx in (1, 2) else yel_d)
        p(x0 + 1, 21, yel_d); p(x0 + 2, 21, yel_d)
        p(x0 + 1, 18, white); p(x0 + 2, 20, white)  # twin cute sparkles!

    # Rosy cheeks & cute little smile glowing in the hood shadow
    p(9, 22, blush); p(10, 22, blush)
    p(21, 22, blush); p(22, 22, blush)
    p(14, 23, blush); p(15, 24, (255, 212, 192, 255)); p(16, 24, (255, 212, 192, 255)); p(17, 23, blush)

    # Cute gold collar star brooch at bottom center
    p(15, 28, gold); p(16, 28, gold); p(15, 27, gold_h); p(16, 27, gold_h)

    # Tiny stars on the starry hood + dangling hood tip star!
    for sx, sy in ((11, 7), (15, 5), (20, 8), (6, 17), (26, 19), (24, 4)):
        p(sx, sy, gold_h)
    p(25, 4, gold); p(24, 5, gold)
    return img

# ----------------------------------------------------------------------------
# Build All Assets
# ----------------------------------------------------------------------------
def build_all(rp_root: Path, icon_targets=None):
    tex_dir = rp_root / "assets" / "bm" / "textures" / "item"
    tex_dir.mkdir(parents=True, exist_ok=True)

    body_el = build_body_elements()
    head_el = build_head_elements()
    armr_el = build_armr_elements()
    arml_el = build_arml_elements()
    book_el = build_book_elements()
    halo_el = build_halo_elements()

    for pal_key, pal in PALETTES.items():
        for expr in ("calm", "blink", "happy", "cast"):
            tname = f"sm_tex_{pal_key}" if expr == "calm" else f"sm_tex_{pal_key}_{expr}"
            write_png(tex_dir / f"{tname}.png", 64, 64, make_atlas(pal, expr))
            hmodel = f"sm_head_{pal_key}" if expr == "calm" else f"sm_head_{pal_key}_{expr}"
            save_model(rp_root, hmodel, tname, head_el)

        tbase = f"sm_tex_{pal_key}"
        save_model(rp_root, f"sm_body_{pal_key}", tbase, body_el)
        save_model(rp_root, f"sm_armr_{pal_key}", tbase, armr_el)
        save_model(rp_root, f"sm_arml_{pal_key}", tbase, arml_el)
        save_model(rp_root, f"sm_book_{pal_key}", tbase, book_el)
        save_model(rp_root, f"sm_halo_{pal_key}", tbase, halo_el)

    # Projectile VFX + Dolls
    save_model(rp_root, "sm_starbolt", "sm_tex_std", build_starbolt_elements())
    save_model(rp_root, "sm_doll", "sm_tex_std", build_doll_elements())
    # Golden doll uses warm gold palette (c4)
    save_model(rp_root, "sm_gold_doll", "sm_tex_c4", build_doll_elements())

    # Flat 16x16 summon item (starmage_grimoire)
    write_png(tex_dir / "starmage_grimoire.png", 16, 16, make_grimoire_icon())
    save_flat_item(rp_root, "starmage_grimoire")

    # 32x32 Portrait icon (starmage.png)
    portrait = make_portrait_32()
    if icon_targets:
        for t in icon_targets:
            write_png(Path(t), 32, 32, portrait)

    print("starmage_art: generated all 6 palettes x 4 expressions + 6 articulated parts + starbolt + dolls + grimoire + 32x32 portrait OK!")

if __name__ == "__main__":
    base = Path(__file__).resolve().parent
    scratch_rp = Path(r"C:\Users\micah\.gemini\antigravity\brain\b388e184-701a-4611-b3d2-ad248913c728\scratch\starmage_rp_preview")
    icons = [
        base / "mod" / "src" / "main" / "resources" / "assets" / "bmcompanion" / "textures" / "gui" / "heads" / "starmage.png",
        base / "mod" / "src" / "client" / "resources" / "assets" / "bmcompanion" / "textures" / "gui" / "heads" / "starmage.png",
    ]
    build_all(scratch_rp, icons)
