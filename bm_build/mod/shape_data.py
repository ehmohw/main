"""3.2j: the companion mod's body shapes - the boxes each Black Market item model fills, so a custom mob (an invisible host
carrying item-display parts) can be hit where its model is, not where its host's plain box happens to be.

Reads the built resource pack (run after gen_rp.py; package.py runs it before Gradle) and writes
mod/gen_main/data/bmcompanion/shapes.json:
  {"<item model id>": {"b": [[x0,y0,z0,x1,y1,z1], ...], "f": [...]}}
  b  the model's boxes in item space (blocks, centred: a model's 0..16 is -0.5..0.5), each element's own rotation applied;
  f  the same with the model's "fixed" display transform applied (the item_display mode nearly every part uses); left out
     when it changes nothing.
Only item models the datapack puts on something (an item_model it names) are listed, and a model with many elements is
merged down to at most MAX_BOXES boxes (the pair whose union grows least, first).
python3 mod/shape_data.py   (from bm_build/)"""
import glob, json, math, os, re

RP = 'out_p2/BlackMarket_RP/assets'
DP = 'out_p2/BlackMarket_DP/data'
OUT = 'mod/gen_main/data/bmcompanion/shapes.json'
MAX_BOXES = 12
FLAT = [[0, 0, 7.5, 16, 16, 8.5]]          # a generated (sprite) item: one pixel thick


def model_path(ref):
    ns, p = ref.split(':', 1) if ':' in ref else ('minecraft', ref)
    return f'{RP}/{ns}/models/{p}.json'


_MODELS = {}


def load_model(ref):
    """-> (elements as [from, to, rotation] in pixels, display) with the parents' filled in, or None"""
    if ref in _MODELS:
        return _MODELS[ref]
    out = None
    path = model_path(ref)
    if os.path.exists(path):
        m = json.load(open(path))
        els, disp = m.get('elements'), m.get('display', {})
        par = m.get('parent')
        if par:
            pr = par if ':' in par else 'minecraft:' + par
            if els is None and pr.split(':', 1)[1] in ('item/generated', 'item/handheld', 'item/handheld_rod'):
                els = [{'from': b[:3], 'to': b[3:]} for b in FLAT]
            base = load_model(pr)
            if base:
                if els is None: els = base[0]
                disp = {**base[1], **disp}
        if els is not None:
            out = (els, disp)
    _MODELS[ref] = out
    return out


def rot_axis(p, origin, axis, deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    x, y, z = (p[i] - origin[i] for i in range(3))
    if axis == 'x': y, z = y * c - z * s, y * s + z * c
    elif axis == 'y': x, z = x * c + z * s, -x * s + z * c
    else: x, y = x * c - y * s, x * s + y * c
    return (x + origin[0], y + origin[1], z + origin[2])


def corners(b):
    return [(x, y, z) for x in (b[0], b[3]) for y in (b[1], b[4]) for z in (b[2], b[5])]


def bound(pts):
    return [min(p[0] for p in pts), min(p[1] for p in pts), min(p[2] for p in pts),
            max(p[0] for p in pts), max(p[1] for p in pts), max(p[2] for p in pts)]


def element_box(e):
    """an element's box in centred item space (blocks), its own rotation applied"""
    pts = corners(list(e['from']) + list(e['to']))
    r = e.get('rotation')
    if r:
        o = r.get('origin', [8, 8, 8])
        if 'axis' in r:
            pts = [rot_axis(p, o, r['axis'], r.get('angle', 0)) for p in pts]
        else:
            for ax in ('x', 'y', 'z'):
                if r.get(ax): pts = [rot_axis(p, o, ax, r[ax]) for p in pts]
    return bound([tuple(c / 16 - 0.5 for c in p) for p in pts])


def euler_xyz(v, rot):
    """rotationXYZ (joml): v rotated by X, then Y, then Z as one matrix R = Rx * Ry * Rz applied to v"""
    for ax, d in (('z', rot[2]), ('y', rot[1]), ('x', rot[0])):
        if d: v = rot_axis(v, (0, 0, 0), ax, d)
    return v


def fixed(box, t):
    """the box through an ItemTransform (translation in pixels, rotation XYZ degrees, scale)"""
    tr = [c / 16 for c in t.get('translation', [0, 0, 0])]
    rot, sc = t.get('rotation', [0, 0, 0]), t.get('scale', [1, 1, 1])
    pts = [euler_xyz((p[0] * sc[0], p[1] * sc[1], p[2] * sc[2]), rot) for p in corners(box)]
    return bound([(p[0] + tr[0], p[1] + tr[1], p[2] + tr[2]) for p in pts])


def vol(b):
    return max(0.0, b[3] - b[0]) * max(0.0, b[4] - b[1]) * max(0.0, b[5] - b[2])


def union(a, b):
    return [min(a[0], b[0]), min(a[1], b[1]), min(a[2], b[2]), max(a[3], b[3]), max(a[4], b[4]), max(a[5], b[5])]


def union_all(bs):
    u = bs[0]
    for b in bs[1:]: u = union(u, b)
    return u


def contains(a, b):
    return all(a[i] <= b[i] + 1e-6 for i in range(3)) and all(a[i + 3] >= b[i + 3] - 1e-6 for i in range(3))


def merge(boxes):
    """drop boxes inside others, then merge the cheapest pairs until MAX_BOXES are left"""
    boxes = sorted(boxes, key=vol, reverse=True)
    kept = []
    for b in boxes:
        if not any(contains(k, b) for k in kept): kept.append(b)
    if len(kept) > 4 * MAX_BOXES:
        # (a big model: first gather the boxes by where their centres fall, on a grid of about 4 * MAX_BOXES cells)
        u = union_all(kept); lo, hi = u[:3], u[3:]
        n = max(2, round((4 * MAX_BOXES) ** (1 / 3)))
        cells = {}
        for b in kept:
            key = tuple(min(n - 1, int(((b[i] + b[i + 3]) / 2 - lo[i]) / max(1e-6, hi[i] - lo[i]) * n)) for i in range(3))
            cells[key] = union(cells[key], b) if key in cells else b
        kept = list(cells.values())
    while len(kept) > MAX_BOXES:
        best = None
        for i in range(len(kept)):
            for j in range(i + 1, len(kept)):
                u = union(kept[i], kept[j]); cost = vol(u) - vol(kept[i]) - vol(kept[j])
                if best is None or cost < best[0]: best = (cost, i, j, u)
        _, i, j, u = best
        kept = [k for n, k in enumerate(kept) if n not in (i, j)] + [u]
    return kept


def models_of(node, out):
    """every model an item definition can show, the fallback first"""
    if isinstance(node, dict):
        if node.get('type') in ('minecraft:model', 'model') and 'model' in node:
            out.append(node['model'])
        if 'fallback' in node: models_of(node['fallback'], out)
        for k, v in node.items():
            if k != 'fallback': models_of(v, out)
    elif isinstance(node, list):
        for v in node: models_of(v, out)
    return out


def used_models():
    """the item models the datapack names (on its displays, its gear, anything)"""
    ids = set()
    pat = re.compile(r'item_model"?\s*(?:[:=]|set value)\s*\\?"(bm:[a-z0-9_/.]+)')
    for f in glob.glob(f'{DP}/**/*', recursive=True):
        if os.path.isfile(f) and f.endswith(('.mcfunction', '.json')):
            ids.update(pat.findall(open(f, encoding='utf-8').read()))
    return ids


def r3(b):
    return [round(c, 3) for c in b]


def main():
    out = {}
    for mid in sorted(used_models()):
        ns, name = mid.split(':', 1)
        path = f'{RP}/{ns}/items/{name}.json'
        if not os.path.exists(path): continue
        refs = models_of(json.load(open(path)).get('model'), [])
        m = next((load_model(r) for r in refs if load_model(r)), None)
        if not m or not m[0]: continue
        boxes = merge([element_box(e) for e in m[0]])
        ent = {'b': [r3(b) for b in boxes]}
        t = m[1].get('fixed')
        if t:
            fb = [r3(fixed(b, t)) for b in boxes]
            if fb != ent['b']: ent['f'] = fb
        out[mid] = ent
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    json.dump(out, open(OUT, 'w'), separators=(',', ':'))
    print(f'shape_data: {len(out)} item models -> {OUT} ({os.path.getsize(OUT) // 1024} KB)')


if __name__ == '__main__':
    main()
