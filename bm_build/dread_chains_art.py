"""8.2h: Shadowy Chained Hands — 3D blocky Minecraft models & 16x16 pixel textures for Dread Night anti-cheese.

Pure Python stdlib (no Pillow). Every element face has explicit UV arrays and fits the blocky Minecraft aesthetic.
Models generated under assets/bm/:
  - dread_chain_hand_l  (clawed shadowy left hand + iron shackle cuff + crimson sigil)
  - dread_chain_hand_r  (clawed shadowy right hand, mirrored for symmetric player grip)
  - dread_chain_coil    (3D blocky shadow-iron binding chain ring that wraps around a caught player)
  - dread_chain_link    (chunky interlocked vertical shadow-iron chain segment)
  - dread_chain_portal  (swirling abyssal ground fissure where the chains erupt)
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
    return (
        int(a[0] + (b[0] - a[0]) * t),
        int(a[1] + (b[1] - a[1]) * t),
        int(a[2] + (b[2] - a[2]) * t),
        alpha,
    )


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


def mirror_x(elements: list[dict]) -> list[dict]:
    """Mirror a list of Minecraft model elements across X = 8.0."""
    out = []
    for src in elements:
        e = json.loads(json.dumps(src))
        fx, fy, fz = e['from']
        tx, ty, tz = e['to']
        e['from'] = [round(16.0 - tx, 3), fy, fz]
        e['to'] = [round(16.0 - fx, 3), ty, tz]
        if 'rotation' in e:
            ox, oy, oz = e['rotation']['origin']
            e['rotation']['origin'] = [round(16.0 - ox, 3), oy, oz]
            e['rotation']['y'] = round(-e['rotation']['y'], 2)
            e['rotation']['z'] = round(-e['rotation']['z'], 2)
        out.append(e)
    return out


# ================================================================ 16x16 TEXTURES
def tex_shadow_flesh() -> bytes:
    """Deep void-black smoky shadow texture with subtle charcoal & plum pixel grain."""
    px = mk_px(16, 16)
    c_void = (10, 8, 14)
    c_mid = (22, 16, 28)
    c_edge = (38, 26, 46)
    for y in range(16):
        for x in range(16):
            h = (x * 37 + y * 59 + x * y * 7) % 29
            if x in (0, 15) or y in (0, 15):
                c = c_void
            elif h < 4:
                c = c_edge
            elif h < 13:
                c = c_mid
            else:
                c = c_void
            px[y][x] = (c[0], c[1], c[2], 255)
    return write_png(16, 16, px)


def tex_shadow_iron() -> bytes:
    """Forged abyssal dark-iron chain texture with metallic pixel bevels and faint crimson soot."""
    px = mk_px(16, 16)
    c_dark = (22, 22, 28)
    c_base = (44, 46, 56)
    c_hi = (78, 82, 98)
    c_rivet = (108, 112, 128)
    c_soot = (68, 20, 34)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                c = c_dark
            elif (x == 1 or y == 1) and (x + y) % 3 != 0:
                c = c_hi
            elif x in (3, 12) and y in (3, 12):
                c = c_rivet
            elif (x * 13 + y * 23) % 17 == 0:
                c = c_soot
            elif (x * 7 + y * 11) % 5 == 0:
                c = c_dark
            else:
                c = c_base
            px[y][x] = (c[0], c[1], c[2], 255)
    return write_png(16, 16, px)


def tex_claw_tip() -> bytes:
    """Pitch-black claw base grading into glowing dread-crimson tips."""
    px = mk_px(16, 16)
    c_base = (16, 10, 18)
    c_mid = (96, 16, 36)
    c_tip = (210, 36, 68)
    c_hot = (255, 112, 134)
    for y in range(16):
        t = y / 15.0
        for x in range(16):
            if t < 0.45:
                c = mix(c_base, c_mid, t / 0.45)[:3]
            elif t < 0.85:
                c = mix(c_mid, c_tip, (t - 0.45) / 0.40)[:3]
            else:
                c = mix(c_tip, c_hot, (t - 0.85) / 0.15)[:3]
            if (x == 0 or x == 15) and t < 0.75:
                c = mix(c, c_base, 0.5)[:3]
            px[y][x] = (c[0], c[1], c[2], 255)
    return write_png(16, 16, px)


def tex_dread_sigil() -> bytes:
    """Glowing crimson-violet runic ember core for wrist shackles & portal center."""
    px = mk_px(16, 16)
    c_out = (58, 10, 30)
    c_mid = (168, 22, 58)
    c_in = (248, 76, 112)
    c_core = (255, 188, 206)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 2.5:
                c = c_core
            elif r < 5.0:
                c = c_in
            elif r < 7.2:
                c = c_mid
            else:
                c = c_out
            if (x + y) % 5 == 0 and r > 3.5:
                c = mix(c, c_out, 0.4)[:3]
            px[y][x] = (c[0], c[1], c[2], 255)
    return write_png(16, 16, px)


def tex_portal_ring() -> bytes:
    """Abyssal swirling fissure ring with dark obsidian rim & glowing crimson fractures."""
    px = mk_px(16, 16)
    c_void = (10, 6, 14)
    c_rim = (30, 18, 38)
    c_glow = (176, 22, 56)
    c_hot = (236, 72, 108)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if r > 7.8:
                continue
            swirl = math.sin(ang * 3.0 + r * 0.9)
            if r < 2.8:
                c = c_void
                a = 248
            elif r < 5.2:
                c = mix(c_void, c_glow, 0.55 + 0.45 * swirl)[:3]
                a = 242
            elif r < 6.8:
                c = c_hot if swirl > 0.45 else c_rim
                a = 235
            else:
                c = c_void
                a = 190
            px[y][x] = (c[0], c[1], c[2], a)
    return write_png(16, 16, px)


# ================================================================ 3D BLOCKY MODELS
def model_chain_hand_left() -> dict:
    """Menacing blocky clawed shadow hand with forged iron shackle cuff & trailing chain stub.

    Oriented so palm faces +Z (inward toward player when positioned in front/side) and fingers curve inward.
    """
    els = [
        # Wrist shadow forearm core
        el([5.2, 0.5, 6.2], [10.8, 5.2, 10.2], 'shadow'),
        # Forged dark-iron shackle cuff around the wrist
        el([4.4, 1.2, 5.4], [11.6, 4.4, 11.0], 'iron'),
        # Glowing crimson rune stud on the shackle back
        el([6.8, 2.0, 4.9], [9.2, 3.6, 5.5], 'sigil', light=13),
        # Trailing chain link dangling below the wrist cuff
        el([6.6, -3.5, 7.2], [9.4, 1.2, 8.8], 'iron'),
        el([7.3, -2.5, 7.2], [8.7, 0.2, 8.8], 'shadow'),
        # Broad shadowy palm
        el([3.8, 5.0, 5.8], [12.2, 11.2, 10.4], 'shadow'),
        # Back-of-hand dorsal ridge + dark-iron knuckle band
        el([4.2, 9.6, 5.2], [11.8, 11.6, 6.4], 'iron'),
        # Glowing dread eye/seal on the back of the palm
        el([6.4, 6.8, 5.3], [9.6, 9.2, 5.9], 'sigil', light=14),
        # Four long blocky clawed fingers curving forward (+Z) to grip the player
        # Index finger
        el([3.8, 11.0, 6.4], [5.6, 15.2, 8.8], 'shadow', rot=([4.7, 11.0, 7.6], 24, 0, -4)),
        el([4.0, 14.4, 7.8], [5.4, 18.0, 9.8], 'claw', rot=([4.7, 14.4, 8.8], 52, 0, -4), light=10),
        # Middle finger (longest)
        el([6.0, 11.2, 6.2], [7.8, 16.0, 8.6], 'shadow', rot=([6.9, 11.2, 7.4], 20, 0, 0)),
        el([6.2, 15.2, 7.6], [7.6, 19.2, 9.6], 'claw', rot=([6.9, 15.2, 8.6], 48, 0, 0), light=10),
        # Ring finger
        el([8.2, 11.2, 6.3], [10.0, 15.6, 8.7], 'shadow', rot=([9.1, 11.2, 7.5], 22, 0, 3)),
        el([8.4, 14.8, 7.7], [9.8, 18.5, 9.7], 'claw', rot=([9.1, 14.8, 8.7], 50, 0, 3), light=10),
        # Pinky finger
        el([10.4, 10.6, 6.6], [12.0, 14.4, 8.8], 'shadow', rot=([11.2, 10.6, 7.7], 26, 0, 8)),
        el([10.6, 13.8, 7.9], [11.8, 17.0, 9.7], 'claw', rot=([11.2, 13.8, 8.8], 54, 0, 8), light=10),
        # Opposing curved thumb on the left side
        el([1.6, 6.2, 6.8], [4.2, 9.8, 9.4], 'shadow', rot=([3.8, 6.8, 8.0], 22, -24, -26)),
        el([0.6, 9.0, 8.0], [2.6, 12.2, 10.2], 'claw', rot=([2.2, 9.4, 9.0], 42, -32, -18), light=10),
        # Wispy shadow tendrils trailing off the knuckles
        el([2.6, 2.0, 6.6], [4.2, 6.8, 8.4], 'shadow', rot=([3.8, 5.0, 7.5], 0, 0, 14)),
        el([11.8, 2.4, 6.8], [13.2, 7.0, 8.6], 'shadow', rot=([12.2, 5.0, 7.5], 0, 0, -14)),
    ]
    return {
        'textures': {
            'shadow': 'bm:item/dread_chain_shadow',
            'iron': 'bm:item/dread_chain_iron',
            'claw': 'bm:item/dread_chain_claw',
            'sigil': 'bm:item/dread_chain_sigil',
            'particle': 'bm:item/dread_chain_shadow',
        },
        'elements': els,
    }


def model_chain_hand_right() -> dict:
    left = model_chain_hand_left()
    return {
        'textures': left['textures'],
        'elements': mirror_x(left['elements']),
    }


def model_chain_coil() -> dict:
    """Blocky 3D octagonal shadow-iron chain ring that wraps tightly around a bound player."""
    els = []
    # 8 chunky chain segments arranged around center (8, 8, 8) at radius ~6.2
    segs = 8
    rad = 6.2
    for i in range(segs):
        ang_deg = i * (360.0 / segs)
        # Put a rectangular bar centered at (8, 8, 8 - rad) rotated around Y
        # Alternately tilted slightly for interlocked chain look
        tilt = 16.0 if (i % 2 == 0) else -16.0
        els.append(el(
            [5.2, 6.8, 0.8],
            [10.8, 9.2, 2.6],
            'iron',
            rot=([8.0, 8.0, 8.0], 0, ang_deg, 0),
        ))
        # Inner shadow core bar for depth
        els.append(el(
            [6.0, 7.2 + (0.4 if i % 2 == 0 else -0.4), 1.2],
            [10.0, 8.8 + (0.4 if i % 2 == 0 else -0.4), 2.4],
            'shadow',
            rot=([8.0, 8.0, 8.0], 0, ang_deg + 22.5, 0),
        ))
        # Glowing crimson rune stud on the 4 cardinal links
        if i % 2 == 0:
            els.append(el(
                [7.1, 7.2, 0.3],
                [8.9, 8.8, 1.0],
                'sigil',
                rot=([8.0, 8.0, 8.0], 0, ang_deg, 0),
                light=13,
            ))
    return {
        'textures': {
            'iron': 'bm:item/dread_chain_iron',
            'shadow': 'bm:item/dread_chain_shadow',
            'sigil': 'bm:item/dread_chain_sigil',
            'particle': 'bm:item/dread_chain_iron',
        },
        'elements': els,
    }


def model_chain_link() -> dict:
    """Tall chunky vertical pair of interlocked shadow-iron chain links (Minecraft chain aesthetic)."""
    els = [
        # Lower link (X-aligned plane, Y = 0..10)
        el([4.5, 0.0, 7.0], [6.5, 10.0, 9.0], 'iron'),
        el([9.5, 0.0, 7.0], [11.5, 10.0, 9.0], 'iron'),
        el([4.5, 0.0, 7.0], [11.5, 2.0, 9.0], 'iron'),
        el([4.5, 8.0, 7.0], [11.5, 10.0, 9.0], 'iron'),
        # Upper link (Z-aligned plane, Y = 6..16, interlocking with lower)
        el([7.0, 6.0, 4.5], [9.0, 16.0, 6.5], 'iron'),
        el([7.0, 6.0, 9.5], [9.0, 16.0, 11.5], 'iron'),
        el([7.0, 6.0, 4.5], [9.0, 8.0, 11.5], 'iron'),
        el([7.0, 14.0, 4.5], [9.0, 16.0, 11.5], 'iron'),
        # Subtle glowing crimson fracture stud at the interlock joint
        el([6.8, 7.2, 6.8], [9.2, 8.8, 9.2], 'sigil', light=11),
    ]
    return {
        'textures': {
            'iron': 'bm:item/dread_chain_iron',
            'sigil': 'bm:item/dread_chain_sigil',
            'particle': 'bm:item/dread_chain_iron',
        },
        'elements': els,
    }


def model_chain_portal() -> dict:
    """Swirling dark ground rift anchor with jagged obsidian teeth & crimson core."""
    els = [
        # Flat swirling abyssal disk
        el([-4.0, 0.1, -4.0], [20.0, 0.9, 20.0], 'portal', light=10),
        # Central glowing crimson fissure eye
        el([5.0, 0.8, 5.0], [11.0, 1.5, 11.0], 'sigil', light=14),
    ]
    # 6 jagged dark-iron/shadow fangs rising slightly around the rim
    for i in range(6):
        ang = i * 60.0
        els.append(el(
            [6.4, 0.5, -3.5],
            [9.6, 4.2, -1.2],
            'shadow',
            rot=([8.0, 0.5, 8.0], 0, ang, 0),
        ))
        els.append(el(
            [7.0, 0.6, -2.8],
            [9.0, 2.4, -1.5],
            'iron',
            rot=([8.0, 0.6, 8.0], 0, ang + 30.0, 0),
        ))
    return {
        'textures': {
            'portal': 'bm:item/dread_chain_portal',
            'shadow': 'bm:item/dread_chain_shadow',
            'iron': 'bm:item/dread_chain_iron',
            'sigil': 'bm:item/dread_chain_sigil',
            'particle': 'bm:item/dread_chain_shadow',
        },
        'elements': els,
    }


# ================================================================ BUILD ENTRYPOINT
def build_files() -> dict[str, bytes]:
    """Return relative resource-pack asset paths -> raw file bytes."""
    files: dict[str, bytes] = {}

    textures = {
        'dread_chain_shadow': tex_shadow_flesh(),
        'dread_chain_iron': tex_shadow_iron(),
        'dread_chain_claw': tex_claw_tip(),
        'dread_chain_sigil': tex_dread_sigil(),
        'dread_chain_portal': tex_portal_ring(),
    }
    for name, png in textures.items():
        files[f'assets/bm/textures/item/{name}.png'] = png

    models = {
        'dread_chain_hand_l': model_chain_hand_left(),
        'dread_chain_hand_r': model_chain_hand_right(),
        'dread_chain_coil': model_chain_coil(),
        'dread_chain_link': model_chain_link(),
        'dread_chain_portal': model_chain_portal(),
    }
    for name, model in models.items():
        # Sanity assert: every element face MUST have an explicit UV array
        for elem in model['elements']:
            for face, fdata in elem['faces'].items():
                assert 'uv' in fdata and len(fdata['uv']) == 4, f'Missing UV on {name}.{face}'
        files[f'assets/bm/models/item/{name}.json'] = json.dumps(model, separators=(',', ':')).encode('utf-8')
        files[f'assets/bm/items/{name}.json'] = json.dumps(
            {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}},
            separators=(',', ':'),
        ).encode('utf-8')

    return files


def write_to_dir(rp_root: pathlib.Path) -> int:
    files = build_files()
    for rel, data in files.items():
        out = rp_root / rel
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(data)
    return len(files)


if __name__ == '__main__':
    fs = build_files()
    print(f'dread_chains_art: validated {len(fs)} files ({sum(len(v) for v in fs.values())} bytes)')
    for k in sorted(fs):
        print(' ', k)
