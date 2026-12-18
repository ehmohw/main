"""3.4q: ORPHANED HOSTS AND THE GUTTER'S FIRE SALVE, KEPT BY THE COMPANION - a build pass (the mod's half: body/Orphans.java).

Once a second every follower host asks whether its model is still with it (p173/orph/<w>, phase173): its head part (an
item_display with its tags, within 16 blocks, its id). Three seconds without one and the bare host is dropped
(p173/orph/drop) - so a wolf never walks about naked after its parts were lost. With the Companion that's worked out in Java
from what this pass reads out of the very functions the pack built (bm/mod/orphans.json), counting on the pack's own score
(bm.orph); the pack's drop function still does the dropping. Gated `unless score #orphans bm.mod matches 1`; `#noorphans
bm.mod 1` hands it back to the pack (A/B).

And every follower asks whether its owner wears the Gutter's fire salve (p173/salve_owner: the owner tagged bm.gvfire) to
share its fire resistance. Those lines now first wait for a bm.gvfire player at all (`#bm.gvfire bm.mtag`, as modtags does)."""
import re

GATE = 'execute unless score #orphans bm.mod matches 1 '
_G = r'(?:unless score #[\w.]+ bm\.mtag matches 0 )?'
_LINE = re.compile(r'^execute ' + _G + r'as @e\[type=([\w:]+),tag=([\w.]+)\] at @s run function bm:p173/orph/(\w+)$')
_SALVE = re.compile(r'^execute ' + _G + r'as @e\[type=[\w:]+,tag=[\w.]+\] if function bm:p173/salve_owner run ')
_HAS = re.compile(r'execute ' + _G + r'as @e\[type=([\w:]+)((?:,tag=[\w.]+)+),distance=\.\.(\d+)\] if score @s bm\.pid = #me bm\.pid run return 1')
HEAD = ['execute store result score #fmode bm.rng run scoreboard players get @s bm.fmode',
        'scoreboard players operation #fmp bm.rng = @s bm.pid',
        'execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]',
        'scoreboard players operation #me bm.pid = @s bm.pid']


def body(w):
    return HEAD + [f'execute if function bm:p173/orph/{w}_has run return run scoreboard players set @s bm.orph 0',
                   'scoreboard players add @s bm.orph 1',
                   'execute if score @s bm.orph matches 3.. run function bm:p173/orph/drop']


def read(F, w):
    if F.get(f'p173/orph/{w}') != body(w) or 'p173/orph/drop' not in F:
        return None
    has = F.get(f'p173/orph/{w}_has', [])
    if len(has) < 2 or has[-1] != 'return 0':
        return None
    parts = []
    for l in has[:-1]:
        m = _HAS.fullmatch(l)
        if not m:
            return None
        parts.append(dict(type=m.group(1), tags=[t for t in m.group(2).split(',tag=') if t], r=int(m.group(3))))
    return parts


def apply(G):
    F = G.FUNCS
    hosts, left, out, salve = [], [], [], 0
    for l in F['loop/second']:
        m = _LINE.match(l)
        if m:
            ty, tag, w = m.groups()
            r = read(F, w)
            if r is None:
                left.append(w); out.append(l); continue
            hosts.append(dict(k=w, type=ty, tag=tag, parts=r))
            out.append(GATE + l[8:])
        elif _SALVE.match(l) and F.get('p173/salve_owner') == ['execute on owner if entity @s[tag=bm.gvfire] run return 1', 'return 0']:
            out.append('execute unless score #bm.gvfire bm.mtag matches 0 ' + l[8:]); salve += 1
        else:
            out.append(l)
    F['loop/second'][:] = out
    G.wjson('bm/mod/orphans.json', {'v': 1, 'drop': 'bm:p173/orph/drop', 'hosts': hosts})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {h['tag'] for h in hosts} | {p['tags'][0] for h in hosts for p in h['parts']} | {'bm.gvfire'}
    F['load'][-1:-1] = ['scoreboard players reset #orphans bm.mod']
    if left: print('   orphan checks left to the pack (an unusual shape):', ' '.join(left))
    return len(hosts), len(left), salve
