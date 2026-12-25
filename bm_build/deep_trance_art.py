"""3.8a: THE ONES WHO CAN GO RIGHT UNDER. The owner: "ensure followers that can go into permanent trance actually have custom spiral eye textures and facial expressions". Emma, Ava, Celi and Queen Pearl (life/Trance.DEEP) had what everybody has: a turning disc
over each eye of a face that was doing nothing. Each has a face of her own for it here, painted from her own (whatever colors it's in): heavy lids, a swirl inside the eye in the color of her iris, and a slack little mouth. The swirl's a sheet of its own just in front, and it lights itself.
apply(root) is run by gen_rp after trance_art; on its own (python3 deep_trance_art.py) it puts them in the pack already built."""
import collections, copy, glob, json, math, os, re
from PIL import Image

HEADS = re.compile(r'(em|ee|ew\w*?|emkw|av|casual_av|ce|relax_ce|pq)_head')
FR, UP = 12, 3                                                               # (turns in twelve; the swirl's three times as fine as her face)
# each eye (centre, how wide and how high, half); the lash line under its lid; where her mouth is; and a mouth
FACES = {'em': dict(eyes=((9, 19.6, 5, 6), (27, 19.6, 5, 6)), lash=16, mouth=(18, 29)), 'av': dict(eyes=((8.5, 19.9, 4.6, 5.9), (26.5, 19.9, 4.6, 5.9)), lash=16, mouth=(18, 29)),
         'pq': dict(eyes=((8.5, 19.9, 4.6, 5.9), (26.5, 19.9, 4.6, 5.9)), lash=16, mouth=(17.5, 29)), 'ce': dict(eyes=((9.5, 20.2, 5.4, 4.6), (27.5, 20.2, 5.4, 4.6)), lash=17, mouth=(18, 28.6))}
def who(tex): n = os.path.basename(tex); return next((k for p, k in (('ce', 'ce'), ('av', 'av'), ('pq', 'pq')) if n.startswith(p)), 'em')
dark = lambda c, k: tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)
near = lambda a, b, d=60: sum(abs(x - y) for x, y in zip(a[:3], b[:3])) < d


def paint(im, k):
    """(her face without its eyes open, and the swirl over it: FR frames)"""
    f = FACES[k]; src = im.crop((0, 0, 36, 32)).convert('RGBA'); px = src.load(); face = src.copy(); q = face.load()
    skin = collections.Counter(px[x, y] for x in range(4, 32) for y in range(9, 32)).most_common(1)[0][0]
    lash = (42, 24, 16, 255) if k != 'ce' else (42, 26, 58, 255); lid = dark(skin, .9) if k != 'ce' else (168, 138, 216, 255)
    hair = {px[x, y] for x in range(0, 36) for y in range(0, 6 if k == 'pq' else 3)} if k == 'pq' else set()
    cols = [px[x, y] for cx, cy, rx, ry in f['eyes'][1:] for x in range(int(cx - rx), int(cx + rx)) for y in range(int(cy), int(cy + ry))]
    iris = [c for c in cols if max(c[:3]) - min(c[:3]) > 45 and not near(c, skin, 70) and sum(c[:3]) > 200] or [(130, 70, 220, 255)]
    iris = sorted(collections.Counter(iris), key=lambda c: sum(c[:3])); deep, pale = dark(iris[0], .62), iris[-1]
    glow = tuple(int(v + (255 - v) * .62) for v in pale[:3]) + (255,)
    frames = [Image.new('RGBA', (36 * UP, 32 * UP), (0, 0, 0, 0)) for _ in range(FR)]
    for i, (cx, cy, rx, ry) in enumerate(f['eyes']):
        x0, x1 = int(cx - rx - 2), int(cx + rx + 2)
        for y in range(10 if k != 'ce' else 16, int(cy + ry) + 1):               # (what was there: gone, but for hair that's over it)
            for x in range(max(0, x0), min(36, x1 + 1)):
                c = px[x, y]
                if c in hair or near(c, skin, 24): continue
                brow = y < 12 and k != 'ce' and sum(c[:3]) > 90 and not near(c, lash, 40)
                if y >= 26 or brow or k == 'ce' and y < 17 and near(c, lid, 40): continue
                q[x, y] = lid if y < f['lash'] else skin
        for y in range(f['lash'] - 3, f['lash']):                                 # (the lid, down over the top of it)
            for x in range(int(cx - rx), int(cx + rx) + 1):
                if px[x, y] not in hair and ((x + .5 - cx) / (rx + .6)) ** 2 + ((y + .5 - cy) / (ry + 1.2)) ** 2 < 1: q[x, y] = lid
        inside = lambda x, y: y >= f['lash'] and ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 < 1
        for y in range(f['lash'], int(cy + ry) + 1):
            for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
                if 0 <= x < 36 and px[x, y] not in hair and inside(x + .5, y + .5): q[x, y] = (255, 255, 255, 255)
        for x in range(int(cx - rx) - 1, int(cx + rx) + 1):                       # (her lashes: a heavy line, a bit lower at the ends)
            e = abs(x + .5 - cx) > rx - .6; y = f['lash'] - 1 + (1 if e else 0)
            for z in (y, y + (0 if e else 1)):
                if 0 <= x < 36 and px[x, z] not in hair: q[x, z] = lash
        ex = int(cx - rx) - 2 if i == 0 else int(cx + rx) + 1
        if 0 <= ex < 36 and px[ex, f['lash'] - 1] not in hair: q[ex, f['lash'] - 1] = lash
        for n, fr in enumerate(frames):
            p = fr.load(); way = 1 if i else -1
            for Y in range((f['lash'] + 1) * UP, int((cy + ry) * UP) + 1):
                for X in range(int((cx - rx) * UP), int((cx + rx) * UP) + 1):
                    x, y = (X + .5) / UP, (Y + .5) / UP; dx, dy = (x - cx) / (rx - .75), (y - cy) / (ry - .75); r = math.hypot(dx, dy)
                    if r >= 1 or not (0 <= x < 36) or px[int(x), int(y)] in hair or q[int(x), int(y)] == lash: continue
                    v = (math.atan2(dy, dx) * way / math.tau + r * 1.55 - n / FR) % 1
                    c = deep if v < .36 else pale if v < .5 or v > .9 else glow
                    if r < .13: c = deep
                    if r > .9: c = pale
                    p[X, Y] = c
    # ---- her mouth: a little open, and quite forgotten about
    mx, my = f['mouth']; red = (138, 46, 38, 255) if k != 'ce' else (62, 38, 84, 255)
    for y in range(27, 32):
        for x in range(12, 25):
            if not near(px[x, y], skin, 24): q[x, y] = skin
    x, y = int(mx - 2), int(my - 1)
    for a in range(4): q[x + a, y] = dark(red, .8)
    for a in range(4): q[x + a, y + 1] = dark(red, .55)
    for a in (1, 2): q[x + a, y + 2] = (214, 104, 104, 255) if k != 'ce' else (150, 96, 170, 255)
    q[x - 1, y], q[x + 4, y] = dark(skin, .86), dark(skin, .86)
    if k == 'ce': q[x + 3, y + 1] = q[x + 3, y + 2] = (255, 255, 255, 255)        # (her fang)
    return face, frames


def apply(root):
    A = root + '/assets/bm/'; made = {}; n = 0; left = []
    mdl = lambda r: json.load(open(A + 'models/' + r.split(':')[-1] + '.json'))
    for it in sorted(glob.glob(A + 'items/*head*.json')):
        name = os.path.basename(it)[:-5]
        if not HEADS.match(name) or re.search(r'_x[a-z]+', name): continue
        d = json.load(open(it)); cs = []
        def walk(x):
            if isinstance(x, dict):
                if x.get('when') == 'trance': cs.append(x)
                for v in x.values(): walk(v)
            elif isinstance(x, list):
                for v in x: walk(v)
        walk(d)
        if not cs: continue
        for c in cs:
            m = c['model']; ref = m['models'][0]['model'] if 'models' in m else m['model']
            if ref.split('/')[-1].startswith('deep_'): n += 1; continue
            h = mdl(ref); at = [e for e in h['elements'] if 'north' in e['faces'] and e['from'][2] <= 4.2 and e['to'][0] - e['from'][0] > 7 and e['from'][1] <= 8.6 and e['to'][1] > 12 and e['faces']['north'].get('uv') == [0, 0, 9, 8]]
            if not at: left.append(name); continue
            e = at[0]; tex = h['textures'][e['faces']['north']['texture'][1:]]; t = tex.split(':')[-1] if isinstance(tex, str) else tex['sprite'].split(':')[-1]; b = os.path.basename(t)
            if b not in made:
                im = Image.open(A + f'textures/{t}.png').convert('RGBA'); face, fr = paint(im, who(t)); w = 36 * UP; W = 128
                out = im.copy(); out.paste(face, (0, 0)); out.save(A + f'textures/block/deep_{b}.png')
                s = Image.new('RGBA', (W, W * FR), (0, 0, 0, 0))
                for i, x in enumerate(fr): s.paste(x, (0, i * W))
                s.save(A + f'textures/block/deep_{b}_s.png'); json.dump({'animation': {'frametime': 3, 'interpolate': True}}, open(A + f'textures/block/deep_{b}_s.png.mcmeta', 'w')); made[b] = (w / W * 16, 32 * UP / W * 16)
            h = copy.deepcopy(h); e = [x for x in h['elements'] if 'north' in x['faces'] and x['from'] == at[0]['from'] and x['to'] == at[0]['to'] and x['faces']['north'].get('uv') == [0, 0, 9, 8]][0]
            h['textures']['dpf'] = f'bm:block/deep_{b}'; h['textures']['dps'] = f'bm:block/deep_{b}_s'; e['faces']['north'] = dict(e['faces']['north'], texture='#dpf')
            z = e['from'][2] - .03; h['elements'].append({'from': [e['from'][0], e['from'][1], z], 'to': [e['to'][0], e['to'][1], z], 'light_emission': 11, 'shade': False, 'faces': {'north': {'uv': [0, 0, *made[b]], 'texture': '#dps'}}})
            json.dump(h, open(A + f'models/item/deep_{name}.json', 'w'), separators=(',', ':')); c['model'] = {'type': 'minecraft:model', 'model': f'bm:item/deep_{name}'}
            if 'tints' in m or 'models' in m and m['models'][0].get('tints'): c['model']['tints'] = m.get('tints') or m['models'][0]['tints']
            n += 1
        json.dump(d, open(it, 'w'), separators=(',', ':'))
    print('deep_trance_art:', n, 'heads,', len(made), 'faces' + (f'; left as they were: {", ".join(left)}' if left else ''))


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
