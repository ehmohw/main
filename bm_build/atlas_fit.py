"""5.6: THE ATLAS. The game packs every texture of bm:block/ onto one sheet, 16384 across at the most (and pads each by its mip levels); the pack had grown to where it no longer fitted, and then nothing had any texture at all. As the pack goes into the jar
(package.py; out_p2 is left as it is, so that every art pass still finds its files by name):
  - a texture that's the same as another, dot for dot, goes once (4,000 of them were);
  - whole families of models that share no texture with anything else move to the ITEM sheet (textures/item/), which was nearly empty: a model's textures must all be on one sheet, so they go by connected families, the biggest first, till the two are even.
plan(root) -> {file inside the pack: its new name, or None to leave it out}, {model file: its new text}. `python3 atlas_fit.py` only says how full the two would be."""
import collections, glob, hashlib, json, os, re, struct, sys

PAD = 16                                              # (4 mip levels: a sprite's border)
SHEET = 16384 * 16384


def _size(p):
    with open(p, 'rb') as f: h = f.read(26)
    w, hh = struct.unpack('>II', h[16:24]); return w, (w if os.path.exists(p + '.mcmeta') else hh), hh


def plan(root, quiet=False):
    A = root + '/assets/bm/'; T = A + 'textures/block/'; first, same, area = {}, {}, {}
    for p in sorted(glob.glob(T + '**/*.png', recursive=True)):
        n = p[len(T):-4]; mc = p + '.mcmeta'; k = hashlib.sha1(open(p, 'rb').read() + (open(mc, 'rb').read() if os.path.exists(mc) else b'')).digest(); w, h, hh = _size(p)
        if k in first: same[n] = first[k]
        else: first[k] = n; area[n] = (w + 2 * PAD) * (hh + 2 * PAD)
    models = {}; near = collections.defaultdict(set); fixed = set(); parents = {}
    for p in glob.glob(A + 'models/**/*.json', recursive=True):
        t = open(p).read()
        if 'bm:block/' not in t and '"textures"' not in t: continue
        d = json.loads(t); tx = list((d.get('textures') or {}).values()); tx = [x if isinstance(x, str) else x.get('sprite', '') for x in tx]; own = {same.get(x[9:], x[9:]) for x in tx if x.startswith('bm:block/')}; models[p] = t; parents[p] = d.get('parent', '')
        other = [x for x in tx if not x.startswith(('bm:block/', '#')) and x]; own = [n for n in own if n in area]
        if other or d.get('parent', '').startswith('bm:') or '/models/block/' in p: fixed.update(own)              # (it's with vanilla's blocks, or takes its textures from a parent: left where it is)
        for n in own[1:]: near[own[0]].add(n); near[n].add(own[0])
        if own: near[own[0]]
    for p in glob.glob(root + '/assets/*/blockstates/*.json') + glob.glob(root + '/assets/*/equipment/**/*.json', recursive=True):
        fixed.update(re.findall(r'bm:block/([\w/]+)', open(p).read()))
    seen, fam = set(), []
    for n in area:
        if n in seen: continue
        if n not in near: fixed.add(n)
        q, g = [n], []; seen.add(n)
        while q: x = q.pop(); g.append(x); [(seen.add(y), q.append(y)) for y in near.get(x, ()) if y not in seen]
        if not fixed & set(g): fam.append((sum(area[x] for x in g), g))
    total = sum(area.values()); moved = 0; go = set(); have = sum((w + 2 * PAD) * (h + 2 * PAD) for w, _, h in map(_size, glob.glob(root + '/assets/*/textures/item/**/*.png', recursive=True)))
    for a, g in sorted(fam, key=lambda x: (-x[0], x[1][0])):
        if have + moved + a <= total - moved - a: moved += a; go.update(g)

    files = {}
    for n in same: files[f'assets/bm/textures/block/{n}.png'] = None; files[f'assets/bm/textures/block/{n}.png.mcmeta'] = None
    for n in go: files[f'assets/bm/textures/block/{n}.png'] = f'assets/bm/textures/item/b/{n}.png'; files[f'assets/bm/textures/block/{n}.png.mcmeta'] = f'assets/bm/textures/item/b/{n}.png.mcmeta'
    def to(m): n = same.get(m[1], m[1]); return f'"bm:{"item/b" if n in go else "block"}/{n}"'
    text = {}
    for p, t in models.items():
        q = re.sub(r'"bm:block/([\w/.-]+)"', to, t)
        if q != t: text[os.path.relpath(p, root)] = q
    if not quiet: print(f'atlas_fit: {len(same)} textures the same as another; {len(go)} on the item sheet; blocks {100 * (total - moved) / SHEET:.0f}% full, items {100 * (have + moved) / SHEET:.0f}% (it was {100 * (total + sum((lambda s: (s[0] + 2 * PAD) * (s[2] + 2 * PAD))(_size(T + n + ".png")) for n in same)) / SHEET:.0f}% on one)')
    assert (total - moved) / SHEET < .8 and (have + moved) / SHEET < .8, 'the sheets are too full: nothing would have a texture'
    return files, text


if __name__ == '__main__': plan(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2', 'BlackMarket_RP'))
