"""3.2j: how the companion mod fits the pack's structures to their ground (mod/gen_main/data/bmcompanion/fit.json).

A structure the datapack lays is placed by its start: the game puts it on the ground at one chunk's centre (or the sea floor
there), whatever the land around does - so a big one can hang off a slope, sink into a hill or (the Underwater Kingdom) reach
the shore. With the mod, before a structure is set down its whole footprint is looked at, and if it doesn't fit there, the
best-fitting spot a chunk or two away is used instead (FitStructures). Without the mod, the game's own placement, as ever.

Per structure (only the ones set on the ground or the sea floor; the ones at a fixed height, or underground, are left be):
  m     land  - dry ground, as level as can be found
        sea   - on the sea floor, under water across the whole footprint (at least `d` deep), the floor as level as can be
        float - on the sea's surface (a ship): water across the whole footprint, at least `d` deep
  r     [x0, z0, sx, sz] the footprint from the start's block, for a structure the datapack builds from a seed (its jigsaw
        piece is a lone marker); left out, the footprint is the jigsaw pieces' own box
  pad   blocks of ground round the footprint that must fit too (the settling a seed's build cuts round it)
  tol   how uneven the ground may be (blocks, highest - lowest) before a better spot is looked for
python3 mod/fit_data.py   (from bm_build/)"""
import glob, gzip, json, os, struct

DP = 'out_p2/BlackMarket_DP/data/bm'
OUT = 'mod/gen_main/data/bmcompanion/fit.json'

# the seeds: the template each builds, and its corner from the seed's block (the datapack's own place commands)
SEEDS = {
    'p199_kingdom': ('p199_kingdom', -35, -35, 'sea', 18, 10, 12),
    'tul_ship': ('p132_ship', -16, -6, 'float', 2, 0, 4),
    'om_palace': ('p169_palace', -32, -39, 'land', 3, 8, 0),
    'p200_observatory': ('p200_observatory', -15, -15, 'land', 2, 6, 0),
    'p200_void_outpost': ('p200_void_outpost', -12, -12, 'land', 2, 6, 0),
}


def nbt_size(path):
    """the 'size' list of a structure template (a tiny reader: just enough NBT to find it)"""
    data = gzip.open(path).read()
    i = data.find(b'\x09\x00\x04size\x03\x00\x00\x00\x03')
    assert i >= 0, path
    return struct.unpack('>iii', data[i + 12:i + 24])


def main():
    out = {}
    for f in sorted(glob.glob(f'{DP}/worldgen/structure/*.json')):
        name = os.path.basename(f)[:-5]
        s = json.load(open(f))
        hm = s.get('project_start_to_heightmap')
        if s.get('type') != 'minecraft:jigsaw' or not hm:
            continue
        if name in SEEDS:
            tpl, x0, z0, m, pad, tol, d = SEEDS[name]
            sx, _, sz = nbt_size(f'{DP}/structure/{tpl}.nbt')
            out[f'bm:{name}'] = {'m': m, 'r': [x0, z0, sx, sz], 'pad': pad, 'tol': tol, 'd': d}
        else:
            sea = hm.startswith('OCEAN_FLOOR')
            out[f'bm:{name}'] = {'m': 'sea' if sea else 'land', 'pad': 1, 'tol': 6, 'd': 3 if sea else 0}
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    json.dump(out, open(OUT, 'w'), indent=1)
    print(f'fit_data: {len(out)} structures -> {OUT}')


if __name__ == '__main__':
    main()
