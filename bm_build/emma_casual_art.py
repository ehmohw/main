"""4.4d: EMMA'S FLOWER TOP AND HER COZY SWEATER, over again. (The owner: "Can you rework Emma's cozy sweater and flower top outfits so they are on the same quality level as her other outfits?") What they were, they are: pink, with the big flower on
the front of it, and white trousers; purple and warm, with a pocket, and jeans. The cloth's painted by fits_art's brushes, and the body and sleeves are cut again: a blouse with a frill at the waist, lace and puffed sleeves; a cable-knit jumper with
a yoke of stars, a rolled neck, ribbing and turned-up jeans. Her legs keep their shape (the shoes come off them: shoes_art), in new cloth.
apply(root) is run by gen_rp after fits_art; on its own, over the pack already built."""
import copy, glob, json, os
import fits_art as F
from fits_art import Cloth, box, flare, tuck

W = dict(t=(4.9, 11.1, 5.9, 10.1), top=19.6)


def cloths():
    t = Cloth('#ffb3d3', 'fta', 'twill', 3); [t.pic('blossom', x, y, '#f07ab0', '#fff2a8') for x, y in ((6, 10), (40, 4), (22, 30), (50, 40), (8, 50))]
    f = Cloth('#ffb3d3', 'ftb', 'twill', 2); f.band(2, 5, '#ffffff', '#f07ab0', 'zig')
    for a in range(5):                                         # (the flower: five petals, each lit from above, and the heart of it)
        import math
        px, py = 32 + 10.5 * math.sin(a * 2 * math.pi / 5), 31 - 10.5 * math.cos(a * 2 * math.pi / 5)
        for y in range(64):
            for x in range(64):
                d = ((x - px) ** 2 + (y - py) ** 2) ** .5
                if d < 8.4: f.put(x, y, '#8e1878' if d > 7.3 else '#d92fb4', 0 if d > 7.3 else 26 - 5.5 * d + 8 * math.sin(math.atan2(y - 31, x - 32) * 9))
    for y in range(64):
        for x in range(64):
            d = ((x - 32) ** 2 + (y - 31) ** 2) ** .5
            if d < 6.6: f.put(x, y, '#c98a1c' if d > 5.6 else '#ffd84a', 0 if d > 5.6 else (22 if (x + y) % 3 == 0 else -6) + (8 if y < 30 else -8))
    for (x, y), q in (((8, 44), 1), ((49, 46), -1), ((11, 14), 1), ((47, 13), -1)): f.pic('blossom', x, y, '#d92fb4', '#ffd84a')
    for i in range(12): f.put(20 - i, 40 + i // 2, '#5f9e5a', 6); f.put(44 + i, 40 + i // 2, '#5f9e5a', 6)
    [f.pic('leaf', x, y, '#6fb56a', '#4a8a48') for x, y in ((12, 34), (46, 34))]
    k = Cloth('#ff9fc8', 'ftk', 'twill', 0); k.gathers(); k.vine(30, '#d92fb4', '#ffd84a', 'blossom'); k.scallop(54, '#ffffff')
    p = Cloth('#f6f1ef', 'ftp', 'twill', 3); [p.put(1, y, '#e3cfd6', -4) for y in range(64)]; [p.pic('blossom', x, y, '#f3b6d2', '#ffe9a0') for x, y in ((12, 40), (40, 14), (44, 46))]
    l = F.lace('#ffffff', 'ftl')
    sh = Cloth('#c23a8c', 'fts', 'satin', 0); sh.band(0, 4, '#ffffff', '#ff9fc8', 'dot')
    j = Cloth('#6d31c4', 'csa', 'cable', 0); j.band(56, 8, '#4d1f94')
    h = Cloth('#6d31c4', 'csb', 'cable', 0); h.band(5, 13, '#43198a'); [h.pic('star', x, 8, '#ffe27a', '#fff6d0') for x in range(2, 64, 11)]; h.band(4, 1, '#cdb4f6'); h.band(18, 1, '#cdb4f6')
    r = Cloth('#4d1f94', 'csr', 'knit', 0)
    for y in range(64):
        for x in range(64): r.shade(x, y, (13, 5, -9, -15)[x % 4])
    pk = Cloth('#5a27a8', 'csp', 'knit', 0); pk.band(0, 7, '#43198a', '#cdb4f6', 'dot'); pk.pic('heart', 21, 22, '#ff8ac8', '#ffd0ea', 3); [pk.put(x, y, '#cdb4f6', 0, .9) for x in range(64) for y in (12, 60) if x % 5 < 3]
    d = Cloth('#3a64a8', 'csj', 'twill', 4); [d.put(1, y, '#2c4f8a', -6) for y in range(64)]; [d.put(2, y, '#d9b26a', 0, .55) for y in range(64) if y % 4 < 2]
    for y in range(26, 40):
        for x in range(20, 34): d.put(x, y, '#5b86cc', 8 if (x + y) % 2 else -4); (y in (26, 39) or x in (20, 33)) and (x + y) % 3 < 2 and d.put(x, y, '#ffcf7a')
    d.pic('star', 23, 29, '#ffe27a', '#fff6d0'); d.band(56, 8, '#86aade', '#3a64a8', 'zig')
    sn = Cloth('#7a3fd0', 'css', 'twill', 0); sn.band(0, 6, '#cdb4f6'); sn.pic('star', 26, 18, '#ffe27a', '#fff6d0', 2); sn.band(50, 14, '#f4f2fa')
    w = Cloth('#f4f2fa', 'csw', 'twill', 0); w.band(20, 5, '#7a3fd0')
    cu = Cloth('#8fb0e0', 'csc', 'twill', 0); cu.band(0, 3, '#a9c4ea'); [cu.put(x, 12, '#d9b26a', 0, .8) for x in range(64) if x % 4 < 2]
    pa = Cloth('#5a27a8', 'csq', 'knit', 0); pa.pic('star', 11, 11, '#ffe27a', '#fff6d0', 6); [pa.put(x, y, '#cdb4f6') for x in range(64) for y in range(64) if (x in (3, 4, 59, 60) or y in (3, 4, 59, 60)) and (x + y) % 6 < 3]
    return dict(em3_cuff_b=cu, em3_patch_b=pa, em3_top_a=t, em3_chest_a=f, em3_frill_a=k, em3_pants_a=p, em3_lace_a=l, em3_shoe_a=sh, em3_top_b=j, em3_chest_b=h, em3_top_b_dk=r, em3_pocket_b=pk, em3_jeans=d, em3_sneaker=sn, em3_white=w)


def HIPS():
    """(in at the waist, and in again to where the legs go up into it: it was one wide box on two sticks)"""
    return [box((5.0, 11.4, 6.0), (11.0, 13.0, 10.0), 'p', None, (0, 3)), box((4.95, 9.4, 6.1), (11.05, 11.6, 9.95), 'p', None, (2, 5)), box((5.02, 7.5, 6.55), (10.98, 9.7, 9.5), 'p', None, (4, 7))]


def blouse():
    x0, x1, z0, z1 = W['t']; top = W['top']; m = 8; o = [*HIPS(), box((x0, 12.6, z0), (x1, top, z1), 'f')]
    o += flare(13.3, 10.9, 3.35, 2.4, 's', (6, 16)) + flare(13.1, 10.3, 3.2, 2.25, 'l', None)
    o += [box((x0 - .16, 12.9, z0 - .16), (x1 + .16, 13.75, z1 + .16), 'b'), box((m - .5, 12.75, z0 - .42), (m + .5, 13.9, z0 - .1), 'g')]
    for sg in (-1, 1):
        a, b = sorted((m + sg * .2, m + sg * 2.3)); o += [box((a, 12.6, z1 + .1), (b, 14.1, z1 + .6), 'b', ('z', 16 * sg, (m, 13.3, z1))), box((m + sg - .5, 9.6, z1 + .5), (m + sg + .5, 13.2, z1 + .75), 'b', ('z', 9 * sg, (m, 13.2, z1)))]
        a, b = sorted((m + sg * .15, m + sg * 2.45)); o += [box((a, top - 1.05, z0 - .28), (b, top + .24, z0 + .3), 'l', ('z', 12 * sg, (m + sg, top, z0))), box((m + sg * 1.6, top - .2, z0 + .1), (m + sg * 2.6, top + .32, z1 + .1), 'l')]
    return tuck(o + [box((m - 2.45, top - .7, z1 - .1), (m + 2.45, top + .32, z1 + .28), 'l'), box((m - .4, 13.0, z1 + .2), (m + .4, 13.9, z1 + .8), 'g')])


def jumper():
    x0, x1, z0, z1 = W['t']; top = W['top']; m = 8; g = .22; o = [*HIPS(), box((x0 - g, 12.2, z0 - g), (x1 + g, top, z1 + g), 'f')]
    o += [box((x0 - .5, 11.1, z0 - .5), (x1 + .5, 12.7, z1 + .5), 'r'), box((x0 - .36, 12.5, z0 - .36), (x1 + .36, 13.1, z1 + .36), 't', None, (8, 9.5))]      # (the hem: ribbed, and a little loose over it)
    o += [box((m - 2.2, 12.9, z0 - .55), (m + 2.2, 15.9, z0 - .1), 'k'), box((m - 2.35, 15.6, z0 - .66), (m + 2.35, 16.1, z0 - .1), 'r')]
    o += [box((6.2, 19.2, 6.2), (9.8, 20.5, 9.8), 'r'), box((5.95, 20.1, 5.95), (10.05, 21.25, 10.05), 'r'), box((m - .95, 18.3, z0 - .5), (m - .7, 19.8, z0 - .25), 'l'), box((m + .7, 17.9, z0 - .5), (m + .95, 19.8, z0 - .25), 'l'), box((m - 1.05, 18.0, z0 - .55), (m - .6, 18.4, z0 - .2), 'g'), box((m + .6, 17.6, z0 - .55), (m + 1.05, 18.0, z0 - .2), 'g')]
    return tuck(o)


def apply(root):
    A = root + '/assets/bm/'; n = 0; rd = lambda f: json.load(open(f)); T = lambda q: 'bm:block/' + q
    for q, c in cloths().items(): c.img().save(A + f'textures/block/{q}.png')
    KEY = {'o1': dict(p=T('em3_pants_a'), f=T('em3_chest_a'), t=T('em3_top_a'), s=T('em3_frill_a'), l=T('em3_lace_a'), b=T('em3_shoe_a'), g=T('av_gold'), sk=T('em2_skin')),
           'o2': dict(p=T('em3_jeans'), f=T('em3_chest_b'), t=T('em3_top_b'), r=T('em3_top_b_dk'), k=T('em3_pocket_b'), l=T('em3_white'), g=T('av_gold'), sk=T('em2_skin'))}
    def save(f, m, els, tx):
        nonlocal n
        used = {q['texture'][1:] for e in els for q in e['faces'].values()}; m['textures'] = {**{k: v for k, v in {**m['textures'], **tx}.items() if k in used}, 'particle': tx['t']}; m['elements'] = els; json.dump(m, open(f, 'w'), separators=(',', ':')); n += 1
    for o in ('o1', 'o2'):
        for f in glob.glob(A + f'models/item/em_body_{o}*.json'):      # (each by the color of her scarf: that stays)
            m = rd(f); keep = [e for e in m['elements'] if any(('scarf' in m['textures'].get(q['texture'][1:], '') or 'skin' in m['textures'].get(q['texture'][1:], '')) for q in e['faces'].values()) and not (o == 'o2' and e['to'][1] < 19)]
            if m.get('_4d'): continue
            save(f, m, (blouse() if o == 'o1' else jumper()) + copy.deepcopy(keep), KEY[o])
        for sd in 'rl':
            for f in glob.glob(A + f'models/item/em_arm{sd}_{o}*.json'):
                m = rd(f); x = [e for e in m['elements'] if e['to'][1] - e['from'][1] > 5]; c = (x[0]['from'][0] + x[0]['to'][0]) / 2 if x else 8; B = lambda a, y0, y1, k: box((c - a, y0, 8 - a), (c + a, y1, 8 + a), k)
                els = [B(.94, -1.4, 8.3, 'sk')] + ([B(1.05, 4.6, 8.5, 't'), B(1.36, 5.7, 8.3, 't'), B(1.2, 4.4, 5.2, 'l'), B(1.02, 1.6, 4.6, 't'), B(1.18, 1.0, 2.0, 'l')] if o == 'o1' else [B(1.16, .8, 8.55, 't'), B(1.32, 1.4, 2.6, 't'), B(1.28, -.1, 1.3, 'r')])
                els.append(F.shoulder('arm' + sd, 5.75 if o == 'o1' else 5.4, 8.24 if o == 'o1' else 8.42, 1.3 if o == 'o1' else 1.1)); save(f, m, tuck(els), KEY[o])
    # her legs, in every shoe there is (shoes_art's twins of them as well): the trousers have some room in them, a crease, and an end
    for f in glob.glob(A + 'models/item/*em_leg[rl]_o[12]*.json'):
        m = rd(f); o = 'o1' if '_o1' in os.path.basename(f) else 'o2'; cloth = 'em3_pants_a' if o == 'o1' else 'em3_jeans'
        of = lambda e: m['textures'].get(next(iter(e['faces'].values()))['texture'][1:], '').split('/')[-1]; legs = [e for e in m['elements'] if of(e) == cloth and e['to'][1] - e['from'][1] > 3]
        if not legs or m.get('credit') == '4.4d': continue
        e = legs[0]; c = (e['from'][0] + e['to'][0]) / 2; c = 8 if abs(c - 8) < .2 else c; y0, y1 = e['from'][1], e['to'][1]; k = next(iter(e['faces'].values()))['texture'][1:]; m['elements'].remove(e)
        def L(a, lo, hi, key, z=0): q = box((c - a, lo, 8 - a + z), (c + a, hi, 8 + a), 'p'); [v.update(texture='#' + key, uv=[2 * i for i in (0, 0, 2, 0)][:0] or [0, round(max(0, (9 - hi)) * 1.2, 2), 5, round(min(16, (9 - lo) * 1.2), 2)]) for v in q['faces'].values()]; return q
        mid = (y0 + y1) / 2 + .6; new = [L(1.3, mid, y1, k), L(1.2, y0 + .2, mid + .3, k)]; m['textures'] = dict(m['textures'])
        if y0 < 0:                                             # (down to the shoe: turned up, or trimmed with lace)
            m['textures']['cuff'] = T('em3_cuff_b' if o == 'o2' else 'em3_lace_a'); new.append(L(1.42, y0 - .05, y0 + (1.3 if o == 'o2' else .75), 'cuff'))
        if o == 'o2' and '_legl' in f: m['textures']['patch'] = T('em3_patch_b'); q = box((c - .85, mid - 1.0, 8 - 1.4), (c + .85, mid + .7, 8 - 1.15), 'p'); [v.update(texture='#patch', uv=[0, 0, 16, 16]) for v in q['faces'].values()]; new.append(q)
        m['elements'] = tuck(new) + m['elements']; m['credit'] = '4.4d'; json.dump(m, open(f, 'w'), separators=(',', ':')); n += 1
    # (and as clothes she may change into by herself, over whatever's on her feet: "Emma may swap into those two outfits at-home or in biomes where she may put on her casual wear". life/Outfits: ft, cs)
    for o, q in (('o1', 'ft'), ('o2', 'cs')):
        def put(name, m): json.dump(m, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, open(A + f'items/{name}.json', 'w'), separators=(',', ':'))
        put(f'fit_{q}_em_body', rd(A + f'models/item/em_body_{o}_m1.json'))
        for sd in 'rl':
            put(f'fit_{q}_em_arm{sd}', rd(A + f'models/item/em_arm{sd}_{o}.json')); m = rd(A + f'models/item/em_leg{sd}_{o}.json'); own = ('em3_pants_a', 'em3_lace_a') if o == 'o1' else ('em3_jeans', 'em3_cuff_b', 'em3_patch_b')
            m['elements'] = [e for e in m['elements'] if m['textures'].get(next(iter(e['faces'].values()))['texture'][1:], '').split('/')[-1] in own]; m['textures'] = {k: v for k, v in m['textures'].items() if v.split('/')[-1] in own or k == 'particle'}; put(f'fitl_{q}_em_leg{sd}', m)
    # (4.4f: and in by the shoulder with every other sleeve of hers, her own dress's and her pajamas': fits_art.shoulder)
    for f in glob.glob(A + 'models/item/em_arm[rl]*.json') + glob.glob(A + 'models/item/pj_em_arm[rl]*.json'):
        nm = os.path.basename(f)[:-5]; m = rd(f)
        if '_o1' in nm or '_o2' in nm or m.get('credit') == '4.4f': continue
        tx = lambda e: m['textures'].get(next(iter(e['faces'].values()))['texture'][1:], ''); sl = [e for e in m['elements'] if 'skin' not in tx(e) and 'rotation' not in e and e['to'][1] > 7 and e['to'][0] - e['from'][0] > 1.5 and e['to'][1] - e['from'][1] > 1]
        if not sl: continue
        e = max(sl, key=lambda e: e['to'][1]); q = F.shoulder('arm' + nm.split('em_arm')[1][0], max(e['from'][1], e['to'][1] - 2.8), e['to'][1] - .08, min(1.15, (e['to'][2] - e['from'][2]) / 2 - .06)); [v.update(texture=next(iter(e['faces'].values()))['texture']) for v in q['faces'].values()]
        m['elements'].append(q); m['credit'] = '4.4f'; json.dump(m, open(f, 'w'), separators=(',', ':')); n += 1
    print('emma_casual_art:', n, 'parts')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
