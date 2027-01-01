"""8.2c: Close the bare-skin gap between Emma's Ethereal/Wraithfire armor leggings and her boots.

Creates armored-shin variants (bleg_boot_ew.json & bleg_boot_ee.json) where the lower leg shaft
uses #ew_steel / #ee_steel instead of #sk (skin) so it tucks seamlessly into the top cuff of
hiking (trek), snow, and rain boots. Open-toed shoes (sandals, flip-flops, lace) and barefoot
models continue using bleg_ew_legl / bleg_ee_legl untouched.
"""
from __future__ import annotations
import json
import pathlib
import zipfile

BOOT_PREFIXES = ('trek', 'snow', 'rain')
FORMS = (
    ('ew', 'bm:block/ew_steel', 'bm:block/ew_steel_lt'),
    ('ee', 'bm:block/ee_steel', 'bm:block/ee_steel_lt'),
)


def make_armored_bleg(steel_tex: str, steel_lt_tex: str) -> dict:
    """Identical geometry to bleg_{ew,ee}_legl.json, but the lower calf uses armor steel instead of skin."""
    def box(fr, to, tex):
        return {
            'from': fr,
            'to': to,
            'faces': {f: {'uv': [0, 0, 16, 16], 'texture': f'#{tex}'}
                      for f in ('north', 'south', 'east', 'west', 'up', 'down')},
        }
    return {
        'textures': {
            'steel': steel_tex,
            'steel_lt': steel_lt_tex,
            'particle': steel_tex,
        },
        'elements': [
            box([6.8, 4.4, 6.8], [9.2, 11.6, 9.2], 'steel'),       # thigh armor
            box([6.65, 3.4, 6.55], [9.35, 5.0, 9.3], 'steel_lt'),  # knee guard
            box([7.0, -2.1, 7.0], [9.0, 3.6, 9.0], 'steel'),       # armored shin tucked cleanly inside boot cuff
        ],
    }


def patch_from_jar(base_jar: pathlib.Path, rp_prefix: str = 'resourcepacks/blackmarket/') -> dict[str, bytes]:
    """Return {jar_path: bytes} for the new armored shin models and updated boot composite item definitions."""
    out: dict[str, bytes] = {}
    with zipfile.ZipFile(base_jar, 'r') as z:
        names = set(z.namelist())
        for form, steel, steel_lt in FORMS:
            model_name = f'bleg_boot_{form}'
            out[f'{rp_prefix}assets/bm/models/item/{model_name}.json'] = json.dumps(
                make_armored_bleg(steel, steel_lt), separators=(',', ':')
            ).encode('utf-8')

            for pref in BOOT_PREFIXES:
                for side in ('legr', 'legl'):
                    item_path = f'{rp_prefix}assets/bm/items/{pref}_{form}_{side}.json'
                    if item_path not in names:
                        continue
                    obj = json.loads(z.read(item_path).decode('utf-8'))
                    models = obj.get('model', {}).get('models', [])
                    changed = False
                    for m in models:
                        if m.get('model') in (f'bm:item/bleg_{form}_legl', f'bm:item/bleg_{form}_legr'):
                            m['model'] = f'bm:item/{model_name}'
                            changed = True
                    if changed:
                        out[item_path] = json.dumps(obj, separators=(',', ':')).encode('utf-8')
    return out


if __name__ == '__main__':
    import sys
    jar = pathlib.Path(sys.argv[1])
    patched = patch_from_jar(jar)
    print('Emma Eth/WF boot-gap fix entries:', len(patched), sorted(p.split('/')[-1] for p in patched))
