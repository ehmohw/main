"""8.2a: Pure-stdlib 3D VFX art generator for ALL 22 Tier III Choreographed Follower Arts!

Uses Minecraft 26.4 multi-axis Euler rotations ("x", "y", "z"), per-element "light_emission",
and smooth borderless 32x32 pixel shaders + crisp 16x16 8-bit GameBoy sprites so every attack
looks sculptural, vibrant, and cohesive with the pack.
"""
from __future__ import annotations
import json
import math
import pathlib
import struct
import zlib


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


def tex_grad(c0: tuple[int, int, int], c1: tuple[int, int, int], c2: tuple[int, int, int],
             gleam: tuple[int, int, int] | None = None, al: int = 248) -> bytes:
    px = mk_px(16, 16)
    for y in range(16):
        t = y / 15.0
        base = mix(c0, c1, t * 2.0)[:3] if t < 0.5 else mix(c1, c2, (t - 0.5) * 2.0)[:3]
        for x in range(16):
            c = base
            if gleam and 0 <= (x - y * 0.5 - 3) < 2.2:
                c = mix(c, gleam, 0.55)[:3]
            elif ((x * 7 + y * 11) % 13) == 0:
                c = mix(c, c0, 0.16)[:3]
            put(px, 16, 16, x, y, (c[0], c[1], c[2], al))
    return write_png(16, 16, px)


def tex_rainbow() -> bytes:
    """16x16 vivid 7-band rainbow gradient for Allie Avenger!"""
    bands = [
        (255, 68, 92), (255, 152, 54), (255, 232, 74), (82, 238, 128),
        (72, 212, 255), (124, 118, 255), (236, 108, 255),
    ]
    px = mk_px(16, 16)
    for y in range(16):
        u = y / 15.0 * (len(bands) - 1)
        idx = min(len(bands) - 2, int(u))
        c = mix(bands[idx], bands[idx + 1], u - idx)[:3]
        for x in range(16):
            g = 0.25 if (x + y) % 5 == 0 else 0.0
            put(px, 16, 16, x, y, mix(c, (255, 255, 255), g, 245))
    return write_png(16, 16, px)


def tex_ring(c_in: tuple[int, int, int], c_out: tuple[int, int, int], c_acc: tuple[int, int, int]) -> bytes:
    px = mk_px(16, 16)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 4.8 <= r <= 7.7:
                u = abs(r - 6.3) / 1.4
                c = mix(c_in, c_out, u)[:3]
                if (x + y) % 4 == 0:
                    c = mix(c, c_acc, 0.5)[:3]
                put(px, 16, 16, x, y, (c[0], c[1], c[2], int(242 * (1 - u * 0.35))))
    return write_png(16, 16, px)


def tex_clock_huge(ring: tuple[int, int, int], face: tuple[int, int, int], glow: tuple[int, int, int], dread: bool = False) -> bytes:
    """32x32 ornate astronomical clock face for World's End's The Final Hour!"""
    px = mk_px(32, 32)
    for y in range(32):
        for x in range(32):
            r = math.hypot(x - 15.5, y - 15.5)
            if r > 15.4:
                continue
            ang = math.atan2(y - 15.5, x - 15.5)
            if r >= 13.0:
                c = mix(ring, (255, 252, 236), 0.25 if int(ang * 6) % 2 == 0 else 0.0, 252)
            elif r >= 11.4:
                c = (glow[0], glow[1], glow[2], 235)
            elif r >= 4.2:
                tick = abs(((ang / (math.pi / 6.0)) + 12.5) % 1.0 - 0.5)
                if tick < 0.10 and r >= 7.8:
                    c = (ring[0], ring[1], ring[2], 250)
                elif abs(r - 8.2) < 0.65:
                    c = mix(ring, glow, 0.5, 210)
                else:
                    al = 145 if not dread else 175
                    c = (face[0], face[1], face[2], al)
            else:
                c = mix((255, 255, 255), glow, r / 4.2, 250)
            put(px, 32, 32, x, y, c)
    return write_png(32, 32, px)


def tex_pixel_sprite(rows: list[str], lut: dict[str, tuple[int, int, int, int]]) -> bytes:
    h = len(rows)
    w = len(rows[0])
    px = mk_px(w, h)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                put(px, w, h, x, y, lut[ch])
    return write_png(w, h, px)


def el(fr, to, tex: str, rot=None, light: int = 0, uv=None) -> dict:
    u = uv if uv is not None else [0, 0, 16, 16]
    d: dict = {
        'from': [round(v, 3) for v in fr],
        'to': [round(v, 3) for v in to],
        'faces': {f: {'uv': u, 'texture': f'#{tex}'} for f in ('north', 'south', 'east', 'west', 'up', 'down')},
    }
    if rot is not None:
        orig, rx, ry, rz = rot
        d['rotation'] = {'origin': [round(v, 3) for v in orig], 'x': round(rx, 2), 'y': round(ry, 2), 'z': round(rz, 2)}
    if light > 0:
        d['light_emission'] = light
    return d


def tapered(cx, cy, cz, length, width, depth, rx, ry, rz, tex: str, light: int = 12) -> list[dict]:
    out = []
    for i, (t0, t1, k) in enumerate(((0.0, 0.32, 0.62), (0.28, 0.72, 1.0), (0.68, 1.0, 0.45))):
        hw = width * k * 0.5
        hd = max(0.18, (depth - i * 0.05) * 0.5)
        out.append(el((cx - hw, cy + length * t0, cz - hd), (cx + hw, cy + length * t1, cz + hd), tex,
                      rot=((cx, cy, cz), rx, ry, rz), light=light))
    return out


# ================================================================ 16x16 8-BIT SPRITES
SPRITE_MARIO = ([
    ".....RRRRR......",
    "....RRRRRRRRR...",
    "....BBBSSBSS....",
    "...BSBSSSBSSS...",
    "...BSBBSSSBSSS..",
    "...BBSSSSBBBB...",
    ".....SSSSSSS....",
    "....RRBRRR......",
    "...RRRBRRRBR....",
    "..RRRRBBBBBRR...",
    "..SSRBYYBYYRS...",
    "..SSSBBBBBBSS...",
    "..SSBBBBBBBBSS..",
    "....BBB..BBB....",
    "...BBB....BBB...",
    "..BBBB....BBBB..",
], {'R': (232, 36, 36, 255), 'B': (38, 86, 232, 255), 'S': (255, 206, 152, 255), 'Y': (255, 224, 62, 255)})

SPRITE_LINK = ([
    ".....GGGGG......",
    "....GGGGGGGG....",
    "...GGYYYYYYGG...",
    "...GYSKSSKSYG...",
    "...GYSKSSKSYG...",
    "....SSSMMSSS....",
    "...GGGBBBBGGG...",
    "..GGGBBYYBBGGW..",
    "..SSBGBBBBGGWW..",
    "..SSSGGGGGGWW...",
    "....GGGGGGGW....",
    "....GG....GG....",
    "....BB....BB....",
    "...BBB....BBB...",
    "................",
    "................",
], {'G': (46, 186, 62, 255), 'Y': (248, 214, 72, 255), 'S': (255, 214, 166, 255),
    'K': (26, 26, 36, 255), 'M': (196, 126, 98, 255), 'B': (138, 76, 36, 255), 'W': (222, 244, 255, 255)})

SPRITE_KIRBY = ([
    "....PPPPPP......",
    "..PPPPPPPPPP....",
    ".PPPPPPPPPPPP...",
    ".PPPPKPPPKPPP...",
    "PPPPPKPPPKPPPP..",
    "PPPPPKPPPKPPPP..",
    "PPPRPPPPPPPRPP..",
    "PPPPPPPMMPPPPP..",
    "PPPPPPPMMPPPPP..",
    ".PPPPPPPPPPPP...",
    ".PPPPPPPPPPPP...",
    "..PPPPPPPPPP....",
    "..RRRR..RRRR....",
    ".RRRRR..RRRRR...",
    "................",
    "................",
], {'P': (255, 162, 208, 255), 'K': (24, 28, 72, 255), 'R': (228, 42, 86, 255), 'M': (184, 34, 72, 255)})

SPRITE_CAP_BAM = ([
    "..Y............YY............Y..",
    "...Y..OOOOOOOOOOOOOOOOOOOO..Y...",
    "....OOYYYYYYYYYYYYYYYYYYYYOO....",
    "...OYYYYYYYYYYYYYYYYYYYYYYYYO...",
    "..OYYBBBYY..YBBYY.YBYY.YBYBYYO..",
    "..OYYBYYBYY.BYYBY.YBBYYBBYBYYO..",
    "..OYYBBBYY..BBBBY.YBYBBYBYBYYO..",
    "..OYYBYYBYY.BYYBY.YBY..YBYBYYO..",
    "..OYYBBBYY..BYYBY.YBY..YBY.YYO..",
    "..OYYYYYYYYYYYYYYYYYYYYYYYBYYO..",
    "...OYYYYYYYYYYYYYYYYYYYYYYYYO...",
    "....OOYYYYYYYYYYYYYYYYYYYYOO....",
    "...Y..OOOOOOOOOOOOOOOOOOOO..Y...",
    "..Y........Y........Y........Y..",
    "................................",
    "................................",
], {'O': (22, 18, 28, 255), 'Y': (255, 224, 62, 255), 'B': (236, 42, 58, 255)})

SPRITE_CURSOR = ([
    ".KK.............",
    ".KWK............",
    ".KWWK...........",
    ".KWWWK..........",
    ".KWWWWK.........",
    ".KWWWWWK........",
    ".KWWWWWWK.......",
    ".KWWWWWWWK......",
    ".KWWWWWWWWK.....",
    ".KWWWWWWKKKK....",
    ".KWWWKWWK.......",
    ".KWWK.KWWK......",
    ".KWK..KWWK......",
    ".KK....KWWK.....",
    ".......KWWK.....",
    "........KK......",
], {'K': (18, 22, 32, 255), 'W': (248, 252, 255, 255)})


# ================================================================ GENERATE ALL 8.2a VFX
def generate_into(rp_root: pathlib.Path) -> dict[str, int]:
    bm = rp_root / 'assets' / 'bm'
    tex_dir = bm / 'textures' / 'item' / 'ha'
    mdl_dir = bm / 'models' / 'item'
    itm_dir = bm / 'items'
    tex_dir.mkdir(parents=True, exist_ok=True)
    mdl_dir.mkdir(parents=True, exist_ok=True)
    itm_dir.mkdir(parents=True, exist_ok=True)

    n_tex = n_mdl = 0

    def wtex(name: str, data: bytes) -> str:
        nonlocal n_tex
        (tex_dir / f'{name}.png').write_bytes(data)
        n_tex += 1
        return f'bm:item/ha/{name}'

    def wmdl(name: str, textures: dict[str, str], elements: list[dict]) -> None:
        nonlocal n_mdl
        m = {'textures': textures, 'elements': elements}
        (mdl_dir / f'{name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        it = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}
        (itm_dir / f'{name}.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
        n_mdl += 1

    def wflat(name: str, png_bytes: bytes) -> None:
        nonlocal n_mdl
        t = wtex(name, png_bytes)
        m = {'parent': 'minecraft:item/generated', 'textures': {'layer0': t}}
        (mdl_dir / f'{name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        it = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}
        (itm_dir / f'{name}.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
        n_mdl += 1

    # ---- Shared smooth textures
    t_rainbow = wtex('rainbow', tex_rainbow())
    t_gold    = wtex('gold',    tex_grad((255, 244, 178), (242, 198, 68), (176, 124, 28), (255, 255, 232)))
    t_silver  = wtex('silver',  tex_grad((248, 252, 255), (196, 214, 244), (124, 146, 192), (255, 255, 255)))
    t_aqua    = wtex('aqua',    tex_grad((216, 252, 255), (68, 216, 252), (24, 126, 224), (255, 255, 255), 232))
    t_eth     = wtex('eth',     tex_grad((255, 252, 255), (222, 198, 255), (124, 228, 255), (255, 242, 178), 238))
    t_wf      = wtex('wf',      tex_grad((232, 254, 255), (72, 222, 255), (20, 114, 236), (255, 255, 255), 240))
    t_magma   = wtex('magma',   tex_grad((255, 238, 124), (255, 112, 32), (112, 24, 18), (255, 252, 200)))
    t_basalt  = wtex('basalt',  tex_grad((76, 62, 68), (44, 34, 40), (22, 16, 20), (144, 72, 48)))
    t_venom   = wtex('venom',   tex_grad((192, 255, 146), (62, 216, 98), (48, 24, 88), (234, 255, 208)))
    t_ghost   = wtex('ghost',   tex_grad((234, 255, 246), (124, 242, 206), (48, 118, 132), (255, 255, 255), 215))
    t_eraser  = wtex('eraser',  tex_grad((255, 204, 222), (244, 132, 168), (204, 86, 128), (255, 238, 244)))
    t_blue    = wtex('blue',    tex_grad((174, 234, 255), (62, 156, 255), (26, 78, 184), (240, 252, 255), 220))
    t_chaos   = wtex('chaos',   tex_grad((255, 124, 248), (186, 36, 218), (22, 8, 36), (255, 218, 255)))
    t_glitch  = wtex('glitch',  tex_grad((112, 255, 146), (248, 62, 228), (24, 24, 48), (240, 255, 255), 236))
    t_dark    = wtex('dark',    tex_grad((142, 34, 68), (38, 12, 30), (10, 4, 14), (248, 52, 92)))
    t_pure    = wtex('pure',    tex_grad((255, 254, 246), (255, 226, 138), (186, 234, 255), (255, 255, 255), 240))
    t_laser   = wtex('laser',   tex_grad((255, 236, 178), (255, 62, 74), (192, 18, 36), (255, 255, 244), 235))
    t_tnt     = wtex('tnt',     tex_grad((244, 68, 56), (236, 236, 236), (218, 42, 34), (255, 255, 255)))
    t_planet1 = wtex('planet1', tex_grad((255, 198, 234), (168, 114, 248), (82, 54, 168), (255, 244, 255)))
    t_planet2 = wtex('planet2', tex_grad((186, 252, 255), (78, 198, 248), (42, 94, 192), (255, 255, 255)))
    t_planet3 = wtex('planet3', tex_grad((255, 242, 178), (255, 152, 108), (188, 72, 94), (255, 252, 228)))
    t_ring_gl = wtex('ring_gl', tex_ring((255, 246, 186), (242, 188, 54), (255, 255, 255)))
    t_ring_bl = wtex('ring_bl', tex_ring((224, 248, 255), (64, 168, 255), (144, 244, 255)))
    t_ring_ch = wtex('ring_ch', tex_ring((255, 184, 255), (178, 32, 214), (255, 78, 146)))
    t_ring_gt = wtex('ring_gt', tex_ring((134, 255, 164), (248, 62, 224), (255, 255, 255)))

    # 1. Leo — Tidal Water Plume (norm / eth / wf)
    for k, tx in (('norm', t_aqua), ('eth', t_eth), ('wf', t_wf)):
        tm = {'t': tx, 'particle': tx}
        els = [
            *tapered(8, 0, 8, 20, 6.2, 6.2, 0, 0, 0, 't', 13),
            *tapered(8, 1, 8, 16, 4.0, 4.0, 18, 0, 18, 't', 14),
            *tapered(8, 1, 8, 16, 4.0, 4.0, -18, 0, -18, 't', 14),
        ]
        wmdl(f'ha_plume_{k}', tm, els)

    # 2. Celi — Crescent Moonlight Gale Arc (norm / eth / wf)
    for k, tx in (('norm', t_silver), ('eth', t_eth), ('wf', t_wf)):
        tm = {'t': tx, 'particle': tx}
        els = [
            el((2.0, 7.2, 6.2), (14.0, 8.8, 9.8), 't', rot=((8, 8, 8), 0, 0, 0), light=14),
            el((-2.0, 7.3, 4.2), (3.8, 8.7, 7.4), 't', rot=((2.0, 8, 7.0), 0, 32, 0), light=15),
            el((12.2, 7.3, 4.2), (18.0, 8.7, 7.4), 't', rot=((14.0, 8, 7.0), 0, -32, 0), light=15),
        ]
        wmdl(f'ha_moon_{k}', tm, els)

    # 3. Allie Avenger — Sweeping 7-band Rainbow Arc & Prismatic Star
    tm_rb = {'t': t_rainbow, 'g': t_gold, 'particle': t_rainbow}
    arc_els = []
    for i in range(9):
        deg = -72 + i * 18
        rad = math.radians(deg)
        cx = 8.0 + math.sin(rad) * 11.5
        cy = 4.0 + math.cos(rad) * 11.5
        arc_els.append(el((cx - 2.3, cy - 1.6, 7.2), (cx + 2.3, cy + 1.6, 8.8), 't',
                          rot=((cx, cy, 8), 0, 0, -deg), light=15))
    wmdl('ha_rainbow_arc', tm_rb, arc_els)
    star_els = [
        el((5.2, 5.2, 6.8), (10.8, 10.8, 9.2), 't', rot=((8, 8, 8), 0, 0, 0), light=15),
        el((5.2, 5.2, 6.8), (10.8, 10.8, 9.2), 'g', rot=((8, 8, 8), 0, 0, 45), light=15),
    ]
    wmdl('ha_star', tm_rb, star_els)

    # 4. The Eraser — Giant Rubber Eraser Swipe Block
    tm_er = {'e': t_eraser, 'b': t_blue, 'particle': t_eraser}
    wmdl('ha_eraser', tm_er, [
        el((3.0, 4.5, 4.0), (13.0, 11.5, 11.0), 'e', rot=((8, 8, 8), 8, 14, -12), light=8),
        el((2.8, 4.3, 9.5), (13.2, 11.7, 13.5), 'b', rot=((8, 8, 8), 8, 14, -12), light=10),
    ])

    # 5. Apophiss — Spectral Serpent Fangs & Venom/Ethereal/WF Fissure Spikes
    for k, tx in (('norm', t_venom), ('eth', t_eth), ('wf', t_wf)):
        tm = {'t': tx, 'd': t_dark, 'particle': tx}
        wmdl(f'ha_serp_jaw_{k}', tm, [
            el((3.0, 6.5, 3.0), (13.0, 9.5, 13.0), 'd', light=6),
            *tapered(4.4, 9.0, 4.8, 6.5, 1.8, 1.8, 18, 0, -10, 't', 15),
            *tapered(11.6, 9.0, 4.8, 6.5, 1.8, 1.8, 18, 0, 10, 't', 15),
            *tapered(8.0, 9.0, 3.6, 5.2, 1.5, 1.5, 22, 0, 0, 't', 14),
        ])

    # 6. Ashur — Volcanic Magma Basalt Spire
    tm_as = {'m': t_magma, 'b': t_basalt, 'particle': t_magma}
    wmdl('ha_magma_spire', tm_as, [
        *tapered(8, 0, 8, 22, 6.8, 6.8, 0, 0, 0, 'b', 5),
        *tapered(8, 2, 8, 21, 3.6, 3.6, 0, 45, 0, 'm', 15),
        *tapered(4.5, 0, 8, 11, 2.8, 2.8, 0, 0, 24, 'm', 14),
        *tapered(11.5, 0, 8, 11, 2.8, 2.8, 0, 0, -24, 'm', 14),
    ])

    # 7. Omega — Spectral Ghost Wisp
    tm_om = {'g': t_ghost, 'd': t_dark, 'particle': t_ghost}
    wmdl('ha_ghost_wisp', tm_om, [
        el((5.0, 5.5, 5.0), (11.0, 11.5, 11.0), 'g', rot=((8, 8, 8), 0, 45, 0), light=15),
        *tapered(8, 6.0, 9.0, -9.0, 3.4, 2.2, 55, 0, 0, 'g', 13),
    ])

    # 8. Emerson — Brass & Gold Clockwork Flourish Arc
    tm_em = {'g': t_gold, 's': t_silver, 'particle': t_gold}
    wmdl('ha_emerson_arc', tm_em, [
        el((1.5, 7.4, 6.5), (14.5, 8.6, 9.5), 's', light=14),
        el((3.0, 7.2, 6.0), (13.0, 8.8, 7.4), 'g', light=15),
        el((-1.5, 7.5, 4.8), (3.0, 8.5, 7.4), 'g', rot=((2.0, 8, 7.0), 0, 28, 0), light=15),
        el((13.0, 7.5, 4.8), (17.5, 8.5, 7.4), 'g', rot=((14.0, 8, 7.0), 0, -28, 0), light=15),
    ])

    # 9. Mr. Capshun — 3D Comic Text Slam ([BAM!])
    wflat('ha_cap_bam', tex_pixel_sprite(*SPRITE_CAP_BAM))

    # 10. The Cursor — Pixel Pointer, Heavy Hourglass, Marquee Box, Loading Spinner Ring
    wflat('ha_cursor_hand', tex_pixel_sprite(*SPRITE_CURSOR))
    tm_cu = {'g': t_gold, 'b': t_blue, 's': t_silver, 'r': t_ring_bl, 'particle': t_blue}
    wmdl('ha_cursor_hg', tm_cu, [
        el((3.0, 14.2, 3.0), (13.0, 16.0, 13.0), 'g', light=10),
        el((3.0, 0.0, 3.0),  (13.0, 1.8, 13.0),  'g', light=10),
        *tapered(8, 8, 8,  6.8, 7.2, 7.2, 0, 45, 0, 'b', 14),
        *tapered(8, 8, 8, -6.8, 7.2, 7.2, 0, 45, 0, 'b', 14),
        el((7.2, 2.0, 7.2), (8.8, 14.0, 8.8), 's', light=15),
    ])
    wmdl('ha_cursor_spin', tm_cu, [el((0, 7.5, 0), (16, 8.5, 16), 'r', light=15)])

    # 11. Donado — Royal Golden Ring
    tm_dn = {'r': t_ring_gl, 'particle': t_ring_gl}
    wmdl('ha_gold_ring', tm_dn, [el((0, 7.5, 0), (16, 8.5, 16), 'r', light=15)])

    # 12. Golden Goose — Gleaming 3D Golden Egg
    tm_gg = {'g': t_gold, 'particle': t_gold}
    wmdl('ha_gold_egg', tm_gg, [
        el((4.8, 3.0, 4.8), (11.2, 10.6, 11.2), 'g', light=12),
        el((5.6, 10.0, 5.6), (10.4, 13.4, 10.4), 'g', light=14),
        el((6.4, 13.0, 6.4), (9.6, 14.6, 9.6), 'g', light=15),
    ])

    # 13. The GameBoy — Crisp 16x16 8-Bit Mario, Link, Kirby & Kirby's Star!
    wflat('ha_gb_mario', tex_pixel_sprite(*SPRITE_MARIO))
    wflat('ha_gb_link',  tex_pixel_sprite(*SPRITE_LINK))
    wflat('ha_gb_kirby', tex_pixel_sprite(*SPRITE_KIRBY))

    # 14. Gem of Chaos — Fractured Chaos Chunk & Entropy Rift Ring
    tm_ch = {'c': t_chaos, 'r': t_ring_ch, 'particle': t_chaos}
    wmdl('ha_chaos_chunk', tm_ch, [
        el((4.2, 4.2, 4.2), (11.8, 11.8, 11.8), 'c', rot=((8, 8, 8), 28, 45, 18), light=14),
    ])
    wmdl('ha_chaos_rift', tm_ch, [el((0, 7.5, 0), (16, 8.5, 16), 'r', light=15)])

    # 15. The Glitch — Corrupted Neon Glitch Cube & Pulse Grid
    tm_gt = {'g': t_glitch, 'r': t_ring_gt, 'particle': t_glitch}
    wmdl('ha_glitch_cube', tm_gt, [
        el((4.0, 4.0, 4.0), (12.0, 12.0, 12.0), 'g', rot=((8, 8, 8), 22, 34, 15), light=15),
        el((5.2, 5.2, 5.2), (10.8, 10.8, 10.8), 'g', rot=((8, 8, 8), -28, 45, -18), light=15),
    ])
    wmdl('ha_glitch_grid', tm_gt, [el((0, 7.5, 0), (16, 8.5, 16), 'r', light=15)])

    # 16. Steve — Crisp Mini-TNT
    tm_st = {'t': t_tnt, 'particle': t_tnt}
    wmdl('ha_mini_tnt', tm_st, [el((3.5, 3.5, 3.5), (12.5, 12.5, 12.5), 't', light=6)])

    # 17. The Shadow — Dark Umbral Blade & Purified Radiant Ribbon Blade
    wmdl('ha_sh_dark', {'t': t_dark, 'particle': t_dark}, [
        *tapered(8, 0, 8, 22, 4.8, 1.4, 16, 0, 0, 't', 13),
        *tapered(6, 2, 8, 16, 2.8, 1.0, 10, 0, 22, 't', 14),
    ])
    wmdl('ha_sh_pure', {'t': t_pure, 'particle': t_pure}, [
        *tapered(8, 0, 8, 22, 4.8, 1.4, 16, 0, 0, 't', 15),
        *tapered(10, 2, 8, 16, 2.8, 1.0, 10, 0, -22, 't', 15),
    ])

    # 18. Fractured Light — Iridescent Cathedral Shard & Rose Mandala
    tm_fl = {'e': t_eth, 'd': t_dark, 'g': t_gold, 'particle': t_eth}
    wmdl('ha_fl_shard', tm_fl, [*tapered(8, 1, 8, 14, 3.8, 0.9, 90, 0, 0, 'e', 15)])
    rose_els = []
    for i in range(8):
        deg = i * 45
        rose_els.extend(tapered(8, 8, 8, 12.5, 3.4, 0.65, 0, 0, deg, 'd' if i in (2, 6) else 'e', 14))
    wmdl('ha_fl_rose', tm_fl, rose_els)

    # 19. Galax-Wee — 3 Adorable Ringed Mini-Planets
    for idx, pt in ((1, t_planet1), (2, t_planet2), (3, t_planet3)):
        tm_p = {'p': pt, 'r': t_ring_gl, 'particle': pt}
        wmdl(f'ha_planet_{idx}', tm_p, [
            el((4.5, 4.5, 4.5), (11.5, 11.5, 11.5), 'p', rot=((8, 8, 8), 15, 25 * idx, 10), light=14),
            el((0.8, 7.6, 0.8), (15.2, 8.4, 15.2), 'r', rot=((8, 8, 8), 24, 0, -18), light=15),
        ])

    # 20. Vivienne Vault — Ornate Golden Vault Door, Spinning Coin, Heist Laser
    tm_vv = {'g': t_gold, 's': t_silver, 'l': t_laser, 'particle': t_gold}
    wmdl('ha_vault_door', tm_vv, [
        el((1.5, 0.5, 6.2), (14.5, 15.5, 9.8), 'g', light=10),
        el((3.0, 2.0, 5.8), (13.0, 14.0, 10.2), 's', light=8),
        # Vault wheel spokes
        el((7.2, 4.2, 5.2), (8.8, 11.8, 6.4), 'g', rot=((8, 8, 5.8), 0, 0, 0), light=14),
        el((7.2, 4.2, 5.2), (8.8, 11.8, 6.4), 'g', rot=((8, 8, 5.8), 0, 0, 60), light=14),
        el((7.2, 4.2, 5.2), (8.8, 11.8, 6.4), 'g', rot=((8, 8, 5.8), 0, 0, 120), light=14),
    ])
    wmdl('ha_gold_coin', tm_vv, [el((4.5, 4.5, 7.0), (11.5, 11.5, 9.0), 'g', rot=((8, 8, 8), 0, 0, 45), light=15)])
    wmdl('ha_vault_laser', tm_vv, [el((7.1, 7.1, 0.0), (8.9, 8.9, 16.0), 'l', light=15)])

    # 21. World's End — Giant Astronomical Final-Hour Clock Dial & Judgment Pillars
    t_clk_div = wtex('we_clk_div', tex_clock_huge((246, 206, 84), (24, 34, 68), (118, 244, 255), False))
    t_clk_twi = wtex('we_clk_twi', tex_clock_huge((232, 188, 92), (38, 20, 58), (222, 114, 255), False))
    t_clk_drd = wtex('we_clk_drd', tex_clock_huge((224, 48, 82),  (22, 8, 20),  (255, 86, 116),  True))
    for k, ct in (('div', t_clk_div), ('twi', t_clk_twi), ('drd', t_clk_drd)):
        wmdl(f'ha_we_clock_{k}', {'c': ct, 'particle': ct}, [el((0, 7.7, 0), (16, 8.3, 16), 'c', light=15)])
    wmdl('ha_we_pillar_div', {'t': t_gold, 'c': t_aqua, 'particle': t_gold}, [
        el((5.5, 0.0, 5.5), (10.5, 16.0, 10.5), 'c', light=15),
        el((4.2, 0.0, 4.2), (11.8, 16.0, 11.8), 't', rot=((8, 8, 8), 0, 45, 0), light=14),
    ])
    wmdl('ha_we_pillar_drd', {'t': t_dark, 'c': t_laser, 'particle': t_dark}, [
        el((5.5, 0.0, 5.5), (10.5, 16.0, 10.5), 'c', light=15),
        el((4.2, 0.0, 4.2), (11.8, 16.0, 11.8), 't', rot=((8, 8, 8), 0, 45, 0), light=13),
    ])

    return {'textures': n_tex, 'models': n_mdl}


if __name__ == '__main__':
    import sys
    out = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).resolve().parent / '_ha_vfx_out'
    print('Generated 8.2a HeroArts VFX:', generate_into(out))
