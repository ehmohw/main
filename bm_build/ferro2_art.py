"""7.6: THE FERRO'S ARMS AND SHIELDS (life/Ferro). The owner: "u can rebuild the Ferro as u said, minus pulling in items. Allow it to give a magnetic shield to u and other followers instead of it being worn". Black iron with an oil sheen, square, sixteen to a block:
  fer_plate   one of the three plates that go round whoever it's guarding      fer_arm    the goo it holds a weapon out on
  fer_blade fer_hammer fer_shield fer_whip fer_lash   what it makes for itself     few_<who>  what it's learned: their weapon (shadow_art's dark twin of it), in this
apply(root), after shadow_art (whose dsk_ parts these are)."""
import json, math, os, random, re
from PIL import Image
WEAPONS = dict(celi='ce_spear', leo='le_trident', demo='dm_scythe', dennis='dw_wrench', neighbor='nb_baton', capshun='mz_tool_pencil', tul='tu_gun', chef='cf_ladle', lightbringer='lb_staff', sovereign='ds_weapon_a')
hx = lambda h: tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
def _tex(cols, seed, n=16):
    r = random.Random(seed); im = Image.new('RGBA', (n, n))
    for y in range(n):
        for x in range(n):
            v = .5 + .5 * math.sin((x + 2 * math.sin(y * .55 + seed)) * .8 + y * .35); c = hx(cols[min(len(cols) - 1, int(v * len(cols)))]); k = r.randint(-5, 6); im.putpixel((x, y), tuple(max(0, min(255, q + k)) for q in c) + (255,))
    return im
def box(a, b, t, rot=None, light=0):
    e = {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': {}}
    for f, (i, j) in dict(north=(0, 1), south=(0, 1), east=(2, 1), west=(2, 1), up=(0, 2), down=(0, 2)).items(): e['faces'][f] = {'texture': '#' + t, 'uv': [0, 0, max(.5, min(16, round(abs(b[i] - a[i]), 2))), max(.5, min(16, round(abs(b[j] - a[j]), 2)))]}
    if rot: e['rotation'] = {'axis': rot[0], 'angle': rot[1], 'origin': list(rot[2])}
    if light: e['light_emission'] = light
    return e
C = (8, 8, 8)
def models():
    M = {}; spike = lambda x, y, z, h, t='g': [box((x - .7, y, z - .7), (x + .7, y + h * .5, z + .7), t), box((x - .35, y + h * .5, z - .35), (x + .35, y + h, z + .35), 's')]
    # (a plate: thick in the middle, the corners off it, a seam of light down it, and three spikes looking out, at -z)
    M['fer_plate'] = [box((4, 3, 7.4), (12, 13, 8.6), 'g'), box((3, 5, 7.5), (13, 11, 8.5), 'g'), box((5.2, 4.4, 6.9), (10.8, 11.6, 7.5), 's'), box((7.5, 3.6, 6.7), (8.5, 12.4, 7.0), 'l', None, 9)] + [box((x - .55, y - .55, 5.4), (x + .55, y + .55, 7), 'g') for x, y in ((6, 10), (10, 10), (8, 5.6))] + [box((x - .28, y - .28, 4.2), (x + .28, y + .28, 5.5), 's') for x, y in ((6, 10), (10, 10), (8, 5.6))]
    M['fer_arm'] = [box((7, 0, 7), (9, 5, 9), 'g'), box((6.6, 4.4, 6.6), (9.4, 7.4, 9.4), 'g', ('y', 22.5, C)), box((7.2, 7, 7.2), (8.8, 10.4, 8.8), 'g'), box((6.7, 9.8, 6.7), (9.3, 12, 9.3), 's')] + spike(6.4, 3, 8, 2.4) + spike(9.7, 5.4, 8.4, 2)
    grip = [box((7.3, 0, 7.3), (8.7, 5, 8.7), 'g'), box((6.6, 4.6, 6.8), (9.4, 6, 9.2), 's')]
    M['fer_blade'] = grip + [box((6.8, 6, 7.4), (9.2, 18, 8.6), 'g'), box((7.1, 18, 7.5), (8.9, 21, 8.5), 'g'), box((7.5, 21, 7.6), (8.5, 23.4, 8.4), 's'), box((6.3, 6.4, 7.7), (6.9, 17, 8.3), 's'), box((9.1, 6.4, 7.7), (9.7, 17, 8.3), 's'), box((7.7, 6.5, 7.2), (8.3, 17.5, 8.8), 'l', None, 9)]
    M['fer_hammer'] = [box((7.2, 0, 7.2), (8.8, 14, 8.8), 'g'), box((3, 12.5, 5), (13, 19, 11), 'g'), box((2, 13.4, 5.8), (3, 18.1, 10.2), 's'), box((13, 13.4, 5.8), (14, 18.1, 10.2), 's'), box((5, 14.8, 4.6), (11, 16.6, 11.4), 'l', None, 8)] + spike(8, 19, 8, 3.4) + spike(4.6, 19, 8, 2.2) + spike(11.4, 19, 8, 2.2)
    M['fer_shield'] = [box((1, 3, 7.2), (15, 17, 8.8), 'g'), box((3, 1, 7.3), (13, 19, 8.7), 'g'), box((3.4, 4.6, 6.6), (12.6, 15.4, 7.3), 's'), box((7.3, 2, 6.3), (8.7, 18, 6.7), 'l', None, 8), box((2, 9.4, 6.3), (14, 10.8, 6.7), 'l', None, 8), box((6.2, 8.2, 5), (9.8, 11.8, 6.6), 'g'), box((7.2, 9.2, 3), (8.8, 10.8, 5.1), 's')]
    M['fer_whip'] = grip + [box((8 - w + dx, 5.8 + i * 2.1, 8 - w), (8 + w + dx, 8 + i * 2.1, 8 + w), 'g' if i % 2 else 's') for i, (w, dx) in enumerate(((1, 0), (.95, .5), (.9, 1.1), (.8, 1.4), (.75, 1.1), (.7, .4), (.6, -.4), (.55, -1.1)))]
    M['fer_lash'] = [box((7.4, 7.4, 0), (8.6, 8.6, 16), 'g'), box((7.75, 8.5, 0), (8.25, 8.8, 16), 'l', None, 9)] + [box((6.9, 6.9, z), (9.1, 9.1, z + 1.6), 's', ('z', 45, C)) for z in (1, 5, 9, 13)]
    return M
def apply(rp):
    A = f'{rp}/assets/bm/'; jd = lambda o, f: json.dump(o, open(f, 'w'), separators=(',', ':')); n = 0; item = lambda k: jd({'model': {'type': 'minecraft:model', 'model': f'bm:item/{k}'}}, A + f'items/{k}.json')
    for k, cols, seed in (('fer_goo', ('#0c0c16', '#12121e', '#181a2c', '#241e44', '#141424', '#0e0e18'), 3), ('fer_sheen', ('#2a2a44', '#3a3468', '#5a4a9a', '#36508a', '#2c2c4c'), 7), ('fer_line', ('#8a7aff', '#a89aff', '#7ab4ff', '#9a8aff'), 5)): _tex(cols, seed).save(A + f'textures/block/{k}.png')
    tx = {'g': 'bm:block/fer_goo', 's': 'bm:block/fer_sheen', 'l': 'bm:block/fer_line', 'particle': 'bm:block/fer_goo'}
    for k, els in models().items(): u = {f['texture'][1:] for e in els for f in e['faces'].values()}; jd({'textures': {a: b for a, b in tx.items() if a in u or a == 'particle'}, 'elements': els}, A + f'models/item/{k}.json'); item(k); n += 1
    for k, m in WEAPONS.items():
        if os.path.exists(A + f'models/item/dsk_{m}.json'): jd({'parent': f'bm:item/dsk_{m}', 'textures': {'k': 'bm:block/fer_goo_t', 'particle': 'bm:block/fer_goo'}}, A + f'models/item/few_{k}.json'); item(f'few_{k}'); n += 1
    g = Image.new('RGBA', (32, 32)); a, b = (_tex(c, s, 32) for c, s in ((('#10101c', '#1a1a2c', '#241e44', '#14142a'), 3), (('#4a3f86', '#5a4a9a', '#3a4f8c'), 9))); r = random.Random(4)
    for y in range(32):
        for x in range(32): g.putpixel((x, y), (b if (x + y * 2) % 11 < 2 else a).getpixel((x, y)))
    g.save(A + 'textures/block/fer_goo_t.png'); print('ferro2_art:', n); return n
if __name__ == '__main__':
    R = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2', 'BlackMarket_RP'); apply(R); open(R + '.done', 'w').write(str(sum(len(f) for _, _, f in os.walk(R))))
