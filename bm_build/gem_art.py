"""2.96: THE GEM OF CREATIVITY, the follower - the approved mockup (mockups/creativity_gem.py) as a rigkit rig.

The shard of the Ethereal Gem that gives the Buddies life: an elongated octagon cut as a real stone - an octagonal GIRDLE, a flat
TABLE, eight sloped CROWN facets and a deeper PAVILION narrowing to the culet, each facet a thin plate at its true angle (26.x
elements turn on all three axes) so the light catches each one differently. Every colour of the rainbow swirls out of a pale heart,
little white doodles (notes, flowers, sparkles) drifting inside it: the swirl is an ANIMATED texture (32 frames, interpolated).

Its face is a text emoticon, lit on its table facet (2.96a - it floated over it before): :) c: :o :3 o3o ^-^ ;( and the rest
(EMOTES), each a little pixel-font plate (FONT) standing just proud of the table, glowing white with a dark outline so it reads
over every colour of the swirl. The plain head (cg_head) is :) ; cg_head_x<key> each of the others (phase231 picks them by mood).
It floats - its poses only move, tilt and spin it. Parts: the GEM (body); its FACE on the table (hidden when it's dim); its HALO,
a ring of tiny facet glints orbiting it (3.0a: always turning,
a full turn every HALO_TURN ticks - phase231 spins it; the poses leave it be).

THE ANIMATED TEXTURES: cg_table, cg_crown and cg_pav are vertical strips of 32 64x64 frames. The resource pack writes each with
textures() as usual (assets/bm/textures/block/<name>.png) and beside it the .png.mcmeta in ANIMATED - write_mcmeta(R2) does that,
from the follower phase's rp post (as phase61's hg_portal and phase131's apo_blackfire).

Design units: the gem's heart at PIVOT['body'] (it hovers - its lowest point ~0.6 blocks up), crown toward -z (its front)."""
import colorsys
import math

import numpy as np
from PIL import Image, ImageDraw

from rigkit import qs

PREFIX = 'cg_'
RIG_SCALE = 0.8                                    # (14 units tall -> 0.7 blocks)
PIVOT = {'body': (0, 19.0, 0), 'head': (0, 19.0, 0), 'halo': (0, 19.0, 0),
         'wing_r': (1.7, 22.8, 3.3), 'wing_l': (-1.7, 22.8, 3.3)}      # (3.0a: its forms' wings, at its back - a speck in its own form)
PARENT = {'body': None, 'head': 'body', 'halo': None, 'wing_r': 'body', 'wing_l': 'body'}
WINGS = ('wing_r', 'wing_l')
PARTS = tuple(PIVOT)
PART_K = {}
FACES = ()
SWIM_FRAMES = 8

N = 64                                    # texture px across a 16-unit face
FRAMES = 32
W, H, C = 5.0, 7.0, 2.2                   # the girdle: half width, half height, the corners' cut
TK = 0.5                                  # the table, as a share of the girdle
ZG, ZT, ZC = -0.35, -1.9, 3.3             # the girdle's half thickness, the table's height (front), the culet's depth (back)
O = np.array([8.0, 8.0, 8.0])             # (model units: the heart sits at the part's joint)
ANIMATED = {f'cg_{k}': {'animation': {'frametime': 3, 'interpolate': True}} for k in ('table', 'crown', 'pav', 'a_table', 'aw_table')}
ANIMATED.update({f'cg_a_{c}{i}': {'animation': {'frametime': 6, 'interpolate': True}} for c in 'sp' for i in range(8)})   # (3.2h: the art skin's sides - a lap round the gem every ~10 s)
ANIMATED.update({f'cg_w_{k}': {'animation': {'frametime': 3, 'interpolate': True}} for k in ('table', 'crown', 'pav')})   # (3.0a: the Wraithfire Form's smoke)
ANIMATED['cg_wf_flame'] = {'animation': {'frametime': 2, 'interpolate': True}}                                         # (...and its flames, flickering)


def write_mcmeta(R2):
    """(the follower phase's rp post) the swirl's animation, beside each strip"""
    for k, meta in ANIMATED.items():
        R2.wj(f'assets/bm/textures/block/{k}.png.mcmeta', meta)


def HIDDEN(p, pose):
    return p in ('head', 'halo') and pose.get('_dim', False)


def model_name(p, pose, suffix=''):
    return f'{PREFIX}{p}{suffix}'


# ---------------------------------------------------------------------------------------------------- textures
def octagon(s=1.0, dims=None):
    W_, H_, C_ = dims or (W, H, C)
    w, h, c = W_ * s, H_ * s, C_ * s
    return [(-w, -(h - c * 1.2)), (-w, h - c * 1.2), (-(w - c), h), (w - c, h), (w, h - c * 1.2), (w, -(h - c * 1.2)), (w - c, -h), (-(w - c), -h)]


def inside(x, y, s=1.0, pad=0.0, dims=None):
    W_, H_, C_ = dims or (W, H, C)
    w, h, c = W_ * s - pad, H_ * s - pad, C_ * s
    if abs(x) > w or abs(y) > h: return False
    return (abs(x) - (w - c)) / c + (abs(y) - (h - c * 1.2)) / (c * 1.2) <= 1.0


def swirl(f, kind):
    """one frame of the swirl: the hue turning round the heart (f / FRAMES of a turn)"""
    im = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    ph = f / FRAMES
    px_ = im.load()
    for py in range(N):
        for px in range(N):
            x = (px + 0.5) * 16 / N - 8; y = 8 - (py + 0.5) * 16 / N
            dx, dy = x / W, y / H
            r = math.hypot(dx, dy); a = math.atan2(dy, dx)
            h = ((a / (2 * math.pi)) + r * 0.55 - ph) % 1.0
            band = h * 8; fr = band - int(band)
            h = (int(band) + (0 if fr < 0.8 else (fr - 0.8) / 0.2)) / 8
            s = min(1, 0.12 + 0.8 * r * 1.4); v = 1.0 - 0.08 * r
            if kind == 'crown': s *= 0.8; v = min(1, v + 0.06)
            if kind == 'pav': s = min(1, s * 1.15); v *= 0.78
            rr, gg, bb = colorsys.hsv_to_rgb(h, s, v)
            px_[px, py] = (int(rr * 255), int(gg * 255), int(bb * 255), 255)
    if kind == 'table':                   # the doodles, drifting round with the colours
        Wt = (255, 255, 255, 255)
        glyphs = {'note': ['.##', '.#.', '.#.', '##.', '##.'], 'flower': ['.#.', '###', '.#.'], 'spark': ['.#.', '#.#', '.#.'], 'dot': ['#']}
        for g, rad, a0 in (('note', 0.22, 0.0), ('flower', 0.30, 0.25), ('spark', 0.12, 0.5), ('note', 0.32, 0.62),
                           ('spark', 0.26, 0.85), ('dot', 0.05, 0.4), ('flower', 0.15, 0.75)):
            a = 2 * math.pi * (a0 - ph * 0.5)
            cx = int(N / 2 + math.cos(a) * rad * N * W / 8); cy = int(N / 2 - math.sin(a) * rad * N * H / 8)
            for j, row in enumerate(glyphs[g]):
                for k, ch in enumerate(row):
                    if ch == '#' and 0 <= cx + k < N and 0 <= cy + j < N: px_[cx + k, cy + j] = Wt
    return im


def _glint():
    """a facet glint: white at the heart, a pale tint at its edges"""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), fill=(214, 240, 255, 255))
    d.rectangle((3, 3, 12, 12), fill=(240, 250, 255, 255))
    d.rectangle((6, 6, 9, 9), fill=(255, 255, 255, 255))
    return im


def _core():
    """the heart's star: white-hot, gold at its tips"""
    S = 32; im = Image.new('RGBA', (S, S), (0, 0, 0, 0)); px = im.load()
    for y in range(S):
        for x in range(S):
            u = abs(x + 0.5 - S / 2) / (S / 2)
            v = abs(y + 0.5 - S / 2) / (S / 2)
            t = max(u, v)
            px[x, y] = (255, 255, int(255 - 80 * t), 255) if t < 0.55 else (255, int(236 - 60 * (t - 0.55)), int(150 - 90 * (t - 0.55)), 255)
    return im


def textures():
    T = {}
    for kind in ('table', 'crown', 'pav'):
        strip = Image.new('RGBA', (N, N * FRAMES))
        for f in range(FRAMES):
            strip.paste(swirl(f, kind), (0, f * N))
        T[f'cg_{kind}'] = strip
    T['cg_glint'] = _glint()
    T['cg_core'] = _core()
    for key, txt in EMOTES:
        T[f'cg_emo_{key}'] = emote_texture(txt)
    T.update(form_textures())
    T.update(art_textures())
    return T


# ---------------------------------------------------------------------------------------------------- the face: text emoticons
# (key, text) - the head's faces, :) first (the plain head's)
# (3.2g: only the canon repertoire (the lore's list) - the keys stay, so every model and function name holds; 'lol', its signature, joins at the end)
EMOTES = [('smile', ':)'), ('cee', 'c:'), ('cat', ':3'), ('kiss', 'o3o'), ('caret', '^-^'), ('oh', ':O'), ('wink', ';)'), ('grin', ':D'),
          ('owo', 'owo'), ('heart', '<3'), ('cry', ';-;'), ('dee', ':('), ('sad', ':c'), ('tears', 'ToT'), ('angry', '>_<'), ('shout', '>.<'),
          ('flat', ':|'), ('meh', '-_-'), ('zzz', 'zzz'), ('uu', 'uwu'), ('cheer', 'XD'), ('stars', ':P'),
          ('dots', '.-.'), ('bigsmall', ':v'), ('smallbig', '>.>'), ('oe', ':/'), ('lol', 'lol')]
# a 5-row pixel font, just the marks the emoticons use ('#' lit)
FONT = {':': ['.', '#', '.', '#', '.'], ';': ['.', '#', '.', '#', '#'], ')': ['#.', '.#', '.#', '.#', '#.'], '(': ['.#', '#.', '#.', '#.', '.#'],
        '|': ['#', '#', '#', '#', '#'], 'o': ['...', '###', '#.#', '###', '...'], 'D': ['##.', '#.#', '#.#', '#.#', '##.'],
        '-': ['...', '...', '###', '...', '...'], '_': ['...', '...', '...', '...', '###'], 'z': ['....', '####', '..#.', '.#..', '####'],
        'Z': ['###', '..#', '.#.', '#..', '###'], 'u': ['...', '#.#', '#.#', '###', '...'], '\\': ['#..', '#..', '.#.', '..#', '..#'],
        '/': ['..#', '..#', '.#.', '#..', '#..'], '*': ['...', '#.#', '.#.', '#.#', '...'], '<': ['..#', '.#.', '#..', '.#.', '..#'],
        '>': ['#..', '.#.', '..#', '.#.', '#..'], '3': ['##.', '..#', '.#.', '..#', '##.'], 'c': ['...', '.##', '#..', '.##', '...'],
        '^': ['.#.', '#.#', '...', '...', '...'], 'w': ['.....', '#...#', '#.#.#', '.#.#.', '.....'], 'T': ['###', '.#.', '.#.', '.#.', '.#.'],
        '.': ['.', '.', '.', '.', '#'], 'O': ['###', '#.#', '#.#', '#.#', '###'], 'e': ['...', '.#.', '###', '#..', '.##'],
'X': ['#.#', '#.#', '.#.', '#.#', '#.#'], 'P': ['##.', '#.#', '##.', '#..', '#..'], 'l': ['#.', '#.', '#.', '#.', '##'], 'v': ['...', '#.#', '#.#', '.#.', '...']}
EMO_PX = 0.55                             # (units per texture pixel: 16 px -> an 8.8-unit plate - a face across the gem, readable from a few blocks off)


def emote_texture(txt, ink=(255, 255, 255, 255), edge=(34, 14, 52, 255)):
    """32 x 32: the emoticon in white (each font pixel 2 x 2), a thin dark outline round every mark, the rest clear
    (3.0a: ink / edge - the Wraithfire Form's are ghost-white on a soul-blue rim)"""
    cols = []
    for i, ch in enumerate(txt):
        g = FONT[ch]
        if i: cols.append(['.'] * 5)
        cols += [[row[x] for row in g] for x in range(len(g[0]))]
    S = 32
    w = len(cols) * 2; x0 = (S - w) // 2; y0 = (S - 10) // 2
    lit = {(x0 + 2 * x + i, y0 + 2 * y + j) for x, col in enumerate(cols) for y, c in enumerate(col) if c == '#' for i in (0, 1) for j in (0, 1)}
    im = Image.new('RGBA', (S, S), (0, 0, 0, 0)); px = im.load()
    for (x, y) in lit:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                if 0 <= x + dx < S and 0 <= y + dy < S and (x + dx, y + dy) not in lit:
                    px[x + dx, y + dy] = edge
    for (x, y) in lit:
        px[x, y] = ink
    return im


def face_elements(key, zt=ZT, tex='cg_emo_', k=1.0):
    """the emoticon on its plate, just proud of the table, lit (zt: the table's height - a form's cut; tex: its emoticons' set)"""
    z = 8 + zt - 0.3
    h = 8 * EMO_PX * k
    return [{'from': [8 - h, 8 - h, z - 0.02], 'to': [8 + h, 8 + h, z + 0.02], 'light_emission': 15,
             'faces': {'north': {'uv': [0, 0, 16, 16], 'texture': f'#{tex}{key}'}}}]


# ---------------------------------------------------------------------------------------------------- models
def _euler(M):
    """M = Rz(c) Ry(b) Rx(a) -> (a, b, c) in degrees"""
    b = math.asin(max(-1, min(1, -M[2, 0])))
    a = math.atan2(M[2, 1], M[2, 2]); c = math.atan2(M[1, 0], M[0, 0])
    return math.degrees(a), math.degrees(b), math.degrees(c)


def plate(P0, P1, P2, P3, tex, t=0.12, out=None, spot=None, uvbox=None, pad=0.06):
    """a thin plate over the quad P0-P1 (outer edge) / P3-P2 (inner edge), its face toward `out` (heart-relative design units)"""
    P0, P1, P2, P3 = map(np.array, (P0, P1, P2, P3))
    u = P1 - P0; wid = (np.linalg.norm(P1 - P0) + np.linalg.norm(P2 - P3)) / 2 + 0.12; u /= np.linalg.norm(u)
    v = (P2 + P3) / 2 - (P0 + P1) / 2; v -= v.dot(u) * u; hei = np.linalg.norm(v) + pad; v /= np.linalg.norm(v)
    n = np.cross(u, v)
    c = (P0 + P1 + P2 + P3) / 4
    if out is not None and n.dot(out) < 0: u = -u; n = -n
    a, b, g = _euler(np.column_stack([u, v, n]))
    cw = c + O
    lo, hi = cw - [wid / 2, hei / 2, t / 2], cw + [wid / 2, hei / 2, t / 2]
    # (a cut stone's facets each catch one tone: one spot of the swirl, where it sits - and it turns with the swirl)
    sc = spot if spot is not None else c
    ux, uy = sc[0] * 1.15 + 8, 8 - sc[1] * 1.15
    s = 0.5
    ux, uy = min(max(ux, s / 2), 16 - s / 2), min(max(uy, s / 2), 16 - s / 2)   # (3.0a: the forms' taller cut reaches past the swirl's top: its spot stays on it)
    uv = [round(max(0, ux - s / 2), 3), round(max(0, uy - s / 2), 3), round(min(16, ux + s / 2), 3), round(min(16, uy + s / 2), 3)]
    if uvbox is not None: uv = [round(x, 3) for x in uvbox]          # (3.2h: the art skin - its painted side, all of it)
    face = {'uv': uv, 'texture': f'#{tex}'}
    return {'from': [round(x, 4) for x in lo], 'to': [round(x, 4) for x in hi],
            'rotation': {'origin': [round(x, 4) for x in cw], 'x': round(a, 3), 'y': round(b, 3), 'z': round(g, 3)},
            'faces': {d: dict(face) for d in ('north', 'south', 'east', 'west', 'up', 'down')}}


def facet(P0, P1, P2, P3, tex, out, k=3, t=0.12, painted=False, pad=0.06):
    """a trapezoid facet as k strips across its slant, each as wide as its own slice; all one tone (3.2h, painted: its texture laid
    across the whole facet instead - each strip its own band of it, outer edge at the top)"""
    P0, P1, P2, P3 = map(np.array, (P0, P1, P2, P3))
    spot = (P0 + P1 + P2 + P3) / 4
    L = lambda a, b, f: a + (b - a) * f
    return [plate(L(P0, P3, j / k), L(P1, P2, j / k), L(P1, P2, (j + 1) / k), L(P0, P3, (j + 1) / k), tex, t=t, out=out, spot=spot,
                  uvbox=[0, 16 * j / k, 16, 16 * (j + 1) / k] if painted else None, pad=pad) for j in range(k)]


def gem_elements(cut=None, tex=('cg_crown', 'cg_pav', 'cg_table'), rim=None, glow=0):
    """the stone. cut: (W, H, C, ZT, ZC) - the base gem's when None (3.0a: the forms' sharper, taller cuts: FORM_CUT);
    tex: its crown, pavilion and table textures; rim: (texture, light) for the girdle (else the crown's, unlit); glow: the
    table's light_emission (the forms' inner light)"""
    W_, H_, C_, ZT_, ZC_ = cut or (W, H, C, ZT, ZC)
    dims = (W_, H_, C_)
    tc, tp, tt = tex
    els = []
    g = octagon(dims=dims); tb = octagon(TK, dims); cu = octagon(0.14, dims)
    pick = lambda t, i: t[i] if isinstance(t, (list, tuple)) else t     # (3.2g: a texture per facet - the art skin's painted sides)
    for i in range(8):
        j = (i + 1) % 8
        mid = np.array([(g[i][0] + g[j][0]) / 2, (g[i][1] + g[j][1]) / 2, 0.0])
        els += facet((*g[i], ZG), (*g[j], ZG), (*tb[j], ZT_), (*tb[i], ZT_), pick(tc, i), out=mid + [0, 0, -3])       # the crown
        els += facet((*g[i], -ZG), (*g[j], -ZG), (*cu[j], ZC_), (*cu[i], ZC_), pick(tp, i), out=mid + [0, 0, 3])      # the pavilion
        gp = plate((*g[i], -ZG), (*g[j], -ZG), (*g[j], ZG), (*g[i], ZG), rim[0] if rim else pick(tc, i), t=0.1, out=mid)   # the girdle
        if rim and rim[1]: gp['light_emission'] = rim[1]
        els.append(gp)
    step = 0.5                                     # the table: flat, face-on, sliced in rows to the octagon
    y = -H_ * TK
    while y < H_ * TK - 1e-6:
        ym = y + step / 2
        xs = [x / 8 for x in range(-80, 81) if inside(x / 8, ym, TK, dims=dims)]
        if xs:
            x1, x2 = min(xs), max(xs)
            lo, hi = [8 + x1, 8 + y, 8 + ZT_ - 0.05], [8 + x2, 8 + y + step, 8 + ZT_ + 0.15]
            uv = [round(8 + x1, 3), round(8 - (y + step), 3), round(8 + x2, 3), round(8 - y, 3)]
            e = {'from': lo, 'to': hi, 'faces': {'south': {'uv': uv, 'texture': f'#{tt}'}, 'north': {'uv': uv, 'texture': f'#{tt}'}}}
            if glow: e['light_emission'] = glow
            els.append(e)
        y += step
    return els


def core_elements():
    """a four-pointed star of light standing just proud of the table, its heart lit (light_emission)"""
    z = 8 + ZT - 0.35
    els = []
    for w, h in ((1.5, 0.22), (0.22, 2.0)):          # (a tall four-pointed star: its long arm along the gem)
        els.append({'from': [8 - w, 8 - h, z - 0.04], 'to': [8 + w, 8 + h, z + 0.04], 'light_emission': 15,
                    'faces': {d: {'uv': [0, 0, 16, 16], 'texture': '#cg_core'} for d in ('north', 'south')}})
    els.append({'from': [8 - 0.45, 8 - 0.45, z - 0.06], 'to': [8 + 0.45, 8 + 0.45, z + 0.06], 'light_emission': 15,
                'rotation': {'origin': [8, 8, z], 'axis': 'z', 'angle': 45},
                'faces': {d: {'uv': [6, 6, 10, 10], 'texture': '#cg_core'} for d in ('north', 'south')}})
    return els


HALO_R, HALO_N = 9.0, 8


def halo_elements(r=HALO_R, n=HALO_N, tex=('cg_glint',), dy=0.0, k=1.0, light=12):
    """a ring of tiny facet glints round the gem's middle, each a little diamond (a cube stood on its point), at two heights
    (3.0a, the forms: wider round their wings, each glint its own texture in turn, k their size, dy the ring's rise)"""
    els = []
    for i in range(n):
        a = 2 * math.pi * i / n
        cx, cz = 8 + r * math.cos(a), 8 + r * math.sin(a)
        cy = 8 + dy + (1.4 if i % 2 else -1.4)
        s = (0.55 if i % 2 else 0.75) * k
        els.append({'from': [round(cx - s, 4), round(cy - s, 4), round(cz - s, 4)], 'to': [round(cx + s, 4), round(cy + s, 4), round(cz + s, 4)], 'light_emission': light,
                    'rotation': {'origin': [round(cx, 4), round(cy, 4), round(cz, 4)], 'x': 45.0, 'y': round(math.degrees(-a), 3), 'z': 35.0},
                    'faces': {d: {'uv': [0, 0, 16, 16], 'texture': f'#{tex[i % len(tex)]}'} for d in ('north', 'south', 'east', 'west', 'up', 'down')}})
    return els


def models():
    M = {}

    def part(name, els):
        used = sorted({e['faces'][f]['texture'][1:] for e in els for f in e['faces']})
        M[name] = ({t: f'bm:block/{t}' for t in used}, els)
    part('cg_body', gem_elements())
    part('cg_head', face_elements('smile'))
    for key, _t in EMOTES[1:]:
        part(f'cg_head_x{key}', face_elements(key))
    part('cg_halo', halo_elements())
    for p_ in WINGS:                                   # (3.0a: the wings - nothing to see in its own form, a speck at the joint)
        part(f'cg_{p_}', [{'from': [7.99, 7.99, 7.99], 'to': [8.01, 8.01, 8.01], 'faces': {'north': {'uv': [0, 0, 1, 1], 'texture': '#cg_glint'}}}])
    for name, els in form_models().items():
        part(name, els)
    for name, els in art_models().items():
        part(name, els)
    return M


# ---------------------------------------------------------------------------------------------------- poses
# (it only floats: the gem tilts and turns, the whole rises and sinks (_off), the halo ring turns on its own (its glints travel
#  round as the poses go by); "dim" poses hide its star and its halo)
def P(**kw):
    return kw


def spin(deg):
    return qs(('y', deg))


def glide(k, lean):
    """a gliding frame: leaning into the way it goes (its top forward), a bob, the halo a step further round"""
    s = math.sin(math.pi * k / 2)
    return P(body=qs(('x', lean), ('z', 4 * s)), halo=spin(22.5 * k), _off=(0, 0.6 * abs(math.cos(math.pi * k / 2)), 0))


POSES = {
    'idle_a': P(body=qs(('y', -12)), halo=spin(0)),
    'idle_b': P(body=qs(('y', 12), ('z', 3)), halo=spin(22.5), _off=(0, 2.4, 0)),       # (3.0d: the idle bob's top - ~0.12 blocks up)
    **{f'walk_{k}': glide(k, 14) for k in range(4)},
    **{f'run_{k}': glide(k, 26) for k in range(4)},
    'jump': P(body=qs(('y', 30), ('x', -8)), halo=spin(45), _off=(0, 4.0, 0)),
    # resting low, its light gone dim
    'sit_a': P(body=qs(('x', -6)), halo=spin(0), _off=(0, -8.0, 0), _dim=True),
    # balanced on its point, turning slowly (the cycle steps it round)
    'sit_b': P(body=qs(('y', 45), ('z', 6)), halo=spin(11.25), _off=(0, -11.6, 0)),
    'sit_c': P(body=qs(('y', 135), ('z', -6)), halo=spin(33.75), _off=(0, -11.6, 0)),
    # a twirl - all the way round, up on its toes. (3.4j, the owner: "the GoC's wings still clipping sometimes when it spins around" -
    #  a display part's turn is interpolated as a turn but its place as a straight line, so one 180-degree pose swung the wings at its
    #  back straight through the gem. The twirl is now five 60-degree steps (TWIRL, phase231's cycles), and 'happy' itself - played
    #  on its own from anywhere, a life moment's - only a little happy turn, up on its toes.)
    **{f'twirl_{k}': P(body=qs(('y', 60 * k), ('z', 8)), _off=(0, 2.5, 0)) for k in range(1, 6)},
    'happy': P(body=qs(('y', 24), ('z', 8)), halo=spin(67.5), _off=(0, 2.5, 0)),
    # conjuring a Buddy: rising, the crown tipped up - then flaring forward, the halo flung round
    'conjure_up': P(body=qs(('x', -18)), halo=spin(30), _off=(0, 3.0, 0)),
    'conjure': P(body=qs(('x', 12), ('y', 8)), halo=spin(110), _off=(0, 5.0, 0)),
    # knocked: a tilt and a jolt
    'hurt': P(body=qs(('z', 26), ('x', -12)), halo=spin(5), _off=(0.8, -1.0, 0)),
    # tired: sinking, lolling, its light dim
    'tired': P(body=qs(('x', 30), ('z', -12)), halo=spin(0), _off=(0, -6.0, 0), _dim=True),
}
for _i in range(SWIM_FRAMES):                      # (bobbing on the water, rocking, the halo turning)
    _p = 2 * math.pi * _i / SWIM_FRAMES
    POSES[f'swim_{_i}'] = P(body=qs(('x', 8 + 5 * math.sin(_p)), ('z', 6 * math.cos(_p))), halo=spin(45 * _i), _off=(0, -3.0 + 1.2 * math.sin(_p), 0))

# (3.0a) the halo is no longer posed. phase231 turns it round the gem all the time instead: a step of its right_rotation every
#  few ticks, interpolated, so the glints (the white squares) circle it without stopping. A pose's own turn of the ring swung it
#  back and forth (idle_a 0 deg, idle_b 22.5 deg...). The ring now stays level at rest and rides each pose's rise and sink (_off).
HALO_TURN = 120                                    # (ticks for one full turn of the halo)
for _p in POSES.values():
    _p.pop('halo', None)

TWIRL = [f'twirl_{k}' for k in range(1, 6)] + ['happy']          # (3.4j: all the way round, 60 degrees a step - 2 ticks each)
DRAFT = ['idle_a', 'idle_b', 'walk_1', 'run_1', 'jump', 'sit_a', 'sit_b', 'sit_c', 'happy', 'conjure_up', 'conjure', 'hurt', 'tired', 'swim_2']


# ==================================================================================================== (3.0a) ITS TWO FORMS
# Handed the ETHEREAL GEM (the nine made whole - the stone it was cut from), or the WRAITHFIRE HEART (that stone's light quenching a
# Scorching Heart), the Gem takes on a form (phase231: '_e' / '_w', every part's twin). Both are the same sharper, taller cut (FORM_CUT:
# a longer octagon, a higher crown, a deeper pavilion, its point where the plain gem's is - DY lifts its heart), a crown of points on
# top and WINGS at its back (wing_r / wing_l: a speck in its own form). Its face is its emoticons still - every one, on the new table.
#   ETHEREAL '_e'   the swirl of every colour (the plain gem's own textures: a look recolours it as it does the plain gem), its table lit
#                   from within, a girdle of pale prismatic light, a crown of five crystal points, and DIAMOND WINGS - five faceted
#                   shards a side, ruby, topaz, emerald, sapphire, amethyst (cg_ew_*: a look's palette, through phase138's SIDE), lit
#                   modestly; its halo twelve glints in those colours.
#   WRAITHFIRE '_w' smoky glass swirling with cool colours (3.0g: blues, turquoise, sea glass, purple), soul-blue veins drifting in it (animated), a girdle and a crown of cyan wraith fire
#                   (animated flicker), FLAME-WISP wings, its halo soul-fire motes; its emoticons ghost-white on a soul-blue rim.
#                   (Its own colours: a form outranks a look, as Apophiss's do.)
# A form's halo circles OVER its crown (HALO_UP, HALO_RF) - round its middle it would cut through its wings - clear of every point and
# wing in every pose (tools/preview/gem_forms.py clip checks it, the ring all the way round).
import rigkit as _RK

FORMS = ('_e', '_w')
ART = '_a'                                       # (3.2g: the art skin - the owner's drawing; phase231 wears it by default)
LOOKS = FORMS + (ART, '_ae', '_aw')             # (every suffixed set of parts: the forms, the art skin, and its two forms - 3.2h)
FORM_CUT = (5.4, 9.0, 2.9, -2.5, 4.3)            # (W, H, C, ZT, ZC)
DY = FORM_CUT[1] - H                             # (2.0: its heart lifted, so its point hovers where the plain gem's does)
HALO_RF, HALO_UP = 7.0, 21.0                     # (a form's halo: over its crown, clear of every point and wing in every pose)
GEMS5 = (('ruby', (214, 30, 66)), ('topaz', (255, 172, 34)), ('emerald', (34, 206, 108)), ('sapphire', (40, 98, 232)), ('amethyst', (164, 70, 232)))
LOOK_SIDE = tuple(f'cg_ew_{k}' for k, _c in GEMS5) + ('cg_e_spike',)       # (phase231 hands these to phase138: recoloured on the swirl's range)
# THE WING (his right; in its own plane - u out from the joint, v up - swept back SWEEP_Z for each unit out): a crystal ARM, the leading
# edge, out and up to the wrist, and five long BLADES like a bird's feathers - the outer two from the wrist, the inner three from
# along the arm - overlapping into one wing; rainbow from the top: ruby, topaz, emerald, sapphire, amethyst
ARM = ((0.0, 0.0), (4.0, 3.6), (7.5, 6.5))
FEATHERS = (((7.0, 6.2), (15.5, 11.0), 5.2), ((7.2, 5.6), (16.6, 3.8), 5.6), ((5.4, 4.6), (13.2, -2.8), 5.6),
            ((3.2, 2.8), (9.2, -5.8), 5.0), ((1.2, 1.0), (4.8, -6.4), 4.0))
SWEEP_Z = 0.42                                   # (back, for each unit out)
# the crown's points (x, drop below the top, lean (deg, outward), length)
POINTS = ((0.0, 0.0, 0.0, 6.0), (1.7, 0.15, 13.0, 4.4), (-1.7, 0.15, -13.0, 4.4), (3.5, 1.5, 33.0, 3.3), (-3.5, 1.5, -33.0, 3.3))
FULL = {d: [0, 0, 16, 16] for d in ('north', 'south', 'east', 'west', 'up', 'down')}


def _u(v):
    n = math.sqrt(sum(c * c for c in v)); return tuple(c / n for c in v)


def _box(A, B, w, tex, light=0, diamond=True, ext=0.12):
    """a w-by-w box from A to B (part-relative design units: model = 8 + them), turned on its long axis to a diamond's cross-section"""
    d = tuple(B[i] - A[i] for i in range(3))
    x, y, z = _RK.frame(d, (0.0, 1.0, 0.0))
    if diamond:
        up = _u(tuple(x[i] + y[i] for i in range(3)))
        x, y, z = _RK.frame(d, up)
    L = math.sqrt(sum(c * c for c in d)) / 2 + ext
    m = tuple((A[i] + B[i]) / 2 for i in range(3))
    ang = _RK.euler([[x[0], y[0], z[0]], [x[1], y[1], z[1]], [x[2], y[2], z[2]]])
    fr, to = (m[0] - w / 2, m[1] - w / 2, m[2] - L), (m[0] + w / 2, m[1] + w / 2, m[2] + L)
    return _RK.el(fr, to, tex, (0.0, 0.0, 0.0), None if max(abs(v) for v in ang) < 1e-3 else (ang, m), uv=FULL, light=light)


def crystal(A, B, w, tex, light=0, tip_light=None):
    """a tapered crystal from A to its point at B: four boxes narrowing to a sharp tip"""
    P = lambda t: tuple(A[i] + (B[i] - A[i]) * t for i in range(3))
    steps = ((0.0, 0.42, 1.0), (0.38, 0.72, 0.74), (0.68, 0.9, 0.46), (0.86, 1.0, 0.2))
    return [_box(P(a), P(b), w * k, tex, light if b < 1.0 else (tip_light or light)) for a, b, k in steps]


def _slab(A, B, w, t, n, tex, light=0, ext=0.1):
    """a flat slab from A to B, w across (in the wing's plane) and t thick (along n, the plane's normal)"""
    d = tuple(B[i] - A[i] for i in range(3))
    x, y, z = _RK.frame(d, n)
    L = math.sqrt(sum(c * c for c in d)) / 2 + ext
    m = tuple((A[i] + B[i]) / 2 for i in range(3))
    ang = _RK.euler([[x[0], y[0], z[0]], [x[1], y[1], z[1]], [x[2], y[2], z[2]]])
    fr, to = (m[0] - w / 2, m[1] - t / 2, m[2] - L), (m[0] + w / 2, m[1] + t / 2, m[2] + L)
    return _RK.el(fr, to, tex, (0.0, 0.0, 0.0), None if max(abs(v) for v in ang) < 1e-3 else (ang, m), uv=FULL, light=light)


def blade(pts, w, n, tex, light, tip_light=None, t=0.7):
    """a crystal blade (or a flame's feather) along pts: flat in the wing's plane, narrowing to its point, its spine raised"""
    k = len(pts) - 1
    out = []
    for i in range(k):
        f = 1 - 0.7 * i / max(1, k - 1)
        out.append(_slab(pts[i], pts[i + 1], w * f, t, n, tex, light if i < k - 1 else (tip_light or light), ext=0.14))
        if i < k - 1:                                  # (the spine: a ridge down its middle, catching the light)
            out.append(_slab(pts[i], pts[i + 1], w * f * 0.2, t * 1.7, n, tex, (tip_light or light)))
    return out


def _dir(elev, side):
    e = math.radians(elev)
    return _u((side * math.cos(e), math.sin(e), SWEEP_Z))


def _plane(side):
    """the wing's plane: o (out, swept back), up, and its normal"""
    o = _u((side * 1.0, 0.0, SWEEP_Z)); u = (0.0, 1.0, 0.0)
    n = _u((o[1] * u[2] - o[2] * u[1], o[2] * u[0] - o[0] * u[2], o[0] * u[1] - o[1] * u[0]))
    return o, u, n


def wing_elements(form, side=1):
    """a wing (side 1: his right, +x; -1: his left), from its joint: diamond blades ('_e') or feathers of wraith fire ('_w')"""
    o, up, n = _plane(side)
    W3 = lambda uv, lift=0.0: tuple(o[i] * uv[0] + up[i] * uv[1] + n[i] * lift for i in range(3))
    e = form == '_e'
    els = []
    for (a, b, w), (k, _c) in zip(FEATHERS, GEMS5):
        pts = []
        for f in (0.0, 0.35, 0.65, 0.86, 1.0):
            u_ = (a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f)
            if not e: u_ = (u_[0], u_[1] + 2.2 * f * f)                    # (a flame's feather curls up at its tip)
            pts.append(W3(u_, -0.15 - 0.12 * len(els) / 9))               # (just behind the arm, each a little behind the last)
        els += blade(pts, w, n, f'cg_ew_{k}' if e else 'cg_wf_flame', 7 if e else 12, 11 if e else 15, t=0.45)
    arm = [W3(p, 0.2) for p in ARM]
    for i in range(len(arm) - 1):                                          # (the arm: the leading edge, in front of the blades)
        els.append(_box(arm[i], arm[i + 1], 1.9 - 0.4 * i, 'cg_e_spike' if e else 'cg_wf_flame', 9 if e else 14, ext=0.3))
    els.append(_box(W3((-0.4, -0.6), 0.2), W3((0.9, 0.7), 0.2), 2.4, 'cg_e_spike' if e else 'cg_wf_flame', 10 if e else 14))   # (the knot at its root)
    return els


def crown_elements(form):
    """the points on its top: crystal ('_e') or wraith fire ('_w') - body-relative (its heart at DY)"""
    Wf, Hf, Cf = FORM_CUT[:3]
    els = []
    for x, drop, lean, L in POINTS:
        y0 = DY + (Hf if abs(x) <= Wf - Cf else Hf - Cf * 1.2 * (abs(x) - (Wf - Cf)) / Cf) - drop - 0.6
        a = math.radians(lean)
        A0, B0 = (x, y0, 0.0), (x + math.sin(a) * L, y0 + math.cos(a) * L, 0.0)
        if form == '_e':
            els += crystal(A0, B0, 1.5 if x == 0 else 1.2, 'cg_e_spike', light=9, tip_light=12)
        else:
            mid = ((A0[0] + B0[0]) / 2 + 0.35 * (1 if x >= 0 else -1), (A0[1] + B0[1]) / 2, 0.0)
            els += [_box(A0, mid, 2.2 if x == 0 else 1.8, 'cg_wf_flame', 15, ext=0.2), _box(mid, B0, 1.3 if x == 0 else 1.0, 'cg_wf_flame', 15, ext=0.2)]
    return els


def _lift(els):
    return _RK.transform(els, lambda v: [v[0], v[1] + DY, v[2]])


def form_models():
    M = {}
    cut = FORM_CUT
    for f in FORMS:
        e = f == '_e'
        body = gem_elements(cut, tex=('cg_crown', 'cg_pav', 'cg_table') if e else ('cg_w_crown', 'cg_w_pav', 'cg_w_table'),
                            rim=('cg_e_spike', 9) if e else ('cg_wf_flame', 12), glow=6 if e else 8)
        M[f'cg_body{f}'] = _lift(body) + [dict(el) for el in _RK.transform(crown_elements(f), lambda v: v)]
        ft = 'cg_emo_' if e else 'cg_emw_'
        M[f'cg_head{f}'] = _lift(face_elements('smile', cut[3], ft))
        for key, _t in EMOTES[1:]:
            M[f'cg_head_x{key}{f}'] = _lift(face_elements(key, cut[3], ft))
        M[f'cg_halo{f}'] = halo_elements(HALO_RF, 12 if e else 10, tuple(f'cg_ew_{k}' for k, _c in GEMS5) + ('cg_e_spike',) if e else ('cg_w_glint',),
                                         dy=HALO_UP, k=1.0, light=13 if e else 15)
        M[f'cg_wing_r{f}'] = wing_elements(f, 1)
        M[f'cg_wing_l{f}'] = wing_elements(f, -1)
    return M


# ---------------------------------------------------------------------------------------------------- the forms' textures
def _shard(rgb):
    """a gem shard's facet: lit down one side, a white streak of light, a glint or two"""
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) / 8
            v = 1.08 - 0.5 * d + (0.14 if x < 8 else -0.06) + 0.06 * math.sin(y * 0.9)
            c = [min(255, int(rgb[i] * v)) for i in range(3)]
            if x in (5, 6): c = [int(c[i] * 0.45 + 255 * 0.55) for i in range(3)]
            if x in (0, 15) or y in (0, 15): c = [int(v_ * 0.62) for v_ in c]
            px[x, y] = (*c, 255)
    for x, y in ((5, 3), (10, 11), (9, 4)):
        px[x, y] = (255, 255, 255, 255)
    return im


def _spike():
    """pale prismatic crystal: white light, every colour faint along its facets"""
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            h = ((x + y) / 22.0) % 1.0
            r, g, b = colorsys.hsv_to_rgb(h, 0.26 - 0.12 * (1 - abs(x - 7.5) / 8), 1.0)
            k = 0.9 + 0.1 * (1 - abs(x - 7.5) / 8)
            px[x, y] = (int(r * 255 * k), int(g * 255 * k), int(b * 255 * k), 255)
    for x, y in ((4, 4), (11, 9), (6, 12)):
        px[x, y] = (255, 255, 255, 255)
    return im


SOUL_RGB = np.array([110, 240, 255], float)      # (the pack's wraithfire: Cecil's cec_eye_wraith)


# (3.0g) still every colour, as the Gem is - but the cold end of them: its swirl turns through these instead of the rainbow, under
# drifting smoke, the soul-blue veins still running up through it (the owner: "multicoloured - just cooler colours")
COOL = ((16, 24, 58),       # blackish blue
        (34, 74, 196),      # blue
        (92, 168, 255),     # light blue
        (40, 208, 206),     # turquoise
        (146, 222, 188),    # sea glass green
        (28, 132, 150),     # deep teal
        (126, 78, 224),     # purple
        (64, 40, 140))      # indigo


def _smoke(f, kind):
    """one frame of the Wraithfire Form's facets: the Gem's swirl in cool colours - blues, turquoise, sea glass, purple, a blackish
    blue - turning round a pale icy heart, smoke drifting over it, soul-blue veins drifting up through it (loops in FRAMES)"""
    t = 2 * math.pi * f / FRAMES
    ph = f / FRAMES
    ys, xs = np.mgrid[0:N, 0:N].astype(float)
    X = (xs + 0.5) / N * 2 - 1; Y = 1 - (ys + 0.5) / N * 2
    # the swirl, as the plain gem's (angle and radius turning with the frame), its eight bands the cool ones, each blending into the next
    dx, dy = X * 8 / W, Y * 8 / H
    r = np.hypot(dx, dy); a = np.arctan2(dy, dx)
    h = ((a / (2 * math.pi)) + r * 0.55 - ph) % 1.0
    band = h * len(COOL); i0 = np.floor(band).astype(int) % len(COOL); fr = band - np.floor(band)
    w = np.clip((fr - 0.7) / 0.3, 0, 1)[..., None]
    P = np.array(COOL, float)
    c = P[i0] * (1 - w) + P[(i0 + 1) % len(COOL)] * w
    heart = np.clip(1 - r * 1.6, 0, 1)[..., None] ** 1.5                   # (a pale, icy heart)
    c = c * (1 - heart * 0.75) + np.array([214, 240, 255], float) * heart * 0.75
    smoke = 0.5 + 0.25 * np.sin(3.1 * X + 2.2 * np.sin(2.0 * Y - t)) + 0.25 * np.sin(2.6 * Y + 1.4 * X - 2 * t)
    c = c * (0.62 + 0.38 * smoke[..., None])                                   # (smoky glass: darker where the smoke drifts)
    c = c * {'table': 1.0, 'crown': 0.94, 'pav': 0.7}[kind]
    vein = np.exp(-(np.sin(3.6 * X + 2.4 * np.sin(1.8 * Y - t) + 2.2 * Y - t) ** 2) / 0.035)
    vein2 = np.exp(-(np.sin(5.1 * Y - 1.7 * X + 1.3 * np.sin(2.6 * X + t) + 2 * t) ** 2) / 0.02)
    k_v = {'table': 0.7, 'crown': 0.65, 'pav': 0.55}[kind]
    v = np.clip(vein * k_v + vein2 * k_v * 0.5, 0, 1)[..., None]
    if kind == 'table':                         # (a ghost flame at its heart, rising)
        rr = np.sqrt((X * 1.6) ** 2 + ((Y + 0.25) * 1.0) ** 2)
        flame = np.clip(1.0 - rr * (1.35 + 0.25 * np.sin(6 * Y - 2 * t)), 0, 1)[..., None] * 0.4
        v = np.clip(v + flame, 0, 1)
    c = c * (1 - v) + SOUL_RGB[None, None] * v
    c = np.where(v > 0.85, c * 0.4 + 255 * 0.6, c)
    al = np.full((N, N, 1), 255.0)
    return Image.fromarray(np.concatenate([np.clip(c, 0, 255), al], axis=2).astype(np.uint8), 'RGBA')


def _flame(f):
    """a frame of wraith fire: white-cyan at its root, teal toward its tips, tongues flickering up (loops in FRAMES)"""
    t = 2 * math.pi * f / FRAMES
    ys, xs = np.mgrid[0:N, 0:N].astype(float)
    X = (xs + 0.5) / N * 2 - 1; Y01 = 1 - (ys + 0.5) / N
    I = (1.2 - Y01) * (0.8 + 0.2 * np.sin(5 * X + 2 * t)) + 0.22 * np.sin(9 * Y01 - 3 * t + 2.5 * X) * (1 - np.abs(X) * 0.6)
    I = I - 0.3 * np.abs(X) ** 2
    stops = [(0.78, (236, 255, 255)), (0.55, (140, 246, 255)), (0.34, (46, 196, 232)), (-9, (18, 104, 140))]
    out = np.zeros((N, N, 3))
    done = np.zeros((N, N), bool)
    for lv, col in stops:
        m = (I > lv) & ~done
        out[m] = col; done |= m
    a = np.full((N, N, 1), 255.0)
    return Image.fromarray(np.concatenate([out, a], axis=2).astype(np.uint8), 'RGBA')


def _mote():
    im = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), fill=(30, 150, 200, 255)); d.rectangle((3, 3, 12, 12), fill=(110, 240, 255, 255)); d.rectangle((6, 6, 9, 9), fill=(232, 255, 255, 255))
    return im


def form_textures():
    T = {}
    for k, rgb in GEMS5:
        T[f'cg_ew_{k}'] = _shard(rgb)
    T['cg_e_spike'] = _spike()
    for kind in ('table', 'crown', 'pav'):
        strip = Image.new('RGBA', (N, N * FRAMES))
        for f in range(FRAMES):
            strip.paste(_smoke(f, kind), (0, f * N))
        T[f'cg_w_{kind}'] = strip
    strip = Image.new('RGBA', (N, N * FRAMES))
    for f in range(FRAMES):
        strip.paste(_flame(f), (0, f * N))
    T['cg_wf_flame'] = strip
    T['cg_w_glint'] = _mote()
    for key, txt in EMOTES:
        T[f'cg_emw_{key}'] = emote_texture(txt, ink=(240, 255, 255, 255), edge=(6, 34, 52, 255))
    return T


# ---------------------------------------------------------------------------------------------------- the wings' poses
# (lift: up from rest about the gem's front-back line; sweep: back from rest about the vertical. Parented to the gem, they tilt and
#  turn with it. A tired or seated Gem folds them BACK; running (the gem leaning into it lifts what's at its back) they lie
#  lowered and swept, clear of the halo over its crown. idle_a / idle_b are a slow beat of them,
#  a second each.)
def wingpose(lift, sweep):
    r = qs(('y', -sweep), ('z', -lift))
    return {'wing_r': r, 'wing_l': (r[0], -r[1], -r[2], r[3])}          # (mirrored across his middle)


WING_POSE = {**{f'twirl_{k}': (14, -16) for k in range(1, 6)}, 'idle_a': (0, 0), 'idle_b': (12, -6), 'jump': (24, -14), 'sit_a': (0, 44), 'sit_b': (2, 30), 'sit_c': (2, 30), 'happy': (14, -16),
             'conjure_up': (26, 8), 'conjure': (16, -24), 'hurt': (0, 36), 'tired': (0, 46)}
WING_POSE.update({f'walk_{k}': (5 + 5 * math.sin(math.pi * k / 2), 18) for k in range(4)})
WING_POSE.update({f'run_{k}': (-8 + 3 * math.sin(math.pi * k / 2), 38) for k in range(4)})
WING_POSE.update({f'swim_{k}': (6 + 6 * math.sin(2 * math.pi * k / SWIM_FRAMES), 24) for k in range(SWIM_FRAMES)})
for _n, _p in POSES.items():
    _p.update(wingpose(*WING_POSE.get(_n, (0, 0))))


# ==================================================================================================== (3.0g) ITS SHINY, REDONE: NEGATIVE
# (the chosen look: NEGATIVE - its swirl's every band turned to its opposite hue, neon on a starlit night where its pale heart was;
#  its wing shards deep gems of their opposite hues with neon edges. opal() below is kept for its Wraithfire Form's black opal.)
# The owner: redo the Gem's shiny colours (it was 'Shiny Prismatic', a dark-violet -> magenta -> pale-gold duotone: the gem's every
# colour lost). Now an OPAL: every colour still swirls in it, but as an opal's - a milky pearl body, the swirl's hues gone soft and
# pastel through it, and the play of colour: thin bright flashes of each band's opposite hue sliding across it (so a red band flashes
# green, a blue one gold). Its wing shards opal too, each its own gem's hue gone pearly with a white sheen. Its Wraithfire Form, a
# BLACK OPAL: the smoky glass gone black, the same flashes of fire in it, vivid.
# phase138 applies SHINY_TEX on the shiny look (each texture's painter, in place of the recolour); the Wraithfire set is SHINY_W
# (stage 2: the Wraithfire Form taking the shiny look's '_c<k>' twins of cg_w_* - phase231 - as the Ethereal one takes looks).
def _hls_img(im):
    a = np.asarray(im.convert('RGBA')).astype(float) / 255
    rgb = a[..., :3]
    mx, mn = rgb.max(-1), rgb.min(-1)
    L = (mx + mn) / 2
    d = mx - mn
    S = np.where(d < 1e-6, 0, d / np.maximum(1e-6, 1 - np.abs(2 * L - 1)))
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    h = np.where(mx == r, ((g - b) / np.maximum(d, 1e-6)) % 6, np.where(mx == g, (b - r) / np.maximum(d, 1e-6) + 2, (r - g) / np.maximum(d, 1e-6) + 4)) / 6
    return a, h % 1.0, L, np.clip(S, 0, 1)


def _rgb_of(h, l, s):
    q = np.where(l < 0.5, l * (1 + s), l + s - l * s); p = 2 * l - q
    def ch(t):
        t = t % 1.0
        return np.where(t < 1 / 6, p + (q - p) * 6 * t, np.where(t < 0.5, q, np.where(t < 2 / 3, p + (q - p) * (2 / 3 - t) * 6, p)))
    return np.stack([ch(h + 1 / 3), ch(h), ch(h - 1 / 3)], -1)


def opal(im, black=False):
    """the swirl as an opal (black: a black opal): its hues kept, softened into a pearl (or a black) body, its bands flashing their
    opposite colour in thin bright streaks"""
    a, h, L, S = _hls_img(im)
    Hh, Ww = L.shape
    yy, xx = np.mgrid[0:Hh, 0:Ww]
    fy = yy % Ww                                                     # (each frame of a strip on its own)
    if black:
        body = _rgb_of(h + 0.08 * np.sin(xx / Ww * 6.3), 0.07 + 0.12 * L, 0.6)
    else:
        body = _rgb_of(h, 0.88 + 0.08 * L, 0.55)
    # the play of colour: broad patches of vivid fire drifting along the swirl's bands (the hue each patch flashes walks round the
    # wheel across the stone, so one stone shows every colour)
    w = np.sin((h * 5.0 + (xx * 0.8 + fy * 0.5) / Ww * 2.0) * 2 * np.pi) * 0.6 + np.sin(((xx - fy * 0.7) / Ww * 3.1 + h * 3.0) * 2 * np.pi) * 0.4
    flash = np.clip((w - (0.15 if black else 0.3)) / 0.35, 0, 1)
    fh = h + 0.5 + (xx + fy) / Ww * 0.35
    fc = _rgb_of(fh, 0.55 if black else 0.6, 1.0)
    out = body * (1 - flash[..., None] * (0.95 if black else 0.8)) + fc * flash[..., None] * (0.95 if black else 0.8)
    if not black:
        glint = np.clip((np.sin(((xx - fy) / Ww * 3.0 + h * 2.0) * 2 * np.pi) - 0.9) / 0.1, 0, 1)   # (pearly white lights)
        out = out * (1 - glint[..., None] * 0.8) + glint[..., None] * 0.8
    o = np.concatenate([np.clip(out, 0, 1), a[..., 3:]], -1)
    return Image.fromarray((o * 255 + 0.5).astype('uint8'), 'RGBA')


def opal_shard(im):
    """a wing shard as an opal one: pearl white, a band of every colour sliding down it (its own gem's hue at its heart), its spine
    white"""
    a, h, L, S = _hls_img(im)
    Hh, Ww = L.shape
    yy, xx = np.mgrid[0:Hh, 0:Ww]
    body = _rgb_of(h, 0.9, 0.5)
    fh = h + (yy / Hh - 0.5) * 0.9
    band = np.clip(1 - np.abs(((xx + yy * 0.5) / Ww) % 1.0 - 0.55) * 3.2, 0, 1)
    out = body * (1 - band[..., None] * 0.85) + _rgb_of(fh, 0.58, 1.0) * band[..., None] * 0.85
    out = np.where(((xx == 5) | (xx == 6))[..., None], 1.0, out)
    o = np.concatenate([np.clip(out, 0, 1), a[..., 3:]], -1)
    return Image.fromarray((o * 255 + 0.5).astype('uint8'), 'RGBA')


def negative(im):
    """the swirl as its own negative: every band its opposite hue, neon-bright, its pale heart gone to a deep night - starlit"""
    a, h, L, S = _hls_img(im)
    Hh, Ww = L.shape
    yy, xx = np.mgrid[0:Hh, 0:Ww]
    fy = yy % Ww
    L2 = np.clip(0.66 - 0.56 * L, 0.06, 0.62)
    out = _rgb_of(h + 0.5, L2, np.clip(0.35 + S, 0, 1))
    v = ((xx * 73856093) ^ (fy * 19349663)) % 997 / 997.0
    star = (v < 0.012) & (L > 0.55)
    out = np.where(star[..., None], 1.0, out)
    o = np.concatenate([np.clip(out, 0, 1), a[..., 3:]], -1)
    return Image.fromarray((o * 255 + 0.5).astype('uint8'), 'RGBA')


def negative_shard(im):
    """a wing shard in negative: a deep gem of its opposite hue, its edges neon, its spine white"""
    a, h, L, S = _hls_img(im)
    Hh, Ww = L.shape
    yy, xx = np.mgrid[0:Hh, 0:Ww]
    d = np.abs(xx - (Ww - 1) / 2) / (Ww / 2)
    out = _rgb_of(h + 0.5, 0.16 + 0.42 * d, 1.0)
    out = np.where(((xx == 5) | (xx == 6))[..., None], _rgb_of(h + 0.5, 0.85, 1.0), out)
    o = np.concatenate([np.clip(out, 0, 1), a[..., 3:]], -1)
    return Image.fromarray((o * 255 + 0.5).astype('uint8'), 'RGBA')


SHINY_TEX = {'cg_table': negative, 'cg_crown': negative, 'cg_pav': negative, **{f'cg_ew_{k}': negative_shard for k, _c in GEMS5}, 'cg_e_spike': negative}
SHINY_W = {'cg_w_table': lambda im: opal(im, True), 'cg_w_crown': lambda im: opal(im, True), 'cg_w_pav': lambda im: opal(im, True)}


# ---------------------------------------------------------------------------------------------------- (3.0g, take 2) NO RAINBOW AT ALL
# The owner: the negative rainbow "is way too similar" - it still reads as the rainbow gem. So the shiny drops the rainbow: one
# precious scheme, the swirl's light and shade kept (so it still turns, its doodles still drift) but in a single material. Three
# options for the owner to pick (SHINY_PICK): GILDED (polished gold, white-diamond shards), PEARL (pearl white, pale gold), OBSIDIAN
# (black glass, silver and starlight). Each has its Wraithfire set too (SHINY_W: the smoky glass in that material's dark).
def mono(im, ramp, glint='#ffffff', stars=0.0):
    a = np.asarray(im.convert('RGBA')).astype(float) / 255
    L = 0.299 * a[..., 0] + 0.587 * a[..., 1] + 0.114 * a[..., 2]
    vis = a[..., 3] > 0
    lo, hi = (np.percentile(L[vis], 2), np.percentile(L[vis], 98)) if vis.any() else (0, 1)
    t = np.clip((L - lo) / max(0.05, hi - lo), 0, 1)
    S = np.array([[int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)] for c in ramp])
    x = t * (len(S) - 1); i = np.minimum(x.astype(int), len(S) - 2); f = (x - i)[..., None]
    out = S[i] * (1 - f) + S[i + 1] * f
    Hh, Ww = L.shape
    yy, xx = np.mgrid[0:Hh, 0:Ww]
    fy = yy % Ww
    g = np.array([int(glint[i:i + 2], 16) / 255 for i in (1, 3, 5)])
    band = np.clip(1 - np.abs(((xx + fy) / Ww) % 1.0 - 0.3) * 9, 0, 1) * 0.55             # (a facet's flash of light)
    out = out * (1 - band[..., None]) + g * band[..., None]
    if stars:
        v = ((xx * 73856093) ^ (fy * 19349663)) % 997 / 997.0
        out = np.where((v < stars)[..., None], g, out)
    o = np.concatenate([np.clip(out, 0, 1), a[..., 3:]], -1)
    return Image.fromarray((o * 255 + 0.5).astype('uint8'), 'RGBA')


def _opt(body, shard, spike, wr, glint='#ffffff', stars=0.0, wglint='#ffffff'):
    t = {n: (lambda im, b=body: mono(im, b, glint, stars)) for n in ('cg_table', 'cg_crown', 'cg_pav')}
    t.update({f'cg_ew_{k}': (lambda im, s=shard: mono(im, s, glint)) for k, _c in GEMS5})
    t['cg_e_spike'] = lambda im: mono(im, spike, glint)
    w = {n: (lambda im: mono(im, wr, wglint, stars * 0.5)) for n in ('cg_w_table', 'cg_w_crown', 'cg_w_pav')}
    return t, w


SHINY_OPTIONS = {
    'gilded': ('Shiny Gilded', _opt(['#5a3a08', '#b07a1a', '#e8b840', '#fff0a8'], ['#a8b8d0', '#e4ecf8', '#ffffff'], ['#c89a30', '#fff0b0', '#ffffff'],
                                    ['#140c02', '#3a2808', '#8a6418', '#e8b840'], glint='#fffbe8', wglint='#ffe080')),
    'pearl': ('Shiny Pearl', _opt(['#a898b0', '#e4dce8', '#fbf6f8', '#ffffff'], ['#c8a050', '#f0d890', '#fff8e0'], ['#e8d8e8', '#ffffff'],
                                  ['#1c1a22', '#4a4652', '#a8a0b0', '#f0ecf4'], glint='#fff4d0', wglint='#f8f4ff')),
    'obsidian': ('Shiny Obsidian', _opt(['#05050a', '#16161e', '#3a3a48', '#8a8aa0'], ['#5a6070', '#c8d0dc', '#ffffff'], ['#8a90a0', '#e8ecf4', '#ffffff'],
                                        ['#020204', '#0a0a10', '#26263a', '#7a7aa0'], glint='#e8eeff', stars=0.012, wglint='#c8d0ff')),
}
SHINY_PICK = 'gilded'                     # (the owner picks; shiny.LOOKS['gem'] takes its name)
SHINY_TEX, SHINY_W = SHINY_OPTIONS[SHINY_PICK][1]


# ---------------------------------------------------------------------------------------------------- (3.0g, final) SHINY HARLEQUIN
# The owner: "mix all 3 of those shines with a multi-coloured black and white gem with gold accents". So: every facet a harlequin of
# diamonds, black obsidian (silver sheen, starlight specks) and pearl white (a soft lilac-pink sheen) in turn, leaded in polished
# gold; the swirl's own light still moving under it. Its wing shards black and pearl in turn, each edged and tipped in gold; its crown
# points gold. The Wraithfire Form's smoky glass: the same harlequin gone smoky (black and pale grey-pearl), its gold leading dimmer.
def harlequin(im, smoky=False, cells=2.5):
    a = np.asarray(im.convert('RGBA')).astype(float) / 255
    L = 0.299 * a[..., 0] + 0.587 * a[..., 1] + 0.114 * a[..., 2]
    Hh, Ww = L.shape
    yy, xx = np.mgrid[0:Hh, 0:Ww]
    fy = yy % Ww
    s = Ww / cells
    u, v = (xx + fy) / s, (xx - fy) / s                       # (a diagonal lattice: diamonds)
    cu, cv = np.floor(u), np.floor(v)
    dark = ((cu + cv) % 2) == 0
    fu, fv = u - cu, v - cv
    edge = (np.minimum(np.minimum(fu, 1 - fu), np.minimum(fv, 1 - fv)) * s) < max(0.6, Ww / 80)
    t = np.clip((L - L.min()) / max(0.05, L.max() - L.min()), 0, 1)[..., None]
    if smoky:
        blk = np.array([0.03, 0.035, 0.05]) * (1 - t) + np.array([0.16, 0.17, 0.22]) * t
        prl = np.array([0.42, 0.42, 0.48]) * (1 - t) + np.array([0.78, 0.78, 0.84]) * t
        gold = np.array([0.55, 0.42, 0.14])
    else:
        blk = np.array([0.04, 0.04, 0.07]) * (1 - t) + np.array([0.30, 0.31, 0.40]) * t
        prl = np.array([0.80, 0.76, 0.84]) * (1 - t) + np.array([1.0, 0.98, 1.0]) * t
        gold = np.array([0.95, 0.74, 0.24])
    out = np.where(dark[..., None], blk, prl)
    sheen = np.clip(1 - np.abs(fu - fv) * 3, 0, 1)[..., None] * 0.25                 # (each diamond catches the light along its middle)
    out = out * (1 - sheen) + np.where(dark[..., None], np.array([0.75, 0.8, 0.95]), np.array([1.0, 0.92, 0.98])) * sheen
    st = (((xx * 73856093) ^ (fy * 19349663)) % 997 / 997.0 < 0.02) & dark
    out = np.where(st[..., None], 1.0, out)
    out = np.where(edge[..., None], gold, out)
    o = np.concatenate([np.clip(out, 0, 1), a[..., 3:]], -1)
    return Image.fromarray((o * 255 + 0.5).astype('uint8'), 'RGBA')


def harlequin_shard(black):
    def f(im):
        a = np.asarray(im.convert('RGBA')).astype(float) / 255
        Hh, Ww = a.shape[:2]
        yy, xx = np.mgrid[0:Hh, 0:Ww]
        d = np.abs(xx - (Ww - 1) / 2) / (Ww / 2)
        c = (np.array([0.06, 0.06, 0.09]) + d[..., None] * np.array([0.3, 0.32, 0.42])) if black else (np.array([1.0, 0.98, 1.0]) - d[..., None] * np.array([0.2, 0.22, 0.14]))
        gold = np.array([0.95, 0.74, 0.24])
        c = np.where(((xx == 0) | (xx == Ww - 1) | (yy == 0) | (yy == Hh - 1))[..., None], gold, c)       # (gold-edged)
        c = np.where((yy < Hh * 0.2)[..., None], gold * 0.6 + c * 0.4, c)                               # (gold-tipped)
        c = np.where(((xx == 5) | (xx == 6))[..., None], np.array([1.0, 0.95, 0.8]) if black else np.array([1.0, 0.9, 0.55]), c)
        o = np.concatenate([np.clip(c, 0, 1), a[..., 3:]], -1)
        return Image.fromarray((o * 255 + 0.5).astype('uint8'), 'RGBA')
    return f


SHINY_OPTIONS['harlequin'] = ('Shiny Harlequin', (
    {'cg_table': harlequin, 'cg_crown': harlequin, 'cg_pav': harlequin,
     **{f'cg_ew_{k}': harlequin_shard(i % 2 == 0) for i, (k, _c) in enumerate(GEMS5)},
     'cg_e_spike': lambda im: mono(im, ['#8a5a10', '#e8b840', '#fff4c0'], '#ffffff')},
    {n: (lambda im: harlequin(im, True)) for n in ('cg_w_table', 'cg_w_crown', 'cg_w_pav')}))
SHINY_PICK = 'harlequin'
SHINY_TEX, SHINY_W = SHINY_OPTIONS[SHINY_PICK][1]
SHINY_TEX = dict(SHINY_TEX, **SHINY_W)                  # (phase138 paints the Wraithfire set on the shiny look too)
LOOK_SHINY_ONLY = tuple(SHINY_W)                        # (...and only on it: phase138)


# ==================================================================================================== (3.2g) THE ART SKIN
# From the owner's drawing (the story branch's art/Gem of Creativity.png): the Gem as it is when it's free - the same tall cut as its
# forms, each side PAINTED its own colour (wet paint still dripping, a few white sparkles), the rainbow swirl on its table with its
# notes drifting in it, a silver rim on every edge, a crown of pale glass shards, long glassy wings (pale aqua and blush, edged in
# silver) and, for its halo, a ring of CONFETTI cubes over its crown. Its faces are its emoticons, as ever. The wearer's choice (phase231:
# on by default; off for the plain gem), and over its two forms only if they ask for it.
# the eight sides, as octagon() lists them: its -x side first, which is on your RIGHT as it faces you (its front is -z). As drawn, seen
# face-on: right red, upper right crimson, top pink, upper left lavender, left cyan, lower left green, bottom yellow-green, lower right gold
ART_SIDES = ((214, 34, 16), (200, 28, 88), (240, 104, 236), (196, 136, 252), (88, 236, 250), (112, 240, 76), (156, 204, 8), (218, 182, 14))
ART_WINGS = ((112, 214, 240), (246, 168, 160), (96, 190, 246), (160, 232, 240), (248, 150, 176))       # (aqua, blush, sky, frost, rose)
CONFETTI = ((236, 40, 24), (30, 110, 236), (246, 220, 30), (40, 210, 40), (150, 60, 230))


def _sparkle(px, x, y, size, col=(255, 255, 255, 255)):
    for d in range(-size, size + 1):
        for (u, v) in ((x + d, y), (x, y + d)):
            if 0 <= u < 32 and 0 <= v < 32: px[u, v] = col


def _art_side(rgb, dark=False, seed=0):
    """a painted side: its colour, a lighter wash of wet paint running down from its top edge (drips of different lengths), a few
    white sparkles; the pavilion's (dark) a shade deeper"""
    S = 32
    k = 0.72 if dark else 1.0
    base = tuple(int(c * k) for c in rgb)
    wash = tuple(min(255, int(c * k * 1.18 + 26)) for c in rgb)
    im = Image.new('RGBA', (S, S), (*base, 255)); px = im.load()
    rnd = np.random.RandomState(1000 + seed)
    for x in range(S):                                       # (the wash, and its drips)
        L = 6 + int(4 * math.sin(x * 0.7 + seed)) + (rnd.randint(4, 12) if rnd.rand() < 0.18 else 0)
        for y in range(min(S, max(2, L))):
            px[x, y] = (*wash, 255)
    for y in range(S):                                       # (a soft shade down its far side)
        for x in range(S - 6, S):
            r, g, b, a = px[x, y]
            f = 0.9 - 0.02 * (x - (S - 6))
            px[x, y] = (int(r * f), int(g * f), int(b * f), 255)
    for _ in range(3):
        _sparkle(px, rnd.randint(4, 28), rnd.randint(10, 28), rnd.choice([1, 2]))
    return im


def _art_rim():
    """bright silver"""
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16):
            v = int(206 + 34 * math.sin((x + y) * 0.35))
            px[x, y] = (v, v, min(255, v + 10), 255)
    return im


def _art_glass(top, bottom):
    """pale glass: one tint across to another, the same all the way down (a pane's strips each show a band of it: they match) - calm"""
    S = 32
    im = Image.new('RGBA', (S, S)); px = im.load()
    for y in range(S):
        for x in range(S):
            f = x / (S - 1)
            c = [top[i] * (1 - f) + bottom[i] * f for i in range(3)]
            px[x, y] = tuple(int(min(255, v)) for v in c) + (255,)
    return im


def _calm_across(im, a, b):
    """a pane's calm painter: one colour across to another, the same all the way down (an animated strip's every frame)"""
    W_, H_ = im.size
    out = Image.new('RGBA', (W_, H_)); px = out.load()
    for x in range(W_):
        f = x / max(1, W_ - 1)
        c = tuple(int(a[i] * (1 - f) + b[i] * f) for i in range(3))
        for y in range(H_):
            px[x, y] = (*c, 255)
    return out


def _calm(im, top, bottom):
    """a calm painter: the texture's own size (an animated strip's every frame), a smooth fall from one colour to another"""
    W_, H_ = im.size
    out = Image.new('RGBA', (W_, H_)); px = out.load()
    for y in range(H_):
        f = (y % W_) / max(1, W_ - 1)
        c = tuple(int(top[i] * (1 - f) + bottom[i] * f) for i in range(3))
        for x in range(W_):
            px[x, y] = (*c, 255)
    return out


def _confetti(rgb):
    im = Image.new('RGBA', (16, 16), (*rgb, 255)); px = im.load()
    for y in range(16):
        for x in range(16):
            if x < 5 or y < 5: px[x, y] = tuple(min(255, int(c * 1.25 + 30)) for c in rgb) + (255,)
            if x > 11 or y > 11: px[x, y] = tuple(int(c * 0.7) for c in rgb) + (255,)
    return im


def art_textures():
    T = {}
    # (the sides' paint travels round the gem: each side passes its colour on to the next, all the way round in one loop of the
    #  animation - the plain gem's passive swirl, in the drawing's colours; frame 0 is the drawing as drawn)
    n_ = len(ART_SIDES)
    def tint(i, f):
        t = (f / FRAMES) * n_
        a, b = ART_SIDES[(i - int(t)) % n_], ART_SIDES[(i - int(t) - 1) % n_]
        w = t - int(t)
        return tuple(int(a[c] * (1 - w) + b[c] * w) for c in range(3))
    for i in range(n_):
        for kind, dark, seed in (('s', False, i), ('p', True, 10 + i)):
            strip = Image.new('RGBA', (32, 32 * FRAMES))
            for f in range(FRAMES):
                strip.paste(_art_side(tint(i, f), dark=dark, seed=seed), (0, 32 * f))
            T[f'cg_a_{kind}{i}'] = strip
    strip = Image.new('RGBA', (N, N * FRAMES))
    for f in range(FRAMES):
        strip.paste(_wheel(f), (0, f * N))
    T['cg_a_table'] = strip
    T['cg_a_rim'] = _art_rim()
    # (the Wraithfire Form in the art skin's shape: calm dark glass, the cool colours round its sides, lighter at the top)
    for i in range(8):
        c = COOL[(i * 3) % len(COOL)]
        T[f'cg_aw_s{i}'] = _calm(Image.new('RGBA', (32, 32)), tuple(min(255, int(v * 1.25 + 30)) for v in c), tuple(int(v * 0.55) for v in c))
        T[f'cg_aw_p{i}'] = _calm(Image.new('RGBA', (32, 32)), tuple(int(v * 0.7) for v in c), tuple(int(v * 0.35) for v in c))
    strip = Image.new('RGBA', (N, N * FRAMES))
    for f in range(FRAMES):
        strip.paste(_wheel(f, COOL), (0, f * N))
    T['cg_aw_table'] = strip
    soul = tuple(int(v) for v in SOUL_RGB)
    for j in range(5):
        T[f'cg_aw_w{j + 1}'] = _art_glass(soul if j % 2 == 0 else (60, 120, 220), (40, 70, 180) if j % 2 == 0 else soul)
    T['cg_aw_glass'] = _art_glass((200, 250, 255), soul)
    for j, (k_, rgb) in enumerate(GEMS5):                     # (the Ethereal Form's panes: smooth glass in each gem's colour)
        T[f'cg_ae_w{j}'] = _art_glass(tuple(min(255, int(c * 1.15 + 40)) for c in rgb), tuple(int(c * 0.8) for c in rgb))
    T['cg_aw_shine'] = _calm(Image.new('RGBA', (16, 16)), (220, 252, 255), soul)
    shine = Image.new('RGBA', (16, 16)); spx = shine.load()     # (light on an edge: white at its heart, a cool silver toward its sides)
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) / 8
            spx[x, y] = (int(255 - 40 * d), int(255 - 30 * d), 255, 255)
    T['cg_a_shine'] = shine
    T['cg_a_glass'] = _art_glass((214, 240, 248), (246, 214, 222))
    AQUA, BLUSH = (120, 214, 236), (248, 186, 178)
    for j, (a, b) in enumerate(((AQUA, BLUSH), (BLUSH, AQUA), ((150, 226, 240), (246, 206, 196)), ((246, 176, 170), (160, 226, 238)), (AQUA, (236, 226, 236)))):
        T[f'cg_a_w{j + 1}'] = _art_glass(a, b)
    for j, rgb in enumerate(CONFETTI):
        T[f'cg_a_c{j + 1}'] = _confetti(rgb)
    return T


# its own shape, as drawn: a broad stone with a big flat table and a short bevel (ART_CUT, ART_TK), a silver line on every edge; a fan of
# thin flat glass shards on top, one jutting from its shoulder; and wide wings of flat angular panes - an upper tier reaching out and a
# little up, a lower tier hanging down, small loose panes past the tips - each pane edged in silver
ART_CUT = (5.8, 8.4, 3.5, -3.1, 4.6)            # (W, H, C, ZT, ZC - measured off the drawing: deep corner cuts (a short top edge, long diagonals))
ART_TK = 0.5                                   # (its table: half the face, as drawn)
ART_ZG = 0.7                                   # (its girdle's half thickness: the plain gem's - the drawing's white outline is only its style)
ART_FACE = 1.3                                 # (its face, bigger on the table, as drawn)
ART_DY = ART_CUT[1] - H                        # (its heart lifted so its point hovers where the plain gem's does)
ART_HALO_UP = HALO_UP + 0.5                  # (its confetti close round its crown, as drawn)
SHINE = 0.16                                   # (the light along its edges: a fine line, not a band)
EDGE = 0.42                                    # (the silver lines' width)
# a wing's panes, in the wing's own plane (u out from the joint, v up): (centre u, centre v, length, width, angle (deg), glass)
# a wing's panes, traced off the drawing and fitted like a puzzle: each lobe is one outline cut into panes along SHARED edges (u out from the
# joint, v up, in the wing's plane), then every pane drawn in toward its middle by PANE_GAP, so a thin even gap runs between neighbours.
# UPPER LOBE: the big inner pane, a long strip over it, the outer pane; LOWER LOBE: a pane angled down and out, under it one hanging
# down and one beside it; and a few small loose panes past the tips.
WING_K = 0.8                                    # (the drawing's wings span about three and a half gems: this many units per traced unit)
PANE_GAP = 0.45                                 # (traced units each pane is drawn in by: the gap between two is twice it)
_A0, _A1, _B0, _B1, _C0, _C1, _T0, _T1 = (1.0, 1.5), (3.0, 9.0), (12.0, 4.5), (13.5, 11.2), (20.0, 6.6), (21.0, 11.4), (4.4, 12.4), (13.9, 14.0)
_D0, _D1, _D2, _D3, _E = (1.0, 0.5), (11.0, -1.5), (12.5, -6.0), (4.5, -4.5), (8.0, -5.16)
PANES = ((_A0, _B0, _B1, _A1, 1), (_A1, _B1, _T1, _T0, 2), (_B0, _C0, _C1, _B1, 3),
         ((21.2, 7.0), (25.6, 8.2), (26.0, 10.6), (21.9, 11.0), 5), ((22.0, 12.0), (25.0, 12.6), (25.3, 13.7), (22.3, 13.3), 2),
         (_D0, _D1, _D2, _D3, 4), (_D3, _E, (7.6, -13.0), (3.6, -11.4), 5), (_E, _D2, (11.0, -9.6), (7.8, -9.0), 1),
         ((9.0, -11.0), (10.5, -11.3), (10.6, -12.4), (9.1, -12.2), 3), ((12.0, -10.6), (13.0, -10.8), (13.1, -11.7), (12.1, -11.5), 2))


def _inset(quad, d):
    """a pane drawn in toward its middle: each corner moved d along the line to the centre"""
    cx = sum(q[0] for q in quad) / 4; cy = sum(q[1] for q in quad) / 4
    out = []
    for x, y in quad:
        L = math.hypot(cx - x, cy - y) or 1.0
        f = min(d / L, 0.45)
        out.append((x + (cx - x) * f, y + (cy - y) * f))
    return out


# the crown's shards: (x on its top, lean (deg, outward), length, width); and the one at its shoulder (your left as it faces you)
SHARDS = ((0.0, 0.0, 7.6, 1.7), (-1.7, -11.0, 6.2, 1.3), (1.8, 13.0, 6.6, 1.3), (-3.4, -28.0, 4.2, 1.0), (3.3, 31.0, 4.6, 1.0))


def _edge(A, B, tex='cg_a_rim', w=EDGE, light=6):
    return _box(A, B, w, tex, light, diamond=False, ext=0.05)


def art_body(D=None):
    """the stone: its painted sides (the whole texture across each), a thin girdle in their colours, the colour wheel on its table
    (no outline band: only a fine line of light catching each front edge). D: the dress it wears (ART_DRESS: the art skin's own, or a
    form's in the art skin's shape)"""
    D = D or ART_DRESS['_a']
    W_, H_, C_, ZT_, ZC_ = ART_CUT
    ZG_ = -ART_ZG
    dims = (W_, H_, C_)
    g = octagon(dims=dims); tb = octagon(ART_TK, dims); cu = octagon(0.14, dims)
    els = []
    for i in range(8):
        j = (i + 1) % 8
        mid = np.array([(g[i][0] + g[j][0]) / 2, (g[i][1] + g[j][1]) / 2, 0.0])
        els += facet((*g[i], ZG_), (*g[j], ZG_), (*tb[j], ZT_), (*tb[i], ZT_), D['side'](i), out=mid + [0, 0, -3], painted=True)
        els += facet((*g[i], -ZG_), (*g[j], -ZG_), (*cu[j], ZC_), (*cu[i], ZC_), D['pav'](i), out=mid + [0, 0, 3], painted=True)
        gp = plate((*g[i], -ZG_), (*g[j], -ZG_), (*g[j], ZG_), (*g[i], ZG_), D['girdle'](i), t=0.1, out=mid, uvbox=[0, 12, 16, 16])   # (the girdle: its side's own paint)
        if D.get('girdle_light'): gp['light_emission'] = D['girdle_light']
        els.append(gp)
        # light catching its edges: fine, bright, lit lines on the table's rim, each corner's edge and the girdle's front edge
        els.append(_edge((*tb[i], ZT_ - 0.1), (*tb[j], ZT_ - 0.1), D['shine'], SHINE, 13))
        els.append(_edge((*g[i], ZG_ - 0.06), (*tb[i], ZT_ - 0.1), D['shine'], SHINE, 13))
        els.append(_edge((*g[i], ZG_ - 0.06), (*g[j], ZG_ - 0.06), D['shine'], SHINE, 13))
    # (3.2l, the owner: "there's a hole in its back" - the pavilion's facets meet a small octagon at its point (cu), open till now:
    #  capped with a plate of its own paint, sliced to the octagon as the table is)
    #  and a wider backing plate just inside the facets, where they narrow to the point and leave chinks between them
    cs = 0.25
    for sc, z0, z1 in ((0.14, ZC_ - 0.15, ZC_ + 0.05), (0.34, None, None), (0.55, None, None), (0.78, None, None)):
        if z0 is None:                              # (inside the pavilion where it's this wide, a little short of its facets)
            zs = -ZG_ + (1 - sc) / (1 - 0.14) * (ZC_ + ZG_)
            z0, z1 = zs - 0.35, zs - 0.15
        yc = -H_ * sc
        while yc < H_ * sc - 1e-6:
            ym = yc + cs / 2
            xs = [x / 16 for x in range(-200, 201) if inside(x / 16, ym, sc, dims=dims)]
            if xs:
                x1, x2 = min(xs) - 0.06, max(xs) + 0.06
                els.append({'from': [8 + x1, 8 + yc - 0.02, 8 + z0], 'to': [8 + x2, 8 + yc + cs + 0.02, 8 + z1],
                            'faces': {'south': {'uv': [4, 4, 12, 12], 'texture': f"#{D['pav'](0)}"}, 'north': {'uv': [4, 4, 12, 12], 'texture': f"#{D['pav'](0)}"}}})
            yc += cs
    step = 0.5                                     # (the table, sliced in rows to its octagon - the colour wheel across all of it)
    y = -H_ * ART_TK
    k = 16 / (2 * max(W_, H_) * ART_TK)
    while y < H_ * ART_TK - 1e-6:
        ym = y + step / 2
        xs = [x / 8 for x in range(-90, 91) if inside(x / 8, ym, ART_TK, dims=dims)]
        if xs:
            x1, x2 = min(xs), max(xs)
            lo, hi = [8 + x1, 8 + y, 8 + ZT_ - 0.05], [8 + x2, 8 + y + step, 8 + ZT_ + 0.15]
            uv = [min(16, max(0, v)) for v in (round(8 + x1 * k, 3), round(8 - (y + step) * k, 3), round(8 + x2 * k, 3), round(8 - y * k, 3))]
            els.append({'from': lo, 'to': hi, 'light_emission': D['table_light'], 'faces': {'south': {'uv': uv, 'texture': f"#{D['table']}"}, 'north': {'uv': uv, 'texture': f"#{D['table']}"}}})
        y += step
    return els


def _wheel(f, palette=None):
    """one frame of the art skin's table: a colour wheel round its heart (hue by angle, turning f / FRAMES of the way), white at the
    very centre, the doodles drifting in it as on the plain gem's"""
    im = Image.new('RGBA', (N, N)); px = im.load()
    ph = f / FRAMES
    for py in range(N):
        for qx in range(N):
            x = (qx + 0.5) / N * 2 - 1; y = 1 - (py + 0.5) / N * 2
            r = math.hypot(x, y); a = math.atan2(y, x)
            h = (a / (2 * math.pi) + ph) % 1.0
            sat = min(1.0, 0.25 + r * 1.4)
            if palette:                                      # (round a palette instead of the rainbow, white at the heart)
                t = h * len(palette); a_, b_ = palette[int(t) % len(palette)], palette[(int(t) + 1) % len(palette)]; w = t - int(t)
                col = [a_[c] * (1 - w) + b_[c] * w for c in range(3)]
                col = [v * sat + 235 * (1 - sat) for v in col]
                px[qx, py] = (int(col[0]), int(col[1]), int(col[2]), 255)
                continue
            rr, gg, bb = colorsys.hsv_to_rgb(h, sat, 1.0)
            px[qx, py] = (int(rr * 255), int(gg * 255), int(bb * 255), 255)
    rnd = np.random.RandomState(7)
    pts = [(rnd.rand(), 0.25 + 0.6 * rnd.rand()) for _ in range(9)]
    for i, (a0, rad) in enumerate(pts):                  # (sparkles and notes, turning with the wheel)
        a = 2 * math.pi * (a0 - ph)
        cx = int(N / 2 + math.cos(a) * rad * N / 2); cy = int(N / 2 - math.sin(a) * rad * N / 2)
        glyph = ['.#.', '###', '.#.'] if i % 3 else ['.##', '.#.', '##.']
        for j, row in enumerate(glyph):
            for k_, ch in enumerate(row):
                if ch == '#' and 0 <= cx + k_ < N and 0 <= cy + j < N: px[cx + k_, cy + j] = (255, 255, 255, 255)
    return im


def _glass_shard(A, B, w, tex='cg_a_glass', light=9):
    """a thin flat glass shard from A to its point at B, facing you: three slabs narrowing to the tip"""
    P = lambda t: tuple(A[i] + (B[i] - A[i]) * t for i in range(3))
    n = (0.0, 0.0, 1.0)
    out = []
    for a, b, k in ((0.0, 0.45, 1.0), (0.4, 0.78, 0.66), (0.74, 1.0, 0.3)):
        out.append(_slab(P(a), P(b), w * k, 0.35, n, tex, light, ext=0.08))
    return out


def art_crown(D=None):
    """the fan of glass shards on its top, and the one at its shoulder (body-relative, its heart at ART_DY); D: its dress"""
    D = D or ART_DRESS['_a']
    Wf, Hf, Cf = ART_CUT[:3]
    els = []
    for x, lean, L, w in SHARDS:
        y0 = ART_DY + (Hf if abs(x) <= Wf - Cf else Hf - Cf * 1.2 * (abs(x) - (Wf - Cf)) / Cf) - 0.8
        a = math.radians(lean)
        els += _glass_shard((x, y0, -0.2), (x + math.sin(a) * L, y0 + math.cos(a) * L, -0.2), w, D['shard'], D['shard_light'])
    # (3.2l, the owner: "1 extra crown spike sticking out on the right side that needs to be removed" - the shard at its shoulder is gone)
    return els


def art_wing(side=1, D=None):
    """a wing of four-cornered glass panes fitted like a puzzle, a thin gap between each, aqua to blush (side 1: his right, +x); D: its dress"""
    D = D or ART_DRESS['_a']
    o, up, n = _plane(side)
    W3 = lambda uv, lift=0.0: np.array([(o[i] * uv[0] + up[i] * uv[1]) * WING_K + n[i] * lift for i in range(3)])
    els = []
    for k_, (*quad, gl) in enumerate(PANES):
        quad = _inset(quad, PANE_GAP * (0.6 if abs(quad[1][0] - quad[0][0]) < 2.5 else 1.0))
        lift = -0.15 - 0.03 * k_                               # (each a hair behind the last: they overlap, never fight)
        P = [W3(q, lift) for q in quad]
        big = abs(quad[1][0] - quad[0][0]) + abs(quad[2][1] - quad[1][1]) > 6
        f_ = facet(P[0], P[1], P[2], P[3], D['pane'](gl, k_), out=np.array(n), k=4 if big else 2, t=0.28, painted=True, pad=0.45)   # (strips overlapping: one solid pane)
        for js, e in enumerate(f_):
            if D.get('pane_light'): e['light_emission'] = D['pane_light']
            dz = [n[i] * 0.035 * js for i in range(3)]        # (each strip a hair in front of the last: overlapping, never fighting)
            e['from'] = [round(e['from'][i] + dz[i], 4) for i in range(3)]; e['to'] = [round(e['to'][i] + dz[i], 4) for i in range(3)]
            e['rotation']['origin'] = [round(e['rotation']['origin'][i] + dz[i], 4) for i in range(3)]
        els += f_
    els.append(_box(tuple(W3((-0.4, -0.4), 0.1)), tuple(W3((1.4, 1.2), 0.1)), 2.0, D['shard'], D['shard_light']))      # (the knot at its root)
    return els


# (3.2h) its dresses: the art skin's own, and its two forms in the art skin's shape. '_ae' the Ethereal Form: the five gems round its
# sides (ruby, topaz, emerald, sapphire, amethyst), the swirl lit from within on its table, a prismatic girdle and shards, its wing
# panes smooth glass in the gems' colours, its halo the gems' glints; '_aw' the Wraithfire Form: calm dark
# glass in the cool colours (no smoke - the owner: "really noisy"), a cool colour wheel on its table, soul-blue glass shards and wings,
# lit; its faces ghost-white)
_GEM5 = [k for k, _c in GEMS5]
ART_DRESS = {
    '_a': dict(side=lambda i: f'cg_a_s{i}', pav=lambda i: f'cg_a_p{i}', girdle=lambda i: f'cg_a_s{i}', shine='cg_a_shine', table='cg_a_table',
               table_light=8, shard='cg_a_glass', shard_light=9, pane=lambda gl, k: f'cg_a_w{gl}', face='cg_emo_',
               halo=(tuple(f'cg_a_c{j + 1}' for j in range(5)), 10, 11)),
    '_ae': dict(side=lambda i: f'cg_ew_{_GEM5[i % 5]}', pav=lambda i: f'cg_ew_{_GEM5[(i + 2) % 5]}', girdle=lambda i: 'cg_e_spike', girdle_light=9,
                shine='cg_a_shine', table='cg_table', table_light=10, shard='cg_e_spike', shard_light=10, pane=lambda gl, k: f'cg_ae_w{k % 5}',
                pane_light=7, face='cg_emo_', halo=(tuple(f'cg_ew_{k}' for k in _GEM5) + ('cg_e_spike',), 12, 13)),
    '_aw': dict(side=lambda i: f'cg_aw_s{i}', pav=lambda i: f'cg_aw_p{i}', girdle=lambda i: f'cg_aw_s{i}', girdle_light=6, shine='cg_aw_shine',
                table='cg_aw_table', table_light=10, shard='cg_aw_glass', shard_light=15, pane=lambda gl, k: f'cg_aw_w{gl}', pane_light=12,
                face='cg_emw_', halo=(('cg_w_glint',), 10, 15)),
}
ART_LOOKS = tuple(ART_DRESS)                     # ('_a', '_ae', '_aw')


def art_face_k(txt):
    """(3.2l, the owner: "some emojis are too large for the front facet") an emoticon's size on the art skin's table: ART_FACE, or
    smaller - so the whole of it (its outline too) sits inside the table's width with a margin. A wide one (zzz, uwu, >_<) shrinks;
    a short one (:) c: <3) keeps the bigger face."""
    cols = sum(len(FONT[ch][0]) for ch in txt) + 5 * (len(txt) - 1)
    ink = cols * 2 + 2                                         # (texture px, with the outline)
    fit = 0.86 * 2 * ART_CUT[0] * ART_TK                       # (the table's width at its middle, less a margin)
    return min(ART_FACE, fit / (ink * 2 * 8 * EMO_PX / 32))


def art_models():
    lift = lambda els: _RK.transform(els, lambda v: [v[0], v[1] + ART_DY, v[2]])
    M = {}
    for sfx, D in ART_DRESS.items():
        M[f'cg_body{sfx}'] = lift(art_body(D)) + art_crown(D)
        M[f'cg_head{sfx}'] = lift(face_elements('smile', ART_CUT[3], D['face'], art_face_k(':)')))
        for key, t_ in EMOTES[1:]:
            M[f'cg_head_x{key}{sfx}'] = lift(face_elements(key, ART_CUT[3], D['face'], art_face_k(t_)))
        tex, n_, light = D['halo']
        M[f'cg_halo{sfx}'] = halo_elements(HALO_RF + 0.5, n_, tex, dy=ART_HALO_UP, k=0.85, light=light)
        M[f'cg_wing_r{sfx}'] = art_wing(1, D)
        M[f'cg_wing_l{sfx}'] = art_wing(-1, D)
    return M


# (3.2h) THE ART SKIN UNDER THE LOOKS. The wardrobe's looks recolour its painted sides, its table and its wing panes as they do the
# plain gem's swirl (phase138 SIDE: on the swirl's range, so Ruby Facets make a ruby gem and ruby wings); its confetti, glass shards
# and edge light keep their own colours on every look but the shiny. Its SHINY: Shiny Harlequin, as the plain gem's - its sides and
# table black and pearl diamonds leaded in gold, its panes black and pearl in turn, gold-edged; gold shards, gold light along its
# edges, and confetti in gold, black and pearl. (Its two forms wear the forms' own textures, so their looks and shiny come with them.)
ART_LOOK_SIDE = tuple(f'cg_a_{c}{i}' for c in 'sp' for i in range(len(ART_SIDES))) + ('cg_a_table',) + tuple(f'cg_a_w{j + 1}' for j in range(5)) + tuple(f'cg_ae_w{j}' for j in range(5))
_GOLD, _BLACK, _PEARL = (236, 186, 60), (24, 24, 34), (244, 236, 246)
_PEARL_HI, _PEARL_LO, _BLACK_HI, _BLACK_LO = (252, 248, 252), (206, 198, 214), (70, 72, 92), (14, 14, 22)
ART_SHINY = {**{f'cg_a_{c}{i}': (lambda blk, dk: (lambda im: _calm(im, *((_BLACK_HI, _BLACK_LO) if blk else (_PEARL_HI, _PEARL_LO)))
                                                  if not dk else _calm(im, *(((40, 40, 54), (8, 8, 12)) if blk else ((176, 168, 186), (120, 112, 132))))))(i % 2 == 0, c == 'p')
                for c in 'sp' for i in range(len(ART_SIDES))},
             'cg_a_table': lambda im: mono(im, ['#b89040', '#f0e4c8', '#ffffff'], '#ffffff'),
             **{f'cg_a_w{j + 1}': (lambda blk: (lambda im: _calm_across(im, *((_BLACK_HI, _BLACK_LO) if blk else (_PEARL_HI, _PEARL_LO)))))(j % 2 == 0) for j in range(5)},
             **{f'cg_ae_w{j}': (lambda blk: (lambda im: _calm_across(im, *((_BLACK_HI, _BLACK_LO) if blk else (_PEARL_HI, _PEARL_LO)))))(j % 2 == 0) for j in range(5)},
             'cg_a_glass': lambda im: mono(im, ['#8a5a10', '#e8b840', '#fff4c0'], '#ffffff'),
             'cg_a_shine': lambda im: mono(im, ['#c89030', '#f4d070', '#fffbe8'], '#ffffff'),
             **{f'cg_a_c{j + 1}': (lambda c: (lambda im: _confetti(c)))((_GOLD, _BLACK, _PEARL, _GOLD, _BLACK)[j]) for j in range(5)},
             # (its Wraithfire Form, shiny: the same calm black and pearl, a shade smokier)
             **{f'cg_aw_{c}{i}': (lambda blk: (lambda im: _calm(im, *(((54, 56, 72), (10, 10, 16)) if blk else ((200, 196, 210), (130, 124, 142))))))(i % 2 == 0)
                for c in 'sp' for i in range(8)},
             'cg_aw_table': lambda im: mono(im, ['#383848', '#b0acc0', '#f0eef8'], '#ffffff'),
             **{f'cg_aw_w{j + 1}': (lambda blk: (lambda im: _calm_across(im, *(((54, 56, 72), (10, 10, 16)) if blk else ((210, 206, 220), (150, 144, 160))))))(j % 2 == 0) for j in range(5)},
             'cg_aw_glass': lambda im: mono(im, ['#8a5a10', '#e8b840', '#fff4c0'], '#ffffff'),
             'cg_aw_shine': lambda im: mono(im, ['#c89030', '#f4d070', '#fffbe8'], '#ffffff')}
SHINY_TEX = dict(SHINY_TEX, **ART_SHINY)
LOOK_SHINY_ONLY = tuple(SHINY_W) + tuple(k for k in ART_SHINY if k not in ART_LOOK_SIDE)
