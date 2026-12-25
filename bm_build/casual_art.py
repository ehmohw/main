"""[feet] AVA, AT HOME. (The owner: "Give Ava a slightly more casual outfit that she can change into for home life. She changes into it if a shoe rack is available and can keep it as a follower".) No crown, no gloves, no nine tiers
of ballgown: a day dress to the calf in the color her gown is, a cream cardigan with the sleeves pushed up, and a ribbon on her bun. Each part of hers in each color gets a twin, and the mod changes one for the other (life/Footwear):
    bm:casual_<part>                       the part
    bm:casualw_ casualp_ casualr_ casuall_<body>   the same dress sitting down (seat_art: waist, pool, over each leg)
apply(root) is run by gen_rp at the end of its build; on its own (python3 casual_art.py) it does the same to the pack already built, and says so in its stamp."""
import copy, glob, json, math, os, random
from PIL import Image
from rigkit import el, chain
import ava_art as V, seat_art

CROWN = {'av_gold', 'av_blue', 'av_green', 'av_violet'}


def _knit():
    rnd = random.Random(71); im = Image.new('RGBA', (32, 32))
    for y in range(32):
        for x in range(32):
            v = rnd.randint(-4, 4) + (-14 if x % 4 == 0 else 0) + (-8 if (y + (x % 4 > 1)) % 3 == 0 else 0); im.putpixel((x, y), (244 + min(v, 8), 234 + v, 214 + v, 255))
    return im


def _parts():
    """what each part's made of; keys as in her gown's own models, so the colors follow"""
    M = {}; pv = V.PIVOT['body']; K = 'av_knit'
    T = []                                                                        # the dress: from the sash to the calf, a soft bell and no more
    for i in range(6):
        y1, y0 = 13.4 - i * 1.75, 13.4 - (i + 1) * 1.75 - 0.12; t = (i + 1) / 6; T.append((y0, y1, 3.35 + 1.75 * t ** 0.9, 2.45 + 1.5 * t ** 0.9))
    skirt, body = [], []
    for i, (y0, y1, w, d) in enumerate(T): (body if y0 >= V.SKIRT_CUT else skirt).append(el((-w, y0, -d), (w, y1, d), 'av_skirt', pv, shift=(0.2 * i, 0.3 * i)))
    y0, _, w, d = T[-1]; skirt.append(el((-w - 0.05, y0, -d - 0.05), (w + 0.05, y0 + 0.35, d + 0.05), 'av_navy_dk', pv))
    body += [el((-3.3, 13.2, -2.45), (3.3, 14.1, 2.45), 'av_navy_dk', pv), el((-3.2, 14.0, -2.25), (3.2, 21.4, 2.2), 'av_navy', pv, shift=(0.3, 0.2)),
             el((-1.7, 21.3, -2.2), (1.7, 22.5, 1.6), 'av_skin', pv), el((-1.3, 22.3, -1.3), (1.3, 24.9, 1.3), 'av_skin', pv),
             el((-1.5, 20.4, -2.3), (1.5, 21.5, -2.2), 'av_skin', pv, faces=('north', 'up')), el((-0.35, 19.7, -2.42), (0.35, 20.5, -2.2), 'av_violet', pv), el((-0.95, 20.4, -2.36), (0.95, 20.6, -2.22), 'av_gold', pv),
             # the cardigan, open down the front
             el((-3.65, 12.2, 1.6), (3.65, 22.3, 2.6), K, pv), el((-3.65, 12.2, -2.2), (-3.1, 22.3, 1.7), K, pv, shift=(0.2, 0.3)), el((3.1, 12.2, -2.2), (3.65, 22.3, 1.7), K, pv, shift=(0.6, 0.3)),
             el((-3.65, 12.2, -2.62), (-1.75, 21.9, -2.1), K, pv, shift=(0.4, 0.1)), el((1.75, 12.2, -2.62), (3.65, 21.9, -2.1), K, pv, shift=(0.1, 0.5)),
             el((-3.6, 21.6, -2.5), (-1.6, 22.5, 2.5), K, pv), el((1.6, 21.6, -2.5), (3.6, 22.5, 2.5), K, pv), el((-1.7, 22.0, 1.3), (1.7, 22.9, 2.45), K, pv)]
    for y in (14.2, 16.4, 18.6): body.append(el((-2.2, y, -2.72), (-1.95, y + 0.4, -2.6), 'av_navy_dk', pv))
    M['av_body'], M['av_skirt'] = body, skirt
    P = V.PIVOT['pool']; M['av_pool'] = [el((-7.4, 0.02, -6.4), (7.4, 0.6, 6.6), 'av_skirt', P), el((-6.4, 0.6, -5.4), (6.4, 1.2, 5.6), 'av_skirt', P, shift=(0.4, 0.3)), el((-5.2, 1.2, -4.3), (5.2, 1.8, 4.5), 'av_skirt', P, shift=(0.8, 0.6)), el((-7.45, 0.02, -6.45), (7.45, 0.26, 6.65), 'av_navy_dk', P)]
    for sx, r in ((1, 'r'), (-1, 'l')):
        p = V.PIVOT['arm' + r]; M['av_arm' + r] = chain([(p[0], p[1] + 0.2, 0), (sx * 4.7, 18.6, 0)], [2.45], 2.45, K, p, V.FRONT, ext=0.3)
        p = V.PIVOT['fore' + r]; wx, wy = sx * 4.9, 14.4
        M['av_fore' + r] = chain([(p[0], p[1], 0), (wx, wy, 0)], [1.75], 1.75, 'av_skin', p, V.FRONT, ext=0.25) + [el((p[0] - 1.3, p[1] - 1.7, -1.3), (p[0] + 1.3, p[1] + 0.5, 1.3), K, p), el((p[0] - 1.38, p[1] - 2.0, -1.38), (p[0] + 1.38, p[1] - 1.5, 1.38), K, p, shift=(0.5, 0.2)),
            el((wx - 0.95, wy - 1.9, -1.05), (wx + 0.95, wy + 0.2, 0.95), 'av_skin', p), el((wx - 0.85, wy - 2.3, -1.1), (wx + 0.85, wy - 1.6, -0.6), 'av_skin', p)]
        p = V.PIVOT['leg' + r]; cx = p[0]                                          # (bare shins under a day dress; the slippers are the same)
        M['av_leg' + r] = [el((cx - 1.1, 0.0, -2.2), (cx + 1.1, 1.0, 1.0), 'av_shoe', p), el((cx - 0.9, 0.0, -3.0), (cx + 0.9, 0.7, -2.1), 'av_shoe', p, shift=(0.5, 0.5)), el((cx - 0.9, 0.8, -1.0), (cx + 0.9, 6.0, 0.9), 'av_skin', p)]
    return M


def _bow():
    """round the bun, where the crown was: a ribbon, and its two ends"""
    p = V.PIVOT['head']; y = p[1] + 8.5; bx, bz = -2.6, 1.0; K = 'av_ice'
    return [el((bx - 2.05, y, bz - 2.05), (bx + 2.05, y + 0.6, bz + 2.05), K, p), el((bx + 0.3, y - 0.3, bz - 2.8), (bx + 2.3, y + 1.3, bz - 2.0), K, p, rot=('z', 14, (bx, y + 0.4, bz))), el((bx - 2.3, y - 0.3, bz - 2.8), (bx - 0.3, y + 1.3, bz - 2.0), K, p, rot=('z', -14, (bx, y + 0.4, bz))),
            el((bx - 0.45, y - 0.05, bz - 2.95), (bx + 0.45, y + 0.95, bz - 1.95), 'av_navy_dk', p)]


def pocket(root):
    """a shoe, or a sock, as a thing in your hand: as big as any other (they're made where they go on a leg, down in a corner). Only how it's held: what stands on a rack or lies on a floor is drawn as it was"""
    import glob, json, os, re
    A = root + '/assets/bm/'; n = 0
    for it in glob.glob(A + 'items/*.json'):
        if not re.match(r'(sandaloff|flipoff|slipperoff|shoeonly)_\w+$|(sock|stripe|fuzzy|long)down_\w+$', os.path.basename(it)[:-5]): continue
        ms = [m for m in re.findall(r'"bm:(item/[^"]+)"', open(it).read()) if os.path.exists(A + 'models/' + m + '.json')]
        if not ms: continue
        first = json.load(open(A + 'models/' + ms[0] + '.json')); e = first.get('elements')
        if not e: continue
        lo = [min(min(b['from'][k], b['to'][k]) for b in e) for k in range(3)]; hi = [max(max(b['from'][k], b['to'][k]) for b in e) for k in range(3)]
        big = max(h - l for h, l in zip(hi, lo)); mid = [(h + l) / 2 - 8 for h, l in zip(hi, lo)]
        def way(rx, ry, size, dy=0):
            s = min(4, size / big); a, b = math.radians(rx), math.radians(ry); x, y, z = (v * s for v in mid)
            x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b); y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
            return {'rotation': [rx, ry, 0], 'translation': [round(-x, 3), round(dy - y, 3), round(-z, 3)], 'scale': [round(s, 3)] * 3}
        d = {'gui': way(25, 215, 12.5), 'ground': way(0, 0, 6, 3), 'thirdperson_righthand': way(0, 180, 6, 2), 'thirdperson_lefthand': way(0, 180, 6, 2), 'firstperson_righthand': way(8, 200, 7, 2.5), 'firstperson_lefthand': way(8, 160, 7, 2.5)}
        for m in ms:
            p = A + 'models/' + m + '.json'; j = json.load(open(p)); j['display'] = {**(j.get('display') or {}), **d}; json.dump(j, open(p, 'w'), separators=(',', ':'))
        n += 1
    print('casual_art:', n, 'shoes and socks to hold')


def apply(root):
    A = root + '/assets/bm/'; P = _parts(); n = 0; made = {}; bow = _bow()
    _knit().save(A + 'textures/block/casual_knit.png')
    plain = {}
    for q in glob.glob(A + 'models/item/av_body*.json'): plain.update(json.load(open(q)).get('textures', {})) if '_g' not in q and '_c' not in q else None
    base = {k: f'bm:block/{k}' for k in ('av_navy', 'av_navy_dk', 'av_skirt', 'av_skin', 'av_ice', 'av_gold', 'av_violet', 'av_shoe')}; base['av_knit'] = 'bm:block/casual_knit'
    def tex(name, var):
        t = base[name]; return t + var if var and os.path.exists(A + 'textures/' + t[3:] + var + '.png') else t
    def save(name, els, var, j):
        used = {f['texture'][1:] for e in els for f in e['faces'].values()}; t = {k: j['textures'].get(k) or tex(k, var) for k in used}; t['particle'] = next(iter(t.values()))
        m = dict({k: v for k, v in j.items() if k in ('display', 'gui_light')}, textures=t, elements=els); json.dump(m, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':')); return m
    for part, els in P.items():
        for it in sorted(glob.glob(A + f'items/{part}.json') + glob.glob(A + f'items/{part}_c[0-9].json')):
            name = os.path.basename(it)[:-5]; var = name[len(part):]; j = {'display': json.load(open(A + f'models/item/{part}.json')).get('display', {}), 'textures': {}}
            j = {k: v for k, v in j.items() if v or k == 'textures'}; m = save('casual_' + name, copy.deepcopy(els), var, j)
            json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/casual_{name}'}}, open(A + f'items/casual_{name}.json', 'w')); n += 1
            if part != 'av_body': continue
            whole = seat_art._split('av', m)
            for pre, x in zip(('casualw_', 'casualp_', 'casualr_', 'casuall_'), whole):
                if pre == 'casualp_':
                    for e in x['elements']:
                        for v in (e['from'], e['to']): v[0] = round(8 + (v[0] - 8) * 0.84, 3); v[2] = round(8 + (v[2] - 8) * 0.84, 3)
                json.dump(x, open(A + f'models/item/{pre}{name}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{pre}{name}'}}, open(A + f'items/{pre}{name}.json', 'w')); n += 1
    def head(m):
        if m in made: return made[m]
        p = m.split(':')[1]; made[m] = m; f = f'{A}models/{p}.json'
        if not os.path.exists(f): return m
        j = json.load(open(f))
        if not CROWN & set(j.get('textures', {})): return m
        els = [e for e in j['elements'] if not {x['texture'][1:] for x in e['faces'].values()} & CROWN] + copy.deepcopy(bow); var = next((v for v in (f'_c{i}' for i in range(1, 8)) if p.endswith(v) or v + '_' in p), '')
        o = 'casual_' + p.rsplit('/', 1)[1]; save(o, els, var, j); made[m] = 'bm:item/' + o; return made[m]
    def walk(x):
        if isinstance(x, dict):
            if isinstance(x.get('model'), str): x['model'] = head(x['model'])
            for v in x.values(): walk(v)
        elif isinstance(x, list):
            for v in x: walk(v)
        return x
    for it in sorted(glob.glob(A + 'items/av_head*.json')):
        name = os.path.basename(it)[:-5]
        if '_g' in name: continue
        json.dump(walk(json.load(open(it))), open(A + f'items/casual_{name}.json', 'w'), separators=(',', ':')); n += 1
    assert len(made) > 5 and any(v != k for k, v in made.items()), 'her heads have been renamed?'
    print('casual_art:', n, "of Ava's things for the house")
    pocket(root)


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
