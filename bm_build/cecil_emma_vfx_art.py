"""Pure-stdlib 3D VFX art generator for 8.1l:
  - Cecil's choreographed staff attacks (Normal magenta-pink, Ethereal prismatic lavender-cyan-gold, Wraithfire soul-blue):
      ce_bolt_{norm,eth,wf}  — glowing crystalline rapid-fire energy bolts
      ce_orb_{norm,eth,wf}   — faceted swelling charge orb at staff tip
      ce_beam_{norm,eth,wf}  — widening high-energy blast beam segments (white-hot core + outer shell)
  - Wraithfire Emma's choreographed attacks:
      ew_spike               — jagged blocky ethereal/wraithfire crystal ground spike
      ew_ring                — glowing ethereal ground shockwave ring

All models use explicit [0, 0, 16, 16] UVs and crisp 16x16 blocky Minecraft pixel textures.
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


def put(px: bytearray, w: int, x: int, y: int, rgba: tuple[int, int, int, int]) -> None:
    if 0 <= x < w and 0 <= y < w:
        i = (y * w + x) * 4
        px[i:i + 4] = bytes(rgba)


def lerp_c(a: tuple[int, int, int], b: tuple[int, int, int], t: float, alpha: int = 255) -> tuple[int, int, int, int]:
    t = max(0.0, min(1.0, t))
    return (int(a[0] + (b[0] - a[0]) * t), int(a[1] + (b[1] - a[1]) * t), int(a[2] + (b[2] - a[2]) * t), alpha)


def box(fr: tuple[float, float, float], to: tuple[float, float, float], tex: str,
        rot: dict | None = None, shade: bool = False) -> dict:
    faces = {f: {'uv': [0, 0, 16, 16], 'texture': f'#{tex}'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
    el = {'from': [round(v, 3) for v in fr], 'to': [round(v, 3) for v in to], 'shade': shade, 'faces': faces}
    if rot is not None:
        el['rotation'] = rot
    return el


def tex_energy(core: tuple[int, int, int], mid: tuple[int, int, int], edge: tuple[int, int, int],
               alpha_edge: int = 235, sparkle: tuple[int, int, int] | None = None) -> bytes:
    """16x16 blocky faceted crystal/energy texture (bright center, crisp pixel bevels)."""
    px = mk_px(16, 16)
    for y in range(16):
        for x in range(16):
            dx = abs(x - 7.5) / 7.5
            dy = abs(y - 7.5) / 7.5
            d = max(dx, dy)
            n = ((x * 19 + y * 37) % 11) / 11.0
            if d < 0.36:
                c = lerp_c(core, mid, d / 0.36 * 0.35, 255)
            elif d < 0.72:
                c = lerp_c(mid, edge, (d - 0.36) / 0.36 * 0.75 + n * 0.12, 248)
            else:
                c = lerp_c(edge, (edge[0] // 2, edge[1] // 2, edge[2] // 2), (d - 0.72) / 0.28 * 0.55, alpha_edge)
            if sparkle and ((x + y * 3) % 13 == 0) and d > 0.25 and d < 0.8:
                c = (sparkle[0], sparkle[1], sparkle[2], 255)
            put(px, 16, x, y, c)
    return write_png(16, 16, px)


def tex_beam_shell(core: tuple[int, int, int], mid: tuple[int, int, int], edge: tuple[int, int, int],
                   accent: tuple[int, int, int]) -> bytes:
    """16x16 longitudinal streaking energy beam texture (bright streaks along Y/Z)."""
    px = mk_px(16, 16)
    for y in range(16):
        for x in range(16):
            dx = abs(x - 7.5) / 7.5
            streak = 0.5 + 0.5 * math.sin((y * 0.9 + x * 1.4))
            if dx < 0.32:
                c = lerp_c(core, mid, streak * 0.28, 255)
            elif dx < 0.72:
                c = lerp_c(mid, accent if (x + y) % 5 == 0 else edge, (dx - 0.32) / 0.40 * 0.7, 232)
            else:
                c = lerp_c(edge, accent, streak * 0.35, 195)
            put(px, 16, x, y, c)
    return write_png(16, 16, px)


def tex_spike_crystal() -> bytes:
    """16x16 Wraithfire Emma ethereal crystal spike texture (bright white-cyan tip -> soul-blue -> ethereal violet base)."""
    px = mk_px(16, 16)
    for y in range(16):
        t = y / 15.0  # 0=top tip, 1=base
        for x in range(16):
            dx = abs(x - 7.5) / 7.5
            if t < 0.22:
                c = lerp_c((250, 254, 255), (150, 240, 255), t / 0.22, 255)
            elif t < 0.65:
                base = (78, 224, 255) if dx < 0.55 else (206, 136, 255)
                c = lerp_c((150, 240, 255), base, (t - 0.22) / 0.43, 250)
            else:
                base = (44, 152, 245) if dx < 0.50 else (168, 86, 228)
                c = lerp_c(base, (34, 48, 118), (t - 0.65) / 0.35 * 0.75, 245)
            if (x == 6 or x == 9) and y % 3 == 1 and t > 0.15:
                c = (232, 248, 255, 255)
            put(px, 16, x, y, c)
    return write_png(16, 16, px)


def tex_ring_glow() -> bytes:
    """16x16 glowing circular shockwave ring texture (transparent center & corners)."""
    px = mk_px(16, 16)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 5.2 <= r <= 7.6:
                u = abs(r - 6.4) / 1.2
                if u < 0.35:
                    c = (238, 252, 255, 245)
                elif (x + y) % 3 == 0:
                    c = (242, 138, 232, int(225 * (1 - u * 0.4)))
                else:
                    c = (86, 224, 255, int(235 * (1 - u * 0.45)))
                put(px, 16, x, y, c)
    return write_png(16, 16, px)


CECIL_PALETTES = {
    # Normal Cecil: Comic magenta-pink crystal blast with white-hot core!
    'norm': {
        'core': (255, 248, 254),
        'mid':  (255, 138, 224),
        'edge': (224, 44, 168),
        'acc':  (255, 198, 244),
    },
    # Ethereal Cecil: Prismatic pearlescent lavender-cyan-gold starlight!
    'eth': {
        'core': (255, 255, 252),
        'mid':  (228, 206, 255),
        'edge': (122, 228, 255),
        'acc':  (255, 230, 146),
    },
    # Wraithfire Cecil: Blazing soul-fire cyan-azure with incandescent ice-white core!
    'wf': {
        'core': (236, 254, 255),
        'mid':  (84, 226, 255),
        'edge': (24, 120, 238),
        'acc':  (170, 246, 255),
    },
}


def generate_into(rp_root: pathlib.Path) -> dict[str, int]:
    bm = rp_root / 'assets' / 'bm'
    tex_dir = bm / 'textures' / 'item' / 'vfx'
    mdl_dir = bm / 'models' / 'item'
    itm_dir = bm / 'items'
    tex_dir.mkdir(parents=True, exist_ok=True)
    mdl_dir.mkdir(parents=True, exist_ok=True)
    itm_dir.mkdir(parents=True, exist_ok=True)

    n_tex = n_mdl = 0

    def save_model(name: str, textures: dict[str, str], elements: list[dict]) -> None:
        nonlocal n_mdl
        m = {'textures': textures, 'elements': elements}
        (mdl_dir / f'{name}.json').write_text(json.dumps(m, separators=(',', ':')), encoding='utf-8')
        it = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}
        (itm_dir / f'{name}.json').write_text(json.dumps(it, separators=(',', ':')), encoding='utf-8')
        n_mdl += 1

    # 1. Cecil's 3 form palettes: rapid-fire bolt, charge orb, and widening blast beam
    for key, pal in CECIL_PALETTES.items():
        t_core = f'ce_core_{key}'
        t_shell = f'ce_shell_{key}'
        t_beam = f'ce_beam_{key}'
        (tex_dir / f'{t_core}.png').write_bytes(tex_energy(pal['core'], pal['acc'], pal['mid'], 255, pal['core']))
        (tex_dir / f'{t_shell}.png').write_bytes(tex_energy(pal['mid'], pal['edge'], pal['edge'], 215, pal['acc']))
        (tex_dir / f'{t_beam}.png').write_bytes(tex_beam_shell(pal['core'], pal['mid'], pal['edge'], pal['acc']))
        n_tex += 3

        tex_map = {
            'core': f'bm:item/vfx/{t_core}',
            'shell': f'bm:item/vfx/{t_shell}',
            'beam': f'bm:item/vfx/{t_beam}',
            'particle': f'bm:item/vfx/{t_shell}',
        }

        # Rapid-fire energy bolt (oriented along +Z so look rotation aligns cleanly)
        bolt_els = [
            box((6.7, 6.7, 1.5), (9.3, 9.3, 14.5), 'core'),
            box((5.6, 5.6, 3.0), (10.4, 10.4, 13.0), 'shell'),
            box((6.2, 6.2, 0.0), (9.8, 9.8, 3.5), 'beam'),
        ]
        save_model(f'ce_bolt_{key}', tex_map, bolt_els)

        # Faceted swelling charge orb (inner core + tilted crystalline shell)
        orb_els = [
            box((4.5, 4.5, 4.5), (11.5, 11.5, 11.5), 'core'),
            box((3.0, 3.0, 3.0), (13.0, 13.0, 13.0), 'shell',
                rot={'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}),
            box((3.4, 3.4, 3.4), (12.6, 12.6, 12.6), 'beam',
                rot={'origin': [8, 8, 8], 'axis': 'x', 'angle': 45}),
        ]
        save_model(f'ce_orb_{key}', tex_map, orb_els)

        # Massive energy blast beam segment (long glowing core + thick octagonal outer blast cone)
        beam_els = [
            box((5.0, 5.0, 0.0), (11.0, 11.0, 16.0), 'core'),
            box((2.4, 2.4, 0.0), (13.6, 13.6, 16.0), 'beam'),
            box((2.8, 2.8, 0.0), (13.2, 13.2, 16.0), 'shell',
                rot={'origin': [8, 8, 8], 'axis': 'z', 'angle': 45}),
        ]
        save_model(f'ce_beam_{key}', tex_map, beam_els)

    # 2. Wraithfire Emma's Ethereal Energy Spike & Ground Shockwave Ring
    (tex_dir / 'ew_spike_tex.png').write_bytes(tex_spike_crystal())
    (tex_dir / 'ew_ring_tex.png').write_bytes(tex_ring_glow())
    n_tex += 2

    spike_tex = {
        'sp': 'bm:item/vfx/ew_spike_tex',
        'ring': 'bm:item/vfx/ew_ring_tex',
        'particle': 'bm:item/vfx/ew_spike_tex',
    }
    # Tall jagged tapered crystal lance rising from y=0 up to y=26 (in 1/16 blocks -> ~1.6 blocks tall at scale 1)
    spike_els = [
        # Wide crystalline base
        box((4.2, 0.0, 4.2), (11.8, 6.0, 11.8), 'sp'),
        box((4.8, 0.0, 4.8), (11.2, 6.8, 11.2), 'sp', rot={'origin': [8, 3, 8], 'axis': 'y', 'angle': 45}),
        # Mid shaft tapering inward
        box((5.4, 5.5, 5.4), (10.6, 14.5, 10.6), 'sp'),
        box((5.8, 6.0, 5.8), (10.2, 15.0, 10.2), 'sp', rot={'origin': [8, 10, 8], 'axis': 'y', 'angle': 45}),
        # Razor needle tip
        box((6.5, 14.0, 6.5), (9.5, 22.0, 9.5), 'sp'),
        box((7.2, 21.0, 7.2), (8.8, 26.0, 8.8), 'sp'),
        # Side crystal shards flanking the base
        box((2.4, 0.0, 6.2), (5.2, 9.5, 9.8), 'sp', rot={'origin': [5, 0, 8], 'axis': 'z', 'angle': 22.5}),
        box((10.8, 0.0, 6.2), (13.6, 9.5, 9.8), 'sp', rot={'origin': [11, 0, 8], 'axis': 'z', 'angle': -22.5}),
    ]
    save_model('ew_spike', spike_tex, spike_els)

    ring_tex = {
        'ring': 'bm:item/vfx/ew_ring_tex',
        'particle': 'bm:item/vfx/ew_ring_tex',
    }
    ring_els = [
        box((0.0, 7.6, 0.0), (16.0, 8.4, 16.0), 'ring'),
    ]
    save_model('ew_ring', ring_tex, ring_els)

    return {'textures': n_tex, 'models': n_mdl}


if __name__ == '__main__':
    import sys
    out = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).resolve().parent / '_vfx_out'
    print('Generated Cecil/Emma VFX:', generate_into(out))
