"""6.9: AXIOM'S OTHER TWO COATS, and his shield. The owner: "Giving Axiom a drop from dread shadow or elite vorn unlocks a dread skin and vorn skin for both his forms", "Vorn forcefield - a blue, hexagonal, spherical forcefield".
  `..._dread`: black that's run, and set, and cracked, and there's something red under it (the Dread Shadows' own look). `..._vorn`: their plating, scale over scale, violet steel at the joints (the owner: "No brown on Vorn Axiom pls. He looks earthy instead of alien"), and green where it's lit. Every part he has, small and Mega: made off his rust (axiom2_art, mega_art), so run after both.
  `axf_hex`: one pane of the shield; `axf_edge`: only its rim. (life/AxiomPlus)"""
import glob, json, math, os, random, sys
from PIL import Image
from fol5_kit import hexc, mix
import axiom_art as A

COATS = {'dread': dict(steel=('#08060a', '#141018', '#221a24', '#3a2c38'), blue=('#0a060a', '#1a0e14', '#2c141c', '#4a1c28'), dark='#050406', trim='#5a1420', eye=('#ff2038', '#5a0410'), core=('#ffd0c8', '#ff2a3e', '#7a0414')),
         'vorn': dict(steel=('#17122c', '#2c2352', '#4a3c86', '#8f7ede'), blue=('#0a1416', '#12282a', '#1c4040', '#3a7a70'), dark='#0c1410', trim='#6a58b8', eye=('#5cff70', '#0a5a1c'), core=('#e8ffe0', '#5cff70', '#14842c')),
         'holy': dict(steel=('#d6cfbe', '#ebe5d6', '#f8f4e8', '#ffffff'), blue=('#b88418', '#dfa82c', '#f8cf5c', '#fff4bc'), dark='#4c3e26', trim='#fff0a6', eye=('#fff8c8', '#d89a18'), core=('#ffffff', '#fff2a0', '#6ae8ff'))}


def dread(im, k):
    if k.startswith('face') or k in ('glow', 'core'): return im
    r = random.Random('dread' + k); im = im.copy(); W, H = im.size; px = im.load()
    if k in ('tr', 'leaf'):                                                # (no white on him: it's dried)
        for x in range(W):
            for y in range(H):
                if sum(px[x, y][:3]) > 260: px[x, y] = (116, 26, 40, px[x, y][3])
    def dot(x, y, c, a=1.0):
        if 0 <= x < W and 0 <= y < H and px[x, y][3]: o = px[x, y]; h = hexc(c); px[x, y] = tuple(round(o[i] * (1 - a) + h[i] * a) for i in range(3)) + (o[3],)
    for _ in range(7):                                                     # (it runs, and stops, in a bead)
        x, n = r.randrange(W), r.randrange(10, 40); w = r.choice((2, 3, 4))
        for j in range(n):
            for i in range(w): dot(x + i, j, '#030204' if i else '#2a1c26', .9)
        for i in range(-1, w + 1): dot(x + i, n, '#050306'); dot(x + i, n + 1, '#1c1018')
    for _ in range(3):                                                     # (and where it's cracked)
        x, y, a = r.randrange(W), r.randrange(H), r.uniform(0, 6.28)
        for j in range(r.randrange(16, 34)):
            dot(int(x), int(y), '#ff2a3e' if j % 5 else '#ffb0a0'); [dot(int(x) + u, int(y) + v, '#8a0a1c', .7) for u, v in ((1, 0), (0, 1), (-1, 0), (0, -1)) if px[(int(x) + u) % W, (int(y) + v) % H][0] < 120]
            a += r.uniform(-.7, .7); x += math.cos(a); y += math.sin(a)
    return im


def vorn(im, k):
    if k.startswith('face') or k in ('glow', 'core', 'tr'): return im
    r = random.Random('vorn' + k); im = im.copy(); W, H = im.size; px = im.load(); s = 8 if k.startswith('bl') or k in ('leaf', 'x') else 16
    for y in range(H):
        for x in range(W):
            if not px[x, y][3]: continue
            row = y // s; u = (x + (s // 2 if row % 2 else 0)) % s - s / 2 + .5; v = y % s; e = v - (s - 2 - (u * u) / (s * .42)); o = px[x, y]
            f = .62 if -.9 < e <= .6 else 1.22 if -2 < e <= -.9 else .92 if e > .6 else 1.0; px[x, y] = tuple(min(255, int(o[i] * f)) for i in range(3)) + (o[3],)
    for _ in range(3 if s == 8 else 2):                                    # (a vein of light under it)
        x, y = r.randrange(W), 0
        while y < H: px[x % W, y] = hexc('#5cff70')[:3] + (255,); px[(x + 1) % W, y] = hexc('#1c7a30')[:3] + (255,); y += 1; x += r.choice((-1, 0, 0, 0, 1))
    return im


def holy(im, k):
    """8.0k: sanctified marble-ivory & gilded gold filigree with radiant sky-gold inlays."""
    if k.startswith('face') or k in ('glow', 'core'): return im
    im = im.copy(); W, H = im.size; px = im.load()
    gold_hi = hexc('#fff4b8')[:3] + (255,)
    gold_lo = hexc('#cfa02c')[:3] + (255,)
    for i in range(W):
        for b in (0, 1, H - 2, H - 1):
            if px[i, b][3]: px[i, b] = gold_hi if b < 2 else gold_lo
        for b in (0, 1, W - 2, W - 1):
            if px[b, i][3]: px[b, i] = gold_hi if b < 2 else gold_lo
    if k in ('bl', 'bl2', 'st', 'st2'):
        mid = W // 2
        for y in range(4, H - 4):
            if px[mid, y][3] and (y % 6) < 4:
                px[mid, y] = hexc('#fffbe0')[:3] + (255,)
    return im


def apply(rp):
    T, M, I = (os.path.join(rp, 'assets/bm', q) for q in ('textures/block', 'models/item', 'items')); n = 0
    hi, lo = (hexc(c) for c in A.ORES['gold']); to = tuple(hexc(c) for c in ('#d08aff', '#5a2a78'))
    for coat, col in COATS.items():
        ink = dict(A.C, **col); fn = {'dread': dread, 'vorn': vorn, 'holy': holy}[coat]
        for k, im in A.texs(ink).items(): fn(im, k).save(f'{T}/qm_{k}_{coat}.png')
        g = A.visor('gold', ink).convert('RGBA'); px = g.load()
        for x in range(g.width):
            for y in range(g.height):
                for a, b in ((hi, to[0]), (lo, to[1])):
                    if sum(abs(px[x, y][i] - a[i]) for i in range(3)) < 24: px[x, y] = tuple(b[:3]) + (px[x, y][3],)
        g.save(f'{T}/qm_face_netherite_{coat}.png')
        for d in (M, I):
            for p in ('qm', 'qx', 'qj'):
                for f in glob.glob(f'{d}/{p}_*_rust.json'): s = open(f).read().replace('_rust"', f'_{coat}"'); open(f.replace('_rust.json', f'_{coat}.json'), 'w').write(s); n += 1
    # ---- the shield: a pane, six-sided, that you can see through; and its edge
    W = 32; pane = Image.new('RGBA', (W, W), (0, 0, 0, 0)); px = pane.load()
    for y in range(W):
        for x in range(W):
            u, v = (x + .5 - W / 2) / (W / 2), (y + .5 - W / 2) / (W / 2); d = max(abs(u) * .866 + abs(v) * .5, abs(v)) / .9
            if d <= 1: px[x, y] = (170, 236, 255, 200) if d > .94 else (92, 196, 255, 130) if d > .88 else (64, 160, 255, int(28 + 60 * max(0, d - .35)) + (34 if (x + y) % 11 == 0 else 0))
    pane.save(f'{T}/axf_pane.png')
    els = [{'from': [0, 0, 8], 'to': [16, 16, 8.01], 'light_emission': 15, 'shade': False, 'faces': {q: {'uv': [0, 0, 16, 16], 'texture': '#p'} for q in ('north', 'south')}}]
    json.dump({'textures': {'p': 'bm:block/axf_pane', 'particle': 'bm:block/axf_pane'}, 'elements': els}, open(f'{M}/axf_hex.json', 'w')); json.dump({'model': {'type': 'minecraft:model', 'model': 'bm:item/axf_hex'}}, open(f'{I}/axf_hex.json', 'w'))
    print('axiom3_art:', n, 'files')


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
