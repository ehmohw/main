"""Pure-stdlib generator for all 18 Steve wardrobe skins (sv_<part>_s<skin>).

Replicates bm_build/steve_art.py's skin sheets, blink expressions, slim-arm widening,
64x32 left-limb mirroring, mob overlays, and 2px thin skeleton limbs without requiring PIL.
"""
from __future__ import annotations
import glob
import json
import os
import pathlib
import struct
import zipfile
import zlib

HERE = pathlib.Path(__file__).resolve().parent

PIVOT = {
    'body': (0, 12.0, 0),
    'head': (0, 24.0, 0),
    'armr': (5.0, 22.0, 0),
    'arml': (-5.0, 22.0, 0),
    'legr': (2.0, 12.0, 0),
    'legl': (-2.0, 12.0, 0),
}
BOX = {
    'head': ((-4, 24, -4), (0, 0), (8, 8, 8)),
    'body': ((-4, 12, -2), (16, 16), (8, 12, 4)),
    'armr': ((4, 12, -2), (40, 16), (4, 12, 4)),
    'arml': ((-8, 12, -2), (32, 48), (4, 12, 4)),
    'legr': ((0, 0, -2), (0, 16), (4, 12, 4)),
    'legl': ((-4, 0, -2), (16, 48), (4, 12, 4)),
}
OVER = {
    'head': (32, 0),
    'body': (16, 32),
    'armr': (40, 32),
    'arml': (48, 48),
    'legr': (0, 32),
    'legl': (0, 48),
}
BONES = ('skeleton', 'stray', 'bogged', 'wither')
LIMB = {
    'armr': ((4, 12, -1), (40, 16)),
    'arml': ((-6, 12, -1), (40, 16)),
    'legr': ((1, 0, -1.1), (0, 16)),
    'legl': ((-3, 0, -1.1), (0, 16)),
}
EXPR_CASES = [
    ('happy', 'xhappy'),
    ('surprised', 'xhurt'),
    ('hurt', 'xhurt'),
    ('sleepy', 'xblink'),
    ('blink', 'xblink'),
    ('squint', 'xhappy'),
    ('serious', 'xblink'),
    ('smirk', 'xhappy'),
    ('grin', 'xhappy'),
    ('sad', 'xblink'),
    ('angry', 'xhurt'),
]


# ================================================================ Pure-stdlib RGBA image
class Img:
    def __init__(self, w: int, h: int, px: bytearray | None = None):
        self.w = w
        self.h = h
        self.px = bytearray(w * h * 4) if px is None else bytearray(px)

    def copy(self) -> 'Img':
        return Img(self.w, self.h, self.px)

    def get(self, x: int, y: int) -> tuple[int, int, int, int]:
        if x < 0 or y < 0 or x >= self.w or y >= self.h:
            return (0, 0, 0, 0)
        i = (y * self.w + x) * 4
        return (self.px[i], self.px[i + 1], self.px[i + 2], self.px[i + 3])

    def put(self, x: int, y: int, rgba: tuple[int, int, int, int]) -> None:
        if 0 <= x < self.w and 0 <= y < self.h:
            i = (y * self.w + x) * 4
            self.px[i:i + 4] = bytes(rgba)

    def crop(self, x0: int, y0: int, x1: int, y1: int) -> 'Img':
        nw, nh = x1 - x0, y1 - y0
        out = Img(nw, nh)
        for dy in range(nh):
            sy = y0 + dy
            if 0 <= sy < self.h:
                for dx in range(nw):
                    sx = x0 + dx
                    if 0 <= sx < self.w:
                        si = (sy * self.w + sx) * 4
                        di = (dy * nw + dx) * 4
                        out.px[di:di + 4] = self.px[si:si + 4]
        return out

    def flip_x(self) -> 'Img':
        out = Img(self.w, self.h)
        for y in range(self.h):
            for x in range(self.w):
                si = (y * self.w + (self.w - 1 - x)) * 4
                di = (y * self.w + x) * 4
                out.px[di:di + 4] = self.px[si:si + 4]
        return out

    def paste(self, src: 'Img', xy: tuple[int, int], alpha_composite: bool = False) -> None:
        ox, oy = xy
        for dy in range(src.h):
            ty = oy + dy
            if not (0 <= ty < self.h):
                continue
            for dx in range(src.w):
                tx = ox + dx
                if not (0 <= tx < self.w):
                    continue
                si = (dy * src.w + dx) * 4
                di = (ty * self.w + tx) * 4
                sr, sg, sb, sa = src.px[si], src.px[si + 1], src.px[si + 2], src.px[si + 3]
                if not alpha_composite:
                    self.px[di:di + 4] = bytes((sr, sg, sb, sa))
                elif sa == 255:
                    self.px[di:di + 4] = bytes((sr, sg, sb, 255))
                elif sa > 0:
                    dr, dg, db, da = self.px[di], self.px[di + 1], self.px[di + 2], self.px[di + 3]
                    oa = sa + da * (255 - sa) // 255
                    if oa > 0:
                        self.px[di] = (sr * sa + dr * da * (255 - sa) // 255) // oa
                        self.px[di + 1] = (sg * sa + dg * da * (255 - sa) // 255) // oa
                        self.px[di + 2] = (sb * sa + db * da * (255 - sa) // 255) // oa
                        self.px[di + 3] = oa

    def max_alpha(self, x0: int, y0: int, x1: int, y1: int) -> int:
        m = 0
        for y in range(max(0, y0), min(self.h, y1)):
            for x in range(max(0, x0), min(self.w, x1)):
                a = self.px[(y * self.w + x) * 4 + 3]
                if a > m:
                    m = a
        return m


def _paeth(a: int, b: int, c: int) -> int:
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    return b if pb <= pc else c


def read_png(data: bytes) -> Img:
    assert data[:8] == b'\x89PNG\r\n\x1a\n', 'not a PNG'
    pos = 8
    w = h = bd = ct = 0
    plte = b''
    trns = b''
    idat = bytearray()
    while pos < len(data):
        length = struct.unpack('>I', data[pos:pos + 4])[0]
        ctype = data[pos + 4:pos + 8]
        chunk = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if ctype == b'IHDR':
            w, h, bd, ct, comp, flt, inter = struct.unpack('>IIBBBBB', chunk)
            assert bd in (8, 4, 2, 1) and comp == 0 and flt == 0 and inter == 0, f'unsupported PNG {bd}/{ct}/{inter}'
        elif ctype == b'PLTE':
            plte = chunk
        elif ctype == b'tRNS':
            trns = chunk
        elif ctype == b'IDAT':
            idat += chunk
        elif ctype == b'IEND':
            break
    raw = zlib.decompress(bytes(idat))
    ch_map = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}
    ch = ch_map[ct]
    bpp = max(1, (ch * bd + 7) // 8)
    stride = (w * ch * bd + 7) // 8
    rows = []
    prev = bytes(stride)
    idx = 0
    for _ in range(h):
        ftype = raw[idx]
        idx += 1
        scan = bytearray(raw[idx:idx + stride])
        idx += stride
        if ftype == 1:
            for i in range(bpp, stride):
                scan[i] = (scan[i] + scan[i - bpp]) & 0xFF
        elif ftype == 2:
            for i in range(stride):
                scan[i] = (scan[i] + prev[i]) & 0xFF
        elif ftype == 3:
            for i in range(stride):
                a = scan[i - bpp] if i >= bpp else 0
                scan[i] = (scan[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif ftype == 4:
            for i in range(stride):
                a = scan[i - bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i - bpp] if i >= bpp else 0
                scan[i] = (scan[i] + _paeth(a, b, c)) & 0xFF
        prev = bytes(scan)
        rows.append(prev)
    out = Img(w, h)
    for y, row in enumerate(rows):
        if ct == 6 and bd == 8:
            out.px[y * w * 4:(y + 1) * w * 4] = row
        elif ct == 2 and bd == 8:
            for x in range(w):
                r, g, b = row[x * 3], row[x * 3 + 1], row[x * 3 + 2]
                a = 0 if (len(trns) == 6 and (r, g, b) == struct.unpack('>HHH', trns)) else 255
                out.put(x, y, (r, g, b, a))
        elif ct == 3:
            mask = (1 << bd) - 1
            ppb = 8 // bd
            for x in range(w):
                byte = row[x // ppb]
                shift = (ppb - 1 - (x % ppb)) * bd
                pi = (byte >> shift) & mask
                r, g, b = plte[pi * 3], plte[pi * 3 + 1], plte[pi * 3 + 2]
                a = trns[pi] if pi < len(trns) else 255
                out.put(x, y, (r, g, b, a))
        elif ct == 4 and bd == 8:
            for x in range(w):
                v, a = row[x * 2], row[x * 2 + 1]
                out.put(x, y, (v, v, v, a))
        elif ct == 0 and bd == 8:
            tval = struct.unpack('>H', trns)[0] if len(trns) == 2 else -1
            for x in range(w):
                v = row[x]
                out.put(x, y, (v, v, v, 0 if v == tval else 255))
        else:
            raise ValueError(f'Unsupported PNG color_type={ct} bit_depth={bd}')
    return out


def write_png(im: Img) -> bytes:
    def chunk(tag: bytes, body: bytes) -> bytes:
        return struct.pack('>I', len(body)) + tag + body + struct.pack('>I', zlib.crc32(tag + body) & 0xFFFFFFFF)
    raw = bytearray()
    for y in range(im.h):
        raw.append(0)
        raw += im.px[y * im.w * 4:(y + 1) * im.w * 4]
    ihdr = struct.pack('>IIBBBBB', im.w, im.h, 8, 6, 0, 0, 0)
    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b'')


# ================================================================ Skin transforms (from steve_art.py)
def find_mc_jar() -> str:
    candidates = (
        glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/*/minecraft-merged-deobf-*.jar'))
        + glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/*/minecraft-client.jar'))
        + glob.glob(os.path.expanduser('~/bm_mc/*client*.jar'))
    )
    for j in sorted(candidates, reverse=True):
        try:
            with zipfile.ZipFile(j) as z:
                if 'assets/minecraft/textures/entity/player/wide/alex.png' in z.namelist():
                    return j
        except Exception:
            continue
    raise FileNotFoundError('Could not locate Minecraft client/merged jar containing vanilla player/mob skins')


def wide(im: Img) -> Img:
    """Expand a 3px-wide slim arm skin sheet to 4px arms (replicates steve_art.wide)."""
    if im.get(54, 21)[3] and im.get(55, 21)[3]:
        return im
    out = im.copy()
    for u, v in ((40, 16), (40, 32), (32, 48), (48, 48)):
        src = im.crop(u, v, u + 16, v + 16)
        q = Img(16, 16)
        def put_strip(x0: int, x1: int, y0: int, y1: int) -> None:
            for i in range(4):
                col = x0 + (0, 1, 1, 2)[i]
                q.paste(src.crop(col, y0, col + 1, y1), (x1 + i, y0))
        q.paste(src.crop(0, 4, 4, 16), (0, 4))
        put_strip(4, 4, 4, 16)
        q.paste(src.crop(7, 4, 11, 16), (8, 4))
        put_strip(11, 12, 4, 16)
        put_strip(4, 4, 0, 4)
        put_strip(7, 8, 0, 4)
        out.paste(q, (u, v))
    return out


def lefts(im: Img) -> Img:
    """Mirror right arm/leg onto left arm/leg slots for legacy 64x32 mob skins."""
    im = im.copy()
    if im.h < 64:
        sq = Img(64, 64)
        sq.paste(im, (0, 0))
        im = sq
    for (u, v), (a, b) in (((40, 16), (32, 48)), ((0, 16), (16, 48))):
        if im.max_alpha(a, b, a + 16, b + 16):
            continue
        q = im.crop(u, v, u + 16, v + 16)
        m = Img(16, 16)
        def cp(x: int, y: int, t: int) -> None:
            m.paste(q.crop(x, y, x + 4, y + (12 if y else 4)).flip_x(), (t, y))
        cp(4, 4, 4)
        cp(12, 4, 12)
        cp(0, 4, 8)
        cp(8, 4, 0)
        cp(4, 0, 4)
        cp(8, 0, 8)
        im.paste(m, (a, b))
    return im


def overlay_mob(a: Img, b: Img) -> Img:
    q = a.copy()
    if q.h < 64:
        sq = Img(64, 64)
        sq.paste(q, (0, 0))
        q = sq
    for (x0, y0, x1, y1), (tx, ty) in (
        ((0, 0, 32, 16), (32, 0)),
        ((16, 16, 40, 32), (16, 32)),
        ((40, 16, 56, 32), (40, 32)),
        ((32, 48, 48, 64), (48, 48)),
        ((0, 16, 16, 32), (0, 32)),
        ((16, 48, 32, 64), (0, 48)),
    ):
        q.paste(b.crop(x0, y0, x1, y1), (tx, ty), alpha_composite=True)
    return q


def boned(im: Img, over: Img | None = None) -> Img:
    b = Img(64, 64)
    b.paste(im.crop(0, 0, 64, 32), (0, 0))
    if over is not None:
        b.paste(over.crop(0, 0, 32, 16), (32, 0), alpha_composite=True)
        b.paste(over.crop(0, 16, 64, 32), (0, 32), alpha_composite=True)
    return b


def faced_blink(im: Img) -> Img:
    q = im.copy()
    for x in (9, 10, 13, 14):
        r, g, b, _ = im.get(x, 11)
        q.put(x, 12, (int(r * 0.82), int(g * 0.82), int(b * 0.82), 255))
        if im.get(x + 32, 12)[3]:
            q.put(x + 32, 12, (0, 0, 0, 0))
    return q


def cube(p: str, uv: tuple[int, int], grow: float = 0.0, tw: int = 64, th: int = 64,
         mirror: bool = False, at=None, size=None):
    (x, y, z), _, (w, h, d) = BOX[p]
    if at is not None:
        x, y, z = at
    if size is not None:
        w, h, d = size
    u, v = uv
    K, L = 16.0 / tw, 16.0 / th
    f = lambda a, b, c, e: [round(a * K, 4), round(b * L, 4), round(c * K, 4), round(e * L, 4)]
    q = {
        'north': f(u + d, v + d, u + d + w, v + d + h),
        'east': f(u, v + d, u + d, v + d + h),
        'west': f(u + d + w, v + d, u + d + w + d, v + d + h),
        'south': f(u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
        'up': f(u + d + w, v + d, u + d, v),
        'down': f(u + d + 2 * w, v + d, u + d + w, v),
    }
    if mirror:
        q = {k: [a[2], a[1], a[0], a[3]] for k, a in q.items()}
        q['east'], q['west'] = q['west'], q['east']
    return (x - grow, y - grow, z - grow), (x + w + grow, y + h + grow, z + d + grow), q


def build_part_elements(part: str, tex_key: str, skin_name: str, sheet: Img) -> list[dict]:
    pv = PIVOT[part]
    els = []
    if skin_name in BONES and part in LIMB:
        at, uv = LIMB[part]
        for v_uv, grow in ((uv, 0.0), ((uv[0], uv[1] + 16), 0.25)):
            if v_uv[1] > 16 and sheet.max_alpha(v_uv[0], v_uv[1], v_uv[0] + 8, v_uv[1] + 14) == 0:
                continue
            f0, t0, q = cube(part, v_uv, grow, at=at, size=(2, 12, 2), mirror=(part in ('arml', 'legl')))
            els.append({
                'from': [round(8 + f0[i] - pv[i], 3) for i in range(3)],
                'to': [round(8 + t0[i] - pv[i], 3) for i in range(3)],
                'faces': {face: {'uv': w, 'texture': '#' + tex_key} for face, w in q.items()},
            })
        return els
    for uv, grow in ((BOX[part][1], 0.0), (OVER[part], 0.5 if part == 'head' else 0.25)):
        f0, t0, q = cube(part, uv, grow)
        els.append({
            'from': [round(8 + f0[i] - pv[i], 3) for i in range(3)],
            'to': [round(8 + t0[i] - pv[i], 3) for i in range(3)],
            'faces': {face: {'uv': w, 'texture': '#' + tex_key} for face, w in q.items()},
        })
    return els


def load_all_skins(mc_jar: str | None = None) -> dict[str, Img]:
    jar_path = mc_jar or find_mc_jar()
    with zipfile.ZipFile(jar_path) as z:
        def rd(rel: str) -> Img:
            return read_png(z.read('assets/minecraft/textures/entity/' + rel + '.png'))
        def e(rel: str) -> Img:
            im = rd(rel)
            if 'player' in rel or ('skeleton/' in rel and 'parched' not in rel):
                return im
            return lefts(im)
        out: dict[str, Img] = {
            n: e('player/wide/' + n)
            for n in ('alex', 'ari', 'efe', 'kai', 'makena', 'noor', 'sunny', 'zuri')
        }
        owner_skin = HERE / 'vendor' / 'steve_owner_skin.png'
        out['suit'] = wide(read_png(owner_skin.read_bytes()))
        out['zombie'] = e('zombie/zombie')
        out['husk'] = e('zombie/husk')
        out['drowned'] = overlay_mob(e('zombie/drowned'), e('zombie/drowned_outer_layer'))
        out['frostbite'] = overlay_mob(e('zombie/frostbite'), e('zombie/frostbite_outer_layer'))
        out['skeleton'] = boned(e('skeleton/skeleton'))
        out['stray'] = boned(e('skeleton/stray'), e('skeleton/stray_overlay'))
        out['bogged'] = boned(e('skeleton/bogged'), e('skeleton/bogged_overlay'))
        out['parched'] = e('skeleton/parched')
        out['wither'] = boned(e('skeleton/wither_skeleton'))
    return out


def generate_into(rp_root: pathlib.Path, mc_jar: str | None = None) -> dict[str, int]:
    """Write all 18 Steve skin PNGs, models, and item definitions under rp_root/assets/bm/."""
    bm = rp_root / 'assets' / 'bm'
    tex_dir = bm / 'textures' / 'block'
    mdl_dir = bm / 'models' / 'item'
    itm_dir = bm / 'items'
    tex_dir.mkdir(parents=True, exist_ok=True)
    mdl_dir.mkdir(parents=True, exist_ok=True)
    itm_dir.mkdir(parents=True, exist_ok=True)

    skins = load_all_skins(mc_jar)
    n_tex = n_mdl = n_itm = 0
    for sname, sheet in skins.items():
        sfx = '_s' + sname
        tex_base = f'sv_face{sfx}'
        tex_blink = f'sv_face_blink{sfx}'
        (tex_dir / f'{tex_base}.png').write_bytes(write_png(sheet))
        (tex_dir / f'{tex_blink}.png').write_bytes(write_png(faced_blink(sheet)))
        n_tex += 2

        for part in ('body', 'head', 'armr', 'arml', 'legr', 'legl'):
            tk = 'sv_face' if part == 'head' else ('sv_legs' if part.startswith('leg') else 'sv_top')
            els = build_part_elements(part, tk, sname, sheet)
            if part == 'head':
                # Base head + expression variants (xhappy, xblink, xhurt)
                for expr, tex_ref in (('', tex_base), ('_xhappy', tex_base), ('_xblink', tex_blink), ('_xhurt', tex_blink)):
                    mname = f'sv_head{expr}{sfx}'
                    mdata = {
                        'textures': {tk: f'bm:block/{tex_ref}', 'particle': f'bm:block/{tex_ref}'},
                        'elements': els,
                    }
                    (mdl_dir / f'{mname}.json').write_text(json.dumps(mdata, separators=(',', ':')), encoding='utf-8')
                    n_mdl += 1
                    if expr:
                        idata = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{mname}'}}
                        (itm_dir / f'{mname}.json').write_text(json.dumps(idata, separators=(',', ':')), encoding='utf-8')
                        n_itm += 1
                head_item = {
                    'model': {
                        'type': 'minecraft:select',
                        'property': 'minecraft:custom_model_data',
                        'index': 0,
                        'cases': [
                            {'when': when, 'model': {'type': 'minecraft:model', 'model': f'bm:item/sv_head_{expr}{sfx}'}}
                            for when, expr in EXPR_CASES
                        ],
                        'fallback': {'type': 'minecraft:model', 'model': f'bm:item/sv_head{sfx}'},
                    }
                }
                (itm_dir / f'sv_head{sfx}.json').write_text(json.dumps(head_item, separators=(',', ':')), encoding='utf-8')
                n_itm += 1
            else:
                mname = f'sv_{part}{sfx}'
                mdata = {
                    'textures': {tk: f'bm:block/{tex_base}', 'particle': f'bm:block/{tex_base}'},
                    'elements': els,
                }
                (mdl_dir / f'{mname}.json').write_text(json.dumps(mdata, separators=(',', ':')), encoding='utf-8')
                idata = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{mname}'}}
                (itm_dir / f'{mname}.json').write_text(json.dumps(idata, separators=(',', ':')), encoding='utf-8')
                n_mdl += 1
                n_itm += 1

    return {'skins': len(skins), 'textures': n_tex, 'models': n_mdl, 'items': n_itm}


if __name__ == '__main__':
    import sys
    out = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else (HERE / '_steve_skins_out')
    stats = generate_into(out)
    print(f"Steve skins generated -> {out}: {stats}")
