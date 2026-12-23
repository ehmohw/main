"""[skirts] A SKIRT, SEATED. (The owner: "Ensure characters with longer skirts/gowns have their clothes adjust accordingly as they sit. Ava and Celi look a bit weird due to that".) A skirt was part of the body, stiff as a bell:
sat down, it went through the floor, and leaning tipped it up behind. So each body with a skirt, in every color it comes in, gets four more items, and the mod changes one for the others while it's sitting (life/Seat):
    bm:waist_<body>           the body without its skirt
    bm:pool_<body>            the skirt round it on the ground: tiers spreading from the waist, further behind than in front. Its middle's the ground under the body
    bm:lapr_ / bm:lapl_<body> what's over each leg. Its middle's the hip, and it turns as the leg does
A body with no skirt (Emma in trousers) gets none, and is left as it is.
apply(root) is run by gen_rp at the end of its build; on its own (python3 seat_art.py) it does the same to the pack already built, and says so in its stamp."""
import copy, glob, json, math, os
from rigkit import el

def _plain(k): return k[:-2] if k.endswith('_g') else k                       # (Ava's ghost wears the same, in glass)

TWINS = ('waist_', 'pool_', 'lapr_', 'lapl_')
WAIST = {'em': 11.0, 'emkw': 11.0, 'ce': 13.0, 'av': 13.0, 'pq': 13.0, 'kb': 11.6}
# what's skirt (a texture, and how high up it still is), its cloth, its edge; tiers from the waist down (bottom, top, half its width, how far in front, how far behind);
# over a leg, from the hip down (bottom, top, how far out, over the top of it, under it); hip (x, y); and an edge round the last of each
SKIRT = {
    'em2_skirt': dict(of={'em2_skirt': 99}, cloth='em2_skirt', edge=None, pool=[(4.9, 6.9, 3.6, 2.5, 2.7), (3.2, 5.1, 4.5, 2.7, 3.9), (1.5, 3.4, 5.4, 2.8, 5.2), (0.0, 1.7, 6.3, 2.6, 6.4)],
                      lap=[(7.4, 11.6, 3.5, 1.75, 1.2), (4.6, 7.6, 4.0, 2.05, 1.35)], hip=(1.7, 11.0)),
    'ce_skirt':  dict(of={'ce_skirt': 99, 'ce_stripe': 16.7, 'ce_fur': 14.0}, cloth='ce_skirt', edge='ce_fur', pool=[(3.5, 5.3, 3.7, 2.7, 2.9), (2.1, 3.7, 4.6, 2.8, 4.0), (0.9, 2.3, 5.5, 2.8, 5.2)], brim=(6.1, 5.9),
                      lap=[(10.0, 13.6, 3.4, 1.75, 1.2), (7.2, 10.2, 3.9, 2.05, 1.3)], hip=(1.8, 13.0), stripe='ce_stripe'),
    'av_skirt':  dict(of={'av_skirt': 99, 'av_under': 99}, cloth='av_skirt', edge='av_navy_dk', pool=[(1.5, 2.9, 3.7, 2.7, 2.9), (0.6, 1.8, 5.4, 3.0, 5.0), (0.0, 0.9, 7.4, 2.8, 7.6)], hem=(7.7, 7.9),
                      lap=[(9.6, 13.4, 3.4, 1.7, 1.2), (6.2, 9.8, 4.0, 2.0, 1.4), (2.9, 6.4, 4.7, 2.25, 1.55)], hip=(1.5, 13.0), under='av_under'),
    # (the Keeper of Bonds: her tapestry goes on down over her lap, a tier of it to each fold)
    'kb_tier0':  dict(of={'kb_tier0': 99, 'kb_tier1': 99}, cloth='kb_tier0', edge='kb_gold', pool=[(1.3, 2.9, 4.3, 2.9, 3.1), (0.6, 1.7, 6.0, 3.1, 5.2), (0.0, 0.9, 7.8, 2.9, 7.4)], hem=(8.0, 7.6), tiers=((2, 3, 4), (1, 3, 5)),
                      lap=[(9.8, 13.4, 3.5, 1.8, 1.3), (6.4, 10.0, 4.1, 2.1, 1.45), (3.1, 6.6, 4.8, 2.35, 1.6)], hip=(1.7, 13.0), light=9),
    'pq_dress':  dict(of={'pq_dress': 99}, cloth='pq_dress', edge=None, pool=[(1.5, 3.1, 3.5, 2.5, 2.7), (0.0, 1.7, 4.3, 2.5, 3.9)], lap=[(10.4, 13.9, 2.9, 1.35, 1.2), (8.2, 10.6, 3.2, 1.6, 1.25)], hip=(1.5, 13.0)),
    'pq_gown':   dict(of={'pq_gown': 99, 'pq_under': 99}, cloth='pq_gown', edge='pq_gold', pool=[(1.3, 2.7, 3.7, 2.7, 2.9), (0.5, 1.6, 5.2, 2.9, 4.8), (0.0, 0.8, 7.0, 2.7, 7.2)], hem=(7.25, 7.45),
                      lap=[(9.6, 13.7, 3.2, 1.7, 1.2), (6.2, 9.8, 3.8, 1.95, 1.4), (2.9, 6.4, 4.4, 2.2, 1.55)], hip=(1.5, 13.0), under='pq_under'),
}


def _split(who, j, there=None):
    """a body's model -> (its waist, the pool, over its right leg, over its left), or None"""
    tx = j.get('textures', {}); own = {_plain(k): k for k in tx}
    s = next((v for k, v in SKIRT.items() if k in own), None)
    if s is None: return None
    W = WAIST[who]
    def cloth(e):
        t = _plain(next(iter(e['faces'].values()))['texture'][1:]); return t in s['of'] and e['to'][1] - 8 + W <= s['of'][t]
    keep = [copy.deepcopy(e) for e in j['elements'] if not cloth(e)]
    if len(keep) == len(j['elements']): return None
    c, edge, stripe, under = own[s['cloth']], own.get(s['edge']), own.get(s.get('stripe')), own.get(s.get('under'))
    def tier(els, which):
        # (her cloth's a different row of the weave on each: two units of it, drawn to fit)
        for e, k in zip(els, s.get('tiers', ((), ()))[which]):
            t = tx[c].replace('tier0', f'tier{k}'); tx[f'kb_tier{k}'] = t if there is None or there(t) else f'bm:block/kb_tier{k}'
            for f, v in e['faces'].items():
                v['texture'] = f'#kb_tier{k}'; u = v['uv']; w = min(16, abs(u[2] - u[0])); v['uv'] = [0, 0, w, 0.5 if f in ('up', 'down') and which == 0 else 2.0]
        if 'light' in s:
            for e in els: e['light_emission'] = s['light']
        return els
    # ---- on the ground
    o = (0.0, 0.0, 0.0); pool = []
    for i, (y0, y1, hw, f, b) in enumerate(s['pool']): pool.append(el((-hw, y0, -f), (hw, y1, b), c, o, shift=(0.17 * i, 0.31 * i)))
    tier(pool, 0)
    if 'brim' in s:                                                                             # (Celi's fur: puffs all round it, but where her legs are)
        rx, rz = s['brim']
        for i in range(15):
            a = math.radians(-118 + 236 * i / 14); x, z = rx * math.sin(a), rz * math.cos(a); r = 1.35 + 0.25 * math.sin(i * 2.3)
            if z < -2.6: z = -2.6
            pool.append(el((x - r, 0.0, z - r * 0.85), (x + r, 1.75 + 0.25 * math.sin(i * 1.7), z + r * 0.85), edge, o, shift=(0.13 * i, 0.4)))
    if 'hem' in s: hw, b = s['hem']; f = s['pool'][-1][3]; pool.append(el((-hw, 0.02, -f - 0.1), (hw, 0.32, b), edge, o))
    # ---- over each leg: a sheath that opens out toward the knee, the outside of it further out than the inside
    hx, hy = s['hip']; laps = []
    for sx in (1, -1):
        pv = (sx * hx, hy, 0.0); lap = []
        for i, (y0, y1, out, top, low) in enumerate(s['lap']):
            x = sorted((sx * 0.03, sx * out)); lap.append(el((x[0], y0, -top), (x[1], y1, low), c, pv, shift=(0.23 * i, 0.12 + 0.2 * i)))
            if stripe: x = sorted((sx * (1.1 + 0.3 * i), sx * (1.9 + 0.4 * i))); lap.append(el((x[0], y0, -top - 0.1), (x[1], y1, -top + 0.02), stripe, pv))
        tier(lap, 1)
        y0, _y1, out, top, low = s['lap'][-1]
        if s['edge'] == 'ce_fur': x = sorted((sx * 0.02, sx * (out + 0.4))); lap.append(el((x[0], y0 - 0.9, -top - 0.45), (x[1], y0 + 0.7, low + 0.3), edge, pv, shift=(0.3, 0.2)))
        elif edge: x = sorted((sx * 0.02, sx * (out + 0.12))); lap.append(el((x[0], y0 - 0.12, -top - 0.12), (x[1], y0 + 0.35, low + 0.1), edge, pv))
        if under: x = sorted((sx * 0.04, sx * 1.5)); lap.append(el((x[0], y0 + 0.4, -top - 0.09), (x[1], s['lap'][0][0], -top + 0.05), under, pv))
        laps.append(lap)
    def out(els):
        used = {f['texture'][1:] for e in els for f in e['faces'].values()}; t = {k: v for k, v in tx.items() if k in used}; t['particle'] = next(iter(t.values()))
        return dict(j, textures=t, elements=els)
    return tuple(out(e) for e in (keep, pool, *laps))


def apply(root):
    A = root + '/assets/bm/'; n = 0; none = []
    for who in WAIST:
        for it in sorted(glob.glob(A + f'items/{who}_body*.json')):
            name = os.path.basename(it)[:-5]; d = json.load(open(it)); made = {}

            def split(m):
                if m in made: return made[m]
                ns, p = m.split(':'); src = f'{root}/assets/{ns}/models/{p}.json'; r = _split(who, json.load(open(src)), lambda t: os.path.exists(f'{root}/assets/{t.split(":")[0]}/textures/{t.split(":")[1]}.png')) if os.path.exists(src) else None
                if r is None: made[m] = None; return None
                names = []
                for pre, model in zip(TWINS, r):
                    o = p.rsplit('/', 1); o = o[0] + '/' + pre + o[1]; json.dump(model, open(f'{root}/assets/{ns}/models/{o}.json', 'w'), separators=(',', ':')); names.append(f'{ns}:{o}')
                made[m] = names; return names

            def walk(x, k):
                if isinstance(x, dict):
                    if x.get('type') in ('minecraft:model', 'model') and isinstance(x.get('model'), str): x['model'] = (split(x['model']) or [x['model']] * 4)[k]
                    for v in x.values(): walk(v, k)
                elif isinstance(x, list):
                    for v in x: walk(v, k)
            twins = [copy.deepcopy(d) for _ in TWINS]
            for k in range(4): walk(twins[k], k)
            if not made or None in made.values(): none.append(name); continue
            for k, pre in enumerate(TWINS): json.dump(twins[k], open(A + f'items/{pre}{name}.json', 'w'), separators=(',', ':'))
            n += 1
    assert n, 'no bodies with skirts: have the models been renamed?'
    print('seat_art:', n, 'skirts that sit down' + (f' (none on {", ".join(none)})' if none else ''))


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
