"""4.4c: every look a follower has in the pack (colors, costumes, an aura), read off its own wardrobe page as it's built, for life/Looks: data/bmcompanion/looks.json, {follower: {menu, rows: [[kind, label, color, code, row, tip]]}}.
kind: c a color of its everyday clothes, o an outfit or a costume, a an aura of particles. Run by package.py."""
import glob, json, os, re
H = os.path.dirname(os.path.abspath(__file__)); D = H + '/../out_p2/BlackMarket_DP/data/bm/function/p99/'; out = {}
for f in sorted(glob.glob(D + 'dlg/*.mcfunction')):
    k = os.path.basename(f)[:-11]; s = open(f, encoding='utf-8').read().split('\n')[0]; m = re.search(r'set @s bm\.menu (\d+)', open(D + f'menu/{k}.mcfunction', encoding='utf-8').read()); rows = []
    for lab, code in re.findall(r'\{label:(.*?),width:\d+,action:\{type:"minecraft:run_command",command:"/trigger bm\.act set (\d+)"\}\}', s):
        lab, _, tip = lab.partition(',tooltip'); r = re.search(r'\$\((r_\w+)\)', lab); t = re.findall(r'text:"([^"]*)"', lab); c = re.search(r'color:"([^"]*)"', lab)
        if not r or r.group(1) == 'r_home' or not t: continue
        r = r.group(1); b = re.sub(r'\d+$', '', r); kind = 'a' if b == 'r_aura' else 'o' if b in ('r_px', 'r_outfit', 'r_cr', 'r_form') or b.startswith('r_mf') or (k, b) == ('emma', 'r_kw') else 'c'
        name = t[0].replace('Pixel costume', 'Pixel').replace('KillerWatt look', 'KillerWatt'); name = ('Ribbon: ' + name.replace(' ribbon', '')) if b == 'r_ribbon' else name
        col = c.group(1) if c else 'white'; rows.append([kind, name, int(col[1:], 16) if col[0] == '#' else 0xE8E8E8, int(code), r, ''.join(re.findall(r'text:"([^"]*)"', tip))])
    out[k] = {'menu': int(m.group(1)) if m else 0, 'rows': rows}
json.dump(out, open(H + '/gen_main/data/bmcompanion/looks.json', 'w'), separators=(',', ':')); print('looks_data:', len(out), 'followers,', sum(len(v['rows']) for v in out.values()), 'looks')
