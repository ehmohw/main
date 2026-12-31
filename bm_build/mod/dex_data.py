"""3.5x: THE FOLLOWER DEX - each follower standing still, for the mod's own 3D gallery (client menu/DexScreen). Their whole models are read from the
pack's gallery figures (phase220: p220/f/<who>_m, one display a part, all about one point, fitted to 1.4 blocks); the words are
mod/design/dex.txt's, the hints phase220.HINT's. -> gen/assets/bmcompanion/dex.json
8.1b: Includes World's End, The Vorn Suit (vornsuit / OwnElite), and per-follower unlocked Shiny preview parts (`sp`)."""
import json, os, re, sys
sys.path.insert(0, '.')
FN = 'out_p2/BlackMarket_DP/data/bm/function/p220/f/'
OUT = 'mod/gen/assets/bmcompanion/dex.json'
N = lambda s: [round(float(x.rstrip('fd')), 4) for x in s.split(',')]
HINT_CHAOS = 'Something is drawn on the other side of the page. Bring a Cracked Prism to a Dread Night.'


def outfits():
    """3.6i: what each follower can be dressed in, for the mod (life/Wardrobe): who | the player's score for it | 1=Name | ..."""
    import phase99
    with open('mod/gen_main/data/bmcompanion/outfits.txt', 'w', encoding='utf8') as f:
        for g in phase99.groups():
            f.write(' | '.join([g[0], g[2]] + [f"{k}={v[0]}{' Ribbon' if g[1] == 'ribbon' else ''}" for k, v in sorted(g[4].items())]) + '\n')


def vornsuit_parts(elites_path):
    """Build a crisp standing Flayer Elite Vorn suit preview from elites.json bones (fitted to ~1.5 blocks)."""
    fl = json.load(open(elites_path, encoding='utf8'))['fl']
    pos = {}
    for name, parent, off, model in fl['bones']:
        px, py, pz = pos.get(parent, (0.0, 0.0, 0.0))
        pos[name] = (px + off[0] / 16.0, py + off[1] / 16.0, pz + off[2] / 16.0)
    ys = [p[1] for p in pos.values()]
    lo, hi = min(ys), max(ys)
    sc = round(1.38 / max(0.5, hi - lo), 4)
    parts = []
    for name, parent, off, model in fl['bones']:
        x, y, z = pos[name]
        parts.append(dict(
            m='bm:' + model,
            t=[round(x * sc, 4), round((y - lo) * sc + 0.12, 4), round(z * sc, 4)],
            l=[0, 0, 0, 1], s=[sc, sc, sc], r=[0, 0, 0, 1], d='none'))
    return parts


def shiny_parts_for(k, parts, shiny_num, items_set):
    """Resolve shiny preview parts for a follower, verifying every candidate exists in `items_set`."""
    if k == 'worldsend':
        if 'we_figurine_sh' in items_set:
            return [dict(m='bm:we_figurine_sh', t=[0, 0.7, 0], l=[0, 0, 0, 1], s=[1, 1, 1], r=[0, 0, 0, 1], d='fixed')]
        return None
    if k == 'chaos':
        if 'cx_body_shiny' in items_set:
            return [
                dict(m='bm:cx_body_shiny', t=[0, 0.72, 0], l=[0, 0, 0, 1], s=[0.78, 0.78, 0.78], r=[0, 0, 0, 1], d='fixed'),
                dict(m='bm:cx_eye_shiny', t=[0, 0.72, 0], l=[0, 0, 0, 1], s=[0.78, 0.78, 0.78], r=[0, 0, 0, 1], d='fixed'),
                dict(m='bm:cx_crown_shiny', t=[0, 0.72, 0], l=[0, 0, 0, 1], s=[0.78, 0.78, 0.78], r=[0, 0, 0, 1], d='fixed'),
                dict(m='bm:cx_wing_r_shiny', t=[-0.12, 0.78, -0.11], l=[0, 0, 0, 1], s=[0.78, 0.78, 0.78], r=[0, 0, 0, 1], d='fixed'),
                dict(m='bm:cx_wing_l_shiny', t=[0.12, 0.78, -0.11], l=[0, 0, 0, 1], s=[0.78, 0.78, 0.78], r=[0, 0, 0, 1], d='fixed'),
            ]
        return None
    if k == 'shadow':
        sp = []
        changed = False
        for p in parts:
            m = p['m'][3:] if p['m'].startswith('bm:') else p['m']
            cand = 'dsp_' + m[4:] if m.startswith('dsk_') else m
            if cand != m and cand in items_set:
                sp.append(dict(p, m='bm:' + cand)); changed = True
            else:
                sp.append(dict(p))
        return sp if changed else None
    if shiny_num is None:
        return None
    sp = []
    changed = False
    for p in parts:
        m = p['m'][3:] if p['m'].startswith('bm:') else p['m']
        cands = [f'{m}_c{shiny_num}', f'{m}_o{shiny_num}', f'{m}_d{shiny_num}_m1', f'{m}_d{shiny_num}', f'{m}_u{shiny_num}', f'{m}_sh', f'{m}_shiny']
        hit = next((c for c in cands if c in items_set), None)
        if hit:
            sp.append(dict(p, m='bm:' + hit)); changed = True
        else:
            sp.append(dict(p))
    return sp if changed else None


def main():
    import phase220
    outfits()
    crew = json.load(open('mod/gen_main/data/bmcompanion/crew.json'))['crew']
    words = {l.split(' | ')[0]: l.rstrip('\n').split(' | ')[1:] for l in open('mod/design/dex.txt', encoding='utf8') if ' | ' in l and l[0] != '#'}
    items_dir = 'out_p2/BlackMarket_RP/assets/bm/items/'
    items_set = {f[:-5] for f in os.listdir(items_dir) if f.endswith('.json')} if os.path.isdir(items_dir) else set()
    shiny_nums = {}
    for line in open('mod/gen_main/data/bmcompanion/outfits.txt', encoding='utf8'):
        ps = [x.strip() for x in line.split('|')]
        for kv in ps[2:]:
            if '=' in kv and 'Shiny' in kv.split('=', 1)[1]:
                shiny_nums[ps[0]] = int(kv.split('=', 1)[0])
    out = []
    for c in crew:
        k, parts = c['key'], []
        if k == 'chaos': parts = [dict(m='bm:cx_figurine', t=[0, 0.7, 0], l=[0, 0, 0, 1], s=[1, 1, 1], r=[0, 0, 0, 1], d='fixed')]
        elif k == 'worldsend': parts = [dict(m='bm:we_figurine', t=[0, 0.7, 0], l=[0, 0, 0, 1], s=[1, 1, 1], r=[0, 0, 0, 1], d='fixed')]
        elif k == 'vornsuit': parts = vornsuit_parts('mod/gen_main/data/bmcompanion/elites.json')
        elif k == 'shadow':                              # (7.4: somebody, melted: Emma, to begin with. shadow_art's twins)
            base = next(x for x in out if x['k'] == 'emma')['p']; parts = [dict(x, m='bm:dsk_' + x['m'][3:]) for x in base if ('dsk_' + x['m'][3:]) in items_set]
        else:
            for l in open(f'{FN}{k}_m.mcfunction'):
                if not l.startswith('summon minecraft:item_display') or 'transformation:' not in l: continue
                m = re.search(r'item_model":"([^"]+)"', l)
                if not m: continue
                g = lambda n: N(re.search(n + r':\[([^\]]*)\]', l)[1])
                parts.append(dict(m=m[1], t=g('translation'), l=g('left_rotation'), s=g('scale'), r=g('right_rotation'), d=(re.search(r'item_display:"(\w+)"', l) or [0, 'none'])[1]))
        if k == 'gem':                                   # (3.7k, the owner: "The Gem of Creativity needs its art skin model displayed in the gallery": it's what it wears by default)
            for x in parts:
                assert (x['m'][3:] + '_a') in items_set, x['m']; x['m'] += '_a'
        assert parts, k
        hint = ('Nine Shadow Essence, used in the dark. (Hard mode)' if k == 'shadow'
                else 'Drop Dread Essence, Shadow Essence, Holy Essence, and Vorn DNA together on the ground.' if k == 'worldsend'
                else 'Nine Vorn DNA, used under the open sky. (Hard mode)' if k == 'vornsuit'
                else phase220.HINT.get(k, HINT_CHAOS))
        row = dict(k=k, n=c['name'], c=c['color'], kind=words[k][0], e=words[k][1], h=hint, p=parts)
        sp = shiny_parts_for(k, parts, shiny_nums.get(k), items_set)
        if sp: row['sp'] = sp
        out.append(row)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    json.dump(out, open(OUT, 'w', encoding='utf8'), separators=(',', ':'), ensure_ascii=False)
    print(f'dex: {len(out)} followers, {sum(len(x["p"]) for x in out)} parts, {sum(1 for x in out if "sp" in x)} with shiny preview')


if __name__ == '__main__':
    main()
