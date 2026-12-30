"""5.7: what Fishy collects, for the museum you can build anywhere (life/Museum): cabinet_data.py's wings, each with the picture of the thing itself -> gen_main/data/bmcompanion/cabinet.json"""
import json, sys
sys.path.insert(0, '.')
import cabinet_data as C
D = 'out_p2/BlackMarket_DP/data/bm/loot_table/items/'


def find(o, *ks):
    if isinstance(o, dict):
        for k in ks:
            if k in o: return o[k]
        o = list(o.values())
    if isinstance(o, list):
        for v in o:
            r = find(v, *ks)
            if r is not None: return r


def text(o): return o if isinstance(o, str) else ''.join(map(text, o)) if isinstance(o, list) else o.get('text', '') + text(o.get('extra', []))


def main():
    out = []
    import os
    for w, n, c, d in C.WINGS:
        if not os.path.exists(f'out_p2/BlackMarket_DP/data/bm/function/p145/pg/{w}.mcfunction'): continue          # (a pack from before its wing)
        for k, ids, riddle in C.EXHIBITS[w]:
            try: j = json.load(open(D + ids[0] + '.json'))
            except FileNotFoundError: continue
            nm = text(find(j, 'minecraft:item_name', 'minecraft:custom_name') or ids[0]); out.append(dict(w=w, wn=n, c=int(c[1:], 16), k=k, m=find(j, 'minecraft:item_model') or find(j, 'name'), n=''.join(ch for ch in nm if ch.isalnum() or ch in " '-.,:&!?").strip()))
    json.dump(out, open('mod/gen_main/data/bmcompanion/cabinet.json', 'w'), separators=(',', ':'), ensure_ascii=False); print('cabinet_json:', len(out), 'exhibits')


main()
