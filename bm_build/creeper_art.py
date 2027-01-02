"""
8.3g: SIR SIZZLE, THE GENTLEMAN CREEPER — Mythical Follower #84 Art Asset Generator.

Dapper, polite, super-charged friendly Creeper wearing:
  - Tall black silk tophat with crimson satin ribbon (`cr_hat_<pal>`)
  - Gleaming golden monocle + pale glass lens + dangling gold chain (`cr_head_<pal>[_blink|_happy|_charge]`)
  - Crisp red gentleman's bowtie + tailored waistcoat trim (`cr_body_<pal>`)
  - Classic Creeper 4-foot stance with dapper little spats (`cr_feet_<pal>`)
  - Crackling cyan-gold charged lightning halo (`cr_aura_<pal>`, emissive!)

6 palettes: std, sh (Shiny Gilded Storm), c1..c4
Plus 32x32 portrait (creeper.png), 16x16 2D summon item (creeper_monocle.png),
Chibi Doll (cr_doll), and Golden Doll (cr_gold_doll).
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
        skin_hi=0x7AE068, skin_mid=0x48B646, skin_sh=0x2B7C30,
        face_dark=0x111A12, hat_dark=0x14161D, hat_mid=0x252936,
        bow=0xD82434, bow_hi=0xFF5666, gold=0xF5C846, gold_hi=0xFFF09A,
        glass=0xB8F4FF, spark=0x62F4FF, spark_hi=0xE8FFFF, spats=0xF2F0E8,
    ),
    "sh": dict(
        # Gilded Obsidian Baroque (Shiny!) — regal obsidian-slate hide inlaid with 24k gold sheen, crimson-velvet silk tophat, sapphire-diamond monocle & magenta-gold royal storm aura!
        skin_hi=0x5A4C7A, skin_mid=0x2B2440, skin_sh=0x141022,
        face_dark=0xFFE678, hat_dark=0x4C0E22, hat_mid=0x7E1838,
        bow=0xF5C642, bow_hi=0xFFF4A8, gold=0xFFE878, gold_hi=0xFFFFFF,
        glass=0x6CEEFF, spark=0xFF72E8, spark_hi=0xFFF2AA, spats=0xFFF8E4,
    ),
    "c1": dict(
        skin_hi=0x58B46E, skin_mid=0x32884A, skin_sh=0x1B5830,
        face_dark=0x101812, hat_dark=0x421420, hat_mid=0x6A2032,
        bow=0x34C872, bow_hi=0x76F4A8, gold=0xF4CA54, gold_hi=0xFFF2AC,
        glass=0xC8F6FF, spark=0x78FFBA, spark_hi=0xE8FFF2, spats=0xF6EFE4,
    ),
    "c2": dict(
        skin_hi=0x5A746E, skin_mid=0x364E4A, skin_sh=0x1E302E,
        face_dark=0x0D1214, hat_dark=0x101420, hat_mid=0x222A40,
        bow=0x2A66E0, bow_hi=0x6EA4FF, gold=0xDCE8F8, gold_hi=0xFFFFFF,
        glass=0x9EE8FF, spark=0x66C8FF, spark_hi=0xE6F6FF, spats=0xE8EFF8,
    ),
    "c3": dict(
        skin_hi=0xA6E8B0, skin_mid=0x72C484, skin_sh=0x4B945E,
        face_dark=0x18261A, hat_dark=0x3A241A, hat_mid=0x5C3C2C,
        bow=0xEE6488, bow_hi=0xFF9EB8, gold=0xF4CE62, gold_hi=0xFFF4B4,
        glass=0xD8FCFF, spark=0xFFE47A, spark_hi=0xFFFFE0, spats=0xFFF8EE,
    ),
    "c4": dict(
        skin_hi=0x7CE0C4, skin_mid=0x44B498, skin_sh=0x267A68,
        face_dark=0x102220, hat_dark=0x3E2614, hat_mid=0x684222,
        bow=0xD82C38, bow_hi=0xFF646E, gold=0xE8A842, gold_hi=0xFFE088,
        glass=0xC4F4FF, spark=0xFFCA5C, spark_hi=0xFFF4BC, spats=0xF2E6D0,
    ),
}


def make_atlas(pal: dict, expr: str = "calm"):
    """
    64x64 procedural pixel-art atlas:
      [ 0..15,  0..15] Creeper Gentleman Face (iconic mossy mottled skin + polite/happy/charged face!)
      [16..31,  0..15] Mottled Creeper Moss Texture (classic multi-tone Minecraft creeper camo!)
      [32..47,  0..15] Tall Black Silk Tophat + Crimson Hatband
      [48..63,  0..15] Crisp Red Bowtie + Gold Center Knot
      [ 0..15, 16..31] Polished Gold Monocle Rim & Chain
      [16..31, 16..31] Monocle Pale-Blue Glass Lens (with diagonal specular glint!)
      [32..47, 16..31] Dapper Spats / Shoes (ivory + dark toe-cap)
      [48..63, 16..31] Charged Electric Lightning Aura Core (emissive!)
    """
    W, H = 64, 64
    img = [[rgba(pal["skin_mid"]) for _ in range(W)] for _ in range(H)]

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(x, y, c)

    shi = rgba(pal["skin_hi"]); sm = rgba(pal["skin_mid"]); ssh = rgba(pal["skin_sh"])
    fd = rgba(pal["face_dark"]); hd = rgba(pal["hat_dark"]); hm = rgba(pal["hat_mid"])
    bow = rgba(pal["bow"]); bowh = rgba(pal["bow_hi"]); gd = rgba(pal["gold"]); gdh = rgba(pal["gold_hi"])
    gl = rgba(pal["glass"]); sp = rgba(pal["spark"]); sph = rgba(pal["spark_hi"]); spats = rgba(pal["spats"])

    def mott(x, y):
        h = (x * 17 + y * 31 + (x ^ y) * 7) % 13
        return shi if h in (0, 1, 2) else (ssh if h in (3, 4, 5) else sm)

    # [0..15, 0..15] Creeper Face
    for y in range(16):
        for x in range(16):
            put(x, y, mott(x, y))
    if expr == "blink":
        rect(2, 6, 6, 7, fd); rect(10, 6, 14, 7, fd)
    elif expr == "happy":
        for bx in (2, 10):
            put(bx, 6, fd); put(bx + 1, 5, fd); put(bx + 2, 5, fd); put(bx + 3, 6, fd)
    else:
        eye_c = sph if expr == "charge" else fd
        rect(2, 4, 6, 8, eye_c)
        rect(10, 4, 14, 8, eye_c)
        if expr == "calm":
            put(3, 5, gdh); put(11, 5, gdh)  # polite twinkling highlight!
    # Iconic Creeper frown/mouth (slightly dapper & charming!)
    mouth_c = sp if expr == "charge" else fd
    rect(6, 8, 10, 11, mouth_c)
    rect(4, 10, 12, 13, mouth_c)
    rect(4, 12, 6, 15, mouth_c)
    rect(10, 12, 12, 15, mouth_c)

    # [16..31, 0..15] Mottled Creeper Body Camo
    for y in range(16):
        for x in range(16):
            put(16 + x, y, mott(x + 9, y + 5))

    # [32..47, 0..15] Silk Black Tophat + Red Ribbon
    for y in range(16):
        for x in range(16):
            if 11 <= y <= 13:
                c = bowh if x % 3 == 0 else bow
            else:
                c = hd if (x % 4 == 0 or y < 2) else hm
            put(32 + x, y, c)

    # [48..63, 0..15] Crisp Red Bowtie + Gold Center
    for y in range(16):
        for x in range(16):
            c = gd if 6 <= x <= 9 and 5 <= y <= 10 else (bowh if (x + y) % 3 == 0 else bow)
            put(48 + x, y, c)

    # [0..15, 16..31] Polished Gold Monocle Frame & Chain
    for y in range(16):
        for x in range(16):
            c = gdh if (x + y) % 4 == 0 else (shade(gd, 0.85) if x % 5 == 0 else gd)
            put(x, 16 + y, c)

    # [16..31, 16..31] Monocle Glass Lens w/ Glint
    for y in range(16):
        for x in range(16):
            c = sph if abs(x - y) <= 1 and 3 <= x <= 11 else gl
            put(16 + x, 16 + y, c)

    # [32..47, 16..31] Dapper Spats / Shoes
    for y in range(16):
        for x in range(16):
            c = hd if y >= 10 else (shade(spats, 0.88) if x % 4 == 0 else spats)
            put(32 + x, 16 + y, c)

    # [48..63, 16..31] Electric Lightning Core
    for y in range(16):
        for x in range(16):
            c = sph if ((x + y) % 4 == 0) else sp
            put(48 + x, 16 + y, c)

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
# SIR SIZZLE PARTS (Facing -Z = north)
# ----------------------------------------------------------------------------
def cr_body():
    return [
        # Classic tall slender Creeper torso
        box([4.0, 4.0, 5.5], [12.0, 16.2, 10.5], tile=(1, 0)),
        # Crisp white gentleman shirt collar peek
        box([5.4, 15.0, 5.2], [10.6, 16.4, 6.0], tile=(2, 1)),
        # CRISP RED BOWTIE right beneath his chin!
        box([6.9, 13.8, 4.4], [9.1, 15.4, 5.6], tile=(3, 0)),  # center knot
        box([4.0, 13.4, 4.5], [7.1, 15.8, 5.4], tile=(3, 0), rot={"origin": [7.0, 14.6, 5.0], "axis": "z", "angle": 12}),
        box([8.9, 13.4, 4.5], [12.0, 15.8, 5.4], tile=(3, 0), rot={"origin": [9.0, 14.6, 5.0], "axis": "z", "angle": -12}),
        # Two tiny gold waistcoat buttons
        box([7.4, 10.6, 5.1], [8.6, 11.6, 5.6], tile=(0, 1)),
        box([7.4,  8.0, 5.1], [8.6,  9.0, 5.6], tile=(0, 1)),
    ]


def cr_head():
    return [
        # Classic cube Creeper head!
        box([3.6, 4.0, 3.6], [12.4, 12.8, 12.4], tile=(1, 0), front_tile=(0, 0)),
        # GLEAMING GOLDEN MONOCLE over his right eye (viewer's left, x=4.4..7.6)!
        box([4.2, 7.6, 2.9], [7.8, 11.2, 3.4], tile=(1, 1)),  # pale-blue glass lens
        box([4.0, 11.0, 2.8], [8.0, 11.6, 3.6], tile=(0, 1)),  # top gold rim
        box([4.0,  7.2, 2.8], [8.0,  7.8, 3.6], tile=(0, 1)),  # bottom gold rim
        box([3.8,  7.4, 2.8], [4.4, 11.4, 3.6], tile=(0, 1)),  # outer gold rim
        box([7.6,  7.4, 2.8], [8.2, 11.4, 3.6], tile=(0, 1)),  # inner gold rim
        # Dangling golden monocle chain curving down the cheek!
        box([3.3, 5.0, 3.2], [3.9, 8.2, 3.8], tile=(0, 1), rot={"origin": [3.6, 8.0, 3.5], "axis": "z", "angle": 12}),
        box([3.0, 3.4, 3.8], [3.6, 5.6, 4.6], tile=(0, 1)),
    ]


def cr_hat():
    return [
        # Wide silk tophat brim
        box([1.8, 4.0, 1.8], [14.2, 5.2, 14.2], tile=(2, 0)),
        # Tall dapper black tophat crown with crimson band!
        box([3.6, 5.0, 3.6], [12.4, 14.8, 12.4], tile=(2, 0)),
        # Tiny gold hatpin accent
        box([12.1, 6.2, 5.6], [12.9, 7.2, 6.4], tile=(0, 1), emit=12),
    ]


def cr_feet():
    return [
        # Front-left & front-right Creeper legs w/ dapper spats!
        box([4.0, 0.0, 2.2], [7.6, 5.2, 6.2], tile=(2, 1)),
        box([8.4, 0.0, 2.2], [12.0, 5.2, 6.2], tile=(2, 1)),
        # Back-left & back-right Creeper legs w/ spats!
        box([4.0, 0.0, 9.8], [7.6, 5.2, 13.8], tile=(2, 1)),
        box([8.4, 0.0, 9.8], [12.0, 5.2, 13.8], tile=(2, 1)),
    ]


def cr_aura():
    """Subtle crackling blue-gold charged Creeper lightning arcs orbiting his torso!"""
    return [
        box([1.6, 6.5, 7.2], [2.5, 11.5, 8.8], tile=(3, 1), emit=14, rot={"origin": [2.0, 9.0, 8.0], "axis": "z", "angle": 18}),
        box([13.5, 6.5, 7.2], [14.4, 11.5, 8.8], tile=(3, 1), emit=14, rot={"origin": [14.0, 9.0, 8.0], "axis": "z", "angle": -18}),
        box([5.5, 8.4, 12.8], [10.5, 9.4, 13.7], tile=(3, 1), emit=14, rot={"origin": [8.0, 8.9, 13.2], "axis": "y", "angle": 15}),
        box([5.5, 7.4, 2.4], [10.5, 8.3, 3.3], tile=(3, 1), emit=14, rot={"origin": [8.0, 7.8, 2.8], "axis": "y", "angle": -15}),
    ]


def make_portrait_32(pal: dict):
    W, H = 32, 32
    bg0 = rgba(0x12261C)
    bg1 = rgba(0x1A3828)
    img = [[bg0 if (x + y) % 2 == 0 else bg1 for x in range(W)] for y in range(H)]

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(x, y, c)

    shi = rgba(pal["skin_hi"]); sm = rgba(pal["skin_mid"]); ssh = rgba(pal["skin_sh"])
    fd = rgba(pal["face_dark"]); hd = rgba(pal["hat_dark"]); hm = rgba(pal["hat_mid"])
    bow = rgba(pal["bow"]); bowh = rgba(pal["bow_hi"]); gd = rgba(pal["gold"]); gdh = rgba(pal["gold_hi"])
    gl = rgba(pal["glass"]); sp = rgba(pal["spark"])

    # Tall black silk tophat!
    rect(10, 1, 22, 10, hm)
    rect(10, 1, 12, 10, hd); rect(20, 1, 22, 10, hd)
    rect(10, 8, 22, 10, bow)
    rect(6, 10, 26, 12, hd)
    # Classic Creeper head!
    for y in range(12, 26):
        for x in range(8, 24):
            h = (x * 7 + y * 13) % 9
            put(x, y, shi if h in (0, 1) else (ssh if h in (2, 3) else sm))
    # Eyes + mouth
    rect(10, 15, 14, 19, fd)
    rect(18, 15, 22, 19, fd)
    rect(14, 19, 18, 22, fd)
    rect(12, 21, 20, 24, fd)
    rect(12, 23, 14, 26, fd); rect(18, 23, 20, 26, fd)
    # GOLDEN MONOCLE over left eye on portrait!
    rect(9, 14, 15, 20, gd)
    rect(10, 15, 14, 19, gl)
    rect(11, 16, 13, 18, fd)
    put(10, 15, gdh)
    # Gold chain dangling down
    put(9, 20, gd); put(8, 21, gd); put(8, 22, gd); put(9, 23, gd)
    # RED BOWTIE below chin!
    rect(10, 26, 22, 31, bow)
    rect(14, 27, 18, 30, bowh)
    rect(15, 27, 17, 30, gd)
    # Tiny cyan charge sparks in corners
    put(4, 15, sp); put(27, 17, sp); put(5, 22, sp)
    return img


def make_summon_item_16(pal: dict):
    """16x16 flat 2D sprite: Sir Sizzle's Golden Monocle & Chain."""
    T = (0, 0, 0, 0)
    img = [[T for _ in range(16)] for _ in range(16)]

    def put(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            img[y][x] = c

    gd = rgba(pal["gold"]); gdh = rgba(pal["gold_hi"]); gdd = shade(gd, 0.72)
    gl = rgba(pal["glass"]); sp = rgba(pal["spark"]); sph = rgba(pal["spark_hi"])

    # Circular golden monocle lens
    for y in range(2, 11):
        for x in range(3, 12):
            dx = x - 7.0
            dy = y - 6.0
            d2 = dx * dx + dy * dy
            if 10.0 <= d2 <= 18.0:
                put(x, y, gdh if y <= 4 else (gdd if y >= 9 else gd))
            elif d2 < 10.0:
                put(x, y, sph if (x - y == 1 and 5 <= x <= 8) else gl)
    # Gold chain sweeping down to bottom-right
    for cx, cy in ((11, 8), (12, 9), (12, 10), (11, 11), (10, 12), (11, 13), (12, 14)):
        put(cx, cy, gd if cy % 2 == 0 else gdh)
    # Polite static sparkles
    put(2, 3, sp); put(13, 4, sph); put(4, 12, sp)
    return img


def make_doll_elements(gold: bool):
    sk = (0, 1) if gold else (1, 0)
    fc = (0, 1) if gold else (0, 0)
    return [
        box([5.5, 0.0, 5.5], [10.5, 3.0, 10.5], tile=(2, 1)),
        box([5.8, 2.8, 6.2], [10.2, 8.6, 9.8], tile=sk),
        box([5.2, 8.4, 5.2], [10.8, 13.6, 10.8], tile=sk, front_tile=fc),
        box([4.2, 13.4, 4.2], [11.8, 14.2, 11.8], tile=(2, 0)),
        box([5.4, 14.0, 5.4], [10.6, 17.8, 10.6], tile=(2, 0)),
        box([6.6, 7.6, 5.4], [9.4, 8.6, 6.2], tile=(3, 0)),
    ]


def build_all(rp_root: Path, head_targets: list[Path]):
    tex_dir = rp_root / "assets" / "bm" / "textures" / "item"
    mod_dir = rp_root / "assets" / "bm" / "models" / "item"
    itm_dir = rp_root / "assets" / "bm" / "items"
    for d in (tex_dir, mod_dir, itm_dir):
        d.mkdir(parents=True, exist_ok=True)

    count = 0
    for pk, pal in PALETTES.items():
        write_png(tex_dir / f"cr_{pk}.png", 64, 64, make_atlas(pal, "calm"))
        write_png(tex_dir / f"cr_{pk}_blink.png", 64, 64, make_atlas(pal, "blink"))
        write_png(tex_dir / f"cr_{pk}_happy.png", 64, 64, make_atlas(pal, "happy"))
        write_png(tex_dir / f"cr_{pk}_charge.png", 64, 64, make_atlas(pal, "charge"))

        parts = {
            f"cr_body_{pk}":        (f"cr_{pk}",        cr_body()),
            f"cr_head_{pk}":        (f"cr_{pk}",        cr_head()),
            f"cr_head_{pk}_blink":  (f"cr_{pk}_blink",  cr_head()),
            f"cr_head_{pk}_happy":  (f"cr_{pk}_happy",  cr_head()),
            f"cr_head_{pk}_charge": (f"cr_{pk}_charge", cr_head()),
            f"cr_hat_{pk}":         (f"cr_{pk}",        cr_hat()),
            f"cr_feet_{pk}":        (f"cr_{pk}",        cr_feet()),
            f"cr_aura_{pk}":        (f"cr_{pk}",        cr_aura()),
        }
        for name, (tex, els) in parts.items():
            (mod_dir / f"{name}.json").write_text(json.dumps(model_json(tex, els), separators=(",", ":")))
            (itm_dir / f"{name}.json").write_text(json.dumps(item_ref(name), separators=(",", ":")))
            count += 1

    write_png(tex_dir / "creeper_monocle.png", 16, 16, make_summon_item_16(PALETTES["std"]))
    (mod_dir / "creeper_monocle.json").write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "bm:item/creeper_monocle"},
    }, separators=(",", ":")))
    (itm_dir / "creeper_monocle.json").write_text(json.dumps(item_ref("creeper_monocle"), separators=(",", ":")))

    gold_pal = dict(PALETTES["sh"], skin_hi=0xFFF8D0, skin_mid=0xFFD452, skin_sh=0xC48A18)
    write_png(tex_dir / "cr_gold.png", 64, 64, make_atlas(gold_pal, "happy"))
    for dname, tex, is_g in (("cr_doll", "cr_std", False), ("cr_gold_doll", "cr_gold", True)):
        (mod_dir / f"{dname}.json").write_text(json.dumps(model_json(tex, make_doll_elements(is_g)), separators=(",", ":")))
        (itm_dir / f"{dname}.json").write_text(json.dumps(item_ref(dname), separators=(",", ":")))

    port = make_portrait_32(PALETTES["std"])
    for ht in head_targets:
        write_png(ht, 32, 32, port)

    print(f"creeper_art: built {count} rig models + 2D summon item + dolls + 32x32 portrait!")


if __name__ == "__main__":
    build_all(Path("_test_cr_rp"), [Path("_test_cr_rp/creeper.png")])
