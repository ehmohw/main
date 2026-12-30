"""6.2: THE GAMEBOY'S OTHER SHELLS, and WHAT COMES OUT OF ITS SCREEN. The owner asked for "some alternate wardrobe skins based off of other classic systems", and that it "should launch the classic characters out of screen with cool effects and particles, not just morph into them". Nine
shells of our own (the shapes that game systems came in, in colors and details of ours, and no maker's mark on any), each a body, a back, hands and boots: gy_<part>[_x<face>]_s<shell>. And eight small things in pixels, all ours: gyl_<name> (life/Pocket launches them).
apply(rp) after gameboy_art's been written (gen_rp), or on its own: python3 shells_art.py"""
import json, math, os, sys
from PIL import Image
from fol5_kit import Rig, mix, put
import gameboy_art as Y

FACE = {'x': (-4.0, 4.0), 'y': (11.1, 17.9)}
def screen(B, x0, y0, x1, y1, z, part='body'): B(part, (x0, y0, z - .12), (x1, y1, z), 'FACE', faces=('north',), uv={'north': [0, 0, 8, 6.8]}, light=4)
def disc(B, p, x, y, z0, z1, r, t, n=3):
    for i in range(n): B(p, (x - r, y - r * .42, z0), (x + r, y + r * .42, z1), t, rot=('z', -45 + 45 * i, (x, y, z0)))
    B(p, (x - r * .42, y - r, z0), (x + r * .42, y + r, z1), t)
def cross(B, x, y, z, s=1.5, t='pad'): B('body', (x - .5, y - s, z - .45), (x + .5, y + s, z + .3), t); B('body', (x - s, y - .5, z - .45), (x + s, y + .5, z + .3), t)


def slab_pad(B):
    """a flat game pad on its edge: a plain two-tone slab, a dark tray, two round buttons, a cord looped on its back"""
    B('body', (-7.4, 5.4, -1.4), (7.4, 14.6, 1.6), 'case', shift=False); B('body', (-7.2, 14.4, -1.2), (7.2, 15.0, 1.4), 'case2'); B('body', (-7.0, 6.2, -1.6), (7.0, 13.8, -1.35), 'pad'); B('body', (-6.7, 6.5, -1.68), (6.7, 7.0, -1.5), 'edge'); B('body', (-6.7, 13.0, -1.68), (6.7, 13.5, -1.5), 'edge')
    B('body', (-3.6, 7.2, -1.85), (3.6, 13.0, -1.55), 'case2'); screen(B, -3.3, 7.4, 3.3, 12.8, -1.88); cross(B, 5.3, 10, -1.75, 1.4, 'case2'); [disc(B, 'body', x, y, -2.2, -1.5, .85, 'btn') for x, y in ((-4.7, 9.2), (-6.0, 10.9))]
    for i in range(3): B('cart', (-2.6 + i * .3, 7.6 + i * 1.6, 1.6), (2.6 - i * .3, 8.4 + i * 1.6, 2.4), 'line')
    B('cart', (-.5, 7.4, 1.7), (.5, 16.6, 2.5), 'line'); B('cart', (-1.0, 16.2, 1.4), (1.0, 18.0, 2.8), 'edge')
def bone_pad(B):
    """a pad with a round end for each hand, four bright buttons, and a shoulder to it"""
    B('body', (-4.6, 6.6, -1.3), (4.6, 13.6, 1.5), 'case', shift=False)
    for m in (-1, 1): disc(B, 'body', m * 4.9, 10.1, -1.4, 1.6, 4.1, 'case'); B('body', (min(m * 2.6, m * 7.4), 13.4, -.6), (max(m * 2.6, m * 7.4), 14.7, 1.0), 'case2')
    B('body', (-3.4, 7.4, -1.6), (3.4, 13.0, -1.25), 'edge'); screen(B, -3.1, 7.6, 3.1, 12.8, -1.62); disc(B, 'body', 5.6, 10.1, -1.7, -1.3, 2.3, 'case2'); cross(B, 5.6, 10.1, -1.8, 1.5)
    for x, y, t in ((-5.6, 11.7, 'a2'), (-5.6, 8.5, 'a3'), (-7.2, 10.1, 'a4'), (-4.0, 10.1, 'a1')): disc(B, 'body', x, y, -2.1, -1.35, .75, t)
    B('cart', (-3.4, 7.0, 1.5), (3.4, 12.6, 2.4), 'case2'); B('cart', (-2.6, 8.0, 2.3), (2.6, 11.6, 2.6), 'label', full=True)
def cube(B):
    """a little cube with a handle on its back and a lid on top that turns"""
    B('body', (-5.4, 4.6, -4.4), (5.4, 15.4, 4.6), 'case', shift=False); B('body', (-5.6, 5.2, -4.6), (5.6, 6.0, 4.8), 'case2'); B('body', (-4.6, 7.2, -4.7), (4.6, 14.6, -4.35), 'edge'); screen(B, -4.2, 7.6, 4.2, 14.2, -4.72)
    for i in range(3): B('body', (-3.6, 15.3, -3.6), (3.6, 16.2, 3.6), 'case2', rot=('y', -45 + 45 * i, (0, 15.4, 0)))
    for i in range(3): B('body', (-1.7, 16.1, -1.7), (1.7, 16.5, 1.7), 'edge', rot=('y', -45 + 45 * i, (0, 16.2, 0)))
    for x in (-3.0, -1.0, 1.0, 3.0): B('body', (x - .65, 5.0, -4.85), (x + .65, 6.3, -4.5), 'pad')
    for m in (-1, 1): B('cart', (m * 4.0 - .7, 12.6, 4.5), (m * 4.0 + .7, 14.0, 7.6), 'edge'); [B('body', (min(m * 5.35, m * 5.6), 8.0 + i * 1.5, -2.6), (max(m * 5.35, m * 5.6), 8.7 + i * 1.5, 2.8), 'pad') for i in range(4)]
    B('cart', (-4.7, 12.6, 7.2), (4.7, 14.0, 8.4), 'edge')
def twin(B):
    """two screens and a hinge: it looks out of the top one"""
    B('body', (-5.6, 11.8, -.2), (5.6, 20.0, 1.6), 'case', shift=False); B('body', (-4.6, 12.6, -.45), (4.6, 19.4, -.15), 'edge'); screen(B, -4.2, 12.8, 4.2, 19.2, -.47); B('body', (-5.4, 10.9, -.7), (5.4, 12.1, 1.3), 'case2'); B('body', (-1.6, 10.8, -.9), (1.6, 12.2, 1.5), 'edge')
    B('body', (-5.6, 4.6, -1.9), (5.6, 11.4, .2), 'case', shift=False); B('body', (-3.0, 5.4, -2.15), (3.0, 10.4, -1.85), 'edge'); B('body', (-2.7, 5.7, -2.22), (2.7, 10.1, -2.1), 'g2', light=6); B('body', (-1.2, 8.8, -2.3), (1.0, 9.2, -2.18), 'g0'); B('body', (-1.8, 7.2, -2.3), (.4, 7.6, -2.18), 'g0')
    cross(B, 4.3, 8.4, -2.0, 1.0); [disc(B, 'body', x, y, -2.3, -1.85, .5, 'btn') for x, y in ((-4.3, 9.4), (-4.3, 7.4), (-5.1, 8.4), (-3.5, 8.4))]; B('cart', (4.6, 5.4, .4), (5.3, 12.4, 1.1), 'w'); B('cart', (4.7, 4.6, .5), (5.2, 5.5, 1.0), 'btn'); B('cart', (-3.2, 13.2, 1.5), (3.2, 18.6, 2.0), 'case2')
def mini(B):
    """hardly bigger than its own screen: a bar of metal with a bright plate on the front"""
    B('body', (-6.2, 6.4, -1.0), (6.2, 13.0, 1.2), 'edge', shift=False); B('body', (-6.0, 6.7, -1.35), (6.0, 12.7, -.95), 'case', shift=False); B('body', (-3.6, 7.2, -1.5), (3.6, 12.4, -1.3), 'pad'); screen(B, -3.3, 7.4, 3.3, 12.2, -1.52)
    cross(B, 4.8, 10, -1.4, .95, 'edge'); [disc(B, 'body', x, y, -1.75, -1.3, .55, 'w') for x, y in ((-4.4, 9.4), (-5.4, 10.6))]; [B('body', (-1.4 + i * 1.1, 6.3, -1.5), (-.8 + i * 1.1, 6.75, -1.2), 'a4', light=9) for i in range(3)]; B('cart', (-3.4, 7.4, 1.1), (3.4, 12.0, 1.7), 'case2')
def flip(B):
    """one that folds: its lid's up, with the face in it, and the keys are in its lap (6.2: the lid stands on the hinge now, and the hinge on the lap)"""
    B('body', (-5.0, 7.6, .2), (5.0, 17.8, 2.0), 'case', shift=False); B('body', (-4.3, 9.0, -.1), (4.3, 17.2, .25), 'pad'); screen(B, -4.0, 9.6, 4.0, 16.4, -.12)
    B('body', (-4.9, 6.0, -.4), (4.9, 8.0, 2.2), 'edge'); [B('body', (min(m * 3.2, m * 5.15), 5.8, -.6), (max(m * 3.2, m * 5.15), 8.2, 2.4), 'case2') for m in (-1, 1)]
    B('body', (-5.0, 4.4, -5.2), (5.0, 6.6, 1.8), 'case', shift=False); B('body', (-4.5, 6.5, -4.9), (4.5, 6.75, -.6), 'case2'); B('body', (1.6, 6.7, -3.3), (4.2, 7.15, -2.4), 'pad'); B('body', (2.45, 6.7, -4.2), (3.35, 7.15, -1.5), 'pad')
    for x, z in ((-3.6, -2.2), (-2.0, -3.4)): B('body', (x - .7, 6.7, z - .7), (x + .7, 7.25, z + .7), 'btn')
    B('cart', (-3.6, 9.6, 1.9), (3.6, 16.6, 2.4), 'case2'); B('cart', (-1.6, 11.4, 2.3), (1.6, 14.6, 2.6), 'label', full=True)
def tablet(B):
    """a wide pane with a grip that clips on at each end, one of each color, and a leg to prop it up behind"""
    B('body', (-5.6, 5.6, -.9), (5.6, 14.6, 1.1), 'pad', shift=False); B('body', (-5.3, 6.0, -1.05), (5.3, 14.2, -.85), 'edge'); screen(B, -4.6, 6.2, 4.6, 14.0, -1.08)
    for m, t, u in ((1, 'a4', 'a2'), (-1, 'a1', 'a3')):
        q = lambda a, b, y0, y1, z0, z1, k: B('body', (min(m * a, m * b), y0, z0), (max(m * a, m * b), y1, z1), k); q(5.6, 7.9, 5.4, 14.8, -1.1, 1.3, t); q(7.8, 8.6, 6.4, 13.8, -.9, 1.1, t); q(5.7, 7.7, 14.6, 15.3, -.6, .9, 'edge'); q(5.5, 5.8, 5.8, 14.4, -1.15, 1.35, 'line')
        y = 12.0 if m > 0 else 8.4; disc(B, 'body', m * 6.9, y, -1.9, -1.0, .95, 'line'); disc(B, 'body', m * 6.9, y, -2.3, -1.8, .7, 'case'); y2 = 8.6 if m > 0 else 11.9; [B('body', (m * 6.9 + dx - .35, y2 + dy - .35, -1.5), (m * 6.9 + dx + .35, y2 + dy + .35, -1.0), u) for dx, dy in ((0, .9), (0, -.9), (.9, 0), (-.9, 0))]
    B('cart', (-2.4, 5.8, 1.0), (2.4, 11.4, 1.5), 'case2'); B('cart', (-2.0, 4.6, 1.6), (2.0, 10.8, 2.0), 'case', rot=('x', -22.5, (0, 10.8, 1.6)))
def wand(B):
    """a remote to wave about: a tall narrow bar, its face up top, one big round key, a row of lights, and a strap off the end"""
    B('body', (-3.4, 4.6, -1.7), (3.4, 20.0, 1.9), 'case', shift=False); B('body', (-3.1, 19.8, -1.4), (3.1, 20.5, 1.6), 'case2'); B('body', (-2.4, 20.3, -.8), (2.4, 20.8, 1.0), 'pad'); B('body', (-3.1, 13.6, -1.9), (3.1, 19.4, -1.6), 'edge'); screen(B, -2.9, 13.9, 2.9, 19.1, -1.92)
    disc(B, 'body', 0, 11.6, -2.3, -1.6, 1.35, 'btn'); cross(B, 0, 8.6, -1.85, 1.15, 'pad'); [B('body', (-1.95 + i * 1.1, 5.4, -1.9), (-1.35 + i * 1.1, 6.0, -1.6), 'a4' if i else 'a2', light=12) for i in range(4)]
    B('cart', (-2.4, 6.0, 1.8), (2.4, 12.4, 2.3), 'case2'); B('cart', (-1.2, 12.6, 1.8), (1.2, 14.6, 3.0), 'edge')
    for i, (x, y) in enumerate(((3.4, 4.8), (4.2, 3.9), (4.7, 2.9), (4.5, 1.9))): B('cart', (x - .35, y - .6, .4), (x + .35, y + .6, 1.1), 'line')
def wide(B):
    """longer than it's tall, see-through, a swell to each end for your hands"""
    B('body', (-6.2, 6.0, -1.3), (6.2, 14.0, 1.4), 'case', shift=False); [disc(B, 'body', m * 6.0, 9.8, -1.1, 1.5, 3.4, 'case') for m in (-1, 1)]; B('body', (-4.2, 6.9, -1.6), (4.2, 13.4, -1.25), 'pad'); screen(B, -3.9, 7.1, 3.9, 13.2, -1.62)
    cross(B, 6.6, 10.6, -1.5, 1.2, 'edge'); [disc(B, 'body', x, y, -1.95, -1.25, .7, 'btn') for x, y in ((-5.8, 9.6), (-7.3, 10.8))]; [B('body', (min(m * 3.6, m * 6.6), 13.6, -.8), (max(m * 3.6, m * 6.6), 14.9, 1.0), 'edge') for m in (-1, 1)]
    [B('body', (4.9 + i * .7, 7.0, -1.45), (5.25 + i * .7, 8.4, -1.15), 'line') for i in range(3)]; B('cart', (-3.6, 11.0, 1.2), (3.6, 15.4, 2.4), 'cart'); B('cart', (-2.8, 11.8, 2.3), (2.8, 14.6, 2.6), 'label', full=True)


#       name        shape     how far out its hands are, and its colors
SHELLS = {
    'slab': (slab_pad, 2.6, dict(case='#d8cfc0', case2='#b4a998', edge='#8a5a3c', bez='#2c2430', btn='#e07a2a', pad='#38303c', glove='#fff4e2', boot='#e07a2a', cart='#38303c', label='#e07a2a', g=('#2a1408', '#7a3a10', '#f0a040', '#ffd890'))),
    'bone': (bone_pad, 4.0, dict(case='#e4e6ee', case2='#b8bcd0', edge='#7a80a0', bez='#343a58', btn='#5a8ae0', pad='#3a4060', glove='#ffffff', boot='#5a68b0', cart='#8a90b0', label='#ffd86a', a1='#ff7a9a', a2='#ffd04a', a3='#5ad0a0', a4='#6aa8ff', g=('#101838', '#30508a', '#7ab8f0', '#d0ecff'))),
    'cube': (cube, .7, dict(case='#2f7a78', case2='#22585c', edge='#c8b070', bez='#0e2a30', btn='#ffb04a', pad='#123a40', glove='#fff8e8', boot='#c8763a', cart='#22585c', label='#c8b070', g=('#04201c', '#0c5a48', '#4ae0a8', '#c8ffe8'))),
    'twin': (twin, .9, dict(case='#f0a8b8', case2='#d07a92', edge='#8a4a66', bez='#3a1c30', btn='#ffffff', pad='#6a3450', glove='#fff4f6', boot='#8a4a66', cart='#d07a92', label='#ffffff', g=('#2a0c24', '#8a3468', '#f49ac0', '#ffe0ec'))),
    'mini': (mini, 1.4, dict(case='#3ac07a', case2='#2a8a58', edge='#c4ccd4', bez='#1a3026', btn='#ffffff', pad='#16281f', glove='#f4fff8', boot='#4a5660', cart='#8a949e', label='#3ac07a', g=('#0a2414', '#1c6a3a', '#7ae0a0', '#dcffe8'))),
    'flip': (flip, .4, dict(case='#e8a03a', case2='#c07a1e', edge='#6a4a2a', bez='#33210e', btn='#fff0d0', pad='#4a3418', glove='#fff8ec', boot='#6a4a2a', cart='#c07a1e', label='#fff0d0', g=('#2c1a04', '#8a5a14', '#ffc860', '#fff2c8'))),
    'wide': (wide, 3.2, dict(case='#7ad0e8', case2='#4a9cc0', edge='#3a5a8a', bez='#142a44', btn='#ff8a6a', pad='#1c3858', glove='#f4fcff', boot='#ff8a6a', cart='#4a9cc0', label='#ffe0a0', g=('#08203a', '#205a8a', '#8adcf4', '#e4faff'))),
    'tablet': (tablet, 3.6, dict(case='#5a5470', case2='#443f58', edge='#7a7394', bez='#1a1624', btn='#ffb84a', pad='#262030', glove='#fbf6ff', boot='#262030', cart='#443f58', label='#ffb84a', a1='#9a6af0', a2='#ffe08a', a3='#c8f0a0', a4='#ff9a3a', g=('#140c28', '#4a2a86', '#b08af4', '#f0e4ff'))),
    'wand': (wand, -1.4, dict(case='#f6efe0', case2='#dccfb4', edge='#c4b190', bez='#2e2a3a', btn='#7a5ae0', pad='#5a4a7a', glove='#ffffff', boot='#7a5ae0', cart='#dccfb4', label='#7a5ae0', a2='#ffb84a', a4='#8a6af0', g=('#1a1238', '#4a3a9a', '#a89af4', '#ece6ff')))}

# ---- what comes out of the screen: ours, a dot at a time
SPRITES = {
    # a small explorer in a big yellow hat, at the top of a jump, scarf flying
    'hero': (['....yyyyy.....', '...yyyyyyy....', '.yyyyyyyyyyy..', '...ssksks.....', '...ssssss.....', 'rrrrrrrr...ss.', 'r.rttttttttss.', '..stttttt.....', '..s.tttttt....', '....pppppp....', '...ppp..ppp...', '..bbb....pbb..', '..bb......bb..'], dict(y='#ffcf3a', s='#c98a5c', k='#2a1a14', r='#ff5a7a', t='#2fb8a0', p='#5a4ab0', b='#6a3a20')),
    'sword': (['...........ww', '..........wcw', '.........wccw', '........wcccw', '.......wcccw.', '......wcccw..', '.g...wcccw...', '.gg.wcccw....', '..ggcccw.....', '...ggcw......', '..hhggg......', '.hhh..gg.....', 'vhh...........'[:13]], dict(w='#ffffff', c='#8ac8ff', g='#f0b83a', h='#7a4ab0', v='#ff5a8a')),
    # a mushroom: a tall teal bell with gold rings on it, and dozing
    'mush': (['.....tt.....', '....tttt....', '...tggggt...', '..tttttttt..', '..tttttttt..', '.tggggggggt.', '.tttttttttt.', 'tttttttttttt', '.dddddddddd.', '...cccccc...', '...ckcckc...', '...cccccc...', '...ccppcc...', '....cccc....'], dict(t='#2a9aa8', g='#ffd45a', d='#1a5c6c', c='#ffe8cc', k='#5a3a4a', p='#ff9aa8')),
    # a beach ball of a thing, in slices, with a star on it
    'ball': (['...ooovvv...', '..oooovvvv..', '.ooooovvvvv.', 'ooooowwvvvvv', 'ooooowwvvvvv', 'nnwwwwwwwwyy', 'nnnwwwwwwyyy', 'nnnnwwwwyyyy', 'nnnwwyywwyyy', '.nnnnnyyyyy.', '..nnnnyyyy..', '...nnnyyy...'], dict(o='#ff8a3a', v='#8a5ae0', w='#ffffff', n='#3ac8a0', y='#ffd84a')),
    'crab': (['.v........v.', 'vv..v..v..vv', 'v...v..v...v', 'vv.vvvvvv.vv', '.vvvvvvvvvv.', '..vkkvvkkv..', '..vvvvvvvv..', '.vvvkkkkvvv.', 'v.v.v..v.v.v', 'v...v..v...v'], dict(v='#b07aff', k='#1c1028')),
    'dart': (['.......cc....', '......cccc...', '....wwwwwcc..', 'oywwwwbbwwwcc', 'oyywwwbbwwwwc', 'oywwwwwwwwwcc', '....wwwwwcc..', '......cccc...', '.......cc....'], dict(c='#4ac8f0', w='#f4f8ff', b='#28386a', o='#ff7a2a', y='#ffe05a')),
    'gem': (['....wccc....', '...wcccca...', '..wccccaaa..', '.wwccccaaaa.', 'ccccccaaaaaa', '.cccccaaaaa.', '..ccccaaaa..', '...cccaaa...', '....ccaa....', '.....ca.....'], dict(w='#ffffff', c='#6affb8', a='#20b078')),
    'bolt': (['......yyyy', '.....yyyy.', '....yyyy..', '...yyyyyyy', '..wyyyyyy.', '.....yyy..', '....yyy...', '...yy.....', '..yy......', '.y........'], dict(y='#ffe84a', w='#ffffff'))}


def apply(rp):
    A = os.path.join(rp, 'assets/bm/'); n = 0
    def write(name, tx, els, disp=None):
        json.dump({'textures': {**tx, 'particle': next(iter(tx.values()))}, 'elements': els, 'display': disp or {'fixed': {'scale': [1, 1, 1]}}}, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, open(A + f'items/{name}.json', 'w'))
    src = json.load(open(A + 'models/item/gy_body.json')).get('display')
    for s, (shape, out, col) in SHELLS.items():
        R = Rig(f'gy{s}_', .92, Y.PIVOT, Y.PARENT, Y.FACES, face_part='body'); B = R.box
        for k, v in Y.texs(dict(Y.C, **col)).items(): R.tex(k, v)
        shape(B)
        for p, m in (('armr', 1), ('arml', -1)):                                     # (its own hands, as far out as it's wide)
            x = m * (5.0 + out); a, b = sorted((x, x + 1.3 * m)); B(p, (a, 6.9, -.6), (b, 11.0, .6), 'line'); c = x + .65 * m; B(p, (c - 1.5, 4.4, -1.4), (c + 1.5, 7.0, 1.4), 'glove'); B(p, (c - 1.2, 4.1, -1.1), (c + 1.2, 4.5, 1.1), 'glove'); B(p, (c - 1.65, 6.7, -1.55), (c + 1.65, 7.4, 1.55), 'btn')
        for p, m in (('legr', 1), ('legl', -1)): x = 2.4 * m; B(p, (x - .7, 1.6, -.7), (x + .7, 4.9, .7), 'line'); B(p, (x - 1.7, 0, -2.8), (x + 1.7, 1.5, 1.6), 'boot'); B(p, (x - 1.4, 1.3, -1.8), (x + 1.4, 2.4, 1.3), 'boot'); B(p, (x - 1.75, 0, -2.9), (x + 1.75, .4, 1.7), 'edge')
        M = R.models(); used = {t.split('/')[-1] for tx, _ in M.values() for t in tx.values()}
        for k, im in R.textures().items():
            if k in used: im.save(A + f'textures/block/{k}.png')
        for k, (tx, els) in M.items(): write('gy_' + k[len(R.PREFIX):] + '_s' + s, tx, els, src); n += 1
    for name, (rows, cols) in SPRITES.items():
        W = max(map(len, rows)); H = len(rows); im = Image.new('RGBA', (16, 16)); els = []; k = 16 / max(W, H)
        for y, r in enumerate(rows):
            x = 0; r = r.ljust(W, '.')
            for i, ch in enumerate(r):
                if ch in cols: im.putpixel((i, y), tuple(int(cols[ch][q:q + 2], 16) for q in (1, 3, 5)) + (255,))
            while x < W:
                e = x + 1
                while e < W and r[e] == r[x]: e += 1
                if r[x] in cols: uv = [x + .1, y + .1, e - .1, y + .9]; els.append({'from': [round((W - e) * k + (16 - W * k) / 2, 3), round((H - y - 1) * k + (16 - H * k) / 2, 3), 7.0], 'to': [round((W - x) * k + (16 - W * k) / 2, 3), round((H - y) * k + (16 - H * k) / 2, 3), 9.0], 'light_emission': 12, 'faces': {f: {'uv': uv, 'texture': '#a'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
                x = e
        im.save(A + f'textures/block/gyl_{name}.png'); write(f'gyl_{name}', {'a': f'bm:block/gyl_{name}'}, els); n += 1
    print('shells_art:', n, 'models')


if __name__ == '__main__': apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'))
