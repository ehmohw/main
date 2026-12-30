"""5.6: THREE GENTLEMEN - King Emerson (Emma's father), King Axel (the Autumn King) and Prince Aristocratus (Democratus's elder brother). The heads are the royal family's own scale (9 x 8 x 8, the face 4 texels a unit, royal_face's eyes); everything else is each man's own (the
owner: "The 3 new male followers look copy and pasted"): his height and build (`shape`), his eyes, the outline of his hair, what he wears over the lot, and how he stands and walks (`stance`). Emerson's a wall of a man, both hands on a planted greatsword; Axel's young, and every inch a king: a gold crown of
maple leaves, a red mantle to the floor; Aristocratus is long and narrow, a glass in his hand, looking down his nose. fol5_kit rigs: feet at y=0, facing -z, his right +x.

  EMERSON  (the owner's pick: "The King Come Home") a weathered navy traveling cloak over faded royal clothes, brown hair going gray and a short graying beard, Emma's teal eyes gone soft, a thin plain crown. A plain longsword.
  AXEL     (early twenties, Emma's age) orange, red and yellow, with pumpkin and maple-leaf motifs: a quilted harvest coat, a collar and mantle of maple leaves, auburn hair swept back, amber eyes, a gold crown of maple leaves, a mantle to the floor. A staff with a lit pumpkin lantern.
  ARISTO   the crown heir who liked his comforts: a wine-red court coat with gold frogging, a white cravat, sandy hair swept back, his brother's gray-green eyes under one raised brow, a jeweled heir's circlet. A dress rapier.
Skins are look sets by suffix; '_sh' is each one's shiny."""
import math
import random
from PIL import Image
from fol5_kit import Rig, hexc, mix, limb, T, cells, soft, lit, metal, strands, glow, put, slab, ring, cleaf, blade, stripes
import royal_face as RF

PIVOT = {'body': (0, 12.6, 0), 'head': (0, 24.4, 0), 'armr': (4.6, 22.8, 0), 'forer': (5.2, 18.2, 0), 'arml': (-4.6, 22.8, 0), 'forel': (-5.2, 18.2, 0),
         'legr': (1.9, 12.0, 0), 'legl': (-1.9, 12.0, 0), 'cape': (0, 22.8, 2.4), 'weapon': (5.6, 13.6, -0.4), 'fxa': (0, 0, 0), 'fxb': (0, 12.0, -14.0)}
PARENT = {'body': None, 'head': 'body', 'armr': 'body', 'forer': 'armr', 'arml': 'body', 'forel': 'arml', 'legr': None, 'legl': None, 'cape': 'body', 'weapon': 'forer', 'fxa': None, 'fxb': None}
FACES = ('happy', 'shout', 'hurt', 'blink', 'pout')


def cloth(c, seed, weave=0.05):
    """woven: soft patches, a faint warp, lit from above"""
    im = soft(c, mix(c, '#ffffff', 0.10), mix(c, '#000000', 0.12), seed, 0.18); px = im.load()
    for y in range(64):
        for x in range(64):
            if (x + y) % 4 == 0: px[x, y] = hexc(mix('#%02x%02x%02x' % px[x, y][:3], '#000000', weave))
    return lit(im, 1.08, 0.9, 12)


def locks(h, seed): return strands((h[0], mix(h[0], h[1], .5), h[1], mix(h[1], h[2], .5), h[2]), seed)


def pic(im, rows, cx, cy, cols, k=1):
    """a little picture, a letter a color, '.' nothing"""
    h, w = len(rows), len(rows[0])
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != '.':
                for a in range(k):
                    for b in range(k): put(im, cx + (i - w // 2) * k + a, cy + (j - h // 2) * k + b, cols[ch])
    return im


LEAF = ['...a...', '.a.a.a.', '.aabaa.', 'aababaa', '.aabaa.', '..aba..', '...b...']
PUMP = ['...g...', '.oogoo.', 'ododoso', 'ododoso', 'ododoso', '.ooooo.']
WHEAT = ['..a..', 'a.a.a', '.aba.', 'a.b.a', '.aba.', '..b..', '..b..']
DROP = ['...a...', '..aba..', '.aabaa.', '.abcba.', '.abcba.', '..aaa..']


def man_eye(im, cx, y, iris, flip, kind, tall=7, lid=0, w=12, iw=5):
    """(the owner: "make the men's eyes less feminine and sparkly. Leo doesn't have eyes like that"; then "a bit too small now") as Leo's are, a size up: a flat dark lid, a plain eye, the iris hung from the lid. No lashes, no lights in it. w, tall, iw: each man's own"""
    d, m, l, ink = iris; ink = '#201410'; x0 = cx - w // 2; px = lambda i, j, c: put(im, x0 + (w - 1 - i if flip else i), y + j, c)
    if kind == 'blink' or kind == 'hurt' and flip:
        for i in range(1, w - 1): px(i, tall // 2 + 1 + (i in (1, w - 2) if kind == 'blink' else -(i in (3, 4, 5)) + (i > w - 4)), ink)
        return
    h = {'happy': tall - 2, 'pout': tall - 1, 'hurt': tall - 3, 'shout': tall + 1}.get(kind, tall) - (lid if kind in (None, 'pout') else 0); top = {'shout': -1, 'happy': 1}.get(kind, tall - h)
    for i in range(w): px(i, top, ink)
    px(0, top + 1, ink)
    a = (w - iw) // 2
    for j in range(1, h):
        for i in range(1, w - 1):
            if j == h - 1 and i in (1, w - 2): continue
            px(i, top + j, '#f2ede4' if j > 1 else '#d8d0c8')
        for i in range(a, a + iw):
            if j == h - 1 and h > 4 and i in (a, a + iw - 1): continue
            px(i, top + j, ink if a < i < a + iw - 1 and 1 <= j <= max(1, h // 2) and (iw < 5 or i != a + 1 or j > 1) else d if j == 1 else m)


def face(kind, c):
    """the family's face (royal_face), a man's: a firmer brow, no blush to speak of, his hair over the top of it; a beard if he has one"""
    if c.get('facefn'): return c['facefn'](kind, c)                 # (Allie's: allie_art)
    im = Image.new('RGBA', (64, 64), hexc(c['skin'])); sk = c['skin_dk']
    for y in range(8):
        for x in range(36): put(im, x, y, sk)
    ey = c.get('ey', 14); em = c.get('eyes', dict(tall=7)); [man_eye(im, cx, ey, c['iris'], fl, kind, lid=c.get('lid', 0), **em) for cx, fl in ((9, False), (27, True))]
    if True:
        ang = 2 if kind == 'hurt' else -2 if kind in ('pout', 'shout') else 0
        for cx, fl in ((9, False), (27, True)):
            y = c.get('by', 10) - (2 if c.get('raise') and fl and kind in (None, 'happy') else 0)
            RF._brow(im, cx, y, c['brow'], fl, angle=ang); c.get('brows', 2) > 1 and RF._brow(im, cx, y + 1, c['brow'], fl, angle=ang); c.get('brows', 2) > 2 and [put(im, cx + (3 if not fl else -4) + i, y + j, c['brow']) for i in (0, 1) for j in (0, 1)]
    if c.get('blush'): RF._blush(im, 6, 26, c['blush'], dots=c.get('freck', '#c8705c'), freckles=bool(c.get('freck'))); RF._blush(im, 30, 26, c['blush'], dots=c.get('freck', '#c8705c'), freckles=bool(c.get('freck')))
    nose = c.get('nose', 'plain')
    if nose == 'snub': [put(im, x, 23, sk) for x in range(16, 20)]; put(im, 15, 22, sk); put(im, 20, 22, sk)                                       # (Axel's: short and broad)
    elif nose == 'long': [put(im, 19, y, sk) for y in range(15, 23)]; [put(im, x, 23, sk) for x in (16, 17, 18, 19)]; put(im, 20, 22, sk)          # (Aristocratus's: long, with a bridge to look down)
    else: [put(im, 19, y, sk) for y in range(17, 22)]; [put(im, x, 22, sk) for x in range(16, 21)]
    for x, y in c.get('marks', ()): put(im, x, y, c.get('mark', '#a8603a'))
    if c.get('cheek'):                                                                    # (cheekbones, and a narrow chin)
        for k in range(5): put(im, 2 + k, 26 + k // 2, sk); put(im, 33 - k, 26 + k // 2, sk)
        for y in range(29, 36):
            for x in range(0, y - 28): put(im, x, y, sk); put(im, 35 - x, y, sk)
    if c.get('chin'): put(im, 17, 33, sk); put(im, 18, 33, sk); put(im, 17, 34, sk)
    if c.get('lines'):                                                                    # (laughter's got into the corners)
        for x, y in ((2, 24), (3, 25), (33, 24), (32, 25)): put(im, x, y, sk)
    if c.get('beard'):
        d, m, l = c['beard']
        for y in range(23, 32):
            for x in range(36):
                e = abs(x - 17.5)
                if e > 15.5 - max(0, y - 29) * 1.2 or y >= 28 and e < 15.5 and not (28 <= y <= 29 and e < 3.5) or y == 27 and 2.5 < e < 7.5 or y == 26 and 3.5 < e < 6 or y >= 25 and e > 14 or y >= 27 and e > 11:
                    put(im, x, y, (d, m, m, l, m)[(x * 2 + y) % 5])
        RF._mouth(im, kind, 15, 28, ink='#6a2a22')
    elif c.get('agape') and kind is None:                                # (6.2, the owner: "change Axel's default face to one with a mouth agape haha. he's gonna catch a leaf in that mouth")
        ink, red, tongue, tooth = '#6a2a1a', '#8a2a2a', '#e8788a', '#fffaf0'
        for y, a, b in ((25, 14, 23), (26, 13, 24), (27, 12, 25), (28, 12, 25), (29, 13, 24), (30, 14, 23), (31, 15, 22)): [put(im, x, y, ink if x in (a, b - 1) or y in (25, 31) else tooth if y == 26 else tongue if y >= 29 else red) for x in range(a, b)]
        put(im, 11, 25, ink); put(im, 25, 25, ink)
    elif c.get('smile') == 'grin' and kind in (None, 'happy'):                            # (a big one, up at one side, and all his teeth)
        for x in range(11, 25): put(im, x, 27 - (x > 22), '#6a2a1a')
        for x in range(12, 24): put(im, x, 28, '#fffaf0')
        for x in range(12 + (kind is None), 24 - (kind is None)): put(im, x, 29, '#fffaf0' if kind is None else '#8a2a2a')
        for x in range(13, 23): put(im, x, 30, '#6a2a1a')
        put(im, 10, 26, '#6a2a1a'); put(im, 25, 25, '#6a2a1a')
    else: RF._mouth(im, kind, 15, 28, smile=c.get('smile', 'soft'))
    # the hair across the top: clumps, falling a little further at the temples
    hd, hm, hl = c['hair']; r = random.Random(c['seed'])
    for x in range(36):
        e = c['fringe'](x) + (x * 7 % 3 == 0)
        for y in range(int(max(0, e))): put(im, x, y, hd if y >= e - 1 else (hm, hm, hl, hm, hd)[(x + y // 2) % 5])
    if c.get('gray'):
        for x in list(range(0, 4)) + list(range(32, 36)):
            for y in range(6, 14):
                if (x + y) % 3 == 0: put(im, x, y, c['gray'])
    return im


def build(pre, scale, c, dress, looks, shiny, opt=('fxa', 'fxb')):
    """c: his colors. dress(R, B): his own clothes, hair, hat, weapon and what his blows look like. looks {suffix: {color changes}}"""
    sw, sd, ww, aw, lw, lx = (c['shape'][k] for k in ('sw', 'sd', 'ww', 'aw', 'lw', 'lx')); PV = dict(PIVOT); ax = sw + aw * .22
    for p, m in (('armr', 1), ('arml', -1)): PV[p] = (ax * m, 22.8, 0)
    for p, m in (('forer', 1), ('forel', -1)): PV[p] = (ax * m, 18.2, 0)
    for p, m in (('legr', 1), ('legl', -1)): PV[p] = (lx * m, 12.0, 0)
    PV['weapon'] = (ax, 13.6, -.4); PV.update(c.get('pivots', {})); R = Rig(pre, scale, PV, dict(PARENT, **c.get('parents', {})), FACES, face_part='head', opt=opt + tuple(c.get('opt', ()))); B = R.box; R.C = c
    def texs(c):
        t = {'skin': lit(soft(c['skin'], mix(c['skin'], '#ffffff', .15), c['skin_dk'], 2, .06), 1.04, .95, 8), 'hair': locks(c['hair'], 3), 'face': face(None, c), 'shirt': cloth(c['shirt'], 4), 'coat': cloth(c['coat'], 5), 'coat2': cloth(c['coat2'], 6),
             'trim': metal((mix(c['trim'], '#000000', .4), c['trim'], mix(c['trim'], '#ffffff', .35), mix(c['trim'], '#ffffff', .7)), 7), 'pants': cloth(c['pants'], 8), 'boot': cloth(c['boot'], 9), 'belt': cloth(c['belt'], 10), 'cape': cloth(c['cape'], 11), 'cape2': cloth(c['cape2'], 12), 'glove': cloth(c['glove'], 13),
             'steel': metal(('#5a6474', '#9aa6b8', '#d4dce8', '#ffffff'), 14), 'gem': glow((c['gem2'], c['gem'], mix(c['gem'], '#000000', .35)), 16), 'wood': cloth('#6a4426', 15), 'glow': soft(c['fx'], c['fx2'], mix(c['fx'], c['fx2'], .5), 16, .3)}
        for f in FACES: t[f'face_{f}'] = face(f, c)
        t.update(c['more'](c) if c.get('more') else {}); return t
    base = texs(c)
    for k, v in base.items(): R.tex(k, v)
    for sfx, ch in list(looks.items()) + [('_sh', shiny)]:
        for k, v in texs(dict(c, **ch)).items(): R.tex(k + sfx, v)
        R.skin(sfx, {k: k + sfx for k in base})
    # ---- the head: Emma's (9 x 8 x 8)
    B('head', (-4.5, 24.4, -4), (4.5, 32.4, 4), 'skin', faces=('south', 'east', 'west', 'up', 'down')); B('head', (-4.5, 24.4, -4), (4.5, 32.4, -4), 'FACE', faces=('north',), uv={'north': [0, 0, 9, 8]})
    for s in (-1, 1): B('head', (s * 4.5 - (.55 if s < 0 else 0), 27.0, -.6), (s * 4.5 + (.55 if s > 0 else 0), 29.0, 1.0), 'skin')
    B('body', (-1.5, 22.6, -1.5), (1.5, 24.6, 1.5), 'skin')
    # ---- his frame: shoulders, chest, waist; arms in two halves; and legs, unless he's his own idea of those
    B('body', (-sw, 17.0, -sd), (sw, 23.0, sd), 'coat', shift=False); B('body', (-ww, 12.0, -sd * .88), (ww, 17.2, sd * .88), 'coat', shift=False)
    for p, f, m in (('armr', 'forer', 1), ('arml', 'forel', -1)):
        x = ax * m; h = aw / 2; B(p, (x - h, 17.9, -h), (x + h, 23.0, h), c.get('sleeve', 'coat'), shift=False); B(f, (x - h * .92, 14.4, -h * .92), (x + h * .92, 18.4, h * .92), c.get('sleeve2', c.get('sleeve', 'coat')), shift=False)
        if c.get('mitt'):                                                # (6.2, the owner, of Allie: "her joints are what's a bit odd ... Her hands also seem smaller than her arms? ... give her pastel pink gloves": one arm, as wide all the way down, round at the elbow; and gloves bigger than the wrists they're on)
            j = R.PIVOT[f][1]; t = c.get('sleeve2', c.get('sleeve', 'coat')); B(f, (x - h * .985, 14.4, -h * .985), (x + h * .985, j, h * .985), t, shift=False); [B(f, (x - h * .975, j - h * .93, -h * .93), (x + h * .975, j + h * .93, h * .93), t, rot=('x', q, (x, j, 0)), shift=False) for q in (-45, -22.5, 0, 22.5)]
            g = h * c['mitt']; B(f, (x - g, 11.9, -g), (x + g, 14.3, g), 'glove'); B(f, (x - g * .82, 11.5, -g * .82), (x + g * .82, 12.1, g * .82), 'glove'); B(f, (x - g * 1.12, 14.0, -g * 1.12), (x + g * 1.12, 14.9, g * 1.12), 'glove'); B(f, (x - g * 1.14, 14.6, -g * 1.14), (x + g * 1.14, 14.95, g * 1.14), 'boot2'); B(f, (x - m * g * 1.05 - .45, 12.3, -g * .7), (x - m * g * 1.05 + .45, 13.8, g * .1), 'glove')
        else: B(f, (x - h * .8, 12.4, -h * .8), (x + h * .8, 14.5, h * .8), 'glove')
        if c.get('cuff'): B(f, (x - h * 1.08, 14.2, -h * 1.08), (x + h * 1.08, c.get('cuffy', 15.5), h * 1.08), c['cuff'])
    if not c.get('legs'):
        for p, m in (('legr', 1), ('legl', -1)): x = lx * m; h = lw / 2; B(p, (x - h, 4.6, -h), (x + h, 12.6, h), 'pants', shift=False); B(p, (x - h * 1.05, .5, -h * 1.05), (x + h * 1.05, c.get('booty', 5.2), h * 1.05), 'boot', shift=False); B(p, (x - h, 0, -h - 1.1), (x + h, 1.4, h), 'boot')
    B('body', (-ww - .25, 11.6, -sd * .95), (ww + .25, 13.0, sd * .95), 'belt'); B('body', (-.9, 11.5, -sd - .3), (.9, 13.1, -sd * .9), 'trim')
    dress(R, B)
    if c.get('headk'):                                                   # (6.2: a smaller head, about his neck: every bit of it that's above it)
        k = c['headk']; f = lambda v: [round(8 + (x - 8) * k, 4) for x in v]
        for e in R._els['head']:
            e['from'], e['to'] = f(e['from']), f(e['to'])
            if 'rotation' in e: e['rotation'] = dict(e['rotation'], origin=f(e['rotation']['origin']))
        h = R.PIVOT['head']; R._pts['head'] = [tuple(h[i] + (v[i] - h[i]) * k for i in range(3)) for v in R._pts['head']]
    poses(R, c)
    return R


def poses(R, c):
    def P(lift=0.0, **kw):
        if 'body' not in kw or True: kw.setdefault('_hide', ()); kw['_hide'] = tuple(kw['_hide']) + tuple(c.get('stow', ()))
        return R.ground(kw, lift)
    g = dict(dict(leg=1.0, arm=1.0, hop=1.0, sway=1.0, lean=0), **c.get('gait', {}))
    st = c.get('staff'); W = lambda up, line: dict(weapon=T(up if st else line))      # (a staff stands; a sword's point is away from him)
    hold = dict(armr=limb(1, 8, 9), forer=limb(1, 22), **W(30, 128), arml=limb(-1, 4, 8), forel=limb(-1, 14))
    if c.get('hip'): hold.update(arml=limb(-1, -14, 30), forel=limb(-1, 60, 0, -50))
    Q = R.POSES
    Q.update({'idle_a': P(**hold, cape=T(3)), 'idle_b': P(**hold, head=T(2, 14, -2), cape=T(5)), 'idle_c': P(armr=limb(1, 6, 8), forer=limb(1, 18), arml=limb(-1, 60, 6), forel=limb(-1, 80, 0, 30), head=T(6, -8, 0), cape=T(3), **W(24, 128))})
    for i in range(4):
        a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; Q[f'walk_{i}'] = P(lift=.25 * (i % 2) * g['hop'], body=T(2 + g['lean'], a * 3 * g['sway'], 0), legr=limb(1, 27 * a * g['leg']), legl=limb(-1, -27 * a * g['leg']), armr=limb(1, -20 * a * g['arm'], 7), forer=limb(1, 16), arml=limb(-1, 20 * a * g['arm'], 7), forel=limb(-1, 16), cape=T(12 + 4 * (i % 2)), **W(16 - 20 * a, 128))
        Q[f'run_{i}'] = P(lift=.7 * (i % 2), body=T(14, a * 5, 0), head=T(-10), legr=limb(1, 48 * a), legl=limb(-1, -48 * a), armr=limb(1, -42 * a, 10), forer=limb(1, 60), arml=limb(-1, 42 * a, 10), forel=limb(-1, 60), cape=T(40 + 8 * (i % 2)), **W(80, 130))
    for i in range(4):
        a = math.sin(math.pi * i / 2); Q[f'swim_{i}'] = P(body=T(68), head=T(-48), armr=limb(1, 150 + 26 * a, 16), arml=limb(-1, 150 - 26 * a, 16), forer=limb(1, 14), forel=limb(-1, 14), legr=limb(1, -66 + 14 * a), legl=limb(-1, -66 - 14 * a), cape=T(6), _hide=('weapon',))
    Q.update({
        'jump': P(lift=1.4, body=T(4), legr=limb(1, 34), legl=limb(-1, -10), armr=limb(1, 20, 34), arml=limb(-1, 20, 34), forer=limb(1, 30), forel=limb(-1, 30), cape=T(-14), **W(44, 128)),
        'sit_a': P(_face='happy', legr=limb(1, 84, 6), legl=limb(-1, 84, 6), armr=limb(1, 30, 6), forer=limb(1, 34, 0, 20), arml=limb(-1, 30, 6), forel=limb(-1, 34, 0, 20), cape=T(20), _hide=('weapon',)),
        'sit_a2': P(legr=limb(1, 84, 6), legl=limb(-1, 84, 6), armr=limb(1, 30, 6), forer=limb(1, 34, 0, 20), arml=limb(-1, 30, 6), forel=limb(-1, 34, 0, 20), head=T(-4, 16, 3), cape=T(20), _hide=('weapon',)),
        'sit_b': P(_face='blink', body=T(-12), legr=limb(1, 80, 9), legl=limb(-1, 80, 5), armr=limb(1, -20, 22), forer=limb(1, 14), arml=limb(-1, -20, 22), forel=limb(-1, 14), head=T(16, 0, 6), cape=T(14), _hide=('weapon',)),
        'sit_b2': P(_face='blink', body=T(-14), legr=limb(1, 80, 9), legl=limb(-1, 80, 5), armr=limb(1, -20, 22), forer=limb(1, 14), arml=limb(-1, -20, 22), forel=limb(-1, 14), head=T(20, 0, 9), cape=T(14), _hide=('weapon',)),
        'happy': P(_face='happy', lift=.6, armr=limb(1, 20, 14), forer=limb(1, 30), arml=limb(-1, 150, 20), forel=limb(-1, 20), head=T(-6, 0, 5), cape=T(-8), **W(46, 128)),
        'alert': P(_face='pout', body=T(5, 12), legr=limb(1, 18, 5), legl=limb(-1, -16, 5), armr=limb(1, 46, 10), forer=limb(1, 40), arml=limb(-1, 30, 14), forel=limb(-1, 60, 0, 20), cape=T(12), **W(110, 130)),
        'hurt': P(_face='hurt', body=T(-14, 0, 6), head=T(-8, 10), armr=limb(1, 30, 40), arml=limb(-1, 40, 30), forer=limb(1, 40), forel=limb(-1, 50), legl=limb(-1, 14), cape=T(-12), **W(70, 128)),
        'tired': P(_face='blink', body=T(80), head=T(10, 0, 12), legr=limb(1, 80, 6), legl=limb(-1, 80, 6), armr=limb(1, 40, 30), arml=limb(-1, 30, 40), cape=T(4), _hide=('weapon',)),
        # the four ways he fights: a swing, a blow at the ground, something sent, and the great one
        'swing_up': P(_face='pout', body=T(-4, -34), head=T(0, 26), armr=limb(1, 130, 46), forer=limb(1, 60), arml=limb(-1, 40, 20), forel=limb(-1, 50), legr=limb(1, -18, 4), legl=limb(-1, 22, 4), cape=T(10), weapon=T(150)),
        'swing': P(_face='shout', body=T(12, 40), head=T(-4, -28), armr=limb(1, 80, -34), forer=limb(1, 12), weapon=T(158), arml=limb(-1, -20, 34), forel=limb(-1, 40), legr=limb(1, 32, 4), legl=limb(-1, -26, 4), cape=T(30)),
        'slam_up': P(_face='pout', lift=2.2, body=T(-10), armr=limb(1, 165, 4), forer=limb(1, 26, 0, 14), arml=limb(-1, 165, 4), forel=limb(-1, 26, 0, 14), legr=limb(1, 30), legl=limb(-1, 14), cape=T(-6), weapon=T(166)),
        'slam': P(_face='shout', _show=('fxa',), body=T(28), head=T(-18), armr=limb(1, 74, -6), forer=limb(1, 6), weapon=T(150), arml=limb(-1, 74, -6), forel=limb(-1, 6), legr=limb(1, 34, 4), legl=limb(-1, -28, 4), cape=T(46)),
        'cast_up': P(_face='pout', body=T(-6), head=T(-8), armr=limb(1, 60, 20), forer=limb(1, 80), arml=limb(-1, 150, 12), forel=limb(-1, 20), legl=limb(-1, 14), cape=T(12), **W(140, 128)),
        'cast': P(_face='shout', _show=('fxb',), body=T(10, 22), head=T(-6, -16), armr=limb(1, 20, 20), forer=limb(1, 40), arml=limb(-1, 96, -4), forel=limb(-1, 4), legl=limb(-1, 28), legr=limb(1, -22), cape=T(30), **W(60, 128)),
        'great_up': P(_face='blink', lift=1.2, body=T(-4), head=T(-14), armr=limb(1, 150, 24), forer=limb(1, 10), arml=limb(-1, 150, 24), forel=limb(-1, 10), cape=T(-10), weapon=T(176)),
        'great': P(_face='shout', _show=('fxa', 'fxb'), body=T(4), armr=limb(1, 100, 70), forer=limb(1, 6), arml=limb(-1, 100, 70), forel=limb(-1, 6), legr=limb(1, 12, 8), legl=limb(-1, 12, 8), cape=T(38), weapon=T(176))})
    for n, kw in c.get('stance', lambda P, limb, T, a: {})(P, limb, T, math).items(): Q[n] = kw
    # sat down: the cloak hangs to the floor and the rest of it lies out behind him; coattails go straight out behind (they stood him up on them, or went through the ground)
    for n in ('sit_a', 'sit_a2', 'sit_b', 'sit_b2'):
        q = dict(Q[n]); q.pop('_off', None); tilt = c.get('_tilt', {}).get(n, -13 if n.startswith('sit_b') else 0)
        if 'train' in R.PIVOT: q['cape'] = T(3 - tilt); q['train'] = T(77)
        else: q['cape'] = T(72 - tilt)
        Q[n] = R.ground(q)
    if 'train' in R.PIVOT:
        for n, a in (('run_0', 14), ('run_1', 18), ('run_2', 14), ('run_3', 18), ('slam', 20), ('cast', 12), ('great', 14), ('jump', -10)): Q[n]['train'] = T(a)
    for n, q in Q.items():
        if 'hip' in R.PIVOT and n != 'tired': q['_hide'] = tuple(q.get('_hide', ())) + (('hip', 'glass') if 'weapon' not in q.get('_hide', ()) else ('glass',) if n.startswith(('sit', 'swim')) else ())       # (one or the other: his glass, or his sword out)
        if 'tab' in R.PIVOT: q['tab'] = limb(1, 80 if n.startswith('sit') else 26 if n.startswith(('run', 'slam')) else 9 if n.startswith('walk') else 20 if n in ('swing', 'alert') else 0)
    R.DRAFT = ['idle_a', 'idle_c', 'walk_1', 'run_1', 'sit_a', 'sit_b', 'happy', 'alert', 'swing_up', 'swing', 'slam', 'cast', 'great', 'hurt', 'tired']


def hair_cap(B, top=.9, back=0.4, side=1.4, t='hair'):
    """a head of it: over the top, down the back to the nape, and by the ears"""
    B('head', (-4.85, 30.9, -4.3), (4.85, 32.4 + top, 4.5), t); B('head', (-4.85, 24.4 + back, 3.5), (4.85, 31.2, 4.8), t)
    for s in (-1, 1): x = s * 4.5; B('head', (min(x, x + s * .55), 24.4 + 3.4 + side, -2.8), (max(x, x + s * .55), 31.3, 4.5), t)


def ring_fx(R, n, r, fn):
    for i in range(n): a = math.tau * i / n; fn(i, r * math.sin(a), r * math.cos(a), a)


# ------------------------------------------------------------------------------------------------ KING EMERSON
def _emerson(R, B):
    # a mane: to the shoulders, and out past them; and a short beard, going gray
    B('head', (-5.1, 30.6, -4.4), (5.1, 33.5, 4.7), 'hair'); B('head', (-5.3, 22.2, 2.6), (5.3, 31.2, 5.4), 'hair'); B('head', (-4.4, 20.6, 3.4), (4.4, 22.6, 5.6), 'hair')
    for m in (-1, 1): a, b = sorted((m * 4.5, m * 5.7)); B('head', (a, 23.0, -2.4), (b, 31.0, 3.6), 'hair', rot=('z', 5 * m, (m * 5, 31, 0))); a, b = sorted((m * 4.4, m * 5.2)); B('head', (a, 24.6, -4.1), (b, 28.8, -2.0), 'beard'); a, b = sorted((m * 1.0, m * 5.2)); B('head', (a, 31.0, -5.0), (b, 33.0, -4.0), 'hair', rot=('z', -9 * m, (m * 2, 32.4, -4.4)))
    B('head', (-4.8, 23.2, -4.8), (4.8, 26.0, -2.0), 'beard'); B('head', (-3.3, 22.2, -4.7), (3.3, 23.6, -2.2), 'beard')
    y = 32.4                                                                              # the crown: thin, and plain, and it's seen some road
    for a, b, p, q in ((-5.3, 5.3, -5.1, -4.6), (-5.3, 5.3, 4.8, 5.3), (-5.35, -4.85, -5.0, 5.2), (4.85, 5.35, -5.0, 5.2)): B('head', (a, y, p), (b, y + .9, q), 'trim')
    for x in (-3.4, 0, 3.4): B('head', (x - .5, y + .8, -5.12), (x + .5, y + (2.4 if x == 0 else 1.7), -4.6), 'trim')
    B('head', (-.45, y + .4, -5.35), (.45, y + 1.3, -5.05), 'gem', full=True)
    # faded royal clothes: a long tabard with the kingdom's drop on it, a broad belt
    B('body', (-3.0, 12.0, -3.35), (3.0, 22.6, -2.85), 'shirt', shift=False); B('tab', (-3.0, 3.6, -3.35), (3.0, 12.2, -2.85), 'shirt', shift=False); B('tab', (-3.2, 3.2, -3.45), (3.2, 4.2, -2.9), 'trim'); B('body', (-2.1, 14.6, -3.5), (2.1, 18.8, -3.3), 'crest', full=True); B('body', (-4.6, 10.9, -3.3), (4.6, 12.7, 3.2), 'belt'); B('body', (-1.3, 10.6, -3.75), (1.3, 13.0, -3.2), 'trim')
    for m in (-1, 1): a, b = sorted((m * .6, m * 4.7)); B('legr' if m > 0 else 'legl', (a, 6.0, -1.8), (b, 12.0, 2.9), 'coat2')
    # the cloak: great shoulders of fur, and it closes about him, both sides, down to his boots; worn at the hem
    for m in (-1, 1):
        a, b = sorted((m * 1.4, m * 9.5)); B('body', (a, 21.6, -4.1), (b, 24.6, 4.4), 'fur', rot=('z', -8 * m, (m * 3, 23, 0))); a, b = sorted((m * 6.8, m * 10.1)); B('body', (a, 20.2, -3.8), (b, 22.7, 4.1), 'fur', rot=('z', -8 * m, (m * 3, 23, 0)))
        a, b = sorted((m * 8.5, m * 9.6)); B('cape', (a, 12.6, -2.2), (b, 21.6, 4.2), 'cape', shift=False); B('train', (a, 3.4, 2.7), (b, 12.8, 4.2), 'cape', shift=False)
    B('body', (-3.6, 22.4, 1.6), (3.6, 26.0, 4.4), 'fur'); B('body', (-2.4, 22.0, -4.3), (2.4, 23.4, -3.3), 'trim'); B('body', (-.8, 21.7, -4.7), (.8, 23.6, -4.2), 'gem', full=True)
    B('cape', (-8.9, 12.6, 3.2), (8.9, 22.8, 4.5), 'cape', shift=False); B('train', (-9.5, 3.4, 3.5), (9.5, 12.8, 4.8), 'cape', shift=False)
    for i in range(13): x = -9.5 + i * 1.46; B('train', (x, 1.6 + (i * 5 % 4) * .5, 3.55), (x + 1.46, 3.5, 4.75), 'cape2')
    greatsword(R, B)
    ring_fx(R, 12, 11, lambda i, x, z, a: (B('fxa', (x - 1.1, 0, z - .5), (x + 1.1, 2.4 + i % 3, z + .5), 'glow', rot=('y', -math.degrees(a), (x, 1, z)), light=12), B('fxa', (x * .82 - .6, 0, z * .82 - .6), (x * .82 + .6, 1.2, z * .82 + .6), 'glow', light=12)))      # (a wave, rolling out)
    for i in range(5): B('fxb', (-4 + i * .4, 9 + i * 1.4, -14 - i * .5), (4 - i * .4, 10 + i * 1.4, -13.4 - i * .5), 'glow', light=13)


def greatsword(R, B):
    x, y, z = R.PIVOT['weapon']; B('weapon', (x - .5, y - 1.8, z - .5), (x + .5, y + 2.6, z + .5), 'belt'); B('weapon', (x - .9, y - 2.9, z - .9), (x + .9, y - 1.7, z + .9), 'trim'); B('weapon', (x - .7, y + 2.5, z - 3.6), (x + .7, y + 3.4, z + 3.6), 'trim'); B('weapon', (x - .8, y + 2.3, z - .9), (x + .8, y + 3.7, z + .9), 'gem', full=True)
    B('weapon', (x - .3, y + 3.4, z - 1.3), (x + .3, y + 14.4, z + 1.3), 'steel', shift=False); B('weapon', (x - .42, y + 3.4, z - .35), (x + .42, y + 12.6, z + .35), 'steel'); B('weapon', (x - .28, y + 14.3, z - .8), (x + .28, y + 15.8, z + .8), 'steel')


def _em_stance(P, limb, T, math):
    # both hands on the pommel, the point in the ground: he can stand like that all day
    lean = dict(armr=limb(1, 26, -18), forer=limb(1, 62, 0, 42), arml=limb(-1, 26, -18), forel=limb(-1, 62, 0, 42), legr=limb(1, 0, 5), legl=limb(-1, 0, 5))
    return {'idle_a': P(**lean, weapon=T(268, 0, 0), cape=T(1)), 'idle_b': P(**lean, weapon=T(268), head=T(3, 16, -2), cape=T(2)), 'idle_c': P(_face='blink', **lean, weapon=T(268), head=T(12), cape=T(1)),
            'happy': P(_face='happy', armr=limb(1, 18, 8), forer=limb(1, 16), weapon=T(140), arml=limb(-1, 34, 4), forel=limb(-1, 110, 0, 40), legr=limb(1, 0, 5), legl=limb(-1, 0, 5), head=T(-8), cape=T(2))}                                           # (a hand to his heart)


def sword(B, L, guard, plain=False, w=.55):
    x, y, z = PIVOT['weapon']; B('weapon', (x - .4, y - 1.6, z - .4), (x + .4, y + 1.6, z + .4), 'belt'); B('weapon', (x - .7, y - 2.4, z - .7), (x + .7, y - 1.5, z + .7), guard); B('weapon', (x - .6, y + 1.5, z - (2.4 if plain else 1.8)), (x + .6, y + 2.2, z + (2.4 if plain else 1.8)), guard)
    # (point up when it's held at rest: it's laid along his arm by the pose)
    B('weapon', (x - .22, y + 2.1, z - w * 1.6), (x + .22, y + 2.1 + L, z + w * 1.6), 'steel', shift=False); B('weapon', (x - .3, y + 2.1, z - w * .4), (x + .3, y + 1.2 + L, z + w * .4), 'steel'); B('weapon', (x - .2, y + 2.0 + L, z - w * .8), (x + .2, y + 3.0 + L, z + w * .8), 'steel')


TEAL = ('#0e5662', '#16a0aa', '#6ae2dc', '#082e36')
def _em_more(c):
    cr = Image.new('RGBA', (64, 64), hexc(c['shirt'])); pic(cr, DROP, 32, 32, {'a': c['trim'], 'b': '#bfe8ee', 'c': c['gem']}, 8)
    return {'crest': cr, 'fur': strands((mix(c['fur'], '#000000', .35), mix(c['fur'], '#000000', .15), c['fur'], mix(c['fur'], '#ffffff', .2), mix(c['fur'], '#ffffff', .45)), 41), 'beard': locks(c['beard'], 31)}
EM = dict(pivots={'tab': (0, 12.0, -3.0), 'train': (0, 12.8, 3.9)}, parents={'tab': 'body', 'train': 'cape'}, shape=dict(sw=6.5, sd=3.2, ww=4.9, aw=3.9, lw=3.9, lx=2.4), stance=_em_stance, gait=dict(leg=.8, arm=.6, hop=.4, sway=.5), cuff='trim', brows=3, by=11, ey=15, eyes=dict(tall=7, w=12, iw=5), fur='#8a7a68', booty=6.6, seed=1, skin='#edc3a2', skin_dk='#cf9c7a', iris=TEAL, brow='#5a4434', hair=('#46301e', '#6b4a30', '#94765a'), gray='#c4bcb2', beard=('#5a4636', '#84705e', '#b8aea2'), lines=True, eye=5,
          fringe=lambda x: 7 - 3.2 * math.sin(math.pi * x / 36) + (1.5 if x > 27 else 0), shirt='#d8d2c0', coat='#6a86a0', coat2='#40607e', trim='#c8a860', pants='#4a4a52', boot='#4a3828', belt='#5a3e28', cape='#22344e', cape2='#182538', glove='#6a4a34', gem='#3ad0c8', gem2='#e0fffa', fx='#5ac8e0', fx2='#e8fcff', more=_em_more)
EMERSON = build('ek_', 1.04, EM, _emerson, {
    '_reg': dict(coat='#2e5f8e', coat2='#f0ead8', shirt='#ffffff', trim='#f0c040', cape='#8a1f34', cape2='#f4f0e6', pants='#f0ead8', boot='#2a2430', gem='#e0305a', gem2='#ffd0dc'),
    '_sea': dict(coat='#2a8a86', coat2='#1c5a64', shirt='#e8f8f0', trim='#e8e0c8', cape='#0f3c4a', cape2='#6ae0cc', pants='#20424a', gem='#ff9a7a', gem2='#fff0e0')},
    dict(coat='#e8e2f4', coat2='#b8a8e0', shirt='#ffffff', trim='#ffe28a', cape='#f4f0ff', cape2='#d0b8ff', pants='#8a80b0', boot='#5a4a7a', gem='#c08aff', gem2='#ffffff', hair=('#8a86a0', '#c8c4d8', '#f4f2fc'), beard=('#9a96b0', '#d0ccdc', '#f8f6ff'), brow='#8a86a0', fx='#c8a8ff', fx2='#ffffff'))


# ------------------------------------------------------------------------------------------------ KING AXEL
def leafbox(B, part, x, y, z, s, t, rot=None, flip=1): B(part, (x - s, y - s, z - .12), (x + s, y + s, z + .12), t, rot=rot, faces=('north', 'south'), full=True)
def _axel(R, B):
    # (the owner: "Axel doesn't look very kingly. Pls rework a bit (but no facial hair)") hair swept back in waves, a lock of it loose; to his collar behind
    B('head', (-4.8, 31.2, -3.4), (4.8, 33.6, 4.5), 'hair'); B('head', (-4.8, 25.6, 3.4), (4.8, 31.6, 4.9), 'hair'); B('head', (-3.8, 23.6, 3.8), (3.8, 26.0, 5.4), 'hair')
    for i in range(5): x = -4.0 + i * 2.0; B('head', (x - 1.15, 32.2, -4.5 + (i % 2) * .3), (x + 1.15, 34.4 + (i % 2) * .5, -.6), 'hair', rot=('x', 14, (x, 33, -3)))
    for m in (-1, 1): a, b = sorted((m * 4.5, m * 5.2)); B('head', (a, 26.6, -2.8), (b, 31.8, 4.4), 'hair'); a, b = sorted((m * 4.4, m * 5.1)); B('head', (a, 28.2, -4.2), (b, 32.2, -2.4), 'hair', rot=('z', m * 7, (m * 4.8, 32, -3)))
    B('head', (.6, 29.8, -4.75), (2.0, 33.0, -4.1), 'hair', rot=('z', 18, (1.6, 32.6, -4.4)))
    # the crown of the Autumn Kingdom: gold, a leaf at every point of it, red ones and amber, and the biggest over his brow
    y = 32.2
    for a, b, p, q in ((-5.35, 5.35, -5.2, -4.6), (-5.35, 5.35, 4.9, 5.4), (-5.5, -4.95, -5.1, 5.3), (4.95, 5.5, -5.1, 5.3)): B('head', (a, y, p), (b, y + 1.35, q), 'trim')
    for a, b, p, q in ((-5.45, 5.45, -5.3, -5.15), (-5.6, -5.45, -5.2, 5.4), (5.45, 5.6, -5.2, 5.4)): B('head', (a, y + .45, p), (b, y + .9, q), 'coat2')
    leafbox(B, 'head', 0, y + 3.1, -5.05, 2.1, 'leafg'); B('head', (-.6, y + .2, -5.55), (.6, y + 1.4, -5.2), 'gem', full=True)
    for x, t in ((-3.4, 'leafr'), (3.4, 'leafr')): leafbox(B, 'head', x, y + 2.5, -5.0, 1.5, t)
    for m in (-1, 1):
        for i, t in enumerate(('leafg', 'leafo', 'leafg')): z = -3 + i * 3.0; B('head', (m * 5.25 - .1, y + 1.0, z - 1.4), (m * 5.25 + .1, y + 3.8, z + 1.4), t, faces=('east', 'west'), full=True)
    for x, t in ((-3.0, 'leafo'), (0, 'leafg'), (3.0, 'leafo')): leafbox(B, 'head', x, y + 2.4, 5.15, 1.4, t)
    # a long coat of state, quilted, its leaf and its pumpkin worked in gold; a broad sash; a chain of office
    sw = 4.1; B('body', (-sw - .1, 12.9, -2.75), (sw + .1, 23.1, -2.3), 'front', uv={'north': [0, 0, 16, 16]}, faces=('north', 'up', 'down', 'east', 'west')); B('body', (-3.9, 11.2, -2.7), (3.9, 13.2, 2.7), 'scarf'); B('body', (-1.3, 11.0, -3.3), (1.3, 13.4, -2.6), 'trim'); B('body', (-.85, 11.5, -3.5), (.85, 12.9, -3.2), 'pump')
    for m in (-1, 1): a, b = sorted((m * .35, m * 4.4)); B('legr' if m > 0 else 'legl', (a, 4.4, -2.6), (b, 12.0, 2.9), 'coat', shift=False); B('legr' if m > 0 else 'legl', (a, 3.6, -2.75), (b, 4.8, 3.05), 'trim'); a, b = sorted((m * .3, m * .95)); B('legr' if m > 0 else 'legl', (a, 4.2, -2.85), (b, 11.6, -2.5), 'trim')
    for i in range(7): t = (i - 3) / 3; x = t * 3.4; B('body', (x - .55, 18.6 + abs(t) * 3.4 - .4, -3.15), (x + .55, 18.6 + abs(t) * 3.4 + .5, -2.75), 'trim')
    leafbox(B, 'body', 0, 17.2, -3.2, 1.5, 'leafg')
    # the mantle: deep red to the floor, lined in gold, a great collar of maple leaves over the shoulders of it
    k = ('leafr', 'leafo', 'leafy')
    B('cape', (-5.6, 13.0, 2.8), (5.6, 23.4, 3.7), 'cape', shift=False); B('train', (-6.8, 1.6, 3.0), (6.8, 13.2, 4.1), 'cape', shift=False); B('train', (-7.0, .6, 2.9), (7.0, 1.9, 4.3), 'trim'); B('cape', (-5.5, 13.0, 2.65), (5.5, 23.0, 2.8), 'lining'); B('train', (-6.6, 1.8, 2.8), (6.6, 13.2, 2.95), 'lining')
    for m in (-1, 1): a, b = sorted((m * 5.6, m * 6.6)); B('cape', (a, 13.0, .2), (b, 22.0, 3.6), 'cape', shift=False); B('train', (a, 2.0, 2.5), (b, 13.2, 3.6), 'cape', shift=False); a, b = sorted((m * 5.55, m * 6.75)); B('train', (a, 1.0, 2.4), (b, 2.2, 3.8), 'trim')
    for i in range(6): x = -5.8 + i * 2.32; leafbox(B, 'train', x, 3.9, 4.25, 1.25, k[i % 3])
    leafbox(B, 'cape', 0, 17.4, 3.95, 3.4, 'leafg')
    for t, (yy, rr, n) in enumerate(((23.6, 3.6, 10), (22.3, 5.2, 13), (20.8, 6.6, 15))):
        for i in range(n):
            a = math.radians(24 + (336 - 24) * i / (n - 1)); x, z = -rr * math.sin(a), -rr * .74 * math.cos(a); m = 1 if x > 0 else -1; B('body', (x - 1.5, yy - .1, z - 1.5), (x + 1.5, yy + .12, z + 1.5), k[(i + t) % 3], rot=('z', -m * (16 + t * 13) * min(1, abs(x) / 2.2), (x, yy, z)), faces=('up', 'down'), full=True)
    B('body', (-3.2, 23.0, 1.6), (3.2, 25.6, 3.4), 'coat2'); B('body', (-3.3, 25.3, 1.5), (3.3, 25.9, 3.5), 'trim'); [B('body', (min(m * 2.0, m * 3.3), 22.8, -2.6), (max(m * 2.0, m * 3.3), 25.2, 2.2), 'coat2') for m in (-1, 1)]
    for m in (-1, 1): L = 'legr' if m > 0 else 'legl'; x = R.PIVOT[L][0]; B(L, (x - 1.6, 6.4, -1.6), (x + 1.6, 7.6, 1.6), 'trim'); B(L, (x - 1.55, .5, -1.55), (x + 1.55, 6.6, 1.55), 'boot', shift=False); B(L, (x - 1.4, 0, -2.8), (x + 1.4, 1.4, 1.5), 'boot'); B(L, (x - 1.4, 6.0, -1.4), (x + 1.4, 12.6, 1.4), 'pants', shift=False); leafbox(B, L, x, 7.0, -1.85, .95, 'leafg')
    # the staff, a lit pumpkin lantern hung in its crook
    k = ('leafr', 'leafo', 'leafy'); x, y, z = R.PIVOT['weapon']; B('weapon', (x - .45, y - 12.6, z - .45), (x + .45, y + 13.4, z + .45), 'wood', shift=False); [B('weapon', (x - .62, y + d, z - .62), (x + .62, y + d + 1.0, z + .62), 'trim') for d in (-12.8, -2.2, 1.6, 12.2)]; B('weapon', (x - .4, y + 13.0, z - 3.0), (x + .4, y + 13.9, z + .5), 'wood'); B('weapon', (x - .4, y + 11.6, z - 3.4), (x + .4, y + 13.6, z - 2.7), 'wood')
    B('weapon', (x - .1, y + 10.4, z - 3.15), (x + .1, y + 11.7, z - 2.95), 'trim'); B('weapon', (x - 1.7, y + 7.4, z - 4.75), (x + 1.7, y + 10.4, z - 1.35), 'jack', light=9, uv={f: [0, 0, 16, 16] for f in ('north', 'south', 'east', 'west', 'up', 'down')}); B('weapon', (x - .3, y + 10.3, z - 3.4), (x + .3, y + 11.0, z - 2.7), 'stem')
    for i, (dy, a) in enumerate(((11.6, 20), (6.0, -30))): B('weapon', (x + .5, y + dy - 1.0, z - 1.0), (x + .7, y + dy + 1.0, z + 1.0), k[i], rot=('x', a, (x, y + dy, z)), faces=('east', 'west'), full=True)
    r = random.Random(3)
    for i in range(26): a = math.tau * i / 26; d = 8 + 3.4 * (i % 3) / 2; X, Z, Y = d * math.sin(a), d * math.cos(a), 1.2 + (i * 7 % 9); leafbox(B, 'fxa', X, Y, Z, 1.5, k[i % 3], rot=('y', r.uniform(-80, 80), (X, Y, Z)))
    B('fxb', (-2.6, 8.4, -17), (2.6, 13.0, -11.8), 'jack', light=10, uv={f: [0, 0, 16, 16] for f in ('north', 'south', 'east', 'west', 'up', 'down')}); B('fxb', (-.4, 12.9, -14.8), (.4, 14.2, -14), 'stem')
    for i in range(6): leafbox(B, 'fxb', -3 + i * 1.2, 9 + (i * 5 % 6), -10.5 + i * 1.1, 1.1, k[i % 3], rot=('y', i * 33 - 80 if i * 33 - 80 < 89 else 60, (-3 + i * 1.2, 9, -10.5 + i * 1.1)))


def _ax_more(c):
    a, b, y = c['leaf']
    def lf(col, v):
        im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = mix(col, '#000000', .3)
        pts = []
        for q in range(180):                                       # (a maple leaf: five lobes, and teeth on them)
            t = math.tau * q / 180; lobes = .56 + .30 * abs(math.cos(2.5 * (t - math.pi / 2))) ** .8 + .07 * math.cos(15 * t); down = 1 if math.sin(t) > -.55 else .62; pts.append((32 + 31 * lobes * down * math.cos(t), 30 - 31 * lobes * down * math.sin(t)))
        from PIL import ImageDraw; dr = ImageDraw.Draw(im); dr.polygon(pts, fill=hexc(col), outline=hexc(d)); dr.line([(32, 30), (32, 62)], fill=hexc(d), width=4)
        for t in (90, 30, 150, -15, 195): dr.line([(32, 34), (32 + 22 * math.cos(math.radians(t)), 34 - 22 * math.sin(math.radians(t)))], fill=hexc(v), width=2)
        im = im.resize((32, 32), Image.NEAREST).resize((64, 64), Image.NEAREST); return im
    o = c['pump']; pump = cells(lambda x, y_, r: mix(o, '#000000', .28) if x % 8 == 0 else mix(o, '#ffffff', .18) if x % 8 in (3, 4) else o, 21, 2)
    jack = pump.copy(); Y = '#fff2a0'
    for X, Y0 in ((14, 16), (38, 16)):
        for j in range(6):
            for i in range(12 - 2 * j): put(jack, X + j + i, Y0 + 10 - 2 * j, Y); put(jack, X + j + i, Y0 + 11 - 2 * j, Y)
    for i in range(36): h = 5 if 6 < i < 30 else 3; [put(jack, 14 + i, 40 + j + (2 if i in range(4, 32) else 0), Y) for j in range(h) if not (i % 9 in (3, 4, 5) and j < 3)]
    fr = cloth(c['coat'], 5); d = mix(c['coat'], '#000000', .22)
    for y_ in range(64):
        for x in range(64):
            if (x + y_) % 16 == 0 or (x - y_) % 16 == 0: put(fr, x, y_, d)
    pic(fr, LEAF, 45, 18, {'a': y, 'b': mix(y, '#000000', .35)}, 2); pic(fr, PUMP, 17, 19, {'o': c['pump'], 'd': mix(c['pump'], '#000000', .3), 's': mix(c['pump'], '#ffffff', .4), 'g': '#4a7a34'}, 2)
    for y_ in range(4, 62, 10): [put(fr, 31 + i, y_ + j, c['trim']) for i in (0, 1, 2) for j in (0, 1, 2)]
    for y_ in range(64): put(fr, 29, y_, d)
    for x in range(64): put(fr, x, 60, y); put(fr, x, 61, y if x % 4 < 2 else a)
    sc = cloth(c['scarf'], 23); [put(sc, x, y_, y) for x in range(64) for y_ in range(64) if y_ % 12 < 3]
    st = cloth(c['shirt'], 26); [put(st, x, y_, c['coat2']) for x in range(64) for y_ in range(64) if y_ % 8 < 4]
    return {'sock': st, 'leafcuff': cloth(b, 27), 'lining': cloth(c['trim'], 28), 'leafg': lf(c['trim'], '#fff6d0'), 'leafr': lf(a, mix(a, '#ffffff', .3)), 'leafo': lf(b, mix(b, '#ffffff', .35)), 'leafy': lf(y, mix(y, '#ffffff', .5)), 'pump': pump, 'jack': jack, 'stem': cloth('#4a7a34', 22), 'front': fr, 'scarf': sc}
def _ax_stance(P, limb, T, math):
    # upright, the staff planted beside him at arm's length, the other hand on his hip under the mantle: he's practiced this. Then somebody makes him laugh
    st = dict(armr=limb(1, 40, 24), forer=limb(1, 30, 0, 0), weapon=T(70), arml=limb(-1, -16, 30), forel=limb(-1, 62, 0, -62)); up = dict(legr=limb(1, 6, 5), legl=limb(-1, -3, 4))
    d = {'idle_a': P(**st, **up, head=T(-4, -6, 0), cape=T(3)), 'idle_b': P(**st, **up, head=T(-2, 18, 3), cape=T(4)), 'idle_c': P(_face='happy', **dict(st, arml=limb(-1, 60, 4), forel=limb(-1, 100, 0, 34)), **up, head=T(6, -8, 5), cape=T(4)),
         'happy': P(lift=1.0, _face='happy', armr=limb(1, 150, 22), forer=limb(1, 10), weapon=T(160), arml=limb(-1, 150, 30), forel=limb(-1, 10), legr=limb(1, 24, 6), legl=limb(-1, -14, 6), head=T(-10), cape=T(-8))}
    for i in range(4): a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; d[f'walk_{i}'] = P(lift=.4 * (i % 2), body=T(1, a * 4, 0), head=T(-2, -a * 3, 0), legr=limb(1, 30 * a), legl=limb(-1, -30 * a), armr=limb(1, 34 - 16 * a, 16), forer=limb(1, 36), weapon=T(70 - 16 * a), arml=limb(-1, 26 * a, 10), forel=limb(-1, 20), cape=T(14 + 6 * (i % 2)))
    return d
AX = dict(pivots={'train': (0, 13.1, 3.4)}, parents={'train': 'cape'}, shape=dict(sw=4.2, sd=2.3, ww=3.4, aw=2.7, lw=2.8, lx=1.8), stance=_ax_stance, legs=True, cuffy=16.0, seed=2, staff=True, skin='#e0a878', skin_dk='#c08050', iris=('#7a3406', '#d07a12', '#ffc850', '#3a1604'), brow='#7a3414', hair=('#6a2a10', '#a5481c', '#dc7a38'), blush='#cc7a50', freck='#c8703c', eyes=dict(tall=8, w=12, iw=6), ey=14, brows=3, by=9, nose='snub', smile='grin', agape=True, chin=False, marks=((4, 23), (7, 24), (10, 23), (13, 21), (22, 21), (25, 23), (28, 24), (31, 23), (17, 20), (19, 21)), mark='#b8703e',
          fringe=lambda x: 4.5 - 2.2 * math.sin(math.pi * x / 36) + (3.4 if x > 29 or x < 3 else 0), shirt='#f4e4c0', coat='#d8641e', coat2='#a62c1c', trim='#f0b83a', pants='#7a3a1e', boot='#4a2c1a', belt='#5a3018', cape='#8e1c16', cape2='#d8641e', glove='#8a5228', gem='#ffb83a', gem2='#fff4c0', fx='#f09028', fx2='#ffe890', cuff='coat2',
          leaf=('#c8301e', '#ec7a1e', '#f4c438'), pump='#f0801e', scarf='#c03420', more=_ax_more)
AXEL = build('au_', 0.98, AX, _axel, {
    '_frost': dict(coat='#8a6a5a', coat2='#5a4a4c', cape='#4a3a40', leaf=('#a08a86', '#d8c8b8', '#eef4f8'), pump='#e8dcc8', scarf='#6a8aa8', trim='#dfe8f0', hair=('#4a3a34', '#7a6054', '#b09a88'), fx='#bfe0f0', fx2='#ffffff'),
    '_green': dict(coat='#6a8a34', coat2='#3a5a24', cape='#2c4a1e', leaf=('#3f7a2a', '#7ab03a', '#c8d850'), pump='#8ab04a', scarf='#e8b03a', trim='#f0d060', fx='#8ac850', fx2='#f0ffc0')},
    dict(coat='#f4c83a', coat2='#fff2c8', cape='#fff6dc', leaf=('#ffd23a', '#ffe88a', '#fffbe8'), pump='#ffd84a', scarf='#ffffff', trim='#ffffff', pants='#c8a050', boot='#8a6a2a', hair=('#b88a2a', '#f0cc5a', '#fff2b0'), brow='#b88a2a', fx='#ffe060', fx2='#ffffff'))


# ------------------------------------------------------------------------------------------------ PRINCE ARISTOCRATUS
def _aristo(R, B):
    # swept up off his brow in a great wave, and the rest of it tied in a tail that lies over his left shoulder
    B('head', (-4.7, 30.8, -3.6), (4.7, 33.0, 4.3), 'hair'); B('head', (-4.7, 26.0, 3.5), (4.7, 31.2, 4.6), 'hair')
    for i, (y0, z0, d) in enumerate(((31.6, -5.0, 3.6), (33.0, -4.7, 4.6), (34.2, -4.0, 4.4), (35.0, -2.9, 3.4))): B('head', (-4.5 + i * .5, y0, z0), (4.5 - i * .25, y0 + 1.5, z0 + d), 'hair', rot=('x', -4 * i, (0, y0, z0)))
    for m in (-1, 1): a, b = sorted((m * 4.5, m * 4.95)); B('head', (a, 28.4, -2.0), (b, 31.4, 4.2), 'hair'); a, b = sorted((m * 4.5, m * 4.9)); B('head', (a, 26.4, -2.6), (b, 28.6, -1.2), 'hair')
    B('head', (-3.2, 25.4, 4.2), (.4, 27.4, 6.0), 'hair'); B('head', (-3.6, 25.0, 4.1), (-1.6, 26.0, 6.2), 'sash')
    for i, (x, y, z, w) in enumerate(((-3.4, 23.2, 4.4, 1.5), (-5.0, 21.2, 3.0, 1.45), (-5.6, 19.0, .6, 1.35), (-5.2, 16.8, -1.9, 1.2), (-4.6, 14.8, -3.0, .95), (-4.3, 13.2, -3.3, .6))): B('body', (x - w, y, z - w), (x + w, y + 2.5, z + w), 'hair', shift=(i * .13, .2))
    y = 31.4                                                                              # the heir's circlet: worn low, so the hair isn't disturbed
    for a, b, p, q in ((-4.95, 4.95, -4.6, -4.15), (-5.05, -4.75, -4.4, 4.7), (4.75, 5.05, -4.4, 4.7)): B('head', (a, y, p), (b, y + .7, q), 'trim')
    B('head', (-1.2, y - .5, -4.95), (1.2, y + 1.3, -4.45), 'trim'); B('head', (-.65, y - .2, -5.2), (.65, y + 1.0, -4.9), 'gem', full=True)
    # the court coat: nipped at the waist, frogged in gold, and all tails: they stand out behind him to his calves. A ruff. A waistcoat of wheat-ears
    B('body', (-2.0, 12.8, -2.55), (2.0, 22.4, -2.1), 'vest', uv={'north': [0, 0, 16, 16]}, faces=('north', 'up', 'down', 'east', 'west'))
    for m in (-1, 1):
        a, b = sorted((m * 1.7, m * 3.95)); B('body', (a, 16.6, -2.7), (b, 23.1, -2.0), 'coat'); a, b = sorted((m * 1.6, m * 3.2)); B('body', (a, 12.4, -2.6), (b, 16.8, -1.9), 'coat'); a, b = sorted((m * 1.5, m * 2.0)); B('body', (a, 12.4, -2.85), (b, 23.0, -2.4), 'trim')
        for i in range(5): yy = 13.4 + i * 1.95; a, b = sorted((m * 2.0, m * (3.0 if i < 2 else 3.7))); B('body', (a, yy, -2.85), (b, yy + .45, -2.55), 'trim')
        for q, (y0, y1, z0, z1, x1) in enumerate(((8.6, 12.6, .2, 3.4, 4.0), (5.0, 8.9, 1.4, 5.0, 4.6), (2.6, 5.3, 2.8, 6.4, 5.0))): a, b = sorted((m * (.5 + q * .5), m * x1)); B('cape', (a, y0, z0), (b, y1, z1), 'coat', shift=False)
        a, b = sorted((m * 1.4, m * 5.15)); B('cape', (a, 2.1, 2.6), (b, 3.0, 6.6), 'trim'); x = R.PIVOT['armr'][0] * m; A = 'armr' if m > 0 else 'arml'; F = 'forer' if m > 0 else 'forel'
        B(A, (x - 1.7, 20.0, -1.8), (x + 1.7, 23.5, 1.8), 'coat', shift=False); [B(A, (x - 1.78, 20.2, -1.5 + i * 1.2), (x + 1.78, 23.3, -1.1 + i * 1.2), 'sash') for i in range(3)]; B(A, (x - 1.45, 19.6, -1.5), (x + 1.45, 20.3, 1.5), 'trim')                 # (slashed and puffed at the shoulder)
        B(F, (x - 1.8, 13.2, -1.8), (x + 1.8, 14.3, 1.8), 'shirt'); B(F, (x - 1.5, 14.2, -1.5), (x + 1.5, 16.6, 1.5), 'coat2'); B(F, (x - 1.6, 16.3, -1.6), (x + 1.6, 16.9, 1.6), 'trim')
        L = 'legr' if m > 0 else 'legl'; x = R.PIVOT[L][0]; B(L, (x - 1.3, 6.0, -1.3), (x + 1.3, 12.6, 1.3), 'pants', shift=False); B(L, (x - 1.4, 6.0, -1.4), (x + 1.4, 6.8, 1.4), 'trim'); B(L, (x - 1.05, 1.0, -1.05), (x + 1.05, 6.2, 1.05), 'shirt', shift=False); B(L, (x - 1.2, 0, -2.6), (x + 1.2, 1.5, .4), 'boot'); B(L, (x - 1.0, 0, .6), (x + 1.0, 1.7, 1.7), 'coat2'); B(L, (x - .8, 1.2, -2.9), (x + .8, 2.4, -2.1), 'trim')            # (stockings, and heeled shoes with a buckle)
    for i in range(3): w = 3.9 - i * .35; B('body', (-w, 22.9 + i * .55, -w * .86), (w, 23.4 + i * .55, w * .86), 'shirt', rot=('y', i * 15, (0, 23, 0)))                                                          # the ruff
    B('body', (-.7, 21.0, -3.2), (.7, 22.6, -2.6), 'gem', full=True); B('body', (-.55, 12.6, -3.0), (.55, 24.0, -2.8), 'sash', rot=('z', 38, (0, 18, -3)))
    # the rapier: at his hip till it's wanted
    def rap(part, x, yy, z): B(part, (x - .35, yy - 1.4, z - .35), (x + .35, yy + 1.2, z + .35), 'belt'); B(part, (x - .6, yy - 2.1, z - .6), (x + .6, yy - 1.3, z + .6), 'trim'); B(part, (x - 1.3, yy + 1.0, z - 1.3), (x + 1.3, yy + 1.5, z + 1.3), 'trim'); [B(part, (x + q * 1.1 - .14, yy - 1.4, z - .9), (x + q * 1.1 + .14, yy + 1.3, z + .9), 'trim') for q in (-1, 1)]; B(part, (x - .2, yy + 1.4, z - .45), (x + .2, yy + 13.4, z + .45), 'steel', shift=False)
    x, yy, z = R.PIVOT['weapon']; rap('weapon', x, yy, z); rap('hip', *R.PIVOT['hip'])
    # and a glass, with something in it
    x, yy, z = R.PIVOT['glass']; B('glass', (x - .18, yy - .2, z - .18), (x + .18, yy + 2.0, z + .18), 'glassy'); B('glass', (x - .8, yy - .5, z - .8), (x + .8, yy - .2, z + .8), 'glassy'); B('glass', (x - .95, yy + 1.9, z - .95), (x + .95, yy + 4.0, z + .95), 'glassy'); B('glass', (x - .8, yy + 2.1, z - .8), (x + .8, yy + 3.2, z + .8), 'wine')
    ring_fx(R, 10, 9, lambda i, X, Z, a: (B('fxa', (X - .8, 1 + i % 2, Z - .1), (X + .8, 5 + i % 3, Z + .1), 'paper', rot=('y', -math.degrees(a), (X, 3, Z)), faces=('north', 'south'), full=True), B('fxa', (X * .7 - .35, .2, Z * .7 - .35), (X * .7 + .35, .9, Z * .7 + .35), 'glow', light=11)))
    B('fxb', (-2.6, 7.6, -14.2), (2.6, 14.4, -14.0), 'paper', faces=('north', 'south'), full=True, light=6); B('fxb', (-3.0, 14.2, -14.6), (3.0, 15.2, -13.6), 'trim'); B('fxb', (-3.0, 6.8, -14.6), (3.0, 7.8, -13.6), 'trim'); B('fxb', (-.8, 7.8, -14.5), (.8, 9.2, -14.2), 'gem', full=True)


def _ar_more(c):
    v = cloth(c['shirt'], 33); [pic(v, WHEAT, x, y, {'a': c['trim'], 'b': mix(c['trim'], '#000000', .3)}, 1) for x in range(6, 64, 13) for y in range(5, 64, 14)]
    for y in range(4, 64, 11): [put(v, 31 + i, y + j, c['trim']) for i in (0, 1, 2) for j in (0, 1, 2)]
    p = soft('#f4e8c8', '#fff8e4', '#dccca0', 34, .2); [put(p, x, y, '#7a5a3a') for y in range(12, 46, 5) for x in range(8, 56 - (y * 7 % 13)) if (x * 5 + y) % 9]; pic(p, WHEAT, 32, 52, {'a': c['coat'], 'b': c['coat']}, 1)
    return {'glassy': soft('#e8f4fa', '#ffffff', '#c8dce8', 36, .2, 110), 'wine': soft(c.get('wine', '#8a1030'), '#b82a4a', '#5a0818', 37, .2), 'vest': v, 'paper': p, 'sash': cloth(c['sash'], 35)}
def _ar_stance(P, limb, T, math):
    # a glass held up by his chest, the other hand behind him; chin up
    g = dict(arml=limb(-1, 34, 12), forel=limb(-1, 96, 0, 24), glass=T(-128), armr=limb(1, -26, 12), forer=limb(1, 46, 0, 60)); no = ('weapon',)
    d = {'idle_a': P(**g, _hide=no, head=T(-7, 10, 0), legr=limb(1, 10, 3), legl=limb(-1, -2, 2), cape=T(4)), 'idle_b': P(**dict(g, arml=limb(-1, 58, 8), forel=limb(-1, 118, 0, 30), glass=T(-150)), _hide=no, _face='blink', head=T(-12, 6, 0), legr=limb(1, 10, 3), cape=T(4)), 'idle_c': P(**g, _hide=no, head=T(-4, -26, 6), legr=limb(1, 10, 3), cape=T(4)),
         'happy': P(_face='happy', arml=limb(-1, 150, 10), forel=limb(-1, 14), glass=T(-164), armr=limb(1, 26, 6), forer=limb(1, 90, 0, 40), _hide=no, head=T(-10, 0, 4), cape=T(6)), 'jump': P(lift=1.2, **g, _hide=no, legr=limb(1, 26), legl=limb(-1, -10), cape=T(-10))}
    for i in range(4): a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; d[f'walk_{i}'] = P(lift=.2 * (i % 2), body=T(-3, a * 4, 0), head=T(-5), legr=limb(1, 24 * a), legl=limb(-1, -24 * a), arml=limb(-1, 10 * a + 26, 10), forel=limb(-1, 96, 0, 24), glass=T(-120 - 10 * a), armr=limb(1, -26, 12), forer=limb(1, 46, 0, 60), _hide=no, cape=T(10 + 6 * (i % 2)))
    return d
# (6.2, the owner: "You can't really tell Democratus and Aristocratus are brothers.. Furthermore... Aristocratus's head is huge compared to his body": the same brown skin, mint-white hair, black brows and violet eyes; and a head that's his size)
AR = dict(headk=.78, shape=dict(sw=4.1, sd=2.1, ww=2.7, aw=2.5, lw=2.6, lx=1.5), stance=_ar_stance, legs=True, pivots={'cape': (0, 12.4, 1.4), 'hip': (-3.6, 12.6, -2.2), 'glass': (-4.35, 13.4, -.6)}, parents={'hip': 'body', 'glass': 'forel'}, brows=1, by=9, ey=14, lid=2, nose='long', cheek=True, marks=((29, 25), (30, 25)), mark='#5a3428', eyes=dict(tall=7, w=13, iw=5), seed=3, skin='#d49868', skin_dk='#ac7450', iris=('#4c2a80', '#8a5ac0', '#c8a8f2', '#1c0a2c'), brow='#14100e', hair=('#93c4b6', '#cdeee4', '#f0fcf8'), smile='sly', eye=5, wine='#8a1030', **{'raise': True},
          fringe=lambda x: 4 - 2.4 * math.sin(math.pi * x / 36), shirt='#faf4ea', coat='#34409a', coat2='#4a2478', trim='#e8b840', pants='#ece8f4', boot='#1c1a2e', belt='#3a1c60', cape='#3a1c62', cape2='#8a9ae8', glove='#f0ecf8', gem='#7a4ae8', gem2='#e0d8ff', sash='#b49af0', fx='#e8b840', fx2='#fff4c8', more=_ar_more)
ARISTO = build('hr_', 1.0, AR, _aristo, {
    '_navy': dict(coat='#6a2a8e', coat2='#3e1658', cape='#1c2c68', cape2='#6a8ae0', belt='#3e1658', sash='#8ab0f4', gem='#4a8aff', gem2='#e0f0ff'),
    '_vine': dict(coat='#2e5a3c', coat2='#1c3a28', cape='#1c3a28', belt='#1c3a28', sash='#8a3a6a', gem='#8a3ad0', gem2='#f0d8ff', trim='#d8c070')},
    dict(coat='#1a1a24', coat2='#0e0e16', cape='#0e0e16', cape2='#ff5a8a', trim='#ff8ab0', belt='#0e0e16', pants='#2a2a38', shirt='#ffe4ee', glove='#ffe4ee', sash='#ff5a8a', gem='#ff3a7a', gem2='#ffffff', hair=('#c88aa0', '#f4c0d2', '#fff0f6'), brow='#2a1420', fx='#ff7aa8', fx2='#ffffff'))
