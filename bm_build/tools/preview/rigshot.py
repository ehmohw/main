"""Any rigfol-built follower, in any pose, drawn from the very commands the game gets (its place offsets, its pose
transformations, its parts' item models) - no client needed.

    import rigshot as RS
    img = RS.shot(bloo_art, bloo_art.POSES['idle_a'], view=(-30, 10))       # a PIL image
    RS.sheet([(img, 'idle')], 'out.png')
"""
import json, os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, HERE); sys.path.insert(0, ROOT)
import draftkit as K
import rigfol as RF

RP = os.path.join(ROOT, 'out_p2', 'BlackMarket_RP')


def _model(item_model, data=None):
    """an item model id -> the block-model id its item definition falls back to (or picks for this custom_model_data string)"""
    ns, p = item_model.split(':')
    f = os.path.join(RP, 'assets', ns, 'items', p + '.json')
    if not os.path.exists(f):
        return f'{ns}:item/{p}'
    def walk(m):
        if isinstance(m, dict):
            if m.get('type', '').endswith('model') and 'model' in m and isinstance(m['model'], str):
                return m['model']
            if data is not None and 'cases' in m:
                for c in m['cases']:
                    if c.get('when') == data or (isinstance(c.get('when'), list) and data in c['when']):
                        return walk(c['model'])
            for k in ('fallback', 'model', 'on_false', 'on_true'):
                if k in m:
                    r = walk(m[k])
                    if r:
                        return r
        return None
    return walk(json.load(open(f))['model']) or f'{ns}:item/{p}'


def parts(A, pose, scale=None, at=(0.0, 0.0, 0.0), swap=()):
    """[(model id, world position, left rotation, translation, scale)] for every shown part"""
    S = scale or A.RIG_SCALE
    sel = lambda p=None: '@e[tag=X' + (f',tag=p_{p}]' if p else ']')
    pos = {}
    for l in RF.place(A, S / 16, sel):
        m = re.match(r'execute positioned \^(-?[\d.]+) \^(-?[\d.]+) \^(-?[\d.]+) run tp @e\[tag=X,tag=p_([a-z0-9_]+)\]', l)
        if m:
            x, y, z, p = float(m.group(1)), float(m.group(2)), float(m.group(3)), m.group(4)
            pos[p] = (at[0] + x, at[1] + y, at[2] + z)          # (facing south: ^left is +x, ^forward +z)
    xf = {}
    for l in RF.pose(A, pose, S, 1, sel, swap=swap, keep=True):
        m = re.match(r'execute as @e\[tag=X,tag=p_([a-z0-9_]+)\] run data merge entity @s (.*)$', l)
        if not m:
            continue
        p, nbt = m.group(1), m.group(2)
        g = lambda k: [float(v.rstrip('f')) for v in re.search(k + r':\[([^\]]*)\]', nbt).group(1).split(',')] if re.search(k + r':\[', nbt) else None
        xf.setdefault(p, {}).update({k: v for k, v in (('left', g('left_rotation')), ('t', g('translation')), ('s', g('scale'))) if v})
        mm = re.search(r'"minecraft:item_model" set value "([^"]+)"|item_model":"([^"]+)"', l)
        if mm:
            xf[p]['model'] = mm.group(1) or mm.group(2)
    out = []
    for p in A.PARTS:
        if p not in pos:
            continue
        if hasattr(A, 'HIDDEN') and A.HIDDEN(p, pose):
            continue
        nbt = RF.part_nbt(A, p, ['t'], S)
        im = re.search(r'"minecraft:item_model":"([^"]+)"', nbt).group(1)
        d = xf.get(p, {})
        sc = d.get('s', [S, S, S])[0]
        out.append((_model(d.get('model', im)), pos[p], tuple(d.get('left', (0, 0, 0, 1))), tuple(d.get('t', (0, 0, 0))), sc))
    return out


def shot(A, pose, view=(-30, 10), size=320, span=None, center=None, label='', scale=None):
    s = K.multi_scene(RP, K.REAL_RP)
    ps = parts(A, pose, scale)
    for mid, pos, left, t, sc in ps:
        s.display(mid, pos=pos, yaw=0, translation=t, scale=sc, left=left)
    ys = [p[1][1] for p in ps] or [1.0]
    h = max(ys) + 0.4
    return K.label(s.render(view, size=size, span=span or max(1.6, h * 1.4), center=center or (0, h / 2, 0)), label)


def sheet(tiles, out, cols=4, title=None):
    return K.sheet(tiles, out, cols=cols, title=title)
