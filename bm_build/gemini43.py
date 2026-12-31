"""4.4: the art made between 3.8i and 4.3o that never had a source here. It was drawn straight into the finished jar (4.3o, from the owner), so a build of the resource pack didn't have it: the statues and nanoblock dolls,
the umbrellas and the lantern, Tullius and Pearlman out of their coats, everybody's portraits, the men's shoes and socks, Emma's arm with no axe in it, a polish for each toe. vendor/gemini43.zip:
  new/   what nothing here makes: put in where there's no file of that name (a generator that learns to make one wins)
  over/  what's made here but was improved there (the nails, toe by toe): put in over it"""
from PIL import Image
import glob, json, os, re, shutil, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))


def clean(rel, b):
    """(a tint belongs on a model, not on what chooses one)"""
    if not rel.startswith('assets/bm/items/'): return b
    def walk(x):
        if isinstance(x, dict):
            if 'tints' in x and x.get('type', '').split(':')[-1] != 'model': x.pop('tints')
            for v in x.values(): walk(v)
        elif isinstance(x, list):
            for v in x: walk(v)
        return x
    return json.dumps(walk(json.loads(b)), separators=(',', ':')).encode()


def portraits(root):
    """(6.5) whoever's come since has a portrait as well (Hearts' gift at bond 18): their head off the menus (mod/design/heads) in the same frame; and Emma's is as she looks now"""
    A = root + '/assets/bm/'; frame = json.load(open(A + 'models/item/portrait_celi.json')); n = 0; os.makedirs(A + 'textures/block/portrait', exist_ok=True)
    for f in sorted(glob.glob(HERE + '/mod/design/heads/*.png')):
        k = os.path.basename(f)[:-4]
        if os.path.exists(A + f'models/item/portrait_{k}.json') and k not in ('emma', 'vivi'): continue
        bg = Image.new('RGBA', (32, 32), (86, 74, 104, 255)); im = Image.open(f).convert('RGBA').resize((32, 32), 0); bg.alpha_composite(im); bg.save(A + f'textures/block/portrait/{k}.png'); m = json.loads(json.dumps(frame)); m['textures'].update(face=f'bm:block/portrait/{k}', particle=f'bm:block/portrait/{k}')
        json.dump(m, open(A + f'models/item/portrait_{k}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/portrait_{k}'}}, open(A + f'items/portrait_{k}.json', 'w'), separators=(',', ':')); n += 1
    print('portraits:', n)


def umbrellas(root):
    """7.7, the owner: "the umbrella model is glitched, it's not just the placement": its canopy's wider than a block, and with no word of where on the texture to look the game looked past the edge of it, at whatever's next on the sheet"""
    for f in glob.glob(root + '/assets/bm/models/item/gear_umbrella_*.json') + glob.glob(root + '/assets/bm/models/item/gear_lantern*.json'):
        j = json.load(open(f))
        for e in j['elements']:
            d = [min(16, max(1, b - a)) for a, b in zip(e['from'], e['to'])]
            for k, v in e['faces'].items(): w, h = {'up': (0, 2), 'down': (0, 2), 'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1)}[k]; v.setdefault('uv', [0, 0, d[w], d[h]])
        for a in j['elements']:                                 # (and nothing lies in the same plane as something else: that flickers)
            if a['from'][1] == 26.8 and a['from'][2] == 7.6: a['from'][1], a['to'][1] = 26.75, 27.55
        json.dump(j, open(f, 'w'))


def apply(root):
    n = o = 0
    with zipfile.ZipFile(HERE + '/vendor/gemini43.zip') as z:
        for i in z.namelist():
            how, rel = i.split('/', 1); p = os.path.join(root, *rel.split('/'))
            if how == 'new' and os.path.exists(p) or re.search(r'_as_leg[rl]', rel): continue      # (Ashur's feet: shoes_art's, since 4.4)
            os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'wb').write(clean(rel, z.read(i))); n += how == 'new'; o += how == 'over'
    # (the portraits: a picture off the items' sheet in a frame off the blocks', which the game won't draw together: the picture's put on the blocks' too)
    A = root + '/assets/bm/'; os.makedirs(A + 'textures/block/portrait', exist_ok=True)
    for f in glob.glob(A + 'models/item/portrait_*.json'):
        t = open(f).read(); k = re.search(r'bm:item/portrait/(\w+)', t)
        if k: shutil.copy(A + f'textures/item/portrait/{k.group(1)}.png', A + f'textures/block/portrait/{k.group(1)}.png'); open(f, 'w').write(t.replace('bm:item/portrait/', 'bm:block/portrait/'))
    portraits(root)
    # (4.4, the owner: "Emma ... with the ethereal outfit override, she still leans the axe with the wraithfire skin on the wall": the axe by itself, in each of her looks)
    axe = open(A + 'models/item/suit_emma_axe.json').read()
    for look in ('ee', 'ew', 'ew1', 'ew2', 'ew3'):
        t = json.load(open(A + f'models/item/{look}_armr.json'))['textures']; m = json.loads(axe); m['textures'] = {k: t.get(k.replace('ew_', look + '_', 1), t.get(k, v)) for k, v in m['textures'].items()}
        json.dump(m, open(A + f'models/item/suit_{look}_axe.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/suit_{look}_axe'}}, open(A + f'items/suit_{look}_axe.json', 'w'), separators=(',', ':'))
    print(f'gemini43: {n} files put in, {o} put over ours')


if __name__ == '__main__':
    root = HERE + '/out_p2/BlackMarket_RP'; apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
