"""3.4r: the Companion is required - the pack's own way is gone for every system the mod has taken over.

Until 3.4q each takeover kept the pack's way behind it, gated on the mod's absence (`if score #present bm.mod matches 0`,
`unless score #<system> bm.mod matches 1`, the place functions' `#noplace` switch). With the mod always present those lines
never run, so this pass deletes them:
- a line whose execute chain carries one of those gates goes;
- a place function's `... unless score #noplace ... run return run function bm:mod/mp/N` becomes the whole function;
- then every function that only those lines called goes too (repeated, so a chain goes together). A function still named
  anywhere (a line, a data file, a macro's name pattern, a name the Companion builds - FROM_JAVA) stays.
The `#present bm.mod matches 1` lines (things only the mod does) stay as they are.
"""
import glob, re

SYSTEMS = 'looks|honours|regalia|strikes|follow|dolls|faces|pairs|orphans|dims|cases|wheel|present'
FALLBACK = re.compile(r'\b(?:if score #present bm\.mod matches 0|unless score #(?:%s) bm\.mod matches 1)(?= )' % SYSTEMS)
PLACE = re.compile(r'^execute if score #present bm\.mod matches 1 unless score #noplace bm\.mod matches 1\.\. run return run (function bm:mod/mp/\d+)$')
FROM_JAVA = ('p173/orph/', 'life/', 'mod/')         # names the Companion builds from a key (Orphans, Arrivals, Dims and Clicks)
ENTRY = ('admin/', 'load', 'tick', 'uninstall', 'loop/', 'mod/')
REF = re.compile(r'bm:([a-z0-9_/.\-]+)')


def _refs(G, disk):
    text = '\n'.join('\n'.join(v) for v in G.FUNCS.values()) + '\n' + disk
    refs = set(REF.findall(text))
    pre = tuple(r for r in refs if r.endswith('/'))        # (a data file naming a folder: Faces' `bm:p95/emma/`)
    dyn = tuple(r.split('$(')[0] for r in re.findall(r'bm:([a-z0-9_/.\-]*\$\([a-z_]+\)[a-z0-9_/.\-]*)', text))
    return refs, pre + dyn + FROM_JAVA


def apply(G):
    disk = []
    for f in glob.glob(G.path('data') + '/**/*.json', recursive=True):
        try: disk.append(open(f, encoding='utf-8').read())
        except (OSError, UnicodeDecodeError): pass
    disk = '\n'.join(disk)
    before, _ = _refs(G, disk)
    lines = places = 0
    for name, ls in G.FUNCS.items():
        for i, l in enumerate(ls):
            m = PLACE.match(l)
            if m:
                ls[i:] = [m.group(1)]; places += 1
                break
        keep = [l for l in ls if not FALLBACK.search(l)]
        lines += len(ls) - len(keep)
        ls[:] = keep
    gone = []
    while True:
        refs, pre = _refs(G, disk)
        drop = [n for n in G.FUNCS if n in before and n not in refs and not n.startswith(ENTRY) and not n.startswith(pre)]
        if not drop: break
        for n in drop: del G.FUNCS[n]
        gone += drop
    left = [l for ls in G.FUNCS.values() for l in ls if 'noplace' in l or FALLBACK.search(l)]
    assert not left, 'fallback lines left: ' + left[0]
    return lines, places, len(gone)
