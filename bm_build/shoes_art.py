"""SHOES OFF. (The owner: "Emma, Celi, Ava, & Pearl will remove their footwear if they're on a beach, setting their shoes neatly beside them ... setting a shelf block on the wall by the floor can create a shoe
rack".) A shoe is drawn on its leg, so each of their legs, in every look that has shoes, gets three more items:
    bm:unshod_<leg>   the leg with a bare foot (Emma's sock goes with her shoe, Celi's boot is off to the knee, trousers are turned up)
    bm:polish_<leg>   the same, with its toenails painted: whatever color the item's custom_model_data says (its first color)
    (either with gold on, if its first flag's set: two bands round the ankle, and one round a toe)
    bm:shoe_<leg>     the shoe by itself, standing on its own sole: its middle is where the leg's axis meets the ground, so it sits on the foot exactly till it comes off
A look with nothing of the sort (Emma's Ethereal and Wraithfire greaves) gets neither, and the mod leaves its feet alone: it asks the pack what there is (life/Barefoot.can). To let somebody else take theirs off:
a line in SHOES, their legs in LEGS, a body in life/ShoePose.of, and their words in shoes.txt.
apply(root) is run by gen_rp at the end of its build; on its own (python3 shoes_art.py) it does the same to the pack already built, and says so in its stamp."""
import shutil, copy, glob, json, os, random, re, struct, zlib
try:
    from PIL import Image
except ImportError:
    class _Img:
        def __init__(self, w, h, fill=(0, 0, 0, 0)):
            self.width, self.height = w, h; self.px = [fill] * (w * h)
        def putpixel(self, xy, c): self.px[xy[1] * self.width + xy[0]] = c
        def getpixel(self, xy): return self.px[xy[1] * self.width + xy[0]]
        def convert(self, _): return self
        def save(self, path):
            raw = b''.join(b'\x00' + b''.join(bytes(self.px[y * self.width + x]) for x in range(self.width)) for y in range(self.height))
            def ch(t, d): return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)
            with open(path, 'wb') as f: f.write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', self.width, self.height, 8, 6, 0, 0, 0)) + ch(b'IDAT', zlib.compress(raw, 9)) + ch(b'IEND', b''))
    class Image:
        @staticmethod
        def new(_m, sz, fill=(0, 0, 0, 0)): return _Img(sz[0], sz[1], fill)
        @staticmethod
        def open(_p): return _Img(16, 16, (242, 206, 186, 255))
from rigkit import el

GOLD = 'bm:block/av_gold'
LENGTH, POSE = 6, 8                                                             # (which of the item's floats: life/ShoePose has the same)
SOLE, FINISH, JEWEL = 12, 13, 14                                                # (barefoot sole state, nail art finish, expanded jewelry)
TWINS = ('unshod_', 'polish_', 'shoe_')
# (a wiggle goes through every one of these, from the big one down and the rest up, to the other way about; plus 4 wide toe-splay steps at +9..+12: mixin/client/ToesMixin)
POSES = [i / 8 for i in range(-8, 9)]; SPLAY = [0.25, 0.5, 0.75, 1.0]; LONG = (0, 0.35)
ALL_POSES = POSES + [('splay', s) for s in SPLAY]
MODELS = ['foot_'] + [f'toes{k}_' for k in range(len(ALL_POSES))] + [f'nails{g}_{k}_' for g in range(len(LONG)) for k in range(len(ALL_POSES))] + ['shoe_']
# (sandals, lace-up sandals, flip-flops, slippers, stirrup socks: life/Footwear. Flip-flops & slippers both support FLAP dangle: life/Flops)
FLAP, HANG, UP = 10, list(range(0, 25, 2)), 0.38
PLAINS = len(MODELS); MODELS = MODELS + ['sfoot_', 'snails0_', 'snails1_', 'sandal_', 'strap_'] + [f'sole{k}_' for k in range(len(HANG))] + ['sandaloff_', 'flipoff_', 'bleg_', 'sock_', 'stripe_', 'fuzzy_', 'slipper_', 'slipperoff_', 'long_', 'shoeonly_'] + [f'{f}grime{k}_' for f in ('', 'f') for k in (1, 2, 3)] + ['tread1_', 'tread2_', 'tread3_'] + ['stirrup_', 'lace_', 'laceoff_'] + [f'slip{k}_' for k in range(len(HANG))] + [f'sole_{sk}_{k}_' for sk in ('sand', 'mud1', 'mud2', 'wet', 'band') for k in range(len(ALL_POSES))] + [f'nfinish{fk}_{k}_' for fk in ('1', '2', '3', '1l', '2l', '3l') for k in range(len(ALL_POSES))] + ['snow_', 'rain_', 'holey_', 'trek_', 'snowoff_', 'rainoff_', 'trekoff_']
# (each one's own: sandal's sole, its straps; flip-flop's sole, its strap)
PAIRS = {'em': ('#8a5a34', '#ff8ac0', '#58b7f5', '#ffd23c'), 'ce': ('#6e4a30', '#b8d8ec', '#2f6fb0', '#f2f6fa'), 'av': ('#b08a5e', '#e8c33a', '#f2ead8', '#2ac0c0'), 'pq': ('#7a4a2c', '#ff7a5a', '#ff9ad0', '#ffffff')}
PAIRS['kb'] = ('#d9b56a', '#fff4dc', '#e6a8d8', '#c9a0ff')
PAIRS['as'] = ('#5a2f1c', '#ff8a2a', '#c23a1c', '#ffc23c')          # (Ashur: she's no shoes of her own at all. The owner: "Ashur hates closed-toed shoes")
PAIRS['al'] = ('#a83a78', '#ffe23a', '#3ac8f0', '#ff6ab0')          # (5.7: Allie Avenger: a comic book's colors)
PAIRS['vv'] = ('#4a1c3a', '#e8b04a', '#d8307a', '#ffd86a')          # (6.5: Vivienne: plum patent, brass buckles)
PAIRS['lb'] = ('#e8c86a', '#fff6dc', '#6a4ad8', '#3a6ae0')          # (gold and white; royal purple and blue)
PAIRS['emkw'] = PAIRS['em']
LEGS = ('em', 'emkw', 'ce', 'av', 'pq', 'as', 'al', 'vv', 'ew', 'ew1', 'ew2', 'ew3', 'ee')      # (ew, ee: Emma in her Wraithfire and Ethereal forms, whose greaves come off below the knee)
for _k in ('ew', 'ew1', 'ew2', 'ew3', 'ee'): PAIRS[_k] = PAIRS['em']
GRIME = 11
# by the shoe's own texture: what comes off with it, the skin under it, what turns to skin, trousers to turn up, how high the leg is bare, half its width, the shoe's top and what shows in it
SHOES = {
    'em2_shoe':   dict(off=('em2_shoe', 'em2_belt', 'em2_white'), skin='em2_skin', bare=7.7, half=1.0, sock='em2_white', top=1.6),
    'em3_shoe_a': dict(off=('em3_shoe_a',), skin='em2_skin', roll='em3_pants_a', bare=4.2, half=0.95, top=1.3),
    'em3_sneaker': dict(off=('em3_sneaker', 'em3_white'), skin='em2_skin', roll='em3_jeans', bare=4.2, half=0.95, top=1.9),
    'ew_steel':   dict(off=('ew_steel', 'ew_steel_lt', 'ew_steel_dk', 'ew_magenta'), below=6.9, skin=None, bare=6.6, half=1.0, top=5.6, long=True),
    'ee_steel':   dict(off=('ee_steel', 'ee_steel_lt', 'ee_steel_dk', 'ee_magenta'), below=6.9, skin=None, bare=6.6, half=1.0, top=5.6, long=True),
    'ce_shoe':    dict(off=('ce_shoe', 'ce_boot', 'ce_mitt'), skin='ce_skin', bare=10.5, half=1.0, top=10.6),
    'av_shoe':    dict(off=('av_shoe',), skin='av_skin', to_skin=('av_navy_dk',), half=0.9, top=1.0),
    'al_boot':    dict(off=('al_boot', 'al_boot2'), skin='al_skin', bare=5.2, half=1.0, top=5.8),
    'vv_boot':    dict(off=('vv_boot', 'vv_boot2', 'vv_brass', 'vv_stock'), below=7.1, skin='vv_skin', bare=7.0, half=1.0, sock='vv_stock', top=3.9),       # (6.5: the stocking comes off with it; the skirt doesn't)
    'lb_gold':    dict(off=('lb_gold',), skin='lb_skin', bare=2.2, half=0.85, top=1.0),       # (7.7, the owner: "I don't think female Lightbringer uses her shoe rack or has access to polish options": she'd a slab for a foot)
    'as_shoe':    dict(off=('as_shoe',), skin='as_skin', half=1.05, top=0.9),       # (made up, below: what her old foot was)
    'pq_flat':    dict(off=('pq_flat',), skin='pq_skin', to_skin=('pq_under',), half=0.95, top=0.9),
}
HIP = {**{k: (1.7, 11.0) for k in ('ew', 'ew1', 'ew2', 'ew3', 'ee')}, 'em': (1.7, 11.0), 'emkw': (1.7, 11.0), 'ce': (1.8, 13.0), 'av': (1.5, 6.0), 'pq': (1.5, 13.0), 'as': (1.7, 13.0), 'al': (1.75, 12.0), 'vv': (1.55, 12.0), 'lb': (1.3, 1.0)}      # (each leg's joint: phase57_art, phase66_art, ava_art, pearl_art)
INSIDE, NAIL = 'bm:block/shoe_inside', 'bm:block/toenail'


def _inside():
    rnd = random.Random(37); im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-5, 5); im.putpixel((x, y), (46 + v, 36 + v, 34 + v, 255))
    return im


def _nail():
    """white, for the color to go on, with a shine at one corner"""
    im = Image.new('RGBA', (16, 16), (226, 226, 226, 255))
    for y in range(16):
        for x in range(16):
            if 2 <= x <= 6 and 2 <= y <= 6: im.putpixel((x, y), (255, 255, 255, 255))
            elif x > 12 or y > 12: im.putpixel((x, y), (204, 204, 204, 255))
    return im


def _plain(k): return k[:-2] if k.endswith('_g') else k                       # (Ava's ghost wears the same, in textures of its own)
def _tex(e): return {_plain(f['texture'][1:]) for f in e['faces'].values()}


def _skin(root, shoe, key, skin):
    """the skin that goes with a shoe's own texture, whatever the look: emkw__em2_shoe -> emkw__em2_skin, elf/ce_shoe_e -> elf/ce_skin_e (else the plain one)"""
    ns, p = shoe.split(':'); d, n = p.rsplit('/', 1); i = n.index(key); pre, post = n[:i], n[i + len(key):]
    for q in (f'{d}/{pre}{skin}{post}', f'{d}/{pre}{skin}', f'{d}/{skin}{post}', f'block/{skin}' + ('_g' if '_g' in post else ''), f'block/{skin}'):
        if os.path.exists(f'{root}/assets/{ns}/textures/{q}.png'): return f'{ns}:{q}'
    raise AssertionError((shoe, skin))


def foot(cx, h, pv, y=0.0, light=0):
    """heel to ball, and a lower step in front of the ankle (the toes go on the end: toes)"""
    return [el((cx - h - 0.04, y, -1.7), (cx + h + 0.04, y + 1.0, h + 0.12), 'sk', pv, shift=(0.6, 0.3), light=light), el((cx - h, y, -2.35), (cx + h, y + 0.78, -1.7), 'sk', pv, shift=(0.1, 0.8), light=light)]


def toes(cx, h, pv, u, nail=None, y=0.0, light=0):
    """five of them, the big one on the inside, each a little further back than the last. u: 0 still, 1 big toe up / rest curled, -1 opposite, or ('splay', 0..1) wide toe-splay fanning outward."""
    splay = u[1] if isinstance(u, tuple) else 0.0
    if isinstance(u, tuple): u = 0.0
    inner = -1 if cx > 0 else 1; x = cx + inner * h; w = 2 * h; out = []
    for i, (part, far, up) in enumerate(((0.32, 0.60, 0.66), (0.19, 0.60, 0.53), (0.175, 0.50, 0.49), (0.165, 0.37, 0.46), (0.15, 0.20, 0.42))):
        x1 = x - inner * w * part; a, b = sorted((x, x1)); x = x1; z = -2.35 - far
        fan = splay * (i - 2) * (-inner) * 0.09
        a += fan; b += fan
        turn = round((max(u, 0) * (30, -14, -16, -14, -10)[i] + max(-u, 0) * (-10, 16, 24, 28, 32)[i]) + splay * (10, 8, 6, 8, 12)[i], 3)
        rot = ('x', -turn, ((a + b) / 2, y + 0.2, -2.2)) if turn else None
        if nail is None: out.append(el((a + 0.03, y + 0.02, z), (b - 0.03, y + up, -2.2), 'sk', pv, shift=(0.15 * i, 0.4), rot=rot, light=light)); continue
        m = (b - a) * 0.12; full = {f: [0, 0, 16, 16] for f in ('up', 'north', 'east', 'west', 'down')}; far = LONG[nail] * (1, 0.85, 0.8, 0.75, 0.7)[i]
        n = [((a + m, y + up - 0.17, z - 0.05), (b - m, y + up + 0.06, z + 0.4))]
        if far: n.append(((a + m * 1.5, y + up - 0.11, z - 0.05 - far), (b - m * 1.5, y + up + 0.04, z - 0.05)))
        for lo, hi in n:
            out.append(el(lo, hi, 'nail', pv, uv=full, faces=('up', 'north', 'east', 'west', 'down'), rot=rot, light=light))
            for f in out[-1]['faces'].values(): f['tintindex'] = i % 2                    # (every other toe has a color of its own: the same one, unless it's two-tone)
    return out


def _toe_geom(cx, h, u=0.0, y=0.0):
    """returns per-toe (i, a, b, z, up, rot) matching toes() exactly so overlays/finishes/toe-rings move 1:1 with toe wiggles & splay"""
    splay = u[1] if isinstance(u, tuple) else 0.0
    u0 = 0.0 if isinstance(u, tuple) else u
    inner = -1 if cx > 0 else 1; x = cx + inner * h; w = 2 * h; out = []
    for i, (part, far, up) in enumerate(((0.32, 0.60, 0.66), (0.19, 0.60, 0.53), (0.175, 0.50, 0.49), (0.165, 0.37, 0.46), (0.15, 0.20, 0.42))):
        x1 = x - inner * w * part; a, b = sorted((x, x1)); x = x1; z = -2.35 - far
        fan = splay * (i - 2) * (-inner) * 0.09
        a += fan; b += fan
        turn = round((max(u0, 0) * (30, -14, -16, -14, -10)[i] + max(-u0, 0) * (-10, 16, 24, 28, 32)[i]) + splay * (10, 8, 6, 8, 12)[i], 3)
        rot = ('x', -turn, ((a + b) / 2, y + 0.2, -2.2)) if turn else None
        out.append((i, a, b, z, up, rot))
    return out


def _sole_states(cx, h, pv, y=0.0, u=0.0):
    """barefoot sole states: sandy, muddy 1, muddy 2, wet sheen, toe bandage — toe portions move 1:1 with toe wiggle/splay!"""
    full = {f: [0, 0, 16, 16] for f in ('up', 'down', 'north', 'south', 'east', 'west')}
    tg = _toe_geom(cx, h, u, y); out = []
    for tex, up in (('ssand', 0.36), ('smud1', 0.38), ('smud2', 0.68), ('swet', 0.56)):
        e = [el((cx - h - 0.06, y - 0.02, -2.32), (cx + h + 0.06, y + up, h + 0.15), tex, pv, uv=full)]
        if tex in ('ssand', 'smud2', 'swet'):
            for i, a, b, z, tup, rot in tg:
                e.append(el((a + 0.01, y - 0.01, z - 0.02), (b - 0.01, y + min(tup, up * 0.85), -2.22), tex, pv, uv=full, rot=rot))
        out.append(e)
    # cute white toe/arch bandage: big-toe wrap moves with toe 0; arch wrap stays on midfoot
    _, ba, bb, bz, bup, brot = tg[0]
    band = [el((ba - 0.02, y - 0.02, bz + 0.08), (bb + 0.02, y + bup + 0.05, -2.18), 'sband', pv, uv=full, rot=brot),
            el((cx - h - 0.07, y - 0.02, -1.35), (cx + h + 0.07, y + 1.05, -0.65), 'sband', pv, uv=full)]
    out.append(band)
    return out


def _sole_states_all(cx, h, pv, y=0.0):
    per_pose = [_sole_states(cx, h, pv, y, u) for u in ALL_POSES]
    return [per_pose[k][si] for si in range(5) for k in range(len(ALL_POSES))]


def _nail_finishes(cx, h, pv, y=0.0, u=0.0):
    """special nail art overlays on toes for BOTH short and grown-out nails (1=French Tips, 2=Glow, 3=Glitter) — pose-synced with toes!"""
    full = {f: [0, 0, 16, 16] for f in ('up', 'north', 'east', 'west', 'down')}
    french, glow, glit, french_l, glow_l, glit_l = [], [], [], [], [], []
    for i, a, b, z, up, rot in _toe_geom(cx, h, u, y):
        m = (b - a) * 0.11
        ext = LONG[1] * (1, 0.85, 0.8, 0.75, 0.7)[i]
        ml = (b - a) * 0.12 * 1.5
        # Short nails (4.2e: slight outward lift/extension to eliminate z-fighting against base nail polish)
        french.append(el((a + m - 0.012, y + up - 0.15, z - 0.108), (b - m + 0.012, y + up + 0.108, z + 0.12), 'sband', pv, uv=full, rot=rot))
        g = el((a + m, y + up - 0.16, z - 0.07), (b - m, y + up + 0.08, z + 0.42), 'nail', pv, uv=full, rot=rot, light=8)
        for f in g['faces'].values(): f['tintindex'] = i % 2
        glow.append(g)
        glit.append(el((a + m, y + up - 0.13, z - 0.06), (b - m, y + up + 0.09, z + 0.38), 'sglit', pv, uv=full, rot=rot, light=6))
        # Grown-out nails (aligned exactly with toes(..., nail=1) extension; 4.2e: lifted slightly to prevent z-fighting)
        french_l.append(el((a + ml - 0.012, y + up - 0.13, z - 0.108 - ext), (b - ml + 0.012, y + up + 0.098, z + 0.08 - ext), 'sband', pv, uv=full, rot=rot))
        gl = el((a + m, y + up - 0.16, z - 0.07), (b - m, y + up + 0.08, z + 0.42), 'nail', pv, uv=full, rot=rot, light=8)
        gl_ext = el((a + ml, y + up - 0.12, z - 0.07 - ext), (b - ml, y + up + 0.06, z - 0.05), 'nail', pv, uv=full, rot=rot, light=8)
        for f in gl['faces'].values(): f['tintindex'] = i % 2
        for f in gl_ext['faces'].values(): f['tintindex'] = i % 2
        glow_l.append(gl); glow_l.append(gl_ext)
        glit_l.append(el((a + m, y + up - 0.13, z - 0.06), (b - m, y + up + 0.09, z + 0.38), 'sglit', pv, uv=full, rot=rot, light=6))
        glit_l.append(el((a + ml, y + up - 0.10, z - 0.07 - ext), (b - ml, y + up + 0.06, z - 0.04), 'sglit', pv, uv=full, rot=rot, light=6))
    return [french, glow, glit, french_l, glow_l, glit_l]


def _nail_finishes_all(cx, h, pv, y=0.0):
    per_pose = [_nail_finishes(cx, h, pv, y, u) for u in ALL_POSES]
    return [per_pose[k][fi] for fi in range(6) for k in range(len(ALL_POSES))]


def _load(root, who, ns, p):
    """a leg's model. Ashur has never had a shoe on: her foot (three plain boxes) is taken for one, so that a proper one goes in under it, with toes, as everybody else has"""
    j = json.load(open(f'{root}/assets/{ns}/models/{p}.json'))
    if who == 'lb': j['elements'] = [e for e in j['elements'] if 'lb_skin' not in _tex(e)]       # (a sandal, without the foot that was in it)
    if who == 'as':
        j['textures']['as_shoe'] = 'bm:block/as_shoe'
        for e in j['elements']:
            if e['to'][1] - 8 + 13 <= 1.0 and e['from'][1] - 8 + 13 < 0.1:
                for f in e['faces'].values(): f['texture'] = '#as_shoe'
    return j


def _split(root, who, right, j):
    """a leg's model -> [it with a bare foot, no toes; the toes, each way; their nails, each length and each way; the shoe], or None"""
    tx = j.get('textures', {}); own = next((k for k in tx if _plain(k) in SHOES), None)
    if own is None: return None
    key = _plain(own)
    s = SHOES[key]; hx, hy = HIP[who]; cx = hx if right else -hx; pv = (cx, hy, 0.0); h = s['half']
    skin = _skin(root, tx[own], key, s['skin']) if s['skin'] else 'bm:block/shoe_eeskin_0'; ghost = skin.endswith('_g')
    comes = lambda e: _tex(e) & set(s['off']) and e['to'][1] - 8 + hy <= s.get('below', 99)
    keep = [copy.deepcopy(e) for e in j['elements'] if not comes(e)]; shoe = [copy.deepcopy(e) for e in j['elements'] if comes(e)]
    assert shoe and len(keep) + len(shoe) == len(j['elements']), (who, key)
    low = 0.9
    for e in keep:
        for f in e['faces'].values():
            if _plain(f['texture'][1:]) in s.get('to_skin', ()): f['texture'] = '#sk'
        if s.get('roll') in _tex(e): e['from'][1] = 8 - hy + s['bare'] - 0.6                       # (turned up)
    if 'bare' in s: keep.append(el((cx - h, low, -h), (cx + h, s['bare'], h), 'sk', pv, shift=(0.2, 0.6)))
    if s.get('roll'): keep.append(el((cx - h - 0.28, s['bare'] - 0.9, -h - 0.28), (cx + h + 0.28, s['bare'] + 0.15, h + 0.28), s['roll'], pv, shift=(0.5, 0.2)))
    more = _open(who, cx, h, pv, hy, keep, right, s['bare'] - 0.5 if (s.get('sock') or s.get('long')) and not s.get('roll') else 0)
    dirt = _grime(cx, h, pv) + _tread(cx, h, pv, hy)
    bkey = who if who in ('em', 'emkw', 'ce', 'av', 'pq', 'kb', 'as', 'al', 'vv', 'lb') else 'em'
    extras = _open_extra(who, cx, h, pv, hy, right) + _sole_states_all(cx, h, pv) + _nail_finishes_all(cx, h, pv) + _boots(cx, h, pv, bkey, hy)
    keep += foot(cx, h, pv)
    # the shoe, on its own: what's in it, and down onto its sole at the model's middle
    empty = [copy.deepcopy(e) for e in shoe if not s.get('sock') or s['sock'] not in _tex(e)] + ([] if ghost else [el((cx - h * 0.78, s['top'] - 0.4, -h * 0.72), (cx + h * 0.78, s['top'] + 0.05, h * 0.82), 'in', pv)])
    if s.get('sock'): shoe = [e for e in shoe if s['sock'] not in _tex(e)] + [el((cx - 0.8, 1.5, -0.75), (cx + 0.8, 2.25, 0.85), s['sock'], pv), el((cx - 0.62, 2.0, -0.5), (cx + 0.5, 2.6, 0.55), s['sock'], pv, rot=('y', 22.5, (cx, 2, 0)))]
    elif not ghost: shoe.append(el((cx - h * 0.78, s['top'] - 0.4, -h * 0.72), (cx + h * 0.78, s['top'] + 0.05, h * 0.82), 'in', pv))
    up = hy
    for e in shoe + empty:
        for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + up, 4)
    sole_tx = {'ssand': 'bm:block/shoe_sole_sand', 'smud1': 'bm:block/shoe_sole_mud1', 'smud2': 'bm:block/shoe_sole_mud2', 'swet': 'bm:block/shoe_sole_wet', 'sband': 'bm:block/shoe_sole_band', 'sglit': 'bm:block/shoe_sole_glit'}
    boot_tx = {f'{p}_{bk}': f'bm:block/shoe_{fn}_{bk}' for bk in ('em', 'emkw', 'ce', 'av', 'pq', 'kb', 'as', 'al', 'vv', 'lb') for p, fn in (('sb', 'snow'), ('rb', 'rain'), ('sf', 'fur'), ('st', 'trim'), ('tb', 'trek'), ('tl', 'treklace'), ('ts', 'treksole'), ('tc', 'trekcuff'))}
    boot_tx['g'] = GOLD
    boot_tx['hl'] = 'bm:block/shoe_holey_0'; boot_tx['tm'] = 'bm:block/shoe_treksteel'
    return [_out(j, tx, keep, {'sk': skin})] + [_out(j, tx, toes(cx, h, pv, u), {'sk': skin}) for u in ALL_POSES] + [_out(j, tx, toes(cx, h, pv, u, g), {'nail': NAIL}) for g in range(len(LONG)) for u in ALL_POSES] + [_out(j, tx, shoe, {'in': INSIDE})] + [_out(j, tx, e, {'sk': skin, 'nail': NAIL, **{f'fw{n}': f'bm:block/shoe_{who}_{n}' for n in range(4)}, 'in': INSIDE, 'knit': 'bm:block/shoe_knit_0', 'fuzz': 'bm:block/shoe_fuzz_0', **{f'gr{n}': f'bm:block/shoe_grime_{n}' for n in (1, 2, 3)}, **{f'tr{n}': f'bm:block/shoe_tread_{n}' for n in (1, 2, 3)}, **sole_tx, **boot_tx}) for e in more + [empty] + dirt + extras]


def _open_extra(who, cx, h, pv, hy, right):
    """stirrup toeless socks, strappy lace-up adventure sandals, and dangling slipper angles"""
    b = lambda a, z, t, rot=None: el(a, z, t, pv, rot=rot, shift=(0.3, 0.2))
    def k(a, z, i, t='knit', rot=None):
        e = el(a, z, t, pv, uv={f: [0, 0, 16, 16] for f in ('up', 'down', 'north', 'south', 'east', 'west')}, rot=rot)
        for f in e['faces'].values(): f['tintindex'] = i
        return e
    # 1. Stirrup / toeless lounge socks (ankle tube + arch strap, open heel & open toes!)
    w = h + 0.17
    stirrup = [k((cx - w, 1.15, -w), (cx + w, 2.75, w), 0), k((cx - w - 0.06, 2.75, -w - 0.06), (cx + w + 0.06, 3.25, w + 0.06), 1),
               k((cx - w, 0.0, -1.95), (cx + w, 1.05, -0.75), 0), k((cx - w - 0.02, 0.02, -2.1), (cx + w + 0.02, 0.85, -1.8), 1)]
    # 2. Strappy lace-up adventure sandals (thin sole + criss-cross straps up the ankle, toes fully bare!)
    ws = h + 0.16; H = h + 0.19
    lace = [b((cx - ws, 0, -2.55), (cx + ws, UP, h + 0.28), 'fw0'), b((cx - ws + 0.14, 0, -3.15), (cx + ws - 0.14, UP, -2.55), 'fw0'),
            b((cx - H, UP, -2.05), (cx + H, UP + 0.85, -1.6), 'fw1'), b((cx - H, UP, -1.2), (cx + H, UP + 0.9, -0.8), 'fw1'),
            b((cx - H, UP + 1.1, -H), (cx + H, UP + 1.4, H), 'fw1'), b((cx - H, UP + 1.75, -H), (cx + H, UP + 2.02, H), 'fw1'),
            b((cx - H, UP + 2.35, -H), (cx + H, UP + 2.62, H), 'fw3'), b((cx - H, UP, h * 0.4), (cx + H, UP + 1.25, H), 'fw1')]
    laceoff = copy.deepcopy(lace)
    for e in laceoff:
        for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + hy, 4)
    # 3. Slipper dangle angles (pivoted near the toes, like flip-flops!)
    S = h + 0.3
    def slip_ang(a):
        rot = ('x', a, (cx, UP, -2.4)) if a else None
        return [b((cx - S, 0, -3.3), (cx + S, UP, h + 0.45), 'fw0', rot), k((cx - S, UP, -3.3), (cx + S, 1.55, -1.3), 0, 'fuzz', rot),
                k((cx - S + 0.2, UP, -3.6), (cx + S - 0.2, 1.2, -3.3), 0, 'fuzz', rot), k((cx - S - 0.12, 0.9, -1.45), (cx + S + 0.12, 1.8, -0.95), 1, 'fuzz', rot),
                k((cx - S, UP, -1.3), (cx - S + 0.25, 0.8, h + 0.45), 0, 'fuzz', rot), k((cx + S - 0.25, UP, -1.3), (cx + S, 0.8, h + 0.45), 0, 'fuzz', rot),
                k((cx - 0.35, 1.5, -2.7), (cx + 0.35, 2.05, -2.0), 1, 'fuzz', rot)]
    return [stirrup, lace, laceoff] + [slip_ang(a) for a in HANG]


def _open(who, cx, h, pv, hy, leg, right, long=0):
    """a sandal, and a flip-flop: [the leg, its foot a sole's height off the ground; its nails, short and grown; the sandal; the flip-flop's strap; its sole, hanging so far; and each of them by itself, on its own sole]"""
    inner = -1 if cx > 0 else 1; w = h + 0.16; b = lambda a, z, t, rot=None: el(a, z, t, pv, rot=rot, shift=(0.3, 0.2))
    sole = lambda t, rot=None: [b((cx - w, 0, -2.6), (cx + w, UP, h + 0.3), t, rot), b((cx - w + 0.14, 0, -3.2), (cx + w - 0.14, UP, -2.6), t, rot)]
    t = UP + 0.78; H = h + 0.17
    sandal = sole('fw0') + [b((cx - H, UP, -2.15), (cx + H, t + 0.1, -1.5), 'fw1'), b((cx - 0.2, t - 0.1, -1.6), (cx + 0.2, UP + 1.12, -h * 0.9), 'fw1'), b((cx - H, UP + 1.15, -H), (cx + H, UP + 1.6, H), 'fw1'), b((cx - H, UP, h * 0.35), (cx + H, UP + 1.2, H), 'fw1'),
        b((cx - inner * (H + 0.08) - 0.1, UP + 1.12, -0.28), (cx - inner * (H + 0.08) + 0.1, UP + 1.64, 0.2), 'fw3')]
    post = cx + inner * h * 0.34; strap = [b((post - 0.11, UP, -2.75), (post + 0.11, t + 0.12, -2.45), 'fw3')]
    for sd in (-1, 1):                                                          # (from between the toes, back over the foot and down each side of it)
        x1 = cx + sd * (h + 0.04); n = 4
        for i in range(n):
            u, v = i / n, (i + 1) / n; xa, xb = sorted((post + (x1 - post) * u, post + (x1 - post) * v)); strap.append(b((xa - 0.12, t - 0.02, -2.6 + 1.7 * u), (xb + 0.12, t + 0.13, -2.6 + 1.7 * v + 0.12), 'fw3'))
        strap.append(b((x1 - 0.08, UP, -1.15), (x1 + 0.08, t + 0.1, -0.7), 'fw3'))
    flip = lambda a: sole('fw2', ('x', a, (cx, UP, -2.3)) if a else None)
    def stands(els):
        els = copy.deepcopy(els)
        for e in els:
            for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + hy, 4)
        return els
    bare = copy.deepcopy(leg) + foot(cx, h, pv, UP) + toes(cx, h, pv, 0, None, UP)
    # ---- socks: a sock, one with stripes, and a fuzzy one (white, for the item's two colors to go on: the sock; its cuff, heel, toe and stripes)
    def k(a, z, i, t='knit'):
        e = el(a, z, t, pv, uv={f: [0, 0, 16, 16] for f in ('up', 'down', 'north', 'south', 'east', 'west')})
        for f in e['faces'].values(): f['tintindex'] = i
        return e
    def sock(p, t, top=3.1):
        w = h + p; return [k((cx - w, 0, -1.75), (cx + w, 1.0 + p, w), 0, t), k((cx - w + 0.04, 0, -2.75), (cx + w - 0.04, 0.8 + p, -1.75), 0, t), k((cx - w + 0.1, 0.01, -3.05 - p), (cx + w - 0.1, 0.68 + p, -2.75), 1, t), k((cx - w - 0.03, 0.03, h * 0.35), (cx + w + 0.03, 0.75, w + 0.06), 1, t),
            k((cx - w, 1.0, -w), (cx + w, top - 0.5, w), 0, t), k((cx - w - p * 0.4, top - 0.5, -w - p * 0.4), (cx + w + p * 0.4, top, w + p * 0.4), 1, t)]
    s = sock(0.17, 'knit'); ws = h + 0.21; stripes = [k((cx - ws, y, -ws), (cx + ws, y + 0.32, ws), 1) for y in (1.25, 1.9)] + [k((cx - ws, 0.0, -2.35), (cx + ws, 0.95, -2.0), 1)]
    # ---- slippers: soft, open at the heel, and too big, with a fluffy edge
    S = h + 0.3; slip = [b((cx - S, 0, -3.3), (cx + S, UP, h + 0.45), 'fw0'), k((cx - S, UP, -3.3), (cx + S, 1.55, -1.3), 0, 'fuzz'), k((cx - S + 0.2, UP, -3.6), (cx + S - 0.2, 1.2, -3.3), 0, 'fuzz'), k((cx - S - 0.12, 0.9, -1.45), (cx + S + 0.12, 1.8, -0.95), 1, 'fuzz'),
        k((cx - S, UP, -1.3), (cx - S + 0.25, 0.8, h + 0.45), 0, 'fuzz'), k((cx + S - 0.25, UP, -1.3), (cx + S, 0.8, h + 0.45), 0, 'fuzz'), k((cx - 0.35, 1.5, -2.7), (cx + 0.35, 2.05, -2.0), 1, 'fuzz')]
    # (Emma's go up to her knee, as they do in her shoes)
    extra = [copy.deepcopy(leg), s, s + stripes, sock(0.33, 'fuzz', 3.2), slip, stands(slip), sock(0.17, 'knit', long) if long else s]
    return [bare, toes(cx, h, pv, 0, 0, UP), toes(cx, h, pv, 0, 1, UP), sandal, strap] + [flip(a) for a in HANG] + [stands(sandal), stands(flip(0) + strap)] + extra


def _boots(cx, h, pv, who='em', hy=0.0):
    """hand-textured, outfit-matched 3D snow boots (quilted shaft, buckle strap, fur cuff) and glossy rain boots (toe cap, heel, pull-tabs)."""
    full = {f: [0, 0, 16, 16] for f in ('up', 'down', 'north', 'south', 'east', 'west')}
    def k(a, z, t):
        return el(a, z, t, pv, uv=full)
    w = h + 0.24
    sb, rb, fur, trim = f'sb_{who}', f'rb_{who}', f'sf_{who}', f'st_{who}'
    snow = [
        k((cx - w - 0.05, 0.0, -2.98), (cx + w + 0.05, 0.48, w + 0.10), trim),              # thick lugged winter sole
        k((cx - w, 0.48, -2.86), (cx + w, 1.58, w), sb),                                     # insulated toe box
        k((cx - w + 0.04, 1.58, -w + 0.04), (cx + w - 0.04, 4.35, w - 0.04), sb),            # quilted boot shaft
        k((cx - w - 0.04, 1.55, -2.42), (cx + w + 0.04, 1.88, -1.65), trim),                 # front lacing/strap band
        k((cx - 0.22, 1.48, -2.50), (cx + 0.22, 1.96, -2.35), 'g'),                          # metallic buckle clasp
        k((cx - w - 0.16, 4.10, -w - 0.16), (cx + w + 0.16, 5.18, w + 0.16), fur),           # plush multi-tone fur cuff
    ]
    wr = h + 0.20
    rain = [
        k((cx - wr - 0.04, 0.0, -2.88), (cx + wr + 0.04, 0.44, wr + 0.06), trim),            # rubber tread sole
        k((cx - wr - 0.02, 0.44, -2.86), (cx + wr + 0.02, 0.92, -1.95), trim),               # reinforced toe bumper
        k((cx - wr, 0.44, -2.76), (cx + wr, 1.40, wr), rb),                                  # glossy vamp
        k((cx - wr + 0.02, 1.40, -wr + 0.02), (cx + wr - 0.02, 4.65, wr - 0.02), rb),        # sleek waterproof shaft
        k((cx - wr - 0.07, 4.52, -wr - 0.07), (cx + wr + 0.07, 4.98, wr + 0.07), trim),      # contrast top collar
        k((cx - 0.26, 4.90, wr - 0.04), (cx + 0.26, 5.55, wr + 0.24), trim),                 # back pull-tab loop
    ]
    ws = h + 0.17
    holey = [
        k((cx - ws, 0.0, -2.70), (cx + ws, 1.05, ws), 'hl'),
        k((cx - ws, 1.05, -ws), (cx + ws, 2.75, ws), 'hl'),
    ]
    for f in holey[0]['faces'].values(): f['tintindex'] = 0
    for f in holey[1]['faces'].values(): f['tintindex'] = 0
    # (4.4, the owner: "Model new adventurer/caving boots for the female followers to wear in dangerous places (deep caves, the end, the nether) that match their models": laced to the shin, a steel cap and a heel guard, two buckled
    #  straps, a turned-down cuff and a sole you could climb a wall in)
    wt = h + 0.23; o = -1 if cx > 0 else 1; T = lambda n: f'{n}_{who}'
    trek = [
        k((cx - wt - 0.1, 0.0, -2.62), (cx + wt + 0.1, 0.34, wt + 0.12), T('ts')),               # the sole, and its lugs
        k((cx - wt + 0.12, 0.0, -3.1), (cx + wt - 0.12, 0.42, -2.62), T('ts')),
        k((cx - wt - 0.04, 0.0, 0.1), (cx + wt + 0.04, 0.62, wt + 0.16), T('ts')),               # a heel under it
        k((cx - wt, 0.34, -2.72), (cx + wt, 1.34, wt), T('tb')),                                 # the foot of it
        k((cx - wt + 0.1, 0.42, -3.02), (cx + wt - 0.1, 1.12, -2.72), 'tm'),                     # a steel cap, stepped back over the toes
        k((cx - wt - 0.05, 0.34, -2.74), (cx + wt + 0.05, 0.98, -2.05), 'tm'),
        k((cx - wt + 0.14, 1.34, -1.95), (cx + wt - 0.14, 1.92, -0.6), T('tl')),                 # the tongue, up over the instep
        k((cx - wt + 0.05, 1.3, -wt + 0.05), (cx + wt - 0.05, 4.95, wt - 0.05), T('tb')),        # the shaft
        k((cx - 0.5, 1.5, -wt - 0.09), (cx + 0.5, 4.85, -wt + 0.06), T('tl')),                   # its laces
        k((cx - wt - 0.06, 1.62, -wt - 0.13), (cx + wt + 0.06, 1.98, wt + 0.06), T('tc')),       # a strap at the ankle, and one at the shin: buckled on the outside
        k((cx - wt - 0.06, 3.7, -wt - 0.13), (cx + wt + 0.06, 4.06, wt + 0.06), T('tc')),
        k((cx + o * (wt + 0.1) - 0.09, 1.54, -0.3), (cx + o * (wt + 0.1) + 0.09, 2.06, 0.22), 'tm'),
        k((cx + o * (wt + 0.1) - 0.09, 3.62, -0.3), (cx + o * (wt + 0.1) + 0.09, 4.14, 0.22), 'tm'),
        k((cx - 0.55, 0.62, wt - 0.02), (cx + 0.55, 1.7, wt + 0.14), 'tm'),                      # the heel guard
        k((cx - wt - 0.16, 4.72, -wt - 0.16), (cx + wt + 0.16, 5.5, wt + 0.16), T('tc')),        # the cuff, turned down
        k((cx - 0.2, 5.3, wt + 0.02), (cx + 0.2, 6.0, wt + 0.2), T('tl')),                       # and a loop to pull it on by
    ]
    def alone(els):
        els = copy.deepcopy(els)
        for e in els:
            for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + hy, 4)
        return els
    return [snow, rain, holey, trek, alone(snow), alone(rain), alone(trek)]


def _trek_textures(A):
    """leather with a grain, a seam and a scuff; a lacing panel (eyelets, and laces crossed between them); a lugged sole; a cuff in her own color; steel"""
    pal = {'em': ('#8b5636', '#ff9ccb', '#3a2418', '#f2b8d2'), 'emkw': ('#4a3a5c', '#7fe6ff', '#1e1830', '#8fd8ff'), 'ce': ('#4c617e', '#d8f0ff', '#1f2b3e', '#a9d4f2'),
           'av': ('#7a5530', '#f4e2b0', '#33220f', '#e8bf4a'), 'pq': ('#4b2f3e', '#ffe0d2', '#1d1118', '#f0707f'), 'kb': ('#9a7336', '#fff0c8', '#43301a', '#c9a4ff'), 'al': ('#8a2a62', '#ffe23a', '#3a1030', '#3ac8f0'), 'lb': ('#c9a04a', '#fff6dc', '#5a4420', '#8a6af0'), 'vv': ('#4a1c3a', '#ffd86a', '#22101c', '#d8307a'), 'as': ('#4a2418', '#ffb04a', '#1c1210', '#e8542a')}
    rgb = lambda hx: tuple(int(hx[i:i + 2], 16) for i in (1, 3, 5)); lit = lambda c, v: tuple(max(0, min(255, int(q + v))) for q in c) + (255,)
    for who, (hide, lace, sole, cuff) in pal.items():
        rnd = random.Random(zlib.crc32(who.encode())); hide, lace, sole, cuff = rgb(hide), rgb(lace), rgb(sole), rgb(cuff)
        grain = [[rnd.randint(-6, 6) for _ in range(16)] for _ in range(16)]
        soft = lambda x, y: (grain[y][x] + grain[y][(x + 1) % 16] + grain[(y + 1) % 16][x]) // 2
        im = Image.new('RGBA', (16, 16)); px = im.putpixel
        for y in range(16):
            for x in range(16):
                v = soft(x, y) + (10 if y < 3 else 0) - y + (-30 if x in (3, 12) else 0) + (16 if x in (4, 11) and y % 2 else 0) + (-18 if y == 15 else 0)      # (lit from above; a sewn seam each side, its stitches beside it)
                px((x, y), lit(hide, v))
        for x, y in ((6, 9), (7, 10), (9, 5), (13, 12), (14, 11)): px((x, y), lit(hide, 24))        # (scuffs)
        im.save(A + f'textures/block/shoe_trek_{who}.png')
        im = Image.new('RGBA', (16, 16)); px = im.putpixel
        for y in range(16):
            for x in range(16): px((x, y), lit(hide, -34 + soft(x, y)))
        for y in range(16):
            k = y % 4
            for x in ((4 + 2 * k, 5 + 2 * k), (11 - 2 * k, 10 - 2 * k)):
                for q in x: px((q, y), lit(lace, 0 if k != 3 else -26))
            if k == 0:
                for q in (2, 13): px((q, y), (214, 196, 150, 255)); px((q, y + 1), (120, 100, 66, 255))
        im.save(A + f'textures/block/shoe_treklace_{who}.png')
        im = Image.new('RGBA', (16, 16)); px = im.putpixel
        for y in range(16):
            for x in range(16): px((x, y), lit(sole, soft(x, y) + (22 if y < 4 else 0) + (-20 if y >= 8 and (x // 2) % 2 else 6)))
        im.save(A + f'textures/block/shoe_treksole_{who}.png')
        im = Image.new('RGBA', (16, 16)); px = im.putpixel
        for y in range(16):
            for x in range(16): px((x, y), lit(cuff, soft(x, y) - y + (-34 if y in (2, 13) and x % 3 != 2 else 0)))
        im.save(A + f'textures/block/shoe_trekcuff_{who}.png')
    rnd = random.Random(5); im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16): im.putpixel((x, y), lit((150, 156, 168), rnd.randint(-4, 4) + (46 if x + y in (9, 10) else 22 if x + y in (8, 11, 21) else 0) - 2 * y + (-26 if x in (0, 15) or y == 15 else 0)))
    im.save(A + 'textures/block/shoe_treksteel.png')


def _boot_textures(A):
    """Per-character shaded 16x16 textures for snow boots (quilted/stitched), rain boots (glossy rubber sheen), trim, and plush fur."""
    pal = {
        'em': ('#5b84c4', '#ff8ac0', '#f7f3ee', '#33486e'),
        'emkw': ('#5b84c4', '#ff8ac0', '#f7f3ee', '#33486e'),
        'ce': ('#6e96c0', '#4d8fcc', '#eef6ff', '#284566'),
        'av': ('#3a5880', '#f2c84b', '#f4ead6', '#1f324d'),
        'pq': ('#b85878', '#ff7a8a', '#fff4f6', '#692a40'),
        'al': ('#c23a86', '#ffe23a', '#fff4fa', '#6a1a48'),
        'vv': ('#5c2348', '#d8a040', '#fff0e4', '#2e1022'),
        'as': ('#6b2f1c', '#ff8a2a', '#ffc98a', '#33180f'),
        'lb': ('#e8dcc0', '#d8a83a', '#ffffff', '#8a6a2a'),
        'kb': ('#9c7240', '#c9a0ff', '#fff4dc', '#5b3f20'),
    }
    def rgb(hx): return tuple(int(hx[i:i + 2], 16) for i in (1, 3, 5))
    def clamp(v): return max(0, min(255, int(v)))
    for who, (snow_hx, rain_hx, fur_hx, trim_hx) in pal.items():
        rnd = random.Random(zlib.crc32(who.encode()))
        # Quilted winter boot texture (diamond/vertical stitching + subtle shading)
        sr, sg, sb_ = rgb(snow_hx); im = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                seam = -22 if (x in (0, 5, 10, 15) or y in (4, 9, 14)) else 0
                hi = 14 if (x % 5 == 2 and y % 5 in (1, 2)) else 0
                n = rnd.randint(-6, 6)
                im.putpixel((x, y), (clamp(sr + seam + hi + n), clamp(sg + seam + hi + n), clamp(sb_ + seam + hi + n), 255))
        im.save(A + f'textures/block/shoe_snow_{who}.png')
        # Glossy rubber rain boot texture (diagonal specular sheen + micro grain)
        rr, rg, rb_ = rgb(rain_hx); im = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                sheen = 34 if (x + y in (7, 8, 19)) else 18 if (x + y in (6, 9)) else 0
                edge = -18 if y in (0, 15) else 0
                n = rnd.randint(-3, 3)
                im.putpixel((x, y), (clamp(rr + sheen + edge + n), clamp(rg + sheen + edge + n), clamp(rb_ + sheen + edge + n), 255))
        im.save(A + f'textures/block/shoe_rain_{who}.png')
        # Plush multi-tone faux-fur cuff texture
        fr, fg, fb = rgb(fur_hx); im = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                tuft = rnd.randint(-18, 12) + (10 if (x + y * 3) % 5 == 0 else 0)
                im.putpixel((x, y), (clamp(fr + tuft), clamp(fg + tuft), clamp(fb + tuft), 255))
        im.save(A + f'textures/block/shoe_fur_{who}.png')
        # Textured dark rubber/leather trim & sole
        tr, tg, tb = rgb(trim_hx); im = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                lug = -14 if (y in (12, 14) and x % 2 == 0) else 0
                n = rnd.randint(-5, 5)
                im.putpixel((x, y), (clamp(tr + lug + n), clamp(tg + lug + n), clamp(tb + lug + n), 255))
        im.save(A + f'textures/block/shoe_trim_{who}.png')
    # Holey worn sock texture (transparent toe/heel holes letting bare skin peek through!)
    rnd = random.Random(313); im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            hole = (2 <= x <= 5 and 2 <= y <= 4) or (11 <= x <= 13 and 10 <= y <= 12)
            if hole: continue
            g = 244 - (12 if x % 3 == 0 else 0) - (6 if y % 2 else 0) + rnd.randint(-5, 4)
            im.putpixel((x, y), (max(0, min(255, g)), max(0, min(255, g)), max(0, min(255, g)), 255))
    im.save(A + 'textures/block/shoe_holey_0.png')


def _dirty(mud): return {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': GRIME, 'entries': [{'threshold': g + 0.5, 'model': m} for g, m in enumerate(mud)], 'fallback': {'type': 'minecraft:empty'}}


def _tread(cx, h, pv, hy):
    """where a foot's been, pressed into the sole of a sandal: the heel, the edge, the ball, and then five toes. Fainter, or plainer"""
    inner = -1 if cx > 0 else 1; out = []
    for n in (1, 2, 3):
        y = UP + 0.004 * n; g = lambda a, z: el((min(a[0], z[0]), y, a[1]), (max(a[0], z[0]), y + 0.02, z[1]), f'tr{n}', pv, uv={f: [0, 0, 16, 16] for f in ('up', 'north', 'south', 'east', 'west')}, faces=('up',))
        e = [g((cx - h * 0.62, -0.05), (cx + h * 0.62, h * 0.95)), g((cx - inner * h * 0.72, -1.1), (cx - inner * h * 0.12, -0.05)), g((cx - h * 0.84, -2.0), (cx + h * 0.84, -1.1))]
        if n > 1: e += [g((cx + inner * h * (0.8 - 0.36 * i), -2.62 + 0.09 * i), (cx + inner * h * (0.8 - 0.36 * i - (0.32 if i == 0 else 0.22)), -2.1)) for i in range(5)]
        for q in e:
            for v in (q['from'], q['to']): v[1] = round(v[1] + hy, 4)
        out.append(e)
    return out


def _grime(cx, h, pv):
    """what a sock's picked up, over the sole of it and the toe: a little dust; then dirt; then it's a disgrace, all the way up. Over a plain one, and over a fuzzy one"""
    out = []
    for p in (0.17, 0.33):
        for n in (1, 2, 3):
            w = h + p + 0.03; full = {f: [0, 0, 16, 16] for f in ('up', 'down', 'north', 'south', 'east', 'west')}; up = (0.45, 0.8, 1.0)[n - 1]; g = lambda a, z: el(a, z, f'gr{n}', pv, uv=full)
            e = [g((cx - w, -0.02, -1.78), (cx + w, 1.03 * up + p * (n == 3), w + 0.05)), g((cx - w + 0.03, -0.02, -2.78), (cx + w - 0.03, 0.83 * up + p * (n == 3), -1.75)), g((cx - w + 0.09, -0.02, -3.09 - p), (cx + w - 0.09, 0.7 * up + p * (n > 1), -2.72))]
            out.append(e + ([g((cx - w, 1.0, -w), (cx + w, 2.1, w))] if n == 3 else []))
    return out


def _down(A):
    """a sock on the floor, where it was dropped: flat, folded over at the heel, the cuff gaping"""
    o = (0.0, 0.0, 0.0)
    for n, t, f in (('sock', 'knit', 0.0), ('stripe', 'knit', 0.0), ('fuzzy', 'fuzz', 0.25), ('long', 'knit', 0.0), ('stirrup', 'knit', 0.0)):
        more = 2.6 if n == 'long' else 0; els = []
        def k(a, z, i, rot=None):
            e = el(a, z, t, o, uv={q: [0, 0, 16, 16] for q in ('up', 'down', 'north', 'south', 'east', 'west')}, rot=rot)
            for v in e['faces'].values(): v['tintindex'] = i
            els.append(e)
        k((-0.95 - f, 0.02, -0.4), (0.95 + f, 0.5 + f, 2.6 + more), 0); k((-1.05 - f, 0.02, 2.5 + more), (1.05 + f, 0.72 + f, 3.2 + more), 1)
        k((-0.9 - f, 0.05, -2.9), (0.9 + f, 0.62 + f, -0.2), 0, ('y', 32, (0, 0, 0))); k((-0.8 - f, 0.04, -3.5 - f), (0.8 + f, 0.55 + f, -2.8), 1, ('y', 32, (0, 0, 0))); k((-1.0 - f, 0.03, -0.9), (1.0 + f, 0.68 + f, 0.6), 1, ('y', 16, (0, 0, 0)))
        if n == 'stripe': k((-1.0, 0.03, 0.9), (1.0, 0.56, 1.3), 1); k((-1.0, 0.03, 1.8), (1.0, 0.56, 2.2), 1)
        sock_disp = {
            'gui': {'rotation': [30, 225, 0], 'translation': [0, 3.5, 0], 'scale': [1.65, 1.65, 1.65]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2.0, 0], 'scale': [0.7, 0.7, 0.7]},
            'firstperson_righthand': {'rotation': [15, 160, 0], 'translation': [0.5, 1.4, 0.5], 'scale': [0.95, 0.95, 0.95]},
            'firstperson_lefthand': {'rotation': [15, 160, 0], 'translation': [0.5, 1.4, 0.5], 'scale': [0.95, 0.95, 0.95]},
            'thirdperson_righthand': {'rotation': [65, 140, 0], 'translation': [0, 2.2, 1.6], 'scale': [0.85, 0.85, 0.85]},
            'thirdperson_lefthand': {'rotation': [65, 140, 0], 'translation': [0, 2.2, 1.6], 'scale': [0.85, 0.85, 0.85]},
        }
        json.dump({'textures': {t: f'bm:block/shoe_{t}_0', 'particle': f'bm:block/shoe_{t}_0'}, 'elements': els, 'display': sock_disp}, open(A + f'models/item/{n}down_legr.json', 'w'), separators=(',', ':'))
        mud = []
        for g in (1, 2, 3):
            over = copy.deepcopy([els[i] for i in ((2, 3), (2, 3, 4), (0, 2, 3, 4))[g - 1]])
            for e in over:
                for i in range(3): e['from'][i] = round(e['from'][i] - 0.03, 4); e['to'][i] = round(e['to'][i] + 0.03, 4)
                for v in e['faces'].values(): v.pop('tintindex', None); v['texture'] = '#g'
            json.dump({'textures': {'g': f'bm:block/shoe_grime_{g}', 'particle': f'bm:block/shoe_grime_{g}'}, 'elements': over, 'display': sock_disp}, open(A + f'models/item/{n}down{g}_legr.json', 'w'), separators=(',', ':')); mud.append({'type': 'minecraft:model', 'model': f'bm:item/{n}down{g}_legr'})
        json.dump({'model': {'type': 'minecraft:composite', 'models': [{'type': 'minecraft:model', 'model': f'bm:item/{n}down_legr', 'tints': [{'type': 'minecraft:custom_model_data', 'index': i, 'default': 0xF4F4F0} for i in (0, 1)]}, _dirty(mud)]}}, open(A + f'items/{n}down_legr.json', 'w'))


def _jewel_dispatch(jewels, gold, pose_fn=None):
    """expanded barefoot jewelry (JEWEL float 1..7) with legacy flag 0 -> gold fallback; supports per-pose toe-ring lists!"""
    none = {'type': 'minecraft:empty'}
    def entry(j):
        if isinstance(j, list) and pose_fn is not None:
            return pose_fn([{'type': 'minecraft:model', 'model': 'bm:item/' + x} for x in j])
        return {'type': 'minecraft:model', 'model': 'bm:item/' + (j[len(POSES) // 2] if isinstance(j, list) else j)}
    legacy = {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 0, 'on_true': entry(gold), 'on_false': none}
    return {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': JEWEL,
            'entries': [{'threshold': k + 0.5, 'model': entry(j)} for k, j in enumerate(jewels)],
            'fallback': legacy}


def _worn(A, name, d, leg, gold, jewels):
    """sandals, lace-up sandals, flip-flops, slippers (with dangle), socks & stirrup socks"""
    by = lambda i, lo, all_: {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': i, 'entries': [{'threshold': lo + k, 'model': x} for k, x in enumerate(all_)], 'fallback': all_[0]}
    at = lambda n, tint=None: leg(MODELS.index(n), tint); tint = _tint(PLAIN.get(name[:2], 0xF3DCCB))
    bare = [at('sfoot_'), by(LENGTH, -0.5, [at('snails0_', tint), at('snails1_', tint)]), _jewel_dispatch(jewels, gold)]
    for n, els in (('sandal_', [at('sandal_')]), ('lace_', [at('lace_')]), ('flip_', [at('strap_'), by(FLAP, -0.5, [at(f'sole{k}_') for k in range(len(HANG))])])):
        json.dump(dict(d, model={'type': 'minecraft:composite', 'models': bare + els}), open(A + f'items/{n}{name}.json', 'w'), separators=(',', ':'))
    two = [{'type': 'minecraft:custom_model_data', 'index': i, 'default': c} for i, c in enumerate((0xF4F4F0, 0xFFB8D8))]
    for n in ('sock_', 'stripe_', 'fuzzy_', 'long_'): json.dump(dict(d, model={'type': 'minecraft:composite', 'models': [at('bleg_'), at(n, two), _dirty([at(f"{'f' if n == 'fuzzy_' else ''}grime{g}_") for g in (1, 2, 3)])]}), open(A + f'items/{n}{name}.json', 'w'), separators=(',', ':'))
    # Stirrup toeless socks show painted toes & jewelry while keeping the knit ankle/arch wrap!
    json.dump(dict(d, model={'type': 'minecraft:composite', 'models': bare + [at('stirrup_', two), _dirty([at(f'grime{g}_') for g in (1, 2, 3)])]}), open(A + f'items/stirrup_{name}.json', 'w'), separators=(',', ':'))
    own = [{'type': 'minecraft:constant', 'value': c} for c in {'em': (0xFFB0D8, 0xFFFFFF), 'ce': (0xA8CCE8, 0xFFFFFF), 'av': (0x3A6EA0, 0xF6EBD6), 'pq': (0xFF9A8A, 0xFFF4E8), 'kb': (0xEBC878, 0xFFF8EC), 'as': (0xFF9A4A, 0x45353A), 'al': (0xFF6AB0, 0xFFE23A), 'vv': (0xD8307A, 0xFFC84A), 'lb': (0xFFF0C0, 0x8A6AF0)}.get(name[:2], (0xFFB0D8, 0xFFFFFF))]
    json.dump(dict(d, model={'type': 'minecraft:composite', 'models': bare + [by(FLAP, -0.5, [at(f'slip{k}_', own) for k in range(len(HANG))])]}), open(A + f'items/slipper_{name}.json', 'w'), separators=(',', ':')); json.dump(dict(d, model=at('slipperoff_', own)), open(A + f'items/slipperoff_{name}.json', 'w'), separators=(',', ':'))
    for n in ('sandaloff_', 'laceoff_', 'flipoff_', 'shoeonly_', 'snowoff_', 'rainoff_', 'trekoff_'): json.dump(dict(d, model=at(n) if n in ('shoeonly_', 'snowoff_', 'rainoff_', 'trekoff_') else {'type': 'minecraft:composite', 'models': [at(n), _dirty([at(f'tread{g}_') for g in (1, 2, 3)])]}), open(A + f'items/{n}{name}.json', 'w'), separators=(',', ':'))
    # Outfit-matched snow & rain boots (tint 0 = boot body, tint 1 = fur cuff / sole trim)
    json.dump(dict(d, model={'type': 'minecraft:composite', 'models': [at('bleg_'), at('snow_')]}), open(A + f'items/snow_{name}.json', 'w'), separators=(',', ':'))
    json.dump(dict(d, model={'type': 'minecraft:composite', 'models': [at('bleg_'), at('rain_')]}), open(A + f'items/rain_{name}.json', 'w'), separators=(',', ':'))
    json.dump(dict(d, model={'type': 'minecraft:composite', 'models': [at('bleg_'), at('trek_')]}), open(A + f'items/trek_{name}.json', 'w'), separators=(',', ':'))
    json.dump(dict(d, model={'type': 'minecraft:composite', 'models': bare + [at('holey_', two), _dirty([at(f'grime{g}_') for g in (1, 2, 3)])]}), open(A + f'items/holey_{name}.json', 'w'), separators=(',', ':'))


def _leather(c, seed, line):
    """leather, or foam: a little grain, and stitches (or a rim) along the edge"""
    rnd = random.Random(seed); r, g, b = (int(c[i:i + 2], 16) for i in (1, 3, 5)); im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-7, 7) + (-26 if line and (x in (0, 15) or y in (0, 15)) else 0) + (18 if line and (x in (2, 13) and y % 3) else 0); im.putpixel((x, y), tuple(max(0, min(255, q + v)) for q in (r, g, b)) + (255,))
    return im


def _out(j, tx, els, more):
    used = {f['texture'][1:] for e in els for f in e['faces'].values()}; t = {k: v for k, v in {**tx, **more}.items() if k in used}; t['particle'] = next(iter(t.values()))
    return dict(j, textures=t, elements=els)


def _gold(who, right, j):
    hx, hy = HIP[who]; cx = hx if right else -hx; h = next(v['half'] for k, v in SHOES.items() if k.startswith({'emkw': 'em', 'ew1': 'ew', 'ew2': 'ew', 'ew3': 'ew'}.get(who, who)))
    return _out(j, {}, _bands(cx, h + 0.13, right, (cx, hy, 0.0), who=who), {'g': GOLD, 'ac': 'bm:block/shoe_jewel_pearl'})


def _jewels(who, right, j, cx=None, h=None, pv=None, y=0.0, u=0.0):
    """7 barefoot jewelry variants: 1=gold(+character charm), 2=shell/sea-glass, 3=amethyst crystal, 4=silver double, 5=flower chain, 6=jeweled barefoot sandals, 7=athletic ankle tape"""
    if cx is None:
        hx, hy = HIP[who]; cx = hx if right else -hx; pv = (cx, hy, 0.0)
        h = next(v['half'] for k, v in SHOES.items() if k.startswith({'emkw': 'em', 'ew1': 'ew', 'ew2': 'ew', 'ew3': 'ew'}.get(who, who)))
    H = h + 0.13; inner = -1 if cx > 0 else 1; out = -inner; up = y + 1.55
    b = lambda a, z, t='g', light=0, rot=None: el(a, z, t, pv, shift=(0.3, 0.3), rot=rot, light=light)
    tg = _toe_geom(cx, h, u, y)
    _, t2a, t2b, _, _, r2 = tg[1]
    _, t3a, t3b, _, _, r3 = tg[2]
    # 1. Gold (+ Ava pearl-drop, Pearl compass charm)
    j1 = _out(j, {}, _bands(cx, H, right, pv, y, who=who, u=u), {'g': GOLD, 'ac': 'bm:block/shoe_jewel_pearl'})
    # 2. Sea-glass & shell anklet
    els2 = [b((cx - H, up, -H), (cx + H, up + 0.28, H), 'g'), b((cx + out * H - 0.18, up - 0.35, -0.25), (cx + out * H + 0.18, up + 0.12, 0.22), 'ac'),
            b((cx - 0.2, up - 0.1, -H - 0.08), (cx + 0.2, up + 0.34, -H + 0.08), 'ac')]
    if right: els2.append(b((t2a, y, -2.62), (t2b, y + 0.62, -2.44), 'ac', rot=r2))
    j2 = _out(j, {}, els2, {'g': 'bm:block/shoe_jewel_shell', 'ac': 'bm:block/shoe_jewel_pearl'})
    # 3. Beaded amethyst crystal + gem toe ring
    els3 = [b((cx - H, up, -H), (cx + H, up + 0.32, H), 'g', light=6), b((cx - H + 0.04, up + 0.52, -H + 0.04), (cx + H - 0.04, up + 0.72, H - 0.04), 'ac'),
            b((cx + out * H - 0.15, up - 0.4, -0.18), (cx + out * H + 0.15, up + 0.08, 0.18), 'g', light=8)]
    if right: els3 += [b((t2a, y, -2.62), (t2b, y + 0.62, -2.44), 'ac', rot=r2), b((t2a + 0.04, y + 0.55, -2.66), (t2b - 0.04, y + 0.78, -2.4), 'g', light=8, rot=r2)]
    j3 = _out(j, {}, els3, {'g': 'bm:block/shoe_jewel_amethyst', 'ac': 'bm:block/shoe_jewel_silver'})
    # 4. Minimalist silver ankle cuff + double toe ring
    els4 = [b((cx - H, up, -H), (cx + H, up + 0.42, H), 'g'), b((cx - H + 0.03, up + 0.58, -H + 0.03), (cx + H - 0.03, up + 0.72, H - 0.03), 'g')]
    if right: els4 += [b((t2a, y, -2.62), (t2b, y + 0.62, -2.44), 'g', rot=r2), b((t3a, y, -2.54), (t3b, y + 0.56, -2.38), 'g', rot=r3)]
    j4 = _out(j, {}, els4, {'g': 'bm:block/shoe_jewel_silver'})
    # 5. Woven flower-chain anklet
    els5 = [b((cx - H, up, -H), (cx + H, up + 0.28, H), 'g'),
            b((cx - 0.25, up - 0.05, -H - 0.1), (cx + 0.25, up + 0.38, -H + 0.1), 'ac'),
            b((cx + out * H - 0.12, up - 0.05, -0.25), (cx + out * H + 0.18, up + 0.38, 0.25), 'ac'),
            b((cx - out * H - 0.18, up - 0.05, -0.25), (cx - out * H + 0.12, up + 0.38, 0.25), 'ac')]
    j5 = _out(j, {}, els5, {'g': 'bm:block/shoe_jewel_vine', 'ac': 'bm:block/shoe_jewel_flower'})
    # 6. Jeweled barefoot sandals (ankle chain + foot-top jewel chain looping to 2nd toe, zero sole!)
    tmid = (t2a + t2b) / 2
    els6 = [b((cx - H, up, -H), (cx + H, up + 0.3, H), 'g'), b((cx - 0.22, y + 0.96, -1.65), (cx + 0.22, y + 1.18, -0.6), 'g'),
            b((cx - 0.28, y + 0.92, -1.85), (cx + 0.28, y + 1.24, -1.35), 'ac', light=6),
            b((min(cx, tmid) - 0.12, y + 0.78, -2.5), (max(cx, tmid) + 0.12, y + 0.98, -1.65), 'g', rot=r2),
            b((t2a, y, -2.62), (t2b, y + 0.62, -2.44), 'g', rot=r2)]
    j6 = _out(j, {}, els6, {'g': GOLD, 'ac': 'bm:block/shoe_jewel_amethyst'})
    # 7. Athletic ankle tape wrap (Celi!)
    els7 = [b((cx - H - 0.03, up - 0.35, -H - 0.03), (cx + H + 0.03, up + 0.95, H + 0.03), 'g'),
            b((cx - H, y + 0.15, -1.45), (cx + H, y + 1.05, -0.65), 'g')]
    j7 = _out(j, {}, els7, {'g': 'bm:block/shoe_sole_band'})
    return [j1, j2, j3, j4, j5, j6, j7]


def _bands(cx, h, right, pv, y=0.0, who='', u=0.0):
    inner = -1 if cx > 0 else 1; out = -inner; up = y + 1.55; b = lambda a, z, t='g', rot=None: el(a, z, t, pv, shift=(0.3, 0.3), rot=rot); H = h - 0.13
    els = [b((cx - h, up, -h), (cx + h, up + 0.3, h)), b((cx - h + 0.04, up + 0.55, -h + 0.04), (cx + h - 0.04, up + 0.72, h - 0.04))]
    if who == 'av': els.append(b((cx + out * h - 0.16, up - 0.46, -0.22), (cx + out * h + 0.16, up + 0.04, 0.16), 'ac'))  # Ava's pearl drop
    elif who == 'pq': els += [b((cx + out * h - 0.18, up - 0.48, -0.22), (cx + out * h + 0.18, up + 0.02, 0.18), 'g'), b((cx + out * h - 0.1, up - 0.36, -0.25), (cx + out * h + 0.1, up - 0.12, 0.2), 'ac')]  # Queen Pearl's tiny compass/shell charm
    else: els.append(b((cx + out * h - 0.12, up - 0.42, -0.2), (cx + out * h + 0.12, up + 0.05, 0.12)))
    if right:
        _, t2a, t2b, _, _, r2 = _toe_geom(cx, H, u, y)[1]
        els.append(b((t2a, y, -2.62), (t2b, y + 0.62, -2.44), rot=r2))
    return els


def _tint(c): return [{'type': 'minecraft:custom_model_data', 'index': i, 'default': c} for i in (0, 1)]
PLAIN = {'ce': 0xDDEAF3, 'as': 0xE0A884, 'kb': 0xFFF1DC}                                        # (a nail with nothing on it. Everybody else's: 0xF3DCCB)


def _items(A, name, d, foot_, toes_, nails, gold, jewels, soles, finishes):
    """a bare leg's two items: unshod_ and polish_, with pose-synced toe wiggle/splay for toes, nails, finishes, sole states, and toe-ring jewelry."""
    none = {'type': 'minecraft:empty'}
    def by(i, lo, all_, still): return {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': i, 'entries': [{'threshold': lo + k, 'model': x} for k, x in enumerate(all_)], 'fallback': still}
    def pose(all_): return by(POSE, -8.5, all_, all_[len(POSES) // 2])
    sole_disp = {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': SOLE,
                 'entries': [{'threshold': k + 0.5, 'model': pose(s) if isinstance(s, list) else s} for k, s in enumerate(soles)], 'fallback': none}
    def tint_list(all_, tint): return [dict(x, tints=tint) for x in all_] if isinstance(all_, list) else dict(all_, tints=tint)
    fin_set = lambda offs, tint: {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': FINISH,
                                  'entries': [{'threshold': 0.5, 'model': pose(finishes[offs]) if isinstance(finishes[offs], list) else finishes[offs]},
                                              {'threshold': 1.5, 'model': pose(tint_list(finishes[offs + 1], tint)) if isinstance(finishes[offs + 1], list) else tint_list(finishes[offs + 1], tint)},
                                              {'threshold': 2.5, 'model': pose(finishes[offs + 2]) if isinstance(finishes[offs + 2], list) else finishes[offs + 2]}], 'fallback': none}
    fin_disp = lambda tint: by(LENGTH, 0.5, [fin_set(3, tint)], fin_set(0, tint)) if len(finishes) >= 6 else fin_set(0, tint)
    for pre, c in (('unshod_', PLAIN.get(name[:2], 0xF3DCCB)), ('polish_', 0xE88AA8)):
        tint = _tint(c)
        g = [pose(x) for x in nails(tint)]
        if pre == 'unshod_': g[0] = none
        models = [foot_, pose(toes_), by(LENGTH, 0.5, g[1:], g[0]), sole_disp, _jewel_dispatch(jewels, gold, pose)]
        if pre == 'polish_': models.append(fin_disp(tint))
        m = {'type': 'minecraft:composite', 'models': models}
        json.dump(dict(d, model=m), open(A + f'items/{pre}{name}.json', 'w'), separators=(',', ':'))


def _decals(A):
    """shared barefoot decals & props: wet/sand/mud/snow five-toe footprints, beach sand mound, and framed beach footprint keepsake"""
    o = (0.0, 0.0, 0.0)
    full = {f: [0, 0, 16, 16] for f in ('up', 'down', 'north', 'south', 'east', 'west')}
    for kind, rgba in (('wet', (36, 56, 74, 155)), ('sand', (188, 162, 114, 165)), ('mud', (84, 58, 36, 195)), ('snow', (178, 206, 232, 160))):
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                im.putpixel((x, y), rgba)
        im.save(A + f'textures/block/shoe_footprint_{kind}.png')
        els = [el((-1.2, 0.0, 1.0), (1.2, 0.08, 3.4), 'fp', o, uv=full, faces=('up',)),
               el((-1.5, 0.0, -1.6), (1.5, 0.08, 0.8), 'fp', o, uv=full, faces=('up',))]
        for i, (tx, tz, tw) in enumerate(((-1.35, -3.1, 0.72), (-0.45, -3.15, 0.5), (0.18, -2.95, 0.45), (0.72, -2.68, 0.42), (1.22, -2.35, 0.38))):
            els.append(el((tx, 0.0, tz), (tx + tw, 0.08, tz + 0.9), 'fp', o, uv=full, faces=('up',)))
        json.dump({'textures': {'fp': f'bm:block/shoe_footprint_{kind}', 'particle': f'bm:block/shoe_footprint_{kind}'}, 'elements': els}, open(A + f'models/item/footprint_{kind}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/footprint_{kind}'}}, open(A + f'items/footprint_{kind}.json', 'w'), separators=(',', ':'))
    # Beach sand mound covering ankles with room for wiggling toes
    sm = [el((2.5, 0.0, 4.0), (13.5, 3.2, 12.5), 'sd', (8, 8, 8), uv=full), el((4.0, 3.2, 5.2), (12.0, 4.8, 11.2), 'sd', (8, 8, 8), uv=full)]
    json.dump({'textures': {'sd': 'bm:block/shoe_sole_sand', 'particle': 'bm:block/shoe_sole_sand'}, 'elements': sm}, open(A + 'models/item/sand_mound.json', 'w'), separators=(',', ':'))
    json.dump({'model': {'type': 'minecraft:model', 'model': 'bm:item/sand_mound'}}, open(A + 'items/sand_mound.json', 'w'), separators=(',', ':'))
    # Beach footprint keepsake (for empty room item frames)
    kp = [el((2.0, 2.0, 7.2), (14.0, 14.0, 8.8), 'sd', (8, 8, 8), uv=full),
          el((5.2, 4.2, 7.0), (10.8, 10.6, 7.4), 'fp', (8, 8, 8), uv=full)]
    json.dump({'textures': {'sd': 'bm:block/shoe_sole_sand', 'fp': 'bm:block/shoe_footprint_sand', 'particle': 'bm:block/shoe_sole_sand'}, 'elements': kp,
               'display': {'gui': {'rotation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]}, 'fixed': {'rotation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]}}}, open(A + 'models/item/footprint_keepsake.json', 'w'), separators=(',', ':'))
    json.dump({'model': {'type': 'minecraft:model', 'model': 'bm:item/footprint_keepsake'}}, open(A + 'items/footprint_keepsake.json', 'w'), separators=(',', ':'))


# (the owner, of the Keeper of Bonds: "Model feet that are only seen when she rests on a beach or has a shoe rack in her room") She's a robe with nothing under it: these hang below her hem as she floats, of the
# same light as her hands. They're made on the skirt's joint (keeper_art.PIVOT), so what the skirt does, they do; her legs, sitting, are ShoePose's.
KEEPER = dict(pv=(0.0, 7.6, 0.0), x=1.7, half=0.95, sole=-1.45, ahead=2.6, light=8)               # (ahead: so that her toes show past the hem)
def _ahead(e, by):
    e = copy.deepcopy(e)
    for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[2] = round(v[2] - by, 4)
    return e


def _keeper(A):
    K = KEEPER; pv, h, y, L = K['pv'], K['half'], K['sole'], K['light']
    disp = json.load(open(A + 'models/item/kb_skirt.json')).get('display')
    for sd, cx in (('r', K['x']), ('l', -K['x'])):
        name = f'kb_leg{sd}'; j = {'display': disp} if disp else {}; tx = {'sk': 'bm:block/kb_hand', 'nail': NAIL}
        leg = [el((cx - h + 0.05, y + 0.9, -h + 0.05), (cx + h - 0.05, 4.4, h - 0.05), 'sk', pv, shift=(0.2, 0.5), light=L)] + foot(cx, h, pv, y, L)
        def save(n_, els, t=tx): json.dump(_out(j, t, [_ahead(e, K['ahead']) for e in els], {}), open(A + f'models/item/{n_}.json', 'w'), separators=(',', ':')); return {'type': 'minecraft:model', 'model': f'bm:item/{n_}'}
        f_ = save('foot_' + name, leg); bare = [save(f'toes{k}_{name}', toes(cx, h, pv, u, None, y, L)) for k, u in enumerate(ALL_POSES)]
        grown = [[save(f'nails{g}_{k}_{name}', toes(cx, h, pv, u, g, y, L)) for k, u in enumerate(ALL_POSES)] for g in range(len(LONG))]
        jewel_names = []
        still_idx = len(POSES) // 2
        per_pose_j = [_jewels('kb', sd == 'r', j, cx, h, pv, y, u) for u in ALL_POSES]
        for ji in range(1, 8):
            if ji in (1, 2, 3, 4, 6):
                plist = []
                for k, jms in enumerate(per_pose_j):
                    jm = jms[ji - 1]
                    jm['elements'] = [_ahead(e, K['ahead']) for e in jm['elements']]
                    jn = (f'gold_{name}' if ji == 1 else f'jewel{ji}_{name}') if k == still_idx else (f'gold{k}_{name}' if ji == 1 else f'jewel{ji}_{k}_{name}')
                    json.dump(jm, open(A + f'models/item/{jn}.json', 'w'), separators=(',', ':'))
                    plist.append(jn)
                jewel_names.append(plist)
            else:
                jm = per_pose_j[still_idx][ji - 1]
                jm['elements'] = [_ahead(e, K['ahead']) for e in jm['elements']]
                jn = f'jewel{ji}_{name}'
                json.dump(jm, open(A + f'models/item/{jn}.json', 'w'), separators=(',', ':'))
                jewel_names.append(jn)
        sole_tx = {'ssand': 'bm:block/shoe_sole_sand', 'smud1': 'bm:block/shoe_sole_mud1', 'smud2': 'bm:block/shoe_sole_mud2', 'swet': 'bm:block/shoe_sole_wet', 'sband': 'bm:block/shoe_sole_band', 'sglit': 'bm:block/shoe_sole_glit', 'nail': NAIL}
        kb_soles = [[save(f'sole_{sk}_{k}_{name}', _sole_states(cx, h, pv, y, u)[si], sole_tx) for k, u in enumerate(ALL_POSES)] for si, sk in enumerate(('sand', 'mud1', 'mud2', 'wet', 'band'))]
        kb_fin = [[save(f'nfinish{fk}_{k}_{name}', _nail_finishes(cx, h, pv, y, u)[fi], sole_tx) for k, u in enumerate(ALL_POSES)] for fi, fk in enumerate(('1', '2', '3', '1l', '2l', '3l'))]
        _items(A, name, {}, f_, bare, lambda tint: [[dict(x, tints=tint) for x in g] for g in grown], jewel_names[0], jewel_names, kb_soles, kb_fin)
        # (3.8h. The owner: "she is missing the socks (unlockable with leather) and shoe varieties": everybody else's, made on her own feet. Those by themselves, for the rack, stand at the model's middle, as the rest do)
        ankle = [el((cx - h + 0.05, 0.9, -h + 0.05), (cx + h - 0.05, 5.85, h - 0.05), 'sk', pv, shift=(0.2, 0.5))]
        more = _open('kb', cx, h, pv, pv[1], ankle, sd == 'r') + [[]] + _grime(cx, h, pv) + _tread(cx, h, pv, pv[1]) + _open_extra('kb', cx, h, pv, pv[1], sd == 'r') + _sole_states_all(cx, h, pv) + _nail_finishes_all(cx, h, pv) + _boots(cx, h, pv, 'kb', pv[1])
        boot_tx_kb = {f'{p}_kb': f'bm:block/shoe_{fn}_kb' for p, fn in (('sb', 'snow'), ('rb', 'rain'), ('sf', 'fur'), ('st', 'trim'), ('tb', 'trek'), ('tl', 'treklace'), ('ts', 'treksole'), ('tc', 'trekcuff'))}
        boot_tx_kb['g'] = GOLD
        boot_tx_kb['hl'] = 'bm:block/shoe_holey_0'; boot_tx_kb['tm'] = 'bm:block/shoe_treksteel'
        wear = {'sk': 'bm:block/kb_hand', 'nail': NAIL, **{f'fw{q}': f'bm:block/shoe_kb_{q}' for q in range(4)}, 'in': INSIDE, 'knit': 'bm:block/shoe_knit_0', 'fuzz': 'bm:block/shoe_fuzz_0', **{f'gr{q}': f'bm:block/shoe_grime_{q}' for q in (1, 2, 3)}, **{f'tr{q}': f'bm:block/shoe_tread_{q}' for q in (1, 2, 3)}, **sole_tx, **boot_tx_kb}
        names = MODELS[PLAINS:]; assert len(names) == len(more), (len(names), len(more))
        for pre, els in zip(names, more):
            if not els: continue
            els = copy.deepcopy(els); by_itself = pre in ('sandaloff_', 'laceoff_', 'flipoff_', 'slipperoff_', 'snowoff_', 'rainoff_', 'trekoff_') or pre.startswith('tread')
            for e in els:
                if any(f['texture'] == '#sk' for f in e['faces'].values()): e['light_emission'] = L
                if not by_itself:
                    for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + y, 4); v[2] = round(v[2] - K['ahead'], 4)
            m_out = _out(j, wear, els, {})
            if by_itself:
                disp = dict(m_out.get('display') or {})
                disp['gui'] = {'rotation': [30, 225, 0], 'translation': [0, 3.5, 0], 'scale': [1.65, 1.65, 1.65]}
                disp['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2.0, 0], 'scale': [0.65, 0.65, 0.65]}
                disp['firstperson_righthand'] = {'rotation': [12, 150, 0], 'translation': [0.5, 1.1, 0.5], 'scale': [0.85, 0.85, 0.85]}
                disp['firstperson_lefthand'] = {'rotation': [12, 150, 0], 'translation': [0.5, 1.1, 0.5], 'scale': [0.85, 0.85, 0.85]}
                disp['thirdperson_righthand'] = {'rotation': [65, 140, 0], 'translation': [0, 2.2, 1.6], 'scale': [0.75, 0.75, 0.75]}
                disp['thirdperson_lefthand'] = {'rotation': [65, 140, 0], 'translation': [0, 2.2, 1.6], 'scale': [0.75, 0.75, 0.75]}
                m_out['display'] = disp
            json.dump(m_out, open(A + f'models/item/{pre}{name}.json', 'w'), separators=(',', ':'))
        def leg(i, tint=None): q = {'type': 'minecraft:model', 'model': f'bm:item/{MODELS[i]}{name}'}; return dict(q, tints=tint) if tint else q
        _worn(A, name, {}, leg, jewel_names[0], jewel_names); os.remove(A + f'items/shoeonly_{name}.json')


def apply(root, only=None):
    """only: those legs, and nobody else's touched ('lb', say)"""
    A = root + '/assets/bm/'; n = 0; none = []; same = {}
    for b, _, fs in ([] if only else os.walk(A + 'models')):                                      # (what an older one of these made)
        for f in fs:
            if re.fullmatch(r'(toes|nails|snails|sole|sfoot|sandal|strap|sandaloff|flipoff|bleg|sock|long|shoeonly|f?grime|tread|stripe|fuzzy|slipper|slipperoff|stirrup|lace|laceoff|slip|sole_sand|sole_mud1|sole_mud2|sole_wet|sole_band|nfinish|gold|jewel|snow|rain|holey|trek|snowoff|rainoff|trekoff)[\d_l]*_.*_leg[rl].*', f): os.remove(os.path.join(b, f))
    os.makedirs(A + 'textures/block', exist_ok=True); _inside().save(A + 'textures/block/shoe_inside.png'); _nail().save(A + 'textures/block/toenail.png'); _boot_textures(A); _trek_textures(A); _leather('#5a2f1c', 50, True).save(A + 'textures/block/as_shoe.png')
    # Sole overlays, glitter, bandage, and jewelry material textures
    for fname, base, alpha, var in (('shoe_sole_sand', (218, 196, 146), 145, 16), ('shoe_sole_mud1', (104, 80, 52), 110, 14), ('shoe_sole_mud2', (76, 54, 34), 175, 14), ('shoe_sole_wet', (198, 230, 252), 95, 10), ('shoe_sole_band', (245, 244, 240), 255, 6), ('shoe_sole_glit', (255, 248, 255), 140, 20),
                                     ('shoe_jewel_shell', (92, 198, 186), 255, 14), ('shoe_jewel_pearl', (248, 242, 236), 255, 8), ('shoe_jewel_amethyst', (184, 102, 246), 255, 16), ('shoe_jewel_silver', (216, 224, 234), 255, 10), ('shoe_jewel_vine', (76, 168, 76), 255, 14), ('shoe_jewel_flower', (252, 174, 212), 255, 16)):
        rnd = random.Random(zlib.crc32(fname.encode())); im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                if fname == 'shoe_sole_glit' and rnd.random() > 0.28: continue
                if fname in ('shoe_sole_sand', 'shoe_sole_mud1') and rnd.random() > 0.62: continue
                im.putpixel((x, y), tuple(max(0, min(255, c + rnd.randint(-var, var))) for c in base) + (alpha,))
        im.save(A + f'textures/block/{fname}.png')
    im = Image.open(A + 'textures/block/ee_face.png').convert('RGBA'); c = im.getpixel((im.width // 2, int(im.height * .75))); rnd = random.Random(9); sk = Image.new('RGBA', (16, 16)); [sk.putpixel((x, y), tuple(max(0, min(255, q + rnd.randint(-4, 3))) for q in c[:3]) + (255,)) for y in range(16) for x in range(16)]; sk.save(A + 'textures/block/shoe_eeskin_0.png')
    for n, (many, a) in enumerate(((0.32, 70), (0.6, 130), (0.86, 190)), 1):   # (dust, dirt, and a disgrace)
        rnd = random.Random(60 + n); im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); [im.putpixel((x, y), (92 + rnd.randint(-14, 14), 78 + rnd.randint(-12, 10), 58 + rnd.randint(-10, 8), a + rnd.randint(-30, 30))) for y in range(16) for x in range(16) if rnd.random() < many]; im.save(A + f'textures/block/shoe_grime_{n}.png')
    for n, a in ((1, 70), (2, 120), (3, 175)):
        rnd = random.Random(70 + n); im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), (58 + rnd.randint(-8, 8), 40 + rnd.randint(-6, 6), 28 + rnd.randint(-5, 5), max(0, a + rnd.randint(-28, 20) - (30 if x in (0, 15) or y in (0, 15) else 0)))) for y in range(16) for x in range(16)]; im.save(A + f'textures/block/shoe_tread_{n}.png')
    for n, v in (('knit', 14), ('fuzz', 34)):                                   # (white, to be colored in)
        rnd = random.Random(v); im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), (g := 246 - (rnd.randint(0, v) if n == 'fuzz' else (v if x % 3 == 0 else 0) + (6 if y % 2 else 0)), g, g, 255)) for y in range(16) for x in range(16)]; im.save(A + f'textures/block/shoe_{n}_0.png')
    for who, cs in PAIRS.items():
        for n, c in enumerate(cs): _leather(c, 50 + n, n in (0, 1)).save(A + f'textures/block/shoe_{who}_{n}.png')
    for who in only or (*LEGS, 'lb'):
        for it in sorted(glob.glob(A + f'items/{who}_leg[rl]*.json')):
            name = os.path.basename(it)[:-5]; right = name[len(who) + 4] == 'r'; d = json.load(open(it)); made = {}
            if who == 'lb' and name not in ('lb_legr', 'lb_legl'): continue
            if who == 'as':                                     # (hers is a bare foot as it is: the whole of what's below goes on the plain leg as well, at the end)
                if name not in ('as_legr', 'as_legl'): continue
                d = {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}

            def split(m):
                if m in made: return made[m]
                ns, p = m.split(':'); r = _split(root, who, right, _load(root, who, ns, p))
                if r is None: made[m] = None; return None
                names = []
                for pre, model in zip(MODELS, r):
                    if pre in ('shoe_', 'sandaloff_', 'flipoff_', 'slipperoff_', 'laceoff_', 'snowoff_', 'rainoff_', 'trekoff_', 'shoeonly_', 'tread1_', 'tread2_', 'tread3_'):
                        model = dict(model)
                        disp = dict(model.get('display') or {})
                        disp['gui'] = {'rotation': [30, 225, 0], 'translation': [0, 3.5, 0], 'scale': [1.65, 1.65, 1.65]}
                        disp['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2.0, 0], 'scale': [0.65, 0.65, 0.65]}
                        disp['firstperson_righthand'] = {'rotation': [12, 150, 0], 'translation': [0.5, 1.1, 0.5], 'scale': [0.85, 0.85, 0.85]}
                        disp['firstperson_lefthand'] = {'rotation': [12, 150, 0], 'translation': [0.5, 1.1, 0.5], 'scale': [0.85, 0.85, 0.85]}
                        disp['thirdperson_righthand'] = {'rotation': [65, 140, 0], 'translation': [0, 2.2, 1.6], 'scale': [0.75, 0.75, 0.75]}
                        disp['thirdperson_lefthand'] = {'rotation': [65, 140, 0], 'translation': [0, 2.2, 1.6], 'scale': [0.75, 0.75, 0.75]}
                        model['display'] = disp
                    o = p.rsplit('/', 1); o = o[0] + '/' + pre + o[1]; s = json.dumps(model, separators=(',', ':'))
                    if pre[:4] in ('toes', 'nail') or MODELS.index(pre) > PLAINS:                             # (the same toes on many a leg: made once)
                        if s in same: names.append(same[s]); continue
                        same[s] = f'{ns}:{o}'
                    open(f'{root}/assets/{ns}/models/{o}.json', 'w').write(s); names.append(f'{ns}:{o}')
                made[m] = names; return names

            def walk(x, k, tint=None):
                if isinstance(x, dict):
                    if x.get('type') in ('minecraft:model', 'model') and isinstance(x.get('model'), str):
                        x['model'] = (split(x['model']) or [x['model']] * len(MODELS))[k]
                        if tint: x['tints'] = tint
                    for v in x.values(): walk(v, k, tint)
                elif isinstance(x, list):
                    for v in x: walk(v, k, tint)
                return x
            leg = lambda k, tint=None: walk(copy.deepcopy(d), k, tint)['model']; N = len(ALL_POSES); foot_ = leg(0)
            if not made or None in made.values(): none.append(name); continue
            ns, p = next(iter(made)).split(':')
            src_j = _load(root, who, ns, p)
            jewel_names = []
            still_idx = len(POSES) // 2
            per_pose_j = [_jewels(who, right, src_j, u=u) for u in ALL_POSES]
            sd_ch = 'r' if right else 'l'
            for ji in range(1, 8):
                if ji in (1, 2, 3, 4, 6):
                    plist = []
                    for k, jms in enumerate(per_pose_j):
                        jn = (f'gold_{who}_leg{sd_ch}' if ji == 1 else f'jewel{ji}_{who}_leg{sd_ch}') if k == still_idx else (f'gold{k}_{who}_leg{sd_ch}' if ji == 1 else f'jewel{ji}_{k}_{who}_leg{sd_ch}')
                        json.dump(jms[ji - 1], open(A + f'models/item/{jn}.json', 'w'), separators=(',', ':'))
                        plist.append(jn)
                    jewel_names.append(plist)
                else:
                    jn = f'jewel{ji}_{who}_leg{sd_ch}'
                    json.dump(per_pose_j[still_idx][ji - 1], open(A + f'models/item/{jn}.json', 'w'), separators=(',', ':'))
                    jewel_names.append(jn)
            g = jewel_names[0]
            soles = [[leg(MODELS.index(f'sole_{sk}_{k}_')) for k in range(N)] for sk in ('sand', 'mud1', 'mud2', 'wet', 'band')]
            finishes = [[leg(MODELS.index(f'nfinish{fk}_{k}_')) for k in range(N)] for fk in ('1', '2', '3', '1l', '2l', '3l')]
            _items(A, name, d, foot_, [leg(1 + k) for k in range(N)], lambda tint: [[leg(1 + N * (1 + i) + k, tint) for k in range(N)] for i in range(len(LONG))], g, jewel_names, soles, finishes)
            json.dump(dict(d, model=leg(MODELS.index('shoe_'))), open(A + f'items/shoe_{name}.json', 'w'), separators=(',', ':'))
            if '_g' not in name: _worn(A, name, d, leg, g, jewel_names)
            if who == 'as':
                bare = open(A + f'items/unshod_{name}.json').read()
                for q in glob.glob(A + f'items/{name}*.json'): open(q, 'w').write(bare)
            n += 1
    if not only: _keeper(A); n += 2; _down(A); _decals(A)
    if 'lb' in (only or ('lb',)):                               # (her dyes and her elements: the same feet)
        for sd in 'rl':
            ways = [os.path.basename(f)[7:-5] for f in glob.glob(A + f'items/lb_leg{sd}_*.json')]; ways = [w for w in ways if not w.startswith('_m')]
            for f in glob.glob(A + f'items/*_lb_leg{sd}.json'):
                if re.match(r'(ds[kp]|old|gd)_', os.path.basename(f)): continue
                for w in ways: shutil.copy(f, f[:-5] + w + '.json')
    assert n, 'no legs with shoes: have the models been renamed?'
    print('shoes_art:', n, 'legs with shoes that come off' + (f' ({", ".join(none)}: none to take off)' if none else ''))


if __name__ == '__main__':
    import sys
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP')
    apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
