"""3.2j: what the companion mod draws ON players - the 3D wings and KillerWatt's tendrils, as part of the player's own model (a
display can't ride a player, so the pack's 3D wings trail a moving wearer and are off by default: worn, they're the flat elytra
layer; with the mod they're the real models, and never lag).

Reads the pack's own wing sets (seraph_wings.sets(): each set's parts, poses and states, solved by rigkit as the pack's 3D runtime
solves them) and writes mod/gen/assets/bmcompanion/wear.json (Gradle puts it in the jar):
  assets  the chest item's equippable asset -> {set, v (a model suffix: the tendrils' variant), look (the tendrils' mode)}.
          Only the FLAT assets are listed: a player who switched on the pack's 3D wings wears the mantle asset, and keeps those.
  sets    name -> {states: {rest|sneak|glide|fall|ride: [pose a, pose b or "", half period (ticks), blend in (ticks)]},
                   poses: {pose: [[model, qx, qy, qz, qw, tx, ty, tz, k], ...]}}
          A part is a "virtual display" at the wearer's feet, turned to their body: its left rotation (display frame), its
          translation (blocks) and scale - the same numbers the pack merges into its displays. The glide poses are given
          upright: the game already lays a gliding player along the flight, and the mod draws inside that.
KILLERWATT'S TENDRILS: his own two tendril models (kw_tend: the upper pair, over the shoulders; kw_tendl: the lower, down past
the legs), shrunk from his four-block frame to a player's, rooted between the shoulder blades. OFFENSE spread (a slow sway),
sneaking flared out wide, RANGED drawn in and coiled, the strike flash white-hot (his _wf models), gliding swept back.
python3 mod/wear_data.py   (from bm_build/)"""
import json, os, sys
sys.path.insert(0, '.')
import rigkit
from rigkit import qs, D
import seraph_wings as SW
import flat_wings
import phase79_art as KW

OUT = 'mod/gen/assets/bmcompanion/wear.json'
STATE = {1: 'rest', 2: 'sneak', 3: 'glide', 4: 'fall', 5: 'ride'}


def r(v, n=5):
    return [round(float(x), n) for x in v]


def wing_set(art, states):
    poses = {}
    for name, pz in art.POSES.items():
        if 'glide' in name:                         # (upright: the game lays the glider down)
            pz = {k: v for k, v in pz.items() if k not in ('body', '_off')}
        poses[name] = [[f'bm:{art.model_of(p, pz)}'] + r(q) + r(t) + [round(k, 4)] for p, (q, t, k) in SW.xforms(pz, art).items()]
    st = {}
    for n, (sname, first, dur, _open, cycle) in states.items():
        st[STATE[n]] = [cycle[1], cycle[2], cycle[0], dur] if cycle else [first, '', 0, dur]
    return {'states': st, 'poses': poses}


# ---------------------------------------------------------------------------------------------------- KillerWatt's tendrils
K_PLAYER = 0.45 * 1.55                               # (his frame -> a player's: he stands four blocks; a unit of his is 1.55/16)
TK = KW.TEND_K * K_PLAYER                            # (the models are built at half size about their joint)
U = 1 / 16
ROOT = {'tend': (0.0, 21.0, 3.4), 'tendl': (0.0, 16.6, 3.2)}      # (player design units: between the shoulder blades, off the back)
X = lambda d: qs(('x', d))


def tend_pose(up, low, k=1.0, z=0.0):
    """up / low: the pairs' turns (display frame); k: their size; z: a turn of both about the spine"""
    out = []
    for part, q in (('tend', up), ('tendl', low)):
        q2 = rigkit.qmul(qs(('z', z)), q) if z else q
        out.append([f'bm:kw_{part}'] + r(q2) + r([c * U for c in D(ROOT[part])]) + [round(TK * k, 4)])
    return out


def tendrils():
    poses = {
        'rest_a': tend_pose(X(-5), X(4)),
        'rest_b': tend_pose(rigkit.qmul(X(4), qs(('z', 3))), X(-3)),
        'sneak': tend_pose(X(-30), X(26), 1.15),             # (flared out wide)
        'rng_a': tend_pose(X(24), X(-18), 0.78),             # (RANGED: drawn in and coiled)
        'rng_b': tend_pose(X(18), X(-14), 0.8),
        'hit': tend_pose(X(-36), X(28), 1.12),               # (the strike: thrown out)
        'glide_a': tend_pose(X(-62), X(48)),                 # (swept back along the flight)
        'glide_b': tend_pose(X(-54), X(42)),
        'ride': tend_pose(X(-12), X(30)),
    }
    states = {'rest': ['rest_a', 'rest_b', 30, 5], 'sneak': ['sneak', '', 0, 4], 'glide': ['glide_a', 'glide_b', 12, 6],
              'fall': ['glide_a', 'glide_b', 6, 5], 'ride': ['ride', '', 0, 5],
              'rng': ['rng_a', 'rng_b', 20, 5], 'hit': ['hit', '', 0, 2]}
    return {'states': states, 'poses': poses}


def main():
    sets, assets = {}, {}
    for name, s in SW.sets().items():
        sets[name] = wing_set(s['art'], s['states'])
        assets[flat_wings.flat_asset(name)] = {'set': name}
    sets['kw'] = tendrils()
    for base, v in (('kw_tendrils', ''), ('kw_tendrils_eth', '_eth')):
        assets[f'bm:{base}'] = {'set': 'kw', 'v': v, 'look': 'off'}
        assets[f'bm:{base}_r'] = {'set': 'kw', 'v': v, 'look': 'rng'}
        assets[f'bm:{base}_s'] = {'set': 'kw', 'v': '_wf', 'look': 'hit'}
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    json.dump({'assets': assets, 'sets': sets}, open(OUT, 'w'), separators=(',', ':'))
    print(f'wear_data: {len(sets)} sets, {len(assets)} worn looks -> {OUT}')


if __name__ == '__main__':
    main()
