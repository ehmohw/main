"""7.1: FACES (and a chest) ON THEIR OWN BODY'S PIXELS, SQUARE-CORNERED. The owner: "Some followers have lost their Minecraft esthetic ... just due to pixel consistency. But others have a lot of curves." One size of pixel for each character: k is how many of the
texture's own pixels make up one that's seen. Each is laid over a clean piece of the same texture; nothing about the model changes. DRAFTS: python3 repixel_art.py <folder> writes them there and nowhere else."""
import os, sys
from PIL import Image
SRC = os.path.dirname(os.path.abspath(__file__)) + '/out_p2/BlackMarket_RP/assets/bm/textures/block/'
def load(t): return Image.open(SRC + t + '.png').convert('RGBA')
def h(c): c = c.lstrip('#'); return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + ((int(c[6:8], 16),) if len(c) > 6 else (255,))
def put(im, k, x, y, rows, pal):
    for j, r in enumerate(rows):
        for i, c in enumerate(r):
            if c in pal: im.paste(h(pal[c]), ((x + i) * k, (y + j) * k, (x + i + 1) * k, (y + j + 1) * k))
def wipe(im, box, frm):
    """the same texture's own clean cloth over what was drawn there"""
    x0, y0, x1, y1 = box; im.paste(im.crop((frm[0], frm[1], frm[0] + x1 - x0, frm[1] + y1 - y0)), (x0, y0))
def flip(rows): return [r[::-1] for r in rows]
def eraser():
    im = load('er_face'); wipe(im, (0, 0, 128, 88), (0, 128)); P = dict(K='#2a1420', W='#ffffff', D='#3a2030', L='#8a5a70', C='#f06a92', S='#e8d4dc')
    eye = ['KKKKKK', 'WDDDDW', 'WDWWDW', 'WDWDDW', 'WDDDDW', 'SDDDDS']
    put(im, 4, 8, 5, eye, P); put(im, 4, 21, 5, eye, P); put(im, 4, 8, 1, ['....KK', '..KK..', 'KK....'], P); put(im, 4, 21, 1, ['KK....', '..KK..', '....KK'], P)
    put(im, 4, 4, 11, ['CCCC', 'CCCC'], P); put(im, 4, 27, 11, ['CCCC', 'CCCC'], P); put(im, 4, 14, 12, ['.K..K..K', 'K.KK.KK.'], P); return {'er_face': im}
def mimic():
    im = Image.new('RGBA', (64, 64)); P = dict(K='#1c1208', Y='#ffd23a', O='#e08a14', W='#fff6c8'); e = ['KKKKKK', 'YYKKKK', 'YWKKYY', 'YYKKYY', 'OOKKOO']; put(im, 2, 3, 1, e, P); put(im, 2, 16, 1, flip(e), P); return {'mm_eyes': im}
def ferro():
    im = Image.new('RGBA', (64, 64)); P = dict(K='#05040a', P='#5a2aa8', B='#2a5ad0', T='#24a8c8', A='#6ee6dc', M='#c8fff0', W='#ffffff')
    e = ['KKKKKKKK', 'PWWPPPPP', 'PWWKKPPP', 'BBKKKKBB', 'BBKKKKBB', 'TTKKKKTT', 'TTKKKKTT', 'AAAAAAWA', 'MMMMMMMM']; put(im, 2, 1, 0, e, P); put(im, 2, 13, 0, e, P); return {'fe_eyes': im}
def cairn():
    im = Image.new('RGBA', (64, 64)); P = dict(D='#7a3a08', O='#c86a10', Y='#ffb52a', A='#f08a18', W='#fff2b8'); e = ['.DDD.', 'DWYYD', 'DWYAD', 'DYYAD', 'DYAOD', '.DDD.']; put(im, 2, 1, 3, e, P); put(im, 2, 9, 3, e, P); return {'cn_eyes': im}
def chef():
    im = load('cf_face'); w = im.crop((22, 46, 42, 50)); sk = im.getpixel((32, 44)); import random; r = random.Random(3)
    for y in range(32):
        for x in range(32): d = r.choice((-7, 0, 0, 0, 6)); im.paste(tuple(max(0, min(255, c + d)) for c in (240, 138, 52)) + (255,), (x * 2, y * 2, x * 2 + 2, y * 2 + 2))
    P = dict(K='#1a1210', W='#ffffff', G='#d4d4d8', C='#d8603a', N='#7a1420', R='#c02a34')
    # (the owner: "Pls rework Chef's eyes a bit. He lost his charm some": as big as they were, one bigger than the other, and looking at his own nose)
    A = ['.KKKKKKKKKK.', 'KKWWWWWWWWKK', 'KWWWWWWWWWWK', 'KWWWWWWKKKKK', 'KWWWWWKKKWWK', 'KWWWWWKKKWWK', 'KWWWWWKKKKKK', 'KGGGGGGKKKGK', 'KGGGGGGGGGGK', 'KKGGGGGGGGKK', '.KKKKKKKKKK.']
    B = ['.KKKKKKKKKK.', 'KKWWWWWWWWKK', 'KWWWWWWWWWWK', 'KWWWWWWWWWWK', 'KWKKKWWWWWWK', 'KKKWWKWWWWWK', 'KKKWWKWWWWWK', 'KKKKKKWWWWWK', 'KGKKKGGGGGGK', 'KGGGGGGGGGGK', 'KKGGGGGGGGKK', '.KKKKKKKKKK.']
    put(im, 2, 3, 6, A, P); put(im, 2, 17, 5, B, P); put(im, 2, 3, 3, ['.KKKKKKK..', 'KKKKKKKKKK'], P); put(im, 2, 18, 0, ['...KKKKKKK', '.KKKKKKKKK', 'KKK.......'], P)
    put(im, 2, 0, 18, ['CCCCCC', 'CCCCCC', 'CCCCCC'], P); put(im, 2, 26, 18, ['CCCCCC', 'CCCCCC', 'CCCCCC'], P); put(im, 2, 14, 26, ['NNNN', 'NRRN', 'NNNN'], P); put(im, 2, 14, 30, ['K..K', '.KK.'], P); return {'cf_face': im}
def stalker():
    import random; r = random.Random(7); out = {}
    def cloth(a, b, n=32):
        im = Image.new('RGBA', (64, 64)); k = 64 // n
        for y in range(n):
            for x in range(n): t = y / n; d = r.choice((-9, 0, 0, 0, 0, 6)); im.paste(tuple(int(p + (q - p) * t) + d for p, q in zip(a, b)) + (255,), (x * k, y * k, x * k + k, y * k + k))
        return im
    P = dict(K='#4a4c30', D='#7c8054', L='#c8caa0', S='#9a9c70')
    f = cloth((200, 204, 164), (182, 186, 146)); [put(f, 2, x, y, ['DD'], P) for x, y in ((3, 25), (24, 6), (12, 28), (27, 20))]; out['st_face'] = f
    b = cloth((188, 192, 150), (160, 164, 122))
    put(b, 2, 3, 3, ['KKKKKKKKK....KKKKKKKKK', '.LLLLLLLL....LLLLLLLL.'], P)
    for i in range(4): put(b, 2, 3 + i // 2, 8 + i * 4, ['K' * (10 - i // 2) + '..LL..' + 'K' * (10 - i // 2), 'S' * (10 - i // 2) + '..SS..' + 'S' * (10 - i // 2)], P)
    put(b, 2, 14, 26, ['KKKK', 'KDDK', 'KKKK'], P); out['st_ribs'] = b
    c = cloth((146, 150, 98), (112, 116, 72)); [put(c, 2, 14, y, ['KLLK', 'KLLK', '.KK.'], P) for y in range(1, 31, 4)]
    put(c, 2, 4, 5, ['KKKKKKK', 'K.....K', 'K.....K', 'K....K.', 'KKKKK..'], P); put(c, 2, 21, 5, flip(['KKKKKKK', 'K.....K', 'K.....K', 'K....K.', 'KKKKK..']), P); out['st_back'] = c
    e = Image.new('RGBA', (64, 64), h('#0a0606')); put(e, 16, 1, 1, ['RR', 'RR'], dict(R='#e01a1a')); put(e, 16, 1, 1, ['P'], dict(P='#ff7a6a')); out['st_eye'] = e; return out
def patch():
    im = Image.new('RGBA', (64, 64)); P = dict(a='#26104a', b='#4a2488', c='#6c3cb4', d='#9a68dc', Y='#f0c030', y='#d8a420', g='#ffd860', G='#e8c060', W='#fff2d0', N='#1a4458', n='#2f7088', m='#4a98b0', K='#20101c', O='#ff9a28', o='#d86a10', L='#ffe08a')
    import random; r = random.Random(5); seam = [9, 9, 10, 10, 9, 8, 8, 9, 10, 11, 11, 10, 9, 9, 8, 9, 10, 10, 9, 8, 8, 9, 9, 10, 10, 9, 9, 8, 8, 9, 10, 10]
    for y in range(32): put(im, 2, 0, y, [''.join('ddcccbba'[(x + y * 2) // 2 % 8] if x < seam[y] else 'G' if x == seam[y] else 'Y' for x in range(32))], P)
    for _ in range(26): x, y = r.randrange(12, 30), r.randrange(1, 31); put(im, 2, x, y, [r.choice(('yy', 'gg', 'y', 'g'))], P)
    put(im, 2, 12, 1, ['WW.WW.WW.WW.WW.WW.W'], P); put(im, 2, 12, 30, ['WW.WW.WW.WW.WW.WW.W'], P); [put(im, 2, 30, y, ['W', 'W'], P) for y in range(3, 30, 3)]
    put(im, 2, 2, 5, ['KKKKK', 'KOOOK', 'KOLOK', 'KoooK', 'KKKKK'], P); put(im, 2, 11, 3, ['.NNNNNNN.', 'NmmmmmmnN', 'NmnnnnnnN', 'NmnWnWnnN', 'NmnnWnnnN', 'NmnWnWnnN', 'NnnnnnnnN', 'NnnnnnnnN', '.NNNNNNN.'], P); put(im, 2, 6, 13, ['K...K...K', 'KKKKKKKKK', '..K...K..'], P); return {'pt_face': im}
def axiom():
    P = dict(B='#1f5cb0', b='#17468a', W='#e6ecf4', S='#8a98ae', s='#76849c', l='#a4b0c4'); R = ['WWWWWWWWWWWWWWWW'] + [''] * 14 + ['bbbbbbbbbbbbbbbb']; rows = []
    for y in range(16):
        q = ''
        for x in range(16): d = min(abs(x - y), abs(15 - x - y)); q += 'B' if d <= 1 else 'W' if d == 2 and (x - y) * (15 - x - y) > 0 else 'b' if d == 2 else 'l' if (x * 5 + y * 3) % 13 == 0 else 's' if (x + y * 7) % 11 == 0 else 'S'
        rows.append(q)
    im = Image.new('RGBA', (64, 64)); put(im, 4, 0, 0, rows, P); return {'qm_x': im}
def statue():
    """his textures were too flat (the owner): twice as fine, and with something on them. Seams, rivets, dents, scratches, worn edges, the cold light in a crack here and there"""
    import random; out = {}
    def metal(name, c, seed, seam=11, rivet=True, glow=None):
        r = random.Random(seed); im = Image.new('RGBA', (32, 32)); c = [h(x) for x in c]; L = [[2] * 32 for _ in range(32)]
        for _ in range(46):                                    # hammered
            x, y, d = r.randrange(32), r.randrange(32), r.choice((1, 1, 3, 3, 3)); [L[(y + j) % 32].__setitem__((x + i) % 32, d) for j in range(r.randint(1, 2)) for i in range(r.randint(2, 4))]
        for y in range(32):
            for x in range(32):
                if y % seam == seam - 1: L[y][x] = 0
                elif y % seam == 0: L[y][x] = 4 if (x * 7) % 9 else 3
                elif x % 16 == 15: L[y][x] = 1 if y % seam > 1 else L[y][x]
        for _ in range(7):                                     # scratched, down to the bright
            x, y, n, q = r.randrange(32), r.randrange(32), r.randint(2, 4), r.choice((-1, 1)); [L[(y + i) % 32].__setitem__((x + i * q) % 32, 4) for i in range(n)]; [L[(y + i + 1) % 32].__setitem__((x + i * q) % 32, 1) for i in range(n)]
        if rivet:
            for y in range(seam // 2, 32, seam):
                for x in (3, 11, 19, 27): L[y % 32][x] = 5; L[(y + 1) % 32][x] = 0
        for y in range(32):
            for x in range(32): im.putpixel((x, y), c[L[y][x]])
        if glow: x, y = 20, 14; [im.putpixel((x + a, y + b), h(glow[k])) for a, b, k in ((0, 0, 0), (0, 1, 1), (1, 2, 1), (1, 3, 0), (0, 4, 0), (2, 3, 0))]
        out[name] = im
    metal('hk_h_plate', ['#120f18', '#221d2c', '#332c40', '#443c54', '#5e5474', '#8a7fa6'], 1, glow=('#1e5a8a', '#4ab0e8')); metal('hk_h_iron', ['#1e2028', '#33363f', '#484b56', '#5a5e6a', '#767b88', '#a4aab6'], 2, 9)
    metal('hk_h_dark', ['#08070c', '#110f17', '#1b1823', '#262231', '#363044', '#4c4560'], 3, 13, False); metal('hk_h_trim', ['#2a2732', '#3c3846', '#524d5e', '#686276', '#8a849a', '#b4aec4'], 4, 8)
    im = Image.new('RGBA', (32, 32)); c = [h(x) for x in ('#1c0e2e', '#2a1642', '#3a2058', '#4c2c72', '#643c92')]; r = random.Random(6)
    for x in range(32):
        k = (4, 3, 2, 2, 1, 0, 1, 2)[x % 8]
        for y in range(32): im.putpixel((x, y), c[max(0, min(4, k + (r.random() < .1) - (r.random() < .1) - (y > 26)))])
    for y in (4, 20):
        for x in range(0, 32, 8): [im.putpixel(((x + a) % 32, y + b), h('#8a6ac0')) for a, b in ((2, 0), (1, 1), (3, 1), (2, 2))]
    out['hk_h_cloth'] = im; return out
ALL = (patch, axiom, statue, eraser, mimic, ferro, cairn, chef, stalker)
def write(d):
    os.makedirs(d, exist_ok=True); n = 0
    for f in ALL:
        for t, im in f().items(): im.save(f'{d}/{t}.png'); n += 1
    return n
if __name__ == '__main__': print(write(sys.argv[1]), 'drafts')
