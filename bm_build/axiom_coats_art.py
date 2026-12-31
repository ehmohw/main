r"""8.1e: AXIOM 3-FORM PAINT JOBS — Redesigned Holy (`_holy`), Ethereal (`_eth`), and Wraithfire (`_wf`).
Pure Python stdlib (no Pillow dependency), matching the crisp 16x16 blocky Minecraft texture aesthetic:
  - `_holy` (redesigned so Mega/Base/Wraithfire Holy is 100% distinct from Shiny `_c7`):
      Pure Sanctified Alabaster-White armor (`bl`/`bl2`) with glowing angelic cyan rune seams,
      Deep Celestial Royal Sapphire secondary plates/horns/crest (`st`/`st2`),
      Temple Indigo joints (`dk`), Radiant Sun-Gold trim (`tr`), and Blazing Angelic Cyan-White eyes & halo core!
  - `_eth` (Ethereal Paint Job across all 3 forms — unlocked via Ethereal Gem):
      Prismatic Faceted Amethyst-Sapphire-Aqua crystal armor (`bl`/`bl2`),
      Luminous Diamond-Opal crystal secondary plates (`st`/`st2`) with rainbow prism glints,
      Deep Astral Indigo joints (`dk`), Iridescent Prism-Pearl trim (`tr`), and Nine-Color Starlight core!
  - `_wf` (Wraithfire Paint Job across all 3 forms — unlocked via Wraithfire Heart):
      Charred Obsidian-Slate armor (`bl`/`bl2`) with Soul-Cyan & Molten-Orange glowing seams,
      Tempered Dark Titanium plates (`st`/`st2`), Forge-Black joints (`dk`), Blazing Ember-Gold trim (`tr`),
      and Twin-Tone Soul-Blue / Molten-Orange reactor core & visor eyes!

Generates BOTH New Look (`nw_qm_*`, `qm_*`, `qj_*`, `qx_*`, `qw_*`) AND Classic Look (`qm_*`, `old_qm_*`, `old_qx_*`),
plus all 6 mood faces + all 11 ore faces (`qm_face_<kind>_<coat>.png`) in both `textures/item/b/` and `textures/block/`.
"""
import glob, json, math, os, random, struct, sys, zlib

ORES = {
    'iron': ('#e8eef4', '#aab4c0'),
    'copper': ('#ff9a5a', '#c8602a'),
    'gold': ('#ffe05a', '#d89a1a'),
    'redstone': ('#ff4a3a', '#a81414'),
    'lapis': ('#5a8aff', '#1c3ac0'),
    'emerald': ('#5aff8a', '#12a04a'),
    'diamond': ('#9afff4', '#2ac4c8'),
    'amethyst': ('#d09aff', '#7a3ad0'),
    'quartz': ('#fff4ea', '#e0c8b8'),
    'coal': ('#ff8a2a', '#5a2a10'),
    'netherite': ('#d08aff', '#5a2a78'),
}
MOODS = {
    'happy': ('#8affc8', '#1a9a6a'),
    'surprised': ('#fff6a0', '#c89a20'),
    'hurt': ('#ff4a6a', '#6a0a1a'),
    'sleepy': ('#5a7ac0', '#223a70'),
    'blink': ('#3a4458', '#2a3244'),
    'serious': ('#ff3a2a', '#8a0a0a'),
}
ALL_FACES = list(MOODS.keys()) + list(ORES.keys())

PALETTES = {
    # Redesigned Holy: Pure Sanctified Alabaster armor + Celestial Royal Sapphire plates + Sun-Gold trim + Angelic Cyan glow
    'holy': dict(
        bl=('#cfdcf0', '#e4eefc', '#f4f8ff', '#ffffff'),      # Pure Sanctified Alabaster Marble armor
        st=('#163274', '#2654b8', '#4c8ae8', '#a6d4ff'),      # Deep Celestial Royal Sapphire horns/plates
        dk=('#111834', '#1b2650', '#28386e'),                  # Temple Indigo joints
        tr=('#b87e10', '#e8b62a', '#ffe25a', '#fff8c4'),      # Radiant Sun-Gold trim & halo ribs
        eye=('#9efaff', '#26b2f0'),                           # Blazing Angelic Cyan-White eyes
        core=('#ffffff', '#94f8ff', '#ffe46a', '#2ea8e8'),    # Angelic Cyan-Gold Halo Core
        accent=('#68f2ff', '#ffe25a'),                        # Cyan rune + gold filigree accents
        x_bg='st', x_fg='tr', leaf_bg='bl', leaf_fg='tr',
    ),
    # New Ethereal: Faceted Prismatic Amethyst-Cyan crystal armor + Luminous Diamond-Opal plates + Nine-Color Prism
    'eth': dict(
        bl=('#281c64', '#4a38b0', '#62a4ff', '#aef2ff'),      # Faceted Royal Amethyst-Aqua Crystal armor
        st=('#8ad4ec', '#beefff', '#e6fcff', '#ffffff'),      # Luminous Diamond-Opal Crystal plates
        dk=('#140d34', '#201650', '#322478'),                  # Deep Astral Void-Indigo joints
        tr=('#b898ff', '#e4d4ff', '#b8f8ff', '#ffffff'),      # Iridescent Prism-Pearl trim
        eye=('#8cfaff', '#c85aff'),                           # Prismatic Cyan-Magenta eyes
        core=('#ffffff', '#a4f8ff', '#e09cff', '#ff94de'),    # Nine-Color Starlight Prism Core
        accent=('#ff98e8', '#78f8ff'),                        # Rainbow prism glints
        x_bg='st', x_fg='bl', leaf_bg='bl', leaf_fg='tr',
    ),
    # New Wraithfire: Charred Obsidian-Slate armor + Dark Titanium plates + Soul-Cyan & Molten-Orange Dual-Reactor
    'wf': dict(
        bl=('#121620', '#1e2534', '#2e384e', '#465470'),      # Charred Volcanic Obsidian-Slate armor
        st=('#242c3c', '#3a465c', '#566680', '#7e92b2'),      # Tempered Dark Titanium plates
        dk=('#090b10', '#131722', '#1e2434'),                  # Forge-Black Soot Iron joints
        tr=('#b8440e', '#ea721c', '#ffa638', '#ffe48a'),      # Blazing Ember-Gold trim
        eye=('#44d4ff', '#ff7a14'),                           # Dual Soul-Cyan / Molten-Orange eyes
        core=('#f6feff', '#38ccff', '#ff821c', '#1854c8'),    # Dual Soul-Blue & Molten-Orange Core
        accent=('#30c8ff', '#ff7a14'),                        # Cyan + Orange reactor veins
        x_bg='st', x_fg='accent', leaf_bg='bl', leaf_fg='tr',
    ),
}


def _hex(c):
    c = c.lstrip('#')
    return int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16)


def _mix(a, b, t):
    t = max(0.0, min(1.0, t))
    ra, ga, ba = _hex(a) if isinstance(a, str) else a[:3]
    rb, gb, bb = _hex(b) if isinstance(b, str) else b[:3]
    return int(ra + (rb - ra) * t), int(ga + (gb - ga) * t), int(ba + (bb - ba) * t)


def _png_bytes(w, h, rows):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for r, g, b, a in rows[y]:
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))),
                        max(0, min(255, int(b))), max(0, min(255, int(a)))))

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)

    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b'')


def _make_plate(pal, coat, kind, seed):
    """Crisp 16x16 blocky Minecraft armored plate with coat-specific signature details."""
    r = random.Random(f'{coat}_{kind}_{seed}')
    c0, c1, c2, c3 = (_hex(c) for c in pal)
    acc0, acc1 = (_hex(c) for c in PALETTES[coat]['accent'])
    rows = [[(0, 0, 0, 255)] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            # Subtle blocky Minecraft iron/netherite/diamond block shading + bevel
            if x == 0 or y == 0:
                col = c3 if (x + y) % 3 else c2
            elif x == 15 or y == 15:
                col = _mix(c0, '#050810', 0.25)
            elif x in (1, 14) or y in (1, 14):
                col = c2 if (x == 1 or y == 1) else c0
            else:
                n = r.random()
                diag = ((x + y) % 6)
                if coat == 'eth':
                    # Crystalline diagonal diamond facets + pastel rainbow glints!
                    t = (x * 0.5 + y * 0.5) / 15.0
                    col = _mix(c1, c2, t) if diag < 3 else _mix(c2, c3, t * 0.7)
                    if (x * 5 + y * 7) % 19 == 0:
                        col = acc0  # pink-violet prism glint
                    elif (x * 7 + y * 3) % 23 == 0:
                        col = acc1  # bright cyan diamond glint
                else:
                    col = c2 if (n < 0.25 or diag == 0) else c1 if n < 0.85 else c0
            rows[y][x] = col + (255,)

    # Corner rivets (Minecraft block-style 1px rivets)
    for rx, ry in ((2, 2), (13, 2), (2, 13), (13, 13)):
        rows[ry][rx] = (c3 if coat != 'holy' else _hex('#ffe25a')) + (255,)

    # Coat-specific unmistakable visual hallmarks
    if coat == 'holy':
        if kind in ('bl', 'bl2'):
            # Gilded gold filigree frame + bright celestial cyan rune seam down center
            gold_hi, gold_lo = _hex('#ffe86e'), _hex('#cfa020')
            for i in range(16):
                rows[0][i] = gold_hi + (255,)
                rows[15][i] = gold_lo + (255,)
                rows[i][0] = gold_hi + (255,)
                rows[i][15] = gold_lo + (255,)
            for y in range(3, 13):
                if y not in (7, 8):
                    rows[y][7] = acc0 + (255,)
                    rows[y][8] = _mix(acc0, '#ffffff', 0.45) + (255,)
            rows[7][6] = rows[7][9] = rows[8][6] = rows[8][9] = gold_hi + (255,)
            rows[7][7] = rows[8][8] = (255, 255, 255, 255)
        elif kind in ('st', 'st2'):
            # Celestial sapphire plate with thin radiant sun-gold halo trim lines
            gold = _hex('#ffe25a')
            for i in range(2, 14):
                rows[1][i] = gold + (255,)
                rows[14][i] = _hex('#c89218') + (255,)
            rows[7][7] = rows[8][8] = acc0 + (255,)
    elif coat == 'wf':
        # Charred obsidian armor with glowing Soul-Cyan (left) & Molten-Orange (right) plasma vents
        if kind in ('bl', 'bl2'):
            for y in range(3, 13):
                if y % 3 != 0:
                    rows[y][4] = acc0 + (255,)
                    rows[y][11] = acc1 + (255,)
            rows[7][5] = rows[8][5] = _mix(acc0, '#ffffff', 0.5) + (255,)
            rows[7][10] = rows[8][10] = _mix(acc1, '#fff6d0', 0.5) + (255,)
        elif kind in ('st', 'st2'):
            for x in range(4, 12):
                rows[13][x] = (acc0 if x < 8 else acc1) + (255,)
    elif coat == 'eth':
        # Bright crystalline bevel highlight along top-left & shimmering prism band
        for i in range(2, 14):
            if i % 4 == 0:
                rows[2][i] = (255, 255, 255, 255)
        if kind in ('bl', 'bl2'):
            prism = ('#ff80d8', '#ffb86a', '#fff488', '#80ffb4', '#72f4ff', '#a892ff')
            for idx, y in enumerate(range(5, 11)):
                c = _hex(prism[idx])
                rows[y][7] = c + (255,)
                rows[y][8] = _mix(c, '#ffffff', 0.45) + (255,)

    return rows


def _make_dark(pal, coat):
    r = random.Random(f'{coat}_dk')
    c0, c1, c2 = (_hex(c) for c in pal)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                col = c0
            else:
                col = c2 if (x + y) % 5 == 0 and r.random() < 0.6 else c1 if r.random() < 0.65 else c0
            row.append(col + (255,))
        rows.append(row)
    return rows


def _make_trim(pal, coat):
    c0, c1, c2, c3 = (_hex(c) for c in pal)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if y in (0, 1) or x in (0, 1):
                col = c3
            elif y in (14, 15) or x in (14, 15):
                col = c0
            elif (x + y) % 4 == 0:
                col = c2
            else:
                col = c1
            row.append(col + (255,))
        rows.append(row)
    return rows


def _make_core(pal, coat, is_glow=False):
    c0, c1, c2, c3 = (_hex(c) for c in pal)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if coat == 'eth':
                # Nine-color crystalline prism mosaic!
                prism = ('#ff6884', '#ffa44a', '#ffea68', '#7cf070', '#48e8dc', '#5ca8ff', '#a878ff', '#ff84e4', '#ffffff')
                idx = ((x // 2) + (y // 2)) % len(prism)
                base = _hex(prism[idx])
                col = (255, 255, 255) if d <= 2.2 else _mix(base, '#ffffff', 0.45 if d <= 4.5 else 0.15)
            elif coat == 'wf':
                # Split soul-blue (left) & molten-orange (right) reactor core!
                if d <= 2.0:
                    col = c0
                elif x < 7:
                    col = _mix(c3, c1, max(0.0, 1.0 - d / 8.0))
                elif x > 8:
                    col = _mix('#b83008', c2, max(0.0, 1.0 - d / 8.0))
                else:
                    col = c0 if 3 <= y <= 12 else c1
            else:
                # Holy: radiant white-hot halo core -> angelic cyan ring -> warm sun-gold outer halo!
                if d <= 2.5:
                    col = c0
                elif d <= 5.0:
                    col = _mix(c1, c0, 0.35 if (x ^ y) & 1 else 0.0)
                elif d <= 6.8:
                    col = c2 if (x + y) % 2 == 0 else _mix(c2, c1, 0.4)
                else:
                    col = c3 if not is_glow else c2
            row.append(col + (255,))
        rows.append(row)
    return rows


def _make_x_plate(coat):
    p = PALETTES[coat]
    bg = _make_plate(p[p['x_bg']], coat, 'x', 8)
    acc0, acc1 = (_hex(c) for c in p['accent'])
    fg_hi = _hex(p['tr'][3]) if p['x_fg'] == 'tr' else _hex(p['bl'][2]) if p['x_fg'] == 'bl' else acc0
    fg_lo = _hex(p['tr'][1]) if p['x_fg'] == 'tr' else _hex(p['bl'][1]) if p['x_fg'] == 'bl' else acc1
    for y in range(16):
        for x in range(16):
            d = min(abs(x - y), abs(15 - x - y))
            if d <= 1:
                if coat == 'wf':
                    col = acc0 if x < 8 else acc1
                elif coat == 'holy':
                    col = (255, 255, 255) if (d == 0 and 4 <= x <= 11) else fg_hi if d == 0 else fg_lo
                else:
                    col = fg_hi if d == 0 else fg_lo
                bg[y][x] = col + (255,)
            elif d == 2:
                bg[y][x] = _hex(p['dk'][0]) + (255,)
    return bg


def _make_leaf(coat):
    p = PALETTES[coat]
    bg = _make_plate(p[p['leaf_bg']], coat, 'leaf', 7)
    fg = _hex(p['tr'][2])
    hi = _hex(p['tr'][3])
    pts = [
        '....#....',
        '..#.#.#..',
        '.#######.',
        '#########',
        '.#######.',
        '..#####..',
        '...###...',
        '....#....',
    ]
    for j, row in enumerate(pts):
        for i, ch in enumerate(row):
            if ch == '#':
                x, y = 3 + i, 4 + j
                if 0 <= x < 16 and 0 <= y < 16:
                    bg[y][x] = (hi if j < 3 else fg) + (255,)
    return bg


def _make_face(coat, kind=None):
    """Crisp 32x32 blocky Minecraft X-visor texture matching Axiom's exact UV [0, 0, 12, 9.6] across Base, Mega & Wraithfire.
    UV [0, 0, 12, 9.6] samples the top-left 24x19 region (x=0..23, y=0..18) of the 32x32 square canvas!"""
    p = PALETTES[coat]
    CW, CH = 32, 32
    W, H = 24, 19
    st = [_hex(c) for c in p['st']]
    dk = _hex(p['dk'][0])
    dk2 = _mix(dk, '#000000', 0.35)
    rows = [[st[1] + (255,)] * CW for _ in range(CH)]

    if kind in MOODS:
        hi, lo = (_hex(c) for c in MOODS[kind])
        dual = False
    elif kind in ORES:
        hi, lo = (_hex(c) for c in ORES[kind])
        dual = False
    else:
        hi, lo = (_hex(c) for c in p['eye'])
        dual = (coat == 'wf')  # Wraithfire default face: cyan left eyes, orange right eyes!

    for y in range(H):
        for x in range(W):
            # Crisp blocky visor plate bevel inside the exact 24x19 UV region
            if x == 0 or y == 0:
                col = st[3]
            elif x == W - 1 or y == H - 1:
                col = st[0]
            else:
                col = st[2] if (x + y) % 5 == 0 else st[1]
            # Deep carved X-groove centered in 24x19
            u = (x - (W - 1) / 2.0) / (W / 2.0)
            v = (y - (H - 1) / 2.0) / (H / 2.0)
            a = min(abs(u - v), abs(u + v))
            w = 0.27 + 0.11 * abs(u)
            if a < w:
                col = dk if a < w - 0.07 else dk2
            elif a < w + 0.08:
                col = st[3] if v < 0 else st[0]
            if a < 0.05 and abs(u) < 0.78:
                col = _mix(dk, hi if not dual or x < W // 2 else lo, 0.5)
            rows[y][x] = col + (255,)

    # Four glowing eyes symmetrically placed inside the 4 arms of the X (matches axiom_art.py 48x38 halved to 24x19!)
    sq = {'happy': (3, 1), 'sleepy': (3, 1), 'blink': (3, 1), 'surprised': (3, 3), 'serious': (4, 1)}.get(kind, (4, 2))
    centers = ((5, 4), (18, 4), (6, 14), (17, 14))
    for i, (cx, cy) in enumerate(centers):
        up = i < 2
        rw = sq[0] if up else max(2, sq[0] - 1)
        rh = sq[1] if up else max(1, sq[1] - 1)
        sl = (1 if cx < W // 2 else -1) * (0.38 if kind in (None, 'serious') or kind in ORES else -0.22 if kind in ('hurt', 'sleepy') else 0.0)
        eye_hi = (hi if cx < W // 2 else lo) if dual else hi
        eye_lo = _mix(eye_hi, '#081020', 0.45) if dual else lo
        for dx in range(-rw, rw + 1):
            for dy in range(-rh, rh + 1):
                if (dx / (rw + 0.5)) ** 2 + (dy / (rh + 0.5)) ** 2 <= 1.0:
                    xx = cx + dx
                    yy = cy + dy + round(dx * sl)
                    if 1 <= xx < W - 1 and 1 <= yy < H - 1:
                        if abs(dx) <= 1 and dy == 0 and kind != 'blink':
                            c = (255, 255, 255)
                        elif (dx / max(1, rw)) ** 2 + (dy / max(1, rh)) ** 2 < 0.65:
                            c = eye_hi
                        else:
                            c = eye_lo
                        rows[yy][xx] = c + (255,)
    return rows


def generate_textures():
    """Returns dict of {relative_path_under_assets_bm: bytes} for all _holy, _eth, _wf textures."""
    out = {}
    for coat, p in PALETTES.items():
        base_texs = {
            'bl': _make_plate(p['bl'], coat, 'bl', 3),
            'bl2': _make_plate(p['bl'], coat, 'bl2', 4),
            'st': _make_plate(p['st'], coat, 'st', 1),
            'st2': _make_plate(p['st'], coat, 'st2', 2),
            'dk': _make_dark(p['dk'], coat),
            'tr': _make_trim(p['tr'], coat),
            'x': _make_x_plate(coat),
            'leaf': _make_leaf(coat),
            'core': _make_core(p['core'], coat, False),
            'glow': _make_core(p['core'], coat, True),
        }
        for k, rows in base_texs.items():
            raw = _png_bytes(16, 16, rows)
            for folder in ('textures/item/b', 'textures/block'):
                out[f'{folder}/nw_qm_{k}_{coat}.png'] = raw
                out[f'{folder}/qm_{k}_{coat}.png'] = raw

        face_def = _png_bytes(32, 32, _make_face(coat, None))
        for folder in ('textures/item/b', 'textures/block'):
            out[f'{folder}/nw_qm_face_{coat}.png'] = face_def
            out[f'{folder}/qm_face_{coat}.png'] = face_def

        for fk in ALL_FACES:
            fraw = _png_bytes(32, 32, _make_face(coat, fk))
            for folder in ('textures/item/b', 'textures/block'):
                out[f'{folder}/qm_face_{fk}_{coat}.png'] = fraw
    return out


def apply(rp):
    """Writes all _holy (redesigned), _eth, and _wf textures + clones all New & Classic Axiom models/items."""
    bm = os.path.join(rp, 'assets', 'bm')
    texs = generate_textures()
    for rel, raw in texs.items():
        dst = os.path.join(bm, *rel.split('/'))
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(dst, 'wb') as f:
            f.write(raw)

    n_mod = 0
    # 1. New Look models & items (qm_, qj_, qx_, qw_) cloned from _holy (or _rust fallback) for _eth and _wf
    for sub in ('models/item', 'items'):
        d = os.path.join(bm, *sub.split('/'))
        if not os.path.isdir(d):
            continue
        for prefix in ('qm_', 'qj_', 'qx_', 'qw_'):
            srcs = glob.glob(os.path.join(d, f'{prefix}*_holy.json'))
            src_sfx = '_holy'
            if not srcs:
                srcs = glob.glob(os.path.join(d, f'{prefix}*_rust.json'))
                src_sfx = '_rust'
            for src in srcs:
                raw = open(src, 'r', encoding='utf-8').read()
                for coat in ('eth', 'wf'):
                    dst = src[:-len(src_sfx + '.json')] + f'_{coat}.json'
                    with open(dst, 'w', encoding='utf-8') as f:
                        f.write(raw.replace(src_sfx + '"', f'_{coat}"'))
                    n_mod += 1

        # 2. Classic Look models & items (old_qm_, old_qx_) cloned from _rust for _holy, _eth, and _wf
        for prefix in ('old_qm_', 'old_qx_'):
            for src in glob.glob(os.path.join(d, f'{prefix}*_rust.json')):
                raw = open(src, 'r', encoding='utf-8').read()
                for coat in ('holy', 'eth', 'wf'):
                    dst = src[:-len('_rust.json')] + f'_{coat}.json'
                    with open(dst, 'w', encoding='utf-8') as f:
                        f.write(raw.replace('_rust"', f'_{coat}"'))
                    n_mod += 1

    print(f'axiom_coats_art: {len(texs)} PNGs + {n_mod} model/item JSONs (holy redesigned, eth & wf added across all 3 forms + Classic)')


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP')
    apply(root)
