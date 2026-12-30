"""MATCHING (the owner: "I like the matching cosmetic idea. Have it so it can be equipped from the rat pack without needing to override the player's armor slots"): a little something of each follower's, for you to wear once you're Kindred.
Drawn on the player's own head, back, neck by the mod (client wear/MatchLayer; server life/Match), never in an armor slot. Each is a few boxes, in the pixels of the part it's worn on:
  x to the wearer's right, y up, z toward its back (its face is -z). The head is x -4..4, y 0..8, z -4..4; the body is x -4..4, y -12..0, z -2..2, its neck at 0.
apply(root) is run by gen_rp; on its own (python3 match_art.py) it puts them in the pack already built. The list of who has what, and where it's worn, goes to mod_data/match.json."""
import json, math, os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
PAL = dict(pink='#d64fae', rose='#a83388', cyan='#6fd0ea', sea='#3f86c8', steel='#9aa4ae', iron='#6c757f', blue='#3f7fd6', purp='#5a2e9a', dusk='#3b1d6b', gold='#f2c23e', amber='#c98a20', bolt='#ffe23a', green='#3aa84a', leaf='#256e35',
           teal='#2f7f78', deep='#1f5650', gem='#a04be0', bone='#e8dcc0', horn='#b9a27c', ash='#4a4a50', coal='#24242a', red='#c8323a', fire='#ff8a2a', white='#f4f2ec', cloud='#d8d6cf', tan='#cfa56f', brown='#8a6238', shark='#7f95a6',
           quill='#f6f6f6', ink='#17171b', halo='#ffe89a', blood='#8e1220', neon='#ff4fc8', mint='#54e0c8', dia='#7fe6ee', lime='#5cf05a', aqua='#a8e6df', blush='#f6b8d8', sky='#5a9ae8', lens='#dff4ff')
KEYS = list(PAL)


def sheet():
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    for n, k in enumerate(KEYS):
        c = tuple(int(PAL[k][i:i + 2], 16) for i in (1, 3, 5)); x, y = n % 8 * 4, n // 8 * 4
        for i in range(4):
            for j in range(4):
                d = (12 if j == 0 else 0) + (-14 if j == 3 else 0) + ((i * 7 + j * 5 + n) % 4 - 1) * 5; im.putpixel((x + i, y + j), tuple(max(0, min(255, v + d)) for v in c) + (255,))
    return im


def B(a, b, k, rot=None):
    """a box from a to b; rot = (axis, angle, origin)"""
    n = KEYS.index(k); u, v = n % 8 * 2, n // 8 * 2
    lo, hi = [min(p, q) + 8 for p, q in zip(a, b)], [max(p, q) + 8 for p, q in zip(a, b)]
    e = {'from': [round(x, 3) for x in lo], 'to': [round(x, 3) for x in hi], 'faces': {f: {'uv': [u, v, u + 2, v + 2], 'texture': '#c'} for f in ('up', 'down', 'north', 'south', 'east', 'west')}}
    if rot: e['rotation'] = {'axis': rot[0], 'angle': rot[1], 'origin': [round(x + 8, 3) for x in rot[2]]}
    return e


def both(f): return f(1) + f(-1)
def band(y0, y1, k, r=4.45): return [B((-r, y0, -r), (r, y1, -r + .6), k), B((-r, y0, r - .6), (r, y1, r), k), B((-r, y0, -r + .6), (-r + .6, y1, r - .6), k), B((r - .6, y0, -r + .6), (r, y1, r - .6), k)]
def hat(brim, crown, ribbon, h, w=3.4, y=7.6, r=5.4): return [B((-r, y, -r), (r, y + .9, r), brim), B((-w, y + .9, -w), (w, y + h, w), crown), B((-w - .15, y + .9, -w - .15), (w + .15, y + 2.3, w + .15), ribbon)]
def ears(k, inner, h, w, x=2.7, lean=16): return both(lambda s: [B((s * (x - w), 7.6, -.8), (s * (x + w), 7.6 + h * .6, .8), k, ('z', -s * lean, (s * x, 7.6, 0))), B((s * (x - w * .6), 7.6 + h * .6, -.7), (s * (x + w * .6), 7.6 + h, .7), k, ('z', -s * lean, (s * x, 7.6, 0))), B((s * (x - w * .55), 7.9, -1.0), (s * (x + w * .55), 7.6 + h * .62, -.7), inner, ('z', -s * lean, (s * x, 7.6, 0)))])
def horns(k, tip, out, up): return both(lambda s: [B((s * 3.8, 5.6, -1), (s * (3.8 + out), 7.6, 1), k), B((s * (2.2 + out), 7.2, -.8), (s * (3.8 + out), 7.2 + up * .6, .8), k), B((s * (2.6 + out), 7.2 + up * .6, -.55), (s * (3.6 + out), 7.2 + up, .55), tip)])


# key: (name, where, the boxes)
SETS = {
    'emma': ('Big Bow', 'head', both(lambda s: [B((s * .6, 8.2, .3), (s * 5.2, 11.4, 1.9), 'pink', ('z', s * 16, (s * .6, 9.4, 0))), B((s * 1.6, 9.0, .0), (s * 4.2, 10.6, .4), 'rose', ('z', s * 16, (s * .6, 9.4, 0))), B((s * .5, 7.4, .6), (s * 2.2, 8.8, 1.6), 'rose', ('z', -s * 24, (s * .6, 8.6, 0)))]) + [B((-.9, 8.4, -.2), (.9, 10.4, 2.3), 'rose')]),
    'celi': ('Reef Fins', 'head', both(lambda s: [B((s * 4.0, 2.6, -.6), (s * 5.0, 6.0, .8), 'sea'), B((s * 4.8, 3.0, .2), (s * 7.6, 3.7, .6), 'cyan', ('z', s * 8, (s * 4.8, 3.3, 0))), B((s * 4.8, 4.2, .2), (s * 8.4, 4.9, .6), 'cyan', ('z', s * 20, (s * 4.8, 4.5, 0))), B((s * 4.8, 5.4, .2), (s * 7.6, 6.1, .6), 'cyan', ('z', s * 34, (s * 4.8, 5.7, 0)))])),
    'leo': ("Guard's Plume", 'head', band(5.6, 7.2, 'steel') + [B((-.9, 7.2, -4.6), (.9, 8.8, 4.6), 'iron'), B((-.7, 8.8, -4.2), (.7, 11.0, 5.0), 'blue'), B((-.7, 6.6, 4.6), (.7, 10.2, 6.0), 'blue')]),
    'cecil': ('Crooked Hat', 'head', [B((-6.2, 7.4, -6.2), (6.2, 8.2, 6.2), 'purp'), B((-3.8, 8.2, -3.8), (3.8, 11.0, 3.8), 'dusk'), B((-3.95, 8.2, -3.95), (3.95, 9.2, 3.95), 'gold'), B((-2.7, 10.8, -2.4), (2.7, 13.4, 2.8), 'purp', ('z', -10, (0, 10.8, 0))), B((-1.4, 13.0, -1.0), (1.8, 15.4, 1.9), 'dusk', ('z', -24, (0, 13, 0))), B((-.9, 8.5, -4.2), (.9, 10.3, -3.8), 'bolt')]),
    'kw': ('Live Wires', 'head', both(lambda s: [B((s * 2.0, 7.8, -.5), (s * 3.0, 10.6, .5), 'bolt', ('z', -s * 24, (s * 2.5, 7.8, 0))), B((s * 2.2, 10.0, -.5), (s * 5.0, 10.9, .5), 'bolt'), B((s * 4.3, 10.6, -.5), (s * 5.2, 13.8, .5), 'bolt', ('z', -s * 16, (s * 4.7, 10.6, 0))), B((s * 1.7, 7.4, -.9), (s * 3.3, 8.4, .9), 'green')])),
    'demo': ("Farmer's Scarf", 'neck', [B((-4.4, -2.2, -2.9), (4.4, .5, 2.9), 'purp'), B((-4.6, -1.3, -3.1), (4.6, -.5, 3.1), 'dusk'), B((1.2, -7.2, -3.3), (3.2, -1.6, -2.6), 'purp'), B((1.2, -7.6, -3.3), (3.2, -7.0, -2.6), 'gold')]),
    'apo': ('Cobra Crest', 'head', [B((-.8, 7.8, z), (.8, 7.8 + h, z + 1.6), 'green' if i % 2 else 'leaf', ('x', 14, (0, 7.8, z))) for i, (z, h) in enumerate(((-3.8, 2.4), (-1.9, 3.8), (0, 4.6), (1.9, 3.6)))] + [B((-.8, 6.0, 4.0), (.8, 7.8, 6.4), 'leaf'), B((-.6, 6.6, -4.7), (.6, 7.8, -4.0), 'red')]),
    'tul': ('Ghostly Topper', 'head', hat('teal', 'teal', 'deep', 6.4) + [B((2.2, 9.0, -3.8), (3.2, 12.4, -3.4), 'aqua')]),
    'omega': ("The Dead King's Crown", 'head', band(6.8, 8.4, 'gold') + [B((x - .7, 8.4, z - .3), (x + .7, 10.2, z + .3), 'gold') for x, z in ((-3.4, -4.1), (3.4, -4.1), (-3.4, 4.1), (3.4, 4.1), (0, 4.1))] + [B((-.8, 8.4, -4.4), (.8, 11.2, -3.8), 'gold'), B((-.7, 7.2, -4.8), (.7, 8.8, -4.3), 'gem')]),
    'fishy': ('Monocle', 'head', [B((.8, 4.9, -4.9), (3.4, 5.4, -4.4), 'gold'), B((.8, 2.4, -4.9), (3.4, 2.9, -4.4), 'gold'), B((.6, 2.7, -4.9), (1.1, 5.1, -4.4), 'gold'), B((3.1, 2.7, -4.9), (3.6, 5.1, -4.4), 'gold'), B((3.5, -.2, -4.8), (3.8, 3.4, -4.5), 'amber'), B((3.5, -.5, -4.8), (4.7, -.2, -4.5), 'amber')]),
    'dennis': ("Miner's Horns", 'head', band(6.2, 8.2, 'iron') + [B((-4.4, 8.0, -4.4), (4.4, 8.9, 4.4), 'ash'), B((-.7, 6.0, -4.9), (.7, 9.2, -4.3), 'gold')] + horns('horn', 'bone', 3.0, 6.2)),
    'pistachio': ('Lidded Topper', 'head', hat('ash', 'ash', 'red', 5.4) + [B((-3.4, 13.0, -3.4), (3.4, 13.8, 3.4), 'coal', ('z', 18, (-3.4, 13, 0))), B((.6, 13.4, -.4), (1.4, 14.6, .4), 'mint', ('z', 18, (-3.4, 13, 0)))]),
    'ashur': ('Ember Band', 'head', band(5.6, 6.9, 'gold') + [B((x - 1, 6.9, z - .9), (x + 1, 6.9 + h, z + .9), 'fire' if i % 2 else 'red', ('z', -x * 5, (x, 6.9, z))) for i, (x, z, h) in enumerate(((-3, -2.6, 3.0), (-1, 0, 5.0), (1, -2.2, 4.4), (3, .4, 3.4), (0, 2.8, 3.8), (-2.8, 2.6, 2.8)))] + [B((-.6, 5.8, -4.8), (.6, 7.0, -4.3), 'red')]),
    'chef': ('Little Toque', 'head', [B((-3.6, 7.6, -3.6), (3.6, 10.0, 3.6), 'white'), B((-4.6, 10.0, -4.6), (4.6, 13.2, 4.6), 'white'), B((-3.7, 7.6, -3.7), (3.7, 8.4, 3.7), 'cloud'), B((-3.8, 13.2, -3.8), (3.8, 14.2, 3.8), 'cloud')]),
    'neighbor': ('Beret and Specs', 'head', [B((-5.0, 7.6, -4.6), (4.6, 9.0, 4.8), 'coal', ('z', 8, (0, 7.6, 0))), B((-3.4, 9.0, -3.2), (3.0, 9.9, 3.4), 'coal', ('z', 8, (0, 7.6, 0))), B((-.4, 9.8, -.4), (.4, 10.9, .4), 'ink')] + both(lambda s: [B((s * .7, 4.7, -4.8), (s * 3.6, 5.2, -4.4), 'ink'), B((s * .7, 2.6, -4.8), (s * 3.6, 3.1, -4.4), 'ink'), B((s * .6, 2.8, -4.8), (s * 1.1, 5.0, -4.4), 'ink'), B((s * 3.2, 2.8, -4.8), (s * 3.7, 5.0, -4.4), 'ink'), B((s * 3.9, 4.2, -4.6), (s * 4.4, 4.7, .5), 'ink')]) + [B((-.7, 4.1, -4.8), (.7, 4.6, -4.4), 'ink')]),
    'ava': ("Ava's Tiara", 'head', [B((-4.4, 6.6, -4.5), (4.4, 7.4, -3.9), 'gold'), B((-4.5, 6.6, -4.4), (-3.9, 7.4, .8), 'gold'), B((3.9, 6.6, -4.4), (4.5, 7.4, .8), 'gold'), B((-.7, 7.4, -4.5), (.7, 10.0, -3.9), 'gold'), B((-.5, 7.9, -4.8), (.5, 9.2, -4.4), 'gem')] + both(lambda s: [B((s * 1.5, 7.4, -4.5), (s * 2.4, 9.0, -3.9), 'gold'), B((s * 3.2, 7.4, -4.5), (s * 3.9, 8.3, -3.9), 'gold')])),
    'pearlq': ('Tide Crown', 'head', band(6.8, 7.9, 'aqua') + [B((x - .6, 7.9, z - .4), (x + .6, 7.9 + h, z + .4), 'teal' if i % 2 else 'mint') for i, (x, z, h) in enumerate(((0, -4.1, 3.2), (-2.2, -4.1, 2.2), (2.2, -4.1, 2.2), (-4.0, -1.4, 1.8), (4.0, -1.4, 1.8), (-2, 4.1, 1.6), (2, 4.1, 1.6)))] + [B((-.6, 7.0, -4.9), (.6, 8.2, -4.4), 'white')]),
    'bloo': ("Bloo's Horns", 'head', horns('bone', 'white', 1.2, 4.6) + [B((-1.6, 7.8, -3.6), (1.6, 9.4, .6), 'sky'), B((-.9, 9.2, -2.6), (.9, 10.6, .2), 'sea')]),
    'bender': ("Bender's Ears", 'head', ears('tan', 'blush', 6.4, 1.7)),
    'bones': ("Bones's Fin", 'back', [B((-.7, -9.0, 2.4), (.7, -1.8, 4.2), 'shark'), B((-.6, -7.6, 4.2), (.6, -2.6, 5.8), 'shark'), B((-.5, -5.6, 5.8), (.5, -2.4, 7.4), 'shark'), B((-.4, -4.0, 7.4), (.4, -2.2, 8.6), 'cloud')]),
    'capshun': ("The Narrator's Quill", 'head', [B((4.1, 4.4, -3.0), (4.7, 5.0, 2.0), 'ink', ('x', -24, (4.4, 4.7, -3))), B((3.9, 4.2, 1.0), (4.9, 5.6, 5.2), 'quill', ('x', -24, (4.4, 4.7, -3))), B((4.0, 5.2, 2.0), (4.8, 6.2, 6.6), 'cloud', ('x', -24, (4.4, 4.7, -3)))]),
    'kettle': ('Scribble Hair', 'head', [B((x - .25, 7.8, z - .25), (x + .25, 7.8 + h, z + .25), 'ink', ('z', a, (x, 7.8, z))) for x, z, h, a in ((-3, 0, 4.4, 34), (-1.6, -1, 5.4, 18), (0, .4, 5.8, 2), (1.6, -.6, 5.2, -16), (3, .2, 4.6, -32), (.8, 2.4, 4.0, -8), (-1, 2.2, 3.6, 12))]),
    'henry': ("Henry's Ears", 'head', ears('coal', 'ash', 3.6, 1.5)),
    'nia': ("Nia's Tail", 'back', [B((-.7, -11.6, 2.0), (.7, -10.2, 6.0), 'tan'), B((-.7, -10.6, 5.2), (.7, -5.4, 6.6), 'coal'), B((-.7, -5.6, 5.6), (.7, -2.8, 7.0), 'tan'), B((-.7, -3.0, 6.2), (.7, -1.4, 7.6), 'white')]),
    'lightbringer': ('Small Halo', 'head', [B((-4, 11.0, -4), (4, 11.8, -3), 'halo'), B((-4, 11.0, 3), (4, 11.8, 4), 'halo'), B((-4, 11.0, -3), (-3, 11.8, 3), 'halo'), B((3, 11.0, -3), (4, 11.8, 3), 'halo')]),
    'sovereign': ('Unbound Crown', 'head', band(6.6, 8.2, 'coal') + [B((x - .6, 8.2, z - .6), (x + .6, 8.2 + h, z + .6), 'blood', ('z', -x * 3, (x, 8.2, z))) for x, z, h in ((-3.2, -3.6, 3.4), (3.2, -3.6, 3.4), (0, -3.8, 2.4), (-3.4, 3.4, 2.6), (3.4, 3.4, 2.6))] + horns('ink', 'blood', 1.6, 6.8)),
    'glitch': ('Rabbit-Ear Aerial', 'head', [B((-1.6, 7.8, -1.6), (1.6, 9.0, 1.6), 'ash')] + both(lambda s: [B((s * .5, 8.8, -.25), (s * 1.0, 14.6, .25), 'steel', ('z', -s * 28, (s * .7, 8.8, 0))), B((s * .1, 14.2, -.65), (s * 1.4, 15.5, .65), 'neon' if s > 0 else 'mint', ('z', -s * 28, (s * .7, 8.8, 0)))])),
    'gdoodle': ('Golden Comb', 'head', [B((-.7, 7.8, -3.6), (.7, 10.2, -1.6), 'gold'), B((-.7, 7.8, -1.6), (.7, 12.0, .6), 'gold'), B((-.7, 7.8, .6), (.7, 10.8, 2.6), 'amber'), B((-.7, 7.8, 2.6), (.7, 9.4, 4.0), 'amber'), B((-.5, 8.4, -4.1), (.5, 9.6, -3.5), 'green')]),
    'gem': ('Tiny Idea', 'head', [B((-1.6, 11.6, -1.6), (0, 13.2, 1.6), 'neon'), B((0, 11.6, -1.6), (1.6, 13.2, 1.6), 'lime'), B((-1.6, 13.2, -1.6), (0, 14.6, 1.6), 'sky'), B((0, 13.2, -1.6), (1.6, 14.6, 1.6), 'bolt'), B((-.9, 10.6, -.9), (.9, 11.6, .9), 'fire'), B((-.9, 14.6, -.9), (.9, 15.5, .9), 'gem')]),
    'pearl': ('Diamond Bow Tie', 'neck', both(lambda s: [B((s * .6, -2.6, -3.0), (s * 3.2, -.4, -2.3), 'dia'), B((s * 1.2, -2.1, -3.2), (s * 2.6, -.9, -2.9), 'white')]) + [B((-.7, -2.1, -3.3), (.7, -.9, -2.3), 'sky')]),
    'vexis': ('Unlinked Antennae', 'head', both(lambda s: [B((s * 3.9, 3.8, -1), (s * 5.0, 6.6, 1), 'coal'), B((s * 4.2, 6.4, -.4), (s * 5.0, 12.4, .4), 'ash', ('z', -s * 8, (s * 4.6, 6.4, 0))), B((s * 4.1, 12.2, -.5), (s * 5.1, 13.4, .5), 'lime', ('z', -s * 8, (s * 4.6, 6.4, 0))), B((s * 5.0, 4.6, -.5), (s * 5.3, 5.8, .5), 'lime')])),
    'emerson': ("The King's Collar", 'neck', [B((-4.7, -2.6, -2.7), (4.7, .3, 2.7), 'horn'), B((-1.0, -2.2, -3.3), (1.0, -.2, -2.6), 'gold'), B((-.6, -1.8, -3.6), (.6, -.6, -3.2), 'cyan')]),
    'axel': ('Maple Crown', 'head', band(6.4, 7.4, 'gold') + [B((x - .9, 7.2, z - .3), (x + .9, 7.2 + h, z + .3), k, ('z', -x * 5, (x, 7.2, z))) for x, z, h, k in ((-3.0, -4.3, 2.4, 'red'), (0, -4.4, 3.4, 'fire'), (3.0, -4.3, 2.4, 'gold'), (-2.6, 4.3, 2.2, 'fire'), (2.6, 4.3, 2.2, 'red'))]),
    'gameboy': ('Battery Pack', 'back', [B((-2.6, -9.0, 2.1), (2.6, -1.6, 3.6), 'steel'), B((-1.9, -4.8, 3.5), (1.9, -2.2, 3.9), 'lime'), B((-1.8, -7.6, 3.5), (-.6, -6.4, 3.9), 'coal'), B((.8, -7.8, 3.5), (1.9, -6.7, 3.9), 'rose'), B((-.7, -1.7, 2.4), (.7, -.9, 3.3), 'gold')]),
    'aristo': ('The Good Cravat', 'neck', [B((-4.3, -1.4, -2.4), (4.3, .3, 2.4), 'white'), B((-1.8, -4.6, -2.9), (1.8, -1.0, -2.2), 'white'), B((-1.2, -5.8, -2.8), (1.2, -4.4, -2.2), 'quill'), B((-.8, -1.8, -3.4), (.8, -.4, -2.8), 'purp'), B((-.4, -1.4, -3.6), (.4, -.8, -3.3), 'gem')]),
    'axiom': ("Guardian's X", 'back', [B((-.9, -9.4, 2.2), (.9, .2, 3.2), 'steel', ('z', 45, (0, -4.6, 2.7))), B((-.9, -9.4, 2.3), (.9, .2, 3.3), 'steel', ('z', -45, (0, -4.6, 2.7))), B((-1.2, -5.8, 2.9), (1.2, -3.4, 3.8), 'cyan')]),
    'fract': ('Splinter Wings', 'back', both(lambda s: [B((s * .8, -6.2, 2.2), (s * 2.6, 2.6, 2.7), 'sky' if s > 0 else 'blush', ('z', -s * 38, (s * 1.2, -5.6, 2.4))), B((s * 1.0, -6.4, 2.5), (s * 2.6, 0.4, 3.0), 'mint' if s > 0 else 'dusk', ('z', -s * 64, (s * 1.2, -5.6, 2.6))), B((s * .8, -7.2, 2.2), (s * 2.0, -2.2, 2.7), 'purp' if s > 0 else 'amber', ('z', -s * 96, (s * 1.2, -5.6, 2.4)))]) + [B((-1.0, -6.8, 2.05), (1.0, -4.4, 3.1), 'white', ('z', 45, (0, -5.6, 2.5)))]),
    'galax': ('Orbiting Moons', 'head', [B((-6.6, 8.4, -.9), (-4.8, 10.2, .9), 'amber'), B((-7.5, 9.1, -1.7), (-3.9, 9.5, 1.7), 'bone'), B((4.6, 10.4, -3.0), (6.0, 11.8, -1.6), 'blue'), B((1.4, 11.4, 4.2), (2.4, 12.4, 5.2), 'red'), B((-.7, 9.2, -.7), (.7, 10.6, .7), 'gold', ('z', 45, (0, 9.9, 0)))]),
    'vivi': ('Junior Partner Hat', 'head', [B((-3.8, 8.0, -3.0), (2.2, 8.8, 3.0), 'dusk', ('z', 12, (0, 8, 0))), B((-2.6, 8.8, -1.9), (1.2, 12.6, 1.9), 'purp', ('z', 12, (0, 8, 0))), B((-2.75, 8.8, -2.05), (1.35, 9.9, 2.05), 'gold', ('z', 12, (0, 8, 0))), B((-1.6, 9.6, -2.6), (.2, 11.4, -1.9), 'amber', ('z', 12, (0, 8, 0))), B((-1.0, 10.2, -2.8), (-.4, 10.8, -2.5), 'coal', ('z', 12, (0, 8, 0)))]),
    'allie': ("Sidekick's Star", 'head', both(lambda s: [B((s * .5, 8.0, .2), (s * 4.4, 11.0, 1.6), 'neon', ('z', s * 14, (s * .5, 9.2, 0))), B((s * 1.4, 8.8, -.1), (s * 3.4, 10.0, .3), 'blush', ('z', s * 14, (s * .5, 9.2, 0)))]) + [B((-.9, 8.3, -.4), (.9, 10.3, 1.8), 'bolt'), B((3.9, -.6, -.5), (4.7, 1.4, .5), 'bolt'), B((4.1, .1, -.9), (4.5, .8, .9), 'gold')]),
    'zib': ('Field Antennae', 'head', [B((-4.4, 7.6, -1.0), (4.4, 8.4, 1.0), 'green'), B((-2.9, 8.4, -.4), (-2.1, 12.6, .4), 'bone'), B((2.1, 8.4, -.4), (2.9, 12.6, .4), 'bone'), B((-3.3, 12.4, -.8), (-1.7, 14.0, .8), 'amber'), B((1.7, 12.4, -.8), (3.3, 14.0, .8), 'amber')]),
    'steve': ('Block on a String', 'neck', [B((-4.2, -1.0, -2.7), (4.2, -.4, 2.7), 'brown'), B((-1.5, -5.2, -4.6), (1.5, -2.9, -2.3), 'brown'), B((-1.55, -2.9, -4.65), (1.55, -2.1, -2.25), 'green'), B((-.9, -3.5, -4.7), (.2, -2.9, -4.6), 'green'), B((-.25, -2.1, -3.0), (.25, -.8, -2.6), 'tan')]),
    'patch': ('Button Eye Pin', 'head', [B((1.0, 3.2, -4.9), (3.2, 5.4, -4.1), 'gold'), B((1.6, 3.8, -5.1), (2.6, 4.8, -4.8), 'coal'), B((-4.4, 6.2, -4.4), (-1.4, 8.6, -1.4), 'purp', ('z', 14, (-3, 7, -3))), B((-1.6, 7.6, -4.3), (.2, 8.4, -3.0), 'gold')]),
    'keeper': ("The Keeper's Little Wings", 'back', both(lambda s: [B((s * .6, -6.0, 2.3), (s * 5.4, -1.0, 2.9), 'aqua', ('y', -s * 24, (s * .6, 0, 2.3))), B((s * 1.2, -1.2, 2.3), (s * 4.6, .8, 2.9), 'blush', ('y', -s * 24, (s * .6, 0, 2.3))), B((s * .8, -9.4, 2.3), (s * 3.8, -5.8, 2.9), 'blush', ('y', -s * 24, (s * .6, 0, 2.3))), B((s * 5.2, -5.0, 2.3), (s * 6.6, -1.8, 2.9), 'white', ('y', -s * 24, (s * .6, 0, 2.3)))])),
}


def icon(e, turn):
    """how it's shown in a slot: turned a little, in the middle of it, and as big as fits"""
    rx, ry = (math.radians(t) for t in turn); pts = []
    for b in e:
        for x in (b['from'][0], b['to'][0]):
            for y in (b['from'][1], b['to'][1]):
                for z in (b['from'][2], b['to'][2]):
                    x0, y0, z0 = x - 8, y - 8, z - 8; x1, z1 = x0 * math.cos(ry) + z0 * math.sin(ry), -x0 * math.sin(ry) + z0 * math.cos(ry); pts.append((x1, y0 * math.cos(rx) - z1 * math.sin(rx)))
    lo, hi = [min(p[i] for p in pts) for i in (0, 1)], [max(p[i] for p in pts) for i in (0, 1)]; k = min(3.0, 14.4 / max(hi[0] - lo[0], hi[1] - lo[1]))
    return [turn[0], turn[1], 0], [round(-k * (lo[i] + hi[i]) / 2, 3) for i in (0, 1)] + [0], round(k, 3)


def apply(root):
    A = root + '/assets/bm/'; sheet().save(A + 'textures/block/match.png')
    for k, (_n, place, e) in SETS.items():
        gui = icon(e, (14, 206) if place == 'back' else (20, 28))
        json.dump({'textures': {'c': 'bm:block/match', 'particle': 'bm:block/match'}, 'display': {'gui': {'rotation': gui[0], 'translation': gui[1], 'scale': [gui[2]] * 3}}, 'elements': e}, open(A + f'models/item/match_{k}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/match_{k}'}}, open(A + f'items/match_{k}.json', 'w'), separators=(',', ':'))
    print(f'match_art: {len(SETS)} pieces')


def data(out): json.dump({k: [n, p] for k, (n, p, _e) in SETS.items()}, open(out, 'w'), indent=0)


if __name__ == '__main__':
    root = os.path.join(HERE, 'out_p2/BlackMarket_RP')
    if os.path.isdir(root):
        apply(root)
        if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
    out = os.path.join(HERE, 'mod/src/main/resources/data/bmcompanion/match.json'); data(out); print('wrote', out)
