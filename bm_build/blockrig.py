"""7.1: a follower's body drawn again out of whole-pixel boxes, on the joints it has always had (so every pose, walk, sit and fight of the pack's still moves it), in every dye, shiny, form and expression it comes in.
    R = Rig('gq', K=2); R.part('body', pivot); R.box(a, b, Skin(..., src='gq_gold'), art=...); R.write(rp)
Boxes are in the rig's own units, where the part stands at rest (what fol5_kit's R.box takes); K: how many pixels to a unit. `src` is the old pack texture a material stands for: its dyes are carried over from that one's."""
import json, os, re, random
from PIL import Image
import numpy as np
from blockart import Skin as _S, h
class Skin(_S):
    def __init__(s, cols, pat='grain', edge=1, src=None, light=0, a=255): super().__init__(cols, pat, edge, None, light, a); s.src = src
_A = {}
def tex(rp, t):
    if (rp, t) not in _A: f = f'{rp}/assets/bm/textures/block/{t}.png'; im = Image.open(f).convert('RGBA') if os.path.exists(f) else None; _A[rp, t] = None if im is None else np.asarray(im.crop((0, 0, im.width, min(im.width, im.height)))).astype(float)
    return _A[rp, t]
def _pair(rp, src, sfx):
    a, b = tex(rp, src), tex(rp, src + sfx) if sfx else None
    if a is None or b is None or a.shape != b.shape or np.abs(a - b).max() < 1: return None
    m = a[..., 3] > 100; return a[m][:, :3], b[m][:, :3]
def dye(rp, src, sfx, cols):
    """a ramp, dark to light, in that dye: what the old texture's own darks, middles and lights turned into"""
    p = src and _pair(rp, src, sfx)
    if not p: return cols
    a, b = p; o = np.argsort(a @ [.3, .59, .11]); b = b[o]; n = len(cols); L = len(b); out = []
    for i in range(n): c = b[int(L * i / n):max(int(L * i / n) + 1, int(L * (i + 1) / n))].mean(0); out.append(c)
    # (as much between its dark and its light as ours has: an old texture's a good deal flatter)
    mid = np.mean(out, 0); base = np.array(cols, float); want = (base @ [.3, .59, .11]); want = want - want.mean(); r = []
    for i, c in enumerate(out): l = mid @ [.3, .59, .11]; k = max(.25, (l + want[i] * .85) / max(8, l)); r.append(tuple(int(v) for v in np.clip(mid * k + (c - mid) * .35 + (18 if k > 1.25 else 0), 0, 255)))
    return r
def near(rp, src, sfx, c):
    """one color, in that dye: what its nearest in the old texture turned into"""
    p = src and _pair(rp, src, sfx)
    if not p: return c
    a, b = p; d = np.abs(a - np.array(c)).sum(1); k = d <= d.min() + 12
    return tuple(int(v) for v in b[k].mean(0)) if d.min() < 90 else c
class Rig:
    def __init__(s, pre, K): s.pre, s.K, s.P, s.cur, s.keep = pre, K, {}, None, {}
    def part(s, name, pv, keep=None):
        """keep: a function of an old element: is it to stay?"""
        s.cur = name; s.P.setdefault(name, (pv, [])); s.keep[name] = keep; return s
    def box(s, a, b, skin, rot=None, at=None, art=None):
        a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]; s.P[s.cur][1].append((a, b, skin, rot, at or [(p + q) / 2 for p, q in zip(a, b)], art)); return s
    def two(s, a, b, skin, rot=None, at=None, art=None):
        s.box(a, b, skin, rot, at, art); o = s.P[s.cur][1][-1][4]; f = lambda p: (-p[0], p[1], p[2]); return s.box(f(a), f(b), skin, rot and (rot[0], -rot[1], -rot[2]), f(o), art)
    def mirror(s, r, l):
        """the left one, off the right"""
        pv, B = s.P[r]; s.P[l] = ((-pv[0], pv[1], pv[2]), []); s.keep[l] = s.keep.get(r); sw = lambda A: None if A is None else {{'east': 'west', 'west': 'east'}.get(k, k): [(('m', x), y, [q[::-1] for q in rows], pal) for x, y, rows, pal in v] for k, v in A.items()}
        for a, b, k, rot, o, art in B: s.P[l][1].append(((-b[0], a[1], a[2]), (-a[0], b[1], b[2]), k, rot and (rot[0], -rot[1], -rot[2]), (-o[0], o[1], o[2]), (lambda kd, z=art: sw(z(kd))) if callable(art) else sw(art)))
        return s
    def build(s, rp, name, kind, sfx, old=None):
        """(elements, picture) of one part, with that face on, in that dye"""
        pv, B = s.P[name]; K = s.K; r = random.Random(s.pre + name); T = []; rec = {}
        for i, (a, b, sk, rot, o, art) in enumerate(B):
            if id(sk) not in rec: c = _S([], sk.pat, sk.edge, None, sk.light, sk.a); c.c = dye(rp, sk.src, sfx, sk.c); rec[id(sk)] = c
            A = art(kind) if callable(art) else art; d = [max(1, int(round((q - p) * K))) for p, q in zip(a, b)]
            for f, (w, hh) in dict(north=(d[0], d[1]), south=(d[0], d[1]), east=(d[2], d[1]), west=(d[2], d[1]), up=(d[0], d[2]), down=(d[0], d[2])).items():
                im = rec[id(sk)].face(f, w, hh, r)
                for x0, y0, rows, pal in (A or {}).get(f, []):
                    rows = [q for q in rows]; W0 = max(map(len, rows)) if rows else 0; x0 = (w - x0[1] - W0) if isinstance(x0, tuple) else x0 if x0 >= 0 else w + x0 - W0 + 1
                    for j, row in enumerate(rows):
                        for ii, ch in enumerate(row):
                            if ch in pal and 0 <= x0 + ii < w and 0 <= y0 + j < hh: v = pal[ch]; c = near(rp, v[1], sfx, h(v[0])) if isinstance(v, tuple) else h(v); im.putpixel((x0 + ii, y0 + j), tuple(c) + (255,))
                T.append((hh, w, i, f, im))
        W = 16
        while True:
            x = y = row = 0; pos = {}; ok = True
            for hh, w, i, f, im in sorted(T, key=lambda t: (-t[0], -t[1], t[2], t[3])):
                if x + w > W: x, y, row = 0, y + row, 0
                if w > W or y + hh > W: ok = False; break
                pos[i, f] = (x, y, w, hh, im); x += w; row = max(row, hh)
            if ok: break
            W *= 2
        im = Image.new('RGBA', (W, W)); k = 16 / W; E = []
        for x, y, w, hh, t in pos.values(): im.paste(t, (x, y))
        for i, (a, b, sk, rot, o, art) in enumerate(B):
            g = (i % 9) * .004                                  # (no two faces in one plane)
            e = {'from': [round(v - q + 8 - g, 4) for v, q in zip(a, pv)], 'to': [round(v - q + 8 + g, 4) for v, q in zip(b, pv)], 'faces': {f: {'uv': [round(v * k, 4) for v in (p[0], p[1], p[0] + p[2], p[1] + p[3])], 'texture': '#bk'} for f in ('north', 'south', 'east', 'west', 'up', 'down') for p in (pos[i, f],)}}
            if rot: e['rotation'] = {'origin': [round(v - q + 8, 4) for v, q in zip(o, pv)], 'x': rot[0], 'y': rot[1], 'z': rot[2]}
            if sk.light: e['light_emission'] = sk.light; e['shade'] = False
            for q in ('from', 'to'): e[q] = [min(32, max(-16, v)) if -16.2 < v < 32.2 else v for v in e[q]]
            assert all(-16 <= v <= 32 for v in e['from'] + e['to']), (s.pre, name, e['from'], e['to']); E.append(e)
        return E, im
    def write(s, rp, classic):
        """over the pack's own, every one of them there is: the old ones first put by as old_<...>"""
        M = f'{rp}/assets/bm/models/item/'; names = sorted(s.P, key=len, reverse=True); n = 0; made = {}
        for f in sorted(os.listdir(M)):
            m = re.fullmatch(re.escape(s.pre) + r'_(' + '|'.join(names) + r')((?:_x[a-z]+)?)((?:_[a-z0-9]+)?)\.json', f)
            if not m: continue
            name, face, sfx = m[1], m[2][2:], m[3]; src = M + 'old_' + f if os.path.exists(M + 'old_' + f) else M + f; j = json.load(open(src))
            if name + face + sfx not in made:
                E, im = s.build(rp, name, face, sfx); t = f'bk_{s.pre}_{name}{"_x" + face if face else ""}{sfx}'; im.save(f'{rp}/assets/bm/textures/block/{t}.png'); made[name + face + sfx] = (E, t)
            E, t = made[name + face + sfx]; k = s.keep.get(name); stay = [e for e in j['elements'] if k(e, name)] if k else []; use = {q['texture'][1:] for e in stay for q in e['faces'].values()}
            tx = {q: v for q, v in j['textures'].items() if q in use}; o = {q: v for q, v in j.items() if q not in ('elements', 'textures')}; o['textures'] = {**tx, 'bk': f'bm:block/{t}', 'particle': f'bm:block/{t}'}; o['elements'] = stay + E; json.dump(o, open(M + f, 'w'), separators=(',', ':')); n += 1
        return n
