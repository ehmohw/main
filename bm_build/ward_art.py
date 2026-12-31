"""8.0j: VORN SIGNAL JAMMER — Zorp's hard-mode Donadian frequency jammer (bm:vorn_jammer).
A sleek 3D Donadian-tech tabletop/floor resonator with dark titanium base, silver-teal trim,
twin angled emitter prongs, a floating cyan-emerald energy core, and an octagonal gyro-ring.
All coordinates strictly within [0, 16] and UVs within [0, 16] for Minecraft 26.4."""
import json
import os
import random
import struct
import zlib


def _hex(c):
    c = c.lstrip('#')
    return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), 255)


def _save_png(path, w, h, pixels):
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            raw.extend(pixels[y][x])
    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b''))


def _tex_noise(path, colors, seed, stripe=None):
    r = random.Random(seed)
    cols = [_hex(c) for c in colors]
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            if stripe and stripe(x, y):
                row.append(_hex(stripe(x, y)))
            else:
                row.append(r.choice(cols))
        px.append(row)
    _save_png(path, 16, 16, px)


def _box(a, b, tex, rot=None):
    f6 = ('up', 'down', 'north', 'south', 'east', 'west')
    el = {
        'from': [round(v, 3) for v in a],
        'to': [round(v, 3) for v in b],
        'faces': {f: {'texture': '#' + tex, 'uv': [0, 0, 16, 16]} for f in f6},
    }
    if rot:
        el['rotation'] = {
            'axis': rot[0],
            'angle': rot[1],
            'origin': [round(v, 3) for v in rot[2]],
        }
    return el


def apply(rp):
    tex_dir = os.path.join(rp, 'assets', 'bm', 'textures', 'item')
    mod_dir = os.path.join(rp, 'assets', 'bm', 'models', 'item')
    itm_dir = os.path.join(rp, 'assets', 'bm', 'items')
    os.makedirs(tex_dir, exist_ok=True)
    os.makedirs(mod_dir, exist_ok=True)
    os.makedirs(itm_dir, exist_ok=True)

    # 1. Procedural crisp 16x16 Donadian tech textures (under textures/item/ for 26.4 item atlas)
    _tex_noise(
        os.path.join(tex_dir, 'vj_hull.png'),
        ('#182a32', '#1e353f', '#243f4a', '#14232a'),
        seed=801,
        stripe=lambda x, y: '#2f5260' if y in (0, 15) or x in (0, 15) else None,
    )

    _tex_noise(
        os.path.join(tex_dir, 'vj_trim.png'),
        ('#7fb2be', '#93c6d2', '#a8dae5', '#6b9ca8'),
        seed=802,
        stripe=lambda x, y: '#d4f0f7' if (x + y) % 7 == 0 else None,
    )

    _tex_noise(
        os.path.join(tex_dir, 'vj_core.png'),
        ('#2ce8b5', '#42f7c6', '#6bffda', '#1fd1a2'),
        seed=803,
        stripe=lambda x, y: '#baffec' if 5 <= x <= 10 and 5 <= y <= 10 else None,
    )

    _tex_noise(
        os.path.join(tex_dir, 'vj_glow.png'),
        ('#a8ffe8', '#d4fff4', '#7affdc', '#ffffff'),
        seed=804,
    )

    _tex_noise(
        os.path.join(tex_dir, 'vj_gold.png'),
        ('#c99d3b', '#deb44e', '#f0ca68', '#a8812d'),
        seed=805,
    )

    # 2. 3D Model Elements (all coords strictly in [0, 16])
    els = [
        # Heavy octagonal dark-titanium pedestal base
        _box((3.0, 0.0, 3.0), (13.0, 1.8, 13.0), 'hull'),
        _box((3.0, 0.0, 3.0), (13.0, 1.8, 13.0), 'hull', ('y', 45, (8, 0.9, 8))),
        # Corner stabilizer feet (silver-teal trim)
        _box((2.2, 0.0, 7.0), (13.8, 1.2, 9.0), 'trim'),
        _box((7.0, 0.0, 2.2), (9.0, 1.2, 13.8), 'trim'),
        # Stepped collar + glowing power vent band
        _box((4.4, 1.8, 4.4), (11.6, 3.2, 11.6), 'hull'),
        _box((4.9, 3.2, 4.9), (11.1, 4.0, 11.1), 'core'),
        _box((5.2, 4.0, 5.2), (10.8, 5.0, 10.8), 'trim'),
        # Central Donadian frequency spire & glowing crystal core
        _box((7.1, 5.0, 7.1), (8.9, 13.8, 8.9), 'core'),
        _box((6.3, 7.4, 6.3), (9.7, 11.4, 9.7), 'glow', ('y', 45, (8, 9.4, 8))),
        # Top cap & pinnacle beacon crystal
        _box((6.8, 13.8, 6.8), (9.2, 14.7, 9.2), 'gold'),
        _box((7.4, 14.7, 7.4), (8.6, 15.8, 8.6), 'glow'),
        # Twin angled Donadian transceiver prongs (left & right)
        _box((3.6, 4.2, 7.2), (5.0, 13.0, 8.8), 'hull', ('z', 22.5, (4.3, 4.2, 8))),
        _box((11.0, 4.2, 7.2), (12.4, 13.0, 8.8), 'hull', ('z', -22.5, (11.7, 4.2, 8))),
        # Prong brass collars & glowing cyan tips
        _box((3.3, 11.8, 7.0), (5.3, 13.2, 9.0), 'gold', ('z', 22.5, (4.3, 4.2, 8))),
        _box((10.7, 11.8, 7.0), (12.7, 13.2, 9.0), 'gold', ('z', -22.5, (11.7, 4.2, 8))),
        _box((3.7, 13.2, 7.4), (4.9, 14.4, 8.6), 'glow', ('z', 22.5, (4.3, 4.2, 8))),
        _box((11.1, 13.2, 7.4), (12.3, 14.4, 8.6), 'glow', ('z', -22.5, (11.7, 4.2, 8))),
        # Front & back shorter harmonic fins
        _box((7.3, 4.4, 4.0), (8.7, 9.6, 5.2), 'trim', ('x', -22.5, (8, 4.4, 4.6))),
        _box((7.3, 4.4, 10.8), (8.7, 9.6, 12.0), 'trim', ('x', 22.5, (8, 4.4, 11.4))),
        # Stabilizing gyro-ring around the mid-core
        _box((4.4, 8.9, 4.4), (11.6, 9.9, 5.2), 'trim'),
        _box((4.4, 8.9, 10.8), (11.6, 9.9, 11.6), 'trim'),
        _box((4.4, 8.9, 5.2), (5.2, 9.9, 10.8), 'trim'),
        _box((10.8, 8.9, 5.2), (11.6, 9.9, 10.8), 'trim'),
        # Subtle glowing inner ring accents
        _box((5.2, 9.1, 5.2), (10.8, 9.7, 5.6), 'core'),
        _box((5.2, 9.1, 10.4), (10.8, 9.7, 10.8), 'core'),
    ]

    model = {
        'textures': {
            'hull': 'bm:item/vj_hull',
            'trim': 'bm:item/vj_trim',
            'core': 'bm:item/vj_core',
            'glow': 'bm:item/vj_glow',
            'gold': 'bm:item/vj_gold',
            'particle': 'bm:item/vj_core',
        },
        'elements': els,
        'display': {
            'gui': {'rotation': [28, 45, 0], 'translation': [0, 0.25, 0], 'scale': [0.72, 0.72, 0.72]},
            'ground': {'translation': [0, 2.5, 0], 'scale': [0.45, 0.45, 0.45]},
            'fixed': {'translation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]},
            'thirdperson_righthand': {'rotation': [15, 45, 0], 'translation': [0, 2.2, 1.2], 'scale': [0.5, 0.5, 0.5]},
            'thirdperson_lefthand': {'rotation': [15, 45, 0], 'translation': [0, 2.2, 1.2], 'scale': [0.5, 0.5, 0.5]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
            'firstperson_lefthand': {'rotation': [0, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
        },
    }

    with open(os.path.join(mod_dir, 'vorn_jammer.json'), 'w') as f:
        json.dump(model, f, separators=(',', ':'))
    with open(os.path.join(itm_dir, 'vorn_jammer.json'), 'w') as f:
        json.dump({'model': {'type': 'minecraft:model', 'model': 'bm:item/vorn_jammer'}}, f, separators=(',', ':'))
    print('ward_art: vorn_jammer (5 textures, 25 elements)')


if __name__ == '__main__':
    import sys
    out = sys.argv[1] if len(sys.argv) > 1 else './test_rp'
    apply(out)
