"""3.6k: SPIRAL EYES. The owner: a pocket watch waved at a follower "may make their eyes spiral briefly ... Add a new, animated entranced face for this, with
their eyes spiraling and glowing a bit". One pass over the finished resource pack, for every follower with a face, in every outfit and form: where its eyes are is
what changes between its open face and its blink (a texture's pixels, or the eyes' own elements), and over each goes a small turning spiral that lights itself. The
face's item definition gets one more mood, "trance" (its own head with the spirals over it); the mod puts it on (life/Trance), as phase95's controllers do the rest.

apply(root) is run by gen_rp at the end of its build; on its own (python3 trance_art.py) it does the same to the pack already built, and says so in its stamp."""
import glob, json, math, os, sys
from PIL import Image

FRAMES, SZ = 8, 16
AX = {'north': (0, 1, 2, -1), 'south': (0, 1, 2, 1), 'east': (2, 1, 0, 1), 'west': (2, 1, 0, -1), 'up': (0, 2, 1, 1), 'down': (0, 2, 1, -1)}     # (across, up, out, which way out)


def spiral():
    """the turning spiral: an ivory eye, a violet arm winding in, lit rim"""
    im = Image.new('RGBA', (SZ, SZ * FRAMES), (0, 0, 0, 0))
    for f in range(FRAMES):
        for y in range(SZ):
            for x in range(SZ):
                dx, dy = x - 7.5, y - 7.5
                r = math.hypot(dx, dy)
                if r > 7.9:
                    continue
                a = (math.atan2(dy, dx) / math.tau - f / FRAMES + r / 5.2) % 1
                c = (112, 40, 200) if a < 0.42 else (255, 246, 214)
                if a < 0.08 or 0.34 < a < 0.42:
                    c = (176, 96, 255)
                if r < 1.3:
                    c = (60, 12, 120)
                if r > 7.0:
                    c = (224, 170, 255)
                im.putpixel((x, f * SZ + y), c + (255,))
    return im


# the faces it can't be read off (ovals, a monocle, goggles, a screen): item name's start -> its two eyes, (across, up, half their width) in the model's units
HAND = {'au_head': ((10.25, 11.6, 1.5), (5.75, 11.6, 1.5)), 'dm_head': ((9.4, 11.1, 1.2), (6.55, 11.1, 1.2)), 'kt_head': ((9.8, 14.3, 1.6), (6.35, 14.5, 1.9)), 'mz_head': ((9.6, 13.2, 1.2), (6.9, 13.45, 1.4)), 'ps_head': ((9.8, 11.6, 1.4), (6.25, 11.7, 1.4)),
        'gl_head': ((9.65, 11.6, 1.3), (6.2, 11.6, 1.3)), 'bo_head': ((10.8, 11.4, 1.6), (5.4, 11.4, 1.6)), 'dw_head': ((9.65, 12.9, 1.2), (6.2, 12.9, 1.2)),
        'vx_head_unlinked': ((9.8, 13.45, 1.3), (6.2, 13.45, 1.3)), 'kw_head': ((9.9, 12.3, 1.3), (6.1, 12.3, 1.3)), 'cg_head': ((9.7, 8, 1.4), (6.3, 8, 1.4)),
        'em_head': ((10.05, 11.0, 2.0), (5.55, 11.0, 2.0)), 'ee_head': ((10.05, 11.0, 2.0), (5.55, 11.0, 2.0)), 'lb_head': ((10.75, 11.7, 1.9), (5.05, 11.7, 1.9)),
        'ds_head_bound': ((10.2, 14.2, 1.4), (5.8, 14.2, 1.4)), 'tw_hs': ((9.0, 8.3, 0.9), (7.05, 8.3, 0.9)), 'pmr_head': ((10.6, 13.0, 1.8), (5.8, 13.0, 1.8))}
PLAIN = ('pmr_head',)                                   # (a head with only the one face: it gets a picker)
BARE = ('cg_head',)                                     # (the Gem of Creativity's face IS a drawing: the spirals are all of it)


def by_hand(name, m):
    k = next((k for k in HAND if name.startswith(k)), None)
    if not k:
        return []
    out = []
    for x, y, r in HAND[k]:
        zs = [min(e['from'][2], e['to'][2]) for e in m.get('elements', []) if not e.get('rotation') and e['from'][0] - .01 <= x <= e['to'][0] + .01 and e['from'][1] - .01 <= y <= e['to'][1] + .01]
        out.append([[x, y, min(zs) if zs else 8], r / 1.12, 'north', None])
    return out


class Pack:
    def __init__(self, root):
        self.root, self.tex, self.mdl, self.memo = root, {}, {}, {}

    def model(self, ref):
        n = ref.split(':')[-1]
        if n not in self.mdl:
            p = f'{self.root}/assets/bm/models/{n}.json'
            self.mdl[n] = json.load(open(p)) if os.path.exists(p) else None
        return self.mdl[n]

    def image(self, ref):
        n = ref.split(':')[-1]
        if n not in self.tex:
            p = f'{self.root}/assets/bm/textures/{n}.png'
            im = Image.open(p).convert('RGBA') if os.path.exists(p) else None
            if im is not None and im.height > im.width and os.path.exists(p + '.mcmeta'):
                im = im.crop((0, 0, im.width, im.width))
            self.tex[n] = im
        return self.tex[n]


def tex_of(m, name):
    t, seen = name, 0
    while isinstance(t, str) and t.startswith('#') and seen < 5:
        t = m['textures'].get(t[1:]); seen += 1
    return t.get('sprite') if isinstance(t, dict) else t


def clusters(px):
    """connected groups (corners count) of (x, y)"""
    px, out = set(px), []
    while px:
        st, g = [px.pop()], []
        while st:
            x, y = st.pop(); g.append((x, y))
            for q in [(x + i, y + j) for i in (-1, 0, 1) for j in (-1, 0, 1)]:
                if q in px:
                    px.remove(q); st.append(q)
        out.append(g)
    return out


def box(d, el, u0, v0, u1, v1):
    """a rectangle of a face (0..1 across from its left, down from its top) in the model's own space: (centre, half size, dir)"""
    f, t = el['from'], el['to']
    ac, up, out, sg = AX[d]
    flip = d in ('north', 'east')                      # (seen from outside, these faces run right to left)
    w, h = t[ac] - f[ac], t[up] - f[up]
    c = [0, 0, 0]
    cu, cv = (u0 + u1) / 2, (v0 + v1) / 2
    c[ac] = t[ac] - cu * w if flip else f[ac] + cu * w
    c[up] = t[up] - cv * h
    c[out] = t[out] if sg > 0 else f[out]
    return c, max((u1 - u0) * w, (v1 - v0) * h) / 2, d, el.get('rotation')


def eyes(P, a, b):
    """where a's eyes are: what isn't the same in its blink, b"""
    A, B = a.get('elements') or [], b.get('elements') or []
    found = []
    key = lambda e: json.dumps([e['from'], e['to'], e.get('rotation')])
    if len(A) == len(B) and all(key(x) == key(y) for x, y in zip(A, B)):
        for x, y in zip(A, B):
            for d, fc in x['faces'].items():
                g = y['faces'].get(d)
                if not g or d in ('up', 'down'):
                    continue
                ta, tb = tex_of(a, fc['texture']), tex_of(b, g['texture'])
                if ta == tb and fc.get('uv') == g.get('uv'):
                    continue
                ia, ib = P.image(ta), P.image(tb)
                if ia is None or ib is None:
                    continue
                uv = fc.get('uv', [0, 0, 16, 16]); uw = g.get('uv', uv)
                n, memo = 48, (ta, tb, tuple(uv), tuple(uw))
                if memo in P.memo:
                    found += [box(d, x, *q) for q in P.memo[memo]]
                    continue
                got = P.memo[memo] = []
                def at(im, q, i, j):
                    s = im.width / 16
                    u = q[0] + (q[2] - q[0]) * (i + .5) / n; v = q[1] + (q[3] - q[1]) * (j + .5) / n
                    return im.getpixel((min(im.width - 1, max(0, int(u * s))), min(im.height - 1, max(0, int(v * s)))))
                diff = [(i, j) for i in range(n) for j in range(n) if at(ia, uv, i, j) != at(ib, uw, i, j)]
                for c in clusters(diff):
                    if len(c) < 12:
                        continue
                    xs, ys = [p[0] for p in c], [p[1] for p in c]
                    if max(xs) - min(xs) > n * 0.5 and abs(min(xs) + max(xs) - n) < n * 0.2:            # (both eyes and the brows between, in one: each side of the nose its own)
                        for side in ([p for p in c if p[0] < n / 2 - 2], [p for p in c if p[0] >= n / 2 + 2]):
                            for h in clusters(side):
                                if len(h) >= 12:
                                    a_, b_ = [p[0] for p in h], [p[1] for p in h]
                                    got.append((min(a_) / n, min(b_) / n, (max(a_) + 1) / n, (max(b_) + 1) / n))
                        continue
                    got.append((min(xs) / n, min(ys) / n, (max(xs) + 1) / n, (max(ys) + 1) / n))
                found += [box(d, x, *q) for q in got]
    else:
        kb = {key(e) + json.dumps(e['faces'], sort_keys=True) for e in B}
        ka = {key(e) + json.dumps(e['faces'], sort_keys=True) for e in A}
        gone = [e for e in A if key(e) + json.dumps(e['faces'], sort_keys=True) not in kb]
        for e in gone or [e for e in B if key(e) + json.dumps(e['faces'], sort_keys=True) not in ka]:      # (or lids come down over them)
            if gone and key(e) + json.dumps(e['faces'], sort_keys=True) in kb:
                continue
            size = [e['to'][i] - e['from'][i] for i in range(3)]
            d = 'north' if 'north' in e['faces'] else next(iter(e['faces']), None)
            if d in (None, 'up', 'down') or max(size) > 9:
                continue
            found.append(box(d, e, 0, 0, 1, 1))
    if not found:
        return []
    # (the front of the head only; pieces of one eye - a pupil, a glint, a lid - make one)
    ds = [f[2] for f in found]; d = 'north' if 'north' in ds else max(set(ds), key=ds.count)
    found = sorted([f for f in found if f[2] == d], key=lambda f: -f[1])
    ac, up, out, sg = AX[d]
    out_ = []
    for c, r, dd, rot in found:
        for o in out_:
            if abs(o[0][ac] - c[ac]) < (o[1] + r) * 0.9 and abs(o[0][up] - c[up]) < (o[1] + r) * 1.3:
                o[0][out] = min(o[0][out], c[out]) if sg < 0 else max(o[0][out], c[out])
                break
        else:
            out_.append([list(c), r, dd, rot])
    top = max(o[1] for o in out_)
    out_ = [o for o in out_ if o[1] > top * 0.45]
    if len(out_) > 2:                                   # (a mouth moved too: the eyes are the pair that sit level, highest)
        best = None
        for i in range(len(out_)):
            for j in range(i + 1, len(out_)):
                p, q = out_[i], out_[j]
                s = abs(p[0][up] - q[0][up]) * 3 + abs(p[1] - q[1]) * 2 - (p[0][up] + q[0][up]) * 0.25
                if abs(p[0][ac] - q[0][ac]) > 0.5 and (best is None or s < best[0]):
                    best = (s, [p, q])
        out_ = best[1] if best else out_[:2]
    return out_


def overlay(a, found):
    els = []
    for c, r, d, rot in found:
        ac, up, out, sg = AX[d]
        r = max(0.7, min(2.6, r * 1.12))
        f, t = [0, 0, 0], [0, 0, 0]
        f[ac], t[ac], f[up], t[up] = c[ac] - r, c[ac] + r, c[up] - r, c[up] + r
        f[out] = t[out] = c[out] + sg * 0.12
        for q in range(3):                               # (an element may reach 16 past the block, and no further)
            f[q], t[q] = max(-16, min(32, f[q])), max(-16, min(32, t[q]))
        mirror = c[ac] > 8                              # (they wind toward each other)
        e = {'from': [round(v, 3) for v in f], 'to': [round(v, 3) for v in t], 'shade': False, 'light_emission': 15,
             'faces': {d: {'uv': [16, 0, 0, 16] if mirror else [0, 0, 16, 16], 'texture': '#s'}}}
        if rot:
            e['rotation'] = rot
        els.append(e)
    return {'textures': {'s': 'bm:block/trance_spiral', 'particle': 'bm:block/trance_spiral'}, 'elements': els, 'display': a.get('display', {})}


def selects(m):
    """every face-picker in an item definition"""
    if isinstance(m, dict):
        if m.get('type', '').endswith('select') and m.get('property', '').endswith('custom_model_data') and any(c['when'] in ('blink', 'hurt') for c in m['cases']):
            yield m
        for v in m.values():
            yield from selects(v)
    elif isinstance(m, list):
        for v in m:
            yield from selects(v)


def first_model(m):
    if isinstance(m, dict):
        if m.get('type', '').endswith(':model') and isinstance(m.get('model'), str):
            return m['model']
        for k in ('fallback', 'on_false', 'model', 'on_true', 'models'):
            if k in m:
                r = first_model(m[k])
                if r:
                    return r
    elif isinstance(m, list):
        for v in m:
            r = first_model(v)
            if r:
                return r
    return None


def apply(root, quiet=False):
    P, over, done, none = Pack(root), {}, [], []
    A = f'{root}/assets/bm'
    for f in sorted(glob.glob(f'{A}/items/*.json')):
        d = json.load(open(f)); hit = False
        if os.path.basename(f).startswith(PLAIN) and not any(True for _ in selects(d['model'])) and d['model'].get('type', '').endswith(':model'):
            d['model'] = {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 0, 'cases': [{'when': 'blink', 'model': d['model']}], 'fallback': d['model']}
        for s in selects(d['model']):
            s['cases'] = [c for c in s['cases'] if c['when'] != 'trance']
            base = s.get('fallback')
            ref = first_model(base)
            shut = next((first_model(c['model']) for w in ('blink', 'hurt') for c in s['cases'] if c['when'] == w), None)
            a, b = P.model(ref) if ref else None, P.model(shut) if shut else None
            n = os.path.basename(f)[:-5]
            e = (by_hand(n, a) if a else []) or (eyes(P, a, b) if a and b else [])
            if not e:
                continue
            o = overlay(a, e); k = json.dumps(o, sort_keys=True)
            if k not in over:
                over[k] = f'trance_{len(over)}'
            s['cases'].append({'when': 'trance', 'model': {'type': 'minecraft:composite', 'models': ([] if n.startswith(BARE) else [base]) + [{'type': 'minecraft:model', 'model': f'bm:item/{over[k]}'}]}})
            hit = True
        if hit:
            json.dump(d, open(f, 'w'), separators=(',', ':')); done.append(os.path.basename(f)[:-5])
        elif any(True for _ in selects(d['model'])):
            none.append(os.path.basename(f)[:-5])
    for k, n in over.items():
        json.dump(json.loads(k), open(f'{A}/models/item/{n}.json', 'w'), separators=(',', ':'))
    spiral().save(f'{A}/textures/block/trance_spiral.png')
    json.dump({'animation': {'frametime': 2}}, open(f'{A}/textures/block/trance_spiral.png.mcmeta', 'w'))
    if not quiet:
        print(f'trance: {len(done)} faces, {len(over)} pairs of spirals; no eyes found on {len(none)}: {none[:30]}')
    return done, none


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else 'out_p2/BlackMarket_RP'
    n = lambda: sum(len(f) for _b, _d, f in os.walk(root))
    stamp = root + '.done'
    whole = os.path.exists(stamp) and int(open(stamp).read()) == n()          # (only a whole build is stamped again)
    apply(root)
    if whole:
        open(stamp, 'w').write(str(n()))
    elif os.path.exists(stamp):
        sys.exit('the pack was not a finished build: not stamped')
