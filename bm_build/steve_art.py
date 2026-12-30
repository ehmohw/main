"""5.7: STEVE. The owner: "It's literally just Steve (with the default Steve skin. But I've attached an extra skin that he can be swapped to. Also, allow the Alex skin as an option." So: a player's own six boxes and their second layer, a player's own skin
sheet on them, and a player's own way of standing about. The two default skins are read out of the game's own client jar as the pack is built (they're not in the repository); the third is the owner's (vendor/steve_owner_skin.png). A slim sheet's arms are
let out by a column. What he wears and holds is real (his own bags: life/Steve), drawn over him by the mod: armor() makes a model of each piece on each limb out of the game's own armor sheets, by reference. Prefix sv_."""
import glob, io, json, math, os, zipfile
from PIL import Image
from fol5_kit import Rig, limb, T, mix

HERE = os.path.dirname(os.path.abspath(__file__))
PIVOT = {'body': (0, 12.0, 0), 'head': (0, 24.0, 0), 'armr': (5.0, 22.0, 0), 'arml': (-5.0, 22.0, 0), 'legr': (2.0, 12.0, 0), 'legl': (-2.0, 12.0, 0)}
PARENT = {'body': None, 'head': 'body', 'armr': 'body', 'arml': 'body', 'legr': None, 'legl': None}
FACES = ('happy', 'blink', 'hurt')
BOX = {'head': ((-4, 24, -4), (0, 0), (8, 8, 8)), 'body': ((-4, 12, -2), (16, 16), (8, 12, 4)), 'armr': ((4, 12, -2), (40, 16), (4, 12, 4)), 'arml': ((-8, 12, -2), (32, 48), (4, 12, 4)), 'legr': ((0, 0, -2), (0, 16), (4, 12, 4)), 'legl': ((-4, 0, -2), (16, 48), (4, 12, 4))}
OVER = {'head': (32, 0), 'body': (16, 32), 'armr': (40, 32), 'arml': (48, 48), 'legr': (0, 32), 'legl': (0, 48)}


def jar(path):
    for j in sorted(glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/*/minecraft-client.jar')) + glob.glob(os.path.expanduser('~/bm_mc/*client*.jar')), reverse=True):
        try: return Image.open(io.BytesIO(zipfile.ZipFile(j).read('assets/minecraft/textures/' + path))).convert('RGBA')
        except KeyError: continue
    raise FileNotFoundError('the client jar (tools/setup_test_env.sh fetches it): ' + path)


def wide(im):
    """a slim sheet (arms three across) let out to four: each arm's front and back get their middle column twice"""
    if im.getpixel((54, 21))[3] and im.getpixel((55, 21))[3]: return im
    out = im.copy()
    for u, v in ((40, 16), (40, 32), (32, 48), (48, 48)):
        src = im.crop((u, v, u + 16, v + 16)); q = Image.new('RGBA', (16, 16)); put = lambda x0, w, x1, y0, y1: [q.paste(src.crop((x0 + (0, 1, 1, 2)[i], y0, x0 + (0, 1, 1, 2)[i] + 1, y1)), (x1 + i, y0)) for i in range(4)]
        q.paste(src.crop((0, 4, 4, 16)), (0, 4)); put(4, 3, 4, 4, 16); q.paste(src.crop((7, 4, 11, 16)), (8, 4)); put(11, 3, 12, 4, 16); put(4, 3, 4, 0, 4); put(7, 3, 8, 0, 4); out.paste(q, (u, v))
    return out


def faced(im, kind):
    q = im.copy()
    if kind in ('blink', 'hurt'):
        for x in (9, 10, 13, 14): q.putpixel((x, 12), tuple(int(c * .82) for c in im.getpixel((x, 11))[:3]) + (255,)); im.getpixel((x + 32, 12))[3] and q.putpixel((x + 32, 12), (0, 0, 0, 0))
    return q


def shirt(im, a, b):
    """his shirt in another color (what's blue-green in it), and his trousers"""
    q = im.copy(); px = q.load()
    for y in range(16, 64):
        for x in range(64):
            r, g, bl, al = px[x, y]
            if al and g > r + 25 and bl > r + 25: k = (g + bl) / 340; px[x, y] = tuple(min(255, int(c * k)) for c in a) + (al,)
            elif al and bl > r + 25 and bl > g + 25: k = bl / 150; px[x, y] = tuple(min(255, int(c * k)) for c in b) + (al,)
    return q


def cube(p, uv, grow=0.0, tw=64, th=64, mirror=False, at=None, size=None):
    """(from, to, uv by face) of one box of the sheet: a player's layout, front to the north"""
    (x, y, z), _, (w, h, d) = BOX[p]; (x, y, z), (w, h, d) = at or (x, y, z), size or (w, h, d); u, v = uv; K, L = 16 / tw, 16 / th; f = lambda a, b, c, e: [a * K, b * L, c * K, e * L]
    q = {'north': f(u + d, v + d, u + d + w, v + d + h), 'east': f(u, v + d, u + d, v + d + h), 'west': f(u + d + w, v + d, u + d + w + d, v + d + h), 'south': f(u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h), 'up': f(u + d + w, v + d, u + d, v), 'down': f(u + d + 2 * w, v + d, u + d + w, v)}
    if mirror: q = {k: [a[2], a[1], a[0], a[3]] for k, a in q.items()}; q['east'], q['west'] = q['west'], q['east']
    return (x - grow, y - grow, z - grow), (x + w + grow, y + h + grow, z + d + grow), q


def lefts(im):
    """a sheet from before a left limb had its own (a zombie's): its left's its right, turned round"""
    im = im.copy()
    for (u, v), (a, b) in (((40, 16), (32, 48)), ((0, 16), (16, 48))):
        if im.crop((a, b, a + 16, b + 16)).getextrema()[3][1]: continue
        q = im.crop((u, v, u + 16, v + 16)); m = Image.new('RGBA', (16, 16)); f = lambda x, y, t: m.paste(q.crop((x, y, x + 4, y + (12 if y else 4))).transpose(0), (t, y)); f(4, 4, 4); f(12, 4, 12); f(0, 4, 8); f(8, 4, 0); f(4, 0, 4); f(8, 0, 8); im.paste(m, (a, b))
    return im


BONES = ('skeleton', 'stray', 'bogged', 'wither')           # (their limbs are two across, and theirs alone: LIMB, off their own sheet)
LIMB = {'armr': ((4, 12, -1), (40, 16)), 'arml': ((-6, 12, -1), (40, 16)), 'legr': ((1, 0, -1.1), (0, 16)), 'legl': ((-3, 0, -1.1), (0, 16))}


def boned(im, over=None):
    """a skeleton's sheet, 64 by 32, on a square one: head and body where a player's are, its limbs as they are (thin() reads them there); over: a stray's rags, or a bogged one's moss - on its body's and its head's second layer, and its limbs' own (32 lower)"""
    b = Image.new('RGBA', (64, 64)); b.paste(im.crop((0, 0, 64, 32)), (0, 0))
    if over is not None:
        o = over.crop((0, 0, 32, 16)); b.paste(o, (32, 0), o); q = over.crop((0, 16, 64, 32)); b.paste(q, (0, 32), q)
    return b


def skins():
    """what else he can go as, at his own page (life/Steve.SKINS): the owner's words were "allow the Alex skin as an option", "an extra skin", "a zombie and skeleton skin", "any other mob that fits the player model 1:1". {name: sheet}"""
    e = lambda n: jar('entity/' + n + '.png') if 'player' in n or 'skeleton/' in n and 'parched' not in n else lefts(jar('entity/' + n + '.png'))
    def out(a, b): q = a.copy(); [q.paste(b.crop(x), (y0, y1), b.crop(x)) for x, (y0, y1) in (((0, 0, 32, 16), (32, 0)), ((16, 16, 40, 32), (16, 32)), ((40, 16, 56, 32), (40, 32)), ((32, 48, 48, 64), (48, 48)), ((0, 16, 16, 32), (0, 32)), ((16, 48, 32, 64), (0, 48)))]; return q
    d = {n: e('player/wide/' + n) for n in ('alex', 'ari', 'efe', 'kai', 'makena', 'noor', 'sunny', 'zuri')}
    d.update(suit=wide(Image.open(os.path.join(HERE, 'vendor', 'steve_owner_skin.png')).convert('RGBA')), zombie=e('zombie/zombie'), husk=e('zombie/husk'), drowned=out(e('zombie/drowned'), e('zombie/drowned_outer_layer')), frostbite=out(e('zombie/frostbite'), e('zombie/frostbite_outer_layer')),
             skeleton=boned(e('skeleton/skeleton')), stray=boned(e('skeleton/stray'), e('skeleton/stray_overlay')), bogged=boned(e('skeleton/bogged'), e('skeleton/bogged_overlay')), parched=e('skeleton/parched'), wither=boned(e('skeleton/wither_skeleton')))
    return d


def mine(name):
    """(6.1) a skin the owner gave: an old sheet, 64 by 32, on a square one"""
    im = Image.open(os.path.join(HERE, 'vendor', name)).convert('RGBA'); q = Image.new('RGBA', (64, 64)); q.paste(im, (0, 0)); return lefts(q)


def sheets():
    st = jar('entity/player/wide/steve.png')
    return {'': st, '_red': shirt(st, (200, 60, 50), (70, 60, 60)), '_grn': shirt(st, (90, 170, 70), (90, 70, 50)), '_blk': shirt(st, (62, 62, 74), (40, 40, 46)), '_sh': mine('steve_shiny_owner.png'), **{'_s' + k: v for k, v in skins().items()}}


SH = sheets()
R = Rig('sv_', 0.9375, PIVOT, PARENT, FACES, face_part='head'); B = R.box
def dressed(im): return {'skin': im, 'top': im, 'legs': im, 'face': im, **{f'face_{f}': faced(im, f) for f in FACES}}
for k, v in dressed(SH['']).items(): R.tex(k, v)
for sfx, im in SH.items():
    if sfx:
        for k, v in dressed(im).items(): R.tex(k + sfx, v)
        R.skin(sfx, {k: k + sfx for k in dressed(im)})
for p in BOX:
    t = 'FACE' if p == 'head' else 'legs' if p.startswith('leg') else 'top'
    for uv, g in ((BOX[p][1], 0.0), (OVER[p], .5 if p == 'head' else .25)):
        a, b, q = cube(p, uv, g); B(p, a, b, t, uv=q)


_models = R.models
def models():
    """(a skeleton's limbs, in place of a player's, in its own skins' models; and with nothing over them but what it has of its own)"""
    from fol5_kit import el
    out = _models()
    for b in BONES:
        for p, (at, uv) in LIMB.items():
            n = f'sv_{p}_s{b}'; tx, _ = out[n]; t = next(k for k in tx if k != 'particle'); pv = PIVOT[p]; els = []
            for v, g in ((uv, 0.0), ((uv[0], uv[1] + 16), .25)):
                if v[1] > 16 and SH['_s' + b].crop((v[0], v[1], v[0] + 8, v[1] + 14)).getextrema()[3][1] == 0: continue
                f0, t0, q = cube(p, v, g, at=at, size=(2, 12, 2), mirror=p in ('arml', 'legl')); els.append({'from': [round(8 + f0[i] - pv[i], 3) for i in range(3)], 'to': [round(8 + t0[i] - pv[i], 3) for i in range(3)], 'faces': {f: {'uv': [round(z, 4) for z in w], 'texture': '#' + t} for f, w in q.items()}})
            out[n] = (tx, els)
    return out
R.models = models


def P(lift=0.0, **kw): return R.ground(kw, lift)
Q = R.POSES
def rest(**kw): return dict(dict(armr=limb(1, 1, 3), arml=limb(-1, -1, 3)), **kw)
Q.update({'idle_a': P(**rest()), 'idle_b': P(**rest(head=T(0, 28, 0))), 'idle_c': P(**rest(head=T(18, -10, 0), armr=limb(1, 46, 0))), 'happy': P(lift=1.2, armr=limb(1, 170, 8), arml=limb(-1, 170, 8), head=T(-12)), 'alert': P(**rest(head=T(-4, -24, 0), armr=limb(1, 26, 2))),
          'hurt': P(_face='hurt', body=T(-6), armr=limb(1, 20, 30), arml=limb(-1, 20, 30), head=T(-14, 10, 0), legl=limb(-1, 20)), 'tired': P(_face='blink', body=T(90), armr=limb(1, 4, 6), arml=limb(-1, 4, 6), legr=limb(1, 90, 4), legl=limb(-1, 90, 4)), 'jump': P(lift=1, armr=limb(1, 30, 10), arml=limb(-1, -30, 10), legr=limb(1, -30), legl=limb(-1, 30))})
for i in range(4):
    a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.41
    Q[f'walk_{i}'] = P(armr=limb(1, -34 * a, 2), arml=limb(-1, 34 * a, 2), legr=limb(1, 38 * a), legl=limb(-1, -38 * a)); Q[f'run_{i}'] = P(lift=.4 * (i % 2), body=T(6), head=T(-4), armr=limb(1, -56 * a, 3), arml=limb(-1, 56 * a, 3), legr=limb(1, 60 * a), legl=limb(-1, -60 * a))
    b = math.sin(math.pi * i / 2); Q[f'swim_{i}'] = P(body=T(80), head=T(-70), armr=limb(1, 160 - 50 * b, 10 + 30 * abs(b)), arml=limb(-1, 160 - 50 * b, 10 + 30 * abs(b)), legr=limb(1, -80 + 16 * b), legl=limb(-1, -80 - 16 * b))
sit = dict(legr=limb(1, 81, 18), legl=limb(-1, 81, 18))
Q.update({'sit_a': P(**sit, armr=limb(1, 36, 0), arml=limb(-1, 36, 0)), 'sit_a2': P(_face='blink', **sit, armr=limb(1, 36, 0), arml=limb(-1, 36, 0)), 'sit_b': P(_face='blink', **sit, armr=limb(1, 36, 0), arml=limb(-1, 36, 0), head=T(26)), 'sit_b2': P(_face='blink', **sit, armr=limb(1, 36, 0), arml=limb(-1, 36, 0), head=T(30, 0, 6)),
          # what a player does: a swing of whatever's in his hand; a jump and a hit on the way down; a bow, drawn; a shield, up; and a whole hotbar of it
          'swing_up': P(**rest(armr=limb(1, 118, 0), body=T(0, -14, 0), head=T(0, 14, 0))), 'swing': P(**rest(armr=limb(1, 30, -18), body=T(6, 20, 0), head=T(-4, -20, 0))),
          'slam_up': P(lift=9, armr=limb(1, 150, 2), arml=limb(-1, 10, 14), legr=limb(1, 20), legl=limb(-1, -20)), 'slam': P(**rest(armr=limb(1, 14, -10), body=T(20, 14, 0), head=T(-14, -14, 0), legr=limb(1, 24), legl=limb(-1, -22))),
          'cast_up': P(armr=limb(1, 90, -30), arml=limb(-1, 90, -14), head=T(0, 0, 0)), 'cast': P(armr=limb(1, 84, -8), arml=limb(-1, 90, 0), body=T(-3)), 'great_up': P(armr=limb(1, 100, 40), arml=limb(-1, 60, -20), body=T(0, -40, 0), head=T(0, 34, 0)), 'great': P(armr=limb(1, 88, -46), arml=limb(-1, -20, 20), body=T(4, 48, 0), head=T(0, -40, 0), legr=limb(1, 16), legl=limb(-1, -16)),
          'block': P(**rest(arml=limb(-1, 66, -34), body=T(4, 18, 0), head=T(0, -12, 0), legr=limb(1, -12), legl=limb(-1, 14))), 'mine_up': P(**rest(armr=limb(1, 100, -4), head=T(8, 0, 0))), 'mine': P(**rest(armr=limb(1, 48, -10), body=T(0, 8, 0), head=T(10, -8, 0))), 'fish': P(armr=limb(1, 60, 4), arml=limb(-1, 2, 4), head=T(10, 0, 0)), 'crouch': P(**rest(body=T(28), head=T(-20), armr=limb(1, -10, 3), arml=limb(-1, -10, 3)))})
R.DRAFT = ['idle_a', 'walk_1', 'run_1', 'sit_a', 'swing_up', 'swing', 'slam_up', 'slam', 'cast', 'block', 'happy', 'mine', 'crouch', 'tired']

# ================================================================ his armor: every material there is, a model for each limb, off the game's own sheets (nothing copied: the block atlas is told to take them in)
MATERIALS = ('leather', 'copper', 'chainmail', 'iron', 'gold', 'diamond', 'netherite', 'turtle_scute')
SLOTS = {'head': (('head', 'humanoid', (0, 0), 1.0),), 'chest': (('body', 'humanoid', (16, 16), 1.01), ('armr', 'humanoid', (40, 16), 1.0), ('arml', 'humanoid', (40, 16), 1.0)), 'legs': (('body', 'humanoid_leggings', (16, 16), .51), ('legr', 'humanoid_leggings', (0, 16), .5), ('legl', 'humanoid_leggings', (0, 16), .5)), 'feet': (('legr', 'humanoid', (0, 16), 1.0), ('legl', 'humanoid', (0, 16), 1.0))}


def armor(root):
    """bm:sa_<material>_<slot>_<limb>"""
    A = root + '/assets/bm/'; n = 0; src = []
    for m in MATERIALS:
        for slot, ps in SLOTS.items():
            if m == 'turtle_scute' and slot != 'head': continue
            for p, layer, uv, g in ps:
                a, b, q = cube(p, uv, g, 64, 32, mirror=p in ('arml', 'legl')); pv = PIVOT[p]; tx = [f'minecraft:entity/equipment/{layer}/{m}'] + ([f'minecraft:entity/equipment/{layer}/leather_overlay'] if m == 'leather' else [])
                if slot == 'feet': k = {f: [v[0], v[1], v[2], v[3]] for f, v in q.items()}; q = k                            # (the sheet's own foot: the rest of it's clear)
                els = []
                for i, _ in enumerate(tx):
                    e = .004 * i; els.append({'from': [round(8 + a[j] - pv[j] - e, 3) for j in range(3)], 'to': [round(8 + b[j] - pv[j] + e, 3) for j in range(3)], 'faces': {f: {'uv': [round(z, 4) for z in v], 'texture': f'#{i}', **({'tintindex': 0} if m == 'leather' and i == 0 else {})} for f, v in q.items()}})
                name = f'sa_{m}_{slot}_{p}'; json.dump({'textures': {str(i): t for i, t in enumerate(tx)} | {'particle': tx[0]}, 'elements': els}, open(A + f'models/item/{name}.json', 'w'))
                json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}', **({'tints': [{'type': 'minecraft:dye', 'default': -6265536}]} if m == 'leather' else {})}}, open(A + f'items/{name}.json', 'w')); src += tx; n += 1
    at = root + '/assets/minecraft/atlases/blocks.json'; os.makedirs(os.path.dirname(at), exist_ok=True); d = json.load(open(at)) if os.path.exists(at) else {'sources': []}; have = {s.get('resource') for s in d['sources']}
    d['sources'] += [{'type': 'minecraft:single', 'resource': t} for t in sorted(set(src)) if t not in have]; json.dump(d, open(at, 'w'), indent=1)
    print(f'5.7: Steve\'s armor - {n} pieces'); return n
