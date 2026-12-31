"""8.0j: THE WRAITHFIRE ENGINE — Minecraft-aesthetic blocky speed chassis + full 11-skin palette support.
Builds crisp voxel-cuboid speed parts on Axiom's exact joints (`axiom_art.PIVOT`):
  - `qw_<part><skin>` and `qw_j<part><skin>` for ALL 11 skins (Blue Steel `''`, Platings `_c1.._c6`,
    Shiny `_c7`, Rusted Autumn `_rust`, Dread `_dread`, Vorn `_vorn`) and every face/ore visor variant.
  - Preserves the previous Wraithfire model under `qwo_<part>` and `qwo_j<part>` for the admin toggle
    (`/bmcompanion axiom wfmodel [new|old|toggle]`).
  - `axf_laser`: blue-white-orange gradient beam; `axf_crack`: glowing split ground fissure.
Pure Python stdlib (no Pillow required), so it runs cleanly in both Linux `gen_rp.py` and Windows packaging."""
import copy, glob, json, math, os, random, re, struct, sys, zlib

SKINS = [''] + [f'_c{i}' for i in range(1, 8)] + ['_rust', '_dread', '_vorn', '_holy', '_eth', '_wf']
DIRS = ('north', 'south', 'east', 'west', 'up', 'down')


# ============================================================================ pure-stdlib PNG helpers
def _hex(c):
    c = c.lstrip('#')
    return int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16)


def _mix(a, b, t):
    t = max(0.0, min(1.0, t))
    ra, ga, ba = _hex(a) if isinstance(a, str) else a[:3]
    rb, gb, bb = _hex(b) if isinstance(b, str) else b[:3]
    return int(ra + (rb - ra) * t), int(ga + (gb - ga) * t), int(ba + (bb - ba) * t)


def _save_png(path, w, h, rows):
    """rows: list of h lists, each of w (r, g, b, a) tuples."""
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for r, g, b, a in rows[y]:
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))),
                        max(0, min(255, int(b))), max(0, min(255, int(a)))))

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)

    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b'')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(png)


def _make_core_tex(path, pal, seed):
    """Crisp 16x16 Minecraft-style glowing energy core block (sea-lantern / respawn-anchor pixel aesthetic)."""
    r = random.Random(seed)
    c0, c1, c2, c3 = (_hex(c) for c in pal)  # outer border -> mid -> bright -> white-hot center
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            d = max(dx, dy)
            if edge == 0:
                col = _mix(c0, '#080c14', 0.35 if (x + y) % 2 == 0 else 0.15)
            elif edge == 1:
                col = c0 if (x + y) % 3 else c1
            elif d <= 2.5:
                col = c3 if d <= 1.5 else _mix(c2, c3, 0.65)
            elif d <= 4.5:
                col = c2 if (x ^ y) & 1 else _mix(c1, c2, 0.65)
            else:
                col = _mix(c1, c2, 0.35 if (x + y * 2 + r.randint(0, 1)) % 3 == 0 else 0.0)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _make_conduit_tex(path):
    """Crisp 16x16 dual-tone cyan/orange Minecraft reactor conduit texture."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if y in (0, 15) or x in (0, 15):
                col = _hex('#141a28')
            elif y in (1, 14):
                col = _hex('#263248') if x % 2 == 0 else _hex('#1a2234')
            elif x < 7:
                t = (x - 1) / 6.0
                col = _mix('#1a68e8', '#aaf6ff', 0.4 + 0.55 * (1.0 - abs(y - 7.5) / 7.5) * (0.6 + 0.4 * t))
            elif x > 8:
                t = (14 - x) / 6.0
                col = _mix('#d84a0c', '#fff0a8', 0.4 + 0.55 * (1.0 - abs(y - 7.5) / 7.5) * (0.6 + 0.4 * t))
            else:
                col = _hex('#f4fdff') if 4 <= y <= 11 else _hex('#7ad8ff')
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _make_laser_texs(tex_dir):
    for s, al, a, b in (('0', 255, '#f4feff', '#fff6dc'), ('1', 205, '#2a9aff', '#ff8420'), ('2', 105, '#1a50ff', '#ff4a0c')):
        r = random.Random(s)
        rows = [[(0, 0, 0, 0)] * 64 for _ in range(64)]
        for y in range(64):
            for x in range(16):
                u = max(0.0, min(1.0, (y / 63.0 - 0.5) * 1.35 + 0.5 + r.uniform(-0.07, 0.07)))
                c = _mix(a, b, u)
                g = 1.12 if (x * 3 + y) % 11 < 2 else 1.0
                px = (min(255, int(c[0] * g)), min(255, int(c[1] * g)), min(255, int(c[2] * g)), al)
                for z in range(4):
                    rows[y][x * 4 + z] = px
        _save_png(os.path.join(tex_dir, f'axf_l{s}.png'), 64, 64, rows)


def _make_crack_tex(tex_dir):
    r = random.Random(8)
    rows = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    x = 8.0
    for y in range(16):
        x = max(4, min(11, x + r.choice((-1, 0, 1)))) if y < 14 else 8
        for d, c, al in ((-3, '#ff5a10', 110), (-2, '#ff8a24', 220), (-1, '#4ab4ff', 255),
                         (0, '#f0fcff', 255), (1, '#4ab4ff', 255), (2, '#ff8a24', 220), (3, '#ff5a10', 110)):
            ix = max(0, min(15, int(x) + d))
            rows[y][ix] = _hex(c) + (al,)
        if y in (4, 10):
            for k in range(3, 8):
                ix = max(0, min(15, int(x) + k * (1 if y == 4 else -1)))
                iy = min(15, y + k // 2)
                rows[iy][ix] = _hex('#ffb04a') + (230,)
    _save_png(os.path.join(tex_dir, 'axf_crack.png'), 16, 16, rows)


# ============================================================================ crisp voxel cuboid builder
def _clamp(v):
    return round(max(-15.95, min(31.95, float(v))), 3)


def _box(a, b, tex, light=0, rot=None, faces=None, uv=None):
    a = [_clamp(v) for v in a]
    b = [_clamp(v) for v in b]
    for i in range(3):
        if b[i] < a[i]:
            a[i], b[i] = b[i], a[i]
    dx, dy, dz = max(0.5, b[0] - a[0]), max(0.5, b[1] - a[1]), max(0.5, b[2] - a[2])
    dims = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy), 'up': (dx, dz), 'down': (dx, dz)}
    fs = {}
    for f in (faces or DIRS):
        w, h = dims[f]
        u = uv[f] if uv and f in uv else [0, 0, round(min(16.0, max(1.0, w)), 2), round(min(16.0, max(1.0, h)), 2)]
        fs[f] = {'uv': u, 'texture': '#' + tex}
    e = {'from': a, 'to': b, 'faces': fs}
    if light > 0:
        e['light_emission'] = light
        e['shade'] = False
    if rot:
        axis, angle, origin = rot
        e['rotation'] = {'axis': axis, 'angle': angle, 'origin': [_clamp(v) for v in origin]}
    return e


def _full_uv():
    return {f: [0, 0, 16, 16] for f in DIRS}


def _strip_skin(name):
    for s in SKINS[1:]:
        if name.endswith(s):
            return name[:-len(s)], s
    return name, ''


# ============================================================================ NEW Minecraft-aesthetic blocky speed model
def _build_body():
    """Sleek, predatory Minecraft-grid speed chassis on qm_body pivot (local center 8,8,8; forward = -Z)."""
    es = []
    # Lower aerodynamic keel & waist
    es.append(_box((3.5, 4.0, 0.5), (12.5, 6.0, 14.5), 'qm_dk'))
    es.append(_box((2.0, 5.5, -0.5), (14.0, 7.5, 15.5), 'qm_st2'))
    # Main sculpted speed hull (slightly leaner & longer than base Axiom)
    es.append(_box((1.0, 7.0, -1.0), (15.0, 12.5, 16.0), 'qm_bl'))
    # Trim waist belt & side aero-vents
    es.append(_box((0.5, 11.5, -0.5), (15.5, 13.0, 15.5), 'qm_tr'))
    # Upper angled cowl & speed spine deck
    es.append(_box((2.0, 12.5, 0.0), (14.0, 16.0, 16.0), 'qm_st'))
    es.append(_box((3.5, 15.5, 1.5), (12.5, 17.5, 15.0), 'qm_bl2'))
    # Center dorsal racing stripe & crisp low aero keel fin
    es.append(_box((7.0, 17.0, 3.0), (9.0, 18.5, 16.5), 'qm_tr'))
    es.append(_box((7.25, 17.5, 8.5), (8.75, 20.5, 17.5), 'qm_bl'))
    es.append(_box((7.5, 20.0, 11.0), (8.5, 21.5, 19.5), 'fb', light=15))
    # Back X-emblem plate
    es.append(_box((4.5, 8.0, 15.8), (11.5, 14.5, 16.8), 'qm_x', uv=_full_uv()))
    # Forward predatory nose-prow & chin splitter
    es.append(_box((4.5, 4.5, -4.0), (11.5, 7.0, -0.5), 'qm_bl2'))
    es.append(_box((5.5, 5.0, -6.0), (10.5, 6.5, -3.5), 'qm_st'))
    es.append(_box((6.5, 5.5, -7.0), (9.5, 6.5, -5.5), 'qm_tr'))
    # Glowing cheek air-intake grilles on the prow
    es.append(_box((3.75, 5.25, -3.5), (4.75, 6.5, -0.75), 'fb', light=15))
    es.append(_box((11.25, 5.25, -3.5), (12.25, 6.5, -0.75), 'fb', light=15))

    # Recessed Twin-Heart Chest Reactor (front -Z, framed in crisp dark-steel + trim)
    es.append(_box((3.5, 7.0, -2.25), (12.5, 8.0, -0.5), 'qm_dk'))
    es.append(_box((3.5, 12.25, -2.25), (12.5, 13.25, -0.5), 'qm_dk'))
    es.append(_box((3.5, 8.0, -2.25), (4.5, 12.25, -0.5), 'qm_dk'))
    es.append(_box((11.5, 8.0, -2.25), (12.5, 12.25, -0.5), 'qm_dk'))
    # Trim collar accent over the chest furnace
    es.append(_box((4.0, 13.0, -2.5), (12.0, 13.75, -1.0), 'qm_tr'))
    # Glowing dual conduit backplate inside the furnace
    es.append(_box((4.5, 8.0, -1.25), (11.5, 12.25, -0.5), 'fm', light=14))
    # Twin cubic hearts side-by-side: left = Soul-Cyan, right = Molten-Orange
    es.append(_box((5.0, 8.75, -2.6), (7.5, 11.5, -1.0), 'fb', light=15, uv=_full_uv()))
    es.append(_box((8.5, 8.75, -2.6), (11.0, 11.5, -1.0), 'fo', light=15, uv=_full_uv()))
    # Center divider rib
    es.append(_box((7.5, 8.0, -2.1), (8.5, 12.25, -1.1), 'qm_dk'))

    # Side flank intake louvres + glowing plasma slots
    for s in (-1, 1):
        x0 = 0.0 if s < 0 else 15.0
        es.append(_box((x0, 8.0, 1.5), (x0 + 1.0, 11.0, 5.5), 'qm_dk'))
        es.append(_box((x0 + (0.0 if s < 0 else 0.25), 8.75, 2.25), (x0 + (0.75 if s < 0 else 1.0), 10.25, 4.75), 'fb', light=14))
        es.append(_box((x0, 8.0, 7.5), (x0 + 1.0, 11.0, 11.5), 'qm_dk'))
        es.append(_box((x0 + (0.0 if s < 0 else 0.25), 8.75, 8.25), (x0 + (0.75 if s < 0 else 1.0), 10.25, 10.75), 'fo', light=14))

    # Twin Chunky Swept-Back Minecraft Thruster Pods + Elytra-Style Stabilizer Fins
    for s in (-1, 1):
        # Solid shoulder pylon mount connecting directly into the upper hull (zero floating gaps!)
        px0, px1 = (-2.0, 2.5) if s < 0 else (13.5, 18.0)
        es.append(_box((px0, 12.5, 5.0), (px1, 16.5, 14.5), 'qm_bl'))
        es.append(_box((px0, 16.0, 5.5), (px1, 17.5, 14.0), 'qm_st'))
        es.append(_box((px0 + (0.5 if s < 0 else 0.0), 17.25, 6.0), (px1 - (0.0 if s < 0 else 0.5), 18.0, 13.5), 'qm_tr'))
        # Front intake glow scoop
        ix0, ix1 = (-1.5, 1.5) if s < 0 else (14.5, 17.5)
        es.append(_box((ix0, 13.25, 4.25), (ix1, 15.75, 5.25), 'qm_dk'))
        es.append(_box((ix0 + 0.5, 13.75, 4.0), (ix1 - 0.5, 15.25, 4.5), 'fb', light=15))
        # Swept blocky stabilizer wing (2 crisp integer-stepped tiers, Elytra/jet silhouette)
        w1x0, w1x1 = (-5.5, -1.5) if s < 0 else (17.5, 21.5)
        es.append(_box((w1x0, 14.0, 8.5), (w1x1, 16.5, 16.5), 'qm_bl2'))
        es.append(_box((w1x0, 16.25, 9.0), (w1x1, 17.25, 16.0), 'qm_tr'))
        es.append(_box((w1x0 + 0.5, 14.5, 15.5), (w1x1 - 0.5, 16.0, 18.0), 'fb', light=15))
        w2x0, w2x1 = (-8.5, -5.0) if s < 0 else (21.0, 24.5)
        es.append(_box((w2x0, 15.5, 12.0), (w2x1, 17.5, 20.5), 'qm_st'))
        es.append(_box((w2x0, 17.25, 12.5), (w2x1, 18.25, 20.0), 'qm_tr'))
        es.append(_box((w2x0 + 0.5, 16.0, 19.5), (w2x1 - 0.5, 17.0, 23.0), 'fo', light=15))
        # Square Minecraft thruster exhaust bell + twin-tone plasma plume (facing straight back +Z)
        nx0, nx1 = (-1.5, 2.0) if s < 0 else (14.0, 17.5)
        es.append(_box((nx0, 12.75, 14.5), (nx1, 16.25, 18.5), 'qm_dk'))
        es.append(_box((nx0 - 0.25, 12.5, 17.5), (nx1 + 0.25, 16.5, 19.0), 'qm_st2'))
        es.append(_box((nx0 + 0.5, 13.25, 18.75), (nx1 - 0.5, 15.75, 22.0), 'fo', light=15))
        es.append(_box((nx0 + 1.0, 13.75, 21.75), (nx1 - 1.0, 15.25, 25.5), 'fb', light=15))

    # Lower twin rear booster pods tucked neatly under the spine
    for x0 in (3.0, 10.0):
        es.append(_box((x0, 6.5, 15.5), (x0 + 3.0, 9.5, 18.5), 'qm_dk'))
        es.append(_box((x0 + 0.5, 7.0, 18.25), (x0 + 2.5, 9.0, 21.0), 'fo', light=15))
        es.append(_box((x0 + 0.85, 7.35, 20.75), (x0 + 2.15, 8.65, 23.5), 'fb', light=15))
    return es


def _upgrade_head(base_els):
    """Keeps Axiom's exact X-visor head & ore faces, adds blocky swept speed crest + cheek intakes."""
    es = copy.deepcopy(base_els)
    # Sleek forward brow visor hood
    es.append(_box((1.5, 12.5, 1.0), (14.5, 14.0, 4.0), 'qm_bl'))
    es.append(_box((5.5, 13.5, 0.5), (10.5, 15.0, 4.5), 'qm_tr'))
    # Swept-back blocky central aero crest fin
    es.append(_box((7.0, 14.5, 2.5), (9.0, 16.5, 10.5), 'qm_st'))
    es.append(_box((7.25, 16.25, 4.5), (8.75, 17.5, 12.5), 'qm_tr'))
    es.append(_box((7.5, 16.75, 9.5), (8.5, 17.75, 14.0), 'fb', light=15))
    # Blocky side cheek aero-fins + cyan intake glow strips
    for s in (-1, 1):
        x0, x1 = (0.0, 1.5) if s < 0 else (14.5, 16.0)
        es.append(_box((x0, 4.0, 3.0), (x1, 11.5, 9.5), 'qm_bl2'))
        es.append(_box((x0 + (0.0 if s < 0 else 0.5), 5.5, 2.5), (x1 - (0.5 if s < 0 else 0.0), 10.0, 3.5), 'fb', light=15))
        # Swept ear stabilizer
        ex0, ex1 = (-0.75, 1.0) if s < 0 else (15.0, 16.75)
        es.append(_box((ex0, 9.0, 6.0), (ex1, 12.5, 12.0), 'qm_tr'))
    # Subtle hot-orange chin core vent
    es.append(_box((4.5, 1.25, 2.25), (11.5, 2.25, 4.0), 'fo', light=14))
    return es


def _build_core(flat=False):
    """Dual-tone twin-heart dorsal spire (or flush glowing deck core when ridden/flying)."""
    if flat:
        return [
            _box((5.5, 9.25, 5.5), (10.5, 10.5, 10.5), 'qm_dk'),
            _box((6.25, 9.75, 6.25), (8.0, 10.75, 9.75), 'fb', light=15),
            _box((8.0, 9.75, 6.25), (9.75, 10.75, 9.75), 'fo', light=15),
        ]
    return [
        _box((5.5, 8.5, 5.5), (10.5, 10.0, 10.5), 'qm_tr'),
        _box((6.25, 10.0, 6.25), (8.0, 15.0, 9.75), 'fb', light=15, uv=_full_uv()),
        _box((8.0, 10.0, 6.25), (9.75, 15.0, 9.75), 'fo', light=15, uv=_full_uv()),
        _box((7.0, 14.75, 7.0), (9.0, 17.25, 9.0), 'fb', light=15),
    ]


def _upgrade_leg(base_els):
    """Adds blocky speed fairing + glowing plasma conduit onto Axiom's upper leg strut."""
    es = copy.deepcopy(base_els)
    lo = [min(e['from'][i] for e in es) for i in range(3)]
    hi = [max(e['to'][i] for e in es) for i in range(3)]
    mid = [(a + b) / 2.0 for a, b in zip(lo, hi)]
    es.append(_box((mid[0] - 1.5, hi[1] - 0.5, mid[2] - 2.0), (mid[0] + 1.5, hi[1] + 1.25, mid[2] + 2.0), 'qm_tr'))
    es.append(_box((mid[0] - 0.6, hi[1] + 0.5, mid[2] - 1.25), (mid[0] + 0.6, hi[1] + 1.5, mid[2] + 1.25), 'fb', light=14))
    return es


def _upgrade_shin(base_els):
    """Adds sharp blocky knee fin, heel thruster pod, and glowing speed-sole trim on exact shin joints."""
    es = copy.deepcopy(base_els)
    lo = [min(e['from'][i] for e in es) for i in range(3)]
    hi = [max(e['to'][i] for e in es) for i in range(3)]
    mid = [(a + b) / 2.0 for a, b in zip(lo, hi)]
    # Forward knee speed blade
    es.append(_box((mid[0] - 1.25, hi[1] - 3.5, lo[2] - 1.5), (mid[0] + 1.25, hi[1] + 2.0, lo[2] + 1.0), 'qm_tr'))
    es.append(_box((mid[0] - 0.6, hi[1] - 2.0, lo[2] - 1.75), (mid[0] + 0.6, hi[1] + 1.0, lo[2] - 0.75), 'fb', light=15))
    # Rear heel thruster pod + orange/cyan exhaust flare
    es.append(_box((mid[0] - 1.5, lo[1] + 1.5, hi[2] - 1.0), (mid[0] + 1.5, lo[1] + 6.5, hi[2] + 1.75), 'qm_dk'))
    es.append(_box((mid[0] - 1.0, lo[1] + 2.0, hi[2] + 1.5), (mid[0] + 1.0, lo[1] + 4.5, hi[2] + 3.0), 'fo', light=15))
    es.append(_box((mid[0] - 0.6, lo[1] + 2.5, hi[2] + 2.75), (mid[0] + 0.6, lo[1] + 4.0, hi[2] + 4.25), 'fb', light=15))
    # Glowing foot sole energy trim
    es.append(_box((lo[0] + 0.75, lo[1] - 0.1, lo[2] + 0.75), (hi[0] - 0.75, lo[1] + 0.9, hi[2] - 0.75), 'fo', light=14))
    return es


def _upgrade_jet_shin(base_els):
    """Crisp blocky Wraithfire flight thruster bell with two-stage orange->cyan plasma plume."""
    es = copy.deepcopy(base_els)
    lo = [min(e['from'][i] for e in es) for i in range(3)]
    hi = [max(e['to'][i] for e in es) for i in range(3)]
    mid = [(a + b) / 2.0 for a, b in zip(lo, hi)]
    # Square armored shroud ring around the thruster bell
    y_bell = max(-10.0, lo[1] + 4.0)
    es.append(_box((mid[0] - 3.5, y_bell, mid[2] - 3.5), (mid[0] + 3.5, y_bell + 2.0, mid[2] + 3.5), 'qm_tr'))
    # Crisp stepped two-stage plasma exhaust plume strictly inside [-15.95, 31.95]
    y_hi = max(-13.8, lo[1] + 1.2)
    y_mid = max(-14.9, lo[1] - 0.6)
    y_lo = max(-15.9, lo[1] - 2.0)
    es.append(_box((mid[0] - 2.0, y_mid, mid[2] - 2.0), (mid[0] + 2.0, y_hi, mid[2] + 2.0), 'fo', light=15))
    es.append(_box((mid[0] - 1.25, y_lo, mid[2] - 1.25), (mid[0] + 1.25, y_mid + 0.25, mid[2] + 1.25), 'fb', light=15))
    return es


def _upgrade_barrel(base_els):
    """Crisp blocky twin-rail plasma accelerator prongs on Axiom's rotary barrels."""
    es = copy.deepcopy(base_els)
    lo = [min(e['from'][i] for e in es) for i in range(3)]
    hi = [max(e['to'][i] for e in es) for i in range(3)]
    mid = [(a + b) / 2.0 for a, b in zip(lo, hi)]
    z = lo[2]
    for dx, dy in ((0.0, 2.25), (-2.0, -1.5), (2.0, -1.5)):
        cx, cy = mid[0] + dx, mid[1] + dy
        es.append(_box((cx - 0.65, cy - 0.65, z - 4.0), (cx + 0.65, cy + 0.65, z + 1.5), 'qm_dk'))
        es.append(_box((cx - 0.4, cy - 0.4, z - 5.25), (cx + 0.4, cy + 0.4, z - 3.5), 'fb', light=15))
    es.append(_box((mid[0] - 0.85, mid[1] - 0.85, z - 1.5), (mid[0] + 0.85, mid[1] + 0.85, z + 0.75), 'fo', light=15))
    return es


# ============================================================================ main apply()
def _collect_skin_textures(models_dir, skin):
    """Reads all qm_* textures for a given skin suffix (preserving exact atlas sheet path!)."""
    tx = {}
    for p in ('body', 'head', 'core', 'legfr', 'shinfr', 'gunr', 'barr', 'flar', 'beam'):
        fp = os.path.join(models_dir, f'qm_{p}{skin}.json')
        if os.path.exists(fp):
            d = json.load(open(fp))
            tx.update(d.get('textures', {}))
    return tx


def _atlas_prefix(tx):
    """Matches the atlas sheet already used by qm_* models (bm:item/b/ post-atlas_fit, bm:block/ pre-atlas_fit)."""
    for v in tx.values():
        if isinstance(v, str) and v.startswith('bm:item/b/'):
            return 'bm:item/b/'
    return 'bm:block/'


def _write_model(models_dir, items_dir, name, textures, display, elements):
    used = {f['texture'][1:] for e in elements for f in e['faces'].values() if f['texture'].startswith('#')}
    t = {k: textures[k] for k in sorted(used) if k in textures}
    t['particle'] = textures.get('particle', next(iter(t.values()), 'bm:block/axf_fb'))
    out = {'textures': t, 'elements': elements}
    if display:
        out['display'] = display
    json.dump(out, open(os.path.join(models_dir, f'{name}.json'), 'w'), separators=(',', ':'))
    json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}},
              open(os.path.join(items_dir, f'{name}.json'), 'w'), separators=(',', ':'))


def apply(rp):
    TB = os.path.join(rp, 'assets/bm/textures/block')
    TI = os.path.join(rp, 'assets/bm/textures/item/b')
    M = os.path.join(rp, 'assets/bm/models/item')
    I = os.path.join(rp, 'assets/bm/items')
    os.makedirs(TB, exist_ok=True)
    os.makedirs(M, exist_ok=True)
    os.makedirs(I, exist_ok=True)

    # Detect whether this RP already ran atlas_fit (item/b/) or is pre-atlas_fit (block/)
    sample_tx = _collect_skin_textures(M, '')
    pfx = _atlas_prefix(sample_tx)
    tex_targets = [TB] + ([TI] if pfx == 'bm:item/b/' else [])

    # Generate crisp Minecraft pixel-art reactor textures + beam + ground crack
    for td in tex_targets:
        _make_core_tex(os.path.join(td, 'axf_fb.png'), ('#0e48b8', '#2288ff', '#6ae0ff', '#eefeff'), 31)
        _make_core_tex(os.path.join(td, 'axf_fo.png'), ('#a83208', '#ee6a14', '#ffaa38', '#fff6cc'), 47)
        _make_conduit_tex(os.path.join(td, 'axf_fm.png'))
    _make_laser_texs(TB)
    _make_crack_tex(TB)
    if pfx == 'bm:item/b/':
        _make_laser_texs(TI)
        _make_crack_tex(TI)

    fire_tx = {'fb': f'{pfx}axf_fb', 'fo': f'{pfx}axf_fo', 'fm': f'{pfx}axf_fm'}

    # Preserve any existing pre-8.0j qw_* / qw_j* models under qwo_* / qwo_j* for admin testing toggle
    preserved = 0
    for fp in sorted(glob.glob(os.path.join(M, 'qw_*.json'))):
        bn = os.path.basename(fp)[:-5]
        if any(bn.endswith(s) for s in SKINS[1:]):
            continue
        old_nm = 'qwo_' + bn[3:]
        old_mp = os.path.join(M, f'{old_nm}.json')
        if not os.path.exists(old_mp):
            with open(fp, 'r') as src, open(old_mp, 'w') as dst:
                dst.write(src.read())
            json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{old_nm}'}},
                      open(os.path.join(I, f'{old_nm}.json'), 'w'), separators=(',', ':'))
            preserved += 1

    body_els = _build_body()
    core_els = _build_core(flat=False)
    jcore_els = _build_core(flat=True)

    # Precompute skin-independent geometry upgrades from base qm_* and qj_*
    parts = ('body', 'core', 'legfr', 'legfl', 'legbr', 'legbl', 'shinfr', 'shinfl', 'shinbr', 'shinbl',
             'gunr', 'gunl', 'barr', 'barl', 'flar', 'flal', 'beam')
    built = {'body': body_els, 'core': core_els}
    for p in parts:
        if p in built:
            continue
        fp = os.path.join(M, f'qm_{p}.json')
        if not os.path.exists(fp):
            continue
        base_els = json.load(open(fp))['elements']
        if p.startswith('leg'):
            built[p] = _upgrade_leg(base_els)
        elif p.startswith('shin'):
            built[p] = _upgrade_shin(base_els)
        elif p in ('barr', 'barl'):
            built[p] = _upgrade_barrel(base_els)
        else:
            built[p] = copy.deepcopy(base_els)

    jbuilt = {'core': jcore_els}
    for p in ('shinfr', 'shinfl', 'shinbr', 'shinbl'):
        fp = os.path.join(M, f'qj_{p}.json')
        if os.path.exists(fp):
            jbuilt[p] = _upgrade_jet_shin(json.load(open(fp))['elements'])

    # Emit ALL 11 skins (Blue Steel, Platings c1..c6, Shiny c7, Rust, Dread, Vorn) for every part & head face!
    n = 0
    for s in SKINS:
        tx_all = _collect_skin_textures(M, s)
        if not tx_all:
            continue
        tx_all.update(fire_tx)
        body_fp = os.path.join(M, f'qm_body{s}.json')
        disp = json.load(open(body_fp)).get('display') if os.path.exists(body_fp) else None

        for p, els in built.items():
            part_fp = os.path.join(M, f'qm_{p}{s}.json')
            ptx = dict(tx_all)
            if os.path.exists(part_fp):
                ptx.update(json.load(open(part_fp)).get('textures', {}))
            ptx.update(fire_tx)
            pdisp = json.load(open(part_fp)).get('display', disp) if os.path.exists(part_fp) else disp
            _write_model(M, I, f'qw_{p}{s}', ptx, pdisp, els)
            n += 1

        # Flying jet parts: qw_jshinfr<skin>, qw_jcore<skin>, etc.
        for p, els in jbuilt.items():
            jfp = os.path.join(M, f'qj_{p}{s}.json')
            ptx = dict(tx_all)
            if os.path.exists(jfp):
                ptx.update(json.load(open(jfp)).get('textures', {}))
            ptx.update(fire_tx)
            pdisp = json.load(open(jfp)).get('display', disp) if os.path.exists(jfp) else disp
            _write_model(M, I, f'qw_j{p}{s}', ptx, pdisp, els)
            n += 1

        # Head + every face mood & ore eye variant for this skin!
        for fp in sorted(glob.glob(os.path.join(M, f'qm_head*{s}.json'))):
            bn = os.path.basename(fp)[:-5]
            base_no_skin, got_skin = _strip_skin(bn)
            if got_skin != s:
                continue
            head_data = json.load(open(fp))
            ptx = dict(tx_all)
            ptx.update(head_data.get('textures', {}))
            ptx.update(fire_tx)
            h_els = _upgrade_head(head_data['elements'])
            nm = 'qw_' + bn[3:]
            _write_model(M, I, nm, ptx, head_data.get('display', disp), h_els)
            n += 1

    # Laser beam & ground crack models (unchanged contract for AxiomFire)
    def tube(w, t):
        a, b = 8 - w, 8 + w
        f = lambda uv, rot=0: {'uv': uv, 'texture': '#' + t, **({'rotation': rot} if rot else {})}
        return {'from': [a, a, 0], 'to': [b, b, 16], 'light_emission': 15, 'shade': False,
                'faces': {'up': f([0, 0, 16, 16]), 'down': f([0, 16, 16, 0]), 'east': f([0, 16, 16, 0], 90),
                          'west': f([0, 0, 16, 16], 90), 'north': f([0, 0, 16, 2]), 'south': f([0, 14, 16, 16])}}

    json.dump({'textures': {'a': f'{pfx}axf_l0', 'b': f'{pfx}axf_l1', 'c': f'{pfx}axf_l2', 'particle': f'{pfx}axf_l0'},
               'elements': [tube(3, 'a'), tube(5.4, 'b'), tube(8, 'c')]}, open(os.path.join(M, 'axf_laser.json'), 'w'))
    json.dump({'textures': {'a': f'{pfx}axf_crack', 'particle': f'{pfx}axf_crack'},
               'elements': [{'from': [0, 8, 0], 'to': [16, 8, 16], 'light_emission': 15, 'shade': False,
                             'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#a'},
                                       'down': {'uv': [0, 0, 16, 16], 'texture': '#a'}}}]},
              open(os.path.join(M, 'axf_crack.json'), 'w'))
    for q in ('axf_laser', 'axf_crack'):
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{q}'}}, open(os.path.join(I, f'{q}.json'), 'w'))

    # Boat propeller split (8.0b compatibility)
    for f in glob.glob(os.path.join(M, 'qj_drill_boat*.json')):
        j = json.load(open(f))
        q = os.path.basename(f)[:-5].replace('qj_drill_boat', 'qj_screw')
        if j.get('split'):
            continue
        sc, j['elements'], j['split'] = j['elements'][-6:], j['elements'][:-6], True
        k = copy.deepcopy(j)
        k.pop('split')
        c = [(min(e['from'][i] for e in sc[4:]) + max(e['to'][i] for e in sc[4:])) / 2 for i in range(3)]
        for e in sc:
            for v in (e['from'], e['to'], *([e['rotation']['origin']] if 'origin' in e.get('rotation', {}) else [])):
                for i in range(3):
                    v[i] = round(v[i] + 8 - c[i], 3)
        k['elements'] = sc
        json.dump(k, open(os.path.join(M, f'{q}.json'), 'w'), separators=(',', ':'))
        json.dump(j, open(f, 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{q}'}}, open(os.path.join(I, f'{q}.json'), 'w'))

    print(f'axiom4_art: {n} blocky speed wraithfire models across {len(SKINS)} skins ({preserved} legacy qwo_ preserved)')


if __name__ == '__main__':
    apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'))
