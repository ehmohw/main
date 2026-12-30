"""7.1b: the three serpents' heads, squared off. The owner: "The soul serpents head (for the statue) is a bit too curvy ... Wonder if we should revisit Apophiss and Omega's curvy heads?" One skull between them, an egg in a hundred and ninety strips: it's boxes now, in their own scales (so every dye, and the serpent's see-through hide, comes along by itself).
Brows, eyes, lids, fangs, crowns, monocle, spikes and horns: not one of them's touched. apply(rp): over the pack's, the old put by as old_ (minecrafty.classic)."""
import json, os, re
BODY = r'(apo_scale|om_body|ss_body)(_dk)?(?=_|$)'
def _box(a, b, t, r=0):
    w, h, d = (q - p for p, q in zip(a, b)); f = lambda u, v, x=0, y=0: {'uv': [x, y, round(min(16, x + u), 3), round(min(16, y + v), 3)], 'texture': '#' + t}
    return {'from': list(a), 'to': list(b), 'faces': {'north': f(w, h), 'south': f(w, h), 'east': f(d, h), 'west': f(d, h), 'up': f(w, d), 'down': f(w, d)}}
def skull(m, dk, dot):
    o = [_box((0, 9.4, -.22), (16, 20.9, 15), m), _box((1.4, 10.4, 15), (14.6, 19.6, 18.4), m), _box((-1, 8.9, 2), (0, 14, 11), m), _box((16, 8.9, 2), (17, 14, 11), m), _box((1, 9, -7.4), (15, 12.4, -.2), m), _box((4, 12.4, -5.4), (12, 13.8, -.2), m), _box((2.6, 12.4, -7), (5.6, 13.3, -4.4), dk), _box((10.4, 12.4, -7), (13.4, 13.3, -4.4), dk), _box((.6, 8.8, -7.1), (15.4, 9.5, -.2), dk), _box((0, 18, 15.02), (0.02, 18.02, 15.04), dk)][:-1]
    return o + ([_box((3.4, 11.2, -7.5), (4.8, 12, -7.38), dot), _box((11.2, 11.2, -7.5), (12.6, 12, -7.38), dot)] if dot else [])
def apply(rp):
    M = f'{rp}/assets/bm/models/item/'; n = 0
    for f in sorted(os.listdir(M)):
        if not re.match(r'(apo_head|om_head|ss_head)', f): continue
        src = M + 'old_' + f; j = json.load(open(src if os.path.exists(src) else M + f)); T = j.get('textures', {}); ks = [k for k in T if re.match(BODY, k)]
        if not ks or 'elements' not in j: continue
        dk = [k for k in ks if '_dk' in k]; m = [k for k in ks if '_dk' not in k]
        if not m: continue
        dk = (dk or m)[0]; m = m[0]; dot = next((k for k in T if '_lash' in k), None); tx = lambda e: {q['texture'][1:] for q in e['faces'].values()}
        stay = [e for e in j['elements'] if not tx(e) & set(ks) and not any('_dot' in t or '_hex' in t or '_stitch' in t for t in tx(e))]; inner = [] if f.startswith('apo') else [_box((.4, 9.8, .2), (15.6, 20.5, 14.6), m), _box((1.4, 9.3, -7), (14.6, 12, .2), m), _box((1.8, 9.6, -6.6), (14.2, 11.7, .2), m)]      # (seen through: something in there)
        j['elements'] = stay + inner + skull(m, dk, dot); json.dump(j, open(M + f, 'w'), separators=(',', ':')); n += 1
    return n
if __name__ == '__main__': import sys; print(apply(sys.argv[1]))
