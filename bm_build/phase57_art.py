"""2.37: Emma's rig - textures and item models (normal form + ethereal form).

Each part is its own item model with its joint at model (8, 8, 8), so a display entity at the joint turns the part
about it. Design units: feet at y=0, facing -z, her right is +x (a design unit is 1/16 of a block at scale 1; the rig
is drawn at RIG_SCALE)."""
import math
import random
from PIL import Image, ImageDraw

RES = 4                                   # texels per design unit: every texture is 64 x 64 (16 units)
RIG_SCALE = 0.85
PIVOT = {'body': (0, 11, 0), 'head': (0, 24, 0), 'armr': (4.6, 22.4, 0), 'arml': (-4.6, 22.4, 0),    # (2.67: shoulders out from 4.0 - the sleeves sat in her chest)
         'legr': (1.7, 11, 0), 'legl': (-1.7, 11, 0), 'wingr': (1.0, 21.5, 2.2), 'wingl': (-1.0, 21.5, 2.2)}
PIVOT['wingro'], PIVOT['winglo'] = PIVOT['wingr'], PIVOT['wingl']      # (the outer halves stand at the wing roots; a translation reaches the mid-joint)
def outfit_parts():
    """the rig parts that wear her dress (they get a model per role)"""
    return sorted(n[3:] for n, (tex, _e) in models().items() if n.startswith('em_') and any(k in OUTFITS[1] for k in tex))


HEAD_BASE = 19                                                       # (elements of her head before her ponytail and bow)
PARTS = ('body', 'head', 'armr', 'arml', 'legr', 'legl', 'wingr', 'wingl', 'wingro', 'winglo')
WING_LIFT = 30
WING_SPLIT = 11.0                                                    # design units along the leading edge where the outer half hinges


def wing_mid(sx):
    px, py, pz = PIVOT['wingr' if sx > 0 else 'wingl']
    return (px + sx * WING_SPLIT * math.cos(math.radians(WING_LIFT)), py + WING_SPLIT * math.sin(math.radians(WING_LIFT)), pz)


def hexc(h, a=255):
    h = h.lstrip('#'); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


# ---------------------------------------------------------------------------------------------------- textures
def _cloth(c, seed, var=0.035, stripes=None, edge=None, grain=None):
    rnd = random.Random(seed); base = hexc(c)[:3]
    im = Image.new('RGBA', (64, 64))
    for y in range(64):
        for x in range(64):
            k = 1 + rnd.uniform(-var, var)
            if stripes and (x % stripes[0]) in stripes[1]: k *= stripes[2]
            if grain and (y % grain[0]) == 0: k *= grain[1]
            im.putpixel((x, y), tuple(int(max(0, min(255, v * k))) for v in base) + (255,))
    return im


def _hair(seed, pal):
    rnd = random.Random(seed); P = [hexc(x) for x in pal]
    im = Image.new('RGBA', (64, 64))
    for x in range(64):
        o = 0 if rnd.random() < 0.7 else rnd.choice((-1, 1))
        for y in range(64):
            if rnd.random() < 0.06: o = 0 if o else rnd.choice((-1, 1))
            im.putpixel((x, y), P[max(0, min(len(P) - 1, 2 + o))])
    return im


HAIR = ('#6e3616', '#7a3e1a', '#86461e', '#925024', '#a05a2a')


# (2.77c) her doll eyes are detailed - so her hair and clothes are now too. Her model samples each texture from its top-left
# corner at 4 pixels a unit, so the detail is small and lives everywhere, not in one spot.
def _sh(c, k):
    return tuple(int(max(0, min(255, v * k))) for v in c[:3])


def _hair2(seed, pal, shine=(7, 11)):
    """hair in clumps: each lit in the middle, dark where it parts from the next; fine strands; an anime shine across it"""
    rnd = random.Random(seed); P = [hexc(x)[:3] for x in pal]
    im = Image.new('RGBA', (64, 64)); px = im.load()
    x = 0; clumps = []
    while x < 64:
        w = rnd.randint(4, 7); clumps.append((x, w)); x += w
    for x0, w in clumps:
        wob = rnd.uniform(0, 6.28)
        for j in range(w):
            X = x0 + j
            if X >= 64: break
            t = j / max(1, w - 1)
            base = 1.0 - 0.18 * abs(t - 0.45) * 2                 # (lit in the middle of the clump)
            strand = rnd.uniform(-0.05, 0.05)
            for y in range(64):
                if rnd.random() < 0.05: strand = rnd.uniform(-0.06, 0.06)
                k = base + strand
                if j == 0: k *= 0.72                              # (the parting between clumps)
                s0, s1 = shine; sy = s0 + 1.4 * math.sin(wob + X / 3)
                if sy <= y <= sy + (s1 - s0) and 0 < j < w - 1: k *= 1.22    # (the shine)
                if y < 2: k *= 0.9                                # (darker at the roots)
                px[X, y] = _sh(P[2], k) + (255,)
    for _ in range(10):                                          # (a few stray light strands)
        X = rnd.randint(0, 63); y0 = rnd.randint(0, 50)
        for y in range(y0, min(64, y0 + rnd.randint(6, 14))): px[X, y] = _sh(P[4], 1.02) + (255,)
    return im


def _fabric(c, seed, folds=2, weave=True, top=1.06):
    """cloth with some life: a fine weave, soft folds (a dark crease with a lit edge beside it), light from above"""
    rnd = random.Random(seed); base = hexc(c)[:3]
    im = Image.new('RGBA', (64, 64)); px = im.load()
    for y in range(64):
        for x in range(64):
            k = (1 + rnd.uniform(-0.02, 0.02)) * (top - (top - 0.94) * min(1.0, y / 36))
            if weave: k *= 1.025 if (x + y) % 2 else 0.975
            px[x, y] = _sh(base, k) + (255,)
    for _ in range(folds):
        x0 = rnd.randint(5, 58); w = rnd.uniform(0, 6.28)
        for y in range(64):
            xx = int(round(x0 + 1.5 * math.sin(y / 10 + w)))
            for dx, k in ((-1, 0.9), (0, 0.82), (1, 0.9), (2, 1.1)):
                X = (xx + dx) % 64; px[X, y] = _sh(px[X, y], k) + (255,)
    return im


def _knit(c, seed):
    """a knit: rows of little V stitches, lit on one arm"""
    base = hexc(c)[:3]; rnd = random.Random(seed)
    im = Image.new('RGBA', (64, 64)); px = im.load()
    for y in range(64):
        for x in range(64):
            j, i = x % 4, y % 3
            k = 1.0 + rnd.uniform(-0.02, 0.02)
            if i == 2: k *= 0.84                                  # (the gap between rows)
            elif j in (0, 3): k *= 0.92
            elif (j == 1) == (i == 0): k *= 1.12                  # (the lit arm of the V)
            px[x, y] = _sh(base, k) + (255,)
    return im


def _pleats(c, seed, w=6):
    """knife pleats: each panel lit at its edge and shaded into a sharp fold; the top of each tier catches the light; a pale
    trim near the hem (the flared panels are the only ones tall enough to show it)"""
    base = hexc(c)[:3]; rnd = random.Random(seed)
    im = Image.new('RGBA', (64, 64)); px = im.load()
    shade = [1.16, 1.07, 1.0, 0.94, 0.84, 0.66]
    for y in range(64):
        for x in range(64):
            k = shade[x % w] * (1 + rnd.uniform(-0.02, 0.02))
            if y == 0: k *= 1.14
            elif y == 1: k *= 1.05
            px[x, y] = _sh(base, k) + (255,)
            if y == 12:                                          # (the trim: a pale band, still pleated)
                px[x, y] = tuple(int(v * 0.4 + 235 * 0.6 * shade[x % w]) for v in base) + (255,)
            elif y == 13: px[x, y] = _sh(base, k * 0.86) + (255,)
    return im


def _ribbed(c, seed):
    """ribbed knit (socks, collar): fine vertical ribs, a band at the top"""
    base = hexc(c)[:3]; rnd = random.Random(seed)
    im = Image.new('RGBA', (64, 64)); px = im.load()
    for y in range(64):
        for x in range(64):
            k = (1.0 if x % 2 else 0.9) * (1 + rnd.uniform(-0.015, 0.015))
            if y < 3: k = (0.96 if y == 2 else 1.02)
            px[x, y] = _sh(base, k) + (255,)
    return im


def _gloss(c, seed, sole=None):
    """polished leather: a bright gleam near the top, darker toward the sole"""
    base = hexc(c)[:3]; rnd = random.Random(seed)
    im = Image.new('RGBA', (64, 64)); px = im.load()
    for y in range(64):
        for x in range(64):
            k = (1.12 if y == 0 else 1.0 - 0.03 * min(y, 6)) * (1 + rnd.uniform(-0.02, 0.02))
            if 1 <= y <= 2 and 3 <= x % 16 <= 9: k *= 1.35        # (the gleam)
            if sole and y >= 5: k = 1.0
            px[x, y] = (_sh(base, k) if not (sole and y >= 5) else _sh(hexc(sole), 1 + rnd.uniform(-0.03, 0.03))) + (255,)
    return im


def _face(eye_dark, eye_mid, eye_light, eye_glow, pupil):
    """36 x 32 on a 64 x 64 sheet: big anime eyes, soft brows, a small smile, blush and freckles, bangs on top."""
    im = Image.new('RGBA', (64, 64), hexc('#f7d7bf')); d = ImageDraw.Draw(im); P = hexc
    for y in range(9):
        for x in range(36): im.putpixel((x, y), P('#efc4a6'))
    def eye(cx, flip):
        x0, y0 = cx - 5, 13
        d.ellipse((x0, y0, x0 + 10, y0 + 13), fill=P('#ffffff'))
        d.ellipse((x0 + 1, y0 + 1, x0 + 9, y0 + 13), fill=P(eye_dark))
        d.ellipse((x0 + 1, y0 + 5, x0 + 9, y0 + 13), fill=P(eye_mid))
        d.ellipse((x0 + 2, y0 + 8, x0 + 8, y0 + 13), fill=P(eye_light))
        d.ellipse((x0 + 3, y0 + 4, x0 + 7, y0 + 10), fill=P(pupil))
        hx = x0 + 2                                            # (the shines sit the same way in both eyes: one light)
        d.ellipse((hx, y0 + 2, hx + 3, y0 + 5), fill=P('#ffffff'))
        d.point((x0 + 6, y0 + 10), fill=P('#ffffff')); d.point((x0 + 7, y0 + 10), fill=P('#ffffff'))
        d.arc((x0 - 1, y0 - 1, x0 + 11, y0 + 10), 195, 345, fill=P('#2a1610'), width=2)
        ox = x0 + 10 if not flip else x0; sx = 1 if not flip else -1
        d.line((ox, y0 + 2, ox + 2 * sx, y0), fill=P('#2a1610'), width=1); d.point((ox + sx, y0 + 4), fill=P('#2a1610'))
        if eye_glow: d.point((cx, y0 + 11), fill=P(eye_glow))
    eye(9, False); eye(27, True)
    for cx in (8, 28):
        d.ellipse((cx - 4, 26, cx + 4, 29), fill=P('#f6b4aa'))
        for fx, fy in ((-2, 27), (0, 28), (2, 27)): im.putpixel((cx + fx, fy), P('#c8705c'))
    for yy, row in enumerate(('m....m', '.mmmm.')):
        for xx, ch in enumerate(row):
            if ch == 'm': im.putpixel((15 + xx, 28 + yy), P('#8a3428'))
    rnd = random.Random(5); hb = hexc('#925024')[:3]       # (2.77c: the bangs in clumps - partings, a shine, darker tips)
    for x in range(36):
        edge = 6 + int(3 * math.sin(x / 3.2)) + (2 if x < 12 else 0) + rnd.choice((0, 0, 1))
        if 4 <= x <= 14 or 22 <= x <= 32: edge = min(edge, 8)
        j = x % 5
        for y in range(edge):
            k = (0.7 if j == 0 else 1.0 - 0.08 * abs(j - 2.5)) * (1 + rnd.uniform(-0.03, 0.03))
            if y in (2, 3) and j in (2, 3): k *= 1.28
            if y == edge - 1: k *= 0.8
            if y == 0: k *= 0.9
            im.putpixel((x, y), _sh(hb, k) + (255,))
    for cx, s in ((9, 1), (27, -1)):
        for dx, y in ((-3, 11), (-2, 10), (-1, 10), (0, 10), (1, 10), (2, 11)): im.putpixel((cx + dx * s, y), P('#6e3618'))
    return im


def _chest():
    im = _fabric('#3f8fd0', 11)
    px = im.load()
    for x in range(64):                                                # piping along the neckline
        px[x, 0] = hexc('#9ad0f8'); px[x, 1] = hexc('#5aa6e0')
    for y in range(15, 23):                                            # the lace band at the waist (the face is 24 x 22.4): a darker
        for x in range(64):                                            # band, a scalloped light edge, a row of eyelets
            c = hexc('#2c6aa8')
            if y == 15 + round(1.2 + 1.2 * math.sin(x * math.pi / 2)): c = hexc('#9ad0f8')
            elif y == 19 and x % 4 == 1: c = hexc('#78b8ec')
            elif y == 22: c = hexc('#24588e')
            px[x, y] = c
    return im                                                          # (2.79: the flower brooch is its own plate now - em2_brooch)


def _brooch():
    """2.79: her insignia, from the owner's drawing - the pink five-petal flower (16 x 16, top left of the sheet)"""
    import insignia_art as INS
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); im.paste(INS.emma_flower(16), (0, 0))
    return im


def _brooch_gem():
    """...and its gem: the emerald-cut face (8 x 10, top left), a block of its gold for the sides (columns 8-11)"""
    import insignia_art as INS
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); im.paste(INS.emma_gem(), (0, 0))
    for y in range(10):
        for x in range(8, 12): im.putpixel((x, y), hexc(INS.GEM['M'] if y < 7 else INS.GEM['D']))
    return im


def _skirt(seed):
    im = _cloth('#3d72aa', seed, stripes=(9, (0,), 0.86))
    for x in range(64):
        for y in range(64):
            if x % 9 == 4 and y % 16 > 6: im.putpixel((x, y), hexc('#2a5182'))
    return im


def _buckle():
    im = _cloth('#f2f2f6', 3)
    ImageDraw.Draw(im).ellipse((1, 1, 7, 5), outline=hexc('#b8b8c4'))
    return im


def _shoe():
    im = _cloth('#2e3c74', 4)
    for x in range(64): im.putpixel((x, 0), hexc('#3a4a88'))
    return im


def _ee_chest():
    """Ethereal breastplate front (27 x 16 texels used): steel with a light-blue teardrop and a pink star gem."""
    im = _cloth('#8a9bb4', 21, var=0.03)
    d = ImageDraw.Draw(im)
    for x in range(64): im.putpixel((x, 0), hexc('#c8d2e0'))
    d.line((2, 3, 6, 4), fill=hexc('#c8d2e0')); d.line((25, 3, 21, 4), fill=hexc('#c8d2e0'))
    d.ellipse((10, 5, 17, 14), fill=hexc('#a8dcec'), outline=hexc('#5aa8c4'))
    d.polygon([(13.5, 1), (11, 7), (16, 7)], fill=hexc('#a8dcec'))
    d.polygon([(13.5, 6), (14.6, 9), (17, 9.5), (14.6, 10.5), (13.5, 13), (12.4, 10.5), (10, 9.5), (12.4, 9)], fill=hexc('#e040b0'))
    d.point((13, 9), fill=hexc('#ff9ae0'))
    for y in range(14, 17):
        for x in range(64): im.putpixel((x, y), hexc('#6a7a94'))
    return im


def _scales():
    im = _cloth('#2a3a5e', 22)
    for y in range(64):
        for x in range(64):
            if (y % 3 == 2) or ((x + (y // 3) * 2) % 4 == 0 and y % 3 == 1): im.putpixel((x, y), hexc('#1a2440'))
    return im


def _crown():
    im = _cloth('#dfe4ec', 23)
    d = ImageDraw.Draw(im)
    d.polygon([(0, 0), (2, 3), (4, 0), (6.5, 3), (9, 0), (11, 3), (13, 0), (13, 8), (0, 8)], fill=hexc('#eef2f8'), outline=hexc('#9aa4b4'))
    d.polygon([(6.5, 3), (8, 5), (6.5, 7), (5, 5)], fill=hexc('#d02aa0'))
    d.point((2, 5), fill=hexc('#2a6ad8')); d.point((11, 5), fill=hexc('#2a6ad8'))
    return im


def _magenta():
    im = Image.new('RGBA', (64, 64))
    for y in range(64):
        for x in range(64):
            t = (y % 16) / 15
            c = tuple(int(a * (1 - t) + b * t) for a, b in zip(hexc('#e050b8')[:3], hexc('#8a1460')[:3]))
            im.putpixel((x, y), c + (255,))
    for x in range(2, 5):
        for y in range(1, 3): im.putpixel((x, y), hexc('#ff9ae4'))
    return im


def _feather(seed, tip):
    """White feathers: a grey shaft line every 8 texels along their length, greying toward the tips."""
    rnd = random.Random(seed); im = Image.new('RGBA', (64, 64))
    for y in range(64):
        for x in range(64):
            g = 248 - (int(30 * (y / 63)) if tip else 0) + rnd.randint(-4, 4)
            if x % 8 == 0: g -= 36
            elif x % 8 in (1, 7): g -= 12
            im.putpixel((x, y), (g, g, min(255, g + 4), 255))
    return im


def _blade():
    im = Image.new('RGBA', (64, 64))
    for y in range(64):
        for x in range(64):
            t = min(1, (y % 32) / 18)
            c = tuple(int(a * (1 - t) + b * t) for a, b in zip(hexc('#f4fbff')[:3], hexc('#9ad6ea')[:3]))
            im.putpixel((x, y), c + (255,))
    return im


# role: {texture: (its base colour, the role's colour)}
OUTFITS = {
    1: {'em2_blue': ('#3f8fd0', '#1fae9a'), 'em2_chest': ('#3f8fd0', '#1fae9a'), 'em2_skirt': ('#3d72aa', '#178a7a'),
        'em2_scarf': ('#80d8e4', '#b4f6de'), 'em2_scarf2': ('#6cc8d6', '#94eacc')},                  # Speed: sea-green and mint
    2: {'em2_blue': ('#3f8fd0', '#c8343c'), 'em2_chest': ('#3f8fd0', '#c8343c'), 'em2_skirt': ('#3d72aa', '#962630'),
        'em2_scarf': ('#80d8e4', '#ffc46a'), 'em2_scarf2': ('#6cc8d6', '#f0aa4a')},                  # Offense: crimson and gold
    3: {'em2_blue': ('#3f8fd0', '#e27ab6'), 'em2_chest': ('#3f8fd0', '#e27ab6'), 'em2_skirt': ('#3d72aa', '#c05c96'),
        'em2_scarf': ('#80d8e4', '#fff2f8'), 'em2_scarf2': ('#6cc8d6', '#ffd6ea')},                  # Defense: rose and white (2.62: Healing - her default - wears her own blue)
    5: {'em2_blue': ('#3f8fd0', '#c8862a'), 'em2_chest': ('#3f8fd0', '#c8862a'), 'em2_skirt': ('#3d72aa', '#9a6420'),
        'em2_scarf': ('#80d8e4', '#ffe0a0'), 'em2_scarf2': ('#6cc8d6', '#f0c070')},                  # 2.63 Mining: amber and ochre
}


def textures():
    T = {}
    T['em2_skin'] = _cloth('#f7d7bf', 12, var=0.02)
    T['em2_cheek'] = _cloth('#efc4a6', 13, var=0.02)
    T['em2_hair'] = _hair2(1, HAIR)
    T['em2_blue'] = _fabric('#3f8fd0', 14)
    T['em2_chest'] = _chest()
    T['em2_brooch'] = _brooch()
    T['em2_gem'] = _brooch_gem()
    T['em2_skirt'] = _pleats('#3d72aa', 15)
    T['em2_scarf'] = _knit('#80d8e4', 16)
    T['em2_scarf2'] = _knit('#6cc8d6', 17)
    T['em2_white'] = _ribbed('#f4f4f8', 18)
    T['em2_belt'] = _gloss('#5a3a1e', 19)
    T['em2_buckle'] = _buckle()
    T['em2_shoe'] = _gloss('#2e3c74', 4, sole='#1a2246')
    T['em2_pink'] = _fabric('#d04aa8', 20, folds=1, weave=False, top=1.12)
    T['em2_pinkdark'] = _fabric('#a83288', 24, folds=1, weave=False)
    T['em2_face'] = _face('#155d6e', '#22a2b2', '#5ad8dc', None, '#0a2630')
    T['ee_face'] = _face('#4a1a7a', '#8a3ad0', '#c48af0', '#f0d0ff', '#1a0630')
    T['ee_steel'] = _cloth('#8a9bb4', 25, var=0.03)
    T['ee_steel_lt'] = _cloth('#c4cedc', 26, var=0.025)
    T['ee_steel_dk'] = _cloth('#5c6c88', 27, var=0.03)
    T['ee_navy'] = _fabric('#24345a', 28)
    T['ee_glove'] = _cloth('#1c1c22', 29)
    T['ee_magenta'] = _magenta()
    T['ee_chest'] = _ee_chest()
    T['ee_scales'] = _scales()
    T['ee_belt'] = _cloth('#202024', 30)
    T['ee_crown'] = _crown()
    T['ee_feather'] = _feather(31, True)
    T['ee_down'] = _feather(32, False)
    T['ee_blade'] = _blade()
    T['ee_shaft'] = _cloth('#3a4a6a', 33, grain=(6, 0.8))
    # (2.54) her outfit follows her buff: the blues of her dress re-dyed for each role (Defense keeps her own sea-blue)
    import colorsys
    for m, pal in OUTFITS.items():
        for t, (src, dst) in pal.items():
            base = T[t]; out = Image.new('RGBA', base.size)
            sl = sum(hexc(src)[:3]) / 3 or 1; tc = hexc(dst)[:3]
            for y in range(base.size[1]):
                for x in range(base.size[0]):
                    p = base.getpixel((x, y)); h, _l, _s = colorsys.rgb_to_hls(*(v / 255 for v in p[:3]))
                    if 0.47 <= h <= 0.70:                                   # only the blues (the brooch and lace highlights stay)
                        k = (sum(p[:3]) / 3) / sl
                        out.putpixel((x, y), tuple(int(max(0, min(255, c * k))) for c in tc) + (p[3],))
                    else:
                        out.putpixel((x, y), p)
            T[f'{t}_m{m}'] = out
    return T


# ---------------------------------------------------------------------------------------------------- models
def _el(fr, to, tex, piv, rot=None, uv=None, faces=None):
    """An element in design units -> model units (joint at 8,8,8). uv: {face: [u1,v1,u2,v2]} overrides."""
    off = [8 - piv[i] for i in range(3)]
    f = [round(fr[i] + off[i], 4) for i in range(3)]; t = [round(to[i] + off[i], 4) for i in range(3)]
    w, h, d = to[0] - fr[0], to[1] - fr[1], to[2] - fr[2]
    sz = {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}
    out = {}
    for fc in (faces or ('north', 'south', 'east', 'west', 'up', 'down')):
        a, b = sz[fc]
        u = (uv or {}).get(fc) or [0, 0, round(min(16, max(a, 0.25)), 4), round(min(16, max(b, 0.25)), 4)]
        out[fc] = {'uv': u, 'texture': '#' + tex}
    e = {'from': f, 'to': t, 'faces': out}
    if rot:
        ax, ang, org = rot
        e['rotation'] = {'origin': [round(org[i] + off[i], 4) for i in range(3)], 'axis': ax, 'angle': ang}
    return e


def models():
    """{name: (textures, elements)} for every rig part."""
    M = {}
    TX = {k: f'bm:block/{k}' for k in textures()}
    def part(name, pv, els):
        used = sorted({e['faces'][f]['texture'][1:] for e in els for f in e['faces']})
        M[name] = ({k: TX[k] for k in used}, els)

    # ---- legs (normal): socks, lace, knees, Mary Janes
    def leg(sx):
        pv = PIVOT['legr' if sx > 0 else 'legl']
        x0, x1 = (0.7, 2.7) if sx > 0 else (-2.7, -0.7)
        return [_el((x0, 1.6, -1.0), (x1, 7.4, 1.0), 'em2_white', pv), _el((x0 - 0.1, 7.0, -1.1), (x1 + 0.1, 7.6, 1.1), 'em2_white', pv),
                _el((x0, 7.6, -1.0), (x1, 12.0, 1.0), 'em2_skin', pv),
                _el((x0 - 0.3, 0, -2.6), (x1 + 0.3, 1.6, 1.2), 'em2_shoe', pv),
                _el((x0 - 0.32, 0.9, -1.4), (x1 + 0.32, 1.2, -0.9), 'em2_belt', pv)]
    part('em_legr', PIVOT['legr'], leg(1)); part('em_legl', PIVOT['legl'], leg(-1))

    # ---- body (normal): skirt, belt, torso with the brooch, scarf, collar, neck
    pv = PIVOT['body']
    sk = lambda fr, to, rot=None: _el(fr, to, 'em2_skirt', pv, rot)
    body = [sk((-3.6, 14.6, -2.6), (3.6, 16.2, 2.6)), sk((-4.4, 13.0, -3.2), (4.4, 14.8, 3.2)), sk((-5.2, 11.6, -3.9), (5.2, 13.2, 3.9)),
            sk((-5.6, 9.2, -4.8), (5.6, 13.0, -3.8), ('x', 22.5, (0, 13.0, -4.3))), sk((-5.6, 9.2, 3.8), (5.6, 13.0, 4.8), ('x', -22.5, (0, 13.0, 4.3))),
            sk((4.8, 9.2, -4.6), (5.8, 13.0, 4.6), ('z', 22.5, (5.3, 13.0, 0))), sk((-5.8, 9.2, -4.6), (-4.8, 13.0, 4.6), ('z', -22.5, (-5.3, 13.0, 0))),
            _el((-3.3, 15.8, -2.3), (3.3, 17.0, 2.3), 'em2_belt', pv),
            _el((-1.1, 15.6, -2.72), (1.1, 17.2, -2.25), 'em2_buckle', pv, uv={'north': [0, 0, 2.2, 1.6]}),   # (2.94: in front of the skirt's top tier, not level with it - they flickered)
            _el((-3.0, 17.0, -2.0), (3.0, 22.6, 2.0), 'em2_chest', pv, uv={'north': [0, 0, 6, 5.6], 'south': [6, 2, 12, 7.6], 'east': [6, 2, 10, 7.6], 'west': [6, 2, 10, 7.6]}),
            _el((-3.3, 22.2, -2.3), (3.3, 23.5, 2.3), 'em2_scarf', pv),
            _el((1.8, 20.6, -2.6), (3.0, 22.4, -2.25), 'em2_scarf2', pv, ('z', -12, (2.4, 22.4, -2.4))),      # (2.79: further out - the brooch shows)
            # 2.79: her insignia - the pink flower, a plate on her chest, and its yellow gem raised off it
            _el((-1.45, 19.05, -2.08), (1.45, 21.95, -2.02), 'em2_brooch', pv, uv={'north': [0, 0, 4, 4]}, faces=('north',)),
            _el((-0.5, 19.88, -2.42), (0.5, 21.12, -2.04), 'em2_gem', pv,
                uv={'north': [0, 0, 2, 2.5], 'east': [2, 0, 2.4, 2.5], 'west': [2, 0, 2.4, 2.5], 'up': [2, 0, 3, 0.4], 'down': [2, 2, 3, 2.4]},
                faces=('north', 'east', 'west', 'up', 'down')),
            _el((-1.0, 22.6, -2.45), (1.0, 23.6, -2.3), 'em2_white', pv),
            _el((-1.0, 23.4, -1.0), (1.0, 24.4, 1.0), 'em2_skin', pv)]
    part('em_body', pv, body)

    # ---- head (normal + ethereal share the shape; hair differs)
    def head(face, ethereal):
        pv = PIVOT['head']; hr = lambda fr, to, rot=None: _el(fr, to, 'em2_hair', pv, rot)
        els = [_el((-4.5, 24.0, -4.0), (4.5, 32.0, 4.0), 'em2_skin', pv, uv={'north': [0, 0, 9, 8]}),
               _el((4.5, 26.2, -0.6), (5.0, 28.0, 0.6), 'em2_cheek', pv), _el((-5.0, 26.2, -0.6), (-4.5, 28.0, 0.6), 'em2_cheek', pv)]
        els[0]['faces']['north']['texture'] = '#' + face
        if ethereal:
            els += [hr((-4.9, 30.6, -4.4), (4.9, 32.9, 4.4)), hr((-4.9, 24.1, 3.4), (4.9, 30.8, 4.6)),
                    hr((4.5, 24.1, -4.0), (5.2, 30.8, 4.4)), hr((-5.2, 24.1, -4.0), (-4.5, 30.8, 4.4)),
                    hr((-4.9, 30.0, -4.6), (4.9, 30.8, -4.0)), hr((-4.9, 29.7, -4.6), (-1.2, 30.2, -4.0)), hr((1.8, 29.7, -4.6), (4.9, 30.2, -4.0)),
                    hr((4.2, 24.4, -3.4), (5.4, 28.6, -2.0)), hr((3.6, 23.6, -3.4), (5.4, 24.6, -2.0)), hr((-5.4, 25.4, -3.4), (-4.2, 28.6, -2.0))]
            # long hair down her back, a lock over her left shoulder, a high ponytail flicking out to her left with a flower tie
            els += [hr((-4.7, 18.5, 3.2), (4.7, 25.2, 4.8)), hr((-5.6, 17.0, -1.6), (-4.4, 25.8, 0.6), ('z', -8, (-5.0, 25.8, -0.5))),
                    hr((-2.4, 32.4, 0.4), (1.2, 35.4, 3.6)),
                    hr((-6.6, 33.0, 0.8), (-1.6, 35.8, 3.2), ('z', 30, (-1.6, 34.4, 2.0))),
                    hr((-10.4, 33.6, 1.0), (-6.0, 35.8, 3.0), ('z', 50, (-6.0, 34.6, 2.0))),
                    _el((-1.8, 34.6, 0.2), (0.6, 36.4, 3.8), 'em2_pink', pv), _el((-1.0, 35.2, -0.1), (-0.2, 36.0, 0.3), 'ee_magenta', pv)]
            return els
        # (3.2m, the owner: "slight bald spots are visible on the sides of emma's head model due to hair shortage" - the back and
        #  side plates now reach the bottom of her head (y 24) and the sides forward to her temples, under the side locks)
        # (2.90c) her hair from the owner's front view of her: a fuller crown; a big swept bang from the part on her left,
        # stepping down across her brow to her right (no spikes - they don't read in blocks); side locks to her jaw curling
        # out; the ponytail high on her left, hanging beside her head to her shoulder; her old bow at its root
        els += [hr((-4.9, 30.6, -4.4), (4.9, 33.4, 4.4)), hr((-4.9, 24.1, 3.4), (4.9, 30.8, 4.6)),
                hr((4.5, 24.1, -4.0), (5.2, 30.8, 4.4)), hr((-5.2, 24.1, -4.0), (-4.5, 30.8, 4.4)),
                hr((-4.9, 30.6, -4.7), (4.9, 31.6, -4.0)),
                hr((-4.9, 30.2, -4.75), (-2.8, 30.7, -4.0)),
                hr((-2.9, 29.9, -4.85), (0.6, 30.7, -4.0)),
                hr((0.4, 29.5, -5.0), (3.2, 30.7, -4.0)),
                hr((3.0, 29.0, -5.1), (5.0, 30.7, -4.0)),
                hr((-1.5, 29.2, -4.75), (-0.5, 30.0, -4.05))]
        for sx in (1, -1):
            x = lambda a, b: tuple(sorted((sx * a, sx * b)))
            (a0, a1), (b0, b1), (c0, c1) = x(4.0, 5.6), x(5.0, 6.6), x(5.9, 6.8)
            els += [hr((a0, 24.4, -4.3), (a1, 30.2, -1.4)), hr((b0, 23.6, -4.1), (b1, 24.7, -1.8)), hr((c0, 24.4, -4.0), (c1, 25.8, -1.9))]
        assert len(els) == HEAD_BASE                                  # (her base hair: the outfits keep it and add their own tie)
        els += [hr((-4.4, 31.2, -0.8), (-2.2, 33.6, 2.0)),
                hr((-9.6, 30.2, -0.4), (-4.0, 32.6, 2.4), ('z', 12, (-4.0, 31.4, 1.0))),
                hr((-10.8, 28.6, 0.0), (-9.0, 29.8, 2.0), ('z', -30, (-9.4, 29.2, 1.0))),
                hr((-9.8, 23.4, -0.2), (-6.6, 30.4, 2.2)),
                hr((-9.4, 21.2, 0.0), (-7.0, 23.6, 2.0)),
                hr((-9.2, 20.2, 0.2), (-8.2, 21.4, 1.8)), hr((-7.8, 20.6, 0.2), (-7.1, 21.4, 1.8)),
                # her old bow (its knot and two loops), at the ponytail's root
                _el((-4.1, 33.6, -0.2), (-2.5, 35.0, 0.7), 'em2_pinkdark', pv),
                _el((-6.3, 33.2, -0.1), (-4.1, 35.6, 0.5), 'em2_pink', pv), _el((-2.5, 33.2, -0.1), (-0.3, 35.6, 0.5), 'em2_pink', pv)]
        return els
    part('em_head', PIVOT['head'], head('em2_face', False))
    part('ee_head', PIVOT['head'], head('ee_face', True))

    # ---- arms (normal): sleeve, white cuff, hand
    def arm(sx, ethereal):
        nm = 'armr' if sx > 0 else 'arml'; pv = PIVOT[nm]; cx = pv[0]
        if not ethereal:
            return [_el((cx - 1, 15.8, -1), (cx + 1, 22.8, 1), 'em2_blue', pv), _el((cx - 1.1, 14.6, -1.1), (cx + 1.1, 15.8, 1.1), 'em2_white', pv),
                    _el((cx - 0.9, 13.0, -0.9), (cx + 0.9, 14.6, 0.9), 'em2_skin', pv)]
        els = [_el((cx - 0.95, 14.8, -0.95), (cx + 0.95, 22.4, 0.95), 'ee_navy', pv), _el((cx - 1.05, 12.6, -1.05), (cx + 1.05, 14.9, 1.05), 'ee_glove', pv),
               _el((cx - 1.5, 20.6, -1.5), (cx + 1.5, 23.0, 1.5), 'ee_steel', pv), _el((cx - 1.2, 22.6, -1.2), (cx + 1.2, 23.6, 1.2), 'ee_magenta', pv),
               _el((cx - 1.6, 20.2, -1.6), (cx + 1.6, 20.7, 1.6), 'ee_steel_lt', pv)]
        if sx > 0:      # (2.49) her right fist grips the crescent axe: the shaft runs through the fist and forward, the crescent hangs
            g = 13.7     # beneath its head (so it leads a downward chop); nothing passes through her arm
            sh = lambda y0, y1, z0, z1, t, w=0.4: _el((cx - w, y0, z0), (cx + w, y1, z1), t, pv)   # (design -z is her front: it points forward in game)
            els += [sh(g - 0.4, g + 0.4, -20.0, 4.0, 'ee_shaft'),
                    sh(g - 0.6, g + 0.6, 4.0, 5.2, 'ee_steel', 0.6), sh(g - 0.25, g + 0.25, 5.2, 7.0, 'ee_steel_lt', 0.25),        # butt cap + spike
                    sh(g - 0.55, g + 0.55, -12.6, -11.4, 'ee_steel_dk', 0.55),                                                  # collar
                    sh(g - 0.8, g + 0.8, -9.2, -7.9, 'em2_pink', 0.7), sh(g - 0.9, g + 0.9, -8.9, -8.2, 'ee_magenta', 0.9),     # ribbon wrap
                    sh(g - 0.3, g + 0.3, -23.2, -20.0, 'ee_steel_lt', 0.3),                                                    # spear tip
                    # the crescent: widening downward from the shaft, a bright edge, horns curling at each end
                    sh(g - 2.4, g - 0.4, -19.6, -14.8, 'ee_blade', 0.3), sh(g - 4.4, g - 2.4, -20.6, -13.8, 'ee_blade', 0.3),
                    sh(g - 6.4, g - 4.4, -21.4, -13.0, 'ee_blade', 0.3), sh(g - 7.5, g - 6.4, -21.8, -12.6, 'ee_steel_lt', 0.22),
                    sh(g - 7.5, g - 5.0, -22.8, -21.6, 'ee_steel_lt', 0.2), sh(g - 7.5, g - 5.0, -12.8, -11.6, 'ee_steel_lt', 0.2)]
        else:           # her open left hand: a thumb out
            els += [_el((cx + 0.6, 13.4, -0.6), (cx + 1.5, 14.6, 0.2), 'ee_glove', pv)]
        return els
    part('em_armr', PIVOT['armr'], arm(1, False)); part('em_arml', PIVOT['arml'], arm(-1, False))
    part('ee_armr', PIVOT['armr'], arm(1, True)); part('ee_arml', PIVOT['arml'], arm(-1, True))

    # ---- ethereal body: undersuit, breastplate with the teardrop emblem, scale mail, belt with the crown buckle
    pv = PIVOT['body']
    M_body = [_el((-3.0, 15.4, -2.0), (3.0, 22.6, 2.0), 'ee_navy', pv),
              _el((-3.4, 18.4, -2.5), (3.4, 22.4, 2.4), 'ee_steel', pv, uv={'north': [0, 0, 6.8, 4.0]}),
              _el((-3.6, 22.0, -2.6), (3.6, 22.6, 2.5), 'ee_steel_lt', pv),
              _el((-2.4, 17.7, -2.45), (2.4, 18.5, -2.15), 'ee_steel', pv),
              _el((-3.15, 15.6, -2.2), (3.15, 17.8, 2.2), 'ee_scales', pv),
              _el((-3.4, 14.4, -2.4), (3.4, 15.8, 2.4), 'ee_belt', pv),
              _el((-1.7, 14.2, -2.7), (1.7, 16.4, -2.35), 'ee_crown', pv, uv={'north': [0, 0, 3.4, 2.2]}),
              _el((-1.4, 22.4, -2.2), (1.4, 23.6, 1.6), 'ee_navy', pv),
              _el((-1.0, 23.4, -1.0), (1.0, 24.4, 1.0), 'em2_skin', pv)]
    M_body[1]['faces']['north']['texture'] = '#ee_chest'
    part('ee_body', pv, M_body)

    # ---- ethereal legs: steel greaves, magenta shin plates, armoured boots
    def eleg(sx):
        pv = PIVOT['legr' if sx > 0 else 'legl']
        x0, x1 = (0.5, 2.9) if sx > 0 else (-2.9, -0.5)
        return [_el((x0, 7.4, -1.2), (x1, 14.6, 1.2), 'ee_steel', pv), _el((x0 - 0.15, 6.4, -1.45), (x1 + 0.15, 8.0, 1.3), 'ee_steel_lt', pv),
                _el((x0, 1.2, -1.2), (x1, 6.6, 1.2), 'ee_steel', pv),
                _el((x0 + 0.2, 2.4, -1.55), (x1 - 0.2, 6.8, -1.15), 'ee_magenta', pv),
                _el((x0 - 0.15, 0, -2.8), (x1 + 0.15, 1.5, 1.4), 'ee_steel_dk', pv)]
    part('ee_legr', PIVOT['legr'], eleg(1)); part('ee_legl', PIVOT['legl'], eleg(-1))

    # ---- wings: a covert bar and fanned primaries, built for her left; the right is the mirror
    def wing(sx, half):
        """A leading edge sweeping up and out, coverts under it, primaries hanging from it - longer and splayed toward the tip.
        Split at WING_SPLIT: the inner half turns at the root, the outer half at the mid-joint (so the wing can ripple)."""
        nm = 'wingr' if sx > 0 else 'wingl'; px, py, pz = PIVOT[nm]
        pv = PIVOT[nm] if half == 'in' else wing_mid(sx)
        lift = WING_LIFT; ca, sa = math.cos(math.radians(lift)), math.sin(math.radians(lift))
        lo, hi = (0, WING_SPLIT) if half == 'in' else (WING_SPLIT, 22)
        def bar(u0, u1, y0, y1, z0, z1, tex):
            u0, u1 = max(u0, lo), min(u1, hi)
            a, b = px + sx * u0, px + sx * u1
            return _el((min(a, b), py + y0, pz + z0), (max(a, b), py + y1, pz + z1), tex, pv, ('z', sx * lift, (px, py, pz)))
        els = [bar(0, 22, -0.6, 1.8, 0.0, 1.6, 'ee_down'), bar(1.5, 19, -4.2, -0.4, 0.3, 1.3, 'ee_down')]
        for i, u in enumerate(range(3, 23, 2)):
            if not lo <= u < hi: continue
            tx, ty = px + sx * u * ca, py + u * sa - 0.8
            L = 6.5 + i * 1.15; ang = 4 + i * 3.6
            els.append(_el((tx - 1.0, ty - L, pz + 0.45 + 0.04 * i), (tx + 1.0, ty, pz + 1.0 + 0.04 * i), 'ee_feather', pv, ('z', sx * ang, (tx, ty, pz))))
        return els
    part('ee_wingr', PIVOT['wingr'], wing(1, 'in')); part('ee_wingl', PIVOT['wingl'], wing(-1, 'in'))
    part('ee_wingro', wing_mid(1), wing(1, 'out')); part('ee_winglo', wing_mid(-1), wing(-1, 'out'))
    return M


def ribbon_icon(R):
    return R.grid(['................', '................', '...PP......PP...', '..PLLP....PLLP..', '..PLLLP..PLLLP..', '..PLLLPPPPLLLP..',
                   '..PPLLPDDPLLPP..', '...PPPPDDPPPP...', '......PDDP......', '.....PP..PP.....', '....PP....PP....', '...PP......PP...',
                   '...P........P...', '................', '................', '................'],
                  dict(P='#c8389a', L='#ff8ad0', D='#8a1a66'))


def rp(R):
    import sys
    R.TEXTURE_MODS.append(sys.modules[__name__])
    for name, (tex, els) in models().items():
        R.HATS[name] = (tex, els)
        if name.startswith('em_'):
            for m, pal in OUTFITS.items():
                if any(k in pal for k in tex):
                    R.HATS[f'{name}_m{m}'] = ({k: (f'{v}_m{m}' if k in pal else v) for k, v in tex.items()}, els)
    R.DISPLAY_3D_EXTRA = getattr(R, 'DISPLAY_3D_EXTRA', ()) + ('em_', 'ee_')
    R.ICONS['emma_ribbon'] = ribbon_icon(R)


# ---------------------------------------------------------------------------------------------------- poses
# In the display transform's frame the model is turned 180 degrees: her front is +z and her right is -x. A hanging limb
# swings forward with a negative x rotation; her right limb swings out with a negative z rotation, her left with a positive.
def qa(axis, deg):
    s, c = math.sin(math.radians(deg) / 2), math.cos(math.radians(deg) / 2)
    return (s if axis == 'x' else 0.0, s if axis == 'y' else 0.0, s if axis == 'z' else 0.0, c)


def qmul(a, b):
    ax, ay, az, aw = a; bx, by, bz, bw = b
    return (aw * bx + ax * bw + ay * bz - az * by, aw * by - ax * bz + ay * bw + az * bx,
            aw * bz + ax * by - ay * bx + az * bw, aw * bw - ax * bx - ay * by - az * bz)


def limb(side, fwd=0.0, out=0.0):
    """side +1 = her right, -1 = her left."""
    return qmul(qa('x', -fwd), qa('z', -out * side))


def torso(lean=0.0, tilt=0.0, turn=0.0):
    return qmul(qa('y', turn), qmul(qa('x', lean), qa('z', tilt)))


I = (0.0, 0.0, 0.0, 1.0)
FOLD = dict(armr=limb(1, 24, -26), arml=limb(-1, 24, -26))       # (hands together in front, from the wider shoulders)
# (3.4i, the owner: "Emma's model/pose needs to be adjusted when in her purple hoodie or flower top so that there isn't clipping") -
#  her dress's puffed bodice hid her folded arms' upper ends; the Flower Top and the Cozy Sweater are slim, and the arms showed
#  sunk in her chest. In those two (her arm parts tagged bm.epslim, phase89) the shoulders sit SLIM_DX design pixels further
#  out in every pose, and the folded hands open a little (FOLD -> FOLD_SLIM): 2 px deep -> about 0.4 (tools/clipaudit's boxes).
FOLD_SLIM = dict(armr=limb(1, 28, -14), arml=limb(-1, 28, -14))
SLIM_DX = 1.0


def slim_xf(pose, p):
    """part_xf for her arms in a slim outfit (anything else: as ever)"""
    if p not in ('armr', 'arml'):
        return part_xf(pose, p)
    if pose.get(p) == FOLD[p]:
        pose = dict(pose); pose[p] = FOLD_SLIM[p]
    rot, tr = part_xf(pose, p)
    sx = 1 if p == 'armr' else -1
    return rot, (tr[0] - sx * SLIM_DX * RIG_SCALE / 16, tr[1], tr[2])
def wings(inner, outer, lift=0.0):
    """Wing beat: the inner halves sweep (about y) and lift (about z); the outer halves follow at their own angle."""
    return dict(wingr=qmul(qa('y', -inner), qa('z', -lift)), wingl=qmul(qa('y', inner), qa('z', lift)),
                wingro=qmul(qa('y', -outer), qa('z', -lift * 0.6)), winglo=qmul(qa('y', outer), qa('z', lift * 0.6)))


WINGS_UP = wings(28, 20, 0)
WINGS_DN = wings(-14, -24, -10)


def P(dy=0.0, **parts):
    d = {k: I for k in PARTS}; d.update(parts); d['_dy'] = dy
    return d


POSES = {
    # idle: arms politely folded in front, a little side-to-side sway with the head tilting the other way
    'idle_a': P(body=torso(tilt=3), head=torso(lean=5, tilt=-7), **FOLD),
    'idle_b': P(body=torso(tilt=-3), head=torso(lean=5, tilt=7), **FOLD),
    'idle_hop': P(0.07, body=torso(), head=torso(lean=-4), legr=limb(1, -12), legl=limb(-1, -12), **FOLD),
    # walk (2.67): playful - her arms arch out wide from her sides, hands flaring, and each foot steps in front of the other
    # (the legs swing in toward the middle line), hips swaying, a little bounce between steps
    'walk_a': P(body=torso(tilt=5, turn=6), head=torso(tilt=-6, turn=-4), legr=limb(1, 24, -8), legl=limb(-1, -20, -7), armr=limb(1, -20, 34), arml=limb(-1, 18, 30)),
    'walk_up': P(0.06, body=torso(), head=torso(lean=-3), legr=limb(1, 2, -5), legl=limb(-1, -2, -5), armr=limb(1, 0, 40), arml=limb(-1, 0, 40)),
    'walk_b': P(body=torso(tilt=-5, turn=-6), head=torso(tilt=6, turn=4), legr=limb(1, -20, -7), legl=limb(-1, 24, -8), armr=limb(1, 18, 30), arml=limb(-1, -20, 34)),
    # run: a skipping run, leaning in, arms flung out in an arc, feet still crossing in front
    'run_a': P(0.02, body=torso(lean=10, tilt=5, turn=6), head=torso(lean=-8, tilt=-4), legr=limb(1, 44, -9), legl=limb(-1, -40, -8), armr=limb(1, -40, 46), arml=limb(-1, 34, 42)),
    'run_up': P(0.12, body=torso(lean=10), head=torso(lean=-10), legr=limb(1, 10, -6), legl=limb(-1, -30, -6), armr=limb(1, -8, 56), arml=limb(-1, -8, 56)),
    'run_b': P(0.02, body=torso(lean=10, tilt=-5, turn=-6), head=torso(lean=-8, tilt=4), legr=limb(1, -40, -8), legl=limb(-1, 44, -9), armr=limb(1, 34, 42), arml=limb(-1, -40, 46)),
    # jump: arms up in a cheer, one heel kicked up behind
    'jump': P(body=torso(), head=torso(lean=-10), legr=limb(1, 18), legl=limb(-1, -60), armr=limb(1, 10, 145), arml=limb(-1, 10, 145)),
    # sit: legs out in front, hands in her lap, swinging her feet, head tilting
    'sit_a': P(-0.26, body=torso(lean=-4), head=torso(lean=4, tilt=9), legr=limb(1, 84), legl=limb(-1, 74), armr=limb(1, -15, -14), arml=limb(-1, 42, -14)),
    'sit_b': P(-0.26, body=torso(lean=-4), head=torso(lean=4, tilt=-9), legr=limb(1, 72), legl=limb(-1, 86), armr=limb(1, -15, -14), arml=limb(-1, 42, -14)),
    # cast (a buff): a little cheer
    'cast': P(0.03, body=torso(), head=torso(lean=-8), armr=limb(1, 20, 150), arml=limb(-1, 20, 150)),
    # wave at Cecil
    'wave_a': P(body=torso(tilt=-3), head=torso(tilt=8), armr=limb(1, 24, -26), arml=limb(-1, 10, 150)),
    'wave_b': P(body=torso(tilt=-3), head=torso(tilt=8), armr=limb(1, 24, -26), arml=limb(-1, 10, 118)),
    # (2.94m) the rare hug for Cecil - a side hug, as in the art: she stands at his left, turned in to him (phase217 places her),
    # her near arm round to his back, the other across his chest, her head tipped onto his hood; rocking a little. (Placement and
    # angles were searched against both models for no overlap at all - her own dress and her KillerWatt look alike.)
    'hug_a': P(body=torso(lean=-3.95, tilt=-4.26), head=torso(lean=3.21, tilt=-25.2, turn=-16.73), armr=limb(1, 13.05, 65.29), arml=limb(-1, 90.33, -38.49)),
    'hug_b': P(body=torso(lean=-3.95, tilt=-1.76), head=torso(lean=3.21, tilt=-21.2, turn=-16.73), armr=limb(1, 13.05, 65.29), arml=limb(-1, 90.33, -38.49)),
    # ethereal: hovering, legs trailing, axe at the ready, wings beating
    'strike_up': P(0.12, body=torso(lean=-6, turn=-15), head=torso(lean=-6), legr=limb(1, -10), legl=limb(-1, -30), armr=limb(1, 165, 15), arml=limb(-1, 20, 60), **WINGS_UP),
    'strike_dn': P(0.0, body=torso(lean=16, turn=15), head=torso(lean=6), legr=limb(1, -30), legl=limb(-1, -10), armr=limb(1, -18, -8), arml=limb(-1, -10, 50), **WINGS_DN),
    # (2.95e) her Piercing Blow, AXE ROLL: up into the air, a tucked somersault with the axe held over her head in both hands
    # (eight frames, the whole of her turning about her middle - _roll), then high over it, and down on it with everything
    'slam_up': P(0.1, body=torso(lean=-10), head=torso(lean=-10), legr=limb(1, 30), legl=limb(-1, -10), armr=limb(1, 175, 8), arml=limb(-1, 175, -8)),
    'slam': P(-0.18, body=torso(lean=34), head=torso(lean=10), legr=limb(1, 60), legl=limb(-1, -24), armr=limb(1, 30, 6), arml=limb(-1, 30, -6)),
}
TUCK = dict(body=torso(lean=20), head=torso(lean=16), legr=limb(1, 95), legl=limb(-1, 85), armr=limb(1, 150, 8), arml=limb(-1, 150, -8))
ROLL_C = (0, 13, 0)                                                   # (design units: her middle, where a somersault turns)
for _i in range(8):
    POSES[f'roll_{_i}'] = dict(P(0.0, **TUCK), _roll=qa('x', 45 * (_i + 1)))


# ---- ethereal flight: 8 frames a beat, the outer halves a beat behind the inner (a ripple root to tip)
FLY_FRAMES = 8
for _i in range(FLY_FRAMES):
    _p = 2 * math.pi * _i / FLY_FRAMES
    _inner = 7 + 21 * math.sin(_p); _outer = 4 + 30 * math.sin(_p - 1.1); _lift = -6 * math.cos(_p)
    POSES[f'fly_{_i}'] = P(0.02 + 0.08 * math.sin(_p + 0.6), body=torso(lean=6, tilt=1.5 * math.sin(_p)), head=torso(lean=-4),
                          legr=limb(1, -14 - 5 * math.sin(_p + 1)), legl=limb(-1, -24 + 5 * math.sin(_p + 1)),
                          armr=limb(1, 30, 12), arml=limb(-1, 24, 48 + 4 * math.sin(_p)), **wings(_inner, _outer, _lift))


# ---- (2.49) ethereal HOVER - when she isn't travelling: a slow breath of a loop (16 frames, 2.4 s). She bobs and sways,
# looks about, the axe hand drifts, her legs dangle with soft alternating kicks, and the wings beat twice per loop.
HOVER_FRAMES = 16
for _i in range(HOVER_FRAMES):
    _p = 2 * math.pi * _i / HOVER_FRAMES; _q = 2 * _p
    POSES[f'hover_{_i}'] = P(0.07 * math.sin(_p),
                             body=torso(lean=3 + 2.5 * math.sin(_p + 1.0), tilt=3 * math.sin(_p), turn=4 * math.sin(_p + 0.4)),
                             head=torso(lean=-4 + 4 * math.sin(_p + 2.0), tilt=-4 * math.sin(_p + 0.6), turn=14 * math.sin(_p + 0.9)),
                             armr=limb(1, 22 + 7 * math.sin(_p + 0.5), 10 + 4 * math.sin(_p)),
                             arml=limb(-1, 12 + 10 * math.sin(_p + 2.2), 24 + 8 * math.sin(_p + 1.0)),
                             legr=limb(1, -6 + 10 * math.sin(_p + 1.2)), legl=limb(-1, -12 + 10 * math.sin(_p + 1.2 + math.pi)),
                             **wings(6 + 18 * math.sin(_q), 3 + 26 * math.sin(_q - 1.1), -5 * math.cos(_q)))


# ---- (2.67) swimming: a happy dog-paddle - chin up, the hands paddling in turn before her, the feet kicking twice a stroke
SWIM_FRAMES = 8
SWIM_DY = -0.62           # (her host floats with its feet ~0.4 under the surface: she sinks to the chest)
for _i in range(SWIM_FRAMES):
    _p = 2 * math.pi * _i / SWIM_FRAMES
    POSES[f'swim_{_i}'] = P(SWIM_DY + 0.03 * math.sin(2 * _p), body=torso(lean=5, tilt=3 * math.sin(_p)), head=torso(lean=3, tilt=-5 * math.sin(_p)),
                            armr=limb(1, 80 + 28 * math.sin(_p), 14 + 6 * math.cos(_p)), arml=limb(-1, 80 - 28 * math.sin(_p), 14 - 6 * math.cos(_p)),
                            legr=limb(1, -18 + 18 * math.sin(2 * _p)), legl=limb(-1, -18 - 18 * math.sin(2 * _p)))


# ---- walking <-> running: one cycle, blended by how fast she moves (bucket 1 = a slow amble ... 8 = a full run)
def _slerp(a, b, t):
    d = sum(x * y for x, y in zip(a, b))
    if d < 0: b, d = tuple(-x for x in b), -d
    if d > 0.9995:
        r = tuple(x + t * (y - x) for x, y in zip(a, b)); n = math.sqrt(sum(x * x for x in r)); return tuple(x / n for x in r)
    th = math.acos(d); s0, s1 = math.sin((1 - t) * th) / math.sin(th), math.sin(t * th) / math.sin(th)
    return tuple(s0 * x + s1 * y for x, y in zip(a, b))


# (speed bucket: upper bound of v^2 in (blocks/tick * 1000)^2, typical speed v, run weight, step amplitude)
LOCO = [(2500, 0.035, 0.0, 0.55), (6400, 0.065, 0.0, 0.85), (12100, 0.095, 0.12, 1.0), (19600, 0.125, 0.32, 1.0),
        (28900, 0.155, 0.55, 1.0), (44100, 0.19, 0.8, 1.0), (72900, 0.24, 1.0, 1.0), (None, 0.30, 1.0, 1.05)]
WALK4, RUN4 = ('walk_a', 'walk_up', 'walk_b', 'walk_up'), ('run_a', 'run_up', 'run_b', 'run_up')
LOCO_STEP = {}            # bucket -> (phase per tick in thousandths of a frame, frame duration in ticks)
for _b, (_v2, _v, _w, _amp) in enumerate(LOCO, 1):
    _stride = 0.30 + 0.22 * _w                                        # blocks per quarter-cycle (a step = 2 quarters)
    LOCO_STEP[_b] = (round(1000 * _v / _stride), max(2, min(8, round(_stride / _v))))
    for _f in range(4):
        wk, rn = POSES[WALK4[_f]], POSES[RUN4[_f]]
        d = {k: _slerp(I, _slerp(wk[k], rn[k], _w), _amp) if k in PARTS else None for k in PARTS}
        d['_dy'] = (wk['_dy'] + (rn['_dy'] - wk['_dy']) * _w) * _amp
        POSES[f'loco_{_b}_{_f}'] = d


# ---- what each pose sends a part: its rotation, and its translation (the shared lift; the outer wing halves also reach
# out to their mid-joint, carried round by the inner half's turn)
def _qrot(q, v):
    x, y, z, w = q
    ux, uy, uz = x, y, z; vx, vy, vz = v
    cx, cy, cz = uy * vz - uz * vy + w * vx, uz * vx - ux * vz + w * vy, ux * vy - uy * vx + w * vz
    return (vx + 2 * (uy * cz - uz * cy), vy + 2 * (uz * cx - ux * cz), vz + 2 * (ux * cy - uy * cx))


def part_xf(pose, p):
    rot, tr = _part_xf(pose, p)
    R = pose.get('_roll')
    if R is None: return rot, tr
    # (2.95e) the whole of her turned about her middle: each part's pivot carried round it, and the part turned with it
    U = RIG_SCALE / 16
    pv = PIVOT[p]
    d = (-(pv[0] - ROLL_C[0]) * U, (pv[1] - ROLL_C[1]) * U, -(pv[2] - ROLL_C[2]) * U)          # design -> display frame
    v = _qrot(R, (tr[0] + d[0], tr[1] + d[1], tr[2] + d[2]))
    return qmul(R, rot), (v[0] - d[0], v[1] - d[1], v[2] - d[2])


def _part_xf(pose, p):
    dy = pose['_dy']
    if p in ('wingro', 'winglo'):
        sx = 1 if p == 'wingro' else -1
        inner = pose['wingr' if sx > 0 else 'wingl']
        root, mid = PIVOT['wingr' if sx > 0 else 'wingl'], wing_mid(sx)
        U = RIG_SCALE / 16
        off = (-(mid[0] - root[0]) * U, (mid[1] - root[1]) * U, -(mid[2] - root[2]) * U)   # design -> display frame
        t = _qrot(inner, off)
        return qmul(inner, pose[p]), (t[0], t[1] + dy, t[2])
    return pose[p], (0.0, dy, 0.0)
