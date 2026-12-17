"""3.4n: CLICKS ANSWERED BY THE COMPANION - a build pass (the mod's half: body/Clicks.java).

A clickable thing in the pack (a doll, a socket, a case, a button on a stand...) is an interaction entity, and the pack
noticed a click by looking: ~600 lines in its loops, `execute as @e[type=minecraft:interaction,tag=<its tag>] if data entity
@s interaction|attack ...`, each a scan of every interaction in the world, every tick or every fifth - mostly finding none.

With the Companion (#present bm.mod 1) the loops skip those lines. They are written again, unchanged but for their first
selector (now `if entity @s[...]`: the clicked one itself), to bm:mod/click/<n> - one function per tag - and the mod runs a
tag's function as an interaction the moment its click data changes (a click, a punch, or a `data merge` from outside), at
the start of the next tick. Lines whose selector reaches beyond the entity itself (a distance, a box, a limit) stay put."""
import re, collections

LOOPS = ['tick', 'loop/fast', 'loop/second']
_L = re.compile(r'^execute as @e\[([^\]]*\btype=(?:minecraft:)?interaction\b[^\]]*)\] (.*\bif data entity @s (?:interaction|attack)\b.*)$')
GATE = 'execute if score #present bm.mod matches 0 run '


def apply(G):
    F = G.FUNCS
    groups = collections.OrderedDict()
    n = 0
    for loop in LOOPS:
        out = []
        for l in F[loop]:
            m = _L.match(l)
            args = m and m.group(1)
            tag = args and next((a[4:] for a in args.split(',') if a.startswith('tag=') and not a.startswith('tag=!')), None)
            if not m or not tag or re.search(r'\b(distance|x|y|z|dx|dy|dz|limit|sort)=', args):
                out.append(l); continue
            groups.setdefault(tag, []).append(f'execute if entity @s[{args}] {m.group(2)}')
            out.append(GATE + l)
            n += 1
        F[loop][:] = out
    table = {}
    for i, (tag, ls) in enumerate(groups.items()):
        G.fn(f'mod/click/{i}', ls)
        table[tag] = i
    G.wjson('bm/mod/clicks.json', {'v': 1, 'tags': table})
    return n, len(table)
