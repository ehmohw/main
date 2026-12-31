"""8.1a: WORLD'S END + SESSION ART ASSETS (pure stdlib PNG + Minecraft-aesthetic blocky models).
Generates:
  1. World's End — 7-part articulated mythological clockwork/dread/alien rig across 8 palettes:
       div (Divine), twi (Twilight/Neutral), drd (Dreadful), sh (Astral Celestial Shiny),
       c1 (Gilded Eternity), c2 (Platinum Sovereign), c3 (Eclipse Obsidian), c4 (Chronos Copper).
     Parts: we_body, we_head, we_halo, we_wingr, we_wingl, we_armr (Chrono-Scythe), we_arml (Hourglass).
     Design blends clocks, gold, platinum, diamond, Dread Shadows, and subtle alien Vorn xenite inlays.
  2. World's End items & collectibles:
       worlds_end_clock (Chronometer of World's End), we_figurine (Display Case / Dex miniature),
       worlds_end_doll (true chibi doll, kh ~ 1.55), worlds_end_gdoll (golden chibi doll),
       we_forge_orb (convergence sphere during the Ground-Forge Ritual).
  3. Head portrait PNG for BmMenus / Crew HUD / Partner Wheel / Follower Dex:
       write_head_icon(path) -> assets/bmcompanion/textures/gui/heads/worldsend.png (16x16).
  4. Session art completions & attack models (blocky Minecraft aesthetic):
       holy_essence (dedicated radiant prism vial, replacing reused dawnshard),
       axf_hbolt (Axiom Holy Lightning Spire), axf_hrune (Axiom Sanctified Arc Rune Ring),
       dsh_sink_ring (Dread Shadow abyssal hole-escape fissure ring),
       vel_beacon_ring (Elite Vorn orbital recall pad).
Pure Python stdlib (no Pillow required), single-atlas compliant, all coordinates strictly inside [-15.95, 31.95].
"""
import json, math, os, random, struct, zlib

DIRS = ('north', 'south', 'east', 'west', 'up', 'down')

# 8 palettes: (primary_armor, trim_metal, crystal_core, dark_accent, alien_vorn, visor_glow, wing_tip)
PALETTES = {
    'div': ('#dce4ee', '#f0c448', '#68f0ff', '#2c2638', '#48f088', '#fff4b8', '#ffffff'),
    'twi': ('#a6aebc', '#dca83e', '#5ce4f8', '#140c18', '#3ce89a', '#f2b8ff', '#e83858'),
    'drd': ('#160e1c', '#a88432', '#ff2854', '#08040c', '#38e868', '#ff3458', '#6a102c'),
    'sh':  ('#eef6ff', '#f0a6b8', '#8cf8ff', '#1c1e44', '#50ffba', '#fff6d6', '#c8b8ff'),
    'c1':  ('#243878', '#f6c844', '#64f4ff', '#141c38', '#52f288', '#ffe888', '#ffdf70'),
    'c2':  ('#e8f0f8', '#b8d4f0', '#60d0ff', '#2a384c', '#58f0b8', '#d8f4ff', '#98d8ff'),
    'c3':  ('#1a141e', '#e87828', '#ff3848', '#0a080e', '#4ce872', '#ffb048', '#c82c38'),
    'c4':  ('#a6643c', '#d89c48', '#52e4c8', '#2a3a36', '#58f0a4', '#88ffdc', '#5cc8a8'),
}


# ============================================================================ pure-stdlib PNG writer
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
    """Detect whether this RP has already run atlas_fit (item/b/) or uses pre-atlas block/."""
    if os.path.isdir(os.path.join(rp, 'assets', 'bm', 'textures', 'item', 'b')):
        return 'item/b/'
    return 'block/'


# ============================================================================ 16x16 Minecraft-style textures
def _tex_plate(path, base, accent, dark, seed, split_twi=False):
    """Crisp 16x16 Minecraft-aesthetic metallic plate with subtle pixel grain and bevel."""
    rng = random.Random(seed)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            c_base = dark if (split_twi and x >= 8) else base
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                col = _mix(c_base, '#080810', 0.42)
            elif edge == 1 and (x + y) % 2 == 0:
                col = _mix(c_base, accent, 0.28)
            elif (x == 7 or x == 8) and split_twi:
                col = _mix(accent, '#ffffff', 0.25 if y % 2 == 0 else 0.0)
            else:
                n = (rng.random() - 0.5) * 0.16
                col = _mix(c_base, '#ffffff', n) if n > 0 else _mix(c_base, '#06060c', -n)
                if y in (4, 11) and 3 <= x <= 12:
                    col = _mix(col, accent, 0.22)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_trim(path, gold, dark, seed):
    """Burnished gold / platinum / copper gear & trim texture."""
    rng = random.Random(seed)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                col = _mix(gold, '#181004', 0.48)
            elif (x + y) % 4 == 0 and 2 <= x <= 13 and 2 <= y <= 13:
                col = _mix(gold, '#fffce0', 0.35)
            elif (x == 2 or x == 13) and y % 3 == 0:
                col = _mix(gold, dark, 0.35)
            else:
                t = (rng.random() - 0.5) * 0.18
                col = _mix(gold, '#ffffff', t) if t > 0 else _mix(gold, '#1a1004', -t)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_crystal(path, core, glow, alien, seed):
    """Faceted diamond + subtle Vorn alien energy core block."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            md = dx + dy
            if min(x, y, 15 - x, 15 - y) == 0:
                col = _mix(core, '#08121c', 0.45)
            elif md <= 2.5:
                col = _mix(glow, '#ffffff', 0.55)
            elif md <= 5.0:
                col = _mix(core, glow, 0.5) if (x ^ y) & 1 else _hex(core)
            elif (x in (2, 13) and 5 <= y <= 10) or (y in (2, 13) and 5 <= x <= 10):
                # subtle Vorn alien circuit node inlays around crystal rim
                col = _mix(alien, '#ffffff', 0.25 if (x + y) % 2 == 0 else 0.0)
            else:
                col = _mix(core, '#102030', 0.25 if (x + y) % 2 == 0 else 0.10)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_clock_visor(path, dark, gold, glow, alien, dread=False):
    """16x16 mythological clock-face visor (dial markings + hands + luminous core + alien micro-runes)."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r > 6.9:
                col = _mix(gold, '#120c08', 0.45)
            elif r > 5.7:
                # outer gilded bezel with 12 cardinal ticks
                ang = (math.degrees(math.atan2(dy, dx)) + 360.0) % 360.0
                tick = min(ang % 30.0, 30.0 - (ang % 30.0)) < 6.5
                col = _mix(gold, '#fff8c8', 0.45) if tick else _mix(gold, dark, 0.45)
            elif r <= 1.3:
                col = _mix(glow, '#ffffff', 0.65)
            else:
                # dark face + clock hands (X-hand & Y-hand) + subtle alien corner nodes
                on_h1 = (abs(dx) < 0.8 and dy < 0 and dy > -4.8)  # 12 o'clock hand
                on_h2 = (abs(dy - (dx * (0.55 if dread else -0.55))) < 0.75 and (dx < 0 if dread else dx > 0) and r < 4.6)
                if on_h1 or on_h2:
                    col = _mix(glow, '#ffffff', 0.35)
                elif (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
                    col = _mix(alien, glow, 0.25)
                else:
                    col = _mix(dark, '#04020a', 0.35 if (x + y) % 2 == 0 else 0.15)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_vorn_inlay(path, dark, alien, crystal):
    """Dark metallic alien-circuit inlay with bioluminescent Vorn xenite chevron lines."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            # blocky chevron circuit pattern
            chev = (abs((x - 7.5)) + abs((y % 8) - 4.0))
            if edge == 0:
                col = _mix(dark, '#05080c', 0.5)
            elif abs(chev - 4.5) < 0.85 or (x in (7, 8) and y in (3, 4, 11, 12)):
                col = _mix(alien, '#e8fff4', 0.35 if (x + y) % 2 == 0 else 0.0)
            elif x in (3, 12) and y in (7, 8):
                col = _hex(crystal)
            else:
                col = _mix(dark, '#182428', 0.22 if (x ^ y) & 1 else 0.08)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_dread_shadow(path, dark, tip, seed):
    """Cracked Dread Shadow obsidian with pulsing vein highlights."""
    rng = random.Random(seed)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            vein = ((x * 3 + y * 5) % 13 == 0) and (2 <= x <= 13 and 2 <= y <= 13)
            if vein:
                col = _mix(tip, '#ff6884', 0.35)
            elif min(x, y, 15 - x, 15 - y) == 0:
                col = _mix(dark, '#000000', 0.55)
            else:
                n = rng.random() * 0.14
                col = _mix(dark, '#22142e', n)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


def _tex_wing(path, base, trim, tip, alien, split_twi=False):
    """Blocky feathered mechanical wing texture with tip gradient and alien rib accent."""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if y <= 2:
                col = _mix(trim, '#fff8d4', 0.25 if x % 2 == 0 else 0.0)
            elif y >= 13:
                col = _mix(tip, '#ffffff', 0.2 if (x + y) % 2 == 0 else 0.0)
            elif y == 6 and x % 3 == 1:
                col = _mix(alien, '#ffffff', 0.2)
            else:
                c0 = _mix(base, '#12081a', 0.55) if (split_twi and y >= 8) else base
                col = _mix(c0, trim, 0.15 if x % 4 == 0 else 0.0)
            row.append(col + (255,))
        rows.append(row)
    _save_png(path, 16, 16, rows)


# ============================================================================ model builders
def _box(f, t, tex, rot=None):
    # Strictly clamp to [-15.95, 31.95]
    f = [round(max(-15.95, min(31.95, v)), 3) for v in f]
    t = [round(max(-15.95, min(31.95, v)), 3) for v in t]
    el = {'from': f, 'to': t, 'faces': {d: {'texture': f'#{tex}'} for d in DIRS}}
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


def _build_body_els():
    """Mythological floating clockwork cuirass + lower pendulum robe + diamond/Vorn core + pauldrons."""
    return [
        # Upper chest armor core
        _box([4.2, 6.0, 5.2], [11.8, 13.6, 10.8], 'plate'),
        # Gilded collar & chest border trim
        _box([3.8, 12.8, 4.8], [12.2, 14.2, 11.2], 'trim'),
        _box([4.8, 5.5, 4.9], [11.2, 6.6, 11.1], 'trim'),
        # Faceted diamond & Vorn alien chest core (protruding front & back)
        _box([6.4, 8.2, 4.3], [9.6, 11.6, 5.4], 'crys'),
        _box([6.8, 8.6, 10.6], [9.2, 11.2, 11.5], 'vorn'),
        # Diagonal trim ribs framing the chest crystal
        _box([5.0, 8.0, 4.7], [6.2, 11.8, 5.4], 'trim'),
        _box([9.8, 8.0, 4.7], [11.0, 11.8, 5.4], 'trim'),
        # Layered shoulder pauldrons with subtle Vorn alien geometric plates
        _box([1.4, 11.2, 4.8], [4.6, 14.2, 11.2], 'plate'),
        _box([11.4, 11.2, 4.8], [14.6, 14.2, 11.2], 'plate'),
        _box([1.0, 12.2, 5.6], [2.2, 13.6, 10.4], 'vorn'),
        _box([13.8, 12.2, 5.6], [15.0, 13.6, 10.4], 'vorn'),
        _box([1.6, 13.8, 5.4], [4.2, 14.8, 10.6], 'trim'),
        _box([11.8, 13.8, 5.4], [14.4, 14.8, 10.6], 'trim'),
        # Tapered lower floating shadow-cloak & gilded hourglass waist
        _box([5.2, 1.4, 5.8], [10.8, 6.0, 10.2], 'dread'),
        _box([6.0, -3.2, 6.4], [10.0, 1.8, 9.6], 'dread'),
        _box([6.8, -6.6, 7.0], [9.2, -2.8, 9.0], 'dread'),
        # Front gilded pendulum sash hanging down center of cloak
        _box([7.3, -4.8, 5.3], [8.7, 5.6, 6.0], 'trim'),
        _box([7.0, -6.2, 5.1], [9.0, -4.4, 6.2], 'crys'),
        # Floating rear cloak tails (split swallowtail silhouette)
        _box([4.0, -3.8, 9.8], [6.8, 7.2, 11.4], 'dread'),
        _box([9.2, -3.8, 9.8], [12.0, 7.2, 11.4], 'dread'),
        _box([4.4, -4.6, 10.0], [6.4, -3.4, 11.2], 'trim'),
        _box([9.6, -4.6, 10.0], [11.6, -3.4, 11.2], 'trim'),
    ]


def _build_head_els():
    """Hooded mythic helm with 16x16 luminous clock-face visor, crown horns, and Vorn forehead prism."""
    return [
        # Inner head block (clock face forward)
        _box([4.6, 14.6, 4.8], [11.4, 21.4, 11.2], 'dread'),
        # Recessed luminous clock-face dial on front (north = -Z face in MC fixed display -> check both Z sides)
        _box([5.0, 15.2, 4.4], [11.0, 21.0, 5.2], 'visor'),
        # Hood & armored cowl framing the clock face
        _box([3.8, 15.0, 5.0], [5.0, 22.0, 11.8], 'plate'),
        _box([11.0, 15.0, 5.0], [12.2, 22.0, 11.8], 'plate'),
        _box([3.8, 21.2, 4.2], [12.2, 22.6, 12.0], 'plate'),
        _box([4.2, 14.8, 10.8], [11.8, 21.8, 12.4], 'dread'),
        # Gilded crown diadem + twin swept mythic horns
        _box([4.2, 22.0, 4.0], [11.8, 23.2, 5.2], 'trim'),
        _box([3.0, 22.4, 5.6], [4.6, 26.4, 7.6], 'trim', {'origin': [3.8, 22.6, 6.6], 'axis': 'z', 'angle': 22.5}),
        _box([11.4, 22.4, 5.6], [13.0, 26.4, 7.6], 'trim', {'origin': [12.2, 22.6, 6.6], 'axis': 'z', 'angle': -22.5}),
        # Central diamond-Vorn alien forehead crest (subtle geometric triad)
        _box([7.0, 22.2, 3.6], [9.0, 25.0, 4.8], 'crys'),
        _box([6.0, 22.8, 4.0], [7.0, 24.0, 4.8], 'vorn'),
        _box([9.0, 22.8, 4.0], [10.0, 24.0, 4.8], 'vorn'),
    ]


def _build_halo_els():
    """Large Astronomical Clockwork Halo centered at (8, 8, 8) for clean Z-axis rotation!"""
    els = [
        # Outer stepped octagonal clockwork ring around (8, 8) on Z=[7.3, 8.7]
        _box([3.2, 17.6, 7.3], [12.8, 19.2, 8.7], 'trim'),   # top
        _box([3.2, -3.2, 7.3], [12.8, -1.6, 8.7], 'trim'),   # bottom
        _box([-3.2, 3.2, 7.3], [-1.6, 12.8, 8.7], 'trim'),   # left
        _box([17.6, 3.2, 7.3], [19.2, 12.8, 8.7], 'trim'),   # right
        # 4 corner bridges (45-deg stepped blocks)
        _box([-1.8, 12.8, 7.4], [1.4, 15.8, 8.6], 'plate'),
        _box([14.6, 12.8, 7.4], [17.8, 15.8, 8.6], 'plate'),
        _box([-1.8, 0.2, 7.4], [1.4, 3.2, 8.6], 'plate'),
        _box([14.6, 0.2, 7.4], [17.8, 3.2, 8.6], 'plate'),
        _box([1.2, 15.4, 7.4], [3.6, 17.8, 8.6], 'plate'),
        _box([12.4, 15.4, 7.4], [14.8, 17.8, 8.6], 'plate'),
        _box([1.2, -1.8, 7.4], [3.6, 0.6, 8.6], 'plate'),
        _box([12.4, -1.8, 7.4], [14.8, 0.6, 8.6], 'plate'),
        # 4 cardinal diamond hour-spires protruding outward
        _box([7.1, 19.0, 7.1], [8.9, 22.0, 8.9], 'crys'),
        _box([7.1, -6.0, 7.1], [8.9, -3.0, 8.9], 'crys'),
        _box([-6.0, 7.1, 7.1], [-3.0, 8.9, 8.9], 'crys'),
        _box([19.0, 7.1, 7.1], [22.0, 8.9, 8.9], 'crys'),
        # 4 diagonal Vorn alien xenite node studs
        _box([-0.6, 15.0, 7.0], [1.0, 16.6, 9.0], 'vorn'),
        _box([15.0, 15.0, 7.0], [16.6, 16.6, 9.0], 'vorn'),
        _box([-0.6, -0.6, 7.0], [1.0, 1.0, 9.0], 'vorn'),
        _box([15.0, -0.6, 7.0], [16.6, 1.0, 9.0], 'vorn'),
        # Inner cross-spokes & miniature gear hub
        _box([7.5, -1.8, 7.6], [8.5, 17.8, 8.4], 'trim'),
        _box([-1.8, 7.5, 7.6], [17.8, 8.5, 8.4], 'trim'),
        _box([6.2, 6.2, 7.2], [9.8, 9.8, 8.8], 'dread'),
    ]
    return els


def _build_wing_els(right=True):
    """Layered seraphic/clockwork wing extending outward from shoulder origin (8, 8, 8)."""
    s = -1.0 if right else 1.0  # right extends toward -X, left extends toward +X
    def bx(x0, y0, z0, x1, y1, z1, tex):
        ax0, ax1 = 8.0 + s * x0, 8.0 + s * x1
        if ax0 > ax1:
            ax0, ax1 = ax1, ax0
        return _box([ax0, y0, z0], [ax1, y1, z1], tex)

    return [
        # Upper gilded wing-spar
        bx(0.2, 8.2, 7.4, 6.4, 10.2, 8.8, 'trim'),
        bx(5.8, 9.4, 7.4, 13.0, 11.4, 8.8, 'trim'),
        bx(12.2, 10.6, 7.5, 18.8, 12.2, 8.7, 'crys'),
        # Alien Vorn chevron energy spine along mid-wing
        bx(4.0, 7.8, 7.3, 10.4, 9.2, 8.9, 'vorn'),
        # Stepped blocky pinion feathers (4 descending tiers)
        bx(1.2, 4.4, 7.6, 5.4, 8.6, 8.5, 'wing'),
        bx(4.8, 2.2, 7.6, 9.2, 9.4, 8.5, 'wing'),
        bx(8.6, 3.6, 7.6, 13.2, 10.2, 8.5, 'wing'),
        bx(12.6, 5.8, 7.6, 17.6, 11.2, 8.5, 'wing'),
        # Lower shadow-feather secondary tier
        bx(2.0, -0.4, 7.8, 5.6, 4.8, 8.4, 'dread'),
        bx(5.8, -1.6, 7.8, 9.4, 3.0, 8.4, 'dread'),
        bx(9.4, 0.4, 7.8, 12.8, 4.4, 8.4, 'dread'),
    ]


def _build_armr_els():
    """Right gauntleted arm + Pendulum Chrono-Scythe (pivoted near shoulder 8, 12, 8)."""
    return [
        # Arm & gilded gauntlet
        _box([6.6, 4.0, 6.8], [9.4, 12.4, 9.6], 'plate'),
        _box([6.4, 3.6, 6.5], [9.6, 6.2, 9.9], 'trim'),
        # Long Chrono-Scythe haft held forward/vertical
        _box([7.3, -6.4, 2.8], [8.7, 15.8, 4.2], 'dread'),
        _box([7.1, 14.6, 2.5], [8.9, 16.8, 4.5], 'trim'),
        _box([7.2, -7.8, 2.6], [8.8, -5.8, 4.4], 'crys'),
        # Curved blocky crescent scythe blade sweeping forward (-Z)
        _box([7.4, 14.8, -3.4], [8.6, 17.6, 3.2], 'trim'),
        _box([7.5, 13.0, -8.2], [8.5, 16.4, -2.6], 'crys'),
        _box([7.6, 10.0, -11.4], [8.4, 13.8, -7.2], 'crys'),
        _box([7.6, 14.2, -5.2], [8.4, 15.6, -1.4], 'vorn'),  # alien energy conduit edge
    ]


def _build_arml_els():
    """Left gauntleted arm + Levitating Astral Hourglass (pivoted near shoulder 8, 12, 8)."""
    return [
        # Arm & gilded gauntlet
        _box([6.6, 4.2, 6.8], [9.4, 12.4, 9.6], 'plate'),
        _box([6.4, 3.8, 6.5], [9.6, 6.2, 9.9], 'trim'),
        # Floating Astral Hourglass just in front of left hand
        _box([5.6, 6.6, 1.4], [10.4, 7.8, 6.2], 'trim'),   # top cap
        _box([5.6, 0.2, 1.4], [10.4, 1.4, 6.2], 'trim'),   # bottom cap
        _box([6.2, 4.4, 2.0], [9.8, 6.6, 5.6], 'crys'),    # upper diamond bulb
        _box([7.1, 3.4, 2.9], [8.9, 4.6, 4.7], 'vorn'),    # pinched Vorn neck
        _box([6.2, 1.4, 2.0], [9.8, 3.6, 5.6], 'crys'),    # lower diamond bulb
        # Twin thin golden pillars framing the hourglass
        _box([5.8, 1.4, 1.6], [6.5, 6.6, 2.3], 'trim'),
        _box([9.5, 1.4, 5.3], [10.2, 6.6, 6.0], 'trim'),
    ]


def _build_clock_item_els():
    """Chronometer of World's End — ornate 3D pocket-clock + diamond prism + Dread rim + Vorn inlay."""
    return [
        # Outer dark dread casing
        _box([3.2, 2.2, 6.4], [12.8, 11.8, 9.6], 'dread'),
        # Gilded bezel frame
        _box([2.8, 3.2, 6.2], [13.2, 10.8, 9.8], 'trim'),
        _box([4.2, 1.8, 6.2], [11.8, 12.2, 9.8], 'trim'),
        # Front & back luminous clock face
        _box([4.2, 3.2, 5.9], [11.8, 10.8, 10.1], 'visor'),
        # Top crown winder & ring
        _box([6.8, 12.0, 7.0], [9.2, 14.0, 9.0], 'trim'),
        _box([6.0, 13.8, 7.3], [10.0, 15.2, 8.7], 'crys'),
        # Side diamond & Vorn alien wing-tabs
        _box([1.2, 5.8, 7.0], [3.0, 8.2, 9.0], 'crys'),
        _box([13.0, 5.8, 7.0], [14.8, 8.2, 9.0], 'vorn'),
        # Bottom diamond pendulum charm
        _box([7.0, 0.2, 7.2], [9.0, 2.0, 8.8], 'crys'),
    ]


def _build_figurine_els():
    """Compact miniature figurine of World's End (for Display Cases & Follower Dex)."""
    return [
        # Pedestal base
        _box([3.0, 0.0, 3.0], [13.0, 1.4, 13.0], 'dread'),
        _box([3.6, 1.2, 3.6], [12.4, 2.0, 12.4], 'trim'),
        # Cloak & body
        _box([6.2, 2.0, 6.4], [9.8, 6.6, 9.6], 'dread'),
        _box([5.4, 6.2, 6.0], [10.6, 10.6, 10.0], 'plate'),
        _box([7.0, 7.2, 5.6], [9.0, 9.6, 6.3], 'crys'),
        # Pauldrons with Vorn dots
        _box([3.8, 9.0, 6.2], [5.6, 10.8, 9.8], 'vorn'),
        _box([10.4, 9.0, 6.2], [12.2, 10.8, 9.8], 'vorn'),
        # Head & clock visor & crown horns
        _box([5.6, 10.8, 5.8], [10.4, 15.2, 10.2], 'plate'),
        _box([6.0, 11.2, 5.5], [10.0, 14.8, 6.0], 'visor'),
        _box([7.2, 15.0, 5.6], [8.8, 16.6, 6.8], 'crys'),
        _box([4.8, 15.0, 6.8], [6.0, 17.2, 8.2], 'trim'),
        _box([10.0, 15.0, 6.8], [11.2, 17.2, 8.2], 'trim'),
        # Back astronomical halo
        _box([3.6, 8.6, 10.8], [12.4, 17.4, 11.6], 'trim'),
        _box([4.6, 9.6, 10.6], [11.4, 16.4, 11.8], 'dread'),
        _box([7.2, 17.2, 10.6], [8.8, 19.0, 11.8], 'crys'),
        # Sculpted mini wings
        _box([-0.6, 6.8, 9.4], [5.2, 11.4, 10.4], 'wing'),
        _box([10.8, 6.8, 9.4], [16.6, 11.4, 10.4], 'wing'),
        # Mini scythe & hourglass
        _box([3.2, 3.0, 4.4], [4.2, 12.6, 5.4], 'trim'),
        _box([3.2, 11.2, 1.4], [4.2, 13.0, 5.0], 'crys'),
        _box([11.4, 5.4, 4.4], [13.4, 8.4, 6.4], 'crys'),
    ]


def _build_chibi_doll_els(gold=False):
    """True chibi doll (kh ~ 1.55: huge adorable blocky clock-face head + stubby cloak + cute wings!)."""
    p = 'trim' if gold else 'plate'
    d = 'trim' if gold else 'dread'
    c = 'trim' if gold else 'crys'
    v = 'trim' if gold else 'visor'
    w = 'trim' if gold else 'wing'
    vn = 'trim' if gold else 'vorn'
    return [
        # Stubby little seated robe body (y 0..6)
        _box([5.0, 0.0, 5.6], [11.0, 5.6, 10.4], d),
        _box([5.2, 2.2, 5.2], [10.8, 5.8, 10.8], p),
        _box([7.0, 3.0, 4.8], [9.0, 5.0, 5.5], c),
        # Cute stubby arms & tiny hourglass
        _box([3.4, 2.4, 6.0], [5.4, 5.2, 9.2], p),
        _box([10.6, 2.4, 6.0], [12.6, 5.2, 9.2], p),
        _box([11.0, 1.8, 4.2], [13.2, 4.6, 6.4], c),
        # Big chibi head (y 5.6..15.2 -> head ~9.6u, body ~5.6u -> classic chibi ratio!)
        _box([3.0, 5.6, 3.4], [13.0, 15.2, 12.6], p),
        _box([3.8, 6.4, 3.0], [12.2, 14.4, 3.8], v),
        # Cute crown horns & forehead gem
        _box([6.8, 14.8, 3.0], [9.2, 17.0, 4.4], c),
        _box([2.2, 14.4, 5.6], [4.0, 17.8, 7.6], 'trim'),
        _box([12.0, 14.4, 5.6], [13.8, 17.8, 7.6], 'trim'),
        _box([5.2, 15.0, 3.4], [6.6, 16.2, 4.4], vn),
        _box([9.4, 15.0, 3.4], [10.8, 16.2, 4.4], vn),
        # Mini chibi wings & halo behind head
        _box([-0.4, 4.2, 10.0], [4.4, 8.6, 11.2], w),
        _box([11.6, 4.2, 10.0], [16.4, 8.6, 11.2], w),
        _box([4.0, 9.6, 12.8], [12.0, 17.4, 13.6], 'trim'),
    ]


# ============================================================================ Head Portrait PNG (16x16)
def write_head_icon(path):
    """Crisp 16x16 pixel-art portrait of World's End for Crew HUD, Menus, Partner Wheel & Dex."""
    # Colors
    BG = (0, 0, 0, 0)
    HO = _hex('#dce4ee') + (255,)   # platinum hood
    HS = _hex('#9aa6ba') + (255,)   # hood shadow
    GD = _hex('#f0c448') + (255,)   # gold crown/bezel
    GS = _hex('#a87e22') + (255,)   # gold shadow
    DK = _hex('#140d1c') + (255,)   # dark clock face
    GL = _hex('#fff2a6') + (255,)   # luminous clock hands / eye
    DM = _hex('#68f0ff') + (255,)   # diamond forehead prism
    VN = _hex('#48f088') + (255,)   # subtle Vorn emerald stud
    RD = _hex('#e83858') + (255,)   # subtle Dread crimson rim
    rows = [[BG for _ in range(16)] for _ in range(16)]
    # Crown horns & diamond crest (rows 0..3)
    for x in (2, 13):
        rows[0][x] = GD; rows[1][x] = GD
    for x in (3, 12):
        rows[1][x] = GD; rows[2][x] = GS
    rows[0][7] = DM; rows[0][8] = DM
    rows[1][7] = DM; rows[1][8] = DM
    rows[1][6] = VN; rows[1][9] = VN
    for x in range(3, 13):
        rows[2][x] = GD if x not in (7, 8) else DM
    # Hood outer frame (rows 3..14)
    for y in range(3, 15):
        for x in range(2, 14):
            if y == 3:
                rows[y][x] = HO if 3 <= x <= 12 else HS
            elif x in (2, 13):
                rows[y][x] = HS if y > 9 else HO
            elif x in (3, 12) or y == 14:
                rows[y][x] = GD if y in (4, 13) else (RD if x == 12 and y >= 9 else GS)
            else:
                rows[y][x] = DK
    # Clock dial ticks & hands inside face (x 4..11, y 4..13)
    for (x, y) in ((7, 4), (8, 4), (7, 13), (8, 13), (4, 8), (4, 9), (11, 8), (11, 9)):
        rows[y][x] = GD
    # Center luminous hub + clock hands (pointing up & angled right-down)
    for (x, y) in ((7, 8), (8, 8), (7, 9), (8, 9)):
        rows[y][x] = GL
    for y in (5, 6, 7):
        rows[y][7] = GL
    for (x, y) in ((9, 7), (10, 6)):
        rows[y][x] = GL
    for (x, y) in ((5, 6), (10, 11)):
        rows[y][x] = VN
    # Chin trim
    for x in range(4, 12):
        rows[15][x] = GS if x in (4, 11) else GD
    _save_png(path, 16, 16, rows)


# ============================================================================ Session extra art assets
def _build_session_extras(rp, pref):
    tex_dir = os.path.join(rp, 'assets', 'bm', 'textures', *pref.strip('/').split('/'))

    # 1. Holy Essence (dedicated radiant golden-white crystalline prism vial!)
    _tex_crystal(os.path.join(tex_dir, 'we_holy_core.png'), '#ffe878', '#ffffff', '#b8f0ff', 9101)
    _tex_trim(os.path.join(tex_dir, 'we_holy_gold.png'), '#f8cc4c', '#7a5210', 9102)
    holy_tex = {'c': f'bm:{pref}we_holy_core', 'g': f'bm:{pref}we_holy_gold'}
    holy_els = [
        _box([5.4, 2.0, 5.4], [10.6, 11.4, 10.6], 'c'),
        _box([4.8, 4.4, 4.8], [11.2, 9.0, 11.2], 'c'),
        _box([6.4, 0.4, 6.4], [9.6, 2.2, 9.6], 'g'),
        _box([6.4, 11.2, 6.4], [9.6, 13.6, 9.6], 'g'),
        _box([5.6, 13.4, 5.6], [10.4, 14.8, 10.4], 'g'),
        # Twin radiant halo rings around the crystal
        _box([3.0, 6.2, 7.2], [13.0, 7.4, 8.8], 'g'),
        _box([7.2, 6.2, 3.0], [8.8, 7.4, 13.0], 'g'),
    ]
    _write_item_and_model(rp, 'holy_essence', holy_tex, holy_els)

    # 2. Axiom Holy Lightning Spire (axf_hbolt) & Sanctified Arc Rune Ring (axf_hrune)
    _tex_crystal(os.path.join(tex_dir, 'axf_holy_arc.png'), '#fff080', '#ffffff', '#8ef4ff', 9201)
    _tex_trim(os.path.join(tex_dir, 'axf_holy_rim.png'), '#f6d25a', '#48340c', 9202)
    hb_tex = {'a': f'bm:{pref}axf_holy_arc', 'r': f'bm:{pref}axf_holy_rim'}
    hbolt_els = [
        _box([6.8, -14.0, 6.8], [9.2, 2.0, 9.2], 'a'),
        _box([5.8, 1.0, 6.8], [8.6, 16.0, 9.2], 'a'),
        _box([7.4, 15.0, 6.8], [10.2, 30.0, 9.2], 'a'),
        _box([4.2, -14.5, 4.2], [11.8, -12.8, 11.8], 'r'),
    ]
    _write_item_and_model(rp, 'axf_hbolt', hb_tex, hbolt_els)

    hrune_els = [
        _box([-6.0, 0.2, -6.0], [22.0, 1.2, -4.4], 'r'),
        _box([-6.0, 0.2, 20.4], [22.0, 1.2, 22.0], 'r'),
        _box([-6.0, 0.2, -4.4], [-4.4, 1.2, 20.4], 'r'),
        _box([20.4, 0.2, -4.4], [22.0, 1.2, 20.4], 'r'),
        _box([-2.0, 0.4, -2.0], [18.0, 1.0, -0.8], 'a'),
        _box([-2.0, 0.4, 16.8], [18.0, 1.0, 18.0], 'a'),
        _box([-2.0, 0.4, -0.8], [-0.8, 1.0, 16.8], 'a'),
        _box([16.8, 0.4, -0.8], [18.0, 1.0, 16.8], 'a'),
        _box([6.8, 0.3, -4.4], [9.2, 1.1, 20.4], 'a'),
        _box([-4.4, 0.3, 6.8], [20.4, 1.1, 9.2], 'a'),
    ]
    _write_item_and_model(rp, 'axf_hrune', hb_tex, hrune_els)

    # 3. Dread Shadow Hole-Escape Abyssal Fissure Ring (dsh_sink_ring)
    _tex_dread_shadow(os.path.join(tex_dir, 'dsh_sink_core.png'), '#0a0410', '#e82048', 9301)
    _tex_crystal(os.path.join(tex_dir, 'dsh_sink_glow.png'), '#d81c44', '#ff6482', '#6a1030', 9302)
    ds_tex = {'d': f'bm:{pref}dsh_sink_core', 'g': f'bm:{pref}dsh_sink_glow'}
    ds_els = [
        _box([-6.0, 0.1, -6.0], [22.0, 1.0, 22.0], 'd'),
        _box([-8.0, 0.2, 2.0], [-4.5, 1.4, 14.0], 'g'),
        _box([20.5, 0.2, 2.0], [24.0, 1.4, 14.0], 'g'),
        _box([2.0, 0.2, -8.0], [14.0, 1.4, -4.5], 'g'),
        _box([2.0, 0.2, 20.5], [14.0, 1.4, 24.0], 'g'),
        _box([-2.0, 0.6, -2.0], [18.0, 1.2, 18.0], 'd'),
    ]
    _write_item_and_model(rp, 'dsh_sink_ring', ds_tex, ds_els)

    # 4. Elite Vorn Hole-Escape Orbital Recall Pad (vel_beacon_ring)
    _tex_vorn_inlay(os.path.join(tex_dir, 'vel_pad_base.png'), '#141c24', '#48ff78', '#40e8ff')
    _tex_crystal(os.path.join(tex_dir, 'vel_pad_beam.png'), '#48ff78', '#d8fff0', '#40e8ff', 9401)
    vb_tex = {'p': f'bm:{pref}vel_pad_base', 'b': f'bm:{pref}vel_pad_beam'}
    vb_els = [
        _box([-4.0, 0.1, -4.0], [20.0, 1.2, -1.6], 'p'),
        _box([-4.0, 0.1, 17.6], [20.0, 1.2, 20.0], 'p'),
        _box([-4.0, 0.1, -1.6], [-1.6, 1.2, 17.6], 'p'),
        _box([17.6, 0.1, -1.6], [20.0, 1.2, 17.6], 'p'),
        _box([-5.0, 0.4, -5.0], [-1.0, 2.2, -1.0], 'b'),
        _box([17.0, 0.4, -5.0], [21.0, 2.2, -1.0], 'b'),
        _box([-5.0, 0.4, 17.0], [-1.0, 2.2, 21.0], 'b'),
        _box([17.0, 0.4, 17.0], [21.0, 2.2, 21.0], 'b'),
        _box([5.5, 0.2, 5.5], [10.5, 1.0, 10.5], 'b'),
    ]
    _write_item_and_model(rp, 'vel_beacon_ring', vb_tex, vb_els)

    # 5. World's End Ground-Forge Convergence Orb (we_forge_orb)
    fo_tex = {
        'c': f'bm:{pref}we_crys_div',
        'g': f'bm:{pref}we_trim_div',
        'v': f'bm:{pref}we_vorn_twi',
        'd': f'bm:{pref}we_dread_drd',
    }
    fo_els = [
        _box([4.2, 4.2, 4.2], [11.8, 11.8, 11.8], 'c'),
        _box([3.0, 7.0, 3.0], [13.0, 9.0, 13.0], 'g'),
        _box([7.0, 3.0, 3.0], [9.0, 13.0, 13.0], 'v'),
        _box([3.0, 3.0, 7.0], [13.0, 13.0, 9.0], 'd'),
    ]
    _write_item_and_model(rp, 'we_forge_orb', fo_tex, fo_els)


# ============================================================================ main entry point
def apply(rp):
    """Generates all World's End models/textures + session art assets into `rp`."""
    pref = _atlas_prefix(rp)
    tex_dir = os.path.join(rp, 'assets', 'bm', 'textures', *pref.strip('/').split('/'))
    os.makedirs(tex_dir, exist_ok=True)

    body_els = _build_body_els()
    head_els = _build_head_els()
    halo_els = _build_halo_els()
    wingr_els = _build_wing_els(right=True)
    wingl_els = _build_wing_els(right=False)
    armr_els = _build_armr_els()
    arml_els = _build_arml_els()

    n_models = 0
    for idx, (pal, (primary, trim, crys, dark, alien, visor, tip)) in enumerate(PALETTES.items()):
        seed = 8100 + idx * 31
        split = (pal == 'twi')
        dread = (pal in ('drd', 'c3'))
        _tex_plate(os.path.join(tex_dir, f'we_plate_{pal}.png'), primary, trim, dark, seed + 1, split_twi=split)
        _tex_trim(os.path.join(tex_dir, f'we_trim_{pal}.png'), trim, dark, seed + 2)
        _tex_crystal(os.path.join(tex_dir, f'we_crys_{pal}.png'), crys, visor, alien, seed + 3)
        _tex_clock_visor(os.path.join(tex_dir, f'we_visor_{pal}.png'), dark, trim, visor, alien, dread=dread)
        _tex_vorn_inlay(os.path.join(tex_dir, f'we_vorn_{pal}.png'), dark, alien, crys)
        _tex_dread_shadow(os.path.join(tex_dir, f'we_dread_{pal}.png'), dark, tip, seed + 6)
        _tex_wing(os.path.join(tex_dir, f'we_wing_{pal}.png'), primary, trim, tip, alien, split_twi=split)

        tm = _tex_map(pref, pal)
        for part_name, els in (
            ('body', body_els), ('head', head_els), ('halo', halo_els),
            ('wingr', wingr_els), ('wingl', wingl_els), ('armr', armr_els), ('arml', arml_els),
        ):
            _write_item_and_model(rp, f'we_{part_name}_{pal}', tm, els)
            n_models += 1

    # Summon item (Chronometer of World's End), Figurine (Display Case / Dex), Chibi Dolls
    clock_disp = {
        'gui': {'rotation': [18, 25, 0], 'translation': [0, 0.5, 0], 'scale': [1.05, 1.05, 1.05]},
        'ground': {'scale': [0.55, 0.55, 0.55]},
        'thirdperson_righthand': {'rotation': [20, 0, 0], 'translation': [0, 2, 1], 'scale': [0.55, 0.55, 0.55]},
        'firstperson_righthand': {'rotation': [10, 15, 0], 'translation': [1, 2, 0], 'scale': [0.55, 0.55, 0.55]},
    }
    _write_item_and_model(rp, 'worlds_end_clock', _tex_map(pref, 'twi'), _build_clock_item_els(), clock_disp)
    _write_item_and_model(rp, 'we_figurine', _tex_map(pref, 'div'), _build_figurine_els(), clock_disp)
    _write_item_and_model(rp, 'we_figurine_sh', _tex_map(pref, 'sh'), _build_figurine_els(), clock_disp)
    _write_item_and_model(rp, 'worlds_end_doll', _tex_map(pref, 'div'), _build_chibi_doll_els(gold=False), clock_disp)
    _write_item_and_model(rp, 'worlds_end_gdoll', _tex_map(pref, 'c1'), _build_chibi_doll_els(gold=True), clock_disp)
    n_models += 5

    _build_session_extras(rp, pref)
    n_models += 6

    print(f'worldsend_art: generated {n_models} blocky models + textures (atlas={pref})')
    return n_models


if __name__ == '__main__':
    import sys
    if len(sys.argv) >= 2:
        apply(sys.argv[1])
    if len(sys.argv) >= 3:
        write_head_icon(sys.argv[2])
