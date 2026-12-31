"""8.0: THE WRAITHFIRE ENGINE: Axiom with a second heart in him (life/AxiomFire). The owner: "Give him a mega blue/orange gradient laser in this form". His armor doesn't fit any more: every plate's come away from him a little, and there's fire in the gaps; his chest's an open furnace with two hearts in it;
he's stacks up his back, three prongs to each barrel, and his feet burn. `qw_<part>` for each `qm_<part>` (and every pair of eyes). `axf_laser`: a block's length of the beam, blue at his end and orange at the other; `axf_crack`: a piece of split ground."""
import copy, glob, json, math, os, random, re, sys
from PIL import Image
from fol5_kit import hexc, mix

APART = {'body': .55, 'gunl': .4, 'gunr': .4, 'legfl': .45, 'legfr': .45, 'legbl': .45, 'legbr': .45, 'shinfl': .5, 'shinfr': .5, 'shinbl': .5, 'shinbr': .5}


def fire(n, a, b, seed):
    r = random.Random(seed); im = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16): c = hexc(mix(a, b, max(0, min(1, y / 15 + r.uniform(-.18, .18))))); im.putpixel((x, y), tuple(c[:3]) + (255,))
    return im


def box(a, b, t, light=15):
    a = [round(max(-15.95, min(31.95, v)), 3) for v in a]
    b = [round(max(-15.95, min(31.95, v)), 3) for v in b]
    return {'from': a, 'to': b, 'light_emission': light, 'shade': False, 'faces': {f: {'uv': [0, 0, min(16, max(1, w)), min(16, max(1, h))], 'texture': '#' + t} for f, w, h in (('north', b[0] - a[0], b[1] - a[1]), ('south', b[0] - a[0], b[1] - a[1]), ('east', b[2] - a[2], b[1] - a[1]), ('west', b[2] - a[2], b[1] - a[1]), ('up', b[0] - a[0], b[2] - a[2]), ('down', b[0] - a[0], b[2] - a[2]))}}


def apply(rp):
    T, M, I = (os.path.join(rp, 'assets/bm', q) for q in ('textures/block', 'models/item', 'items')); have = set()
    # (his own, off the grid they're on now (minecrafty's nw_), and into this one's colors by how light each dot is)
    RAMP = {'st': ('#0a0c12', '#20263a', '#46526e', '#93a4c4'), 'st2': ('#08090e', '#181c2a', '#343e56', '#74849f'), 'bl': ('#05070c', '#10131c', '#1e2434', '#3a4660'), 'bl2': ('#05070c', '#141826', '#262e42', '#46546e'), 'dk': ('#040508', '#0a0c12', '#141722', '#242a3a'), 'tr': ('#8a2a06', '#e05a10', '#ff9a3a', '#ffe0a0'), 'leaf': ('#7a2408', '#d8500e', '#ff8a24', '#ffd890'), 'x': ('#0c1a3a', '#1a5ac8', '#4ac0ff', '#e0fbff'), 'core': ('#c23a0a', '#ff8a24', '#ffd070', '#ffffff'), 'glow': ('#1040c0', '#2a9aff', '#8af0ff', '#ffffff')}
    for f in glob.glob(f'{T}/nw_qm_*.png'):
        k = os.path.basename(f)[6:-4]
        if k not in RAMP and not re.fullmatch(r'face(_[a-z]+)?', k) or k.endswith(('_dread', '_rust', '_vorn')): continue
        im = Image.open(f).convert('RGBA'); px = im.load(); R4 = [hexc(c) for c in RAMP.get(k, RAMP['bl'])]; L = sorted(sum(px[x, y][:3]) for x in range(im.width) for y in range(im.height) if px[x, y][3]); lo, hi = L[len(L) // 50], max(L[len(L) // 50] + 1, L[-1 - len(L) // 50])
        for x in range(im.width):
            for y in range(im.height):
                r, g, b, al = px[x, y]
                if k.startswith('face') and max(r, g, b) - min(r, g, b) > 70:                 # (his eyes: as they are, but for the red ones, that are the blue of the fire)
                    if k in ('face', 'face_happy', 'face_surprised', 'face_hurt', 'face_sleepy', 'face_blink', 'face_serious'): u = max(r, g, b) / 255; px[x, y] = (int(110 * u * u), int(225 * u), 255 if u > .5 else int(255 * u * 1.5), al)
                    continue
                u = max(0, min(1, (r + g + b - lo) / (hi - lo))) * 3; i = min(2, int(u)); px[x, y] = tuple(int(R4[i][c] * (1 - u + i) + R4[i + 1][c] * (u - i)) for c in range(3)) + (al,)
        im.save(f[:-4] + '_wf.png'); have.add('nw_qm_' + k)
    fire(0, '#dffbff', '#1a78ff', 3).save(f'{T}/axf_fb.png'); fire(0, '#fff0b8', '#ff6a14', 4).save(f'{T}/axf_fo.png'); fire(0, '#3aa8ff', '#ff8a24', 5).save(f'{T}/axf_fm.png')
    F = {'fb': 'bm:block/axf_fb', 'fo': 'bm:block/axf_fo', 'fm': 'bm:block/axf_fm'}; n = 0
    names = [os.path.basename(f)[:-5] for f in glob.glob(f'{M}/qm_*.json')]; names = [q for q in names if q.count('_') == 1 or q.startswith('qm_head_x') and q.count('_') == 2]
    for q in names:
        j = json.load(open(f'{M}/{q}.json')); part = q.split('_')[1]; j['textures'] = {**{k: v + '_wf' if v.split('/')[-1] in have else v for k, v in j['textures'].items()}, **F}; es = j['elements']
        lo = [min(e['from'][i] for e in es) for i in range(3)]; hi = [max(e['to'][i] for e in es) for i in range(3)]; mid = [(a + b) / 2 for a, b in zip(lo, hi)]
        if part in APART:
            d = APART[part]
            for e in es:
                for i in range(3):
                    c = (e['from'][i] + e['to'][i]) / 2 - mid[i]; s = d * (1 if c > .8 else -1 if c < -.8 else 0)
                    e['from'][i] = round(e['from'][i] + s, 3); e['to'][i] = round(e['to'][i] + s, 3)
                    if 'rotation' in e and 'origin' in e['rotation']: e['rotation']['origin'][i] = round(e['rotation']['origin'][i] + s, 3)
            es.append(box([lo[i] + (hi[i] - lo[i]) * .24 for i in range(3)], [hi[i] - (hi[i] - lo[i]) * .24 for i in range(3)], 'fm'))
        if part == 'body':
            # (8.0e: sleek, aerodynamic, deadly speed-chassis — swept razor delta wings, tapered predatory prow, twin afterburners, framed twin-heart plasma reactor)
            z = lo[2] - .9
            # Angled obsidian reactor ribcage framing the twin cyan + solar-orange plasma hearts
            es += [box((4.2, 6.2, z), (11.8, 7.2, z + 1.5), 'qm_dk', 0), box((4.2, 12.6, z), (11.8, 13.6, z + 1.5), 'qm_dk', 0),
                   box((4.2, 7.2, z), (5.2, 12.6, z + 1.5), 'qm_dk', 0), box((10.8, 7.2, z), (11.8, 12.6, z + 1.5), 'qm_dk', 0),
                   box((5.2, 7.2, z + .9), (10.8, 12.6, z + 1.4), 'fm'),
                   box((5.7, 9.2, z - .55), (7.8, 11.4, z + 1.0), 'fb'), box((8.2, 8.2, z - .55), (10.3, 10.4, z + 1.0), 'fo'),
                   box((4.6, 13.4, z + .2), (11.4, 14.0, z + 1.4), 'fb')]  # glowing upper collar vent
            # Swept-back razor delta aero-wings (replacing the clunky vertical smokestacks!)
            for sx in (-1, 1):
                bx = -1.6 if sx < 0 else 16.0
                for i in range(6):
                    wx0 = bx + sx * i * 1.35
                    wx1 = wx0 + (1.6 if sx > 0 else 1.6)
                    wy0 = 11.2 + i * 1.35
                    wy1 = wy0 + 1.55 - i * 0.12
                    wz0 = 6.5 + i * 3.1
                    wz1 = 15.0 + i * 3.4
                    es += [box((wx0, wy0, wz0), (wx1, wy1, wz1), 'qm_dk' if i % 2 == 0 else 'qm_st2', 0)]
                    # Glowing cyan soulfire plasma edge along the swept leading/trailing ridge
                    es += [box((wx0 + .35, wy1 - .2, wz0 + 1.2), (wx1 - .35, wy1 + .45, wz1 - .4), 'fb' if i < 4 else 'fo')]
                # Razor wingtip plasma trail fin (kept strictly <= 31.9 inside Minecraft's [-16, 32] element bounds)
                tx = bx + sx * 8.2
                es += [box((tx, 19.2, 23.0), (tx + 1.1, 20.1, 29.6), 'fb'),
                       box((tx + .2, 19.4, 29.4), (tx + .9, 19.9, 31.9), 'fo')]
            # Predatory tapered arrowhead nose-prow & chin splitter with cyan intake vents
            es += [box((5.6, 3.0, lo[2] - 3.8), (10.4, 5.4, lo[2] + 1.2), 'qm_dk', 0),
                   box((6.5, 3.4, lo[2] - 6.4), (9.5, 4.9, lo[2] - 3.6), 'qm_st2', 0),
                   box((7.3, 3.7, lo[2] - 8.6), (8.7, 4.5, lo[2] - 6.2), 'qm_st', 0),
                   box((5.2, 3.8, lo[2] - 3.2), (5.7, 4.7, lo[2] + .4), 'fb'),
                   box((10.3, 3.8, lo[2] - 3.2), (10.8, 4.7, lo[2] + .4), 'fb')]
            # Twin sculpted vector-thrust afterburners tucked sleekly into the rear fuselage (blue core -> orange outer plasma)
            for x in (2.8, 9.4):
                es += [box((x, 6.2, 16.4), (x + 3.8, 10.0, 21.8), 'qm_dk', 0),
                       box((x - .2, 6.6, 19.6), (x + 4.0, 9.6, 22.2), 'qm_st2', 0),
                       box((x + .45, 6.85, 22.0), (x + 3.35, 9.35, 25.4), 'fo'),
                       box((x + 1.0, 7.4, 25.2), (x + 2.8, 8.8, 30.2), 'fb')]
            # Low-profile dorsal spine blade (swept back, sleek instead of boxy smokestacks)
            es += [box((7.2, 14.8, 8.5), (8.8, 18.2, 19.5), 'qm_dk', 0),
                   box((7.55, 18.0, 12.0), (8.45, 19.4, 23.2), 'fb')]
        if part in ('barl', 'barr'):
            c = mid; z = lo[2]
            # Elongated railgun plasma prongs with glowing cyan energy rails
            for a in (90, 210, 330):
                x, y = c[0] + 2.1 * math.cos(math.radians(a)), c[1] + 2.1 * math.sin(math.radians(a))
                es += [box((x - .55, y - .55, z - 5.2), (x + .55, y + .55, z + 1.8), 'qm_dk', 0),
                       box((x - .3, y - .3, z - 6.4), (x + .3, y + .3, z - 4.8), 'fb')]
            es.append(box((c[0] - .75, c[1] - .75, z - 1.2), (c[0] + .75, c[1] + .75, z + .8), 'fo'))
        if part.startswith('shin'):
            es += [box((lo[0] + .3, lo[1] - .15, lo[2] + .3), (hi[0] - .3, lo[1] + .85, hi[2] - .3), 'fo'),
                   box((mid[0] - .5, lo[1] + 1.2, hi[2] - .2), (mid[0] + .5, hi[1] - 1.0, hi[2] + .9), 'fb')]
        if part == 'head':
            # Sleek swept-back aero crown crest & glowing cyan chin/visor accents
            es += [box((mid[0] - 4.2, lo[1] - .5, lo[2] + .5), (mid[0] + 4.2, lo[1] + .5, hi[2] - .8), 'fo'),
                   box((mid[0] - .6, hi[1] - .2, lo[2] + 1.5), (mid[0] + .6, hi[1] + 2.0, hi[2] + 3.6), 'qm_dk', 0),
                   box((mid[0] - .3, hi[1] + 1.8, lo[2] + 3.0), (mid[0] + .3, hi[1] + 2.6, hi[2] + 4.8), 'fb')]
        for e in es:                                                       # (whatever it borrowed, it has)
            for f in e['faces'].values():
                k = f['texture'][1:]
                if k not in j['textures']: j['textures'][k] = f'bm:block/nw_{k}_wf' if 'nw_' + k in have else F['fm']
        nm = 'qw_' + q[3:]; json.dump(j, open(f'{M}/{nm}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{nm}'}}, open(f'{I}/{nm}.json', 'w')); n += 1
    # (8.0e: dedicated Wraithfire flying jet boosters & flat core so flight never reverts to Autumn boosters)
    for jq in [os.path.basename(f)[:-5] for f in glob.glob(f'{M}/qj_*.json')]:
        if jq.count('_') != 1: continue
        j = json.load(open(f'{M}/{jq}.json')); j['textures'] = {**{k: v + '_wf' if v.split('/')[-1] in have else v for k, v in j['textures'].items()}, **F}
        es = j['elements']; lo = [min(e['from'][i] for e in es) for i in range(3)]; hi = [max(e['to'][i] for e in es) for i in range(3)]; mid = [(a + b) / 2 for a, b in zip(lo, hi)]
        if jq.startswith('qj_shin'):
            y_hi = max(-14.6, lo[1] + .4); y_mid = max(-15.3, lo[1] - 1.2); y_lo = max(-15.95, lo[1] - 2.4)
            es += [box((mid[0] - 1.6, y_mid, mid[2] - 1.6), (mid[0] + 1.6, y_hi, mid[2] + 1.6), 'fo'),
                   box((mid[0] - 1.0, y_lo, mid[2] - 1.0), (mid[0] + 1.0, y_mid + .2, mid[2] + 1.0), 'fb')]
        nm = 'qw_j' + jq[3:]; json.dump(j, open(f'{M}/{nm}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{nm}'}}, open(f'{I}/{nm}.json', 'w')); n += 1
    # the beam: down its length, his blue, and white where they meet, and orange. A hot middle, and two skins to it you can see through
    for s, al, a, b in (('0', 255, '#f4feff', '#fff6dc'), ('1', 205, '#2a9aff', '#ff8420'), ('2', 105, '#1a50ff', '#ff4a0c')):
        r = random.Random(s); im = Image.new('RGBA', (64, 64))
        for y in range(64):
            for x in range(16): u = max(0, min(1, (y / 63 - .5) * 1.35 + .5 + r.uniform(-.07, .07))); c = hexc(mix(a, b, u)); g = 1.12 if (x * 3 + y) % 11 < 2 else 1; [im.putpixel((x * 4 + z, y), tuple(min(255, int(v * g)) for v in c[:3]) + (al,)) for z in range(4)]
        im.save(f'{T}/axf_l{s}.png')
    def tube(w, t):
        a, b = 8 - w, 8 + w; f = lambda uv, rot=0: {'uv': uv, 'texture': '#' + t, **({'rotation': rot} if rot else {})}
        return {'from': [a, a, 0], 'to': [b, b, 16], 'light_emission': 15, 'shade': False, 'faces': {'up': f([0, 0, 16, 16]), 'down': f([0, 16, 16, 0]), 'east': f([0, 16, 16, 0], 90), 'west': f([0, 0, 16, 16], 90), 'north': f([0, 0, 16, 2]), 'south': f([0, 14, 16, 16])}}
    json.dump({'textures': {'a': 'bm:block/axf_l0', 'b': 'bm:block/axf_l1', 'c': 'bm:block/axf_l2', 'particle': 'bm:block/axf_l0'}, 'elements': [tube(3, 'a'), tube(5.4, 'b'), tube(8, 'c')]}, open(f'{M}/axf_laser.json', 'w'))
    r = random.Random(8); im = Image.new('RGBA', (16, 16)); x = 8.0
    for y in range(16):
        x = max(4, min(11, x + r.choice((-1, 0, 1)))) if y < 14 else 8
        for d, c, al in ((-3, '#ff5a10', 110), (-2, '#ff8a24', 220), (-1, '#4ab4ff', 255), (0, '#f0fcff', 255), (1, '#4ab4ff', 255), (2, '#ff8a24', 220), (3, '#ff5a10', 110)): im.putpixel((int(x) + d, y), tuple(hexc(c)[:3]) + (al,))
        if y in (4, 10): [im.putpixel((max(0, min(15, int(x) + k * (1 if y == 4 else -1))), min(15, y + k // 2)), tuple(hexc('#ffb04a')[:3]) + (230,)) for k in range(3, 8)]
    im.save(f'{T}/axf_crack.png'); json.dump({'textures': {'a': 'bm:block/axf_crack', 'particle': 'bm:block/axf_crack'}, 'elements': [{'from': [0, 8, 0], 'to': [16, 8, 16], 'light_emission': 15, 'shade': False, 'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#a'}, 'down': {'uv': [0, 0, 16, 16], 'texture': '#a'}}}]}, open(f'{M}/axf_crack.json', 'w'))
    for q in ('axf_laser', 'axf_crack'): json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{q}'}}, open(f'{I}/{q}.json', 'w'))
    # (8.0b, the owner: "i think Axiom's engine faces the wrong way in boat mode, and the propeller doesnt spin": the screw's off the engine, and a piece of its own, about its own middle: client Stomp turns it)
    for f in glob.glob(f'{M}/qj_drill_boat*.json'):
        j = json.load(open(f)); q = os.path.basename(f)[:-5].replace('qj_drill_boat', 'qj_screw')
        if j.get('split'): continue
        sc, j['elements'], j['split'] = j['elements'][-6:], j['elements'][:-6], True; k = copy.deepcopy(j); k.pop('split'); c = [(min(e['from'][i] for e in sc[4:]) + max(e['to'][i] for e in sc[4:])) / 2 for i in range(3)]; print(q, 'from the middle:', [round(v - 8, 3) for v in c])
        for e in sc:
            for v in (e['from'], e['to'], *([e['rotation']['origin']] if 'origin' in e.get('rotation', {}) else [])):
                for i in range(3): v[i] = round(v[i] + 8 - c[i], 3)
        k['elements'] = sc; json.dump(k, open(f'{M}/{q}.json', 'w'), separators=(',', ':')); json.dump(j, open(f, 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{q}'}}, open(f'{I}/{q}.json', 'w'))
    print('axiom4_art:', n, 'parts in wraithfire')


if __name__ == '__main__': apply(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'))
