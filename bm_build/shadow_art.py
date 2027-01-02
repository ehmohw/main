"""6.5: THE DREAD SHADOWS' things (life/Shadows). A shadow's body is whoever it copied, unlit; these are what it fights with, and what it leaves:
  dsh_lance     a spear of black glass, red down the split in it          dsh_moon    a crescent, thrown edge on
  dsh_sun       the black sun: a ball of nothing, a red corona round it   dsh_claw    a hand up out of the floor, six blocks of it
  dsh_rift      the split it comes out of                                  dsh_eyes_<head>  two red eyes, slanted, where that head's own are (eyes.json), lit
  shadow_essence  what's left of it: a drop of dark with an eye in it     shadow_tether  your own, wound on a spindle
And its sounds, made here, note by note (assets/bmcompanion/sounds/shadow/*.ogg; sounds.json): nobody else's."""
import copy, json, math, os, random, subprocess, sys, wave
import numpy as np      # (the sounds; the pack's art needs none of it)
from PIL import Image
from fol5_kit import hexc, mix, put

SR = 32000


def tex():
    g = lambda: Image.new('RGBA', (32, 32)); r = random.Random(4); v = g(); s = g(); c = g(); e = g()
    for x in range(32):
        for y in range(32):
            k = (math.sin(x * .7 + y * .23) + math.sin(y * .41 - x * .19)) * .5; put(v, x, y, mix('#07050a', '#2a1226', max(0, k)) if (x * 3 + y) % 17 else '#4a1a34')      # (black glass)
            d = abs(x - 15.5) / 15.5; put(s, x, y, mix('#ffd0c0', '#ff1a34', min(1, d * 1.6)) if d < .7 else '#8a0a1e')                                                       # (what's lit in it)
            put(c, x, y, mix('#ff2a3a', '#3a0410', (y / 31) ** .7)); put(e, x, y, '#ffffff' if 12 < x < 19 and 12 < y < 19 else '#ff1e30')
    q = {}
    for k, a, b in (('ax_y', '#ffd23c', '#c8962a'), ('ax_b', '#4a92e0', '#1a4a8a'), ('ax_k', '#3a424e', '#1a1e26'), ('ax_g', '#ffffff', '#5ae0ff')): q[k] = g(); [put(q[k], x, y, mix(a, b, (y / 31) * .7 + (.2 if x % 11 == 0 else 0))) for x in range(32) for y in range(32)]
    k = g(); rr = random.Random(12)                                          # (its skin: black, and half melted, and you can just see through it. The owner, of this one: "these here are peak... The goopiness and melted appearance gives a sense of dread": it stays as it is)
    for x in range(32):
        for y in range(32): h = hexc(mix('#050308', '#130a18', .5 + .5 * math.sin(x * .39 + math.sin(y * .2) * 1.8))); k.putpixel((x, y), tuple(h[:3]) + (218 + rr.randint(-5, 5),))
    t = g()                                                                  # (teeth: old, and wet at the root)
    for x in range(32):
        for y in range(32): put(t, x, y, mix(mix('#c9b48e', '#7a5a48', (.5 + .5 * math.sin(x * .8 + y * .13)) * .6), '#7a1020', max(0, (y - 20) / 24)))
    t = Image.new('RGBA', (16, 16)); rr = random.Random(31)       # (teeth: in pixels, like everything else)
    for x in range(16):
        for y in range(16): t.putpixel((x, y), tuple(hexc(('#b8ac94', '#a89a82', '#978872', '#c6bba4')[rr.choice((0, 0, 1, 1, 2, 3))])[:3]) + (255,))
    pu = {k_: Image.new('RGBA', (16, 16)) for k_ in ('dsh_pseam', 'dsh_peye', 'dsh_pblush', 'dsh_psmile', 'dsh_pvoid', 'dsh_phalo', 'dsh_pblush_y')}; rr = random.Random(77)                          # (7.5: purified)
    for x in range(16):
        for y in range(16):
            d = abs(x - 7.5) / 7.5; pu['dsh_pseam'].putpixel((x, y), tuple(hexc(mix('#bfe6ff', '#3a94ee', min(1, d * 1.3)))[:3]) + (255,)); pu['dsh_phalo'].putpixel((x, y), tuple(hexc(mix('#fffbe8', '#ffe9ae', (x % 4) / 3))[:3]) + (150,)); pu['dsh_pblush_y'].putpixel((x, y), (255, 226, 140, 255)); pu['dsh_peye'].putpixel((x, y), (255, 255, 255, 255)); pu['dsh_pblush'].putpixel((x, y), (255, 196, 208, 255)); 0; pu['dsh_pvoid'].putpixel((x, y), tuple(hexc(mix('#fff6e2', '#dcecff', rr.random()))[:3]) + (225,))
    # (its skin. The owner: "pastel white with creamy swirls of yellow and blue, still slightly translucent"; "The texture should be animated": they go round, slowly, and come back to where they were; and small things in it catch the light, one after another)
    NF = 24; TA = math.tau; cl = lambda v: max(0, min(1, v)); stars = [(rr.randrange(32), rr.randrange(32), rr.randrange(NF)) for _ in range(26)]; sk = Image.new('RGBA', (32, 32 * NF))
    for fr in range(NF):
        p = TA * fr / NF; sw = lambda x, y, o: math.sin((x + 6 * math.sin(y * TA / 32 + o + p)) * TA / 32 + y * TA / 32 + o * 3.6 - p)
        for y in range(32):
            for x in range(32): sk.putpixel((x, fr * 32 + y), tuple(hexc(mix(mix('#fefcf8', '#fff0c4', cl((sw(x, y, 0) - .45) * 2.2)), '#d4e7fc', cl((sw(x, y, .9) - .45) * 2.2)))[:3]) + (214,))
        for x, y, ph in stars:
            on = min((fr - ph) % NF, (ph - fr) % NF)
            if on < 3: sk.putpixel((x, fr * 32 + y), tuple(hexc(('#ffffff', '#fffdf4', '#f4fbff')[on])[:3]) + (240,))
    pu['dsh_pure'] = sk
    sm = Image.new('RGBA', (16, 16 * 9)); [sm.putpixel((x, fr * 16 + y), (222, 176, 190, round(255 * (1 - fr / 8)))) for fr in range(9) for y in range(16) for x in range(16)]; pu['dsh_psmile'] = sm           # ("Sometimes the smile fades as the creaminess washes over it")
    ho = {}                                                                 # (light: the heart of it, and two veils round that)
    for hk, a, b, al in (('dsh_holy', '#ffffff', '#fff2c0', 255), ('dsh_holy1', '#fff6d0', '#ffe08a', 120), ('dsh_holy2', '#ffe9a8', '#ffd060', 52)):
        ho[hk] = Image.new('RGBA', (16, 16)); [ho[hk].putpixel((x, y), tuple(hexc(mix(a, b, .5 + .5 * math.sin(x * 1.7 + (y % 4) * .3)))[:3]) + (al,)) for x in range(16) for y in range(16)]
    return {**ho, **pu, 'dsh_blaze': blaze(('#ff5a4a', '#e01024', '#8a0a1c', '#3a0412', '#14020a', '#08020a'), 5), 'dsh_tooth': t, 'dsh_skin': k, 'dsh_void': v, 'dsh_seam': s, 'dsh_fire': c, 'dsh_eye': e, **q}


F6 = ('north', 'south', 'east', 'west', 'up', 'down')
def box(a, b, t, rot=None, light=0):
    e = {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': {f: {'texture': '#' + t, 'uv': [0, 0, 16, 16]} for f in F6}}
    if rot: e['rotation'] = {'axis': rot[0], 'angle': rot[1], 'origin': list(rot[2])}
    if light: e['light_emission'] = light; e['shade'] = False
    return e


def blaze(cols, seed, n=8):
    """fire, in pixels, n pictures of it one under another (block/<name>.png.mcmeta turns them): cols from the heart of it out"""
    r = random.Random(seed); im = Image.new('RGBA', (16, 16 * n)); ph = [r.uniform(0, 6.28) for _ in range(5)]
    for k in range(n):
        t = 2 * math.pi * k / n
        for x in range(16):
            u = (x - 7.5) / 7.5; h = (1 - abs(u) ** 1.6) * (10.5 + 2.4 * math.sin(t + ph[0] + x * .9) + 1.9 * math.sin(2 * t + ph[1] - x * 1.7)) + 1.6 * math.sin(3 * t + ph[2] + x * 2.6)
            for y in range(16):
                up = 15 - y; v = up / max(.1, h) + abs(u) * .34
                if up < h and v < 1.15: c = cols[min(len(cols) - 1, int(max(0, v) * len(cols) / 1.02))]; put(im, x, y + 16 * k, c)
            if r.random() < .16: y = max(0, int(15 - h - r.randint(1, 3))); put(im, x, y + 16 * k, cols[r.choice((1, 2))])                              # (a spark, let go of)
    return im
def flames(t): return [dict(box((0, 0, 8), (16, 16, 8), t, ('y', a, (8, 8, 8)), 15), faces={q: {'texture': '#' + t, 'uv': [0, 0, 16, 16]} for q in ('north', 'south')}) for a in (45, -45)]
def ooze(t, lit, seed, tall=20):
    """a lump of it standing up off the floor, about to fall over"""
    r = random.Random(seed); m = []; x = z = 8.0; w = 3.4; y = 0
    while y < tall: h = r.uniform(2.4, 4.4); m += [box((x - w, y - .4, z - w), (x + w, min(32, y + h), z + w), t, ('y', q, (x, 8, z))) for q in (0, 45)]; y += h; x += r.uniform(-.9, .9); z += r.uniform(-.9, .9); w *= .80
    for _ in range(3): q = r.uniform(2, tall * .6); m.append(box((8 - 3.6, q, 7.5), (8 + 3.6, q + .7, 8.5), lit, ('y', r.choice((0, 45, 22.5)), (8, 8, 8)), 11))
    return m
def limb(t, lit):
    """a length of tentacle, down z, and its end: it's as long as it's drawn (life/Limbs). 7.1, the owner: "rework ... the tentacles on Dread Shadows": square, in blocks that step, a red eye of light down the belly of it (they were eight-sided)"""
    a = [box((5.6, 5.6, 0), (10.4, 10.4, 16), t), box((5, 5, 3), (11, 11, 7), t), box((5, 5, 11), (11, 11, 15), t), box((7, 4.7, 4), (9, 5.2, 6), lit, None, 11), box((7, 4.7, 12), (9, 5.2, 14), lit, None, 11)]
    b = [box((5.6, 5.6, 9), (10.4, 10.4, 16), t), box((5, 5, 11), (11, 11, 15), t), box((6.2, 6.2, 3), (9.8, 9.8, 9.4), t), box((7, 7, -2), (9, 9, 3.4), t), box((7.4, 7.4, -7), (8.6, 8.6, -1.6), lit, None, 13), box((7, 4.7, 12), (9, 5.2, 14), lit, None, 11), box((7.4, 5.9, 5), (8.6, 6.4, 7), lit, None, 11)]
    return a, b
def hand(t, lit):
    """an open hand, reaching down -z, all fingers"""
    m = [box((5.2, 6.9, 7), (10.8, 9.1, 13), t), box((6.6, 7.1, 12.4), (9.4, 8.9, 20), t), box((7.1, 7.4, 19), (8.9, 8.6, 28), t), box((6.4, 6.6, 8), (9.6, 7.0, 11.4), lit, None, 12)]
    for i, (x, l, a) in enumerate(((5.7, 5.4, 14), (7.2, 7.2, 4), (8.8, 7.2, -4), (10.3, 5.4, -14))): m += [box((x - .75, 7.3, 7.6 - l), (x + .75, 8.8, 7.6), t, ('y', a, (x, 8, 7.6))), box((x - .5, 6.3, 7.6 - l - 2.6), (x + .5, 7.6, 7.6 - l + .6), t, ('y', a, (x, 8, 7.6))), box((x - .28, 5.9, 7.6 - l - 4), (x + .28, 6.6, 7.6 - l - 2), lit, ('y', a, (x, 8, 7.6)), 14)]
    return m + [box((10.6, 7.2, 5.4), (12.2, 8.7, 11.4), t, ('y', -35, (10.8, 8, 11))), box((11.0, 6.7, 3.4), (11.8, 7.6, 6), lit, ('y', -35, (10.8, 8, 11)), 13)]


def models():
    M = {}; V, S, C, E = 'v', 's', 'c', 'e'; m = []                         # every one of them's middle is (8, 8, 8); a lance points down -z
    for i, (z0, z1, w) in enumerate(((-15, -8, .35), (-8.5, 0, .8), (-.5, 14, 1.15), (13, 22, .8), (21, 30, .4))): m += [box((8 - w, 8 - w, 8 - 8 + z0 + 8), (8 + w, 8 + w, z1 + 8), V, ('z', q, (8, 8, 8))) for q in (0, 45)]
    m += [box((7.8, 8 - 1.5, -4), (8.2, 8 + 1.5, 24), S, light=15)] + [box((8 - k, 8 - .3, 2 + i * 4), (8 + k, 8 + .3, 4 + i * 4), V, ('y', s * 40, (8, 8, 4 + i * 4))) for i, k in enumerate((4.4, 3.6, 2.6)) for s in (-1, 1)]
    M['dsh_lance'] = [dict(q, **{'from': [min(32, max(-16, v)) for v in q['from']], 'to': [min(32, max(-16, v)) for v in q['to']]}) for q in m]
    m = []
    for i in range(15):                                                      # the moon: an arc, thick in the middle, a red edge outside it
        a = math.radians(-105 + 210 * i / 14); w = 2.6 * math.cos((i - 7) / 8.4 * math.pi / 2) + .3; x, z = 8 + 11 * math.sin(a), 12 - 11 * math.cos(a); an = -math.degrees(a); an = (an + 90) % 180 - 90
        m.append(box((x - 1.9, 7.6, z - w), (x + 1.9, 8.4, z + w), V, ('y', round(an, 2), (x, 8, z)))); xx, zz = 8 + (11 + w * .8) * math.sin(a), 12 - (11 + w * .8) * math.cos(a); m.append(box((xx - 2.1, 7.75, zz - .4), (xx + 2.1, 8.25, zz + .4), S, ('y', round(an, 2), (xx, 8, zz)), 15))
    M['dsh_moon'] = m
    m = [box((8 - a, 8 - b, 8 - c), (8 + a, 8 + b, 8 + c), V) for a, b, c in ((6, 4.6, 4.6), (4.6, 6, 4.6), (4.6, 4.6, 6), (5.4, 5.4, 3.4), (3.4, 5.4, 5.4), (5.4, 3.4, 5.4))]
    for i in range(16): a = math.tau * i / 16; k = 1.0 if i % 2 else 2.4; x, y = 8 + 7.6 * math.cos(a), 8 + 7.6 * math.sin(a); an = (math.degrees(a) + 90) % 180 - 90; m.append(box((x - 1.2 - k * .5, y - .5, 7.6), (x + 1.2 + k * .5, y + .5, 8.4), C if i % 2 else S, ('z', round(an, 2), (x, y, 8)), 15))
    M['dsh_sun'] = m
    m = [box((5.6, 0, 6.2), (10.4, 7, 9.8), V), box((5.0, 6.4, 5.8), (11.0, 11.6, 10.2), V), box((6.6, 2, 5.7), (9.4, 10.6, 6.3), S, None, 13)]
    for i, (x, l, t) in enumerate(((4.6, 6.5, 22), (6.9, 8.6, 6), (9.1, 8.6, -6), (11.4, 6.5, -22))): m += [box((x - .9, 11, 7.0), (x + .9, 11 + l, 8.8), V, ('z', t, (x, 11, 8))), box((x - .6, 11 + l - .4, 4.2), (x + .6, 11 + l + .8, 8.4), V, ('z', t, (x, 11, 8))), box((x - .3, 11 + l + .1, 2.2), (x + .3, 11 + l + .6, 4.6), S, ('z', t, (x, 11, 8)), 15)]
    m += [box((11.0, 6.6, 6.8), (15.4, 8.6, 8.8), V, ('z', 30, (11, 7.6, 8))), box((14.6, 6.9, 4.0), (15.8, 8.2, 8.0), V, ('z', 30, (11, 7.6, 8)))]; M['dsh_claw'] = m
    m = []
    for i in range(11): z = -4 + i * 2.4; w = (.5, 1.4, 2.5, 3.6, 4.5, 4.9, 4.4, 3.5, 2.4, 1.3, .5)[i]; m += [box((8 - w + (i % 2) * .5, 7.9, z - 1.3), (8 + w - (i % 3) * .4, 8.1, z + 1.3), V), box((8 - w - .5, 7.85, z - 1.2), (8 - w + .3, 8.2, z + 1.2), S, None, 15), box((8 + w - .3, 7.85, z - 1.2), (8 + w + .5, 8.2, z + 1.2), S, None, 15)]
    M['dsh_rift'] = m
    # (6.5: its arrows: black, barbed, and burning; what it's left with when it can't come near)
    M['dsh_arrow'] = [box((7.6, 7.6, -4), (8.4, 8.4, 19), V), box((6.6, 7.7, -7), (9.4, 8.3, -3), V), box((7.7, 6.6, -7), (8.3, 9.4, -3), V), box((7.2, 7.2, -10), (8.8, 8.8, -6.6), S, None, 15), box((6.4, 6.4, -6.4), (9.6, 9.6, -4.6), C, None, 12), box((7.5, 7.5, -13), (8.5, 8.5, -10), 'e', None, 15), box((5.8, 7.9, 14), (10.2, 8.1, 20), V), box((7.9, 5.8, 14), (8.1, 10.2, 20), V)]
    # ---- the owner: "the shadow follower should actually look like a drippy, creepy shadowy version of a follower": what runs off it (hung from (8, 8, 8)), and what it's standing in
    M['dsh_drip'] = [box((8 - w, a, 8 - w), (8 + w, b, 8 + w), V, ('y', q, (8, 8, 8))) for w, a, b in ((1.3, 6.4, 8.6), (.85, 3.4, 7), (.5, -.6, 4), (.3, -3, 0), (.75, -5.2, -2.6)) for q in (0, 45)] + [box((7.65, -4.6, 7.0), (8.35, -3.4, 7.4), S, None, 12)]
    m = []; rr = random.Random(9)
    for i in range(14): a = math.tau * i / 14; w = 6.2 + rr.uniform(-1.8, 2.6); m.append(box((8 - 1.7, 7.9 - i * .006, 8 - w), (8 + 1.7, 8.1 + i * .008, 8 + .5), V, ('y', round((math.degrees(a) + 180) % 360 - 180, 1), (8, 8, 8))))
    M['dsh_pool'] = m + [box((8 + x - .7, 8.05, 8 + z - .5), (8 + x + .7, 8.2, 8 + z + .5), S, ('y', x * 9, (8 + x, 8, 8 + z)), 10) for x, z in ((3.2, 1.4), (-2.6, 3.1), (-1.2, -3.8))]
    # ---- Axiom's torpedo: his own yellow and blue, a glow at the tail (its nose at -z)
    M['axiom_torpedo'] = [box((8 - w, 8 - w, a), (8 + w, 8 + w, b), t, ('z', q, (8, 8, 8)), l) for w, a, b, t, l in ((1.0, -3, 0, 'y', 0), (1.7, -.6, 13, 'b', 0), (1.8, 2, 4, 'y', 0), (1.3, 13, 17, 'k', 0), (.8, 17, 18.5, 'g', 14)) for q in (0, 45)] + [box((8 - 3.4, 7.75, 12.5), (8 + 3.4, 8.25, 16.5), 'y', ('z', q, (8, 8, 8))) for q in (0, 90)]
    # ---- 6.7: how it comes, how it gets worse, and how it goes
    M['dsh_blaze'] = flames('f'); M['dsh_ooze'] = ooze('v', 's', 3); M['dsh_limb'], M['dsh_limbtip'] = limb('v', 's'); M['dsh_hand'] = hand('v', 's')
    # (the owner: "a beam of holy light falling from the heavens to eradicate it ... implying the Divine One permanently eradicated that shadow": sixteen high, drawn out to the sky; the ring it stands in; a cross of light)
    M['dsh_beam'] = [box((8 - w, 0, 8 - w), (8 + w, 16, 8 + w), t, ('y', q, (8, 8, 8)), 15) for w, t in ((2.2, 'h'), (4.6, 'i'), (7.4, 'j')) for q in (0, 45)]
    M['dsh_halo'] = [box((8 + 15 * math.cos(a) - 3.1, 7.8, 8 + 15 * math.sin(a) - .55), (8 + 15 * math.cos(a) + 3.1, 8.2, 8 + 15 * math.sin(a) + .55), 'h', ('y', round((math.degrees(-a) + 90 + 90) % 180 - 90, 2), (8 + 15 * math.cos(a), 8, 8 + 15 * math.sin(a))), 15) for a in (math.tau * i / 16 for i in range(16))]
    M['dsh_cross'] = [box((6.9, -8, 7.4), (9.1, 24, 8.6), 'h', None, 15), box((-1, 12, 7.4), (17, 14.2, 8.6), 'h', None, 15)]
    return M


def cutout(rp, e, tex, n=16):
    """7.6, the owner: "The shadow looks bad when copying capshun and kettle": their heads are pictures, on a sheet you can see through, and the whole sheet went dark. What's drawn on it, and what the line goes round, in blocks: [boxes], or None if there's nothing to see through"""
    p = f"{rp}/assets/bm/textures/{tex.split(':')[-1]}.png"
    if not os.path.exists(p) or (e.get('rotation') or {}).get('angle'): return None
    im = Image.open(p).convert('RGBA'); im = im.crop((0, 0, im.width, min(im.width, im.height))); a = im.getchannel('A'); px = a.load(); w = im.width; q = w / n
    g = [[sum(px[int(x * q + i), int(y * q + j)] > 60 for i in range(int(q)) for j in range(int(q))) / int(q) ** 2 > .16 for x in range(n)] for y in range(n)]
    if sum(map(sum, g)) > n * n * .93: return None
    out = {(x, y) for x in range(-1, n + 1) for y in (-1, n)} | {(x, y) for y in range(-1, n + 1) for x in (-1, n)}; todo = list(out)
    while todo:                                                 # (from outside, in: what it can't get to is inside a line)
        x, y = todo.pop()
        for u, v in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= u < n and 0 <= v < n and (u, v) not in out and not g[v][u]: out.add((u, v)); todo.append((u, v))
    x0, y0, z0 = e['from']; x1, y1, z1 = e['to']; W, H, zm = (x1 - x0) / n, (y1 - y0) / n, (z0 + z1) / 2; B = []; rows = {}
    for y in range(n):
        x = 0
        while x < n:
            if (x, y) in out: x += 1; continue
            b = x
            while b < n and (b, y) not in out: b += 1
            rows.setdefault((x, b), []).append(y); x = b
    for (a_, b), ys in rows.items():
        while ys:
            t = ys.pop(0); u = t
            while ys and ys[0] == u + 1: u = ys.pop(0)
            B.append({'from': [round(x0 + a_ * W, 3), round(y1 - (u + 1) * H, 3), round(zm - .24, 3)], 'to': [round(x0 + b * W, 3), round(y1 - t * H, 3), round(zm + .24, 3)]})
    return B
STICKS = ('mz_', 'kt_')                                          # (drawn with one line: thick enough to drip)


def skins(rp, here):
    """the owner: "you can see the textures of the shadow followers beneath the thick black. those should be pretty much gone. at least, the face textures should be. and they should be faintly translucent": every part of everybody (the Dex's list of them), the same shape in one dark skin: `dsk_<part>`. What's flat - a face, a buckle, a print - isn't there"""
    M = f'{rp}/assets/bm/models/item'; f = here + '/mod/gen/assets/bmcompanion/dex.json'; who = set()
    if os.path.exists(f): who = {p['m'][3:] for d in json.load(open(f)) for p in d['p'] if p.get('m', '').startswith('bm:')}
    who |= {n[:-5] for n in os.listdir(M) if __import__('re').fullmatch(r'(qx|qm|vv|ew|ee|qj)_[a-z]+[0-9]?\.json', n)}; out = {}
    for w in sorted(who):
        if not os.path.exists(f'{M}/{w}.json') or w.startswith('dsh_'): continue
        m = json.load(open(f'{M}/{w}.json')); els = []
        for e in m.get('elements', []):
            z = sorted(abs(e['to'][i] - e['from'][i]) for i in range(3)); fc = next(iter(e.get('faces', {}).values()), {}); cut = cutout(rp, e, m.get('textures', {}).get(fc.get('texture', '#')[1:], '')) if z[0] < .06 and z[1] > 4 and abs(e['to'][2] - e['from'][2]) < .06 else None
            if cut is not None:
                if not any(q_ in els for q_ in cut): els += [dict(b_, faces={k_: {'texture': '#k', 'uv': [0, 0, 16, 16]} for k_ in F6}) for b_ in cut if dict(b_, faces={k_: {'texture': '#k', 'uv': [0, 0, 16, 16]} for k_ in F6}) not in els]
                continue
            if w.startswith(STICKS) and z[1] < 1:
                e = copy.deepcopy(e)
                for i in range(3):
                    d_ = e['to'][i] - e['from'][i]
                    if d_ < 1.25: c_ = (e['to'][i] + e['from'][i]) / 2; e['from'][i], e['to'][i] = round(c_ - .62, 3), round(c_ + .62, 3)
            if (z[0] < .06 or len(e.get('faces', {})) < 2) and z[1] < 4: continue                                    # (a whole face that's a flat panel stays, or there's a hole there)
            q = {k: v for k, v in e.items() if k in ('from', 'to', 'rotation')}; q['faces'] = {k: {'texture': '#k', 'uv': [0, 0, 16, 16]} for k in e['faces']}; els.append(q)
        if els: out['dsk_' + w] = {'textures': {'k': 'bm:block/dsh_skin', 'particle': 'bm:block/dsh_skin'}, 'elements': els, **({'display': m['display']} if 'display' in m else {})}
    return out


# ---- its belly. The owner: "some of them should have goopy stomachs open up to reveal jagged teeth"; and after trying a good deal more than that: "Let's go back to the simple 2 red eyes. And just give a rare attack where they can open their belly mouth, but it's normally hidden"; "Keep the esthetic more Minecraftian and blocky"
NOT_BELLY = ('capshun', 'kettle', 'count', 'eggbert', 'batty', 'cursor', 'speech', 'frog', 'spawner', 'mimic', 'inkblot')                  # (their faces are where it'd be)
MORE_EYES = {'rx_atomic_head': [8, 10.5, 2.1, 7.4], 'st_head': [8, 14.65, 4.06, 3.4]}
_f = lambda v: max(-16, min(32, round(v, 3)))
def _b(a, b, t, rot=None, light=0): return box(tuple(_f(min(p, q)) for p, q in zip(a, b)), tuple(_f(max(p, q)) for p, q in zip(a, b)), t, rot and (rot[0], rot[1], tuple(_f(v) for v in rot[2])), light)
def gut(p, st):
    """its belly, coming open down the middle: st 1 (a crack) to 3 (a square mouth full of teeth). p: [x, y, front z, half as wide as it may go, half as high]"""
    x, y, z, W, H = p; op = (0, .34, .7, 1)[st]; d = max(.5, W * .16); m = []; rows = ((-1, -.72, .42), (-.72, -.4, .78), (-.4, .4, 1), (.4, .72, .78), (.72, 1, .42))
    for a, b, c in rows: w = W * op * c; m += [_b((x - w - W * .12, y + a * H, z - d * .5), (x + w + W * .12, y + b * H, z + .3), 'v'), _b((x - w * .5, y + a * H + (.1 * H if a == -1 else 0), z - d * .58), (x + w * .5, y + b * H - (.1 * H if b == 1 else 0), z - d * .45), 'c', None, 5)]
    for i in range(5):
        ty = y + (i - 2) * H * .36; w = W * op * (.78 if abs(i - 2) == 2 else 1); hh = H * .13
        for sg in (-1, 1): L = w * (.62 if (i + (sg > 0)) % 2 else .42); e = x + sg * (w + W * .06); m += [_b((e, ty - hh, z - d * 1.3), (e - sg * L * .4, ty + hh, z - d * .5), 't', None, 4), _b((e - sg * L * .4, ty - hh * .66, z - d * 1.3), (e - sg * L * .75, ty + hh * .66, z - d * .5), 't', None, 4), _b((e - sg * L * .75, ty - hh * .33, z - d * 1.3), (e - sg * L, ty + hh * .33, z - d * .5), 't', None, 4)]
    if st == 2: m += [_b((x - W * op, y + q * H - W * .05, z - d * 1.7), (x + W * op, y + q * H + W * .05, z - d * 1.4), 'v') for q in (-.2, .46)]                                                                    # (goo, before it's let go)
    for q, L in ((-.5, .5), (.05, .8), (.55, .36)): m += [_b((x + q * W - W * .08, y - H - L * H * .5, z - d), (x + q * W + W * .08, y - H * .7, z - d * .4), 'v'), _b((x + q * W - W * .13, y - H - L * H * .5 - W * .2, z - d * 1.1), (x + q * W + W * .13, y - H - L * H * .5, z - d * .3), 'v')]
    return m
def bellies(rp, here):
    """where a mouth goes on each of their bodies, off the model: as far forward as its middle comes"""
    M = f'{rp}/assets/bm/models/item'; f = here + '/mod/gen/assets/bmcompanion/dex.json'; out = {}
    if not os.path.exists(f): return out
    for d in json.load(open(f)) + [{'k': '', 'p': [{'m': 'bm:' + b}]} for b in ('ee_body', 'ew_body', 'qx_body', 'cg_body_e', 'cg_body_w')]:
        if d['k'] in NOT_BELLY: continue
        for q in d['p']:
            k = q.get('m', '')[3:]
            if not __import__('re').search(r'_body(_|$)', k) or not os.path.exists(f'{M}/{k}.json'): continue
            es = json.load(open(f'{M}/{k}.json')).get('elements', []); es = [e for e in es if not (e.get('rotation') or {}).get('angle')] or es
            if not es: continue
            big = sorted(es, key=lambda e: -(e['to'][0] - e['from'][0]) * (e['to'][1] - e['from'][1]))[:4]; x0, x1 = min(e['from'][0] for e in big), max(e['to'][0] for e in big); y0, y1 = min(e['from'][1] for e in big), max(e['to'][1] for e in big); cx = (big[0]['from'][0] + big[0]['to'][0]) / 2; w = (big[0]['to'][0] - big[0]['from'][0]); h = y1 - y0; cy = y0 + h * .46; H = h * .36
            z = min(e['from'][2] for e in es if e['from'][0] < cx - w * .12 and e['to'][0] > cx + w * .12 and e['from'][1] < cy + H * .4 and e['to'][1] > cy - H * .4) if any(e['from'][0] < cx - w * .12 and e['to'][0] > cx + w * .12 and e['from'][1] < cy + H * .4 and e['to'][1] > cy - H * .4 for e in es) else big[0]['from'][2]
            out[k] = [round(v, 2) for v in (cx, cy, z, min(w * .36, H * .95), H)]; break
    return out


def eyes(p):
    """two slanted slits, and what's lit round each: [middle x, y, front z, how far apart (the glasses' lenses), tilt]"""
    x, y, z, w = p[:4]; m = []; k = w / 4.5; f = lambda v: max(-16, min(32, v))
    for s in (-1, 1): cx = x + s * w * .5; m += [box((f(cx - 1.05 * k), f(y - .42 * k), f(z - .75 * k)), (f(cx + 1.05 * k), f(y + .42 * k), f(z - .3 * k)), 's', ('z', -s * 20, (cx, y, z)), 15), box((f(cx - .4 * k), f(y - .24 * k), f(z - .85 * k)), (f(cx + .4 * k), f(y + .24 * k), f(z - .4 * k)), 'e', ('z', -s * 20, (cx, y, z)), 15)]
    return m


# (the owner: "Remove the smile on any follower that doesn't have the ability to smile (so pets, robots, etc)": those with a mouth to do it with)
SMILES = ('av', 'casual_av', 'as', 'au', 'ce', 'cec2', 'cf', 'cg', 'dm', 'dw', 'ee', 'ek', 'em', 'emkw', 'hr', 'kb', 'kt', 'lb', 'le', 'relax_le', 'mz', 'nb', 'pq', 'pt', 'sv', 'tu', 'vv', 'al')
def happy(p, smile=True, els=()):
    """7.5: purified. The owner: "a light blush on its cheeks, and an ever so faint smile", and, once the eyes had been turned over: "Don't let the eyes change orientation, actually. It looks angry now. But a smile with the same rotation makes it look repentant": its own two eyes, just as they slope, blue; a blush under each; and a smile that's hardly there"""
    x, y, z, w = p[:4]; m = []; k = w / 4.5; f = lambda v: max(-16, min(32, round(v, 3))); B = lambda a, b, t, rot=None, light=0: m.append(box((f(a[0]), f(a[1]), f(a[2])), (f(b[0]), f(b[1]), f(b[2])), t, rot, light))
    def on(x0, x1, y0, y1):                              # (the owner: "Can u have the blush and mouth sit flatly on the face instead of poking out": where its face is, just there)
        c = [e['from'][2] for e in els if not (e.get('rotation') or {}).get('angle') and e['from'][0] < x1 - .02 and e['to'][0] > x0 + .02 and e['from'][1] < y1 - .02 and e['to'][1] > y0 + .02]
        return min(c) if c else z - .06 * k
    def flat(x0, x1, y0, y1, t):
        n = 3 if x1 - x0 > .6 * k else 1
        for i in range(n): a, b = x0 + (x1 - x0) * i / n, x0 + (x1 - x0) * (i + 1) / n; q = on(a, b, y0, y1); m.append(dict(box((f(a), f(y0), f(q - .035)), (f(b), f(y1), f(q - .02)), t, None, 15), faces={'north': {'texture': '#' + t, 'uv': [0, 0, 16, 16]}}))
    for s in (-1, 1):
        cx = x + s * w * .5; o = ('z', -s * 20, (f(cx), f(y), f(z)))
        B((cx - 1.0 * k, y - .46 * k, z - .75 * k), (cx + 1.0 * k, y + .46 * k, z - .3 * k), 'ps', o, 15); B((cx - .42 * k, y - .26 * k, z - .85 * k), (cx + .42 * k, y + .26 * k, z - .4 * k), 'pe', o, 15)
        flat(cx - .75 * k + s * .3 * k, cx + .75 * k + s * .3 * k, y - 1.62 * k, y - 1.0 * k, 'pb')
    for a, b, h in () if not smile else ((-.95, -.55, -1.71), (-.55, .55, -1.95), (.55, .95, -1.71)): flat(x + a * k, x + b * k, y + h * k, y + (h + .24) * k, 'pm')
    return m


ESS = ['.....a......', '....aba.....', '....aba.....', '...abcba....', '..abccdba...', '..abcddcba..', '.abcrrrrcba.', '.abrrwwrrba.', '.abcrrrrcba.', '..abcddcba..', '...abbbba...', '....aaaa....']
TET = ['...gggggg...', '..gyyyyyyg..', '...gggggg...', '....abba....', '...abccba...', '..abcrrcba..', '..abrwwrba..', '...abccba...', '....abba....', '...gggggg...', '..gyyyyyyg..', '...gggggg...']
COL = {'a': '#0a060e', 'b': '#2a1230', 'c': '#4a2050', 'd': '#7a3a6a', 'r': '#e01a34', 'w': '#ffd8d0', 'g': '#5a4a5e', 'y': '#a890ac'}


# ================================================================================================ its voice
def snd(n): return np.zeros(int(SR * n))
def env(x, a, d): n = len(x); t = np.arange(n) / SR; return x * np.minimum(1, t / max(a, 1e-4)) * np.exp(-np.maximum(0, t - a) / d)
def noise(n, seed): return np.random.default_rng(seed).standard_normal(int(SR * n))
def low(x, c):
    f = np.fft.rfftfreq(len(x), 1 / SR); return np.fft.irfft(np.fft.rfft(x) / (1 + (f / c) ** 4), len(x))
def band(x, lo, hi): f = np.fft.rfftfreq(len(x), 1 / SR); return np.fft.irfft(np.fft.rfft(x) * ((f > lo) & (f < hi)), len(x))
def tone(n, f0, f1=None, wob=0, rate=5, shape=1.0): t = np.arange(int(SR * n)) / SR; f = f0 * (np.exp(np.log((f1 or f0) / f0) * (t / n) ** shape)) * (1 + wob * np.sin(2 * np.pi * rate * t)); return np.sin(2 * np.pi * np.cumsum(f) / SR)
def choir(n, notes, seed, breath=.12):
    """voices, a lot of them, none quite in tune: an 'ah' made of a buzz with three of a throat's own notes brought out"""
    r = np.random.default_rng(seed); out = snd(n); t = np.arange(int(SR * n)) / SR
    for f in notes:
        for _ in range(5): g = f * (1 + r.normal(0, .006)); ph = 2 * np.pi * np.cumsum(g * (1 + .005 * np.sin(2 * np.pi * r.uniform(4, 6) * t + r.uniform(0, 6)))) / SR; out += 2 * ((ph / (2 * np.pi)) % 1) - 1
    out = band(out, 300, 700) * 1.5 + band(out, 900, 1300) * .8 + band(out, 2300, 2700) * .25 + low(out, 260) * .5; return out / np.abs(out).max() + breath * band(noise(n, seed + 9), 800, 3000) / 3
def hall(x, n=1.2, k=.35, seed=1): ir = noise(n, seed) * np.exp(-np.arange(int(SR * n)) / SR / (n * .28)); ir = low(ir, 3800); m = len(x) + len(ir) - 1; w = np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(ir, m), m); w /= np.abs(w).max() + 1e-9; y = np.zeros(m); y[:len(x)] = x * (1 - k); return y + w * k
def rev(x): return x[::-1].copy()
def mixd(*a): n = max(len(x) for x in a); o = np.zeros(n); [o.__setitem__(slice(0, len(x)), o[:len(x)] + x) for x in a]; return o
def at(x, s): return np.concatenate([snd(s), x])


def sounds():
    A = {}; bell = lambda f, n: sum(env(tone(n, f * k), .002, n * d) * g for k, d, g in ((1, .45, 1), (2.01, .3, .5), (2.76, .22, .45), (5.4, .1, .25), (.5, .5, .6)))
    A['rise'] = hall(mixd(env(low(noise(3.2, 2), 150) * 3, 1.6, 1.0), choir(3.2, (73.4, 77.8, 110), 3) * np.linspace(0, 1, int(SR * 3.2)) ** 1.6 * .8, at(rev(env(bell(196, 1.6), .002, .6)) * .5, 1.5)), 1.8, .4)
    A['whisper'] = hall(sum(at(env(band(noise(.32, 20 + i), 1800 + 300 * (i % 3), 5200), .08, .1), .12 * i + .05 * (i % 2)) if False else np.pad(at(env(band(noise(.32, 20 + i), 1800 + 300 * (i % 3), 5200), .08, .1), .14 * i), (0, int(SR * 2) - len(at(env(band(noise(.32, 20 + i), 1800 + 300 * (i % 3), 5200), .08, .1), .14 * i)))) for i in range(10)), 1.4, .5)
    A['lance'] = hall(mixd(env(tone(.5, 1900, 240, shape=.5) * .5, .004, .12), env(band(noise(.5, 5), 1500, 7000), .004, .07) * .5, env(tone(.5, 95, 40), .003, .16)), .6, .25)
    A['draw'] = hall(rev(env(mixd(bell(311, 1.1), bell(329.6, 1.1) * .8), .002, .5)) * .8, .7, .3)
    A['moon'] = hall(mixd(env(band(noise(.9, 6), 300, 2600) * (1 + .8 * np.sin(2 * np.pi * 9 * np.arange(int(SR * .9)) / SR)), .12, .26), env(tone(.9, 330, 150, .02, 7) * .5, .06, .3), env(bell(987, .9), .002, .2) * .22), .9, .3)
    A['claw'] = hall(mixd(env(low(noise(.8, 7), 260) * 3.4, .01, .2), env(tone(.8, 70, 34), .004, .3), sum(np.pad(at(env(band(noise(.09, 40 + i), 900, 4200), .002, .02), .05 + i * .045), (0, 9000)) [:int(SR * .8)] if False else np.pad(at(env(band(noise(.09, 40 + i), 900, 4200), .002, .02), .05 + i * .045), (0, int(SR * .8) - len(at(env(band(noise(.09, 40 + i), 900, 4200), .002, .02), .05 + i * .045)))) for i in range(6)) * .5), .8, .25)
    A['sun'] = hall(mixd(choir(3.0, (55, 58.3, 82.4, 116.5), 8) * np.linspace(.1, 1, int(SR * 3)) ** 2, env(tone(3.0, 36, 74, .01, 11), 2.6, 1) * .8, band(noise(3.0, 9), 2000, 7000) * np.linspace(0, .4, int(SR * 3)) ** 2), 1.0, .3)
    A['burst'] = hall(mixd(env(low(noise(1.8, 10), 420) * 4, .003, .4), env(tone(1.8, 120, 26, shape=.4) * 1.4, .003, .6), env(choir(1.8, (146.8, 155.6, 220, 233), 11), .01, .5) * .8, env(band(noise(1.8, 12), 2500, 9000), .002, .1) * .5), 2.0, .4)
    A['mirror'] = hall(mixd(sum(np.pad(at(env(bell(f, .7), .002, .2), i * .07), (0, int(SR * 1.2) - len(at(env(bell(f, .7), .002, .2), i * .07)))) for i, f in enumerate((1244.5, 1174.7, 932.3, 880, 698.5, 622.3))) * .5, rev(env(band(noise(1.2, 13), 3000, 9000), .002, .3)) * .35), 1.2, .45)
    A['scream'] = hall(mixd(env(choir(1.7, (415, 440, 466, 622), 14, .4), .05, .6), env(tone(1.7, 1250, 420, .05, 13) * .35, .05, .5), env(low(noise(1.7, 15), 500) * 2, .02, .4)), 1.5, .4)
    A['hit'] = hall(mixd(env(tone(.4, 160, 48), .002, .12) * 1.2, env(band(noise(.4, 16), 700, 3600), .002, .05), env(rev(tone(.4, 700, 220)) * .25, .02, .1)), .5, .2)
    A['die'] = hall(mixd(env(choir(2.8, (220, 207.6, 146.8, 73.4), 17) * np.linspace(1, .2, int(SR * 2.8)), .02, 1.0), env(tone(2.8, 240, 30, .03, 6), .01, 1.0) * .7, at(env(bell(146.8, 2.0), .002, .8) * .6, .7)), 2.4, .5)
    A['heart'] = low(mixd(env(tone(.9, 62, 38), .006, .09) * 1.2, at(env(tone(.6, 56, 34), .006, .1), .26)), 400)
    A['bind'] = hall(mixd(sum(np.pad(at(env(bell(f, 1.6), .002, .5), i * .16), (0, int(SR * 2.8) - len(at(env(bell(f, 1.6), .002, .5), i * .16)))) for i, f in enumerate((146.8, 174.6, 220, 293.7))) * .6, env(choir(2.8, (73.4, 110, 146.8), 18), .8, 1.0) * .6), 2.0, .45)
    # 6.7: it comes; it gets worse; it goes ("spooky ambience", "goopy sludge")
    T4 = np.arange(int(SR * 4)) / SR; A['wake'] = hall(mixd(choir(4, (55, 58.3, 77.8, 110), 41) * np.linspace(0, 1, len(T4)) ** 2, env(low(noise(4, 42), 90) * 4, 3.0, .6), at(env(bell(146.8, 2), .002, .7) * .4, 1), at(env(bell(155.6, 2), .002, .7) * .4, 2), at(rev(env(band(noise(1.5, 43), 1500, 8000), .002, .4)) * .5, 2.45)), 1.6, .4)
    A['rage'] = hall(mixd(env(choir(2.6, (92.5, 98, 146.8, 155.6, 207.7), 44, .5), .03, .9) * 1.2, env(np.tanh((tone(2.6, 190, 62, .06, 23) + tone(2.6, 97, 40, .05, 17)) * 3), .02, .8), env(low(noise(2.6, 45), 700) * 3, .02, .5), env(band(noise(2.6, 46), 1800, 7000), .01, .25) * .6), 1.8, .35)
    A['ooze'] = hall(sum(np.pad(at(env(tone(.22, 150 + 70 * (i * 5 % 4), 60 + 30 * (i % 3), .2, 30), .02, .05) + env(low(noise(.22, 50 + i), 900) * 1.4, .015, .035), i * .13 + .03 * (i % 2)), (0, int(SR * 1.5) - len(at(snd(.22), i * .13 + .03 * (i % 2))))) for i in range(9)), .5, .25)
    A['blaze'] = hall(mixd(env(low(noise(1.2, 60), 700) * 3, .05, .3), env(band(noise(1.2, 61), 900, 5000) * (np.random.default_rng(5).random(int(SR * 1.2)) > .985) * 6, .01, .5), env(tone(1.2, 60, 110), .04, .2) * .7), .8, .3)
    A['lash'] = hall(mixd(env(band(noise(.6, 62), 500, 3800) * np.linspace(.2, 1, int(SR * .6)) ** 2, .16, .05), at(env(tone(.4, 130, 38), .002, .09) * 1.3 + env(low(noise(.4, 63), 1400) * 2, .001, .04), .2)), .6, .25)
    A['hands'] = hall(mixd(env(band(noise(.34, 64), 700, 3000), .05, .06), env(tone(.34, 260, 90, .1, 20), .02, .08) * .7), .5, .3)
    n = 8.0; tt = np.arange(int(SR * n)) / SR; q = low(noise(n, 65), 140) * 3 * (.6 + .4 * np.sin(2 * np.pi * tt / 4)) + choir(n, (36.7, 38.9, 55), 66, .05) * .7 * (.5 + .5 * np.sin(2 * np.pi * tt / 8 - 1.57)) + band(noise(n, 67), 2200, 4200) * .10 * np.maximum(0, np.sin(2 * np.pi * tt / 2.7)) ** 6; A['dread'] = hall(q * np.minimum(1, np.minimum(tt / 1.2, (n - tt) / 1.2)), 1.5, .4)
    up = lambda fs, n, d: sum(np.pad(at(env(bell(f, 2.6), .002, .8), i * d), (0, max(0, int(SR * n) - len(at(snd(2.6), i * d)))))[:int(SR * n)] for i, f in enumerate(fs))
    A['holy'] = hall(mixd(env(choir(4.6, (146.8, 220, 293.7, 370, 440), 70, .08), .5, 2.4) * 1.1, up((293.7, 370, 440, 587.3, 740, 880, 1174.7), 4.6, .09) * .30, env(tone(4.6, 73.4), .03, 1.6) * .9, env(low(noise(4.6, 71), 500) * 3, .01, .35) * .8, env(band(noise(4.6, 72), 5000, 14000), .4, 1.2) * .18), 3.0, .45)
    A['parry'] = hall(mixd(env(bell(880, 1.3), .001, .35), env(bell(1318.5, 1.3), .001, .3) * .7, env(tone(1.3, 90, 40), .001, .15) * .8, env(band(noise(1.3, 68), 3000, 12000), .001, .04) * .8), 1.0, .3)
    # 7.5: purified. (The owner: "the purified shiny has calming, nice sound effects (when summoned and departed too)"): a harp and a music box, in D, and nothing low in any of it
    box_ = lambda f, n: env(tone(n, f), .003, n * .34) + env(tone(n, f * 2), .002, n * .2) * .42 + env(tone(n, f * 3.0), .001, n * .09) * .16 + env(tone(n, f * 5.02), .001, n * .04) * .06
    harp = lambda fs, n, d, g=None: sum(np.pad(at(box_(f, 1.9) * (g[i] if g else 1), i * d), (0, max(0, int(SR * n) - len(at(snd(1.9), i * d)))))[:int(SR * n)] for i, f in enumerate(fs)); soft = lambda n, fs, a, d, seed: env(choir(n, fs, seed, .05), a, d)
    A['pure_come'] = hall(mixd(harp((293.7, 370, 440, 587.3, 740, 880, 1174.7, 1480), 4.2, .17) * .55, soft(4.2, (293.7, 370, 440), .9, 2.2, 80) * .5, at(harp((1760, 2349.3), 2.2, .12) * .2, 1.6)), 3.2, .5)
    A['pure_go'] = hall(mixd(harp((1174.7, 880, 740, 587.3, 440, 587.3), 4.2, .27) * .5, soft(4.2, (220, 293.7, 370), .5, 2.0, 81) * .45, at(harp((1174.7, 1480, 1760, 2349.3), 2.4, .1) * .16, 1.75)), 3.4, .52)
    A['pure_hum'] = hall(mixd(harp((587.3, 880), 1.9, .16) * .5, soft(1.9, (293.7, 440), .3, .8, 82) * .35), 2.0, .5); A['pure_draw'] = hall(harp((880, 1174.7, 1480), 1.9, .07) * .45, 1.4, .45); A['pure_star'] = hall(harp((1760, 2217.5, 2637), 1.9, .035) * .4, 1.3, .45)
    A['pure_hold'] = hall(mixd(soft(3.4, (220, 293.7, 370, 440), .6, 1.7, 83) * .8, harp((440, 587.3, 740, 880), 3.4, .22) * .4), 2.6, .5); A['pure_rest'] = hall(mixd(harp((740, 587.3, 440, 293.7), 3.4, .42) * .5, soft(3.4, (146.8, 220, 293.7), .4, 1.6, 84) * .4), 3.0, .55)
    # Axiom's: the outboard (a big four stroke, a third of a second of it), the screw under water, a ping, a tube emptied
    t = np.arange(int(SR * .42)) / SR; put4 = sum(np.sin(2 * np.pi * 46 * k * t + k * k * .7) / k ** .75 for k in range(1, 16)); A['axiom/motor'] = np.tanh((put4 * (1 + .35 * np.sin(2 * np.pi * 23 * t)) + band(noise(.42, 31), 200, 1600) * .8) * .5) * np.minimum(1, np.minimum(t / .04, (t[-1] - t) / .05))
    A['axiom/screw'] = low(band(noise(.45, 32), 60, 700) * (1 + .7 * np.sin(2 * np.pi * 15 * np.arange(int(SR * .45)) / SR)) * 2 + tone(.45, 88) * .6, 900) * np.minimum(1, np.minimum(np.arange(int(SR * .45)) / SR / .06, (.45 - np.arange(int(SR * .45)) / SR) / .06))
    A['axiom/sonar'] = hall(env(tone(1.0, 1480, 1440), .004, .22), 2.0, .55); A['axiom/torpedo'] = hall(mixd(env(low(noise(1.1, 33), 500) * 3, .01, .16), env(band(noise(1.1, 34), 500, 2600), .08, .35) * .6, env(tone(1.1, 120, 60), .01, .3)), .8, .3)
    return A


def pure(rp, here):
    """7.5: the Shadow purified: every dark part's twin (dsp_<part>: the dark one, in the other skin), its drips, its pool and its lance, and the faces"""
    M = f'{rp}/assets/bm/models/item'; I = f'{rp}/assets/bm/items'; jd = lambda o, f: json.dump(o, open(f, 'w'), separators=(',', ':')); n = 0; item = lambda k: jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{k}'}}, f'{I}/{k}.json')
    for q in sorted(os.listdir(M)):
        if q.startswith('dsk_'): k = q[4:-5]; jd({'parent': f'bm:item/dsk_{k}', 'textures': {'k': 'bm:block/dsh_pure', 'particle': 'bm:block/dsh_pure'}}, f'{M}/dsp_{k}.json'); item('dsp_' + k); n += 1
    for k in ('drip', 'pool', 'lance'): jd({'parent': f'bm:item/dsh_{k}', 'textures': {'v': 'bm:block/dsh_pvoid', 's': 'bm:block/dsh_pseam', 'particle': 'bm:block/dsh_pvoid'}}, f'{M}/dsp__{k}.json'); item('dsp__' + k); n += 1
    # ("perhaps also add a faint halo above its head": a square ring of light, the corners off it, that you can see through)
    o_, i_ = 7, 5.4; H = [box((8 - 4.4, 7.7, 8 + a), (8 + 4.4, 8.3, 8 + b), 'h', None, 15) for a, b in ((-o_, -i_), (i_, o_))] + [box((8 + a, 7.7, 8 - 4.4), (8 + b, 8.3, 8 + 4.4), 'h', None, 15) for a, b in ((-o_, -i_), (i_, o_))] + [box((8 + sx * 5.2 - .95, 7.7, 8 + sz * 5.2 - .95), (8 + sx * 5.2 + .95, 8.3, 8 + sz * 5.2 + .95), 'h', None, 15) for sx in (-1, 1) for sz in (-1, 1)]
    [e_.update(shade=False) for e_ in H]; jd({'textures': {'h': 'bm:block/dsh_phalo', 'particle': 'bm:block/dsh_phalo'}, 'elements': H}, f'{M}/dsp__halo.json'); item('dsp__halo'); n += 1
    # ("No gaping stomach teeth in purified shiny form. Nor tentacles. Replaced with nice versions": a star, that it throws; and the light it comes and goes in)
    ST = [box((8 - w, 8 - h_, 8 - d_), (8 + w, 8 + h_, 8 + d_), t, ('z', q, (8, 8, 8)), 15) for w, h_, d_, t, q in ((1.1, 7, 1.0, 'y', 0), (7, 1.1, 1.0, 'y', 0), (2.3, 4, 1.4, 'w', 0), (4, 2.3, 1.4, 'w', 0), (.8, 4.2, .8, 'b', 45), (4.2, .8, .8, 'b', 45))]; jd({'textures': {'y': 'bm:block/dsh_pblush_y', 'w': 'bm:block/dsh_peye', 'b': 'bm:block/dsh_pvoid', 'particle': 'bm:block/dsh_peye'}, 'elements': ST}, f'{M}/dsp__star.json'); item('dsp__star')
    jd({'parent': 'bm:item/dsh_beam', 'textures': {k: 'bm:block/dsh_phalo' for k in ('h', 'i', 'j', 'particle')}}, f'{M}/dsp__beam.json'); item('dsp__beam'); n += 2
    ev = {**json.load(open(here + '/mod/src/main/resources/data/bmcompanion/eyes.json')), **MORE_EYES}; tx = {'ps': 'bm:block/dsh_pseam', 'pe': 'bm:block/dsh_peye', 'pb': 'bm:block/dsh_pblush', 'pm': 'bm:block/dsh_psmile', 'particle': 'bm:block/dsh_pseam'}
    # 8.3d: Keep only the blue eyes and blush on the purified Shadow — smile removed!
    for h, v in ev.items(): jd({'textures': tx, 'elements': happy(v, False, json.load(open(f'{M}/dsk_{h}.json')).get('elements', []) if os.path.exists(f'{M}/dsk_{h}.json') else ())}, f'{M}/dsp_eyes_{h}.json'); item('dsp_eyes_' + h); n += 1
    return n


def apply(rp, assets):
    """rp: the resource pack; assets: the mod's own (its sounds)"""
    T = f'{rp}/assets/bm/textures/block'; M = f'{rp}/assets/bm/models/item'; I = f'{rp}/assets/bm/items'; n = 0; jd = lambda o, f: json.dump(o, open(f, 'w'), separators=(',', ':'))
    for k, im in tex().items():
        im.save(f'{T}/{k}.png')
        if im.height > im.width: jd({'animation': {'frametime': 6, 'interpolate': True} if k == 'dsh_pure' else {'interpolate': True, 'frames': [{'index': 0, 'time': 420}] + [{'index': i, 'time': 4} for i in range(1, 8)] + [{'index': 8, 'time': 90}] + [{'index': i, 'time': 4} for i in range(7, 0, -1)]} if k == 'dsh_psmile' else {'frametime': 2}}, f'{T}/{k}.png.mcmeta')
    tx = {'v': 'bm:block/dsh_void', 's': 'bm:block/dsh_seam', 'c': 'bm:block/dsh_fire', 'e': 'bm:block/dsh_eye', 'y': 'bm:block/ax_y', 'b': 'bm:block/ax_b', 'k': 'bm:block/ax_k', 'g': 'bm:block/ax_g', 't': 'bm:block/dsh_tooth', 'f': 'bm:block/dsh_blaze', 'h': 'bm:block/dsh_holy', 'i': 'bm:block/dsh_holy1', 'j': 'bm:block/dsh_holy2', 'particle': 'bm:block/dsh_void'}; ms = models()
    here = os.path.dirname(os.path.abspath(__file__)); ms.update({'dsh_eyes_' + k: eyes(v) for k, v in json.load(open(here + '/mod/src/main/resources/data/bmcompanion/eyes.json')).items()})
    for h, v in MORE_EYES.items(): ms['dsh_eyes_' + h] = eyes(v)
    for b, v in bellies(rp, here).items(): ms.update({f'dsh_gut{i}_{b}': gut(v, i) for i in (1, 2, 3)})
    for k, els in ms.items(): use = {f['texture'][1:] for e in els for f in e['faces'].values()}; jd({'textures': {a: b for a, b in tx.items() if a in use or a == 'particle'}, 'elements': els}, f'{M}/{k}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{k}'}}, f'{I}/{k}.json'); n += 1
    for k, m in skins(rp, here).items(): jd(m, f'{M}/{k}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{k}'}}, f'{I}/{k}.json'); n += 1
    n += pure(rp, here)
    os.makedirs(f'{rp}/assets/bm/textures/item', exist_ok=True)
    for k, rows in (('shadow_essence', ESS), ('shadow_tether', TET)):
        im = Image.new('RGBA', (16, 16)); [put(im, 2 + x, 2 + y, COL[ch]) for y, r in enumerate(rows) for x, ch in enumerate(r) if ch != '.']; im.save(f'{rp}/assets/bm/textures/item/{k}.png'); jd({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'bm:item/{k}'}}, f'{M}/{k}.json'); jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{k}'}}, f'{I}/{k}.json'); n += 1
    D = f'{assets}/sounds/shadow'; os.makedirs(D, exist_ok=True); os.makedirs(f'{assets}/sounds/axiom', exist_ok=True); names = []
    for k, x in sounds().items():
        if os.path.exists(f'{assets}/sounds/{k if "/" in k else "shadow/" + k}.ogg'): names.append(k if '/' in k else 'shadow/' + k); continue                    # (made already: take the file away to have it made again)
        x = np.tanh(x / (np.abs(x).max() + 1e-9) * 1.5) * .86; f = int(SR * .03); x[-f:] *= np.linspace(1, 0, f); q0 = k if '/' in k else 'shadow/' + k; names.append(q0); w = f'{assets}/sounds/{q0}.wav'
        with wave.open(w, 'wb') as q: q.setnchannels(1); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x * 32000).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '3', f'{assets}/sounds/{q0}.ogg'], check=True); os.remove(w); n += 1
    import night_music; [night_music.make(n, f'{assets}/sounds/night/{n}.ogg') for n in night_music.ALL if not os.path.exists(f'{assets}/sounds/night/{n}.ogg')]                    # (6.6)
    import rage_music; [rage_music.make(n, assets) for n, (q, _) in rage_music.ALL.items() if not os.path.exists(f'{assets}/sounds/{q}.ogg')]                    # (6.7)
    if not os.path.exists(f'{assets}/sounds/shadow/battle.ogg'): import shadow_music; shadow_music.make(f'{assets}/sounds/shadow/battle.ogg')          # (6.5b)
    print('shadow_art:', n)
    f = f'{assets}/sounds.json'; j = json.load(open(f)) if os.path.exists(f) else {}; j.update({q.replace('/', '.'): {'sounds': [f'bmcompanion:{q}']} for q in names}); j.update({f'night.{n}': {'sounds': [{'name': f'bmcompanion:night/{n}', 'stream': True}]} for n in ('blood', 'lucky', 'invasion', 'dread')}); j.update({q.replace('/', '.'): {'sounds': [{'name': f'bmcompanion:{q}', 'stream': True}]} for q, _ in rage_music.ALL.values()}); j['shadow.battle'] = {'sounds': [{'name': 'bmcompanion:shadow/battle', 'stream': True}]}; json.dump(j, open(f, 'w'), indent=1); return names


if __name__ == '__main__': print(apply(sys.argv[1], sys.argv[2]))
