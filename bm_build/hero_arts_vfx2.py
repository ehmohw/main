"""8.2b HeroArts Batch 2 — 3D VFX models & borderless/comic textures for all remaining followers.

Pure Python stdlib (no Pillow). Every element has explicit face UVs and MC 26.4 multi-axis Euler rotations.
"""
from __future__ import annotations
import json
import math
import pathlib
import struct
import zlib

# ================================================================ PNG HELPERS
def write_png(w: int, h: int, px: list[list[tuple[int, int, int, int]]]) -> bytes:
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            raw.extend(px[y][x])
    def ck(t: bytes, d: bytes) -> bytes:
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xFFFFFFFF)
    ih = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    return b'\x89PNG\r\n\x1a\n' + ck(b'IHDR', ih) + ck(b'IDAT', zlib.compress(bytes(raw), 6)) + ck(b'IEND', b'')

def mk_px(w: int, h: int, c=(0, 0, 0, 0)):
    return [[c for _ in range(w)] for _ in range(h)]

def mix(a, b, t: float, alpha: int = 255):
    t = max(0.0, min(1.0, t))
    return (int(a[0] + (b[0] - a[0]) * t), int(a[1] + (b[1] - a[1]) * t), int(a[2] + (b[2] - a[2]) * t), alpha)

def tex_grad(c_top, c_bot, c_hi, alpha: int = 255) -> bytes:
    px = mk_px(16, 16)
    for y in range(16):
        t = y / 15.0
        base = mix(c_top, c_bot, t, alpha)
        for x in range(16):
            diag = abs((x - y * 0.45) - 6.0)
            c = mix(base[:3], c_hi, 0.42, alpha) if diag < 1.35 else base
            if (x * 7 + y * 13) % 19 == 0:
                c = mix(c[:3], c_hi, 0.22, alpha)
            px[y][x] = c
    return write_png(16, 16, px)

def tex_ring(c_in, c_out, c_acc) -> bytes:
    px = mk_px(16, 16)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 4.6 <= r <= 7.7:
                u = abs(r - 6.2) / 1.5
                c = mix(c_in, c_out, u)[:3]
                if (x + y) % 4 == 0:
                    c = mix(c, c_acc, 0.5)[:3]
                px[y][x] = (c[0], c[1], c[2], int(244 * (1 - u * 0.3)))
    return write_png(16, 16, px)

def tex_sprite(rows: list[str], lut: dict[str, tuple[int, int, int, int]]) -> bytes:
    h, w = len(rows), len(rows[0])
    px = mk_px(w, h)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                px[y][x] = lut[ch]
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

# 32x16 Comic [SHOUT!!] Speech Bubble
SPRITE_SHOUT = ([
    "...OOOOOOOOOOOOOOOOOOOOOOOOOO...",
    "..OYYYYYYYYYYYYYYYYYYYYYYYYYYO..",
    ".OYYWWWWWWWWWWWWWWWWWWWWWWWWYYO.",
    "OYYWWBBBWWBWWBWBBBWWBWWBWBBBWWYO",
    "OYYWBWWWWWBWWBWBWWBWBWWBWWBWWWYO",
    "OYYWWBBBWWBBBBWBWWBWBWWBWWBWWWYO",
    "OYYWWWWBWWBWWBWBWWBWBWWBWWBWWWYO",
    "OYYWBBBWWWBWWBWBBBWWBBBBWWBWWWYO",
    ".OYYWWWWWWWWWWWWWWWWWWWWWWWWYYO.",
    "..OYYYYYYYYYYYYYYYYYYYYYYYYYYO..",
    "...OOOOOOYYOOOOOOOOOOOOOOOOOO...",
    "........OYYO....................",
    ".......OYYO.....................",
    "......OO........................",
    "................................",
    "................................",
], {'O': (22, 22, 34, 255), 'Y': (255, 224, 64, 255), 'W': (250, 252, 255, 255), 'B': (236, 46, 72, 255)})

# 16x16 Golden Paw Stamp for Bender
SPRITE_PAW = ([
    "................",
    "....YYY..YYY....",
    "...YYYY..YYYY...",
    "...YYYY..YYYY...",
    ".YY..YY..YY..YY.",
    "YYYY........YYYY",
    "YYYY..YYYY..YYYY",
    ".YY..YYYYYY..YY.",
    "....YYYYYYYY....",
    "...YYYYYYYYYY...",
    "...YYYYYYYYYY...",
    "....YYYYYYYY....",
    ".....YY..YY.....",
    "................",
    "................",
    "................",
], {'Y': (255, 214, 72, 255)})

# 16x16 Spectral Cod for Henry
SPRITE_COD = ([
    "................",
    "................",
    ".....BBBBBB.....",
    "...BBCCCCCCBB...",
    ".BBCCWWWWCCCCB..",
    "BCCCWWKWWCCCCCC.",
    "BCCCCWWWCCCCCCBB",
    ".BBCCCCCCCCCCBBB",
    "...BBCCCCCCBB.BB",
    ".....BBBBBB.....",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
], {'B': (56, 152, 232, 255), 'C': (128, 224, 255, 255), 'W': (235, 252, 255, 255), 'K': (20, 32, 64, 255)})

# 16x16 Stitched Button for Patch
SPRITE_BUTTON = ([
    "....OOOOOOOO....",
    "..OORRRRRRRROO..",
    ".ORRRRRRRRRRRRO.",
    ".ORRRWWWWWWWRRO.",
    "ORRRWWKWWWKWWWR.",
    "ORRRWKKWWWKKWWR.",
    "ORRRWWWWWWWWWWR.",
    "ORRRWWWWWWWWWWR.",
    "ORRRWKKWWWKKWWR.",
    "ORRRWWKWWWKWWWR.",
    ".ORRRWWWWWWWRRO.",
    ".ORRRRRRRRRRRRO.",
    "..OORRRRRRRROO..",
    "....OOOOOOOO....",
    "................",
    "................",
], {'O': (66, 32, 42, 255), 'R': (224, 86, 118, 255), 'W': (255, 236, 210, 255), 'K': (42, 28, 36, 255)})

# ================================================================ GENERATE ALL 8.2b VFX
def generate_into(rp_root: pathlib.Path) -> dict[str, int]:
    bm = rp_root / 'assets' / 'bm'
    tex_dir = bm / 'textures' / 'item' / 'ha2'
    mod_dir = bm / 'models' / 'item'
    itm_dir = bm / 'items'
    for d in (tex_dir, mod_dir, itm_dir):
        d.mkdir(parents=True, exist_ok=True)

    textures: dict[str, bytes] = {
        'tide':      tex_grad((110, 232, 255), (28, 118, 210), (235, 252, 255)),
        'pearl':     tex_grad((255, 240, 252), (186, 198, 244), (255, 255, 255)),
        'iron':      tex_grad((208, 216, 226), (92, 102, 118), (248, 252, 255)),
        'wood':      tex_grad((168, 114, 62), (96, 58, 28), (218, 168, 110)),
        'skillet':   tex_grad((76, 78, 88), (28, 30, 38), (156, 162, 178)),
        'flame':     tex_grad((255, 232, 92), (236, 72, 24), (255, 252, 212)),
        'gold':      tex_grad((255, 228, 92), (196, 132, 22), (255, 252, 208)),
        'claw':      tex_grad((255, 196, 232), (228, 82, 164), (255, 248, 255)),
        'stone':     tex_grad((158, 166, 178), (74, 82, 96), (112, 228, 255)),
        'volt_norm': tex_grad((255, 246, 102), (228, 162, 18), (255, 255, 235)),
        'volt_eth':  tex_grad((224, 202, 255), (108, 228, 255), (255, 244, 188)),
        'volt_wf':   tex_grad((96, 234, 255), (24, 114, 242), (226, 252, 255)),
        'steam':     tex_grad((242, 250, 255), (186, 210, 228), (255, 255, 255), 215),
        'solar':     tex_grad((255, 248, 172), (248, 168, 34), (255, 255, 244)),
        'dread':     tex_grad((186, 24, 62), (26, 6, 16), (255, 84, 118)),
        'bone':      tex_grad((244, 246, 236), (176, 184, 174), (168, 242, 255)),
        'heart':     tex_grad((255, 134, 196), (224, 52, 112), (255, 236, 248)),
        'atomic':    tex_grad((124, 255, 82), (26, 166, 48), (226, 255, 196)),
        'slime':     tex_grad((96, 204, 255), (34, 116, 236), (218, 246, 255), 228),
        'blossom':   tex_grad((255, 236, 246), (146, 232, 172), (255, 255, 255)),
        'pistachio': tex_grad((174, 224, 108), (112, 158, 52), (236, 224, 186)),
        'redstone':  tex_grad((255, 72, 72), (168, 14, 24), (255, 206, 186)),
        'void':      tex_grad((186, 72, 255), (42, 12, 68), (255, 88, 162)),
        'ring_bark': tex_ring((255, 236, 118), (236, 152, 32), (255, 255, 236)),
        'ring_sun':  tex_ring((255, 250, 188), (248, 174, 38), (255, 255, 255)),
        'ring_blos': tex_ring((255, 214, 238), (128, 224, 166), (255, 255, 255)),
        'ring_rs':   tex_ring((255, 96, 96), (192, 22, 32), (255, 236, 180)),
        'ring_void': tex_ring((216, 96, 255), (124, 22, 178), (255, 92, 162)),
        'ha2_shout':  tex_sprite(*SPRITE_SHOUT),
        'ha2_paw':    tex_sprite(*SPRITE_PAW),
        'ha2_cod':    tex_sprite(*SPRITE_COD),
        'ha2_button': tex_sprite(*SPRITE_BUTTON),
    }
    for name, raw in textures.items():
        (tex_dir / f'{name}.png').write_bytes(raw)

    def save_model(name: str, tex_map: dict[str, str], elements: list[dict]):
        m = {'textures': {k: f'bm:item/ha2/{v}' for k, v in tex_map.items()}, 'elements': elements}
        (mod_dir / f'{name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        (itm_dir / f'{name}.json').write_text(
            json.dumps({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, separators=(',', ':')),
            encoding='utf-8',
        )

    n_models = 0
    def reg(name, tex_map, elements):
        nonlocal n_models
        save_model(name, tex_map, elements)
        n_models += 1

    # 1. Ava Tide Crown + Pearl Orb
    reg('ha2_tide_crown', {'t': 'tide', 'g': 'gold'}, [
        el((2, 2, 2), (14, 4.5, 14), 't', light=14),
        el((3, 4.5, 3), (5.5, 11.5, 5.5), 'g', rot=((4.2, 4.5, 4.2), 0, 0, -14), light=14),
        el((10.5, 4.5, 3), (13, 11.5, 5.5), 'g', rot=((11.8, 4.5, 4.2), 0, 0, 14), light=14),
        el((6.5, 4.5, 6.5), (9.5, 14.5, 9.5), 't', light=15),
    ])
    reg('ha2_pearl_orb', {'p': 'pearl', 't': 'tide'}, [
        el((3.5, 3.5, 3.5), (12.5, 12.5, 12.5), 'p', light=15),
        el((1.5, 7.2, 1.5), (14.5, 8.8, 14.5), 't', rot=((8, 8, 8), 22, 0, -14), light=14),
    ])

    # 2. Neighbor Shovel & Bear Trap
    reg('ha2_shovel', {'i': 'iron', 'w': 'wood'}, [
        el((7.2, 1, 7.2), (8.8, 11.5, 8.8), 'w', light=6),
        el((5.5, 11.2, 7.2), (10.5, 12.4, 8.8), 'w', light=6),
        el((4.5, -2.5, 7.1), (11.5, 2.2, 8.9), 'i', rot=((8, 1, 8), 10, 0, 0), light=10),
    ])
    reg('ha2_beartrap', {'i': 'iron'}, [
        el((2, 1, 2), (14, 2.5, 14), 'i', light=8),
        el((2, 2.5, 2.5), (14, 6.5, 4.2), 'i', rot=((8, 2.5, 3.3), 26, 0, 0), light=10),
        el((2, 2.5, 11.8), (14, 6.5, 13.5), 'i', rot=((8, 2.5, 12.6), -26, 0, 0), light=10),
    ])

    # 3. Chef Flambé Skillet & Golden Carrot
    reg('ha2_skillet', {'s': 'skillet', 'f': 'flame'}, [
        el((2.5, 4, 2.5), (13.5, 6.2, 13.5), 's', light=8),
        el((7.0, 4.8, 13.2), (9.0, 6.2, 21.0), 's', light=8),
        el((4.0, 6.2, 4.0), (12.0, 12.5, 12.0), 'f', rot=((8, 6.2, 8), 0, 22, 0), light=15),
    ])
    reg('ha2_carrot_gold', {'g': 'gold', 'b': 'blossom'}, [
        el((6.2, 2, 6.2), (9.8, 11.5, 9.8), 'g', rot=((8, 7, 8), 0, 0, 12), light=15),
        el((6.8, 11.2, 6.8), (9.2, 14.5, 9.2), 'b', light=12),
    ])

    # 4. Nia Claw Arc & Henry Spectral Cod
    reg('ha2_claw_arc', {'c': 'claw'}, [
        el((1.5, 7.2, 2), (14.5, 8.8, 5.2), 'c', rot=((8, 8, 8), 0, 0, -18), light=15),
        el((2.0, 5.2, 6), (14.0, 6.8, 9.2), 'c', rot=((8, 8, 8), 0, 0, 0), light=15),
        el((1.5, 9.2, 10), (14.5, 10.8, 13.2), 'c', rot=((8, 8, 8), 0, 0, 18), light=15),
    ])
    reg('ha2_cod_giant', {'s': 'ha2_cod'}, [el((0, 0, 7.2), (16, 16, 8.8), 's', light=14)])

    # 5. Bender Bark Ring & Paw Stamp
    reg('ha2_bark_ring', {'r': 'ring_bark'}, [el((0, 7.4, 0), (16, 8.6, 16), 'r', light=15)])
    reg('ha2_paw_stamp', {'p': 'ha2_paw'}, [el((1, 7.3, 1), (15, 8.7, 15), 'p', light=15)])

    # 6. Hollow Statue Knight Stone Blade & Rune Pillar
    reg('ha2_stone_blade', {'s': 'stone'}, [
        el((7.0, 0, 7.0), (9.0, 4.5, 9.0), 's', light=10),
        el((3.5, 4.2, 6.8), (12.5, 5.8, 9.2), 's', light=12),
        el((5.6, 5.8, 7.2), (10.4, 18.0, 8.8), 's', light=14),
    ])
    reg('ha2_rune_pillar', {'s': 'stone'}, [
        el((4.2, 0, 4.2), (11.8, 14.5, 11.8), 's', light=14),
        el((5.6, 14.5, 5.6), (10.4, 17.5, 10.4), 's', light=15),
    ])

    # 7. Speech Bubble [SHOUT!!]
    reg('ha2_speech_shout', {'s': 'ha2_shout'}, [el((-4, 1, 7.0), (20, 15, 9.0), 's', light=15)])

    # 8. KillerWatt Tesla Pylons & Megavolt Bolts (Norm / Eth / WF)
    for suf, tex in (('norm', 'volt_norm'), ('eth', 'volt_eth'), ('wf', 'volt_wf')):
        reg(f'ha2_tesla_{suf}', {'v': tex, 'i': 'iron'}, [
            el((5.5, 0, 5.5), (10.5, 12.5, 10.5), 'i', light=8),
            el((4.2, 4.0, 4.2), (11.8, 5.4, 11.8), 'v', light=15),
            el((4.2, 8.2, 4.2), (11.8, 9.6, 11.8), 'v', light=15),
            el((5.0, 12.4, 5.0), (11.0, 16.0, 11.0), 'v', light=15),
        ])
        reg(f'ha2_bolt_{suf}', {'v': tex}, [
            el((6.4, 0, 6.4), (9.6, 7.5, 9.6), 'v', rot=((8, 0, 8), 0, 0, 16), light=15),
            el((6.6, 6.5, 6.6), (9.4, 15.5, 9.4), 'v', rot=((8, 7, 8), 0, 0, -18), light=15),
        ])

    # 9. Democratus Storm Senate Gavel (Norm / Eth / WF)
    for suf, tex in (('norm', 'volt_norm'), ('eth', 'volt_eth'), ('wf', 'volt_wf')):
        reg(f'ha2_gavel_{suf}', {'v': tex, 'w': 'wood', 'g': 'gold'}, [
            el((7.1, 0, 7.1), (8.9, 12.0, 8.9), 'w', light=8),
            el((2.0, 10.0, 5.0), (14.0, 15.5, 11.0), 'g', light=14),
            el((1.2, 10.5, 5.5), (2.4, 15.0, 10.5), 'v', light=15),
            el((13.6, 10.5, 5.5), (14.8, 15.0, 10.5), 'v', light=15),
        ])

    # 10. Aristocratus Gilded Rapier Arc
    reg('ha2_rapier_arc', {'g': 'gold', 'p': 'pearl'}, [
        el((7.2, 0.5, 2.0), (8.8, 2.1, 15.0), 'p', light=15),
        el((4.5, 0.2, 1.2), (11.5, 2.4, 3.2), 'g', light=14),
    ])

    # 11. Kettle Pressurized Steam Dome
    reg('ha2_steam_dome', {'s': 'steam'}, [
        el((1.5, 1.0, 1.5), (14.5, 11.0, 14.5), 's', light=14),
        el((3.5, 11.0, 3.5), (12.5, 14.5, 12.5), 's', light=15),
    ])

    # 12. Lightbringer Solar Halo & Dawn Spear
    reg('ha2_sun_halo', {'r': 'ring_sun'}, [el((0, 0, 7.4), (16, 16, 8.6), 'r', light=15)])
    reg('ha2_dawn_spear', {'s': 'solar'}, [
        el((7.2, 7.2, 0.5), (8.8, 8.8, 14.5), 's', light=15),
        el((5.8, 5.8, 11.5), (10.2, 10.2, 16.0), 's', rot=((8, 8, 13.5), 0, 0, 45), light=15),
    ])

    # 13. Bound Sovereign Dread Chains (Norm / Eth / WF) & Crown
    for suf, tex in (('norm', 'dread'), ('eth', 'volt_eth'), ('wf', 'volt_wf')):
        reg(f'ha2_chain_{suf}', {'c': tex}, [
            el((5.8, 0, 6.8), (10.2, 6.0, 9.2), 'c', light=14),
            el((6.8, 5.0, 5.8), (9.2, 11.0, 10.2), 'c', light=14),
            el((5.8, 10.0, 6.8), (10.2, 16.0, 9.2), 'c', light=15),
        ])
    reg('ha2_sov_crown', {'d': 'dread', 'g': 'gold'}, [
        el((2, 3, 2), (14, 6.5, 14), 'd', light=14),
        el((2.5, 6.5, 2.5), (5.0, 13.5, 5.0), 'g', light=15),
        el((11.0, 6.5, 2.5), (13.5, 13.5, 5.0), 'g', light=15),
        el((6.5, 6.5, 11.0), (9.5, 14.5, 13.5), 'g', light=15),
    ])

    # 14. Stalker Shadow Ambush Claw & 15. Bones Boomerang
    reg('ha2_stalk_claw', {'d': 'dread'}, [
        el((6.0, 0, 6.0), (10.0, 9.5, 10.0), 'd', rot=((8, 0, 8), 18, 0, 0), light=14),
        el((6.6, 8.5, 6.6), (9.4, 15.5, 9.4), 'd', rot=((8, 8.5, 8), 32, 0, 0), light=15),
    ])
    reg('ha2_bone_rang', {'b': 'bone'}, [
        el((2.0, 7.0, 6.5), (9.5, 9.0, 9.5), 'b', rot=((8, 8, 8), 0, 26, 0), light=14),
        el((6.5, 7.0, 6.5), (14.0, 9.0, 9.5), 'b', rot=((8, 8, 8), 0, -26, 0), light=14),
    ])

    # 16. Remaining Roster VFX Models!
    reg('ha2_wrench', {'i': 'iron'}, [
        el((7.0, 1.0, 7.0), (9.0, 12.0, 9.0), 'i', light=10),
        el((4.2, 11.2, 6.8), (6.5, 15.5, 9.2), 'i', light=12),
        el((9.5, 11.2, 6.8), (11.8, 15.5, 9.2), 'i', light=12),
    ])
    reg('ha2_heart_ribbon', {'h': 'heart', 'g': 'gold'}, [
        el((3.5, 5.0, 6.6), (12.5, 12.5, 9.4), 'h', rot=((8, 8, 8), 0, 0, 45), light=15),
        el((1.5, 7.2, 7.2), (14.5, 8.8, 8.8), 'g', light=14),
    ])
    reg('ha2_rat_crown', {'g': 'gold', 'r': 'redstone'}, [
        el((2.5, 3, 2.5), (13.5, 6.5, 13.5), 'g', light=14),
        el((6.5, 6.5, 6.5), (9.5, 12.0, 9.5), 'r', light=15),
    ])
    reg('ha2_boulder', {'s': 'stone'}, [
        el((3.0, 3.0, 3.0), (13.0, 13.0, 13.0), 's', rot=((8, 8, 8), 18, 22, 12), light=8),
    ])
    reg('ha2_atomic_beam', {'a': 'atomic'}, [
        el((5.2, 5.2, 0.0), (10.8, 10.8, 16.0), 'a', light=15),
        el((6.2, 6.2, 0.0), (9.8, 9.8, 16.0), 'a', rot=((8, 8, 8), 0, 0, 45), light=15),
    ])
    reg('ha2_blossom_ring', {'r': 'ring_blos'}, [el((0, 7.4, 0), (16, 8.6, 16), 'r', light=14)])
    reg('ha2_vorn_lance', {'a': 'atomic', 'v': 'volt_wf'}, [
        el((6.8, 6.8, 0.0), (9.2, 9.2, 15.5), 'a', light=15),
        el((5.6, 5.6, 11.0), (10.4, 10.4, 16.0), 'v', rot=((8, 8, 13.5), 0, 0, 45), light=15),
    ])
    reg('ha2_slime_blob', {'s': 'slime'}, [
        el((2.5, 2.0, 2.5), (13.5, 12.5, 13.5), 's', light=13),
        el((5.0, 5.0, 5.0), (11.0, 10.0, 11.0), 's', light=15),
    ])
    reg('ha2_button_star', {'b': 'ha2_button'}, [el((1, 1, 7.2), (15, 15, 8.8), 'b', light=14)])
    reg('ha2_anchor_hook', {'i': 'iron'}, [
        el((7.0, 2.0, 7.0), (9.0, 14.5, 9.0), 'i', light=10),
        el((2.5, 2.5, 6.8), (13.5, 5.0, 9.2), 'i', rot=((8, 3.8, 8), 0, 0, 12), light=12),
    ])
    reg('ha2_pistachio_nut', {'p': 'pistachio', 'w': 'wood'}, [
        el((4.5, 3.5, 4.5), (11.5, 12.5, 11.5), 'w', light=10),
        el((5.5, 4.5, 4.0), (10.5, 11.5, 12.0), 'p', light=14),
    ])
    reg('ha2_redstone_pulse', {'r': 'ring_rs'}, [el((0, 7.4, 0), (16, 8.6, 16), 'r', light=15)])
    reg('ha2_void_sigil', {'r': 'ring_void'}, [el((0, 7.4, 0), (16, 8.6, 16), 'r', light=15)])
    reg('ha2_axe_flame', {'f': 'flame', 'i': 'iron'}, [
        el((7.2, 0.5, 7.2), (8.8, 15.0, 8.8), 'i', light=10),
        el((2.5, 9.5, 7.0), (13.5, 15.5, 9.0), 'f', light=15),
    ])
    reg('ha2_web_flare', {'f': 'flame', 'p': 'pearl'}, [
        el((1.5, 7.2, 1.5), (14.5, 8.8, 14.5), 'p', rot=((8, 8, 8), 0, 45, 0), light=14),
        el((4.5, 4.5, 4.5), (11.5, 11.5, 11.5), 'f', light=15),
    ])
    reg('ha2_iron_spike', {'i': 'iron'}, [
        el((5.8, 0, 5.8), (10.2, 9.0, 10.2), 'i', light=12),
        el((6.8, 8.5, 6.8), (9.2, 16.0, 9.2), 'i', light=14),
    ])

    return {'textures': len(textures), 'models': n_models}


if __name__ == '__main__':
    import sys
    out = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path('ha_vfx2_stage')
    print('Generated 8.2b HeroArts VFX2:', generate_into(out))
