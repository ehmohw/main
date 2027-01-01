"""8.1j: WORLD'S END COMPLETE ART OVERHAUL + 2D PIXEL SPRITES (pure stdlib PNG + blocky Minecraft models).

Generates:
  1. World's End — towering (~2.75 blocks tall, ~3.5-block wingspan) 7-part articulated rig with
     GENUINELY DISTINCT 3D GEOMETRY across its 3 dynamic alignment aspects:
       - Divine   (div, sh, c1, c2, c4): Regal platinum-alabaster & sun-gold seraphic chronometer,
         5-point radiant crown, luminous sapphire-gold clock visor, 12-tooth golden astrolabe halo,
         3-tier feathered angelic wings, Celestial Sun-Pendulum Halberd & Golden Astral Hourglass.
       - Dreadful (drd, c3): Towering horned obsidian & cracked-crimson void chronometer,
         tall curved dread horns, glowing crimson cracked clock visor, fractured spiked eclipse halo,
         jagged skeletal shadow-blade wings, Crimson Dread Chrono-Scythe & Void Hourglass.
       - Twilight (twi): Iconic asymmetric half-and-half split — right half Divine (angelic wing,
         gold crown fin, diamond eye), left half Dreadful (jagged blade wing, dread horn, crimson eye).
     CRITICAL: Every single face of every element declares explicit `"uv": [0, 0, 16, 16]` so ZERO
     elements outside [0, 16] ever bleed into neighboring Minecraft atlas textures!
     CRITICAL: Front face is `north` (-Z), right side is model `+X`, left side is model `-X`
     (matching Minecraft's `ItemDisplayContext.FIXED` 180-deg Y transform!).
  2. Crisp 16x16 flat 2D pixel-art item sprites (`minecraft:item/generated`):
       - holy_essence (radiant golden-white essence teardrop matching shadow_essence & dread_essence)
       - worlds_end_clock (ornate celestial pocket chronometer)
  3. Collectibles & effects:
       - we_figurine, worlds_end_doll, worlds_end_gdoll, we_forge_orb
       - axf_hbolt, axf_hrune, dsh_sink_ring, vel_beacon_ring
  4. Updated 16x16 GUI head portrait PNG (`assets/bmcompanion/textures/gui/heads/worldsend.png`).
"""
import json, math, os, random, struct, zlib

DIRS = ('north', 'south', 'east', 'west', 'up', 'down')
FULL_UV = [0, 0, 16, 16]

# 8 palettes: (primary_armor, trim_metal, crystal_core, dark_accent, alien_vorn, visor_glow, wing_tip)
PALETTES = {
    'div': ('#e8eff7', '#f5c84c', '#5ceeff', '#1c2440', '#42e88a', '#98f6ff', '#ffffff'),
    'twi': ('#e4ebf4', '#f0c044', '#5ceeff', '#140b1e', '#40e88c', '#ff2850', '#ff244e'),
    'drd': ('#1a1024', '#b08434', '#ff2048', '#0a0510', '#38e86c', '#ff2c54', '#a41034'),
    'sh':  ('#1a2252', '#ffe082', '#7ef8ff', '#0c102e', '#64ffca', '#fff8d8', '#b8d4ff'),
    'c1':  ('#263d82', '#f8cc48', '#68f4ff', '#131b38', '#52f08a', '#ffe888', '#ffe478'),
    'c2':  ('#edf3fa', '#b8d4f4', '#64d4ff', '#26384e', '#58f0b8', '#dcf6ff', '#a0dcff'),
    'c3':  ('#1d1522', '#ec7c2c', '#ff3c4c', '#0b0810', '#4ee874', '#ffb44c', '#d0303c'),
    'c4':  ('#ae6a40', '#dca24c', '#56e6cc', '#283834', '#58f0a4', '#8cffde', '#64d0b0'),
}


def _hex(c):
    c = c.lstrip('#')
    return int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16)


def _mix(a, b, t):
    t = max(0.0, min(1.0, t))
    ra, ga, ba = _hex(a) if isinstance(a, str) else a[:3]
    rb, gb, bb = _hex(b) if isinstance(b, str) else b[:3]
    return int(ra + (rb - ra) * t), int(ga + (gb - ga) * t), int(ba + (bb - ba) * t)


def _save_png(path, w, h, rows):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for px in rows[y]:
            if isinstance(px, str):
                r, g, b = _hex(px); a = 255
            else:
                r, g, b, a = px
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))),
                        max(0, min(255, int(b))), max(0, min(255, int(a)))))

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)

    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b'')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(png)


def _atlas_prefix(rp):
    if os.path.isdir(os.path.join(rp, 'assets', 'bm', 'textures', 'item', 'b')):
        return 'item/b/'
    return 'block/'


# ============================================================================ 16x16 BLOCKY TEXTURES
def _tex_plate(path, base, accent, dark, seed):
    rng = random.Random(seed)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                col = _mix(base, '#0a0a14', 0.44)
            elif edge == 1:
                col = _mix(base, '#ffffff', 0.22) if (x < 8 or y < 8) else _mix(base, dark, 0.22)
            elif y in (4, 11) and 3 <= x <= 12:
                col = _mix(base, accent, 0.34)
            elif x in (3, 12) and y in (3, 12):
                col = _mix(accent, '#ffffff', 0.28)
            else:
                n = (rng.random() - 0.5) * 0.14
                col = _mix(base, '#ffffff', n) if n > 0 else _mix(base, '#06060e', -n)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_trim(path, gold, dark, seed):
    rng = random.Random(seed)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                col = _mix(gold, '#1a1004', 0.50)
            elif edge == 1 and (x <= 1 or y <= 1):
                col = _mix(gold, '#fffce0', 0.42)
            elif (x + y) % 5 == 0 and 2 <= x <= 13 and 2 <= y <= 13:
                col = _mix(gold, '#fffce0', 0.30)
            else:
                n = (rng.random() - 0.5) * 0.15
                col = _mix(gold, '#ffffff', n) if n > 0 else _mix(gold, '#1e1204', -n)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_crystal(path, core, glow, alien, seed):
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            md = dx + dy
            if min(x, y, 15 - x, 15 - y) == 0:
                col = _mix(core, '#08121e', 0.48)
            elif md <= 2.5:
                col = _mix(glow, '#ffffff', 0.65)
            elif md <= 5.5:
                col = _mix(core, '#ffffff', 0.35 if (x ^ y) & 1 else 0.12)
            elif (x in (2, 13) and y in (7, 8)) or (y in (2, 13) and x in (7, 8)):
                col = _mix(alien, '#ffffff', 0.25)
            else:
                col = _mix(core, '#0c1828', 0.24 if (x + y) % 2 == 0 else 0.10)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_clock_visor(path, dark, gold, glow, alien, mode='div'):
    """High-contrast 16x16 mythological clock-visor faceplate (serene celestial / furious dread / split twilight)."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                col = _mix(gold, '#140e06', 0.52)
            elif edge == 1:
                card = x in (7, 8) or y in (7, 8)
                col = _mix(gold, '#fffbe0', 0.52) if card else _mix(gold, '#3a2810', 0.30)
            else:
                if mode == 'twi':
                    # On NORTH face (-Z): x < 8 is character's RIGHT (Divine), x >= 8 is character's LEFT (Dreadful)
                    is_dread = (x >= 8)
                    bg = '#110618' if is_dread else '#15244c'
                    if x in (7, 8) and y in (2, 13):
                        col = _mix(gold, '#fff6c8', 0.5)
                    elif x in (7, 8) and y in (4, 5, 10, 11):
                        col = _mix(gold, '#281c10', 0.35)
                    elif (3 <= x <= 5 and 7 <= y <= 8) or (x == 4 and y == 6):
                        # Divine serene glowing diamond eye
                        col = _mix('#68f4ff', '#ffffff', 0.65 if (x == 4 and y == 7) else 0.2)
                    elif (10 <= x <= 12 and 7 <= y <= 8) or (x == 12 and y == 6):
                        # Dread furious slanting crimson eye
                        col = _mix('#ff244e', '#ffe0e4', 0.65 if (x == 11 and y == 7) else 0.2)
                    elif (x, y) in ((3, 3), (3, 12)):
                        col = _mix(gold, '#ffffff', 0.35)
                    elif (x, y) in ((12, 3), (12, 12)):
                        col = _mix(alien, '#ffffff', 0.30)
                    else:
                        col = _mix(bg, '#04020a', 0.25 if (x + y) % 2 == 0 else 0.05)
                elif mode == 'drd':
                    # Menacing slanting crimson eyes + subtle cardinal ticks + eerie Vorn fracture marks
                    left_eye  = (3 <= x <= 5 and 7 <= y <= 8) or (x == 3 and y == 6)
                    right_eye = (10 <= x <= 12 and 7 <= y <= 8) or (x == 12 and y == 6)
                    if left_eye or right_eye:
                        core = (x in (4, 11) and y == 7)
                        col = _mix('#ff2048', '#fff0f4', 0.72 if core else 0.20)
                    elif (x in (7, 8) and y in (2, 3, 12, 13)) or (y in (7, 8) and x in (2, 13)):
                        col = _mix('#ff244e', '#380814', 0.35)
                    elif (x, y) in ((3, 11), (4, 12), (12, 4), (11, 3)):
                        col = _mix(alien, '#e0fff0', 0.30)
                    elif y == 11 and x in (6, 9):
                        col = _mix('#ff2048', '#20040c', 0.45)
                    else:
                        col = _mix('#100516', '#040108', 0.28 if (x + y) % 2 == 0 else 0.06)
                else:
                    # Serene regal celestial dial: glowing arched diamond eyes + subtle cardinal clock markers
                    left_eye  = (3 <= x <= 5 and 7 <= y <= 8) or (x == 4 and y == 6)
                    right_eye = (10 <= x <= 12 and 7 <= y <= 8) or (x == 11 and y == 6)
                    if left_eye or right_eye:
                        core = (x in (4, 11) and y == 7)
                        col = _mix(glow, '#ffffff', 0.75 if core else 0.22)
                    elif (x in (7, 8) and y in (2, 3, 12, 13)) or (y in (7, 8) and x in (2, 13)):
                        col = _mix(gold, '#fffbe0', 0.45)
                    elif (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
                        col = _mix(alien, '#ffffff', 0.32)
                    elif y == 4 and x in (7, 8):
                        col = _mix(glow, '#ffffff', 0.5)
                    else:
                        col = _mix(dark, '#090e22', 0.22 if (x + y) % 2 == 0 else 0.04)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_vorn_inlay(path, dark, alien, crystal):
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                col = _mix(dark, '#04060a', 0.52)
            elif (x in (7, 8) and 2 <= y <= 13) or (y in (7, 8) and 4 <= x <= 11):
                col = _mix(alien, '#e8fff4', 0.35 if (x + y) % 2 == 0 else 0.05)
            elif (x in (3, 12) and y in (3, 12)):
                col = _hex(crystal)
            else:
                col = _mix(dark, '#142026', 0.22 if (x ^ y) & 1 else 0.08)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_dread_shadow(path, dark, tip, seed):
    rng = random.Random(seed)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            vein = ((x * 3 + y * 5) % 15 == 0) and (2 <= x <= 13 and 2 <= y <= 13)
            if vein:
                col = _mix(tip, '#ff6484', 0.40)
            elif min(x, y, 15 - x, 15 - y) == 0:
                col = _mix(dark, '#000000', 0.55)
            else:
                col = _mix(dark, '#261436', rng.random() * 0.16)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_wing(path, base, trim, tip, alien, crimson_mode=False):
    if crimson_mode:
        # Pure blazing crimson dread-energy crystal for Twilight's dread half!
        _tex_crystal(path, '#e81c44', '#ff708c', alien, 619)
        return
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                col = _mix(base, '#10101e', 0.42)
            elif y <= 2:
                col = _mix(trim, '#fffce0', 0.30 if x % 2 == 0 else 0.05)
            elif y >= 13:
                col = _mix(tip, '#ffffff', 0.25 if (x + y) % 2 == 0 else 0.0)
            elif x % 4 == 0 and 3 <= y <= 12:
                col = _mix(base, trim, 0.28)
            elif y == 6 and x in (6, 9):
                col = _mix(alien, '#ffffff', 0.22)
            else:
                col = _mix(base, '#ffffff', 0.08 if (x + y) % 2 == 0 else 0.0)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


# ============================================================================ MODEL HELPERS (EXPLICIT UVS ALWAYS!)
def _box(f, t, tex, rot=None, faces=None):
    """Every face gets explicit [0, 0, 16, 16] UVs so boxes outside [0, 16] NEVER bleed across the atlas."""
    f = [round(max(-15.95, min(31.95, v)), 3) for v in f]
    t = [round(max(-15.95, min(31.95, v)), 3) for v in t]
    fmap = {}
    for d in DIRS:
        tx = faces[d] if (faces and d in faces) else tex
        fmap[d] = {'texture': f'#{tx}', 'uv': FULL_UV}
    el = {'from': f, 'to': t, 'faces': fmap}
    if rot:
        el['rotation'] = rot
    return el


def _write_item_and_model(rp, name, textures, elements, display=None):
    model_path = os.path.join(rp, 'assets', 'bm', 'models', 'item', f'{name}.json')
    item_path = os.path.join(rp, 'assets', 'bm', 'items', f'{name}.json')
    os.makedirs(os.path.dirname(model_path), exist_ok=True)
    os.makedirs(os.path.dirname(item_path), exist_ok=True)
    md = {'textures': textures, 'elements': elements}
    if display:
        md['display'] = display
    with open(model_path, 'w', encoding='utf-8') as f:
        json.dump(md, f, separators=(',', ':'))
    with open(item_path, 'w', encoding='utf-8') as f:
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, f, separators=(',', ':'))


def _write_flat_item(rp, name):
    """Standard 2D Minecraft flat pixel-art sprite (minecraft:item/generated)."""
    model_path = os.path.join(rp, 'assets', 'bm', 'models', 'item', f'{name}.json')
    item_path = os.path.join(rp, 'assets', 'bm', 'items', f'{name}.json')
    os.makedirs(os.path.dirname(model_path), exist_ok=True)
    os.makedirs(os.path.dirname(item_path), exist_ok=True)
    with open(model_path, 'w', encoding='utf-8') as f:
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'bm:item/{name}'}}, f, separators=(',', ':'))
    with open(item_path, 'w', encoding='utf-8') as f:
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, f, separators=(',', ':'))


def _tex_map(pref, pal):
    return {
        'plate': f'bm:{pref}we_plate_{pal}',
        'trim':  f'bm:{pref}we_trim_{pal}',
        'crys':  f'bm:{pref}we_crys_{pal}',
        'visor': f'bm:{pref}we_visor_{pal}',
        'vorn':  f'bm:{pref}we_vorn_{pal}',
        'dread': f'bm:{pref}we_dread_{pal}',
        'wing':  f'bm:{pref}we_wing_{pal}',
    }


def _aspect_kind(pal):
    if pal in ('drd', 'c3'):
        return 'drd'
    if pal == 'twi':
        return 'twi'
    return 'div'


# ============================================================================ ASPECT-DISTINCT 3D RIG PARTS
# Orientation in ItemDisplayContext.FIXED:
#   Front = -Z (north), Back = +Z (south)
#   Character RIGHT = +X (x > 8), Character LEFT = -X (x < 8)
#   Up = +Y, Down = -Y

def _build_body_els(kind):
    """Heroic broad-shouldered cuirass + glowing hourglass chest core + floating pendulum robe."""
    if kind == 'drd':
        return [
            # Spiked obsidian dread cuirass
            _box([3.2, 4.4, 5.0], [12.8, 14.2, 11.2], 'plate'),
            _box([2.6, 13.0, 4.5], [13.4, 14.8, 11.6], 'trim'),
            _box([4.2, 3.6, 4.7], [11.8, 5.0, 11.4], 'trim'),
            # Glowing crimson rift hourglass core torn across front chest
            _box([6.0, 6.2, 4.1], [10.0, 12.6, 5.2], 'crys'),
            _box([6.8, 8.6, 3.8], [9.2, 10.2, 4.6], 'vorn'),
            _box([4.4, 6.6, 4.5], [5.8, 12.2, 5.4], 'trim'),
            _box([10.2, 6.6, 4.5], [11.6, 12.2, 5.4], 'trim'),
            # Alien Vorn spine ridge on back
            _box([7.0, 5.2, 11.0], [9.0, 13.4, 12.2], 'vorn'),
            # Tall jagged spiked dread pauldrons
            _box([-0.6, 10.4, 4.6], [3.6, 14.6, 11.4], 'plate'),
            _box([12.4, 10.4, 4.6], [16.6, 14.6, 11.4], 'plate'),
            _box([-1.8, 13.8, 6.2], [1.4, 18.8, 9.8], 'crys', {'origin': [0.2, 14.0, 8.0], 'axis': 'z', 'angle': 22.5}),
            _box([14.6, 13.8, 6.2], [17.8, 18.8, 9.8], 'crys', {'origin': [15.8, 14.0, 8.0], 'axis': 'z', 'angle': -22.5}),
            _box([0.2, 14.4, 5.6], [3.2, 16.4, 10.4], 'trim'),
            _box([12.8, 14.4, 5.6], [15.8, 16.4, 10.4], 'trim'),
            # Shredded, jagged hovering void cloak + inverted crimson pendulum
            _box([4.4, -2.0, 5.6], [11.6, 4.2, 10.6], 'dread'),
            _box([3.8, -8.8, 6.0], [6.8, -1.6, 9.8], 'dread'),
            _box([9.2, -8.8, 6.0], [12.2, -1.6, 9.8], 'dread'),
            _box([6.6, -11.6, 6.4], [9.4, -1.6, 9.6], 'dread'),
            # Crimson rift pendulum bob hanging down front
            _box([7.3, -7.4, 4.9], [8.7, 3.8, 5.8], 'trim'),
            _box([6.4, -9.8, 4.6], [9.6, -6.8, 6.1], 'crys'),
            # Jagged rear void tails
            _box([2.8, -9.2, 10.2], [6.2, 6.2, 11.8], 'dread'),
            _box([9.8, -9.2, 10.2], [13.2, 6.2, 11.8], 'dread'),
            _box([3.4, -10.8, 10.4], [5.4, -8.6, 11.6], 'crys'),
            _box([10.6, -10.8, 10.4], [12.6, -8.6, 11.6], 'crys'),
        ]
    if kind == 'twi':
        # Right side (+X, x>=8) = Divine alabaster/gold/diamond; Left side (-X, x<8) = Dreadful obsidian/crimson
        return [
            # Split chest cuirass
            _box([8.0, 4.4, 5.0], [12.8, 14.2, 11.2], 'plate'),
            _box([3.2, 4.4, 5.0], [8.0, 14.2, 11.2], 'dread'),
            _box([2.8, 13.0, 4.6], [13.2, 14.6, 11.5], 'trim'),
            _box([4.2, 3.6, 4.7], [11.8, 5.0, 11.4], 'trim'),
            # Split diamond / crimson hourglass core on front
            _box([8.0, 6.6, 4.1], [10.0, 12.2, 5.2], 'crys'),
            _box([6.0, 6.6, 4.1], [8.0, 12.2, 5.2], 'wing'),
            _box([7.3, 4.8, 4.0], [8.7, 13.4, 5.3], 'trim'),
            _box([7.0, 5.4, 11.0], [9.0, 13.2, 12.1], 'vorn'),
            # Right pauldron (Divine gold-winged) vs Left pauldron (Dread spiked)
            _box([12.2, 10.6, 4.8], [16.2, 14.4, 11.2], 'plate'),
            _box([12.6, 14.0, 5.2], [16.8, 15.6, 10.8], 'trim'),
            _box([14.4, 15.2, 6.0], [16.4, 17.0, 10.0], 'crys'),
            _box([-0.4, 10.4, 4.6], [3.8, 14.6, 11.4], 'dread'),
            _box([-1.6, 13.8, 6.2], [1.6, 18.4, 9.8], 'wing', {'origin': [0.2, 14.0, 8.0], 'axis': 'z', 'angle': 22.5}),
            # Split hovering mantle robe
            _box([8.0, -3.6, 5.5], [11.6, 4.2, 10.5], 'plate'),
            _box([4.4, -3.6, 5.5], [8.0, 4.2, 10.5], 'dread'),
            _box([8.0, -10.2, 6.2], [10.8, -3.2, 9.8], 'plate'),
            _box([5.0, -10.8, 6.2], [8.0, -3.2, 9.8], 'dread'),
            # Center pendulum sash
            _box([7.3, -8.2, 4.9], [8.7, 3.8, 5.8], 'trim'),
            _box([6.6, -10.2, 4.6], [8.0, -7.4, 6.1], 'wing'),
            _box([8.0, -10.2, 4.6], [9.4, -7.4, 6.1], 'crys'),
            # Rear split cloak tails
            _box([9.4, -9.2, 10.2], [12.8, 6.4, 11.6], 'plate'),
            _box([3.2, -9.6, 10.2], [6.6, 6.4, 11.6], 'dread'),
        ]
    # Divine (div, sh, c1, c2, c4)
    return [
        # Regal fluted alabaster & gold cuirass
        _box([3.4, 4.4, 5.0], [12.6, 14.2, 11.0], 'plate'),
        _box([2.8, 13.0, 4.6], [13.2, 14.6, 11.4], 'trim'),
        _box([4.2, 3.6, 4.7], [11.8, 5.0, 11.3], 'trim'),
        # Radiant diamond chest hourglass core framed in gold
        _box([6.2, 6.6, 4.2], [9.8, 12.2, 5.2], 'crys'),
        _box([6.8, 8.8, 3.9], [9.2, 10.0, 4.7], 'trim'),
        _box([4.8, 6.6, 4.6], [6.0, 12.2, 5.3], 'trim'),
        _box([10.0, 6.6, 4.6], [11.2, 12.2, 5.3], 'trim'),
        # Subtle Vorn xenite power inlay on back
        _box([7.0, 6.2, 10.8], [9.0, 12.6, 11.8], 'vorn'),
        # Layered gilded celestial pauldrons
        _box([-0.2, 10.8, 4.8], [3.8, 14.4, 11.2], 'plate'),
        _box([12.2, 10.8, 4.8], [16.2, 14.4, 11.2], 'plate'),
        _box([-0.6, 14.0, 5.2], [3.6, 15.6, 10.8], 'trim'),
        _box([12.4, 14.0, 5.2], [16.6, 15.6, 10.8], 'trim'),
        _box([-0.8, 12.0, 6.0], [0.4, 13.6, 10.0], 'crys'),
        _box([15.6, 12.0, 6.0], [16.8, 13.6, 10.0], 'crys'),
        # Flowing celestial mantle robe tapering cleanly down to hover above ground
        _box([4.4, -3.2, 5.6], [11.6, 4.2, 10.4], 'plate'),
        _box([5.2, -8.8, 6.2], [10.8, -2.8, 9.8], 'dread'),
        _box([6.2, -11.4, 6.8], [9.8, -8.4, 9.2], 'dread'),
        # Front gilded pendulum sash + diamond bob
        _box([7.3, -8.2, 5.0], [8.7, 4.0, 5.8], 'trim'),
        _box([6.6, -10.2, 4.7], [9.4, -7.4, 6.1], 'crys'),
        # Twin sweeping rear swallowtail celestial cloak ribbons
        _box([3.2, -8.4, 10.0], [6.6, 7.0, 11.5], 'plate'),
        _box([9.4, -8.4, 10.0], [12.8, 7.0, 11.5], 'plate'),
        _box([3.6, -9.6, 10.2], [6.2, -8.0, 11.4], 'trim'),
        _box([9.8, -9.6, 10.2], [12.4, -8.0, 11.4], 'trim'),
    ]


def _build_head_els(kind):
    """Centered around (8, 8, 8) for clean neck pivot. Front clock visor faces NORTH (-Z)."""
    if kind == 'drd':
        return [
            # Dark dread helm core with luminous crimson cracked clock visor strictly on NORTH face
            _box([4.2, 4.2, 4.4], [11.8, 11.8, 11.8], 'dread', faces={'north': 'visor'}),
            # Jagged armored cowl sides & top
            _box([3.2, 4.0, 4.6], [4.6, 12.6, 12.4], 'plate'),
            _box([11.4, 4.0, 4.6], [12.8, 12.6, 12.4], 'plate'),
            _box([3.2, 11.6, 3.8], [12.8, 13.2, 12.4], 'plate'),
            _box([3.8, 3.6, 11.4], [12.2, 12.4, 12.8], 'plate'),
            # Jagged iron-gold brow + menacing curved Dread Horns!
            _box([3.4, 12.4, 3.4], [12.6, 13.8, 5.0], 'trim'),
            _box([1.8, 12.6, 5.4], [4.2, 19.4, 8.2], 'dread', {'origin': [3.4, 13.0, 6.8], 'axis': 'z', 'angle': 22.5}),
            _box([11.8, 12.6, 5.4], [14.2, 19.4, 8.2], 'dread', {'origin': [12.6, 13.0, 6.8], 'axis': 'z', 'angle': -22.5}),
            _box([1.0, 17.8, 5.8], [3.2, 21.6, 7.8], 'crys', {'origin': [2.4, 18.0, 6.8], 'axis': 'z', 'angle': 22.5}),
            _box([12.8, 17.8, 5.8], [15.0, 21.6, 7.8], 'crys', {'origin': [13.6, 18.0, 6.8], 'axis': 'z', 'angle': -22.5}),
            # Broken jagged central crimson/Vorn forehead crest
            _box([7.0, 12.6, 3.1], [9.0, 16.4, 4.5], 'crys'),
            _box([5.6, 13.0, 3.6], [7.0, 15.0, 4.6], 'vorn'),
            _box([9.0, 13.0, 3.6], [10.4, 15.0, 4.6], 'vorn'),
        ]
    if kind == 'twi':
        return [
            _box([4.2, 4.2, 4.4], [11.8, 11.8, 11.8], 'dread', faces={'north': 'visor'}),
            # Right side (+X) alabaster-gold hood, Left side (-X) obsidian hood
            _box([11.4, 4.2, 4.6], [12.8, 12.4, 12.2], 'plate'),
            _box([3.2, 4.0, 4.6], [4.6, 12.4, 12.2], 'dread'),
            _box([8.0, 11.6, 3.8], [12.8, 13.2, 12.2], 'plate'),
            _box([3.2, 11.6, 3.8], [8.0, 13.2, 12.2], 'dread'),
            _box([3.8, 3.8, 11.4], [12.2, 12.2, 12.6], 'dread'),
            _box([3.6, 12.4, 3.5], [12.4, 13.8, 5.0], 'trim'),
            # Right (+X): Celestial golden wing-fin; Left (-X): Tall sweeping Dread Horn!
            _box([12.2, 12.6, 5.6], [14.4, 17.6, 8.0], 'trim', {'origin': [12.8, 13.0, 6.8], 'axis': 'z', 'angle': -22.5}),
            _box([13.2, 16.4, 6.0], [15.0, 19.2, 7.6], 'crys', {'origin': [13.8, 16.8, 6.8], 'axis': 'z', 'angle': -22.5}),
            _box([1.6, 12.6, 5.4], [4.0, 19.4, 8.2], 'dread', {'origin': [3.2, 13.0, 6.8], 'axis': 'z', 'angle': 22.5}),
            _box([0.8, 17.8, 5.8], [3.0, 21.4, 7.8], 'wing', {'origin': [2.2, 18.0, 6.8], 'axis': 'z', 'angle': 22.5}),
            # Split central diamond/crimson crest
            _box([8.0, 12.6, 3.1], [9.2, 16.4, 4.5], 'crys'),
            _box([6.8, 12.6, 3.1], [8.0, 16.4, 4.5], 'wing'),
        ]
    # Divine (div, sh, c1, c2, c4)
    return [
        # Sculpted celestial helm with crisp clock-face visor on NORTH (-Z)
        _box([4.2, 4.2, 4.4], [11.8, 11.8, 11.8], 'dread', faces={'north': 'visor'}),
        # Alabaster seraphic cowl
        _box([3.2, 4.2, 4.6], [4.6, 12.4, 12.2], 'plate'),
        _box([11.4, 4.2, 4.6], [12.8, 12.4, 12.2], 'plate'),
        _box([3.2, 11.6, 3.8], [12.8, 13.2, 12.2], 'plate'),
        _box([3.8, 4.0, 11.4], [12.2, 12.2, 12.6], 'plate'),
        # 5-point Sun-Gold Diadem Crown + diamond forehead prism + swept temple fins
        _box([3.4, 12.4, 3.4], [12.6, 13.8, 5.0], 'trim'),
        _box([6.8, 13.0, 3.0], [9.2, 17.4, 4.6], 'crys'),
        _box([4.8, 13.4, 3.6], [6.4, 16.0, 4.8], 'trim'),
        _box([9.6, 13.4, 3.6], [11.2, 16.0, 4.8], 'trim'),
        _box([2.0, 12.4, 5.6], [4.0, 17.4, 7.8], 'trim', {'origin': [3.4, 12.8, 6.8], 'axis': 'z', 'angle': 22.5}),
        _box([12.0, 12.4, 5.6], [14.0, 17.4, 7.8], 'trim', {'origin': [12.6, 12.8, 6.8], 'axis': 'z', 'angle': -22.5}),
        # Subtle Vorn emerald temple inlays
        _box([2.8, 8.2, 5.6], [3.6, 10.6, 8.0], 'vorn'),
        _box([12.4, 8.2, 5.6], [13.2, 10.6, 8.0], 'vorn'),
    ]


def _build_halo_els(kind):
    """Grand Astronomical Clockwork Halo centered at (8, 8, 8) for pure Z-axis rotation!"""
    if kind == 'drd':
        # Fractured, jagged obsidian & tarnished-gold eclipse gear with crimson spikes
        return [
            # Broken outer eclipse ring (gaps at diagonals for fractured dread feel)
            _box([2.2, 18.8, 7.2], [13.8, 20.8, 8.8], 'dread'),
            _box([2.2, -4.8, 7.2], [13.8, -2.8, 8.8], 'dread'),
            _box([-4.8, 2.2, 7.2], [-2.8, 13.8, 8.8], 'dread'),
            _box([18.8, 2.2, 7.2], [20.8, 13.8, 8.8], 'dread'),
            # Tarnished gold inner gear ring
            _box([3.4, 17.2, 7.4], [12.6, 18.8, 8.6], 'trim'),
            _box([3.4, -2.8, 7.4], [12.6, -1.2, 8.6], 'trim'),
            _box([-2.8, 3.4, 7.4], [-1.2, 12.6, 8.6], 'trim'),
            _box([17.2, 3.4, 7.4], [18.8, 12.6, 8.6], 'trim'),
            # 4 long jagged crimson blade spikes
            _box([6.8, 20.4, 7.0], [9.2, 25.4, 9.0], 'crys'),
            _box([6.8, -9.4, 7.0], [9.2, -4.4, 9.0], 'crys'),
            _box([-9.4, 6.8, 7.0], [-4.4, 9.2, 9.0], 'crys'),
            _box([20.4, 6.8, 7.0], [25.4, 9.2, 9.0], 'crys'),
            # 4 floating fractured crimson/Vorn corner shards
            _box([-2.4, 16.0, 7.0], [0.6, 19.0, 9.0], 'vorn'),
            _box([15.4, 16.0, 7.0], [18.4, 19.0, 9.0], 'vorn'),
            _box([-2.4, -3.0, 7.0], [0.6, 0.0, 9.0], 'vorn'),
            _box([15.4, -3.0, 7.0], [18.4, 0.0, 9.0], 'vorn'),
            # Jagged X-spokes
            _box([7.4, -2.4, 7.5], [8.6, 18.4, 8.5], 'trim'),
            _box([-2.4, 7.4, 7.5], [18.4, 8.6, 8.5], 'trim'),
            _box([5.8, 5.8, 7.1], [10.2, 10.2, 8.9], 'crys'),
        ]
    if kind == 'twi':
        # Right half (+X, x>=8) Divine gold/diamond; Left half (-X, x<8) Dread obsidian/crimson
        return [
            _box([8.0, 18.6, 7.2], [14.0, 20.6, 8.8], 'trim'),
            _box([8.0, -4.6, 7.2], [14.0, -2.6, 8.8], 'trim'),
            _box([18.6, 2.0, 7.2], [20.6, 14.0, 8.8], 'trim'),
            _box([14.0, 15.8, 7.3], [17.4, 18.8, 8.7], 'plate'),
            _box([16.0, 13.6, 7.3], [19.0, 16.4, 8.7], 'plate'),
            _box([14.0, -2.8, 7.3], [17.4, 0.2, 8.7], 'plate'),
            _box([16.0, -0.4, 7.3], [19.0, 2.4, 8.7], 'plate'),
            _box([20.2, 6.8, 7.0], [24.6, 9.2, 9.0], 'crys'),
            # Left half Dread
            _box([2.0, 18.6, 7.2], [8.0, 20.6, 8.8], 'dread'),
            _box([2.0, -4.6, 7.2], [8.0, -2.6, 8.8], 'dread'),
            _box([-4.6, 2.0, 7.2], [-2.6, 14.0, 8.8], 'dread'),
            _box([-2.2, 15.8, 7.0], [1.0, 18.8, 9.0], 'vorn'),
            _box([-2.2, -2.8, 7.0], [1.0, 0.2, 9.0], 'vorn'),
            _box([-8.6, 6.8, 7.0], [-4.2, 9.2, 9.0], 'wing'),
            # Top & bottom split spires
            _box([8.0, 20.2, 7.0], [9.2, 24.4, 9.0], 'crys'),
            _box([6.8, 20.2, 7.0], [8.0, 24.4, 9.0], 'wing'),
            _box([8.0, -8.4, 7.0], [9.2, -4.2, 9.0], 'crys'),
            _box([6.8, -8.4, 7.0], [8.0, -4.2, 9.0], 'wing'),
            # Cross spokes
            _box([7.4, -2.8, 7.5], [8.6, 18.8, 8.5], 'trim'),
            _box([-2.8, 7.4, 7.5], [18.8, 8.6, 8.5], 'trim'),
        ]
    # Divine: Full gleaming 12-point golden astronomical astrolabe wheel
    return [
        _box([2.2, 18.6, 7.2], [13.8, 20.6, 8.8], 'trim'),
        _box([2.2, -4.6, 7.2], [13.8, -2.6, 8.8], 'trim'),
        _box([-4.6, 2.2, 7.2], [-2.6, 13.8, 8.8], 'trim'),
        _box([18.6, 2.2, 7.2], [20.6, 13.8, 8.8], 'trim'),
        # 8 octagonal bridge blocks
        _box([-2.8, 13.6, 7.3], [0.4, 16.6, 8.7], 'plate'),
        _box([15.6, 13.6, 7.3], [18.8, 16.6, 8.7], 'plate'),
        _box([-2.8, -0.6, 7.3], [0.4, 2.4, 8.7], 'plate'),
        _box([15.6, -0.6, 7.3], [18.8, 2.4, 8.7], 'plate'),
        _box([0.2, 16.2, 7.3], [3.0, 19.0, 8.7], 'plate'),
        _box([13.0, 16.2, 7.3], [15.8, 19.0, 8.7], 'plate'),
        _box([0.2, -3.0, 7.3], [3.0, -0.2, 8.7], 'plate'),
        _box([13.0, -3.0, 7.3], [15.8, -0.2, 8.7], 'plate'),
        # 4 tall radiant diamond hour-spires
        _box([6.9, 20.4, 7.0], [9.1, 24.8, 9.0], 'crys'),
        _box([6.9, -8.8, 7.0], [9.1, -4.4, 9.0], 'crys'),
        _box([-8.8, 6.9, 7.0], [-4.4, 9.1, 9.0], 'crys'),
        _box([20.4, 6.9, 7.0], [24.8, 9.1, 9.0], 'crys'),
        # 4 diagonal Vorn constellation gems
        _box([-1.8, 16.0, 7.0], [0.4, 18.2, 9.0], 'vorn'),
        _box([15.6, 16.0, 7.0], [17.8, 18.2, 9.0], 'vorn'),
        _box([-1.8, -2.2, 7.0], [0.4, 0.0, 9.0], 'vorn'),
        _box([15.6, -2.2, 7.0], [17.8, 0.0, 9.0], 'vorn'),
        # Slender golden astrolabe cross-spokes & hub
        _box([7.4, -2.8, 7.5], [8.6, 18.8, 8.5], 'trim'),
        _box([-2.8, 7.4, 7.5], [18.8, 8.6, 8.5], 'trim'),
        _box([6.0, 6.0, 7.1], [10.0, 10.0, 8.9], 'crys'),
    ]


def _build_wing_els(kind, right=True):
    """Graceful upward-sweeping wings extending OUTWARD & UPWARD from shoulder pivot (8, 8, 8).
    In FIXED display context: right wing extends toward MODEL +X (s=+1), left wing toward MODEL -X (s=-1)!"""
    s = 1.0 if right else -1.0

    def bx(x0, y0, z0, x1, y1, z1, tex):
        ax0, ax1 = 8.0 + s * x0, 8.0 + s * x1
        if ax0 > ax1:
            ax0, ax1 = ax1, ax0
        return _box([ax0, y0, z0], [ax1, y1, z1], tex)

    # Twilight: RIGHT wing = Divine angelic, LEFT wing = Dreadful crimson blade!
    use_dread = (kind == 'drd') or (kind == 'twi' and not right)
    if use_dread:
        blade_tex = 'wing' if kind == 'twi' else 'crys'
        return [
            # High-arching jagged obsidian wing-spars sweeping boldly upward
            bx(0.0, 8.6, 7.2, 5.8, 11.4, 8.8, 'dread'),
            bx(5.0, 11.0, 7.2, 12.2, 14.8, 8.8, 'dread'),
            bx(11.4, 14.2, 7.3, 19.6, 18.6, 8.7, blade_tex),
            # Sharp gold/obsidian ridge spikes & Vorn bio-nodes
            bx(4.8, 13.8, 7.4, 7.2, 17.6, 8.6, 'trim'),
            bx(11.0, 17.2, 7.4, 13.6, 21.4, 8.6, 'trim'),
            bx(3.8, 9.8, 7.0, 10.6, 11.4, 9.0, 'vorn'),
            # Sweeping cascading dread shadow-blades
            bx(1.8, 3.0, 7.5, 5.4, 9.6, 8.5, 'dread'),
            bx(2.4, -1.6, 7.6, 4.8, 3.6, 8.4, blade_tex),
            bx(6.0, 3.8, 7.5, 9.8, 12.4, 8.5, 'dread'),
            bx(6.8, -1.2, 7.6, 9.2, 4.4, 8.4, blade_tex),
            bx(10.6, 6.8, 7.5, 14.6, 15.2, 8.5, 'dread'),
            bx(11.6, 1.8, 7.6, 14.0, 7.4, 8.4, blade_tex),
            bx(15.2, 10.2, 7.5, 21.4, 17.6, 8.5, blade_tex),
        ]
    # Divine angelic 3-tier feathered wing arching majestically high
    return [
        # Sweeping gilded upper wing-arch
        bx(0.0, 8.8, 7.2, 6.0, 11.6, 8.8, 'trim'),
        bx(5.2, 11.2, 7.2, 12.6, 14.8, 8.8, 'trim'),
        bx(11.8, 14.0, 7.3, 20.0, 18.0, 8.7, 'crys'),
        # Subtle Vorn emerald inner energy line
        bx(3.6, 9.6, 7.1, 10.8, 11.2, 8.9, 'vorn'),
        # Cascading alabaster & diamond primary pinion feathers
        bx(1.4, 4.2, 7.5, 5.4, 9.8, 8.5, 'plate'),
        bx(5.4, 3.4, 7.5, 9.8, 12.4, 8.5, 'plate'),
        bx(9.6, 6.0, 7.5, 14.2, 14.8, 8.5, 'plate'),
        bx(13.8, 9.4, 7.5, 19.6, 17.2, 8.5, 'plate'),
        # Luminous diamond wingtip pinions
        bx(6.0, 0.2, 7.6, 9.2, 3.8, 8.4, 'crys'),
        bx(10.4, 2.8, 7.6, 13.6, 6.4, 8.4, 'crys'),
        bx(15.2, 6.8, 7.6, 21.4, 10.2, 8.4, 'crys'),
        # Secondary golden covert feathers
        bx(2.2, 6.4, 7.3, 6.0, 9.4, 8.7, 'trim'),
        bx(6.4, 8.4, 7.3, 11.0, 11.6, 8.7, 'trim'),
    ]


def _build_armr_els(kind):
    """Right armored arm + Aspect Polearm (pivoted near shoulder 8, 12, 8; weapon extends forward -Z)."""
    if kind == 'drd':
        return [
            _box([6.2, 3.8, 6.4], [9.8, 12.6, 9.8], 'plate'),
            _box([5.8, 3.2, 6.0], [10.2, 6.2, 10.2], 'trim'),
            # Towering Dread Chrono-Scythe haft
            _box([7.2, -9.6, 2.6], [8.8, 18.2, 4.2], 'dread'),
            _box([6.9, 16.6, 2.2], [9.1, 19.2, 4.6], 'trim'),
            _box([7.0, -11.4, 2.4], [9.0, -9.0, 4.4], 'crys'),
            # Huge razor crimson crescent scythe blade sweeping forward (-Z)
            _box([7.3, 16.6, -4.8], [8.7, 19.8, 3.0], 'trim'),
            _box([7.4, 14.2, -10.8], [8.6, 18.4, -3.6], 'crys'),
            _box([7.5, 10.2, -14.8], [8.5, 15.2, -9.6], 'crys'),
            _box([7.5, 15.8, -7.2], [8.5, 17.2, -1.8], 'vorn'),
        ]
    if kind == 'twi':
        return [
            _box([6.2, 3.8, 6.4], [9.8, 12.6, 9.8], 'plate'),
            _box([5.8, 3.2, 6.0], [10.2, 6.2, 10.2], 'trim'),
            _box([7.2, -9.0, 2.6], [8.8, 18.0, 4.2], 'trim'),
            _box([7.0, -10.8, 2.4], [9.0, -8.4, 4.4], 'crys'),
            # Split diamond + crimson Eclipse Halberd/Scythe head
            _box([7.3, 16.6, -4.2], [8.7, 19.4, 3.0], 'trim'),
            _box([7.4, 14.2, -10.0], [8.6, 18.2, -3.2], 'crys'),
            _box([7.4, 16.0, 3.6], [8.6, 19.2, 9.2], 'wing'),
            _box([7.5, 18.8, 1.8], [8.5, 23.6, 5.0], 'crys'),
        ]
    # Divine: Gleaming Celestial Sun-Pendulum Staff / Halberd
    return [
        _box([6.2, 3.8, 6.4], [9.8, 12.6, 9.8], 'plate'),
        _box([5.8, 3.2, 6.0], [10.2, 6.2, 10.2], 'trim'),
        # Long golden-platinum staff haft
        _box([7.2, -8.8, 2.6], [8.8, 17.4, 4.2], 'trim'),
        _box([7.0, -10.6, 2.4], [9.0, -8.2, 4.4], 'crys'),
        # Radiant celestial diamond crescent ring & spearhead at top
        _box([7.1, 17.0, 0.2], [8.9, 18.6, 6.6], 'trim'),
        _box([7.1, 22.8, 0.2], [8.9, 24.4, 6.6], 'trim'),
        _box([7.1, 17.4, -0.8], [8.9, 24.0, 0.8], 'trim'),
        _box([7.1, 17.4, 6.0], [8.9, 24.0, 7.6], 'trim'),
        _box([7.3, 19.0, 1.8], [8.7, 22.4, 5.0], 'crys'),
        _box([7.4, 24.2, 2.4], [8.6, 28.0, 4.4], 'crys'),
    ]


def _build_arml_els(kind):
    """Left armored arm + Floating Astral Hourglass."""
    top_bulb = 'crys'
    bot_bulb = 'wing' if kind == 'twi' else 'crys'
    arm_tex = 'dread' if kind == 'twi' else 'plate'
    return [
        _box([6.2, 3.8, 6.4], [9.8, 12.6, 9.8], arm_tex),
        _box([5.8, 3.2, 6.0], [10.2, 6.2, 10.2], 'trim'),
        # Floating Astral Hourglass hovering cleanly in front of left hand
        _box([5.0, 7.4, 0.6], [11.0, 8.8, 6.4], 'trim'),
        _box([5.0, -0.2, 0.6], [11.0, 1.2, 6.4], 'trim'),
        _box([5.8, 4.8, 1.4], [10.2, 7.4, 5.6], top_bulb),
        _box([7.0, 3.6, 2.6], [9.0, 5.0, 4.4], 'vorn'),
        _box([5.8, 1.2, 1.4], [10.2, 3.8, 5.6], bot_bulb),
        # Four crisp golden pillars framing the hourglass
        _box([5.2, 1.2, 0.8], [6.0, 7.4, 1.6], 'trim'),
        _box([10.0, 1.2, 0.8], [10.8, 7.4, 1.6], 'trim'),
        _box([5.2, 1.2, 5.4], [6.0, 7.4, 6.2], 'trim'),
        _box([10.0, 1.2, 5.4], [10.8, 7.4, 6.2], 'trim'),
    ]


def _build_doll_els():
    """Cute chibi doll of Mr. End (kh ~ 1.55) with explicit UVs."""
    return [
        _box([5.0, 0.0, 5.6], [11.0, 5.6, 10.4], 'plate'),
        _box([6.6, 1.8, 5.0], [9.4, 4.4, 5.8], 'crys'),
        _box([4.2, 5.6, 4.6], [11.8, 13.0, 11.4], 'dread', faces={'north': 'visor'}),
        _box([3.8, 12.6, 4.2], [12.2, 14.0, 11.8], 'trim'),
        _box([7.0, 13.6, 4.0], [9.0, 16.0, 5.2], 'crys'),
        _box([2.2, 1.4, 6.6], [5.0, 5.2, 9.4], 'plate'),
        _box([11.0, 1.4, 6.6], [13.8, 5.2, 9.4], 'plate'),
        _box([0.4, 3.2, 10.6], [4.6, 8.6, 11.8], 'trim'),
        _box([11.4, 3.2, 10.6], [15.6, 8.6, 11.8], 'trim'),
        _box([4.6, 12.8, 11.6], [11.4, 14.2, 12.8], 'trim'),
    ]


def _build_forge_orb_els():
    return [
        _box([4.4, 4.4, 4.4], [11.6, 11.6, 11.6], 'crys'),
        _box([2.8, 7.2, 7.2], [13.2, 8.8, 8.8], 'trim'),
        _box([7.2, 2.8, 7.2], [8.8, 13.2, 8.8], 'trim'),
        _box([7.2, 7.2, 2.8], [8.8, 8.8, 13.2], 'vorn'),
        _box([5.4, 5.4, 5.4], [10.6, 10.6, 10.6], 'visor', {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}),
    ]


# ============================================================================ CRISP 16x16 2D PIXEL SPRITES
def _draw_grid(path, lines, pal):
    rows = []
    for line in lines:
        row = []
        for ch in line:
            if ch == '.':
                row.append((0, 0, 0, 0))
            else:
                v = pal[ch]
                row.append((_hex(v) + (255,)) if isinstance(v, str) else v)
        rows.append(row)
    _save_png(path, len(lines[0]), len(lines), rows)


def write_holy_essence_sprite(path):
    """Crisp 16x16 radiant golden-white essence teardrop matching shadow_essence & dread_essence."""
    grid = [
        '................',
        '.......o........',
        '......oYo.......',
        '......oWo.......',
        '.....oYYYo......',
        '....oGYYWGo.....',
        '....oGWWCGo.....',
        '...oGYWWCYGo....',
        '...oGWWWCWGo....',
        '...oGYWWWWGo....',
        '...oGGYWWGGo....',
        '....oGGYGGo.....',
        '.....oGGGo......',
        '......ooo.......',
        '................',
        '................',
    ]
    pal = {
        'o': '#6b4712',
        'G': '#d89b28',
        'Y': '#ffe066',
        'W': '#fffbe8',
        'C': '#9af8ff',
    }
    _draw_grid(path, grid, pal)


def write_worlds_end_clock_sprite(path):
    """Crisp 16x16 ornate celestial pocket chronometer (gold bezel, split diamond/crimson dial, Vorn stud)."""
    grid = [
        '......oooo......',
        '.....oGYYGo.....',
        '......oGGo......',
        '....ooGGGGoo....',
        '...oGGYooYGG....'.replace('G.', 'Go'),
        '..oGYoBWWDoYGo..',
        '..oGoBCPWRDoGo..',
        '..oGoBCWWKRoGo..',
        '..oGoBBYYKRoGo..',
        '..oGoBBDDKDoGo..',
        '..oGYoBDVDoYGo..',
        '...oGGYooYGGo...',
        '....ooGGGGoo....',
        '......oCCo......',
        '.......oo.......',
        '................',
    ]
    # Ensure exact 16-char rows
    grid = [
        '......oooo......',
        '.....oGYYGo.....',
        '......oGGo......',
        '....ooGGGGoo....',
        '...oGGYooYGGo...',
        '..oGYoBWWDoYGo..',
        '..oGoBCPWRDoGo..',
        '..oGoBCWWKRoGo..',
        '..oGoBBYYKRoGo..',
        '..oGoBBDDKDoGo..',
        '..oGYoBDVDoYGo..',
        '...oGGYooYGGo...',
        '....ooGGGGoo....',
        '......oCCo......',
        '.......oo.......',
        '................',
    ]
    pal = {
        'o': '#18101c',
        'G': '#d49a2a',
        'Y': '#ffe066',
        'B': '#1c3268',
        'C': '#5ceeff',
        'P': '#c8f8ff',
        'W': '#ffffff',
        'D': '#220b28',
        'K': '#8e1432',
        'R': '#ff2e58',
        'V': '#44f08c',
    }
    _draw_grid(path, grid, pal)


def write_head_icon(path):
    """Crisp 16x16 GUI head portrait for World's End (symmetrical crowned twilight clock-visor face)."""
    grid = [
        '..o....oo....o..',
        '..oG..oCCo..Go..',
        '..oGo.oCCo.oGo..',
        '..oGGoGGGGGGoo..',
        '.oGGGGYYYYGGGGo.',
        '.oPPoBBBBDDooDo.',
        '.oPPoBBYYDDoDDo.',
        '.oPPoBCWYRKRDDo.',
        '.oPPoBCWYRKRDDo.',
        '.oPPoBBYYDDoDDo.',
        '.oPPoBBYYDDoDDo.',
        '.oPGoBBDVDoGDDo.',
        '..oGoGGGGGGGoGo.',
        '..ooGGGGGGGGoo..',
        '....oooooooo....',
        '................',
    ]
    pal = {
        'o': '#120b18',
        'G': '#d8a230',
        'Y': '#ffe478',
        'P': '#dde6f2',
        'B': '#1b2e5e',
        'C': '#5ceeff',
        'W': '#ffffff',
        'D': '#1c0c24',
        'K': '#9e1638',
        'R': '#ff2e58',
        'V': '#42ec8c',
    }
    _draw_grid(path, grid, pal)


# ============================================================================ SESSION ATTACK MODELS
def _write_session_models(rp, pref):
    tex_dir = os.path.join(rp, 'assets', 'bm', 'textures', *pref.strip('/').split('/'))
    os.makedirs(tex_dir, exist_ok=True)
    _tex_crystal(os.path.join(tex_dir, 'we_holy_core.png'), '#74f0ff', '#fff8d4', '#ffd848', 701)
    _tex_trim(os.path.join(tex_dir, 'we_holy_gold.png'), '#f6cc4a', '#483412', 702)
    _tex_dread_shadow(os.path.join(tex_dir, 'we_fissure_dark.png'), '#120818', '#e82048', 703)
    _tex_vorn_inlay(os.path.join(tex_dir, 'we_vorn_pad.png'), '#161024', '#44f078', '#a050ff')

    # Flat 2D pixel sprites for Holy Essence & Chronometer of World's End!
    item_tex_dir = os.path.join(rp, 'assets', 'bm', 'textures', 'item')
    os.makedirs(item_tex_dir, exist_ok=True)
    write_holy_essence_sprite(os.path.join(item_tex_dir, 'holy_essence.png'))
    _write_flat_item(rp, 'holy_essence')

    write_worlds_end_clock_sprite(os.path.join(item_tex_dir, 'worlds_end_clock.png'))
    _write_flat_item(rp, 'worlds_end_clock')

    # Axiom Holy Lightning Spire (axf_hbolt)
    bolt_els = [
        _box([5.8, -8.0, 5.8], [10.2, 24.0, 10.2], 'c'),
        _box([4.2, -4.0, 7.2], [11.8, 22.0, 8.8], 'g'),
        _box([7.2, -4.0, 4.2], [8.8, 22.0, 11.8], 'g'),
        _box([3.2, 6.0, 3.2], [12.8, 10.0, 12.8], 'g', {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}),
    ]
    _write_item_and_model(rp, 'axf_hbolt', {'c': f'bm:{pref}we_holy_core', 'g': f'bm:{pref}we_holy_gold'}, bolt_els)

    # Axiom Holy Arc Rune Ring (axf_hrune)
    rune_els = [
        _box([-4.0, 7.4, -4.0], [20.0, 8.6, -2.0], 'g'),
        _box([-4.0, 7.4, 18.0], [20.0, 8.6, 20.0], 'g'),
        _box([-4.0, 7.4, -2.0], [-2.0, 8.6, 18.0], 'g'),
        _box([18.0, 7.4, -2.0], [20.0, 8.6, 18.0], 'g'),
        _box([1.0, 7.6, 1.0], [15.0, 8.4, 15.0], 'c', {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}),
    ]
    _write_item_and_model(rp, 'axf_hrune', {'c': f'bm:{pref}we_holy_core', 'g': f'bm:{pref}we_holy_gold'}, rune_els)

    # Dread Shadow Abyssal Fissure Ring (dsh_sink_ring)
    sink_els = [
        _box([-2.0, 7.4, -2.0], [18.0, 8.6, 18.0], 'd'),
        _box([1.0, 7.8, 1.0], [15.0, 9.2, 15.0], 'd', {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}),
    ]
    _write_item_and_model(rp, 'dsh_sink_ring', {'d': f'bm:{pref}we_fissure_dark'}, sink_els)

    # Elite Vorn Orbital Recall Beacon Pad (vel_beacon_ring)
    vel_els = [
        _box([-2.0, 7.4, -2.0], [18.0, 8.6, 18.0], 'v'),
        _box([2.0, 8.2, 2.0], [14.0, 9.6, 14.0], 'v', {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}),
    ]
    _write_item_and_model(rp, 'vel_beacon_ring', {'v': f'bm:{pref}we_vorn_pad'}, vel_els)


def generate(rp, force_prefix=None):
    """Generate all World's End textures, aspect-distinct 3D models, 2D sprites, and attack props."""
    pref = force_prefix if force_prefix is not None else _atlas_prefix(rp)
    tex_dir = os.path.join(rp, 'assets', 'bm', 'textures', *pref.strip('/').split('/'))
    os.makedirs(tex_dir, exist_ok=True)

    for idx, (pal, (plate, trim, crys, dark, vorn, visor, tip)) in enumerate(PALETTES.items()):
        kind = _aspect_kind(pal)
        _tex_plate(os.path.join(tex_dir, f'we_plate_{pal}.png'), plate, trim, dark, 100 + idx)
        _tex_trim(os.path.join(tex_dir, f'we_trim_{pal}.png'), trim, dark, 200 + idx)
        _tex_crystal(os.path.join(tex_dir, f'we_crys_{pal}.png'), crys, visor, vorn, 300 + idx)
        _tex_clock_visor(os.path.join(tex_dir, f'we_visor_{pal}.png'), dark, trim, visor, vorn, mode=kind)
        _tex_vorn_inlay(os.path.join(tex_dir, f'we_vorn_{pal}.png'), dark, vorn, crys)
        _tex_dread_shadow(os.path.join(tex_dir, f'we_dread_{pal}.png'), dark, tip, 400 + idx)
        _tex_wing(os.path.join(tex_dir, f'we_wing_{pal}.png'), plate, trim, tip, vorn, crimson_mode=(pal == 'twi'))

        tmap = _tex_map(pref, pal)
        _write_item_and_model(rp, f'we_body_{pal}',  tmap, _build_body_els(kind))
        _write_item_and_model(rp, f'we_head_{pal}',  tmap, _build_head_els(kind))
        _write_item_and_model(rp, f'we_halo_{pal}',  tmap, _build_halo_els(kind))
        _write_item_and_model(rp, f'we_wingr_{pal}', tmap, _build_wing_els(kind, right=True))
        _write_item_and_model(rp, f'we_wingl_{pal}', tmap, _build_wing_els(kind, right=False))
        _write_item_and_model(rp, f'we_armr_{pal}',  tmap, _build_armr_els(kind))
        _write_item_and_model(rp, f'we_arml_{pal}',  tmap, _build_arml_els(kind))

    # Collectibles & forge orb
    doll_els = _build_doll_els()
    _write_item_and_model(rp, 'worlds_end_doll',  _tex_map(pref, 'div'), doll_els)
    _write_item_and_model(rp, 'worlds_end_gdoll', _tex_map(pref, 'c1'),  doll_els)
    _write_item_and_model(rp, 'we_forge_orb',     _tex_map(pref, 'div'), _build_forge_orb_els())

    # Miniature figurine fallbacks (explicit UVs)
    _write_item_and_model(rp, 'we_figurine',    _tex_map(pref, 'div'), _build_body_els('div')[:10])
    _write_item_and_model(rp, 'we_figurine_sh', _tex_map(pref, 'sh'),  _build_body_els('div')[:10])

    # 2D flat item sprites & session attack models
    _write_session_models(rp, pref)
    print(f'[worldsend_art] Generated 8 palettes x 7 aspect-distinct rig parts + 2D sprites (prefix={pref})')
