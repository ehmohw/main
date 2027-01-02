"""
8.3j: Bespoke 64x64 Shiny Texture Overhaul for Emma (d9), Celi (o8), and Leo (c7).

  - Emma Shiny (`d9` — Royal Starlight Velvet & Champagne-Gold Gown):
      Replaces plain lilac with deep royal twilight-amethyst velvet woven with twinkling
      gold star-speckles, embroidered gold hem filigree, champagne-gold belt/buckle,
      luminous diamond-aqua brooch, and pearlescent ivory lace across all `em_*_d9*` models!
  - Celi Shiny (`o8` — Aurora Borealis Valkyrie):
      Replaces plain hot pink with iridescent midnight-teal & aurora-violet woven winter
      garments, snow-white aurora fur trim, frost-silver steel, prismatic aurora ice, and
      starlight-gold moon/star emblems across all `ce_*_o8*` models!
  - Leo Shiny (`c7` — Burnished Rust Tunic & Blackened Obsidian Knight):
      PRESERVES Leo's existing rusty copper-rose tunic, skirt, and cape (`le_tunic_c7`,
      `le_skirt_c7`, `le_cape_c7`) untouched, and pairs them with dark forged blackened-obsidian
      gunmetal plate & chainmail armor (`le_steel_c7`, `le_steel_dk_c7`, `le_mail_c7`),
      burnished antique-bronze trim (`le_rim_c7`, `le_gold_c7`), dark charcoal belt
      (`le_belt_c7`), and molten ember-gold emblem (`le_emblem_c7`, `le_gem_c7`) across
      all `le_*_c7*` models!
"""
from __future__ import annotations
import json, math, random, struct, zlib
from pathlib import Path


def write_png(w: int, h: int, px: bytearray) -> bytes:
    def chunk(tag: bytes, body: bytes) -> bytes:
        return struct.pack(">I", len(body)) + tag + body + struct.pack(">I", zlib.crc32(tag + body) & 0xFFFFFFFF)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        raw += px[y * w * 4:(y + 1) * w * 4]
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")


def clamp8(v: float) -> int:
    return max(0, min(255, int(round(v))))


def mix3(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return (clamp8(a[0] + (b[0] - a[0]) * t), clamp8(a[1] + (b[1] - a[1]) * t), clamp8(a[2] + (b[2] - a[2]) * t))


def put(px: bytearray, w: int, x: int, y: int, rgb: tuple[int, int, int], a: int = 255):
    if 0 <= x < w and 0 <= y < w:
        i = (y * w + x) * 4
        px[i:i + 4] = bytes((rgb[0], rgb[1], rgb[2], a))


def tex_velvet(hi, mid, lo, trim, seed: int, hem: bool = False, stars: bool = True, aurora: tuple[int, int, int] | None = None) -> bytes:
    W = 64
    px = bytearray(W * W * 4)
    rnd = random.Random(seed)
    for y in range(W):
        ty = y / 63.0
        for x in range(W):
            fold = 0.5 + 0.5 * math.sin(x * 0.36 + math.sin(y * 0.12) * 0.8)
            c = mix3(lo, mid, 0.35 + 0.55 * fold)
            if fold > 0.78:
                c = mix3(c, hi, (fold - 0.78) / 0.22 * 0.65)
            if aurora is not None:
                wave = 0.5 + 0.5 * math.sin(x * 0.16 - y * 0.14 + math.sin(x * 0.08) * 1.6)
                if wave > 0.58:
                    c = mix3(c, aurora, (wave - 0.58) / 0.42 * 0.58)
            weave = ((x & 1) ^ (y & 1)) * 4 - 2
            n = rnd.randint(-5, 5) + weave
            c = (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n))
            # Soft shadow at bottom hem
            c = mix3(c, lo, 0.22 * ty)
            put(px, W, x, y, c)
    if stars:
        for _ in range(38):
            sx, sy = rnd.randint(2, 61), rnd.randint(2, 50)
            sc = trim if rnd.random() < 0.7 else (245, 250, 255)
            put(px, W, sx, sy, sc)
            if rnd.random() < 0.35:
                for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    put(px, W, sx + ox, sy + oy, mix3(mid, sc, 0.45))
    if hem:
        for y in range(53, 64):
            for x in range(W):
                if y in (53, 63):
                    put(px, W, x, y, mix3(lo, (10, 8, 16), 0.55))
                elif y in (55, 61):
                    put(px, W, x, y, mix3(trim, (255, 255, 240), 0.25 if x % 4 == 0 else 0.0))
                elif y in (56, 57, 58, 59, 60):
                    pat = ((x + y) % 6 == 0) or ((x - y) % 6 == 0)
                    put(px, W, x, y, trim if pat else mix3(lo, trim, 0.20))
    return write_png(W, W, px)


def tex_metal(hi, mid, lo, sheen, seed: int, rivets: bool = True) -> bytes:
    W = 64
    px = bytearray(W * W * 4)
    rnd = random.Random(seed)
    for y in range(W):
        for x in range(W):
            band = 0.5 + 0.5 * math.sin(x * 0.17 - y * 0.13 + 0.5)
            c = mix3(lo, mid, 0.40 + 0.60 * band)
            if band > 0.80:
                c = mix3(c, hi, (band - 0.80) / 0.20 * 0.72)
            if band > 0.93:
                c = mix3(c, sheen, 0.55)
            if x in (0, 1, 62, 63) or y in (0, 1, 62, 63) or y == 31:
                c = mix3(c, lo, 0.55)
            n = rnd.randint(-5, 5)
            put(px, W, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n)))
    if rivets:
        for ry in (5, 27, 36, 58):
            for rx in (5, 21, 42, 58):
                put(px, W, rx, ry, lo)
                put(px, W, rx + 1, ry + 1, hi)
    return write_png(W, W, px)


def tex_chainmail(hi, mid, lo, seed: int) -> bytes:
    W = 64
    px = bytearray(W * W * 4)
    rnd = random.Random(seed)
    for y in range(W):
        for x in range(W):
            ring = ((x + (y // 2) * 2) % 4, y % 4)
            if ring in ((0, 0), (1, 0), (0, 1)):
                c = hi
            elif ring in ((2, 2), (3, 2), (2, 3)):
                c = mid
            else:
                c = lo
            n = rnd.randint(-4, 4)
            put(px, W, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n)))
    return write_png(W, W, px)


def tex_fur(hi, mid, lo, tint, seed: int) -> bytes:
    W = 64
    px = bytearray(W * W * 4)
    rnd = random.Random(seed)
    for y in range(W):
        for x in range(W):
            tuft = math.sin(x * 0.55 + (y // 4) * 1.3) * 0.5 + 0.5
            c = mix3(lo, mid, 0.4 + 0.6 * tuft)
            if (x + y * 3) % 7 == 0:
                c = mix3(c, hi, 0.65)
            elif (x * 5 + y) % 13 == 0:
                c = mix3(c, tint, 0.45)
            n = rnd.randint(-6, 6)
            put(px, W, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n)))
    return write_png(W, W, px)


def tex_jewel(hi, mid, lo, rim, seed: int) -> bytes:
    W = 64
    px = bytearray(W * W * 4)
    rnd = random.Random(seed)
    for y in range(W):
        for x in range(W):
            d = math.hypot(x - 31.5, y - 31.5) / 31.5
            if d > 0.92:
                c = rim
            else:
                c = mix3(hi, mid, min(1.0, d * 1.25)) if d < 0.6 else mix3(mid, lo, (d - 0.6) / 0.35)
                if abs((x - 20) + (y - 20)) < 5 and d < 0.65:
                    c = mix3(c, (255, 255, 255), 0.72)
            n = rnd.randint(-4, 4)
            put(px, W, x, y, (clamp8(c[0] + n), clamp8(c[1] + n), clamp8(c[2] + n)))
    return write_png(W, W, px)


def generate_textures_and_remap() -> tuple[dict[str, bytes], dict[str, dict[str, str]]]:
    """
    Returns:
      - textures: mapping of `assets/bm/textures/block/<name>.png` -> PNG bytes
      - remaps:   per-group texture replacement dicts for Emma (`d9`), Celi (`o8`), and Leo (`c7`).
    """
    tex: dict[str, bytes] = {}
    pre = "assets/bm/textures/block/"

    # ---------------- 1. EMMA SHINY (d9): Royal Starlight Velvet & Champagne-Gold Gown
    tex[pre + "em2_blue_d9.png"]   = tex_velvet((92, 62, 162), (48, 28, 102), (22, 12, 54), (255, 228, 128), 3101, hem=False, stars=True)
    tex[pre + "em2_chest_d9.png"]  = tex_velvet((104, 70, 178), (56, 32, 114), (26, 14, 60), (255, 232, 138), 3102, hem=True, stars=True)
    tex[pre + "em2_skirt_d9.png"]  = tex_velvet((88, 56, 158), (44, 24, 96), (20, 10, 48), (255, 226, 124), 3103, hem=True, stars=True)
    tex[pre + "em2_belt_d9.png"]   = tex_velvet((146, 52, 118), (94, 26, 76), (48, 12, 42), (255, 228, 134), 3104, hem=True, stars=False)
    tex[pre + "em2_buckle_d9.png"] = tex_metal((255, 242, 174), (234, 188, 72), (144, 102, 28), (255, 255, 242), 3105, rivets=False)
    tex[pre + "em2_brooch_d9.png"] = tex_jewel((228, 254, 255), (104, 236, 255), (48, 136, 214), (255, 224, 116), 3106)
    tex[pre + "em2_gem_d9.png"]    = tex_jewel((255, 236, 255), (218, 124, 255), (118, 44, 186), (255, 232, 134), 3107)
    tex[pre + "em2_white_d9.png"]  = tex_velvet((255, 252, 246), (242, 234, 224), (204, 192, 186), (255, 226, 136), 3108, hem=True, stars=False)

    # ---------------- 2. CELI SHINY (o8): Aurora Borealis Valkyrie
    tex[pre + "ce_tunic_o8.png"]   = tex_velvet((48, 128, 146), (22, 62, 92), (10, 26, 52), (146, 255, 228), 3201, hem=True, stars=True, aurora=(152, 92, 242))
    tex[pre + "ce_skirt_o8.png"]   = tex_velvet((56, 142, 158), (24, 68, 98), (10, 28, 56), (176, 255, 236), 3202, hem=True, stars=True, aurora=(112, 246, 206))
    tex[pre + "ce_fur_o8.png"]     = tex_fur((252, 255, 255), (222, 244, 250), (168, 206, 226), (186, 144, 255), 3203)
    tex[pre + "ce_steel_o8.png"]   = tex_metal((212, 246, 255), (126, 168, 208), (58, 76, 124), (255, 255, 255), 3204, rivets=True)
    tex[pre + "ce_ice_o8.png"]     = tex_jewel((222, 255, 248), (94, 244, 224), (92, 98, 238), (218, 252, 255), 3205)
    tex[pre + "ce_belt_o8.png"]    = tex_metal((248, 228, 154), (192, 152, 66), (92, 68, 28), (255, 252, 226), 3206, rivets=False)
    tex[pre + "ce_stripe_o8.png"]  = tex_metal((164, 255, 238), (108, 226, 212), (54, 142, 168), (255, 255, 255), 3207, rivets=False)
    tex[pre + "ce_moon_o8.png"]    = tex_jewel((255, 252, 218), (246, 218, 114), (176, 134, 48), (255, 255, 240), 3208)
    tex[pre + "ce_star_o8.png"]    = tex_jewel((224, 255, 255), (116, 248, 255), (72, 154, 242), (255, 244, 178), 3209)
    tex[pre + "ce_mitt_o8.png"]    = tex_velvet((68, 54, 122), (34, 26, 74), (16, 12, 42), (146, 255, 232), 3210, hem=False, stars=False)

    # ---------------- 3. LEO SHINY (c7): PRESERVES his rusty tunic/skirt/cape (`le_tunic_c7`/`le_skirt_c7`/`le_cape_c7`),
    #                    pairs them with matching DARK FORGED OBSIDIAN-GUNMETAL ARMOR & BURNISHED BRONZE TRIM!
    tex[pre + "le_steel_c7.png"]    = tex_metal((84, 78, 90), (44, 40, 50), (20, 18, 26), (148, 124, 126), 3301, rivets=True)
    tex[pre + "le_steel_dk_c7.png"] = tex_metal((56, 50, 62), (28, 24, 34), (12, 10, 16), (112, 88, 86), 3302, rivets=True)
    tex[pre + "le_mail_c7.png"]     = tex_chainmail((76, 68, 78), (44, 38, 46), (18, 15, 22), 3303)
    tex[pre + "le_rim_c7.png"]      = tex_metal((224, 148, 114), (164, 88, 62), (82, 38, 28), (255, 212, 182), 3304, rivets=False)
    tex[pre + "le_gold_c7.png"]     = tex_metal((238, 166, 116), (178, 104, 64), (96, 48, 28), (255, 226, 192), 3305, rivets=False)
    tex[pre + "le_belt_c7.png"]     = tex_metal((64, 44, 42), (38, 24, 24), (18, 10, 12), (126, 84, 72), 3306, rivets=True)
    tex[pre + "le_emblem_c7.png"]   = tex_jewel((255, 218, 146), (232, 122, 54), (138, 42, 24), (224, 148, 108), 3307)
    tex[pre + "le_gem_c7.png"]      = tex_jewel((255, 196, 146), (226, 88, 52), (122, 26, 22), (218, 142, 104), 3308)

    remaps = {
        "emma": {
            "bm:block/em2_belt":   "bm:block/em2_belt_d9",
            "bm:block/em2_buckle": "bm:block/em2_buckle_d9",
            "bm:block/em2_brooch": "bm:block/em2_brooch_d9",
            "bm:block/em2_gem":    "bm:block/em2_gem_d9",
            "bm:block/em2_white":  "bm:block/em2_white_d9",
        },
        "celi": {
            "bm:block/ce_fur":    "bm:block/ce_fur_o8",
            "bm:block/ce_steel":  "bm:block/ce_steel_o8",
            "bm:block/ce_ice":    "bm:block/ce_ice_o8",
            "bm:block/ce_belt":   "bm:block/ce_belt_o8",
            "bm:block/ce_stripe": "bm:block/ce_stripe_o8",
            "bm:block/ce_moon":   "bm:block/ce_moon_o8",
            "bm:block/ce_star":   "bm:block/ce_star_o8",
            "bm:block/ce_mitt":   "bm:block/ce_mitt_o8",
        },
        "leo": {
            "bm:block/le_steel":    "bm:block/le_steel_c7",
            "bm:block/le_steel_dk": "bm:block/le_steel_dk_c7",
            "bm:block/le_mail":     "bm:block/le_mail_c7",
            "bm:block/le_rim":      "bm:block/le_rim_c7",
            "bm:block/le_gold":     "bm:block/le_gold_c7",
            "bm:block/le_belt":     "bm:block/le_belt_c7",
            "bm:block/le_emblem":   "bm:block/le_emblem_c7",
            "bm:block/le_gem":      "bm:block/le_gem_c7",
            "bm:item/b/g4_le_steel":    "bm:block/le_steel_c7",
            "bm:item/b/g4_le_steel_dk": "bm:block/le_steel_dk_c7",
            "bm:item/b/g4_le_mail":     "bm:block/le_mail_c7",
            "bm:item/b/g4_le_emblem":   "bm:block/le_emblem_c7",
        },
    }
    return tex, remaps


def patch_model_json(model_name: str, raw: bytes, remaps: dict[str, dict[str, str]]) -> bytes | None:
    """If model_name is an Emma d9, Celi o8, or Leo c7 model, remap its armor/trim textures cleanly."""
    who = None
    if "_d9" in model_name and (model_name.startswith("em_") or "_em_" in model_name):
        who = "emma"
    elif "_o8" in model_name and (model_name.startswith("ce_") or "_ce_" in model_name):
        who = "celi"
    elif "_c7" in model_name and (model_name.startswith("le_") or "_le_" in model_name):
        who = "leo"
    if not who:
        return None
    rmap = remaps[who]
    obj = json.loads(raw.decode("utf-8"))
    texs = obj.get("textures")
    if not isinstance(texs, dict):
        return None
    changed = False
    for k, v in list(texs.items()):
        if v in rmap:
            texs[k] = rmap[v]
            changed = True
    if not changed:
        return None
    return json.dumps(obj, separators=(",", ":")).encode("utf-8")
