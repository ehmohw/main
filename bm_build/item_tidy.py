"""5.6: the last word on the item definitions: a range_dispatch takes no 'tints' (only a model does), and the game throws the whole file out over one. apply(root), by gen_rp, after everything."""
import glob, json, os


def apply(root):
    n = 0
    def walk(o):
        nonlocal n
        if isinstance(o, dict):
            if o.get('type', '').endswith('range_dispatch') and 'tints' in o: del o['tints']; n += 1
            for v in o.values(): walk(v)
        elif isinstance(o, list):
            for v in o: walk(v)
    for f in glob.glob(root + '/assets/bm/items/*.json'):
        t = open(f).read()
        if 'range_dispatch' not in t or 'tints' not in t: continue
        d = json.loads(t); was = n; walk(d)
        if n != was: json.dump(d, open(f, 'w'), separators=(',', ':'))
    print(f'item_tidy: {n} stray tints'); return n


if __name__ == '__main__': apply(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2', 'BlackMarket_RP'))
