"""The idle fidgets drawn: each follower's shared fidgets' key poses and its signature's.  python3 tools/preview/fidgets.py bloo,henry,..."""
import importlib, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, HERE); sys.path.insert(0, ROOT)
import rigshot as RS, fidget as FID

ARTS = {'bloo': 'bloo_art', 'henry': 'henry_art', 'glitch': 'glitch_art', 'mimic': 'mimic_art'}


def art(W):
    for m in (ARTS.get(W), f'{W}_art'):
        try:
            return importlib.import_module(m)
        except Exception:
            pass


def keys(beats):
    seen, out = set(), []
    for t, spec, _x in beats:
        k = (spec[1], spec[2])
        if k not in seen and spec != FID.IDLE:
            seen.add(k); out.append((t, spec))
    return out


who = sys.argv[1].split(',') if len(sys.argv) > 1 else ['bloo']
tiles = []
for W in who:
    A = art(W)
    if not A:
        print('no art for', W); continue
    tiles.append(RS.shot(A, A.POSES['idle_a'], label=f'{W}: idle'))
    sets = ([(k, v) for k, v in FID.GENERIC.items()] if 'head' in A.PARTS else []) + [('yawn', FID.YAWN)] + ([('sig', FID.SIG[W])] if W in FID.SIG else [])
    for name, beats in sets:
        for t, spec in keys(beats)[:3]:
            if spec[1] in A.POSES:
                tiles.append(RS.shot(A, FID.derive(A, spec[1], spec[2]), label=f'{name} t{t}'))
RS.sheet(tiles, sys.argv[2] if len(sys.argv) > 2 else os.path.join(ROOT, 'out_preview', 'fidgets.png'), cols=6, title='idle fidgets')
