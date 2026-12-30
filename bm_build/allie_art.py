"""5.7: ALLIE AVENGER, from the owner's own drawing of her: brown hair in two buns, a pink bow, a star at one ear; a pale pink tunic with rainbow shoulders, white fluff at the cuffs and the hem, orchid down the front of it and out over her hips in two
points, a heart in silver at her collar; black bike shorts, and enormous orchid boots. "Very goofy and clumsy fantasy based superhero." Built on the gents' frame (gents_art.build), a slighter one; her face is the family's (royal_face). Her boots come off
(shoes_art: LEGS 'al'), so there's nothing under them but her. Prefix al_."""
import math, random
from PIL import Image
import royal_face as RF
import gents_art as GA
from fol5_kit import hexc, mix, limb, T, soft, lit, metal, glow, put, ball
from gents_art import cloth, locks

RAINBOW = ('#e8362e', '#ff9a2a', '#ffe23a', '#3ac84a', '#2a7af0', '#b43ae8')


def face(kind, c):
    """hers (the owner: "her facial expressions could definitely be a bit more cutesy!"): enormous sparkling eyes, rosy cheeks, a cat's mouth when she's idle, a wink and a beam when she's pleased, >_< when she's hurt, and puffed cheeks when she's had enough"""
    im = Image.new('RGBA', (64, 64), hexc(c['skin'])); sk = c['skin_dk']; ink, red, pink, tooth = '#7a2a2a', '#c2464e', '#f58a94', '#fffaf6'
    for y in range(8):
        for x in range(36): put(im, x, y, sk)
    row = lambda y, x0, x1, col: [put(im, x, y, col) for x in range(x0, x1)]
    if kind == 'hurt':
        for cx, m in ((9, 1), (27, -1)):
            for k in range(5):
                for d in (0, 1): put(im, cx - m * (4 - k * 2) + d, 13 + k, '#3a1a14'); put(im, cx - m * (4 - k * 2) + d, 22 - k, '#3a1a14')
        for x, y in ((3, 21), (3, 22), (4, 22), (3, 23), (4, 23)): put(im, x, y, '#8ad0ff')
    else:
        RF._eye(im, 9, 11, c['iris'], False, None if kind in ('happy', 'pout', 'shout') else kind, h=14); RF._eye(im, 27, 11, c['iris'], True, 'blink' if kind == 'happy' else None if kind in ('pout', 'shout') else kind, h=14)
        for cx in ((9,) if kind == 'happy' else () if kind == 'blink' else (9, 27)):               # (the lid, rounded down at the ends: a straight one looks cross)
            xs = [x for x in range(36) if abs(x - cx) < 9 and sum(im.getpixel((x, 10))[:3]) < 200 or abs(x - cx) < 9 and sum(im.getpixel((x, 11))[:3]) < 200]
            if xs:
                for x in (min(xs), min(xs) + 1, max(xs) - 1, max(xs)): put(im, x, 10, c['skin']); put(im, x, 9, c['skin'])
                for x in (min(xs), max(xs)): put(im, x, 11, c['skin']); put(im, x, 12, '#3a1a14')
        if kind != 'blink':
            for cx in ((9,) if kind == 'happy' else (9, 27)):                                       # (one more light in each, and one low down: they're very shiny)
                for x, y in ((cx - 3, 14), (cx - 2, 14), (cx - 3, 15), (cx - 2, 15), (cx + 2, 21), (cx + 1, 22), (cx - 2, 13)): put(im, x, y, '#ffffff')
        if kind == 'shout':                                                                     # (stars in them)
            for cx in (9, 27):
                for x, y in ((0, -2), (-2, 0), (-1, 0), (0, -1), (0, 0), (1, 0), (2, 0), (0, 1), (-1, 2), (1, 2)): put(im, cx + x, 17 + y, '#fff2a0')
    if kind not in ('hurt', 'blink'):                                                            # (6.2, the owner: "widen Allie's eyes just a bit": two texels to each)
        for cx in ((9,) if kind == 'happy' else (9, 27)): q = im.crop((cx - 6, 9, cx + 7, 27)).resize((15, 18), Image.NEAREST); im.paste(q, (cx - 7, 9))
    by = {'pout': 9, 'shout': 7, 'happy': 7, 'hurt': 8}.get(kind, 8)
    for cx, m in ((9, 1), (27, -1)):                                                            # (thin, short, high)
        for k in range(5): put(im, cx + m * (k - 2), by + (0 if 0 < k < 4 else 1) + ((k // 2) if kind == 'pout' else -(k // 2) + 1 if kind == 'hurt' else 0), c['brow'])
    for cx in (4, 31):
        for x in range(cx - 3, cx + 4):
            for y in range(24, 28): (x in (cx - 3, cx + 3) and y in (24, 27)) or put(im, x, y, '#ffa4ac' if y != 25 else '#ff94a0')
        put(im, cx - 1, 25, '#ffd8dc'); put(im, cx + 1, 25, '#ffd8dc')
    put(im, 17, 22, sk); put(im, 18, 22, sk)
    if kind is None:                                                                            # (a small "w" of a mouth, and one snaggle tooth)
        for x, y in ((12, 25), (13, 26), (14, 27), (15, 27), (16, 27), (17, 26), (18, 26), (19, 27), (20, 27), (21, 27), (22, 26), (23, 25)): put(im, x, y, ink)
        row(28, 15, 21, red); row(29, 16, 20, pink); put(im, 20, 28, tooth); row(30, 16, 20, ink); put(im, 14, 28, ink); put(im, 21, 28, ink); put(im, 15, 29, ink); put(im, 20, 29, ink)
    elif kind == 'happy':                                                                       # (as wide as it goes)
        row(25, 13, 23, ink); row(26, 14, 22, tooth); row(27, 14, 22, red); row(28, 15, 21, pink); row(29, 16, 20, ink)          # (6.2: "make her big toothed grin just a bit smaller")
        for x, y in ((13, 26), (22, 26), (14, 27), (21, 27), (15, 28), (20, 28), (12, 24), (23, 24)): put(im, x, y, ink)
    elif kind == 'shout':
        row(24, 14, 22, ink); row(25, 14, 22, red); row(26, 13, 23, red); row(27, 13, 23, red); row(28, 14, 22, pink); row(29, 15, 21, pink); row(30, 15, 21, ink); put(im, 14, 25, tooth); put(im, 14, 26, tooth); put(im, 21, 25, tooth); put(im, 21, 26, tooth)
        for x, y in ((13, 25), (22, 25), (12, 26), (23, 26), (12, 27), (23, 27), (13, 28), (22, 28), (14, 29), (21, 29)): put(im, x, y, ink)
    elif kind == 'hurt':
        for x in range(12, 24): put(im, x, 27 + (x // 2 % 2), ink); put(im, x, 28 + (x // 2 % 2), ink)
    elif kind == 'pout':
        for x, y in ((15, 28), (16, 27), (17, 27), (18, 27), (19, 27), (20, 28)): put(im, x, y, ink)
        for cx, m in ((8, -1), (27, 1)): [put(im, cx + m * 2, y, sk) for y in (28, 29, 30)]; put(im, cx + m, 31, sk); put(im, cx, 31, sk)
    else:
        for x, y in ((14, 26), (15, 27), (16, 27), (17, 26), (18, 26), (19, 27), (20, 27), (21, 26)): put(im, x, y, ink)
    hd, hm, hl = c['hair']                                                                      # (a choppy fringe, parted, longest at the sides)
    for x in range(36):
        e = 8.6 - 3.0 * math.sin(math.pi * min(1, x / 24)) + (3.5 if x < 4 else 0) + (4.5 if x > 32 else 0) + (x * 5 % 4) * .7 - (2.6 if 20 < x < 27 else 0)
        for y in range(int(max(0, e))): put(im, x, y, hd if y >= e - 1 else (hm, hl, hm, hd, hm)[(x + y // 2) % 5])
    return im


def _more(c):
    f = Image.new('RGBA', (64, 64))
    for y in range(64):
        for x in range(64): put(f, x, y, RAINBOW[min(5, x * 6 // 64)] if x % 11 else mix(RAINBOW[min(5, x * 6 // 64)], '#000000', .18))
    fur = soft('#f6f6fa', '#ffffff', '#c8c8d4', 31, .3); r = random.Random(8)
    for _ in range(90): x, y = r.randrange(64), r.randrange(64); put(fur, x, y, '#d8d8e2'); put(fur, (x + 1) % 64, y, '#ffffff')
    star = lambda a, b: glow((b, a, mix(a, '#000000', .2)), 21)
    return {'rain': f, 'fur': fur, 'shorts': cloth(c['shorts'], 33), 'band': cloth(mix(c['shorts'], '#ffffff', .25), 34), 'boot2': cloth(c['boot2'], 35), 'bow': cloth(c['bow'], 36), 'bow2': cloth(mix(c['bow'], '#000000', .3), 37), 'star': cloth('#ffd42a', 21), 'heart': soft(c['heart'], mix(c['heart'], '#ffffff', .35), mix(c['heart'], '#000000', .15), 22, .22), 'white': cloth('#fbf7ff', 38)}


def star(B, p, x, y, z, r, t='star', light=12):
    """five points: a small middle, and each arm in two steps, narrowing"""
    B(p, (x - r * .42, y - r * .42, z - .3), (x + r * .42, y + r * .42, z + .3), t, light=light, full=True)
    for i in range(5):
        a = -72 * i; a = a + 360 if a < -180 else a; q = dict(rot=('z', a, (x, y, z)), light=light, full=True); B(p, (x - r * .3, y, z - .28 - i * .004), (x + r * .3, y + r * .7, z + .28 + i * .004), t, **q); B(p, (x - r * .13, y, z - .26 - i * .004), (x + r * .13, y + r, z + .26 + i * .004), t, **q)


def heart(B, p, x, y, z, k, t='heart', light=10, d=.4):
    for dx, dy, w, h in ((-.5, .35, .52, .45), (.5, .35, .52, .45), (0, -.05, .8, .42), (0, -.45, .5, .3), (0, -.8, .22, .22)): B(p, (x + (dx - w) * k, y + (dy - h) * k, z - d), (x + (dx + w) * k, y + (dy + h) * k, z + d), t, light=light, full=True)


def _allie(R, B):
    # hair: a bob, flicked out at the ends; two big buns with ties, and the bow between them
    B('head', (-4.8, 31.0, -4.2), (4.8, 33.3, 4.5), 'hair'); B('head', (-4.8, 24.6, 3.2), (4.8, 31.4, 4.9), 'hair')
    for m in (-1, 1):
        a, b = sorted((m * 4.45, m * 5.25)); B('head', (a, 24.0, -2.4), (b, 31.8, 4.4), 'hair'); a, b = sorted((m * 4.4, m * 5.2)); B('head', (a, 25.8, -4.25), (b, 31.8, -2.2), 'hair', rot=('z', m * 5, (m * 4.8, 31, -3)))
        a, b = sorted((m * 4.6, m * 6.4)); B('head', (a, 23.0, -1.2), (b, 24.6, 1.2), 'hair', rot=('z', -m * 24, (m * 4.8, 24.4, 0))); B('head', (a, 23.3, 2.0), (b, 24.9, 4.4), 'hair', rot=('z', -m * 18, (m * 4.8, 24.4, 3)))
        cx = m * 4.5; B('head', (cx - 1.1, 32.4, -.4), (cx + 1.1, 34.0, 1.8), 'bow', rot=('z', -m * 28, (cx, 33, .7)))
        for a in (0, 45): B('head', (cx + m * 1.0 - 2.1, 33.6, -1.4), (cx + m * 1.0 + 2.1, 37.6, 2.8), 'hair', rot=('y', a, (cx + m * 1.0, 35.6, .7)))
        B('head', (cx + m * 1.0 - 1.6, 33.0, -.9), (cx + m * 1.0 + 1.6, 38.2, 2.3), 'hair')
    B('head', (-3.4, 23.4, 3.4), (3.4, 25.0, 5.0), 'hair', rot=('x', -14, (0, 25, 4)))
    B('head', (-.8, 33.2, -2.6), (.8, 34.8, -1.0), 'bow')
    for m in (-1, 1): a, b = sorted((m * .7, m * 2.9)); B('head', (a, 32.9, -2.5), (b, 35.5, -1.1), 'bow', rot=('z', m * 20, (m * .7, 34, -1.8))); a, b = sorted((m * 1.0, m * 2.7)); B('head', (a, 33.5, -2.56), (b, 34.6, -1.04), 'bow2', rot=('z', m * 20, (m * .7, 34, -1.8)))
    star(B, 'head', 5.1, 25.4, -.2, 1.0)
    # the tunic: orchid down the middle, edged white, out over the hips in two points; the heart, in silver, with its ribbon
    B('body', (-.9, 13.0, -2.3), (.9, 21.4, -1.95), 'coat2'); [B('body', (m * .9 - .16, 13.4, -2.36), (m * .9 + .16, 21.2, -1.95), 'white') for m in (-1, 1)]
    B('body', (-3.35, 11.4, -2.25), (3.35, 13.6, 2.1), 'coat2')
    for m in (-1, 1): a, b = sorted((m * 2.6, m * 4.3)); B('body', (a, 12.9, -1.9), (b, 14.5, 1.7), 'coat2', rot=('z', m * 34, (m * 3.2, 13, 0))); a, b = sorted((m * 3.6, m * 4.5)); B('body', (a, 14.2, -1.2), (b, 15.8, 1.0), 'coat2', rot=('z', m * 16, (m * 3.8, 14, 0)))
    for m in (-1, 1): a, b = sorted((m * .3, m * 1.7)); B('body', (a, 18.0, -2.62), (b, 20.4, -2.3), 'bow', rot=('z', m * 18, (0, 20.5, -2.5)))
    heart(B, 'body', 0, 20.9, -2.62, 1.75, 'trim', 0, .3); heart(B, 'body', 0, 20.95, -2.95, 1.25, 'heart', 12, .25)
    # rainbow across both shoulders
    for i, _ in enumerate(RAINBOW):
        for m in (-1, 1): x0 = m * (1.7 + i * .36); a, b = sorted((x0, x0 + m * .4)); u = i * 16 / 6 + .8; B('body', (a, 21.6 - i * .10, -2.35), (b, 23.35 - i * .10, 2.25), 'rain', uv={f: [u, 0, u + .8, 8] for f in ('north', 'south', 'up', 'down', 'east', 'west')}, faces=('north', 'south', 'up', 'east', 'west'))
    # the skirt, a panel to each leg (so that it sits when she does), and its fluff; shorts; boots
    for m in (-1, 1):
        L = 'legr' if m > 0 else 'legl'; x = R.PIVOT[L][0]; a, b = sorted((m * .05, m * 4.15)); B(L, (a, 8.4, -2.7), (b, 12.3, 2.6), 'coat', shift=False); a2, b2 = sorted((m * 1.6, m * 2.5)); B(L, (a2, 8.5, -2.82), (b2, 12.3, 2.72), 'coat2'); a, b = sorted((m * .0, m * 4.35)); B(L, (a, 7.6, -2.95), (b, 8.8, 2.85), 'fur')
        B(L, (x - 1.3, 6.9, -1.3), (x + 1.3, 12.4, 1.3), 'shorts', shift=False); B(L, (x - 1.4, 6.6, -1.4), (x + 1.4, 7.3, 1.4), 'band'); B(L, (x - 1.0, 4.4, -1.0), (x + 1.0, 7.0, 1.0), 'skin')
        B(L, (x - 1.45, .5, -1.45), (x + 1.45, 5.0, 1.45), 'boot', shift=False); B(L, (x - 1.75, 4.4, -1.7), (x + 1.75, 5.5, 1.7), 'boot'); [B(L, (x + s * 1.7 - .35, 5.2, -1.6), (x + s * 1.7 + .35, 6.2, 1.6), 'boot') for s in (-1, 1)]
        B(L, (x - 1.7, .3, -3.6), (x + 1.7, 2.9, 1.6), 'boot', shift=False); B(L, (x - 1.3, .4, -4.2), (x + 1.3, 2.4, -3.4), 'boot'); B(L, (x - 1.8, 0, -4.1), (x + 1.8, .5, 1.75), 'boot2')
    for A, F, m in (('armr', 'forer', 1), ('arml', 'forel', -1)):
        x = R.PIVOT[A][0]; B(A, (x - 1.25, 20.4, -1.25), (x + 1.25, 23.1, 1.25), 'coat', shift=False); B(A, (x - 1.75, 19.2, -1.75), (x + 1.75, 21.0, 1.75), 'fur'); B(A, (x - 1.55, 18.8, -1.55), (x + 1.55, 21.4, 1.55), 'fur')
    # what it looks like when it works: a ring of stars (round where she's landed), and a heart on a rainbow
    for i in range(10): a = math.tau * i / 10; star(B, 'fxa', 11 * math.sin(a), 2.0 + 2.6 * (i % 2), 11 * math.cos(a), 1.7)
    heart(B, 'fxb', 0, 21.4, -20.5, 3.4, 'heart', 15, .8)
    for i, _ in enumerate(RAINBOW): u = i * 16 / 6 + .8; B('fxb', (-1.5 + i * .5, 20.8, -19.5), (-1.0 + i * .5, 21.5, -3.2), 'rain', uv={f: [u, 0, u + .8, 15] for f in ('north', 'south', 'up', 'down', 'east', 'west')}, light=14)


def _stance(P, limb, T, math):
    # fists on hips, chest out, one toe turned in. She means it. Then she loses her balance
    st = dict(armr=limb(1, -16, 46), forer=limb(1, 26, -92), arml=limb(-1, -16, 46), forel=limb(-1, 26, -92)); d = {
        'idle_a': P(**st, legr=limb(1, 4, 9), legl=limb(-1, 4, 9), head=T(-6)), 'idle_b': P(_face='happy', **dict(st, arml=limb(-1, 128, 26), forel=limb(-1, 74, 0, 26)), legr=limb(1, 2, 7), legl=limb(-1, 16, 3), body=T(0, 0, -4), head=T(-2, 0, -10)),
        'idle_c': P(_face='hurt', armr=limb(1, 40, 84), forer=limb(1, 10), arml=limb(-1, -20, 96), forel=limb(-1, 10), body=T(6, 0, 13), head=T(0, 0, -12), legr=limb(1, 0, 2), legl=limb(-1, 40, 20)),
        'happy': P(_face='happy', lift=1.6, armr=limb(1, 160, 20), forer=limb(1, 10), arml=limb(-1, -16, 46), forel=limb(-1, 26, -92), legr=limb(1, 0, 8), legl=limb(-1, 60, 4), head=T(-10)),
        # in flight: one fist out. And how that ends
        'slam_up': P(_face='happy', lift=7, body=T(72), head=T(-50), armr=limb(1, 172, 4), forer=limb(1, 4), arml=limb(-1, -20, 14), forel=limb(-1, 10), legr=limb(1, -70, 4), legl=limb(-1, -50, 4)), 'slam': P(_face='hurt', _show=('fxa',), body=T(84), head=T(-14, 24, 0), armr=limb(1, 176, 30), forer=limb(1, 6), arml=limb(-1, 176, 44), forel=limb(-1, 6), legr=limb(1, -76, 10), legl=limb(-1, -40, 8)),
        'swing_up': P(_face='pout', body=T(-6, -40), head=T(0, 34), armr=limb(1, -50, 24), forer=limb(1, 100), arml=limb(-1, 60, 20), forel=limb(-1, 60), legr=limb(1, -24, 5), legl=limb(-1, 26, 5)), 'swing': P(_face='shout', body=T(22, 54), head=T(-10, -34), armr=limb(1, 100, -14), forer=limb(1, 4), arml=limb(-1, -50, 40), forel=limb(-1, 60), legr=limb(1, 40, 6), legl=limb(-1, -40, 6)),
        'cast_up': P(_face='pout', body=T(-14), head=T(6), armr=limb(1, 60, 30), forer=limb(1, 100, 0, 40), arml=limb(-1, 60, 30), forel=limb(-1, 100, 0, 40), legr=limb(1, 10, 6), legl=limb(-1, -8, 6)), 'cast': P(_face='happy', _show=('fxb',), body=T(-5), head=T(4), armr=limb(1, 30, 66), forer=limb(1, 96, 0, 0), arml=limb(-1, 30, 66), forel=limb(-1, 96, 0, 0), legr=limb(1, 22, 8), legl=limb(-1, -22, 8)),
        'great_up': P(_face='blink', lift=2, body=T(-6, 180), head=T(-10), armr=limb(1, 20, 90), forer=limb(1, 6), arml=limb(-1, 20, 90), forel=limb(-1, 6), legr=limb(1, 0, 4), legl=limb(-1, 50, 4)), 'great': P(_face='happy', _show=('fxa', 'fxb'), lift=.5, body=T(-3), head=T(-6), armr=limb(1, 150, 34), forer=limb(1, 6), arml=limb(-1, 150, 34), forel=limb(-1, 6), legr=limb(1, 16, 14), legl=limb(-1, 16, 14))}
    # (6.2, the owner: "She can fly. She also does the goofy anime run with her arms behind her")
    d['jump'] = P(_face='happy', lift=2.4, body=T(58), head=T(-44), armr=limb(1, 168, 6), forer=limb(1, 4), arml=limb(-1, -24, 14), forel=limb(-1, 8), legr=limb(1, -58, 3), legl=limb(-1, -40, 4))
    for i in range(4): a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; d[f'run_{i}'] = P(lift=.7 * (i % 2), _face='happy', body=T(36, a * 3, 0), head=T(-30, 0, a * 3), legr=limb(1, 52 * a), legl=limb(-1, -52 * a), armr=limb(1, -94, 14), forer=limb(1, -4), arml=limb(-1, -94, 14), forel=limb(-1, -4))
    return d


AL = dict(mitt=1.16, pivots={'fxb': (0, 20.9, -3.0)}, parents={'fxb': 'body'}, shape=dict(sw=3.55, sd=2.0, ww=2.95, aw=2.3, lw=2.4, lx=1.75), stance=_stance, legs=True, staff=True, seed=5, sleeve='skin', facefn=face, skin='#ecd0b8', skin_dk='#c8a288', iris=('#4a2c12', '#8a5a2c', '#d09a5a', '#2a1608'), brow='#4a2c18', hair=('#3a2010', '#5a3418', '#8a5a30'), brows=1, by=9, blush=None,
          fringe=lambda x: 0, shirt='#fbf7ff', coat='#fbd8fb', coat2='#e07ae0', trim='#c8ccd8', pants='#3a3a40', boot='#e884e4', boot2='#f4b8f2', belt='#e07ae0', cape='#e07ae0', cape2='#e07ae0', glove='#ffc6dc', gem='#ff3a6a', gem2='#ffc0d0', heart='#ee2a5a', bow='#ff4a90', shorts='#3a3a40', fx='#ff8ad8', fx2='#fff0fc', more=_more)
ALLIE = GA.build('al_', .9, AL, _allie, {
    '_night': dict(coat='#2c3a78', coat2='#f0c840', boot='#f0c840', boot2='#fff0b0', bow='#5ac8ff', shorts='#1a1e3a', belt='#f0c840', heart='#5ae0ff', glove='#c8dcff'), '_leaf': dict(coat='#d8f4c8', coat2='#3aa85a', boot='#3aa85a', boot2='#a8e8b0', bow='#ff9a3a', shorts='#4a3a2a', belt='#3aa85a', heart='#ff9a2a')},
    dict(coat='#ffffff', coat2='#ffd45a', boot='#ffd45a', boot2='#fff4c8', bow='#8ad8ff', shorts='#e8ecf8', belt='#ffd45a', heart='#7ae0ff', hair=('#8a6a9a', '#c8a0e0', '#f4d8ff'), brow='#8a6a9a', iris=('#2a5a8a', '#4aa0e0', '#b0e4ff', '#12283a')))
