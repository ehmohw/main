"""3.4p: LOOP LINES THAT WAIT FOR AN ITEM ON THE GROUND - a build pass (the mod's half: body/Dropped.java).

~55 of the pack's loop lines look through every dropped item for one of the pack's - a paddle or key to clear away, a Fallen Star
or Blood Crystal thrown in for a hunt, a Conqueror's piece for the angel, a seed to plant:
`execute [in <dim> ]as @e[type=minecraft:item(,tag=!...)] if items entity @s contents *[minecraft:custom_data~{<key>}] ...`.
Each scans every item entity loaded, every second, though there's seldom one of the pack's on the ground.

With the Companion each such line first asks `unless score #<id> bm.mdrop matches 0`. The mod keeps that 0 while no loaded item
entity holds the item (it keeps the item entities as they load and unload, and counts the pack's among them each tick). Without
the mod the scores are never set (load resets them all) and every line runs. <key> is the pack's id (bm:"X" -> #X), a flag of its
own ({bmg:1b} -> #bmg) or another named field ({rf:"gauntlet"} -> #rf.gauntlet); fields after it only narrow the line."""
import re

LOOPS = ['tick', 'loop/fast', 'loop/second']
_L = re.compile(r'^(execute (?:in [\w:]+ )?as @e\[type=minecraft:item(?:,tag=!bm\.\w+)*\] if items entity @s contents '
                r'\*\[minecraft:custom_data~\{(\w+):("?)(\w+)\3(?:,\w+:[\w."]+)*\}\].*)$')
OBJ = 'bm.mdrop'


def spec(key, quoted, val):
    """the score holder for one line's item, and how the mod knows it - or None"""
    if key == 'bm' and quoted:
        return val, dict(h=val, k='bm', v=val)
    if not quoted and val == '1b':
        return key, dict(h=key, k=key, flag=True)
    if quoted:
        return f'{key}.{val}', dict(h=f'{key}.{val}', k=key, v=val)
    return None


def apply(G):
    F = G.FUNCS
    specs, n = {}, 0
    for loop in LOOPS:
        out = []
        for l in F.get(loop, []):
            m = _L.match(l)
            sp = m and spec(m.group(2), m.group(3) == '"', m.group(4))
            if sp:
                h, d = sp
                out.append(f'execute unless score #{h} {OBJ} matches 0 {m.group(1)[8:]}')
                specs[h] = d; n += 1
            else:
                out.append(l)
        F[loop][:] = out
    G.wjson('bm/mod/dropped.json', {'v': 1, 'items': [specs[h] for h in sorted(specs)]})
    F['load'][-1:-1] = [f'scoreboard objectives add {OBJ} dummy', f'scoreboard players reset * {OBJ}']
    if 'admin/uninstall' in F: F['admin/uninstall'][-1:-1] = [f'scoreboard objectives remove {OBJ}']
    return n, len(specs)
