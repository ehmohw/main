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
WHO = {'em': 'emma', 'ce': 'celi', 'av': 'ava', 'pq': 'pearlq', 'al': 'allie'}
# the seasons', and the places': sole, strap, charm's color, its light, metal, picture. (Everybody else's come out of their outfit's own row, fits2_art.PAL)
PAL = {
    'sp': dict(em=('#d8b48a', '#8fd07a', '#ff9ac8', '#fff4fa', '#f0c040', 'daisy'), ce=('#c8b8a0', '#a8c8f0', '#c8a0f0', '#ffffff', '#d8dce8', 'wisteria'), av=('#d0b088', '#c8a8e8', '#f8e8ff', '#ffe08a', '#e8c04a', 'wisteria'), pq=('#d8b080', '#7ad8c0', '#ff9a8a', '#fff0d8', '#f0c040', 'blossom'), al=('#e0b8a0', '#ff9ad0', '#ffffff', '#ffe23a', '#f0c040', 'daisy')),
    'su': dict(em=('#c89a64', '#ffd23c', '#ff7a4a', '#fff4c8', '#f0c040', 'sun'), ce=('#a88a68', '#f2f6fa', '#4a9ae0', '#d8f0ff', '#c8d0dc', 'shell'), av=('#c8a070', '#f8f0dc', '#2ac0c0', '#d8fff8', '#e8c04a', 'shell'), pq=('#b88050', '#ff7a5a', '#ffe08a', '#ffffff', '#f0c040', 'palm'), al=('#e0a878', '#ff5a9a', '#ffe23a', '#ffffff', '#f0c040', 'sun')),
    'au': dict(em=('#5a3420', '#b8481e', '#f0a03a', '#ffe0a0', '#c88a2a', 'leaf'), ce=('#4a3426', '#7a3a24', '#e8c04a', '#fff0c0', '#b8a070', 'leaf'), av=('#5a3a28', '#8a2c34', '#f0b83a', '#ffe8b0', '#d8a83a', 'wheat'), pq=('#4a2c1c', '#c8702a', '#8a2a1c', '#ffd08a', '#d8a83a', 'pumpkin'), al=('#5a3420', '#e07a2a', '#ffd24a', '#fff4d0', '#d8a83a', 'pumpkin')),
    'wi': dict(em=('#6a5446', '#c83a4a', '#ffffff', '#d8f0ff', '#d8dce8', 'flake'), ce=('#4a5468', '#8ac0e8', '#ffffff', '#e8f8ff', '#c8d8e8', 'flake'), av=('#5a4a5a', '#3a5a9a', '#f0f4ff', '#d8e8ff', '#e8c04a', 'flake'), pq=('#5a4438', '#2a7a78', '#ffffff', '#d8fff8', '#e8c04a', 'flake'), al=('#6a5060', '#f08ad0', '#ffffff', '#e8f4ff', '#d8dce8', 'flake')),
    'ho': dict(_=('#c8a890', '#f0c8d8', '#ff9ab8', '#fff4f8', '#e8c04a', 'heart')), 'ne': dict(_=('#2a1a1c', '#8a2a22', '#ff8a2a', '#ffe08a', '#d8a03a', 'flame')), 'en': dict(_=('#241a34', '#7a4aa8', '#e0a0ff', '#fff0ff', '#e8e0b0', 'chorus')), 'hl': dict(_=('#1e1a28', '#4a3a78', '#a89ad8', '#e8e0ff', '#b8a8d8', 'soul')), 'he': dict(_=('#1c1c24', '#2e2e3a', '#f0c040', '#fff0b0', '#f0c040', 'coin')),
    'cv': dict(_=('#4a3a2c', '#7a6048', '#7ae0d0', '#d8fff8', '#c87a4a', 'crystal')), 'ft': dict(_=('#c8a070', '#f8d8e4', '#ff8ab0', '#fff8d0', '#f0c040', 'blossom')), 'cs': dict(_=('#6a5040', '#e8d8c0', '#c87a5a', '#fff4e4', '#c8a050', 'heart')), 're': dict(_=('#5a3a4a', '#6a2a8e', '#f0c040', '#fff0b0', '#f0c040', 'crown'))}
FLEECE = ('wi', 'xm', 'cs', 'ar'); HEEL = ('ro', 'qu', 'va', 'lu', 'hy', 'do', 'hw', 're', 'ny'); IRON = ('ne', 'en', 'hl', 'he', 'cv', 'st', 'dr', 'vo', 'pi', 'ws', 'bl', 'sc', 'ex')
SKIP = ('g4', 'ha', 'kw')                                # (their feet are done already: retro_art, fits2_art.makeup; and hers in a storm goes with her greaves)


def row(s, pre):
    t = PAL.get(s)
    if t: return t.get(pre) or t.get('_') or t['em']
    q = F2.PAL.get(s, {}); r = q.get(WHO[pre]) or q.get('_') or q.get('emma')
    if not r: return ('#6a4a30', '#a87a50', '#f0d8a0', '#ffffff', '#e8c04a', 'star')
    up, low, c, li, tr = r[:5]; dark = lambda h: '#%02x%02x%02x' % tuple(int(int(h[i:i + 2], 16) * .55) for i in (1, 3, 5)); lum = lambda h: sum(int(h[i:i + 2], 16) for i in (1, 3, 5))
    strap = up if lum(up) > 170 else low if lum(low) > 170 else tr; return (dark(tr if lum(tr) > lum(low) else low), strap, c, li, tr, r[5] if len(r) > 5 and r[5] in F.PIC else 'star')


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


def apply(root):
    A = root + '/assets/bm/'; T = A + 'textures/block/'; n = 0
    for f in glob.glob(A + 'models/item/fso_*.json') + glob.glob(A + 'items/fit_*_sandal*_*.json') + glob.glob(A + 'items/fit_*_lace*_*.json') + glob.glob(A + 'items/fit_*_flip*_*.json'):
        if re.match(r'(fso_|fit_(?!g4|ha)[a-z0-9]+_(sandal|lace|flip)(off)?_)', os.path.basename(f)): os.remove(f)
    have = sorted({(m[1], m[2]) for f in glob.glob(A + 'items/fit_*_body*.json') if (m := re.fullmatch(r'fit_([a-z0-9]{2})_(?:casual_|relax_)?(em|ce|av|pq|al)_body.*\.json', os.path.basename(f)))} | ({('re', 'pq')} if os.path.exists(A + 'items/pq_body_r.json') else set()))
    memo = {}
    for s, pre in have:
        if s in SKIP: continue
        r = row(s, pre); key = f'{s}_{pre}'
        SA._leather(r[0], 71, True).save(T + f'fso_{key}_0.png'); SA._leather(r[1], 72, True).save(T + f'fso_{key}_1.png'); SA._leather(r[2], 74, True).save(T + f'fso_{key}_2.png'); charm(*r[2:6]).save(T + f'fso_{key}_c.png')
        if s in FLEECE: fleece('#f4f0ec').save(T + 'fso_fleece.png')
        if s in IRON or s in HEEL: SA._leather(r[4], 73, False).save(T + f'fso_{key}_m.png')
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
    print(f'open_art: {n} open-toed shoes for {len(have)} outfits'); return n


if __name__ == '__main__': apply(os.path.join(HERE, 'out_p2', 'BlackMarket_RP'))
