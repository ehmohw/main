"""EMMA'S CRESCENT, the shape of it. The owner: "can you make Emma's axe face and be rotated the same way as a vanilla axe? also update the 3d model of her axe to match the icon more? the one the player uses and the one she fights with?"
Both are this: measured off the owner's icon (ref/emma_axe.png, 64 texels), along its shaft (u: up toward the head, 0 at the star), out toward the blade (v), and through it (w).
  her own   phase57_art's ee_armr: the shaft forward out of her fist, the blade beneath it, so it leads a downward chop
  yours     the item in the hand, on the ground and in a frame: laid out in the item's own square just as the icon is, and held by the very numbers vanilla holds an axe by
apply(root) puts it in a pack that's built already (python3 crescent_axe.py)."""
import glob, json, math, os

GLASS, WHITE, FULL = [1, 3.6, 15, 7.6], [0, 0, 16, 1.1], None


def boxes():
    """[(u0, u1, v0, v1, w (half), texture, uv)]"""
    B = []
    add = lambda u0, u1, v0, v1, w, t, uv=FULL: B.append((u0, u1, v0, v1, w, t, uv))
    # ---- the shaft, from the head down: steel, a collar, the grip, a slim rod, a knob and its cap
    add(-13, -2, -1.9, 1.9, 1.7, 'ee_steel'); add(-15.4, -13, -2.6, 2.6, 2.4, 'ee_steel_dk'); add(-34, -15.4, -2.0, 2.0, 1.9, 'ee_shaft')
    add(-35.4, -34, -2.4, 2.4, 2.2, 'ee_steel_dk'); add(-46, -35.4, -1.2, 1.2, 1.1, 'ee_steel'); add(-50, -46, -2.3, 2.3, 2.1, 'ee_shaft'); add(-55, -50, -1.6, 1.6, 1.5, 'ee_steel_lt')
    # ---- the crescent, a row at a time: glass, and a white edge that thins to nothing. (A disc, bitten into over and under the star)
    R, cu, cv = 16.6, 1.0, 9.2
    inner = lambda d: 1.0 if d < 3 else 4.6 if d < 5 else 8.2 if d < 7 else 10.2 if d < 9 else 10.8 if d < 11 else 10.0 if d < 12.6 else 8.2 if d < 14.2 else 6.2
    n = 23; h = 2 * R / n
    for i in range(n):
        u0 = cu - R + i * h; d = abs(u0 + h / 2 - cu); out = cv + math.sqrt(max(0, R * R - d * d)); v0 = inner(d)
        rim = 2.6 + 0.05 * d
        if d > 12.8: add(u0, u0 + h, v0, (out if d < 15.4 else 11.4), 0.55, 'ee_blade', WHITE); continue
        add(u0, u0 + h, v0, out - rim, 1.0, 'ee_blade', GLASS)
        add(u0, u0 + h, out - rim, out, 0.5, 'ee_blade', WHITE)
        if d < 5: add(u0, u0 + h, 1.5, 8.5, 1.45, 'ee_steel')                                # (its socket, at the star)
    # ---- the star: four points, and the dark gem
    add(-4.4, 4.4, -4.4, 4.4, 2.2, 'em2_pink')
    for s in (1, -1):
        add(*sorted((s * 4.4, s * 7.4)), -2.7, 2.7, 1.9, 'em2_pink'); add(*sorted((s * 7.4, s * 10.4)), -1.2, 1.2, 1.5, 'em2_pink')
        add(-2.7, 2.7, *sorted((s * 4.4, s * 7.4)), 1.9, 'em2_pink'); add(-1.2, 1.2, *sorted((s * 7.4, s * 10.0)), 1.5, 'em2_pink')
    add(-2.3, 2.3, -2.3, 2.3, 2.8, 'ee_magenta', [0, 2.6, 16, 3.9]); add(-0.2, 1.4, -1.4, 0.2, 3.0, 'ee_magenta', [2, 0.3, 14, 1.2])
    # ---- the spike over it, leaning back; and the hook behind, curling down
    add(10.4, 13.2, -2.2, 0.5, 1.0, 'ee_blade', GLASS); add(13.2, 16, -2.8, -0.9, 0.8, 'ee_blade', GLASS); add(16, 18, -3.2, -2.1, 0.5, 'ee_blade', WHITE)
    add(-0.6, 2.8, -12.0, -9.0, 1.0, 'ee_blade', GLASS); add(-4.4, 1.0, -13.6, -11.0, 0.9, 'ee_blade', GLASS); add(-8.4, -4.4, -13.9, -12.0, 0.7, 'ee_blade', GLASS); add(-11, -8.4, -13.6, -12.6, 0.5, 'ee_blade', WHITE)
    return B


def _uv(uv, a, b): return list(uv) if uv else [0, 0, round(min(16, max(a, 0.25)), 3), round(min(16, max(b, 0.25)), 3)]


# ---------------------------------------------------------------------------------------------------- hers
K, FIST, GRIP = 0.42, -31.0, 13.7            # (a texel, in her own design units; where on the shaft she holds it; and how high her fist is)


def hers(cx, el, pv):
    """phase57_art.arm's: by its own _el, in design units (-z is her front)"""
    out = []
    for u0, u1, v0, v1, w, t, uv in boxes():
        a, b = (cx - w * K, GRIP - v1 * K, -(u1 - FIST) * K), (cx + w * K, GRIP - v0 * K, -(u0 - FIST) * K)
        out.append(el(a, b, t, pv, uv={f: uv for f in ('north', 'south', 'east', 'west', 'up', 'down')} if uv else None))
    return out


# ---------------------------------------------------------------------------------------------------- yours
STAR = (16 - 16.5 / 4, 36 / 4)                # (the star's middle in the icon as it's drawn now, blade up and to the left: y from the bottom, x)


def _held():
    """vanilla's own way of holding an axe (minecraft:item/handheld), a good deal bigger, and with the hand still on the same bit of the shaft"""
    def rot(v, r):
        x, y, z = v; a, b, c = (math.radians(q) for q in r)                                    # (as the game turns it: x, then y, then z, the last one first)
        x, y = x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c)
        x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
        y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
        return x, y, z
    van = {'thirdperson': ((0, -90, 55), (0, 4.0, 0.5), 0.85, 1.35), 'firstperson': ((0, -90, 25), (1.13, 3.2, 1.13), 0.68, 0.95)}
    grip, d = (-4.6, -4.6, 0), {}
    for k, (r, t, s0, s) in van.items():
        g = rot(grip, r); at = [round(t[i] + (s0 - s) * g[i], 3) for i in range(3)]
        d[k + '_righthand'] = {'rotation': list(r), 'translation': at, 'scale': [s] * 3}
        d[k + '_lefthand'] = {'rotation': [r[0], -r[1], -r[2]], 'translation': at, 'scale': [s] * 3}
    d['ground'] = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.7] * 3}
    d['fixed'] = {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1.1] * 3}
    d['head'] = {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]}
    return d


def item(textures):
    y, x = STAR; out = []
    for u0, u1, v0, v1, w, t, uv in boxes():
        k = 0.25                                                                             # (upright, blade to the left; then the whole of it leaned over to the right, about the star)
        fr, to = (x - v1 * k, y + u0 * k, 8 - w * k), (x - v0 * k, y + u1 * k, 8 + w * k)
        a, b, c = to[0] - fr[0], to[1] - fr[1], to[2] - fr[2]
        sz = {'north': (a, b), 'south': (a, b), 'east': (c, b), 'west': (c, b), 'up': (a, c), 'down': (a, c)}
        out.append({'from': [round(q, 3) for q in fr], 'to': [round(q, 3) for q in to], 'rotation': {'origin': [round(x, 3), round(y, 3), 8], 'axis': 'z', 'angle': -45},
                    'faces': {f: {'uv': _uv(uv, *s), 'texture': '#' + t} for f, s in sz.items()}})
    used = {t for *_q, t, _uv2 in boxes()}
    tex = {k: v for k, v in textures.items() if k in used}; tex['particle'] = tex['ee_steel']
    return {'textures': tex, 'elements': out, 'display': _held()}


def icon(im):
    """the owner's sprite, turned over its own shaft: the blade up and to the left, as vanilla's is"""
    from PIL import Image
    return im.transpose(Image.Transpose.TRANSVERSE)


# ---------------------------------------------------------------------------------------------------- a pack that's built
OLD = ['ee_shaft', 'ee_steel', 'ee_steel_lt', 'ee_steel_dk', 'em2_pink', 'ee_magenta', 'ee_steel_lt', 'ee_blade']


def apply(root):
    from PIL import Image
    import phase57_art as EA
    A = root + '/assets/bm/'; n = 0
    new = hers(EA.PIVOT['armr'][0], EA._el, EA.PIVOT['armr'])
    for p in glob.glob(A + 'models/item/e*_armr*.json'):
        j = json.load(open(p)); els = j.get('elements') or []
        at = next((i for i, e in enumerate(els) if any(f['texture'].endswith('_shaft') for f in e['faces'].values())), None)
        if at is None or len(els) - at != 13: continue
        name = lambda e: next(iter(e['faces'].values()))['texture'][1:]
        to = {o: name(els[at + i]) for i, o in enumerate(OLD)}; lit = {o: els[at + i].get('light_emission') for i, o in enumerate(OLD)}
        add = json.loads(json.dumps(new))
        for e in add:
            o = name(e)
            if lit[o]: e['light_emission'] = lit[o]
            for f in e['faces'].values(): f['texture'] = '#' + to[o]
        j['elements'] = els[:at] + add
        json.dump(j, open(p, 'w'), separators=(',', ':')); n += 1
    arm = json.load(open(A + 'models/item/ee_armr.json'))
    json.dump(item(arm['textures']), open(A + 'models/item/emma_crescent_3d.json', 'w'), separators=(',', ':'))
    p = A + 'textures/item/emma_crescent.png'; im = Image.open(p).convert('RGBA'); w, h = im.size
    # (which side of its shaft the blade's on: turned over only if it's still the old way)
    right = sum(im.getpixel((x, y))[3] > 0 for x in range(w) for y in range(h) if x - (w - 1) * 0.5 + y - (h - 1) * 0.5 > 6); left = sum(im.getpixel((x, y))[3] > 0 for x in range(w) for y in range(h) if x - (w - 1) * 0.5 + y - (h - 1) * 0.5 < -6)
    if right > left: icon(im).save(p)
    return n


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP')
    print("Emma's axe:", apply(root), 'arms')
