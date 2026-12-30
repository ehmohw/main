"""The Gem of Creativity's Buddies (gem_buddies_art), every pose of every one of them, for life/Buddies: each part's model, turn and place. -> gen_main/data/bmcompanion/buddies.json (run by package.py)"""
import json, os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); sys.path.insert(0, ROOT)
import gem_buddies_art as GB, rigkit as RK
out = {}
for n, r in GB.RIGS.items():
    poses = {}
    for k, pose in r.POSES.items():
        xf = RK.solve(r.PIVOT, r.PARENT, pose); p = {}
        for part in r.PARTS:
            if r.HIDDEN(part, pose): continue
            x, y, z = r.PIVOT[part]; q, t = xf[part]
            p[part] = [r.model_name(part, pose), *[round(float(v), 4) for v in (*q, (-x + t[0]) / 16, (y + t[1]) / 16, (-z + t[2]) / 16)]]
        poses[k] = p
    out[n] = {'parts': list(r.PARTS), 'poses': poses, 'move': list(GB.MOVES[n][:2])}
d = ROOT + '/mod/gen_main/data/bmcompanion'; os.makedirs(d, exist_ok=True)
json.dump(out, open(d + '/buddies.json', 'w'), separators=(',', ':')); print('buddies_data:', len(out))
