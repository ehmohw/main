"""SHOES OFF. (The owner: "Emma, Celi, Ava, & Pearl will remove their footwear if they're on a beach, setting their shoes neatly beside them ... setting a shelf block on the wall by the floor can create a shoe
rack".) A shoe is drawn on its leg, so each of their legs, in every look that has shoes, gets three more items:
    bm:unshod_<leg>   the leg with a bare foot (Emma's sock goes with her shoe, Celi's boot is off to the knee, trousers are turned up)
    bm:polish_<leg>   the same, with its toenails painted: whatever color the item's custom_model_data says (its first color)
    (either with gold on, if its first flag's set: two bands round the ankle, and one round a toe)
    bm:shoe_<leg>     the shoe by itself, standing on its own sole: its middle is where the leg's axis meets the ground, so it sits on the foot exactly till it comes off
A look with nothing of the sort (Emma's Ethereal and Wraithfire greaves) gets neither, and the mod leaves its feet alone: it asks the pack what there is (life/Barefoot.can). To let somebody else take theirs off:
a line in SHOES, their legs in LEGS, a body in life/ShoePose.of, and their words in shoes.txt.
apply(root) is run by gen_rp at the end of its build; on its own (python3 shoes_art.py) it does the same to the pack already built, and says so in its stamp."""
import copy, glob, json, os, random, re
from PIL import Image
from rigkit import el

GOLD = 'bm:block/av_gold'
LENGTH, POSE = 6, 8                                                             # (which of the item's floats: life/ShoePose has the same)
TWINS = ('unshod_', 'polish_', 'shoe_')
# (a wiggle goes through every one of these, from the big one down and the rest up, to the other way about: the client says which, each frame it draws. mixin/client/ToesMixin)
POSES = [i / 8 for i in range(-8, 9)]; LONG = (0, 0.35)              # (and how far its nails have grown: life/RoomShoes.length)
MODELS = ['foot_'] + [f'toes{k}_' for k in range(len(POSES))] + [f'nails{g}_{k}_' for g in range(len(LONG)) for k in range(len(POSES))] + ['shoe_']
# (sandals and flip-flops: life/Footwear. The foot stands a sole's height up; a flip-flop's sole hangs from the toe, further and further, and the client says how far: life/Flops)
FLAP, HANG, UP = 10, list(range(0, 25, 2)), 0.38
PLAINS = len(MODELS); MODELS = MODELS + ['sfoot_', 'snails0_', 'snails1_', 'sandal_', 'strap_'] + [f'sole{k}_' for k in range(len(HANG))] + ['sandaloff_', 'flipoff_', 'bleg_', 'sock_', 'stripe_', 'fuzzy_', 'slipper_', 'slipperoff_', 'long_', 'shoeonly_'] + [f'{f}grime{k}_' for f in ('', 'f') for k in (1, 2, 3)] + ['tread1_', 'tread2_', 'tread3_']
# (each one's own: sandal's sole, its straps; flip-flop's sole, its strap)
PAIRS = {'em': ('#8a5a34', '#ff8ac0', '#58b7f5', '#ffd23c'), 'ce': ('#6e4a30', '#b8d8ec', '#2f6fb0', '#f2f6fa'), 'av': ('#b08a5e', '#e8c33a', '#f2ead8', '#2ac0c0'), 'pq': ('#7a4a2c', '#ff7a5a', '#ff9ad0', '#ffffff')}
PAIRS['kb'] = ('#d9b56a', '#fff4dc', '#e6a8d8', '#c9a0ff')
PAIRS['emkw'] = PAIRS['em']
LEGS = ('em', 'emkw', 'ce', 'av', 'pq', 'ew', 'ew1', 'ew2', 'ew3', 'ee')      # (ew, ee: Emma in her Wraithfire and Ethereal forms, whose greaves come off below the knee)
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
    'pq_flat':    dict(off=('pq_flat',), skin='pq_skin', to_skin=('pq_under',), half=0.95, top=0.9),
}
HIP = {**{k: (1.7, 11.0) for k in ('ew', 'ew1', 'ew2', 'ew3', 'ee')}, 'em': (1.7, 11.0), 'emkw': (1.7, 11.0), 'ce': (1.8, 13.0), 'av': (1.5, 6.0), 'pq': (1.5, 13.0)}      # (each leg's joint: phase57_art, phase66_art, ava_art, pearl_art)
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
    """five of them, the big one on the inside, each a little further back than the last. u: 0 still, 1 the big one up and the rest curled, -1 the other way about, and all that's between. nail: only the nails that go on them, that long (0 or 1)"""
    inner = -1 if cx > 0 else 1; x = cx + inner * h; w = 2 * h; out = []
    for i, (part, far, up) in enumerate(((0.32, 0.60, 0.66), (0.19, 0.60, 0.53), (0.175, 0.50, 0.49), (0.165, 0.37, 0.46), (0.15, 0.20, 0.42))):
        x1 = x - inner * w * part; a, b = sorted((x, x1)); x = x1; z = -2.35 - far
        turn = round(max(u, 0) * (30, -14, -16, -14, -10)[i] + max(-u, 0) * (-10, 16, 24, 28, 32)[i], 3); rot = ('x', -turn, ((a + b) / 2, y + 0.2, -2.2)) if turn else None
        if nail is None: out.append(el((a + 0.03, y + 0.02, z), (b - 0.03, y + up, -2.2), 'sk', pv, shift=(0.15 * i, 0.4), rot=rot, light=light)); continue
        m = (b - a) * 0.12; full = {f: [0, 0, 16, 16] for f in ('up', 'north', 'east', 'west', 'down')}; far = LONG[nail] * (1, 0.85, 0.8, 0.75, 0.7)[i]
        n = [((a + m, y + up - 0.17, z - 0.05), (b - m, y + up + 0.06, z + 0.4))]
        if far: n.append(((a + m * 1.5, y + up - 0.11, z - 0.05 - far), (b - m * 1.5, y + up + 0.04, z - 0.05)))
        for lo, hi in n:
            out.append(el(lo, hi, 'nail', pv, uv=full, faces=('up', 'north', 'east', 'west', 'down'), rot=rot, light=light))
            for f in out[-1]['faces'].values(): f['tintindex'] = i % 2                    # (every other toe has a color of its own: the same one, unless it's two-tone)
    return out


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
    keep += foot(cx, h, pv)
    # the shoe, on its own: what's in it, and down onto its sole at the model's middle
    empty = [copy.deepcopy(e) for e in shoe if not s.get('sock') or s['sock'] not in _tex(e)] + ([] if ghost else [el((cx - h * 0.78, s['top'] - 0.4, -h * 0.72), (cx + h * 0.78, s['top'] + 0.05, h * 0.82), 'in', pv)])
    if s.get('sock'): shoe = [e for e in shoe if s['sock'] not in _tex(e)] + [el((cx - 0.8, 1.5, -0.75), (cx + 0.8, 2.25, 0.85), s['sock'], pv), el((cx - 0.62, 2.0, -0.5), (cx + 0.5, 2.6, 0.55), s['sock'], pv, rot=('y', 22.5, (cx, 2, 0)))]
    elif not ghost: shoe.append(el((cx - h * 0.78, s['top'] - 0.4, -h * 0.72), (cx + h * 0.78, s['top'] + 0.05, h * 0.82), 'in', pv))
    up = hy
    for e in shoe + empty:
        for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + up, 4)
    return [_out(j, tx, keep, {'sk': skin})] + [_out(j, tx, toes(cx, h, pv, u), {'sk': skin}) for u in POSES] + [_out(j, tx, toes(cx, h, pv, u, g), {'nail': NAIL}) for g in range(len(LONG)) for u in POSES] + [_out(j, tx, shoe, {'in': INSIDE})] + [_out(j, tx, e, {'sk': skin, 'nail': NAIL, **{f'fw{n}': f'bm:block/shoe_{who}_{n}' for n in range(4)}, 'in': INSIDE, 'knit': 'bm:block/shoe_knit_0', 'fuzz': 'bm:block/shoe_fuzz_0', **{f'gr{n}': f'bm:block/shoe_grime_{n}' for n in (1, 2, 3)}, **{f'tr{n}': f'bm:block/shoe_tread_{n}' for n in (1, 2, 3)}}) for e in more + [empty] + dirt]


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
    for n, t, f in (('sock', 'knit', 0.0), ('stripe', 'knit', 0.0), ('fuzzy', 'fuzz', 0.25), ('long', 'knit', 0.0)):
        more = 2.6 if n == 'long' else 0; els = []
        def k(a, z, i, rot=None):
            e = el(a, z, t, o, uv={q: [0, 0, 16, 16] for q in ('up', 'down', 'north', 'south', 'east', 'west')}, rot=rot)
            for v in e['faces'].values(): v['tintindex'] = i
            els.append(e)
        k((-0.95 - f, 0.02, -0.4), (0.95 + f, 0.5 + f, 2.6 + more), 0); k((-1.05 - f, 0.02, 2.5 + more), (1.05 + f, 0.72 + f, 3.2 + more), 1)
        k((-0.9 - f, 0.05, -2.9), (0.9 + f, 0.62 + f, -0.2), 0, ('y', 32, (0, 0, 0))); k((-0.8 - f, 0.04, -3.5 - f), (0.8 + f, 0.55 + f, -2.8), 1, ('y', 32, (0, 0, 0))); k((-1.0 - f, 0.03, -0.9), (1.0 + f, 0.68 + f, 0.6), 1, ('y', 16, (0, 0, 0)))
        if n == 'stripe': k((-1.0, 0.03, 0.9), (1.0, 0.56, 1.3), 1); k((-1.0, 0.03, 1.8), (1.0, 0.56, 2.2), 1)
        json.dump({'textures': {t: f'bm:block/shoe_{t}_0', 'particle': f'bm:block/shoe_{t}_0'}, 'elements': els}, open(A + f'models/item/{n}down_legr.json', 'w'), separators=(',', ':'))
        mud = []
        for g in (1, 2, 3):
            over = copy.deepcopy([els[i] for i in ((2, 3), (2, 3, 4), (0, 2, 3, 4))[g - 1]])
            for e in over:
                for i in range(3): e['from'][i] = round(e['from'][i] - 0.03, 4); e['to'][i] = round(e['to'][i] + 0.03, 4)
                for v in e['faces'].values(): v.pop('tintindex', None); v['texture'] = '#g'
            json.dump({'textures': {'g': f'bm:block/shoe_grime_{g}', 'particle': f'bm:block/shoe_grime_{g}'}, 'elements': over}, open(A + f'models/item/{n}down{g}_legr.json', 'w'), separators=(',', ':')); mud.append({'type': 'minecraft:model', 'model': f'bm:item/{n}down{g}_legr'})
        json.dump({'model': {'type': 'minecraft:composite', 'models': [{'type': 'minecraft:model', 'model': f'bm:item/{n}down_legr', 'tints': [{'type': 'minecraft:custom_model_data', 'index': i, 'default': 0xF4F4F0} for i in (0, 1)]}, _dirty(mud)]}}, open(A + f'items/{n}down_legr.json', 'w'))


def _worn(A, name, d, leg, gold):
    """the two more a leg can wear, and each by itself. (Its nails show in a sandal: the item's color, and how long they are)"""
    by = lambda i, lo, all_: {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': i, 'entries': [{'threshold': lo + k, 'model': x} for k, x in enumerate(all_)], 'fallback': all_[0]}
    at = lambda n, tint=None: leg(MODELS.index(n), tint); tint = _tint(PLAIN.get(name[:2], 0xF3DCCB))
    bare = [at('sfoot_'), by(LENGTH, -0.5, [at('snails0_', tint), at('snails1_', tint)]), {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 0, 'on_true': {'type': 'minecraft:model', 'model': 'bm:item/' + gold}, 'on_false': {'type': 'minecraft:empty'}}]
    for n, els in (('sandal_', [at('sandal_')]), ('flip_', [at('strap_'), by(FLAP, -0.5, [at(f'sole{k}_') for k in range(len(HANG))])])):
        json.dump(dict(d, model={'type': 'minecraft:composite', 'models': bare + els}), open(A + f'items/{n}{name}.json', 'w'), separators=(',', ':'))
    two = [{'type': 'minecraft:custom_model_data', 'index': i, 'default': c} for i, c in enumerate((0xF4F4F0, 0xFFB8D8))]
    for n in ('sock_', 'stripe_', 'fuzzy_', 'long_'): json.dump(dict(d, model={'type': 'minecraft:composite', 'models': [at('bleg_'), at(n, two), _dirty([at(f"{'f' if n == 'fuzzy_' else ''}grime{g}_") for g in (1, 2, 3)])]}), open(A + f'items/{n}{name}.json', 'w'), separators=(',', ':'))
    own = [{'type': 'minecraft:constant', 'value': c} for c in {'em': (0xFFB0D8, 0xFFFFFF), 'ce': (0xA8CCE8, 0xFFFFFF), 'av': (0x3A6EA0, 0xF6EBD6), 'pq': (0xFF9A8A, 0xFFF4E8), 'kb': (0xEBC878, 0xFFF8EC)}.get(name[:2], (0xFFB0D8, 0xFFFFFF))]
    json.dump(dict(d, model={'type': 'minecraft:composite', 'models': bare + [at('slipper_', own)]}), open(A + f'items/slipper_{name}.json', 'w'), separators=(',', ':')); json.dump(dict(d, model=at('slipperoff_', own)), open(A + f'items/slipperoff_{name}.json', 'w'), separators=(',', ':'))
    for n in ('sandaloff_', 'flipoff_', 'shoeonly_'): json.dump(dict(d, model=at(n) if n == 'shoeonly_' else {'type': 'minecraft:composite', 'models': [at(n), _dirty([at(f'tread{g}_') for g in (1, 2, 3)])]}), open(A + f'items/{n}{name}.json', 'w'), separators=(',', ':'))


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
    """(the owner: "if you gift them gold, only while they're barefoot, they will gain anklets and a toe ring") two fine bands at the ankle, with a drop hanging from one, and a ring round a toe of the right foot"""
    hx, hy = HIP[who]; cx = hx if right else -hx; h = next(v['half'] for k, v in SHOES.items() if k.startswith({'emkw': 'em', 'ew1': 'ew', 'ew2': 'ew', 'ew3': 'ew'}.get(who, who)))
    return _out(j, {}, _bands(cx, h + 0.13, right, (cx, hy, 0.0)), {'g': GOLD})


def _bands(cx, h, right, pv, y=0.0):
    inner = -1 if cx > 0 else 1; out = -inner; up = y + 1.55; b = lambda a, z: el(a, z, 'g', pv, shift=(0.3, 0.3)); H = h - 0.13
    els = [b((cx - h, up, -h), (cx + h, up + 0.3, h)), b((cx - h + 0.04, up + 0.55, -h + 0.04), (cx + h - 0.04, up + 0.72, h - 0.04)), b((cx + out * h - 0.12, up - 0.42, -0.2), (cx + out * h + 0.12, up + 0.05, 0.12))]
    if right: x = sorted((cx + inner * (H - 2 * H * 0.32), cx + inner * (H - 2 * H * 0.51))); els.append(b((x[0], y, -2.62), (x[1], y + 0.62, -2.44)))
    return els


def _tint(c): return [{'type': 'minecraft:custom_model_data', 'index': i, 'default': c} for i in (0, 1)]
PLAIN = {'ce': 0xDDEAF3, 'kb': 0xFFF1DC}                                        # (a nail with nothing on it. Everybody else's: 0xF3DCCB)


def _items(A, name, d, foot_, toes_, nails, gold):
    """a bare leg's two items. The item's first flag says if there's gold on it; its floats, how long its nails are (LENGTH) and how its toes are (POSE). Those are worked out by the client: what the server says is only when a wiggle began, and how long it is
    (Barefoot.dress). nails(color): the nails, each length and each way, in that color till there's some on them"""
    none = {'type': 'minecraft:empty'}
    def by(i, lo, all_, still): return {'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'index': i, 'entries': [{'threshold': lo + k, 'model': x} for k, x in enumerate(all_)], 'fallback': still}
    def pose(all_): return by(POSE, -8.5, all_, all_[len(POSES) // 2])
    for pre, c in (('unshod_', PLAIN.get(name[:2], 0xF3DCCB)), ('polish_', 0xE88AA8)):
        g = [pose(x) for x in nails(_tint(c))]
        if pre == 'unshod_': g[0] = none                                        # (short, and nothing on them: there's nothing to see)
        m = {'type': 'minecraft:composite', 'models': [foot_, pose(toes_), by(LENGTH, 0.5, g[1:], g[0]), {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 0, 'on_true': {'type': 'minecraft:model', 'model': f'bm:item/{gold}'}, 'on_false': none}]}
        json.dump(dict(d, model=m), open(A + f'items/{pre}{name}.json', 'w'), separators=(',', ':'))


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
        f_ = save('foot_' + name, leg); bare = [save(f'toes{k}_{name}', toes(cx, h, pv, u, None, y, L)) for k, u in enumerate(POSES)]
        grown = [[save(f'nails{g}_{k}_{name}', toes(cx, h, pv, u, g, y, L)) for k, u in enumerate(POSES)] for g in range(len(LONG))]
        save('gold_' + name, _bands(cx, h + 0.1, sd == 'r', pv, y), {'g': GOLD})
        _items(A, name, {}, f_, bare, lambda tint: [[dict(x, tints=tint) for x in g] for g in grown], 'gold_' + name)
        # (3.8h. The owner: "she is missing the socks (unlockable with leather) and shoe varieties": everybody else's, made on her own feet. Those by themselves, for the rack, stand at the model's middle, as the rest do)
        ankle = [el((cx - h + 0.05, 0.9, -h + 0.05), (cx + h - 0.05, 5.85, h - 0.05), 'sk', pv, shift=(0.2, 0.5))]
        more = _open('kb', cx, h, pv, pv[1], ankle, sd == 'r') + [[]] + _grime(cx, h, pv) + _tread(cx, h, pv, pv[1])
        wear = {'sk': 'bm:block/kb_hand', 'nail': NAIL, **{f'fw{q}': f'bm:block/shoe_kb_{q}' for q in range(4)}, 'in': INSIDE, 'knit': 'bm:block/shoe_knit_0', 'fuzz': 'bm:block/shoe_fuzz_0', **{f'gr{q}': f'bm:block/shoe_grime_{q}' for q in (1, 2, 3)}, **{f'tr{q}': f'bm:block/shoe_tread_{q}' for q in (1, 2, 3)}}
        names = MODELS[PLAINS:]; assert len(names) == len(more), (len(names), len(more))
        for pre, els in zip(names, more):
            if not els: continue
            els = copy.deepcopy(els); by_itself = pre in ('sandaloff_', 'flipoff_', 'slipperoff_') or pre.startswith('tread')
            for e in els:
                if any(f['texture'] == '#sk' for f in e['faces'].values()): e['light_emission'] = L
                if not by_itself:
                    for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + y, 4); v[2] = round(v[2] - K['ahead'], 4)
            json.dump(_out(j, wear, els, {}), open(A + f'models/item/{pre}{name}.json', 'w'), separators=(',', ':'))
        def leg(i, tint=None): q = {'type': 'minecraft:model', 'model': f'bm:item/{MODELS[i]}{name}'}; return dict(q, tints=tint) if tint else q
        _worn(A, name, {}, leg, 'gold_' + name); os.remove(A + f'items/shoeonly_{name}.json')


def apply(root):
    A = root + '/assets/bm/'; n = 0; none = []; same = {}
    for b, _, fs in os.walk(A + 'models'):                                      # (what an older one of these made)
        for f in fs:
            if re.fullmatch(r'(toes|nails|snails|sole|sfoot|sandal|strap|sandaloff|flipoff|bleg|sock|long|shoeonly|f?grime|tread|stripe|fuzzy|slipper|slipperoff)[\d_]*_.*_leg[rl].*', f): os.remove(os.path.join(b, f))
    os.makedirs(A + 'textures/block', exist_ok=True); _inside().save(A + 'textures/block/shoe_inside.png'); _nail().save(A + 'textures/block/toenail.png')
    im = Image.open(A + 'textures/block/ee_face.png').convert('RGBA'); c = im.getpixel((im.width // 2, int(im.height * .75))); rnd = random.Random(9); sk = Image.new('RGBA', (16, 16)); [sk.putpixel((x, y), tuple(max(0, min(255, q + rnd.randint(-4, 3))) for q in c[:3]) + (255,)) for y in range(16) for x in range(16)]; sk.save(A + 'textures/block/shoe_eeskin_0.png')
    for n, (many, a) in enumerate(((0.32, 70), (0.6, 130), (0.86, 190)), 1):   # (dust, dirt, and a disgrace)
        rnd = random.Random(60 + n); im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); [im.putpixel((x, y), (92 + rnd.randint(-14, 14), 78 + rnd.randint(-12, 10), 58 + rnd.randint(-10, 8), a + rnd.randint(-30, 30))) for y in range(16) for x in range(16) if rnd.random() < many]; im.save(A + f'textures/block/shoe_grime_{n}.png')
    for n, a in ((1, 70), (2, 120), (3, 175)):
        rnd = random.Random(70 + n); im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), (58 + rnd.randint(-8, 8), 40 + rnd.randint(-6, 6), 28 + rnd.randint(-5, 5), max(0, a + rnd.randint(-28, 20) - (30 if x in (0, 15) or y in (0, 15) else 0)))) for y in range(16) for x in range(16)]; im.save(A + f'textures/block/shoe_tread_{n}.png')
    for n, v in (('knit', 14), ('fuzz', 34)):                                   # (white, to be colored in)
        rnd = random.Random(v); im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), (g := 246 - (rnd.randint(0, v) if n == 'fuzz' else (v if x % 3 == 0 else 0) + (6 if y % 2 else 0)), g, g, 255)) for y in range(16) for x in range(16)]; im.save(A + f'textures/block/shoe_{n}_0.png')
    for who, cs in PAIRS.items():
        for n, c in enumerate(cs): _leather(c, 50 + n, n in (0, 1)).save(A + f'textures/block/shoe_{who}_{n}.png')
    for who in LEGS:
        for it in sorted(glob.glob(A + f'items/{who}_leg[rl]*.json')):
            name = os.path.basename(it)[:-5]; right = name[len(who) + 4] == 'r'; d = json.load(open(it)); made = {}

            def split(m):
                if m in made: return made[m]
                ns, p = m.split(':'); r = _split(root, who, right, json.load(open(f'{root}/assets/{ns}/models/{p}.json')))
                if r is None: made[m] = None; return None
                names = []
                for pre, model in zip(MODELS, r):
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
            leg = lambda k, tint=None: walk(copy.deepcopy(d), k, tint)['model']; N = len(POSES); foot_ = leg(0)
            if not made or None in made.values(): none.append(name); continue
            g = f'gold_{who}_leg{"r" if right else "l"}'; ns, p = next(iter(made)).split(':')
            json.dump(_gold(who, right, json.load(open(f'{root}/assets/{ns}/models/{p}.json'))), open(A + f'models/item/{g}.json', 'w'), separators=(',', ':'))
            _items(A, name, d, foot_, [leg(1 + k) for k in range(N)], lambda tint: [[leg(1 + N * (1 + i) + k, tint) for k in range(N)] for i in range(len(LONG))], g)
            json.dump(dict(d, model=leg(MODELS.index('shoe_'))), open(A + f'items/shoe_{name}.json', 'w'), separators=(',', ':'))
            if '_g' not in name: _worn(A, name, d, leg, g)
            n += 1
    _keeper(A); n += 2; _down(A)
    assert n, 'no legs with shoes: have the models been renamed?'
    print('shoes_art:', n, 'legs with shoes that come off' + (f' ({", ".join(none)}: none to take off)' if none else ''))


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
