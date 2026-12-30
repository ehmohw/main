"""7.1: small things put right on finished models, whatever made them (gen_rp's, before the shadows are drawn from them; and on its own: python3 touchup.py).
  chef    his hair stopped short of his hat, all along his brow (the owner: "u can also see he is bald under his chef hat")
  portraits  lit from in front, in the hotbar
  statue  the ghost showing through at the neck, the waist and under the cape: see-through strips on the outside of the armor ("his ghost peaks out glitched"). Its eyes stay."""
import glob, json, os
def _box(a, b, t, dx=0):
    x, y, z = (round(q - p, 3) for p, q in zip(a, b)); f = lambda u, v: {'uv': [dx, 0, round(min(16, dx + u), 3), round(min(16, v), 3)], 'texture': t}
    return {'from': list(a), 'to': list(b), 'faces': {'north': f(x, y), 'south': f(x, y), 'east': f(z, y), 'west': f(z, y), 'up': f(x, z), 'down': f(x, z)}, 'credit': 'hairline'}
# the brow: a fringe under the band, and up the sides to where the rest of it starts
HAIR = [((3.72, 15.3, 4.08), (12.28, 16.02, 4.6), 0), ((3.7, 14.9, 4.4), (4.08, 16.04, 9.4), 3), ((11.92, 14.9, 4.4), (12.3, 16.04, 9.4), 6)]      # (the owner: "Raise Chef's hairline a bit pls? Bit too low now")
def apply(rp):
    M = f'{rp}/assets/bm/models/item/'; n = [0, 0]
    for f in glob.glob(M + '*cf_head*.json'):
        j = json.load(open(f)); t = [k for k in j.get('textures', {}) if k.startswith('cf_hair')]
        if not t or not any('toque' in k or 'pleat' in k for k in j['textures']): continue
        j['elements'] = [e for e in j['elements'] if e.get('credit') != 'hairline'] + [_box(a, b, '#' + t[0], d) for a, b, d in HAIR]; json.dump(j, open(f, 'w'), separators=(',', ':')); n[0] += 1
    for f in glob.glob(M + '*hk_hollow_*.json') + glob.glob(M + '*doll_knight*.json') + glob.glob(M + '*hk_*_c[0-9].json') + glob.glob(M + 'hk_*.json'):
        j = json.load(open(f)); k = {q for q in j.get('textures', {}) if 'sglim' in q or q.endswith('_score') and q.startswith('hk_')}
        bad = lambda e: any(x['texture'][1:] in k or 'sglim' in x['texture'] for x in e['faces'].values())
        if not k: continue
        j['elements'] = [e for e in j['elements'] if not bad(e)]; [j['textures'].pop(q) for q in k if q != 'particle']; json.dump(j, open(f, 'w'), separators=(',', ':')); n[1] += 1
    p = 0
    for f in glob.glob(M + 'portrait_*.json'):                    # (7.3, the owner: "Portrait hotbar icons look dark?": they were lit from the side, as a block is. A picture's lit from in front)
        j = json.load(open(f)); j['gui_light'] = 'front'; j['display']['fixed'] = {'rotation': [0, 180, 0], 'translation': [0, 0, -1.2], 'scale': [1.62, 1.62, 1.62]}       # (the owner: "Shouldn't the frame fill in the item frame completey?")
        for e in j['elements']:
            if any(x['texture'] == '#face' for x in e['faces'].values()): e['shade'] = False
        json.dump(j, open(f, 'w'), separators=(',', ':')); p += 1
    return f'touchup: {n[0]} of the Chef, {n[1]} of the Statue, {p} portraits'
if __name__ == '__main__': print(apply(os.path.dirname(os.path.abspath(__file__)) + '/out_p2/BlackMarket_RP'))
