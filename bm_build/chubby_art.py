"""
8.3e: CHUBBY, THE SNOWMAN — Mythical Follower #83 Art Asset Generator.

Jolly, goofy, dance-loving snowman counterpart to the Malevolent Snowbeast
(requires Frostbitten Token `tok_frost` in inventory or Rat Pack — NEVER consumed!):
  - Tall black tophat with green mistletoe leaves & red berries (`cb_hat_<pal>`)
  - Plump snowman body with 3 crisp coal buttons + festive bowtie (`cb_body_<pal>`)
  - Expressive carrot-nose face (`cb_head_<pal>[_blink|_happy|_angry]`)
  - Kind/Idle form: slender cheerful arms (`cb_armr_<pal>`, `cb_arml_<pal>`) +
    large ornate staff with a glowing star at the end (`cb_staff_<pal>`)
  - BUFFED COMBAT FORM ("don't make him angry!"): huge snow-packed muscular arms
    with sculpted boulder shoulders, flexed biceps & snow-fists (`cb_barmr_<pal>`, `cb_barml_<pal>`)
    wielding his glowing Star Staff aggressively as a heavy Star-Mace (`cb_mace_<pal>`)!

6 palettes:
  std = Classic Frosty (crisp snow, black tophat, crimson bowtie, mistletoe, golden star)
  sh  = Aurora Borealis (Shiny: glacier-mint pearlescent snow, midnight-gold hat, aurora star)
  c1  = Gingerbread Hearth (warm ivory-cream snow, burgundy hat, peppermint bowtie)
  c2  = Royal Winter (frost-sapphire snow, velvet navy hat, silver bowtie, frost star)
  c3  = Evergreen Lodge (snow white, forest-pine hat, crimson plaid bowtie, amber star)
  c4  = Candy Cane Party (strawberry-frost snow, plum hat, mint bowtie, rose-gold star)

Plus:
  - 32x32 portrait icon (chubby.png)
  - 16x16 flat pixel-art summon item (chubby_tophat.png)
  - Chibi Doll (cb_doll) & Golden Doll (cb_gold_doll)
"""
from __future__ import annotations
import json, struct, zlib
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
        snow_hi=0xF7FBFF, snow_mid=0xE2EEF8, snow_sh=0xBCD2E8,
        hat_dark=0x161820, hat_mid=0x262A36, hat_band=0xC82834,
        leaf=0x2F8E44, leaf_hi=0x58C26A, berry=0xE62E3E,
        bow=0xD82838, bow_hi=0xFF5A68, coal=0x1E2028,
        carrot=0xF27A22, carrot_sh=0xC65412, blush=0xFF96AA,
        wood=0x6A4224, wood_hi=0x926038, gold=0xE8B638,
        star=0xFFE464, star_hi=0xFFFFDF,
    ),
    "sh": dict(
        # Prismatic Aurora Crystal Prince (Shiny!) — glacial diamond-aqua snow, starry midnight-royal tophat with 24k gold band, frosted mint mistletoe, ruby-rose berries & aurora-gold star mace!
        snow_hi=0xF4FFFF, snow_mid=0xB8F4FA, snow_sh=0x68C4E8,
        hat_dark=0x120E36, hat_mid=0x261E68, hat_band=0xFFE26A,
        leaf=0x2EE0A8, leaf_hi=0x96FFE4, berry=0xFF4C9E,
        bow=0xD856FF, bow_hi=0xFFC2FF, coal=0x181442,
        carrot=0xFFD04A, carrot_sh=0xD48A18, blush=0xFF82CA,
        wood=0x383276, wood_hi=0x6C66B8, gold=0xFFE874,
        star=0xFF8CF8, star_hi=0xFFFFFF,
    ),
    "c1": dict(
        snow_hi=0xFFF9F0, snow_mid=0xF2E2CC, snow_sh=0xD2B89A,
        hat_dark=0x3C141E, hat_mid=0x5E202E, hat_band=0xF2C85B,
        leaf=0x348A42, leaf_hi=0x60BE6A, berry=0xF03848,
        bow=0xC4283C, bow_hi=0xF86274, coal=0x281B18,
        carrot=0xF07820, carrot_sh=0xBC5210, blush=0xF6909C,
        wood=0x5C341A, wood_hi=0x88522E, gold=0xF4C246,
        star=0xFFD858, star_hi=0xFFFAD0,
    ),
    "c2": dict(
        snow_hi=0xEEF6FF, snow_mid=0xCEE2F8, snow_sh=0x9ABCE2,
        hat_dark=0x121E3A, hat_mid=0x223664, hat_band=0x9CE2FF,
        leaf=0x2A7E66, leaf_hi=0x56BCA0, berry=0x64D8FF,
        bow=0x3262C6, bow_hi=0x72A6FF, coal=0x161D2E,
        carrot=0xF48228, carrot_sh=0xC45A14, blush=0xA6B8FF,
        wood=0x3E4E6E, wood_hi=0x647CA4, gold=0xDCEEFF,
        star=0x98EEFF, star_hi=0xFFFFFF,
    ),
    "c3": dict(
        snow_hi=0xFBFDF8, snow_mid=0xE6EFE0, snow_sh=0xBED0B8,
        hat_dark=0x14301E, hat_mid=0x224E32, hat_band=0xD8323C,
        leaf=0x3E9E4C, leaf_hi=0x72CE7A, berry=0xEE3444,
        bow=0xC62C38, bow_hi=0xF85C68, coal=0x1C241E,
        carrot=0xF27C22, carrot_sh=0xC25210, blush=0xFA98A8,
        wood=0x623B1E, wood_hi=0x8E5A32, gold=0xE8B43C,
        star=0xFFCE54, star_hi=0xFFF6C8,
    ),
    "c4": dict(
        snow_hi=0xFFF5F8, snow_mid=0xF8DCE6, snow_sh=0xDEB2C4,
        hat_dark=0x3E1438, hat_mid=0x64225A, hat_band=0x76F2CE,
        leaf=0x36AA72, leaf_hi=0x76E4AA, berry=0xFF4278,
        bow=0x52D8B2, bow_hi=0x98FFE0, coal=0x2A1828,
        carrot=0xF88032, carrot_sh=0xCA5818, blush=0xFF82AC,
        wood=0x76425C, wood_hi=0xA26482, gold=0xFFE08C,
        star=0xFFCA8C, star_hi=0xFFFBE6,
    ),
}


def make_atlas(pal: dict, expr: str = "calm"):
    """
    64x64 procedural pixel-art atlas:
      [ 0..15,  0..15] Snowman Face Front (coal eyes, rosy cheeks, cheerful/blink/happy/angry!)
      [16..31,  0..15] Textured Packed Snow (crisp frosty grain + soft glacial ambient shading)
      [32..47,  0..15] Tall Black Tophat Felt + Satin Hatband
      [48..63,  0..15] Mistletoe Sprig (lush holly-green leaves + bright crimson berries)
      [ 0..15, 16..31] Crimson Bowtie + Gold Knot
      [16..31, 16..31] Coal Buttons & Mittens
      [32..47, 16..31] Carrot Nose (ridged bright orange!)
      [48..63, 16..31] Staff Wood & Gold Trim
      [ 0..15, 32..47] Glowing Star Crystal Core (emissive!)
      [16..31, 32..47] Packed Ice-Muscle Snow (icy veins + heroic chiseled snow facets!)
    """
    W, H = 64, 64
    img = [[rgba(pal["snow_mid"]) for _ in range(W)] for _ in range(H)]

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(x, y, c)

    shi = rgba(pal["snow_hi"]); sm = rgba(pal["snow_mid"]); ssh = rgba(pal["snow_sh"])
    hd = rgba(pal["hat_dark"]); hm = rgba(pal["hat_mid"]); hb = rgba(pal["hat_band"])
    lf = rgba(pal["leaf"]); lfh = rgba(pal["leaf_hi"]); ber = rgba(pal["berry"])
    bow = rgba(pal["bow"]); bowh = rgba(pal["bow_hi"]); coal = rgba(pal["coal"])
    car = rgba(pal["carrot"]); carsh = rgba(pal["carrot_sh"]); blush = rgba(pal["blush"])
    wd = rgba(pal["wood"]); wdh = rgba(pal["wood_hi"]); gd = rgba(pal["gold"])
    st = rgba(pal["star"]); sth = rgba(pal["star_hi"])

    # [0..15, 0..15] Snowman Face
    for y in range(16):
        for x in range(16):
            c = ssh if (y >= 13 or x == 0 or x == 15) else (shi if (x + y * 3) % 5 == 0 else sm)
            put(x, y, c)
    # Rosy cheeks
    rect(1, 9, 4, 11, blush)
    rect(12, 9, 15, 11, blush)
    # Eyes + mouth by expression
    if expr == "blink":
        rect(3, 6, 6, 7, coal); rect(10, 6, 13, 7, coal)
        for mx in (5, 7, 9, 10): put(mx, 12, coal)
    elif expr == "happy":
        for bx in (3, 10):
            put(bx, 7, coal); put(bx + 1, 6, coal); put(bx + 2, 7, coal)
        # Big joyful coal-pebble grin!
        put(4, 11, coal); put(5, 12, coal); put(7, 13, coal); put(8, 13, coal); put(10, 12, coal); put(11, 11, coal)
    elif expr == "angry":
        # FIERCE BUFFED-UP ANGRY SNOWMAN!
        rect(3, 6, 6, 8, coal); rect(10, 6, 13, 8, coal)
        put(4, 7, st); put(11, 7, st)  # Fierce glowing eyes!
        # Heavy furrowed slanted eyebrows!
        put(2, 4, coal); put(3, 4, coal); put(4, 5, coal); put(5, 5, coal); put(6, 6, coal)
        put(13, 4, coal); put(12, 4, coal); put(11, 5, coal); put(10, 5, coal); put(9, 6, coal)
        # Gritted determined frown
        rect(5, 12, 11, 13, coal)
        put(4, 13, coal); put(11, 13, coal)
    else:
        # Friendly round sparkling coal eyes + sweet pebble smile
        rect(3, 5, 6, 8, coal); put(4, 5, shi)
        rect(10, 5, 13, 8, coal); put(11, 5, shi)
        put(4, 11, coal); put(6, 12, coal); put(9, 12, coal); put(11, 11, coal)

    # [16..31, 0..15] Crisp Textured Snow
    for y in range(16):
        for x in range(16):
            h = (x * 7 + y * 13) % 11
            c = ssh if (y >= 13 or h == 0) else (shi if h in (1, 2, 3) else sm)
            put(16 + x, y, c)

    # [32..47, 0..15] Tall Black Tophat Felt + Ribbon Band
    for y in range(16):
        for x in range(16):
            if 11 <= y <= 13:
                c = hb if (x % 3 != 0) else shade(hb, 0.85)
            else:
                c = hd if (x % 4 == 0 or y < 2) else hm
            put(32 + x, y, c)

    # [48..63, 0..15] Mistletoe Sprig (leaves + berries)
    for y in range(16):
        for x in range(16):
            c = lfh if (x + y) % 3 == 0 else lf
            put(48 + x, y, c)
    for bx, by in ((52, 5), (56, 8), (60, 5)):
        rect(bx, by, bx + 3, by + 3, ber)
        put(bx, by, rgba(0xFF9AA4))

    # [0..15, 16..31] Crimson Bowtie + Gold Knot
    for y in range(16):
        for x in range(16):
            c = gd if 6 <= x <= 9 and 5 <= y <= 10 else (bowh if (x + y) % 3 == 0 else bow)
            put(x, 16 + y, c)

    # [16..31, 16..31] Coal Buttons & Dark Trim
    for y in range(16):
        for x in range(16):
            c = shade(coal, 1.35) if (x + y) % 4 == 0 else coal
            put(16 + x, 16 + y, c)

    # [32..47, 16..31] Carrot Nose
    for y in range(16):
        for x in range(16):
            c = carsh if (x % 3 == 0 or y > 12) else car
            put(32 + x, 16 + y, c)

    # [48..63, 16..31] Ornate Staff Wood + Gold Wraps
    for y in range(16):
        for x in range(16):
            if y in (2, 3, 12, 13):
                c = gd if x % 2 == 0 else shade(gd, 0.85)
            else:
                c = wdh if x % 3 == 0 else wd
            put(48 + x, 16 + y, c)

    # [0..15, 32..47] Glowing Star Crystal Core
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            c = sth if d < 5.0 else (st if d < 10.0 else gd)
            put(x, 32 + y, c)

    # [16..31, 32..47] Chiseled Buff Snow-Muscle Texture (frosty ice-vein highlights!)
    for y in range(16):
        for x in range(16):
            c = shi if (x in (3, 4, 11, 12) or y in (3, 4)) else (ssh if (x % 5 == 0 or y > 12) else sm)
            put(16 + x, 32 + y, c)

    return img


def uv_tile(tx, ty):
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
# CHUBBY MODEL PARTS (Facing -Z = north)
# ----------------------------------------------------------------------------
def chubby_body():
    return [
        # Plump bottom snowball base
        box([1.8, 0.0, 1.8], [14.2, 10.2, 14.2], tile=(1, 0)),
        # Rounded base rim bevel
        box([2.8, -0.4, 2.8], [13.2, 0.6, 13.2], tile=(1, 0)),
        # Chubby mid-torso snowball
        box([2.8, 9.4, 2.8], [13.2, 18.4, 13.2], tile=(1, 0)),
        # 3 CRISP COAL BUTTONS down the belly!
        box([7.1, 14.2, 2.2], [8.9, 15.8, 3.0], tile=(1, 1)),
        box([7.1, 10.8, 2.0], [8.9, 12.4, 2.9], tile=(1, 1)),
        box([7.1,  6.8, 1.2], [8.9,  8.4, 2.1], tile=(1, 1)),
        # FESTIVE BOWTIE right under his chin!
        box([6.8, 17.2, 2.0], [9.2, 19.0, 3.2], tile=(0, 1)),  # center knot
        box([4.0, 16.8, 2.1], [7.0, 19.4, 3.0], tile=(0, 1), rot={"origin": [7.0, 18.1, 2.6], "axis": "z", "angle": 12}),
        box([9.0, 16.8, 2.1], [12.0, 19.4, 3.0], tile=(0, 1), rot={"origin": [9.0, 18.1, 2.6], "axis": "z", "angle": -12}),
    ]


def chubby_head():
    return [
        # Cheerful round snowman head!
        box([3.6, 4.0, 3.6], [12.4, 12.6, 12.4], tile=(1, 0), front_tile=(0, 0)),
        # Iconic 3D sculpted Carrot Nose!
        box([7.2, 7.2, 1.2], [8.8, 8.8, 3.8], tile=(2, 1)),
        box([7.5, 7.5, -0.4], [8.5, 8.5, 1.4], tile=(2, 1)),
    ]


def chubby_hat():
    return [
        # Wide classic black tophat brim!
        box([1.6, 4.2, 1.6], [14.4, 5.6, 14.4], tile=(2, 0)),
        # TALL BLACK TOPHAT CROWN!
        box([3.4, 5.4, 3.4], [12.6, 15.6, 12.6], tile=(2, 0)),
        # MISTLETOE SPRIG tucked into the front-left hatband (green leaves + bright red berries!)
        box([9.8, 5.6, 2.4], [13.2, 7.8, 4.2], tile=(3, 0), rot={"origin": [10.6, 6.4, 3.3], "axis": "z", "angle": 18}),
        box([11.0, 6.4, 2.2], [14.0, 8.4, 3.8], tile=(3, 0), rot={"origin": [11.5, 7.0, 3.0], "axis": "z", "angle": -14}),
        # Prominent red mistletoe berries!
        box([10.4, 5.8, 2.0], [11.5, 6.9, 3.0], tile=(0, 1)),
        box([11.6, 6.2, 1.9], [12.6, 7.2, 2.9], tile=(0, 1)),
    ]


def chubby_arm_kind(side: int):
    """Slender friendly snowman arm (right=-1, left=+1)."""
    if side < 0:
        return [
            box([5.5, 3.0, 6.6], [8.2, 9.6, 9.4], tile=(1, 0)),
            box([5.2, 1.4, 6.2], [8.6, 3.6, 9.8], tile=(0, 1)),  # cozy crimson mitten!
        ]
    return [
        box([7.8, 3.0, 6.6], [10.5, 9.6, 9.4], tile=(1, 0)),
        box([7.4, 1.4, 6.2], [10.8, 3.6, 9.8], tile=(0, 1)),
    ]


def chubby_arm_buff(side: int):
    """MASSIVE SNOW-PACKED MUSCULAR ARM when Chubby gets ready to fight!!"""
    if side < 0:
        return [
            # Giant sculpted snow boulder deltoid shoulder!
            box([1.8, 6.8, 4.6], [8.8, 13.4, 11.4], tile=(1, 2)),
            # Massive flexed snow bicep!
            box([1.2, 2.4, 4.8], [7.6, 8.2, 11.2], tile=(1, 2), rot={"origin": [4.5, 7.0, 8.0], "axis": "z", "angle": 12}),
            # Beefy muscular forearm angled forward ready to smash!
            box([0.8, -1.6, 1.8], [7.2, 4.2, 9.8], tile=(1, 2), rot={"origin": [4.0, 2.0, 7.5], "axis": "x", "angle": -22.5}),
            # Giant packed-snow knuckle fist!
            box([0.6, -3.2, -0.4], [7.4, 2.4, 5.2], tile=(1, 0)),
            # Icy knuckle studs
            box([1.4, -2.4, -1.0], [6.6, 1.4, 0.0], tile=(0, 2), emit=12),
        ]
    return [
        # Giant left snow boulder shoulder!
        box([7.2, 6.8, 4.6], [14.2, 13.4, 11.4], tile=(1, 2)),
        # Massive flexed left bicep!
        box([8.4, 2.4, 4.8], [14.8, 8.2, 11.2], tile=(1, 2), rot={"origin": [11.5, 7.0, 8.0], "axis": "z", "angle": -12}),
        # Beefy muscular left forearm!
        box([8.8, -1.6, 1.8], [15.2, 4.2, 9.8], tile=(1, 2), rot={"origin": [12.0, 2.0, 7.5], "axis": "x", "angle": -22.5}),
        # Giant left snow fist!
        box([8.6, -3.2, -0.4], [15.4, 2.4, 5.2], tile=(1, 0)),
        box([9.4, -2.4, -1.0], [14.6, 1.4, 0.0], tile=(0, 2), emit=12),
    ]


def chubby_star_staff(mace_mode: bool):
    """
    Large ornate staff with a bright GLOWING STAR at the top!
    In mace_mode (buffed combat), the star flares larger with heavy battle-mace star-flanges!
    """
    els = [
        # Tall stout staff pole
        box([7.1, -6.0, 7.1], [8.9, 17.0, 8.9], tile=(3, 1)),
        # Gold grip rings
        box([6.7, 2.0, 6.7], [9.3, 3.6, 9.3], tile=(0, 2)),
        box([6.6, 15.2, 6.6], [9.4, 17.4, 9.4], tile=(0, 2)),
        # Bottom gold pommel cap
        box([6.6, -7.2, 6.6], [9.4, -5.6, 9.4], tile=(0, 2)),
    ]
    if not mace_mode:
        # Radiant 8-pointed Glowing Star topper!
        els.extend([
            box([5.6, 18.0, 6.4], [10.4, 22.8, 9.6], tile=(0, 2), emit=15),
            box([4.0, 19.4, 6.8], [12.0, 21.4, 9.2], tile=(0, 2), emit=15),
            box([7.0, 16.6, 6.8], [9.0, 24.4, 9.2], tile=(0, 2), emit=15),
            box([5.4, 17.8, 6.9], [10.6, 23.0, 9.1], tile=(0, 2), emit=15, rot={"origin": [8.0, 20.4, 8.0], "axis": "z", "angle": 45}),
        ])
    else:
        # HEAVY GLOWING STAR-MACE MODE (reinforced spiked battle-star head!)
        els.extend([
            box([4.6, 17.2, 4.6], [11.4, 24.0, 11.4], tile=(0, 2), emit=15),
            box([2.2, 19.2, 6.2], [13.8, 22.0, 9.8], tile=(0, 2), emit=15),
            box([6.2, 19.2, 2.2], [9.8, 22.0, 13.8], tile=(0, 2), emit=15),
            box([6.4, 15.8, 6.4], [9.6, 26.8, 9.6], tile=(0, 2), emit=15),
            box([4.2, 17.0, 6.2], [11.8, 24.2, 9.8], tile=(0, 2), emit=15, rot={"origin": [8.0, 20.6, 8.0], "axis": "z", "angle": 45}),
            box([6.2, 17.0, 4.2], [9.8, 24.2, 11.8], tile=(0, 2), emit=15, rot={"origin": [8.0, 20.6, 8.0], "axis": "x", "angle": 45}),
        ])
    return els


# ----------------------------------------------------------------------------
# 2D Portraits, Summon Item, and Chibi / Golden Dolls
# ----------------------------------------------------------------------------
def make_portrait_32(pal: dict):
    """Crisp 32x32 HUD/Dex portrait of Chubby with tall mistletoe tophat, carrot nose & bowtie!"""
    W, H = 32, 32
    bg0 = rgba(0x162C46)
    bg1 = rgba(0x1F3D5E)
    img = [[bg0 if (x + y) % 2 == 0 else bg1 for x in range(W)] for y in range(H)]

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(x, y, c)

    shi = rgba(pal["snow_hi"]); sm = rgba(pal["snow_mid"]); ssh = rgba(pal["snow_sh"])
    hd = rgba(pal["hat_dark"]); hm = rgba(pal["hat_mid"]); hb = rgba(pal["hat_band"])
    lf = rgba(pal["leaf"]); lfh = rgba(pal["leaf_hi"]); ber = rgba(pal["berry"])
    bow = rgba(pal["bow"]); bowh = rgba(pal["bow_hi"]); coal = rgba(pal["coal"])
    car = rgba(pal["carrot"]); blush = rgba(pal["blush"]); st = rgba(pal["star"]); sth = rgba(pal["star_hi"])

    # Tall Black Tophat!
    rect(10, 2, 22, 11, hm)
    rect(10, 2, 12, 11, hd); rect(20, 2, 22, 11, hd)
    rect(10, 9, 22, 11, hb)  # red hatband
    rect(7, 11, 25, 13, hd)  # wide hat brim
    # Mistletoe on hatband!
    rect(19, 8, 24, 11, lf); put(20, 8, lfh); put(23, 9, lfh)
    put(21, 10, ber); put(22, 9, ber)
    # Round Snowman Head
    for y in range(13, 27):
        for x in range(8, 24):
            dx = (x - 15.5) / 8.0
            dy = (y - 19.5) / 7.0
            if dx * dx + dy * dy <= 1.0:
                c = ssh if y > 24 else (shi if x < 14 and y < 19 else sm)
                put(x, y, c)
    # Coal eyes + sparkle
    rect(11, 17, 13, 19, coal); put(11, 17, shi)
    rect(19, 17, 21, 19, coal); put(19, 17, shi)
    # Rosy cheeks
    rect(9, 20, 11, 22, blush); rect(21, 20, 23, 22, blush)
    # Carrot nose!
    rect(15, 19, 18, 21, car); put(18, 20, car)
    # Happy coal grin
    put(12, 23, coal); put(14, 24, coal); put(17, 24, coal); put(19, 23, coal)
    # Crimson Bowtie right below chin!
    rect(11, 26, 21, 30, bow)
    rect(14, 27, 18, 29, bowh)
    rect(15, 27, 17, 29, st)
    # Glowing star peek in top-left corner!
    put(4, 6, sth); put(4, 5, st); put(4, 7, st); put(3, 6, st); put(5, 6, st)
    return img


def make_summon_item_16(pal: dict):
    """16x16 flat 2D sprite: Chubby's Mistletoe Tophat with star sparkle."""
    T = (0, 0, 0, 0)
    img = [[T for _ in range(16)] for _ in range(16)]

    def put(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            img[y][x] = c

    hd = rgba(pal["hat_dark"]); hm = rgba(pal["hat_mid"]); hb = rgba(pal["hat_band"])
    lf = rgba(pal["leaf"]); lfh = rgba(pal["leaf_hi"]); ber = rgba(pal["berry"])
    st = rgba(pal["star"]); sth = rgba(pal["star_hi"])

    # Tall black tophat crown
    for y in range(3, 12):
        for x in range(4, 12):
            c = hb if y in (10, 11) else (hd if x in (4, 11) or y == 3 else hm)
            put(x, y, c)
    # Wide brim
    for x in range(2, 14):
        put(x, 12, hd)
        put(x, 13, hm if 3 <= x <= 12 else hd)
    # Mistletoe & berries
    put(10, 9, lfh); put(11, 9, lf); put(12, 10, lf); put(11, 11, lf)
    put(10, 10, ber); put(11, 10, ber)
    # Glowing star sparkle on left
    put(2, 4, sth); put(2, 3, st); put(2, 5, st); put(1, 4, st); put(3, 4, st)
    return img


def make_doll_elements(gold: bool):
    snow = (0, 2) if gold else (1, 0)
    face = (0, 2) if gold else (0, 0)
    return [
        box([4.2, 0.0, 4.2], [11.8, 5.4, 11.8], tile=snow),
        box([5.0, 5.0, 5.0], [11.0, 9.8, 11.0], tile=snow, front_tile=face),
        box([7.5, 6.8, 3.6], [8.5, 7.8, 5.2], tile=(2, 1)),
        box([4.2, 9.6, 4.2], [11.8, 10.6, 11.8], tile=(2, 0)),
        box([5.4, 10.4, 5.4], [10.6, 14.8, 10.6], tile=(2, 0)),
        box([6.6, 4.6, 4.4], [9.4, 5.6, 5.2], tile=(0, 1)),
    ]


def build_all(rp_root: Path, head_targets: list[Path]):
    tex_dir = rp_root / "assets" / "bm" / "textures" / "item"
    mod_dir = rp_root / "assets" / "bm" / "models" / "item"
    itm_dir = rp_root / "assets" / "bm" / "items"
    for d in (tex_dir, mod_dir, itm_dir):
        d.mkdir(parents=True, exist_ok=True)

    count = 0
    for pk, pal in PALETTES.items():
        write_png(tex_dir / f"cb_{pk}.png", 64, 64, make_atlas(pal, "calm"))
        write_png(tex_dir / f"cb_{pk}_blink.png", 64, 64, make_atlas(pal, "blink"))
        write_png(tex_dir / f"cb_{pk}_happy.png", 64, 64, make_atlas(pal, "happy"))
        write_png(tex_dir / f"cb_{pk}_angry.png", 64, 64, make_atlas(pal, "angry"))

        parts = {
            f"cb_body_{pk}":       (f"cb_{pk}",       chubby_body()),
            f"cb_head_{pk}":       (f"cb_{pk}",       chubby_head()),
            f"cb_head_{pk}_blink": (f"cb_{pk}_blink", chubby_head()),
            f"cb_head_{pk}_happy": (f"cb_{pk}_happy", chubby_head()),
            f"cb_head_{pk}_angry": (f"cb_{pk}_angry", chubby_head()),
            f"cb_hat_{pk}":        (f"cb_{pk}",       chubby_hat()),
            # Kind idle arms + star staff
            f"cb_armr_{pk}":       (f"cb_{pk}",       chubby_arm_kind(-1)),
            f"cb_arml_{pk}":       (f"cb_{pk}",       chubby_arm_kind(+1)),
            f"cb_staff_{pk}":      (f"cb_{pk}",       chubby_star_staff(False)),
            # BUFFED MUSCULAR COMBAT ARMS + STAR-MACE!
            f"cb_barmr_{pk}":      (f"cb_{pk}",       chubby_arm_buff(-1)),
            f"cb_barml_{pk}":      (f"cb_{pk}",       chubby_arm_buff(+1)),
            f"cb_mace_{pk}":       (f"cb_{pk}",       chubby_star_staff(True)),
        }
        for name, (tex, els) in parts.items():
            (mod_dir / f"{name}.json").write_text(json.dumps(model_json(tex, els), separators=(",", ":")))
            (itm_dir / f"{name}.json").write_text(json.dumps(item_ref(name), separators=(",", ":")))
            count += 1

    # 2D flat summon item (chubby_tophat)
    write_png(tex_dir / "chubby_tophat.png", 16, 16, make_summon_item_16(PALETTES["std"]))
    (mod_dir / "chubby_tophat.json").write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "bm:item/chubby_tophat"},
    }, separators=(",", ":")))
    (itm_dir / "chubby_tophat.json").write_text(json.dumps(item_ref("chubby_tophat"), separators=(",", ":")))

    # Chibi & Golden Dolls
    gold_pal = dict(PALETTES["std"], snow_hi=0xFFF8D0, snow_mid=0xFFD452, snow_sh=0xC48A18, hat_dark=0x7A4E10, hat_mid=0xB87E1C)
    write_png(tex_dir / "cb_gold.png", 64, 64, make_atlas(gold_pal, "happy"))
    for dname, tex, is_g in (("cb_doll", "cb_std", False), ("cb_gold_doll", "cb_gold", True)):
        (mod_dir / f"{dname}.json").write_text(json.dumps(model_json(tex, make_doll_elements(is_g)), separators=(",", ":")))
        (itm_dir / f"{dname}.json").write_text(json.dumps(item_ref(dname), separators=(",", ":")))

    # 32x32 Portrait
    port = make_portrait_32(PALETTES["std"])
    for ht in head_targets:
        write_png(ht, 32, 32, port)

    print(f"chubby_art: built {count} rig models + 2D summon item + dolls + 32x32 portrait!")


if __name__ == "__main__":
    build_all(Path("_test_cb_rp"), [Path("_test_cb_rp/chubby.png")])
