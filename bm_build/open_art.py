"""5.7: OPEN TOES WITH EVERY OUTFIT. The owner: "Add fall, winter, and spring themed open-toed shoes to the female followers' seasonal outfits. Actually, add open-toed shoe variants to all of their different outfits. They can choose at random to wear them, with the
royals preferring them just slightly less than the main closed-toe footwear." For each outfit each of them has (fit_<s>_<..>_body), her sandal and her lace-up sandal again in its own leathers, with its own picture as a charm on the strap; lined with fleece where it's
a cold one, on a little heel where it's a dressy one, banded in metal where it's a rough one: bm:fit_<s>_sandal_<leg>, bm:fit_<s>_lace_<leg> (and ..off_, for by themselves). life/Outfits puts them on in place of the plain ones by itself: it's how it finds
everything. And flip-flops (the owner: "Can you also do a pair of flip flops to go with every outfit?"): the sole in the outfit's bright color, the strap in its other one, its picture where they meet. Feet, toes, polish, anklets and footprints are the ones she has. apply(root), by gen_rp, after shoes_art and fits2_art; again after either's run on its own."""
import copy, glob, json, os, re
from PIL import Image
import fits_art as F
import fits2_art as F2
import shoes_art as SA

HERE = os.path.dirname(os.path.abspath(__file__))
WHO = {'em': 'emma', 'ce': 'celi', 'av': 'ava', 'pq': 'pearlq', 'al': 'allie', 'vv': 'vivi'}
# the seasons', and the places': sole, strap, charm's color, its light, metal, picture. (Everybody else's come out of their outfit's own row, fits2_art.PAL)
PAL = {
    'sp': dict(em=('#d8b48a', '#8fd07a', '#ff9ac8', '#fff4fa', '#f0c040', 'daisy'), ce=('#c8b8a0', '#a8c8f0', '#c8a0f0', '#ffffff', '#d8dce8', 'wisteria'), av=('#d0b088', '#c8a8e8', '#f8e8ff', '#ffe08a', '#e8c04a', 'wisteria'), pq=('#d8b080', '#7ad8c0', '#ff9a8a', '#fff0d8', '#f0c040', 'blossom'), al=('#e0b8a0', '#ff9ad0', '#ffffff', '#ffe23a', '#f0c040', 'daisy')),
    'su': dict(em=('#c89a64', '#ffd23c', '#ff7a4a', '#fff4c8', '#f0c040', 'sun'), ce=('#a88a68', '#f2f6fa', '#4a9ae0', '#d8f0ff', '#c8d0dc', 'shell'), av=('#c8a070', '#f8f0dc', '#2ac0c0', '#d8fff8', '#e8c04a', 'shell'), pq=('#b88050', '#ff7a5a', '#ffe08a', '#ffffff', '#f0c040', 'palm'), al=('#e0a878', '#ff5a9a', '#ffe23a', '#ffffff', '#f0c040', 'sun')),
    'au': dict(em=('#5a3420', '#b8481e', '#f0a03a', '#ffe0a0', '#c88a2a', 'leaf'), ce=('#4a3426', '#7a3a24', '#e8c04a', '#fff0c0', '#b8a070', 'leaf'), av=('#5a3a28', '#8a2c34', '#f0b83a', '#ffe8b0', '#d8a83a', 'wheat'), pq=('#4a2c1c', '#c8702a', '#8a2a1c', '#ffd08a', '#d8a83a', 'pumpkin'), al=('#5a3420', '#e07a2a', '#ffd24a', '#fff4d0', '#d8a83a', 'pumpkin')),
    'wi': dict(em=('#6a5446', '#c83a4a', '#ffffff', '#d8f0ff', '#d8dce8', 'flake'), ce=('#4a5468', '#8ac0e8', '#ffffff', '#e8f8ff', '#c8d8e8', 'flake'), av=('#5a4a5a', '#3a5a9a', '#f0f4ff', '#d8e8ff', '#e8c04a', 'flake'), pq=('#5a4438', '#2a7a78', '#ffffff', '#d8fff8', '#e8c04a', 'flake'), al=('#6a5060', '#f08ad0', '#ffffff', '#e8f4ff', '#d8dce8', 'flake')),
    'ho': dict(_=('#c8a890', '#f0c8d8', '#ff9ab8', '#fff4f8', '#e8c04a', 'heart')), 'ne': dict(_=('#2a1a1c', '#8a2a22', '#ff8a2a', '#ffe08a', '#d8a03a', 'flame')), 'en': dict(_=('#241a34', '#7a4aa8', '#e0a0ff', '#fff0ff', '#e8e0b0', 'chorus')), 'hl': dict(_=('#1e1a28', '#4a3a78', '#a89ad8', '#e8e0ff', '#b8a8d8', 'soul')), 'he': dict(_=('#1c1c24', '#2e2e3a', '#f0c040', '#fff0b0', '#f0c040', 'coin')),
    # (7.4b: the Black Market's: old leather, oiled and scuffed, whoever's in it. Made out of the coat, they came out lavender)
    'bk': dict(em=('#33251c', '#6e4a2e', '#e0b040', '#fff0b0', '#b08a48', 'key'), ce=('#26221f', '#4e4434', '#5ad0a0', '#d8fff0', '#8a8272', 'eye'), av=('#2e1f1c', '#6a3a34', '#d8a040', '#fff0c0', '#b08a48', 'coin'), pq=('#2a2422', '#5c4a3a', '#e0b878', '#ffffff', '#a8946a', 'coin')),
    'cv': dict(_=('#4a3a2c', '#7a6048', '#7ae0d0', '#d8fff8', '#c87a4a', 'crystal')), 'ft': dict(_=('#c8a070', '#f8d8e4', '#ff8ab0', '#fff8d0', '#f0c040', 'blossom')), 'cs': dict(_=('#6a5040', '#e8d8c0', '#c87a5a', '#fff4e4', '#c8a050', 'heart')), 're': dict(_=('#5a3a4a', '#6a2a8e', '#f0c040', '#fff0b0', '#f0c040', 'crown'))}
FLEECE = ('wi', 'xm', 'cs', 'ar'); HEEL = ('ro', 'qu', 'va', 'lu', 'hy', 'do', 'hw', 're', 'ny'); IRON = ('ne', 'en', 'hl', 'he', 'cv', 'st', 'dr', 'vo', 'pi', 'ws', 'bl', 'sc', 'ex', 'bk')
SKIP = ('g4', 'ha', 'kw')                                # (their feet are done already: retro_art, fits2_art.makeup; and hers in a storm goes with her greaves)


def row(s, pre):
    t = PAL.get(s)
    if t: return t.get(pre) or t.get('_') or t['em']
    q = F2.PAL.get(s, {}); r = q.get(WHO[pre]) or q.get('_') or q.get('emma')
    if not r: return ('#6a4a30', '#a87a50', '#f0d8a0', '#ffffff', '#e8c04a', 'star')
    up, low, c, li, tr = r[:5]; lum = lambda h: sum(int(h[i:i + 2], 16) for i in (1, 3, 5)); by = lambda h, k: '#%02x%02x%02x' % tuple(min(255, int(int(h[i:i + 2], 16) * k + (8 if k > 1 else 0))) for i in (1, 3, 5))
    # (5.8, the owner: "ensure the open-toed shoes they wear match their outfit. I noticed this happened with the bloodmoon outfits". The strap's the outfit's own cloth, a bit lighter if it's a dark one; the sole its other color, darker. It used to take the trim if both were dark: tan, with crimson)
    return (by(low, .55) if lum(low) > 330 else low, by(up, 1.45) if lum(up) < 260 else up, c, li, tr, r[5] if len(r) > 5 and r[5] in F.PIC else 'star')


def charm(col, light, metal, pic):
    """its picture, 8 dots across, in a metal rim"""
    im = Image.new('RGBA', (16, 16), F.rgb(metal) + (255,)); g = F.PIC[pic]; back = tuple(int(v * .38) for v in F.rgb(col))
    for y in range(1, 15):
        for x in range(1, 15): im.putpixel((x, y), back + (255,))
    n = len(g[0]); k = 2 if n <= 7 else 1; o = (16 - n * k) // 2
    for y, r in enumerate(g):
        for x, ch in enumerate(r):
            c = F.rgb(col) if ch == '#' else F.rgb(light) if ch in 'o*' else None
            if c:
                for a in range(k):
                    for b in range(k):
                        if 0 < o + x * k + a < 15 and 0 < o + y * k + b < 15: im.putpixel((o + x * k + a, o + y * k + b), c + (255,))
    return im


def fleece(col):
    import random
    r = random.Random(3); im = Image.new('RGBA', (16, 16)); c = F.rgb(col)
    for y in range(16):
        for x in range(16): v = r.randint(-26, 10); im.putpixel((x, y), tuple(max(0, min(255, q + v)) for q in c) + (255,))
    return im


def box(a, b, t):
    return {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': {f: {'uv': [0, 0, 16, 16] if t == '#oc' else [2, 2, 2 + min(12, 4 * (b[0] - a[0])), 2 + min(12, 4 * (b[1] - a[1] if f not in ('up', 'down') else b[2] - a[2]))], 'texture': t} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}


def tinted(src, col, k=1.0):
    """its own texture, in another color: the grain, stitches and scuffs stay"""
    im = Image.open(src).convert('RGBA'); px = [q for q in im.getdata() if q[3] > 8]; mean = max(24, sum(sum(q[:3]) for q in px) / 3 / max(1, len(px))); c = F.rgb(col)
    im.putdata([q if q[3] <= 8 else tuple(max(0, min(255, int(v * k * (.35 + .65 * (sum(q[:3]) / 3) / mean)))) for v in c) + (q[3],) for q in im.getdata()]); return im


# whose shoes: {a texture of them: which of the outfit's colors it takes: 1 the cloth's, 0 the dark one, 4 the metal, 2 the bright one}
CLOSED = {'em': {'em2_shoe': 1, 'em2_belt': 4}, 'ce': {'ce_shoe': 0, 'ce_boot': 1, 'ce_mitt': 2}, 'av': {'av_shoe': 1, 'av_navy_dk': 0}, 'pq': {'pq_flat': 1, 'pq_under': 0}}


def closed(A, s, pre, r, memo):
    """5.8, the owner: "Did you add closed-toe shoes for all the new outfits?" Their own pair, in the outfit's colors, with its picture on the toe (and fleece round the top of a cold one): bm:fit_<s>_<leg>, and by itself, fit_<s>_shoe_<leg>"""
    n = 0; key = f'{s}_{pre}'; T = A + 'textures/block/'
    for t, w in CLOSED.get(pre, {}).items():
        if os.path.exists(T + t + '.png'): tinted(T + t + '.png', r[w], 1.0 if w != 0 else 1.1).save(T + f'fsc_{key}_{t}.png')
    for sd in 'rl':
        for kind in ('', 'shoe_', 'shoeonly_'):
            it = A + f'items/{kind}{pre}_leg{sd}.json'; out = A + f'items/fit_{s}_{kind}{pre}_leg{sd}.json'
            if not os.path.exists(it) or not kind and os.path.exists(out) and 'fsc_' not in open(out).read(): continue
            t = open(it).read()
            def made(m):
                src = m[1]; f = A + f'models/item/{src}.json'
                if not os.path.exists(f): return m[0]
                d = json.load(open(f)); tx = d.get('textures', {}); to = f'fsc_{key}_{src}'.replace('elf/', ''); own = {}
                for k, v in tx.items():
                    b = re.sub(r'(_e|_g)$', '', v.split('/')[-1]); c = next((q for q in CLOSED[pre] if b == q), None)
                    if c: own[k] = c
                if not own: return m[0]
                if to in memo: return f'"bm:item/{to}"'
                memo[to] = 1; d = copy.deepcopy(d); d['textures'].update({k: f'bm:block/fsc_{key}_{c}' for k, c in own.items()}); shoe = {'#' + k for k, c in own.items() if CLOSED[pre][c] in (0, 1) and not c.endswith(('_dk', '_under'))}
                mine = [e for e in d['elements'] if 'rotation' not in e and any(q['texture'] in shoe for q in e['faces'].values()) and e['to'][0] - e['from'][0] > 1.2]
                if mine:
                    low = min(e['from'][1] for e in mine); toe = max((e for e in mine if e['from'][1] < low + 1.6), key=lambda e: (-round(e['from'][2], 1), e['to'][1])); a, b = toe['from'], toe['to']; cx = (a[0] + b[0]) / 2; k = (b[0] - a[0]) / 2.3
                    over = max([e['from'][2] for e in mine if e is not toe and e['to'][1] > b[1] + .2 and e['from'][2] > a[2] + .1] and [min(e['from'][2] for e in mine if e is not toe and e['to'][1] > b[1] + .2 and e['from'][2] > a[2] + .1)] or [b[2]]); z = a[2] + .08; w = min(1.05 * k, max(.5, over - z))
                    d['textures']['oc'] = f'bm:block/fso_{key}_c'; d['elements'].append(box((cx - w / 2, b[1] - .04, z), (cx + w / 2, b[1] + .12, z + w), '#oc'))
                    if s in FLEECE:
                        top = max(mine, key=lambda e: e['to'][1]); a, b = top['from'], top['to']; d['textures']['of'] = 'bm:block/fso_fleece'; d['elements'].append(box((a[0] - .16, b[1] - .5, a[2] - .16), (b[0] + .16, b[1] + .1, b[2] + .16), '#of'))
                json.dump(d, open(A + f'models/item/{to}.json', 'w'), separators=(',', ':')); return f'"bm:item/{to}"'
            q = re.sub(r'"bm:item/((?:elf/)?[a-z0-9_]+)"', made, t)
            if q != t: open(out, 'w').write(q); n += 1
    return n


def boots(A, s, pre, r, memo):
    """6.4, the owner: "I would actually recommend snowboots to match every unique follower outfit as opposed to locking her to the vorn outfit here": her snow boots, rain boots and walking boots in the outfit's own colors, on her and by themselves: bm:fit_<s>_snow_<leg>, .._snowoff_<leg>"""
    n = 0; key = f'{s}_{pre}'; T = A + 'textures/block/'; cols = {'snow': r[1], 'rain': r[1], 'trek': r[0], 'treklace': r[2], 'treksole': r[4], 'trim': r[4]}
    for kind in ('snow', 'rain', 'trek', 'snowoff', 'rainoff', 'trekoff'):
        for sd in 'rl':
            it = A + f'items/{kind}_{pre}_leg{sd}.json'
            if not os.path.exists(it): continue
            t = open(it).read()
            def made(m):
                src = m[1]; to = f'fsb_{key}_{src}'.replace('elf/', '')
                if to in memo: return f'"bm:item/{to}"'
                d = json.load(open(A + f'models/item/{src}.json')); hit = False
                for k, v in d['textures'].items():
                    q = re.fullmatch(r'bm:block/shoe_([a-z]+)_' + pre, v)
                    if q and q[1] in cols:
                        if f'{key}_{q[1]}' not in memo: memo[f'{key}_{q[1]}'] = 1; tinted(T + f'shoe_{q[1]}_{pre}.png', cols[q[1]]).save(T + f'fsb_{key}_{q[1]}.png')
                        d['textures'][k] = f'bm:block/fsb_{key}_{q[1]}'; hit = True
                if not hit: return m[0]
                memo[to] = 1; json.dump(d, open(A + f'models/item/{to}.json', 'w'), separators=(',', ':')); return f'"bm:item/{to}"'
            q = re.sub(r'"bm:item/((?:elf/)?%s_%s_leg[rl][a-z0-9_]*)"' % (kind, pre), made, t)
            if q != t: open(A + f'items/fit_{s}_{kind}_{pre}_leg{sd}.json', 'w').write(q); n += 1
    return n


def treads(A, only=None):
    """7.4c, the owner: "toe prints aren't visible on open toed shoes with grime". They were a dark brown, on soles as dark as they were (most outfits'), and a thirtieth of a pixel over them. Well clear of the sole now; and on a dark one, they're dust"""
    L = lambda im: sum(im.convert('RGB').resize((1, 1), Image.BOX).getpixel((0, 0)))
    for g in (1, 2, 3):
        im = Image.open(A + f'textures/block/shoe_tread_{g}.png').convert('RGBA'); q = im.copy(); q.putdata([(min(255, r * 2 + 62), min(255, r2 * 2 + 66), min(255, b * 2 + 64), min(255, int(al * 1.25) + 30) if al else 0) for r, r2, b, al in im.getdata()]); q.save(A + f'textures/block/shoe_treadl_{g}.png')
        for p in glob.glob(A + f'models/item/tread{g}_*.json'):
            m = json.load(open(p)); top = max(e['to'][1] for e in m['elements']); up = 8.45 + g * .004 - top
            if up > .01:
                for e in m['elements']: e['from'][1] = round(e['from'][1] + up, 4); e['to'][1] = round(e['to'][1] + up, 4)
                json.dump(m, open(p, 'w'), separators=(',', ':'))
            m['textures'] = {k: v.replace('shoe_tread_', 'shoe_treadl_') for k, v in m['textures'].items()}; json.dump(m, open(p.replace(f'tread{g}_', f'treadl{g}_'), 'w'), separators=(',', ':'))
    seen = {}
    for p in glob.glob(A + 'items/*off_*_leg[rl].json'):
        s = open(p).read()
        if 'bm:item/tread' not in s: continue
        src = re.search(r'bm:item/([a-z0-9_]*(?:sandal|flip|lace)off_\w+)', s)
        if not src or not os.path.exists(A + f'models/item/{src[1]}.json'): continue
        m = json.load(open(A + f'models/item/{src[1]}.json')); t = m['textures'][m['elements'][0]['faces']['up']['texture'][1:]].split(':')[-1]
        if t not in seen: seen[t] = os.path.exists(A + f'textures/{t}.png') and L(Image.open(A + f'textures/{t}.png')) < 300
        w = re.sub(r'bm:item/treadl?', 'bm:item/treadl' if seen[t] else 'bm:item/tread', s)
        if w != s: open(p, 'w').write(w)


def apply(root, only=None):
    A = root + '/assets/bm/'; T = A + 'textures/block/'; n = 0
    for f in () if only else glob.glob(A + 'models/item/fso_*.json') + glob.glob(A + 'models/item/fsb_*.json') + glob.glob(A + 'items/fit_*_snow*_leg*.json') + glob.glob(A + 'items/fit_*_rain*_leg*.json') + glob.glob(A + 'items/fit_*_trek*_leg*.json') + [q for q in glob.glob(A + 'models/item/fsc_*.json')] + [q for q in glob.glob(A + 'items/fit_*_leg[rl].json') if re.match(r'fit_[a-z0-9]{2}_(shoe_|shoeonly_)?(em|ce|av|pq)_leg', os.path.basename(q)) and 'fsc_' in open(q).read()] + glob.glob(A + 'items/fit_*_sandal*_*.json') + glob.glob(A + 'items/fit_*_lace*_*.json') + glob.glob(A + 'items/fit_*_flip*_*.json'):
        if re.match(r'(fso_|fsc_|fit_[a-z0-9]{2}_(?:shoe_|shoeonly_)?(?:em|ce|av|pq)_leg|fit_(?!g4|ha)[a-z0-9]+_(sandal|lace|flip|snow|rain|trek)(off)?_|fsb_)', os.path.basename(f)): os.remove(f)
    have = sorted({(m[1], m[2]) for f in glob.glob(A + 'items/fit_*_body*.json') if (m := re.fullmatch(r'fit_([a-z0-9]{2})_(?:casual_|relax_)?(em|ce|av|pq|al)_body.*\.json', os.path.basename(f)))} | ({('re', 'pq')} if os.path.exists(A + 'items/pq_body_r.json') else set()))
    memo = {}
    for s, pre in have:
        if s in SKIP or only and s not in only: continue
        r = row(s, pre); key = f'{s}_{pre}'
        SA._leather(r[0], 71, True).save(T + f'fso_{key}_0.png'); SA._leather(r[1], 72, True).save(T + f'fso_{key}_1.png'); SA._leather(r[2] if s != 'bk' else {'em': '#8a5a34', 'ce': '#5c5648', 'av': '#7a4038', 'pq': '#4a3a2e'}[pre], 74, True).save(T + f'fso_{key}_2.png'); charm(*r[2:6]).save(T + f'fso_{key}_c.png')
        if s in FLEECE: fleece('#f4f0ec').save(T + 'fso_fleece.png')
        if s in IRON or s in HEEL: SA._leather(r[4], 73, False).save(T + f'fso_{key}_m.png')
        if s != 're': n += closed(A, s, pre, r, memo)
        n += boots(A, s, pre, r, memo)
        for kind in ('sandal', 'lace', 'flip', 'sandaloff', 'laceoff', 'flipoff'):
            for sd in 'rl':
                it = A + f'items/{kind}_{pre}_leg{sd}.json'
                if not os.path.exists(it): continue
                t = open(it).read()
                def made(m):
                    src = m[1]; to = f'fso_{key}_{src}'.replace('elf/', '')
                    if to not in memo:
                        memo[to] = 1; d = json.load(open(A + f'models/item/{src}.json')); els = copy.deepcopy(d['elements']); tk = lambda e: next(iter(e['faces'].values()))['texture']
                        d['textures'] = {k: ({'bm:block/shoe_%s_0' % pre: f'bm:block/fso_{key}_0', 'bm:block/shoe_%s_1' % pre: f'bm:block/fso_{key}_1', 'bm:block/shoe_%s_2' % pre: f'bm:block/fso_{key}_2', 'bm:block/shoe_%s_3' % pre: f'bm:block/fso_{key}_1' if src.startswith(('strap', 'elf/strap', 'flipoff', 'elf/flipoff')) else v}.get(v, v)) for k, v in d['textures'].items()}
                        soles = {'#' + k for k, v in d['textures'].items() if v.endswith((f'fso_{key}_0', f'fso_{key}_2'))}; thong = re.match(r'(elf/)?(strap|flipoff|sole)', src); straps = [e for e in els if '#' + tk(e)[1:] in {'#' + k for k, v in d['textures'].items() if v.endswith(f'fso_{key}_1')} and 'rotation' not in e]
                        if thong:
                            post = [e for e in straps if e['to'][0] - e['from'][0] < .4 * (1 if pre != 'x' else 1) and e['to'][1] - e['from'][1] > .5]
                            if post:
                                f0 = min(post, key=lambda e: e['from'][2]); a, b = f0['from'], f0['to']; cx = (a[0] + b[0]) / 2; k = (b[0] - a[0]) / .22; d['textures']['oc'] = f'bm:block/fso_{key}_c'; els.append(box((cx - .42 * k, b[1] - .02 * k, a[2] - .12 * k), (cx + .42 * k, b[1] + .16 * k, a[2] + .68 * k), '#oc'))
                            k = 1
                            for e in [e for e in els if tk(e) in soles]:
                                p, q = e['from'], e['to']; g = .07; rot = {'rotation': e['rotation']} if 'rotation' in e else {}
                                if s in FLEECE: d['textures']['of'] = 'bm:block/fso_fleece'; els.append(dict(box((p[0] - g, q[1] - .1, p[2] - g), (q[0] + g, q[1] + .03, q[2] + g), '#of'), **rot))
                                if s in HEEL: d['textures']['om'] = f'bm:block/fso_{key}_m'; els.append(dict(box((p[0] - .05, p[1] + .1, p[2] - .05), (q[0] + .05, p[1] + .22, q[2] + .05), '#om'), **rot))
                        elif straps:
                            big = [e for e in straps if e['to'][0] - e['from'][0] > 1.2]; f0 = min(big or straps, key=lambda e: e['from'][2]); a, b = f0['from'], f0['to']; cx = (a[0] + b[0]) / 2; k = (b[0] - a[0]) / 2.34
                            d['textures']['oc'] = f'bm:block/fso_{key}_c'; els.append(box((cx - .62 * k, b[1] - .1 * k, a[2] - .28 * k), (cx + .62 * k, b[1] + .16 * k, a[2] + .9 * k), '#oc')); els.append(box((cx - .5 * k, a[1] + .12 * k, a[2] - .14 * k), (cx + .5 * k, b[1] + .05 * k, a[2] + .05 * k), '#oc'))
                            up = max(big or straps, key=lambda e: e['to'][1]); ua, ub = up['from'], up['to']
                            if s in FLEECE: d['textures']['of'] = 'bm:block/fso_fleece'; g = .16 * k; els += [box((ua[0] - g, ub[1] - .12 * k, ua[2] - g), (ub[0] + g, ub[1] + .42 * k, ub[2] + g), '#of'), box((a[0] - g, b[1] - .16 * k, a[2] - g * .4), (b[0] + g, b[1] + .1 * k, a[2] + g), '#of')]
                            if s in IRON: d['textures']['om'] = f'bm:block/fso_{key}_m'; g = .07 * k; els += [box((ub[0] - .06 * k, ub[1] - .42 * k, (ua[2] + ub[2]) / 2 - .26 * k), (ub[0] + g + .1 * k, ub[1] + .06 * k, (ua[2] + ub[2]) / 2 + .26 * k), '#om'), box((ua[0] - g - .1 * k, ub[1] - .42 * k, (ua[2] + ub[2]) / 2 - .26 * k), (ua[0] + .06 * k, ub[1] + .06 * k, (ua[2] + ub[2]) / 2 + .26 * k), '#om')]
                            if s in HEEL:                                                    # (gold piping along the sole)
                                d['textures']['om'] = f'bm:block/fso_{key}_m'
                                for e in [e for e in els if tk(e) in soles]: p, q = e['from'], e['to']; els.append(box((p[0] - .05 * k, p[1] + .1 * k, p[2] - .05 * k), (q[0] + .05 * k, p[1] + .22 * k, q[2] + .05 * k), '#om'))
                        d['elements'] = els; json.dump(d, open(A + f'models/item/{to}.json', 'w'), separators=(',', ':'))
                    return f'"bm:item/{to}"'
                q = re.sub(r'"bm:item/((?:elf/)?(?:%s)_%s_leg[rl][a-z0-9_]*)"' % ('strap|sole[0-9]+' if kind == 'flip' else kind, pre), made, t)
                if q == t: continue
                open(A + f'items/fit_{s}_{kind}_{pre}_leg{sd}.json', 'w').write(q); n += 1
    treads(A, only)
    print(f'open_art: {n} open-toed shoes for {len(have)} outfits'); return n


if __name__ == '__main__': apply(os.path.join(HERE, 'out_p2', 'BlackMarket_RP'))
