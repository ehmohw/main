"""8.3k Full Claude-Parity Art & Advancement Generator:
  1. Shiny Charm (`bm:shiny_charm`) — crisp 16x16 sparkling starlight prism charm
  2. 10 Bond 18 Framed Portraits (`bm:portrait_<key>`) matching Claude's exact 3D wood+gold frame
  3. 10 Bond 30 Matching Player Cosmetics (`bm:match_<key>`) — bespoke 3D blocky head/back wearables
  4. 10 Bond 100 Heirlooms (`bm:hl_<key>`) — crisp 16x16 pixel-art icons
  5. 8 Chibi & Golden Dolls (`bm:doll_<key>`, `bm:gold_doll_<key>`) for #85-#88 (weevil, bloop, kitsy, brasswork)
  6. Story Advancements for all 10 new followers (recruit, shiny, 14 duos + 4 trios) + `bmcompanion:shiny_charm`
"""
from __future__ import annotations
import json, math, pathlib, struct, zlib


def _encode_png(w: int, h: int, pixels: list[tuple[int, int, int, int]]) -> bytes:
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        row = pixels[y * w:(y + 1) * w]
        for r, g, b, a in row:
            raw.extend((r & 255, g & 255, b & 255, a & 255))
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF)
    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(bytes(raw), 6)) + chunk(b'IEND', b'')


def _decode_png(data: bytes) -> tuple[int, int, list[tuple[int, int, int, int]]]:
    assert data[:8] == b'\x89PNG\r\n\x1a\n'
    pos = 8
    w = h = bd = ct = 0
    idat = bytearray()
    plte = None
    trns = None
    while pos < len(data):
        ln = struct.unpack('>I', data[pos:pos + 4])[0]
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + ln]
        pos += 12 + ln
        if tag == b'IHDR':
            w, h, bd, ct = struct.unpack('>IIBB', body[:10])
        elif tag == b'PLTE':
            plte = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif tag == b'tRNS':
            trns = body
        elif tag == b'IDAT':
            idat.extend(body)
        elif tag == b'IEND':
            break
    raw = zlib.decompress(bytes(idat))
    bpp = {6: 4, 2: 3, 4: 2, 0: 1, 3: 1}[ct]
    stride = w * bpp
    recon = bytearray(h * stride)
    src = 0
    for y in range(h):
        ft = raw[src]; src += 1
        row_off = y * stride
        for i in range(stride):
            x = raw[src]; src += 1
            a = recon[row_off + i - bpp] if i >= bpp else 0
            b = recon[row_off - stride + i] if y > 0 else 0
            c = recon[row_off - stride + i - bpp] if (y > 0 and i >= bpp) else 0
            if ft == 0: val = x
            elif ft == 1: val = (x + a) & 255
            elif ft == 2: val = (x + b) & 255
            elif ft == 3: val = (x + ((a + b) >> 1)) & 255
            else:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                val = (x + pr) & 255
            recon[row_off + i] = val
    out = []
    for y in range(h):
        off = y * stride
        for x in range(w):
            p = off + x * bpp
            if ct == 6: out.append((recon[p], recon[p + 1], recon[p + 2], recon[p + 3]))
            elif ct == 2: out.append((recon[p], recon[p + 1], recon[p + 2], 255))
            elif ct == 4: out.append((recon[p], recon[p], recon[p], recon[p + 1]))
            elif ct == 0: out.append((recon[p], recon[p], recon[p], 255))
            elif ct == 3:
                idx = recon[p]
                r, g, b = plte[idx] if plte and idx < len(plte) else (0, 0, 0)
                a = trns[idx] if trns and idx < len(trns) else 255
                out.append((r, g, b, a))
    return w, h, out


def _resize_nn(sw: int, sh: int, px: list[tuple[int, int, int, int]], dw: int, dh: int) -> list[tuple[int, int, int, int]]:
    return [px[(y * sh // dh) * sw + (x * sw // dw)] for y in range(dh) for x in range(dw)]


def _blit_alpha(dw: int, dh: int, dst: list[tuple[int, int, int, int]], sw: int, sh: int, src: list[tuple[int, int, int, int]], ox: int, oy: int) -> None:
    for y in range(sh):
        dy = oy + y
        if not (0 <= dy < dh): continue
        for x in range(sw):
            dx = ox + x
            if not (0 <= dx < dw): continue
            sr, sg, sb, sa = src[y * sw + x]
            if sa == 0: continue
            if sa >= 255:
                dst[dy * dw + dx] = (sr, sg, sb, 255)
            else:
                dr, dg, db, da = dst[dy * dw + dx]
                f = sa / 255.0
                dst[dy * dw + dx] = (int(sr * f + dr * (1 - f)), int(sg * f + dg * (1 - f)), int(sb * f + db * (1 - f)), min(255, sa + da))


def _grid16(rows: list[str], pal: dict[str, tuple[int, int, int, int]]) -> bytes:
    px = [(0, 0, 0, 0)] * (16 * 16)
    for y, row in enumerate(rows[:16]):
        for x, ch in enumerate(row[:16]):
            if ch in pal:
                px[y * 16 + x] = pal[ch]
    return _encode_png(16, 16, px)

KEYS = [
    'worldsend', 'maw', 'starmage', 'pipshark', 'chubby',
    'creeper', 'weevil', 'bloop', 'kitsy', 'brasswork'
]

# Follower metadata: key -> (name, title, recruit_desc, recruit_icon_model, shiny_name, bg_top, bg_bot, accent)
META = {
    'worldsend': ("World's End", 'The Eleventh Hour',
                  "Ground-forge Dread, Shadow, Holy Essence and Vorn DNA to awaken World's End",
                  'bm:worlds_end_clock', 'Astral Celestial', (22, 24, 42), (48, 44, 72), (232, 212, 140)),
    'maw': ('The Cerulean Maw', 'Haunted Flagship',
            'Reunite Tullius with his living frozen ghost ship on the high seas',
            'bm:maw_wheel', 'Abyssal Midnight Gold', (12, 34, 58), (22, 72, 108), (74, 212, 240)),
    'starmage': ('Lyra', 'Starlight Under the Hood',
                 'Show the Hexbound Token under a starlit sky and befriend Lyra',
                 'bm:starmage_grimoire', 'Celestial Dawn', (30, 18, 56), (68, 42, 114), (200, 168, 255)),
    'pipshark': ('Chomping Pipshark', 'School of One',
                 'Win the trust of the schooling Chomping Pipshark in deep waters',
                 'bm:pipshark_tooth', 'Abyssal Opal', (10, 44, 70), (24, 96, 134), (74, 184, 232)),
    'chubby': ('Chubby', 'Frosty Biceps',
               'Dance through the snow and earn the loyalty of Chubby the Snowman',
               'bm:chubby_tophat', 'Aurora Borealis', (26, 48, 72), (76, 122, 162), (200, 240, 255)),
    'creeper': ('Sir Sizzle', 'Most Civilized',
                'Befriend the monocled gentleman creeper, Sir Sizzle',
                'bm:creeper_monocle', 'Gilded Storm', (16, 46, 26), (42, 102, 54), (92, 232, 106)),
    'weevil': ('Senor Weevil', 'Knight of the Orchard',
               'Bring orchard bounty to the Pale Garden and recruit Senor Weevil',
               'bm:weevil_acorn', 'Royal Lapis & Gold', (44, 34, 18), (94, 68, 34), (232, 168, 74)),
    'bloop': ('The Bloop', 'Echo of the Abyss',
              'Answer the deep-sea sonar call and befriend The Bloop',
              'bm:bloop_shell', 'Imperial Violet & Pearl', (10, 32, 48), (22, 82, 102), (58, 216, 232)),
    'kitsy': ('Kitsie', 'Keeper of Four Seasons',
              'Meet Kitsie, inheritor of Pearlman\'s Seasonal Earth Gem',
              'bm:kitsy_bell', 'Moon-Silver Celestial', (52, 28, 38), (112, 66, 54), (255, 176, 122)),
    'brasswork': ('Aurelius-IX', 'Clockwork Masterpiece',
                  'Calibrate Vivienne Vault\'s golden steampunk automaton, Aurelius-IX',
                  'bm:brasswork_key', 'Sovereign Platinum-Gold', (48, 34, 16), (104, 76, 34), (232, 192, 90)),
}


def _item_def(model: str) -> bytes:
    return json.dumps({'model': {'type': 'minecraft:model', 'model': model}}).encode('utf-8')


def _gen_model(tex: str) -> bytes:
    return json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': tex}}).encode('utf-8')


# ================================================================ 1. SHINY CHARM + 10 HEIRLOOMS (16x16 icons)
def build_icons(rp: pathlib.Path) -> None:
    icons: dict[str, bytes] = {}

    # Shiny Charm: sparkling platinum/gold 4-point star prism with iridescent heart + clasp
    icons['shiny_charm'] = _grid16([
        '......kkkk......',
        '.....kSSSSk.....',
        '.....kS..Sk.....',
        '......kWWk......',
        '......kGGk......',
        '.....kGWWGk.....',
        '....kGCCCCGk....',
        '..kkGCWWWWCGkk..',
        '.kGGCWPPPPWCGGk.',
        '..kkGCWWWWCGkk..',
        '....kGCCCCGk....',
        '.....kGWWGk.....',
        '..W...kGGk...W..',
        '......kGGk......',
        '.......kk.......',
        '................',
    ], {
        'k': (24, 20, 38, 255),
        'S': (210, 224, 240, 255),
        'W': (255, 255, 255, 255),
        'G': (255, 220, 96, 255),
        'C': (146, 240, 255, 255),
        'P': (255, 168, 232, 255),
    })

    # hl_worldsend: Hourglass of the Eleventh Hour
    icons['hl_worldsend'] = _grid16([
        '................',
        '...kkkkkkkkkk...',
        '...kGGGGGGGGk...',
        '....kPPPPPPk....',
        '....kPCCCCPk....',
        '.....kPCCPk.....',
        '......kCCk......',
        '.......kCk......',
        '......kWWk......',
        '.....kPWWPk.....',
        '....kPCCCCPk....',
        '....kPCCCCPk....',
        '...kGGGGGGGGk...',
        '...kkkkkkkkkk...',
        '................',
        '................',
    ], {
        'k': (22, 20, 32, 255),
        'G': (236, 198, 92, 255),
        'P': (224, 230, 242, 255),
        'C': (112, 236, 244, 255),
        'W': (240, 255, 255, 255),
    })

    # hl_maw: Phantom Ship's Anchor
    icons['hl_maw'] = _grid16([
        '......kkkk......',
        '.....kCCCCk.....',
        '.....kC..Ck.....',
        '......kCCk......',
        '...kkkBBBBkkk...',
        '...kCCCCCCCCk...',
        '......kBBk......',
        '......kBCk......',
        '..kk..kBBk..kk..',
        '.kCCk.kBCk.kCCk.',
        '.kBCk.kBBk.kCBk.',
        '..kBBkkCCkkBBk..',
        '...kBBBBBBBBk...',
        '....kkCCCCkk....',
        '......kkkk......',
        '................',
    ], {
        'k': (10, 22, 36, 255),
        'B': (38, 98, 146, 255),
        'C': (120, 236, 255, 255),
    })

    # hl_starmage: Constellation Grimoire
    icons['hl_starmage'] = _grid16([
        '................',
        '....kkkkkkkkk...',
        '...kPPPPPPPPPkk.',
        '..kGPPPWWPPPPPpk',
        '..kGPPWWWWPPPPpk',
        '..kGPPPWWPPPPPpk',
        '..kGPPPPPPPPPPpk',
        '..kGPPPGPPPPPPpk',
        '..kGPPPPPPWPPPpk',
        '..kGPPPWWPPPPPpk',
        '..kGPPPPPPPPPPpk',
        '..kGKKKKKKKKKKk.',
        '...kYYYYYYYYYYk.',
        '....kkkkkkkkkk..',
        '................',
        '................',
    ], {
        'k': (26, 16, 48, 255),
        'K': (54, 34, 92, 255),
        'P': (112, 72, 186, 255),
        'p': (168, 128, 232, 255),
        'G': (246, 206, 98, 255),
        'W': (255, 250, 210, 255),
        'Y': (236, 224, 198, 255),
    })

    # hl_pipshark: Tide-Caller's Tooth
    icons['hl_pipshark'] = _grid16([
        '................',
        '.....kkkkkk.....',
        '....kCCCCCCk....',
        '...kCWWWWWWCk...',
        '...kWWWWWWWWk...',
        '....kWWWWWWk....',
        '....kWWSSWWk....',
        '.....kWWWWk.....',
        '.....kWSSWk.....',
        '......kWWk......',
        '......kWSk......',
        '.......kWk......',
        '.......kSk......',
        '........k.......',
        '................',
        '................',
    ], {
        'k': (16, 36, 56, 255),
        'C': (66, 206, 238, 255),
        'W': (246, 252, 255, 255),
        'S': (184, 214, 232, 255),
    })

    # hl_chubby: Starlight Snowglobe
    icons['hl_chubby'] = _grid16([
        '.....kkkkkk.....',
        '...kkBBBBBBkk...',
        '..kBBWBBBBBBBk..',
        '.kBBBBWWBBBBBBk.',
        '.kBBBWYYWBBWBBk.',
        '.kBBBBWWBBBBBBk.',
        '.kBWBBBBBBBBBWk.',
        '.kBBBBBGGGBBBBk.',
        '..kBBGGGGGGGBk..',
        '..kWWWWWWWWWWk..',
        '...kkkkkkkkkk...',
        '...kRRRRRRRRk...',
        '..kGGGGGGGGGGk..',
        '..kkkkkkkkkkkk..',
        '................',
        '................',
    ], {
        'k': (22, 32, 48, 255),
        'B': (158, 218, 248, 255),
        'W': (252, 254, 255, 255),
        'Y': (255, 236, 112, 255),
        'G': (46, 134, 68, 255),
        'R': (176, 42, 48, 255),
    })

    # hl_creeper: Polite Detonator
    icons['hl_creeper'] = _grid16([
        '................',
        '.....kkkkkk.....',
        '....kEEEEEEk....',
        '....kEWWWWOk....',
        '....kEEEEEEk....',
        '.....kGGGGk.....',
        '...kkkGGGGkkk...',
        '..kGGGGGGGGGGk..',
        '..kGkkGGGGkkGk..',
        '..kGkkGGGGkkGk..',
        '..kGGGGkkGGGGk..',
        '..kGGGkkkkGGGk..',
        '..kGGkRkkRkGGk..',
        '...kkRRRRRRkk...',
        '.....kkkkkk.....',
        '................',
    ], {
        'k': (16, 30, 18, 255),
        'E': (76, 232, 98, 255),
        'W': (210, 255, 214, 255),
        'O': (46, 166, 62, 255),
        'G': (214, 174, 68, 255),
        'R': (204, 38, 48, 255),
    })

    # hl_weevil: Orchard Flute
    icons['hl_weevil'] = _grid16([
        '................',
        '...........kkk..',
        '..........kGGGk.',
        '.........kGWWk..',
        '........kWWwk...',
        '.......kWWwk....',
        '......kWkwk.....',
        '.....kWWwk......',
        '....kWkwk...kk..',
        '...kWWwk...kRRk.',
        '..kWkwk....kRRk.',
        '.kWWwk......kk..',
        '.kwwk...........',
        '..kk............',
        '................',
        '................',
    ], {
        'k': (46, 28, 12, 255),
        'W': (224, 164, 82, 255),
        'w': (166, 108, 42, 255),
        'G': (86, 184, 68, 255),
        'R': (224, 54, 68, 255),
    })

    # hl_bloop: Abyssal Conch
    icons['hl_bloop'] = _grid16([
        '................',
        '......kkkkk.....',
        '....kkTTTTTkk...',
        '...kTTCCCCCCTk..',
        '..kTTCCkkkCCCTk.',
        '..kTCkkTTTkkCTk.',
        '..kTCkTCCCkTCTk.',
        '..kTCkTCkCkTCTk.',
        '...kTCkTTTkCTk..',
        '....kTTCCCCTk...',
        '.....kkTTTTk....',
        '.......kTTk.....',
        '........kTk.....',
        '.........k......',
        '................',
        '................',
    ], {
        'k': (8, 26, 38, 255),
        'T': (34, 122, 148, 255),
        'C': (96, 246, 255, 255),
    })

    # hl_kitsy: Seasonal Earth Prism
    icons['hl_kitsy'] = _grid16([
        '.......kk.......',
        '......kPPk......',
        '.....kPPPPk.....',
        '....kPPWWPPk....',
        '...kPPPWWSSSk...',
        '..kPPPPWWSSSSk..',
        '..kAAAAWWSSSSk..',
        '..kAAAAWWIIIIk..',
        '...kAAAWWIIIk...',
        '....kAAWWIIk....',
        '.....kAWWIk.....',
        '......kAIk......',
        '.......kk.......',
        '................',
        '................',
        '................',
    ], {
        'k': (34, 24, 34, 255),
        'P': (255, 168, 206, 255),  # Spring cherry pink
        'S': (255, 212, 76, 255),   # Summer sun gold
        'A': (236, 118, 42, 255),   # Autumn maple orange
        'I': (122, 214, 255, 255),  # Winter frost cyan
        'W': (255, 252, 240, 255),
    })

    # hl_brasswork: Grand Regulator Key
    icons['hl_brasswork'] = _grid16([
        '.....kkkkkk.....',
        '...kkGGGGGGkk...',
        '..kGGkYYYYkGGk..',
        '..kGkYRWWYkkGk..',
        '..kGkYRRRYkkGk..',
        '..kGGkYYYYkGGk..',
        '...kkGGGGGGkk...',
        '......kGGk......',
        '......kGYk......',
        '......kGGk......',
        '......kGYkkk....',
        '......kGGGGk....',
        '......kGYkkk....',
        '......kGGGGk....',
        '.......kkkk.....',
        '................',
    ], {
        'k': (36, 24, 10, 255),
        'G': (224, 172, 58, 255),
        'Y': (255, 224, 118, 255),
        'R': (218, 46, 68, 255),
        'W': (255, 220, 224, 255),
    })

    items_dir = rp / 'assets' / 'bm' / 'items'
    models_dir = rp / 'assets' / 'bm' / 'models' / 'item'
    tex_dir = rp / 'assets' / 'bm' / 'textures' / 'item'
    for d in (items_dir, models_dir, tex_dir):
        d.mkdir(parents=True, exist_ok=True)

    for name, png in icons.items():
        (items_dir / f'{name}.json').write_bytes(_item_def(f'bm:item/{name}'))
        (models_dir / f'{name}.json').write_bytes(_gen_model(f'bm:item/{name}'))
        (tex_dir / f'{name}.png').write_bytes(png)


# ================================================================ 2. 10 BOND 18 FRAMED PORTRAITS
def build_portraits(rp: pathlib.Path, heads_dir: pathlib.Path, portrait_template: dict) -> None:
    items_dir = rp / 'assets' / 'bm' / 'items'
    models_dir = rp / 'assets' / 'bm' / 'models' / 'item'
    tex_dir = rp / 'assets' / 'bm' / 'textures' / 'block' / 'portrait'
    for d in (items_dir, models_dir, tex_dir):
        d.mkdir(parents=True, exist_ok=True)

    for k in KEYS:
        _, _, _, _, _, top_c, bot_c, acc = META[k]
        px = [(0, 0, 0, 255)] * (32 * 32)
        for y in range(32):
            t = y / 31.0
            r = int(top_c[0] * (1 - t) + bot_c[0] * t)
            g = int(top_c[1] * (1 - t) + bot_c[1] * t)
            b = int(top_c[2] * (1 - t) + bot_c[2] * t)
            for x in range(32):
                dx, dy = (x - 15.5) / 16.0, (y - 15.5) / 16.0
                d = max(0.0, 1.0 - math.sqrt(dx * dx + dy * dy))
                px[y * 32 + x] = (min(255, int(r + acc[0] * 0.22 * d)), min(255, int(g + acc[1] * 0.22 * d)), min(255, int(b + acc[2] * 0.22 * d)), 255)
        # Gilded outer & inner mat border
        c0 = (acc[0], acc[1], acc[2], 255)
        c1 = (max(0, acc[0] - 60), max(0, acc[1] - 60), max(0, acc[2] - 60), 255)
        for i in range(32):
            px[i] = px[31 * 32 + i] = px[i * 32] = px[i * 32 + 31] = c0
        for i in range(1, 31):
            px[32 + i] = px[30 * 32 + i] = px[i * 32 + 1] = px[i * 32 + 30] = c1
        head_path = heads_dir / f'{k}.png'
        if head_path.exists():
            sw, sh, spx = _decode_png(head_path.read_bytes())
            hd = _resize_nn(sw, sh, spx, 24, 24)
            _blit_alpha(32, 32, px, 24, 24, hd, 4, 4)
        (tex_dir / f'{k}.png').write_bytes(_encode_png(32, 32, px))
        (items_dir / f'portrait_{k}.json').write_bytes(_item_def(f'bm:item/portrait_{k}'))
        mdl = json.loads(json.dumps(portrait_template))
        mdl['textures']['face'] = f'bm:block/portrait/{k}'
        mdl['textures']['particle'] = f'bm:block/portrait/{k}'
        (models_dir / f'portrait_{k}.json').write_bytes(json.dumps(mdl).encode('utf-8'))


# ================================================================ 3. 10 BOND 30 MATCHING COSMETICS (3D models!)
def _match_box(f, t, uv_idx, rot=None):
    # 16x16 palette atlas: 8x8 tiles of 2x2 pixels each (64 colors!)
    tx = (uv_idx % 8) * 2
    ty = (uv_idx // 8) * 2
    uv = [tx, ty, tx + 2, ty + 2]
    el = {
        'from': f, 'to': t,
        'faces': {side: {'uv': uv, 'texture': '#c'} for side in ('up', 'down', 'north', 'south', 'east', 'west')}
    }
    if rot is not None:
        el['rotation'] = rot
    return el


def build_matching(rp: pathlib.Path) -> None:
    # 16x16 palette atlas bm:block/match_83k (2x2 tiles per color index)
    pal = [
        (240, 206, 88),   # 0 gold
        (224, 232, 242),  # 1 platinum
        (98, 236, 246),   # 2 diamond cyan
        (24, 52, 82),     # 3 maw deep blue
        (68, 198, 234),   # 4 maw frost cyan
        (114, 72, 196),   # 5 lyra purple
        (255, 224, 118),  # 6 lyra star gold
        (248, 174, 232),  # 7 lyra pink
        (42, 146, 206),   # 8 pip shark blue
        (194, 238, 255),  # 9 pip belly
        (26, 26, 34),     # 10 chubby tophat black
        (48, 152, 66),    # 11 mistletoe green
        (216, 44, 56),    # 12 holly berry / bowtie red
        (68, 204, 88),    # 13 sizzle emerald
        (168, 112, 46),   # 14 weevil acorn brown
        (116, 72, 26),    # 15 weevil cap dark
        (18, 72, 96),     # 16 bloop deep ocean
        (66, 246, 255),   # 17 bloop neon sonar
        (255, 172, 208),  # 18 kitsy spring pink
        (255, 206, 76),   # 19 kitsy summer gold
        (232, 112, 40),   # 20 kitsy autumn orange
        (132, 214, 255),  # 21 kitsy winter ice
        (212, 156, 52),   # 22 brasswork brass
        (168, 92, 44),    # 23 brasswork copper
        (255, 255, 255),  # 24 pure white
    ]
    px = [(0, 0, 0, 0)] * (16 * 16)
    for idx, col in enumerate(pal):
        x0, y0 = (idx % 8) * 2, (idx // 8) * 2
        for dx in range(2):
            for dy in range(2):
                px[(y0 + dy) * 16 + (x0 + dx)] = (col[0], col[1], col[2], 255)

    tex_dir = rp / 'assets' / 'bm' / 'textures' / 'block'
    items_dir = rp / 'assets' / 'bm' / 'items'
    models_dir = rp / 'assets' / 'bm' / 'models' / 'item'
    for d in (tex_dir, items_dir, models_dir):
        d.mkdir(parents=True, exist_ok=True)
    (tex_dir / 'match_83k.png').write_bytes(_encode_png(16, 16, px))

    head_gui = {'gui': {'rotation': [20, 28, 0], 'translation': [0.0, -11.5, 0.0], 'scale': [1.35, 1.35, 1.35]}}
    back_gui = {'gui': {'rotation': [14, 206, 0], 'translation': [1.8, 5.4, 0.0], 'scale': [1.35, 1.35, 1.35]}}

    models: dict[str, tuple[dict, list[dict]]] = {
        'worldsend': (head_gui, [
            _match_box([3.2, 19.2, 3.2], [12.8, 20.1, 4.3], 0),
            _match_box([3.2, 19.2, 11.7], [12.8, 20.1, 12.8], 0),
            _match_box([3.2, 19.2, 4.3], [4.3, 20.1, 11.7], 0),
            _match_box([11.7, 19.2, 4.3], [12.8, 20.1, 11.7], 0),
            _match_box([7.3, 19.0, 2.5], [8.7, 20.6, 3.9], 2),
            _match_box([7.3, 19.0, 12.1], [8.7, 20.6, 13.5], 2),
            _match_box([2.5, 19.0, 7.3], [3.9, 20.6, 8.7], 1),
            _match_box([12.1, 19.0, 7.3], [13.5, 20.6, 8.7], 1),
        ]),
        'maw': (head_gui, [
            _match_box([2.6, 15.6, 2.6], [13.4, 16.5, 13.4], 3),
            _match_box([3.8, 16.5, 3.8], [12.2, 19.0, 12.2], 3),
            _match_box([3.4, 16.4, 3.4], [12.6, 17.2, 12.6], 4),
            _match_box([7.1, 17.2, 3.1], [8.9, 19.0, 4.1], 0),
        ]),
        'starmage': (head_gui, [
            _match_box([10.5, 15.8, 4.2], [12.8, 17.2, 6.4], 5),
            _match_box([11.2, 16.2, 3.8], [13.0, 18.0, 5.2], 6, {'axis': 'z', 'angle': 45, 'origin': [12.1, 17.1, 4.5]}),
            _match_box([11.8, 17.8, 4.4], [12.9, 18.9, 5.5], 7),
        ]),
        'pipshark': (head_gui, [
            _match_box([3.5, 15.5, 6.5], [12.5, 16.3, 9.5], 8),
            _match_box([7.3, 16.3, 6.4], [8.7, 20.2, 10.6], 8, {'axis': 'x', 'angle': -22.5, 'origin': [8, 16.3, 8.5]}),
            _match_box([7.5, 17.4, 7.6], [8.5, 19.6, 9.6], 9, {'axis': 'x', 'angle': -22.5, 'origin': [8, 16.3, 8.5]}),
        ]),
        'chubby': (head_gui, [
            _match_box([3.0, 15.6, 3.0], [13.0, 16.4, 13.0], 10),
            _match_box([4.4, 16.4, 4.4], [11.6, 21.8, 11.6], 10),
            _match_box([4.3, 16.5, 4.3], [11.7, 17.4, 11.7], 12),
            _match_box([9.2, 17.0, 3.6], [11.4, 18.6, 4.5], 11),
            _match_box([9.9, 17.4, 3.3], [10.8, 18.3, 4.2], 12),
        ]),
        'creeper': (head_gui, [
            _match_box([4.2, 11.2, 3.4], [7.2, 14.2, 4.1], 0),
            _match_box([4.8, 11.8, 3.2], [6.6, 13.6, 3.8], 13),
            _match_box([3.8, 9.6, 3.7], [4.3, 11.5, 4.2], 0),
        ]),
        'weevil': (head_gui, [
            _match_box([2.2, 15.7, 2.2], [13.8, 16.5, 13.8], 14),
            _match_box([4.4, 16.5, 4.4], [11.6, 19.2, 11.6], 15),
            _match_box([4.3, 16.5, 4.3], [11.7, 17.2, 11.7], 0),
            _match_box([7.4, 19.2, 7.4], [8.6, 20.6, 8.6], 15),
        ]),
        'bloop': (back_gui, [
            _match_box([4.2, 0.5, 10.2], [11.8, 8.5, 11.4], 16),
            _match_box([5.4, 2.2, 11.2], [10.6, 7.2, 11.9], 17),
            _match_box([6.4, 3.2, 11.7], [9.6, 6.2, 12.2], 16),
            _match_box([4.0, -2.0, 10.3], [5.4, 1.0, 11.4], 17),
            _match_box([10.6, -2.0, 10.3], [12.0, 1.0, 11.4], 17),
        ]),
        'kitsy': (back_gui, [
            _match_box([4.4, -1.2, 10.3], [6.3, 5.2, 11.7], 18, {'axis': 'z', 'angle': 22.5, 'origin': [7.4, 0.5, 11]}),
            _match_box([6.2, -0.8, 10.5], [8.0, 6.2, 11.9], 19, {'axis': 'z', 'angle': 10, 'origin': [7.6, 0.5, 11]}),
            _match_box([8.0, -0.8, 10.5], [9.8, 6.2, 11.9], 20, {'axis': 'z', 'angle': -10, 'origin': [8.4, 0.5, 11]}),
            _match_box([9.7, -1.2, 10.3], [11.6, 5.2, 11.7], 21, {'axis': 'z', 'angle': -22.5, 'origin': [8.6, 0.5, 11]}),
            _match_box([7.1, 0.0, 10.2], [8.9, 1.8, 11.8], 24),
        ]),
        'brasswork': (back_gui, [
            _match_box([3.6, 1.5, 10.2], [12.4, 7.6, 11.3], 22),
            _match_box([4.4, 2.5, 11.1], [7.6, 5.7, 12.0], 0, {'axis': 'z', 'angle': 45, 'origin': [6.0, 4.1, 11.5]}),
            _match_box([8.4, 2.5, 11.1], [11.6, 5.7, 12.0], 23, {'axis': 'z', 'angle': 22.5, 'origin': [10.0, 4.1, 11.5]}),
            _match_box([7.0, 3.2, 11.4], [9.0, 5.2, 12.3], 12),
        ]),
    }

    for k, (disp, elems) in models.items():
        (items_dir / f'match_{k}.json').write_bytes(_item_def(f'bm:item/match_{k}'))
        mdl = {
            'textures': {'c': 'bm:block/match_83k', 'particle': 'bm:block/match_83k'},
            'display': disp,
            'elements': elems,
        }
        (models_dir / f'match_{k}.json').write_bytes(json.dumps(mdl).encode('utf-8'))


# ================================================================ 4. CHIBI & GOLDEN DOLLS FOR #85-#88
def build_mythic_dolls(rp: pathlib.Path, heads_dir: pathlib.Path) -> None:
    items_dir = rp / 'assets' / 'bm' / 'items'
    models_dir = rp / 'assets' / 'bm' / 'models' / 'item'
    tex_dir = rp / 'assets' / 'bm' / 'textures' / 'item'
    for d in (items_dir, models_dir, tex_dir):
        d.mkdir(parents=True, exist_ok=True)

    for k in ('weevil', 'bloop', 'kitsy', 'brasswork'):
        _, _, _, _, _, _, _, acc = META[k]
        head_path = heads_dir / f'{k}.png'
        hd = None
        if head_path.exists():
            sw, sh, spx = _decode_png(head_path.read_bytes())
            hd = _resize_nn(sw, sh, spx, 10, 10)

        for golden in (False, True):
            name = f'gold_doll_{k}' if golden else f'doll_{k}'
            px = [(0, 0, 0, 0)] * (16 * 16)
            body_c = (242, 198, 66, 255) if golden else (acc[0], acc[1], acc[2], 255)
            rim_c = (146, 98, 18, 255) if golden else (34, 28, 38, 255)
            for y in range(10, 15):
                for x in range(4, 12):
                    px[y * 16 + x] = rim_c if (x in (4, 11) or y in (10, 14)) else body_c
            for x in range(3, 13):
                px[14 * 16 + x] = rim_c
                px[15 * 16 + x] = rim_c
            if hd is not None:
                if golden:
                    g_hd = []
                    for r, g, b, a in hd:
                        if a > 30:
                            lum = (0.3 * r + 0.59 * g + 0.11 * b) / 255.0
                            g_hd.append((min(255, int(110 + 145 * lum)), min(255, int(80 + 145 * lum)), min(255, int(20 + 75 * lum)), a))
                        else:
                            g_hd.append((0, 0, 0, 0))
                    _blit_alpha(16, 16, px, 10, 10, g_hd, 3, 1)
                else:
                    _blit_alpha(16, 16, px, 10, 10, hd, 3, 1)
            (tex_dir / f'{name}.png').write_bytes(_encode_png(16, 16, px))
            (items_dir / f'{name}.json').write_bytes(_item_def(f'bm:item/{name}'))
            (models_dir / f'{name}.json').write_bytes(_gen_model(f'bm:item/{name}'))


# ================================================================ 5. ADVANCEMENTS (data/bm/advancement/story/* + bmcompanion)
def build_advancements(legend_bonds_path: pathlib.Path) -> dict[str, bytes]:
    out: dict[str, bytes] = {}

    def make_adv(parent: str, icon_model: str, title: str, desc: str, frame: str = 'goal', color: str = 'yellow') -> bytes:
        return json.dumps({
            'parent': parent,
            'criteria': {'done': {'trigger': 'minecraft:impossible'}},
            'display': {
                'icon': {
                    'id': 'minecraft:paper',
                    'components': {'minecraft:item_model': icon_model}
                },
                'title': {'text': title, 'color': color, 'italic': False},
                'description': {'text': desc, 'color': 'gray', 'italic': False},
                'frame': frame,
                'show_toast': True,
                'announce_to_chat': True,
                'hidden': False,
            }
        }, indent=1).encode('utf-8')

    # Recruit + Shiny advancements for all 10 new followers
    for k in KEYS:
        name, title, rdesc, icon, sh_name, *_ = META[k]
        out[f'data/bm/advancement/story/{k}_friend.json'] = make_adv(
            'bm:story/root', icon, title, rdesc, frame='challenge', color='gold'
        )
        out[f'data/bm/advancement/story/shiny_{k}.json'] = make_adv(
            f'bm:story/{k}_friend', 'bm:shiny_charm', f'{name} in Starlight',
            f'Unlock {name}\'s Shiny costume ({sh_name}) with a Shiny Charm', frame='goal', color='aqua'
        )

    # Universal Shiny Charm advancement
    out['data/bmcompanion/advancement/shiny_charm.json'] = make_adv(
        'bm:story/root', 'bm:shiny_charm', 'A Rare Gleam',
        'Use a Shiny Charm to unlock a follower\'s Shiny costume', frame='goal', color='yellow'
    )

    # Duo & Trio advancements parsed straight from legend_bonds.txt
    if legend_bonds_path.exists():
        cur_id = None
        cur: dict[str, str] = {}
        def flush():
            if not cur_id or 'who' not in cur:
                return
            who = cur['who'].split()
            kind = 'trio' if len(who) > 2 else 'pair'
            first_key = who[0]
            icon = META.get(first_key, (None, None, None, 'bm:shiny_charm'))[3]
            out[f'data/bm/advancement/story/{kind}_lg_{cur_id}.json'] = make_adv(
                'bm:story/root', icon, cur.get('name', cur_id), cur.get('desc', ''),
                frame='goal' if kind == 'trio' else 'task', color='yellow'
            )

        for raw in legend_bonds_path.read_text(encoding='utf-8').splitlines():
            line = raw.strip()
            if not line or line.startswith('#'):
                continue
            if line.startswith('@'):
                flush()
                cur_id = line[1:].strip()
                cur = {}
            elif ': ' in line and cur_id is not None:
                kk, vv = line.split(': ', 1)
                cur[kk.strip()] = vv.strip()
        flush()

    return out


def generate_all(rp: pathlib.Path, heads_dir: pathlib.Path, portrait_template: dict, legend_bonds_path: pathlib.Path) -> dict[str, bytes]:
    build_icons(rp)
    build_portraits(rp, heads_dir, portrait_template)
    build_matching(rp)
    build_mythic_dolls(rp, heads_dir)
    return build_advancements(legend_bonds_path)
