"""6.5: VIVIENNE VAULT. The owner: "someone like Emma, but who is greedy for money and power", "Vivienne would work well as a Steampunk, egomaniac. Born poor (unlike Emma) but strived for money/power/influence, gained it, and became obsessed and greedy", "Make her cutesy but with a mean/deadly side". gents_art's frame, all her own:
Emma's own size and build, on purpose (she had it measured); plum velvet and brass. A little top hat, tipped, with goggles round it and a cog; copper-rose hair in two great ringlets, each a coil; big magenta eyes with a coin for a shine, a beauty mark, a small sweet smile with a fang in it; a corset with a clock's heart ticking in a window of it (the "core" of
her: it runs on coins); a bustle skirt in tiers, a brass key in her back; striped stockings, button boots with cogs at the heel; and a parasol, plum and gold, with eight blades in it. One copper coin on a string round her neck, worn smooth. Prefix vv_. '_brass', '_emerald' looks; '_sh': rose gold and ivory."""
import math, random
from PIL import Image
from fol5_kit import hexc, mix, limb, T, soft, lit, metal, glow, put
import gents_art as GA
import royal_face as RF
from gents_art import cloth, locks


# (the owner: "Vivienne still doesn't capture the charm that Emma's face does. I want that same charm, but with menace and hatred mixed in": Emma's own plan, dot for dot - round lashes, one great gleam, a light low in the eye, a soft round blush, the smallest mouth -
#  and what's wrong with it: lids that come down toward the middle, a pupil like the slot for a coin, gold at the bottom where the money goes, and one tooth)
EYE = {'l': ['L............', '.LL.LLLLL....', '..LLLLLLLLLL.', '..LLWWddddLLL', '.LLWWWWdddmLL', 'L.WWWWWWddmWL', '..WdWWWPPmdW.', '..WmdWPPPdmW.', '..WmmdPPPmmW.', '..WllmPPPllW.', '..WlllPPPlGW.', '...WlllPlGGW.', '...mlllllGm..', '....mllllm...'],
       'r': ['............L', '....LLLLL.LL.', '.LLLLLLLLLL..', 'LLLWWddddLL..', 'LLWWWWdddmLL.', 'LWWWWWWddmW.L', '.WdWWWPPmdW..', '.WmdWPPPdmW..', '.WmmdPPPmmW..', '.WllmPPPllW..', '.WlllPPPlGW..', '.WlllPlGGW...', '..mlllllGm...', '...mllllm....']}
MAD = {'l': ['L............', '.LL..........', '..LLLLL......', '..LLLLLLLL...', '.LLWWLLLLLLL.', 'L.WWWWdLLLLLL', '..WWWWdrPdLLL', '..WdWdrPPrdW.', '..WmdrrPPrmW.', '..WmmrrPrrmW.', '..WllmrPrllW.', '...WlllrlGGW.', '...mlllllGm..', '....mllllm...'],
       'r': ['............L', '..........LL.', '......LLLLL..', '...LLLLLLLL..', '.LLLLLLLWWLL.', 'LLLLLLWWWdW.L', 'LLLdWWrPddW..', '.WdrPWPrdmW..', '.WmrPPrrdmW..', '.WmrrPrrmmW..', '.WllrPrmllW..', '.WGllrllW....', '..mGlllllm...', '...mllllm....']}
SHUT = {'l': ['.............', '.............', '.............', '.............', '.............', '.............', '.....LLLLL...', '...LLLLLLLL..', '..LL.....LLL.', 'LLL........LL', '.L...........', 'L............', '.............', '.............']}


def face(kind, c):
    """sweet as a cake, and it means you harm"""
    im = Image.new('RGBA', (64, 64), hexc(c['skin'])); sk = c['skin_dk']; ink = '#3a1026'; D, M, L, P = c['iris']; hd, hm, hl = c['hair']; dot = lambda col, *q: [put(im, x, y, col) for x, y in q]; row = lambda y, x0, x1, col: [put(im, x, y, col) for x in range(x0, x1)]
    for y in range(9): row(y, 0, 36, sk)
    K = {'L': ink, 'W': '#ffffff', 'd': D, 'm': M, 'l': L, 'P': P, 'G': '#ffd86a', 'r': '#ff2a4a'}
    def eye(side, rows, dy=0):
        x0 = 3 if side == 'l' else 20
        for y, r in enumerate(rows): [put(im, x0 + x, 11 + y + dy, K[ch]) for x, ch in enumerate(r) if ch != '.']
    mir = lambda rows: [r[::-1] for r in rows]
    for x0 in (4, 23): row(26, x0 + 1, x0 + 8, '#f8b0b8'); row(27, x0, x0 + 9, '#f6a4b0'); row(28, x0 + 1, x0 + 8, '#f8b0b8')          # (Emma's blush; she puts hers on)
    mad = kind in ('pout', 'shout')
    if kind == 'hurt':
        for m, cx in ((1, 9), (-1, 27)): dot(ink, *[(cx - m * (4 - k), 15 + k // 1) for k in range(5)], *[(cx - m * (4 - k), 23 - k) for k in range(5)], *[(cx - m * (3 - k), 15 + k) for k in range(4)], *[(cx - m * (3 - k), 23 - k) for k in range(4)])
    elif kind in ('blink', 'sleepy'): eye('l', SHUT['l'], 2); eye('r', mir(SHUT['l']), 2)
    elif mad: eye('l', MAD['l']); eye('r', MAD['r'])
    else: eye('l', EYE['l']); eye('r', mir(SHUT['l'])) if kind == 'happy' else eye('r', EYE['r'])
    if not mad and kind != 'hurt' and kind != 'blink': dot('#d878a8', (6, 11), (7, 11), (8, 11), (9, 11), (10, 11), (11, 11)); kind == 'happy' or dot('#d878a8', (24, 11), (25, 11), (26, 11), (27, 11), (28, 11), (29, 11))          # (a little color on the lids)
    b = c['brow']                                                            # (one down, one up: she's pricing you. Both down: she's finished)
    if mad: dot(b, (5, 8), (6, 8), (7, 9), (8, 9), (9, 10), (10, 10), (11, 11), (12, 11), (13, 12), (30, 8), (29, 8), (28, 9), (27, 9), (26, 10), (25, 10), (24, 11), (23, 11), (22, 12)); dot(sk, (17, 11), (17, 12), (18, 12))
    elif kind == 'hurt': dot(b, (5, 11), (6, 10), (7, 10), (8, 9), (9, 9), (30, 11), (29, 10), (28, 10), (27, 9), (26, 9))
    else: dot(b, (5, 8), (6, 8), (7, 8), (8, 8), (9, 9), (10, 9), (11, 10), (30, 8), (29, 7), (28, 6), (27, 6), (26, 6), (25, 6), (24, 7))
    dot('#5a2a2a', (23, 30)); dot(sk, (17, 25), (18, 25))                    # (the beauty mark)
    m2 = '#8a1f3a'
    if kind is None: dot(m2, (14, 28), (15, 29), (16, 29), (17, 29), (18, 29), (19, 28), (20, 27)); dot('#ffffff', (18, 30)); dot('#e0607a', (16, 30), (17, 30))
    elif kind == 'happy': row(27, 14, 22, m2); row(28, 14, 22, '#c22a52'); row(29, 15, 21, '#f0789a'); row(30, 16, 20, m2); dot(m2, (13, 26), (22, 26), (14, 29), (21, 29)); dot('#ffffff', (15, 28), (20, 28), (20, 29)); dot('#ffffff', *[(x, 27) for x in range(16, 20)])
    elif kind == 'shout': row(26, 13, 23, m2); row(27, 13, 23, '#ffffff'); row(28, 13, 23, '#5a0a22'); row(29, 14, 22, '#ffffff'); row(30, 15, 21, m2); dot('#ffffff', (14, 28), (21, 28)); dot(m2, (12, 27), (23, 27), (13, 29), (22, 29), (16, 27), (19, 27), (17, 29), (12, 28), (23, 28))
    elif kind == 'pout': dot(m2, (14, 30), (15, 29), (16, 28), (17, 28), (18, 28), (19, 28), (20, 28), (21, 27)); dot('#ffffff', (19, 29))
    elif kind == 'hurt': dot(m2, *[(x, 28 + x % 2) for x in range(14, 22)])
    else: dot(m2, (16, 29), (17, 29), (18, 29), (19, 28), (15, 28))
    for x in range(36):                                                      # (the fringe: swept to one side, strand by strand, light along the middle of it)
        e = 8.6 - abs(x - 6) * .3 if x < 21 else 3.9 + (x - 21) ** 1.5 / 13; e = max(2, e + (.6 if x % 5 == 2 else 0)); col = (hm, mix(hm, hd, .5), hm, mix(hm, hl, .35), hm, hd)[x % 6]
        for y in range(int(e)): put(im, x, y, hd if y >= int(e) - 1 else mix(col, hl, .55) if y in (2, 3) and x % 6 in (0, 2, 3) else col)
    return im


def _more(c):
    st = Image.new('RGBA', (64, 64)); r = random.Random(5)
    for y in range(64):
        for x in range(64): put(st, x, y, c['stock'] if y // 5 % 2 else mix(c['stock2'], '#000000', .1 if (x + y) % 3 == 0 else 0))
    br = metal((mix(c['brass'], '#000000', .5), c['brass'], mix(c['brass'], '#ffffff', .4), '#fff6d0'), 41); clock = Image.new('RGBA', (32, 32), hexc('#fff6e0'))
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d > 15: put(clock, x, y, c['brass'])
            elif d > 13: put(clock, x, y, mix(c['brass'], '#000000', .45))
    for i in range(12): a = math.tau * i / 12; put(clock, round(15.5 + 11.5 * math.sin(a)), round(15.5 - 11.5 * math.cos(a)), '#3a1424')
    [put(clock, 15 + d, y, '#3a1424') for y in range(6, 16) for d in (0, 1)]; [put(clock, x, 15 + d, '#3a1424') for x in range(15, 23) for d in (0, 1)]; [put(clock, x, y, '#d8307a') for x, y in ((15, 15), (16, 15), (15, 16), (16, 16))]
    dam = cloth(c['coat'], 42)                                               # (damask: a pattern in the velvet, a shade up)
    for cy in range(0, 64, 16):
        for cx in range(0, 64, 16):
            for i, rw in enumerate(('..#..', '.#.#.', '#.#.#', '.#.#.', '..#..', '.###.')):
                for j, ch in enumerate(rw): ch == '#' and put(dam, (cx + j + (cy // 16 % 2) * 8 + 4) % 64, (cy + i + 5) % 64, mix(c['coat'], '#ffffff', .22))
    lace = cloth(c['lace'], 43); [put(lace, x, y, mix(c['lace'], '#a08090', .5)) for x in range(64) for y in range(64) if (x % 6 == 0 and y % 6 < 2) or (x % 6 == 3 and y % 6 == 3)]
    cop = metal(('#5a2a14', '#a8562a', '#d08a52', '#f0c090'), 44)
    return {'shade': locks((mix(c['hair'][0], '#000000', .55), mix(c['hair'][0], '#000000', .4), c['hair'][0]), 54), 'boot2': metal((mix(c['boot2'], '#000000', .5), c['boot2'], mix(c['boot2'], '#ffffff', .35), '#fff6d0'), 53), 'brass': br, 'clock': clock, 'damask': dam, 'lace': lace, 'stock': st, 'copper': cop, 'hat': cloth(c['hat'], 45), 'band': cloth(c['band'], 46), 'lens': glow(('#fff4c8', c['lens'], mix(c['lens'], '#000000', .4)), 47), 'heart': glow(('#fff2b0', '#ffb02a', '#a85a0a'), 48), 'under': cloth(mix(c['coat'], '#000000', .35), 49), 'blade': metal(('#4a4a5a', '#a8a8bc', '#e4e4f0', '#ffffff'), 50), 'para': cloth(c['para'], 51), 'pod': cloth(mix(c['para'], '#000000', .3), 52)}


def cog(B, p, x, y, z, r, t='brass', d=.35, ax='z', n=8, **k):
    """a wheel with teeth: two squares and their corners"""
    f = lambda a, b, h: ((x - a, y - b, z - h), (x + a, y + b, z + h)) if ax == 'z' else ((x - h, y - b, z - a), (x + h, y + b, z + a)) if ax == 'x' else ((x - a, y - h, z - b), (x + a, y + h, z + b))
    for i in range(n // 2): an = 180 / (n // 2) * i; an = an - 180 if an > 90 else an; lo, hi = f(r, r * .24, d + i * .012); B(p, lo, hi, t, rot=(ax, an, (x, y, z)), **k)
    for an in (0, 45): lo, hi = f(r * .66, r * .66, d * .9); B(p, lo, hi, t, rot=(ax, an, (x, y, z)), **k)


def swirl(B, cx, cy, r, z, d, w, a0=180, way=1, turns=1.7):
    """a curl, seen from in front: round and in, thinner all the way, a bead of it at the middle"""
    w = min(w, r * .82 / turns * .62); [B('head', (cx - r * .7, cy - r * .7, z - d * .45), (cx + r * .7, cy + r * .7, z + d * .45), 'shade', rot=('z', q, (cx, cy, z))) for q in (0, 45)]      # (dark behind it, so that it's seen to go round)
    n = max(8, round(turns * 9)); at = lambda u: (r * (1 - .82 * u), math.radians(a0 + way * 360 * turns * u))
    for i in range(n):
        u0, u1 = i / n, (i + 1) / n; (r0, t0), (r1, t1) = at(u0), at(u1); x0, y0, x1, y1 = cx + r0 * math.cos(t0), cy + r0 * math.sin(t0), cx + r1 * math.cos(t1), cy + r1 * math.sin(t1); x, y = (x0 + x1) / 2, (y0 + y1) / 2; L = math.hypot(x1 - x0, y1 - y0) / 2 + .22; h = w * (1 - .3 * u0) / 2; an = math.degrees(math.atan2(y1 - y0, x1 - x0)); an = (an + 90) % 180 - 90; q = d * (1 - .3 * u0) + (i % 2) * .02
        B('head', (x - L, y - h, z - q), (x + L, y + h, z + q), 'hair', rot=('z', round(an, 2), (x, y, z)))


def lock(B, m, way, mid, r, z, d, w):
    """a length of it, down, and into its swirl: from the head's side at (x, y), point by point"""
    pts = [(m * x, y) for x, y in way] + [(m * (mid[0] - r), mid[1])]
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]; x, y = (x0 + x1) / 2, (y0 + y1) / 2; L = math.hypot(x1 - x0, y1 - y0) / 2 + .35; an = math.degrees(math.atan2(x1 - x0, y0 - y1)); B('head', (x - w / 2 - .25 + i * .05, y - L, z - d - i * .02), (x + w / 2 + .25 - i * .05, y + L, z + d + i * .02), 'hair', rot=('z', round(an, 2), (x, y, z)))
    swirl(B, m * mid[0], mid[1], r, z, d, w, a0=180 if m > 0 else 0, way=m, turns=1.6)


def _vivi(R, B):
    # ================ the head. The owner: "make Vivienne's hair a bit closer to Emma's but with the curls (she's Emma's \"wario\" remember)": so it IS Emma's, dot for dot (phase57_art) - the cap, the swept fringe, the locks before her ears, the tail high on one side with a bow at its root.
    #   On the OTHER side. And every end of it, which on Emma flicks up, on her goes round and round
    H = lambda fr, to, rot=None: B('head', tuple(a + (.4 if k == 1 else 0) for k, a in enumerate(fr)), tuple(a + (.4 if k == 1 else 0) for k, a in enumerate(to)), 'hair', **({} if rot is None else dict(rot=rot)))
    H((-4.95, 30.6, -4.45), (4.95, 33.5, 4.45)); H((-4.95, 24.1, 3.4), (4.95, 30.8, 4.7)); H((4.5, 24.1, -4.0), (5.25, 30.8, 4.4)); H((-5.25, 24.1, -4.0), (-4.5, 30.8, 4.4)); H((-4.95, 30.6, -4.75), (4.95, 31.7, -4.0)); H((2.8, 30.2, -4.8), (4.95, 30.7, -4.0)); H((-.6, 29.9, -4.9), (2.9, 30.7, -4.0)); H((-3.2, 29.5, -5.05), (-.4, 30.7, -4.0)); H((-5.0, 29.0, -5.15), (-3.0, 30.7, -4.0)); H((.5, 29.2, -4.8), (1.5, 30.0, -4.05))
    for m in (-1, 1):
        a, b = sorted((m * 4.0, m * 5.6)); H((a, 26.2, -4.35), (b, 30.4, -1.4)); lock(B, m, [(5.0, 29.0), (5.2, 27.2)], (6.9, 25.6), 1.75, -2.9, 1.0, 1.2)           # (Emma's locks before the ears: to the jaw, and round)
    # the tail: high on her right (Emma's is on her left), out, over, down beside her head, and it winds up on itself; a smaller one lets go behind it
    H((2.2, 31.2, -.9), (4.6, 34.0, 2.2)); H((4.0, 30.4, -.5), (9.4, 33.0, 2.6), ('z', -12, (4.0, 31.8, 1.0))); H((8.6, 28.8, -.2), (10.9, 30.8, 2.3), ('z', 30, (9.4, 29.6, 1.0))); H((6.7, 24.6, -.4), (10.1, 30.8, 2.5)); H((7.0, 22.6, -.2), (9.8, 25.2, 2.3))
    swirl(B, 9.2, 20.6, 2.75, 1.0, 1.35, 1.3, a0=150, way=1, turns=1.75); swirl(B, 6.4, 22.4, 1.55, 2.2, .9, .9, a0=20, way=-1, turns=1.4)
    B('head', (2.3, 33.9, -.3), (3.9, 35.3, 1.0), 'heart', light=9); [B('head', (x0, 33.2, -.2), (x1, 36.3, .8), 'band', rot=('z', q, (3.1, 34.6, .3))) for x0, x1, q in ((3.7, 6.4, 10), (-.2, 2.5, -10))]; cog(B, 'head', 3.1, 34.6, -.5, 1.15)                          # (Emma's bow, with a gear in the knot)
    hx, hz = -2.0, -.2; tilt = lambda y: dict(rot=('z', -11.25 if False else -22.5, (hx, 33.2, hz)))
    for r in (0, 45): B('head', (hx - 3.5, 33.55, hz - 3.5), (hx + 3.5, 34.25, hz + 3.5), 'hat', rot=('y', r, (hx, 33.75, hz)))
    B('head', (hx - 2.3, 34.15, hz - 2.3), (hx + 2.3, 37.95, hz + 2.3), 'hat', shift=False); B('head', (hx - 2.55, 37.75, hz - 2.55), (hx + 2.55, 38.45, hz + 2.55), 'hat'); B('head', (hx - 2.42, 34.25, hz - 2.42), (hx + 2.42, 35.25, hz + 2.42), 'band')
    for m in (-1, 1):                                                        # (her goggles, up on the band)
        for r in (0, 45): B('head', (hx + m * 1.25 - 1.05, 35.15, hz - 3.2), (hx + m * 1.25 + 1.05, 37.25, hz - 2.2), 'brass', rot=('z', r, (hx + m * 1.25, 36.20, hz)))
        B('head', (hx + m * 1.25 - .65, 35.55, hz - 3.35), (hx + m * 1.25 + .65, 36.85, hz - 3.1), 'lens', light=9)
    cog(B, 'head', hx - 2.6, 36.35, hz + .8, 1.5, ax='x'); B('head', (hx - 3.3, 36.55, hz + 1.2), (hx - 2.5, 41.15, hz + 2.2), 'para', rot=('z', 22.5, (hx - 2.6, 36.55, hz))); B('head', (hx - 3.2, 36.55, hz + 2.0), (hx - 2.5, 39.75, hz + 2.8), 'band', rot=('z', 22.5, (hx - 2.6, 36.55, hz)))
    # the tuft: out from under the brim in front, up, and round on itself
    swirl(B, 1.9, 35.7, 1.75, -5.0, .75, .9, a0=-110, way=1, turns=1.5); B('head', (.3, 33.0, -5.5), (1.8, 34.4, -4.4), 'hair', rot=('z', -24, (1, 34, -5)))
    # ================ the bodice: damask, boned in brass; the window with her heart in it; the collar, and the coin
    B('body', (-2.75, 16.0, -2.3), (2.75, 21.2, -1.8), 'damask'); [B('body', (x - .14, 13.0, -2.45), (x + .14, 21.0, -1.9), 'brass') for x in (-2.35, 2.35)]
    B('body', (-3.25, 21.0, -2.15), (3.25, 22.2, 2.15), 'lace'); B('body', (-2.0, 22.6, -1.9), (2.0, 23.7, 1.9), 'lace'); B('body', (-1.6, 23.4, -1.65), (1.6, 24.4, 1.65), 'band')
    for r in (0, 45): B('body', (-1.75, 16.4, -2.95), (1.75, 19.9, -2.4), 'brass', rot=('z', r, (0, 18.15, -2.6)))
    B('body', (-1.45, 16.7, -3.08), (1.45, 19.6, -2.8), 'clock', uv={f: [0, 0, 16, 16] for f in ('north', 'south', 'east', 'west', 'up', 'down')}, light=9); [B('body', (x - .3, y - .3, -3.15), (x + .3, y + .3, -2.6), 'heart', light=14, full=True) for x, y in ((-1.9, 20.2), (1.9, 20.2), (-1.9, 16.1), (1.9, 16.1))]
    B('body', (-.1, 20.0, -2.75), (.1, 22.8, -2.45), 'wood'); B('body', (-.62, 20.1, -2.9), (.62, 21.3, -2.6), 'copper'); B('body', (-.2, 20.5, -2.96), (.2, 20.9, -2.6), 'wood')
    for m in (-1, 1): B('body', (m * .8 - .55, 12.9, -2.75), (m * .8 + .55, 14.4, -2.4), 'brass', rot=('z', m * 22.5, (0, 13.4, -2.5)))
    for m in (-1, 1): x = m * R.PIVOT['armr'][0]; A = 'armr' if m > 0 else 'arml'; F = 'forer' if m > 0 else 'forel'; [B(A, (x - w, y, -w), (x + w, y + h, w), t, **(dict(rot=('y', 45, (x, y, 0))) if q else {})) for w, y, h, t, q in ((1.7, 20.5, 2.5, 'damask', 0), (1.7, 20.5, 2.5, 'damask', 1), (1.35, 19.8, .9, 'band', 0))]; B(F, (x - 1.3, 14.4, -1.3), (x + 1.3, 15.9, 1.3), 'lace'); B(F, (x - 1.12, 15.7, -1.12), (x + 1.12, 16.3, 1.12), 'brass')
    # the key in her back: it turns, if you watch
    B('fxk', (-.35, 17.6, 2.0), (.35, 18.3, 5.4), 'brass')
    for m in (-1, 1):
        for r in (0, 45): B('fxk', (m * 1.35 - 1.15, 16.8, 5.0), (m * 1.35 + 1.15, 19.1, 5.7), 'brass', rot=('z', r, (m * 1.35, 17.95, 5.3)))
        B('fxk', (m * 1.35 - .5, 17.45, 4.94), (m * 1.35 + .5, 18.45, 5.76), 'under')
    # ================ the skirt: three tiers to each leg, so that it sits when she does; the bustle; stockings; boots
    for m in (-1, 1):
        L = 'legr' if m > 0 else 'legl'; x = R.PIVOT[L][0]
        for i, (w, y0, y1, t) in enumerate(((3.5, 9.8, 12.4, 'damask'), (4.3, 7.7, 10.4, 'para'), (5.0, 5.8, 8.2, 'damask'))):
            a, b = sorted((m * .02, m * w)); B(L, (a, y0, -w * .74), (b, y1, w * .74), t, shift=False); a, b = sorted((m * .0, m * (w + .22))); B(L, (a, y0 - .5, -w * .74 - .2), (b, y0 + .35, w * .74 + .2), 'lace')
        a, b = sorted((m * 1.4, m * 2.4)); B(L, (a, 5.4, -4.1), (b, 12.2, -3.4), 'band'); cog(B, L, m * 1.9, 8.8, -4.05, .9)
        B(L, (x - 1.0, 2.4, -1.0), (x + 1.0, 7.0, 1.0), 'stock', uv={f: [0, 0, 6, 12] for f in ('north', 'south', 'east', 'west')})
        B(L, (x - 1.15, .9, -1.2), (x + 1.15, 3.9, 1.15), 'boot', shift=False); B(L, (x - 1.25, 3.6, -1.3), (x + 1.25, 4.2, 1.25), 'brass'); B(L, (x - 1.15, .6, -2.5), (x + 1.15, 1.9, -1.0), 'boot'); B(L, (x - .8, .6, -2.95), (x + .8, 1.6, -2.4), 'boot'); B(L, (x - 1.2, .2, -2.85), (x + 1.2, .7, -.4), 'boot2'); B(L, (x - 1.0, 0, .2), (x + 1.0, 1.2, 1.35), 'boot2'); cog(B, L, x + m * 1.35, 1.5, .75, .85, ax='x'); [B(L, (x + m * 1.25 - .2, 2.4 + i * .7, -.9), (x + m * 1.25 + .2, 2.8 + i * .7, -.5), 'brass') for i in range(3)]
    B('body', (-2.9, 10.4, 1.8), (2.9, 13.2, 5.0), 'damask'); B('body', (-2.2, 9.4, 3.2), (2.2, 12.2, 6.0), 'para'); B('body', (-3.1, 10.1, 1.9), (3.1, 10.8, 5.2), 'lace')
    for m in (-1, 1): B('body', (m * 1.7 - 1.5, 12.2, 4.0), (m * 1.7 + 1.5, 14.4, 5.4), 'band', rot=('z', m * 22.5, (0, 13, 4.6)))
    B('body', (-.8, 12.4, 3.9), (.8, 14.0, 5.7), 'brass')
    # ================ the parasol, shut: a handle in the hand, a ferrule like a needle, the cloth rolled round it
    wx, wy, wz = R.PIVOT['weapon']; B('weapon', (wx - .32, wy - 3.2, wz - .32), (wx + .32, wy + 14.6, wz + .32), 'brass'); B('weapon', (wx - .5, wy - 4.0, wz - .5), (wx + .5, wy - 2.8, wz + .5), 'heart', light=11); B('weapon', (wx - .16, wy + 14.4, wz - .16), (wx + .16, wy + 18.6, wz + .16), 'blade')
    for i, (w, y0, y1) in enumerate(((.95, 2.2, 5.2), (1.35, 5.0, 8.2), (1.2, 8.0, 11.0), (.8, 10.8, 13.8))):
        for r in (0, 45): B('weapon', (wx - w, wy + y0, wz - w), (wx + w, wy + y1, wz + w), 'para' if r else 'pod', rot=('y', r, (wx, wy, wz)))
    B('weapon', (wx - 1.15, wy + 4.6, wz - 1.15), (wx + 1.15, wy + 5.3, wz + 1.15), 'band'); cog(B, 'weapon', wx, wy + 2.0, wz, 1.0, ax='y')
    # and open: eight panels and eight blades. It spins (fxb); and coins, a ring of them, up out of the ground (fxa)
    X, Y, Z = 0, 17.5, -11.0
    for i in range(8):
        an = i * 45; an = an - 360 if an > 180 else an; q = dict(rot=('z', an, (X, Y, Z)))
        B('fxb', (X - 2.6, Y + .4, Z - .3 - i * .01), (X + 2.6, Y + 7.6, Z + .3 + i * .01), 'para' if i % 2 else 'pod', **q); B('fxb', (X - .22, Y, Z - .5), (X + .22, Y + 8.4, Z + .5), 'brass', **q); B('fxb', (X - .55, Y + 7.4, Z - .22), (X + .55, Y + 11.4, Z + .22), 'blade', light=7, **q); B('fxb', (X - .25, Y + 11.2, Z - .18), (X + .25, Y + 13.0, Z + .18), 'blade', light=9, **q)
    cog(B, 'fxb', X, Y, Z - .8, 2.4, d=.5); B('fxb', (X - .6, Y - .6, Z - 2.2), (X + .6, Y + .6, Z + 6.5), 'heart', light=14, full=True)
    for i in range(12):
        a = math.tau * i / 12; x, z = 10.5 * math.sin(a), 10.5 * math.cos(a); y = 1.8 + 3.4 * (i % 3)
        for r in (0, 45): B('fxa', (x - 1.5, y - 1.5, z - .3), (x + 1.5, y + 1.5, z + .3), 'brass', rot=('z', r, (x, y, z)), light=9)
        B('fxa', (x - .6, y - .8, z - .42), (x + .6, y + .8, z + .42), 'heart', light=13)


def _stance(P, limb, T, math):
    # weight on one hip, chin up; the parasol like a cane, or over her shoulder. She's waiting to be paid
    cane = dict(armr=limb(1, 22, 16), forer=limb(1, 34, 0, -6), weapon=T(178)); hip = dict(arml=limb(-1, -18, 44), forel=limb(-1, 28, -96)); d = {
        'idle_a': P(**cane, **hip, body=T(0, 8, 0), head=T(-5, -8, 3), legr=limb(1, 6, 6), legl=limb(-1, -4, 6)), 'idle_b': P(_face='happy', armr=limb(1, 30, 12), forer=limb(1, 118), weapon=T(-24), arml=limb(-1, 60, 4), forel=limb(-1, 104, 0, 40), body=T(-2, -10, 0), head=T(-4, 14, -7), legr=limb(1, -4, 5), legl=limb(-1, 10, 5)),
        'idle_c': P(**cane, arml=limb(-1, 74, 8), forel=limb(-1, 66, 0, 46), body=T(2, 0, 0), head=T(17, -9, 0), legr=limb(1, 4, 5), legl=limb(-1, -4, 5)), 'happy': P(_face='happy', lift=1.0, armr=limb(1, 26, 14), forer=limb(1, 110), weapon=T(-20), arml=limb(-1, 60, 10), forel=limb(-1, 118, 0, 50), body=T(-7), head=T(-9, 0, 8), legl=limb(-1, 48, 4)),
        'alert': P(_face='pout', body=T(4, 20), head=T(2, -18, 0), armr=limb(1, 78, 6), forer=limb(1, 6), weapon=T(94), **hip, legr=limb(1, 14, 5), legl=limb(-1, -14, 5)),
        # she opens it as she turns: the edge comes round last
        'swing_up': P(_face='happy', body=T(-4, -58), head=T(0, 44, 0), armr=limb(1, 60, 70), forer=limb(1, 40), weapon=T(120), arml=limb(-1, 50, 10), forel=limb(-1, 60), legr=limb(1, -20, 5), legl=limb(-1, 22, 5)), 'swing': P(_face='shout', body=T(8, 62), head=T(-2, -44, 0), armr=limb(1, 84, -30), forer=limb(1, 4), weapon=T(94), arml=limb(-1, -30, 50), forel=limb(-1, 24), legr=limb(1, 30, 4), legl=limb(-1, -26, 4)),
        'slam_up': P(_face='blink', lift=3.4, body=T(-12), head=T(-6), armr=limb(1, 172, 6), forer=limb(1, 8), weapon=T(4), arml=limb(-1, 40, 60), forel=limb(-1, 20), legr=limb(1, 46, 4), legl=limb(-1, -20, 4)), 'slam': P(_face='shout', _show=('fxa',), body=T(22), head=T(-16), armr=limb(1, 50, 0), forer=limb(1, 6), weapon=T(176), arml=limb(-1, -40, 50), forel=limb(-1, 10), legr=limb(1, 40, 4), legl=limb(-1, -28, 4)),
        'cast_up': P(_face='pout', body=T(-5), head=T(3), armr=limb(1, 60, 16), forer=limb(1, 90, 0, 30), arml=limb(-1, 60, 16), forel=limb(-1, 90, 0, 30), weapon=T(60), legr=limb(1, -8, 5), legl=limb(-1, 12, 5)), 'cast': P(_face='happy', _show=('fxb',), _hide=('weapon',), body=T(4), head=T(-3), armr=limb(1, 82, -8), forer=limb(1, 10), arml=limb(-1, 82, -8), forel=limb(-1, 10), legr=limb(1, 22, 5), legl=limb(-1, -20, 5)),
        'great_up': P(_face='happy', lift=1.4, body=T(-8, 160), head=T(-8), armr=limb(1, 30, 80), forer=limb(1, 10), weapon=T(100), arml=limb(-1, 30, 80), forel=limb(-1, 10), legl=limb(-1, 50, 4)), 'great': P(_face='shout', _show=('fxa', 'fxb'), _hide=('weapon',), lift=.4, body=T(5), head=T(-8), armr=limb(1, 86, -8), forer=limb(1, 8), arml=limb(-1, 86, -8), forel=limb(-1, 8), legr=limb(1, 26, 5), legl=limb(-1, -24, 5))}
    d['jump'] = P(_face='happy', lift=2.6, body=T(2), head=T(-6), armr=limb(1, 168, 4), forer=limb(1, 6), weapon=T(2), arml=limb(-1, 24, 34), forel=limb(-1, 20), legr=limb(1, 26, 3), legl=limb(-1, -14, 4))        # (down she floats, on it)
    for i in range(4): a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35; d[f'run_{i}'] = P(lift=.6 * (i % 2), body=T(13, a * 5, 0), head=T(-11, 0, 0), legr=limb(1, 46 * a), legl=limb(-1, -46 * a), armr=limb(1, 20 - 20 * a, 14), forer=limb(1, 70), weapon=T(60), arml=limb(-1, 30 * a, 22), forel=limb(-1, 74))
    return d


VV = dict(pivots={'fxb': (0, 17.5, -4.0), 'fxk': (0, 17.95, 2.4)}, parents={'fxb': 'body', 'fxk': 'body'}, shape=dict(sw=3.0, sd=1.9, ww=2.55, aw=1.9, lw=2.0, lx=1.55), stance=_stance, legs=True, staff=False, seed=7, sleeve='skin', sleeve2='glove', facefn=face, skin='#f6dccb', skin_dk='#dcb29e', iris=('#5a0f3c', '#b02a78', '#f07ab8', '#2a0a1c'), brow='#8a3a2a',
          hair=('#8a3a26', '#c4603a', '#f0a070'), fringe=lambda x: 0, shirt='#fff4ec', coat='#5c2348', coat2='#7a3260', trim='#d8a040', pants='#4a1c3a', boot='#3a1a2c', boot2='#c8923a', belt='#c8923a', cape='#5c2348', cape2='#5c2348', glove='#fff0e4', gem='#ffb02a', gem2='#fff2b0', fx='#ffc84a', fx2='#fff6d0', more=_more, brass='#c8923a', lace='#fff0e4', hat='#3c1830', band='#d8307a', lens='#4ae0c8', para='#8a3a6e', stock='#fff0e4', stock2='#7a2a5a', gait=dict(leg=.9, sway=1.7, hop=.8))
VIVI = GA.build('vv_', .85, VV, _vivi, {
    '_brass': dict(coat='#6a4a22', coat2='#8a6430', para='#c08a3a', hat='#3a2814', band='#e8c050', stock2='#5a3c1a', glove='#fff4d8', pants='#4a3216', boot='#2e2010', lens='#ff8a3a'),
    '_emerald': dict(coat='#123f34', coat2='#1c5a4a', para='#2a8a6a', hat='#0c2620', band='#f0c84a', stock2='#0f3a2e', boot='#0e2a22', lens='#ff5aa0', pants='#0f3028'),
    '_noir': dict(coat='#1c1a22', coat2='#2c2834', para='#3a3444', hat='#121016', band='#c82a3a', stock2='#1a1820', boot='#141218', lens='#ff3a3a', brass='#b8bcc8', trim='#d8dce8', boot2='#8a8e9a', belt='#8a8e9a', hair=('#2a1a24', '#4a3040', '#8a6a7c'), brow='#2a1a24')},
    dict(coat='#f4e6dc', coat2='#ffffff', para='#f0b8a8', hat='#fff4ec', band='#e88a7a', stock2='#f0c0b0', glove='#ffffff', boot='#f0d8cc', boot2='#e8a890', brass='#e8a08a', trim='#ffd0bc', belt='#e8a08a', lens='#8ae0ff', hair=('#c8a07a', '#f0d8b0', '#fff6e0'), brow='#c8a07a', iris=('#7a4a1a', '#e0a03a', '#ffe49a', '#3a220a'), pants='#e8d0c4'))


# ================================================================================================ what she throws about (6.5; life/Heiress)
def things(rp):
    """her safe, and her coin: bm:vv_safe, bm:vv_toss"""
    import json, os
    F6 = ('up', 'down', 'north', 'south', 'east', 'west'); r = random.Random(7); T_ = f'{rp}/assets/bm/textures/block'; M = f'{rp}/assets/bm/models/item'; I = f'{rp}/assets/bm/items'
    for k, cs in (('plum', ('#4a1c3a', '#552244', '#5f294d', '#431832')), ('gold', ('#c88a2a', '#e0a53a', '#f4c858', '#b07420')), ('dark', ('#241018', '#2c141e', '#1c0c12', '#341a26'))):
        im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), tuple(hexc(r.choice(cs))[:3]) + (255,)) for x in range(16) for y in range(16)]; im.save(f'{T_}/vs_{k}.png')
    def b(a, c, t, rot=None):
        e = {'from': list(a), 'to': list(c), 'faces': {f: {'texture': '#' + t, 'uv': [0, 0, 16, 16]} for f in F6}}
        if rot: e['rotation'] = {'axis': rot[0], 'angle': rot[1], 'origin': list(rot[2])}
        return e
    safe = [b((1, 1, 1), (15, 15, 15), 'plum')] + [b((x, y, z), (x + 2.4, y + 2.4, z + 2.4), 'gold') for x in (.4, 13.2) for y in (.4, 13.2) for z in (.4, 13.2)] + [b((2.6, 2.6, .5), (13.4, 13.4, 1.2), 'dark'), b((3.4, 3.4, .1), (12.6, 12.6, .7), 'plum')] + \
        [b((7.3, 4.6, -.7), (8.7, 11.4, .3), 'gold', ('z', q, (8, 8, 0))) for q in (0, 45, 90, -45)] + [b((6.8, 6.8, -1.1), (9.2, 9.2, .2), 'gold'), b((10.6, 7.2, -.6), (12.0, 8.8, .3), 'gold')] + [b((.6, y, 4), (15.4, y + 1, 12), 'gold') for y in (4, 11)] + [b((3, 0, 3), (5, 1, 5), 'dark'), b((11, 0, 3), (13, 1, 5), 'dark'), b((3, 0, 11), (5, 1, 13), 'dark'), b((11, 0, 11), (13, 1, 13), 'dark')]
    coin = [b((8 - w, 8 - h, 7.2), (8 + w, 8 + h, 8.8), 'gold') for w, h in ((5, 3), (3, 5), (4.2, 4.2))] + [b((7.2, 5.6, 6.9), (8.8, 10.4, 9.1), 'dark'), b((6.2, 9.0, 6.95), (9.8, 9.8, 9.05), 'dark')]
    for k, els in (('vv_safe', safe), ('vv_toss', coin)): json.dump({'textures': {'plum': 'bm:block/vs_plum', 'gold': 'bm:block/vs_gold', 'dark': 'bm:block/vs_dark', 'particle': 'bm:block/vs_gold'}, 'elements': els}, open(f'{M}/{k}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{k}'}}, open(f'{I}/{k}.json', 'w'))
    print('vivi_art.things: 2')
