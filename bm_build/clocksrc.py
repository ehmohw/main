"""3.4s: the pack's clock (bm:tick, bm:zone/tick, the loops) lives in data/bm/mod/ticks.json since the Companion runs it
(modtick.py). The checkers read its lines from there: read(data_dir) -> {'tick': text, 'loop/second': text, ...}."""
import json, os


def read(data):
    p = os.path.join(data, 'bm', 'mod', 'ticks.json')
    if not os.path.exists(p): return {}
    return {g['n']: '\n'.join(g.get('src', [])) for g in json.load(open(p, encoding='utf-8'))['groups']}
