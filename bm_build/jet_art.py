"""6.0: AXIOM'S JETS. The owner: "Axiom can fly. The 4 legs can morph into jet boosters." In the air each shin is another model (life/Axiom puts it on, body/Rig never knows): the pier's drawn up into the knee, the claws fold back round it as fins, and out of
the end comes a bell with a lit throat and a flame. Each in two: `qj_shin??` (lit), `qj_idle??` (hovering: a short flame). And `qj_core`: the shard let down into its cradle, so that there's a flat roof to stand on. Same textures, skins and all, as the parts
they stand in for. Run after axiom_art's been written (gen_rp), or on its own: python3 jet_art.py <pack>"""
import json, math, os, sys
from fol5_kit import Rig
import axiom_art as A

LEGS = {'shinfr': (1, -1), 'shinfl': (-1, -1), 'shinbr': (1, 1), 'shinbl': (-1, 1)}
SKINS = [''] + [f'_c{i}' for i in range(1, 8)]


def rig(long):
    R = Rig('qm_', .78, A.PIVOT, A.PARENT); B = R.box; F6 = A.F6
    for p, (sx, sz) in LEGS.items():
        x, y, z = A.PIVOT[p]
        # the knee: as it was, with the X on it
        B(p, (x - 3.1, y - .6, z - 3.1), (x + 3.1, y + 5.8, z + 3.1), 'bl', shift=False); B(p, (x - 2.2, y + 5.6, z - 2.2), (x + 2.2, y + 6.4, z + 2.2), 'tr')
        a, b = sorted((x + sx * 3.0, x + sx * 3.7)); B(p, (a, y, z - 2.5), (b, y + 5.2, z + 2.5), 'x', uv=F6); a, b = sorted((z + sz * 3.0, z + sz * 3.7)); B(p, (x - 2.5, y, a), (x + 2.5, y + 5.2, b), 'x', uv=F6)
        # the engine: a drum of plates round a dark core, lit ribs, a gold-white band
        for r in (0, 45): B(p, (x - 3.0, y - 5.4, z - 3.0), (x + 3.0, y - .4, z + 3.0), 'st', rot=('y', r, (x, y, z)))
        for r in (0, 45): B(p, (x - 3.4, y - 1.8, z - 3.4), (x + 3.4, y - .7, z + 3.4), 'bl2', rot=('y', r, (x, y, z)))
        for r in (0, 45): B(p, (x - 3.3, y - 5.9, z - 3.3), (x + 3.3, y - 5.1, z + 3.3), 'tr', rot=('y', r, (x, y, z)))
        for i in range(4):
            dx, dz = ((1, 0), (0, 1), (-1, 0), (0, -1))[i]; B(p, (x + dx * 2.95 - (.35 if dx else .5), y - 4.8, z + dz * 2.95 - (.35 if dz else .5)), (x + dx * 2.95 + (.35 if dx else .5), y - 2.2, z + dz * 2.95 + (.35 if dz else .5)), 'glow', light=13)
        # the bell: opening out in three steps, dark within
        for k, (w, t, bt) in enumerate(((2.3, -5.9, -7.0), (2.9, -7.0, -8.2), (3.6, -8.2, -9.5))):
            for r in (0, 45): B(p, (x - w, y + bt, z - w), (x + w, y + t, z + w), 'dk' if k != 1 else 'st', rot=('y', r, (x, y, z)))
        for r in (0, 45): B(p, (x - 3.85, y - 9.7, z - 3.85), (x + 3.85, y - 9.1, z + 3.85), 'tr', rot=('y', r, (x, y, z)))
        # the claws: fins, swept back along it
        for i in range(4):
            r = 45 if i % 2 else -45; sg = 1 if i < 2 else -1; lo, hi = sorted((sg * 3.6, sg * 6.4)); B(p, (x + lo, y - 8.6, z - .45), (x + hi, y - 4.4, z + .45), 'bl', rot=('y', r, (x, y, z))); lo, hi = sorted((sg * 4.6, sg * 7.0)); B(p, (x + lo, y - 10.2, z - .3), (x + hi, y - 8.0, z + .3), 'tr', rot=('y', r, (x, y, z)))
        # the flame: a white heart in blue
        n = ((2.7, -9.6, -12.6), (2.1, -12.4, -15.8), (1.4, -15.6, -19.0), (.7, -18.8, -22.0)) if long else ((2.4, -9.6, -11.2), (1.5, -11.0, -12.8), (.7, -12.6, -14.2))
        for k, (w, t, bt) in enumerate(n):
            for r in (0, 45): B(p, (x - w, y + bt, z - w), (x + w, y + t, z + w), 'core' if k % 2 == 0 else 'glow', rot=('y', r, (x, y, z)), light=15, full=True)
    # the shard, let down: a lit hexagon in the roof
    for r in (0, 45): B('core', (-1.9, 21.9, -.9), (1.9, 22.9, 2.9), 'core', rot=('y', r, (0, 22, 1)), light=14, full=True)
    return R


def apply(rp):
    M = os.path.join(rp, 'assets/bm/models/item'); I = os.path.join(rp, 'assets/bm/items'); n = 0
    core = {s: json.load(open(f'{M}/qm_core{s}.json')) for s in SKINS}; body = {s: json.load(open(f'{M}/qm_body{s}.json')) for s in SKINS}
    for long, kind in ((True, 'shin'), (False, 'idle')):
        R = rig(long)
        for p in list(LEGS) + (['core'] if long else []):
            for s in SKINS:
                src = json.load(open(f'{M}/qm_{p}{s}.json')); tx = {**core[s]['textures'], **body[s]['textures'], **src['textures']}; els = json.loads(json.dumps(R._els[p]))
                for e in els:
                    for f in e['faces'].values(): f['texture'] = '#qm_' + f['texture'].lstrip('#').removeprefix('qm_')
                use = {f['texture'][1:] for e in els for f in e['faces'].values()}
                name = f'qj_{p.replace("shin", kind)}{s}'
                json.dump({'textures': {**{k: tx[k] for k in sorted(use)}, 'particle': tx['particle']}, 'display': src['display'], 'elements': els}, open(f'{M}/{name}.json', 'w'), separators=(',', ':'))
                json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, open(f'{I}/{name}.json', 'w')); n += 1
    print('jet_art:', n, 'models')


if __name__ == '__main__': apply(sys.argv[1] if len(sys.argv) > 1 else 'out_p2/BlackMarket_RP')
