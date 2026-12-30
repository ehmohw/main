"""5.3: what they take outside (life/Pastimes): mats, kites, paper boats, a picnic, a fire and a marshmallow, a jar with a light in it, a snowman and a sandcastle a stage at a time, a pile of leaves. Models for homelife_art, which paints them (its box, its letters): whatever stands on the ground has its foot at y 8, and what
points somewhere points to -z."""
import math, random


def models(box):
    mid = lambda w, y0, y1, k, d=None, x=8, z=8: box((x - w / 2, y0, z - (d or w) / 2), (x + w / 2, y1, z + (d or w) / 2), k)
    M = {}
    for i, (a, b) in enumerate(('PV', 'LM', 'yo')): M[f'out_mat_{i}'] = [box((2, 8, -4), (14, 8.35, 20), a), box((2.6, 8.05, -3.2), (3.4, 8.45, 19.2), b), box((12.6, 8.05, -3.2), (13.4, 8.45, 19.2), b), box((6.4, 8.05, 6.4), (9.6, 8.45, 9.6), b), box((2, 8.02, 18.6), (14, 9.2, 20), b)]
    def kite(a, b, c):
        o = []
        for i in range(9):                                      # (a diamond, in strips)
            y = 1.5 + i * 1.55; w = 6.2 * (1 - abs(i - 5.2) / (5.6 if i < 5.2 else 3.6)); w = max(.5, w); o += [box((8 - w, y, 7.8), (8, y + 1.56, 8.1), a if i < 5 else b), box((8, y, 7.8), (8 + w, y + 1.56, 8.1), b if i < 5 else a)]
        o += [box((7.75, 1, 7.6), (8.25, 15.6, 7.85), 'n'), box((2, 9.3, 7.6), (14, 9.8, 7.85), 'n')]
        for i in range(6): x = 8 + 1.1 * math.sin(i * 1.3); o += [box((x - .15, .6 - (i + 1) * 2.1, 7.85), (x + .15, 1 - i * 2.1, 8.05), 'w'), box((x - 1.2, -.3 - i * 2.1, 7.7), (x + 1.2, .5 - i * 2.1, 8.2), c if i % 2 else a)]
        return o
    for i, c in enumerate(('ryb', 'LPV', 'Mow')): M[f'out_kite_{i}'] = kite(*c)
    M['out_string'] = [box((7.8, 0, 7.8), (8.2, 16, 8.2), 'w')]
    for i, c in enumerate('rbyM'): M[f'out_boat_{i}'] = [box((5.4, 8, 2.6), (10.6, 8.6, 13.4), 'w'), box((4.4, 8.4, 3), (5.4, 11, 13), 'w', ((5, 9, 8), 'z', 14)), box((10.6, 8.4, 3), (11.6, 11, 13), 'w', ((11, 9, 8), 'z', -14)), box((6, 8.4, 1), (10, 11.4, 2.8), 'w', ((8, 9, 2), 'x', 20)), box((6, 8.4, 13.2), (10, 11.4, 15), 'w', ((8, 9, 14), 'x', -20)), box((7.6, 8.6, 4.6), (8.4, 15.4, 11.4), 'w'), box((7.5, 10, 5.6), (8.5, 11.4, 10.4), c), box((7.7, 15, 7.7), (8.3, 18.6, 8.3), 'n'), box((8.3, 16.4, 7.9), (11, 18.4, 8.1), c)]
    M['out_hat'] = [mid(13, 8, 8.8, 'k'), mid(8, 8.4, 9.2, 'd'), box((4, 8.6, 4), (12, 13, 5), 'k'), box((4, 8.6, 11), (12, 13, 12), 'k'), box((4, 8.6, 5), (5, 13, 11), 'k'), box((11, 8.6, 5), (12, 13, 11), 'k'), box((3.9, 9.4, 3.9), (12.1, 10.6, 4.1), 'r'), box((6, 9.1, 6), (7.4, 9.7, 7.4), 'y'), box((8.4, 9.1, 8), (9.8, 9.8, 9.4), 'y'), box((6.6, 9.1, 9), (7.8, 9.6, 10.2), 'S')]
    o = [box((0, 8, 0), (16, 8.3, 16), 'w')]
    for i in range(4):
        for j in range(4):
            if (i + j) % 2 == 0: o.append(box((i * 4, 8.02, j * 4), (i * 4 + 4, 8.38, j * 4 + 4), 'r'))
            elif i % 2: o.append(box((i * 4, 8.02, j * 4), (i * 4 + 4, 8.36, j * 4 + 4), 'R'))
    M['out_blanket'] = o + [box((i, 8.01, z), (i + .5, 8.25, z + .7), 'w') for i in range(1, 16, 2) for z in (-.7, 16)]
    M['out_basket'] = [box((2, 8, 4), (14, 14, 12), 's'), box((1.7, 13.4, 3.7), (14.3, 14.6, 12.3), 'n'), box((2.2, 14.4, 4.2), (8, 15.2, 11.8), 'n'), box((8, 14.4, 4.4), (13.6, 15, 11.6), 'w'), box((9, 14.8, 6), (13, 16, 10), 'r'), box((3.2, 14, 7.5), (4, 20, 8.5), 'n'), box((12, 14, 7.5), (12.8, 20, 8.5), 'n'), box((3.2, 19.4, 7.5), (12.8, 20.4, 8.5), 'n')]
    M['out_jar'] = [mid(8, 2, 11, 'L'), mid(6.6, 1.4, 2.1, 'L'), mid(6, 11, 12, 'L'), mid(7, 12, 13.8, 'n'), box((6, 5, 6), (7.2, 6.2, 7.2), 'Y'), box((9, 7.4, 8.4), (10, 8.4, 9.4), 'Y'), box((7, 9, 9), (7.8, 9.8, 9.8), 'Y')]
    fire = [mid(13, 8, 8.6, 'D')] + [mid(2.8, 8, 10.2 + (i % 3) * .5, 'S' if i % 2 else 'D', None, 8 + 6 * math.cos(i * .7854), 8 + 6 * math.sin(i * .7854)) for i in range(8)]
    for i in range(4): fire.append(box((3.4, 8.8 + (i % 2) * 1.5, 7), (12.6, 10.6 + (i % 2) * 1.5, 9), 't' if i % 2 else 'C', ((8, 9.6, 8), 'y', i * 45 + 12)))
    M['out_fire'] = fire + [mid(5, 11, 14, 'o'), mid(3.4, 13.4, 17, 'y'), mid(1.8, 16.4, 20, 'Y'), mid(2.2, 11, 15.4, 'r', None, 5.8, 9.4), mid(2, 11, 16, 'o', None, 10.4, 6.6), mid(6, 10.6, 11.4, 'r')]
    M['out_marsh'] = [box((7.7, 7.7, -4), (8.3, 8.3, 10), 'n'), box((6.9, 6.9, -6.4), (9.1, 9.1, -3.6), 'w'), box((6.8, 6.8, -6.6), (9.2, 9.2, -5.6), 's')]
    ball = lambda r, y, k='w': [mid(2 * r, y + .3 * r, y + 1.7 * r, k), mid(1.6 * r, y, y + 2 * r, k), box((8 - .8 * r, y + .3 * r, 8 - 1.12 * r), (8 + .8 * r, y + 1.7 * r, 8 + 1.12 * r), k), box((8 - 1.12 * r, y + .3 * r, 8 - .8 * r), (8 + 1.12 * r, y + 1.7 * r, 8 + .8 * r), k)]
    b1, b2 = ball(5.6, 7.6), ball(4.1, 17.4)
    arms = [box((-1.4, 21.6, 7.7), (4.4, 22.3, 8.3), 't', ((4.4, 22, 8), 'z', -24)), box((11.6, 21.6, 7.7), (17.4, 22.3, 8.3), 't', ((11.6, 22, 8), 'z', 24)), box((-.6, 22, 7.8), (.1, 24.2, 8.2), 't', ((4.4, 22, 8), 'z', -24)), box((15.9, 22, 7.8), (16.6, 24.2, 8.2), 't', ((11.6, 22, 8), 'z', 24))]
    buttons = [box((7.5, y, z), (8.5, y + 1, z + .5), 'd') for y, z in ((12.6, 1.6), (19.4, 3.2), (22, 3.2))]
    M['out_snowman_1'] = b1 + [mid(4, 7.9, 9, 'e', None, 15, 12)]; M['out_snowman_2'] = b1 + b2; M['out_snowman_3'] = b1 + b2 + arms + buttons + [box((3.8, 24.6, 3.8), (12.2, 26.4, 12.2), 'r'), box((9.4, 19, 3), (11.4, 25, 4), 'r')]
    def tower(x, z, h, w=4.4): return [mid(w, 8, 8 + h, 's', None, x, z), mid(w + .9, 8 + h, 9.2 + h, 's', None, x, z)] + [mid(1.1, 9.2 + h, 10.4 + h, 's', None, x + a * w * .38, z + b * w * .38) for a in (-1, 1) for b in (-1, 1)]
    base = [box((-1, 8, -1), (17, 9.2, 17), 'q'), box((.5, 8.6, .5), (15.5, 10, 15.5), 's')]
    M['out_castle_1'] = base + [mid(7, 10, 13, 's'), mid(3, 9.8, 12, 's', None, 3, 12), box((13, 9, 0), (15.4, 12, 2.4), 'b')]
    M['out_castle_2'] = base + [mid(8, 10, 16, 's')] + tower(2.6, 2.6, 7) + tower(13.4, 13.4, 7) + [box((2.6, 9.6, 1.8), (13.4, 13, 3.4), 's')]
    M['out_castle_3'] = base + [mid(7.6, 10, 18, 's'), mid(8.6, 18, 19.2, 's')] + [mid(1.4, 19.2, 20.6, 's', None, 8 + a * 3.4, 8 + b * 3.4) for a in (-1, 1) for b in (-1, 1)] + sum((tower(x, z, 8) for x in (2.6, 13.4) for z in (2.6, 13.4)), []) + [box((2.6, 9.6, 1.8), (13.4, 14, 3.4), 's'), box((2.6, 9.6, 12.6), (13.4, 14, 14.2), 's'), box((1.8, 9.6, 2.6), (3.4, 14, 13.4), 's'), box((12.6, 9.6, 2.6), (14.2, 14, 13.4), 's'), box((6.4, 9.6, 1.6), (9.6, 12.8, 2), 'C'), box((7.8, 19, 7.8), (8.2, 25, 8.2), 'n'), box((8.2, 22.4, 7.9), (12, 25, 8.1), 'r'), box((4.4, 10, 14.1), (5.6, 11.2, 14.7), 'P'), box((10, 11, 1.4), (11, 12, 1.9), 'L')]
    M['out_shell'] = [box((8 - w, 3 + i * 1.9, 7 - i * .12), (8 + w, 5 + i * 1.9, 9 + i * .12), 'P' if i % 2 else 'w') for i, w in enumerate((1.6, 3.6, 5.2, 5.8, 4.8))] + [box((x, 4.4, 6.5), (x + .6, 12.4, 7), 'P') for x in (4.7, 6.3, 7.7, 9.2, 10.7)]
    r = random.Random(4); M['out_leaves'] = [mid(15, 8, 9.4, 'O'), mid(12, 9.2, 11, 'o'), mid(8.4, 10.8, 12.4, 'R'), mid(4.6, 12.2, 13.4, 'O')]
    for i in range(54): a, d = r.uniform(0, 6.28), r.uniform(0, 8.4); y = 8 + max(0, (8.6 - d)) * .62; x, z, s = 8 + d * math.cos(a), 8 + d * math.sin(a), r.uniform(.9, 1.7); M['out_leaves'].append(box((x - s, y, z - s * .7), (x + s, y + .35, z + s * .7), r.choice('oOryR'), ((x, y, z), r.choice('xyz'), r.uniform(-40, 40))))
    M['out_stone'] = [box((3, 7, 4), (13, 9.4, 12), 'S'), box((4.4, 6.6, 3), (11.6, 9.8, 13), 'S')]
    M['out_mush_0'] = [mid(2.4, 8, 12.4, 'w'), mid(8, 11.6, 13.4, 'n'), mid(6, 13.2, 14.6, 'n'), mid(1.8, 8, 10.4, 'w', None, 12, 11), mid(5, 10, 11.6, 'C', None, 12, 11)]
    M['out_mush_1'] = [mid(2.4, 8, 12, 'w'), mid(8.4, 11.6, 14, 'r'), mid(6, 13.8, 15.2, 'r'), box((5, 13, 3.6), (6.6, 14.2, 5), 'w'), box((9.2, 14.4, 7), (10.8, 15.5, 8.8), 'w'), box((4, 12.4, 9), (5, 13.8, 10.6), 'w')]
    # (5.4: painting - life/Smudge: an easel, and three pictures: a bare canvas, blocked in, and done. Its front's to -z, as everything's is)
    legs = [box((2.4, 8, 6.6), (3.6, 31, 7.8), 'n', ((3, 31, 7), 'z', -7)), box((12.4, 8, 6.6), (13.6, 31, 7.8), 'n', ((13, 31, 7), 'z', 7)), box((7.4, 8, 8.4), (8.6, 30.5, 9.6), 'n', ((8, 30.5, 9), 'x', -16)), box((1.6, 15.4, 4.8), (14.4, 16.4, 7.8), 't'), box((3.4, 27.8, 6.6), (12.6, 28.8, 7.6), 't'), box((6.6, 28.6, 5), (9.4, 30, 7), 't')]
    PICS = ((['VVVVPPVVVV', 'VPPPPPPPVV', 'PPooooPPPP', 'oooyyooooo', 'ooyyyyoooo', 'bbbyybbbbb', 'bBbyybbBbb', 'bbbbybbbbb'], 'VVVVVVVVVV VVVVVVVVVV PPPPPPPPPP oooooooooo oooooooooo bbbbbbbbbb bbbbbbbbbb bbbbbbbbbb'),
            (['LLLwwLLLLL', 'LwwwwwLLwL', 'LLLLLLLwww', 'hhLLLLLLhh', 'hhhhhhhhhh', 'grgygPgggr', 'ggygrggyPg', 'gPgggyggrg'], 'LLLLLLLLLL LLLLLLLLLL LLLLLLLLLL hhLLLLLLhh hhhhhhhhhh gggggggggg gggggggggg gggggggggg'),
            (['LLLLLyyLLL', 'LLLLLyyLLL', 'LLLwLLLLLL', 'LLwwnLLLLL', 'LwwwnLLLLL', 'bbtttttbbb', 'bbbtttbbwb', 'bwbbbbbbbb'], 'LLLLLLLLLL LLLLLLLLLL LLLLLLLLLL LLLLLLLLLL LLLLLLLLLL bbbbbbbbbb bbbbbbbbbb bbbbbbbbbb'))
    for i, (done, rough) in enumerate(PICS):
        for st, g in enumerate((None, rough.split(), done)):
            e = legs + [box((2, 16.4, 5.6), (14, 27.6, 6.8), 'w')]
            if g:
                for y, row in enumerate(g):
                    x = 0
                    while x < 10:                               # (a stroke's as long as its color runs)
                        n = 1
                        while x + n < 10 and row[x + n] == row[x]: n += 1
                        if not (st == 1 and (x + y) % 7 == 6): e.append(box((13 - x - n, 26.4 - y * 1.15 - 1.15, 5.44 - .06 * ((x + y) % 2)), (13 - x, 26.4 - y * 1.15, 5.7), 'b' if row[x] == 'B' else row[x]))
                        x += n
            M[f'out_easel_{i}_{st}'] = e
    # (5.4: baking - life/Baking - and what the wicked play with - life/Villainy)
    M['bake_table'] = [box((-3, 16.6, 0), (19, 17.8, 16), 'n'), box((-2.4, 15.6, .6), (18.4, 16.7, 15.4), 't')] + [box((x, 8, z), (x + 1.6, 15.8, z + 1.6), 't') for x in (-2, 16.4) for z in (1, 13.4)] + [box((-3.1, 17.7, 4), (19.1, 17.95, 12), 'w'), box((-3.1, 14.6, 5), (-2.9, 17.9, 11), 'w'), box((18.9, 14.6, 5), (19.1, 17.9, 11), 'w')]
    M['bake_bowl'] = [mid(7, 8, 9, 'b'), mid(10, 9, 11, 'b'), mid(12, 11, 14.4, 'b'), mid(12.4, 13.6, 14.6, 'w'), mid(10.6, 13.2, 14.8, 's'), box((9, 12, 9), (9.8, 22, 9.8), 'n', ((9, 13, 9), 'z', -18)), box((6, 14.7, 6), (8, 15.2, 8.4), 'w')]
    M['bake_flour'] = [mid(9, 8, 17, 'w', 7), mid(9.4, 8, 9, 's', 7.4), mid(9.2, 11, 14.4, 'b', 7.2), mid(8, 17, 18.4, 'w', 5), mid(6.4, 17.6, 18.8, 'e', 4)]
    M['bake_eggs'] = [box((2, 8, 4), (14, 9.6, 12), 'S')] + [mid(2.8, 9, 12.4, 'w', None, x, z) for x in (4, 8, 12) for z in (6, 10)]
    M['bake_pin'] = [box((2, 8.2, 6.4), (14, 11.4, 9.6), 'n'), box((-.6, 9.2, 7.4), (2, 10.4, 8.6), 'r'), box((14, 9.2, 7.4), (16.6, 10.4, 8.6), 'r')]
    M['bake_tin_0'] = [mid(12, 8, 8.6, 'S')] + [box((2, 8, 2), (14, 12, 2.8), 'S'), box((2, 8, 13.2), (14, 12, 14), 'S'), box((2, 8, 2.8), (2.8, 12, 13.2), 'S'), box((13.2, 8, 2.8), (14, 12, 13.2), 'S')]
    M['bake_tin_1'] = M['bake_tin_0'] + [mid(10.6, 8.6, 11, 's')]
    tray = [box((-1, 8, 2), (17, 8.6, 14), 'S'), box((-1, 8, 1.4), (17, 9.3, 2), 'S'), box((-1, 8, 14), (17, 9.3, 14.6), 'S')]
    spots = [(x, z) for x in (2, 8, 14) for z in (5, 11)]
    M['bake_tray_0'] = tray + [mid(3.6, 8.6, 9.5, 's', None, x, z) for x, z in spots]
    M['bake_tray_1'] = tray + [q for i, (x, z) in enumerate(spots) for q in (mid(4.2, 8.6, 9.7, 'q', None, x, z), box((x - 1, 9.6, z - 1), (x - .3, 10, z - .3), 'C'), box((x + .4, 9.6, z + .3), (x + 1.1, 10, z + 1), 'C'))]
    M['bake_tray_2'] = tray + [q for i, (x, z) in enumerate(spots) for q in (mid(4.2, 8.6, 9.7, 'q', None, x, z), mid(3.2, 9.6, 10.2, 'PLYwMV'[i], None, x, z), box((x - .9, 10.1, z - .2), (x - .3, 10.5, z + .4), 'rbVPYo'[i]), box((x + .4, 10.1, z - .8), (x + 1, 10.5, z - .2), 'wrwbrY'[i]))]
    plate = [mid(15, 8, 8.7, 'e'), mid(9, 7.9, 8.2, 'e')]
    M['bake_cake_0'] = plate + [mid(11, 8.7, 13.4, 'q'), mid(10.4, 13.2, 13.8, 'n')]
    ice = [mid(11.4, 8.7, 10.6, 'q'), mid(11.5, 10.4, 11.4, 'r'), mid(11.4, 11.2, 13.2, 'q'), mid(12, 13, 14.6, 'w')] + [mid(1.8, 11.9 - (i * 7) % 3 * .5, 13.2, 'w', None, x, z) for i, (x, z) in enumerate([(3.4, 3), (6.8, 2.9), (10.6, 3), (13, 5), (13.1, 9), (12.8, 12.9), (9, 13.1), (5, 13), (2.9, 10.4), (2.9, 6.4)])]
    M['bake_cake_1'] = plate + ice
    M['bake_cake_2'] = plate + ice + [mid(1.9, 14.5, 16, 'r', None, 8 + 4.4 * math.cos(i * 1.047), 8 + 4.4 * math.sin(i * 1.047)) for i in range(6)] + [mid(2.4, 14.5, 15.3, 'P'), mid(.8, 15.2, 18.6, 'L'), mid(.6, 18.5, 19.8, 'Y')] + [box((8 + 2.6 * math.cos(i * 1.7), 14.55, 8 + 2.6 * math.sin(i * 1.7)), (8.7 + 2.6 * math.cos(i * 1.7), 14.85, 8.4 + 2.6 * math.sin(i * 1.7)), 'bVyMo'[i % 5]) for i in range(9)]
    M['bake_cake_3'] = plate + [dict(b, **{'to': [min(b['to'][0], 8), b['to'][1], b['to'][2]]}) for b in M['bake_cake_2'][2:] if b['from'][0] < 7.4]
    M['bake_slice'] = [box((4, 5, 5), (12, 7, 11), 'q'), box((3.9, 7, 4.9), (12.1, 7.8, 11.1), 'r'), box((4, 7.8, 5), (12, 9.8, 11), 'q'), box((3.8, 9.6, 4.8), (12.2, 11, 11.2), 'w'), box((7, 10.9, 7), (9, 12.6, 9), 'r')]
    pins = [(2, 24, 'r'), (13, 25, 'y'), (6, 17, 'b'), (14.4, 16, 'r'), (-1, 15.4, 'M')]
    M['evil_board'] = [box((-4, 10, 8), (20, 28, 9), 'n'), box((-4.6, 9.4, 7.8), (20.6, 10.2, 9.2), 't'), box((-4.6, 27.8, 7.8), (20.6, 28.6, 9.2), 't'), box((-4.6, 10, 7.8), (-3.8, 28, 9.2), 't'), box((19.8, 10, 7.8), (20.6, 28, 9.2), 't'), box((-3, 8, 8.4), (-1.6, 10, 10), 't'), box((17.6, 8, 8.4), (19, 10, 10), 't')]
    M['evil_board'] += [box((x - 2, y - 2.2, 7.6), (x + 2, y + .4, 8), 'w') for x, y, _ in pins] + [box((x - 1.3, y - 1.7, 7.5), (x + 1.3, y - 1.4, 7.7), 'd') for x, y, _ in pins] + [box((x - .4, y - .1, 6.9), (x + .4, y + .7, 7.7), c) for x, y, c in pins]
    for (x, y, _), (u, v, _) in zip(pins, pins[1:] + pins[:1]): n = math.hypot(u - x, v - y); M['evil_board'].append(box(((x + u) / 2 - n / 2, (y + v) / 2 + .2, 7.1), ((x + u) / 2 + n / 2, (y + v) / 2 + .45, 7.3), 'r', (((x + u) / 2, (y + v) / 2 + .3, 7.2), 'z', math.degrees(math.atan2(v - y, u - x)))))
    M['evil_board'].append(box((8.4, 20, 7.5), (11.4, 23, 7.9), 'Y'))
    M['evil_jar'] = [mid(8, 8, 17, 'L'), mid(6.6, 17, 18, 'L'), mid(7.4, 18, 20, 'k'), box((7, 10, 7), (9, 12.6, 9), 'Y'), box((8, 12, 7.4), (9.6, 15, 8.6), 'Y'), box((6.2, 13.6, 7.6), (8.4, 14.6, 8.8), 'M')]
    M['evil_coins'] = [mid(11, 8, 9.4, 'y'), mid(8, 9.4, 10.8, 'y'), mid(4.4, 10.8, 12, 'y')] + [mid(3, 8, 9 + i % 3, 'y', None, 8 + 6.6 * math.cos(i * 1.2), 8 + 6.6 * math.sin(i * 1.2)) for i in range(5)] + [mid(1.6, 12, 13.2, 'r'), mid(1.6, 9.4, 10.8, 'b', None, 11, 5)]
    return M


MADE = {**{f'out_mat_{i}': {k: 'cloth' for k in 'PVLMyo'} for i in range(3)}, **{f'out_kite_{i}': {k: 'cloth' for k in 'rybLPVMow'} for i in range(3)}, **{f'out_boat_{i}': dict(w='paper', r='paper', b='paper', y='paper', M='paper') for i in range(4)}, 'out_blanket': dict(r='cloth', R='cloth', w='cloth'), 'out_basket': dict(s='wicker', n='wicker', r='cloth', w='cloth'),
        'out_fire': dict(o='glow', y='glow', Y='glow', r='glow', D='stone', S='stone', C='wood'), 'out_jar': dict(Y='glow'), 'out_marsh': dict(s='felt'), **{f'out_snowman_{i}': dict(w='fur', e='fur', r='knit') for i in (1, 2, 3)}, **{f'out_castle_{i}': dict(s='stone', q='stone', r='cloth', C='stone', P='gloss', b='gloss') for i in (1, 2, 3)},
        'out_shell': dict(P='gloss', w='gloss'), 'out_leaves': dict(o='leaf', O='leaf', r='leaf', R='leaf', y='leaf'), 'out_stone': dict(S='stone'), 'out_mush_0': dict(n='felt', C='felt'), 'out_mush_1': dict(r='felt'), 'bake_table': dict(w='cloth'), 'bake_bowl': dict(b='gloss', w='gloss', s='felt'), 'bake_flour': dict(w='paper', b='paper', e='felt', s='paper'), 'bake_eggs': dict(w='gloss', S='paper'), 'bake_pin': dict(r='gloss'), 'evil_board': dict(n='straw', w='paper', r='ribbon', Y='paper'), 'evil_jar': dict(Y='glow', M='glow'),
        **{f'bake_cake_{i}': dict(q='felt', w='felt', r='gloss', P='felt', L='candy', Y='glow', e='gloss', n='felt') for i in range(4)}, 'bake_slice': dict(q='felt', w='felt', r='gloss'), **{f'bake_tray_{i}': dict(q='felt', s='felt', P='gloss', L='gloss', Y='gloss', w='gloss', M='gloss', V='gloss') for i in range(3)}, 'bake_tin_1': dict(s='felt')}
