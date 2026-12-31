"""4.4: PAJAMAS. The owner: "I think it'd be fun to work on pajama sets for each follower to change into before going to bed ... Each follower would need a PJ set that suits them."
Whoever wears clothes has a set cut on their own body: a top with a collar, buttons and a pocket, sleeves with cuffs, trousers with a hem - every part the size of the one it stands in for, so any pose they know works in
them. The hands, the feet, the head and whatever's part of THEM (a tail, a wing, horns) stay as they are; armor, coats, capes and skirts are off. pj_<model>; body/Pajamas puts them on (life/Pajamas).
And for everybody, those with no clothes too, a nightcap of the same stuff (acc_nightcap_<who>), and a coat of it for whoever goes on four legs (acc_pjcoat_<who>).
apply(root) after shoes_art, relax_art and accessories_art."""
import copy, glob, json, math, os, random, re, zlib
from PIL import Image
import matpaint as MP

N = 32
SETS = {     # who: (their models, the cloth, its trim, what's on it, the color of that)
    'emma': (('em',), '#ffc4de', '#fff4fa', 'star', '#ffffff'), 'celi': (('ce',), '#bfe2f7', '#f4fbff', 'flake', '#ffffff'), 'leo': (('le',), '#5d6349', '#3f4433', 'plain', '#5d6349'), 'demo': (('dm',), '#3d2f5c', '#b9a4e0', 'moon', '#d9c8ff'),
    'axel': (('au',), '#e8903a', '#7a2418', 'leaf', '#ffe0a0'), 'aristo': (('hr',), '#4a3490', '#e8c86a', 'moon', '#d8c8ff'),      # (5.6; King Emerson's among the serious)
    'vivi': (('vv',), '#6a3a7a', '#f0c84a', 'star', '#8a5a9a'),                 # (6.5: silk, if you please)
    'allie': (('al',), '#fff0a0', '#ff6ab0', 'star', '#ff8ac8'),                # (5.8; Steve sleeps in what he's got on)
    'tul': (('tu',), '#f2f4f7', '#2f4a78', 'stripe', '#2f4a78'), 'dennis': (('dw',), '#a8372f', '#e9d2a8', 'plaid', '#3a2a2a'), 'ashur': (('as',), '#45353a', '#ff9a4a', 'flame', '#ff8a3a'), 'chef': (('cf',), '#fbf6ea', '#c8443a', 'check', '#d86a5c'),
    'neighbor': (('nb',), '#f6d774', '#4a4038', 'note', '#5a4a3a'), 'ava': (('av',), '#f7ecd6', '#d9b04a', 'dot', '#e2c57c'), 'pearlq': (('pq',), '#ff9f8c', '#fff2e6', 'anchor', '#fff2e6'), 'lightbringer': (('lb',), '#fffaf0', '#f0cc6a', 'sun', '#f4d27a'),
    'pearl': (('pmr', 'pm'), '#6a8fc8', '#f4d98a', 'stripe', '#8fb0e0'), 'keeper': (('kb',), '#d9c6f4', '#f4d98a', 'heart', '#f7a8cc'), 'cecil': (('cec2',), '#4a3a8c', '#f4d98a', 'star', '#f4d98a'), 'capshun': (('mz',), '#f4f4f0', '#30303a', 'stripe', '#8a8f9c'),
    'kettle': (('kt',), '#9adcc0', '#fff8d8', 'dot', '#fff8d8'), 'kw': (('kw',), '#ffe066', '#3d7a3a', 'bolt', '#3d7a3a'), 'sovereign': (('ds',), '#2a1a26', '#c8283c', 'eye', '#c8283c'), 'vexis': (('vx', 'xb'), '#39454a', '#7dff6a', 'dot', '#7dff6a'),
    'fishy': (('fi', 'fsh'), '#7fd0e8', '#ffffff', 'dot', '#ffffff'), 'bloo': (('bl', 'bo'), '#8fb8ff', '#ffffff', 'star', '#ffffff'),
    'bender': ((), '#c8583f', '#f4e4c8', 'bone', '#f4e4c8'), 'henry': ((), '#c23a44', '#f4f4f4', 'fish', '#f4f4f4'), 'nia': ((), '#c8b0f0', '#fff4c8', 'star', '#fff4c8'), 'gdoodle': ((), '#fff0a8', '#f08a3a', 'dot', '#f08a3a'),
    'gem': ((), '#b8f0ff', '#ff9ad0', 'heart', '#ff9ad0'), 'chaos': ((), '#3a1f5a', '#c868ff', 'eye', '#c868ff'), 'apo': ((), '#1f4a34', '#e8c860', 'moon', '#e8c860'), 'omega': ((), '#5a3a2a', '#f0c050', 'dot', '#f0c050'),
    'pistachio': ((), '#cfe8a8', '#8a6a4a', 'dot', '#8a6a4a'), 'bones': ((), '#e8e8f0', '#4a4a5c', 'bone', '#4a4a5c'), 'glitch': ((), '#2a2a3c', '#4affd0', 'check', '#ff4ad0')}
# (the owner: "No pajamas for very serious characters pls"; "Tullius is a more serious character, I'd remove PJs for him. And Leo is also serious, though some sensible soldier PJs are okay for him": plain, olive, no picture, no nightcap)
# (5.8: and Mr. Capshun, who's a drawing: his body went, and left his arms and legs in stripes; nor the Gem of Creativity: the nightcap came down over its face)
SERIOUS = ('capshun', 'kettle', 'gem', 'tul', 'demo', 'kw', 'apo', 'omega', 'sovereign', 'lightbringer', 'chaos')
for _w in SERIOUS: SETS.pop(_w, None)
MARK = {     # (little pictures, 7 by 7)
    'leaf': '...#...|.#.#.#.|.#####.|#######|.#####.|..###..|...#...',
    'star': '...#...|...#...|#######|.#####.|..###..|.##.##.|.#...#.', 'flake': '...#...|.#.#.#.|..###..|#######|..###..|.#.#.#.|...#...', 'moon': '..###..|.##....|##.....|##.....|##.....|.##...#|..####.', 'flame': '...#...|..##...|..##.#.|.#####.|.#####.|.##.##.|..###..',
    'note': '..####.|..#..#.|..#..#.|..#..#.|.##.##.|###.###|.#...#.', 'dot': '.......|..###..|.#####.|.#####.|.#####.|..###..|.......', 'anchor': '..###..|..#.#..|...#...|.#####.|#..#..#|##.#.##|..###..', 'sun': '#..#..#|.#...#.|..###..|#.###.#|..###..|.#...#.|#..#..#',
    'heart': '.##.##.|#######|#######|#######|.#####.|..###..|...#...', 'bolt': '...##..|..##...|.##....|.#####.|...##..|..##...|.##....', 'eye': '.......|..###..|.#...#.|#..#..#|.#...#.|..###..|.......', 'bone': '##...##|###.###|.#####.|...#...|.#####.|###.###|##...##', 'fish': '.......|..##..#|.####.#|#.#####|.####.#|..##..#|.......'}


def rgb(c): return MP.rgb(c)


def cloth(who):
    """64 by 64: flannel with its picture (left half, and lower right for the back of things), its trim, a button strip, a lit fold"""
    _, base, trim, kind, ink = SETS[who]; b, i = rgb(base), rgb(ink); r = random.Random(zlib.crc32(who.encode())); soft = MP._val(3, 8); fine = MP._val(4, 4)
    im = Image.new('RGBA', (64, 64)); put = lambda x, y, c, v=0: im.putpixel((x, y), tuple(max(0, min(255, int(q + v))) for q in c) + (255,))
    def weave(x, y): return 7 * soft(x % 32, y % 32) + 3 * fine(x % 32, y % 32) + (3 if (x + y) % 2 else -3)
    for y in range(64):
        for x in range(32):
            c = b; m = lambda t: tuple(p + (q - p) * t for p, q in zip(b, i))
            if kind == 'stripe': c = i if x % 8 in (0, 1) else m(.12) if x % 8 == 2 else b
            elif kind == 'plaid': c = m((.55 if x % 16 in (2, 3, 4, 5) else 0) + (.4 if y % 16 in (2, 3, 4, 5) else 0)) if x % 16 != 11 and y % 16 != 11 else rgb('#f0d890')
            elif kind == 'check': c = i if (x // 4 + y // 4) % 2 and x // 4 % 2 == 0 else m(.45) if (x // 4 % 2 == 0) != (y // 4 % 2 == 0) else b
            put(x, y, c, weave(x, y))
    if kind in MARK:
        rows = MARK[kind].split('|')
        for gy in range(4):
            for gx in range(2):
                ox, oy = gx * 16 + (gy % 2) * 8 + 1, gy * 16 + 4
                for yy, row in enumerate(rows):
                    for xx, q in enumerate(row):
                        if q == '#': put((ox + xx) % 32, (oy + yy) % 64, i, weave(xx, yy) * .6)
    for y in range(32):                                          # (the trim: piped at each edge, stitched)
        for x in range(32): put(32 + x, y, rgb(trim), weave(x, y) * .8 + (-22 if y in (0, 15, 16, 31) else 0) + (-16 if y in (3, 12, 19, 28) and x % 3 else 0))
    for y in range(32):                                          # (a fold, darker: under a hem, inside a collar)
        for x in range(32): put(32 + x, 32 + y, b, weave(x, y) - 30 - (8 if x % 6 == 0 else 0))
    return im


def face(w, h, part, seed, back=False):
    r = random.Random(seed); w, h = max(.4, min(8, w)), max(.4, min(16 if part == 'c' else 8, h))
    if part == 'c': u, v = r.choice((0, 4)) if w <= 4 else 0, r.choice((0, 2, 4)) if h <= 10 else 0; return [u, v, u + w, min(16, v + h)]
    u, v = 8, 0 if part == 't' else 8; return [u + .02, v + .02, u + min(7.98, w), v + min(7.98, h)]


def box(a, b, part='c', rot=None):
    x, y, z = (b[i] - a[i] for i in range(3)); s = zlib.crc32(repr((a, b)).encode()); D = {'up': (x, z), 'down': (x, z), 'north': (x, y), 'south': (x, y), 'east': (z, y), 'west': (z, y)}
    e = {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': {f: {'uv': [round(q, 3) for q in face(*D[f], part, s % 7)], 'texture': '#pj'} for f in D}}
    if rot: e['rotation'] = rot
    return e


def span(els): return [min(e['from'][i] for e in els) for i in range(3)] + [max(e['to'][i] for e in els) for i in range(3)]
SKIN = re.compile(r'(skin|hand|face|hair|fur$|hide|belly|claw|ink|sk_|_r$|wing|horn|tail|scale|flat)')
KEEP = {'vivi': r'vv_skin', 'allie': r'al_skin', 'emerson': r'ek_(skin|boot)', 'axel': r'au_(skin|glove)', 'aristo': r'hr_(skin|glove)', 'emma': r'em2_skin', 'celi': r'ce_(skin|mitt)', 'leo': r'le_skin', 'demo': r'dm_(skin|glove)', 'tul': r'tu_(skin|glove)', 'dennis': r'dw_skin', 'ashur': r'as_(skin|ember|gem)', 'chef': r'cf_skin', 'neighbor': r'nb_(skin|band)', 'ava': r'av_(skin|glove)', 'pearlq': r'pq_skin', 'lightbringer': r'lb_(skin|hair)',
        'keeper': r'kb_(hand|skin|face|hair)', 'kw': r'kw_(hide|claw|spike|belly)', 'capshun': r'mz_', 'kettle': r'kt_'}


def tex(m, e): return {m['textures'].get(f['texture'][1:], '').split('/')[-1] for f in e['faces'].values()}


def core(els, trunk=False):
    """the limb, or the trunk, itself: the boxes about its own line, not what sticks out of it"""
    s = span(els); cx, cz = [(min(e['from'][i] for e in els) + max(e['to'][i] for e in els)) / 2 for i in (0, 2)]
    vol = lambda e: math.prod(max(.05, e['to'][i] - e['from'][i]) for i in range(3)); els = [e for e in els if 'rotation' not in e] or els
    if trunk:                                                  # (the chest, not the skirt under it)
        lo, hi = min(e['from'][1] for e in els), max(e['to'][1] for e in els); up = [e for e in els if (e['from'][1] + e['to'][1]) / 2 > lo + (hi - lo) * .45 and e['to'][1] - e['from'][1] > .3 * (e['to'][0] - e['from'][0])]; low = lo; els = up or els
    big = max(els, key=vol); bx, bz = (big['from'][0] + big['to'][0]) / 2, (big['from'][2] + big['to'][2]) / 2
    own = [e for e in els if abs((e['from'][0] + e['to'][0]) / 2 - bx) < .8 and abs((e['from'][2] + e['to'][2]) / 2 - bz) < .9 and vol(e) > vol(big) * .12]
    s = span(own or [big])
    if trunk: s[1] = min(s[1], max(low, s[1] - 3.2))
    return s


def top(who, m):
    """the trunk: a shirt to the hips, open at the neck, its collar turned down, buttons, a pocket"""
    els = m['elements']; s = core(els, True); x0, y0, z0, x1, y1, z1 = s; x0, x1 = max(x0, 8 - 5.2), min(x1, 8 + 5.2); g = .22; h = y1 - y0
    keep = [copy.deepcopy(e) for e in els if re.match(KEEP.get(who, r'$^'), next(iter(tex(m, e)), '')) and min(e['from'][1], e['to'][1]) > y0 + h * .55]
    o = [box((x0 - g, y0 - .25, z0 - g), (x1 + g, y1 + .06, z1 + g)), box((x0 - g - .12, y0 - .75, z0 - g - .12), (x1 + g + .12, y0 + .35, z1 + g + .12), 't')]
    mid, w = (x0 + x1) / 2, x1 - x0
    for k in (0, 1): sg = (-1, 1)[k]; o.append(box((mid + sg * .2 if k else mid - w * .3, y1 - 1.5, z0 - g - .35), (mid + w * .3 if k else mid - .2, y1 + .15, z0 - g + .05), 't', {'origin': [round(mid + sg * w * .15, 3), round(y1, 3), round(z0 - g, 3)], 'axis': 'z', 'angle': 14 * sg}))
    o += [box((x0 - g + .3, y1 - .55, z1 + g - .1), (x1 + g - .3, y1 + .3, z1 + g + .3), 't'), box((mid - .34, y0 - .2, z0 - g - .16), (mid + .34, y1 - 1.0, z0 - g + .02), 't')]
    for n in range(4): y = y0 + h * (.12 + .22 * n); o.append(box((mid - .2, y, z0 - g - .32), (mid + .2, y + .4, z0 - g - .1), 'd'))
    if w > 5: o += [box((mid + w * .14, y0 + h * .56, z0 - g - .18), (mid + w * .40, y0 + h * .78, z0 - g + .02)), box((mid + w * .13, y0 + h * .75, z0 - g - .24), (mid + w * .41, y0 + h * .81, z0 - g + .02), 't')]
    if who not in GOWN:                                         # (4.4, the owner: "many characters in their PJ sets have disconnected arms/legs/torso": the seat of the trousers, under the shirt, down over the tops of the legs)
        o.append(box((x0 + .1, max(min(span(els)[1], y0 - 2.4), y0 - 3.6), z0 + .05), (x1 - .1, y0 + .6, z1 - .05)))
    if who in GOWN:                                             # (no hem at the hip: it goes on down)
        full = span(els)[1]; o[1] = box((mid - 3.55, full - .3, (z0 + z1) / 2 - 2.55), (mid + 3.55, y0 + 1.2, (z0 + z1) / 2 + 2.55)); o.append(box((mid - .3, full, (z0 + z1) / 2 - 2.75), (mid + .3, y0, (z0 + z1) / 2 - 2.5), 't'))
    if who == 'keeper':                                         # (8.0g: Keeper's normal hood rises from 17.8 to 20.2; add a cozy PJ neck & ruffled trim collar so her head stays connected!)
        o += [box((mid - 2.4, y1 - .2, (z0 + z1) / 2 - 2.4), (mid + 2.4, max(y1 + 2.7, 20.5), (z0 + z1) / 2 + 2.4)),
              box((mid - 3.6, y1 - .25, z0 - .05), (mid + 3.6, y1 + 1.25, z1 + .05), 't')]
    return keep, o


def limb(who, m, upper, last, leg):
    """a sleeve, or a trouser leg: loose, straight, and a cuff where it ends. What comes out of it - the hand, the foot - is their own"""
    els = m['elements']; s = core(els); x0, y0, z0, x1, y1, z1 = s; g = .26 if leg else .24; h = y1 - y0
    # (5.8, the owner: Dennis's "poor old joints have completely disconnected while he sleeps": an arm that bulges at the elbow is two boxes, not in line, and the sleeve only went to the end of the first)
    def floor(e):                                               # (how far down it really comes: a box that's turned about all three is a sleeve too)
        r = e.get('rotation')
        if not r: return e['from'][1]
        if 'angle' in r: return y0
        import numpy as np; a = [math.radians(r.get(k, 0)) for k in 'xyz']; c, d = np.cos(a), np.sin(a); M = np.array([[c[2], -d[2], 0], [d[2], c[2], 0], [0, 0, 1]]) @ np.array([[c[1], 0, d[1]], [0, 1, 0], [-d[1], 0, c[1]]]) @ np.array([[1, 0, 0], [0, c[0], -d[0]], [0, d[0], c[0]]]); o = np.array(r['origin'], float)
        return min((M @ (np.array([e[p][0], e[q][1], e[z][2]]) - o) + o)[1] for p in ('from', 'to') for q in ('from', 'to') for z in ('from', 'to'))
    low = min(floor(e) for e in els); low = y0 if low < y0 - 3 else low                # (further than that, it's something hanging off it)
    end = y0 + h * (.20 if leg else .24) if last else min(y0, low) - .9; keep = []
    for e in els:
        t = next(iter(tex(m, e)), ''); lo, hi = min(e['from'][1], e['to'][1]), max(e['from'][1], e['to'][1])
        if last and re.match(KEEP.get(who, r'$^'), t) or leg and last and hi <= end + .6 and re.search(r'(skin|foot|toe|sock|boot|shoe|flat|sole)', t): e = copy.deepcopy(e); keep.append(e)
    if last and not keep:                                       # (nothing under the glove, or the gauntlet: the end of the limb as it is)
        keep = [copy.deepcopy(e) for e in els if min(e['from'][1], e['to'][1]) < end]
    o = [box((x0 - g, end, z0 - g), (x1 + g, y1 + (.6 if upper else .9), z1 + g))]      # (each runs on into the next, or a bent knee opens it)
    if last: o.append(box((x0 - g - .13, end - .1, z0 - g - .13), (x1 + g + .13, end + max(.7, h * .09), z1 + g + .13), 't'))
    if leg and last: o.append(box((x0 - g + .05, end + h * .4, z0 - g - .05), (x1 + g - .05, end + h * .43, z1 + g + .05), 'd'))
    return keep, o


GOWN = ('ava', 'lightbringer', 'keeper')


def gown(m):
    """a long nightgown, for those whose own gown has no legs to speak of under it: it falls straight and a little full to the ankle, and it's trimmed there"""
    s = span(m['elements']); top = max(m['elements'], key=lambda e: e['to'][1]); cx, cz = (top['from'][0] + top['to'][0]) / 2, (top['from'][2] + top['to'][2]) / 2; y0, y1 = s[1] + .5, s[4] + .3; o = []
    for i in range(4):
        a, b = y1 - (y1 - y0) * i / 4, y1 - (y1 - y0) * (i + 1) / 4; w, d = 3.5 + .42 * i, 2.5 + .42 * i; o.append(box((cx - w, b - .1, cz - d), (cx + w, a, cz + d)))
    w, d = 4.95, 3.95; o += [box((cx - w, y0 - .2, cz - d), (cx + w, y0 + .9, cz + d), 't'), box((cx - .3, y0 + 2, cz - d + .55), (cx + .3, y1, cz - d + .75), 't')]
    return [], o


NOCAP = ('cecil', 'leo', 'lightbringer', 'sovereign', 'chaos')      # (a hat, a crown, a halo or horns of their own that don't come off)
PART = re.compile(r'(body|chest|arm[rl]|arm|fore[rl]|leg[rl]|shin[rl]|skirt|cape\w*|tails?|coat|stole|case|hat|pool)(?:_[a-z]\d?)?$')


def soldier(A, r, m):
    """Leo's (the owner: "Leo's PJs look a bit clunky. His casual outfit can probably give you a better idea of how the PJs should form to his model"): cut over his casual clothes, box for box, with the sleeves let down to the wrist"""
    base = json.load(open(A + f'models/item/relax_le_{r}.json')); t = lambda e: next(iter(tex(base, e)), ''); o, keep = [], []
    grow = lambda e, g: ([v - g for v in e['from']], [v + g for v in e['to']])
    for e in base['elements']:
        n = t(e); rot = copy.deepcopy(e.get('rotation'))
        if n == 'le_skin': keep.append(copy.deepcopy(e)); continue
        if n in ('relax_shirt', 'relax_pants') and not (r.startswith('leg') and e['to'][1] - e['from'][1] < 2): a, b = grow(e, .1 if r.startswith('leg') else 0); o.append(box(a, b, 'c', rot))
        elif n in ('relax_wave', 'relax_pants') and not (r.startswith('leg') and n == 'relax_wave'): a, b = grow(e, .12 if r.startswith('leg') else 0); o.append(box(a, b, 't', rot))
    if r.startswith('arm'):
        up = max(o, key=lambda e: e['to'][1]); x0, _, z0 = up['from']; x1, y1, z1 = up['to']
        o = [box((x0 + .05, -2.6, z0 + .05), (x1 - .05, y1, z1 - .05)), box((x0 - .08, -2.9, z0 - .08), (x1 + .08, -1.9, z1 + .08), 't')]; keep = [e for e in keep if e['to'][1] < -2]
    if r == 'body': o += [box((7.8, y, 5.62), (8.2, y + .4, 5.8), 'd') for y in (9.6, 11.8, 14.0)]
    return keep, o


def make(A, who):
    pres, *_ = SETS[who]; n = 0; have = lambda q: os.path.exists(A + f'models/item/{q}.json')
    for pre in pres:
        fs = sorted(glob.glob(A + f'models/item/{pre}_*.json')); names = {os.path.basename(f)[len(pre) + 1:-5] for f in fs}
        two = any(q.startswith('fore') for q in names), any(q.startswith('shin') for q in names)
        for q in sorted(names):
            k = PART.match(q)
            if not k or k.group(1) == 'case' or not os.path.exists(A + f'items/{pre}_{q}.json'): continue
            m = json.load(open(A + f'models/item/{pre}_{q}.json')); r = k.group(1)
            if not m.get('elements'): continue
            if r in ('body', 'chest'): keep, o = top(who, m)
            elif r[:3] in ('arm', 'for'): keep, o = limb(who, m, r[:3] == 'arm', r[:3] == 'for' or not two[0], False)
            elif r[:3] in ('leg', 'shi'): keep, o = limb(who, m, r[:3] == 'leg', r[:3] == 'shi' or not two[1], True)
            elif r == 'skirt' and who in GOWN: keep, o = gown(m)
            else: keep, o = [], []                              # (a skirt, a cape, a coat's tails: hung up)
            if who == 'leo' and os.path.exists(A + f'models/item/relax_{pre}_{r}.json') and r in ('body', 'arml', 'armr', 'legl', 'legr'): m = {**m, 'textures': {**m['textures'], **json.load(open(A + f'models/item/relax_{pre}_{r}.json'))['textures']}}; keep, o = soldier(A, r, m)
            pre2 = 'pjl' if r[:3] in ('leg', 'shi') else 'pj'
            if pre2 == 'pjl' and who in GOWN: continue
            if pre2 == 'pjl': keep = []                          # (trousers go on OVER the leg: whatever's on its foot, or nothing, comes out of the end of them)
            tx = {t: v for t, v in m['textures'].items() if t == 'particle' or any(f['texture'][1:] == t for e in keep for f in e['faces'].values())}; tx['pj'] = f'bm:block/pj_{who}'; tx.setdefault('particle', tx['pj'])
            j = {**{a: b for a, b in m.items() if a not in ('elements', 'textures')}, 'textures': tx, 'elements': keep + o}; name = f'{pre2}_{pre}_{q}'
            json.dump(j, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, open(A + f'items/{name}.json', 'w'), separators=(',', ':')); n += 1
    return n


def cap(who):
    """a nightcap: a turned-up band, and the rest of it falling over to one side, with a bobble (it sits as the hats do: accessories_art)"""
    R = lambda a, o: {'origin': o, 'axis': 'z', 'angle': a}; e = [box((1.7, 7.3, 1.7), (14.3, 9.6, 14.3), 't'), box((2.3, 9.4, 2.3), (13.7, 11.6, 13.7)), box((3.2, 11.4, 3.2), (13.2, 13.2, 12.8), 'c', R(-9, [8, 11.5, 8])), box((5.2, 12.6, 4.2), (13.8, 14.5, 11.8), 'c', R(-24, [9, 13, 8])),
         box((9.6, 11.6, 5.2), (15.6, 14.0, 10.8), 'c', R(-40, [11, 13, 8])), box((13.4, 7.0, 5.9), (16.0, 12.2, 10.1), 'c', R(-10, [14.6, 12, 8])), box((14.0, 4.6, 6.4), (16.2, 7.6, 9.6)), box((13.4, 2.4, 6.0), (16.6, 5.4, 10.0), 't')]
    return e


def coat():
    """for four legs: as the packs are (accessories_art, the wearer at -z), but wrapped round: over the back and down the sides, a trim at each end"""
    return [box((3.0, 1.0, 7.0), (13.0, 14.6, 8.6)), box((2.4, 1.0, 1.6), (3.3, 14.6, 8.4)), box((12.7, 1.0, 1.6), (13.6, 14.6, 8.4)), box((2.2, .5, 1.4), (13.8, 1.7, 8.8), 't'), box((2.2, 13.8, 1.4), (13.8, 15.2, 8.8), 't'), box((7.6, 1.8, 8.5), (8.4, 13.8, 8.8), 't')]


def bareheaded(A):
    """heads with nothing on them, and what was on them by itself (the owner: "Ensure bipedal followers with helmets and hats remove them before bed", "Ava and pearls crowns also come off at bed time. Allow them to physically
    set them down"): the Chef's toque, the queens' crowns. (Everybody else's: relax_art, and suit_*)"""
    crown = lambda t, e: re.search(r'_(gold|blue|violet|green)$', t) and e['from'][1] > 16.4
    regal = lambda t, e: bool(re.search(r'_(trim|gem|gem2|coat2|leaf[rgoy])$', t.replace('_reg', '').replace('_sea', '').replace('_frost', '').replace('_green', '').replace('_navy', '').replace('_vine', '').replace('_sh', '')))
    for pre, off, name in (('ek', regal, 'crown'), ('au', regal, 'crown'), ('hr', regal, 'crown'), ('cf', lambda t, e: 'toque' in t or 'pleat' in t, 'toque'), ('av', crown, 'crown'), ('pq', crown, 'crown')):
        for f in glob.glob(A + f'models/item/{pre}_head*.json'):
            n = os.path.basename(f)[:-5]; m = json.load(open(f)); hat = [e for e in m['elements'] if any(off(t, e) for t in tex(m, e))]
            if not hat: continue
            if n == f'{pre}_head':                              # (by itself: stood on the model's middle)
                h = copy.deepcopy(hat); s = span(h); d = (8 - (s[0] + s[3]) / 2, 8 - s[1], 8 - (s[2] + s[5]) / 2)
                for e in h:
                    for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[:] = [round(v[i] + d[i], 3) for i in range(3)]
                json.dump({**m, 'elements': h}, open(A + f'models/item/suit_{pre}_{name}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/suit_{pre}_{name}'}}, open(A + f'items/suit_{pre}_{name}.json', 'w'), separators=(',', ':'))
            m['elements'] = [e for e in m['elements'] if e not in hat]
            if pre == 'cf':
                hair = next(k for k, v in m['textures'].items() if 'hair' in v)
                h = lambda a, b: {'from': a, 'to': b, 'faces': {d: {'uv': [2, 2, 2 + min(12, w), 2 + min(12, v)], 'texture': '#' + hair} for d, (w, v) in {'up': (b[0] - a[0], b[2] - a[2]), 'down': (b[0] - a[0], b[2] - a[2]), 'north': (b[0] - a[0], b[1] - a[1]), 'south': (b[0] - a[0], b[1] - a[1]), 'east': (b[2] - a[2], b[1] - a[1]), 'west': (b[2] - a[2], b[1] - a[1])}.items()}}
                m['elements'] += [h([3.8, 15.5, 4.4], [12.2, 16.7, 11.7]), h([4.6, 16.6, 5.0], [11.4, 17.3, 11.0]), h([5.2, 16.2, 4.0], [7.6, 17.0, 5.4]), h([8.6, 16.4, 4.1], [10.9, 17.1, 5.6]), h([6.8, 17.1, 6.4], [9.4, 17.9, 9.2])]
            json.dump(m, open(A + f'models/item/relax_{n}.json', 'w'), separators=(',', ':')); it = A + f'items/{n}.json'
            if os.path.exists(it): open(A + f'items/relax_{n}.json', 'w').write(re.sub(rf'bm:item/({pre}_head[\w]*)', lambda k: f'bm:item/relax_{k.group(1)}' if os.path.exists(A + f'models/item/{k.group(1)}.json') else k.group(0), open(it).read()))


def dennis(A):
    """(the owner: "poor dennis. his hatless head is so bald"): a good head of hair, as black as his beard and going gray as it does; and nothing gold hovering where his helmet was"""
    n = 0
    for f in glob.glob(A + 'models/item/relax_dw_head*.json'):
        m = json.load(open(f)); t = lambda e: next(iter(e['faces'].values()))['texture']; els = [e for e in m['elements'] if not (e['from'][1] > 13.9 and t(e) in ('#dw_gold', '#dw_beard', '#dw_grey'))]
        def h(a, b, k): w, v, d = (min(12, b[i] - a[i]) for i in range(3)); return {'from': a, 'to': b, 'faces': {q: {'uv': [2, 2, round(2 + x, 2), round(2 + y, 2)], 'texture': k} for q, (x, y) in {'up': (w, d), 'down': (w, d), 'north': (w, v), 'south': (w, v), 'east': (d, v), 'west': (d, v)}.items()}}
        k, g = '#dw_beard', '#dw_grey'; keep = [e for e in m['elements'] if t(e) == '#dw_gold' and e['from'][1] < 13.9]
        els += [h([4.45, 13.95, 4.55], [11.55, 15.7, 11.45], k), h([4.95, 15.6, 5.0], [11.05, 16.6, 11.0], k), h([5.7, 16.5, 5.8], [10.3, 17.2, 10.2], k), h([5.0, 14.3, 4.05], [8.4, 16.1, 5.2], k), h([8.0, 14.7, 4.2], [11.0, 15.9, 5.3], k), h([5.6, 15.9, 4.5], [9.2, 17.0, 6.2], k),
                h([5.5, 14.5, 3.95], [6.2, 16.2, 5.6], g), h([8.6, 15.0, 4.1], [9.1, 16.0, 5.8], g), h([4.38, 13.98, 6.4], [5.0, 15.2, 7.6], g), h([11.0, 13.98, 6.4], [11.62, 15.2, 7.6], g)]
        m['elements'] = els; json.dump(m, open(f, 'w'), separators=(',', ':')); n += 1
    return n


def democratus(A):
    """(6.1, the owner: "the great bald plague of 2026 :("): long white hair, swept back off his brow, over his ears, and tied at the nape"""
    n = 0
    for f in glob.glob(A + 'models/item/relax_dm_head*.json'):
        m = json.load(open(f)); t = lambda e: next(iter(e['faces'].values()))['texture']; els = [e for e in m['elements'] if t(e) != '#dm_hair']
        def h(a, b, rot=None):
            w, v, d = (min(12, b[i] - a[i]) for i in range(3)); e = {'from': a, 'to': b, 'faces': {q: {'uv': [2, 2, round(2 + x, 2), round(2 + y, 2)], 'texture': '#dm_hair'} for q, (x, y) in {'up': (w, d), 'down': (w, d), 'north': (w, v), 'south': (w, v), 'east': (d, v), 'west': (d, v)}.items()}}
            if rot: e['rotation'] = {'angle': rot[1], 'axis': rot[0], 'origin': rot[2]}
            return e
        # (6.2, the owner: "make sure his off-hood appearance is good, too. His hair is a bit rugged (like Leo's without his helmet)": short and thick, pushed back off his brow, tufts to it, and down by his ears)
        k = 1.13; H = lambda a, b, rot=None: h([round(8 + a[0] * k, 3), round(8 + a[1] * k, 3), round(8 + a[2] * k, 3)], [round(8 + b[0] * k, 3), round(8 + b[1] * k, 3), round(8 + b[2] * k, 3)], (rot[0], rot[1], [round(8 + q * k, 3) for q in rot[2]]) if rot else None)
        els += [H((-3.15, 5.5, -3.25), (3.15, 6.9, 3.3)), H((-2.75, 6.7, -2.8), (2.75, 7.4, 2.95)), H((-3.2, 2.2, 2.3), (3.2, 5.8, 3.65)), H((-2.7, 1.0, 2.6), (2.7, 2.4, 3.45)), H((2.85, 3.3, -1.5), (3.3, 5.9, 3.1)), H((-3.3, 3.3, -1.5), (-2.85, 5.9, 3.1)), H((2.88, 1.8, -2.1), (3.24, 4.4, -1.1)), H((-3.24, 1.8, -2.1), (-2.88, 4.4, -1.1))]
        for x, z, w, a, up in ((-2.2, -3.0, 1.4, 14, .9), (-.7, -3.1, 1.6, 10, 1.1), (.9, -3.0, 1.5, 12, 1.0), (2.2, -2.7, 1.3, -12, .8), (-1.7, -.9, 1.7, 16, 1.0), (.3, -.7, 1.8, 8, 1.2), (2.0, -.3, 1.5, -14, .9), (-1.8, 1.6, 1.6, 14, .8), (.3, 1.8, 1.8, 6, 1.0), (2.0, 1.9, 1.4, -14, .8)): els.append(H((x - w / 2, 6.4, z - .75), (x + w / 2, 7.0 + up, z + .85), ('z', a, (x, 6.8, z))))
        for x0, x1, y in ((-3.05, -1.5, 4.85), (-1.6, .5, 4.6), (.4, 1.8, 4.95), (1.7, 3.05, 4.8)): els.append(H((x0, y, -3.4), (x1, 6.0, -3.0)))
        m['elements'] = els; json.dump(m, open(f, 'w'), separators=(',', ':')); n += 1
    return n


def apply(root):
    A = root + '/assets/bm/'; n = 0; bareheaded(A); dennis(A); democratus(A)
    for f in glob.glob(A + 'items/*.json') + glob.glob(A + 'models/item/*.json'):      # (what an older one of these made)
        if re.match(r'(pj_|pjl_|acc_pajamas_|acc_nightcap_|acc_pjcoat_)', os.path.basename(f)): os.remove(f)
    disp = {'gui': {'rotation': [18, 210, 0], 'scale': [.85] * 3}, 'ground': {'scale': [.45] * 3, 'translation': [0, 3, 0]}, 'fixed': {'rotation': [0, 180, 0], 'scale': [.85] * 3}}
    for f in glob.glob(A + 'items/acc_nightcap_*.json') + glob.glob(A + 'items/acc_pajamas_*.json') + glob.glob(A + 'items/pj*_*.json'): os.remove(f)
    for who in SETS:
        cloth(who).save(A + f'textures/block/pj_{who}.png'); n += make(A, who)
        fold = [box((3, 0, 4), (13, 2.2, 12)), box((3.2, 2.1, 4.2), (12.8, 4.2, 11.8)), box((3, 4.1, 4), (13, 5.4, 9.6)), box((2.9, 1.9, 3.9), (13.1, 2.4, 4.4), 't'), box((2.9, 4.0, 3.8), (13.1, 4.5, 4.4), 't')]
        for k, e in ((('nightcap', cap(who)),) if who not in NOCAP else ()) + (('pajamas', fold),) + ((('pjcoat', coat()),) if who in ('bender', 'henry', 'nia') else ()):
            json.dump({'textures': {'pj': f'bm:block/pj_{who}', 'particle': f'bm:block/pj_{who}'}, 'elements': e, 'display': disp}, open(A + f'models/item/acc_{k}_{who}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/acc_{k}_{who}'}}, open(A + f'items/acc_{k}_{who}.json', 'w'), separators=(',', ':'))
    print(f'pajama_art: {n} parts, {len(SETS)} nightcaps')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
