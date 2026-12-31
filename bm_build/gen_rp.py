"""Generates the Black Market resource pack: original pixel art + 3D hat models (vanilla textures)."""
import sys, json, os, shutil
from PIL import Image, ImageDraw

OUT = None


def p(*parts):
    full = os.path.join(OUT, *parts)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    return full


def hexc(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def grid(rows, pal, size=16):
    im = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y, row in enumerate(rows[:size]):
        row = (row + '.' * size)[:size]
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), hexc(pal[ch]))
    return im


ICONS = {}
POST = []          # 1.18: hooks that write extra files at the end of build()

ICONS['token'] = grid([
    '................',
    '.....GGGGGG.....',
    '...GGYYYYYYGG...',
    '..GYYWDDDDYYYG..',
    '..GYWDDDDDDDYG..',
    '.GYDDYDDDDYDDYG.',
    '.GYDYPYDDYPYDYG.',
    '.GYDDYYYYYYDDYG.',
    '.GYDDYKYYKYDDYG.',
    '.GYDDDYYYYDDDYG.',
    '.GYDDDDYPDDDDYG.',
    '..GYDDDDDDDDYG..',
    '..GYYDDDDDDYYG..',
    '...GGYYYYYYGG...',
    '.....GGGGGG.....',
    '................'], dict(G='#7a5a0c', Y='#e8b923', W='#fff2a8', D='#2a2230', K='#0d0d0d', P='#e88aa0'))

ICONS['medallion'] = grid([
    '...RR......RR...',
    '...RRr....rRR...',
    '....RRr..rRR....',
    '.....RRrrRR.....',
    '......RRRR......',
    '.....SSSSSS.....',
    '....SVVVVVVS....',
    '...SVVVWVVVVS...',
    '...SVVWWWVVVS...',
    '...SVWWWWWVVS...',
    '...SVVWWWVVVS...',
    '...SVVWVWVVVS...',
    '....SVVVVVVS....',
    '.....SSSSSS.....',
    '................',
    '................'], dict(R='#7b2fbe', r='#4e1a80', S='#c9c9dc', V='#a560e8', W='#ffffff'))

ICONS['trophy'] = grid([
    '................',
    '..YYYYYYYYYYYY..',
    '.YYWYYYYYYYYYOY.',
    'Y.YWYYYYYYYYYO.Y',
    'Y.YWYYYYYYYYYO.Y',
    '.YYYYYYYYYYYYOY.',
    '...YYYYYYYYYO...',
    '....YYYYYYYO....',
    '.....OYYYYO.....',
    '......YYYY......',
    '.......YY.......',
    '.......YO.......',
    '.....OOOOOO.....',
    '....DDDDDDDD....',
    '....DDDDDDDD....',
    '................'], dict(Y='#f2c230', W='#fff6c0', O='#a77d10', D='#4a2f1a'))

ICONS['lucky_token'] = grid([
    '.....GGGGGG.....',
    '...GGLLLLLLGG...',
    '..GLLLLLLLLLLG..',
    '.GLLLCCLLCCLLLG.',
    '.GLLCcCCCCcCLLG.',
    'GLLLCCCCCCCCLLLG',
    'GLLLLCCCCCCLLLLG',
    'GLLLLLCCCCLLLLLG',
    'GLLLLCCCCCCLLLLG',
    'GLLLCCCCCCCCLLLG',
    '.GLLCcCLLCcCLLG.',
    '.GLLLCCLLCCLLLG.',
    '..GLLLLLSLLLLG..',
    '...GGLLLSLLGG...',
    '.....GGGGGG.....',
    '................'], dict(G='#b38a1a', L='#f2e3a1', C='#1f8a34', c='#5fd06c', S='#1f6a2c'))

ICONS['scratch_card'] = grid([
    '................',
    '.WWWWWWWWWWWWWW.',
    '.WYYYYYYYYYYYYW.',
    '.WYRYYGGGGYYRYW.',
    '.WYYYYYYYYYYYYW.',
    '.WSSSSSSSSSSSSW.',
    '.WSSRRRRRSSSSSW.',
    '.WSSSSSSRSSsSSW.',
    '.WSSSSSRSSSSSSW.',
    '.WSSSSRSSSsSSSW.',
    '.WSSSSRSSSSSSSW.',
    '.WSSsSSSSSSSSSW.',
    '.WYYYYYYYYYYYYW.',
    '.WWWWWWWWWWWWWW.',
    '................',
    '................'], dict(W='#3a2a4a', Y='#f7d23c', R='#d22b2b', G='#2c8a3a', S='#b8bcc8', s='#e8ecf4'))

ICONS['gauntlet'] = grid([
    '................',
    '.....B.B.B......',
    '....BLBLBLB.....',
    '....BLBLBLB.....',
    '....BLBLBLB.B...',
    '....BLLLLLBLB...',
    '....BLLLLLLLB...',
    '....BLLlLLLB....',
    '....BLLLLlLB....',
    '....BLLLLLLB....',
    '....GGGGGGGG....',
    '....GYYYYYYG....',
    '....GGGGGGGG....',
    '................',
    '................',
    '................'], dict(B='#3d240f', L='#a0662e', l='#c98a48', G='#7a5a0c', Y='#e8b923'))

ICONS['frying_pan'] = grid([
    '................',
    '.........KKKKK..',
    '........KDDDDDK.',
    '.......KDGGDDDDK',
    '.......KDGDDDDDK',
    '.......KDDDDDDDK',
    '.......KDDDDDDDK',
    '........KDDDDDK.',
    '.......BKKKKKK..',
    '......BB........',
    '.....BB.........',
    '....BB..........',
    '...BB...........',
    '..BB............',
    '.BB.............',
    '................'], dict(K='#111114', D='#3a3a40', G='#9a9aa4', B='#5a3a1e'))

ICONS['rubber_chicken'] = grid([
    '................',
    '..........RR....',
    '.........RYYY...',
    '.........YYKYO..',
    '.........YYYYOO.',
    '........YYYY....',
    '.......YYYY.....',
    '......YYYYY.....',
    '.....YYYYyY.....',
    '....YYYYyYY.....',
    '...YYYyYYY......',
    '...YYYYYY.......',
    '..YYYYYY........',
    '..OO.OO.........',
    '................',
    '................'], dict(R='#d82020', Y='#f7e04a', y='#d9b92a', K='#111111', O='#f08a1e'))


def key_icon():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    out, gold, purple = hexc('#2a1240'), hexc('#e8b923'), hexc('#a96bff')
    d.ellipse((1, 1, 7, 7), outline=out, width=1)
    d.ellipse((2, 2, 6, 6), outline=gold, width=1)
    d.point((4, 4), fill=purple)
    d.line((6, 6, 13, 13), fill=out, width=3)
    d.line((6, 6, 13, 13), fill=gold, width=1)
    d.line((10, 12, 8, 14), fill=out, width=2)
    d.line((12, 14, 11, 15), fill=out, width=2)
    d.point((9, 13), fill=gold); d.point((11, 15), fill=gold)
    d.point((3, 3), fill=hexc('#fff6c0'))
    return im


ICONS['market_key'] = key_icon()


ICONS['blood_crystal'] = grid([
    '................',
    '.......D........',
    '......DRD.......',
    '.....DRrRD......',
    '....DRrrWRD.....',
    '...DRRrrWWRD....',
    '...DRRRrrWRD....',
    '..DRRRRRrrRRD...',
    '..DRRRRRRrRRD...',
    '...DRRRRRRRD....',
    '...DdRRRRRdD....',
    '....DddRRdD.....',
    '.....DddddD.....',
    '......DddD......',
    '.......DD.......',
    '................'], dict(D='#2a0005', R='#c0142a', r='#e8455a', W='#ffc0c8', d='#7a0a18'))

ICONS['bloodforge_sigil'] = grid([
    '................',
    '....KKKKKKK.....',
    '...KRRRRRRRK....',
    '..KRRRRYRRRRK...',
    '.KRRRRYYYRRRRK..',
    '.KRRRYYYYYRRRK..',
    '.KRRRYYYYYRRRK..',
    '.KRRRRYYYRRRRK..',
    '.KRRRRRRRRRRRK..',
    '..KRRrRRRrRRK...',
    '...KRRRrRRRK....',
    '....KKKKKKK.....',
    '.....R...R......',
    '....RR...RR.....',
    '....R.....R.....',
    '................'], dict(K='#3a0008', R='#b3122a', r='#7a0a18', Y='#e8b923'))

ICONS['blood_almanac'] = grid([
    '................',
    '..BBBBBBBBBBBB..',
    '..BRRRRRRRRRRB..',
    '..BRRRRMMRRRRB..',
    '..BRRRMMMMRRRB..',
    '..BRRRMMMmRRRB..',
    '..BRRRRMMRRRRB..',
    '..BRRRRRRRRRRB..',
    '..BRRRRRRRRRRB..',
    '..BGGGGGGGGGGB..',
    '..BRRRRRRRRRRB..',
    '..BRRRRRRRRRRB..',
    '..BWWWWWWWWWWB..',
    '..BBBBBBBBBBBB..',
    '................',
    '................'], dict(B='#2b1010', R='#5a1020', M='#ff3b3b', m='#ffb0b0', G='#e8b923', W='#e8e0c8'))

ICONS['crimson_effigy'] = grid([
    '................',
    '......KKKK......',
    '.....KRRRRK.....',
    '.....KRYRYK.....',
    '.....KRRRRK.....',
    '......KRRK......',
    '....KKRRRRKK....',
    '...KRRRRRRRRK...',
    '...KR.KRRK.RK...',
    '......KRRK......',
    '......KRRK......',
    '.....KRKKRK.....',
    '.....KR..RK.....',
    '....KKK..KKK....',
    '...DDDDDDDDDD...',
    '................'], dict(K='#1a0004', R='#a3122a', Y='#ffd700', D='#3b2a2a'))

ICONS['ravenous_heart'] = grid([
    '................',
    '...KK....KK.....',
    '..KRRK..KRRK....',
    '.KRrrRKKRRrRK...',
    '.KRrWRRRRRrRK...',
    '.KRRRRRRRRRRK...',
    '.KRKWKWKWKWRK...',
    '.KRKKKKKKKKRK...',
    '.KRKWKWKWKWRK...',
    '..KRRRRRRRRK....',
    '...KRdRRdRK.....',
    '....KRddRK......',
    '.....KRdK.......',
    '......KK........',
    '................',
    '................'], dict(K='#1a0003', R='#9e0f22', r='#d8324a', W='#f2ead2', d='#5a0610'))

ICONS['sanguine_tonic'] = grid([
    '................',
    '......CCCC......',
    '.......WW.......',
    '.......WW.......',
    '......WGGW......',
    '.....WRRRRW.....',
    '....WRRrRRRW....',
    '....WRrRRRRW....',
    '....WRRRRRRW....',
    '....WRRRRRRW....',
    '.....WRRRRW.....',
    '......WWWW......',
    '................',
    '................',
    '................',
    '................'], dict(C='#8a5a2b', W='#cfe0f0', G='#8aa0b8', R='#b0102a', r='#ff6070'))


def gold_recolor(path, edge=True):
    im = Image.open(path).convert('RGBA')
    out = Image.new('RGBA', im.size)
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            r, g, b, a = im.getpixel((x, y))
            if a == 0: continue
            l = (0.3 * r + 0.59 * g + 0.11 * b) / 255
            l = min(1.0, max(0.0, (l - 0.2) / 0.6))
            c0, c1 = (35, 18, 4), (255, 214, 70)
            out.putpixel((x, y), tuple(int(c0[i] + (c1[i] - c0[i]) * l) for i in range(3)) + (a,))
    return out


from paths import MC as _MC
VANILLA_ASSETS = _MC + 'ast/assets/minecraft/textures'
ICONS['golden_wings'] = gold_recolor('/home/claude/bm_build/vendor/elytra_item.png')


def dragon_recolor(path, veins=True):
    """1.10 Wings of the Elder Dragon: black-violet membrane shading to magenta, with darker diagonal ribs."""
    im = Image.open(path).convert('RGBA')
    out = Image.new('RGBA', im.size)
    stops = [(0.0, (8, 3, 12)), (0.5, (62, 14, 74)), (1.0, (200, 72, 230))]
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            r, g, b, a = im.getpixel((x, y))
            if a == 0: continue
            l = min(1.0, max(0.0, ((0.3 * r + 0.59 * g + 0.11 * b) / 255 - 0.15) / 0.65))
            (l0, c0), (l1, c1) = (stops[0], stops[1]) if l < 0.5 else (stops[1], stops[2])
            t = (l - l0) / (l1 - l0)
            c = tuple(int(c0[i] + (c1[i] - c0[i]) * t) for i in range(3))
            if veins and (x * 3 + y) % 9 == 0: c = (24, 6, 30)
            out.putpixel((x, y), c + (a,))
    return out


ICONS['dragon_wings'] = dragon_recolor('/home/claude/bm_build/vendor/elytra_item.png', veins=False)
ICONS['grappling_hook'] = grid([
    '..........SS..SS', '...........S.S..', '..........SSSSS.', '...........SSS..', '..........SSSSS.', '.........SS.S.SS',
    '........RR..S...', '.......RR.......', '......RR........', '.....RRR........', '....RR.R........', '...RR..RR.......',
    '..RRRRRRR.......', '..R.....R.......', '..RR...RR.......', '...RRRRR........'],
    {'S': '#b8bec6', 'R': '#8a6a42'})
ICONS['prospector_paxel'] = grid([
    '..CCCCCCC.......', '.CDDDDDDDC......', 'CDDCCCCDDDC.....', 'CDC....CDDDC....', 'CC....CB.CDDC...', '.....CBB..CDC...',
    '....CBB....CC.AA', '...CBB.....AAAAA', '..CBB.....AAAA..', '.CBB.......AA...', 'CBB.............', 'BB..............',
    'SS..............', 'SSS.............', '.SS.............', '................'],
    {'C': '#1e8c84', 'D': '#5fe6d6', 'B': '#6b4a2b', 'A': '#9fe9ff', 'S': '#a8b4bd'})

# ---------------------------------------------------------------- rat sprites (32x32)
def rat(variant):
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    OL, FUR, BELLY, PINK, EYE = hexc('#2b2b33'), hexc('#8e8e9a'), hexc('#c4c4cc'), hexc('#f0a0b4'), hexc('#0b0b0f')

    def blob(box, fill):
        x1, y1, x2, y2 = box
        d.ellipse((x1 - 1, y1 - 1, x2 + 1, y2 + 1), fill=OL)
        d.ellipse(box, fill=fill)
    d.line((22, 27, 27, 25, 29, 21, 30, 17), fill=OL, width=3)
    d.line((22, 27, 27, 25, 29, 21, 30, 17), fill=PINK, width=1)
    blob((5, 1, 12, 8), FUR); blob((20, 1, 27, 8), FUR)
    d.ellipse((7, 3, 10, 6), fill=PINK); d.ellipse((22, 3, 25, 6), fill=PINK)
    blob((9, 14, 23, 29), FUR)
    d.ellipse((12, 18, 20, 28), fill=BELLY)
    blob((7, 17, 10, 23), FUR); blob((22, 17, 25, 23), FUR)
    d.ellipse((7, 22, 10, 24), fill=PINK); d.ellipse((22, 22, 25, 24), fill=PINK)
    blob((10, 27, 14, 30), PINK); blob((18, 27, 22, 30), PINK)
    blob((9, 5, 23, 17), FUR)
    d.ellipse((12, 11, 20, 16), fill=BELLY)
    d.rectangle((12, 8, 13, 9), fill=EYE); d.rectangle((19, 8, 20, 9), fill=EYE)
    d.point((12, 8), fill=(255, 255, 255, 255)); d.point((19, 8), fill=(255, 255, 255, 255))
    d.rectangle((15, 12, 17, 13), fill=PINK)
    for y in (12, 14):
        d.line((5, y, 11, 13), fill=OL); d.line((21, 13, 27, y), fill=OL)
    if variant == 'chef':
        W = hexc('#f6f6f6'); G = hexc('#b9b9c4')
        d.ellipse((9, -3, 23, 6), fill=G); d.ellipse((10, -2, 22, 5), fill=W)
        d.rectangle((11, 3, 21, 6), fill=W); d.line((11, 6, 21, 6), fill=G)
        d.rectangle((12, 16, 20, 18), fill=hexc('#d22b2b'))
    elif variant == 'prof':
        BR = hexc('#4a2c12')
        d.ellipse((10, 6, 15, 11), outline=BR); d.ellipse((17, 6, 22, 11), outline=BR); d.line((15, 8, 17, 8), fill=BR)
        d.polygon([(13, 16), (16, 17), (13, 18)], fill=hexc('#c0262d')); d.polygon([(19, 16), (16, 17), (19, 18)], fill=hexc('#c0262d'))
        d.rectangle((8, 2, 24, 4), fill=hexc('#222222')); d.rectangle((13, 0, 19, 3), fill=hexc('#222222'))
        d.point((24, 5), fill=hexc('#e8b923')); d.point((24, 6), fill=hexc('#e8b923'))
    elif variant == 'lucky':
        GR = hexc('#1f9a3a')
        d.rectangle((9, 4, 23, 6), fill=GR); d.ellipse((11, 5, 21, 9), fill=hexc('#3fcf5a'))
        d.rectangle((11, 16, 21, 27), fill=hexc('#b3202a')); d.ellipse((13, 18, 19, 26), fill=BELLY)
        blob((23, 18, 28, 23), hexc('#f2c230')); d.point((25, 20), fill=hexc('#fff6c0'))
    elif variant == 'soldier':
        IR, IRD = hexc('#c8c8d0'), hexc('#7a7a86')
        d.ellipse((8, 0, 24, 9), fill=IRD); d.ellipse((9, 1, 23, 8), fill=IR)
        d.rectangle((8, 5, 24, 6), fill=IRD)
        d.rectangle((15, -1, 17, 2), fill=hexc('#c0262d')); d.rectangle((14, 0, 18, 1), fill=hexc('#c0262d'))
        d.rectangle((10, 16, 22, 27), fill=hexc('#6f7380')); d.rectangle((12, 18, 20, 26), fill=hexc('#9aa0ad'))
        blob((3, 16, 9, 25), hexc('#8a5a2b')); d.ellipse((5, 19, 7, 22), fill=hexc('#e8b923'))
    elif variant == 'pirate':
        BK = hexc('#151515')
        d.polygon([(4, 6), (16, -1), (28, 6), (22, 4), (16, 5), (10, 4)], fill=BK)
        d.rectangle((9, 1, 23, 5), fill=BK)
        d.rectangle((15, 2, 17, 3), fill=hexc('#f0f0f0'))
        d.rectangle((18, 7, 21, 10), fill=BK); d.line((10, 6, 22, 9), fill=BK)
        d.point((27, 7), fill=hexc('#e8b923')); d.point((27, 8), fill=hexc('#e8b923'))
        d.rectangle((12, 16, 20, 18), fill=hexc('#c0262d'))
    return im


# ---------------------------------------------------------------- 3D hats
def cube(fr, to, tex, faces=('north', 'south', 'east', 'west', 'up', 'down')):
    def cl(v): return max(0.0, min(16.0, v))
    x1, y1, z1 = fr; x2, y2, z2 = to
    uv = {'north': [x1, 16 - y2, x2, 16 - y1], 'south': [x1, 16 - y2, x2, 16 - y1],
          'east': [z1, 16 - y2, z2, 16 - y1], 'west': [z1, 16 - y2, z2, 16 - y1],
          'up': [x1, z1, x2, z2], 'down': [x1, z1, x2, z2]}
    out = {}
    for f in faces:
        u = [cl(v % 16 if v > 16 else v) for v in uv[f]]
        if u[0] == u[2]: u[2] = min(16, u[0] + 1)
        if u[1] == u[3]: u[3] = min(16, u[1] + 1)
        out[f] = {'uv': u, 'texture': '#' + tex}
    return {'from': list(fr), 'to': list(to), 'faces': out}


HATS = {}
HATS['crown'] = ({'g': 'minecraft:block/gold_block', 'r': 'minecraft:block/redstone_block', 'e': 'minecraft:block/emerald_block'}, [
    cube((3, 15, 3), (13, 18, 4), 'g'), cube((3, 15, 12), (13, 18, 13), 'g'),
    cube((3, 15, 4), (4, 18, 12), 'g'), cube((12, 15, 4), (13, 18, 12), 'g'),
    *[cube((x, 18, 3), (x + 1.5, 20, 4), 'g') for x in (3, 7.25, 11.5)],
    *[cube((x, 18, 12), (x + 1.5, 20, 13), 'g') for x in (3, 7.25, 11.5)],
    cube((7, 16, 2.5), (9, 17.5, 3), 'r'), cube((7, 16, 13), (9, 17.5, 13.5), 'e')])
HATS['party_hat'] = ({'p': 'minecraft:block/pink_wool', 'l': 'minecraft:block/lime_wool', 'w': 'minecraft:block/white_wool'}, [
    cube((4, 16, 4), (12, 18, 12), 'p'), cube((5, 18, 5), (11, 20, 11), 'l'), cube((6, 20, 6), (10, 22, 10), 'p'),
    cube((7, 22, 7), (9, 24, 9), 'l'), cube((7.25, 24, 7.25), (8.75, 25.5, 8.75), 'w')])
HATS['top_hat'] = ({'b': 'minecraft:block/black_wool', 'r': 'minecraft:block/red_wool'}, [
    cube((1, 15, 1), (15, 16, 15), 'b'), cube((4, 16, 4), (12, 18, 12), 'r'), cube((4, 18, 4), (12, 25, 12), 'b')])
HATS['halo'] = ({'g': 'minecraft:block/glowstone'}, [
    cube((3, 21, 3), (13, 22, 4), 'g'), cube((3, 21, 12), (13, 22, 13), 'g'),
    cube((3, 21, 4), (4, 22, 12), 'g'), cube((12, 21, 4), (13, 22, 12), 'g')])
# (3.1n, the review: three items wore another's icon - the Halo of Thorns the Angel Halo's, the Crown of the Hollow King and the Rat
#  King's Crown the cosmetic Golden Crown's) - their own now: the same shapes, their own stuff
HATS['thorn_halo'] = ({'g': 'minecraft:block/polished_blackstone', 't': 'minecraft:block/blackstone', 'r': 'minecraft:block/redstone_block'},
                      HATS['halo'][1] + [cube((x, 22, z), (x + 1, 23.5, z + 1), 't') for x, z in ((3, 3), (8, 3), (12, 3), (3, 8), (12, 8), (3, 12), (8, 12), (12, 12))] +
                      [cube((x, 20.5, z), (x + 0.6, 21, z + 0.6), 'r') for x, z in ((5.5, 3.2), (10, 12.2), (3.2, 10), (12.2, 5.5))])
HATS['hollow_crown'] = ({'g': 'minecraft:block/iron_block', 'r': 'minecraft:block/crying_obsidian', 'e': 'minecraft:block/crying_obsidian'}, HATS['crown'][1])
HATS['rat_crown'] = ({'g': 'minecraft:block/gold_block', 'r': 'minecraft:block/amethyst_block', 'e': 'minecraft:block/amethyst_block'}, HATS['crown'][1])
HATS['pirate_hat'] = ({'b': 'minecraft:block/black_wool', 'w': 'minecraft:block/bone_block_side', 'y': 'minecraft:block/gold_block'}, [
    cube((-1, 15, 2), (17, 16, 14), 'b'), cube((3, 16, 3), (13, 20, 13), 'b'),
    cube((-1, 16, 2), (17, 18, 3), 'b'), cube((-1, 16, 13), (17, 18, 14), 'b'),
    cube((7, 17, 2.5), (9, 19, 3), 'w'), cube((3, 16, 2.9), (13, 16.5, 3.1), 'y')])
HATS['minish_cap'] = ({'g': 'minecraft:block/lime_wool', 'd': 'minecraft:block/green_wool', 'w': 'minecraft:block/white_wool'}, [
    cube((3, 14, 3), (13, 18, 13), 'g'), cube((4, 18, 6), (12, 20, 14), 'g'), cube((5, 18, 13), (11, 19, 17), 'd'),
    cube((6, 16, 17), (10, 18, 20), 'd'), cube((7, 13, 19), (9, 16, 21), 'd'), cube((3, 14, 2.5), (13, 15, 3), 'w')])
HATS['lens_goggles'] = ({'c': 'minecraft:block/copper_block', 'k': 'minecraft:block/black_wool', 'l': 'minecraft:block/light_blue_stained_glass'}, [
    cube((-0.5, 9, -0.5), (16.5, 11, 0.5), 'k'), cube((-0.5, 9, 15.5), (16.5, 11, 16.5), 'k'),
    cube((-0.5, 9, 0.5), (0.5, 11, 15.5), 'k'), cube((15.5, 9, 0.5), (16.5, 11, 15.5), 'k'),
    cube((2, 7.5, -1.5), (7, 12.5, -0.5), 'c'), cube((9, 7.5, -1.5), (14, 12.5, -0.5), 'c'),
    cube((3, 8.5, -1.75), (6, 11.5, -1.5), 'l'), cube((10, 8.5, -1.75), (13, 11.5, -1.5), 'l')])

GUI_3D = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -3, 0], 'scale': [0.7, 0.7, 0.7]},
          'ground': {'rotation': [0, 0, 0], 'translation': [0, -4, 0], 'scale': [0.5, 0.5, 0.5]},
          'fixed': {'rotation': [0, 180, 0], 'translation': [0, -4, 0], 'scale': [0.8, 0.8, 0.8]},
          'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, -1, 0], 'scale': [0.375, 0.375, 0.375]},
          'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -2, 0], 'scale': [0.4, 0.4, 0.4]}}


# ================================================================ 3D RATS (block-model figures on the rat traders, face = model north)
RAT_TEX = {'g': 'minecraft:block/gray_wool', 'l': 'minecraft:block/light_gray_wool', 'p': 'minecraft:block/pink_wool',
           'k': 'minecraft:block/black_wool', 'w': 'minecraft:block/white_wool', 'r': 'minecraft:block/red_wool',
           'y': 'minecraft:block/gold_block', 'b': 'minecraft:block/brown_wool', 'd': 'minecraft:block/green_wool',
           'e': 'minecraft:block/lime_wool', 's': 'minecraft:block/iron_block', 'o': 'minecraft:block/stripped_oak_log'}
RAT_BASE = [
    cube((5, 0, 6), (7, 1, 9), 'p'), cube((9, 0, 6), (11, 1, 9), 'p'),                       # feet
    cube((4.5, 1, 6.5), (11.5, 6, 11), 'g'), cube((6, 2, 6.4), (10, 6, 6.5), 'l'),            # haunches + belly
    cube((5, 6, 7), (11, 11, 10.5), 'g'), cube((6.5, 6, 6.9), (9.5, 10.5, 7), 'l'),           # torso + chest fur
    cube((3.5, 6.5, 7.5), (5, 10, 9), 'g'), cube((11, 6.5, 7.5), (12.5, 10, 9), 'g'),         # arms
    cube((3.5, 5.5, 7.5), (5, 6.5, 9), 'p'), cube((11, 5.5, 7.5), (12.5, 6.5, 9), 'p'),       # paws
    cube((5, 11, 6), (11, 16, 10.5), 'g'),                                                     # head
    cube((6.5, 11.5, 4), (9.5, 14, 6), 'l'), cube((7.3, 13, 3.5), (8.7, 14, 4), 'p'),         # snout + nose
    cube((5.8, 14, 5.9), (7, 15, 6), 'k'), cube((9, 14, 5.9), (10.2, 15, 6), 'k'),            # eyes
    cube((3.8, 15, 7.5), (6.3, 18, 8.5), 'g'), cube((4.3, 15.5, 7.4), (5.8, 17.5, 7.5), 'p'),  # ears
    cube((9.7, 15, 7.5), (12.2, 18, 8.5), 'g'), cube((10.2, 15.5, 7.4), (11.7, 17.5, 7.5), 'p'),
    cube((3.5, 12.8, 4.8), (6.5, 12.9, 4.9), 'w'), cube((9.5, 12.8, 4.8), (12.5, 12.9, 4.9), 'w'),   # whiskers
    cube((7.5, 1, 11), (8.5, 2, 14), 'p'), cube((7.5, 0.5, 14), (8.5, 1.5, 17), 'p')]        # tail
RAT_KIT = {
    'chef': [cube((5.2, 16, 6.2), (10.8, 17.5, 10.3), 'w'), cube((4.5, 17.5, 5.5), (11.5, 20.5, 11), 'w'),
             cube((5.8, 3, 6.3), (10.2, 10, 6.4), 'w'), cube((5.5, 10.4, 6.8), (10.5, 11.2, 7.2), 'r')],
    'prof': [cube((5.6, 13.7, 5.8), (7.2, 15.3, 5.85), 'y'), cube((8.8, 13.7, 5.8), (10.4, 15.3, 5.85), 'y'),
             cube((7.2, 14.4, 5.8), (8.8, 14.6, 5.85), 'y'), cube((7, 10.3, 6.7), (9, 11.3, 7), 'r'),
             cube((12, 6, 6.5), (13.5, 9.5, 9), 'b')],
    'lucky': [cube((4.8, 16, 5.8), (11.2, 17, 10.7), 'd'), cube((5.8, 17, 6.8), (10.2, 19, 9.8), 'd'),
              cube((5.8, 17, 6.75), (10.2, 17.6, 6.8), 'y'), cube((4.8, 6, 6.85), (11.2, 10.8, 10.65), 'd'),
              cube((12.3, 9.5, 7.6), (14.3, 11.5, 7.8), 'e'), cube((13.1, 7, 7.6), (13.5, 9.5, 7.8), 'e')],
    'pirate': [cube((4, 16, 5), (12, 17, 11.5), 'k'), cube((5.5, 17, 6), (10.5, 19, 10), 'k'),
               cube((4, 16.9, 4.9), (12, 17.2, 5), 'y'), cube((8.9, 13.8, 5.85), (10.3, 15.2, 5.95), 'k'),
               cube((4.8, 6, 6.8), (11.2, 11, 10.7), 'r'), cube((12.3, 4, 7.8), (12.8, 11, 8.2), 's')],
    'soldier': [cube((4.6, 15, 5.6), (11.4, 18, 10.9), 's'), cube((7.5, 18, 6), (8.5, 19.5, 10.5), 'r'),
                cube((5, 6.5, 6.6), (11, 10.8, 10.8), 's'), cube((12.6, 0, 7.9), (13.4, 20, 8.7), 'o'),
                cube((12.5, 20, 7.8), (13.5, 22, 8.8), 's')],
}
# ================================================================ Sir Croaksworth, the mustachioed frog (face = model north)
FROG_TEX = {'e': 'minecraft:block/lime_wool', 'd': 'minecraft:block/green_wool', 'c': 'minecraft:block/sandstone_top',
            'w': 'minecraft:block/white_wool', 'k': 'minecraft:block/black_wool', 'r': 'minecraft:block/red_wool',
            'p': 'minecraft:block/pink_wool', 'y': 'minecraft:block/gold_block'}
FROG = [
    cube((4, 1, 5), (12, 6, 13), 'e'), cube((4.5, 1.2, 4.9), (11.5, 5, 5), 'c'),                 # body + cream belly
    cube((3.5, 6, 4), (12.5, 9, 11), 'e'), cube((4, 6, 3.9), (12, 6.6, 4), 'c'),                  # wide flat head + chin
    cube((4, 6.6, 3.9), (12, 6.9, 4), 'p'),                                                       # mouth line
    cube((3.5, 9, 5), (6.5, 11.5, 8), 'w'), cube((9.5, 9, 5), (12.5, 11.5, 8), 'w'),              # eyes
    cube((4.2, 9.6, 4.9), (5.8, 11, 5), 'k'), cube((10.2, 9.6, 4.9), (11.8, 11, 5), 'k'),         # pupils
    cube((3.4, 11.3, 4.9), (6.6, 11.8, 8.1), 'e'), cube((9.4, 11.3, 4.9), (12.6, 11.8, 8.1), 'e'),  # sleepy lids
    cube((7.1, 8.2, 3.9), (7.5, 8.5, 4), 'k'), cube((8.5, 8.2, 3.9), (8.9, 8.5, 4), 'k'),         # nostrils
    # the magnificent handlebar moustache
    cube((6.4, 7, 3.3), (9.6, 8, 4), 'k'), cube((4.6, 6.8, 3.4), (6.4, 7.7, 3.9), 'k'), cube((9.6, 6.8, 3.4), (11.4, 7.7, 3.9), 'k'),
    cube((3.6, 7.2, 3.5), (4.6, 8.8, 3.9), 'k'), cube((11.4, 7.2, 3.5), (12.4, 8.8, 3.9), 'k'),
    cube((3.2, 8.5, 3.5), (4.0, 9.3, 3.9), 'k'), cube((12.0, 8.5, 3.5), (12.8, 9.3, 3.9), 'k'),
    cube((6.5, 4.6, 4.6), (9.5, 5.8, 4.9), 'r'), cube((7.6, 4.8, 4.4), (8.4, 5.6, 4.6), 'y'),    # bow tie + gold pin
    cube((4, 0, 4), (5.5, 3, 5.5), 'd'), cube((10.5, 0, 4), (12, 3, 5.5), 'd'),                  # front legs
    cube((3.3, 0, 2.8), (6.2, 0.5, 4.5), 'd'), cube((9.8, 0, 2.8), (12.7, 0.5, 4.5), 'd'),        # front feet
    cube((2.5, 0.5, 8), (4.5, 4, 13), 'd'), cube((11.5, 0.5, 8), (13.5, 4, 13), 'd'),            # haunches
    cube((1.5, 0, 6.5), (4.5, 0.5, 10), 'd'), cube((11.5, 0, 6.5), (14.5, 0.5, 10), 'd'),        # back feet
    cube((5, 6, 11.3), (7, 6.2, 12.6), 'd'), cube((9, 6, 11.1), (10.6, 6.2, 12.4), 'd'),          # spots
    cube((6.6, 4, 13), (8, 5.4, 13.1), 'd')]
HATS['frog3d'] = (FROG_TEX, FROG)
# 1.10: the companion wears a little knight's helm matching the helmet you give him
HELM_TEX = {'leather': 'minecraft:block/brown_wool', 'chain': 'minecraft:block/light_gray_concrete', 'iron': 'minecraft:block/iron_block',
            'gold': 'minecraft:block/gold_block', 'diamond': 'minecraft:block/diamond_block', 'netherite': 'minecraft:block/netherite_block',
            'turtle': 'minecraft:block/lime_terracotta', 'copper': 'minecraft:block/copper_block'}
for _m, _t in HELM_TEX.items():
    _helm = [cube((3.3, 8.4, 3.7), (12.7, 9.2, 11.3), 'h'), cube((6.6, 9.2, 4.6), (9.4, 10.8, 11.2), 'h'),
             cube((3.4, 9.2, 8.2), (12.6, 10.4, 11.2), 'h'), cube((7.7, 8.0, 3.5), (8.3, 9.2, 3.7), 'h')]
    if _m in ('iron', 'gold', 'diamond', 'netherite', 'copper'): _helm.append(cube((7.6, 10.8, 5.5), (8.4, 12.4, 10.5), 'r'))
    if _m == 'leather': _helm.append(cube((9.6, 10.4, 9.0), (10.2, 13.2, 9.6), 'w'))
    HATS[f'frog3d_{_m}'] = (dict(FROG_TEX, h=_t), FROG + _helm)
# 1.12 field traders: the Ember Rat (Nether) and the Void Rat (End)
RAT_KIT['ember'] = [cube((4.8, 14.4, 5.8), (11.2, 15.0, 6.0), 'k'), cube((5.4, 13.8, 5.7), (7.4, 15.4, 5.85), 'o'),
                    cube((8.6, 13.8, 5.7), (10.6, 15.4, 5.85), 'o'), cube((5.8, 3, 6.3), (10.2, 10, 6.4), 'b'),
                    cube((5.6, 10.2, 6.3), (10.4, 10.8, 6.6), 'k')]
RAT_KIT['void'] = [cube((5.8, 14, 5.85), (7, 15, 5.95), 'v'), cube((9, 14, 5.85), (10.2, 15, 5.95), 'v'),
                   cube((1.5, 15, 8), (2.5, 16, 9), 'v'), cube((13.5, 12, 7), (14.5, 13, 8), 'v'), cube((7.5, 19, 7.5), (8.5, 20, 8.5), 'v')]
RAT_TEXV = {'ember': dict(RAT_TEX, g='minecraft:block/black_wool', l='minecraft:block/gray_wool', p='minecraft:block/orange_wool',
                          o='minecraft:block/shroomlight', b='minecraft:block/brown_wool'),
            'void': dict(RAT_TEX, g='minecraft:block/black_concrete', l='minecraft:block/purple_wool', p='minecraft:block/magenta_wool',
                         v='minecraft:block/amethyst_block')}
RAT_DISPLAY = dict(GUI_3D, fixed={'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]})


# ---------------------------------------------------------------- 1.11 POSES (flip-book animation via custom_model_data)
def _tex(c): return list(c['faces'].values())[0]['texture'][1:]


def _mv(c, dx=0.0, dy=0.0, dz=0.0):
    (x1, y1, z1), (x2, y2, z2) = c['from'], c['to']
    return cube((x1 + dx, y1 + dy, z1 + dz), (x2 + dx, y2 + dy, z2 + dz), _tex(c))


FROG_UPPER = set(range(0, 22)) | {30, 31, 32}         # body, head, face, moustache, bow tie, spots


def frog_pose(pose):
    """sit / breathe / blink / crouch / leap -> (cubes, dy, dz of the head for the helm)"""
    if pose == 'sit': return list(FROG), 0.0, 0.0
    if pose == 'breathe':
        return [_mv(c, dy=0.2) if i in FROG_UPPER else c for i, c in enumerate(FROG)] + \
               [cube((5.2, 5.1, 3.4), (10.8, 6.4, 4.3), 'c')], 0.2, 0.0
    if pose == 'blink':
        out = [c for i, c in enumerate(FROG) if i not in (7, 8)]
        return out + [cube((3.45, 9.05, 4.85), (6.55, 11.45, 4.95), 'e'), cube((9.45, 9.05, 4.85), (12.55, 11.45, 4.95), 'e')], 0.0, 0.0
    if pose == 'crouch':
        out = [_mv(c, dy=-0.8) if i in FROG_UPPER else c for i, c in enumerate(FROG) if i not in (22, 23, 26, 27)]
        out += [cube((4, 0, 4), (5.5, 2.2, 5.5), 'd'), cube((10.5, 0, 4), (12, 2.2, 5.5), 'd'),
                cube((2.5, 0.5, 8), (4.5, 3.2, 13), 'd'), cube((11.5, 0.5, 8), (13.5, 3.2, 13), 'd')]
        return out, -0.8, 0.0
    if pose == 'leap':
        out = [_mv(c, dy=1.6, dz=-0.6) if i in FROG_UPPER else c for i, c in enumerate(FROG) if i not in range(22, 30)]
        out += [cube((4, 0.8, 2.6), (5.5, 3.6, 4.1), 'd'), cube((10.5, 0.8, 2.6), (12, 3.6, 4.1), 'd'),        # front legs reach
                cube((3.3, 0, 1.2), (6.2, 0.6, 2.9), 'd'), cube((9.8, 0, 1.2), (12.7, 0.6, 2.9), 'd'),
                cube((2.5, 1.2, 11.5), (4.5, 3.2, 15.5), 'd'), cube((11.5, 1.2, 11.5), (13.5, 3.2, 15.5), 'd'),  # back legs kick
                cube((2.0, 0, 15), (4.6, 0.8, 18.5), 'd'), cube((11.4, 0, 15), (14.0, 0.8, 18.5), 'd')]
        return out, 1.6, -0.6
    raise ValueError(pose)


def frog_helm(m, dy, dz):
    if m == 'none': return []
    h = [cube((3.3, 8.4, 3.7), (12.7, 9.2, 11.3), 'h'), cube((6.6, 9.2, 4.6), (9.4, 10.8, 11.2), 'h'),
         cube((3.4, 9.2, 8.2), (12.6, 10.4, 11.2), 'h'), cube((7.7, 8.0, 3.5), (8.3, 9.2, 3.7), 'h')]
    if m in ('iron', 'gold', 'diamond', 'netherite', 'copper'): h.append(cube((7.6, 10.8, 5.5), (8.4, 12.4, 10.5), 'r'))
    if m == 'leather': h.append(cube((9.6, 10.4, 9.0), (10.2, 13.2, 9.6), 'w'))
    return [_mv(c, dy=dy, dz=dz) for c in h]


FROG_POSE_NAMES = ['sit', 'breathe', 'blink', 'crouch', 'leap']
FROG_HELMS = ['none'] + list(HELM_TEX)
for _p in FROG_POSE_NAMES:
    _cubes, _dy, _dz = frog_pose(_p)
    for _m in FROG_HELMS:
        HATS[f'frogp_{_p}_{_m}'] = (dict(FROG_TEX, h=HELM_TEX.get(_m, 'minecraft:block/iron_block')), _cubes + frog_helm(_m, _dy, _dz))


def rat_pose(v, pose):
    base, kit = list(RAT_BASE), list(RAT_KIT[v])
    if pose == 'sniff':
        head = {10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20}
        b = [_mv(c, dy=-0.5, dz=-0.5) if i in head else c for i, c in enumerate(base)]
        b[11], b[12] = _mv(b[11], dz=-0.3), _mv(b[12], dz=-0.4)
        k = [_mv(c, dy=-0.5, dz=-0.5) if c['from'][1] >= 13.5 and c['from'][0] < 12 else c for c in kit]
        return b + k
    if pose == 'ears' and v == 'void':          # the Void Rat's ears blink to odd places
        b = [(_mv(c, dx=3.0, dy=2.5) if i in (15, 16) else _mv(c, dx=-1.0, dy=3.5, dz=3.0) if i in (17, 18) else c) for i, c in enumerate(base)]
        return b + kit
    if pose == 'ears':
        b = [(_mv(c, dx=-0.5, dy=0.6) if i in (15, 16) else _mv(c, dx=0.5, dy=0.6) if i in (17, 18) else c) for i, c in enumerate(base)]
        return b + kit
    if pose == 'tail':
        b = [c for i, c in enumerate(base) if i not in (21, 22)]
        return b + kit + [cube((8.5, 1, 11), (9.5, 2, 13.5), 'p'), cube((9.2, 1.5, 13), (12.5, 2.5, 14), 'p'), cube((12, 2.2, 12), (13, 3.5, 13.5), 'p')]
    raise ValueError(pose)


RAT_POSES = ['sniff', 'ears', 'tail']
for _v in RAT_KIT:
    for _p in RAT_POSES:
        HATS[f'rat3dp_{_v}_{_p}'] = (RAT_TEXV.get(_v, RAT_TEX), rat_pose(_v, _p))
HATS['statue_void_rat'] = (dict(RAT_TEXV['void'], q='minecraft:block/obsidian', u='minecraft:block/purpur_block'),
                           [cube((2, 0, 2), (14, 1, 14), 'q'), cube((3, 1, 3), (13, 3, 13), 'u')] +
                           [_mv(c, dy=3) for c in RAT_BASE + RAT_KIT['void']])
for _v, _kit in RAT_KIT.items():
    HATS[f'rat3d_{_v}'] = (RAT_TEXV.get(_v, RAT_TEX), RAT_BASE + _kit)


HANDHELD_EXTRA = set()       # item icons drawn held like a tool (later phases add to these)
DISPLAY_3D_EXTRA = ()        # 3D model name prefixes shown at display-entity scale
TEXTURE_MODS = []            # modules with textures() -> {name: PIL image} for assets/bm/textures/block
LANG = {}                    # extra en_us entries (death messages...)


def wj(rel, obj):
    with open(p(*rel.split('/')), 'w') as f:
        json.dump(obj, f, indent=1)


def build(out_dir):
    global OUT
    OUT = out_dir
    if os.path.exists(OUT): shutil.rmtree(OUT)
    os.makedirs(OUT)
    wj('pack.mcmeta', {'pack': {'description': [{'text': 'Black Market ', 'color': 'dark_purple', 'bold': True},
                                                {'text': 'textures & models (Java 26.4)', 'color': 'gray'}],
                                'min_format': [104, 0], 'max_format': 104}})
    import phase18
    import phase22
    import phase24
    handheld = {'frying_pan', 'rubber_chicken'} | phase18.HANDHELD | phase22.HANDHELD | phase24.HANDHELD | HANDHELD_EXTRA
    for name, im in phase24.textures().items():                      # 1.14: crystal + alien block-atlas textures
        im.save(p('assets', 'bm', 'textures', 'block', name + '.png'))
    HATS.update(phase24.models())
    import phase25                                                     # 1.15: Donado, the Donadians (replace the grey alien3d)
    for name, im in phase25.textures().items():
        im.save(p('assets', 'bm', 'textures', 'block', name + '.png'))
    HATS.update(phase25.models())
    for mod in TEXTURE_MODS:                                           # 2.13+: later phases' block-atlas textures
        for name, im in mod.textures().items():
            im.save(p('assets', 'bm', 'textures', 'block', name + '.png'))
    import vanilla                                                     # 2.25: the vanilla-style finishing pass (vanilla.py)
    for name, im in vanilla.textures().items():
        im.save(p('assets', 'bm', 'textures', 'block', name + '.png'))
    for name, im in ICONS.items():
        im = vanilla.process(name, im)
        im.save(p('assets', 'bm', 'textures', 'item', name + '.png'))
        wj(f'assets/bm/models/item/{name}.json', {'parent': 'minecraft:item/handheld' if name in handheld else 'minecraft:item/generated',
                                                    'textures': {'layer0': f'bm:item/{name}'}})
        wj(f'assets/bm/items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}})
    for v in ('chef', 'prof', 'lucky', 'pirate', 'soldier'):
        rat(v).save(p('assets', 'bm', 'textures', 'item', f'rat_{v}.png'))
        wj(f'assets/bm/models/item/rat_{v}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'bm:item/rat_{v}'}})
        wj(f'assets/bm/items/rat_{v}.json', {'model': {'type': 'minecraft:model', 'model': f'bm:item/rat_{v}'}})
    for name, (tex, els) in HATS.items():
        t = dict(tex); t['particle'] = list(tex.values())[0]
        wj(f'assets/bm/models/item/{name}.json', {'textures': t, 'elements': els, 'display': RAT_DISPLAY if name.startswith(('rat3d', 'trophy3d_', 'frog3d', 'frogp_', 'statue_') + phase24.DISPLAY_3D + phase25.DISPLAY_3D + DISPLAY_3D_EXTRA) else GUI_3D})
        wj(f'assets/bm/items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}})
    # 1.11 flip-book poses: the item definitions choose a pose (and the frog's helm) from custom_model_data strings
    def mdl(n): return {'type': 'minecraft:model', 'model': f'bm:item/{n}'}
    def helm_sel(pose): return {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 1,
                                'cases': [{'when': m, 'model': mdl(f'frogp_{pose}_{m}')} for m in FROG_HELMS], 'fallback': mdl(f'frogp_{pose}_none')}
    wj('assets/bm/items/frog.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 0,
                                               'cases': [{'when': pz, 'model': helm_sel(pz)} for pz in FROG_POSE_NAMES], 'fallback': helm_sel('sit')}})
    for v in RAT_KIT:
        wj(f'assets/bm/items/rat3d_{v}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 0,
                                                         'cases': [{'when': pz, 'model': mdl(f'rat3dp_{v}_{pz}')} for pz in RAT_POSES],
                                                         'fallback': mdl(f'rat3d_{v}')}})
    for name, d in phase25.item_defs(mdl).items():                   # Donado's pose x helmet, the Donadians' idle poses
        wj(f'assets/bm/items/{name}.json', d)
    # legendary elytra wings (equipment asset) + death message
    gold_recolor('/home/claude/bm_build/vendor/elytra_wings.png').save(p('assets', 'bm', 'textures', 'entity', 'equipment', 'wings', 'golden_wings.png'))
    wj('assets/bm/equipment/golden_wings.json', {'layers': {'wings': [{'texture': 'bm:golden_wings'}]}})
    dragon_recolor('/home/claude/bm_build/vendor/elytra_wings.png').save(p('assets', 'bm', 'textures', 'entity', 'equipment', 'wings', 'dragon_wings.png'))
    wj('assets/bm/equipment/dragon_wings.json', {'layers': {'wings': [{'texture': 'bm:dragon_wings'}]}})
    LANG.update({'death.attack.bm.blood_drain': '%1$s was drained by a Blood Moon horror',
                 'death.attack.bm.blood_drain.player': '%1$s was drained dry by %2$s'})
    wj('assets/bm/lang/en_us.json', LANG)
    import sprites280                                                  # 2.80: the sprite repaint (written last, over the old icons)
    POST.append(sprites280.post)
    for hook in POST: hook(sys.modules[__name__])
    # pack icon
    icon = ICONS['token'].resize((64, 64), Image.NEAREST)
    icon.save(p('pack.png'))
    # contact sheet preview
    tiles = [(n, ICONS[n].resize((64, 64), Image.NEAREST)) for n in ICONS] + \
            [(f'rat_{v}', rat(v).resize((96, 96), Image.NEAREST)) for v in ('chef', 'prof', 'lucky', 'pirate', 'soldier')]
    sheet = Image.new('RGBA', (len(tiles) * 100, 110), (54, 48, 60, 255))
    d = ImageDraw.Draw(sheet)
    for i, (n, t) in enumerate(tiles):
        sheet.paste(t, (i * 100 + 2, 2), t); d.text((i * 100 + 2, 98), n, fill=(255, 255, 255, 255))
    return sheet


if __name__ == '__main__':
    PHASE2 = '--phase2' in sys.argv
    OUTROOT = os.environ.get('BM_OUT') or ('/home/claude/bm_build/' + ('out_p2' if PHASE2 else 'out'))   # (3.1: BM_OUT - a scratch build, as the checkers read)
    import phase17, phase18
    ICONS.update(phase17.icons(grid))
    ICONS.update(phase18.icons(grid))
    import phase22
    ICONS.update(phase22.icons(grid))
    import phase24
    ICONS.update(phase24.icons(grid))
    import phase26
    ICONS.update(phase26.icons(grid))
    import phase28, phase29, phase30          # 1.18: keys, ledger, new goods, auction rats
    phase28.rp(sys.modules[__name__])
    phase29.rp(sys.modules[__name__])
    POST.append(phase29.rp_post)
    import phase32                            # 2.13: the Vorn
    phase32.rp(sys.modules[__name__])
    TEXTURE_MODS.append(phase32)
    import phase33
    phase33.rp(sys.modules[__name__])
    import phase34
    phase34.rp(sys.modules[__name__])
    import phase35
    phase35.rp(sys.modules[__name__])
    import phase36
    phase36.rp(sys.modules[__name__])
    import phase37
    phase37.rp(sys.modules[__name__])
    import phase38
    phase38.rp(sys.modules[__name__])
    import phase39
    phase39.rp(sys.modules[__name__])
    import phase41
    phase41.rp(sys.modules[__name__])
    import phase42
    phase42.rp(sys.modules[__name__])
    import phase43
    phase43.rp(sys.modules[__name__])
    import phase44
    phase44.rp(sys.modules[__name__])
    import phase45
    phase45.rp(sys.modules[__name__])
    import phase46
    phase46.rp(sys.modules[__name__])
    import phase47
    phase47.rp(sys.modules[__name__])
    import phase49
    phase49.rp(sys.modules[__name__])
    import phase50
    phase50.rp(sys.modules[__name__])
    import phase52
    phase52.rp(sys.modules[__name__])
    import phase53
    phase53.rp(sys.modules[__name__])
    import phase54
    phase54.rp(sys.modules[__name__])
    import phase55
    phase55.rp(sys.modules[__name__])
    import phase57_art
    phase57_art.rp(sys.modules[__name__])
    import phase59
    phase59.rp(sys.modules[__name__])
    import phase60
    phase60.rp(sys.modules[__name__])
    import phase61
    phase61.rp(sys.modules[__name__])
    import phase63
    phase63.rp(sys.modules[__name__])
    import phase64
    phase64.rp(sys.modules[__name__])
    import phase66
    phase66.rp(sys.modules[__name__])
    import phase69
    phase69.rp(sys.modules[__name__])
    import phase71
    phase71.rp(sys.modules[__name__])
    import phase72
    phase72.rp(sys.modules[__name__])
    import phase73
    phase73.rp(sys.modules[__name__])
    import phase74
    phase74.rp(sys.modules[__name__])
    import phase75
    phase75.rp(sys.modules[__name__])
    import phase76
    phase76.rp(sys.modules[__name__])
    import phase77
    phase77.rp(sys.modules[__name__])
    import phase78
    phase78.rp(sys.modules[__name__])
    import phase79
    phase79.rp(sys.modules[__name__])
    import phase80
    phase80.rp(sys.modules[__name__])
    import phase81
    phase81.rp(sys.modules[__name__])
    import phase82
    phase82.rp(sys.modules[__name__])
    import phase83
    phase83.rp(sys.modules[__name__])
    import phase84
    phase84.rp(sys.modules[__name__])
    import phase85
    phase85.rp(sys.modules[__name__])
    import phase86
    phase86.rp(sys.modules[__name__])
    import phase87
    phase87.rp(sys.modules[__name__])
    import phase88
    phase88.rp(sys.modules[__name__])
    import phase89
    phase89.rp(sys.modules[__name__])
    import phase92
    phase92.rp(sys.modules[__name__])
    import phase96
    phase96.rp(sys.modules[__name__])
    import phase97
    phase97.rp(sys.modules[__name__])
    import phase99                            # (2.67: the wardrobes - after every follower's models, before the faces)
    phase99.rp(sys.modules[__name__])
    import phase105                           # (2.68: laurels, crates, tip-offs, Forgeheart, the Alibi, the press)
    phase105.rp(sys.modules[__name__])
    import phase117                           # (2.72: the salts, the hourglass, the jammer, each tier's own finds)
    phase117.rp(sys.modules[__name__])
    import phase124                           # (2.75: five more records)
    phase124.rp(sys.modules[__name__])
    import phase126                           # (2.75: Pearlman's bell, the empty equipment model)
    phase126.rp(sys.modules[__name__])
    import phase127                           # (2.76: the Wraithfire Heart, Cecil's wraith looks)
    phase127.rp(sys.modules[__name__])
    import phase128                           # (2.76: Pearlman's Golden Statue, his card)
    phase128.rp(sys.modules[__name__])
    import phase130                           # (2.76: Wraithfire Emma's soul-forged armour, wings and blade)
    phase130.rp(sys.modules[__name__])
    import phase131                           # (2.77: Apophiss - his rig, the seal, the Oath, the crown and the mace)
    phase131.rp(sys.modules[__name__])
    import phase132                           # (2.77: Tullius - his rig, the Doubloon, the blunderbuss and the harpoon)
    phase132.rp(sys.modules[__name__])
    import phase136                           # (2.78: the Frog's Signet and Donado's Collar Tag)
    phase136.rp(sys.modules[__name__])
    import phase145                           # (2.79: Fishy - his rig, the Pocket Bowl, the Cabinet's veil and rosettes)
    phase145.rp(sys.modules[__name__])
    import phase148                           # (2.79b: the boss summons' icons)
    phase148.rp(sys.modules[__name__])
    import phase152                           # (2.80: the boss themes)
    phase152.rp(sys.modules[__name__])
    import phase146                           # (2.79: the Portrait of Two - its painting texture)
    phase146.rp(sys.modules[__name__])
    import phase169                           # (2.82: King Omega and the soul serpents - their rigs, the banners, the brazier, the palace's waltz)
    phase169.rp(sys.modules[__name__])
    import phase170                           # (2.82: Omega's Monocle)
    phase170.rp(sys.modules[__name__])
    import phase185                           # (2.86: Ashur - her rig, her Cinder, her faces)
    phase185.rp(sys.modules[__name__])
    import phase186                           # (2.86: the Chef - his rig, the Golden Ladle, his faces)
    phase186.rp(sys.modules[__name__])
    import phase187                           # (2.86: the Neighbor - his rig, his baton, his faces)
    phase187.rp(sys.modules[__name__])
    import phase189, phase190, phase191       # (2.87: Queen Ava, Queen Pearl, Bloo - their rigs, their items, their faces)
    phase189.rp(sys.modules[__name__]); phase190.rp(sys.modules[__name__]); phase191.rp(sys.modules[__name__])
    import phase193, phase194                 # (2.87: the Stalker, the Arachno-Lantern)
    phase193.rp(sys.modules[__name__]); phase194.rp(sys.modules[__name__])
    import phase195, phase196, phase197       # (2.88: Bender, Bones, the Dread bosses)
    phase195.rp(sys.modules[__name__]); phase196.rp(sys.modules[__name__]); phase197.rp(sys.modules[__name__])
    import phase198                           # (2.90: Mr. Capshun)
    phase198.rp(sys.modules[__name__])
    import phase227                           # (2.95d: Kettle)
    phase227.rp(sys.modules[__name__])
    import phase228                           # (2.96: Rufus Gnaw)
    phase228.rp(sys.modules[__name__])
    import phase229                           # (2.97: Henry and Nia)
    phase229.rp(sys.modules[__name__])
    import phase231, phase232                 # (2.98: the Gem, the Gutter Gentry)
    phase231.rp(sys.modules[__name__]); phase232.rp(sys.modules[__name__])
    import phase235, phase236                 # (2.97: the Doodles, the Lightbringer, the Pale Dryad)
    phase235.rp(sys.modules[__name__]); phase236.rp(sys.modules[__name__])
    import undercrown_art, phase239          # (2.98: the Bound Sovereign - its Eye's icon is the Undercrown's)
    undercrown_art.rp(sys.modules[__name__]); phase239.rp(sys.modules[__name__])
    import armada_art                         # (2.99: the Vorn Armada's item art, the Admiral's pylons, the Starforged plate)
    armada_art.rp(sys.modules[__name__])
    import phase243                           # (2.99: Vexis, the Unlinked)
    phase243.rp(sys.modules[__name__])
    import phase252                           # (3.00: [mireling hook] the Mireling - its rig, faces, textures, the Seed's icon)
    phase252.rp(sys.modules[__name__])
    import phase254                           # (3.0: [keeper hook] the Keeper of Bonds - its rig, faces, textures (the wings' animated strips), the Bond Thread's icon)
    phase254.rp(sys.modules[__name__])
    import rkflag                             # (3.0k: the Rat King - his rig, faces, textures, the Royal Marker's and the King's Coin's icons)
    if rkflag.ON: __import__('phase262').rp(sys.modules[__name__])
    import fol5                               # (3.1: the new followers - their rigs, faces, textures, icons; and the Doodle Mob's forms)
    for _w in fol5.live(): __import__(fol5.PHASE[_w]).rp(sys.modules[__name__])
    if __import__('fol5flag').DOODLEMOB: __import__('phase263').rp(sys.modules[__name__])
    import phase210, phase211, phase212       # (2.94: the effect sprites, the Sky Buddies, Dennis's searing throws)
    phase210.rp(sys.modules[__name__]); phase211.rp(sys.modules[__name__]); phase212.rp(sys.modules[__name__])
    import phase213, phase214, phase215       # (2.94: the 8-bit trio, the pixel costumes, the 8-Bit Serpent King)
    phase213.rp(sys.modules[__name__]); phase214.rp(sys.modules[__name__]); phase215.rp(sys.modules[__name__])
    import phase216                           # (2.94d: the Arcade)
    phase216.rp(sys.modules[__name__])
    import phase256                           # (3.0b: the Pixel Creeper - its frames, the framed hopper, the icon)
    phase256.rp(sys.modules[__name__])
    import phase276                           # (3.1: the Guide - its four forms' rigs: guide_art.py)
    phase276.rp(sys.modules[__name__])
    import hero_armor_art                     # (v299a: the Hero of Time set - Link's clothes, the 3D cap)
    hero_armor_art.rp(sys.modules[__name__])
    import phase199                           # (2.91: the Underwater Kingdom)
    phase199.rp(sys.modules[__name__])
    import phase200                           # (2.91: the Nether and the End)
    phase200.rp(sys.modules[__name__])
    import phase202                           # (2.92: the kingdom's armoury - kingdom_art.py)
    phase202.rp(sys.modules[__name__])
    import champion_art                       # (2.93: the Champions' regalia and medals, on each follower's bones)
    champion_art.rp(sys.modules[__name__])
    import dread_set_art                      # (2.93: the Dreadborne and the Seraph's Raiment)
    dread_set_art.rp(sys.modules[__name__])
    import phase95                            # (after every head model: the faces)
    phase95.rp(sys.modules[__name__])
    if PHASE2:
        import phase258                       # (3.0e: before the looks are copied - the Mireling's wardrobe gains looks 8 and 9, its Brood costume)
    import phase138                           # (2.78: the recoloured looks - after the faces, so their item definitions are copied too)
    phase138.rp(sys.modules[__name__])
    import phase141                           # (2.78: every follower's doll - their figurine, one model)
    phase141.rp(sys.modules[__name__])
    import phase143                           # (2.78: the followers in finer cloth - a pass over their finished textures, so last)
    phase143.rp(sys.modules[__name__])
    import phase160                           # (2.80d: the ground forges - the Starheart, the Talisman of the Three Nights)
    phase160.rp(sys.modules[__name__])
    import phase161                           # (2.80d: the Trophy Stand)
    phase161.rp(sys.modules[__name__])
    import phase162                           # (2.80d: Dennis and Pistachio - their rigs, the Prospector's Rune, the Tithe Seal)
    phase162.rp(sys.modules[__name__])
    import phase163                           # (2.80d: their summoning items, their faces)
    phase163.rp(sys.modules[__name__])
    import phase164                           # (2.80e: Apophiss's Unbound Crown)
    phase164.rp(sys.modules[__name__])
    import phase174                           # (2.83: Dennis's Ore Magnet, Pistachio's Spirit Jar)
    phase174.rp(sys.modules[__name__])
    import phase176
    phase176.rp(sys.modules[__name__])
    import phase177
    phase177.rp(sys.modules[__name__])
    import phase178
    import phase179
    phase178.rp(sys.modules[__name__])
    phase179.rp(sys.modules[__name__])
    import phase180
    phase180.rp(sys.modules[__name__])
    import phase181
    phase181.rp(sys.modules[__name__])
    import phase182
    phase182.rp(sys.modules[__name__])
    import phase183
    phase183.rp(sys.modules[__name__])
    import phase184
    phase184.rp(sys.modules[__name__])
    import phase225                           # (2.94x: the Smuggler's Waytoken)
    phase225.rp(sys.modules[__name__])
    import phase226                           # (2.95c: the Piercing Blow's death message)
    phase226.rp(sys.modules[__name__])
    import phase248                           # (2.99a: the Backpack)
    phase248.rp(sys.modules[__name__])
    import phase278                           # (3.1: the Stone Collector and the Wood Box)
    phase278.rp(sys.modules[__name__])
    import phase281                           # (3.1v: The Fifty)
    phase281.rp(sys.modules[__name__])
    import phase286                           # (3.2l: the characters' themes - Emma's on the music channel)
    phase286.rp(sys.modules[__name__])
    import phase299                           # (3.4b: the Gem's sketches)
    phase299.rp(sys.modules[__name__])
    import phase301                           # (3.5s: the Gem of Chaos's art)
    phase301.rp(sys.modules[__name__])
    import phase302                           # (3.5x: the Neighbor's Travelling Jukebox)
    phase302.rp(sys.modules[__name__])
    import noparts                            # (3.0b: the Particle Toggler)
    noparts.rp(sys.modules[__name__])
    import phase250                           # (2.99a: [market music hook] the market's theme, bm:music.market_theme)
    phase250.rp(sys.modules[__name__])
    LANG.update({'death.attack.bm.sunder': '%1$s was sundered by %2$s', 'death.attack.bm.sunder.item': '%1$s was sundered by %2$s', 'death.attack.bm.sunder.player': '%1$s was sundered by %2$s'})      # (3.1f)
    LANG.update({'death.attack.bm.plasma': '%1$s was vaporised by Vorn plasma', 'death.attack.bm.plasma.player': '%1$s was vaporised by %2$s',
                 'death.attack.bm.quake': '%1$s was flattened by a shockwave', 'death.attack.bm.quake.player': '%1$s was flattened by %2$s'})
    if PHASE2:
        import p2.art  # adds Phase 2 icons/models into ICONS and EXTRA
        p2.art.register(sys.modules[__name__])
        import p2.regalia
        p2.regalia.rp(sys.modules[__name__])
        import phase238                           # (2.98: the Dread Sovereign's rig, at boss scale)
        phase238.rp(sys.modules[__name__])
        import divine_art                         # (2.98c: the Divine One, at the Sovereign's fall)
        divine_art.rp(sys.modules[__name__])
        import ophan_art                          # (2.99a: the Lightbringer's Ophanim form)
        ophan_art.rp(sys.modules[__name__])
        import phase242                           # (2.99: Admiral Vexis's rig, at boss scale)
        phase242.rp(sys.modules[__name__])
        import phase240                           # (2.98a: the Undercrown's soundtrack)
        phase240.rp(sys.modules[__name__])
        import phase244                           # (2.99: the Vorn Armada's soundtrack)
        phase244.rp(sys.modules[__name__])
        import phase245                           # (2.99a: the Statue Knights - their rigs, statues, icons)
        phase245.rp(sys.modules[__name__])
        import phase246                           # (2.99a: the Dread Mire - its rig, sounds, the remnant and the musk)
        phase246.rp(sys.modules[__name__])
        import phase257                           # (3.0d: the death sprites and the Mire's goop)
        phase257.rp(sys.modules[__name__])
        import phase258                           # (3.0e: the Brood-Mire - its rig, its icons; the Brood Mireling's models, after phase138's copies)
        phase258.rp(sys.modules[__name__])
        import rex_art                            # (2.99a: the Rex mounts - their rigs, charged plates and the quest items' icons; phase249 runs them)
        rex_art.rp(sys.modules[__name__])
        import ratking_art                        # (3.0g: the Rat King's rig - heist3g runs it)
        ratking_art.rp(sys.modules[__name__])
    if PHASE2:
        import creative                       # (2.96a: the Creative Forms' outfits - their pass goes last, after every model of the twelve is written)
        creative.rp(sys.modules[__name__])
        import elemforms                      # (3.0g: the ten's Ethereal / Wraithfire twins - after creative: its outfit models get twins too)
        elemforms.rp(sys.modules[__name__])
    _done = OUTROOT + '/BlackMarket_RP.done'    # 2.94b: see gen_dp
    if os.path.exists(_done): os.remove(_done)
    s = build(OUTROOT + '/BlackMarket_RP')
    import zfix                               # 2.94k: no two faces of a model fighting over one plane (zfix.py)
    print('zfix:', zfix.apply(OUTROOT + '/BlackMarket_RP'), 'faces brought forward out of z-fighting')
    import trance_art                         # 3.6k: the spiral eyes, over every face there is
    trance_art.apply(OUTROOT + '/BlackMarket_RP')
    import bare_art                           # 3.7f: Cecil's arms without the staff, to sleep in
    bare_art.apply(OUTROOT + '/BlackMarket_RP')
    import shoes_art; shoes_art.apply(OUTROOT + '/BlackMarket_RP')   # shoes that come off, and the feet in them, nails and all   # [feet]
    import seat_art; seat_art.apply(OUTROOT + '/BlackMarket_RP')     # skirts that sit down   # [skirts]
    import casual_art; casual_art.apply(OUTROOT + '/BlackMarket_RP')   # Ava's clothes for the house   # [feet]
    import cups_art; cups_art.apply(OUTROOT + '/BlackMarket_RP')     # what they drink out of
    import match_art; match_art.apply(OUTROOT + '/BlackMarket_RP')   # what your Kindred give you to wear
    import relax_art; relax_art.apply(OUTROOT + '/BlackMarket_RP')         # Celi and Leo, at home
    import homelife_art; homelife_art.apply(OUTROOT + '/BlackMarket_RP')   # a tree, a broom, presents, and what they go as
    import deep_trance_art; deep_trance_art.apply(OUTROOT + '/BlackMarket_RP')   # the four who can go right under: faces of their own for it
    import eyewear_art; eyewear_art.apply(OUTROOT + '/BlackMarket_RP')   # glasses, and where everybody's eyes are
    import alien_art; alien_art.apply(OUTROOT + '/BlackMarket_RP')   # the Vorn's skins and the Donadians', painted finer
    import ufo_art; ufo_art.apply(OUTROOT + '/BlackMarket_RP')   # the Vorn's ships and the Donadians'
    import heirloom_art; heirloom_art.apply(OUTROOT + '/BlackMarket_RP')   # the Bond 100 heirlooms
    import accessories_art; accessories_art.apply(OUTROOT + '/BlackMarket_RP')   # hats, necklaces, backpacks, scarves, hair, wrist, buddies, waist charms
    import pajama_art; pajama_art.apply(OUTROOT + '/BlackMarket_RP')   # what they sleep in
    import fits_art; fits_art.apply(OUTROOT + '/BlackMarket_RP')   # an outfit for each season
    import emma_casual_art; emma_casual_art.apply(OUTROOT + '/BlackMarket_RP')   # her flower top and her sweater, over again
    import fits2_art; fits2_art.apply(OUTROOT + '/BlackMarket_RP')   # special nights, places, robes for Cecil (after both of those)
    import open_art; open_art.apply(OUTROOT + '/BlackMarket_RP')     # open toes to go with each outfit (after shoes_art, fits2_art)
    import shells_art; shells_art.apply(OUTROOT + '/BlackMarket_RP')     # the Gameboy's other shells, and what it launches
    import jet_art; jet_art.apply(OUTROOT + '/BlackMarket_RP')       # Axiom's boosters (after its own models)
    import axiom2_art; axiom2_art.apply(OUTROOT + '/BlackMarket_RP')       # (6.3) its rust, netherite's eyes, the drill
    import mega_art; mega_art.apply(OUTROOT + '/BlackMarket_RP')       # (6.4) Mega Axiom, in every plating he has
    import axiom3_art; axiom3_art.apply(OUTROOT + '/BlackMarket_RP')       # (6.9) his dread coat, the Vorn's, and the shield
    import cards_art; cards_art.apply(OUTROOT + '/BlackMarket_RP')   # a hand of cards for game night
    import steve_art; steve_art.armor(OUTROOT + '/BlackMarket_RP')     # (5.8: the armor he can be given, on him)
    import men_shoes_art; men_shoes_art.apply(OUTROOT + '/BlackMarket_RP')     # (5.6: Emerson's, Axel's and Aristocratus's)
    import gemini43; gemini43.apply(OUTROOT + '/BlackMarket_RP')     # 4.4: what was only ever drawn into the jar (4.0 - 4.3o)
    pajama_art.dennis(OUTROOT + '/BlackMarket_RP/assets/bm/'); pajama_art.democratus(OUTROOT + '/BlackMarket_RP/assets/bm/')     # (8.0g: re-apply after gemini43 unpacks relax_dm_head* so Democratus keeps his hair!)
    import vivi_art; vivi_art.things(OUTROOT + '/BlackMarket_RP')       # (6.5) Vivienne's safe, and her coin
    import touchup; print(touchup.apply(OUTROOT + '/BlackMarket_RP'))     # (7.1) the Chef's hairline, the Statue's ghost
    import minecrafty; print(minecrafty.apply(OUTROOT + '/BlackMarket_RP'))     # (7.1) the blocky ones, and one size of pixel to everybody
    import axiom4_art; axiom4_art.apply(OUTROOT + '/BlackMarket_RP')       # (8.0) the Wraithfire Engine, its beam and its cracks
    import shadow_art; shadow_art.apply(OUTROOT + '/BlackMarket_RP', os.path.dirname(os.path.abspath(__file__)) + '/mod/src/main/resources/assets/bmcompanion')     # (6.5) Dread Shadows: after everybody else's models, since it takes their shapes
    import ferro2_art; ferro2_art.apply(OUTROOT + '/BlackMarket_RP')                                              # (7.6: what the Ferro makes; after the Shadow's, whose parts some of it is)
    import elite_art; elite_art.apply(OUTROOT + '/BlackMarket_RP', os.path.dirname(os.path.abspath(__file__)) + '/mod/src/main/resources')     # (6.8) the Elite Vorn
    import cakes_art; cakes_art.apply(OUTROOT + '/BlackMarket_RP')     # (6.9) the Cake's costumes
    import ward_art; ward_art.apply(OUTROOT + '/BlackMarket_RP')       # (8.0j) Zorp's Vorn Signal Jammer
    import worldsend_art; worldsend_art.apply(OUTROOT + '/BlackMarket_RP')  # (8.1a) World's End + session art assets
    import item_tidy; item_tidy.apply(OUTROOT + '/BlackMarket_RP')
    # 2.98: a recoloured copy of an animated texture (a cosmetic _cN, a shiny) is an animated strip too - it takes its source's .mcmeta
    import glob, re as _re, shutil
    _rp = OUTROOT + '/BlackMarket_RP'
    for _m in glob.glob(_rp + '/assets/*/textures/**/*.png.mcmeta', recursive=True):
        _base = _m[:-len('.png.mcmeta')]
        for _cp in glob.glob(_base + '_*.png'):
            if _re.fullmatch(r'_(c\d+|shiny\w*|sh\w*)', _cp[len(_base):-4]) and not os.path.exists(_cp + '.mcmeta'):
                shutil.copy(_m, _cp + '.mcmeta')
    s.save('/home/claude/bm_build/preview/rp_sheet.png')
    open(_done, 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(_done[:-5]))))
