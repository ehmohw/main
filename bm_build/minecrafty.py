"""7.1: THE MINECRAFTIER ONES. The owner: "Some followers have lost their Minecraft esthetic and need new models" (and, of the drafts: "Everything so far.. is approved", "Keep their original costumes as alternative outfits. But also switch to the new Minecraftier defaults", "Ensure nothing is
disconnected/clipping"). Late in gen_rp, over the finished pack:
  bodies out of boxes, on their own old joints (blockrig): the Golden Doodle in all three forms, Talus, Trivyrn (all gold), the Ferro, the Sapling; the Pale Dryad's cap
  faces on their own body's pixels (repixel_art): the Eraser, the Mimic, the Cairn, the Chef, the Stalker, Patch, Axiom, the Statue; and everybody's outfits on Emma's grid (regrid)
  what each looked like before is put by as old_<the same name>: life/Classic wears it
python3 minecrafty.py            all of it, on out_p2.  python3 minecrafty.py check     every joint, in every pose"""
import json, os, re, sys, glob, shutil
from blockrig import Rig, Skin
from pixeyes import eye, wrap
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE + '/tools')
P = dict(K='#15101a', W='#ffffff', n='#7a3a10', G='#2fae4a', D='#14602a', L='#7be08a', Y='#ffd84a', E='#23b56a', e='#0e6a3c', R='#e02a2a', r='#8a1414', V='#b06af0', v='#5a2aa0', T='#28c0b8', w='#fff6e0', p='#f2a08a', o='#d99a1a')
F_ = Skin
def goose():
    R = Rig('gq', 2); g = F_(['#a8690c', '#c98a14', '#e6ab22', '#f4c63e', '#ffe07a'], 'feather', src='gq_gold'); s = F_(['#b8780f', '#d99a1a', '#eeb92e', '#fbd253', '#ffe890'], 'grain', src='gq_gold'); q = F_(['#8a540a', '#b67a12', '#dba01e', '#f0c038', '#ffe07a'], 'quill', src='gq_prim')
    c = F_(['#c9b070', '#e0ca8a', '#f0dda4', '#faecc0', '#fff6d8'], 'feather', .7, src='gq_down'); o = F_(['#a8480c', '#cf6414', '#ec7d1c', '#ff9a34', '#ffb85a'], 'flat', src='gq_beak'); od = F_(['#7c3208', '#a84a0e', '#cf6414', '#e8781c', '#ff9a34'], 'flat', src='gq_foot'); m = F_(['#4a0c10', '#6a1218', '#8a1c22'], 'flat', 0)
    clover = ['.GG.GG.', 'GLGGLGG', 'GGGGGGG', '.GGYGG.', 'GGGGGGG', 'GLGGLGG', '.GG.GG.', '...D...', '...D...']
    R.part('body', (0, 9, .6)).box((-4, 5, -6), (4, 12.5, 4.5), g).box((-3, 6.5, 4), (3, 12.5, 7.5), g).box((-3.5, 4, -5), (3.5, 5.5, 3.5), c).box((-3, 5.5, -7.5), (3, 12, -5.5), c, art=dict(north=[(2, 2, clover, P)])).box((-2, 10.5, -8), (2, 13, -4), g)
    for x, y in ((-2, 0), (0, 1), (2, 0)): R.box((x - 1, 10.5 + y, 6.5), (x + 1, 12 + y, 10.5), q)
    R.part('neck1', (0, 11, -5.8)).box((-1.5, 10, -8), (1.5, 17.5, -5), s); R.part('neck2', (0, 16.8, -8.2)).box((-1.5, 16, -9.5), (1.5, 22.5, -6.5), s)
    E0 = ['KKKKK', 'KKWWK', 'KKWWK', 'KKKKK']
    R.part('head', (0, 21.6, -8)).box((-2.5, 21.5, -11), (2.5, 26.5, -6), s, art=lambda k: wrap(E0, 2, 2, k, P)).box((-1.5, 23, -14.5), (1.5, 24.5, -10.5), o, art=dict(up=[(1, 2, ['r..r'], P), (2, 4, ['EE', 'Ee'], P)])).box((-1, 22.8, -14), (1, 23.2, -11), m)
    R.box((-.5, 26, -9.5), (.5, 29, -8.5), s).box((-1.5, 26, -9), (-.5, 28, -8), s, (0, 0, 14)).box((.5, 26, -9), (1.5, 28, -8), s, (0, 0, -14))
    R.part('jaw', (0, 22.1, -11.2)).box((-1.5, 21.5, -13.5), (1.5, 23, -10.5), od)
    R.part('wr', (5, 11.6, -2.4)).box((3.5, 6.5, -5), (5, 12, 2.5), q).box((4, 7, 2), (5, 11, 6), q).box((3.5, 11, -5.5), (5.5, 12.5, 1), s); R.mirror('wr', 'wl')
    tl = F_(['#0e6a68', '#1a9a94', '#28c0b8', '#5ae0d4', '#a8fff4'], 'flat', src='gq_band'); R.part('legr', (2.6, 5.4, .6)).box((2, .8, 0), (3, 5.5, 1), o); R.mirror('legr', 'legl'); R.part('legr', (2.6, 5.4, .6)).box((1.5, 2.5, -.5), (3.5, 3.5, 1.5), tl)
    R.part('footr', (2.6, 1, .4)).box((1.5, 0, -3.5), (3.5, 1, 1.5), o).box((1, 0, -3), (1.5, .5, -.5), od).box((3.5, 0, -3), (4, .5, -.5), od); R.mirror('footr', 'footl'); return R
def _big(pre, K=1):
    """her two great forms, on the one frame"""
    dark = pre == 'gk'; R = Rig(pre, K)
    if dark:
        g = F_(['#4a2c08', '#7a520e', '#a87a18', '#cfa030', '#f0d070'], 'feather', src='gk_gcr'); s = F_(['#2a1a10', '#4a3010', '#7a5614', '#a87c1e', '#d8a836'], 'grain', src='gk_gcr2'); q = F_(['#3a2408', '#5e400c', '#8a6416', '#b48826', '#dcb048'], 'quill', src='gk_gcr3'); c = F_(['#16101a', '#241a2a', '#34263c', '#483650', '#5e4a68'], 'feather', .7, src='gk_plate')
        o = F_(['#4a3410', '#7a5c28', '#a88848', '#d0b070', '#f2dea8'], 'grain', src='gk_bone'); od = F_(['#3a2810', '#5e4620', '#866a38', '#ac8e52', '#d0b070'], 'grain', src='gk_bone'); mb = F_(['#12080c', '#200c14', '#34101c', '#4c1626', '#6a2034'], 'quill', .5, src='gk_membrane')
        red = F_(['#7a0c12', '#a81820', '#e02a34', '#ff5a58', '#ffb0a0'], 'flat', .5, light=11); crk = lambda x, y, w=6: (x, y, ['R.....', '.R..R.', '.RrR..', '..R...', '..Rr..', '...R..'][:w], P)
    else:
        g = F_(['#d8c08a', '#ecdcb4', '#faf0d8', '#ffffff', '#ffffff'], 'feather', src='gh_hf'); s = F_(['#dcc896', '#efe2c0', '#fbf4e2', '#ffffff', '#ffffff'], 'grain', src='gh_hf2'); q = F_(['#b8862a', '#d8ac44', '#ecd08a', '#fff0c8', '#ffffff'], 'quill', src='gh_feather'); c = F_(['#e0ccA0'.lower(), '#f0e4c4', '#fcf6e6', '#ffffff', '#ffffff'], 'feather', .7, src='gh_hdown')
        o = F_(['#9a6a14', '#c8901e', '#eab838', '#ffd860', '#fff0a8'], 'flat', src='gh_hbill'); od = F_(['#8a5c10', '#b07c1a', '#d8a62e', '#f0c44a', '#ffe48a'], 'flat', src='gh_hleg'); mb = q; red = F_(['#c89020', '#e8b43a', '#ffd860', '#fff0a0', '#ffffff'], 'flat', .5, src='gh_halo', light=13); crk = None
    A = (lambda *a: {k: [crk(x, y)] for k, x, y in a}) if dark else (lambda *a: None)
    R.part('body', (0, 21, 3)).box((-7, 12, -6), (7, 29, 12), g, art=A(('east', 3, 4), ('west', 8, 6), ('up', 4, 4))).box((-8, 18, -12), (8, 34, -3), c if not dark else g, art=A(('north', 1, 3), ('east', 1, 5), ('west', 2, 3))).box((-5, 11, -4), (5, 13, 9), c).box((-6, 15, -13), (6, 29, -11), c, art=dict(north=[(3, 3, ['..YY..', '.YwwY.', 'YwGGwY', 'YwGGwY', '.YwwY.', '..YY..'] if not dark else ['R..RR.', '.RrRrR', '..RR..', '.KRRK.', '.RKKR.', '..RR..'], P)])).box((-5, 17, 11), (5, 27, 15), g)
    if dark:
        for x, y, z in ((-8.5, 24, 2), (8, 20, 5), (-8.5, 17, 7)): R.box((x if x > 0 else -7.5, y, z), (x + .5 if x > 0 else -7, y + 2, z + 2), red)
        for z in (-8, -2, 4): R.box((-1, 28 if z > -4 else 33, z), (1, 33 if z > -4 else 38, z + 2), o)
    R.part('tail', (0, 20 if dark else 21, 15)).box((-3, 19.5, 13), (3, 23, 21), q).box((-6, 19, 14), (-3, 22, 19), q).box((3, 19, 14), (6, 22, 19), q).box((-1, 20.5, 20), (1, 23.5, 26), q).box((-4, 20, 20), (-2, 22, 24), q).box((2, 20, 20), (4, 22, 24), q)
    R.part('neck1', (0, 27, -6.5)).box((-3, 25, -12), (3, 36, -5), s if not dark else g, art=A(('north', 0, 3), ('east', 1, 4))); R.part('neck2', (0, 34, -10.5)).box((-2, 34, -14), (2, 43, -9), s, art=A(('west', 0, 2))); R.part('neck3', (0, 41, -12)).box((-2, 41, -15), (2, 47, -10), s)
    EV = ['KKKK', 'RwKR', 'RKKR'] if dark else ['KKKK', 'YWWK', 'YYKK', 'KKKK']; PP = dict(P, Y='#e0a020') if not dark else P
    R.part('head', (0, 46.5, -13)).box((-4, 45, -19), (4, 53, -11), s, art=lambda k: wrap(EV, 2, 1 if dark else 2, k, PP)).box((-2, 47, -27), (2, 50, -18), o, art=dict(up=[(1, 3, ['KK'], P), (1, 6, ['EE', 'Ee'], P)])).box((-1.5, 46.6, -26), (1.5, 47.4, -19), F_(['#4a0c10', '#6a1218', '#8a1c22'], 'flat', 0))
    if dark:
        for x, z, t in ((-3, -17, 3), (0, -18, 6), (2, -17, 3)): R.box((x, 52, z), (x + (2 if x else 1), 53 + t, z + 2), o if x else red)
        R.two((4, 49, -15), (7, 51, -13), o).two((6, 50, -15), (8, 54, -13), o)
    else: R.box((-1, 52, -16), (1, 55, -14), s).two((1, 52, -15), (2, 54, -13), s)
    R.part('jaw', (0, 47, -18.5 if dark else -18)).box((-2, 45, -25), (2, 47, -18), od)
    if dark:
        R.part('neckb', (-1.6, 38.5, -11.6)).box((-6, 38, -13.5), (-1, 42, -9.5), g).box((-10, 40, -14), (-5, 44, -10), g).box((-14, 42, -14), (-9, 47, -10), g)
        R.part('headb', (-13, 45, -12)).box((-16, 43, -20), (-10, 49, -12), s, art=lambda k: wrap(['KKK', 'RwK', 'RKK'], 1, 1, k, P)).box((-14.5, 44, -25), (-11.5, 46, -19), o).box((-14, 48, -17), (-12, 52, -15), red)
    if dark:
        R.part('wr', (8, 28, -1)).box((5.5, 26, -3), (14, 31, 1), o).box((13, 29, -2), (21, 34, 2), o).box((20, 32, -1), (28, 37, 4), o).box((10, 24, -.5), (19, 30, .5), mb).box((18, 25, 0), (27, 33, 1), mb)
        R.part('wr2', (27, 36, 3)).box((26, 34, 1), (36, 39, 5), o).box((35, 37, 1), (44, 41, 4), o).box((43, 34, 1.5), (46, 39, 3.5), o).box((27, 21, 2), (34, 35, 3), mb).box((34, 17, 2.4), (40, 38, 3.4), mb).box((40, 23, 2), (45, 38, 3), mb).box((33, 14, 2), (35, 21, 4), od).box((39, 20, 2.2), (41, 24, 4.2), red)
    else:
        R.part('wr', (7, 29, 0)).box((6, 27, -2), (14, 32, 2), s).box((13, 30, -1), (20, 35, 3), s).box((19, 33, 0), (25, 38, 4), s).box((9, 21, -.5), (15, 28, .5), q).box((15, 22, 0), (20, 31, 1), g).box((20, 23, .6), (25, 34, 1.6), q)
        R.part('wr2', (24, 37, 2)).box((23, 35, 0), (32, 39, 4), s).box((31, 36, 1), (38, 40, 4), s).box((24, 22, 1), (30, 36, 2), g).box((30, 20, 1.4), (35, 37, 2.4), q).box((35, 24, 1), (40, 38, 2), g).box((40, 29, 1.4), (42, 37, 2.4), q)
        R.part('wmr', (8.6, 24, 2)).box((6, 22, 0), (16, 26, 4), s).box((15, 23, 1), (23, 26, 4), s).box((9, 16, 1), (15, 23, 2), q).box((15, 14, 1.4), (21, 24, 2.4), g).box((21, 17, 1), (26, 25, 2), q); R.mirror('wmr', 'wml')
        R.part('wlr', (6, 19, -6)).box((6.5, 13, -13.5), (9, 21, -5), g).box((7, 11, -14.5), (8.5, 17, -9), q); R.mirror('wlr', 'wll')
        R.part('halo', (0, 53.5, -14)); [R.box((-5, 55.5, z), (5, 56.5, z + 1), red) for z in (-19, -10)]; [R.box((x, 55.5, -18), (x + 1, 56.5, -10), red) for x in (-5, 4)]; [R.box((x, 55, z), (x + 1.5, 57, z + 1.5), F_(['#1a4ac0', '#3a78f0', '#8ab8ff'], 'flat', .5, light=12)) for x, z in ((-5.5, -19.5), (4, -19.5), (-5.5, -10), (4, -10))]
    R.mirror('wr', 'wl'); R.mirror('wr2', 'wl2')
    x = 5.6 if dark else 5.4; f = 6.2 if dark else 6; R.part('legr', (x, 15, 3)).box((3, 10, 0), (9, 18, 7), g).box((5, 1.5, 1), (8, 11, 4), od); R.mirror('legr', 'legl'); R.part('footr', (f, 2.6, 1.6)).box((3, 0, -5), (10, 2.5, 4), od); [R.box((a, 0, -8), (a + 1.5, 1.5, -4.5), o) for a in (3, 5.75, 8.5)]; R.mirror('footr', 'footl'); return R
def eldritch(): return _big('gk')
def holy(): return _big('gh')
def talus():
    """a silverback of stone, gone to moss. (Take two: the owner, of the first, "a bit rigid and goofy": shoulders that slope, a small head slung low under its brow, arms down to the ground, and nothing with a straight hem)"""
    import random
    R = Rig('tl', 1); m = F_(['#1a3414', '#25491b', '#336324', '#457f30', '#5e9c42'], 'moss', .5, src='tl_fur'); m2 = F_(['#162c12', '#1f3e18', '#2b541f', '#3a6c29', '#4f8838'], 'moss', .4, src='tl_fur2'); s = F_(['#36332f', '#484440', '#5a5550', '#6e6862', '#88827a'], 'stone', .8, src='tl_stone'); d = F_(['#262422', '#34312e', '#444039', '#544f48', '#68625a'], 'stone', .8, src='tl_stone_d')
    c = F_(['#5a2a9a', '#7a3ec0', '#9a5ce0', '#bd86f4', '#e6c8ff'], 'crystal', .5, src='tl_crys', light=7); b = F_(['#a89878', '#c4b490', '#d8caa8', '#e8dcc0', '#f6eeda'], 'grain', .6, src='tl_tusk'); fl = F_(['#c04a7a', '#e06a9a', '#f48ab4', '#ffb0d0', '#ffe0ee'], 'flat', src='tl_bloom')
    VP = dict(P, V=('#b06af0', 'tl_vein'), G='#e8c8ff'); rn = random.Random(4)
    def hem(x0, x1, y, z, lo, hi, skin, zz=1.2, back=False):
        """a ragged edge: tufts of it, no two as long"""
        x = x0
        while x < x1 - .5: w = min(rn.choice((2, 2, 3)), x1 - x); R.box((x, y - rn.randint(lo, hi), z), (x + w, y + 1, z + zz), skin); x += w
    R.part('body', (0, 17, 3)).box((-10, 13, -3), (10, 28, 11), m2).box((-7, 15, -5), (7, 27, -2), s, art=dict(north=[(2, 4, ['KKKK..KKKK'], dict(K='#403c37')), (3, 8, ['KKK..KKK'], dict(K='#403c37'))])).box((-7, 11.5, 0), (7, 14, 9), d)
    R.part('chest', (0, 26, 2)).box((-12, 25, -7), (12, 36, 9), m2).box((-15, 34, -8), (15, 46, 9), m)
    for sx in (-1, 1): R.box((sx * 1, 31, -11), (sx * 10, 38, -7), s, art=dict(north=[(2 if sx > 0 else 3, 1, ['VV..', '.VV.', '..VV', '.VV.', 'VV..'] if sx > 0 else ['..VV', '.VV.', 'VV..', '.VV.', '..VV'], VP)]))
    R.box((-8, 25, -9), (8, 31, -6), s); hem(-14, 14, 38, -9.4, 0, 4, m, 2); hem(-15, 15, 34, 8.5, 1, 6, m, 1.4)
    R.part('ridge', (0, 44, 6)).box((-12, 43, -5), (12, 48, 9), m).box((-8, 47, -3), (8, 51, 7), m)
    for sx, x, z, w, t, a, y in ((1, 6, 0, 3, 9, 24, 47), (1, 9, 3, 2, 6, 34, 46), (1, 3, 4, 3, 7, 12, 49), (-1, 5, 1, 3, 10, 20, 48), (-1, 8, -2, 2, 6, 32, 46), (-1, 2, 5, 2, 6, 8, 49)): R.box((sx * x, y, z), (sx * (x + w), y + t, z + w), c, (0, 0, -sx * a), (sx * x, y, z))
    R.box((-3, 50.5, -1), (-1, 52, 1), fl).box((10, 47.5, 5), (12, 49, 7), fl)
    EV = ['KKKK', 'KGVV', 'KVVV', 'KKKK']
    R.part('head', (0, 41, -6)).box((-6, 38, -15), (6, 47, -4), s, art=lambda k: dict(north=[(1, 2, eye([r[::-1] for r in EV], k, True), VP), (7, 2, eye(EV, k), VP)])).box((-7, 45, -17), (7, 47, -13), d).box((-4, 37.5, -19), (4, 41.5, -14), s, art=dict(north=[(1, 1, ['KK..KK'], P)])).box((-7, 46, -15), (7, 50, -3), m).two((6, 40, -11), (8.5, 48, -3), m2)
    hem(-6, 6, 47, -17.4, 0, 1, m, 1.6)
    R.part('jaw', (0, 40.6, -9)).box((-5, 34.5, -18), (5, 38.6, -7), d).box((-4, 38, -10), (4, 41, -6), d).two((4, 36, -20), (6, 38, -17), b).two((4.6, 37, -20), (6, 42, -18.4), b); hem(-4, 4, 35, -16, 1, 4, m2, 1.4)
    R.part('armr', (14, 37, 0)).box((12, 24, -5), (19, 41, 5), m2).box((11, 34, -7), (21, 43, 7), m).box((12, 42, -5), (19, 45, 5), m, (0, 0, -8), (12, 42, 0)); hem(11.5, 21, 35, -7.4, 1, 5, m, 1.4); hem(11.5, 21, 35, 6, 1, 5, m, 1.4)
    R.part('forer', (15.2, 24, -.6)).box((11, 13, -6), (20.5, 25, 5), s, art=dict(north=[(3, 6, ['VV..', '.VV.', '..VV', '.VV.', 'VV..'], VP)])).box((10, 22, -7), (21.5, 27, 6), m); hem(10.4, 21, 23, -7.4, 1, 4, m, 1.4); hem(10.4, 21, 23, 5, 1, 4, m, 1.4); R.box((20.4, 16, -4), (21.6, 23, 0), m).box((20.4, 18, 0), (21.6, 23, 4), m)
    R.part('handr', (15.4, 13.4, -1.4)).box((10, 4, -7), (21.5, 14, 5), d); [R.box((x, 3, -10), (x + 2.6, 9, -6), s) for x in (10, 12.9, 15.8, 18.7)]; R.box((8.6, 5, -6), (10.4, 10, -2), s)
    R.part('thighr', (7, 17, 3)).box((3, 9, -3), (12, 19, 9), m2); hem(3.4, 12, 11, -3.4, 0, 3, m, 1.2); R.part('shinr', (7.6, 9, 2.4)).box((4, 2.5, -2), (11, 10, 7), d); R.part('footr', (7.8, 2.6, 3)).box((3, 0, -4), (12.5, 4, 8), d); [R.box((x, 0, -6.5), (x + 2.4, 2.5, -3.5), s) for x in (3, 6.3, 9.6)]
    for a, z in (('armr', 'arml'), ('forer', 'forel'), ('handr', 'handl'), ('thighr', 'thighl'), ('shinr', 'shinl'), ('footr', 'footl')): R.mirror(a, z)
    return R
def trivyrn():
    R = Rig('tw', 1); g = F_(['#8a540a', '#b0740f', '#d49a1c', '#efbd38', '#ffe27a'], 'scale', src='tw_scale'); b = F_(['#b08a4a', '#c8a662', '#dcc07e', '#ecd69c', '#f8eac0'], 'quill', .6, src='tw_belly'); d = F_(['#5a3408', '#7c4c0c', '#9e6612', '#c0821c', '#dca032'], 'scale', src='tw_scale2'); w = F_(['#7a3a10', '#9a5016', '#b8681e', '#d08430', '#e8a650'], 'quill', .4, src='tw_memb')
    n = F_(['#8a7a5a', '#a89872', '#c4b48c', '#dccea8', '#f0e6c8'], 'grain', src='tw_bone'); k_ = F_(['#4a3018', '#644424', '#805a32', '#9c7444', '#ba925c'], 'grain', src='tw_horn_c')
    sp = lambda y, z, h=4, t=4: R.box((-1, y, z), (1, y + h, z + t), d)
    R.part('body', (0, 22, 6)).box((-8, 16, -5), (8, 33, 18), g).box((-6, 14, -4), (6, 17, 17), b); [sp(32.5, z, 5) for z in (-3, 4, 11)]
    R.part('chest', (0, 23, -4)).box((-10, 16, -15), (10, 34, -3), g).box((-7, 17, -17), (7, 32, -14), b); sp(33.5, -9, 4)
    R.part('tail1', (0, 23, 17)).box((-5, 17, 16), (5, 27, 31), g); [sp(26.5, z, 3, 3) for z in (18, 25)]
    R.part('tail2', (0, 19.6, 30)).box((-3, 14, 29), (3, 22, 45), g); [sp(21.5, z, 3, 3) for z in (33, 39)]
    R.part('tail3', (0, 14.2, 44)).box((-2, 11, 43), (2, 16, 59), g).box((-1, 12, 58), (1, 15, 64), d).two((1, 12.5, 56), (5, 14, 62), n)
    R.part('ufr', (8.6, 22, -8)).box((5, 12, -13), (12.5, 23.5, -4), g); R.part('lfr', (9.4, 12.6, -7.4)).box((6, 3, -12), (12, 13, -5), g); R.part('pfr', (9.4, 3.6, -9.4)).box((5.5, 0, -14), (13, 4, -5), d); [R.box((x, 0, -16.5), (x + 2, 2, -13.5), n) for x in (6, 8.4, 10.8)]
    R.part('thr', (8.4, 22, 11)).box((4, 11, 4), (13.5, 25, 16), g); R.part('shr', (9.4, 12.6, 6.6)).box((6, 4, 5), (12, 13.5, 14), g); R.part('ftr', (9.4, 4, 12.4)).box((5.5, 0, 3), (13, 5, 15), d); [R.box((x, 0, .5), (x + 2, 2, 3.5), n) for x in (6, 8.4, 10.8)]
    for a, z in (('ufr', 'ufl'), ('lfr', 'lfl'), ('pfr', 'pfl'), ('thr', 'thl'), ('shr', 'shl'), ('ftr', 'ftl')): R.mirror(a, z)
    R.part('wr', (6.6, 29.6, -5)).box((5, 27, -7), (13, 32, -3), d).box((12, 30, -6), (20, 35, -1), d).box((19, 33, -4), (28, 39, 3), d).box((9, 22, -4), (19, 31, -3), w).box((19, 25, -2.5), (27, 35, -1.5), w); R.mirror('wr', 'wl')
    R.part('wr2', (27, 37, 2)).box((26, 35, 0), (36, 40, 4), d).box((35, 38, 0), (44, 42, 4), d).box((43, 35, 1), (46, 40, 3), n).box((27, 21, 1.4), (34, 36, 2.4), w).box((34, 17, 1), (40, 39, 2), w).box((40, 23, 1.4), (45, 39, 2.4), w).box((33, 14, 1), (35, 21, 3), n).box((39, 21, .6), (41, 25, 2.6), n); R.mirror('wr2', 'wl2')
    def head(p, j, pv, jv, x, y, z, iris, kind):
        I = dict(P, I=iris); E0 = ['KKKK', 'IWKI', 'IIKI']
        R.part(p, pv).box((x - 4, y, z - 9), (x + 4, y + 8, z), g, art=lambda k: wrap(E0, 2, 1, k, I)).box((x - 3, y, z - 15), (x + 3, y + 4, z - 8), g, art=dict(north=[(1, 1, ['K..K'], P)]))
        for sx in (-1, 1):
            if kind == 'ram': R.box((x + sx * 4, y + 4, z - 4), (x + sx * 7, y + 9, z + 2), k_).box((x + sx * 5, y - 1, z), (x + sx * 8, y + 5, z + 3), k_).box((x + sx * 5, y - 1, z - 5), (x + sx * 7, y + 2, z + .5), n)
            if kind == 'crown': R.box((x + sx * 1.5, y + 7.5, z - 4), (x + sx * 3.5, y + 15, z - 2), n)
            if kind == 'frill': R.box((x + sx * 4, y, z - 3), (x + sx * 9, y + 8, z - 2), w).box((x + sx * 2, y + 7.5, z - 5), (x + sx * 4, y + 12, z - 3), n)
        if kind == 'crown': R.box((x - 1, y + 7.5, z - 6), (x + 1, y + 13, z - 4), n)
        R.part(j, jv).box((x - 3, y - 3, z - 14), (x + 3, y, z - 3), b)
    R.part('n1s', (0, 27, -13)).box((-4, 25, -22), (4, 36, -9), g); R.part('n2s', (0, 35, -21.6)).box((-3, 33, -29), (3, 43, -18), g); head('hs', 'js', (0, 42, -29), (0, 40.6, -31.6), 0, 41, -24, '#28c0b8', 'crown')
    R.part('n1c', (5.6, 26, -12)).box((3, 22, -17), (10, 31, -8), g).box((8, 25, -22), (15, 33, -14), g); R.part('n2c', (13, 31, -19.6)).box((10, 28, -26), (17, 36, -17), g).box((15, 30, -30), (21, 38, -22), g); head('hc', 'jc', (19, 35.6, -26), (19, 34.2, -28.6), 19, 34.5, -22.5, '#e02a2a', 'ram')
    R.part('n1h', (-5.6, 26, -12)).box((-10, 22, -17), (-3, 31, -8), g).box((-15, 25, -22), (-8, 34, -14), g); R.part('n2h', (-12.6, 32.6, -19.4)).box((-17, 30, -26), (-10, 38, -17), g).box((-21, 33, -30), (-15, 41, -22), g); head('hh', 'jh', (-18.6, 39, -26.6), (-18.6, 37.6, -29.2), -18.5, 37.8, -23, '#b06af0', 'frill'); return R
def ferro():
    R = Rig('fe', 2); m = F_(['#08080e', '#0e0f18', '#161824', '#262a3c', '#6a7290'], 'gloss', .7, src='fe_up'); k = F_(['#05050a', '#0a0b12', '#11131c', '#1c2030', '#4a5270'], 'gloss', .5, src='fe_up')
    e = ['KKKKKKKK', 'PWWPPPPP', 'PWWKKPPP', 'BBKKKKBB', 'BBKKKKBB', 'TTKKKKTT', 'TTKKKKTT', 'AAAAAAWA', 'MMMMMMMM']; q = lambda c: (c, 'fe_eyes'); Q = dict(K='#05040a', P=q('#5a2aa8'), B=q('#2a5ad0'), T=q('#24a8c8'), A=q('#6ee6dc'), M=q('#c8fff0'), W='#ffffff', V='#8a4ae0', w='#dfe6ff')
    R.part('pool', (0, 0, 0)).box((-10, 0, -6.5), (10, 1, 6.5), k).box((-7.5, 0, -8.5), (7.5, 1, 8.5), k).box((9.5, 0, 3), (12, 1.5, 5.5), k).box((-12, 0, -3), (-9.5, 1.5, -.5), k)
    R.part('body', (0, 1, 0)).box((-6.5, .5, -5.5), (6.5, 9, 5.5), m)
    M = {'': ['V..V', '.VV.'], 'happy': ['V..V', '.VV.'], 'grin': ['VVVV', 'VwwV', '.VV.'], 'fierce': ['.VV.', 'V..V'], 'hurt': ['V.V.', '.V.V'], 'wide': ['.VV.', 'V..V', '.VV.'], 'sleepy': ['.VV.'], 'blink': ['V..V', '.VV.'], 'maw': ['....']}
    face = lambda kd: dict(north=[(1, 1, eye([r[::-1] for r in e], kd, True), Q), (13, 1, eye(e, kd), Q), (9, 11, M.get(kd, M['']), Q)])
    R.part('eyes', (0, 7.4, -6)).box((-5.5, 1.5, -6), (5.5, 9, -5.2), m, art=face)
    R.part('crown', (0, 9.4, .4)).box((-5, 8.5, -4), (5, 11.5, 4.5), m).box((-3, 11, -2.5), (3, 13, 2.5), m)
    for x, z, y in ((0, 0, 13), (-3.5, 2, 11.5), (3.5, 2, 11.5), (-3.5, -2.5, 11.5), (3.5, -2.5, 11.5)): R.box((x - 1, y - .5, z - 1), (x + 1, y + 1, z + 1), k).box((x - .5, y + .5, z - .5), (x + .5, y + 2.5, z + .5), k)
    R.part('pr', (5.9, 4.6, -1.6)).box((5.5, 3, -3), (9, 5.5, -.5), m).box((8, 2, -4.5), (10.5, 4.5, -2), m); R.mirror('pr', 'pl'); return R
def sapling():
    """a little tree, up and about. (Take two: the owner, of the first, "Lost most of its charm with the basic oak colors and the face seems off": his own pale bark and cream face again, the amber eyes with a dark ring, the blush, the blue mushrooms on his hip, the sun in his chest. What's new is the hair: vanilla's leaves, a fringe of them, and an apple hanging off)"""
    import random
    R = Rig('sp3', 2); rn = random.Random(11); lg = F_(['#7a6d60', '#8b7e70', '#a69a8a', '#b4a898', '#c8beae'], 'quill', .8, src='sp3_bark'); cr = F_(['#d8c4a0', '#e6d3b2', '#eee0c4', '#f2e4c8', '#f8f0de'], 'cloth', .5, src='sp3_face'); l = F_(['#3f7a3a', '#4d8a44', '#5fa04e', '#7ab85e', '#9ad478'], 'leaf', .6, src='sp3_fol'); lt = F_(['#5c9a4c', '#6fae58', '#86c468', '#a0d87e', '#c0ec9c'], 'leaf', .6, src='sp3_leaf')
    rt = F_(['#5e4c40', '#6e5a4a', '#7a6555', '#92806c', '#a8927c'], 'grain', src='sp3_root'); ms = F_(['#4c7534', '#5b8a3e', '#6c9a46', '#79a94e', '#92c064'], 'grain', .5, src='sp3_moss'); a = F_(['#7c1410', '#a81e18', '#d02e24', '#ea4a38', '#ff8a70'], 'flat'); y = F_(['#b8800e', '#d89a20', '#efbd2c', '#ffdf6e', '#fff6c0'], 'flat', .6, src='sp3_gold', light=9)
    mu = F_(['#2e86c0', '#3e9ed8', '#4cb6ee', '#78d8ff', '#c9f4ff'], 'flat', src='sp3_mushlt', light=5); st = F_(['#d8d0c0', '#ece6da', '#ffffff'], 'flat', .4, src='sp3_stem'); pt = F_(['#d87a9a', '#f0a0ba', '#ffc4d6', '#ffe4ec'], 'flat', src='sp3_petal')
    q = lambda c: (c, 'sp3_eyes'); Q = dict(K='#2a160c', R='#5a3212', A=q('#e08a22'), Y=q('#ffc04a'), W='#fffbe8', p='#f0a090', m='#6a3a24', d='#8b7e70'); Q['w'] = '#fff0d0'
    e = ['.RRR.', 'RYWWR', 'RAWKR', 'RAKKR', 'RAAYR', '.RRR.']
    M = {'': ['m....m', '.mmmm.'], 'happy': ['mmmmmm', '.mppm.'], 'surprised': ['.mm.', '.mm.'], 'hurt': ['.mm.', 'm..m'], 'focus': ['.mm.'], 'sleepy': ['.mm.'], 'dizzy': ['m.m.', '.m.m']}
    def face(k):
        z = {**Q, 'K': '#3a2010'} if k in ('blink', 'happy', 'hurt', 'sleepy', 'focus') else Q; mo = M.get(k, M[''])
        return dict(north=[(2, 4, eye([r[::-1] for r in e], k, True), z), (11, 4, eye(e, k), z), (1, 10, ['ppp'], Q), (14, 10, ['ppp'], Q), (10 - len(mo[0]) // 2 - 1, 11, mo, Q)])
    R.part('body', (0, 4.6, 0)).box((-3, 4.5, -2.5), (3, 12.5, 2.5), lg, art=dict(north=[(1, 11, ['d.d'], Q), (8, 6, ['dd'], Q)])).box((-1, 7.5, -2.9), (1, 9.5, -2.3), y).box((-3.5, 11, -3), (3.5, 12.5, 3), ms).box((-3.4, 4.2, -2.9), (3.4, 5.6, 2.9), rt)
    for x, w in ((-3.4, 1.5), (-1, 1), (1.5, 1.5)): R.box((x, 10, -3.1), (x + w, 11.5, -2.4), ms)
    R.box((-4.4, 6.5, -.5), (-3, 7.2, .3), st).box((-5.5, 7, -1.5), (-3, 8.2, 1.2), mu).box((-4.2, 8.8, .6), (-3, 9.3, 1.3), st).box((-4.8, 9.2, .2), (-3, 10, 1.8), mu)
    R.part('head', (0, 12.2, 0)).box((-5, 12, -4), (5, 20, 4.5), lg).box((-4.5, 12.4, -4.5), (4.5, 19.6, -3.5), cr, art=face).box((5, 14.5, .5), (6, 16, 2), lg).box((-6, 15.5, 0), (-5, 17, 1.5), lg)
    R.part('crown', (0, 19.4, .5)).box((-6.5, 19, -5.5), (6.5, 23, 7), l).box((-4.5, 22.5, -3.5), (4.5, 26, 5), l).box((-7.5, 20, -3), (-6, 22.5, 3.5), lt).box((6, 19.5, -1), (7.5, 22, 5), lt).box((-3, 25.5, -2), (2, 27, 3), lt)
    x = -6
    while x < 6: w = rn.choice((1, 1.5, 2)); w = min(w, 6 - x); R.box((x, 19 - rn.choice((.5, 1, 1, 1.5, 2)) * (1 if abs(x + w / 2) > 1.5 else .5), -6), (x + w, 20.5, -4.8), lt if rn.random() < .5 else l); x += w
    for sx in (-1, 1):
        z = -4.5
        while z < 5.5: w = rn.choice((1.5, 2, 2.5)); R.box((sx * 5.8, 19 - rn.choice((.5, 1, 2, 3)), z), (sx * 7, 20.5, min(6.5, z + w)), l if rn.random() < .5 else lt); z += w
    R.box((-.4, 26.5, 0), (.4, 28.5, .8), F_(['#4c8a34', '#6cb04a', '#90d068'], 'flat')).box((.3, 27.8, -.4), (2.8, 28.6, 1.2), lt, (0, 0, 14)).box((-2.8, 27.8, -.4), (-.3, 28.6, 1.2), lt, (0, 0, -14)).box((-4, 25.7, 2.5), (-2.5, 26.7, 4), pt)
    R.box((6.4, 17.5, -4), (6.9, 19.5, -3.5), rt).box((5.4, 14.9, -5), (7.9, 17.4, -2.5), a, art=dict(north=[(3, 1, ['W'], Q)], east=[(3, 1, ['W'], Q)], west=[(1, 1, ['W'], Q)])).box((6.8, 17.4, -4.3), (8.4, 17.9, -3), lt)
    R.part('armr', (2.9, 11.1, 0)).box((2.5, 8.5, -1), (5.2, 11.5, 1), lg).box((3.6, 11, -.6), (5.4, 12, .8), lt); R.part('handr', (5.3, 8.7, -.4)).box((4.4, 6, -1.4), (6.2, 9.5, .4), lg)
    for x, z, y0 in ((4.2, -1.8, 4.9), (5.2, -2, 4.6), (5.7, -.6, 5)): R.box((x, y0, z), (x + .7, 6.4, z + .8), rt)
    R.box((5.8, 7.5, -1), (7, 8.5, .4), lt); R.mirror('armr', 'arml'); R.mirror('handr', 'handl')
    R.part('legr', (1.9, 4.7, 0)).box((.5, .8, -1.5), (3.2, 5, 1.5), lg).box((.3, 0, -2), (3.6, 1.6, 2), rt)
    for x, z, w, d in ((.4, -3.4, .9, 1.6), (1.6, -3.8, .9, 2), (2.9, -3.2, .9, 1.6), (3.4, .2, 1.4, 1)): R.box((x, 0, z), (x + w, .8, z + d), rt)
    R.mirror('legr', 'legl'); return R
def dryad():
    """her cap only"""
    kill = {'pd_cap', 'pd_cspot', 'pd_mblue', 'pd_gill'}; keep = lambda e, name: not any(re.sub(r'(_lit|_c\d)$', '', q['texture'][1:]) in kill for q in e['faces'].values())
    R = Rig('pd', 2); c = F_(['#1c3f8c', '#2450ac', '#2c60c8', '#3a74dc', '#5a94f0'], 'cap', .8, src='pd_cap'); g = F_(['#8fb0ac', '#a8c6c2', '#bfd8d4', '#d4e8e4', '#e8f6f2'], 'quill', .3, src='pd_gill'); O = dict(O=('#ee7a22', 'pd_cspot'), o=('#ff9a44', 'pd_cspot')); A = ['OOo', 'OOO', 'OOO']; B = ['Oo', 'OO']
    import importlib; pv = importlib.import_module('pale_dryad_art').PIVOT['head']; X, Y, Z = 0, pv[1] + 4.2, pv[2] + .3
    R.part('head', pv, keep).box((X - 6, Y, Z - 6), (X + 6, Y + 3.5, Z + 6), c, art=dict(north=[(3, 1, A, O), (17, 3, B, O)], south=[(6, 2, A, O), (18, 1, B, O)], east=[(3, 3, B, O), (14, 1, A, O)], west=[(6, 1, A, O), (18, 3, B, O)], up=[(1, 2, B, O), (19, 17, A, O), (2, 19, B, O), (18, 2, B, O)])).box((X - 4, Y + 3.5, Z - 4), (X + 4, Y + 6, Z + 4), c, art=dict(up=[(2, 2, A, O), (9, 7, ['OOOo', 'OOOO', 'OOOO'], O), (3, 11, B, O)], north=[(5, 1, A, O)], south=[(9, 1, B, O)], east=[(3, 1, B, O)], west=[(9, 1, A, O)])).box((X - 5.5, Y - .5, Z - 5.5), (X + 5.5, Y, Z + 5.5), g); return R
RIGS = dict(goose=goose, eldritch=eldritch, holy=holy, talus=talus, trivyrn=trivyrn, ferro=ferro, sapling=sapling, dryad=dryad)
MODS = dict(gq='goldendoodle_pet_art', gk='goldendoodle_boss_art', gh='goldendoodle_holy_art', tl='kaiju_ape_art', tw='kaiju_hydra_art', sp3='sapling_pet_art', fe='ferro_pet_art', pd='pale_dryad_art')

def rig(name):
    """the old module's own rig: its joints, whose each part is, and the poses"""
    import importlib; M = importlib.import_module(MODS[name]); return getattr(M, 'R', M)
def parent(name): r = rig(name); return getattr(r, 'PARENT', None) or r.parent
def gap(p, boxes):
    """how far a point is from the nearest of them (turned boxes as if they weren't: they only lean)"""
    return near_(p, boxes)[0]
def near_(p, boxes): return min((sum(max(a[i] - p[i], 0, p[i] - b[i]) ** 2 for i in range(3)) ** .5, [min(max(p[i], a[i]), b[i]) for i in range(3)]) for a, b, *_ in boxes)
def joints():
    """a part turns about its joint: if it's there, and what it's fixed to is there as well, nothing can come apart, whatever the pose"""
    bad = 0
    for k, f in RIGS.items():
        R = f(); Q = parent(R.pre)
        for n, (pv, B) in R.P.items():
            q = Q.get(n)
            if n in ('dryad',) or not q or q not in R.P: continue
            a, b = gap(pv, B), gap(pv, R.P[q][1])
            if n != 'halo' and R.keep.get(n) is None and (a > .55 or b > 2 or b > .3 and gap(near_(pv, R.P[q][1])[1], B) > .05): bad += 1; print(f'  {k}: {n} on {q}: the part {a:.2f} off its joint, what it is on {b:.2f}')
    print('joints:', bad, 'come apart'); return bad

# ------------------------------------------------------------------------------------------------ faces, on their own bodies' pixels
from PIL import Image
import repixel_art as RA, regrid, blockrig
def tint(rp, im, src, sfx):
    """one of ours, in a dye of the old one's"""
    if not sfx or blockrig._pair(rp, src, sfx) is None: return im
    im = im.copy(); seen = {}; q = im.load(); a, b = blockrig._pair(rp, src, sfx); import numpy as np
    for y in range(im.height):
        for x in range(im.width):
            c = q[x, y]
            if c[3] == 0: continue
            if c not in seen: d = np.abs(a - np.array(c[:3])).sum(1); k = d <= d.min() + 10; seen[c] = tuple(int(v) for v in b[k].mean(0)) + (c[3],) if d.min() < 150 else c
            q[x, y] = seen[c]
    return im
def _two(im, k, xl, xr, y, rows, pal, kind, xl0=None):
    r, l = eye(rows, kind), eye(rows, kind, True); y -= len(r) - len(rows); RA.put(im, k, xr, y, r, pal); RA.put(im, k, xl, y, l, pal)
def eraser(kd, rp, sfx):
    im = RA.load('er_face' + sfx) if os.path.exists(RA.SRC + f'er_face{sfx}.png') else RA.load('er_face'); RA.wipe(im, (0, 0, 128, 88), (0, 128)); Q = dict(K='#2a1420', W='#ffffff', D='#3a2030', C='#f06a92', S='#e8d4dc')
    _two(im, 4, 8, 21, 5, ['KKKKKK', 'WDDDDW', 'WDWWDW', 'WDWDDW', 'WDDDDW', 'SDDDDS'], Q, kd); up = kd in ('', 'sad', 'scared', 'wince')
    RA.put(im, 4, 8, 1, ['....KK', '..KK..', 'KK....'] if up else ['KK....', '..KKKK'] if kd == 'focus' else ['.KKKK.'], Q); RA.put(im, 4, 21, 1, ['KK....', '..KK..', '....KK'] if up else ['....KK', 'KKKK..'] if kd == 'focus' else ['.KKKK.'], Q)
    RA.put(im, 4, 4, 11, ['CCCC', 'CCCC'], Q); RA.put(im, 4, 27, 11, ['CCCC', 'CCCC'], Q); RA.put(im, 4, 14, 12, {'happy': ['K......K', '.KKKKKK.'], 'focus': ['.KKKKKK.'], 'scared': ['..KKKK..', '..KKKK..']}.get(kd, ['.K..K..K', 'K.KK.KK.']), Q); return im
def mimic(kd, rp, sfx):
    im = Image.new('RGBA', (64, 64)); Q = dict(K='#1c1208', Y='#ffd23a', O='#e08a14', W='#fff6c8'); _two(im, 2, 3, 16, 1, ['KKKKKK', 'KKKKYY', 'YYKKWY', 'YYKKYY', 'OOKKOO'], Q, kd); return tint(rp, im, 'mm_eyes', sfx)
def cairn(kd, rp, sfx):
    im = Image.new('RGBA', (64, 64)); Q = dict(K='#3a1c08', D='#7a3a08', O='#c86a10', Y='#ffb52a', A='#f08a18', W='#fff2b8'); _two(im, 2, 1, 9, 2, ['.DDD.', 'DYYWD', 'DAYWD', 'DAYYD', 'DOAYD', '.DDD.'], Q, kd); return tint(rp, im, 'cn_eyes', sfx)
def chef(kd, rp, sfx):
    im = RA.chef()['cf_face']
    if not kd: return im
    import random; r = random.Random(3); Q = dict(K='#1a1210', W='#ffffff', G='#d4d4d8', N='#7a1420', R='#c02a34')
    for y in range(0, 17):
        for x in range(32): d = r.choice((-7, 0, 0, 0, 6)); im.paste(tuple(max(0, min(255, c + d)) for c in (240, 138, 52)) + (255,), (x * 2, y * 2, x * 2 + 2, y * 2 + 2))
    big = ['.KKKKKKKKKK.', 'KKWWWWWWWWKK', 'KWWWWWWWWWWK', 'KWWWWWWWWWWK', 'KWWWKKKWWWWK', 'KWWWKWKWWWWK', 'KWWWKKKWWWWK', 'KGGGGGGGGGGK', 'KKGGGGGGGGKK', '.KKKKKKKKKK.']
    if kd == 'blink': e = ['............'] * 6 + ['KKKKKKKKKKKK']
    elif kd == 'happy': e = ['............'] * 3 + ['...KKKKKK...', '.KKK....KKK.', 'KK........KK', 'K..........K']
    elif kd == 'hurt': e = ['............', '.........KK.', '......KKK...', '...KKK......', 'KKK.........', '...KKK......', '......KKK...', '.........KK.']
    else: e = ['............', 'KKKKKKK.....', 'KKKKKKKKKKKK'] + big[3:]
    RA.put(im, 2, 17, 5, e, Q); RA.put(im, 2, 3, 5, [q[::-1] for q in e], Q); RA.put(im, 2, 3, 2, ['.KKKKKKK..'], Q); RA.put(im, 2, 19, 2, ['.KKKKKKK..'], Q)
    if kd == 'shout': RA.put(im, 2, 12, 25, ['NNNNNNNN', 'NRRRRRRN', 'NNNNNNNN'], Q)
    return im
def patch(kd, rp, sfx):
    im = RA.patch()['pt_face']
    if kd:
        Q = dict(K='#20101c', O='#ff9a28', o='#d86a10', L='#ffe08a', c='#6c3cb4', b='#4a2488', G='#e8c060', Y='#f0c030'); RA.put(im, 2, 2, 5, ['ccccc', 'cbccc', 'ccccb', 'cccbc', 'bcccc'], Q); e = eye(['KKKKK', 'KOOOK', 'KOLOK', 'KoooK', 'KKKKK'], kd, True); RA.put(im, 2, 2, 5 - (len(e) - 5), e, Q)
        if kd in ('hurt', 'sleepy', 'wow'): RA.put(im, 2, 6, 13, ['ccccYYYYY', 'cccGYYYYY', 'cccGYYYYY'], Q); RA.put(im, 2, 7, 13, {'wow': ['.KKKK.', '.KKKK.', '.KKKK.'], 'hurt': ['.KKKKK.', 'K.....K'], 'sleepy': ['.KKKKK.']}[kd], Q)
    return tint(rp, im, 'pt_face', sfx)
FACES = dict(er_face=eraser, mm_eyes=mimic, cn_eyes=cairn, cf_face=chef, pt_face=patch)
def others(rp):
    out = {}; [out.update(f()) for f in (RA.stalker, RA.statue, RA.axiom)]; return out
def _down(a):
    f, n, o = a; im = Image.open(f); regrid.down(im, n).save(o); return 1
def faces(rp):
    """-> the textures there are ours of"""
    T = f'{rp}/assets/bm/textures/block/'; new = set(); ls = [x[:-4] for x in os.listdir(T) if x.endswith('.png')]
    for b, fn in FACES.items():
        for t in ls:
            m = re.fullmatch(b + r'((?:_[a-z]+)?)((?:_c\d)?)', t)
            if m: fn(m[1][1:], rp, m[2]).save(T + f'nw_{t}.png'); new.add(t)
    for b, im in others(rp).items():
        for t in ls:
            m = re.fullmatch(re.escape(b) + r'((?:_c\d|_dread|_rust|_vorn)?)', t)
            if m: tint(rp, im, b, m[1]).save(T + f'nw_{t}.png'); new.add(t)
    import pixels as PX, collections; dex = {x['k']: x for x in json.load(open(HERE + '/mod/gen/assets/bmcompanion/dex.json'))}; todo = []
    for k, want in (('patch', 34), ('axiom', 62), ('stalker', 125)):
        by = collections.defaultdict(list)
        for p in dex[k]['p']:
            for t, u, v, a, *_ in PX.faces(p['m'], abs(p['s'][0])): by[t].append(((u * v) ** .5, a))
        for t, l in by.items():
            d = PX.mid(l)
            if d < want * 1.3 or t in new or t.startswith('nw_'): continue
            for q in ls:
                if re.fullmatch(re.escape(t) + r'((?:_c\d|_dread|_rust|_vorn)?)', q): w = Image.open(T + q + '.png').width; n = regrid.size(w, d, want); (n < w) and (todo.append((T + q + '.png', n, T + f'nw_{q}.png')), new.add(q))
    import multiprocessing as mp
    with mp.Pool(4) as pool: pool.map(_down, todo, 16)
    return new
def outfits(rp, only=None):
    """everybody's, on Emma's grid"""
    import pixels as PX, collections, multiprocessing as mp; M = f'{rp}/assets/bm/models/item/'; T = f'{rp}/assets/bm/textures/block/'; dex = {x['k']: abs(x['p'][0]['s'][0]) for x in json.load(open(HERE + '/mod/gen/assets/bmcompanion/dex.json'))}; done = rp + '/../regridded.json'
    if not only and os.path.exists(done) and not os.environ.get('BM_AGAIN'): return 'outfits: done before'
    W = dict(em='emma', ce='celi', av='ava', pq='pearlq', le='leo', cec2='cecil', dm='demo'); by = collections.defaultdict(list)
    for f in os.listdir(M):
        m = re.match(r'(?:fitl?)_[a-z0-9]+_(?:[a-z]+_)?(em|ce|av|pq|le|cec2|dm)_', f)
        if not m: continue
        for t, u, v, a, *_ in PX.faces(f[:-5], dex[W[m[1]]]):
            if re.match(r'(fit|em_|f2_|ft_|cs_|c_|o_|x_)', t) or not re.match(r'(em2|em|ce|av|pq|le|cec2|cec|dm)_', t): by[t].append(((u * v) ** .5, a))
    todo = []
    for t, l in by.items():
        if only and not re.search(only, t): continue
        f = T + t + '.png'
        if not os.path.exists(f) or os.path.exists(f + '.mcmeta'): continue
        d = PX.mid(l); w = Image.open(f).width; n = regrid.size(w, d)
        if d > 122 and n < w: todo.append((f, n, f))
    with mp.Pool(4) as pool: pool.map(_down, todo, 16)
    json.dump(sorted({*(json.load(open(done)) if only and os.path.exists(done) else ()), *(a[0].split('/')[-1] for a in todo)}), open(done, 'w')); return f'outfits: {len(todo)} of {len(by)} textures, on Emma\'s grid'
# ------------------------------------------------------------------------------------------------ what they were, put by
CLASSIC = ('apo', 'om', 'ss', 'relax_cf', 'qx', 'gq', 'gk', 'gh', 'tl', 'tw', 'fe', 'sp3', 'pd', 'pt', 'mm', 'qm', 'er', 'hk', 'st', 'cn', 'cf')
def classic(rp):
    M, I = f'{rp}/assets/bm/models/item/', f'{rp}/assets/bm/items/'; n = 0; rx = re.compile(r'"bm:item/((?:' + '|'.join(CLASSIC) + r')_[a-z0-9_]+)"')
    for d in (M, I):
        for f in os.listdir(d):
            if not f.startswith(tuple(c + '_' for c in CLASSIC)) or os.path.exists(d + 'old_' + f): continue
            s = open(d + f).read(); open(d + 'old_' + f, 'w').write(s if '"layer0"' in s else rx.sub(r'"bm:item/old_\1"', s)); n += 1      # (a flat picture's a picture, not a model)
    return n
def trance(rp):
    """the swirl was laid over where the old eyes were: ours have a face for it"""
    I, M = f'{rp}/assets/bm/items/', f'{rp}/assets/bm/models/item/'; n = 0
    for k, f in RIGS.items():
        R = f()
        if k == 'dryad': continue
        for x in os.listdir(I):
            m = re.fullmatch(re.escape(R.pre) + r'_(' + '|'.join(sorted(R.P, key=len, reverse=True)) + r')((?:_[a-z0-9]+)?)\.json', x)
            if not m: continue
            s = open(I + x).read(); q = f'bm:item/trance_'
            if q not in s: continue
            E, im = R.build(rp, m[1], 'dizzy', m[2]); t = f'bk_{R.pre}_{m[1]}_xtrance{m[2]}'; im.save(f'{rp}/assets/bm/textures/block/{t}.png'); nm = f'{R.pre}_{m[1]}_xtrance{m[2]}'; json.dump({'textures': {'bk': f'bm:block/{t}', 'particle': f'bm:block/{t}'}, 'elements': E}, open(M + nm + '.json', 'w'), separators=(',', ':'))
            s = re.sub(r'\{\s*"type":\s*"minecraft:composite",\s*"models":\s*\[[^\[\]]*?bm:item/trance_[^\[\]]*?\]\s*\}', '{"type":"minecraft:model","model":"bm:item/' + nm + '"}', s); open(I + x, 'w').write(s); n += 1
    return n
def posed(name, pose):
    """[(part, where, turned)] in blocks, as the pack's figures have it"""
    f = RIGS[name](); old = rig(f.pre); ps = old.POSES[pose]; par = parent(f.pre); seen = {}
    qm = lambda a, b: (a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1], a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0], a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3], a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]); qv = lambda q, v: qm(qm(q, (*v, 0)), (-q[0], -q[1], -q[2], q[3]))[:3]
    def w(n):
        if n in seen: return seen[n]
        q = ps.get(n, (0, 0, 0, 1)); q = tuple(map(float, q)) if isinstance(q, (tuple, list)) and len(q) == 4 else (0, 0, 0, 1)
        if par.get(n) is None: r = (tuple(a + b for a, b in zip(old.PIVOT[n], ps.get('_off', (0, 0, 0)))), q)
        else: P0, Q0 = w(par[n]); r = (tuple(a + b for a, b in zip(P0, qv(Q0, tuple(a - b for a, b in zip(old.PIVOT[n], old.PIVOT[par[n]]))))), qm(Q0, q))
        seen[n] = r; return r
    return [(f'bm:{f.pre}_{n}', (-p[0] / 16, p[1] / 16, -p[2] / 16), (-q[0], q[1], -q[2], q[3]), (0, 0, 0, 1), 1.0) for n in f.P for p, q in (w(n),)]
def dolls(rp):
    """the ones with new bodies, small; and solid gold"""
    import importlib, dolls_bake as DB, numpy as np; M, T = f'{rp}/assets/bm/models/item/', f'{rp}/assets/bm/textures/block/'; n = 0
    for who, k in (('gdoodle', 'goose'), ('talus', 'talus'), ('trivyrn', 'trivyrn'), ('ferro', 'ferro'), ('sapling', 'sapling'), ('dryad', None), ('apo', None), ('omega', None), ('knight', None)):
        if k: mod = importlib.import_module(MODS[RIGS[k]().pre]); po = rig(RIGS[k]().pre).POSES; pose = getattr(mod, 'DOLL_POSE', None); pose = pose if pose in po else 'doll' if 'doll' in po else 'sit_a' if who == 'x' else 'idle_a'; parts = posed(k, pose); kw = dict(getattr(mod, 'DOLL', {}) or {}); g = getattr(mod, 'DOLL_GROUPS', None); kw.update(groups=g) if g else None
        if who == 'ferro': parts, kw = posed(k, 'idle_a'), dict(kh=1.0, kb=1.0, kl=1.0)                      # (he's all head already)
        if who == 'talus': parts, kw = posed(k, 'idle_a'), dict(kh=1.45, kb=.86, kl=.7, groups={f'bm:tl_{q}': 'head' if q in ('head', 'jaw') else 'legs' if q[:-1] in ('thigh', 'shin', 'foot') else 'body' for q in RIGS[k]().P})
        if not k: d = {x['k']: x for x in json.load(open(HERE + '/mod/gen/assets/bmcompanion/dex.json'))}[who]; parts = [(p['m'], tuple(p['t']), tuple(p['l']), tuple(p['r']), p['s'][0]) for p in d['p']]; kw = dict(groups={'bm:pd_head': 'head', 'bm:apo_head': 'head', 'bm:apo_jaw': 'head', 'bm:om_head': 'head', 'bm:om_jaw': 'head', 'bm:hk_hollow_head': 'head', **{f'bm:hk_hollow_{q}{z}': 'legs' for q in ('leg', 'shin') for z in 'rl'}})
        lo = min(p[1][1] for p in parts); kw.pop('ground', None); tx, els = DB.bake(rp, parts, **kw); f = M + f'doll_{who}.json'; old = json.load(open(f)); o = {q: v for q, v in old.items() if q not in ('elements', 'textures')}; o.update(textures=tx, elements=els); json.dump(o, open(f, 'w'), separators=(',', ':')); n += 1
        g = M + f'gdoll_{who}.json'
        if os.path.exists(g):
            old = json.load(open(g)); gt = {}
            for q, t in tx.items():
                a = np.asarray(Image.open(f'{T}{t.split("/")[-1]}.png').convert('RGBA')).astype(float) if t.startswith('bm:block/') else None
                if a is None: gt[q] = t; continue
                L = (a[..., :3] @ [.3, .59, .11]) / 255; r = np.array([[0x6a, 0x40, 0x08], [0xb8, 0x80, 0x18], [0xf0, 0xc0, 0x38], [0xff, 0xf0, 0xa8]], float); x = np.clip((.25 + L * .75) * 3, 0, 2.999); i0 = x.astype(int); c = r[i0] + (r[i0 + 1] - r[i0]) * (x - i0)[..., None]; nm = 'gd7_' + t.split('/')[-1]; Image.fromarray(np.dstack([c, a[..., 3]]).astype('uint8')).save(f'{T}{nm}.png'); gt[q] = f'bm:block/{nm}'
            o = {q: v for q, v in old.items() if q not in ('elements', 'textures')}; o.update(textures=gt, elements=els); json.dump(o, open(g, 'w'), separators=(',', ':')); n += 1
    return n
EYES = dict(gq_head=[8, 10.9, 4.9, 3.9, 0], tl_head=[8, 10.2, -3.3, 6, 0], sp3_head=[8, 11.9, 3.4, 4.5, 0], fe_eyes=[8, 6.85, 7.9, 6, 0], tw_hs=[8, 11.5, 3.9, 7, 0])
def eyes():
    """where a pair of glasses goes, and a shadow's red eyes: theirs have moved (eyewear_art's own finder looks for the old ones)"""
    f = HERE + '/mod/src/main/resources/data/bmcompanion/eyes.json'; j = json.load(open(f)); j.update(EYES); [j.pop(k, None) for k in ('tl_head_c4', 'tl_head_c5', 'tl_head_c6')]; open(f, 'w').write('{\n' + ',\n'.join(f'{json.dumps(k)}: {json.dumps(v)}' for k, v in j.items()) + '\n}\n')
def wings(rp):
    """the Sovereign's wings, and the holy pair. (The owner, of the first go: "Pls try again ... They lost a lot with the visual revision": so not a box of them has moved. The Dread's are the Dread armor's own stuff now, plates with black between them, bone for the arms, red only where it's meant; the holy
    ones' feathers lie in clean layers, dipped in gold. They were speckled all over, four times as fine)"""
    import random
    def pic(n, fn, k): im = Image.new('RGBA', (64, 64)); [im.paste(tuple(blockrig.h(fn(x, y))) + (255,), (x * k, y * k, x * k + k, y * k + k)) for y in range(64 // k) for x in range(64 // k)]; im.save(f'{rp}/assets/bm/textures/block/nw_{n}.png')
    red = {(2, 5), (2, 6), (11, 1), (11, 2), (7, 10), (7, 11)}
    pl = lambda x, y, c: c[0] if x % 5 == 4 or (y + (x // 5) * 2) % 6 == 5 else c[3] if (y + (x // 5) * 2) % 6 == 0 else c[2] if (y + (x // 5) * 2) % 6 < 3 else c[1]
    pic('sovn_m', lambda x, y: ('#e0283a' if (x, y - 1) not in red else '#a01424') if (x, y) in red else pl(x, y, ('#050409', '#130f1a', '#1c1626', '#2f2540')), 4)
    pic('sovn_t', lambda x, y: ('#ff4a50' if (x, y) == (6, 3) else '#c02030') if (x, y) in {(6, 3), (6, 4), (13, 9), (13, 10)} else pl(x, y, ('#0c0408', '#2a0c14', '#3e121e', '#5c1c2a')), 4)
    pic('sovn_b', lambda x, y: ('#8a7a60', '#f0e6cc', '#d8cbaa', '#c4b592')[y % 4] if x % 8 != 7 else ('#75674f', '#cfc3a4', '#b8aa88', '#a39472')[y % 4], 4)
    pic('sovn_r', lambda x, y: ('#8c1420', '#c81e2c', '#e8323c', '#c81e2c')[y % 4], 8); pic('sovn_l', lambda x, y: '#ff8078' if (x + y) % 4 == 0 else '#f04a50', 8); pic('sovn_i', lambda x, y: '#24202e' if x % 4 == 3 or y % 4 == 3 else '#6e6682' if y % 4 == 0 else '#463f56', 4)
    pic('sovl_f', lambda x, y: ('#d6d2e2', '#f4f2fa', '#ffffff', '#fffdf6', '#e9e4d6', '#fffdf6', '#ffffff', '#dcd8e6')[x] if y % 4 != 3 else ('#c2bed2', '#dedae8', '#eceaf4', '#e6e2da', '#d6cfbc', '#e6e2da', '#eceaf4', '#c8c4d6')[x], 8)
    pic('sovl_d', lambda x, y: ('#c4c0d4', '#dedaea', '#ebe8f4', '#efeaf0', '#d8d2d0', '#efeaf0', '#ebe8f4', '#cac6d8')[x] if y % 4 != 3 else ('#aeaac2', '#c8c4d8', '#d6d2e2', '#d2ccd2', '#c2bab2', '#d2ccd2', '#d6d2e2', '#b6b2c8')[x], 8)
    pic('sovl_t', lambda x, y: ('#fff8e4', '#ffeebc', '#ffe08a', '#fccc58', '#f4b834', '#e6a01e', '#d48a12', '#bc740a')[y] if x not in (0, 7) else ('#f0e4c4', '#f0d898', '#ecc666', '#e2b03c', '#d49a20', '#c48412', '#b0700a', '#985c06')[y], 8)
    pic('sovl_g', lambda x, y: ('#a87410', '#d89c1e', '#f4c440', '#ffe48a', '#f4c440', '#d89c1e')[y % 6] if x % 8 != 7 else '#8a5c0c', 4); pic('sovl_h', lambda x, y: ('#ffd860', '#fff2b0', '#ffffff', '#fff2b0')[y % 4], 8)
    to = dict(ds_membrane='sovn_m', ds_membrane_t='sovn_t', ds_wbone='sovn_b', ds_horn_r='sovn_r', ds_red_l='sovn_l', ds_iron='sovn_i', dvn_feather='sovl_f', dvn_feather_d='sovl_d', dvn_ftip='sovl_t', dvn_gold='sovl_g', dvn_halo='sovl_h', dvn_halo_w='sovl_h'); M = f'{rp}/assets/bm/models/item/'; n = 0
    for f in os.listdir(M):
        if not re.fullmatch(r'(sov_wings(_holy)?_3d|sv[nl]_[a-z0-9_]+)\.json', f): continue
        s = open(M + f).read(); q = re.sub(r'"bm:block/([a-z0-9_]+)"', lambda m: f'"bm:block/nw_{to[m[1]]}"' if m[1] in to else m[0], s); open(M + f, 'w').write(q); n += q != s
    return n
def mount(rp):
    """the Admiral's own ship, to ride: square plates, where it was a disc of sixteen sides. As big as it was, and its middle where it was"""
    import blockies, tempfile; F = blockies.mount(); d = tempfile.mkdtemp(); F.write(d); M = f'{rp}/assets/bm/models/item/mothership3d.json'; j = json.load(open(d + '/bm/models/item/dr_mount.json')); old = json.load(open(M)); shutil.copy(d + '/bm/textures/block/dr_mount.png', f'{rp}/assets/bm/textures/block/bk_mount.png'); shutil.rmtree(d); k = 23.6 / 54
    for n, e in enumerate(j['elements']):
        g = (n % 9) * .003
        for q, sg in (('from', -1), ('to', 1)): x, y, z = e[q]; e[q] = [round(8 + (x - 8) * k + sg * g, 3), round(1.2 + (y - 8) * k + sg * g, 3), round(8 + (z - 8) * k + sg * g, 3)]
    old['textures'] = dict(t='bm:block/bk_mount', particle='bm:block/bk_mount'); old['elements'] = j['elements']; json.dump(old, open(M, 'w'), separators=(',', ':')); return 1
def knights(rp):
    """the Statue's new armor on every knight there is: the Dread's and the Vorn's, standing and awake (the owner: "are they pixel consistent for both vorn and hollow varieties?": they weren't). And the bone, the hems and the lit lines as fine as the plates"""
    import numpy as np; T = f'{rp}/assets/bm/textures/block/'; M = f'{rp}/assets/bm/models/item/'; mine = RA.statue(); new = set(); lum = lambda a: a[..., :3] @ np.array([.3, .59, .11])
    arr = lambda t: np.asarray(Image.open(T + t + '.png').convert('RGBA')).astype(float)
    for fam in ('hk_h', 'kn_dl', 'kn_ds', 'kn_vl', 'kn_vs'):
        for q in ('plate', 'iron', 'dark', 'trim', 'cloth'):
            t = f'{fam}_{q}'
            if fam == 'hk_h' or not os.path.exists(T + t + '.png'): continue
            a = np.asarray(mine[f'hk_h_{q}'].convert('RGBA')).astype(float); b = arr(t); c = b[b[..., 3] > 99][:, :3].mean(0); L = lum(a); glow = (a[..., 2] - a[..., 0]) > 60 if q == 'plate' else np.zeros(L.shape, bool); k = (L / max(1, L[~glow].mean()))[..., None]; lift = max(1, 26 / max(1, lum(c[None])[0])); o = np.clip(c * lift * k, 0, 255)
            if glow.any() and os.path.exists(T + fam + '_accent.png'): g = arr(fam + '_accent')[..., :3].mean((0, 1)); o[glow] = np.clip(g * (L[glow] / L[glow].mean())[:, None], 0, 255)
            Image.fromarray(np.dstack([o, a[..., 3]]).astype('uint8')).save(T + f'nw_{t}.png'); new.add(t)
        for q in ('bone', 'hem', 'tip', 'accent', 'grip', 'stalk'):
            for sfx in [''] + ([f'_c{i}' for i in range(1, 8)] if fam == 'hk_h' else []):
                t = f'{fam}_{q}{sfx}'
                if not os.path.exists(T + t + '.png'): continue
                im = Image.open(T + t + '.png').convert('RGBA')
                if im.width != im.height or im.width > 32: continue
                a = np.asarray(im.resize((im.width * 2, im.width * 2), 0)).astype(float).copy(); n = a.shape[0]; import random; r = random.Random(t.replace(sfx, '') if sfx else t)
                for y in range(n):                             # (a crack, a chip, a lit edge: a pixel each)
                    for x in range(n):
                        z = r.random(); a[y, x, :3] *= .8 if z < .07 else 1.14 if z > .93 else .93 if y % 4 == 3 else 1.05 if y % 4 == 0 else 1
                Image.fromarray(np.clip(a, 0, 255).astype('uint8')).save(T + f'nw_{t}.png'); new.add(t)
    n = 0; rx = re.compile(r'"bm:block/([a-z0-9_]+)"')
    for f in os.listdir(M):
        if not re.match(r'(kn_|hk_|doll_knight|gdoll_knight)', f): continue
        s = open(M + f).read(); q = rx.sub(lambda m: f'"bm:block/nw_{m[1]}"' if m[1] in new else m[0], s)
        if q != s: open(M + f, 'w').write(q); n += 1
    return n
def skiffs(rp):
    """yours, in every paint: a star, because a square was laid across a square at 45 degrees. That one's taken off; what's left has stepped corners, like the Vorn's (ufo_art.disc)"""
    M = f'{rp}/assets/bm/models/item/'; n = 0
    for f in os.listdir(M):
        if not re.match(r'(ufo3d|skiff_)', f): continue
        j = json.load(open(M + f)); E = j.get('elements')
        if not E: continue
        big = lambda e: min(e['to'][0] - e['from'][0], e['to'][2] - e['from'][2]) > 2 and max(e['to'][0] - e['from'][0], e['to'][2] - e['from'][2]) > 5; turned = lambda e: abs((e.get('rotation') or {}).get('angle', 0)) in (22.5, 45) and (e['rotation'].get('axis') == 'y')
        cut = [e for e in E if turned(e) and big(e)]
        if cut: j['elements'] = [e for e in E if e not in cut]; json.dump(j, open(M + f, 'w'), separators=(',', ':')); n += 1
    return n
def apply(rp):
    eyes()
    a = classic(rp); n = sum(f().write(rp, None) for f in RIGS.values()); t = trance(rp); new = faces(rp); M = f'{rp}/assets/bm/models/item/'; c = 0; rx = re.compile(r'"bm:block/([a-z0-9_]+)"')
    for f in os.listdir(M):
        if f.startswith(('old_', 'dsk_', 'dsh_')) or not f.endswith('.json'): continue
        s = open(M + f).read(); q = rx.sub(lambda m: f'"bm:block/nw_{m[1]}"' if m[1] in new else m[0], s)
        if q != s: open(M + f, 'w').write(q); c += 1
    return f'minecrafty: {a} put by, {n} bodies, {t} trances, {len(new)} textures on {c} models, {wings(rp)} wings, {__import__("serpent_heads").apply(rp)} serpents, {mount(rp)} ship, {knights(rp)} of knights, {skiffs(rp)} skiffs, {dolls(rp)} dolls; ' + outfits(rp)
if __name__ == '__main__':
    sys.path.insert(0, HERE + '/tools')
    if 'check' in sys.argv: sys.exit(joints())
    print(apply(HERE + '/out_p2/BlackMarket_RP'))
