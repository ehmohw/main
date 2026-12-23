"""SHOES OFF. (The owner: "Emma, Celi, Ava, & Pearl will remove their footwear if they're on a beach, setting their shoes neatly beside them ... setting a shelf block on the wall by the floor can create a shoe
rack".) A shoe is drawn on its leg, so each of their legs, in every look that has shoes, gets three more items:
    bm:unshod_<leg>   the leg with a bare foot (Emma's sock goes with her shoe, Celi's boot is off to the knee, trousers are turned up)
    bm:polish_<leg>   the same, with its toenails painted: whatever color the item's custom_model_data says (its first color)
    (either with gold on, if its first flag's set: two bands round the ankle, and one round a toe)
    bm:shoe_<leg>     the shoe by itself, standing on its own sole: its middle is where the leg's axis meets the ground, so it sits on the foot exactly till it comes off
A look with nothing of the sort (Emma's Ethereal and Wraithfire greaves) gets neither, and the mod leaves its feet alone: it asks the pack what there is (life/Barefoot.can). To let somebody else take theirs off:
a line in SHOES, their legs in LEGS, a body in life/ShoePose.of, and their words in shoes.txt.
apply(root) is run by gen_rp at the end of its build; on its own (python3 shoes_art.py) it does the same to the pack already built, and says so in its stamp."""
import copy, glob, json, os, random
from PIL import Image
from rigkit import el

GOLD = 'bm:block/av_gold'
TWINS = ('unshod_', 'polish_', 'shoe_')
MODELS = ('foot_', 'toes0_', 'toes1_', 'toes2_', 'nails0_', 'nails1_', 'nails2_', 'shoe_')
LEGS = ('em', 'emkw', 'ce', 'av', 'pq')
# by the shoe's own texture: what comes off with it, the skin under it, what turns to skin, trousers to turn up, how high the leg is bare, half its width, the shoe's top and what shows in it
SHOES = {
    'em2_shoe':   dict(off=('em2_shoe', 'em2_belt', 'em2_white'), skin='em2_skin', bare=7.7, half=1.0, sock='em2_white', top=1.6),
    'em3_shoe_a': dict(off=('em3_shoe_a',), skin='em2_skin', roll='em3_pants_a', bare=4.2, half=0.95, top=1.3),
    'em3_sneaker': dict(off=('em3_sneaker', 'em3_white'), skin='em2_skin', roll='em3_jeans', bare=4.2, half=0.95, top=1.9),
    'ce_shoe':    dict(off=('ce_shoe', 'ce_boot', 'ce_mitt'), skin='ce_skin', bare=10.5, half=1.0, top=10.6),
    'av_shoe':    dict(off=('av_shoe',), skin='av_skin', to_skin=('av_navy_dk',), half=0.9, top=1.0),
    'pq_flat':    dict(off=('pq_flat',), skin='pq_skin', to_skin=('pq_under',), half=0.95, top=0.9),
}
HIP = {'em': (1.7, 11.0), 'emkw': (1.7, 11.0), 'ce': (1.8, 13.0), 'av': (1.5, 6.0), 'pq': (1.5, 13.0)}      # (each leg's joint: phase57_art, phase66_art, ava_art, pearl_art)
INSIDE, NAIL = 'bm:block/shoe_inside', 'bm:block/toenail'


def _inside():
    rnd = random.Random(37); im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-5, 5); im.putpixel((x, y), (46 + v, 36 + v, 34 + v, 255))
    return im


def _nail():
    """white, for the color to go on, with a shine at one corner"""
    im = Image.new('RGBA', (16, 16), (226, 226, 226, 255))
    for y in range(16):
        for x in range(16):
            if 2 <= x <= 6 and 2 <= y <= 6: im.putpixel((x, y), (255, 255, 255, 255))
            elif x > 12 or y > 12: im.putpixel((x, y), (204, 204, 204, 255))
    return im


def _plain(k): return k[:-2] if k.endswith('_g') else k                       # (Ava's ghost wears the same, in textures of its own)
def _tex(e): return {_plain(f['texture'][1:]) for f in e['faces'].values()}


def _skin(root, shoe, key, skin):
    """the skin that goes with a shoe's own texture, whatever the look: emkw__em2_shoe -> emkw__em2_skin, elf/ce_shoe_e -> elf/ce_skin_e (else the plain one)"""
    ns, p = shoe.split(':'); d, n = p.rsplit('/', 1); i = n.index(key); pre, post = n[:i], n[i + len(key):]
    for q in (f'{d}/{pre}{skin}{post}', f'{d}/{pre}{skin}', f'{d}/{skin}{post}', f'block/{skin}' + ('_g' if '_g' in post else ''), f'block/{skin}'):
        if os.path.exists(f'{root}/assets/{ns}/textures/{q}.png'): return f'{ns}:{q}'
    raise AssertionError((shoe, skin))


def foot(cx, h, pv, y=0.0, light=0):
    """heel to ball, and a lower step in front of the ankle (the toes go on the end: toes)"""
    return [el((cx - h - 0.04, y, -1.7), (cx + h + 0.04, y + 1.0, h + 0.12), 'sk', pv, shift=(0.6, 0.3), light=light), el((cx - h, y, -2.35), (cx + h, y + 0.78, -1.7), 'sk', pv, shift=(0.1, 0.8), light=light)]


def toes(cx, h, pv, k, nails, y=0.0, light=0):
    """five of them, the big one on the inside, each a little further back than the last. k: 0 still, 1 the big one up and the rest curled, 2 the other way about (a wiggle's 1, 0, 2, 0)"""
    inner = -1 if cx > 0 else 1; x = cx + inner * h; w = 2 * h; out = []
    for i, (part, far, up) in enumerate(((0.32, 0.60, 0.66), (0.19, 0.60, 0.53), (0.175, 0.50, 0.49), (0.165, 0.37, 0.46), (0.15, 0.20, 0.42))):
        x1 = x - inner * w * part; a, b = sorted((x, x1)); x = x1; z = -2.35 - far
        turn = (0, (30, -14, -16, -14, -10)[i], (-10, 16, 24, 28, 32)[i])[k]; rot = ('x', -turn, ((a + b) / 2, y + 0.2, -2.2)) if turn else None
        out.append(el((a + 0.03, y + 0.02, z), (b - 0.03, y + up, -2.2), 'sk', pv, shift=(0.15 * i, 0.4), rot=rot, light=light))
        if nails:
            m = (b - a) * 0.12; full = {f: [0, 0, 16, 16] for f in ('up', 'north', 'east', 'west')}
            out.append(el((a + m, y + up - 0.17, z - 0.05), (b - m, y + up + 0.06, z + 0.4), 'nail', pv, uv=full, faces=('up', 'north', 'east', 'west'), rot=rot, light=light))
            for f in out[-1]['faces'].values(): f['tintindex'] = 0
    return out


def _split(root, who, right, j):
    """a leg's model -> [it with a bare foot, no toes; the toes, three ways; the same with their nails painted; the shoe], or None"""
    tx = j.get('textures', {}); own = next((k for k in tx if _plain(k) in SHOES), None)
    if own is None: return None
    key = _plain(own)
    s = SHOES[key]; hx, hy = HIP[who]; cx = hx if right else -hx; pv = (cx, hy, 0.0); h = s['half']
    skin = _skin(root, tx[own], key, s['skin']); ghost = skin.endswith('_g')
    keep = [copy.deepcopy(e) for e in j['elements'] if not _tex(e) & set(s['off'])]; shoe = [copy.deepcopy(e) for e in j['elements'] if _tex(e) & set(s['off'])]
    assert shoe and len(keep) + len(shoe) == len(j['elements']), (who, key)
    low = 0.9
    for e in keep:
        for f in e['faces'].values():
            if _plain(f['texture'][1:]) in s.get('to_skin', ()): f['texture'] = '#sk'
        if s.get('roll') in _tex(e): e['from'][1] = 8 - hy + s['bare'] - 0.6                       # (turned up)
    if 'bare' in s: keep.append(el((cx - h, low, -h), (cx + h, s['bare'], h), 'sk', pv, shift=(0.2, 0.6)))
    if s.get('roll'): keep.append(el((cx - h - 0.28, s['bare'] - 0.9, -h - 0.28), (cx + h + 0.28, s['bare'] + 0.15, h + 0.28), s['roll'], pv, shift=(0.5, 0.2)))
    keep += foot(cx, h, pv)
    # the shoe, on its own: what's in it, and down onto its sole at the model's middle
    if s.get('sock'): shoe = [e for e in shoe if s['sock'] not in _tex(e)] + [el((cx - 0.8, 1.5, -0.75), (cx + 0.8, 2.25, 0.85), s['sock'], pv), el((cx - 0.62, 2.0, -0.5), (cx + 0.5, 2.6, 0.55), s['sock'], pv, rot=('y', 22.5, (cx, 2, 0)))]
    elif not ghost: shoe.append(el((cx - h * 0.78, s['top'] - 0.4, -h * 0.72), (cx + h * 0.78, s['top'] + 0.05, h * 0.82), 'in', pv))
    up = hy
    for e in shoe:
        for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[1] = round(v[1] + up, 4)
    return [_out(j, tx, keep, {'sk': skin})] + [_out(j, tx, toes(cx, h, pv, k, n), {'sk': skin, 'nail': NAIL}) for n in (False, True) for k in range(3)] + [_out(j, tx, shoe, {'in': INSIDE})]


def _out(j, tx, els, more):
    used = {f['texture'][1:] for e in els for f in e['faces'].values()}; t = {k: v for k, v in {**tx, **more}.items() if k in used}; t['particle'] = next(iter(t.values()))
    return dict(j, textures=t, elements=els)


def _gold(who, right, j):
    """(the owner: "if you gift them gold, only while they're barefoot, they will gain anklets and a toe ring") two fine bands at the ankle, with a drop hanging from one, and a ring round a toe of the right foot"""
    hx, hy = HIP[who]; cx = hx if right else -hx; h = next(v['half'] for k, v in SHOES.items() if k.startswith({'emkw': 'em'}.get(who, who)))
    return _out(j, {}, _bands(cx, h + 0.13, right, (cx, hy, 0.0)), {'g': GOLD})


def _bands(cx, h, right, pv, y=0.0):
    inner = -1 if cx > 0 else 1; out = -inner; up = y + 1.55; b = lambda a, z: el(a, z, 'g', pv, shift=(0.3, 0.3)); H = h - 0.13
    els = [b((cx - h, up, -h), (cx + h, up + 0.3, h)), b((cx - h + 0.04, up + 0.55, -h + 0.04), (cx + h - 0.04, up + 0.72, h - 0.04)), b((cx + out * h - 0.12, up - 0.42, -0.2), (cx + out * h + 0.12, up + 0.05, 0.12))]
    if right: x = sorted((cx + inner * (H - 2 * H * 0.32), cx + inner * (H - 2 * H * 0.51))); els.append(b((x[0], y, -2.62), (x[1], y + 0.62, -2.44)))
    return els


TINT = [{'type': 'minecraft:custom_model_data', 'index': 0, 'default': 0xE88AA8}]


def _items(A, name, d, foot_, bare, done, gold):
    """a bare leg's two items. The item's flags say what's on it: the first, gold; the second and the third, toes up or down"""
    flag = lambda i, on, off: {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': i, 'on_true': on, 'on_false': off}
    for pre, t in (('unshod_', bare), ('polish_', done)):
        m = {'type': 'minecraft:composite', 'models': [foot_, flag(1, t[1], flag(2, t[2], t[0])), flag(0, {'type': 'minecraft:model', 'model': f'bm:item/{gold}'}, {'type': 'minecraft:empty'})]}
        json.dump(dict(d, model=m), open(A + f'items/{pre}{name}.json', 'w'), separators=(',', ':'))


# (the owner, of the Keeper of Bonds: "Model feet that are only seen when she rests on a beach or has a shoe rack in her room") She's a robe with nothing under it: these hang below her hem as she floats, of the
# same light as her hands. They're made on the skirt's joint (keeper_art.PIVOT), so what the skirt does, they do; her legs, sitting, are ShoePose's.
KEEPER = dict(pv=(0.0, 7.6, 0.0), x=1.7, half=0.95, sole=-1.45, ahead=2.6, light=8)               # (ahead: so that her toes show past the hem)
def _ahead(e, by):
    e = copy.deepcopy(e)
    for v in [e['from'], e['to']] + ([e['rotation']['origin']] if 'rotation' in e else []): v[2] = round(v[2] - by, 4)
    return e


def _keeper(A):
    K = KEEPER; pv, h, y, L = K['pv'], K['half'], K['sole'], K['light']
    disp = json.load(open(A + 'models/item/kb_skirt.json')).get('display')
    for sd, cx in (('r', K['x']), ('l', -K['x'])):
        name = f'kb_leg{sd}'; j = {'display': disp} if disp else {}; tx = {'sk': 'bm:block/kb_hand', 'nail': NAIL}
        leg = [el((cx - h + 0.05, y + 0.9, -h + 0.05), (cx + h - 0.05, 4.4, h - 0.05), 'sk', pv, shift=(0.2, 0.5), light=L)] + foot(cx, h, pv, y, L)
        def save(n_, els, t=tx): json.dump(_out(j, t, [_ahead(e, K['ahead']) for e in els], {}), open(A + f'models/item/{n_}.json', 'w'), separators=(',', ':')); return {'type': 'minecraft:model', 'model': f'bm:item/{n_}'}
        f_ = save('foot_' + name, leg); bare = [save(f'toes{k}_{name}', toes(cx, h, pv, k, False, y, L)) for k in range(3)]
        done = [dict(save(f'nails{k}_{name}', toes(cx, h, pv, k, True, y, L)), tints=TINT) for k in range(3)]
        save('gold_' + name, _bands(cx, h + 0.1, sd == 'r', pv, y), {'g': GOLD})
        _items(A, name, {}, f_, bare, done, 'gold_' + name)


def apply(root):
    A = root + '/assets/bm/'; n = 0; none = []
    os.makedirs(A + 'textures/block', exist_ok=True); _inside().save(A + 'textures/block/shoe_inside.png'); _nail().save(A + 'textures/block/toenail.png')
    for who in LEGS:
        for it in sorted(glob.glob(A + f'items/{who}_leg[rl]*.json')):
            name = os.path.basename(it)[:-5]; right = name[len(who) + 4] == 'r'; d = json.load(open(it)); made = {}

            def split(m):
                if m in made: return made[m]
                ns, p = m.split(':'); r = _split(root, who, right, json.load(open(f'{root}/assets/{ns}/models/{p}.json')))
                if r is None: made[m] = None; return None
                names = []
                for pre, model in zip(MODELS, r):
                    o = p.rsplit('/', 1); o = o[0] + '/' + pre + o[1]; json.dump(model, open(f'{root}/assets/{ns}/models/{o}.json', 'w'), separators=(',', ':')); names.append(f'{ns}:{o}')
                made[m] = names; return names

            def walk(x, k):
                if isinstance(x, dict):
                    if x.get('type') in ('minecraft:model', 'model') and isinstance(x.get('model'), str):
                        x['model'] = (split(x['model']) or [x['model']] * len(MODELS))[k]
                        if 4 <= k <= 6: x['tints'] = TINT
                    for v in x.values(): walk(v, k)
                elif isinstance(x, list):
                    for v in x: walk(v, k)
                return x
            defs = [walk(copy.deepcopy(d), k)['model'] for k in range(len(MODELS))]
            if not made or None in made.values(): none.append(name); continue
            g = f'gold_{who}_leg{"r" if right else "l"}'; ns, p = next(iter(made)).split(':')
            json.dump(_gold(who, right, json.load(open(f'{root}/assets/{ns}/models/{p}.json'))), open(A + f'models/item/{g}.json', 'w'), separators=(',', ':'))
            _items(A, name, d, defs[0], defs[1:4], defs[4:7], g)
            json.dump(dict(d, model=defs[7]), open(A + f'items/shoe_{name}.json', 'w'), separators=(',', ':'))
            n += 1
    _keeper(A); n += 2
    assert n, 'no legs with shoes: have the models been renamed?'
    print('shoes_art:', n, 'legs with shoes that come off' + (f' ({", ".join(none)}: none to take off)' if none else ''))


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
