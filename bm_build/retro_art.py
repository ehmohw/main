"""5.5: RETRO OUTFITS, found by taking them out alongside the Glitch. The owner, of eight ideas after classic games: "I like all 8 ... Incorporate for the different followers. Leo should be Link."
  rt Retro Hero, each one's own: Leo the forest hero (a green tunic, a long green cap, a shield on his back), Celi the space bounty hunter (armor, a visor, an arm cannon), Queen Pearl and Ava two plumbers (a cap, overalls, white gloves), Emma the monster trainer
  (a cap, a vest, capsules on her belt), Cecil the professor who gives her them, Democratus the blue robot. rp Adventuring Party: a white mage, a black mage, a knight, a bard, a rogue, a pirate. gz Ghost Maze: hoodies with eyes. g4 Four-Shade: what they always wear, in four greens.
join(fits2_art) puts them into its tables; its apply makes them. four(A) is the greens."""
import copy, glob, json, os, re
from PIL import Image

NEW = ('rt', 'rp', 'gz', 'g4')
PIC = {'capsule': '.#####.|##ooo##|#######|..oOo..|ooooooo|ooooooo|.ooooo.', 'pipe': '.......|#######|#oo...#|#######|.#o..#.|.#o..#.|.#o..#.', 'bolt8': '...###.|..###..|.####..|#######|..####.|..###..|.###...', 'triforce': '.......|...#...|..#o#..|.#####.|#o#.#o#|#######|.......',
       'note8': '..#####|..#...#|..#...#|..#...#|.##..##|###.###|.#...#.', 'cross8': '...#...|..###..|...#...|.#####.|...#...|..###..|...#...', 'maze': '#######|#..o..#|#.###.#|o.#.#.o|#.###.#|#..o..#|#######', 'boo8': '..###..|.#####.|#oo#oo#|#######|#######|#######|#.#.#.#'}
PAL = {
    'rt': dict(emma=('#f2f2ee', '#3a6ab0', '#f0584a', '#ffffff', '#f0584a', 'capsule'), celi=('#e07a28', '#a83a22', '#6aff9a', '#e8fff0', '#f0b030', 'bolt8'), ava=('#3aa05a', '#2c4a9a', '#f0c040', '#fff2b0', '#f0c040', 'pipe'), pearlq=('#d83a3a', '#2f62c0', '#f0c040', '#fff2b0', '#f0c040', 'pipe'),
               leo=('#4a9a3c', '#e8e0c8', '#f0c040', '#fff2b0', '#7a4a28', 'triforce'), cecil=('#f0f0ec', '#d8dce0', '#e04a48', '#ffffff', '#4a6a9a', 'capsule')),
    'rp': dict(emma=('#fbf6ee', '#f4ecde', '#e0403a', '#ffb0a0', '#e0403a', 'cross8'), celi=('#6a7a44', '#4a3a2a', '#d8b878', '#fff0c8', '#7a4a2a', 'bow8' if False else 'leaf'), ava=('#7a3a9a', '#d8a040', '#f0d060', '#fff4c0', '#f0d060', 'note8'), pearlq=('#f8f0e0', '#26406a', '#f0c040', '#fff2b0', '#b03038', 'anchor'),
               leo=('#a8b4c4', '#5a6a80', '#d83a3a', '#ffc0b0', '#e0c060', 'cross8'), cecil=('#2a3a7a', '#1c2856', '#f0d050', '#fff8c0', '#e0b848', 'moon')),
    'gz': dict(emma=('#ff9ac8', '#f078b0', '#ffffff', '#2a4ae0', '#ffd0e4', 'boo8'), celi=('#4ad8e8', '#2ab0c8', '#ffffff', '#2a4ae0', '#a8f4fc', 'boo8'), ava=('#ffb04a', '#f0903a', '#ffffff', '#2a4ae0', '#ffd8a0', 'boo8'), pearlq=('#f04848', '#d03038', '#ffffff', '#2a4ae0', '#ffa8a0', 'boo8'),
               leo=('#f8d83a', '#e0b828', '#2a2430', '#fff8c0', '#fff0a0', 'maze'), cecil=('#2a48d8', '#1c30a8', '#ffc8b0', '#ffffff', '#8aa0ff', 'boo8')),
}
CUT = {
    'rt': dict(_=('long', 'skirt', 'collar', ()), emma=('short', 'shorts', 'collar', ('belt',)), celi=('long', 'shorts', 'roll', ('belt',)), ava=('long', 'shorts', 'collar', ()), pearlq=('long', 'shorts', 'collar', ()), leo=('long', 'tunic', 'open', ('belt',))),
    'rp': dict(_=('long', 'skirt', 'collar', ('belt',)), emma=('long', 'skirt', 'round', ('sash', 'petti')), celi=('long', 'shorts', 'roll', ('belt',)), ava=('puff', 'skirt', 'collar', ('belt',)), pearlq=('puff', 'skirt', 'open', ('belt',)), leo=('long', 'tunic', 'roll', ('belt', 'cape'))),
    'gz': dict(_=('long', 'skirt', 'roll', ()), celi=('long', 'shorts', 'roll', ()), leo=('long', 'suit', 'roll', ())),
}
GREEN = ((15, 56, 15), (48, 98, 48), (139, 172, 15), (186, 208, 60))


def sew(s, who, r, row, Cloth):
    """the cloth of it: r as fits2_art.cloths gives it (t sleeves, f front, s below, l trim, x another, e lit)"""
    c0, below, c1, c2, tr, pic = row; t, f, k, l, x = (r[a] for a in 'tfslx')
    pix = lambda c, n=4, v=9: [c.shade(a, b, v if (a // n + b // n) % 2 else -v) for a in range(64) for b in range(64)]                # (big square stitches: it's off an old screen)
    if s == 'rt':
        if who in ('ava', 'pearlq'):                                                    # overalls
            [f.put(a, b, below, 0, 1) for a in range(64) for b in range(26, 64)]; [f.put(a, b, below, 6, 1) for a in list(range(10, 18)) + list(range(46, 54)) for b in range(0, 27)]; [f.put(a, b, below, 4, 1) for a in range(16, 48) for b in range(16, 27)]
            [[f.put(cx + i, 18 + j, '#ffe25a', 14 - 5 * (abs(i) + abs(j)), 1) for i in range(-3, 4) for j in range(-3, 4) if abs(i) + abs(j) < 5] for cx in (14, 49)]; f.pic(pic, 25, 34, c1, c2, 2); [k.put(a, b, below, 16, 1) for a in (15, 47) for b in range(64) if b % 4 < 2]; [x.put(a, b, '#ffffff', 0, 1) for a in range(64) for b in range(64)]; pix(x, 8, 4)
            [t.put(a, b, '#ffffff', 0, 1) for a in range(64) for b in range(50, 64)]; [t.put(a, 50, '#c8c8d0', 0, 1) for a in range(64)]
        elif who == 'emma': f.pic(pic, 40, 12, c1, c2, 1); k.stripes('#2c5490', 16, 3); k.band(54, 6, c1, c2, 'dot'); [x.put(a, b, c1, 0, 1) for a in range(64) for b in range(64)]; pix(x, 8, 5); [x.put(a, b, '#ffd24a', 0, 1) for a in range(64) for b in (6, 7)]
        elif who == 'celi':
            for c in (t, f, k): [c.shade(a, b, 22 if b % 16 < 2 else -20 if b % 16 > 13 else 0) for a in range(64) for b in range(64)]; [c.shade(a, b, -18) for a in (0, 31, 32, 63) for b in range(64)]
            f.pic(pic, 22, 10, c1, c2, 3); [f.put(a, b, tr, 0, 1) for a in range(64) for b in range(44, 50)]; [[k.put(a, b, c1, 0, .9) for a in range(64)] for b in (30, 31)]; [x.put(a, b, tr, 0, 1) for a in range(64) for b in range(64)]; pix(x, 16, 8)
        elif who == 'leo': [c.shade(a, b, -8 if (a * 3 + b * 5) % 13 < 3 else 3) for c in (t, f) for a in range(64) for b in range(64)]; [t.put(a, b, below, 0, 1) for a in range(64) for b in range(26, 64)]; [f.put(a, b, '#c8a860', 0, 1) for a in range(28, 36) for b in range(0, 12)]; f.band(58, 5, '#3a7a2e'); [x.put(a, b, '#8a5a30', 0, 1) for a in range(64) for b in range(64)]; x.stripes('#6a4020', 8, 1)
        elif who == 'cecil': f.pic(pic, 8, 14, c1, c2, 2); [[f.put(a, b, '#c0c8d0', 0, 1) for a in (31, 32)] for b in range(64)]; [f.put(38, b, tr, 0, 1) for b in range(10, 60, 9)]; k.shade(0, 0, 0)
    elif s == 'rp':
        if who == 'emma':
            for c, y0 in ((f, 52), (t, 50), (k, 48)): [c.put(a, b, c1, 0, 1) for a in range(64) for b in range(y0, 62) if (b - y0) >= abs(a % 12 - 6)]
            f.pic(pic, 22, 14, c1, c2, 3); k.gathers()
        elif who == 'cecil': [c.stars(20, (c1, c2)) for c in (t, f, k)]; f.pic(pic, 22, 12, c1, c2, 3)
        elif who == 'ava': [[c.put(a, b, below if (a // 8 + b // 8) % 2 else c0, 0, 1) for a in range(64) for b in range(64)] for c in (t,)]; f.pic(pic, 25, 12, c1, c2, 2); f.band(56, 6, tr, c0, 'dot'); k.pleats(8, 1.2); [k.pic(pic, 4 + i * 16, 26, c0, c1) for i in range(4)]; k.band(54, 6, tr, c0, 'zig')
        elif who == 'pearlq': k.stripes('#1c3052', 16, 4); [t.shade(a, b, 0) for a in (0,) for b in (0,)]; f.pic(pic, 25, 16, tr, c1, 2); k.band(54, 6, c1, c2, 'zig')
        elif who == 'celi': [c.shade(a, b, -9 if (a + b * 2) % 9 < 3 else 3) for c in (t, f, k) for a in range(64) for b in range(64)]; [f.put(a, 6 + (a % 16 > 7) * 3 + b, '#8a5a34', 0, 1) for a in range(64) for b in (0, 1)]; f.pic(pic, 40, 18, c1, c2, 1)
        else:                                                                           # plate and mail
            [t.shade(a, b, 18 if (a + (b // 3) * 2) % 4 < 2 else -16) for a in range(64) for b in range(64)]; [f.put(a, b, '#e8ecf2', -10 if b % 20 < 2 else 0, 1) for a in range(64) for b in range(0, 34)]; f.pic(pic, 22, 10, c1, c2, 3); [f.put(a, b, c1, 0, 1) for a in range(20, 44) for b in range(38, 62)]
    elif s == 'gz':
        for c in (t, f, k): [c.shade(a, b, 6 if (a + b) % 8 < 2 else -2) for a in range(64) for b in range(64)]
        if who == 'leo': [[c.put(a + i, b + j, c1, 0, 1) for i in range(3) for j in range(3)] for c in (f, k) for a in range(4, 64, 12) for b in range(4, 64, 12)]; f.pic(pic, 22, 18, c1, c2, 3)
        else: f.pic(pic, 18, 12, c1, c2, 4)
        [k.put(a, b, '#1a1a2e', 0, 1) for a in range(64) for b in range(58, 64) if (a % 16 - 8) ** 2 / 40 + (b - 57) ** 2 / 30 < 1 and who != 'leo']
        [[c.put(a + i, 57 + j, '#ffe8b0', 0, 1) for i in range(2) for j in range(2)] for c in (t,) for a in range(3, 64, 10)]
    return r


def extras(s, who, w, box, both):
    x0, x1, z0, z1 = w['t']; top, waist = w['top'], w['waist']; m = 8; o = []
    if s == 'rt':
        if who == 'emma':                                                               # a vest, and capsules on her belt
            o += both((x0 - .2, waist - .1, z0 - .3), (x0 + 2.0, top + .1, z1 + .3), 'x') + [box((x0 - .2, waist - .1, z1 + .02), (x1 + .2, top + .1, z1 + .34), 'x')]
            for i in range(3): a = x0 + .7 + i * 1.5; o += [box((a, waist - 1.2, z0 - .8), (a + 1.1, waist - .65, z0 - .1), 'l'), box((a, waist - 1.75, z0 - .8), (a + 1.1, waist - 1.2, z0 - .1), 'f'), box((a + .35, waist - 1.4, z0 - .95), (a + .75, waist - 1.0, z0 - .75), 'x' if False else 'g')]
        elif who == 'celi': o += [box((x0 - .3, top - 4.2, z0 - .7), (x1 + .3, top - .2, z1 + .5), 'x'), box((m - 1.3, top - 3.5, z0 - 1.0), (m + 1.3, top - 1.3, z0 - .6), 'e'), box((x0 + .6, waist, z1 + .3), (x1 - .6, top - .6, z1 + 2.2), 's'), box((x0 + 1.2, top - 1.6, z1 + 2.1), (x1 - 1.2, top - .9, z1 + 2.4), 'e')]
        elif who in ('ava', 'pearlq'): o += both((x0 + .9, waist, z1), (x0 + 1.8, top + .15, z1 + .3), 's') + [box((x0 + .2, waist - .4, z1 + .02), (x1 - .2, waist + 2.0, z1 + .3), 's')]
        elif who == 'leo':                                                              # a shield across his back, and a strap for it
            o += [box((m - 2.9, waist + .2, z1 + .5), (m + 2.9, top + .8, z1 + 1.1), 'x'), box((m - 2.2, waist - 1.2, z1 + .5), (m + 2.2, waist + .4, z1 + 1.1), 'x'), box((m - 3.1, waist + .4, z1 + 1.0), (m - 2.5, top + 1.0, z1 + 1.35), 'g'), box((m + 2.5, waist + .4, z1 + 1.0), (m + 3.1, top + 1.0, z1 + 1.35), 'g'), box((m - 2.9, top + .5, z1 + 1.0), (m + 2.9, top + 1.0, z1 + 1.35), 'g'), box((m - .5, waist, z1 + 1.05), (m + .5, top - .2, z1 + 1.4), 'g'), box((m - 1.6, waist + 1.9, z1 + 1.05), (m + 1.6, waist + 2.9, z1 + 1.4), 'g'),
                  box((m - .45, waist - .2, z0 - .35), (m + .45, top + .4, z0 - .05), 'l', ('z', 34, (m, (top + waist) / 2, z0)))]
    elif s == 'rp':
        if who == 'emma': o += [box((x0 - .3, top - 1.1, z0 - .35), (x1 + .3, top + .2, z1 + .4), 't'), box((m - .8, top - 1.6, z0 - .6), (m + .8, top - .2, z0 - .3), 'e')]
        elif who == 'ava': o += both((x0 - .3, top - 1.0, z0 - .3), (x0 + 1.5, top + .3, z1 + .3), 's') + [box((m - 2.2, waist - .4, z1 + .5), (m + 2.2, waist + 3.4, z1 + 1.7), 's', ('z', 28, (m, waist + 2, z1))), box((m - .5, waist + 3.2, z1 + .8), (m + .5, top + 3.6, z1 + 1.4), 'l', ('z', 28, (m, waist + 2, z1)))]          # (a lute)
        elif who == 'celi': o += [box((x0 + .4, waist + .4, z1 + .3), (x0 + 2.6, top + 1.6, z1 + 1.9), 'l', ('z', -14, (m, waist, z1)))] + [box((x0 + .6 + i * .6, top + 1.4, z1 + .6 + (i % 2) * .5), (x0 + .9 + i * .6, top + 3.0, z1 + .9 + (i % 2) * .5), 'e', ('z', -14, (m, waist, z1))) for i in range(3)] + [box((x0 - .3, top - .9, z0 - .4), (x1 + .3, top + .7, z1 + .4), 's')]
        elif who == 'pearlq': o += [box((m - .45, waist, z0 - .34), (m + .45, top + .5, z0 - .04), 'l', ('z', 36, (m, (top + waist) / 2, z0))), box((x0 - .3, waist - 1.2, z0 - .35), (x1 + .3, waist + .5, z1 + .35), 'l')]
        elif who == 'leo': o += [box((x0 - .3, top - 4.4, z0 - .5), (x1 + .3, top + .1, z1 + .4), 't')]
    elif s == 'gz': o += [box((x0 - .3, top - .8, z1 - 1.0), (x1 + .3, top + .8, z1 + 1.2), 't')] + both((m - 1.6, top - 2.6, z0 - .4), (m - 1.2, top - .4, z0 - .1), 'l') + [box((m - 2.4, waist + .2, z0 - .4), (m + 2.4, waist + 1.9, z0 - .05), 't')]
    return o


# ------------------------------------------------------------------------------------------------ on their heads
def hats(HAT, box, tuck):
    def d(who): _, h, y, top, z0, z1 = HAT[who]; return h, y, top, z0, z1, h / 5.2
    def cap(who):
        h, y, top, z0, z1, k = d(who); return tuck([box((8 - h - .15, y, z0 - .15), (8 + h + .15, top + .5, z1 + .15), 'h'), box((8 - h + .7, top + .4, z0 + .8), (8 + h - .7, top + 1.5 * k, z1 - .8), 'h'), box((8 - h + .5, y - .1, z0 - 2.8 * k), (8 + h - .5, y + .5, z0 + .2), 'h'), box((8 - 1.7 * k, y + .7, z0 - .4), (8 + 1.7 * k, y + 3.0 * k, z0 - .1), 'q'), box((8 - .8 * k, y + 1.2, z0 - .55), (8 + .8 * k, y + 2.4 * k, z0 - .3), 'l')])
    def longcap(who):
        h, y, top, z0, z1, k = d(who); return tuck([box((8 - h - .2, y - .1, z0 - .2), (8 + h + .2, y + 1.0, z1 + .2), 'h'), box((8 - h, y + .8, z0), (8 + h, top + .7, z1), 'h'), box((8 - h * .8, top - .2, z0 + 1.6), (8 + h * .8, top + 1.6, z1 + .9), 'h'), box((8 - h * .62, top - 1.7, z1 - .6), (8 + h * .62, top + 1.1, z1 + 1.9), 'h'), box((8 - h * .46, top - 4.0, z1 + .7), (8 + h * .46, top - .4, z1 + 2.7), 'h', ('x', 12, (8, top - 1, z1 + 1.6))), box((8 - h * .28, top - 6.3, z1 + 1.4), (8 + h * .28, top - 3.7, z1 + 2.8), 'h', ('x', 18, (8, top - 3, z1 + 2)))])
    def visor(who):
        h, y, top, z0, z1, k = d(who); o = [box((8 - h - .35, y + .2, z0 - .35), (8 + h + .35, top + .7, z1 + .35), 'h'), box((8 - h + .8, top + .6, z0 + .8), (8 + h - .8, top + 1.8 * k, z1 - .8), 'h'), box((8 - h + .5, y - .1, z0 - .7), (8 + h - .5, y + 1.9 * k, z0 - .2), 'q'), box((8 - .7, top + .2, z0 - .5), (8 + .7, top + 2.5 * k, z1 + .2), 'l')]
        for a in (-1, 1): x = 8 + a * (h + .5); o.append(box((min(x, x + a * .8), y - 2.2, 6.4), (max(x, x + a * .8), y + 1.6, 9.8), 'l'))
        o[2]['light_emission'] = 9; return tuck(o)
    def cowl(who):
        h, y, top, z0, z1, k = d(who); return tuck([box((8 - h - .5, y + 1.0, z0 - .1), (8 + h + .5, top + .7, z1 + .6), 'h'), box((8 - h - .5, y - 6.6 * k, z1 + .1), (8 + h + .5, y + 1.2, z1 + .7), 'h'), box((8 - h - .55, y - 6.6 * k, z0 + 1.6), (8 - h - .05, y + 1.2, z1 + .4), 'h'), box((8 + h + .05, y - 6.6 * k, z0 + 1.6), (8 + h + .55, y + 1.2, z1 + .4), 'h'), box((8 - h - .62, y + .8, z0 - .3), (8 + h + .62, y + 1.7, z0 + .2), 'l'), box((8 - h - .68, y - 6.6 * k, z0 + 1.45), (8 - h - .1, y + 1.0, z0 + 2.1), 'l'), box((8 + h + .1, y - 6.6 * k, z0 + 1.45), (8 + h + .68, y + 1.0, z0 + 2.1), 'l'), box((8 - h * .5, top + .5, z0 + 3), (8 + h * .5, top + 1.9, z1 + .2), 'h')])
    def feather(who):
        h, y, top, z0, z1, k = d(who); return tuck([box((8 - h - .9 * k, y + .3, z0 - 1.0 * k), (8 + h + .9 * k, y + 1.3, z1 + .9 * k), 'h'), box((8 - h - .1, y + 1.2, z0), (8 + h + .1, top + 1.0, z1), 'h'), box((8 - h - .2, y + 1.2, z0 - .1), (8 + h + .2, y + 1.9, z1 + .1), 'l')] + [box((8 + h - .2, y + 1.6 + i * 1.7 * k, 7.6 + i * 1.0), (8 + h + .4, y + 3.8 * k + i * 1.7 * k, 9.2 + i * 1.0), 'q', ('x', 24, (8, y + 2, 8))) for i in range(4)])
    def knight(who):
        h, y, top, z0, z1, k = d(who); g = .3; o = [box((8 - h - g, y - .2, z0 - g), (8 + h + g, top + .9, z1 + g), 'h'), box((8 - h - g, y - 5.4 * k, z1 - .2), (8 + h + g, y, z1 + g + .1), 'h'), box((8 - h - g - .1, y - .3, z0 - g - .15), (8 + h + g + .1, y + .5, z0 + .2), 'l')]
        for a in (-1, 1): x = 8 + a * (h + .05); o.append(box((min(x, x + a * .45), y - 5.4 * k, z0 + .6), (max(x, x + a * .45), y, z1), 'h'))
        return tuck(o + [box((7.4, top + .8, 5.4), (8.6, top + 3.0, 11.4), 'q'), box((7.5, top - 1.8, 11.2), (8.5, top + 2.4, 13.4), 'q', ('x', 16, (8, top, 11.6)))])
    def boo(who):
        h, y, top, z0, z1, k = d(who); g = .55; o = [box((8 - h - g, y + .3, z0 - g), (8 + h + g, top + 1.0, z1 + g), 'h'), box((8 - h + .6, top + .9, z0 + .7), (8 + h - .6, top + 2.2 * k, z1 - .6), 'h'), box((8 - h - g, y - 4.6 * k, z1 - .3), (8 + h + g, y + .5, z1 + g), 'h')]
        for a in (-1, 1): x = 8 + a * 2.4 * k; o += [box((x - 1.4 * k, y + .9, z0 - g - .3), (x + 1.4 * k, top + .5, z0 - g + .1), 'q'), box((x - .2 * k, y + 1.1, z0 - g - .45), (x + 1.1 * k, y + 2.5 * k, z0 - g - .2), 'd')]; q = 8 + a * (h + .05); o.append(box((min(q, q + a * .5), y - 3.6 * k, z0 + 2.4), (max(q, q + a * .5), y + .5, z1), 'h'))
        return tuck(o)
    def straw(who):                                                                     # (the black mage's: wide, and a crooked point)
        h, y, top, z0, z1, k = d(who); z = (z0 + z1) / 2; w = lambda a, p, q, c, dz=0: box((8 - a * h, p, z + dz - a * h), (8 + a * h, q, z + dz + a * h), c); return tuck([w(1.95, y - .2, y + .5, 'h'), w(2.05, y - .1, y + .2, 'l'), w(1.12, y + .4, top + 1.2, 'h'), w(1.2, y + .5, y + 1.5, 'l'), w(.82, top + 1.0, top + 3.0, 'h', .6), w(.52, top + 2.8, top + 4.6, 'h', 1.6), w(.28, top + 4.2, top + 5.6, 'h', 3.0)])
    return dict(cap=cap, longcap=longcap, visor=visor, cowl=cowl, feather=feather, knight=knight, boo=boo, straw=straw)


def join(M):
    """into fits2_art's tables"""
    M.F.PIC.update({k: v.split('|') for k, v in PIC.items()}); M.NEW += NEW; M.PAL.update(PAL); M.CUT.update(CUT); H = hats(M.HAT, M.box, M.tuck); each = M.each; none = M.none
    M.HATS['rt'] = (each(dict(_=H['cap'], leo=H['longcap'], celi=H['visor'], cecil=none)), dict(emma='#f0584a', celi='#c8402a', ava='#3aa05a', pearlq='#d83a3a', leo='#4a9a3c', cecil='#f0f0ec'))
    M.HATS['rp'] = (each(dict(emma=H['cowl'], ava=H['feather'], pearlq=M.tricorn, leo=H['knight'], celi=M.sweatband, cecil=H['straw'], _=none)), dict(emma='#fbf6ee', celi='#8a2f2a', ava='#7a3a9a', pearlq='#26406a', leo='#a8b4c4', cecil='#d8b45a'))
    M.HATS['gz'] = (H['boo'], dict(emma='#ff9ac8', celi='#4ad8e8', ava='#ffb04a', pearlq='#f04848', leo='#f8d83a', cecil='#2a48d8'))


def four(A):
    """what they always wear, and they themselves, in four shades of green. (Everything of theirs: a sandal, a bare foot, any face)"""
    done = {}; n = 0
    def tex(v):
        if v in done: return done[v]
        q = v.split(':')[-1]; p = A + f'textures/{q}.png'
        if not v.startswith('bm:') or not os.path.exists(p): done[v] = v; return v
        im = Image.open(p).convert('RGBA'); px = list(im.getdata()); out = [GREEN[min(3, int((.3 * a[0] + .59 * a[1] + .11 * a[2]) / 60))] + (a[3],) for a in px]; im.putdata(out); name = 'g4_' + q.split('/')[-1]; im.save(A + f'textures/block/{name}.png'); done[v] = f'bm:block/{name}'
        if os.path.exists(p + '.mcmeta'): open(A + f'textures/block/{name}.png.mcmeta', 'w').write(open(p + '.mcmeta').read())
        return done[v]
    def model(ref):
        nonlocal n
        p = A + f'models/item/{ref}.json'
        if not os.path.exists(p): return None
        m = json.load(open(p)); m['textures'] = {k: tex(v) for k, v in m.get('textures', {}).items()}; json.dump(m, open(A + f'models/item/g4_{ref}.json', 'w'), separators=(',', ':')); n += 1; return 'g4_' + ref
    made = {}
    def item(q, to):
        t = open(A + f'items/{q}.json').read()
        for ref in set(re.findall(r'bm:item/(\w+)', t)):
            if ref not in made: made[ref] = model(ref)
            if made[ref]: t = t.replace(f'"bm:item/{ref}"', f'"bm:item/{made[ref]}"')
        open(A + f'items/{to}.json', 'w').write(re.sub(r'"tints":\[[^\]]*\]', lambda z: z.group(0), t))
    for pre in ('em', 'ce', 'av', 'pq', 'le', 'cec2', 'dm'):
        for f in sorted(glob.glob(A + f'items/{pre}_*.json')):
            q = os.path.basename(f)[:-5]
            if re.search(r'_(o|m|c|d|s)\d|_g(_|$)|_r$|_cf', q) or pre == 'le' and q.startswith('le_head') and os.path.exists(A + f'items/relax_{q}.json'): continue
            item(q, 'fit_g4_' + q)
        if pre == 'le':
            for f in sorted(glob.glob(A + 'items/relax_le_head*.json')) + sorted(glob.glob(A + 'items/relax_le_leg[rl].json')): q = os.path.basename(f)[:-5]; item(q, 'fit_g4_' + q[6:])
        if pre in ('em', 'ce', 'av', 'pq'):
            for f in sorted(glob.glob(A + f'items/*_{pre}_leg[rl].json')):
                q = os.path.basename(f)[:-5]
                if not q.startswith(('fit', 'pj')): item(q, 'fit_g4_' + q)
    print('retro_art: four shades of', n, 'models')
