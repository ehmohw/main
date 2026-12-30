"""7.1: the ones with curves, drawn again out of boxes (blockart). Drafts: python3 blockies.py <folder>"""
import sys
from blockart import Fig, Skin
P = dict(K='#15101a', W='#ffffff', G='#2fae4a', D='#14602a', L='#7be08a', Y='#ffd84a', E='#23b56a', e='#0e6a3c', w='#c8fff0', R='#d8302a', r='#8a1414', P='#b06af0', p='#5a2aa0', B='#3a7ae0', T='#28c0b8', t='#0e6a68', O='#f08a28', g='#9a98a0')
def goose():
    F = Fig('dr_goose', 40); g = Skin(['#a8690c', '#c98a14', '#e6ab22', '#f4c63e', '#ffe07a'], 'feather'); s = Skin(['#b8780f', '#d99a1a', '#eeb92e', '#fbd253', '#ffe890'], 'grain'); q = Skin(['#8a540a', '#b67a12', '#dba01e', '#f0c038', '#ffe07a'], 'quill')
    c = Skin(['#c9b070', '#e0ca8a', '#f0dda4', '#faecc0', '#fff6d8'], 'feather', .7); o = Skin(['#a8480c', '#cf6414', '#ec7d1c', '#ff9a34', '#ffb85a'], 'flat'); od = Skin(['#7c3208', '#a84a0e', '#cf6414', '#e8781c', '#ff9a34'], 'flat')
    clover = ['.GG.GG.', 'GLGGLGG', 'GGGGGGG', '.GGYGG.', 'GGGGGGG', 'GLGGLGG', '.GG.GG.', '...D...', '...D...']
    F.box((-8, 10, -8), (8, 24, 12), g); F.box((-6, 13, 12), (6, 24, 17), g); F.box((-7, 8, -6), (7, 10, 9), c)
    F.box((-6, 11, -11), (6, 23, -8), c.on(north=(2, 1, clover, P)))
    for i, (x, r) in enumerate(((-4, 14), (0, 22), (4, 14))): F.box((x - 2, 20, 16), (x + 2, 23, 24), q, rot=(r, 0, 0), at=(x, 21, 16))
    F.box((8, 12, -6), (10, 23, 9), q, both=True); F.box((8, 13, 9), (10, 20, 14), q, both=True); F.box((8, 21, -7), (10, 25, 4), s, both=True)
    F.box((-3, 22, -12), (3, 40, -6), s); F.box((-4, 21, -12.5), (4, 25, -5), g)
    eye = ['KKKK', 'KWWK', 'KWKK', 'KKKK']
    F.box((-5, 38, -15), (5, 48, -5), s.on(west=(1, 3, eye, P), east=(5, 3, [r[::-1] for r in eye], P), north=[(0, 3, ['KK', 'WK', 'KK', 'KK'], P), (8, 3, ['KK', 'KW', 'KK', 'KK'], P)]))
    F.box((-3, 40, -22), (3, 43, -15), o.on(up=[(1, 2, ['r..r'], P), (2, 5, ['EE', 'Ee'], P)])); F.box((-3, 38, -20), (3, 40, -15), od)
    F.box((-1, 48, -11), (1, 53, -9), s); F.box((-3, 48, -10), (-1, 51, -8), s, rot=(0, 0, 14)); F.box((1, 48, -10), (3, 51, -8), s, rot=(0, 0, -14))
    F.box((3, 2, 0), (5, 9, 2), o, both=True); F.box((2, 0, -6), (6, 2, 3), o, both=True); F.box((6, 0, -5), (7, 1, 0), od, both=True); F.box((1, 0, -5), (2, 1, 0), od, both=True); F.box((2.5, 5, -.5), (5.5, 7, 2.5), Skin(['#0e6a68', '#1a9a94', '#28c0b8', '#5ae0d4', '#a8fff4'], 'flat')); return F
def talus():
    F = Fig('dr_talus', 26); m = Skin(['#1d3a16', '#28501c', '#366a26', '#478432', '#5f9e42'], 'fur'); s = Skin(['#3a3734', '#4c4844', '#5e5954', '#726c66', '#8a847c'], 'stone'); d = Skin(['#2a2826', '#393633', '#4a4642', '#5a5550', '#6c6660'], 'stone')
    c = Skin(['#5a2a9a', '#7a3ec0', '#9a5ce0', '#bd86f4', '#e6c8ff'], 'crystal', .5, light=6); b = Skin(['#a89878', '#c4b490', '#d8caa8', '#e8dcc0', '#f6eeda'], 'grain', .6); v = Skin(['#244a18', '#33661f', '#457f2a', '#5b9a38', '#78b54e'], 'quill')
    rune = ['PPPP..', '...PP.', '....PP', '...PP.', 'PPPP..']
    F.box((-12, 20, -8), (12, 44, 9), m); F.box((-14, 38, -10), (14, 54, 9), m); F.box((-9, 20, -11), (9, 38, -8), s.on(north=(2, 6, ['P....PPPP....P', 'PP...P..P...PP', '.PPPPP..PPPPP.'], P)))
    F.box((14, 32, -7), (23, 53, 7), m, both=True); F.box((15, 14, -9), (25, 32, 6), s.on(north=(2, 7, rune, P)), both=True); F.box((14, 29, -10), (26, 34, 7), m, both=True); F.box((14, 0, -11), (26, 14, 7), d, both=True)
    for x in (16, 20, 24): F.box((x - 1.5, 0, -14), (x + 1.5, 4, -11), s, both=True)
    F.box((3, 5, -4), (12, 20, 8), m, both=True); F.box((2, 0, -9), (13, 5, 9), d, both=True)
    F.box((-7, 36, -22), (7, 50, -10), s.on(north=[(1, 4, ['PPP', 'WPP'], P), (10, 4, ['PPP', 'PPW'], P), (4, 9, ['K....K'], P)])); F.box((-8, 47, -23), (8, 54, -9), m); F.box((-6, 32, -21), (6, 37, -10), d); F.box((5, 34, -24), (8, 37, -21), b, both=True); F.box((6, 37, -24), (8, 42, -22), b, both=True)
    for x, z, w, t in ((14, -1, 5, 17), (18, 2, 4, 12), (12, 4, 4, 9), (17, -5, 3, 7)): F.box((x, 52, z), (x + w, 52 + t, z + w), c, rot=(0, 0, -14 if x > 13 else -4), at=(x, 52, z), both=True)
    F.box((-13, 40, -10.6), (-11, 50, -9.9), v); F.box((15, 24, -10.6), (17, 32, -9.9), v); F.box((-22, 22, -10.6), (-20, 31, -9.9), v)
    for x, y, z in ((-9, 54, -4), (6, 54, 3)): F.box((x, y, z), (x + 2, y + 2, z + 2), Skin(['#c04a7a', '#e06a9a', '#f48ab4', '#ffb0d0', '#ffe0ee'], 'flat'))
    return F
def trivyrn(gold=True):
    F = Fig('dr_trivyrn', 30); g = Skin(['#8a540a', '#b0740f', '#d49a1c', '#efbd38', '#ffe27a'], 'scale'); b = Skin(['#b08a4a', '#c8a662', '#dcc07e', '#ecd69c', '#f8eac0'], 'quill', .6); d = Skin(['#5a3408', '#7c4c0c', '#9e6612', '#c0821c', '#dca032'], 'scale'); w = Skin(['#7a3a10', '#9a5016', '#b8681e', '#d08430', '#e8a650'], 'quill', .4)
    n = Skin(['#8a7a5a', '#a89872', '#c4b48c', '#dccea8', '#f0e6c8'], 'grain'); k = Skin(['#4a3018', '#644424', '#805a32', '#9c7444', '#ba925c'], 'grain')
    F.box((-9, 15, -14), (9, 32, 14), g); F.box((-7, 13, -12), (7, 15, 12), b); F.box((-10, 24, -17), (10, 36, -8), g); F.box((-7, 20, -18), (7, 34, -17), b)
    for z in (-13, 6): F.box((5, 5, z), (12, 20, z + 8), g, both=True); F.box((5, 0, z - 2), (12, 5, z + 7), d, both=True); [F.box((x, 0, z - 4), (x + 2, 2, z - 2), n, both=True) for x in (5, 7.5, 10)]
    for i, (z, y, t) in enumerate(((14, 19, 11), (23, 16, 8), (31, 12, 6), (39, 9, 4))): F.box((-t / 2, y, z), (t / 2, y + t, z + 9), g if i % 2 == 0 else g); F.box((-1, y + t, z + 2), (1, y + t + 3, z + 6), d)
    for y, z in ((36, -13), (32, -4), (32, 4), (32, 11)): F.box((-1, y, z), (1, y + 5, z + 5), d)
    def head(x, y, z, yaw, iris, kind):
        o = (x, y, z); R = (0, yaw, 0); e = [iris * 3, iris + 'K' + iris]
        F.box((x - 5, y, z - 10), (x + 5, y + 9, z), g.on(west=(3, 2, [iris * 3, 'K' + iris + iris], P), east=(4, 2, [iris * 3, iris + iris + 'K'], P), north=[(1, 2, [iris * 2, 'K' + iris], P), (7, 2, [iris * 2, iris + 'K'], P)]), rot=R, at=o); F.box((x - 4, y + 2, z - 17), (x + 4, y + 6, z - 10), g.on(north=(1, 1, ['K....K'], P)), rot=R, at=o); F.box((x - 4, y - 1, z - 16), (x + 4, y + 1, z - 4), b, rot=R, at=o)
        for sx in (-1, 1):
            if kind == 'ram': F.box((x + sx * 5, y + 5, z - 4), (x + sx * 8, y + 10, z + 2), k, rot=R, at=o); F.box((x + sx * 6, y, z), (x + sx * 9, y + 6, z + 3), k, rot=R, at=o); F.box((x + sx * 6, y, z - 5), (x + sx * 8, y + 3, z), n, rot=R, at=o)
            if kind == 'crown': F.box((x + sx * 2, y + 9, z - 4), (x + sx * 4, y + 17, z - 2), n, rot=R, at=o); F.box((x - 1, y + 9, z - 6), (x + 1, y + 14, z - 4), n, rot=R, at=o)
            if kind == 'frill': F.box((x + sx * 5, y + 1, z - 3), (x + sx * 10, y + 9, z - 2), w, rot=R, at=o); F.box((x + sx * 3, y + 9, z - 5), (x + sx * 5, y + 13, z - 3), n, rot=R, at=o)
    for sx, iris, kind in ((-1, 'R', 'ram'), (1, 'P', 'frill')):
        F.box((sx * 4, 31, -20), (sx * 11, 40, -11), g); F.box((sx * 9, 36, -25), (sx * 15, 45, -18), g); F.box((sx * 11, 41, -28), (sx * 17, 49, -22), g); head(sx * 15, 47, -23, -sx * 16, iris, kind)
    F.box((-4, 35, -18), (4, 46, -10), g); F.box((-3.5, 44, -20), (3.5, 56, -13), g); head(0, 54, -14, 0, 'T', 'crown')
    F.box((9, 32, -7), (12, 50, -4), d, rot=(0, 0, -22), at=(9, 32, -5), both=True)
    F.box((11, 34, -4.5), (12, 58, 14), w, rot=(0, 0, -34), at=(10, 33, -5), both=True); F.box((11, 40, 14), (12, 56, 21), w, rot=(0, 0, -34), at=(10, 33, -5), both=True); F.box((10.5, 55, -6), (12.5, 60, 15), d, rot=(0, 0, -34), at=(10, 33, -5), both=True); return F
def ferro():
    F = Fig('dr_ferro', 40); m = Skin(['#08080e', '#0e0f18', '#161824', '#262a3c', '#6a7290'], 'gloss', .7); k = Skin(['#05050a', '#0a0b12', '#11131c', '#1c2030', '#4a5270'], 'gloss', .5)
    e = ['KKKKKKKK', 'PWWPPPPP', 'PWWKKPPP', 'BBKKKKBB', 'BBKKKKBB', 'TTKKKKTT', 'TTKKKKTT', 'AAAAAAWA', 'MMMMMMMM']; Q = dict(K='#05040a', P='#5a2aa8', B='#2a5ad0', T='#24a8c8', A='#6ee6dc', M='#c8fff0', W='#ffffff'); V = dict(V='#8a4ae0')
    F.box((-18, 0, -14), (18, 2, 14), k); F.box((-14, 0, -18), (14, 2, 18), k); F.box((-13, 2, -11), (13, 18, 11), m.on(north=[(3, 1, e, Q), (15, 1, e, Q), (11, 12, ['V..V', '.VV.'], V)])); F.box((-10, 18, -8), (10, 23, 8), m); F.box((-6, 23, -5), (6, 26, 5), m)
    for x, z, y in ((0, 0, 26), (-7, 3, 23), (7, 3, 23), (-7, -5, 23), (7, -5, 23)): F.box((x - 2, y, z - 2), (x + 2, y + 2, z + 2), k); F.box((x - 1, y + 2, z - 1), (x + 1, y + 5, z + 1), k)
    F.box((13, 5, -6), (18, 10, -1), m, both=True); F.box((17, 3, -9), (21, 7, -4), m, both=True); F.box((20, 0, 6), (24, 3, 10), k); F.box((-25, 0, -4), (-21, 3, 0), k); F.box((9, 0, -23), (12, 2, -20), k); return F
def cap(blue=True):
    """hers, on her own head: a big mushroom's, as the game grows them"""
    F = Fig('dr_cap', 34 * .931 / .931); c = Skin(['#1c3f8c', '#2450ac', '#2c60c8', '#3a74dc', '#5a94f0'], 'cap', .8); g = Skin(['#8fb0ac', '#a8c6c2', '#bfd8d4', '#d4e8e4', '#e8f6f2'], 'quill', .3); O = {'O': '#ee7a22', 'o': '#ff9a44'}; B3 = ['OOo', 'OOO', 'OOO']; B2 = ['Oo', 'OO']
    F.box((-10, 0, -10), (10, 6, 10), c.on(north=[(3, 1, B3, O), (12, 3, B2, O)], south=[(6, 2, B3, O), (15, 1, B2, O)], east=[(2, 2, B2, O), (11, 1, B3, O)], west=[(5, 1, B3, O), (14, 3, B2, O)], up=[(1, 2, B2, O), (16, 13, B3, O), (2, 15, B2, O)])); F.box((-7, 6, -7), (7, 10, 7), c.on(up=[(2, 2, B3, O), (8, 7, ['OOOo', 'OOOO', 'OOOO'], O), (3, 10, B2, O), (10, 1, B2, O)], north=(5, 1, B3, O), south=(8, 1, B2, O), east=(3, 1, B2, O), west=(8, 1, B3, O))); F.box((-9, -1, -9), (9, 0, 9), g); return F
def crown():
    F = Fig('dr_crown', 34); l = Skin(['#2c5a1c', '#3a7424', '#4a8c2e', '#5fa63c', '#7cc052'], 'leaf', .5); s = Skin(['#4a3820', '#5e482a', '#735a36', '#8a6e44', '#a08456'], 'quill', .5); a = Skin(['#7c1410', '#a81e18', '#d02e24', '#ea4a38', '#ff8a70'], 'flat', 1).on(north=(1, 1, ['W'], P), west=(1, 1, ['W'], P))
    F.box((-10, 0, -10), (10, 8, 10), l); F.box((-7, 8, -7), (7, 14, 7), l); F.box((-12, 2, -5), (-10, 7, 4), l); F.box((10, 1, -3), (12, 6, 6), l); F.box((-4, 1, -12), (5, 6, -10), l); F.box((-5, 2, 10), (4, 7, 12), l)
    F.box((-9, -4, -9), (-8, 0, -8), s); F.box((-8, -2, -9), (-5, -1, -8), l); F.box((-11, -9, -11), (-6, -4, -6), a); return F
def mount():
    F = Fig('dr_mount', 16); p = Skin(['#1e2028', '#2a2d37', '#373b47', '#474c5a', '#606678'], 'plate'); k = Skin(['#0a0a0e', '#121218', '#1b1c24', '#262833', '#3a3d4c'], 'plate'); r = Skin(['#7a120e', '#a01a14', '#c8261c', '#e84030', '#ff7a60'], 'flat', .7); g = Skin(['#1e9a30', '#30c848', '#50f068', '#9affa4', '#e0ffe4'], 'flat', .4, light=12); gl = Skin(['#1a8a2c', '#2ab040', '#46d85c', '#7af08a', '#c8ffd0'], 'grain', 1, light=8)
    F.box((-26, 8, -18), (26, 14, 18), p); F.box((-18, 8, -26), (18, 14, 26), p); F.box((-22, 8, -22), (22, 14, 22), p); F.box((-19, 14, -19), (19, 17, 19), k); F.box((-13, 17, -13), (13, 20, 13), p)
    F.box((-8, 20, -9), (8, 28, 9), k); F.box((-7, 22, -10), (7, 26, -9), gl); F.box((8, 22, -5), (9, 26, 5), gl, both=True); F.box((-5, 28, -5), (5, 31, 6), p)
    for x, z in ((-18, -2), (15, -2)): F.box((x, 17, z), (x + 3, 19, z + 5), r)
    F.box((-6, 10, -27), (6, 13, -26), r); F.box((-6, 10, 26), (6, 13, 27), g); F.box((26, 10, -7), (27, 13, 7), r, both=True)
    for sx in (-1, 1):
        for sz in (-1, 1): F.box((sx * 20, 14, sz * 17), (sx * 17, 21, sz * 20), k); F.box((sx * 20, 21, sz * 17), (sx * 17, 23, sz * 20), g)
        F.box((sx * 12, 4, -24), (sx * 17, 8, -8), k); F.box((sx * 13, 5, -31), (sx * 16, 7, -24), p); F.box((sx * 13, 5, -33), (sx * 16, 7, -31), r); F.box((sx * 5, 31, 1), (sx * 4, 40, 2), k); F.box((sx * 6, 40, 0), (sx * 3, 43, 3), g)
    F.box((-14, 4, -10), (14, 8, 14), k); F.box((-11, 2, -7), (11, 4, 11), p); F.box((-8, 1, -4), (8, 2, 8), g); return F
def wings():
    """the Sovereign's, made as the Dread armor is: plates with black joints between, bone, and a red eye here and there"""
    F = Fig('dr_wings', 34); b = Skin(['#6a5c48', '#8a7a60', '#a89878', '#c6b896', '#e2d8bc'], 'grain', .8); t = Skin(['#17121c', '#241d2c', '#332a3e', '#463a54', '#5c4e6e'], 'plate', 1); r = Skin(['#4a0a10', '#700f18', '#981722', '#c42230', '#f04050'], 'flat', .5)
    def ch(w, hh, eyes=()): return Skin(['#07060a', '#110d16', '#1a1422', '#241b2e', '#33263e'], 'dread', .6, dict(north=[(x, y, ['R', 'R'], dict(R='#d8202e')) for x, y in eyes], south=[(w - 1 - x, y, ['R', 'R'], dict(R='#d8202e')) for x, y in eyes]))
    for (y0, up, n, ln) in ((0, 1, 6, (15, 22, 29, 25, 18, 10)), (-9, 0, 4, (12, 19, 15, 8))):
        x, y = 4, y0
        F.box((1, y - 3, -2), (6, y + 4, 3), t, both=True)
        for i in range(n):
            w = 7; dy = (5, 7, 6, 3, -2, -5)[i] if up else (-3, -2, -4, -5)[i]; y += dy; L = ln[i]
            F.box((x, y - L, 0), (x + w, y, 1), ch(w, L, [((3 + i * 2) % (w - 1), 5 + (i * 7) % 9)] if L > 11 else ()), both=True); F.box((x, y - 1, -1.5), (x + w, y + 3, 2.5), t if i % 2 else b, both=True)
            F.box((x + w - 2, y - L - 4, -.4), (x + w, y - L, 1.4), b if i % 2 == 0 else r, both=True)
            if up and i in (2, 4): F.box((x + 2, y + 3, -.5), (x + 5, y + 7, 1.5), b, both=True); F.box((x + 3, y + 7, 0), (x + 4, y + 9, 1), t, both=True)
            x += w
        F.box((x, y - 5, -1), (x + 3, y + 2, 2), b, both=True); F.box((x + 3, y - 3, -.5), (x + 5, y, 1.5), t, both=True)
    return F
ALL = dict(wings=wings, goose=goose, talus=talus, trivyrn=trivyrn, ferro=ferro, cap=cap, crown=crown, mount=mount)
if __name__ == '__main__':
    for k, f in ALL.items(): F = f(); F.write(sys.argv[1]); print(k, len(F.b), 'boxes', F.px)
