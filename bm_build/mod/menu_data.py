"""The companion mod's menu data, from the built packs (run after gen_dp.py and gen_rp.py; package.py runs it before Gradle).

Writes mod/gen/assets/bmcompanion/ and mod/gen_main/data/bmcompanion/{ratpack,bank,gutter}.json (Gradle puts them in the jar):
  menu/followers.json   every follower: the names their menus and buttons call them -> {key, colour}. The menus find a follower
                        by the words in a title or a button ("Send Kettle home"), and show their head.
  menu/items.json       every Black Market item's plain name -> its item model, so a button naming an item can show it.
  textures/gui/heads/<key>.png   the head icons (mod/design/heads.py, from each follower's own chibi doll).
python3 mod/menu_data.py   (from bm_build/)"""
import json, os, re, shutil, sys, glob
sys.path.insert(0, '.')
import phase125 as P125

DP = 'out_p2/BlackMarket_DP/data/bm'
OUT = 'mod/gen/assets/bmcompanion'
HEADS = 'mod/design/heads'
# (3.2r) a follower with a charge the HUD shows: [objective on its host, the form it counts in ('' always, 'tag:X' while tagged X)]
CHARGE = {'emma': [['bm.emwc', 'tag:bm.emwl'], ['bm.emc', '']]}


def plain(c):
    """a text component's words, its decorations (♥ ◆ ⛃ ...) left off"""
    if isinstance(c, str): s = c
    elif isinstance(c, list): s = ''.join(plain(x) for x in c)
    else: s = c.get('text', '') + ''.join(plain(x) for x in c.get('extra', []))
    return s


def clean(s):
    return re.sub(r'\s+', ' ', re.sub(r'[^\w\s\'\-.,&!?:()]', ' ', s)).strip()


def followers():
    out = {}
    for w, row in P125.WHO.items():
        nm, col = row[0], row[2]
        names = {nm, nm[0].upper() + nm[1:]}
        for f in glob.glob(f'{DP}/function/p99/dlg/{w}.mcfunction') + glob.glob(f'{DP}/function/p260/main/{w}_*.mcfunction'):
            for t in re.findall(r'title:\[\{text:"([^"]+)"', open(f).read()):
                if len(t) < 40 and not t.isupper(): names.add(t)
        for n in names:
            out[n] = {'key': w, 'color': col}
    for n in ('The Gem of Chaos', 'Gem of Chaos'): out[n] = {'key': 'chaos', 'color': '#d848ff'}      # (3.5s: the mod's own follower, not in WHO; its head is in src/client/resources)
    out['The Shadow'] = {'key': 'shadow', 'color': '#e04060'}
    out['The Vorn Suit'] = {'key': 'vornsuit', 'color': '#5cff70'}
    for n in ("World's End", 'The End', 'Mr. End'): out[n] = {'key': 'worldsend', 'color': '#e8d48a'}
    return out


def items():
    out = {}
    for f in sorted(glob.glob(f'{DP}/loot_table/items/*.json')):
        try: d = json.load(open(f))
        except Exception: continue
        for p in d.get('pools', []):
            for e in p.get('entries', []):
                mods = e.get('modifier') or []
                mods = mods if isinstance(mods, list) else [mods]
                comps = {}
                for fn in mods + e.get('functions', []):
                    if isinstance(fn, dict): comps = {**comps, **(fn.get('components') or {})}
                nm, model = comps.get('minecraft:item_name') or comps.get('minecraft:custom_name'), comps.get('minecraft:item_model')
                if not nm or not model: continue
                n = clean(plain(nm))
                if n and n not in out: out[n] = model
    return out


def main():
    os.makedirs(f'{OUT}/menu', exist_ok=True)
    fo, it = followers(), items()
    json.dump(fo, open(f'{OUT}/menu/followers.json', 'w'), indent=0, sort_keys=True)
    json.dump(it, open(f'{OUT}/menu/items.json', 'w'), indent=0, sort_keys=True)
    hd = f'{OUT}/textures/gui/heads'
    os.makedirs(hd, exist_ok=True)
    n = 0
    for p in glob.glob(f'{HEADS}/*.png'):
        shutil.copy(p, hd); n += 1
    missing = sorted({v['key'] for v in fo.values()} - {'chaos', 'shadow', 'vornsuit', 'worldsend'} - {os.path.basename(p)[:-4] for p in glob.glob(f'{HEADS}/*.png')})
    # (the server end's: the Rat Pack's entries, as phase277 wrote them)
    os.makedirs('mod/gen_main/data/bmcompanion', exist_ok=True)
    for f in ('ratpack.json', 'bank.json', 'gutter.json'):   # (phase277's Rat Pack entries, phase261's and phase154's banks)
        shutil.copy(f'out_p2/mod_data/{f}', f'mod/gen_main/data/bmcompanion/{f}')
    # (3.2r: the crew - each follower's host tag, for the mod's follower HUD and commands: crew.json, main side)
    crew = [{'key': w, 'name': r[0], 'color': r[2], 'tag': r[4], 'call': r[5] if len(r) > 5 else '', 'home': r[6] if len(r) > 6 else '', 'charge': CHARGE.get(w, [])} for w, r in P125.WHO.items() if len(r) > 4]
    crew.append({'key': 'chaos', 'name': 'The Gem of Chaos', 'color': '#d848ff', 'tag': 'bm.cxpet', 'charge': [['bm.cx_ch', '']]})      # (3.5s: the mod's own)
    crew.append({'key': 'shadow', 'name': 'The Shadow', 'color': '#e04060', 'tag': 'bm.zqpet', 'charge': []})      # (7.4: the mod's own: life/OwnShadow)
    crew.append({'key': 'worldsend', 'name': "World's End", 'color': '#e8d48a', 'tag': 'bm.wepet', 'charge': []})  # (8.1a: the mod's own: life/WorldEnd)
    crew.append({'key': 'vornsuit', 'name': 'The Vorn Suit', 'color': '#5cff70', 'tag': 'bm.velown', 'charge': []})  # (8.1b: the mod's own: life/OwnElite)
    json.dump({'crew': crew}, open('mod/gen_main/data/bmcompanion/crew.json', 'w'), indent=0)
    print(f'menu data: {len(fo)} follower names ({len({v["key"] for v in fo.values()})} followers), {len(it)} items, {n} heads'
          + (f'; no head for: {", ".join(missing)}' if missing else ''))


if __name__ == '__main__':
    main()
